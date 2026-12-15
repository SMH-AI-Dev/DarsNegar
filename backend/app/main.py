from contextlib import asynccontextmanager
import re
from pathlib import Path

from fastapi import FastAPI, HTTPException
from starlette.types import Scope
from fastapi.staticfiles import StaticFiles

from app.api.routes import router
from app.core.config import settings
from app.core.db import init_db
from app.services.jobs import start_worker

_UUID_RE = re.compile(r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")


class RenderExports(StaticFiles):
    """Serve only rendered MP4s under /media/projects/<uuid>/renders/<file>.mp4.

    The data directory also holds source text, scenario/timeline JSON and the
    SQLite DB; those must not be exposed as static files on the LAN.
    """

    async def get_response(self, path: str, scope: Scope):
        parts = Path(path).parts
        if (
            len(parts) != 4
            or parts[0] != "projects"
            or not _UUID_RE.fullmatch(parts[1])
            or parts[2] != "renders"
            or not parts[3].endswith(".mp4")
            or "/" in parts[3]
            or "\\" in parts[3]
            or parts[3] in (".", "..")
        ):
            raise HTTPException(404, "Not found")
        root = Path(self.directory).resolve()
        target = (root.joinpath(*parts)).resolve()
        if root not in target.parents:
            raise HTTPException(404, "Not found")
        return await super().get_response(path, scope)


@asynccontextmanager
async def lifespan(app: FastAPI):
    # Startup: create storage dirs + DB schema, start the single background worker.
    init_db()
    start_worker()
    yield


app = FastAPI(title=settings.app_name, version="0.2.0", lifespan=lifespan)
app.include_router(router, prefix=settings.api_prefix)

# Serve rendered MP4s (only) to the Android client over LAN.
media_root = settings.data_dir
media_root.mkdir(parents=True, exist_ok=True)
app.mount("/media", RenderExports(directory=str(media_root)), name="media")


@app.get("/health")
async def health():
    return {"status": "ok", "service": "darsstudio-local-host", "version": "0.2.0"}
