#!/usr/bin/env bash
# 发布新版本：递增 versionCode、更新 libs.versions.toml 的 appVersionName、运行发布门禁与构建、校验签名、
# 先创建 draft Release 并上传 APK，再原子推送 main 与 tag，最后发布 draft。
# 依赖：keystore.properties + keystore 文件（均被 .gitignore 忽略）、gh CLI 已登录、当前位于干净的 main 分支。
set -euo pipefail
cd "$(dirname "$0")/.."

if [ "$#" -lt 1 ]; then
  echo "用法: scripts/release.sh <versionName x.y.z> [发布说明] [--with-device-tests]"
  exit 1
fi
VERSION_NAME="$1"
shift
NOTES=""
WITH_DEVICE_TESTS=0
for arg in "$@"; do
  case "$arg" in
    --with-device-tests)
      WITH_DEVICE_TESTS=1
      ;;
    *)
      if [ -z "$NOTES" ]; then
        NOTES="$arg"
      else
        echo "未知参数：$arg" >&2
        echo "用法: scripts/release.sh <versionName x.y.z> [发布说明] [--with-device-tests]" >&2
        exit 1
      fi
      ;;
  esac
done

if ! [[ "$VERSION_NAME" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "版本号格式必须为 x.y.z，例如 0.2.1"
  exit 1
fi
NOTES="${NOTES:-一格 v$VERSION_NAME}"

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
if ! command -v gh >/dev/null 2>&1; then
  echo "未找到 gh CLI，无法创建 GitHub Release"
  exit 1
fi
if ! gh auth status >/dev/null 2>&1; then
  echo "gh 未登录或认证失效，请先执行 gh auth login"
  exit 1
fi

echo "==> 同步远端 main 并检查发布前置条件"
git fetch origin main --quiet
BASE_SHA="$(git rev-parse HEAD)"
if [ "$BASE_SHA" != "$(git rev-parse origin/main)" ]; then
  echo "本地 main 与 origin/main 不一致，请先同步远端提交再发布"
  exit 1
fi
if [ -n "$(git ls-remote --tags origin "refs/tags/v$VERSION_NAME")" ]; then
  echo "远端已存在 tag v$VERSION_NAME，已中止发布"
  exit 1
fi
if gh release view "v$VERSION_NAME" >/dev/null 2>&1; then
  echo "远端已存在 Release v$VERSION_NAME，已中止发布"
  exit 1
fi

export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"

BUILD_FILE="app/build.gradle.kts"
VERSION_FILE="gradle/libs.versions.toml"
BUILD_BACKUP_FILE="$(mktemp "${TMPDIR:-/tmp}/oneframe-build-gradle.XXXXXX")"
VERSION_BACKUP_FILE="$(mktemp "${TMPDIR:-/tmp}/oneframe-libs-versions.XXXXXX")"
cp "$BUILD_FILE" "$BUILD_BACKUP_FILE"
cp "$VERSION_FILE" "$VERSION_BACKUP_FILE"
COMMITTED=0
PUSHED=0
DRAFT_CREATED=0

cleanup() {
  local status=$?
  if [ "$COMMITTED" = "1" ] && [ "$PUSHED" = "0" ]; then
    git tag -d "v$VERSION_NAME" >/dev/null 2>&1 || true
    git reset --hard "$BASE_SHA" >/dev/null 2>&1 || true
    COMMITTED=0
  fi
  if [ "$COMMITTED" = "0" ]; then
    cp "$BUILD_BACKUP_FILE" "$BUILD_FILE" 2>/dev/null || true
    cp "$VERSION_BACKUP_FILE" "$VERSION_FILE" 2>/dev/null || true
    if [ "$status" -ne 0 ]; then
      echo "发布失败：已恢复 $BUILD_FILE 与 $VERSION_FILE 到修改前状态。" >&2
    fi
  fi
  if [ "$DRAFT_CREATED" = "1" ] && [ "$PUSHED" = "0" ]; then
    if gh release delete "v$VERSION_NAME" --yes >/dev/null 2>&1; then
      echo "发布失败：已清理远端草稿 Release v$VERSION_NAME。" >&2
    else
      echo "警告：未能自动清理远端草稿 Release v$VERSION_NAME，请手动检查。" >&2
    fi
    if [ -n "$(git ls-remote --tags origin "refs/tags/v$VERSION_NAME" 2>/dev/null || true)" ]; then
      git push origin ":refs/tags/v$VERSION_NAME" >/dev/null 2>&1 || true
    fi
  fi
  rm -f "$BUILD_BACKUP_FILE" "$VERSION_BACKUP_FILE"
  exit "$status"
}
trap cleanup EXIT

python3 - "$VERSION_NAME" <<'PY'
import pathlib, re, sys
version = sys.argv[1]
build_path = pathlib.Path("app/build.gradle.kts")
version_path = pathlib.Path("gradle/libs.versions.toml")
build_text = build_path.read_text(encoding="utf-8")
version_text = version_path.read_text(encoding="utf-8")
code_match = re.search(r"versionCode = (\d+)", build_text)
if not code_match:
    raise SystemExit("未找到 app/build.gradle.kts 中的 versionCode")
if "versionName = libs.versions.appVersionName.get()" not in build_text:
    raise SystemExit("app/build.gradle.kts 必须从 libs.versions.appVersionName 读取 versionName")
name_matches = re.findall(r'(?m)^appVersionName = "([^"]+)"$', version_text)
if len(name_matches) != 1:
    raise SystemExit('gradle/libs.versions.toml 必须且只能有一行 appVersionName = "x.y.z"')
current_name = name_matches[0]
def parse(raw: str) -> tuple[int, ...]:
    return tuple(int(part) for part in raw.split("."))
if parse(version) <= parse(current_name):
    raise SystemExit(f"versionName 必须递增：{current_name} -> {version}")
new_code = int(code_match.group(1)) + 1
build_text = re.sub(r"versionCode = \d+", f"versionCode = {new_code}", build_text, count=1)
version_text = re.sub(
    r'(?m)^appVersionName = "[^"]+"$',
    f'appVersionName = "{version}"',
    version_text,
    count=1,
)
build_path.write_text(build_text, encoding="utf-8")
version_path.write_text(version_text, encoding="utf-8")
print(f"版本更新为 versionCode={new_code}, versionName={version}（原 {current_name}）")
PY

PREFLIGHT_ARGS=()
if [ "$WITH_DEVICE_TESTS" = "1" ]; then
  PREFLIGHT_ARGS+=(--with-device-tests)
fi
echo "==> 运行发布前统一门禁"
./scripts/preflight.sh "${PREFLIGHT_ARGS[@]}"

echo "==> 构建 Debug 与 Release APK"
./gradlew assembleDebug assembleRelease --console=plain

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

git add "$BUILD_FILE" "$VERSION_FILE"
git commit -m "chore(release): v$VERSION_NAME"
git tag -a "v$VERSION_NAME" -m "v$VERSION_NAME"
COMMITTED=1

echo "==> 创建草稿 Release 并上传 APK（此时尚未推送 main/tag）"
if ! gh release create "v$VERSION_NAME" "$APK" --draft --target main \
  --title "v$VERSION_NAME" --notes "$NOTES"; then
  echo "创建草稿 Release 失败；已中止且未推送 main 与 tag。" >&2
  exit 1
fi
DRAFT_CREATED=1
if [ -n "$(git ls-remote --tags origin "refs/tags/v$VERSION_NAME")" ]; then
  echo "草稿创建后远端意外出现 tag v$VERSION_NAME，已中止并清理草稿。" >&2
  exit 1
fi

echo "==> 原子推送 main 与 tag v$VERSION_NAME"
git push --atomic origin main "refs/tags/v$VERSION_NAME"
PUSHED=1

echo "==> 发布草稿 Release v$VERSION_NAME"
if ! gh release edit "v$VERSION_NAME" --draft=false; then
  echo "远端 main 与 tag 已推送，草稿 Release 已保留；请执行 gh release edit v$VERSION_NAME --draft=false 完成发布。" >&2
  exit 1
fi
echo "已发布 v$VERSION_NAME：https://github.com/liyifan2004/oneframe-player/releases/tag/v$VERSION_NAME"
