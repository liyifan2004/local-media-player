# 05 · 软件架构、可靠性、性能、平台集成与工程化优化清单

> 基线：v0.3.2。Round 1 共 181 条；Round 2 工程审核新增 R2EA-001–020 与 R2EA-046 追加在文末。事实核验（哪些 P0 断言属实/不属实/已修复）见 `audits/round2-engineering-ai-audit.md` §A。R2EA-046（主按钮加载态对比度）已在 v0.3.2 修复。

> 范围：Android 平台集成、播放可靠性、架构与数据、更新与发布、测试与质量、可观测性与隐私。
> 基线：v0.3.0（`versionCode=4`），已通读 `app/` 全部源码与配置、`gradle/libs.versions.toml`、`scripts/release.sh`、`docs/{architecture,release,feature-ledger,interaction-design}.md`。
> 图例：**状态** 已做 / 深化（已做需补强）/ 待做 / 不适用；**优先级** P0（阻塞/安全/数据）· P1（重要，近期）· P2（改进）· P3（可选）；**复杂度** S（≤0.5 天）· M（1–2 天）· L（≥3 天，或涉及架构调整）。
> 条目数：**181**（含已做项的深化建议）。

---

### 1. Android 平台集成

- **E-001** [P1·M·待做] 迁移到 **预测性返回**：`AndroidManifest.xml` 的 `<application>` 增加 `android:enableOnBackInvokedCallback="true"`，核对 `FolderScreen.kt`、`ImportScreen.kt` 的 `BackHandler` 与 Navigation Compose 2.8.5 的返回动画；原因：Android 14/15 默认关闭预测性返回预览，用户看不到上一屏手势预览且与系统手势不一致。
- **E-002** [P1·M·深化] 统一系统 Back 行为：`PlayerScreen.kt` 返回前停止播放/保存进度、`ImportScreen.kt` 逐级目录返回、`FolderScreen.kt` 逐级返回；补齐播放器内按 Back 时若弹层/控制层可见先关弹层的顺序；原因：当前仅目录/导入有 `BackHandler`，播放器依赖导航栈直接 pop，易误退。
- **E-003** [P0·M·待做] 修复 **边到边 insets 审计**：`HomeScreen.kt`/`FolderScreen.kt` 的 `LazyVerticalGrid`/`LazyColumn` 底部 `contentPadding` 未叠加 `navigationBarsPadding()` 或 `WindowInsets.navigationBars`，`ImportScreen.kt` 底部操作栏已加；统一用 `Scaffold` 的 `contentWindowInsets` 或 `WindowInsets.systemBars`；原因：手势导航条下最后一行被遮挡。
- **E-004** [P2·M·待做] **刘海/挖孔与全屏视频**：`MainActivity.kt`/`player` 为视频横屏设置 `layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`（API 28+）并在退出时还原；目前未设置，全屏时画面被黑边裁切。
- **E-005** [P2·S·待做] Android 15（targetSdk 35）强制 edge-to-edge 下核对 `themes.xml` 的 `windowLightStatusBar`/`windowBackground` 与 `MainActivity` 的 `SystemBarStyle`，确认导航栏对比度保护（`isNavigationBarContrastEnforced=false`）与三键导航白底可读性。
- **E-006** [P1·M·深化] 弹层与 Activity 无关的 **系统栏图标恢复**：`PlayerScreenEffects.kt` 的 `RestoreSystemBarsEffect` 只在 dispose 恢复，播放页进入弹层/播完/错误时已处理，但 `ON_STOP` 进后台再回来或旋转时未兜底；在 `MainActivity` 用 `LifecycleResumeEffect` 按主题重同步；原因：系统栏图标可能在视频页返回后保持白色。
- **E-007** [P1·M·待做] 用 **WindowSizeClass** 替代 `LocalConfiguration.screenWidthDp`：`ScreenLayoutPolicy.kt`、`HomeScreen.kt`、`FolderScreen.kt`、`PlayerAudioLayout.kt`、`PlayerScreen.kt`；原因：分屏/多窗口/折叠屏下 `LocalConfiguration` 仍是整屏尺寸，网格列数与音频横竖屏判断会错位；引入 `androidx.compose.material3:material3-window-size-class`。
- **E-008** [P1·S·待做] **多窗口/分屏**：核对 `android:resizeableActivity`（默认 true）、`PlayerScreen` 演示尺寸变化时 `resizeMode`、`AudioPlayerLayout` 的 `BoxWithConstraints` 与 `PlayerSheets` 高度；当前 Manifest 的 `configChanges` 未含 `density|uiMode|fontScale`，系统字体/深浅色变化会重建 Activity，需验证状态保持。
- **E-009** [P1·L·待做] **画中画（PiP）**：Manifest 增加 `android:supportsPictureInPicture="true"` 与 `android:configChanges="screenSize|smallestScreenSize|screenLayout|orientation"`（已部分有）；视频播放中 `onUserLeaveHint` 调 `enterPictureInPictureMode(PictureInPictureParams)`，隐藏控制层，提供 PiP 播放/暂停/快进动作；原因：本地视频播放器最常用的系统级多任务能力。
- **E-010** [P2·S·待做] 横竖屏策略：`PlayerScreen.kt` 当前跟随系统旋转设置；补“仅横屏锁定/跟随传感器”按钮或设置，使用 `requestedOrientation`；同时处理 `configChanges` 已声明的方向变更不重建 Activity 下的状态一致性。
- **E-011** [P2·S·待做] **音量键语义**：`PlayerScreen` 未拦截 `KEYCODE_VOLUME_UP/DOWN`；要么让系统音量键调系统媒体音量并在应用内显示 HUD，要么提供“音量键调应用内音量”设置（`AudioManager`/`onKeyDown`）；目前应用内 0–200% 音量只能手势与弹层调节。
- **E-012** [P1·M·深化] **音频焦点**：`PlaybackEngine.kt` 已通过 `ExoPlayer.Builder.setAudioAttributes(..., handleAudioFocus = true)`（ExoPlayer 默认处理 duck/pause），但无焦点回调 UI 反馈、来电暂停、焦点恢复后的状态同步；增加 `AudioManager.OnAudioFocusChangeListener` 或 `Player.Listener` 观察并以 HUD 提示“被其他应用暂停/恢复”；核对 `C.AUDIO_CONTENT_TYPE_MOVIE` 对音乐场景是否合适。
- **E-013** [P1·M·待做] **耳机拔出/音频路由变化**：显式监听 `AudioManager.ACTION_AUDIO_BECOMING_NOISY`（或确认 ExoPlayer `AudioFocusManager` 内部已注册），断开蓝牙/有线耳机时暂停并 HUD 提示；当前实现不明确展示该行为，且切外放有隐私尴尬。
- **E-014** [P0·L·待做] **MediaSession 与 MediaSessionService**：用 `androidx.media3:media3-session` 的 `MediaSessionService` 替换 `PlaybackService.kt` 自定义前台服务，接入 `MediaSession`、`MediaStyle` 通知（进度条/拖动/上一首/下一首/停止）、锁屏控制、系统媒体中心、蓝牙/耳机线控与 Android Auto；原因：`feature-ledger.md` 明确列为待办，当前自定义通知无进度、无系统媒体集成。
- **E-015** [P2·S·待做] **媒体键与蓝牙线控**：`MediaSession.Callback` 实现 `onPlay/onPause/onSeekTo/onSkipToNext/onSkipToPrevious`、`onSetPlaybackSpeed`，声明 `MediaButtonReceiver`；当前仅服务内 Intent 动作，无硬件键响应。
- **E-016** [P1·S·待做] **通知小图标**：`PlaybackService.kt` 使用 `R.drawable.ic_launcher` 作为 `setSmallIcon`；通知栏会把彩色/自适应图标渲染为白块或裁切异常，应新增单色 `res/ drawable/ic_stat_playback.xml`。
- **E-017** [P2·S·待做] **通知动作图标与文案**：当前使用 `android.R.drawable.ic_media_*` 系统旧图标与硬编码中文，换为项目矢量图标与 `strings.xml` 资源；`setContentText` 增加缓冲/错误状态与当前媒体类型。
- **E-018** [P1·M·待做] **通知点击回到播放页**：`PlaybackService.kt` 的 `contentIntent` 只打开 `MainActivity`（`FLAG_ACTIVITY_CLEAR_TOP`），未携带 mediaId，点击后回到首页而非当前播放页；应通过 `PendingIntent` extra + `MainActivity.onNewIntent` 或 deep link 导航到当前 `PlayerScreen`。
- **E-019** [P1·M·待做] **通知渠道拆分与版本化**：当前单一 `playback_control` 低重要性静音渠道；拆分“播放控制（低/默认）”“更新下载完成/失败（默认）”，设置 `channel.setShowBadge(false)` 已做但无用户跳转渠道设置入口；后续新增通知类型时做渠道 ID 版本化。
- **E-020** [P1·S·待做] **锁屏隐私**：`PlaybackService` 通知 `visibility=VISIBILITY_PUBLIC` 会在锁屏显示文件名（可能包含私人信息）；改为遵循设置或默认 `VISIBILITY_PRIVATE`，锁屏显示应用名与通用文案。
- **E-021** [P0·M·待做] **Android 14/15 前台服务健壮性**：`PlaybackService.sync` 调用 `startForegroundService` 未捕获 `ForegroundServiceStartNotAllowedException`（后台启动限制）与 `SecurityException`；`startForeground` 增加类型校验与失败降级（本地继续播放）；targetSdk 35 下核对 `mediaPlayback` 类型在暂停/长时间后台时的系统限制与手动 `stopSelf` 时机。
- **E-022** [P1·M·待做] **前台服务生命周期归属**：当前服务启动/停止由 `PlayerScreen.kt` 的 `LaunchedEffect(item.id)` 与 `onDisposeCleanup` 驱动，离开播放页即 `stopAndClear` + `stopService`，`backgroundPlayback=true` 只在“停留在播放页锁屏/切后台”时有效；若产品希望返回首页继续听，应把播放会话归属移到 Service/ViewModel，并配迷你播放条（见 E-073）。
- **E-023** [P2·S·待做] `PlaybackService.onStartCommand` 返回 `START_NOT_STICKY`；若进程被系统回收，通知与播放同时消失；配合 MediaSessionService 或持久化会话实现悬浮窗/通知重建；`onTaskRemoved` 处理划卡行为与后台播放设置一致。
- **E-024** [P1·S·深化] **唤醒锁重复**：`PlaybackEngine.kt` 已 `setWakeMode(C.WAKE_MODE_LOCAL)`（ExoPlayer 内部自持 WakeLock），`PlaybackService.kt` 又自建 `PARTIAL_WAKE_LOCK`；移除其一（推荐保留 ExoPlayer wake mode 或统一由服务管理），避免重复持锁与电量诊断混乱，并在异常/错误时确保释放。
- **E-025** [P1·M·待做] **通知权限时机与拒绝路径**：`PlayerScreenEffects.kt` 的 `NotificationPermissionEffect` 每次进入播放器都 `LaunchedEffect(Unit)` 请求（Android 13+）；已拒绝后不会再次弹系统框，但无解释与“去设置开启通知”引导；应在首次导入完成或首次播放前带说明请求，记录状态，拒绝后不阻断本地播放并提供设置入口（`ACTION_APP_NOTIFICATION_SETTINGS`）。
- **E-026** [P1·M·深化] **Android 14 部分媒体授权**：`MediaPermissions.kt` 已兼容 `READ_MEDIA_VISUAL_USER_SELECTED`，但 `hasPermission` 要求 `READ_MEDIA_AUDIO` 必须授权，且未区分“仅部分视频可读”；应支持只授权视频/只授权音频的独立路径、解释部分授权范围，并提供“选择更多视频”重新拉起（`RequestMultiplePermissions` 含 `READ_MEDIA_VISUAL_USER_SELECTED` 或 `ACTION_PICK_IMAGES`）。
- **E-027** [P1·M·待做] **部分授权的持久性风险**：Android 14 用户选择的部分媒体授权在进程重启/权限回收后可能失效，`MediaStoreScanner` 扫描得到的 URI 之后播放/缩略图可能 `SecurityException`；在 `PlayerScreen`/`ThumbnailStore` 捕获权限异常并提示重新授权/重新导入，`MediaStoreScanner` 不应仅吞掉 `SecurityException` 返回空列表（当前无法区分“无媒体”与“无权限”）。
- **E-028** [P1·L·待做] **SAF 导入**：支持 `ACTION_OPEN_DOCUMENT_TREE` + `takePersistableUriPermission` 导入 MediaStore 未索引的音频/视频（下载目录、DocumentProvider），`DocumentFile` 遍历构树并持久化 `treeUri`；当前仅 MediaStore，`feature-ledger.md` 待办已列，且需处理授权撤销与 URI 失效。
- **E-029** [P1·M·待做] **外置 SD 卡/USB 卷**：`MediaStoreScanner.kt` 只查 `EXTERNAL_CONTENT_URI`（主卷），且路径回退写死 `/storage/emulated/0`；应使用 `MediaStore.getExternalVolumeNames(context)` 遍历可移动卷并保存 volume 信息，否则 SD 卡媒体无法导入且相对路径错乱。
- **E-030** [P2·M·待做] **Intent 过滤器（外部打开/分享）**：Manifest 仅 LAUNCHER；增加 `ACTION_VIEW`（`video/*`、`audio/*`、`content://`/`file://`）与 `ACTION_SEND`（分享导入/播放），Android 13+ 使用带类型的 `intent-filter` 与 `onNewIntent` 处理；原因：系统文件管理器/相册“用其他应用打开”是播放器基础入口。
- **E-031** [P3·M·待做] **App Shortcuts**：`ShortcutManagerCompat` 动态快捷方式“继续观看”“最近播放”“导入文件夹”，长按桌面图标直达；当前无 `shortcuts.xml`。
- **E-032** [P3·M·待做] **桌面 Widget（Glance）**：最近播放/继续观看小组件，点击通过 deep link 进播放器；当前无 `appwidget-provider` 与 Glance 依赖。
- **E-033** [P3·M·待做] **Quick Settings Tile**：`TileService` 提供播放/暂停或睡眠定时快捷开关；适合音频用户。
- **E-034** [P3·L·待做] **Android Auto / Assistant / App Actions**：基于 Media3 `MediaLibraryService` 暴露媒体树给 Android Auto 与语音助手（`PLAY_MEDIA`）；本地播放器长期可选能力。
- **E-035** [P2·S·待做] **启动画面（Android 12+ SplashScreen）**：`themes.xml` 使用 `android:Theme.Material.NoActionBar`，未接入 `Theme.SplashScreen`/`windowSplashScreenAnimatedIcon`、`postSplashScreenTheme`；应用冷启动首帧为纯色窗口，接入可减少白屏/闪屏并衔接 Compose 首帧。
- **E-036** [P3·S·不适用/待做] **键盘与 D-pad**：无外接键盘快捷键（空格播放、方向键 seek、F 全屏、M 静音）；当前触屏优先，可低成本补 `onPreviewKeyEvent` 并在焦点遍历上核查 `focusable` 可见性。
- **E-037** [P2·M·待做] **系统的“减弱动态效果/动画缩放”**：Compose `tween` 会遵循 `LocalMotionDurationScale`，但 `AppNavHost.kt` 转场、`PlayerScreen` `AnimatedVisibility` 与 `ModalBottomSheet` 需在动画缩放 0 时验证无残留延迟；同时确认无自定义无限动画。
- **E-038** [P3·S·待做] **动态取色（Material You）**：当前固定 8 套自研主题（有意不采用蓝色系）；可选增加第 9 项“跟随壁纸”（Android 12+ `dynamicLightColorScheme`/`dynamicDarkColorScheme`）或明确不做的产品决策，`Color.kt` 保留静态回退。
- **E-039** [P2·M·待做] **跟随系统深浅色**：`AppThemeId` 无“跟随系统”模式，系统切换深浅色时应用主题不响应；可在设置增加主题模式（浅/深/跟随系统），`MainActivity` 监听 `isSystemInDarkTheme()` 映射到对应浅/深主题。
- **E-040** [P2·M·待做] **无障碍字号与显示大小回归**：`Type.kt` 全部使用 `sp`（已做），但大量固定 `height(48.dp)`、`heightIn(min=52.dp)`、卡片固定比例与 `maxLines=1/2` 在 `font_scale=1.3/2.0` 下可能裁切；用 `autoSize`、`heightIn(min=)` 替代固定高，并纳入截图/仪器回归（见 E-146）。
- **E-041** [P1·M·待做] **TalkBack 语义补全**：`PlayerSeekBar.kt` 缺少自定义语义 `setProgress`/`progressBarRangeInfo` 动作（读屏无法步进调整进度）；`PlayerScreen` 的手势层 `PlayerGestureLayer` 对读屏不可操作（需提供语义动作与替代按钮，已有一排控制按钮可补充描述）；HUD/提示用 `liveRegion` 播报；`docs/interaction-design.md` 第 14 节已列为待办。
- **E-042** [P2·S·待做] **高对比度/色盲**：适配 Android 高对比度文字与色彩校正模式（`Settings.Secure.HIGH_TEXT_CONTRAST_ENABLED`），确认 `borderSubtle` 描边在强制色彩下仍可辨识；`PaletteContrastTest` 已覆盖普通对比度（已做），补高对比度用例。
- **E-043** [P2·S·待做] **触控目标与间距**：`PlayerControls.kt` 的中心快退/快进 `SeekStepButton` 为 52dp、其余图标按钮 48dp 已合规；核查 `ChoiceChip`（44dp，文档注明）、`BreadcrumbBar`、`HomeScreen` 文件夹“更多”按钮与 `SettingsScreen` 行内控件的 48dp 热区与 ≥8dp 间距，并补 Compose `TouchTargetSizeCheck` 测试。
- **E-044** [P3·S·待做] **RTL 支持**：Manifest 声明 `supportsRtl="true"` 且返回图标使用 `AutoMirrored`（已做），但文本硬编码中文、无 RTL 验证；抽取字符串后做 RTL 截屏回归，并核对 `PlayerControls` 水平布局镜像。
- **E-045** [P2·S·待做] **系统亮度手势副作用**：`KeepScreenOnAndBrightnessEffect` 仅在 `onDispose` 还原窗口亮度；若播放页进入后台再回来或系统亮度改变，恢复值可能不对；在 `ON_STOP` 还原并把窗口亮度改为相对当前系统亮度而非猜测 `Settings.System.SCREEN_BRIGHTNESS`（部分 ROM 读取需权限）。
- **E-046** [P2·S·待做] **权限拒绝后的引导入口**：`ImportScreen.kt` 已有“去设置”，但无“本应用通知设置”“电池优化/自启动”引导；国产 ROM 后台保活需要用户手动设置时提供说明页（不强制）。

