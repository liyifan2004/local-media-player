# Round 2 事实核验与补漏：工程可靠性 / 无障碍 / AI 与伦理

> 基线：当前仓库 v0.3.1（`versionCode=5`）。v0.3.1 相对 v0.3.0 只做了 `db96a27`（`PlayerSeekBar.kt`、`PlayerControls.kt`、`PlayerScreen.kt`、`PlayerSheets.kt` 浅色主题配色/对比度）与 `e978ca5` 版本号递增；**round1 两份清单中除与“播放器浅色主题对比度”直接相关的描述外，其余条目均未修复**。全文只读核验，不改源码。
> 结论标记：**属实** / **部分**（断言部分成立或表述不精确）/ **不属实** / **已修复**。

---

## A 事实核验表

### A.1 `round1-engineering.md`（181 条）关键断言

| 编号 | 断言摘要 | 结论 | 源码/配置证据 |
|---|---|---|---|
| E-001 | Manifest 未启用预测性返回 | 属实 | `AndroidManifest.xml` 无 `enableOnBackInvokedCallback`；仅 `FolderScreen`、`ImportScreen` 有 `BackHandler` |
| E-002 | 播放器无 BackHandler，弹层内返回顺序未处理 | 属实 | `PlayerScreen.kt` 无 `BackHandler`；`grep BackHandler` 仅命中 Import/Folder；错误/播完遮罩也未拦系统返回 |
| E-003 | 首页/目录底部 `contentPadding` 未叠加导航栏 insets | 属实 | 两页 `contentPadding` 使用 `AppSpacing.screenBottom=32dp`，无 `navigationBarsPadding()`；仅 Import 底栏有 |
| E-004 | 未设置刘海/挖孔 `layoutInDisplayCutoutMode` | 属实 | `MainActivity.kt`/`PlayerScreen.kt` 无相关调用，Manifest 无 `windowLayoutInDisplayCutoutMode` |
| E-005 | Android 15 edge-to-edge 下主题状态栏细节需核对 | 属实（风险存在） | `themes.xml` 硬编码 `windowLightStatusBar=true`（深色主题冷启动仍为深色图标）；`MainActivity` 用 `enableEdgeToEdge` 但未显式配置导航栏对比度保护 |
| E-006 | 系统栏图标恢复只在 dispose，缺 ON_STOP/重建兜底 | 属实 | `RestoreSystemBarsEffect` 仅 `DisposableEffect` `onDispose`；`MainActivity` 只在主题重组 SideEffect 同步，无 resume 兜底 |
| E-007 | 用 `LocalConfiguration.screenWidthDp` 而非 WindowSizeClass | 属实 | `PlayerScreen.kt:106-110`、`HomeScreen.kt`、`PlayerAudioLayout` 均用 `LocalConfiguration`；无 `material3-window-size-class` 依赖 |
| E-008 | `configChanges` 未含 `density|uiMode|fontScale` | 属实 | Manifest 为 `orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden` |
| E-009 | 无画中画支持 | 属实 | Manifest 无 `supportsPictureInPicture`，代码无 `enterPictureInPictureMode` |
| E-010 | 无方向锁定策略 | 属实 | 全项目无 `requestedOrientation` |
| E-011 | 未拦截音量键显示应用内音量语义 | 属实 | 无 `KEYCODE_VOLUME_*`/`onKeyDown` 处理 |
| E-012 | 音频焦点由 ExoPlayer 处理但无 UI 反馈 | 属实 | `PlaybackEngine.kt:42-48` `setAudioAttributes(..., true)`，`contentType=MOVIE`；无焦点监听/HUD |
| E-013 | 未显式监听耳机拔出 | 部分 | 代码确无 `ACTION_AUDIO_BECOMING_NOISY` 监听；但 Media3 `ExoPlayer.Builder` 默认 `setHandleAudioBecomingNoisy(true)`（需在 1.5.1 实测确认），并非完全无行为，缺的是提示与测试 |
| E-014 | 无 MediaSession/MediaSessionService | 属实 | 无 `media3-session` 依赖；`PlaybackService` 为自定义 `Service` |
| E-015 | 无媒体键回调 | 属实 | 无 `MediaSession.Callback`/`MediaButtonReceiver` |
| E-016 | 通知小图标用 `R.drawable.ic_launcher` | 属实 | `PlaybackService.kt:190` |
| E-017 | 通知动作使用系统图标与硬编码中文 | 属实 | `PlaybackService.kt:194-202` 使用 `android.R.drawable.ic_media_*` 与字面量 |
| E-018 | 通知点击只开 MainActivity，无 mediaId | 属实 | `PlaybackService.kt:179-187`；`MainActivity` 无 `onNewIntent` |
| E-019 | 单一播放渠道、无渠道设置入口 | 属实 | `PlaybackService.kt:111-130` 仅 `playback_control` 渠道 |
| E-020 | 通知 `VISIBILITY_PUBLIC` 锁屏显示文件名 | 属实 | `PlaybackService.kt:128` 与 `:198` 均为 PUBLIC，标题取 `currentTitle`（文件名） |
| E-021 | FGS 启动异常未捕获、startForeground 无降级 | 属实 | `PlaybackService.sync` 直接 `startForegroundService`；`onStartCommand` 中 `startForegroundWithNotification()` 无 try/catch；`PlayerScreen.kt:230-232` `LaunchedEffect` 直接调用（Manifest 权限与类型已声明） |
| E-022 | 服务生命周期归属 PlayerScreen，离开即停 | 属实 | `PlayerScreenEffects.kt` `onDisposeCleanup` 调 `engine.stopAndClear()` 与 `PlaybackService.stop` |
| E-023 | `START_NOT_STICKY`，无 `onTaskRemoved` | 属实 | `PlaybackService.kt:84` 返回 `START_NOT_STICKY` |
| E-024 | WakeLock 重复（ExoPlayer + Service） | 属实 | `PlaybackEngine` `setWakeMode(C.WAKE_MODE_LOCAL)`；`PlaybackService.updateWakeLock()` 另持 PARTIAL_WAKE_LOCK |
| E-025 | 每次进播放页直接请求通知权限，拒绝无解释/设置入口 | 属实 | `PlayerScreenEffects.kt:49-63` `LaunchedEffect(Unit)` 直接 `launcher.launch` |
| E-026 | Android 14 部分授权未区分、无独立音/视频路径 | 部分 | `MediaPermissions.kt` 已有 `hasLimitedVisualAccess` 与 `LimitedAccessBanner`；但 `hasPermission` 在 API 34+ 仍强制要求 `READ_MEDIA_AUDIO`，且无不含音频的授权路径 |
| E-027 | 部分授权失效/安全异常被吞 | 属实 | `MediaStoreScanner.kt:61-69` `catch SecurityException` 返回 null 光标 → 空列表；缩略图/播放器无专门提示 |
| E-028 | 无 SAF 导入 | 属实 | 无 `ACTION_OPEN_DOCUMENT_TREE`/`takePersistableUriPermission` |
| E-029 | 仅查主卷 EXTERNAL_CONTENT_URI，回退写死路径 | 属实 | `MediaStoreScanner.kt:33-40, 79-83` 含 `/storage/emulated/0` |
| E-030 | 无外部打开/分享 Intent Filter | 属实 | Manifest 仅 MAIN/LAUNCHER |
| E-031–E-034 | 无快捷方式/Widget/Tile/Auto | 属实 | 仓库无对应 manifest 组件、`shortcuts.xml`、依赖 |
| E-035 | 未接 SplashScreen | 属实 | `themes.xml` 继承 `android:Theme.Material.NoActionBar`，无 `Theme.SplashScreen` |
| E-036 | 无键盘/D-pad 快捷键 | 属实 | 无 `onPreviewKeyEvent`/键盘事件处理 |
| E-037 | 需验证减弱动画下转场 | 部分 | 代码均用 Compose 动画（遵循 `LocalMotionDurationScale`）；无自定义无限动画；未做动画缩放 0 验证 |
| E-039 | 无“跟随系统深浅色” | 属实 | `AppThemeId` 固定 8 套主题 |
| E-040 | 固定高度/截断在 2x 字体有风险 | 属实 | 多处 `height(48.dp/52.dp/68.dp/216.dp)`、`maxLines=1` |
| E-041 | TalkBack 语义缺口（进度条/手势/HUD） | 属实 | `PlayerSeekBar` 仅 `contentDescription="播放进度"` + `progressBarRangeInfo`；全项目无 `customActions`/`stateDescription`/`liveRegion`/`accessibilityManager` 检测 |
| E-042 | 高对比度/色盲未覆盖；PaletteContrastTest 仅普通对比度 | 属实 | `PaletteContrastTest` 只断言 18 组文字/强调/警告/错误 ≥4.5:1，无高对比度用例 |
| E-043 | 触控目标大体达标，缺 `TouchTargetSizeCheck` | 部分 | `ChoiceChip` 44dp、IconButton 48dp、Breadcrumb 48dp 已做；无 `TouchTargetSizeCheck` 测试 |
| E-044 | RTL 仅部分（Manifest/AutoMirrored 返回图标） | 部分 | 顶栏返回用 `AutoMirrored`；但 `ImportScreen`/`FolderScreen` 的 `ChevronRight` 非镜像，文案全硬编码中文 |
| E-045 | 亮度只在 onDispose 恢复、读取系统亮度兜底 | 属实 | `PlayerScreenEffects.kt` `KeepScreenOnAndBrightnessEffect` |
| E-046 | 缺通知设置/电池优化引导 | 属实 | `ImportScreen.onOpenSettings` 只跳 `ACTION_APPLICATION_DETAILS_SETTINGS` |
| E-047/E-048 | 播放错误只显示通用文案、只有返回按钮、无错误码映射 | 属实 | `PlayerScreenEffects.kt:326` 单句文案；`PlayerStateViews.ErrorOverlay` 仅“返回媒体库” |
| E-049 | 未配置扩展渲染器 | 属实 | `PlaybackEngine` 自定义 `DefaultRenderersFactory` 未调 `setExtensionRendererMode` |
| E-050 | 无自定义 `LoadErrorHandlingPolicy`/`DefaultLoadControl` | 属实 | `ExoPlayer.Builder` 未配置 |
| E-051 | 默认 TrackSelector，无音轨选择 | 属实 | 未设置 `TrackSelectionParameters` |
| E-052/E-053 | 无字幕渲染/轨道选择/样式 | 属实 | 全项目无 `SubtitleView`/`SubtitleConfiguration` |
| E-054 | 扫描未取 artist/album/封面 | 属实 | `MediaStoreScanner` 投影仅 _ID/DISPLAY_NAME/DURATION/SIZE/DATA/DATE_MODIFIED/RELATIVE_PATH |
| E-055 | 音频封面只取 embeddedPicture | 属实 | `ThumbnailStore.kt:91-95` |
| E-056 | 播完只手动下一个，无自动连播/循环 | 属实 | `EndedOverlay` 仅按钮；无循环设置 |
| E-057 | 无播放列表表/UI | 属实 | Room 仅 2 张表 |
| E-058/E-059 | 播放会话只在内存/页面生命周期，进程死亡无恢复 | 属实 | `PlayerViewModel.latestPositions` 内存；Service `START_NOT_STICKY`；`sleepDeadlineMs` 用 `rememberSaveable` 但依赖播放页存活 |
| E-060 | `durationMs<=0` 时 `recordPosition` 直接返回 | 属实 | `PlayerViewModel.kt:91` |
| E-061 | 每秒落盘触发全表 Flow 风暴 | 属实 | `PlaybackScreenEffects.kt:238-248` 每 1s 调 `onPersistProgress` → `saveProgressInBackground` `externalScope.launch` 写 Room；`HomeViewModel`/`FolderViewModel` 合并 `observeAll`/`observeByFolder` |
| E-062 | 睡眠定时在 Composition 内，离开/进程死亡失效 | 属实 | `SleepTimerCountdownEffect` 属 `PlayerScreen` 副作用 |
| E-063 | GainAudioProcessor 只支持 PCM16，浮点输出会旁路 | 部分 | 处理器 `onConfigure` 仅接受 `ENCODING_PCM_16BIT` 属实；但 `DefaultRenderersFactory` 未调用 `setEnableAudioFloatOutput(true)`，Media3 1.5.1 默认 `enableFloatOutput=false`，当前默认路径是 PCM16；风险在开启浮点输出/解码器输出浮点时成立 |
| E-064 | 逐 byte 处理、gain=1 仍全量、硬削波 | 属实 | `GainAudioProcessor.queueInput` 逐字节 get/put；无快速旁路；`VolumeGainPolicy.applyGainPcm16` 硬夹取 |
| E-066 | `AndroidView(PlayerView)` 互操作 | 属实 | `PlayerScreen.kt:475` 起为 `AndroidView` |
| E-070 | 缩略图失败无负缓存/超时/隔离 | 属实 | `ThumbnailStore.load` 失败返回 null 不缓存；`MediaMetadataRetriever` 无超时 |
| E-071 | 缓存 key 仅 SHA-1(uri)，无时间戳/上限/原子写/清理 | 属实 | `ThumbnailStore.cacheFileName` 仅哈希 uri；直接 `outputStream`；无配额清理 |
| E-072 | `inFlight` Mutex 永不移除；全尺寸帧内存峰值 | 属实 | `inFlight` 仅 getOrPut 无 remove；`extractBitmap` 先取全尺寸再缩放 |
| E-073 | backgroundPlayback 与离开播放页即停不一致 | 属实 | ON_STOP 按开关暂停；离开页面 `onDisposeCleanup` 始终 `stopAndClear` + `stopService` |
| E-076 | `resizeIndex` 用 remember | 属实 | `PlayerScreen.kt:137` `mutableIntStateOf(0)` 非 saveable |
| E-079 | 200ms 轮询持续更新状态，暂停也继续 | 属实 | `PlaybackProgressEffect` `while(isActive) { ... delay(200L) }` 无条件 |
| E-080 | 未知时长 seek 直接忽略 | 属实 | `PlayerScreen.kt` `seekTo` 要求 `safeDuration>0`；ProgressEffect 不处理 `TIME_UNSET` 特殊标记（但 `durationMs<=0` 判断存在） |
| E-083 | 全表 Flow 风暴 + Main 调度器重算 | 属实 | `HomeViewModel`/`FolderViewModel` `combine(...).stateIn(viewModelScope)`，viewModelScope 默认 Main |
| E-084 | 一次性加载全部条目，无 Paging | 属实 | Repository 返回 `Flow<List<MediaItemEntity>>` |
| E-085 | 相对目录树每次 combine 重算 | 属实 | `FolderViewModel` 每次 combine 调 `RelativeFolderTree.childDirectories` |
| E-086 | 导入无外层事务 | 属实 | `MediaRepository.importFolders` 循环逐文件夹 `insert`/`insertAll`，未用 `withTransaction`（与 `docs/architecture.md:58` 所称“事务落库”矛盾） |
| E-087 | URI 全局唯一索引 | 属实 | `MediaItemEntity` `Index(value=["uri"], unique=true)`；`ImportedFolderEntity` sourcePath unique |
| E-088 | Room version=1，仅导出 schema，无迁移测试 | 属实 | `app/schemas/com.liyifan.oneframe.data.MediaLibraryDatabase/1.json` 存在；`libs.versions.toml` 无 `room-testing` |
| E-089 | 索引/排序问题 | 属实 | 索引仅 `uri` 与 `(folderId,parentPath)`；`observeByFolder ORDER BY relativePath` 与 UI 自然排序重复 |
| E-090 | 每秒更新 `lastPlayedAt` | 属实 | `MediaItemDao.updateProgress` 同时写 `positionMs` 与 `lastPlayedAt=:playedAt`；`saveProgressInBackground` 每次传 `System.currentTimeMillis()` |
| E-091 | `AppContainer` 手动 DI、UpdateManager 单例、硬编码 IO | 属实 | `AppContainer.kt`；`UpdateManager.companion` 单例；`MediaStoreScanner`/`ThumbnailStore` 硬编码 `Dispatchers.IO` |
| E-092 | 启动同步构造 Room/ThumbnailStore/ExoPlayer/Prefs | 属实 | `OneFrameApplication.onCreate` → `AppContainer` 初始化全部字段；`PlaybackEngine` 立即创建 `ExoPlayer` |
| E-093 | 设置更新无锁，全量重写 apply | 属实 | `AppSettingsRepository.update` 读 `_settings.value` 写回全部 8 个 key |
| E-094 | `longPressSpeed` 死配置 | 属实 | `AppSettings.longPressSpeed` 持久化但无 setter/UI；`PlayerScreen` 长按用 `PlaybackSpeedPolicy.LONG_PRESS_SPEED` 常量 |
| E-095 | 进程死亡状态丢失 | 属实 | `FolderViewModel.currentPath` 内存；Import 选择/根节点内存；Player 仅睡眠定时 `rememberSaveable`，倍速/画面比例/弹层丢失 |
| E-096 | `loadCandidates` 只查 isImporting 不查 isLoading | 属实 | `ImportViewModel.kt:69-70` |
| E-097 | 异常吞没 | 属实 | `PlayerViewModel`、`ThumbnailStore`、`UpdateManager`、`MediaStoreScanner` 多处 `runCatching` 降级/拼 `error.message` |
| E-098 | domain 携带中文 `title/description`，UI 文案硬编码 | 属实 | `AppSettings.kt` `AppThemeId`；Compose 源码大量中文字面量 |
| E-099 | 字符串路由 + 手动 encode；viewModel key 策略 | 属实 | `AppNavHost.kt:41-55` |
| E-102 | NaturalOrder 按 lowercaseChar/码点，无 locale | 属实 | `NaturalOrder.kt:16-33` |
| E-103 | 片尾阈值硬编码 3s | 属实 | `PlaybackResumePolicy.END_THRESHOLD_MS = 3_000L` |
| E-104 | 无搜索/排序/筛选 | 属实 | 无对应 UI/查询 |
| E-107 | 缓存位置与清理 | 属实 | 缩略图在 `cacheDir/thumbnails`；APK 在 `filesDir/updates`；无设置清理入口 |
| E-108 | **更新下载不校验 APK 签名证书** | **属实** | `UpdateDownloader.validateDownloadedApk` 只校验包名、versionCode、versionName；未取 `GET_SIGNING_CERTIFICATES`、未比对当前应用签名证书 |
| E-109 | **无 APK SHA-256 完整性校验** | **属实** | 全项目无 SHA-256/`.sha256` 校验；`UpdateDownloader.downloadToFile` 仅 TLS + `responseCode` 判断；`scripts/release.sh` 不生成校验文件 |
| E-110 | 无断点续传 | 属实 | 每次新建 `.tmp` 全量 `input.copyTo(output)`，失败删除 |
| E-111 | 下载无字节进度/取消 | 属实 | `UpdateUiState` 仅 `downloading: Boolean`；设置卡只显示固定文案 |
| E-112 | 无磁盘空间检查 | 属实 | 无 `StatFs`/`getUsableSpace` 调用 |
| E-113 | Worker 失败无限 retry；CheckWorker 恒 success | 属实 | `UpdateWorkers.kt`：DownloadWorker 失败 `Result.retry()` 且无 `runAttemptCount` 上限；CheckWorker 总 `Result.success()` |
| E-114 | PeriodicWork KEEP，15 分钟 | 属实 | `UpdateScheduler.schedulePeriodic` `ExistingPeriodicWorkPolicy.KEEP`；`UNMETERED` 下载约束 |
| E-115 | `Mutex` 覆盖检查+下载，阻塞手动检查 | 属实 | `UpdateManager.checkInternal` 全程 `mutex.withLock` |
| E-116 | tag 未严格校验，存在路径/URL 注入面 | 属实 | `GitHubReleaseSource.parseLatestReleaseLocation` 直接 `URLDecoder.decode` 后拼 `apkUrl` 与 `versionName`；`AppVersion.normalizeTag` 仅去前缀不校验字符集 |
| E-117 | Location 解析不校验 host/scheme | 属实 | 仅 `indexOf("/releases/tag/")` 截取，未解析 URL 校验 `https://github.com/<repo>/...` |
| E-118 | `releaseNotes` 恒为空串、不展示更新日志 | 属实 | `GitHubReleaseSource.kt:83` `releaseNotes = ""`；`UpdatePrompt.kt` 不读取 notes |
| E-119 | `promptDismissed` 仅内存，重启再弹 | 属实 | `UpdateUiState` 字段；`UpdateManager` 无持久化 key；`loadInitialState` 默认 false |
| E-120 | 仅 `releases/latest`，预发布比较缺陷 | 属实 | `AppVersion.parse` `substringBefore('-')` 丢弃预发布后缀，`0.4.0-beta.1` 按 `0.4.0` 比较 |
| E-121 | 启动仅查文件存在+版本，不重验签名/包名 | 属实 | `UpdateManager.loadInitialState` |
| E-122 | 安装引导健壮性 | 属实 | `startInstall`/`launchInstaller` `runCatching` 只写 errorMessage；无结果反馈 |
| E-123 | 状态文案未区分“已是最新”与“从未检查” | **部分** | `UpdatePrompt.kt updateStatusText` 已按 `lastCheckedAtMs` 区分：null→“将在启动时及联网后自动检查更新”，非 null→“已是最新版本”；仍缺上次检查时间、进度与重试按钮 |
| E-124 | 发布脚本前置校验不足、缺 keystore 回退 debug 签名 | 属实 | `release.sh` 仅查 `keystore.properties` 存在/干净/main/格式；`app/build.gradle.kts` 无 release keystore 时 `signingConfig = debug` |
| E-125 | 发布脚本产物核验不足、无 SHA-256 | 部分 | `release.sh` 找到 `apksigner` 时执行 `apksigner verify`（仅验签名完整性，未打印/比对证书指纹）；无 badging 校验、无 SHA-256 文件 |
| E-126/E-127 | 发布说明自动化/脚本健壮性 | 属实 | 默认 notes 为 `一格 vX`；`APKSIGNER` 为空跳过校验；无 `gh auth status`、无失败回滚指引 |
| E-128 | 无 CI | 属实 | 无 `.github` 目录 |
| E-129–E-131 | 密钥运维提示/回滚策略/更新源脆弱性 | 属实 | 文档仅有备份提示；无回滚操作手册；仅网页 302 单源 |
| E-133 | 声明 `REQUEST_INSTALL_PACKAGES` | 属实 | `AndroidManifest.xml` |
| E-136/E-137 | UpdateManager 难注入；网络测试在 androidTest | 属实 | `UpdateManager` 私有构造内直接 `GitHubReleaseSource()`/`UpdateDownloader`；`GitHubReleaseSourceTest` 位于 androidTest（3 个 @Test） |
| E-145 | 无静态检查；PlayerScreen 超过 800 行 | 属实 | 无 ktlint/detekt/spotless；`PlayerScreen.kt` 当前 **805 行**（v0.3.1 后，仍越线） |
| E-147 | 文档漂移 | 属实 | `feature-ledger.md:4` 写“71 单测 + 20 仪器测试”，`:110` 仍写“17 个”；`ui/player/CLAUDE.md` 标 PlayerScreen“≤800 行”而实际 805；`architecture.md:58` 写“事务落库”但代码无事务、`:72` 称“媒体样式通知”但通知未用 MediaStyle |
| E-157–E-160 | 无日志层/诊断导出/崩溃上报/反馈入口 | 属实 | 全项目无 Logger/Log/崩溃处理/反馈页面 |
| E-161 | 无隐私政策与开源许可页 | 属实 | 无“关于/隐私/许可”页面；仓库根无 `LICENSE` 文件 |
| E-162 | **`allowBackup=true` 且无备份规则** | **属实** | `AndroidManifest.xml` `android:allowBackup="true"`；无 `fullBackupContent`/`dataExtractionRules`/`backup_rules.xml`；自动备份包含 Room（含 `content://` URI）与 `app_update` 绝对路径 |
| E-163 | 无数据导出/导入 | 属实 | 无导出功能 |
| E-164 | 无 `network_security_config.xml` | 属实 | `res/xml` 只有 `update_file_paths.xml` |
| E-165 | 权限清单可审计 | 属实 | Manifest 声明媒体、WAKE_LOCK、FGS、POST_NOTIFICATIONS、INTERNET、ACCESS_NETWORK_STATE、REQUEST_INSTALL_PACKAGES |
| E-166 | 无分享当前媒体入口 | 属实 | 无 ACTION_SEND/分享逻辑 |
| E-167 | 通知/最近任务暴露媒体文件名/画面 | 属实 | `PlaybackService` PUBLIC + 文件名标题；无 FLAG_SECURE 或最近任务遮罩 |
| E-168 | release `isMinifyEnabled=false`、无 shrinkResources、用 icons-extended | 属实 | `app/build.gradle.kts:47-55`；`libs` 含 `material-icons-extended`；`proguard-rules.pro` 仅注释 |
| E-170 | 图标仅向量 drawable，无自适应/monochrome 层 | 属实 | `res/drawable/ic_launcher.xml`；无 `mipmap-anydpi-v26` |
| E-171–E-173 | 依赖版本/完整性/构建优化 | 属实 | `libs.versions.toml` 版本与 round1 一致；无 dependencyLocking/verification-metadata；`gradle.properties` 无 configuration-cache，jvmargs `-Xmx2048m` |
| E-175 | 设置页项与缺口 | 属实 | 可配置项：8 套主题、倍速范围、双击步长、视频亮屏、后台继续播放 + 软件更新卡；应用内音量在播放器弹层；长按倍速仅信息行；无清理缓存/关于/隐私/许可/反馈 |
| E-177/E-178 | 后台检查耗电/错误文案拼异常 | 属实 | `OneFrameApplication` 启动即注册 15 分钟周期；`ImportViewModel`/`UpdateManager`/`PlayerScreenEffects` 拼 `error.message` 或单句通用文案 |
| E-179–E-181 | 可复现/诊断/发布后闭环 | 属实 | 大部分未落地；`docs/release.md` 验证记录格式良好 |

