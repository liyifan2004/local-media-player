#!/usr/bin/env bash
# 发布前统一门禁：文档同构、设计采用度基线、单元测试与 Lint；传 --with-device-tests 时追加仪器测试与主题巡检。
set -euo pipefail
cd "$(dirname "$0")/.."

WITH_DEVICE_TESTS=0
for arg in "$@"; do
  case "$arg" in
    --with-device-tests)
      WITH_DEVICE_TESTS=1
      ;;
    *)
      echo "未知参数：$arg" >&2
      echo "用法: scripts/preflight.sh [--with-device-tests]" >&2
      exit 1
      ;;
  esac
done

export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"

echo "==> 文档同构门禁（scripts/docs-gate.py）"
python3 scripts/docs-gate.py

echo "==> 设计系统采用度基线（scripts/design-adoption-audit.py --check）"
python3 scripts/design-adoption-audit.py --check

echo "==> 单元测试与 Lint"
./gradlew testDebugUnitTest lintDebug --console=plain

mkdir -p build
if [ "$WITH_DEVICE_TESTS" = "1" ]; then
  echo "==> 仪器测试（./gradlew connectedDebugAndroidTest）"
  ./gradlew connectedDebugAndroidTest --console=plain
  echo "==> 主题巡检像素对比（./scripts/theme-audit.sh --compare）"
  ./scripts/theme-audit.sh --compare
  rm -f build/preflight-skip-reason.txt
else
  SKIP_REASON="未传入 --with-device-tests：跳过 connectedDebugAndroidTest 与 theme-audit.sh --compare，需在带模拟器/设备的环境显式运行。"
  printf '%s\n' "$SKIP_REASON" > build/preflight-skip-reason.txt
  echo "==> $SKIP_REASON"
fi

echo "preflight 通过。"
