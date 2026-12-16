"""Generate 7 OneFrame launcher icon concepts as SVG and export PNG via logo-generator skill."""
from pathlib import Path
import subprocess

ROOT = Path(__file__).parent / "icons"
SVG_DIR = ROOT / "svg"
EXPORT_DIR = ROOT / "exports"
SKILL_CLI = Path.home() / ".claude/skills/logo-generator"
PY = SKILL_CLI / ".venv/bin/python"
CONVERT = SKILL_CLI / "scripts/svg_to_png.py"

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

def main() -> None:
    for slug, body in VARIANTS.items():
        # currentColor based master
        master = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">\n  <g fill="currentColor">\n    {body.replace("currentColor", "currentColor")}\n  </g>\n</svg>\n'
        # Use color style for accent class in master: set custom property fallback
        master = master.replace('class="logo-accent"', '')
        (SVG_DIR / f"{slug}.svg").write_text(master, encoding="utf-8")
        # colored export SVG (ink on transparent)
        colored = build_svg(body.replace('class="logo-accent"', 'class="logo-accent"'), "#221F1A", "#AD3622")
        (ROOT / f"{slug}-export.svg").write_text(colored, encoding="utf-8")
        subprocess.run([str(PY), str(CONVERT), str(ROOT / f"{slug}-export.svg"),
                        "-o", str(EXPORT_DIR / f"{slug}-512.png"), "-w", "512", "-H", "512"], check=True)

if __name__ == "__main__":
    main()
