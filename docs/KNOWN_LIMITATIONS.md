# Known limitations

- This update does not complete the product acceptance criteria in `App.1/APP.md`.
- Android and FastAPI are separate local products today; projects do not sync and Android does not invoke host jobs.
- Android textbook/lesson content is bundled sample data only, not a verified official edition. The sample year must not be interpreted as current.
- Android educational script planning is local deterministic logic, not an LLM agent. Host LLM generation needs a working local Ollama model.
- PDF import extracts selectable text only. OCR, page preview/range selection, image, table, diagram and formula extraction are not implemented.
- Host MP4 output now lasts for the timeline duration and moves scenes, but has no narration audio, subtitles or image generation.
- Android TTS depends on Persian voices installed on the device. The catalog of target cloud voices remains unavailable until provider integration.
- Teacher sample analysis is voice delivery tuning for installed TTS, not voice cloning. Ownership verification and deletion/audit services do not exist.
- Pronunciation override storage/editor does not yet provide word-level timestamps and localized audio regeneration.
- The Android Room schema (v1) has no explicit migration yet. The destructive fallback was removed in 1.2.1 so a future schema change fails fast instead of silently wiping projects; add a real migration before bumping the schema version.
- Backend API has no authentication, TLS, role controls or LAN authorization. Do not expose it to an untrusted network.
- The current signed release APK uses a local keystore excluded from Git; secure backup of that keystore is the maintainer's responsibility.
- Android emulator/physical device interaction and app install/playback have not been verified in this environment.
