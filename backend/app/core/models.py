"""Pydantic request/response models for the DarsStudio local API."""
from __future__ import annotations

from typing import Any, Literal, Optional

from pydantic import BaseModel, Field


class ProjectCreate(BaseModel):
    title: str = Field(min_length=1, max_length=200)
    grade: str = Field(default="5", max_length=20)
    subject: str = Field(default="", max_length=100)


class ProjectUpdate(BaseModel):
    title: Optional[str] = Field(default=None, min_length=1, max_length=200)
    grade: Optional[str] = Field(default=None, max_length=20)
    subject: Optional[str] = Field(default=None, max_length=100)


class ContentImport(BaseModel):
    """Direct text import (typed/pasted lesson text)."""
    text: str = Field(min_length=1)


class ScenarioScene(BaseModel):
    scene_index: int = Field(ge=0)
    duration_ms: int = Field(ge=1000, le=120000)
    title: str = ""
    narration_text: str = ""
    bullets: list[str] = Field(default_factory=list)
    visual_hint: Literal["title", "bullets", "diagram", "closing"] = "bullets"


class Scenario(BaseModel):
    schema: str = "darsstudio.scenario/1.0"
    title: str = ""
    grade: str = "5"
    subject: str = ""
    language: str = "fa"
    scenes: list[ScenarioScene] = Field(min_length=1)
    approved: bool = False
    model: str = ""


class ScenarioUpdate(BaseModel):
    """Teacher-edited scenario; setting approved=True locks it for rendering."""
    title: str = ""
    scenes: list[ScenarioScene] = Field(min_length=1)
    approved: bool = True


class ProjectOut(BaseModel):
    id: str
    title: str
    grade: str
    subject: str
    locale: str
    status: str
    version: int
    has_content: bool
    has_scenario: bool
    scenario_approved: bool
    has_timeline: bool
    created_at: str
    updated_at: str


class JobOut(BaseModel):
    id: str
    project_id: str
    type: str
    status: str
    progress: float
    message: str
    result: Optional[dict[str, Any]] = None
    error: Optional[str] = None
    created_at: str
    updated_at: str