---

### 2. 播放可靠性与媒体能力

- **E-047** [P0·M·待做] **ExoPlayer 错误恢复与重试**：`PlayerScreenEffects.kt` 的 `onPlayerError` 仅传一句通用文案，`PlayerStateViews.kt` 的 `ErrorOverlay` 只有“返回媒体库”；应区分可重试错误（本地文件瞬时 IO、Seek 越界）并给“重试”“播放下一个”“用外部应用打开”，并调用 `player.prepare()` 重试。
- **E-048** [P1·M·待做] **PlaybackException 错误码映射**：将 `PlaybackException.errorCode`（`ERROR_CODE_IO_FILE_NOT_FOUND`、`ERROR_CODE_DECODER_INIT_FAILED`、`ERROR_CODE_UNSUPPORTED_FORMAT`、`ERROR_CODE_DECODING_FAILED` 等）映射为具体中文提示（文件已删除/格式不支持/解码器异常/权限失效），当前统一文案无法排查（`PlayerScreenEffects.kt`）。
- **E-049** [P1·M·待做] **解码器回退与扩展格式**：`PlaybackEngine.kt` 的 `DefaultRenderersFactory` 未配置 `setExtensionRendererMode(EXTENSION_RENDERER_MODE_ON/PREFER)`；对 AC3/EAC3/DTS/TrueHD、部分 FLAC/OPUS 设备硬解缺失会失败；评估引入 `media3-exoplayer-ffmpeg` 或明确支持格式清单，并记录 `MediaCodecSelector` 回退日志。
- **E-050** [P1·M·待做] **LoadErrorHandlingPolicy 与超时**：自定义 `LoadErrorHandlingPolicy`（重试次数/退避）与 `DefaultLoadControl` 缓冲档位；本地源用于快速失败提示，未来 SMB/WebDAV 网络源用于重试；当前使用默认策略，网络抖动无恢复策略。
- **E-051** [P1·M·待做] **默认渲染器/音轨选择**：`PlaybackEngine` 使用默认 `DefaultTrackSelector`；多音轨媒体（双声道/多语言）无法选择音轨，需暴露 `TrackSelectionParameters` 并在播放器加音轨切换面板；同时处理轨道切换后增益处理器重建（`onConfigure`）状态保持。
- **E-052** [P1·L·待做] **内嵌字幕与外挂字幕**：Media3 默认支持内嵌 CEA-608/708、WebVTT/SSA 等，但 `PlayerScreen.kt` 未挂 `SubtitleView`/Compose 字幕渲染，无字幕轨道选择与样式设置；外挂同名 `.srt/.ass/.vtt`（Media3 需注音或转换/自定义 `SubtitleParser.Factory`）需支持；`feature-ledger.md` 已列为待办。
- **E-053** [P2·M·待做] **字幕渲染与可访问性**：字幕字号/背景/位置设置、屏幕旋转与 PiP 下可读性、外挂字幕编码检测（UTF-8/GBK/BIG5 识别或选择），以及 `Captions` 无障碍语义。
- **E-054** [P1·M·待做] **媒体元数据读取与展示**：当前 `MediaStoreScanner` 只取标题/时长/大小/修改时间，`AudioPlayerLayout` 仅显示标题与目录；应读取并持久化 artist、album、track、年份、专辑封面 URI（`MediaStore.Audio.Media.ARTIST/ALBUM/ALBUM_ID`），音频页展示歌手/专辑，通知与锁屏展示完整元数据。
- **E-055** [P1·M·深化] **音频封面提取回退**：`ThumbnailStore.kt` 音频只取 `MediaMetadataRetriever.embeddedPicture`；很多 MP3 未内嵌封面但 MediaStore 有 `albumart`/`ALBUM_ID` 封面，应增加 `content://media/external/audio/albumart/{albumId}` 回退与在线/本地无封面占位，避免音频页空白。
- **E-056** [P1·M·待做] **播放队列与自动连播**：`PlayerScreen.kt` 播完仅显示 `EndedOverlay` 手动“播放下一个”；`PlayerViewModel` 已有同目录兄弟队列，应增加“自动连播”设置（开关/倒计时）、循环/单曲/随机、切换过渡（`setMediaItem` 无缝衔接可评估 `setMediaItems` 连续队列），`feature-ledger.md` 已列为待办。
- **E-057** [P1·L·待做] **自建播放列表**：Room 新表 `playlists`/`playlist_items`、domain 排序/循环规则、添加/移除/重排 UI；`docs/architecture.md` 演进方向已列。
- **E-058** [P1·M·待做] **后台播放会话模型**：当前 ExoPlayer 在 `PlayerScreen` 销毁即 `stopAndClear`；`backgroundPlayback` 只在页面存活时生效；将播放会话上移到 `PlaybackEngine`/Service，支持从首页/通知继续播放、迷你播放条、上次会话恢复（mediaId、队列索引、位置、倍速、定时、睡眠定时）。
- **E-059** [P1·M·待做] **进程死亡恢复**：`PlayerViewModel` 的 `latestPositions`、播放队列、当前 mediaId 仅在内存；`PlaybackService` 为 `START_NOT_STICKY`；应持久化当前播放会话（Room/DataStore）并在应用或服务重启时可恢复播放状态；同时为 `sleepTimerOptionKey/sleepDeadlineMs`（`rememberSaveable`）在进程死亡后提供恢复或说明失效边界。
- **E-060** [P1·S·待做] **未知时长媒体的进度保存**：`PlayerViewModel.recordPosition` 在 `durationMs <= 0` 时直接 return，流式/损坏/未知时长媒体进度不落盘；应使用 `player.duration` 回退到 `item.durationMs`，并在 `STATE_ENDED` 时强制落盘 0/末尾。
- **E-061** [P0·M·待做] **进度落盘频率与并发**：`PlaybackProgressEffect` 每 1 秒调用 `recordPosition` → `MediaRepository.saveProgressInBackground` 每次 `externalScope.launch` 写 Room，导致整表 Flow 每秒发射、首页/目录重算与主线程压力；改为节流（5s/暂停/切后台/离开）并合并写（conflated channel 或只写最后值），仅播放状态变化/暂停时写 `lastPlayedAt`。
- **E-062** [P1·M·待做] **睡眠定时移出 Composition**：`SleepTimerCountdownEffect` 属于 `PlayerScreen` 组合副作用，进程死亡/离开播放页即失效；定时应归属播放服务/会话管理器，持久化 deadline，支持退出播放页仍生效、播完当前/到点淡出暂停与通知展示剩余时间（`SleepTimerPolicy` 纯规则可直接复用）。
- **E-063** [P1·M·深化] **软件增益处理器覆盖范围**：`GainAudioProcessor.kt` 只处理 `ENCODING_PCM_16BIT`，`PlaybackEngine.kt` 传入 `enableFloatOutput` 时设备可能走 `PCM_FLOAT` 输出，处理器 `onConfigure` 返回 `NOT_SET` 后被旁路，导致 >100% 音量在部分设备上无效；应支持 `ENCODING_PCM_FLOAT`（以及 24-bit/8-bit 转换或统一 sink 格式），并记录当前生效路径。
- **E-064** [P2·S·深化] **软件增益性能与音质**：`GainAudioProcessor.queueInput` 逐 byte `get/put` 循环在音频线程执行，且增益为 1 时仍全量处理；应为 `gain<=1f` 快速旁路、使用 `ByteBuffer.asShortBuffer` 批量处理、考虑软限幅（tanh/限幅器）替代硬削波减少失真，并补吞吐基准（E-151）；`VolumeGainPolicy.applyGainPcm16` 输出为硬削波。
- **E-065** [P3·M·待做] **均衡器与音效**：基于 `player.audioSessionId` 连接系统 `Equalizer`/`BassBoost`，设置页提供预设/开关与“音效会改变音色”说明；需在音频会话变化时重绑，并与软件增益协调；`docs/architecture.md` 已列为后续可选。
- **E-066** [P1·M·待做] **Media3 与 PlayerView 互操作**：`PlayerScreen.kt` 用 `AndroidView(PlayerView)`，`update` 每次重组重设 `player`/`keepScreenOn`/`resizeMode`（虽 Compose 跳过未变参数，仍建议用 `remember`/`DisposableEffect` 管理）；评估迁移 Media3 1.6+ 的 `media3-ui-compose`（`PlayerSurface` + Compose 控件）以消除 View 互操作与 Z 轴层级问题；`PlayerView` 默认 `SurfaceView` 在动画覆盖层/裁剪下需验证。
- **E-067** [P1·M·待做] **下一集预加载与无缝播放**：Media3 1.6+ 可用 `setPreloadConfiguration` 预加载下一媒体，或提前 `setMediaItem` 双缓冲；当前切集走 `prepareAndPlay` 重新 prepare 有加载空窗；对连续剧集体验提升明显。
- **E-068** [P2·S·待做] **播放统计与媒体信息面板**：使用 `Player.Listener`/`AnalyticsListener` 收集实际编码、分辨率、码率、丢帧、缓冲耗时，在播放器“信息”弹层展示文件名、路径、大小、编码与播放统计，便于排查“无法播放/卡顿”。
- **E-069** [P2·L·待做] **网络媒体源准备（SMB/WebDAV）**：新增 `MediaSource` 抽象、Media3 `SimpleCache`/`DefaultCacheFactory` 磁盘缓存、`LoadErrorHandlingPolicy` 与凭据安全存储（Keystore/EncryptedSharedPreferences）；当前 `MediaItem.fromUri` 仅支持本地 `content://`，未来网络源需缓存上限/清理策略。
- **E-070** [P1·M·待做] **缩略图失败处理与负缓存**：`ThumbnailStore.load` 提取失败返回 null 且不缓存结果，滚动时同一坏文件反复重试；应增加失败标记/短期负缓存、错误占位（类型图标已做）、提取超时（`MediaMetadataRetriever` 无超时，需 `withTimeout` 或线程隔离）、并处理损坏文件不卡队列。
- **E-071** [P1·M·待做] **缩略图缓存失效与磁盘上限**：缓存文件名仅 `SHA-1(uri)`，不包含 `dateModifiedMs`/大小，媒体文件替换后显示旧图；磁盘缓存无容量上限、无清理与原子写（直接 `outputStream` 写入可能留下半张图）；应按 uri+size+mtime 生成 key、临时文件 rename、限制磁盘配额（如 100MB）并在启动/设置清理，同时清理已删除文件夹的孤儿缩略图。
- **E-072** [P1·S·待做] **缩略图内存泄漏与缓存策略**：`ThumbnailStore.inFlight` map 为每个 uri 创建 `Mutex` 且永不移除，长期浏览大媒体库会累积；提取时先用全尺寸 `getFrameAtTime` 再 `createScaledBitmap` 产生瞬时内存峰值，音频内嵌大图同样；应采用 `inFlight` 引用计数/完成后移除、按 `Runtime.maxMemory` 调整 16MB LRU、`LruCache.entryRemoved` 处理回收、并对视频帧做采样/目标尺寸解码。
- **E-073** [P2·S·深化] **后台播放产品边界**：当前 `backgroundPlayback=false` 时 `ON_STOP` 暂停，`true` 时离开播放页仍会因 `onDisposeCleanup` 停止；明确“返回即停”还是“后台续播+迷你条”，避免设置项与行为不一致（`PlayerScreen.kt`、`PlayerScreenEffects.kt`）。
- **E-074** [P2·S·待做] **音频焦点丢失后的恢复策略**：区分瞬时丢失（导航播报/通知音：duck 后恢复）与永久丢失（其他播放器抢占：保持暂停）；结合 ExoPlayer 焦点策略验证 `playWhenReady` 恢复时机，避免来电结束后自动外放或与其它应用抢焦点。
- **E-075** [P2·S·待做] **媒体源删除/移动后的失效处理**：`PlayerScreen` 播放错误提示“文件可能已被移动或删除”，但不提供“从媒体库移除失效条目/重新扫描”；在目录与首页标记失效条目并提供清理入口，避免每次打开同一错误。
- **E-076** [P2·M·待做] **视频画面增强与手势**：`PlayerResizeModes` 仅适应/铺满/拉伸，且 `resizeIndex` 用 `remember` 不随旋转保存（改 `rememberSaveable`）；可补缩放/长按倍速已有，旋转锁定、画面比例按媒体记忆。
- **E-077** [P2·S·待做] **播放速度边界**：`player.setPlaybackSpeed` 在 0.25x–4x 下部分设备音频变调/不支持高倍速（>2x 可能静音）；需验证 `DefaultAudioSink` 的 Sonic 处理与设备兼容，必要时仅音频限速并提示；长按倍速固定 `PlaybackSpeedPolicy.LONG_PRESS_SPEED=2f`，`AppSettings.longPressSpeed` 字段已存在但未使用/无 UI（死配置，见 E-094）。
- **E-078** [P2·M·待做] **播放器状态集中化与竞态**：`PlayerScreen.kt` 内 20+ 个 `remember` 状态与多个 `LaunchedEffect`（`item.id`、`playRequestId`、volume、sync）易产生顺序竞态（如切集后旧 handler 迟到）；抽离 `PlayerSessionState`/ViewModel 或状态机，统一事件入口（播放、切集、错误、定时、离开），便于单元测试与进程恢复。
- **E-079** [P1·S·待做] **200ms 轮询与重组开销**：`PlaybackProgressEffect` 每 200ms 更新 `currentPositionMs/bufferedPositionMs/isPlaying` 等全局 `remember` 状态，暂停/控制层隐藏时也持续触发快照与重组；改用 `Player.Listener` 事件 + `snapshotFlow`/`derivedStateOf`，进度文本/进度条细粒度订阅，后台时降频或停止轮询（保留必要时）。
- **E-080** [P2·S·待做] **Seek 边界与未知时长**：`seekTo` 在 `durationMs<=0` 时直接忽略并仍 `touchControls()`；进度条拖动在未知时长下无法进行；应对 `C.TIME_UNSET` 处理、允许直播/未知时长禁用拖动并提示。
- **E-081** [P2·S·待做] **外挂播放兜底**：当 Media3 无法解码某些格式时提供“用其他应用打开”`Intent.createChooser(ACTION_VIEW)`；当前无外部播放器能力。
- **E-082** [P2·M·待做] **播放器唤醒锁/音频焦点与省电长测**：`feature-ledger.md` 待办“电量长测”“真机不同机型增益音质验证”；建立 1 小时息屏播放、蓝牙耳机、来电/拔耳机、切后台 30 分钟 的验收脚本与结果记录。