### A.2 `round1-ai-ethics.md`（187 条）关键断言

| 编号 | 断言摘要 | 结论 | 源码/配置证据 |
|---|---|---|---|
| A01 | `PlayerSeekBar` 缺 `customActions`/`setProgress` 语义动作 | 属实 | `PlayerSeekBar.kt:94-97` 只有 `contentDescription` + `progressBarRangeInfo` |
| A02 | 缺 `stateDescription`（时间文本） | 属实 | 同上；读屏只能得到 0..1 比例 |
| A04 | 手势缺全部等价按钮/入口 | 部分 | 倍速/音量/定时/快进快退/中心播放均有按钮或弹层替代；亮度手势无按钮替代（仅拨动亮度无入口，见 I-176） |
| A05 | 未检测 `isTouchExplorationEnabled`，手势层可能消费探索手势 | 属实 | 全项目 grep `accessibilityManager` 为 0；`PlayerGestureLayer` `pointerInput` 始终消费 |
| A06 | HUD 无 `liveRegion`/播报 | 属实 | `PlayerHudPill` 仅 `Surface+Row+Text`；无 `semantics`/`liveRegion` |
| A07 | 导入结果 Snackbar 需 liveRegion 且不抢焦点 | 部分 | 使用 Material3 `Snackbar`（`HomeScreen`/`AppNavHost` 传递消息），系统 Snackbar 自带部分播报语义；未显式配置/测试，无“查看导入文件夹”等动作 |
| A08 | `EmptyState` 与顶栏标题无 `heading()` | 属实 | 全项目无 `heading()` 调用 |
| A09 | 纯图标控件可访问名称审计 | 部分 | 返回/设置/导入/定时/画面比例/音量/倍速等已有 `contentDescription`；但“文件夹操作”不含文件夹名、“打开所在目录”不含目录名、主题卡选中图标 `contentDescription="当前主题"` 语义碎片化 |
| A10 | 导入页“自绘 Checkbox 子文件夹行改 `toggleable(role=Checkbox)` + stateDescription” | 部分（表述不准） | 实际是 Material3 `Checkbox`（非自绘）；`FolderNodeRow` 为 Checkbox 独立 toggle + 内容区独立 clickable 进入，未合并为整行 toggleable，无 `stateDescription`；已有“已包含在上级中”文本 |
| A11 | 首页文件夹卡整卡与更多按钮需拆独立语义节点 | 部分 | 两者均为独立 clickable 节点，但“更多”按钮嵌套在卡片 `Surface(onClick)` 内，名称不含文件夹名，焦点顺序与嵌套点击区有误触/朗读风险 |
| A12 | 继续观看 Hero 卡片合并朗读顺序 | 部分/属实（风险存在） | `ContinueHeroCard` 外层 `Box.clickable` 内嵌 `AppPrimaryButton` 与 `Surface(onClick)`，存在整卡 + 两个按钮三个点击目标；未显式合并语义 |
| A13 | 检测 TalkBack 时暂停 3.5s 自动隐藏 | 属实 | `AutoHideControlsEffect` 无无障碍状态判断 |
| A14 | 弹层/对话框焦点迁移与归还 | 部分 | Material3 `ModalBottomSheet`/`AlertDialog` 自带基础对话框语义，但项目未显式实现“打开聚焦首个可交互元素、关闭归还触发控件”，无仪器测试验证 |
| A15 | 主题卡缺 `selectableGroup()` | 属实 | `SettingsScreen.ThemeCard` 为独立 `selectable(role=RadioButton)`，无组语义 |
| A16 | ChoiceChip/分段组缺 `selectableGroup()` | 属实 | `ChoiceChip.kt` 仅 `selectable(role=RadioButton)`，调用点未包 `selectableGroup()` |
| A17 | 定时弹层选中行缺 `stateDescription` | 属实 | `PlayerSheets.kt` `SleepTimerSheetContent` 使用 `selectable` 无自定义 `stateDescription`（依赖系统默认选中态） |
| A18 | 无 `Motion.kt` 动效 Token | 属实 | 动画时长/缓动散落在 `AppNavHost`/`PlayerScreen`/`PlayerSheets` 等 |
| A19 | 无 Haptics 封装，仅零散触觉 | 属实 | 仅 `PlayerSeekBar` 调用 `HapticFeedbackType.TextHandleMove` |
| A20 | 无“减弱动态效果”设置项 | 属实 | `AppSettings` 无对应字段 |
| A21 | 200% 字体回归与 `maxLines=1` 截断 | 属实 | 多处固定高度 + `maxLines=1`（AppTopBar 标题/副标题、Home 卡片、Import 底栏、Player 顶栏等） |
| A22/A23/A24 | 固定高度/小标签大字号问题 | 属实 | 见 `HomeScreen` 216/176dp、`FolderTile`、`PlayerControls` 48/52/72dp、`ImportScreen` 底栏等 |
| A25 | PaletteContrastTest 仅测文字，未测边框/控件 3:1 | 属实 | `PaletteContrastTest` 18 组语义色文字配对 ≥4.5:1；无 `outline`/`borderSubtle`/开关轨道 3:1 断言 |
| A26 | `borderSubtle`/`surfaceHigh` 3:1 未测 | 属实 | 同上 |
| A27/A28 | 无色弱/高对比度回归 | 属实 | 无相关测试或 `HIGH_TEXT_CONTRAST_ENABLED` 处理 |
| A29 | Snackbar/底栏安全区 | 部分 | `ImportBottomBar` 已 `navigationBarsPadding`；Home/Folder 底部列表未处理导航栏 insets（E-003）；Snackbar 使用默认容器 |
| A30 | 小屏/横屏导入底部按钮回归 | 属实（未覆盖） | 无测试/回归记录 |
| A31/A32 | 无 WindowSizeClass/分屏适配 | 属实 | 使用 `LocalConfiguration` 屏幕宽高，无折叠屏/多窗口测试 |
| A33/A34 | RTL 未适配；手势左右半屏未按 LayoutDirection 换算 | 属实 | `PlayerScreen` 手势区分用 `downPosition.x < width/2f`；`ImportScreen/FolderScreen` `ChevronRight` 未 AutoMirrored；文案全中文 |
| A35 | 未启用预测性返回 | 属实 | 同 E-001 |
| A36/A37 | 无键盘/遥控器支持与快捷键帮助 | 属实 | 无按键处理、无帮助页 |
| A38 | 无字幕/字幕样式设置 | 属实 | 无字幕功能 |
| A39 | 音频封面缺语义 | 部分 | `MediaThumbnail` 图片 `contentDescription=null`（缺失封面时已满足装饰性语义）；有封面时也未提供“封面”语义，`AudioArtwork` 无额外描述 |
| A40 | 播放页“打开所在目录”语义不含目录名 | 属实 | `PlayerControls.kt:172` 固定字符串 |
| A41 | 无 TalkBack 手工验收清单 | 属实 | 文档仅有交互设计 §14 概念清单，无 6 条主路径验收脚本 |
| A42 | 无语义树仪器测试断言 | 属实 | `PlayerSeekBarTest` 等无 `contentDescription`/`Role`/`stateDescription` 断言；`GitHubReleaseSourceTest` 3 用例 |
| A43 | 权限结果无播报 | 属实 | `ImportScreen`/`MediaPermissions` 无 `announce`/liveRegion |
| A44/A45/A46 | 无一键辅助模式/快捷方式/大字号发布验收记录 | 属实 | 均无实现/记录 |
| B01 | **`strings.xml` 仅 1 条 `app_name`** | **属实** | `app/src/main/res/values/strings.xml` 只有 `app_name`，其余文案硬编码在 Kotlin |
| B02/B03 | 无 `values-en`、`localeConfig`、伪本地化 | 属实 | `res/values` 仅中文默认资源；Manifest 无 localeConfig |
| B04 | 无 `docs/copy-guidelines.md` | 属实 | `docs/` 5 个文件，无文案规范 |
| B05/B06/B12 | 空态文案结构/格式说明/原因救援不足 | 部分 | 首页空态已有引导按钮与说明（需按清单细化）；Import 扫描失败空态有“重新扫描” |
| B07 | 权限页缺详细说明/平台差异 | 部分 | `PermissionContent` 已有“用于列出本机的视频和音频文件夹…应用不会上传任何文件”；未区分 Android 13/14 与部分授权细节 |
| B08 | 永久拒绝态已有“打开系统设置”；返回自动重判权限 | 部分 | 已有“打开系统设置”按钮与错误说明；从设置返回后是否自动重新判定未见显式生命周期处理 |
| B09 | 部分授权横幅文案与按钮名 | 属实 | `"当前仅能读取你允许的部分视频。如需导入更多视频，请开启全部访问权限。"` + `"去设置"` |
| B10/B11 | 异常信息拼接、扫描/导入错误未分级 | 属实 | `ImportViewModel` 两处拼 `error.message`；无错误分类 |
| B13–B17 | 导入汇总/Snackbar/目录空态文案 | 属实（存在改进空间） | `formatImportResult` 长句拼接；`FolderScreen` 空态区分有限；`HomeScreen` 根路径文案为“内部存储根目录/内部存储” |
| B18/B19/B20/B21 | 设置项说明副标题/长按倍速/倍速范围/后台播放说明 | 部分 | 亮屏、后台、倍速范围、双击步长已有副标题；长按倍速仅静态信息行不可配；后台说明未提及通知权限被拒仍可本地播放 |
| B22/B23 | 更新状态文案与就绪弹窗信息 | 部分 | 状态文案较统一（检查/下载/等待 Wi‑Fi/已最新）；弹窗有版本号与安装说明，但无更新日志摘要/包大小 |
| B24–B28 | 关于/隐私/许可/帮助/更新日志页 | 属实（均缺失） | 全项目无相关路由/页面/字符串 |
| B29/B30 | 无首次引导/上下文一次性提示 | 属实 | 无 onboarding/prefs 标记 |
| B31 | 日期/数字格式本地化 | 部分 | `MediaFormat.kt` 手写格式化；`PlayerSheets` 用 `Locale.US` 格式化增益倍数；无本地化日期 |
| B32 | 时间/进度文案拼接 | 部分 | `"已看 ${percent}%"`、`"$folderCount"` 等字符串模板拼接，未用可翻译占位资源 |
| B33/B34 | 播放错误文案笼统、错误遮罩缺动作 | 属实 | 同 E-047/E-048；`ErrorOverlay` 仅“返回媒体库” |
| B35 | 播完弹层缺下一集标题/最后集上下文 | 属实 | `EndedOverlay` 只显示当前 `item.title` 与按钮 |
| B36 | `maxLines` 截断无完整查看路径 | 部分 | 卡片/顶栏多处 `maxLines=1/2`；播放器音频页标题 `maxLines=2`；无详情页完整展示路径 |
| B37 | 根目录文案术语 | 属实 | `HomeScreen.kt` “内部存储根目录/内部存储” |
| B38 | 主题生僻词需白话副标 | **部分（所举例已存在）** | `AppSettings.AppThemeId` 已有 `description`（如 `松烟柿渋` = “松墨绿底 · 柿渋橘强调”），`ThemeCard` 已展示 `theme.description`；仅生僻标题字本身未改 |
| B39 | 无文案写作规范 | 属实 | 无 `copy-guidelines.md` |
| C01/C02/C03 | 无移除撤销、无清空历史 | 属实 | `HomeScreen` 移除为 `AlertDialog` 确认，无 undo；无清空历史入口 |
| C04–C08 | 失败报告/阶段进度/进程中断恢复/扫描取消/错误诊断 | 属实（均缺） | Import 仅 spin + 简单错误；无取消/失败报告/诊断日志 |
| C09 | 播放错误缺重试 | 属实 | 同 E-047 |
| C10/C11 | 失效媒体标记/缩略图失败提示 | 部分 | 无失效标记/重扫入口；缩略图失败回退为类型图标占位（已有降级但无“无法生成”文案/重试） |
| C12 | 会话恢复边界文档化 | 部分 | `architecture.md` 写明进度/设置持久化与定时不跨进程；未覆盖全部状态与用户帮助页 |
| C13/C14/C15 | 备份恢复/清除数据/重新扫描全部 | 属实（均缺） | 无对应功能 |
| C16/C17 | 通知权限拒绝说明卡/媒体权限被回收恢复 | 属实 | 无说明卡/无前台恢复时权限复核置灰逻辑 |
| C19 | 破坏性确认按钮具体动词+对象 | 部分 | `HomeScreen` 对话框标题“移除导入的文件夹”、正文说明原文不删；确认按钮仅“移除”（非“移除文件夹”），已比通用“确定”具体 |
| C20/C21 | 连点幂等守卫/乐观更新回滚 | 属实 | 检查更新由 mutex 串行但仍可能重复入队；播放暂停无失败回滚路径 |
| C22–C25 | 通知栏提示/时长规范/设置反馈/更新失败重试 | 部分/属实（缺口） | 有 HUD/Snackbar 基础反馈；更新失败只改 `errorMessage`，设置卡无专门重试按钮（只恢复“检查更新”按钮） |
| C26/C29 | 安装授权循环/错误遮罩返回键与焦点 | 属实 | 无返回按键拦截与焦点归还；`pendingInstallAfterPermission` 一次性标记已存在 |
| C27/C28 | 崩溃摘要/状态恢复测试 | 属实（缺口） | 无崩溃处理；仪器测试无强杀/旋转/进程重建恢复用例 |
| D01–D32 | AI 功能边界/开关/建议卡/本地分类/搜索/字幕/模型管理/隐私红线测试等 | **不适用（当前无 AI）** | 全项目无 AI/模型/网络推理代码，仅更新检查访问 GitHub；D 清单为未来引入 AI 前的治理约束，方向有效；D31/D32 对应测试与数据表当前均不存在 |
| E01 | 更新弹窗会打断播放 | 属实 | `UpdatePromptHost` 挂在 `MainActivity` 顶层 `Box`，覆盖包括 `PlayerScreen` 在内的所有页面；就绪即 `AlertDialog` |
| E02 | 更新弹窗文案带推动感、无更新内容入口 | 部分 | 文案为“新版本已就绪…点击立即更新即可安装/稍后”，未制造虚假紧迫；但确无“稍后在设置中更新”与“查看更新内容” |
| E03 | 无“仅手动检查更新”开关 | 属实 | 无对应设置项，前台/周期/手动均会联网检查（周期约束 `CONNECTED` 含蜂窝） |
| E04 | 通知权限请求时机 | 部分 | 仅在进入播放页时请求（非首次启动）；但每次进入都请求、不区分后台播放设置是否开启 |
| E05/E09 | 无隐私页/隐私速览卡 | 属实 | 无对应页面；权限用途仅散见少量文案 |
| E06/E07 | 无自动播放诱导/暗黑模式反模式 | 属实 | 无自动连播（`EndedOverlay` 手动）、无推荐流、无红点/打卡；无正式评审清单 |
| E08 | 本地数据最小化审计/字段披露 | 属实（缺口） | 未发布审计；实际本地存储见 `architecture.md`（Room + SharedPreferences `app_settings`/`app_update`） |
| E10/E11/E12 | Release notes 规范/仓库 LICENSE/无障碍声明 | 属实（缺口） | notes 恒为空；仓库无 `LICENSE`；无无障碍声明 |
| E13 | 无应用内反馈页 | 属实 | 无反馈入口 |
| E14–E16/E18–E21 | 儿童模式/勿扰/帮助中心/自动更新说明/占用展示/不强制评价/关于页 | 属实（均缺） | 无对应设置/页面；无评分弹窗（正面） |
| E17 | 无 CI 依赖/权限 diff 门禁 | 属实 | 无 CI |
| F01–F20 | 反馈模板/度量/可用性测试/评审清单/截图回归/版本规范/贡献指南/Issue 模板/账簿分区/测试样本/debug 最坏数据开关/CI 门禁/UI 测试/研究归档/ADR | 属实（治理缺口） | 仓库无 `.github`、`docs/metrics.md`、`CONTRIBUTING.md`、`docs/research/`、ADR；`feature-ledger.md` 无无障碍/伦理/AI 分区；现有 71 单测 + 20 仪器测试中无截图/无障碍断言测试 |

