#!/usr/bin/env python3
"""设计系统采用度只读审计：统计非主题代码的硬编码颜色、dp 字面量、圆角与裸组件，并支持基线棘轮。

用法：
  python3 scripts/design-adoption-audit.py                     打印摘要
  python3 scripts/design-adoption-audit.py --json              打印 JSON
  python3 scripts/design-adoption-audit.py --write-baseline    写入 docs/design-assets/design-adoption-baseline.json
  python3 scripts/design-adoption-audit.py --check             对比基线，只允许指标不恶化
"""
from __future__ import annotations

import argparse
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
UI_ROOT = ROOT / "app/src/main/java/com/liyifan/oneframe/ui"
THEME_DIR = UI_ROOT / "theme"
RES_ROOT = ROOT / "app/src/main/res"
DEFAULT_BASELINE = ROOT / "docs/design-assets/design-adoption-baseline.json"

COUNT_METRICS = (
    "hardcoded_colors",
    "raw_dp_lines",
    "rounded_corner_shape",
    "inline_font_weight",
    "bare_alert_dialog",
    "bare_outlined_text_field",
    "bare_icon_button",
    "xml_literal_colors",
)

HARDCODED_COLOR_RE = re.compile(
    r"\bColor\.(?:White|Black|Red|Green|Blue|Gray|LightGray|DarkGray|Yellow|Cyan|Magenta|Transparent|Unspecified)\b"
    r"|\bColor\(\s*0x[0-9A-Fa-f]+",
)
DP_RE = re.compile(r"\b\d+(?:\.\d+)?\.dp\b")
# 只统计字面量半径的圆角；RoundedCornerShape(AppRadii.card) 这类引用 token 的写法是规范用法，不计数。
ROUNDED_RE = re.compile(r"\bRoundedCornerShape\([^)]*(?:\d+(?:\.\d+)?\.dp\b|\b\d+\s*[,)])")
FONT_WEIGHT_RE = re.compile(r"\bFontWeight\.")
ALERT_DIALOG_RE = re.compile(r"(?<!App)AlertDialog\(")
OUTLINED_FIELD_RE = re.compile(r"(?<!App)OutlinedTextField\(")
ICON_BUTTON_RE = re.compile(r"(?<!App)(?<!AppFocus)IconButton\(")
APP_COLORS_RE = re.compile(r"\bappColors\.")
XML_COLOR_RE = re.compile(r"#[0-9A-Fa-f]{6}(?:[0-9A-Fa-f]{2})?\b")


def mask_kotlin(source: str) -> str:
    """遮蔽块注释、行注释与字符串内容，避免注释/文案里的示例被计数。"""
    source = re.sub(r"/\*.*?\*/", lambda m: "\n" * m.group(0).count("\n"), source, flags=re.S)
    source = re.sub(r"//[^\n]*", "", source)
    source = re.sub(r'"""[\s\S]*?"""', '""', source)
    source = re.sub(r'"(?:\\.|[^"\\])*"', '""', source)
    source = re.sub(r"'(?:\\.|[^'\\])*'", "''", source)
    return source


def count_source(text: str) -> dict[str, int]:
    masked = mask_kotlin(text)
    return {
        "hardcoded_colors": len(HARDCODED_COLOR_RE.findall(masked)),
        "raw_dp_lines": sum(1 for line in masked.splitlines() if DP_RE.search(line)),
        "rounded_corner_shape": len(ROUNDED_RE.findall(masked)),
        "inline_font_weight": len(FONT_WEIGHT_RE.findall(masked)),
        "bare_alert_dialog": len(ALERT_DIALOG_RE.findall(masked)),
        "bare_outlined_text_field": len(OUTLINED_FIELD_RE.findall(masked)),
        "bare_icon_button": len(ICON_BUTTON_RE.findall(masked)),
    }


def count_xml_colors() -> int:
    total = 0
    if not RES_ROOT.exists():
        return 0
    for path in sorted(RES_ROOT.rglob("*.xml")):
        relative = path.relative_to(RES_ROOT).as_posix()
        if not (
            relative.endswith("widget_colors.xml")
            or relative.startswith("drawable/")
            or relative.startswith("drawable-")
        ):
            continue
        total += len(XML_COLOR_RE.findall(path.read_text(encoding="utf-8")))
    return total


