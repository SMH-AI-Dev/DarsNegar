# Testing and acceptance plan

Run the checks from their project folders:

```powershell
cd backend
.\.venv\Scripts\python.exe -m pytest -q
cd ..\android
gradle testDebugUnitTest
gradle assembleDebug
```

## Covered in this update

- FastAPI health/runtime and project lifecycle.
- PDF import accepts selectable text, stores it as source content, and rejects spoofed non-PDF files.
- FFmpeg host renderer respects scene durations and produces a playable MP4 with a frame-level motion filter.
- Persian character/digit normalization and repeated-lesson variation profile behavior on Android.
- Android debug APK compiles.

## Still required

- Emulator/device walkthrough of onboarding, project creation, recording permission, audio playback, editing, export and MP4 playback.
- Arabic/Persian PDF extraction/OCR test corpus, scanned documents, tables, diagrams and mathematical formulas.
- Ollama offline/error/retry tests and real Persian script accuracy review.
- Android TTS matrix across devices and offline/network engines; actual voice quality listening benchmark.
- Voice sample consent, file deletion, access control and privacy verification.
- Timeline undo/redo, localized edit/export, synchronization and recovery tests.
- Black frame, text overflow, audio/video sync, aspect ratio, AAC and long-render stress validation.
- Signed release APK verification and install/upgrade test.

Do not call the full product complete until the end-to-end criteria in `APP.md` have been exercised on a real Android device and a configured local host.