### A.3 额外发现的事实偏差（清单外）

| 项目 | 说明 |
|---|---|
| `docs/architecture.md:58` | 写“导入……`MediaRepository.importFolders` 事务落库与去重”，实际 `importFolders` 没有外层事务（每个 DAO 调用各自提交），属于文档失真。 |
| `docs/architecture.md:72` | 写“媒体样式通知”，实际 `PlaybackService` 是普通 `NotificationCompat` + `CATEGORY_TRANSPORT`，没有 `MediaStyle`/`MediaSession`。 |
| `docs/feature-ledger.md:93` 与 `ui/player/CLAUDE.md` | 声称 `PlayerScreen.kt` “最大文件 ≤800 行”，v0.3.1 后为 **805 行**。 |
| `feature-ledger.md:4` vs `:110` | 同一文件一处写“20 个 Compose UI/端到端仪器测试”，另一处写“已有 17 个”，自相矛盾。 |
| `docs/interaction-design.md` §6 | 写“加载失败提供重试/重新扫描”，实际播放错误遮罩只有“返回媒体库”，浏览加载失败无重试入口。 |
| 版本基线 | round1 两份清单基于 v0.3.0（`versionCode=4`），当前 v0.3.1（`versionCode=5`）；`app/build.gradle.kts` 与文档已同步至 0.3.1。 |

