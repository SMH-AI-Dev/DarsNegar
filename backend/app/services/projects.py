"""Project CRUD + lifecycle (SQLite + filesystem adapter)."""
from __future__ import annotations

import json
import shutil
import uuid
from datetime import datetime, timezone
from pathlib import Path

from app.core import db
from app.core.db import execute, query_one, query
from app.core.models import ProjectCreate, ProjectUpdate, ProjectOut, JobOut
from app.core.storage import project_dir, renders_dir, write_source_text, read_source_text, write_json_file, read_json_file


def _now() -> str:
    return datetime.now(timezone.utc).isoformat()


def _grade_from_int(g: int) -> str:
    return {1: "1", 2: "2", 3: "3", 4: "4", 5: "5", 6: "6", 7: "1", 8: "2"}.get(g, "5")


def create_project(data: ProjectCreate) -> dict:
    """Insert a new project row; return the ProjectOut dict."""
    pid = str(uuid.uuid4())
    now = _now()
    execute(
        """INSERT INTO projects
           (id, title, grade, subject, locale, status, source_text, scenario_json, timeline_json, version, created_at, updated_at)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
        (
            pid, data.title, data.grade, data.subject, "fa-IR",
            "draft", "", "", "", 1, now, now,
        ),
    )
    project_dir(pid)
    return _project_out(pid)


def get_project(project_id: str) -> dict | None:
    row = query_one("SELECT * FROM projects WHERE id = ?", (project_id,))
    return _project_out(row["id"]) if row else None


def list_projects() -> list[dict]:
    rows = query("SELECT * FROM projects ORDER BY created_at DESC")
    return [_project_out(r["id"]) for r in rows]


def update_project(project_id: str, data: ProjectUpdate) -> dict:
    fields, params = [], []
    if data.title is not None:
        fields.append("title = ?"); params.append(data.title)
    if data.grade is not None:
        fields.append("grade = ?"); params.append(data.grade)
    if data.subject is not None:
        fields.append("subject = ?"); params.append(data.subject)
    fields.append("updated_at = ?"); params.append(_now())
    params.append(project_id)
    db.execute(f"UPDATE projects SET {', '.join(fields)} WHERE id = ?", tuple(params))
    return get_project(project_id)


def delete_project(project_id: str) -> bool:
    pdir = project_dir(project_id)
    if pdir.exists():
        shutil.rmtree(pdir)
    db.execute("DELETE FROM projects WHERE id = ?", (project_id,))
    db.execute("DELETE FROM jobs WHERE project_id = ?", (project_id,))
    return True


def _project_out(project_id: str) -> dict:
    row = query_one("SELECT * FROM projects WHERE id = ?", (project_id,))
    if row is None:
        return None
    has_content = bool((row["source_text"] or "").strip())
    has_scenario = bool((row["scenario_json"] or "").strip())
    has_timeline = bool((row["timeline_json"] or "").strip())
    approved = False
    if has_scenario:
        sc = json.loads(row["scenario_json"])
        approved = sc.get("approved", False)
    return {
        "id": row["id"],
        "title": row["title"],
        "grade": row["grade"],
        "subject": row["subject"],
        "locale": row["locale"],
        "status": row["status"],
        "version": row["version"],
        "has_content": has_content,
        "has_scenario": has_scenario,
        "scenario_approved": approved,
        "has_timeline": has_timeline,
        "created_at": row["created_at"],
        "updated_at": row["updated_at"],
    }


def init_project_storage(project_id: str) -> None:
    """Ensure dirs exist and create default source text."""
    project_dir(project_id)
    renders_dir(project_id)


def set_source_text(project_id: str, text: str) -> Path:
    path = write_source_text(project_id, text)
    execute(
        "UPDATE projects SET source_text = ?, scenario_json = NULL, timeline_json = NULL,"
        " status = ?, updated_at = ? WHERE id = ?",
        (text, "content_ready", _now(), project_id),
    )
    return path


def get_source_text(project_id: str) -> str:
    return read_source_text(project_id)


def set_scenario(project_id: str, scenario: dict) -> Path:
    """Persist the scenario JSON and mark project status."""
    path = write_json_file(project_id, "scenario.json", scenario)
    execute(
        "UPDATE projects SET status = ?, scenario_json = ?, timeline_json = NULL, updated_at = ?"
        " WHERE id = ?",
        ("scenario_pending", json.dumps(scenario, ensure_ascii=False), _now(), project_id),
    )
    return path


def get_scenario(project_id: str) -> dict | None:
    row = query_one("SELECT scenario_json FROM projects WHERE id = ?", (project_id,))
    if not row or not row["scenario_json"]:
        return None
    return json.loads(row["scenario_json"])


def set_timeline(project_id: str, timeline: dict) -> Path:
    path = write_json_file(project_id, "timeline.json", timeline)
    execute(
        "UPDATE projects SET status = ?, timeline_json = ?, updated_at = ?"
        " WHERE id = ?",
        ("timeline_ready", json.dumps(timeline, ensure_ascii=False), _now(), project_id),
    )
    return path


def get_timeline(project_id: str) -> dict | None:
    row = query_one("SELECT timeline_json FROM projects WHERE id = ?", (project_id,))
    if not row or not row["timeline_json"]:
        return None
    return json.loads(row["timeline_json"])


def set_project_status(project_id: str, status: str) -> None:
    execute(
        "UPDATE projects SET status = ?, updated_at = ? WHERE id = ?",
        (status, _now(), project_id),
    )


def add_job(project_id: str, job_type: str, fn) -> dict:
    """Enqueue a job and return the job row dict."""
    from app.services.jobs import create_job
    return create_job(project_id, job_type, fn)


def project_has_content(project_id: str) -> bool:
    return bool(get_source_text(project_id).strip())


def project_has_scenario_approved(project_id: str) -> bool:
    sc = get_scenario(project_id)
    return sc is not None and sc.get("approved", False)


def project_has_timeline(project_id: str) -> bool:
    tl = get_timeline(project_id)
    return tl is not None and len(tl.get("scenes", [])) > 0