---

### 3. 架构、数据与性能

- **E-083** [P0·M·待做] **消除全表 Flow 风暴**：`MediaItemDao.observeAll()` 与 `observeByFolder()` 在每秒进度写入后都会重新发射整表；`HomeViewModel`/`FolderViewModel` 随之重建全部摘要与排序（且在 `stateIn(viewModelScope)` 的 Main 调度器执行 `buildReadyState`/`childDirectories`）；应拆分列表查询与进度查询（或 `distinctUntilChanged`、独立 progress 表/列更新不触发列表流），并把计算放到 `Dispatchers.Default`。
- **E-084** [P1·M·待做] **Paging 3 分页与大媒体库**：当前所有界面一次性加载 `List<MediaItemEntity>`（首页全部条目、目录文件夹全部条目）；万级媒体库内存与计算压力大；引入 Paging 3（Room `PagingSource`）或分页/索引查询，列表使用 `collectAsLazyPagingItems`；同时优化首页文件夹统计（SQL 聚合替代内存分组）。
- **E-085** [P1·M·待做] **相对目录树计算复杂度**：`RelativeFolderTree.childDirectories` 每次 combine 都对 `allItems.map{parentPath}` 做 `allDirectoryPaths` 再 O(d×p) 计数；`FolderViewModel` 每次进度写入都重算；改为一次构建目录索引缓存（按 folderId/item 版本），或 SQL `GROUP BY parentPath` 聚合，避免目录页大文件夹卡顿。
- **E-086** [P1·M·待做] **导入事务原子性**：`MediaRepository.importFolders` 逐个文件夹插入（先插 folder 再 `insertAll` items），无外层事务；进程中断会留下空文件夹或部分条目；且每个 plan 单独调用 DAO 事务导致多次提交；改为 `database.withTransaction { ... }` 整体导入、分批插入并返回精确汇总；建议在 repository 注入事务执行器或把事务下沉到 DAO。
- **E-087** [P2·S·待做] **URI 唯一约束与跨文件夹导入语义**：`MediaItemEntity` 对 `uri` 全局唯一，同一文件若被两个导入根目录覆盖（如根目录与子目录）第二次被 IGNORE 跳过并计入 skipped；确认产品语义（允许同 URI 属于多个导入文件夹？）并在 UI 提示，或改为 `(folderId, uri)` 唯一索引。
- **E-088** [P1·M·待做] **Room schema 迁移与测试**：`MediaLibraryDatabase` version=1，已导出 `app/schemas/1.json`，但无迁移测试、无 `MigrationTestHelper` 依赖；后续加列（artist/album/track/missing/thumbnailKey/playlists）必须提供 `MIGRATION_1_2` 与迁移仪器测试，`Room.databaseBuilder` 不启用 destructive fallback（当前正确，保持）。
- **E-089** [P2·S·待做] **DAO 索引与查询优化**：`MediaItemDao.getSiblings` 已有 `(folderId, parentPath)` 索引，但查询还过滤 `mediaType`；建议复合索引 `(folderId, parentPath, mediaType)`，`observeAll` 增加最近播放索引 `lastPlayedAt`；`observeByFolder` 的 `ORDER BY relativePath` 与 UI 自然排序不一致（UI 再次排序），统一排序字段或在 SQL 不做无用排序；所有 DAO 查询返回实体全列，可投影列表所需字段（大媒体库）。
- **E-090** [P1·S·待做] **进度写入模型**：`updateProgress` 每次同时写 `positionMs` 与 `lastPlayedAt=now`，导致每次 1s 心跳都改变“最近播放排序”与“继续观看”排序；`lastPlayedAt` 应仅在开始播放/暂停/离开时更新，`positionMs` 单独轻量更新；并评估 `UPSERT`/仅 changed 写入。
- **E-091** [P1·M·待做] **依赖注入与可测试性**：`AppContainer` 手动构造全部依赖（简单、零反射，优点保留），但 `UpdateManager` 是静态单例、`PlaybackEngine` 在 `Application.onCreate` 立即创建 `ExoPlayer`、`MediaStoreScanner`/`ThumbnailStore` 硬编码 `Dispatchers.IO` 与系统时钟；抽出 `Clock`/`DispatcherProvider`/`ReleaseSource`/`Downloader` 接口注入，既利于测试（E-136/E-137）也降低启动成本；暂不急于引入 Hilt（YAGNI），保持接口清晰即可。
- **E-092** [P1·S·待做] **启动性能：延迟初始化**：`OneFrameApplication.onCreate` 同步构造 Room、`ThumbnailStore`、`PlaybackEngine`（ExoPlayer 创建含音频/渲染器初始化）并 `SharedPreferences` 同步读取 `readSettings()`，首帧前主线程磁盘与 native 初始化；ExoPlayer 改为首次进入播放页/播放时才创建，SharedPreferences 改 DataStore 异步读取或延迟读取，用 Macrobenchmark 验证冷启动（E-148）。
- **E-093** [P2·M·待做] **设置存储迁移与并发安全**：`AppSettingsRepository.update` 读 `_settings.value` 再写回，若多线程同时调用会丢更新（当前均主线程但无保证）；`SharedPreferences.apply` 每字段全量重写；建议迁移到 DataStore Preferences（类型安全、Flow、迁移、无主线程磁盘 IO），迁移前至少加 `Mutex`/原子 `update` 与设置版本键。
- **E-094** [P2·S·待做] **死配置与不一致字段**：`AppSettings.longPressSpeed` 被持久化但 UI 不可改且 `PlaybackSpeedPolicy.effectiveSpeed` 固定返回 `LONG_PRESS_SPEED=2f`；要么暴露设置并接入策略，要么删除字段，避免“看似可配实际无效”；`appVolumeLevel` 在 `PlayerScreen` 以 `remember { settings.appVolumeLevel }` 初始化，外部修改不反映（可接受但需明确）。
- **E-095** [P2·S·待做] **ViewModel 状态恢复**：`FolderViewModel.currentPath` 是 `MutableStateFlow`，过程死亡后仅从导航参数 `initialPath` 恢复（进入子目录不写回路由），`ImportViewModel` 的选择与扫描结果、`PlayerScreen` 的倍速/弹层/画面比例均在进程死亡后丢失；用 `SavedStateHandle` 保存当前相对路径、导入选择路径、播放页关键状态，或在导航中同步路径。
- **E-096** [P2·S·待做] **导入并发保护**：`ImportViewModel.loadCandidates` 只检查 `isImporting` 不检查 `isLoading`，快速多次点“重新扫描”会并发扫描并互相覆盖状态；增加 `isLoading` 守卫或取消前一个 `Job`；扫描协程应可取消（`withContext` 查询不响应取消，可在游标循环 `ensureActive()`）。
- **E-097** [P2·S·待做] **异常吞没治理**：`PlayerViewModel`（`runCatching{...}.getOrNull()/getOrDefault`）、`ThumbnailStore`（`runCatching{}.getOrNull()`）、`UpdateManager`（多处 `runCatching` 仅把 `error.message` 抛给用户）、`MediaStoreScanner`（吞 `SecurityException` 返回空）缺少统一错误类型与日志；建立 `AppError`/结果类型与统一 `Logger`（E-157），用户提示走中文映射，诊断细节只在日志中。
- **E-098** [P2·S·待做] **字符串与领域层解耦**：`AppThemeId` 在 domain 层携带中文 `title/description`，`AppVersion`/domain 纯 Kotlin 不受 Android 资源约束但 UI 文案散落各 Compose 文件与 ViewModel（错误提示）；将用户可见文案集中到资源/文案表，domain 只保留枚举与 key，为本地化与文案一致性铺路（E-161）。
- **E-099** [P2·M·待做] **导航类型安全**：`AppNavHost.kt` 使用字符串路由并手动 `Uri.encode(path)`；Navigation Compose 2.8+ 支持 `@Serializable` 类型安全路由，可消除参数缺失/编码错误并简化 `Routes`；同时统一 `PlayerViewModel` 的 `viewModel(key="player-$mediaId")` 在切换同目的地时的实例策略（当前每次导航不同 key 会新建，返回栈行为需确认）。
- **E-100** [P2·M·待做] **模块化评估**：当前单 `:app` 模块内已清晰分层（domain/data/playback/update/ui）；在功能继续增长（字幕、播放列表、网络源）前可规划 `:core:domain`、`:core:data`、`:feature:player` 等多模块以隔离编译与依赖，但避免过早拆包；先确保 domain 纯 Kotlin 规则持续扩展（现有模式优秀，保留）。
- **E-101** [P2·S·待做] **状态机收敛**：`UpdateUiState` 同时存在 `checking/downloading/waitingForWifi/readyVersionName/needsInstallPermission/errorMessage` 多个布尔，易出现互斥状态并存（如 downloading 且 readyVersion）；可建模为 sealed 状态或至少约束不变量；`PlayerUiState`/`ImportUiState` 同理补不变量与测试。
- **E-102** [P2·M·待做] **自然排序与本地化**：`NaturalOrder.kt` 仅按 `lowercaseChar` 比较 ASCII/Unicode 码点，中文文件名按码点而非拼音/ locale 排序，且对组合字符/大小写特殊规则未处理；若目标用户有中英混合文件名，评估 `Collator` 或明确排序规则并补边界单测。
- **E-103** [P1·S·待做] **进度规则边界补强**：`PlaybackResumePolicy` 片尾阈值 3s 硬编码、`startPositionMs` 在 `durationMs<=0` 时始终 0；增加“手动标记已看/未看”“继续观看阈值（开播 <5s 不记最近播放）”“阈值可配置或常量导出”，并为边界补单测。
- **E-104** [P2·S·待做] **媒体库维护能力**：当前无搜索、排序、筛选、批量管理、重新扫描缺失文件、清理孤儿缩略图、统计存储占用；在 Home/Folder 顶部增加搜索（Room FTS 或内存索引）与排序选项，`feature-ledger.md` 已列待办；配套数据导出/备份（E-166）。
- **E-105** [P2·S·待做] **数据层抽象一致性**：`MediaRepository` 直接暴露 Room Entity（`ImportedFolderEntity`/`MediaItemEntity`）给 UI 与 ViewModel，改动 schema 会波及界面；可保持现状（规模小、直接）但把排序/统计等规则继续收口到 domain，避免 UI 出现业务判断（当前 `HomeViewModel` 的 `ContinueWatchingPolicy` 调用是正面示例）。
- **E-106** [P3·S·待做] **播放器相关包边界**：`PlaybackEngine` 使用 `CompositionLocal` 暴露给 UI（与 `AppDependencies` 并行两套注入路径）；长期统一为依赖容器传递 + 仅 `@Composable` 便捷读取，减少静态 `Local` 未提供时的运行时错误（目前各 Local 有 error 文本，可接受）。
- **E-107** [P2·S·待做] **磁盘缓存位置与清理策略**：`ThumbnailStore` 用 `cacheDir/thumbnails`（系统可随时清理，符合缓存语义但需接受重算）；更新 APK 用 `filesDir/updates`（会占用用户空间且不参与系统清理）；设置页提供“清理缩略图缓存/清理更新包”与占用统计，并在启动时清理过期 `.tmp`/旧 `.apk`。

