# DarsNegar v1.2.1 — Release Notes

Android `1.2.1` (versionCode 4) · minSdk 26 · targetSdk 35

## Files

- `DarsNegar-v1.2.1-release.apk` — signed release APK (16,118,410 bytes)
  - SHA-256: `54A44DD5AE4097E871B688268A6526F8475DD2ABF35E9AE02643845F1B24B202`
  - Signature verified with `apksigner verify` (APK Signature Scheme v2, 1 signer)
- `DarsNegar-v1.2.1-debug.apk` — debug APK, for testing only (do not distribute as release)

## Bug fixes

- Android: removed duplicate `edited()`/`scaledScenes()` declarations that broke compilation; added unit tests.
- Android: fixed `VideoExporter` scope error, restored temp-dir cleanup, fixed muxer track selection, and stopped leaking thumbnail files.
- Android: moved `OFL.txt` out of `res/font/` (broke the resource merger); removed a dead duplicate `MainActivity`; added the Gradle Wrapper (8.11.1) so the build is reproducible without a global Gradle install.
- Backend: `/media` now serves only rendered MP4s (`projects/<uuid>/renders/*.mp4`) instead of the whole data directory; removed an unreferenced stray PNG and a leftover `.rej` patch file.
- Full list: `docs/AUDIT_AND_SUGGESTIONS.md`.

## Verification

- Backend: `pytest -q` — 10 passed.
- Android: `gradlew testDebugUnitTest assembleDebug assembleRelease` — successful; `apksigner verify` — OK.
- Not done in this environment: install/playback on a physical device or emulator.

## Publishing (maintainer)

The release APK is signed with a local keystore (`android/darsnegar-release.jks`,
gitignored, password in `android/signing.properties`).
Back both up securely — without them, future signed updates cannot be installed
over this release. Never commit them.

```powershell
gh release create v1.2.1 releases/DarsNegar-v1.2.1-release.apk releases/DarsNegar-v1.2.1-debug.apk `
  --title "DarsNegar v1.2.1" --notes-file releases/RELEASE_NOTES_v1.2.1.md
```