---

## B 新增条目（未在 round1 工程/无障碍/AI 伦理及交互清单中覆盖，共 45 条）

> 格式：**编号** [优先级] 事项 | 依据 | 隐私风险。涵盖 Android 平台规范、impeccable android/audit.native、ui-ux-pro-max、Emil 原则及交互设计 §4/§10/§11/§12/§13。

### B1 工程可靠性与平台（R2EA-001–020）

- **R2EA-001** [P1] `UpdateDownloader` 设置 `instanceFollowRedirects = true`，需校验最终响应 URL 必须为 `https` 且主机属于 GitHub 资产域；拒绝 HTTPS→HTTP 降级或跳转第三方域名后下载。 | 依据：`UpdateDownloader.kt:57-64`；Java `HttpURLConnection` 默认跟随跨协议重定向；补充 E-117（Location 解析）未覆盖的下载阶段跳转。 | 隐私风险：中（供应链/中间人）
- **R2EA-002** [P1] `UpdateManager.startInstall()` 中 `FileProvider.getUriForFile` 位于 `runCatching` 之外；`readyApkPath` 异常或不在 `files/updates/` 映射内会抛 `IllegalArgumentException` 直接崩溃，应捕获并清理就绪状态。 | 依据：`UpdateManager.kt:223-243` `launchInstaller` 调用顺序；Android FileProvider 非法路径行为。 | 隐私风险：无
- **R2EA-003** [P2] `UpdateManager.loadInitialState()` 在 `Application.onCreate` 主线程路径执行 `SharedPreferences` 读取与 `File.exists()` 多次磁盘 IO，应延迟到设置页/首页或切到 IO 线程。 | 依据：`UpdateManager.kt:52-78`、`AppContainer.kt` 初始化时机；Android StrictMode/启动性能规范。 | 隐私风险：无
- **R2EA-004** [P2] `UpdateManager` 对就绪 APK 路径只检查 `File.exists()` 与版本号，未用 `canonicalPath` 校验必须位于 `filesDir/updates` 下；备份恢复或异常数据可让安装器指向任意文件。 | 依据：`UpdateManager.kt:52-78`；Android 备份恢复/路径校验安全实践。 | 隐私风险：低
- **R2EA-005** [P2] `scripts/release.sh` 在构建/测试之前用 Python 改写 `app/build.gradle.kts`；任一 gradle 任务失败会把递增后的版本号留在工作区且无回滚。应在 `trap` 中恢复文件或改为 `-P` 临时参数注入（失败时输出恢复指引）。 | 依据：`scripts/release.sh:31-50`；发布可靠性。 | 隐私风险：无
- **R2EA-006** [P2] `scripts/release.sh` 的发布门禁只跑 `assembleDebug testDebugUnitTest lintDebug assembleRelease`，未把 `connectedDebugAndroidTest` 纳入必过项（仅 docs 建议手动），仪器测试回归无法阻断带病发布。 | 依据：`scripts/release.sh:52`、`docs/release.md:39-47`。 | 隐私风险：无
- **R2EA-007** [P2] `release.sh` 仅检查 `keystore.properties` 存在，未校验 `storeFile/storePassword/keyAlias/keyPassword` 非空且 `storeFile` 存在；配置错误到签名阶段才报错且错误信息不友好。 | 依据：`scripts/release.sh:15-21`、`app/build.gradle.kts:12-41`。 | 隐私风险：低（错误输出可能含路径）
- **R2EA-008** [P1] 系统字体缩放/深浅模式/语言/density 变化不在 `MainActivity.configChanges` 中，Activity 重建时 `PlayerScreen` 离开组合触发 `onDisposeCleanup` 停止播放与服务；重建后 `LaunchedEffect(item.id, playRequestId)` 又以旧 `state.startPositionMs` 重新 `prepareAndPlay`，播放位置回退。应将“离开页面”与“配置变更重建”解耦，并把播放会话归属移出界面生命周期。 | 依据：`AndroidManifest.xml:25`、`PlayerScreen.kt:234-258,285-289`。 | 隐私风险：无
- **R2EA-009** [P2] `HomeViewModel.deleteFolder()` 直接在 `viewModelScope.launch` 调 `repository.deleteFolder`，无 `try/catch`；Room 删除失败会成为未捕获协程异常导致进程崩溃，且界面无错误提示。 | 依据：`HomeViewModel.kt:69-72`；Android 未捕获协程异常处理规范。 | 隐私风险：无
- **R2EA-010** [P2] `PlayerViewModel` 初始化把 `repository.getSiblings` 的 `runCatching` 失败静默降级为 `emptyList()`，导致上一集/下一集队列凭空消失且无提示；应暴露非阻塞错误或允许重试。 | 依据：`PlayerViewModel.kt:62-70`。 | 隐私风险：无
- **R2EA-011** [P2] `PlayerViewModel` 在 `viewModelScope`（默认 Main）恢复后对全部兄弟条目做 `NaturalOrder` 排序并在每次切换时重算；千级同目录首次进入/切集可能卡主线程。应移入 `Dispatchers.Default` 或预排序缓存。 | 依据：`PlayerViewModel.kt:71-77`；Android 主线程预算规范。 | 隐私风险：无
- **R2EA-012** [P2] `MediaStoreScanner` 仍投影已弃用的 `MediaStore.MediaColumns.DATA`，且查询没有显式按 `IS_TRASHED`/`IS_PENDING` 过滤或使用官方 `Bundle` 查询参数/排序参数；依赖系统默认过滤在厂商 ROM 上可能不一致，回收站或写入中的媒体存在进入导入树并被持久化引用的风险，需补显式过滤与 Android 11+ 回归。 | 依据：`MediaStoreScanner.kt:45-76`；MediaStore 官方列语义与 scoped storage 规范。 | 隐私风险：中（可能暴露用户已删媒体条目）
- **R2EA-013** [P1] `docs/architecture.md` 称导入为“事务落库”，实际 `MediaRepository.importFolders` 无 `withTransaction`；需实现整批事务（失败回滚并返回汇总）或修改文档，保持 GEB 同构。 | 依据：`docs/architecture.md:58` 对比 `MediaRepository.kt:57-96`。 | 隐私风险：无
- **R2EA-014** [P1] `EndedOverlay`/`ErrorOverlay` 自动出现时是普通 `Box + Surface`，无语义 dialog/paneTitle、无焦点迁移与 liveRegion 播报；TalkBack 焦点仍留在背后控件。应设置对话框式语义容器、打开时请求焦点、关闭时归还，并播报“播放完毕/播放遇到问题”。 | 依据：`PlayerStateViews.kt:47-165`、`PlayerScreen.kt:744-760`；Android 无障碍焦点管理与状态变化规范（§10/§12）。 | 隐私风险：无
- **R2EA-015** [P2] 播放缓冲指示器（`CircularProgressIndicator`）无 `contentDescription`/`progressBarRangeInfo`/liveRegion，且只在控制层隐藏时显示；读屏用户无法得知正在缓冲。 | 依据：`PlayerScreen.kt:643-653`；ui-ux-pro-max loading states/aria-busy。 | 隐私风险：无
- **R2EA-016** [P2] `DelayedLoadingIndicator` 没有任何可访问语义（无“加载中”标签/progressbar 语义），读屏用户在首页/目录/导入扫描时才遇到的加载态完全静默。 | 依据：`DelayedLoadingIndicator.kt:47-60`；Compose semantics 规范。 | 隐私风险：无
- **R2EA-017** [P2] `AppPrimaryButton` 的 `loading=true` 时按钮被禁用且仅替换 spinner + 文本，没有 `stateDescription`/liveRegion，读屏可能读作普通禁用按钮；应提供“正在导入/正在检查”等状态语义。 | 依据：`AppButtons.kt:37-75`；ui-ux-pro-max toast/loading 可访问性原则。 | 隐私风险：无
- **R2EA-018** [P2] 音量、倍速弹层的 `Slider` 未提供面向用户的 `stateDescription`，TalkBack 按 0..1/0..2 原始数值朗读而非“150% / 1.5 倍速”；应为两者设置单位化状态描述。 | 依据：`PlayerSheets.kt:279-310, 100-130`；Material Slider 无障碍规范。 | 隐私风险：无
- **R2EA-019** [P2] `SectionHeader` 与设置页/播放器弹层的分组标题未使用 `heading()` 语义，读屏无法按“外观/播放与手势/屏幕与后台/软件更新”跳转（A08 仅覆盖 EmptyState 与顶栏）。 | 依据：`SectionHeader.kt`、`SettingsScreen.kt:111-199`；ui-ux-pro-max heading hierarchy。 | 隐私风险：无
- **R2EA-020** [P2] `UpdateSettingsCard` 的状态文案（检查中→下载中→等待 Wi-Fi→已就绪/错误）变化没有 liveRegion 或状态播报；用户点“检查更新”后读屏听不到进展与结果。 | 依据：`UpdatePrompt.kt` `updateStatusText`/`UpdateSettingsCard`；Android 状态变化播报规范（§12）。 | 隐私风险：无

