#!/usr/bin/env python3
"""Diagnostic full-frame comparison of actual reference and Android captures.

This deliberately has no pass threshold. The original captures are never changed.
Only in-memory copies are normalized to the reference's 390 x 844 frame.
"""

from __future__ import annotations

import argparse
import hashlib
import html
import json
import math
import os
from pathlib import Path
from typing import Any

from PIL import Image, ImageChops, ImageDraw, ImageOps


ROOT = Path(__file__).resolve().parents[1]
FRAME = (390, 844)
SCREENS = ("home", "flow", "graph", "settings")
THEMES = ("mist", "peri", "graphite", "midnight")
THRESHOLD = 10


def normalized(path: Path) -> tuple[Image.Image, tuple[int, int]]:
    """Uniformly resize the entire capture's dimensions, without cropping/masking."""
    with Image.open(path) as image:
        original_size = image.size
        rgb = image.convert("RGB")
        if rgb.size != FRAME:
            rgb = rgb.resize(FRAME, Image.Resampling.LANCZOS)
        return rgb, original_size


def metrics(reference: Image.Image, native: Image.Image) -> tuple[dict[str, float], Image.Image]:
    if reference.mode != "RGB" or native.mode != "RGB" or reference.size != native.size:
        raise ValueError("Metric inputs must be RGB images with matching dimensions")
    difference = ImageChops.difference(reference, native)
    channels = difference.split()
    pixels = reference.width * reference.height
    histograms = [channel.histogram() for channel in channels]
    absolute = sum(value * count for histogram in histograms for value, count in enumerate(histogram))
    squared = sum(value * value * count for histogram in histograms for value, count in enumerate(histogram))
    maximum = ImageChops.lighter(ImageChops.lighter(channels[0], channels[1]), channels[2])
    changed = sum(maximum.histogram()[THRESHOLD + 1 :])
    return {
        "rgb_mae_0_255": absolute / (pixels * 3),
        "rgb_rmse_0_255": math.sqrt(squared / (pixels * 3)),
        "pixels_max_channel_difference_gt_10_percent": changed / pixels * 100,
    }, maximum


def digest(path: Path) -> str:
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def relative_url(path: Path, directory: Path) -> str:
    return Path(os.path.relpath(path, directory)).as_posix()


def save_heatmap(maximum: Image.Image, destination: Path, name: str) -> None:
    # This is a derived diagnostic, never a replacement for a source/native image.
    heatmap = ImageOps.colorize(maximum, black="#000000", white="#ffdd61", mid="#d94220")
    labeled = Image.new("RGB", (FRAME[0], FRAME[1] + 40), "#121212")
    labeled.paste(heatmap, (0, 40))
    draw = ImageDraw.Draw(labeled)
    draw.text((8, 5), "DIAGNOSTIC: max RGB error, 0 black / 255 yellow", fill="white")
    draw.text((8, 22), name, fill="white")
    labeled.save(destination)


def write_html(rows: list[dict[str, Any]], directory: Path) -> None:
    sections = []
    for row in rows:
        name = html.escape(row["name"])
        ref = html.escape(row["reference"]["viewer_url"], quote=True)
        native = html.escape(row["native"]["viewer_url"], quote=True)
        heatmap = html.escape(row["heatmap"], quote=True)
        sections.append(f"""<section><h2>{name}</h2>
<p>Reference left of the slider; native right. Display frame 390 × 844. Original images linked below.</p>
<div class="compare"><img class="native" src="{native}" alt="Actual native {name}">
<div class="reference"><img src="{ref}" alt="Actual website reference {name}"></div>
<span class="line"></span></div>
<label>Reference coverage <input type="range" min="0" max="100" value="50"
aria-label="Reference coverage for {name}" oninput="this.closest('section').style.setProperty('--split',this.value+'%')"></label>
<p><a href="{ref}">Original reference</a> · <a href="{native}">Original native</a> ·
<a href="{heatmap}">Diagnostic error heatmap</a></p>
</section>""")
    document = """<!doctype html><html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>TESS diagnostic reference comparison</title>
<style>
body{font:16px/1.5 system-ui;background:#14171c;color:#eee;margin:24px}
h1{font-size:28px}a{color:#aeb9ff}main{display:flex;gap:28px;flex-wrap:wrap}
section{--split:50%;width:390px;max-width:100%}.compare{position:relative;width:100%;aspect-ratio:390/844;overflow:hidden}
.compare img{position:absolute;inset:0;display:block;width:100%;height:100%}
.reference{position:absolute;inset:0;clip-path:inset(0 calc(100% - var(--split)) 0 0)}
.line{position:absolute;top:0;bottom:0;left:var(--split);width:1px;background:#ffdd61}
input{width:100%}p{max-width:900px}
</style><h1>TESS diagnostic reference comparison</h1>
<p>These are actual unmodified website and Android captures, displayed at the same dimensions.
This viewer and the accompanying numeric metrics are diagnostic evidence, not a parity pass,
certification or proof of identical behavior. See <a href="../comparison-method.md">comparison method</a>
and <a href="metrics.json">metrics.json</a>.</p><main>""" + "\n".join(sections) + "</main></html>"
    (directory / "index.html").write_text(document, encoding="utf-8")


