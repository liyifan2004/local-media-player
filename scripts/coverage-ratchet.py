#!/usr/bin/env python3
"""Kover 覆盖率棘轮门禁：按包比较行覆盖率与基线，防止继续下降。

用法：
  python3 scripts/coverage-ratchet.py            打印按包行覆盖率
  python3 scripts/coverage-ratchet.py --check    与基线比较，任一包下降超过容差则退出码 1
  python3 scripts/coverage-ratchet.py --update   以当前报告重写基线

报告由 `./gradlew :app:koverXmlReportDebug` 生成（默认 app/build/reports/kover/reportDebug.xml）。
基线记录每个包的行覆盖率；报告区分 domain 与 Android 层，避免总量掩盖结构偏差。
"""

from __future__ import annotations

import argparse
import json
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_REPORT = ROOT / "app/build/reports/kover/reportDebug.xml"
DEFAULT_BASELINE = ROOT / "docs/backlog/audits/coverage-baseline.json"
DOMAIN_PREFIX = "com/liyifan/oneframe/domain"
TOLERANCE = 0.05


def read_packages(report: Path) -> dict[str, tuple[int, int]]:
    """返回 {包名: (覆盖行数, 未覆盖行数)}，按类级计数器汇总。"""
    root = ET.parse(report).getroot()
    packages: dict[str, list[int]] = defaultdict(lambda: [0, 0])

    def walk(node: ET.Element) -> None:
        for package in node.findall("package"):
            name = package.get("name") or "default"
            for klass in package.findall("class"):
                for counter in klass.findall("counter"):
                    if counter.get("type") == "LINE":
                        packages[name][0] += int(counter.get("covered", "0"))
                        packages[name][1] += int(counter.get("missed", "0"))
        for group in node.findall("group"):
            walk(group)

    walk(root)
    return {name: (covered, missed) for name, (covered, missed) in packages.items()}


def percent(covered: int, missed: int) -> float:
    total = covered + missed
    return round(100.0 * covered / total, 2) if total else 0.0


def summarize(packages: dict[str, tuple[int, int]]) -> dict:
    def block(entries: dict[str, tuple[int, int]]) -> dict:
        covered = sum(value[0] for value in entries.values())
        missed = sum(value[1] for value in entries.values())
        return {"covered": covered, "missed": missed, "line_percent": percent(covered, missed)}

    domain = {name: value for name, value in packages.items() if name.startswith(DOMAIN_PREFIX)}
    android = {name: value for name, value in packages.items() if not name.startswith(DOMAIN_PREFIX)}
    return {
        "tolerance": TOLERANCE,
        "total": block(packages),
        "groups": {"domain": block(domain), "android": block(android)},
        "packages": {
            name: {"covered": covered, "missed": missed, "line_percent": percent(covered, missed)}
            for name, (covered, missed) in sorted(packages.items())
        },
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Kover 覆盖率棘轮门禁")
    parser.add_argument("--report", type=Path, default=DEFAULT_REPORT)
    parser.add_argument("--baseline", type=Path, default=DEFAULT_BASELINE)
    parser.add_argument("--check", action="store_true", help="与基线比较，下降则失败")
    parser.add_argument("--update", action="store_true", help="以当前报告重写基线")
    args = parser.parse_args()

    if not args.report.is_file():
        print(f"未找到覆盖率报告：{args.report}（先运行 ./gradlew :app:koverXmlReportDebug）", file=sys.stderr)
        return 2

    current = summarize(read_packages(args.report))
    baseline = json.loads(args.baseline.read_text(encoding="utf-8")) if args.baseline.is_file() else None

    print(f"{'包':52} {'行覆盖%':>8} {'覆盖/总行':>14} {'较基线':>8}")
    for name, entry in current["packages"].items():
        delta = ""
        if baseline and name in baseline.get("packages", {}):
            diff = entry["line_percent"] - baseline["packages"][name]["line_percent"]
            delta = f"{diff:+.2f}"
        print(
            f"{name:52} {entry['line_percent']:8.2f} "
            f"{entry['covered']:7}/{entry['covered'] + entry['missed']:<6} {delta:>8}",
        )
    for key in ("domain", "android"):
        group = current["groups"][key]
        print(f"[{key}] 行覆盖 {group['line_percent']:.2f}%（{group['covered']}/{group['covered'] + group['missed']}）")
    total = current["total"]
    print(f"[total] 行覆盖 {total['line_percent']:.2f}%（{total['covered']}/{total['covered'] + total['missed']}）")

    if args.update:
        args.baseline.parent.mkdir(parents=True, exist_ok=True)
        args.baseline.write_text(json.dumps(current, ensure_ascii=False, indent=2, sort_keys=True) + "\n", encoding="utf-8")
        print(f"已更新基线：{args.baseline}")
        return 0

    if not args.check:
        return 0

    if baseline is None:
        print(f"未找到基线：{args.baseline}（先运行 --update 建立基线）", file=sys.stderr)
        return 2

    tolerance = float(baseline.get("tolerance", TOLERANCE))
    violations: list[str] = []
    if total["line_percent"] < baseline["total"]["line_percent"] - tolerance:
        violations.append(
            f"总量 {total['line_percent']:.2f}% 低于基线 {baseline['total']['line_percent']:.2f}%",
        )
    for name, entry in current["packages"].items():
        base = baseline["packages"].get(name)
        if base is None:
            continue
        if entry["line_percent"] < base["line_percent"] - tolerance:
            violations.append(f"{name} {entry['line_percent']:.2f}% 低于基线 {base['line_percent']:.2f}%")

    if violations:
        print("覆盖率棘轮门禁失败：", file=sys.stderr)
        for item in violations:
            print(f"  - {item}", file=sys.stderr)
        return 1
    print("覆盖率棘轮门禁通过：没有任何包的行覆盖率低于基线。")
    return 0


if __name__ == "__main__":
    sys.exit(main())
