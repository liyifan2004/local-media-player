# local-media-player

Android 本地音视频播放器（项目初期，名字暂用直白叫法，后面想好了再改）。

> 状态：界面与交互精修版 · 2026-12-16

## 定位

比系统文件管理器 / 默认视频播放器更顺手：先**按文件夹导入**、再**按层级浏览**、再**用现代播放器体验观看并自动记住进度**。
不是把整个系统目录摊开，而是只收纳你亲手选中的文件夹，并保留其内部的子文件夹层级。

## 已实现功能

### 1. 文件夹导入（保留层级）

- 应用内浏览系统存储的文件夹树（数据来自系统 MediaStore），面包屑显示当前路径，点击任意层级跳转
- 勾选某个文件夹即整夹导入：包含全部子文件夹与媒体文件，应用内完整还原相对层级
- 支持多选（互不嵌套的多个文件夹）；再次导入同一文件夹时去重并补充新增文件
- Android 13/14 运行时媒体权限，兼容 Android 14 的「部分照片/视频访问」并给出提示

### 2. 首页媒体库

- **主视觉继续观看卡片**：以当前条目真实缩略图作背景，叠加极光渐变遮罩，显示进度百分比、已看/剩余时间、进度条；一键「继续播放」与「下一个」
- **最近播放横向轨道**：带缩略图、时长角标与进度条的最近播放历史，点击直接进入播放
- **已导入文件夹封面网格**：双列（单个文件夹时通栏）封面拼图（最多 4 张真实缩略图），显示媒体数量、来源路径、视频/音频/子文件夹统计；封面右上角移除按钮带确认弹窗（不删原文件）
- 空库时展示渐进入引导页与导入按钮

### 3. 目录管理与层级跳转

- 点击文件夹进入目录浏览页：**网格 / 列表双视图切换**，子文件夹卡片（递归媒体数、子文件夹数）+ 当前目录媒体卡片
- 媒体卡片显示**真实视频缩略图**、时长角标、续播进度条与「已看到 mm:ss / 总时长」
- 顶部面包屑以导入文件夹为根显示**相对路径**（例如 `Trip › Season1`），点击任意一级直达；返回键逐级上移
- 按自然顺序排序（`ep2` 排在 `ep10` 前）
- 播放器顶部提供「目录」按钮，一键跳到当前视频所在目录

### 4. 播放器

- ExoPlayer 播放视频与音频；视频播放隐藏控制层时**自动进入沉浸式全屏**，显示控制层时恢复系统栏
- **自绘玻璃质感控制层**：圆形毛玻璃前后切集/快退 10 秒/播放暂停/快进 10 秒按钮、顶部返回与标题/相对路径、画面比例切换（适应屏幕 / 铺满裁剪 / 拉伸填充）、「目录」入口
- **自定义渐变进度条**：显示已缓冲轨道、发光滑块，支持点击定位与拖动预览
- **倍速底部弹层**：0.5x / 0.75x / 1x / 1.25x / 1.5x / 1.75x / 2x / 3x 胶囊选项，选中立即生效并提示
- **手势**：单击显示/隐藏控制层；双击左侧快退 10 秒、右侧快进 10 秒、中间播放/暂停；**左侧上下滑动调亮度、右侧上下滑动调音量**；**横向滑动预览并跳转进度**；手势实时显示玻璃 HUD
- 音频播放页：专用渐变背景、大尺寸封面卡片（优先内嵌封面，否则渐变音符占位）、标题与文件名
- 播放完毕弹层：重新播放 / 播放下一个 / 返回；文件失效或格式不支持时给出可读错误提示
- 视频播放中控制层 3.5 秒自动隐藏，屏幕常亮

### 5. 进度记录与续播

- 播放中每 1 秒落盘 + 切后台 + 离开页面时落盘
- 距片尾 3 秒内视为已看完，下次从头播；其余情况精确续播
- 首页卡片、最近播放轨道、目录网格与列表均显示续播进度；强杀应用重进后进度仍在

### 待补齐（后续迭代）

- 字幕轨道选择与外挂字幕加载
- 播放列表（自建列表、循环、随机）与自动连播开关
- 媒体库排序 / 搜索 / 筛选
- 长按 2 倍速、手势提示细化
- 修复已移动文件路径、SAF 补充导入系统媒体库之外的文件

## 界面与设计系统

- **极光深色主题**：深墨黑背景 + 青蓝主色 + 紫/暖橙辅助色，统一圆角（8/12/16/22/28dp）与紧凑字距的字体层级
- **真实缩略图**：自行实现的 `ThumbnailStore` 用 `MediaMetadataRetriever` 提取视频首秒帧与音频内嵌封面，内存 LRU（16MB）+ `cacheDir` JPEG 磁盘缓存，限制 2 路并发；加载完成 320ms 淡入，失败自动回退渐变图标占位
- **可复用组件**：`MediaThumbnail`、`PlayerSeekBar`、`PlayerGestureLayer` 统一首页/目录/播放器的视觉与交互语言
- **动效**：页面切换淡入上滑、控制层与 HUD 淡入缩放、卡片选中颜色过渡、按钮/缩略图淡入

## 技术选型

| 层 | 选择 | 理由 |
|---|---|---|
| 语言 | Kotlin 2.0.21（JDK 17） | Android 官方首选语言，空安全，协程原生支持 |
| UI | Jetpack Compose + Material 3（BOM 2024.12.01） | 声明式 UI，状态驱动，自绘播放器控制层与手势更直接 |
| 播放内核 | Media3 ExoPlayer 1.5.1 + media3-ui（仅渲染视图，关闭默认控制器） | 官方播放器，格式覆盖广，倍速/seek/画面比例能力现成 |
| 本地存储 | Room 2.6.1（KSP） | 导入文件夹、媒体条目、播放进度持久化，Flow 实时刷新首页与目录 |
| 缩略图 | MediaMetadataRetriever + LruCache + 磁盘缓存（无第三方图片库） | 内容 URI 视频帧提取无需额外依赖，缓存可控、包体最小 |
| 导航 | Navigation Compose 2.8.5 | 四屏导航 + 转场动画 |
| 媒体来源 | 系统 MediaStore + 运行时权限 | 直接得到 `RELATIVE_PATH` 目录信息，天然还原层级，无需 SAF 反复授权 |
| 构建 | AGP 8.7.3 + Gradle 8.11.1（Wrapper） | 稳定组合，compileSdk/targetSdk 35，minSdk 26 |
| 架构 | 单 Activity + 手动 DI（AppContainer）+ MVVM + 纯 Kotlin domain 规则 | 依赖少、边界清晰；业务规则全部可单元测试 |

选型细节与分层约定见 [CLAUDE.md](CLAUDE.md)（分形文档 L1）与 [docs/architecture.md](docs/architecture.md)。

## 验证状态

- 单元测试 34 个全部通过（续播规则、继续观看策略、导入目录树与计划、相对目录索引、自然排序、手势数学）
- `./gradlew lintDebug` 通过（0 error）
- 模拟器（Android 16 / arm64）实测验证：
  - 缩略图提取、缓存与首页主视觉卡片、最近播放轨道、文件夹拼图封面
  - 目录网格/列表视图切换、面包屑跳转、自然排序
  - 新版播放器：沉浸式全屏、玻璃控制层、自定义进度条、倍速底部弹层选 2x、双击快进 10 秒
  - 手势：右侧上滑音量 53%、左侧上滑亮度 67%、横向滑动进度预览跳转到 01:32
  - 音频播放页、播放完毕弹层、返回与重启后续播、导入页勾选与返回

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