def collect() -> dict:
    totals = {metric: 0 for metric in COUNT_METRICS}
    directories: dict[str, dict[str, int]] = {}
    app_colors_refs = 0
    if UI_ROOT.exists():
        for path in sorted(UI_ROOT.rglob("*.kt")):
            if THEME_DIR in path.parents:
                continue
            relative = path.relative_to(UI_ROOT).parent.as_posix()
            counts = count_source(path.read_text(encoding="utf-8"))
            masked = mask_kotlin(path.read_text(encoding="utf-8"))
            app_colors_refs += len(APP_COLORS_RE.findall(masked))
            bucket = directories.setdefault(relative, {metric: 0 for metric in COUNT_METRICS})
            for metric, value in counts.items():
                totals[metric] += value
                bucket[metric] += value
    xml_colors = count_xml_colors()
    totals["xml_literal_colors"] = xml_colors
    directories.setdefault("res", {metric: 0 for metric in COUNT_METRICS})["xml_literal_colors"] = xml_colors
    color_denominator = totals["hardcoded_colors"] + app_colors_refs
    token_coverage = 100.0 if color_denominator == 0 else round(app_colors_refs * 100.0 / color_denominator, 2)
    totals["app_colors_refs"] = app_colors_refs
    totals["token_coverage_percent"] = token_coverage
    return {
        "schema": 1,
        "source": "scripts/design-adoption-audit.py",
        "metrics": totals,
        "directories": {key: directories[key] for key in sorted(directories)},
    }


def print_summary(result: dict) -> None:
    metrics = result["metrics"]
    print("设计系统采用度审计（ui/theme 之外）：")
    for metric in COUNT_METRICS:
        print(f"  {metric}: {metrics[metric]}")
    print(f"  appColors 引用: {metrics['app_colors_refs']}")
    print(f"  token 覆盖率: {metrics['token_coverage_percent']}%")


def compare(baseline: dict, current: dict) -> list[str]:
    errors: list[str] = []
    base_metrics = baseline.get("metrics", {})
    cur_metrics = current["metrics"]
    for metric in COUNT_METRICS:
        before = base_metrics.get(metric)
        after = cur_metrics[metric]
        if before is None:
            errors.append(f"基线缺少指标 {metric}")
        elif after > before:
            errors.append(f"{metric} 超过基线：{after} > {before}")
    before_cov = base_metrics.get("token_coverage_percent")
    after_cov = cur_metrics["token_coverage_percent"]
    if before_cov is not None and after_cov < before_cov:
        errors.append(f"token_coverage_percent 低于基线：{after_cov}% < {before_cov}%")
    base_dirs = baseline.get("directories", {})
    for directory, cur_counts in current["directories"].items():
        base_counts = base_dirs.get(directory, {})
        for metric in COUNT_METRICS:
            before = base_counts.get(metric, 0)
            after = cur_counts.get(metric, 0)
            if after > before:
                errors.append(f"{directory}: {metric} 超过基线：{after} > {before}")
    return errors


def main() -> int:
    parser = argparse.ArgumentParser(description="设计系统采用度只读审计")
    parser.add_argument("--json", action="store_true", help="输出 JSON")
    parser.add_argument("--write-baseline", action="store_true", help="写入默认基线文件")
    parser.add_argument("--baseline", type=pathlib.Path, default=DEFAULT_BASELINE, help="基线 JSON 路径")
    parser.add_argument("--check", action="store_true", help="对比基线并在恶化时失败")
    args = parser.parse_args()

    result = collect()
    if args.write_baseline:
        args.baseline.parent.mkdir(parents=True, exist_ok=True)
        args.baseline.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(f"已写入基线：{args.baseline.relative_to(ROOT)}")
    if args.json:
        print(json.dumps(result, ensure_ascii=False, indent=2))
    elif not args.write_baseline or args.check:
        print_summary(result)
    if args.check:
        if not args.baseline.exists():
            print(f"缺少基线文件：{args.baseline}", file=sys.stderr)
            return 1
        baseline = json.loads(args.baseline.read_text(encoding="utf-8"))
        errors = compare(baseline, result)
        if errors:
            print(f"设计采用度门禁失败：共 {len(errors)} 项超过基线", file=sys.stderr)
            for error in errors:
                print(f"- {error}", file=sys.stderr)
            return 1
        print(f"设计采用度门禁通过：未超过基线 {args.baseline.relative_to(ROOT)}。")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