### B2 无障碍、伦理与隐私（R2EA-021–034）

- **R2EA-021** [P2] `PlayerSeekBar` 的 `progressBarRangeInfo` 每 200ms 随播放位置更新；当 TalkBack 聚焦在进度条上时会持续播报百分比刷屏。应为持续播放进度降低语义更新频率，或仅在用户交互/跳转完成时刷新语义值。 | 依据：`PlayerSeekBar.kt:89-97`、`PlayerScreenEffects.kt` 200ms 轮询；Android accessibility live updates 最佳实践。 | 隐私风险：无
- **R2EA-022** [P2] `CurrentFolderCard` 同时有整行 `clickable(onToggleSelection)` 与内部 `Checkbox(onCheckedChange)`，语义树中出现两个重复的切换控件（匿名行按钮 + 复选框），读屏多一次冗余聚焦；应只保留一个 `toggleable` 节点并把文件夹名并入语义。 | 依据：`ImportScreen.kt:518-568`；Compose 语义合并规范（§10）。 | 隐私风险：无
- **R2EA-023** [P3] 设置页主题卡选中态用独立 `Icon(contentDescription="当前主题")` 表达，会与卡片 `selectable` 的“已选中”重复朗读；应将该图标设为 `contentDescription=null` 并依赖 `stateDescription`（已选中/未选中）。 | 依据：`SettingsScreen.kt:271-285, 249-256`；TalkBack 重复标签反模式。 | 隐私风险：无
- **R2EA-024** [P3] 播放器顶栏定时按钮仅在 `contentDescription` 后缀“（进行中）”，未朗读剩余分钟数（剩余时间只在底部状态行文本）；读屏聚焦定时图标无法获知剩余时间。 | 依据：`PlayerControls.kt:153-158`、`PlayerScreen.kt` `sleepRemainingText`；Android 可访问名称应完整表达控件状态。 | 隐私风险：无
- **R2EA-025** [P2] `PlaybackService` 未调用 `NotificationCompat.Builder.setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)`；Android 12+ 默认 FGS 通知延迟约 10 秒展示，锁屏/通知栏播放控制可能出现偏晚。 | 依据：`PlaybackService.kt:188-203`；Android 12 FGS notification delay 规范。 | 隐私风险：无
- **R2EA-026** [P2] 通知栏“停止”动作（`ACTION_STOP`）执行 `player.pause(); player.seekTo(0L); stopSelf()`，但既不通知 `PlayerScreen` 语义也不保留续播进度；用户后续离开播放页时还会把 0 落库，意外丢失观看位置。应区分“停止并保留进度”和“清除会话”。 | 依据：`PlaybackService.kt:70-76`、`PlayerScreen.kt:285-289`；§4 可靠性/§5 心智模型。 | 隐私风险：无
- **R2EA-027** [P2] `GainAudioProcessor.queueInput` 假设输入缓冲剩余字节数恒为偶数，循环中连续两次 `inputBuffer.get()`；若 Media3 传入奇数剩余字节（缓冲边界异常/未来格式变更）会抛 `BufferUnderflowException` 于音频线程，应校验对齐并处理剩余字节。 | 依据：`GainAudioProcessor.kt:39-53`；Android AudioProcessor 线程安全/异常边界。 | 隐私风险：无
- **R2EA-028** [P2] `MediaRepository.saveProgressInBackground` 在 `applicationScope`（`SupervisorJob + Dispatchers.IO`，无 `CoroutineExceptionHandler`）中直接 `launch` 写 Room；磁盘满/数据库损坏时异常会成为未捕获异常导致崩溃，应捕获、记录并降级（不污染播放体验）。 | 依据：`AppContainer.kt:29`、`MediaRepository.kt:105-112`；Android 协程异常处理规范。 | 隐私风险：无
- **R2EA-029** [P2] `HomeViewModel` 的 `uiState` 在 `combine` 中执行 `buildReadyState`，无异常捕获；一旦数据或计算抛错，Flow 终止且 `stateIn` 停在 `Loading`，首页永远转圈。应 `catch` 并暴露可重试错误状态。 | 依据：`HomeViewModel.kt:55-63, 75-125`；§4 容错与有限状态机。 | 隐私风险：无
- **R2EA-030** [P3] `UpdateManager.clearStaleReadyLocked()` 清理失效就绪状态时只删除 SharedPreferences 键，未删除磁盘上已下载的旧 APK（`filesDir/updates`）；与 `loadInitialState` 会删文件不一致，造成存储残留。 | 依据：`UpdateManager.kt:202-225` 对比 `:58-68`。 | 隐私风险：无
- **R2EA-031** [P2] 卸载后云端备份仍保留本地数据：`allowBackup=true` 默认自动备份会把 Room 中的媒体文件名、相对路径、观看进度与 `app_settings` 上传到 Google 云备份，用户卸载应用后云端副本仍存在，与“数据全在本机”的产品承诺冲突；需在隐私说明披露并提供仅本地/排除数据库规则（与 E-162 合并）。 | 依据：`AndroidManifest.xml:16`；Android Auto Backup 机制；§13 行为伦理/数据最小化。 | 隐私风险：高
- **R2EA-032** [P2] 应用授予的 `REQUEST_INSTALL_PACKAGES` 权限一旦打开长期有效，应用未提供权限状态查看或引导用户关闭的路径（仅首次更新时跳系统设置）；应在设置页/隐私说明中展示并可在关闭自动更新后提示撤回。 | 依据：`UpdateManager.kt:164-182`、Manifest 权限；Android 权限最小化与撤销规范。 | 隐私风险：低（权限滥用面）
- **R2EA-033** [P2] 本地 Room 与 SharedPreferences 明文保存完整媒体文件名、相对路径、观看进度与时间戳；在 root、多用户、备份或设备共享场景可读。应在隐私页披露存储字段，并评估最小化字段/可选应用锁或加密（不强制）。 | 依据：`MediaItemEntity`/`ImportedFolderEntity`、`AppSettingsRepository`；§13 透明性与数据最小化、E-08。 | 隐私风险：中
- **R2EA-034** [P2] 更新检查的周期任务约束为 `NetworkType.CONNECTED`（含蜂窝网络），前台回到应用每 60 秒也检查一次，在移动网络下产生用户未明示的请求；除“仅手动检查”外应提供“仅 Wi-Fi 检查更新”或明确蜂窝检查策略（与 E-003/E-114 合并）。 | 依据：`UpdateWorkers.kt:33-45`、`UpdateManager.kt:88-93`；§13 冷静技术与流量透明。 | 隐私风险：低

