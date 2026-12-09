"""Async job runner: jobs are persisted in SQLite and executed on a single
background worker thread (one inference/render slot, per architecture doc)."""
from __future__ import annotations

import json
import queue
import threading
import traceback
import uuid
from datetime import datetime, timezone

from app.core import db

_queue: "queue.Queue[str]" = queue.Queue()
_worker_started = False
_worker_lock = threading.Lock()


def _now() -> str:
    return datetime.now(timezone.utc).isoformat()


def start_worker() -> None:
    """Start the single background worker thread (idempotent)."""
    global _worker_started
    with _worker_lock:
        if _worker_started:
            return
        _worker_started = True
        thread = threading.Thread(target=_run_loop, name="darsstudio-worker", daemon=True)
        thread.start()


def create_job(project_id: str, job_type: str, fn) -> dict:
    """Persist a job as pending, enqueue it, return the job row as dict."""
    job_id = str(uuid.uuid4())
    now = _now()
    db.execute(
        "INSERT INTO jobs (id, project_id, type, status, progress, message, created_at, updated_at)"
        " VALUES (?, ?, ?, 'pending', 0.0, 'در صف اجرا', ?, ?)",
        (job_id, project_id, job_type, now, now),
    )
    # stash the callable out-of-band (not in DB) BEFORE enqueueing, so the
    # worker can never pop the job before its handler is registered.
    _handlers[job_id] = fn
    _queue.put(job_id)
    row = db.query_one("SELECT * FROM jobs WHERE id = ?", (job_id,))
    return row_to_dict(row)


_handlers: dict[str, object] = {}


def update_job(job_id: str, *, status: str | None = None, progress: float | None = None,
               message: str | None = None, result: dict | None = None, error: str | None = None) -> None:
    fields, params = [], []
    if status is not None:
        fields.append("status = ?"); params.append(status)
    if progress is not None:
        fields.append("progress = ?"); params.append(max(0.0, min(1.0, progress)))
    if message is not None:
        fields.append("message = ?"); params.append(message)
    if result is not None:
        fields.append("result_json = ?"); params.append(json.dumps(result, ensure_ascii=False))
    if error is not None:
        fields.append("error = ?"); params.append(error)
    fields.append("updated_at = ?"); params.append(_now())
    params.append(job_id)
    db.execute(f"UPDATE jobs SET {', '.join(fields)} WHERE id = ?", tuple(params))


def get_job(job_id: str) -> dict | None:
    row = db.query_one("SELECT * FROM jobs WHERE id = ?", (job_id,))
    return row_to_dict(row) if row else None


def list_jobs(project_id: str) -> list[dict]:
    rows = db.query("SELECT * FROM jobs WHERE project_id = ? ORDER BY created_at DESC", (project_id,))
    return [row_to_dict(r) for r in rows]


def row_to_dict(row) -> dict:
    d = dict(row)
    if d.get("result_json"):
        try:
            d["result"] = json.loads(d["result_json"])
        except json.JSONDecodeError:
            d["result"] = None
    else:
        d["result"] = None
    d.pop("result_json", None)
    return d


def _run_loop() -> None:
    while True:
        job_id = _queue.get()
        fn = _handlers.pop(job_id, None)
        row = db.query_one("SELECT * FROM jobs WHERE id = ?", (job_id,))
        if row is None or fn is None:
            _queue.task_done()
            continue
        update_job(job_id, status="running", message="در حال اجرا...")
        try:
            fn(job_id)
            update_job(job_id, status="done", progress=1.0, message="انجام شد")
        except Exception as exc:  # noqa: BLE001 - job errors must be captured, never crash worker
            update_job(job_id, status="failed", error=f"{exc}", message="خطا در اجرا")
            traceback.print_exc()
        finally:
            _queue.task_done()
