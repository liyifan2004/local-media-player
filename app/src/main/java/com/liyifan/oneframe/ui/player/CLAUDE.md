module: ui/player/
level: L2
parent: ../CLAUDE.md
members:
  ExternalMediaHandoff.kt: 外部媒体队列一次性交接单例（EXTERNAL_MEDIA_ID=-1L、ExternalMediaItem 列表 ExternalMediaRequest(startIndex)、max 200、externalMediaItemId(index)=-1-index、isExternalMediaId(id<0)、@Synchronized set/consume/clear）
  PlayerViewModel.kt: 按 mediaId 加载播放队列（外部队列交接、整目录队列交接与兄弟队列回退、随机洗牌、移除/撤销、重播/重试会话位置；PlayerUiState.hasPrevious/hasNext 以 NONE 线程安全 lazy 缓存，其余队列与进度逻辑不变）
  PlaybackQueueHandoff.kt: 一次性播放队列交接单例（PendingQueue mediaIds/initialMediaId；@Synchronized set/consume/clear，consume 立即清空防止影响后续入口）
  PlayerRoute.kt: 播放页路由入口（密封 PlayerRouteStage Loading/Error(message)/Player(state) 作为 AnimatedContent target 且 contentKey 区分 loading/error 文案/player，内容 lambda 只依据 target 渲染，转场退出保留错误文案快照；透传 onOpenSettings 到 PlayerScreen），按 PlayerUiState 分发延迟加载指示器、媒体加载失败 PlayerErrorContent 与 PlayerScreen
  PlayerScreenSessionEffects.kt: 播放页会话副作用（PlayerOrientationEffects 仅紧凑宽度且非多窗口应用/恢复方向；PlayerVideoPipEffects 监听 VideoSize 在 PiP 中更新宽高比参数、非视频分支改用 SideEffect；AccessibilityTouchExplorationEffect 无管理器直接返回；PiP 进出经状态意图方法；引擎均衡器恢复经 setter）
  PlayerScreenMediaCallbacks.kt: 播放页媒体动作回调（截图占用经 PlayerScreenState.setCapturing；分享时间点/文件与外部打开按当前语言生成文案，失败经 HUD 提示）
  PlayerSettingsSheet.kt: 播放器设置弹层内容（复用全局 SettingsCard 与 AppSecondaryButton 工具芯片、删除私有卡片/芯片分叉；标题与分区标签带 heading 语义；TV 与音频媒体隐藏录制屏幕，TV 隐藏分享/外部打开；媒体信息标题行 toggleable 与 stateDescription；外部临时媒体说明；位置/时长/定时文案经 lambda 延迟读取）
  PlayerScreen.kt: 播放页编排入口（rememberPlayerScreenState/ItemState/SleepTimerState 持久化；字幕 fractionalTextSize 跟随 LocalDensity 组合字体倍率；通知权限说明仅播放意图后展示；单一 BackHandler 按锁定→收起控制层→退出分发；意图方法重置切集状态、串接布局/弹层绑定/退出清理）
  PlayerScreenState.kt: 播放页状态容器（全部字段私有 setter，仅暴露意图方法；activeSheet 单源驱动七个弹层可见性；PlayerScreenState/PlayerItemState 以 listSaver 保留 UI 状态；PlayerSleepTimerState 以 rememberSaveable 与 SleepTimerPersistence 持久化 wall-clock 截止时间并可在重启后换算恢复）
  PlayerExternalSubtitle.kt: 外挂字幕控制器（OpenDocument 具体字幕 MIME、LaunchedEffect 注入 launcher；选择后 IO 读取前 64KB 经 ExternalSubtitleValidation 校验编码与 SRT/VTT/ASS/TTML 特征，无效/不可读弹 HUD 且不附加不持久化；通过后附加并持久化关联；自动恢复失效时保留关联并弹一次不可用提示；文件名+语言结构化标签按当前语言本地化）
  PlayerAutoAdvanceController.kt: 播完自动连播实时决策器（currentState/currentSettings 读取 ViewModel 与设置仓库实时值，绕过 Compose 停止重组/息屏；按 PlaybackQueuePolicy 决定自动下一集/单曲重播/显示结束态，并同步调用 prepareItem 立即准备引擎；连续多集可链式推进）
  PlayerAbLoopActions.kt: A-B 循环动作委托（经 itemUi.updateAbRepeatState 设置/清除 A/B 点并重置节流标记，校验失败经 abRepeatErrorMessage 弹 HUD）
  PlayerEqualizerActions.kt: 均衡器动作委托（开关/预设/频段预览与提交：onEqualizerBandPreview 只应用引擎与更新 UI，onEqualizerBandChange 松手后写设置仓库一次；失败经 HUD 提示并点触控）
  PlayerSleepTimerActions.kt: 睡眠定时动作委托（selectSleepTimer/selectCustomSleepTimer 经 sleepTimer.applyTimerState 写入选项、剩余文案与 wall-clock 持久化后关闭 TIMER 弹层并弹 HUD）
  PlayerScreenActions.kt: 播放页动作集合（稳定构造不持有 settings 快照；所有状态写入经 PlayerScreenState/ItemState 意图方法；弹层单源 activeSheet openSheet/closeSheet；toggleFullscreenOrientation 仅紧凑宽度且非多窗口执行；togglePlayPause 单次触觉；转发 onEqualizerBandPreview 与提交回调、定时/AB/均衡器返回值）
  PlayerScreenLayout.kt: 播放页视觉主体（PlayerView 字幕样式与底部安全区；Player.onCues 字幕文本镜像到 1dp polite liveRegion 语义节点；焦点请求经 requestFocusWithRetry，弹层关闭延迟 240ms 归还主播放键；顶栏/底栏 down/up 焦点边经 FocusRequester 注入；HUD 传 hudRevision；进度读取全部下沉到叶子）
  PlayerOverlays.kt: 顶栏、无痕标识与 HUD 浮层（PlayerTopBarOverlay 接收 downFocusRequester 并把方向下键导向中心播放键；HUD 传入 revision 以 key 重建 PlayerHudPill 让重复文案重新触发 polite liveRegion）
  PlayerMediaFileActions.kt: 当前媒体文件分享与外部打开 Intent 构建/启动器（ACTION_SEND 带 EXTRA_STREAM/ClipData/读权限授予与 ACTION_VIEW 带 MIME，resolveActivity 缺失或无应用分别 HUD 提示，异常 runCatching）
  PlayerTechInfo.kt: 播放器当前媒体技术信息纯映射层（resolveVideoFrameRate 优先已选视频轨 Format.frameRate 否则首个有效视频轨；PlayerTechInfoState 与 buildPlayerTechInfoState 从 tracks/videoSize 提取分辨率/编码/码率/采样率/声道，经 MediaInfoPolicy.selectTrackFormat 输出画面/声音技术行；不注册 Player.Listener，由 rememberPlayerTrackUiState 的单一监听器调用）
  QueueAbRepeatSection.kt: 队列/设置弹层 A-B 循环控制区 AbRepeatSection（标题带 heading 语义）与错误文案 abRepeatErrorLabel
  QueueMediaInfoSection.kt: 媒体信息区 MediaInfoSection（标题带 heading 语义，不再用 paneTitle 标记子区块；支持 showTitle/showActions 嵌入播放设置折叠区；文件信息/技术信息/操作按钮与 MediaRow）
  QueueItemRow.kt: 队列条目行 QueueItemRow（整行 focusGroup；当前项强调容器与正在播放；非当前项使用 48dp AppFocusIconButton 移除并带 tooltip 与状态描述，独立消费点击）
  PlayerLyrics.kt: 外挂 LRC 歌词控制器与音频歌词视图（具体 MIME 选择器与 LaunchedEffect 注入 launcher、BOM/UTF-8/GB18030 读取 512KB；自动恢复失败保留关联并弹一次不可用提示；AudioLyricsView 用 derivedStateOf 仅在当前行索引变化时重组，当前行 polite liveRegion）
  PlayerNotificationPermission.kt: 通知权限引导与录屏通知兜底（纯规则与 SharedPreferencesNotificationPermissionStore；PlayerNotificationPermissionEffect 仅在非 PiP 且 playbackStarted 为真后展示权限说明弹窗；录屏通知缺失弹窗提供停止/设置/继续；标题不叠加 liveRegion 避免重复播报，正文 polite 播报）
  PlayerScreenRecording.kt: 屏幕录制 UI 控制器（consentPending/pendingRecordAudio/showAudioChoiceDialog/recordWithMic 使用 rememberSaveable；结果副作用把 last_shown_result_id 持久化到 player_recording_prefs，离开期间完成的结果返回后只提示一次；保存文案说明正在加入媒体库「录屏」）
  PlayerShareText.kt: 播放器分享文案 UI 本地化构建器（复用 domain 清洗/截断/时钟规则并读取 player_share_* 资源，中文默认与 PlaybackSharePolicy/MediaFileSharePolicy 一致，英文输出自然文本）
  PlayerHaptics.kt: 播放页触觉统一闸门（performPlayerHaptic 与 gatedPlayerHapticFeedback 读取 settings.hapticsEnabled，关闭时全部自定义触觉不触发；覆盖播放暂停、双击快进快退、长按倍速与进度条拖动/磁吸）
  PlayerLockOverlay.kt: 锁定时触控锁定浮层与 PlayerLockEntryButton 锁定入口（AppFocusIconButton 统一焦点环与 ripple，支持 focusUpRequester；触屏 3 秒自动隐藏、TV/键盘不自动隐藏，焦点请求等一帧失败重试一次并记录 AppLog）
  PlayerGestureHost.kt: 手势层宿主（单击/双击/长按倍速/横滑 seek/纵向亮度音量全部经 PlayerScreenState 意图方法写入，亮度 HUD 复用 formatBrightnessPercent，RTL 镜像，手势开关与触觉开关过滤，锁定禁用）
  PlayerSheetsBinding.kt: 弹层绑定层（只装配七个独立弹层宿主；各弹层数据通过 provider lambda 仅在渲染期间读取；映射倍速、音量/均衡器预览与提交、定时、音轨字幕/外挂字幕/歌词、亮度、队列随机/移除/撤销与设置弹层内容）
  PlayerScreenEffects.kt: 播放副作用集合（通知权限透传 playbackStarted；PlayerSystemBarsEffect 仅在紧凑宽度且非多窗口隐藏系统栏；RestoreSystemBarsEffect 按最新主题恢复；SleepTimerCountdownEffect 以 pausePlayback 回调解耦并在 finally 只恢复一次音量；rememberPlayerTrackUiState 以 appContext+locales 为 key）
  PlayerAudioLayout.kt: 音频页布局（顶部安全区与 TV 过扫描；按组合字体倍率缩放封面与扩大横屏歌词预留高度；竖屏居中、横屏左封面右控制组；可点击目录行使用「打开所在文件夹」动作、外挂歌词经 lambda 读取位置）
  PlayerControls.kt: 播放控制层组件（顶栏/中心/底部；AppFocusIconButton 统一按钮焦点环、downFocusRequester 与 upFocusRequester 编码跨区方向边、非紧凑宽度隐藏横竖屏切换、TopBar 标题点击打开所在文件夹、步长键 onClickLabel 避免重复朗读、PlayerIconButton 委托 AppFocusIconButton、工具按钮图标仅装饰；TopBarOverlay/PlayerBottomControls 保留 @Suppress 兼容参数供外部截图测试）
  PlayerSheets.kt: 弹层宿主集合（PlayerBottomSheetHost 统一 surface 底、extraLarge 圆角、outline 拖拽条、appSheetWindowInsets、focusGroup、imePadding，显式关闭先执行 sheetState.hide() 再移出组合，打开后在 Dialog 内以 FocusDirection.Next 聚焦首个控件并失败重试/记日志；七个独立宿主只接收本弹层 provider lambda 与回调）
  PlayerSheetCommon.kt: internal 共享文本操作按钮 SheetTextAction（48dp 最小触达，复用 AppTextButton 统一焦点环、ripple 与禁用配色）
  SpeedSheets.kt: 倍速弹层 SpeedSheetContent（作用域芯片、±0.05x AppFocusIconButton 步进、磁吸滑杆带 contentDescription/stateDescription、预设 ChoiceChip、恢复 1x/完成；标题 heading 与 selectableGroup）
  VolumeSheets.kt: 音量弹层 VolumeSheetContent（音量滑杆带描述与百分比 stateDescription；均衡器开关/预设/5 段滑杆，频段拖动仅预览、松手经 onBandChangeFinished 提交持久化；标题 heading 与 selectableGroup；焦点环统一）
  BrightnessTimerSheets.kt: 亮度弹层 BrightnessSheetContent（滑杆带百分比 stateDescription 与 player_brightness_range_format、预设芯片、跟随系统/完成）与定时弹层 SleepTimerSheetContent（selectableGroup 定时行、选中勾仅装饰、自定义时长步进 AppFocusIconButton、自定义开始、关闭定时），标题带 heading 语义
  TrackSelectionSheet.kt: 音轨与字幕弹层 TrackSelectionSheetContent（音轨/字幕两节各经 selectableGroup 分组并带组级 contentDescription，RadioButton 单选 TrackOptionRow、乐观选中态与无轨道说明；外挂字幕节显示当前外挂字幕标签、记住提示与移除/选择字幕文件操作；歌词节展示当前歌词标签、记住提示、移除歌词与选择/更换 .lrc 歌词文件操作；标题与各节标题带 heading 语义）
  QueueSheet.kt: 精简播放队列弹层 QueueSheetContent（单一 LazyColumn 承载标题、播放顺序、随机播放、撤销移除、队列列表与底部固定「完成」；无嵌套滚动与 300dp 限高；标题/分区带 heading；循环 selectableGroup、随机 toggleable Role.Switch；旧媒体/A-B 参数由 @Deprecated 兼容重载承接）
  PlayerPressRepeat.kt: 长按重复点按（步长键支持焦点与确认键激活） Modifier.seekPressRepeat（按下立即回调一次，350ms 后每 150ms 重复，松手/取消停止；pointerInput 独占处理避免双触发，独立 semantics onClick 保持 TalkBack 单次跳转与涟漪反馈）
  PlayerSeekPreview.kt: 进度条拖动帧预览器（内存缓存 8MB 字节预算 LruCache、磁盘帧 RGB_565 解码；低内存设备跳过时间轴预加载只按需抽帧；注册 ComponentCallbacks2 在内存压力时清空缓存；release 异步释放 retriever 并注销回调；磁盘 64MB/2048 文件上限最旧淘汰）
  PlayerCapture.kt: 视频截图抓帧与落盘器；captureFrame 在主线程校验 SurfaceView，Bitmap 分配下沉 Dispatchers.Default 并捕获 OutOfMemoryError 返回失败，PixelCopy 回调主线程后由 IO 协程按 MediaCapturePolicy.fitDimensions 缩放、缩放后立即回收原图、直接把 PNG 压缩流写入 MediaStore（API 29+）或应用目录（API 26–28），不再构建 ByteArrayOutputStream 副本
  PipModeState.kt: 全局画中画状态单例（isInPip/videoActive/videoAspectRatio StateFlow 与 setInPip/setVideoPlayback/setVideoAspectRatio/clearVideoPlayback），isInPip 由 MainActivity.onPictureInPictureModeChanged 写入、PlayerScreen collectAsStateWithLifecycle 读取；videoActive 与最近视频宽高比由 PlayerScreen 视频播放页写入、离开或切音频时清空，供 MainActivity.onUserLeaveHint 自动进入画中画
  PlayerStateViews.kt: 播放终态与错误视图（PlayerOverlayScaffold 标题带 heading 语义；主按钮焦点经 requestFocusWithRetry 等一帧失败重试一次并记录 AppLog；按 PlaybackErrorCategory 调整主次操作与可折叠技术详情；PlayerErrorContent 在 TV/键盘输入下聚焦返回媒体库）
  PlayerPlaybackError.kt: 播放错误状态扩展（经 PlayerScreenState.setPlaybackError 写入类别与截断详情并展示控制层，clearPlaybackError 经 clearPlaybackErrorState 清空）
  ExternalSubtitleValidation.kt: 外挂字幕内容预检纯规则（前 64KB 样本 BOM/严格 UTF-8 回退 GB18030 解码、SRT/WebVTT/ASS/TTML 结构特征校验，允许截断尾字节），供 PlayerExternalSubtitle 与 JVM 单测使用
  SleepTimerPersistence.kt: 睡眠定时 wall-clock 持久化（StoredSleepTimer、SleepTimerStorage、SharedPreferencesSleepTimerStorage（player_sleep_timer）、NoOpSleepTimerStorage、SleepTimerPersistence 的 elapsed/wall 截止时间双向换算与过期判定），供 PlayerSleepTimerState 与 JVM 单测使用
protocol: 变更时更新此头部，然后检查 CLAUDE.md
