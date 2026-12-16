# 一格播放器（OneFrame Player）

Android 本地音视频播放器。中文名「一格」，英文名 OneFrame，仓库名 oneframe-player。

> 状态：v0.4.48（目录偏好持久化 + 播放页拆分/混合队列测试）· 2026-12-17

## 定位

比系统文件管理器 / 默认视频播放器更顺手：先**按文件夹导入**、再**按层级浏览**、再**用现代播放器体验观看并自动记住进度**。
不是把整个系统目录摊开，而是只收纳你亲手选中的文件夹，并保留其内部的子文件夹层级。

## 已实现功能

### 1. 文件夹导入（保留层级）

- 应用内浏览系统存储的文件夹树（数据来自系统 MediaStore），面包屑显示当前路径，点击任意层级跳转
- 勾选某个文件夹即整夹导入：包含全部子文件夹与媒体文件，应用内完整还原相对层级
- 支持多选（互不嵌套）；重复导入去重并补充新增文件
- **系统文件夹搜索**：导入页可按目录名（含 `/` 按相对路径）搜索定位文件夹，结果保留祖先层级上下文，隐藏的已勾选文件夹仍计入导入计划；底部汇总栏实时预览已选文件夹的预计总占用大小；已导入文件夹在树与搜索结果中显示「已导入」/「已包含在已导入中」标记
- 首页文件夹卡菜单支持「重命名显示名称」「重新扫描更新」；重命名仅改显示名不影响原路径与媒体；设置页支持恢复默认设置（仅重置设置，不影响媒体库与进度）；可查看媒体库统计概览（条目/音视频数/总占用/占用最多文件夹）、检查并清理原始文件已丢失的失效媒体条目（不删除真实文件、权限不足安全中止），并查看、清除缩略图缓存
- Android 13/14 运行时媒体权限，兼容 Android 14 部分照片/视频授权并提示

### 2. 首页媒体库与目录浏览

- **主视觉继续观看卡片**（真实缩略图背景、进度百分比、继续播放/下一个）
- **最近播放横向轨道**、**已导入文件夹双列封面拼图网格**（横屏自动增列）
- 目录页：相对导入文件夹的**面包屑路径**可点任意层级跳转；子文件夹卡片；媒体卡片带缩略图、时长与续播进度；**网格 / 列表双视图切换**
- **播放全部 / 随机播放**：目录页顶栏可按当前排序、筛选、搜索或标签过滤后的可见列表顺序播放或洗牌播放
- **当前文件夹内搜索**：标题/文件名不区分大小写，支持「包含子文件夹」递归开关与结果计数，可与观看状态/类型/仅收藏筛选叠加；返回键依次退出多选、清空搜索、收起搜索、上移目录
- 多选模式可批量收藏或批量从媒体库移除（确认弹窗说明不会删除设备原始文件，同时清理缩略图缓存与外挂字幕关联；移除后 Snackbar 支持「撤销」恢复媒体库记录）
- **屏幕方向偏好**：设置页可选跟随系统 / 锁定横屏 / 锁定竖屏，仅播放页生效，离开恢复系统方向并纳入设置备份
- **字幕样式**：字幕大小（小/标准/大/超大）、背景（无/黑色描边/半透明/实底）与文字颜色（白/黄/青/绿）实时生效并纳入设置备份
- **我的收藏聚合页**：首页「我的收藏」查看全部，按位置分组展示全部/视频/音频收藏及计数，支持按标签筛选与五种字段升降序排序、播放与取消收藏
- 播放历史每条记录更多菜单支持「标记为已看完」「重置观看进度（归零并移出历史）」与「从历史中移除」，移除后 Snackbar 支持「撤销」恢复原时间位置
- **媒体标签**：设置页「标签管理」支持按名称搜索、新建/重命名/删除/合并标签并显示关联媒体数；目录多选操作栏可为所选媒体批量添加或取消标签（三态勾选、弹层内可快速新建）；目录页筛选栏可按标签筛选（与观看状态/类型/收藏/搜索叠加）
- **字体大小**：设置页外观分组可选小/标准/大/超大四档应用内字体倍率，与系统字体缩放叠加并即时生效，纳入设置备份
- 全局搜索与目录内搜索结果对标题、位置标签中的命中关键词高亮加粗（多词、忽略大小写）；搜索支持多词 AND（如「电影 第一集」顺序不限、跨标题/文件名，最多 8 词），筛选新增「仅收藏」与按标签筛选、五种字段升降序排序菜单，空结果可一键清除筛选
- 自然排序（`ep2` 在 `ep10` 前）；排序字段、升降序与网格/列表视图偏好持久化记忆；播放器「目录」按钮一键跳转所在目录

