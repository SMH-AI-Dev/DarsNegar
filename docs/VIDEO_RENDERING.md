# Video rendering

## Android exporter

The offline app uses a deterministic Canvas scene renderer shared by Compose previews and the MP4 exporter. It supports concept-specific scene types (fractions, ratios, eye, number line, steps, vocabulary, summary and diagrams), animation styles, captions, transitions, optional synthesized Android TTS, music, and landscape/portrait/square export settings. Projects remain editable in Room separately from rendered MP4 files.

`VariationEngine` creates a seed-based variation profile for opening, lesson section order, scene styles, transitions and closing. It avoids the preceding signature when the caller provides one. This does not mathematically guarantee that all historical videos will be unique after the finite style pool is exhausted; a long-term uniqueness ledger is not implemented.

## Host renderer

The FastAPI renderer draws Persian-aware scene frames using Pillow, shapes text with `arabic_reshaper` + `python-bidi`, and encodes MP4 with the FFmpeg binary from `imageio-ffmpeg`. Each scene receives its timeline duration and a subtle scene-specific zoom/pan/fade. The previous one-frame-per-scene duration bug is fixed.

## Limits

- Host render currently has no narration audio, AAC mux, subtitles track, image-generation provider, 3D engine, renderer cancellation, or automatic black-frame/text-overflow QA.
- Android local MP4 export is separate from host FFmpeg export; Android-host synchronization is not implemented.
- Video variation improves structural and visual differences; it cannot guarantee unique factual content if source content is identical. Scenario facts must remain grounded in provided source and reviewed by the teacher.
- No official book pages or copyrighted media are bundled.
