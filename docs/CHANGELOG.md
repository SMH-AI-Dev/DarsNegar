# Changelog

## 1.4.0 — 2026-12-15

- **Signing fix (upgrade installs):** 1.2.1 was signed with a newly generated key because the original release keystore was not located at the time, so Android refused to install it over 1.2.0/1.3.0 ("current version must be deleted"). 1.4.0 is signed again with the original DarsNegar release key (same certificate as 1.2.0 and the sibling 1.3.0 build) and versionCode 5, so it installs over those versions directly. Anyone who installed 1.2.1 must uninstall that one build once.
- Create flow: new "from my text" mode — the teacher pastes/writes lesson text and it becomes verbatim, editable scenes; the wizard also now starts prefilled when coming from a lesson in the library, and validates the selected textbook parts.
- Every build now uses a fresh variation seed (and avoids the previous signature), plus a "🎲 تنوع تازه بساز" action in the editor that re-rolls per-scene style/transition/visual while preserving edited texts. Per-scene styles and transitions are now actually rendered (fade/slide/zoom/wipe/rotate/blur in preview and MP4), with style-specific background decoration.
- Voices: teacher voice profiles built from a recorded sample are now selectable in the create wizard and editor and are synthesised through the device Persian TTS with the sample's pitch/tempo (honest labelling: delivery tuning, not full voice cloning). The 10F+10M cloud catalogue remains listed but unavailable until a provider is connected.
- Pronunciation: besides text respelling, the teacher can now record the correct sentence; that recording replaces the synthesised narration of that scene in the rendered video (playback/delete supported).
- UI: 5-tab bottom bar (Guide/About/Settings/Assets moved to Home quick actions), animated screen transitions, a direct "from my text" entry on Home, fixed the unreachable grade picker in onboarding, and fixed the empty library (catalog grades are Persian words like «پنجم» while the profile stores an Int).
- Updated: `docs/AUDIT_AND_SUGGESTIONS.md`.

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