### 3. 播放器核心交互

- **倍速**：
  - 10 档预设（0.5x–4x）+ 0.25x–4x **滑杆自由调节** + **±0.05x 微调按钮** + 恢复 1x
  - **长按画面临时 2x 倍速**，松手恢复原速；长按中顶部显示持久提示
  - **倍速生效范围可设置**：「仅当前音视频」或「全局记住上次倍速」（默认全局，跨集/重进/重启保持）
- **双击快进/快退**：左侧 38% 快退、右侧 38% 快进、中间播放暂停；步长可设 5/10/15/30 秒，中心快进/快退按钮与双击共用步长
- **手势**：单击显隐控制层；**左侧上下滑动调亮度**（离开恢复）；**右侧上下滑动调节应用内音量 0–200%**；**横向滑动预览并跳转进度**
- **应用内音量增益**：0–100% 调播放器音量（可低于系统最小音量）；100–200% 启用 PCM16 软件增益（最高 2 倍，削波保护），突破系统最大音量限制；也可点底部音量胶囊用滑杆/预设调节；音量设置跨播放会话持久化
- **音频均衡器**：5 个预设与自定义 5 段频率（60 Hz–14 kHz）±15 dB 滑杆实时调节，拖动后自动识别匹配预设，启用状态/预设/自定义增益跨会话持久化并纳入设置备份，设备不支持时安全降级
- **播完自动下一集**：设置页可关闭自动切集（关闭后播完停在结束页，单曲循环仍重播），纳入设置备份
- **随机播放队列**：队列弹层可切换随机播放，保留当前项位置并洗牌其余队列；关闭恢复原始顺序；与单曲循环/列表循环叠加
- **播放错误恢复**：错误遮罩显示中文友好原因与详情，可一键重试播放、播放下一个或返回媒体库
- **播放手势开关**：设置页可独立关闭横向滑动调进度、双击快进/快退、长按临时倍速并纳入设置备份
- **触控锁定防误触**：播放页底部锁形按钮一键锁定；锁定时隐藏全部控制层并禁用手势，单击屏幕出现解锁浮层或按返回键解锁
- **长按连续跳转**：中心快退/快进按钮长按 350ms 后每 150ms 连续按当前步长跳转，松手即停
- **触觉反馈**：长按倍速开始/结束与双击快进快退触发系统触觉反馈
- **视频截图**：队列弹层「媒体信息」区可保存当前视频画面为 PNG；Android 10+ 写入相册 `Pictures/OneFrame`，旧版本写入应用专属图片目录
- **媒体技术信息**：队列弹层显示视频分辨率/编码/码率与音频编码/声道/采样率/码率
- **分享媒体文件 / 用其他应用打开**：队列弹层「媒体信息」区可分享当前媒体文件或交给外部应用打开
- **分享播放时间点**：队列弹层「媒体信息」区生成含标题、进度与相对路径的文本并调起系统分享面板
- **定时停止播放**：15/30/45/60 分钟、1–180 分钟自定义步进时长或「播完当前媒体后停止」，顶部与底部显示倒计时，到点自动暂停
- **息屏 / 切后台继续播放**：前台播放服务 + 媒体通知（播放/暂停/停止）+ 仅在播放时持有的局部唤醒锁
- **横竖屏适配**：播放器控制层/弹层自适应，横屏音频改为左侧封面信息栏；首页/目录网格按宽度自动增列；旋转不重建 Activity
- 沉浸式全屏、深色遮罩控制层、自定义进度条（已播/缓冲/底轨三层 + 拖动时间气泡 + 48dp 热区）、画面比例切换（适应/铺满/拉伸）、音频专属封面页（竖屏控件靠近底栏、横屏左封面信息栏）、播完弹层、错误提示

