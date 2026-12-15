"""Motion-graphics renderer: generates PIL image frames from a compiled timeline,
then uses the ffmpeg binary bundled via imageio-ffmpeg to produce an MP4.

Stage 1: per-scene frames with Arabic-shaped Persian text (arabic_reshaper + bidi).
Stage 2+: GPU acceleration, templates, transitions."""
from __future__ import annotations

import json
import hashlib
import shutil
import subprocess
from pathlib import Path
from typing import List

import imageio_ffmpeg
from PIL import Image, ImageDraw, ImageFont

from app.core.config import settings
from app.core.storage import frames_dir, render_output_path


def _ffmpeg_exe() -> str:
    """Path to a real ffmpeg binary (bundled with imageio-ffmpeg)."""
    return imageio_ffmpeg.get_ffmpeg_exe()


def _shape_persian(text: str) -> str:
    """Arabic reshaping + BDI for Persian display."""
    import arabic_reshaper
    from bidi.algorithm import get_display
    return get_display(arabic_reshaper.reshape(text))


def _load_font(size: int):
    fpath = settings.render_font_path
    if fpath and Path(fpath).exists():
        return ImageFont.truetype(fpath, size)
    return ImageFont.load_default()


def _hex_to_rgb(color: str) -> tuple[int, int, int]:
    try:
        return tuple(int(color[i:i + 2], 16) for i in (1, 3, 5))
    except Exception:
        return (26, 26, 26)