def compare(reference_dir: Path, native_dir: Path, output_dir: Path) -> dict[str, Any]:
    names = [f"{screen}-{theme}" for screen in SCREENS for theme in THEMES]
    missing = [str(directory / f"{name}.png") for name in names for directory in (reference_dir, native_dir)
               if not (directory / f"{name}.png").is_file()]
    if missing:
        raise FileNotFoundError("All 16 paired captures are required; missing:\n" + "\n".join(missing))
    output_dir.mkdir(parents=True, exist_ok=True)
    rows: list[dict[str, Any]] = []
    for name in names:
        reference_path = reference_dir / f"{name}.png"
        native_path = native_dir / f"{name}.png"
        ref, ref_size = normalized(reference_path)
        native, native_size = normalized(native_path)
        values, maximum = metrics(ref, native)
        heatmap_name = f"{name}-diagnostic-error.png"
        save_heatmap(maximum, output_dir / heatmap_name, name)
        rows.append({
            "name": name,
            "reference": {"viewer_url": relative_url(reference_path, output_dir), "original_size": list(ref_size), "sha256": digest(reference_path)},
            "native": {"viewer_url": relative_url(native_path, output_dir), "original_size": list(native_size), "sha256": digest(native_path)},
            **{key: round(value, 6) for key, value in values.items()},
            "heatmap": heatmap_name,
        })
    result = {
        "purpose": "Diagnostic full-frame differences; no pass/fail or certification",
        "analysis_frame": list(FRAME),
        "normalization": "RGB; entire frame resized with Pillow LANCZOS only if dimensions differ; no crop, alignment, masks or excluded pixels",
        "pillow_version": Image.__version__,
        "pixel_threshold": {"operator": ">", "max_absolute_rgb_channel_difference": THRESHOLD},
        "pairs": rows,
    }
    (output_dir / "metrics.json").write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    table = [
        "# Diagnostic reference comparison", "",
        "Full-frame numeric differences, not a parity pass or certification. All 16 pairs are included without masks.", "",
        "| Screen/theme | Reference size | Native size | RGB MAE (0–255) | RGB RMSE (0–255) | Pixels with max-channel error >10 |",
        "|---|---:|---:|---:|---:|---:|",
    ]
    for row in rows:
        ref_size = "×".join(map(str, row["reference"]["original_size"]))
        native_size = "×".join(map(str, row["native"]["original_size"]))
        table.append(f"| {row['name']} | {ref_size} | {native_size} | {row['rgb_mae_0_255']:.3f} | {row['rgb_rmse_0_255']:.3f} | {row['pixels_max_channel_difference_gt_10_percent']:.3f}% |")
    table.extend(["", "[Interactive comparison](index.html) · [Machine-readable metrics](metrics.json) · [Method and limitations](../comparison-method.md)", ""])
    (output_dir / "README.md").write_text("\n".join(table), encoding="utf-8")
    write_html(rows, output_dir)
    return result


def self_test() -> None:
    black = Image.new("RGB", (2, 2), (0, 0, 0))
    same, _ = metrics(black, black)
    assert all(value == 0 for value in same.values())
    white, _ = metrics(black, Image.new("RGB", (2, 2), (255, 255, 255)))
    assert white == {"rgb_mae_0_255": 255, "rgb_rmse_0_255": 255, "pixels_max_channel_difference_gt_10_percent": 100}
    boundary, _ = metrics(black, Image.new("RGB", (2, 2), (10, 0, 0)))
    assert math.isclose(boundary["rgb_mae_0_255"], 10 / 3)
    assert math.isclose(boundary["rgb_rmse_0_255"], math.sqrt(100 / 3))
    assert boundary["pixels_max_channel_difference_gt_10_percent"] == 0
    above, _ = metrics(black, Image.new("RGB", (2, 2), (11, 0, 0)))
    assert above["pixels_max_channel_difference_gt_10_percent"] == 100
    partial = black.copy()
    partial.putpixel((0, 0), (255, 255, 255))
    partial_values, _ = metrics(black, partial)
    assert partial_values["pixels_max_channel_difference_gt_10_percent"] == 25
    print("Synthetic metric self-test passed: identity, full difference, strict >10 boundary and pixel denominator")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--reference-dir", type=Path, default=ROOT / "docs/evidence/reference")
    parser.add_argument("--native-dir", type=Path, default=ROOT / "docs/evidence/screens")
    parser.add_argument("--output-dir", type=Path, default=ROOT / "docs/evidence/comparison")
    parser.add_argument("--self-test", action="store_true", help="Run synthetic metric checks instead of publishing evidence")
    args = parser.parse_args()
    if args.self_test:
        self_test()
        return
    try:
        result = compare(args.reference_dir.resolve(), args.native_dir.resolve(), args.output_dir.resolve())
    except (FileNotFoundError, ValueError) as error:
        parser.exit(2, f"{error}\n")
    print(f"Wrote diagnostics for {len(result['pairs'])} actual capture pairs to {args.output_dir}")


if __name__ == "__main__":
    main()
