# Local host API

Base path: `/api/v1`. The FastAPI application also exposes `/health`, OpenAPI at `/docs`, and generated media under `/media/`.

| Method | Path | Purpose |
|---|---|---|
| GET | `/runtime/status` | Report actual local Ollama, TTS and render availability/configuration. |
| GET/POST | `/projects` | List or create host-side projects. |
| GET/PATCH/DELETE | `/projects/{id}` | Read, update, or delete one host-side project. |
| GET/PUT | `/projects/{id}/content` | Read or replace teacher-provided text. |
| POST | `/projects/{id}/content/pdf` | Extract selectable PDF text (30 MB and 300-page limits); scan-only files return 422 until OCR exists. |
| POST/GET/PUT | `/projects/{id}/scenario` | Enqueue generation, read scenario, and save teacher-approved scenario. |
| GET | `/projects/{id}/timeline` | Read generated timeline. |
| POST | `/projects/{id}/render` | Enqueue MP4 rendering after approval/timeline creation. |
| GET | `/jobs/{id}` | Read asynchronous job state. |
| GET | `/projects/{id}/jobs` | List project jobs. |
| GET | `/projects/{id}/render/latest` | Get latest MP4 metadata and media URL. |
| GET | `/projects/{id}/export` | Download editable timeline JSON. |

Scenario generation and rendering return job records; callers should poll job state and display real `failed` states. `runtime/status` does not promise a provider that is not configured. The Android client does not yet call these routes; the Android and server project databases remain separate.