def _render_frame(scene: dict, width: int, height: int) -> Image.Image:
    """Render a single PIL frame for a scene.

    NOTE: Pillow on this host has no libraqm, so we must NOT pass
    direction=/language= to d.text(); Persian text is pre-shaped with
    arabic_reshaper + python-bidi instead."""
    project_seed = str(scene.get("project_id", "darsstudio"))
    scene_index = int(scene.get("scene_index", 0))
    seed = hashlib.sha256(f"{project_seed}:{scene_index}".encode()).digest()
    palettes = [
        ((245, 248, 255), (15, 76, 129), (35, 121, 148)),
        ((250, 247, 239), (131, 75, 34), (194, 127, 50)),
        ((241, 249, 244), (35, 105, 72), (78, 151, 102)),
        ((248, 243, 251), (103, 66, 133), (163, 111, 180)),
        ((255, 246, 240), (160, 65, 49), (214, 126, 83)),
    ]
    background, accent, accent_light = palettes[seed[0] % len(palettes)]
    im = Image.new("RGB", (width, height), background)
    d = ImageDraw.Draw(im)

    # Per-project graphic identity and scene-specific composition.
    d.rectangle([0, 0, width, 18], fill=accent)
    side = 46 + seed[1] % 50
    d.rounded_rectangle([width - side - 36, 60, width - 36, 60 + side],
                        radius=side // 4, fill=accent_light)
    for dot in range(3 + seed[2] % 4):
        cx = 48 + dot * 28
        d.ellipse([cx, height - 54, cx + 10, height - 44], fill=accent_light)

    # Keyframe text elements (title + bullets), stacked vertically
    y_cursor = 108
    for elem in scene.get("elements", []):
        for kf in elem.get("keyframes", []):
            txt = kf.get("text", "")
            if not txt:
                continue
            font = _load_font(int(kf.get("font_size", 40)))
            rgb = accent if "title" in elem.get("element_id", "") else _hex_to_rgb(kf.get("color", "#1A1A1A"))
            shaped = _shape_persian(txt)
            tw, th = _text_size(d, shaped, font)
            x = max(20, (width - tw) // 2)
            d.text((x, y_cursor), shaped, font=font, fill=rgb)
            y_cursor += th + 22

    # A different visual cue for each scene helps the generated lesson feel authored.
    hint = scene.get("visual_hint", "bullets")
    cx, cy = width // 2, height // 2 + 25
    if hint == "diagram":
        radius = max(20, min(width, height) // 15)
        for offset, color in ((-radius * 2, accent), (0, accent_light), (radius * 2, accent)):
            d.ellipse([cx + offset - radius, cy - radius, cx + offset + radius, cy + radius],
                      outline=color, width=7)
        d.line([cx - radius, cy, cx + radius, cy], fill=accent_light, width=6)
    elif hint == "title":
        d.rounded_rectangle([width // 5, height // 2, width * 4 // 5, height // 2 + 10],
                            radius=8, fill=accent_light)
    elif hint == "closing":
        d.arc([cx - 70, cy - 70, cx + 70, cy + 70], 205, 515, fill=accent, width=9)
        d.ellipse([cx - 13, cy - 13, cx + 13, cy + 13], fill=accent_light)

    # Narration text at the bottom (subtitle style)
    nar = scene.get("narration_text", "")
    if nar:
        font = _load_font(36)
        shaped = _shape_persian(nar)
        text_w, text_h = _text_size(d, shaped, font)
        x = max(10, (width - text_w) // 2)
        y = height - text_h - 30
        d.text((x + 2, y + 2), shaped, font=font, fill=(210, 210, 210))
        d.text((x, y), shaped, font=font, fill=(0, 0, 0))

    return im


def _text_size(d: ImageDraw.ImageDraw, text: str, font) -> tuple[int, int]:
    """Pillow>=10 compatible text size measurement."""
    bbox = d.textbbox((0, 0), text, font=font)
    return bbox[2] - bbox[0], bbox[3] - bbox[1]


def render_scene_frames(tl_json: str, job_id: str, project_id: str) -> List[str]:
    """Render all scenes from a timeline JSON into PNG frames.
    Returns list of frame file paths."""
    tl = json.loads(tl_json)
    width = tl.get("video", {}).get("width", 1280)
    height = tl.get("video", {}).get("height", 720)
    fps = tl.get("video", {}).get("fps", 24)

    frames_dir_path = frames_dir(project_id, job_id)
    frame_paths: List[str] = []

    scenes = tl.get("scenes", [])
    for si, scene in enumerate(scenes):
        im = _render_frame(scene, width, height)
        frame_path = frames_dir_path / f"frame-{si:03d}.png"
        im.save(str(frame_path), format="PNG")
        frame_paths.append(str(frame_path))

    return frame_paths


def build_mp4_from_frames(frame_paths: List[str], output_path: str, fps: int = 24,
                          cleanup_dir: str | None = None,
                          durations_ms: list[int] | None = None,
                          project_seed: str = "darsstudio",
                          width: int = 1280, height: int = 720) -> str:
    """Create a full-length, gently animated MP4 from one designed frame per scene."""
    if not frame_paths:
        raise RuntimeError("Cannot render a video without frames.")
    durations_ms = durations_ms or [5000] * len(frame_paths)
    cmd = [_ffmpeg_exe(), "-y"]
    for path in frame_paths:
        cmd.extend(["-i", path])
    filters = []
    for index, duration_ms in enumerate(durations_ms):
        frames = max(1, round(duration_ms * fps / 1000))
        seconds = frames / fps
        direction = "zoom+" if hashlib.sha256(f"{project_seed}:{index}".encode()).digest()[0] & 1 else "zoom-"
        zoom = "min(zoom+0.00035,1.055)" if direction == "zoom+" else "max(zoom-0.00035,1.0)"
        x = "iw/2-(iw/zoom/2)+sin(on/28)*10" if index % 2 == 0 else "iw/2-(iw/zoom/2)-sin(on/28)*10"
        y = "ih/2-(ih/zoom/2)+cos(on/36)*7"
        fade_out = max(0.0, seconds - 0.28)
        filters.append(
            f"[{index}:v]zoompan=z='{zoom}':x='{x}':y='{y}':d={frames}:s={width}x{height}:fps={fps},"
            f"fade=t=in:st=0:d=0.28,fade=t=out:st={fade_out:.3f}:d=0.28,setsar=1[v{index}]"
        )
    concat_inputs = "".join(f"[v{i}]" for i in range(len(frame_paths)))
    filters.append(f"{concat_inputs}concat=n={len(frame_paths)}:v=1:a=0[outv]")
    cmd.extend(["-filter_complex", ";".join(filters), "-map", "[outv]", "-an",
                "-c:v", "libx264", "-preset", "veryfast", "-pix_fmt", "yuv420p",
                "-r", str(fps), "-movflags", "+faststart", output_path])
    try:
        subprocess.run(cmd, check=True, capture_output=True, text=True)
    except subprocess.CalledProcessError as exc:
        raise RuntimeError(f"ffmpeg failed: {exc.stderr[-1500:]}") from exc
    finally:
        if cleanup_dir:
            shutil.rmtree(cleanup_dir, ignore_errors=True)

    return output_path


def render_project_mp4(project_id: str, job_id: str) -> str:
    """Full render pipeline: compile timeline → render frames → ffmpeg → MP4."""
    from app.services.projects import get_timeline, project_has_scenario_approved, set_project_status
    tl = get_timeline(project_id)
    if tl is None or not tl.get("scenes") or not project_has_scenario_approved(project_id):
        set_project_status(project_id, "render_failed")
        raise RuntimeError("An approved scenario and non-empty timeline are required for rendering.")

    tl_json = json.dumps(tl, ensure_ascii=False)
    fdir = frames_dir(project_id, job_id)
    for index, scene in enumerate(tl.get("scenes", [])):
        scene["project_id"] = project_id
        scene["scene_index"] = index
    tl_json = json.dumps(tl, ensure_ascii=False)
    frame_paths = render_scene_frames(tl_json, job_id, project_id)

    output = render_output_path(project_id, job_id)
    fps = tl.get("video", {}).get("fps", settings.render_fps)
    final = build_mp4_from_frames(
        frame_paths, str(output), fps=fps, cleanup_dir=str(fdir),
        durations_ms=[int(scene.get("duration_ms", 5000)) for scene in tl.get("scenes", [])],
        project_seed=project_id, width=int(tl.get("video", {}).get("width", 1280)),
        height=int(tl.get("video", {}).get("height", 720)),
    )

    set_project_status(project_id, "rendered")
    return final
