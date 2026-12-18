#!/usr/bin/env python3
"""只读审计 ui/theme/Color.kt：输出 OKLCH 色阶与 WCAG 对比度矩阵（Markdown）。

语义配对唯一事实源为 app/src/test/resources/theme/contrast-pairs.txt，
与 PaletteContrastTest 共用，禁止在本脚本内另存一份配对表。
"""
import math
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
COLOR_KT = ROOT / "app/src/main/java/com/liyifan/oneframe/ui/theme/Color.kt"
PAIRS_FILE = ROOT / "app/src/test/resources/theme/contrast-pairs.txt"
OUT = ROOT / "docs/design-assets/contrast-matrix.md"


def load_pairs() -> list[tuple[str, str]]:
    pairs: list[tuple[str, str]] = []
    for line_number, raw in enumerate(PAIRS_FILE.read_text(encoding="utf-8").splitlines(), 1):
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        tokens = line.split()
        if len(tokens) != 2:
            raise ValueError(f"{PAIRS_FILE}:{line_number} 配对格式应为「前景 token 背景 token」：{raw}")
        pairs.append((tokens[0], tokens[1]))
    if not pairs:
        raise ValueError(f"{PAIRS_FILE} 未定义任何对比度配对")
    return pairs


def resolve_token(columns: dict[str, str], is_light: bool, token: str) -> str:
    if token == "onError":
        return columns["onAccent"] if is_light else columns["background"]
    if token not in columns:
        raise KeyError(f"Color.kt 调色板缺少 token：{token}")
    return columns[token]

def srgb_to_linear(c: float) -> float:
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4

def luminance(h: str) -> float:
    r, g, b = (srgb_to_linear(int(h[i:i + 2], 16) / 255) for i in (0, 2, 4))
    return 0.2126 * r + 0.7152 * g + 0.0722 * b

def contrast(a: str, b: str) -> float:
    la, lb = luminance(a), luminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)

def oklch(h: str) -> str:
    r, g, b = (srgb_to_linear(int(h[i:i + 2], 16) / 255) for i in (0, 2, 4))
    l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b
    m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b
    s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b
    l_, m_, s_ = (math.copysign(abs(x) ** (1 / 3), x) for x in (l, m, s))
    L = 0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_
    a = 1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_
    b_ = 0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_
    c = math.hypot(a, b_)
    hue = math.degrees(math.atan2(b_, a)) % 360
    return f"oklch({L:.3f} {c:.3f} {hue:.0f})"

def main() -> int:
    text = COLOR_KT.read_text(encoding="utf-8")
    pairs = load_pairs()
    lines = [
        "# 九套主题对比度矩阵（只读生成）",
        "",
        "> 由 `python3 scripts/design-token-audit.py` 生成；色值来源 `ui/theme/Color.kt`；"
        "语义配对唯一事实源 `app/src/test/resources/theme/contrast-pairs.txt`（与 `PaletteContrastTest` 共用）。",
        "",
    ]
    failures = 0
    palette_count = 0
    for match in re.finditer(r"val (\w+Palette) = AppColors\((.*?)\n\)", text, re.S):
        name, body = match.groups()
        cols = dict(re.findall(r"(\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)", body))
        if len(cols) < 10:
            continue
        is_light_match = re.search(r"isLight\s*=\s*(true|false)", body)
        if not is_light_match:
            raise ValueError(f"{name} 缺少 isLight 字段")
        is_light = is_light_match.group(1) == "true"
        palette_count += 1
        lines.append(f"\n## {name}\n")
        lines.append("| 配对 | 对比度 | OKLCH（前景） |")
        lines.append("|---|---|---|")
        for fg, bg in pairs:
            foreground = resolve_token(cols, is_light, fg)
            background = resolve_token(cols, is_light, bg)
            ratio = contrast(foreground, background)
            if ratio < 4.5:
                failures += 1
            lines.append(f"| {fg}/{bg} | {ratio:.2f}:1 | {oklch(foreground)} |")
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"已生成 {OUT}，主题数: {palette_count}，低于 4.5:1 的配对: {failures}")
    return 1 if failures else 0

if __name__ == "__main__":
    sys.exit(main())