### 4. 主题与长时间使用

- **八套自建浅深主题**（全部不含蓝色系，详见 docs/design-system.md），设置页即时切换并持久化：
  - 锌白石墨（默认，浅色）：shadcn/ui 风格中性 Zinc 灰阶 + 近黑主色 + 发丝描边
  - 锌夜石墨（深色）：深 Zinc 灰阶 + 近白主色
  - 宣纸朱砂（浅色）：暖纸底 + 墨色文字 + 朱砂强调
  - 墨夜鎏金（深色）：暖墨底 + 黄铜强调
  - 松烟柿渋（深色）：松墨绿底 + 柿渋橘强调
  - 月白竹青（浅色）：月白底 + 深竹青强调
  - 藕粉梅子（浅色）：灰粉纸底 + 梅子紫红强调
  - 夜莓酒红（深色）：近黑紫底 + 莓果玫瑰强调
- 无装饰性彩色渐变；仅视频/缩略图上保留中性黑色可读性遮罩；卡片与顶栏统一 1dp 发丝描边
- **设置页**：八套主题配色、倍速生效范围、双击步长、长按倍速说明、**视频播放时保持亮屏**开关、**息屏/切后台继续播放**开关
- 统一字体层级（标题 SemiBold、时间与数值等宽数字）、**4dp 网格全局间距 Token**、圆角阶梯更新为 6/10/12/16/24dp；通用组件库新增延迟加载指示器（180ms 防闪现）、进度/倍速/音量磁吸档位、播放/暂停乐观更新、目录滚动位置记忆、48dp 面包屑热区与分级触觉反馈；全部主题对比度经单元测试门禁达 WCAG AA

### 5. 应用内自动更新

- 通过公开 GitHub Releases（`liyifan2004/oneframe-player`）检查新版本，应用内不保存任何 token 或密钥
- 前台恢复时立即检查（60 秒节流）；WorkManager 约每 15 分钟后台检查一次
- 发现新版本后：Wi‑Fi/不计费网络立即静默下载到应用目录；移动网络下排队等待连接 Wi‑Fi 自动下载
- 下载后校验包名、`versionCode`、`versionName`，通过后应用内弹出「新版本已就绪」对话框与设置页「立即更新」按钮
- 一键更新通过 FileProvider + 系统安装器安装；首次需允许「安装未知应用」（自动跳转设置页，返回后自动继续安装）
- 正式 APK 使用独立 release 密钥签名（`keystore/`、`keystore.properties` 均被 gitignore）；通过 `scripts/release.sh` 一键递增版本、构建、推送并发布 GitHub Release

### 6. 进度记录与续播

- 播放中每 1 秒落盘 + 切后台 + 离开页面时落盘；距片尾 3 秒视为已看完
- 首页、最近播放、目录网格/列表均显示续播进度；强杀应用重进后进度仍在

### 待补齐（后续迭代）

- 字幕轨道选择与外挂字幕加载
- 播放列表（自建列表、循环、随机）与自动连播开关
- 升级 MediaSession（通知栏进度条、锁屏与系统媒体中心集成）
- 更丰富的端到端场景（多集切换、倍速/音量/定时链路）与截图回归
- 媒体库排序、搜索、筛选；真机 ROM 适配

## 技术选型

