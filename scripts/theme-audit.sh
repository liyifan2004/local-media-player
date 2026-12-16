#!/usr/bin/env bash
# 生成八套主题四屏巡检截图到 build/theme-audit/；传入 --compare 时与 docs/design-assets/theme-screens 基线做像素差异对比。
# 依赖：已连接模拟器/设备；对比模式额外需要 ImageMagick 的 magick 或 compare 命令。
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ADB="$ANDROID_HOME/platform-tools/adb"
OUT_DIR="build/theme-audit"
BASELINE_DIR="docs/design-assets/theme-screens"
REMOTE_DIR="/sdcard/Android/data/com.liyifan.oneframe/files/theme-audit"
COMPARE=0
if [ "${1:-}" = "--compare" ]; then
  COMPARE=1
fi
mkdir -p "$OUT_DIR"
./gradlew installDebug installDebugAndroidTest >/dev/null
"$ADB" shell am instrument -w -e class \
  com.liyifan.oneframe.ui.theme.ThemeAuditScreenshotTest \
  com.liyifan.oneframe.test/androidx.test.runner.AndroidJUnitRunner
"$ADB" pull "$REMOTE_DIR/." "$OUT_DIR/" >/dev/null
echo "已输出全部主题四屏与字号巡检截图到 $OUT_DIR/"

if [ "$COMPARE" = "1" ]; then
  if command -v magick >/dev/null 2>&1; then
    IMAGEMAGICK="magick"
  elif command -v compare >/dev/null 2>&1; then
    IMAGEMAGICK="compare"
  else
    echo "缺少 ImageMagick（magick/compare），无法执行像素对比。" >&2
    exit 1
  fi
  THRESHOLD="${THEME_AUDIT_RMSE_THRESHOLD:-0.03}"
  FAILED=0
  shopt -s nullglob
  for generated in "$OUT_DIR"/*.jpg; do
    base_name="$(basename "$generated")"
    case "$base_name" in
      font_*) baseline="$BASELINE_DIR/font/$base_name" ;;
      folder_*) baseline="$BASELINE_DIR/folder/$base_name" ;;
      home_*) baseline="$BASELINE_DIR/home/$base_name" ;;
      player_*) baseline="$BASELINE_DIR/player/$base_name" ;;
      *) baseline="$BASELINE_DIR/settings/$base_name" ;;
    esac
    if [ ! -f "$baseline" ]; then
      echo "缺少基线：$baseline" >&2
      FAILED=1
      continue
    fi
    if [ "$IMAGEMAGICK" = "magick" ]; then
      metric="$("$IMAGEMAGICK" compare -metric RMSE "$generated" "$baseline" null: 2>&1 || true)"
    else
      metric="$("$IMAGEMAGICK" -metric RMSE "$generated" "$baseline" null: 2>&1 || true)"
    fi
    normalized="$(printf '%s' "$metric" | sed -n 's/.*(\([0-9.]*\)).*/\1/p')"
    if [ -z "$normalized" ]; then
      normalized="0"
    fi
    over="$(python3 - "$normalized" "$THRESHOLD" <<'PY'
import sys
value = float(sys.argv[1])
threshold = float(sys.argv[2])
print("1" if value > threshold else "0")
PY
)"
    if [ "$over" = "1" ]; then
      echo "像素差异超阈值：$base_name RMSE=$normalized > $THRESHOLD（基线 $baseline）" >&2
      FAILED=1
    else
      echo "OK $base_name RMSE=$normalized"
    fi
  done
  if [ "$FAILED" != "0" ]; then
    echo "主题巡检像素对比失败，请检查差异并决定更新基线。" >&2
    exit 1
  fi
  echo "主题巡检像素对比通过（阈值 $THRESHOLD）。"
fi
