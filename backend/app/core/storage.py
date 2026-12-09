"""Filesystem storage adapter: media/artifacts live outside the DB."""
from __future__ import annotations

import json
from pathlib import Path

from app.core.config import settings


def project_dir(project_id: str) -> Path:
    path = settings.projects_dir / project_id
    path.mkdir(parents=True, exist_ok=True)
    return path


def renders_dir(project_id: str) -> Path:
    path = project_dir(project_id) / "renders"
    path.mkdir(parents=True, exist_ok=True)
    return path


def frames_dir(project_id: str, job_id: str) -> Path:
    path = project_dir(project_id) / "frames" / job_id
    path.mkdir(parents=True, exist_ok=True)
    return path


def write_source_text(project_id: str, text: str) -> Path:
    path = project_dir(project_id) / "source.txt"
    path.write_text(text, encoding="utf-8")
    return path


def read_source_text(project_id: str) -> str:
    path = project_dir(project_id) / "source.txt"
    return path.read_text(encoding="utf-8") if path.exists() else ""


def write_json_file(project_id: str, name: str, data: dict) -> Path:
    path = project_dir(project_id) / name
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    return path


def read_json_file(project_id: str, name: str) -> dict | None:
    path = project_dir(project_id) / name
    if not path.exists():
        return None
    return json.loads(path.read_text(encoding="utf-8"))


def render_output_path(project_id: str, job_id: str) -> Path:
    return renders_dir(project_id) / f"{job_id}.mp4"
