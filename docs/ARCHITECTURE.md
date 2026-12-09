# Architecture

This is a local-first monorepo with two independently runnable parts. The Android application is named DarsNegar AI (`ir.darsnegar.ai`); the FastAPI project directory is still named DarsStudio for continuity with the original foundation.

```text
Android / Jetpack Compose / Room / DataStore
  ├─ offline sample catalog and teacher projects
  ├─ educational scene planning and Persian UI
  ├─ Android TTS + recording + local MP4 export
  └─ optional local-host connection (API implementation remains partial)

Windows local host / FastAPI / SQLite / filesystem
  ├─ project, content, scenario, timeline, and job APIs
  ├─ Ollama adapter (honest unavailable state)
  ├─ selectable-text PDF extraction (scanned PDF OCR unavailable)
  └─ Pillow + FFmpeg motion-graphic renderer
```

## Boundaries

- Android storage and the local host database are currently separate stores. There is no account, synchronization, or automatic transfer between them yet.
- The Android app can work offline. The host can run local Ollama if installed and configured; no cloud fallback is implicit.
- Rendering code consumes a structured timeline, not LLM output directly. The teacher must approve scenarios before backend timeline creation.
- Voice samples stay in app-private storage. The Android `TeacherVoices` feature measures the sample and tunes an installed Persian system voice; it is not generative voice cloning.
- Large media files live outside structured metadata. User data, media, signing material, local configuration, and build outputs are ignored by Git.

## Design principles

1. Keep provider adapters replaceable.
2. Keep timeline edits non-destructive and preserve source text separately from explanations.
3. Identify generated, teacher-authored, sample, and official material distinctly.
4. Do not report a provider, textbook edition, voice, OCR result, or export as ready unless it was actually verified.
5. See `MASTER_PROJECT_SPEC.md`, `API_SPECIFICATION.md`, `DATABASE_SCHEMA.md`, and `SECURITY_AND_PRIVACY.md` for current status and limitations.
