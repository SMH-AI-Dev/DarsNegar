from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def _minimal_pdf_with_text(text: str) -> bytes:
    """Build a small valid PDF using a built-in font (no fixture package needed)."""
    stream = f"BT /F1 12 Tf 20 80 Td ({text}) Tj ET".encode("ascii")
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 144] "
        b"/Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
        b"<< /Length " + str(len(stream)).encode() + b" >>\nstream\n" + stream + b"\nendstream",
    ]
    pdf = bytearray(b"%PDF-1.4\n")
    offsets = [0]
    for index, obj in enumerate(objects, start=1):
        offsets.append(len(pdf))
        pdf.extend(f"{index} 0 obj\n".encode() + obj + b"\nendobj\n")
    xref_offset = len(pdf)
    pdf.extend(f"xref\n0 {len(offsets)}\n".encode())
    pdf.extend(b"0000000000 65535 f \n")
    for offset in offsets[1:]:
        pdf.extend(f"{offset:010d} 00000 n \n".encode())
    pdf.extend(
        f"trailer\n<< /Size {len(offsets)} /Root 1 0 R >>\n"
        f"startxref\n{xref_offset}\n%%EOF\n".encode()
    )
    return bytes(pdf)


def _create_project() -> str:
    response = client.post("/api/v1/projects", json={"title": "PDF test", "grade": "5"})
    assert response.status_code == 201
    return response.json()["id"]


def test_import_pdf_extracts_selectable_text():
    project_id = _create_project()
    response = client.post(
        f"/api/v1/projects/{project_id}/content/pdf",
        files={"file": ("lesson.pdf", _minimal_pdf_with_text("Hello DarsStudio"), "application/pdf")},
    )
    assert response.status_code == 200, response.text
    assert response.json()["pages"] == 1
    assert "Hello DarsStudio" in response.json()["text"]
    assert "Hello DarsStudio" in client.get(f"/api/v1/projects/{project_id}/content").json()["text"]
    client.delete(f"/api/v1/projects/{project_id}")


def test_import_pdf_rejects_spoofed_file():
    project_id = _create_project()
    response = client.post(
        f"/api/v1/projects/{project_id}/content/pdf",
        files={"file": ("fake.pdf", b"not really a PDF", "application/pdf")},
    )
    assert response.status_code == 415
    client.delete(f"/api/v1/projects/{project_id}")
