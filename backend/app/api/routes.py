from pathlib import Path
from io import BytesIO

from fastapi import APIRouter, File, HTTPException, UploadFile
from fastapi.responses import FileResponse

from app.core.config import settings
from app.core.models import (
    ContentImport, ProjectCreate, ProjectUpdate, ScenarioUpdate,
)
from app.core.storage import project_dir, renders_dir
from app.providers.ollama import OllamaProvider
from app.providers.tts import LocalTTSProvider
from app.services import projects as project_service
from app.services import jobs as job_service
from app.services.education import generate_scenario_via_llm
from app.services.timeline import build_timeline
from app.services.render import render_project_mp4

router = APIRouter()


def _get_or_404(project_id: str) -> dict:
    p = project_service.get_project(project_id)
    if p is None:
        raise HTTPException(status_code=404, detail=f"Project '{project_id}' not found")
    return p


# ---------- runtime ----------

@router.get("/runtime/status")
async def runtime_status():
    ollama = OllamaProvider(settings.ollama_base_url, settings.ollama_model)
    status = await ollama.status()
    return {
        "mode": "local-first",
        "cloud_providers_enabled": settings.allow_cloud_providers,
        "providers": {
            "ollama": status,
            "tts": LocalTTSProvider().status(),
        },
        "render": {
            "engine": "pillow+ffmpeg(imageio-ffmpeg)",
            "width": settings.render_width,
            "height": settings.render_height,
            "fps": settings.render_fps,
            "font": settings.render_font_path or None,
        },
        "hosting": "local-development-host",
        "note": "Final hosting decision is deferred.",
    }


# ---------- projects CRUD ----------

@router.get("/projects")
async def list_projects():
    return {"items": project_service.list_projects(), "implemented": True}


@router.post("/projects", status_code=201)
async def create_project(data: ProjectCreate):
    return project_service.create_project(data)


@router.get("/projects/{project_id}")
async def get_project(project_id: str):
    p = _get_or_404(project_id)
    p["content"] = project_service.get_source_text(project_id)
    p["scenario"] = project_service.get_scenario(project_id)
    p["timeline"] = project_service.get_timeline(project_id)
    return p


@router.patch("/projects/{project_id}")
async def update_project(project_id: str, data: ProjectUpdate):
    _get_or_404(project_id)
    return project_service.update_project(project_id, data)


@router.delete("/projects/{project_id}")
async def delete_project(project_id: str):
    _get_or_404(project_id)
    project_service.delete_project(project_id)
    return {"deleted": True, "id": project_id}


# ---------- content import ----------

@router.put("/projects/{project_id}/content")
async def set_content(project_id: str, data: ContentImport):
    _get_or_404(project_id)
    project_service.set_source_text(project_id, data.text)
    project_service.set_project_status(project_id, "content_ready")
    return {"ok": True, "chars": len(data.text)}


@router.get("/projects/{project_id}/content")
async def get_content(project_id: str):
    _get_or_404(project_id)
    return {"text": project_service.get_source_text(project_id)}


@router.post("/projects/{project_id}/content/pdf")
async def import_pdf(project_id: str, file: UploadFile = File(...)):
    """Extract selectable Persian text from a teacher-provided PDF."""
    _get_or_404(project_id)
    if file.content_type not in ("application/pdf", "application/octet-stream"):
        raise HTTPException(415, "فقط فایل PDF پذیرفته می‌شود.")
    payload = await file.read(30 * 1024 * 1024 + 1)
    if len(payload) > 30 * 1024 * 1024:
        raise HTTPException(413, "حداکثر اندازه فایل ۳۰ مگابایت است.")
    if not payload.startswith(b"%PDF-"):
        raise HTTPException(415, "محتوای فایل PDF معتبر نیست.")
    try:
        from pypdf import PdfReader
        reader = PdfReader(BytesIO(payload), strict=False)
        if len(reader.pages) > 300:
            raise HTTPException(413, "حداکثر ۳۰۰ صفحه قابل ورود است.")
        text = "\n\n".join((page.extract_text() or "") for page in reader.pages).strip()
    except HTTPException:
        raise
    except Exception as exc:
        raise HTTPException(422, f"خواندن PDF ناموفق بود: {exc}") from exc
    if not text:
        raise HTTPException(
            422,
            "از PDF متنی استخراج نشد؛ احتمالاً فایل اسکن‌شده است و OCR هنوز نصب نشده.",
        )
    project_service.set_source_text(project_id, text)
    project_service.set_project_status(project_id, "content_ready")
    return {"ok": True, "pages": len(reader.pages), "chars": len(text), "text": text}


