#!/usr/bin/env python3
"""Generate the KlockLauncher hexagon-clock logo in every packaged size."""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "HMCL" / "src" / "main" / "resources" / "assets" / "img"
IMAGE = ROOT / "HMCL" / "image"

COLOR = (79, 70, 229, 255)  # Klock indigo
SUPERSAMPLE = 1024
CENTER = SUPERSAMPLE / 2
RADIUS = SUPERSAMPLE * 0.40
STROKE = SUPERSAMPLE * 0.066
HAND_LENGTH = SUPERSAMPLE * 0.30
HAND_WIDTH = SUPERSAMPLE * 0.052


def point(angle_deg: float, length: float) -> tuple[float, float]:
    angle = math.radians(angle_deg)
    return CENTER + math.cos(angle) * length, CENTER + math.sin(angle) * length


def hexagon_points() -> list[tuple[float, float]]:
    # Pointy-top hexagon; the three hands point at three of its vertices.
    return [point(-90 + i * 60, RADIUS) for i in range(6)]


def draw_logo() -> Image.Image:
    image = Image.new("RGBA", (SUPERSAMPLE, SUPERSAMPLE), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    points = hexagon_points()

    # Thick hexagonal outline with rounded joins and caps.
    draw.line(points + [points[0]], fill=COLOR, width=int(STROKE), joint="curve")
    for x, y in points:
        r = STROKE / 2
        draw.ellipse((x - r, y - r, x + r, y + r), fill=COLOR)

    # Three hands at 120 degrees, pointing at top, lower-right, lower-left.
    for angle in (-90, 30, 150):
        x, y = point(angle, HAND_LENGTH)
        draw.line((CENTER, CENTER, x, y), fill=COLOR, width=int(HAND_WIDTH))
        r = HAND_WIDTH / 2
        draw.ellipse((x - r, y - r, x + r, y + r), fill=COLOR)
        draw.ellipse((CENTER - r, CENTER - r, CENTER + r, CENTER + r), fill=COLOR)

    # A small solid hub keeps the hands visually joined.
    hub = HAND_WIDTH * 0.62
    draw.ellipse((CENTER - hub, CENTER - hub, CENTER + hub, CENTER + hub), fill=COLOR)
    return image


def resized(image: Image.Image, size: int) -> Image.Image:
    return image.resize((size, size), Image.Resampling.LANCZOS)


def svg_text() -> str:
    points = " ".join(f"{x:.2f},{y:.2f}" for x, y in hexagon_points())
    lines = []
    for angle in (-90, 30, 150):
        x, y = point(angle, HAND_LENGTH)
        lines.append(f'  <line x1="512" y1="512" x2="{x:.2f}" y2="{y:.2f}" />')
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024">
  <g fill="none" stroke="#4F46E5" stroke-width="{STROKE:.0f}" stroke-linecap="round" stroke-linejoin="round">
    <polygon points="{points}" />
{chr(10).join(lines)}
  </g>
  <circle cx="512" cy="512" r="{HAND_WIDTH * 0.31:.2f}" fill="#4F46E5" />
</svg>
'''


def main() -> None:
    logo = draw_logo()
    for name, size in {
        "icon.png": 32,
        "icon@2x.png": 64,
        "icon@4x.png": 128,
        "icon@8x.png": 256,
    }.items():
        resized(logo, size).save(ASSETS / name)

    title = resized(logo, 24)
    title.save(ASSETS / "icon-title.png")
    resized(logo, 48).save(ASSETS / "icon-title@2x.png")
    resized(logo, 512).save(ASSETS / "icon-mac.png")

    # Debian, installer, and legacy build paths use this file.
    resized(logo, 512).save(IMAGE / "klocklauncher.png")
    resized(logo, 512).save(IMAGE / "hmcl.png")
    resized(logo, 256).save(
        IMAGE / "klocklauncher.ico",
        sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)],
    )
    (IMAGE / "klocklauncher.svg").write_text(svg_text(), encoding="utf-8")
    print("generated KlockLauncher hexagon-clock logo")


if __name__ == "__main__":
    main()
