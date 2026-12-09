# Voice system status

## Implemented in Android

- Lists only Persian voices reported by Android's installed `TextToSpeech` engines as available. Unsupported target voices are not shown as ready.
- Can record and replay a teacher sample, and computes local signal quality indicators.
- `TeacherVoices` analyzes pitch/tempo and tunes an installed Persian TTS voice. The UI and voice description explicitly say this is delivery tuning, not voice cloning.
- Audio sample paths are app-private. Android backups are disabled for this app build.

## Implemented on the host

- `LocalTTSProvider` reports Piper availability honestly. A working configured Persian voice and host synthesis/export path have not been benchmarked or connected to final MP4 output.

## Not implemented

- No 20-voice ready catalog, no bundled hidden cloud voices, no actual voice-cloning provider, no ownership verification service, and no word-aligned pronunciation replacement workflow.
- Persian model quality and licensing are not assumed. `docs/RESEARCH.md` lists downloaded candidates; some model weights or repositories still require license review.
- Never collect provider keys in Android. Future keys belong only in backend secret configuration. The Android `DataStore` does not store an LLM API key.

## Release gate for cloning

Voice cloning requires explicit informed consent, voice ownership checks, protected storage, access control, revocation/deletion, provider deletion, usage history, and a Persian quality benchmark. Until these exist, the product must not label sample-based tuning as a cloned voice.
