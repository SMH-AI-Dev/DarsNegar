# DarsNegar v1.4.0 — Release Notes

Android `1.4.0` (versionCode 5) · minSdk 26 · targetSdk 35

> **Upgrading:** this build is signed with the original DarsNegar release key
> (same certificate as 1.2.0 / 1.3.0), so it installs directly over those
> versions. v1.2.1 was mistakenly signed with a different, newly generated
> key; if you installed v1.2.1, uninstall that build once, then install this
> one — future updates will install normally.

## Files

- `DarsNegar-v1.4.0-release.apk` — signed release APK (16,151,182 bytes)
  - SHA-256: `4EFE61B599B89EE5267263E52413ABE4AA8F65EC5BB4984FE88DE420CE186382`
  - Signer certificate SHA-256: `076984d6e3b8457632b71dad7855bca8c5d7ce89ddc43d5f11fefd60bac26819` (original release key)
  - Verified with `apksigner verify --print-certs`
- `DarsNegar-v1.4.0-debug.apk` — debug APK, for testing only

## What's new / fixed

- **Install-over fix:** signed with the original release key again (see above).
- **Create from your own text:** new "از متن من" mode in the wizard and on Home — paste/write lesson text, it becomes verbatim editable scenes (one scene per paragraph). The wizard also starts prefilled when opened from a library lesson, and validates the selected textbook parts.
- **A different video every time:** every build uses a fresh variation seed and avoids the previous signature; the editor has a "🎲 تنوع تازه بساز" button that re-rolls motion/style/transitions while keeping your edited texts. Per-scene styles and fade/slide/zoom/wipe/rotate/blur transitions are now actually rendered in preview and MP4, with style-specific decoration.
- **Teacher voice usable:** a profile recorded in Voice Studio (pitch/tempo analysed from your sample) can now be selected in the wizard/editor, previewed, and set as default. It is delivery tuning on the device Persian TTS — not full voice cloning. The 10 female + 10 male cloud catalogue remains unavailable until a speech provider is connected; only voices actually installed on the device can be played.
- **Pronunciation by recording:** in the editor's تلفظ tab, record the correct sentence with your own voice; that recording replaces the synthesised narration of that scene in the rendered video (with playback/delete). Text respelling still works for synthesised speech.
- **UI:** 5-tab bottom bar (Guide/About/Settings/Assets moved to Home), animated screen transitions, fixed onboarding grade picker, fixed empty library (grade word vs. number mismatch), and approval no longer auto-starts rendering.

## Verification

- Backend: `pytest -q` — 10 passed.
- Android: `gradlew testDebugUnitTest assembleRelease` — successful; `apksigner verify` — OK (original certificate, versionCode 5).
- Not done in this environment: install/playback on a physical device or emulator.
