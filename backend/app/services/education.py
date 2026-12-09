"""Lesson → structured scenario generation via the local Ollama LLM.
Honest-by-design: if Ollama/model is unavailable the job fails with a real error."""
from __future__ import annotations

import json
import uuid

from app.core.config import settings
from app.core.models import Scenario, ScenarioScene
from app.providers.ollama import OllamaProvider

SYSTEM_PROMPT = (
    "You are an educational content designer for Iranian elementary schools. "
    "Convert the given Persian lesson text into a structured video scenario. "
    "Respond ONLY with a JSON object (no markdown, no commentary) of this shape: "
    '{"title": str, "scenes": [{"scene_index": int, "duration_ms": int, '
    '"title": str, "narration_text": str, "bullets": [str], '
    '"visual_hint": "title|bullets|diagram|closing"}]}. '
    "Use Persian (fa-IR) throughout. Keep 3-8 scenes, each 5-12 seconds. "
    "Teach only facts supported by the supplied text; do not invent textbook facts. "
    "Make each scene advance the lesson with a distinct purpose, wording, and visual_hint; "
    "avoid repeating titles, examples, narration, and bullet points. Vary the opening, "
    "examples, diagrams, and recap to fit this lesson."
)


def _user_prompt(text: str, grade: str, subject: str) -> str:
    return (
        f"پایه: {grade}\nموضوع: {subject or 'عمومی'}\n"
        f"شناسه تنوع این تولید: {uuid.uuid4()}\n\n"
        f"متن درس که باید به سناریوی ویدیویی تبدیل شود:\n{text}"
    )


def _coerce_scenario(raw: dict, grade: str, subject: str) -> Scenario:
    """Validate/normalize raw LLM JSON into the Scenario model."""
    scenes = []
    for i, s in enumerate(raw.get("scenes", [])):
        scenes.append(ScenarioScene(
            scene_index=s.get("scene_index", i),
            duration_ms=int(s.get("duration_ms", 8000)),
            title=str(s.get("title", "")),
            narration_text=str(s.get("narration_text", "")),
            bullets=[str(b) for b in s.get("bullets", [])],
            visual_hint=s.get("visual_hint", "bullets")
            if s.get("visual_hint") in ("title", "bullets", "diagram", "closing")
            else "bullets",
        ))
    if not scenes:
        raise RuntimeError("Model returned a scenario with zero scenes.")
    return Scenario(
        title=str(raw.get("title", "")),
        grade=grade,
        subject=subject,
        scenes=scenes,
        approved=False,
        model=settings.ollama_model or "",
    )


def generate_scenario_via_llm(text: str, grade: str, subject: str) -> Scenario:
    """Call Ollama and return a validated Scenario. Raises on any real failure."""
    provider = OllamaProvider(settings.ollama_base_url, settings.ollama_model)
    status = __import__("asyncio").run(provider.status())
    if status["state"] != "available":
        raise RuntimeError(
            "Ollama is unavailable — cannot generate a scenario. "
            "Start Ollama and install a model first."
        )
    model = provider.resolve_model(status["installed_models"])
    raw = provider.chat_json(
        SYSTEM_PROMPT, _user_prompt(text, grade, subject), model,
        timeout=settings.llm_timeout_sec,
        num_ctx=settings.llm_num_ctx,
        temperature=settings.llm_temperature,
    )
    sc = _coerce_scenario(raw, grade, subject)
    sc.model = model
    return sc


def build_timeline_from_scenario(project_id: str) -> dict:
    """Convert the approved scenario JSON into a timeline JSON (scenes + elements)."""
    sc = approve_scenario(project_id)
    if not sc:
        return {}
    scenes_out = []
    for i, s in enumerate(sc.get("scenes", [])):
        scenes_out.append({
            "scene_id": f"scene-{i+1}",
            "start_ms": i * 8000,
            "duration_ms": s.get("duration_ms", 8000),
            "narration_text": s.get("narration_text", ""),
            "elements": [
                {"element_id": "text-0", "type": "text", "asset_id": None,
                 "keyframes": [{"at_ms": 0, "text": s.get("narration_text", ""),
                                "font_size": 48, "color": "#000000", "rtl": True}]}
            ],
        })
    tl = {"scenes": scenes_out}
    db.execute(
        "UPDATE projects SET status = ?, timeline_json = ?, updated_at = ?"
        " WHERE id = ?",
        ("timeline_ready", json.dumps(tl, ensure_ascii=False), db._now(), project_id),
    )
    return tl