---

### 4. 更新与发布

- **E-108** [P0·M·待做] **APK 签名证书校验**：`UpdateDownloader.validateDownloadedApk` 只校验包名、versionCode、versionName，未校验下载 APK 的签名证书是否与当前安装包一致；恶意替换的 APK（即使 TLS 正常，仓库/资产被篡改）会被引导安装；使用 `PackageManager.getPackageArchiveInfo(..., GET_SIGNING_CERTIFICATES)` 对比当前应用 `SigningInfo` 的 SHA-256 证书指纹，并拒绝 debug 签名。
- **E-109** [P0·M·待做] **SHA-256 完整性校验**：发布脚本生成 `app-release.apk.sha256` 或写入 GitHub Release 资产摘要/notes，`UpdateDownloader` 下载后校验哈希；当前只有 TLS 保护，无端到端完整性；同时校验 `Content-Length` 与文件大小一致、非空与 zip 可解析。
- **E-110** [P1·M·待做] **断点续传下载**：`UpdateDownloader.downloadToFile` 每次全量重下、失败删除 `.tmp`；实现 HTTP `Range` + `ETag/If-Range` 续传、临时文件复用、完成后重命名，并处理服务器不支持 Range 时的回退；弱网/大 APK 体验提升明显。
- **E-111** [P1·M·待做] **下载进度与取消**：`UpdateUiState` 只有 `downloading: Boolean`，设置页仅显示“正在下载更新…”；增加已下载字节/总字节/百分比/速度到 StateFlow，UI 进度条与取消按钮，并在通知栏展示后台下载状态（见 E-019）。
- **E-112** [P1·S·待做] **下载前磁盘空间与配额检查**：使用 `StatFs` 检查 `filesDir` 可用空间是否大于预期 APK 大小（`Content-Length` 或预留阈值），空间不足给出明确提示并清理旧更新包；当前无检查，可能下载中途失败或占满存储。
- **E-113** [P1·M·待做] **更新 Worker 失败语义与重试上限**：`UpdateDownloadWorker.doWork` 在任何失败时返回 `Result.retry()`，无次数上限（可能无限重试）；应区分瞬时错误（网络/5xx → retry，`runAttemptCount` 上限后 failure）与永久错误（签名/版本/包解析失败 → failure 并清理），`UpdateDownloadWorker` 使用 `Result.failure()` 并记录原因；`UpdateCheckWorker` 无论异常都 `Result.success()`，周期检查失败无退避与状态保留。
- **E-114** [P2·S·待做] **WorkManager 调度优化**：`UpdateScheduler.schedulePeriodic` 使用 `ExistingPeriodicWorkPolicy.KEEP`，应用升级后新的约束/周期不会生效，改 `UPDATE`；增加 `setRequiresBatteryNotLow(true)` 可选、`setInitialDelay`、弹性周期（`PeriodicWorkRequestBuilder` flex）；15 分钟周期对个人更新略显频繁，可结合前台 60s 节流与后台 6–12 小时检查的策略权衡耗电。
- **E-115** [P2·S·待做] **UpdateManager 互斥粒度**：`checkInternal` 全程持有 `Mutex`，后台 Wi-Fi 下载进行中会阻塞前台手动检查与状态查询更新；将“检查”和“下载”分离互斥/状态机，下载支持取消与去重（已有 uniqueWork 部分），并避免 `backgroundDownload()` 在未联网时反复进入失败路径。
- **E-116** [P1·S·待做] **Tag 与文件名安全校验**：`GitHubReleaseSource.parseLatestReleaseLocation` 直接 URL 解码 `tag` 并用于构造下载 URL、设置 `versionName`，`UpdateDownloader` 用 `versionName` 拼文件名；恶意/异常 tag（含 `/`、`..`、查询串、极长字符串）可造成路径穿越或 URL 注入；在 `AppVersion`/source 中严格校验 `^v?\d+\.\d+\.\d+([-.+][0-9A-Za-z.-]+)?$` 并校验 Location 主机/仓库路径匹配。
- **E-117** [P1·S·待做] **Location 解析健壮性**：`GitHubReleaseSource` 仅用 `indexOf("/releases/tag/")` 解析 302，未校验 redirect host 为 `github.com` 或 `Location` 指向本仓库；若 GitHub 跳转经其它域名/路径变化会误解析；校验绝对 URL 的 host/scheme（https）与 path 前缀，补相对/绝对/异常/多跳测试（现有 3 个 androidTest）。
- **E-118** [P1·M·待做] **更新日志展示**：`ReleaseInfo.releaseNotes` 始终为 `""`，`UpdatePromptHost` 与 `UpdateSettingsCard` 不展示更新内容；可通过解析 `releases/latest` 的 HTML/Atom feed 获取 notes 或由 `app-release.apk.sha256` 同批发布的 notes 文件，弹窗展示要点并提供“查看 Release 页面”（`releaseUrl` 已有）；当前用户不知更新了什么。
- **E-119** [P1·S·待做] **更新提示频率与忽略版本**：`promptDismissed` 只在内存，进程重启后弹窗再次出现；增加“忽略此版本”（持久化）、“稍后提醒”（如 24 小时/下次前台）与设置页红点/状态；避免每次启动都打扰已拒绝的用户。
- **E-120** [P2·M·待做] **Beta / 预发布通道**：当前只读 `releases/latest`（GitHub 默认忽略 prerelease）；增加设置项“接收测试版”，通过 releases/tag 列表或 Atom feed 选择 prerelease，版本比较支持预发布序号（`AppVersion` 当前直接丢弃 `-suffix`，`0.4.0-beta.1` 会被判为等于 `0.4.0` 之外的问题），需谨慎设计避免降级。
- **E-121** [P2·S·待做] **更新包就绪复验与清理**：`UpdateManager.loadInitialState` 只检查 ready 文件存在与版本高于当前，未重新校验签名/包信息；启动时复核（签名、versionCode、版本名），并清理 `filesDir/updates` 中旧版本/临时文件；设置页展示占用并可手动清理（E-107）。
- **E-122** [P2·S·待做] **安装引导健壮性**：`startInstall` 跳转 `ACTION_MANAGE_UNKNOWN_APP_SOURCES` 失败只改 errorMessage；增加无处理器兜底、安装器拉起后的结果反馈（`onHostResumed` 已自动续装，需确保只在用户从设置返回时触发一次，不重复拉起）、Android 14+ 系统安装器行为回归与“无法安装（签名不一致）”提示。
- **E-123** [P2·S·待做] **更新检查 UI 状态细化**：`UpdateSettingsCard` 状态文案未区分“已是最新版本”与“从未检查”、未展示上次检查时间、检查/下载/等待 Wi-Fi 期间无进度与错误重试按钮；`UpdatePromptHost` 只有“立即更新/稍后”，补充安装失败原因与权限说明。
- **E-124** [P1·M·待做] **发布脚本前置校验**：`scripts/release.sh` 已检查格式/keystore.properties/干净工作区/main，但未校验 `keystore.properties` 指向文件存在、未拒绝无 release keystore 时 `assembleRelease` 回退 debug 签名（`app/build.gradle.kts` 当前会静默回退 debug，风险高）、未校验本地/远程 tag 是否已存在、未校验 `versionName` 是否大于当前值；补齐并让 release 构建在缺 release 密钥时直接失败（除非显式 `-PallowDebugSigning`）。
- **E-125** [P1·S·待做] **发布脚本产物核验**：构建后用 `aapt2 dump badging`/`apkanalyzer` 校验 APK 的 `packageName`、`versionCode`、`versionName` 与预期一致，校验 `apksigner verify --print-certs` 证书指纹与仓库文档记录的指纹一致（防止误用其它 keystore），并在输出中打印 SHA-256 生成校验文件（配合 E-109）。
- **E-126** [P2·M·待做] **自动化发布说明与版本同步**：脚本默认 notes 只有“一格 vX”，可从 Conventional Commits 生成 Changelog（git log 自上个 tag），同步更新 `docs/release.md` 的“当前版本/已验证流程”与 `docs/feature-ledger.md`（当前需手动另提交 `docs(release)`，最近记录可见）；支持 `--dry-run` 与无交互模式。
- **E-127** [P2·M·待做] **发布脚本健壮性**：`gh release create` 失败时的半成品状态（已 push main/tag）回滚指引；`set -euo pipefail` 已有；检查 `gh auth status`、`ANDROID_HOME` 下 build-tools 存在（当前 `APKSIGNER` 为空时跳过校验，应失败或警告）；内嵌 Python 校验写入失败不污染文件；可选在发布前运行 `connectedDebugAndroidTest`（当前仅建议手动）。
- **E-128** [P1·L·待做] **GitHub Actions CI**：仓库无 `.github/workflows`；新增 PR/push CI：JDK 17、Gradle 缓存、`assembleDebug`、`testDebugUnitTest`、`lintDebug`、ktlint/detekt、Android 仪测在 API 26/33/35 矩阵模拟器运行、截图测试；tag 发布工作流可用加密 secrets 存 keystore 或继续本地 `release.sh` 并加 CI 校验产物签名。
- **E-129** [P2·S·待做] **发布签名密钥运维提示**：`docs/release.md` 已提示备份 `keystore/` 与密码；补充权限加固（`chmod 600 keystore.properties`、keystore 目录不随云盘明文同步）、签名证书 SHA-256 指纹记录、`.gitignore` 复核、丢失密钥后的迁移方案说明（换包名/引导用户卸载重装）；脚本可检测文件权限过宽并提醒。
- **E-130** [P2·S·待做] **回滚与紧急撤回策略**：`gh release delete`/`git tag -d` 与重新发布补丁版本的标准操作写入 `docs/release.md`；因应用检查 `versionCode` 严格递增，不能通过“发布旧版本号”回滚已升级用户，需发布新 `versionCode` 补丁；GitHub Release 设为非 latest 的影响说明。
- **E-131** [P2·S·待做] **更新源脆弱性备选**：依赖 GitHub `releases/latest` 网页重定向（非 REST API）可能随 GitHub 页面结构/重定向行为变化而失效；增加 releases Atom feed（`/releases.atom`）或 GitHub API 作为可切换备选/兜底，并监控解析失败；保持不内置 token 的原则。
- **E-132** [P3·S·待做] **发布渠道/灰度**：个人项目暂不需要；若未来分渠道，可在 `BuildConfig` 增加 flavor/channel 字段并在 `UpdateManager` 读取对应仓库/资产名，避免多套代码。
- **E-133** [P2·S·待做] **安装未知来源权限与分发合规**：Manifest 声明 `REQUEST_INSTALL_PACKAGES`；文档说明非 Play 分发方式；若上架应用商店需移除该权限或改用商店内更新，并在隐私说明中披露。

