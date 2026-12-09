from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI
from fastapi.staticfiles import StaticFiles

from app.api.routes import router
from app.core.config import settings
from app.core.db import init_db
from app.services.jobs import start_worker


@asynccontextmanager
async def lifespan(app: FastAPI):
    # Startup: create storage dirs + DB schema, start the single background worker.
    init_db()
    start_worker()
    yield


app = FastAPI(title=settings.app_name, version="0.2.0", lifespan=lifespan)
app.include_router(router, prefix=settings.api_prefix)

# Serve rendered MP4s (and project artifacts) to the Android client over LAN.
media_root = settings.data_dir
media_root.mkdir(parents=True, exist_ok=True)
app.mount("/media", StaticFiles(directory=str(media_root)), name="media")


@app.get("/health")
async def health():
    return {"status": "ok", "service": "darsstudio-local-host", "version": "0.2.0"}
