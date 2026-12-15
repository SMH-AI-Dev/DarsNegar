# Changelog

## 1.2.1 — 2026-12-15

- Audit fixes (see `docs/AUDIT_AND_SUGGESTIONS.md`): duplicate `edited()`/`scaledScenes()` declarations, `VideoExporter` compile/scope error and lost temp-dir cleanup, OFL.txt breaking the resource merger, thumbnail file leaks, dead duplicate `MainActivity`.
- Backend: `/media` now serves only rendered MP4s instead of the whole data directory.
- Added Gradle Wrapper 8.11.1 (AGP 8.10-compatible) and `ModelsTest` unit tests; removed stray `backend/tt.png` and leftover `.rej` file.
- Verified: backend `pytest` (10 passed), Android unit tests, signed release APK build + `apksigner verify`. App version 1.2.1 (versionCode 4).

## 1.2.0 — 2026-12-10

- Ported the DarsNegar Compose application from the sibling `App.1` source project into the main Android project.
- Added diagram visual type/rendering and fixed Android compilation issues in Persian normalization and onboarding dropdown.
- Disabled Android automatic backups for local voice samples and removed unused client-side API-key persistence.
- Added validated PDF text extraction to the local host and clearer handling for scanned PDFs.
- Fixed host scene timing and added subtle per-scene zoom/pan/fade motion plus content-seeded visual variation.
- Added research/architecture/API/data/voice/rendering/education/testing documentation and backend/render/Android unit tests.
- Updated Android app version to 1.2.0 (versionCode 3).
- Verified Android unit tests and signed release APK build with Gradle 9.9.3; verified APK signature.
- Included the Vazirmatn font's SIL Open Font License text alongside bundled font files.

## 1.1.0 — imported foundation

- Existing local Android Compose app, sample catalog, local project editor, recording and TTS capabilities from `App.1`.