---

### 5. 测试与质量

- **E-134** [P1·M·待做] **ViewModel 单元测试**：`HomeViewModel`/`FolderViewModel`/`ImportViewModel`/`PlayerViewModel` 无单测；引入 `kotlinx-coroutines-test` + Turbine + 假 `MediaRepository`，覆盖合并流、删除、路径切换、队列切换、进度记录、加载失败与取消。
- **E-135** [P1·M·待做] **Repository 与 Room 测试**：无 DAO/数据库测试；用内存 Room（或 Robolectric）验证导入去重与汇总、文件夹级联删除、兄弟查询排序条件、进度更新、URI 唯一冲突；并加 `MigrationTestHelper` 基线（E-088）。
- **E-136** [P1·M·待做] **UpdateManager / UpdateDownloader 可测化与测试**：`UpdateManager` 硬编码 `GitHubReleaseSource()` 与 `UpdateDownloader(appContext)`，难以注入假源；抽出接口后用 `TestScope` 测试版本比较、Wi-Fi 判断、就绪持久化、忽略版本、权限返回续装、错误分类；`UpdateDownloader` 抽离校验纯函数并覆盖坏包/错版本/低 versionCode/空文件/路径清理。
- **E-137** [P2·S·待做] **网络层测试升级**：`GitHubReleaseSourceTest` 目前在 `androidTest`（3 个解析用例），应迁到 JVM 单测并用 MockWebServer（或本地 `ServerSocket`/`HttpURLConnection` 可控）覆盖 302 Location 多种格式、404、5xx、超时、非法 Location、tag 注入；`UpdateDownloader` 覆盖重定向、HTTP 错误、Range 续传（实现后）。
- **E-138** [P1·M·待做] **MediaStoreScanner / 权限映射测试**：将投影列解析与路径归一化抽成纯函数测试；覆盖 API 26/29+/33/34 的列差异、空/负大小过滤、RELATIVE_PATH 缺失回退、SecurityException、部分授权；当前零覆盖。
- **E-139** [P1·M·待做] **ThumbnailStore 测试**：并发 `load` 去重、内存命中、磁盘命中与失效（需时间戳 key 实现后）、失败回退、`inFlight` 清理（泄漏修复后）、目录不可写；当前零覆盖。
- **E-140** [P1·M·待做] **Player 层测试**：`PlayerViewModel` 队列/上一首/下一首/重播/进度保存；`PlayerScreenEffects` 用 Media3 `SimpleBasePlayer` 构造假 `Player` 测试 `STATE_ENDED`、错误、`ON_STOP` 后台开关、睡眠定时到期（抽离副作用到可测 holder 后）；现有 `AppPlayerFlowTest` 仅覆盖播放/暂停/进度。
- **E-141** [P1·M·待做] **Compose UI 测试盲区**：现有 20 个仪器测试覆盖播放器手势/进度条/弹层/音频布局/主题/端到端；补 Home（空态/卡片/删除确认/最近播放）、Folder（网格/列表切换、滚动记忆、返回）、Import（权限拒绝/部分授权/勾选/导入结果 Snackbar）、Settings（各开关/步长/主题选择/更新卡）、EndedOverlay/ErrorOverlay、UpdatePrompt；并为测试加 `testTag` 与可访问性断言。
- **E-142** [P1·M·待做] **截图回归测试**：无截图测试；引入 Roborazzi 或 Paparazzi 对 8 套主题 × 首页/目录/设置/播放器（竖/横、音频/视频）生成金图，纳入 CI 防止主题/布局回归；`docs` 目前依赖模拟器人工截图（`.tmp` 中大量手工图）。
- **E-143** [P1·L·待做] **Macrobenchmark 与基线配置**：无 `benchmark` 模块、无 Baseline Profile；增加 Macrobenchmark 覆盖冷/温启动、Home/Folder 大列表滚动、进入播放首帧、旋转；用 `BaselineProfileRule` 生成 `baseline-prof.txt` 并集成 `ProfileInstaller`，同时可优化 E-092 启动项。
- **E-144** [P2·M·待做] **微基准测试**：为 `NaturalOrder`、`MediaFolderTree.build/planImport`、`GainAudioProcessor` 吞吐、`ThumbnailStore` 解码与 `PaletteContrastTest` 计算加基准，防止性能规则回归（AndroidX Benchmark 或 JVM JMH）。
- **E-145** [P1·M·待做] **静态检查与自定义 Lint**：仓库无 ktlint/detekt/spotless/自定义 lint；新增 detekt/ktlint 与 Compose 规则，编写项目 Lint 规则：禁止在 `ui/theme` 外出现 `Color(0x...)`、禁止散落 `dp` 间距（仅 `Spacing/AppSpacing`）、禁止业务层 `runCatching(...).getOrNull()` 静默吞错、强制 L3 文件头与 L2 成员同步、单文件 ≤800 行（`PlayerScreen.kt` 当前 802 行已越线，需拆分/调整）。
- **E-146** [P1·M·待做] **无障碍与适应性测试**：引入 Compose `AccessibilityChecks`（标签、触控目标、对比度）、Espresso `AccessibilityChecks`；增加字体缩放 1.3x/2.0x、深色模式、RTL、分屏/横屏截图与仪器用例；现有 `PaletteContrastTest` 仅覆盖配色对比（已做，可扩展高对比度）。
- **E-147** [P2·M·待做] **文档漂移与 GEB 一致性门禁**：`feature-ledger.md` 中“17 个仪器测试”与实际 20 个不一致（已漂移），`docs/architecture.md`/`README` 随功能变化易过期；增加脚本/测试校验 L2 成员清单与实际文件、L3 `[PROTOCOL]` 头存在、父链有效、文档中的版本号/测试计数/路径与实际一致，并接入 CI。
- **E-148** [P2·S·待做] **测试基础设施**：补充统一 `TestDispatcherRule`、假 Repository/MediaItem 构造器、内存数据库工厂、注释掉真实计时的等待改用 `waitUntil` 与 idling resource；当前 `AppPlayerFlowTest` 依赖真实 ExoPlayer 与轮询等待，易在慢 CI 上抖动。
- **E-149** [P2·S·待做] **Flaky 治理**：仪器测试涉及真实时钟/动画/播放；固定动画缩放（`@Before` 关闭系统动画或 Compose test clock）、隔离 SharedPreferences/数据库、清理通知/服务状态、失败重试只用于真机矩阵并对原因归类；建立 flaky 清单与隔离标签。
- **E-150** [P2·M·待做] **多设备与系统版本矩阵**：`release.md` 仅记录 Android 16 模拟器验证；建立 API 26（minSdk）/29/31/33/34/35/36 模拟器矩阵与主流真机（Pixel/小米/华为/三星/一加）清单，覆盖厂商后台保活、软件增益音质、安装器、权限与缩略图解码差异。
- **E-151** [P2·S·待做] **错误路径测试**：权限运行中被撤销、媒体文件播放前被删、损坏音频/视频、磁盘空间不足更新、离线更新、非法 APK、缩略图目录不可写、数据库删除失败等失败场景目前无自动化；逐项补单测/仪器测试与可读错误文案断言。
- **E-152** [P2·M·待做] **属性/模糊测试**：对 `MediaFolderTree` 路径归一化、`NaturalOrder`、`AppVersion`、`PlayerControlMath`、`VolumeGainPolicy` 加随机/边界输入测试（空串、点号、斜杠、超长数字、NaN、负数、深目录），确保无崩溃与不变量。
- **E-153** [P2·S·待做] **覆盖率与质量门禁**：无 JaCoCo/Kover 覆盖率统计与阈值；接入覆盖率报告并设置 domain 规则高覆盖门禁；把 `lintDebug` 作为 CI 阻断项（已有本地命令，无 CI）。
- **E-154** [P2·S·待做] **安全与合规测试**：CI 增加 OSV-Scanner/Gradle dependency check 漏洞扫描、gitleaks 密钥扫描（确保 `keystore.properties`/`keystore/` 未被提交）、`apksigner verify` 与证书指纹校验脚本测试、release 构建不泄漏调试日志检查。
- **E-155** [P2·S·待做] **测试代码组织**：现有 domain 测试齐全（71 个），应保持 TDD 模式；新增 `data`/`update`/`ui` 测试目录并在 `androidTest`/`test` 中按 GEB 维护 L2 `CLAUDE.md`（当前 androidTest/test 各目录已有 L2，需随新增文件更新）。
- **E-156** [P3·S·待做] **性能与内存泄漏检测**：debug 构建接入 LeakCanary 检测 Activity/ViewModel/Listener/Bitmap 泄漏，配置 StrictMode 检测主线程磁盘/网络（可能命中 `readSettings` 与 ExoPlayer 初始化），写入开发文档。