| 层 | 选择 | 理由 |
|---|---|---|
| 语言 | Kotlin 2.0.21（JDK 17） | 官方首选，空安全，协程原生支持 |
| UI | Jetpack Compose + Material 3（BOM 2024.12.01） | 声明式自绘控制层/手势/主题切换 |
| 播放内核 | Media3 ExoPlayer 1.5.1 + media3-ui | 支持自定义 `AudioProcessor` 增益处理器与 `PlayerView` 渲染 |
| 本地存储 | Room 2.6.1（文件夹/条目/进度）+ SharedPreferences（设置） | 媒体库 Flow 刷新；设置单文件轻量持久化 |
| 后台播放 | 自定义前台 Service + 媒体通知 + `PARTIAL_WAKE_LOCK` | 息屏/后台继续播放，无需额外 MediaSession 依赖 |
| 缩略图 | MediaMetadataRetriever + LruCache + cacheDir | 无第三方图片库，缓存可控 |
| 自动更新 | GitHub Releases 重定向端点 + WorkManager 2.9.1 + FileProvider 系统安装器 | 公开仓库无 token 检查；Wi‑Fi 约束静默下载；无需自建更新服务器 |
| 导航 | Navigation Compose 2.8.5 | 首页/设置/导入/目录/播放器五屏 + 转场 |
| 构建 | AGP 8.7.3 + Gradle 8.11.1（Wrapper） | compileSdk/targetSdk 35，minSdk 26 |
| 架构 | 单 Activity + AppContainer 手动 DI + MVVM + 纯 Kotlin domain 规则 | 业务规则全部可单元测试，TDD 驱动 |

选型细节见 [CLAUDE.md](CLAUDE.md)，架构见 [docs/architecture.md](docs/architecture.md)。

## 文档

- [docs/design-system.md](docs/design-system.md) — 设计唯一事实源：YAML 参数头、八套主题色板与对比度、字体、间距圆角、通用组件、页面与播放器、交互动效、设计禁忌与速查卡
- [docs/interaction-design.md](docs/interaction-design.md) — 交互设计概念审计：13 类概念落地状态、实现位置与后续补充清单
- [docs/feature-ledger.md](docs/feature-ledger.md) — 功能账簿：逐项记录需求来源、实现状态、测试覆盖与待办
- [docs/architecture.md](docs/architecture.md) — 分层、数据流、关键决策与演进方向
- [docs/release.md](docs/release.md) — 应用内更新机制、签名密钥管理、版本契约与发布流程
- [docs/backlog/00-README.md](docs/backlog/00-README.md) — 输入资料/技能原则与全量优化路线图（1580 条，一件事一条；含多轮子代理审核记录）

## 验证状态

- 单元测试 **71 个全部通过**（续播、继续观看、导入目录树与计划、相对目录索引、自然排序、手势数学与进度/倍速/音量磁吸、倍速策略、音量增益策略、定时停止、倍速作用域、屏幕布局、设置编解码含八套主题与旧键回落、八套主题 WCAG AA 对比度门禁、版本比较 7）
- Compose UI 仪器测试 **20 个全部通过**（`./gradlew connectedDebugAndroidTest` 20/20 与 `adb shell am instrument` 均通过）：
  - `PlayerGestureLayerTest` 6：单击/双击/长按/横向拖动/左右半屏纵向拖动
  - `PlayerSeekBarTest` 2：拖动时间气泡与松手消失、点击跳转
  - `PlayerSheetsTest` 3：倍速/音量/定时弹层
  - `PlayerFeedbackTest` 1：长按提示条与松手恢复 HUD
  - `PlayerAudioLayoutTest` 3：竖屏顺序与居中、横屏左右分布、隐藏控制层
  - `SettingsScreenTest` 1：主题卡片切换、全局强调色与 SharedPreferences 持久化
  - `AppPlayerFlowTest` 1：端到端链路——内存 Room + 真实 ExoPlayer + 生产 `AppNavHost`，首页→目录→播放器自动播放→暂停/恢复→返回目录→返回首页→进度落盘
  - `GitHubReleaseSourceTest` 3：GitHub Releases/latest 302 跳转解析（绝对/相对 Location、无 tag 返回 null）
