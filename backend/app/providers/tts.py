"""Persian TTS port. Reports the REAL availability of a local TTS engine.
Per project principle #1, this never fabricates a 'ready' state."""
from __future__ import annotations

import shutil


class LocalTTSProvider:
    """Checks for a local Persian-capable TTS engine (piper with a Persian voice).
    Stage 1/2: no engine is benchmarked yet, so status is reported honestly."""

    def __init__(self, voice_dir: str = ""):
        self.voice_dir = voice_dir

    def status(self) -> dict:
        piper = shutil.which("piper")
        if not piper:
            return {
                "state": "unavailable",
                "engine": None,
                "detail": "No local TTS engine found (piper not on PATH). "
                          "Persian TTS benchmark is scheduled for Stage 4; "
                          "videos render with on-screen text until then.",
            }
        return {
            "state": "unavailable",
            "engine": "piper",
            "piper_path": piper,
            "voice_dir": self.voice_dir or None,
            "detail": "piper found, but no benchmarked Persian voice model is registered yet.",
        }