---

### 6. 可观测性、隐私、安全与构建

- **E-157** [P1·S·待做] **统一日志层**：当前全项目无日志封装（仅 `runCatching` 静默与 UI 文案）；增加轻量 `Logger`（debug 输出到 Logcat，release 可关闭或仅警告），统一 TAG 与分类，禁止散落 `println/Log`；为播放错误、扫描、更新、缩略图失败输出结构化关键字段（不记录文件绝对路径/媒体名称等隐私）。
- **E-158** [P2·M·待做] **本地诊断日志与导出**：增加内存环形日志/关键事件记录（最近播放错误、更新检查结果、扫描计数），设置页提供“导出诊断日志”通过 FileProvider/SAF 分享，用户主动触发并脱敏（去掉文件名/路径或 hash）；无自动上传。
- **E-159** [P2·M·待做] **可选崩溃上报**：当前无崩溃收集，用户遇到崩溃只能口头描述；可接入 Firecracker/Crashlytics 等或自建简单崩溃文件记录（`UncaughtExceptionHandler` 写本地并在下次启动提示分享），默认需用户同意、不采集个人信息与媒体文件名，并上传 `mapping.txt`（开启 minify 后）。
- **E-160** [P2·S·待做] **用户反馈入口**：设置页增加“反馈问题”跳转 GitHub Issues 模板（附版本号/设备型号/Android 版本，由用户确认后填写）或邮件；当前无入口。
- **E-161** [P1·S·待做] **隐私政策与开源许可页**：应用内无隐私说明与第三方许可清单；增加“关于/隐私与许可”页面列出 Media3（Apache-2.0）、AndroidX、WorkManager、Room 等许可与权限用途说明（媒体读取、网络更新、安装应用），可用 OSS Licenses Gradle 插件生成或手写静态页；作为 GitHub 公开分发项目也利于用户信任。
- **E-162** [P0·S·待做] **备份规则与 allowBackup**：Manifest `android:allowBackup="true"` 且无 `fullBackupContent`/`dataExtractionRules`；自动备份会把 Room（含指向本机 MediaStore 的 `content://` URI 记录）与 `app_update` 路径恢复到新设备，导致媒体库全部失效或引用旧路径；添加 `res/xml/data_extraction_rules.xml` 与 `backup_rules.xml` 仅备份设置（或明确排除数据库/更新状态/缩略图缓存），或设为 `allowBackup=false`（并说明取舍）。
- **E-163** [P2·M·待做] **数据导出/导入**：提供媒体库与设置导出（JSON 或 ZIP，经 SAF 保存/选择文件），导入时校验版本与路径；用于换机/重装后恢复导入文件夹列表、播放进度、偏好设置；不包含原媒体文件（需提示用户媒体需本机重新授权/存在）。
- **E-164** [P2·S·待做] **网络安全配置**：显式添加 `res/xml/network_security_config.xml`（`cleartextTrafficPermitted="false"`，仅允许 `github.com`/`objects.githubusercontent.com` 等必要域名的 HTTPS）；当前 targetSdk 35 默认禁明文，但显式配置可审计并防止未来引入 HTTP 源；不建议固定证书（GitHub 证书轮换风险），可在更新下载校验中弥补（E-108/E-109）。
- **E-165** [P1·S·待做] **权限最小化与审计**：Manifest 同时声明 `FOREGROUND_SERVICE`、`WAKE_LOCK`、`REQUEST_INSTALL_PACKAGES`、`INTERNET`、媒体权限；审计 `WAKE_LOCK` 是否可随 E-024 优化去除、`REQUEST_INSTALL_PACKAGES` 是否仅在自动更新必需时保留，并在文档/隐私页解释每个权限用途；`ACCESS_NETWORK_STATE` 用于更新网络判断（保留）。
- **E-166** [P2·S·待做] **导出/分享媒体**：APP 只读不写媒体库，但用户常想分享当前播放文件；可提供“分享当前文件”通过 `content://` URI 授权给其他应用（MediaStore URI 已有读权限），注意 FileProvider 与权限；当前无分享入口。
- **E-167** [P2·S·待做] **隐私边界：媒体文件名暴露**：通知栏（已提 E-020）、应用切换器最近任务缩略图可能显示私人视频画面；可在播放页可选设置 `FLAG_SECURE`（防止截图/最近任务预览）或应用切换器遮罩，默认关闭并在隐私页说明；同时 `PlaybackService` 的 `currentTitle` 来自文件名，注意锁屏可见性。
- **E-168** [P1·S·待做] **R8 与资源压缩**：`app/build.gradle.kts` 中 release `isMinifyEnabled = false`、无 `isShrinkResources = true`，且 `material-icons-extended` 体积巨大（包含大量未用图标）；开启 R8 + 资源压缩并验证（保留 Media3/Room/Compose/WorkManager/Reflection 所需 keep 规则），或先替换 `material-icons-extended` 为按需自定义矢量图标，预计显著减小 APK；`proguard-rules.pro` 目前为空需补齐。
- **E-169** [P1·S·待做] **APK 体积治理**：用 `apkanalyzer` 分析当前 APK 构成（图标库、未压缩资源、debug 符号、ABI 库）；除 E-168 外，确认无多余权限/未用依赖（如 `media3-ui` 仅用于 `PlayerView`/`AspectRatioFrameLayout` 保留）、图标只保留实际密度、`android:extractNativeLibs` 无需配置（无 native），设置体积预算并在 CI 中对比。
- **E-170** [P1·M·待做] **应用图标与自适应图标**：Manifest 仅引用 `@drawable/ic_launcher`（向量），无 `mipmap-anydpi-v26` 自适应图标与 `monochrome` 层（Android 13+ 主题图标），Launcher 可能显示非自适应或被裁切；补齐 foreground/background/monochrome 资源并验证通知小图标（E-016）。
- **E-171** [P2·M·待做] **依赖更新与版本目录**：`libs.versions.toml` 集中管理是优点（已做），但版本较旧（Kotlin 2.0.21、AGP 8.7.3、Compose BOM 2024.12.01、Media3 1.5.1、Room 2.6.1、Work 2.9.1、navigation 2.8.5、lifecycle 2.8.7、core-ktx 1.15.0、activity-compose 1.9.3）；升级到 Media3 1.6+/1.7（预加载/MediaSession 增强）、Room 2.7、Compose 新 BOM、Kotlin/AGP/KSP 匹配版本、compileSdk 36（面向 Android 16），并核对弃用 API；引入 Renovate/Dependabot 或 `dependencyUpdates` 任务。
- **E-172** [P2·S·待做] **依赖完整性校验**：启用 Gradle `dependencyLocking` 与 `verification-metadata`（校验和），防止依赖供应链篡改；`settings.gradle.kts` 已限制仓库为 google()/mavenCentral() 且 `FAIL_ON_PROJECT_REPOS`（已做），保持不引入 jcenter/动态版本。
- **E-173** [P2·S·待做] **Gradle 构建优化**：`gradle.properties` 已开启并行与缓存；补充 `org.gradle.configuration-cache=true`（并验证 AGP/KSP 兼容）、`org.gradle.caching`（已有）、按需调整 `org.gradle.jvmargs`（当前 `-Xmx2048m` 可能对大工程偏小）；CI 中启用缓存与 daemon 策略；`build.gradle.kts` 中 release 签名回退 debug 的逻辑（E-124）应改为显式开关。
- **E-174** [P2·S·待做] **版本信息单一来源**：`versionCode`/`versionName` 维护在 `app/build.gradle.kts` 并由 `release.sh` 正则改写；可改为 `version.properties` 或由 CI/git tag 生成，同时在应用内“关于”页展示构建时间与提交哈希（BuildConfig 字段），便于用户反馈与排查；注意与更新契约（tag 与 versionName 一致）保持校验。
- **E-175** [P2·S·待做] **设置页完善**：当前设置包含主题、双击步长、倍速作用域、亮屏、后台播放、应用内音量（播放器内）与更新卡；缺少“清理缩略图缓存/存储占用”“重置设置”“跟随系统深浅色”“自动连播/循环”“字幕样式（未来）”“关于/隐私/许可/反馈/诊断日志”“长按倍速配置”等入口；按 E-093/E-161/E-163 补齐并保持分组语义。
- **E-176** [P2·S·待做] **存储空间与缓存管理**：设置页展示缩略图缓存/更新包占用并可清理（E-107/E-121）；缩略图磁盘上限与 LRU 清理（E-071）；避免 `cacheDir` 被系统清理后同时无内存回退导致全量重算抖动（可提示或后台重建）。
- **E-177** [P2·S·待做] **电量与后台策略**：`OneFrameApplication` 启动即注册 15 分钟周期更新检查（E-114），加上播放 WakeLock 与前台服务；评估对续航的影响，提供更新检查频率选项或仅在 Wi-Fi/充电时检查；在文档/设置中说明“允许后台运行/关闭电池优化”对息屏播放的作用（不强制引导）。
- **E-178** [P2·S·待做] **错误文案统一化**：`ImportViewModel`、`UpdateManager`、`PlayerScreen` 把 `error.message` 直接拼入中文提示（可能暴露英文异常类/HTTP 细节）；建立错误映射表（网络/权限/文件/存储/安装），保留技术细节到日志（E-157），用户只看到可行动提示（重试/授权/清理空间/外部应用打开）。
- **E-179** [P3·S·待做] **构建可复现性**：固定 JDK 17、Gradle Wrapper（已有）、`local.properties`/SDK 路径说明在 `CLAUDE.md`（已有）；补充 Gradle Wrapper 校验和、Docker/CI 环境说明与 `--offline` 构建检查，方便新环境快速恢复。
- **E-180** [P3·S·不适用/待做] **应用内诊断指标**：本地统计“播放失败次数/最近错误/上次扫描耗时/缩略图命中率”，仅存本地并在诊断导出中展示；不引入云端分析，保护隐私。
- **E-181** [P3·S·待做] **发布后监控与用户反馈闭环**：GitHub Issues 模板（bug/feature，自动带版本与设备信息提示）、Release 页已知问题说明、`docs/release.md` 记录每次验证结果（现有格式良好，继续保持）；收集真实用户对更新下载/安装/厂商 ROM 的反馈并回流到本清单。

