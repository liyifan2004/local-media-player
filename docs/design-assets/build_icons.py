#!/usr/bin/env python3
"""从 7 套图标 SVG 母版生成彩色导出 SVG 与多尺寸 PNG 预览（24/48/512/1024）。

用法：
  python3 docs/design-assets/build_icons.py            # 生成母版/导出 SVG 并栅格化 PNG
  python3 docs/design-assets/build_icons.py --svg-only # 只生成 SVG，不依赖栅格化工具
依赖：SVG 母版输出不依赖第三方库；PNG 导出需本机可用 rsvg-convert、ImageMagick（magick/convert）、
Inkscape 或 Python cairosvg 之一。脚本只写 docs/design-assets/icons/ 下的文件。
"""
from __future__ import annotations

import argparse
import os
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).parent / "icons"
SVG_DIR = ROOT / "svg"
EXPORT_DIR = ROOT / "exports"
SIZES = (24, 48, 512, 1024)

PLAY_V1 = "M 41 41 Q 41 34 46.96 37.67 L 61.04 46.33 Q 67 50 61.04 53.67 L 46.96 62.33 Q 41 66 41 59 Z"
PLAY_V2 = "M 54 51.5 Q 54 47 57.68 49.6 L 67.32 56.4 Q 71 59 67.32 61.6 L 57.68 68.4 Q 54 71 54 66.5 Z"
PLAY_V3 = "M 57 57.5 Q 57 54 60.05 55.72 L 69.95 61.28 Q 73 63 69.95 64.72 L 60.05 70.28 Q 57 72 57 68.5 Z"
PLAY_V4 = "M 45 44.5 Q 45 41 48.13 42.57 L 59.87 48.43 Q 63 50 59.87 51.57 L 48.13 57.43 Q 45 59 45 55.5 Z"
PLAY_V5 = "M 42 43 Q 42 37 47.17 40.05 L 58.83 46.95 Q 64 50 58.83 53.05 L 47.17 59.95 Q 42 63 42 57 Z"
PLAY_V6 = "M 42 50 Q 42 44 47.41 46.59 L 59.59 52.41 Q 65 55 59.59 57.59 L 47.41 63.41 Q 42 66 42 60 Z"
PLAY_V7 = "M 44 55 Q 44 51 47.5 52.94 L 58.5 59.06 Q 62 61 58.5 62.94 L 47.5 69.06 Q 44 71 44 67 Z"

VARIANTS = {
    "01-dange": f'''<path fill="currentColor" fill-rule="evenodd" d="M 36 17 H 64 A 19 19 0 0 1 83 36 V 64 A 19 19 0 0 1 64 83 H 36 A 19 19 0 0 1 17 64 V 36 A 19 19 0 0 1 36 17 Z {PLAY_V1}"/>''',
    "02-diege": f'''<rect x="19" y="19" width="48" height="48" rx="13" stroke="currentColor" stroke-width="3.6"/>
<path class="logo-accent" fill="currentColor" fill-rule="evenodd" d="M 52 37 H 70 A 13 13 0 0 1 83 50 V 68 A 13 13 0 0 1 70 81 H 52 A 13 13 0 0 1 39 68 V 50 A 13 13 0 0 1 52 37 Z {PLAY_V2}"/>''',
    "03-xuange": f'''<circle cx="34" cy="34" r="5" fill="currentColor"/>
<circle cx="64" cy="34" r="5" fill="currentColor"/>
<circle cx="34" cy="64" r="5" fill="currentColor"/>
<path class="logo-accent" fill="currentColor" fill-rule="evenodd" d="M 58 48 H 70 A 10 10 0 0 1 80 58 V 70 A 10 10 0 0 1 70 80 H 58 A 10 10 0 0 1 48 70 V 58 A 10 10 0 0 1 58 48 Z {PLAY_V3}"/>''',
    "04-jiaopian": f'''<rect x="16" y="32" width="68" height="36" rx="10" stroke="currentColor" stroke-width="3.8"/>
<circle cx="26" cy="43" r="3" fill="currentColor"/>
<circle cx="26" cy="57" r="3" fill="currentColor"/>
<path class="logo-accent" fill="currentColor" d="{PLAY_V4}"/>''',
    "05-qujingkuang": f'''<g fill="none" stroke="currentColor" stroke-width="4.6" stroke-linecap="round" stroke-linejoin="round">
  <path d="M 22 40 V 28 Q 22 22 28 22 H 40"/>
  <path d="M 60 22 H 72 Q 78 22 78 28 V 40"/>
  <path d="M 78 60 V 72 Q 78 78 72 78 H 60"/>
  <path d="M 40 78 H 28 Q 22 78 22 72 V 60"/>
</g>
<path class="logo-accent" fill="currentColor" d="{PLAY_V5}"/>''',
    "06-zhege": f'''<path fill="currentColor" fill-rule="evenodd" d="M 27 23 H 41 Q 45.2 23 47.8 26.6 L 51 31 H 73 Q 80 31 80 38 V 70 Q 80 78 72 78 H 28 Q 20 78 20 70 V 30 Q 20 23 27 23 Z {PLAY_V6}"/>''',
    "07-yikou": f'''<rect x="24" y="20" width="52" height="9" rx="4.5" fill="currentColor"/>
<rect x="26" y="40" width="48" height="42" rx="12" stroke="currentColor" stroke-width="4.2"/>
<path class="logo-accent" fill="currentColor" d="{PLAY_V7}"/>''',
}