### B3 AI 交互与伦理预留（R2EA-035–045）

- **R2EA-035** [P2] 未来任何 AI 整理/搜索若把文件名、目录名、标签或字幕送入模型，必须将媒体元数据视为不可信输入：结构化字段传入、不拼接为指令、禁止模型输出直接触发改库/删除/联网等工具调用；加入含“忽略指令”类文件名与字幕的测试样本。 | 依据：§11 上下文显性化/人在回路；OWASP LLM Top 10（Prompt Injection）。 | 隐私风险：中（数据越权/外泄）
- **R2EA-036** [P2] 引入任一 AI 能力时提供应用级“禁用全部 AI”总开关，关闭后停止全部索引/推理并删除模型与向量数据；同时支持通过构建配置/变体完全剥离 AI 依赖，保证低端/离线设备与基础播放不受影响。 | 依据：§11 可调节自主性、§4 优雅降级；D01/D03 的全局兜底。 | 隐私风险：中
- **R2EA-037** [P2] 本地模型/权重下载必须具备：固定来源 allowlist + HTTPS、SHA-256 或发布者签名校验、版本记录与回滚、下载前存储配额检查、校验失败拒绝加载；禁止执行未验证模型文件。 | 依据：D21 的强化（模型供应链完整性）；与 E-108/E-109 更新包校验同理。 | 隐私风险：中
- **R2EA-038** [P2] 为未来 AI 生成的标签/摘要/章节/字幕在数据层记录 `source=ai`、`modelVersion`、`generatedAt`；界面展示与备份导出保持来源标识，不冒充用户数据；删除媒体、移除文件夹或清除 AI 数据时级联清理。 | 依据：§11 信任校准/上下文显性化；D05/D32 的数据生命周期补全。 | 隐私风险：中
- **R2EA-039** [P2] AI 相关文案禁止拟人化人格与情感陪伴诱导（如“我懂你/我会一直陪着你”），不制造焦虑或紧迫；建议理由只引用可验证的本地特征。 | 依据：§13 冷静技术与行为伦理、nudge 原则；E29 的补全。 | 隐私风险：无
- **R2EA-040** [P2] AI 推理/索引任务不得抢占播放与前台服务：运行在可取消的低优先级后台任务，遵守省电/充电/空闲约束，播放中或内存/电量紧张时可挂起并让位，不持有播放 WakeLock。 | 依据：§4 可靠性/§11 成本边界；Android 后台执行与前台服务规范。 | 隐私风险：无
- **R2EA-041** [P2] 建立 AI 输出的无障碍契约：建议卡有可读标题与来源说明，异步出现使用 polite liveRegion 且可关闭播报，所有 AI 操作提供等价手动路径与键盘/开关可达。 | 依据：§10 无障碍/§11 AI 交互；ui-ux-pro-max screen-reader-first。 | 隐私风险：无
- **R2EA-042** [P3] 在隐私说明与产品章程中明确“不使用用户媒体内容或文件名训练/改进模型”，即使未来提供云端 AI 也必须独立同意、默认不上传；写入应用内隐私页与 README。 | 依据：E08/E09 透明性补全；数据最小化。 | 隐私风险：高（对外承诺）
- **R2EA-043** [P3] AI 衍生的向量索引、转录缓存、建议历史须纳入“清除全部本地数据”、单条媒体删除、移除导入文件夹与缓存清理流程，禁止遗留在 `cacheDir` 或其他目录。 | 依据：数据可删除性；D03/D13 的生命周期补全。 | 隐私风险：中
- **R2EA-044** [P3] 上线任何 AI 建议前，在本地样本集（中英混合、长文件名、剧集/课程/音乐、损坏文件）上评测误报率/排序质量并设定准入门槛，保存评测结果；未达标保持关闭。 | 依据：§11 信任校准；F04/F05 的 AI 准入补全。 | 隐私风险：低
- **R2EA-045** [P3] AI 模型升级必须保留 schema 版本、迁移/重建索引入口与失败回退到纯规则结果的降级策略，禁止模型更新后静默丢弃既有用户标签或让 AI 功能不可用拖垮播放。 | 依据：§4 优雅降级与版本演进；长期演进（incubation）。 | 隐私风险：无