---

### 附：工程高优项速览（建议批次）

1. **P0 数据/安全/合规**：E-108 APK 签名校验、E-109 SHA-256、E-116/E-117 更新源校验、E-162 备份规则、E-021 FGS 启动保护、E-063/E-061 进度落盘与增益正确性。
2. **P0/P1 系统体验**：E-014 MediaSession/MediaSessionService、E-001/002 预测性返回与 Back、E-003 边到边 insets、E-012/013 音频焦点与拔耳机、E-047/048 错误恢复与文案、E-056 自动连播、E-070–072 缩略图缓存/泄漏/失效。
3. **P1 性能与架构**：E-083 全表 Flow 风暴、E-084 Paging、E-085 目录树复杂度、E-086 导入事务、E-092 启动延迟初始化、E-145 静态门禁、E-168/169 APK 体积（R8 + icons-extended）、E-128 CI、E-141/142/143 测试与基准。

---

## 第二轮新增工程条目（R2EA-001–020、046）

#### B1 工程可靠性与平台（R2EA-001–020）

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

#### B4 补充视觉/可用性缺陷（R2EA-046）

- **R2EA-046** [已修复于 v0.3.2] `AppPrimaryButton` 在导入进行中（`ImportBottomBar` 传 `enabled = folderCount > 0 && !isImporting`、`loading = isImporting`）会同时进入禁用配色：底色变成 `surfaceElevated`，但加载圈仍固定用 `appColors.onAccent`；浅色主题下近白圈叠在近白底上几乎不可见。应让 loading 态保持主色底（或让 spinner 随实际底色取色）并保留“正在导入…”文本。 | 依据：`AppButtons.kt:40-68`、`ImportScreen.kt:473-478`；浅色主题可读性/设计系统 §2.2、§1.1 规则 3。 | 隐私风险：无

---
