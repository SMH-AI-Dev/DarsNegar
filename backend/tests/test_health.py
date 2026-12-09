from fastapi.testclient import TestClient
from app.main import app
client = TestClient(app)

def test_health():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"

def test_runtime_is_local_first():
    body = client.get("/api/v1/runtime/status").json()
    assert body["mode"] == "local-first"
    assert body["cloud_providers_enabled"] is False
