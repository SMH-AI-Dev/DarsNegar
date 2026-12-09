from imageio_ffmpeg import read_frames
from PIL import Image

from app.services.render import build_mp4_from_frames


def test_render_keeps_scene_durations_and_animates(tmp_path):
    frames = []
    for index, color in enumerate(("#0F4C81", "#9A4D20")):
        path = tmp_path / f"scene-{index}.png"
        Image.new("RGB", (320, 180), color).save(path)
        frames.append(str(path))

    output = tmp_path / "lesson.mp4"
    build_mp4_from_frames(
        frames,
        str(output),
        fps=4,
        durations_ms=[1000, 2000],
        project_seed="pdf-test-project",
        width=320,
        height=180,
    )

    reader = read_frames(str(output), pix_fmt="rgb24")
    metadata = next(reader)
    assert output.exists() and output.stat().st_size > 0
    assert abs(metadata["duration"] - 3.0) <= 0.3
    reader.close()
