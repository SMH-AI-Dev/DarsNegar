"""Single-host SQLite metadata store (stdlib sqlite3, thread-safe wrapper)."""
from __future__ import annotations

import sqlite3
import threading
from contextlib import contextmanager
from pathlib import Path

from app.core.config import settings

_lock = threading.RLock()
_conn: sqlite3.Connection | None = None

SCHEMA = """
CREATE TABLE IF NOT EXISTS projects (
    id            TEXT PRIMARY KEY,
    title         TEXT NOT NULL,
    grade         TEXT NOT NULL DEFAULT '5',
    subject       TEXT NOT NULL DEFAULT '',
    locale        TEXT NOT NULL DEFAULT 'fa-IR',
    status        TEXT NOT NULL DEFAULT 'draft',
    source_text   TEXT NOT NULL DEFAULT '',
    scenario_json TEXT,
    timeline_json TEXT,
    version       INTEGER NOT NULL DEFAULT 1,
    created_at    TEXT NOT NULL,
    updated_at    TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS jobs (
    id          TEXT PRIMARY KEY,
    project_id  TEXT NOT NULL,
    type        TEXT NOT NULL,
    status      TEXT NOT NULL DEFAULT 'pending',
    progress    REAL NOT NULL DEFAULT 0.0,
    message     TEXT NOT NULL DEFAULT '',
    result_json TEXT,
    error       TEXT,
    created_at  TEXT NOT NULL,
    updated_at  TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_jobs_project ON jobs(project_id);
"""


def init_db() -> None:
    settings.data_dir.mkdir(parents=True, exist_ok=True)
    settings.projects_dir.mkdir(parents=True, exist_ok=True)
    with _lock:
        conn = _get_conn()
        conn.executescript(SCHEMA)
        conn.commit()


_schema_ready = False


def _get_conn() -> sqlite3.Connection:
    global _conn, _schema_ready
    if _conn is None:
        settings.data_dir.mkdir(parents=True, exist_ok=True)
        settings.projects_dir.mkdir(parents=True, exist_ok=True)
        _conn = sqlite3.connect(str(settings.database_path), check_same_thread=False)
        _conn.row_factory = sqlite3.Row
        _conn.execute("PRAGMA journal_mode=WAL")
        _conn.execute("PRAGMA foreign_keys=ON")
    if not _schema_ready:
        _conn.executescript(SCHEMA)
        _conn.commit()
        _schema_ready = True
    return _conn


@contextmanager
def transaction():
    """Yield a connection guarded by a lock; commit on success, rollback on error."""
    with _lock:
        conn = _get_conn()
        try:
            yield conn
            conn.commit()
        except Exception:
            conn.rollback()
            raise


def query(sql: str, params: tuple = ()) -> list[sqlite3.Row]:
    with _lock:
        return _get_conn().execute(sql, params).fetchall()


def query_one(sql: str, params: tuple = ()) -> sqlite3.Row | None:
    with _lock:
        return _get_conn().execute(sql, params).fetchone()


def execute(sql: str, params: tuple = ()) -> sqlite3.Cursor:
    with _lock:
        conn = _get_conn()
        cur = conn.execute(sql, params)
        conn.commit()
        return cur
