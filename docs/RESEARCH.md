# Research and reference review

Research snapshot: 2026-12-10. The ten source trees below were already downloaded into `App.1/references/open-source-apps/` and inspected as design/implementation references. They are not bundled into the product and their code was not copied into DarsNegar. Check the repository and model licenses again before any future integration; code, model weights, datasets, fonts, and media can have different terms.

| Project | Observed focus | License found in downloaded tree | DarsNegar takeaway |
|---|---|---|---|
| [Motionity](https://github.com/alyssaxuu/motionity) | Browser motion-graphics editor; keyframes, masks, filters, asset placement | MIT | Keep scenes structured and let motion be edited independently from narration. |
| [HyperFrames](https://github.com/heygen-com/hyperframes) | HTML/CSS based programmable video scenes and rendering workflow | Apache-2.0 | Treat scene composition as data-driven and renderable outside the UI. |
| [VANTA](https://github.com/itsjwill/vanta) | Aggregated AI video workflow covering voice, captions, images and editing | MIT in repository; dependencies/models have separate terms | Use modular provider adapters; do not assume the umbrella license covers models or third-party code. |
| [tiny-ava](https://github.com/mallahyari/tiny-ava) | Compact Persian/English TTS with multiple distinct voices and offline deployment | Apache-2.0 in source tree; model assets need separate review | Candidate for a Persian TTS benchmark; not integrated and not yet quality-tested for this app. |
| [Manim Community](https://github.com/ManimCommunity/manim) | Code-driven explanatory math animation | MIT (including community license file) | Build concept-specific math diagrams rather than relying on decorative slides. |
| [Shotcut](https://github.com/mltframework/shotcut) | Multitrack video editor, filters and compositing | GPL terms in `COPYING`; no `LICENSE` file at repository root | Learn timeline/editing patterns; do not embed Shotcut source into this Android app. |
| [OpenMotion](https://github.com/nexu-io/openmotion) | AI-assisted motion editing and editable timeline | Apache-2.0 | Preserve editable scene/timeline data and make export a separate operation. |
| [پارسی‌گو / Persian TTS](https://github.com/nimaone/persian-tts) | Persian TTS and voice-reference cloning demo | No repository license file found | Do not redistribute or depend on it until the source/model license and voice consent flow are verified. |
| [MOSS-TTS-Nano](https://github.com/OpenMOSS/MOSS-TTS-Nano) | Lightweight TTS inference, including ONNX runtime paths | Apache-2.0 source license; verify model card/weights separately | Candidate provider adapter only after Persian quality and model terms are benchmarked. |
| [Pireel](https://github.com/pireel/pireel) | AI-assisted editor with canvas, timeline, transcript, captions, export | AGPL-3.0 | Useful editor capability reference; network use and distribution require AGPL review before reuse. |

## Product decisions from the review

- The Android project includes its own offline Compose editor, scene renderer, project store, audio recorder, device TTS adapter and MP4 exporter. We ported that source from the sibling `App.1` project into `android/` and retained the honest distinction between sample voices and voices actually available on a device.
- The FastAPI host remains the replaceable local AI/render service. Cloud use stays opt-in; no provider credential is stored in the Android app.
- Persian TTS quality is not inferred from a README. No downloaded model is advertised as available until it has passed a Persian benchmark on the target host.
- The bundled catalog is explicitly sample content (`verified=false`). The official textbook site did not yield a verifiable current catalog through this research pass, so the app must not label this sample catalog official or current.
- Source downloads remain under `App.1/references/` and are excluded from the product Git history. Third-party notices and licenses must accompany any future code/assets/model integration.
