#!/usr/bin/env bash
# 发布新版本：递增 versionCode、写入 versionName、验证构建、提交并推送 tag、创建 GitHub Release（附带已签名 APK）。
# 依赖：keystore.properties + keystore 文件（均被 .gitignore 忽略）、gh CLI 已登录、当前位于干净的 main 分支。
set -euo pipefail
cd "$(dirname "$0")/.."

VERSION_NAME="${1:-}"
if [ -z "$VERSION_NAME" ]; then
  echo "用法: scripts/release.sh <versionName x.y.z> [发布说明]"
  exit 1
fi
if ! [[ "$VERSION_NAME" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "版本号格式必须为 x.y.z，例如 0.2.1"
  exit 1
fi
NOTES="${2:-一格 v$VERSION_NAME}"
if [ ! -f keystore.properties ]; then
  echo "缺少 keystore.properties（参考 keystore.properties.example）"
  exit 1
fi
if [ -n "$(git status --porcelain)" ]; then
  echo "工作区不干净，请先提交或清理改动"
  exit 1
fi
if [ "$(git rev-parse --abbrev-ref HEAD)" != "main" ]; then
  echo "请在 main 分支执行发布"
  exit 1
fi

export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"

python3 - "$VERSION_NAME" <<'PY'
import pathlib, re, sys
version = sys.argv[1]
path = pathlib.Path("app/build.gradle.kts")
text = path.read_text()
match = re.search(r"versionCode = (\d+)", text)
if not match:
    raise SystemExit("未找到 versionCode")
new_code = int(match.group(1)) + 1
text = re.sub(r"versionCode = \d+", f"versionCode = {new_code}", text, count=1)
text = re.sub(r'versionName = "[^"]+"', f'versionName = "{version}"', text, count=1)
path.write_text(text)
print(f"版本更新为 versionCode={new_code}, versionName={version}")
PY

./gradlew assembleDebug testDebugUnitTest lintDebug assembleRelease --console=plain

APK="app/build/outputs/apk/release/app-release.apk"
if [ ! -f "$APK" ]; then
  echo "未找到 Release APK: $APK"
  exit 1
fi
if [ ! -d "$ANDROID_HOME/build-tools" ]; then
  echo "未找到 Android SDK build-tools 目录：$ANDROID_HOME/build-tools；已中止发布，APK 保留在 $APK" >&2
  exit 1
fi
APKSIGNER=""
while IFS= read -r build_tools_version; do
  candidate="$ANDROID_HOME/build-tools/$build_tools_version/apksigner"
  if [ -x "$candidate" ]; then
    APKSIGNER="$candidate"
  fi
done < <(ls -1 "$ANDROID_HOME/build-tools" 2>/dev/null | sort -t. -k1,1n -k2,2n -k3,3n)
if [ -z "$APKSIGNER" ]; then
  echo "未找到可执行的 apksigner（$ANDROID_HOME/build-tools）；已中止发布，APK 保留在 $APK" >&2
  exit 1
fi
echo "使用 $APKSIGNER 校验 APK 签名"
if ! PATH="$JAVA_HOME/bin:$PATH" "$APKSIGNER" verify --verbose --print-certs "$APK"; then
  echo "APK 签名校验失败；已中止发布，APK 保留在 $APK" >&2
  exit 1
fi

git add app/build.gradle.kts
git commit -m "chore(release): v$VERSION_NAME"
git tag -a "v$VERSION_NAME" -m "v$VERSION_NAME"
git push origin main
git push origin "v$VERSION_NAME"
gh release create "v$VERSION_NAME" "$APK" --title "v$VERSION_NAME" --notes "$NOTES"
echo "已发布 v$VERSION_NAME：https://github.com/liyifan2004/oneframe-player/releases/tag/v$VERSION_NAME"
