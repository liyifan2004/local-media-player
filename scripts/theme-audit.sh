#!/usr/bin/env bash
# 生成并拉取八套主题设置页巡检截图到 build/theme-audit/。
# 依赖：已连接模拟器/设备；脚本会自动安装 debug 与 androidTest APK 后运行截图测试。
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ADB="$ANDROID_HOME/platform-tools/adb"
OUT_DIR="build/theme-audit"
REMOTE_DIR="/sdcard/Android/data/com.liyifan.oneframe/files/theme-audit"
mkdir -p "$OUT_DIR"
./gradlew installDebug installDebugAndroidTest >/dev/null
"$ADB" shell am instrument -w -e class \
  com.liyifan.oneframe.ui.theme.ThemeAuditScreenshotTest \
  com.liyifan.oneframe.test/androidx.test.runner.AndroidJUnitRunner
"$ADB" pull "$REMOTE_DIR/." "$OUT_DIR/" >/dev/null
echo "已输出八套主题巡检截图到 $OUT_DIR/"
ls -1 "$OUT_DIR"/*.jpg 2>/dev/null || true
