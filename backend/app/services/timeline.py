"""Timeline compiler: converts an approved scenario into a Timeline JSON project
that conforms to schemas/project.schema.json (validated with jsonschema)."""
from __future__ import annotations

import json
import uuid
from pathlib import Path

import jsonschema

from app.core.config import settings, BACKEND_ROOT
from app.core.models import Scenario

SCHEMA_PATH = BACKEND_ROOT.parent / "schemas" / "project.schema.json"


def _load_schema() -> dict:
    return json.loads(SCHEMA_PATH.read_text(encoding="utf-8"))


def validate_timeline(tl: dict) -> None:
    """Validate against the official project schema; raises on violation."""
    jsonschema.validate(instance=tl, schema=_load_schema())


def build_timeline(project_id: str, title: str, scenario: Scenario) -> dict:
    """Build a schema-valid Timeline JSON from an approved scenario."""
    if not scenario.approved:
        raise ValueError("Scenario must be approved before building a timeline.")
    tracks = [
        {"track_id": "track-video", "kind": "video", "name": "ویدیو اصلی"},
        {"track_id": "track-audio", "kind": "audio", "name": "صدا و narration"},
        {"track_id": "track-subtitle", "kind": "subtitle", "name": "زیرنویس فارسی"},
        {"track_id": "track-overlay", "kind": "overlay", "name": "گرافیک متحرک"},
    ]
    scenes = []
    cursor_ms = 0
    for i, sc in enumerate(scenario.scenes):
        elements = [
            {
                "element_id": f"el-{i}-bg",
                "type": "shape",
                "asset_id": None,
                "keyframes": [
                    {"at_ms": 0, "shape": "rect", "color": "#0F4C81", "alpha": 0.12},
                ],
            },
            {
                "element_id": f"el-{i}-title",
                "type": "text",
                "asset_id": None,
                "keyframes": [
                    {"at_ms": 0, "text": sc.title, "font_size": 56,
                     "color": "#0F4C81", "position": "top", "anim": "fade_in"},
                ],
            },
        ]
        for j, bullet in enumerate(sc.bullets[:4]):
            elements.append({
                "element_id": f"el-{i}-bullet-{j}",
                "type": "text",
                "asset_id": None,
                "keyframes": [
                    {"at_ms": 600 * j, "text": bullet, "font_size": 40,
                     "color": "#1A1A1A", "position": "center", "anim": "slide_up"},
                ],
            })
        if not sc.bullets and sc.narration_text:
            elements.append({
                "element_id": f"el-{i}-narr",
                "type": "text",
                "asset_id": None,
                "keyframes": [
                    {"at_ms": 0, "text": sc.narration_text, "font_size": 44,
                     "color": "#1A1A1A", "position": "center", "anim": "fade_in"},
                ],
            })
        scenes.append({
            "scene_id": f"scene-{i + 1}",
            "start_ms": cursor_ms,
            "duration_ms": sc.duration_ms,
            "narration_text": sc.narration_text,
            "visual_hint": sc.visual_hint,
            "elements": elements,
        })
        cursor_ms += sc.duration_ms

    timeline = {
        "schema_version": "1.0",
        "project_id": project_id,
        "title": title,
        "locale": "fa-IR",
        "video": {
            "width": settings.render_width,
            "height": settings.render_height,
            "fps": settings.render_fps,
        },
        "tracks": tracks,
        "scenes": scenes,
    }
    validate_timeline(timeline)
    return timeline