- `./gradlew lintDebug` 通过（0 error）
- 应用内自动更新实测（Release 签名 APK，模拟器 Android 16）：
  - v0.2.1（新包名）从 GitHub Releases 公开链接下载安装，设置页「当前版本 v0.2.1 / 已是最新版本」，手动「检查更新」通过；WorkManager 周期任务经 `dumpsys jobscheduler` 确认注册
  - v0.2.0 已实测完整链路：执行检查 → Wi-Fi 自动下载并弹出「新版本已就绪」→ 设置卡显示「立即更新到 vX」→ 首次引导「安装未知应用」→ 系统安装器确认「一格」更新
  - 断网时显示「网络不可用，无法检查更新」
  - `assembleRelease` 产物经 `apksigner verify` 通过（独立 release 证书）
- 模拟器（Android 16 / arm64）实测：
  - 首页最近播放贴屏幕边缘滚动与 68dp 主题迷你预览细化（截图验证）
  - 新版设计系统：首页（空库/无历史/有历史）、目录网格/列表与子目录面包屑、导入权限/根目录/选中态/子目录、设置上下半页、播放器视频控制层与信息流、音频竖屏与横屏、倍速/音量/定时弹层与选中态、进度条拖动时间气泡、长按 2x 提示、控制层自动隐藏、播完弹层、播放错误弹层、权限页、文件夹更多菜单与移除确认弹窗
  - 新八套主题设置页、锌白石墨与墨夜鎏金切换后系统栏明暗与全页面换肤（截图验证）；八套主题对比度经 `PaletteContrastTest` 18 组配对 + 一级文字 ≥7:1 断言
  - 浅色主题视频与音频播放页实测（v0.3.1/v0.3.2）：主播放键、音频控件、进度条、HUD、加载按钮与功能图标均可读
  - 横屏首页、横屏视频播放器与横屏音频布局；释放控制层后系统栏隐藏
  - 1.5x 预设跨集保持、应用内音量 148% 与软件增益展示
  - 定时停止、息屏续播、前台服务与 `PARTIAL_WAKE_LOCK` 经前轮模拟器验证，本轮保持代码路径不变

## 本机构建与运行

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export ANDROID_HOME=$HOME/Library/Android/sdk
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:/opt/homebrew/share/android-commandlinetools/cmdline-tools/latest/bin:$JAVA_HOME/bin:$PATH"

./gradlew assembleDebug        # 编译 Debug APK
./gradlew testDebugUnitTest    # 单元测试
./gradlew lintDebug            # 静态检查
./gradlew assembleDebugAndroidTest  # 编译仪器测试 APK
./gradlew assembleRelease      # 编译签名 Release APK（需 keystore.properties）
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

发布新版本：

```bash
scripts/release.sh 0.2.1 "本次更新说明"   # 递增 versionCode、测试、构建签名 APK、推送 tag 与 GitHub Release
```

Compose UI 仪器测试（模拟器已连接时）：

```bash
./gradlew connectedDebugAndroidTest

# 备选：直接通过 adb 运行已编译的测试 APK（无需 Gradle UTP）
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.liyifan.oneframe.test/androidx.test.runner.AndroidJUnitRunner
```

若 Gradle 报 `Remote host terminated the handshake` 无法下载依赖，为本机 Gradle JVM 配置与系统代理一致的 `systemProp.http(s).proxyHost/proxyPort`（写入 `~/.gradle/gradle.properties`）后重试。

`local.properties`（已 gitignore）写入 `sdk.dir=/Users/liyifan/Library/Android/sdk`。
模拟器：AVD `medium_phone`（Android 16 / google_apis_playstore / arm64），启动：`android emulator --sdk=$ANDROID_HOME start medium_phone`（无窗口加 `--headless`）。

> 本机排障：若 `adb` 报 `could not install *smartsocket* listener: Address already in use`（5037 端口异常），
> 在命令前加 `ANDROID_ADB_SERVER_PORT=5038` 即可（本次模拟器验证即使用 5038 端口）。