### B4 补充视觉/可用性缺陷（R2EA-046）

- **R2EA-046** [P2] `AppPrimaryButton` 在导入进行中（`ImportBottomBar` 传 `enabled = folderCount > 0 && !isImporting`、`loading = isImporting`）会同时进入禁用配色：底色变成 `surfaceElevated`，但加载圈仍固定用 `appColors.onAccent`；浅色主题下近白圈叠在近白底上几乎不可见。应让 loading 态保持主色底（或让 spinner 随实际底色取色）并保留“正在导入…”文本。 | 依据：`AppButtons.kt:40-68`、`ImportScreen.kt:473-478`；浅色主题可读性/设计系统 §2.2、§1.1 规则 3。 | 隐私风险：无

---

## C 跨清单重复与合并建议

| 主题 | 重复/重叠条目 | 建议 |
|---|---|---|
| 播放器浅色对比度 | 交互 I-127/I-128/I-135 已列为 P0，v0.3.1 只修了一部分（主播放键/音频页/进度条/滑杆）；AI 伦理 A25/A26 提到对比度边界 | 以 I-127/I-128/I-135 为主条目；A25 仅保留“边框/控件 3:1 门禁”，不重复描述播放器颜色 |
| TalkBack 进度条语义 | 工程 E-041、AI A01/A02、交互 I-174 | **合并为 I-174 一条**，同步补充 A03（拖动期间抑制播报）与 R2EA-021（持续 200ms 语义更新）为验收子项；工程 E-041 删除重复描述 |
| HUD 播报与控制层自动隐藏 | 工程 E-041、AI A06/A13、交互 I-055/I-173 | 合并到 I-173（播报）与 I-055（焦点不隐藏）；A06/A13 可删除或仅保留索引 |
| 手势层可访问性/替代入口 | 工程 E-041、AI A04/A05、交互 I-175/I-176 | 合并到 I-175/I-176；A04/A05 并入其验收清单 |
| 导入页 Checkbox 语义 | AI A10、交互 I-179、I-012、新增 R2EA-022 | 以 I-179 为主（带上文件夹名、两个动作），并合并 R2EA-022 的“CurrentFolderCard 双重切换节点”具体修复 |
| 弹层/对话框焦点与错误遮罩 | AI A14、B34、C29、交互 I-055/I-072、新增 R2EA-014 | 合并为“遮罩/弹层焦点与播报”一组：B34+I-072（动作）、A14/C29（焦点归还）、R2EA-014（自动出现播报） |
| 字体缩放/固定高度 | 工程 E-040、AI A21–A24、交互 I-155/I-160、视觉清单 | 合并为一条“200% 字体与最大显示大小验收”并列出具体组件清单；AI A23/A24 并入 |
| WindowSizeClass/分屏/大屏 | 工程 E-007/E-008、AI A31/A32、交互 I-232 | 合并为一条平台适配事项；E-008 的 configChanges 另拆为 R2EA-008（重建导致停播的工程后果） |
| RTL | 工程 E-044、AI A33/A34、交互 I-172 | 合并到 I-172（RTL 全量适配与测试） |
| 预测性返回 | 工程 E-001/E-002、AI A35、交互 I-215、E-001 | 合并到 I-215/E-001 一条；把“播放器/弹层 Back 顺序”作为验收点 |
| 权限与通知 | 工程 E-025/E-026/E-027、AI B07–B09/C16/C17/E04、交互 I-179/I-195 | 拆成两条主条目：①Android 14 部分授权需求（E-026/E-027）②通知权限时机与拒绝说明（E-025/C16/E04），B07/B09 只作文案子项；C17 并入 E-027 |
| 导入事务与中断恢复 | 工程 E-086、AI C06、交互 I-069（并发扫描） | 合并为“导入事务原子性 + 中断恢复 + 加载守卫”实施项，E-086 为核心，C06/I-069 为验收 |
| 进度落盘与全表 Flow | 工程 E-061/E-083/E-090、交互 I-029/I-045、R2EA-028 | 合并为“播放进度写入管线”一条：节流/合并写/仅更新 lastPlayedAt/异常处理/语义刷新（R2EA-021）分别列子任务；E-061/E-083/E-090 保留编号互相引用 |
| 缩略图缓存 | 工程 E-070–E-072/E-139/E-176、AI C11、E-071 与 E-107 | 合并为“ThumbnailStore 可靠性”主条目，拆子项：时间戳 key、原子写、负缓存/超时、inFlight 清理、配额清理、失败占位提示 |
| 更新安全 | 工程 E-108/E-109/E-116/E-117/E-121/E-125、新增 R2EA-001/R2EA-002/R2EA-004 | 合并为“更新包完整性与校验”批次：签名证书 + SHA-256 + 严格 tag/host + 重定向限制 + 就绪路径校验 + 启动复验；R2EA-002 作为安装健壮性并入 E-122 |
| 更新体验/伦理 | 工程 E-111/E-113/E-114/E-118/E-119/E-123、AI B22/B23/E01/E02/E03/E10、交互 I-206/I-126、新增 R2EA-020/R2EA-034 | 合并为“更新提示与后台检查策略”：E-119+E-206（忽略版本持久化）、E-118+B23+E-10（更新日志）、E-01/I-126（不打断播放）、E-03/E-18+E-114+R2EA-034（手动/仅 Wi-Fi）、R2EA-020（播报）；E-123 需先修正“已区分已最新/从未检查”的错误前提 |
| 备份与隐私页 | 工程 E-161/E-162/E-163/E-165、AI B24–B26/E05/E08/E09/E11/E12/E13、新增 R2EA-031/R2EA-032/R2EA-033 | 合并为“透明与数据控制”工作包：隐私页包含备份说明/字段清单/权限撤销指引/卸载云备份披露（R2EA-031/032/033）；E-162 作为技术修复，R2EA-031 只补充“卸载后留存”的伦理论证 |
| 许可/关于/反馈 | 工程 E-160/E-161、AI B24/E11/E13/E21/F01/F11/F12 | 合并为“关于中心”一页：版本/许可/LICENSE/隐私/无障碍声明/反馈入口；E-160/E-13/F01 合并 |
| 测试与 CI | 工程 E-128/E-141/E-142/E-145/E-146/E-147/E-153/E-154、AI A41/A42/A46/F09/F17/F18 | 合并为“CI 与质量门禁”主条目，按门禁类型拆子项；E-147 文档漂移为独立 P1（含 PlayerScreen 805 行、feature-ledger 17/20 矛盾、architecture 事务/MediaStyle 描述），避免在 A/B 重复列 |
| AI 治理 | AI D01–D32 与交互 I-185/I-186、新增 R2EA-035–045 | D 清单保留为“未来 AI 总章程”（D01/D03/D04/D22/D25），R2EA 补充技术护栏（投毒/供应链/数据生命周期/无障碍/资源让位/评测）；I-185/I-186 与 D01/D04/D05 合并，避免三处同义 |

