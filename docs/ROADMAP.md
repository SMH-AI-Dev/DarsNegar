# Roadmap and implementation status

## Current update — Android foundation + host vertical slice

- [x] Read `APP.md` and preserve its acceptance criteria.
- [x] Port the richer Android Compose app, sample catalog/assets, local Room models, scene editor/renderer, recorder and local TTS/exporter into the main `DarsStudio/android` project.
- [x] Correct Android build blockers in Persian normalization, diagram scene and onboarding dropdown.
- [x] Turn off Android backup for private voice samples and remove the unused client-side LLM API-key storage.
- [x] Add host selectable-text PDF import with size/page/type validation and explicit scan-only error.
- [x] Fix host video output duration and add per-scene motion/visual variation.
- [x] Create research, architecture, database, API, voice, rendering, education and testing documents.
- [ ] Connect Android to the configurable host API and unify project storage.
- [ ] Replace Android Room destructive migration fallback with explicit migrations.
- [ ] Add release signing and installation verification.

## Next stages

1. **Official textbook catalog:** verify the current academic year, import only permitted official metadata, version editions and preserve source/license details.
2. **Android ↔ host integration:** configure server URL, health check, authentication, project/content upload, job polling, scenario review, render download and recovery.
3. **Document processing:** PDF preview/page selection, OCR for scans, image/table/diagram extraction, source annotations and teacher correction.
4. **Educational LLM:** connect Android through FastAPI to a local LLM; add structured objectives/misconceptions/quiz, fact checks and grounded Persian output.
5. **Persian voice benchmark:** benchmark candidates on a Persian sentence set; choose real provider options and store honest capabilities/availability.
6. **Voice privacy and correction:** consent/ownership lifecycle, protected sample management, word alignment, localized audio replacement, undo and audit history.
7. **Timeline and render:** multitrack editor, audio mixing, AAC, subtitles, output presets, preview/cancel, QA checks and partial regeneration.
8. **Production readiness:** migrations, authentication, device matrix, release signing, install/upgrade, deletion, security review, and documented deployment.