def build_svg(body: str, fg: str, accent: str) -> str:
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" role="img" aria-label="OneFrame icon concept">
  <style>:root {{ color: {fg}; }} .logo-accent {{ color: {accent}; fill: {accent}; }}</style>
  {body}
</svg>
'''

def find_rasterizer() -> str | None:
    env_cli = os.environ.get("SVG_TO_PNG_CLI")
    if env_cli and shutil.which(env_cli):
        return env_cli
    for candidate in ("rsvg-convert", "magick", "convert", "inkscape"):
        if shutil.which(candidate):
            return candidate
    try:
        import cairosvg  # type: ignore[import-not-found]
        return "cairosvg"
    except Exception:
        return None


def rasterize(tool: str, svg: Path, png: Path, size: int) -> None:
    if tool == "cairosvg":
        import cairosvg  # type: ignore[import-not-found]
        cairosvg.svg2png(url=str(svg), write_to=str(png), output_width=size, output_height=size)
        return
    if tool == "rsvg-convert":
        command = [tool, "-w", str(size), "-h", str(size), "-o", str(png), str(svg)]
    elif tool in ("magick", "convert"):
        command = [tool, "-background", "none", str(svg), "-resize", f"{size}x{size}", str(png)]
    elif tool == "inkscape":
        command = [
            tool, str(svg),
            "--export-type=png",
            f"--export-filename={png}",
            f"--export-width={size}",
            f"--export-height={size}",
        ]
    else:
        raise SystemExit(f"不支持的栅格化工具：{tool}")
    subprocess.run(command, check=True)


def main() -> None:
    parser = argparse.ArgumentParser(description="生成 OneFrame 图标母版与 PNG 预览")
    parser.add_argument("--svg-only", action="store_true", help="只生成 SVG，不导出 PNG")
    args = parser.parse_args()

    SVG_DIR.mkdir(parents=True, exist_ok=True)
    EXPORT_DIR.mkdir(parents=True, exist_ok=True)
    tool = None if args.svg_only else find_rasterizer()
    if not args.svg_only and tool is None:
        raise SystemExit(
            "未找到 PNG 栅格化工具：请安装 librsvg（rsvg-convert）、ImageMagick（magick/convert）"
            "或 Inkscape，或使用 --svg-only 仅生成 SVG。",
        )
    for slug, body in VARIANTS.items():
        master = (
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">\n'
            f'  <g fill="currentColor">\n    {body}\n  </g>\n</svg>\n'
        )
        master = master.replace('class="logo-accent"', '')
        (SVG_DIR / f"{slug}.svg").write_text(master, encoding="utf-8")
        colored = build_svg(body, "#221F1A", "#AD3622")
        export_svg = ROOT / f"{slug}-export.svg"
        export_svg.write_text(colored, encoding="utf-8")
        if args.svg_only:
            continue
        for size in SIZES:
            rasterize(tool, export_svg, EXPORT_DIR / f"{slug}-{size}.png", size)
    print(f"已生成 {len(VARIANTS)} 套图标母版到 {SVG_DIR.relative_to(Path.cwd()) if SVG_DIR.is_relative_to(Path.cwd()) else SVG_DIR}")
    if not args.svg_only:
        print(f"已导出 {len(VARIANTS) * len(SIZES)} 个 PNG 到 {EXPORT_DIR}（工具：{tool}）")


if __name__ == "__main__":
    main()