---

## D 高优修订建议（针对 round1 两份清单与当前版本）

1. **修正错误/过时断言**：
   - `E-123` 改为“已区分从未检查与已最新，但缺上次检查时间、下载进度、失败重试按钮和更新日志”，避免后续按错误前提改代码。
   - `E-026` 改为“已有 `READ_MEDIA_VISUAL_USER_SELECTED` 检测与横幅，但 `hasPermission` 在 API 34+ 强制要求 `READ_MEDIA_AUDIO`，且无仅音频/仅视频授权路径”。
   - `E-063` 改为“默认 `enableFloatOutput` 未开启时走 PCM16 正常；一旦开启浮点输出或解码器输出浮点，处理器返回 NOT_SET 被旁路；同时未覆盖 24-bit”，并补一条“显式记录实际 AudioFormat encoding 与增益生效路径”。
   - `E-013` 注明 Media3 默认可能已处理 becoming noisy，先实测再决定是否自建监听。
   - `B38` 标注主题白话副标已经在 `AppThemeId.description` + `ThemeCard` 实现，只需处理生僻标题字本身。
   - `A10` 改为“Material3 `Checkbox` + 独立行点击”，去掉“自绘 Checkbox”的错误描述。
2. **把 P0/P1 重新按当前 v0.3.1 排序**：
   - 第一梯队（安全/数据）：**E-108 签名校验、E-109 SHA-256、E-162（+R2EA-031 云备份披露）、E-021 FGS 异常保护、R2EA-008 配置变更停播、E-061/E-083 进度写入风暴**。
   - 第二梯队（系统集成/可靠性）：E-014 MediaSession、E-002/E-001 返回、E-003 insets、E-047/E-048 错误恢复、E-070–072 缩略图、E-086 导入事务、E-011/E-012/E-013 音频路由与焦点。
   - 第三梯队（无障碍/合规）：**A01/A02/I-174 进度条语义、A06/I-173 HUD 播报、A14/R2EA-014 焦点与遮罩播报、A21/A22 大字号、A25 控件 3:1 对比度、B01 字符串资源化、E-161/B24–B26 关于/隐私/许可**。
3. **新增 P0/P1 条目应进入主清单**：
   - `R2EA-001`（更新重定向校验）、`R2EA-002`（FileProvider 崩溃）、`R2EA-008`（配置重建停播）、`R2EA-013`（导入事务文档/实现不一致）、`R2EA-014`（终态遮罩播报与焦点）、`R2EA-028`（进度写入崩溃）、`R2EA-031`（卸载云备份隐私）、`R2EA-035`（AI 提示词注入）建议在总台账中标记 P0/P1 或与对应 E/I 条目合并追踪。
4. **文档与测试基线同步**：
   - 修复 `docs/architecture.md` 的“事务落库”“媒体样式通知”表述，或在实现 E-086/E-014 后更新；同步 `feature-ledger.md` 的 17/20 仪器测试计数与 `PlayerScreen.kt` 805 行事实。
   - 将 round2 新增条目并入 `docs/feature-ledger.md` 新增“工程可靠性/无障碍/隐私/AI 治理”分区，并为每条验收附可执行证据（单测、仪器测试、真机/模拟器记录）。
5. **AI 条目现阶段定位**：当前应用无 AI，D01–D32 与 R2EA-035–045 统一标记为“未来 AI 准入前置条件”，不排入近期迭代；一旦启动 AI 项目，先落地 R2EA-035（注入防护）、R2EA-036（全局关闭/构建剥离）、R2EA-037（模型校验）、R2EA-043（数据生命周期）四条硬门槛，再谈功能。
