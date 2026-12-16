# local-media-player

Android 本地音视频播放器（项目初期，名字暂用直白叫法，后面想好了再改）。

> 状态：文件夹层级导入 + 目录浏览 + 现代播放控制 + 续播/继续观看 已跑通 · 2026-12-16

## 定位

比系统文件管理器 / 默认视频播放器更顺手：先**按文件夹导入**、再**按层级浏览**、再**用现代播放控制观看并自动记住进度**。
不是把整个系统目录摊开，而是只收纳你亲手选中的文件夹，并保留其内部的子文件夹层级。

## 已实现功能

### 1. 文件夹导入（保留层级）

- 应用内浏览系统存储的文件夹树（数据来自系统 MediaStore），面包屑显示当前路径，点击任意层级跳转
- 勾选某个文件夹即整夹导入：包含全部子文件夹与媒体文件，应用内完整还原相对层级
- 支持多选（互不嵌套的多个文件夹）；再次导入同一文件夹时去重并补充新增文件
- Android 13/14 运行时媒体权限，兼容 Android 14 的「部分照片/视频访问」并给出提示

### 2. 首页媒体库

- **继续观看 / 接下来观看卡片**：最近播放未看完 → 一键继续该视频，并提供「下一个」按钮直达同目录下一集；最近看完 → 自动指向同目录下一个；若已是最后一集则回退到最近未看完的条目
- 展示所有已导入文件夹（名称、来源路径、视频/音频数量、子文件夹数）；点击进入目录，垃圾桶按钮确认后移除导入记录（不删原文件）

### 3. 目录管理与层级跳转

- 点击文件夹进入目录浏览页：子文件夹卡片（递归媒体数、子文件夹数）+ 当前目录的媒体列表
- 顶部面包屑显示**相对导入文件夹的路径**（例如 `Trip › Season1`），点击任意一级直达；返回键逐级上移
- 列表按自然顺序排序（`ep2` 排在 `ep10` 前）
- 播放器顶部提供「目录」按钮，一键跳到当前视频所在目录

### 4. 播放器

- ExoPlayer 播放视频与音频（音频显示专用封面布局）
- 自绘控制层：播放/暂停、快退 10 秒、快进 10 秒、进度条拖动、倍速（0.5x / 0.75x / 1x / 1.25x / 1.5x / 1.75x / 2x / 3x）、上一个/下一个、重新播放
- 手势：单击显示/隐藏控制层，双击左侧快退 10 秒、右侧快进 10 秒、中间播放/暂停；播放时控制层 3.5 秒自动隐藏，屏幕常亮
- 播放完毕弹层：重新播放 / 播放下一个 / 返回
- 文件被移动或格式不支持时给出可读错误提示

### 5. 进度记录与续播

- 播放中每 1 秒落盘 + 切后台 + 离开页面时落盘
- 距片尾 3 秒内视为已看完，下次从头播；其余情况精确续播
- 目录列表与首页卡片显示「已看到 mm:ss / 总时长」和进度条；强杀应用重进后进度仍在

### 待补齐（后续迭代）

- 手势调节亮度 / 音量、手势横向拖动进度
- 字幕轨道选择与加载
- 播放列表（自建列表、循环、随机）与自动连播开关
- 媒体缩略图、排序/搜索/筛选
- 修复已移动文件路径、SAF 补充导入系统媒体库之外的文件

## 技术选型

| 层 | 选择 | 理由 |
|---|---|---|
| 语言 | Kotlin 2.0.21（JDK 17） | Android 官方首选语言，空安全，协程原生支持 |
| UI | Jetpack Compose + Material 3（BOM 2024.12.01） | 声明式 UI，状态驱动，自绘播放器控制层与手势更直接 |
| 播放内核 | Media3 ExoPlayer 1.5.1 + media3-ui（仅渲染视图，关闭默认控制器） | 官方播放器，格式覆盖广，倍速/seek/字幕能力现成 |
| 本地存储 | Room 2.6.1（KSP） | 导入文件夹、媒体条目、播放进度持久化，Flow 实时刷新首页与目录 |
| 导航 | Navigation Compose 2.8.5 | 首页 → 导入 → 目录浏览 → 播放器四屏导航 |
| 媒体来源 | 系统 MediaStore + 运行时权限 | 直接得到 `RELATIVE_PATH` 目录信息，天然还原层级，无需 SAF 反复授权 |
| 构建 | AGP 8.7.3 + Gradle 8.11.1（Wrapper） | 稳定组合，compileSdk/targetSdk 35，minSdk 26 |
| 架构 | 单 Activity + 手动 DI（AppContainer）+ MVVM + 纯 Kotlin domain 规则 | 依赖少、边界清晰；业务规则全部可单元测试 |

选型细节与分层约定见 [CLAUDE.md](CLAUDE.md)（分形文档 L1）与 [docs/architecture.md](docs/architecture.md)。

## 验证状态

- 单元测试 31 个全部通过（续播规则、继续观看策略、导入目录树与计划、相对目录索引、自然排序）
- `./gradlew lintDebug` 通过（0 error）
- 模拟器（Android 16 / arm64）手工验证：
  - 文件夹树导入 `Movies/Trip`（含 Season1 / Season2 / trailer）与 `Music/Trip`
  - 首页继续观看卡片、重启后一键续播、目录树逐级进入、面包屑跳转、播放器「目录」按钮
  - 倍速 2x、快进/快退 10 秒、播放下一个、播放完毕弹层、音频播放、进度落盘与强杀重进续播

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
用 `android emulator --sdk=$ANDROID_HOME start medium_phone` 启动；无窗口模式加 `--headless`。

> 本机排障：若 `adb` 报 `could not install *smartsocket* listener: Address already in use`（5037 端口异常），
> 在命令前加 `ANDROID_ADB_SERVER_PORT=5038` 即可（本次模拟器验证即使用 5038 端口）。
