# local-media-player

Android 本地音视频播放器（项目初期，名字暂用直白叫法，后面想好了再改）。

> 状态：最小闭环可用 · 2026-12-16

## 定位

比系统文件管理器 / 默认视频播放器更顺手：先**导入**、再**管理**、再**播放**。
不是把文件夹目录原样摊开，而是把用户选中的音视频收进自己的媒体库。

## 功能需求

### 1. 导入与播放

- 从本地文件夹中**选择性导入**音视频文件，一次性收进媒体库
- 媒体库独立于原目录结构，导入后在应用内浏览、播放

### 2. 播放管理

- 记录每个文件的播放进度（退出后再进可续播）
- 播放顺序 / 播放列表管理（顺序、循环、随机等）
- 常见播放器能力：倍速、字幕、手势调节亮度音量进度等（逐步补齐）

### 3. 整体目标

- 比系统自带播放器更方便，具备现代视频播放器的常用功能

## 技术选型

| 层 | 选择 | 理由 |
|---|---|---|
| 语言 | Kotlin 2.0.21（JDK 17） | Android 官方首选语言，空安全，协程原生支持 |
| UI | Jetpack Compose + Material 3（BOM 2024.12.01） | 声明式 UI，状态驱动，后续做手势/倍速浮层更快 |
| 播放内核 | Media3 ExoPlayer 1.5.1 + media3-ui | 官方播放器，格式覆盖广，控制器、字幕、倍速能力现成 |
| 本地存储 | Room 2.6.1（KSP） | 媒体库条目和播放进度的持久化，支持 Flow 实时刷新 |
| 导航 | Navigation Compose 2.8.5 | 媒体库 → 导入 → 播放器三屏导航 |
| 媒体来源 | 系统 MediaStore + 运行时权限 | 无需 SAF 反复授权，天然支持按文件夹分组勾选 |
| 构建 | AGP 8.7.3 + Gradle 8.11.1（Wrapper） | 稳定组合，compileSdk/targetSdk 35，minSdk 26 |
| 架构 | 单 Activity + 手动 DI（AppContainer）+ MVVM | 依赖少、边界清晰；数据统一走 MediaRepository |

选型细节与分层约定见 [CLAUDE.md](CLAUDE.md)（分形文档 L1）。

## 当前进度（最小闭环）

- [x] 环境就绪：JDK 17、Android SDK（platform 35 / build-tools 35.0.1）、adb、模拟器
- [x] 导入：按文件夹分组展示本机音视频，支持整文件夹勾选、单文件勾选、全选，确认后写入媒体库（同 URI 去重）
- [x] 媒体库：独立列表，显示类型/文件夹/时长/续播进度，可移除条目（不删原文件）
- [x] 播放：ExoPlayer 播放视频与音频，顶部显示标题，播放结束或文件失效有提示
- [x] 进度记忆：播放中每秒落盘 + 暂停/离开页面落盘；距片尾 3 秒内视为看完，下次从头播
- [ ] 播放列表与顺序控制（顺序 / 循环 / 随机）
- [ ] 倍速、字幕、手势调节亮度 / 音量 / 进度
- [ ] 媒体库排序、搜索、分组

## 本机构建与运行

本机工具链装在用户目录与 Homebrew（无需 sudo）：

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export ANDROID_HOME=$HOME/Library/Android/sdk
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:/opt/homebrew/share/android-commandlinetools/cmdline-tools/latest/bin:$JAVA_HOME/bin:$PATH"

# 编译 Debug APK
./gradlew assembleDebug
# 单元测试
./gradlew testDebugUnitTest
# 静态检查
./gradlew lintDebug
# 安装到已连接的设备或模拟器
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`local.properties`（已 gitignore）写入 `sdk.dir=/Users/liyifan/Library/Android/sdk`。

模拟器：已创建 AVD `medium_phone`（Android 16 / google_apis_playstore / arm64）。
用 `android emulator --sdk=$ANDROID_HOME start medium_phone` 启动；无界面模式加 `--headless`。