# ---------- scenario (LLM) ----------

@router.post("/projects/{project_id}/scenario/generate")
async def generate_scenario(project_id: str):
    """Enqueue a background job that calls the local LLM to build a scenario."""
    p = _get_or_404(project_id)
    text = project_service.get_source_text(project_id)
    if not text.strip():
        raise HTTPException(400, "Project has no content yet. PUT content first.")

    def _job(job_id: str):
        job_service.update_job(job_id, message="در حال فراخوانی مدل محلی...")
        sc = generate_scenario_via_llm(text, p["grade"], p["subject"])
        job_service.update_job(job_id, progress=0.8, message="ذخیره سناریو...")
        project_service.set_scenario(project_id, sc.model_dump())

    job = job_service.create_job(project_id, "scenario", _job)
    return {"job": job}


@router.get("/projects/{project_id}/scenario")
async def get_scenario(project_id: str):
    _get_or_404(project_id)
    sc = project_service.get_scenario(project_id)
    if sc is None:
        raise HTTPException(404, "No scenario yet. POST /scenario/generate first.")
    return sc


@router.put("/projects/{project_id}/scenario")
async def put_scenario(project_id: str, data: ScenarioUpdate):
    """Teacher edits + approves the scenario; on approval the timeline is built."""
    p = _get_or_404(project_id)
    sc = project_service.get_scenario(project_id)
    model = sc.get("model", "") if sc else ""
    from app.core.models import Scenario
    scenario = Scenario(
        title=data.title or (sc or {}).get("title", ""),
        grade=p["grade"],
        subject=p["subject"],
        scenes=data.scenes,
        approved=data.approved,
        model=model,
    )
    timeline = build_timeline(project_id, scenario.title, scenario) if scenario.approved else None
    project_service.set_scenario(project_id, scenario.model_dump())
    if timeline is not None:
        project_service.set_timeline(project_id, timeline)
    return {"ok": True, "scenario": scenario.model_dump(), "timeline": timeline}


@router.get("/projects/{project_id}/timeline")
async def get_timeline(project_id: str):
    _get_or_404(project_id)
    tl = project_service.get_timeline(project_id)
    if tl is None:
        raise HTTPException(404, "No timeline yet. Approve the scenario first.")
    return tl


# ---------- render ----------

@router.post("/projects/{project_id}/render")
async def start_render(project_id: str):
    _get_or_404(project_id)
    tl = project_service.get_timeline(project_id)
    if (tl is None or not tl.get("scenes")
            or not project_service.project_has_scenario_approved(project_id)):
        raise HTTPException(400, "No approved scenario/timeline. Approve scenario first.")

    def _job(job_id: str):
        job_service.update_job(job_id, message="رندر فریم‌ها...")
        out = render_project_mp4(project_id, job_id)
        job_service.update_job(job_id, progress=0.95, message="ساخت MP4 با ffmpeg...",
                               result={"file": Path(out).name if out else None,
                                       "path": out})

    job = job_service.create_job(project_id, "render", _job)
    return {"job": job}


@router.get("/projects/{project_id}/jobs")
async def list_project_jobs(project_id: str):
    _get_or_404(project_id)
    return {"items": job_service.list_jobs(project_id)}


@router.get("/jobs/{job_id}")
async def get_job(job_id: str):
    job = job_service.get_job(job_id)
    if job is None:
        raise HTTPException(404, "Job not found")
    return job


@router.get("/projects/{project_id}/render/latest")
async def latest_render(project_id: str):
    _get_or_404(project_id)
    rdir = renders_dir(project_id)
    files = sorted(rdir.glob("*.mp4"), key=lambda p: p.stat().st_mtime, reverse=True)
    if not files:
        raise HTTPException(404, "No rendered video yet.")
    latest = files[0]
    return {"file": latest.name, "url": f"/media/projects/{project_id}/renders/{latest.name}",
            "size_bytes": latest.stat().st_size}


@router.get("/projects/{project_id}/export")
async def export_project(project_id: str):
    """Download the editable project file (timeline JSON = source of truth)."""
    p = _get_or_404(project_id)
    path = project_dir(project_id) / "timeline.json"
    if project_service.get_timeline(project_id) is None or not path.exists():
        raise HTTPException(404, "No timeline to export yet.")
    return FileResponse(str(path), media_type="application/json",
                        filename=f"{project_id}.darsstudio.json")
