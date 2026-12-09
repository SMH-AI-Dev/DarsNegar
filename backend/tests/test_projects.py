import time

import pytest
from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health():
    r = client.get("/health")
    assert r.status_code == 200
    assert r.json()["status"] == "ok"


def test_runtime_is_local_first():
    body = client.get("/api/v1/runtime/status").json()
    assert body["mode"] == "local-first"
    assert body["cloud_providers_enabled"] is False
    assert "ollama" in body["providers"]
    assert "tts" in body["providers"]


def _create_project() -> str:
    r = client.post("/api/v1/projects", json={
        "title": "درس کسرها - پایه پنجم",
        "grade": "5",
        "subject": "ریاضی",
    })
    assert r.status_code == 201, r.text
    return r.json()["id"]


def test_project_crud():
    pid = _create_project()
    # list
    items = client.get("/api/v1/projects").json()["items"]
    assert any(p["id"] == pid for p in items)
    # get
    p = client.get(f"/api/v1/projects/{pid}").json()
    assert p["title"] == "درس کسرها - پایه پنجم"
    assert p["has_content"] is False
    # patch
    p2 = client.patch(f"/api/v1/projects/{pid}",
                      json={"subject": "ریاضی - فصل کسر"}).json()
    assert p2["subject"] == "ریاضی - فصل کسر"
    # 404
    assert client.get("/api/v1/projects/nonexistent").status_code == 404
    # delete
    assert client.delete(f"/api/v1/projects/{pid}").json()["deleted"] is True


def test_content_and_scenario_flow():
    pid = _create_project()
    text = "کسر یعنی تقسیم یک whole به چند قسمت مساوی. например ۱/۲ یعنی یک قسمت از دو قسمت."
    r = client.put(f"/api/v1/projects/{pid}/content", json={"text": text})
    assert r.status_code == 200
    # content requires no LLM
    c = client.get(f"/api/v1/projects/{pid}/content").json()
    assert "کسر" in c["text"]
    # scenario generate enqueues a job
    r = client.post(f"/api/v1/projects/{pid}/scenario/generate")
    assert r.status_code == 200
    job_id = r.json()["job"]["id"]
    # poll the job (Ollama may be available in this env)
    job = client.get(f"/api/v1/jobs/{job_id}").json()
    assert job["status"] in ("pending", "running", "done", "failed")
    if job["status"] == "failed":
        # honest failure is acceptable when no model is reachable
        assert job["error"]
    else:
        for _ in range(60):
            job = client.get(f"/api/v1/jobs/{job_id}").json()
            if job["status"] in ("done", "failed"):
                break
            time.sleep(1)
        if job["status"] == "done":
            sc = client.get(f"/api/v1/projects/{pid}/scenario").json()
            assert len(sc["scenes"]) >= 1
            # approve -> timeline built
            r = client.put(f"/api/v1/projects/{pid}/scenario", json={
                "title": sc["title"], "scenes": sc["scenes"], "approved": True})
            assert r.status_code == 200
            tl = client.get(f"/api/v1/projects/{pid}/timeline").json()
            assert tl["schema_version"] == "1.0"
            assert tl["locale"] == "fa-IR"
            assert len(tl["scenes"]) == len(sc["scenes"])
            assert len(tl["tracks"]) == 4
    client.delete(f"/api/v1/projects/{pid}")


def test_render_requires_timeline():
    pid = _create_project()
    r = client.post(f"/api/v1/projects/{pid}/render")
    assert r.status_code == 400
    client.delete(f"/api/v1/projects/{pid}")
