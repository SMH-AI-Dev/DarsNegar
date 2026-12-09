from pathlib import Path
from pydantic_settings import BaseSettings, SettingsConfigDict

BACKEND_ROOT = Path(__file__).resolve().parents[2]

# Candidate system fonts that contain Persian/Arabic glyphs (Windows).
FONT_CANDIDATES = [
    Path("C:/Windows/Fonts/tahoma.ttf"),
    Path("C:/Windows/Fonts/segoeui.ttf"),
    Path("C:/Windows/Fonts/arial.ttf"),
]


def _find_font() -> str | None:
    for candidate in FONT_CANDIDATES:
        if candidate.exists():
            return str(candidate)
    return None


class Settings(BaseSettings):
    app_name: str = "DarsStudio AI Local Host"
    api_prefix: str = "/api/v1"
    ollama_base_url: str = "http://127.0.0.1:11434"
    ollama_model: str = ""
    allow_cloud_providers: bool = False

    # Local storage (single-host SQLite + filesystem adapter).
    data_dir: Path = BACKEND_ROOT / "data"

    # Renderer settings (motion-graphics renderer: PIL frames + bundled ffmpeg).
    render_width: int = 1280
    render_height: int = 720
    render_fps: int = 24
    render_font_path: str = _find_font() or ""

    # LLM generation: keep context small on CPU-only hosts (one inference slot).
    llm_num_ctx: int = 4096
    llm_temperature: float = 0.2
    llm_timeout_sec: float = 600.0

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    @property
    def database_path(self) -> Path:
        return self.data_dir / "darsstudio.db"

    @property
    def projects_dir(self) -> Path:
        return self.data_dir / "projects"


settings = Settings()
