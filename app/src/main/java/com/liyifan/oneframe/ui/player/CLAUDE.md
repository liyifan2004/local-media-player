module: ui/player/
level: L2
parent: ../CLAUDE.md
members:
  ExternalMediaHandoff.kt: 外部媒体队列一次性交接单例（EXTERNAL_MEDIA_ID=-1L、ExternalMediaItem 列表 ExternalMediaRequest(startIndex)、max 200、externalMediaItemId(index)=-1-index、isExternalMediaId(id<0)、@Synchronized set/consume/clear）
  PlayerViewModel.kt: 按 mediaId 加载播放队列（外部队列交接、整目录队列交接与兄弟队列回退、随机洗牌、移除/撤销、重播/重试会话位置、retryLoad 内部媒体重新查库重建、loadExternalUrl 网络直链重建、SavedStateHandle 会话快照恢复队列/当前位置/重复与随机状态并置 resumePaused 禁止自动开播；PlayerUiState.hasPrevious/hasNext 以 NONE 线程安全 lazy 缓存）
  PlaybackQueueHandoff.kt: 一次性播放队列交接单例（PendingQueue mediaIds/initialMediaId；@Synchronized set/consume/clear，consume 立即清空防止影响后续入口）
  PlayerRoute.kt: 播放页路由入口（密封 PlayerRouteStage Loading/Error(message)/Player(state) 作为 AnimatedContent target 且 contentKey 区分 loading/error 文案/player，内容 lambda 只依据 target 渲染，转场退出保留错误文案快照；非外部缺失错误页透传 viewModel.retryLoad 到 PlayerErrorContent；外部媒体缺失页提供 ReenterExternalUrlDialog 重新输入 HTTPS 直链并调用 viewModel.loadExternalUrl）
  PlayerScreenSessionEffects.kt: 播放页会话副作用（PlayerOrientationEffects 记录初始方向并在 dispose 恢复、经 SideEffect 组合应用阶段同步写入紧凑宽度非多窗口方向；PlayerVideoPipEffects 监听 VideoSize 在 PiP 中更新宽高比参数；AccessibilityTouchExplorationEffect 监听触摸探索；PiP 进出经状态意图方法；引擎均衡器恢复经 setter）
  PlayerScreenMediaCallbacks.kt: 播放页媒体动作回调（截图占用经 PlayerScreenState.setCapturing，成功经 onSuccess 交给 Snackbar 分享步骤、失败 HUD；shareCapturedImage 分享截图；分享时间点；经 PlayerMediaSharePolicy 将网络直链分流为分享链接/浏览器打开，本地媒体走文件分享/外部打开；失败经 HUD 提示）
  PlayerSettingsSheet.kt: 播放器设置弹层内容（复用全局 SettingsCard 与 AppSecondaryButton 工具芯片、删除私有卡片/芯片分叉；标题与分区标签带 heading 语义；TV 与音频媒体隐藏录制屏幕，TV 隐藏分享/外部打开；网络直链经 PlayerMediaSharePolicy 将工具文案切为「分享链接 / 在浏览器中打开」；媒体信息标题行 toggleable 与 stateDescription；外部临时媒体说明；位置/时长/定时文案经 lambda 延迟读取）
  PlayerScreen.kt: 播放页编排入口（rememberInitialPlayerScreenState/ItemState/SleepTimerState 持久化；字幕 fractionalTextSize 跟随组合字体倍率；通知权限说明仅播放意图后展示；BackHandler 对音视频先锁→隐藏控制层→退出；挂载亮度/轨道偏好存储并在轨道就绪后恢复手动轨道选择；标签弹层消息与成功切换经 HUD/liveRegion 播报；截图成功进 Snackbar；向 PlaybackQueueCommands 注册队列命令处理器；进程恢复按 resumePaused 以 playWhenReady=false 准备，配置重建经 isEngineAlreadyPreparedForItem 含负值外部 id 复用引擎；意图方法重置切集状态）
  PlayerScreenState.kt: 播放页状态容器（全部字段私有 setter，仅暴露意图方法；activeSheet 单源驱动七个弹层可见性；recordSheetTriggerFocus/consumeSheetTriggerFocus 记录最近弹层触发焦点节点供关闭后归还；rememberInitialPlayerScreenState 明确只首次读取初值，PlayerScreenState/PlayerItemState 以 listSaver 保留 UI 状态；PlayerSleepTimerState 以 rememberSaveable 与 SleepTimerPersistence 持久化 wall-clock 截止时间）
  PlayerExternalSubtitle.kt: 外挂字幕控制器（OpenDocument 具体字幕 MIME、LaunchedEffect 注入 launcher；前 64KB 经 ExternalSubtitleValidation 校验；按媒体 URI 记住的编码/时间偏移经 ExternalSubtitleTransform 转写 UTF-8 缓存副本后附加，变换失败回滚并提示；自动恢复沿用变换并校验关联可读；resetForItem 清理缓存与变换状态）
  ExternalSubtitleTransform.kt: 外挂字幕编码选择与时间偏移纯规则（SubtitleEncodingOption AUTO/UTF-8/GBK/Big5、decode 严格解码、SRT/VTT/ASS/TTML 时间轴偏移、coerceOffset/formatOffsetLabel、SubtitleTransformPreference 与 SubtitleTransformCodec、ExternalSubtitleTransformStore 接口）
  PlayerBrightnessPersistence.kt: 播放亮度持久化纯规则（PlayerBrightnessStorage 接口、normalize/encode/decode 夹取 0.01..1 与跟随系统 null、fromSystemSetting 0..255 换算与 0.5 回退）
  PlayerTrackPreferences.kt: 单媒体手动轨道选择纯规则（TrackFingerprint 语言+标签+轨道序号、TrackSelectionPreference 音频/字幕/关闭字幕、TrackSelectionPreferenceCodec、resolveAgainst 存在校验、PlayerTrackPreferenceStorage 接口）
  PlayerPreferenceStores.kt: 播放器 SharedPreferences 存储适配（SharedPreferencesPlayerBrightnessStorage、SharedPreferencesPlayerTrackPreferenceStorage 按 URI 合并更新、SharedPreferencesExternalSubtitleTransformStore；异常经 AppLog 降级）
  PlayerPlaybackPolicies.kt: 播放页纯策略（SubtitleSafeAreaPolicy 按可见视频矩形/控制层高度计算字幕底部安全区、hiddenControlsSeekDeltaMs RTL 镜像、abRepeatEndLoopTargetMs 片尾 A-B 回环判定、isEngineAlreadyPreparedForItem 配置重建复用已准备引擎判定含负值外部 id）
  PlayerAutoAdvanceController.kt: 播完自动连播实时决策器（currentState/currentSettings 读取 ViewModel 与设置仓库实时值，绕过 Compose 停止重组/息屏；按 PlaybackQueuePolicy 决定自动下一集/单曲重播/显示结束态，并同步调用 prepareItem 立即准备引擎；连续多集可链式推进）
  PlayerAbLoopActions.kt: A-B 循环动作委托（经 itemUi.updateAbRepeatState 设置/清除 A/B 点并重置节流标记，校验失败经 abRepeatErrorMessage 弹 HUD）
  PlayerEqualizerActions.kt: 均衡器动作委托（开关/预设/频段预览与提交：onEqualizerBandPreview 只应用引擎与更新 UI，onEqualizerBandChange 松手后写设置仓库一次；失败经 HUD 提示并点触控）
  PlayerSleepTimerActions.kt: 睡眠定时动作委托（selectSleepTimer/selectCustomSleepTimer 经 sleepTimer.applyTimerState 写入选项、剩余文案与 wall-clock 持久化后关闭 TIMER 弹层并弹 HUD）
  PlayerScreenActions.kt: 播放页动作集合（注入 scope、亮度/轨道存储与轨道 provider；轨道切换写入指纹或关闭标志、失败经 onTrackSelectionFailed；播放结束先 A-B 回环回 A 否则自动连播；togglePlayPause 单次触觉并同步 isPlaying/playWhenReady；亮度异步读取与持久化、disableIncognito、AB_LOOP_SEEK_THROTTLE_MS=250）
  PlayerScreenLayout.kt: 播放页视觉主体（音视频统一由 controlsVisible 驱动控制层显隐；PlayerVideoSurface 承载 PlayerView 与字幕样式；SubtitleSafeAreaPolicy 按可见视频矩形/实测控制层高度计算字幕底部安全区；抽离 VideoControlsScrim/BufferingOverlay（AppSpinner）/SubtitleSemanticsNode/LiveAnnouncementNode/PersistentChromeHost；liveAnnouncement 节点；截图结果 Snackbar 分享；工具按钮与顶栏设置入口记录触发焦点并在弹层关闭后归还，失败回退主播放键；隐藏控制层方向键经 hiddenControlsSeekDeltaMs；进度读取下沉叶子）
  PlayerOverlays.kt: 顶栏、无痕标识与 HUD 浮层（顶栏按 controlsVisible 统一显隐并支持传入设置触发焦点 Modifier 与覆写 onSettingsClick；无痕徽标常驻可点并弹确认关闭对话框；HUD 传入 revision 以 key 重建 PlayerHudPill）
  PlayerMediaFileActions.kt: 当前媒体文件与网络链接外部动作 Intent 构建/启动器（本地媒体 ACTION_SEND 带 EXTRA_STREAM/ClipData/读权限授予与 ACTION_VIEW 带 MIME；网络直链 ACTION_SEND text/plain 分享链接与仅带 data 的 ACTION_VIEW 浏览器打开；resolveActivity 缺失或无应用分别 HUD 提示，异常 runCatching）
  PlayerTechInfo.kt: 播放器当前媒体技术信息纯映射层（resolveVideoFrameRate 优先已选视频轨 Format.frameRate 否则首个有效视频轨；PlayerTechInfoState 与 buildPlayerTechInfoState 从 tracks/videoSize 提取分辨率/编码/码率/采样率/声道，经 MediaInfoPolicy.selectTrackFormat 输出画面/声音技术行；不注册 Player.Listener，由 rememberPlayerTrackUiState 的单一监听器调用）
  QueueAbRepeatSection.kt: 队列/设置弹层 A-B 循环控制区 AbRepeatSection（标题带 heading 语义）与错误文案 abRepeatErrorLabel
  QueueMediaInfoSection.kt: 媒体信息区 MediaInfoSection（标题带 heading 语义，不再用 paneTitle 标记子区块；支持 showTitle/showActions 嵌入播放设置折叠区；文件信息/技术信息/操作按钮与 MediaRow，分享与外部打开文案按 PlayerMediaSharePolicy 区分网络链接/本地文件）
  QueueItemRow.kt: 队列条目行 QueueItemRow（整行 focusGroup；当前项强调容器与正在播放；非当前项使用 48dp AppFocusIconButton 移除并带 tooltip 与状态描述，独立消费点击）
  PlayerLyrics.kt: 外挂 LRC 歌词控制器与音频歌词视图（具体 MIME 选择器与 LaunchedEffect 注入 launcher、BOM/UTF-8/GB18030 读取 512KB；自动恢复失败保留关联并弹一次不可用提示；AudioLyricsView 用 derivedStateOf 仅在当前行索引变化时重组，当前行 polite liveRegion）
  PlayerNotificationPermission.kt: 通知权限引导与录屏通知兜底（纯规则与 SharedPreferencesNotificationPermissionStore；首选项/权限/通知可见性经 IO 异步读取完成后再判定是否在非 PiP 且 playbackStarted 时展示说明弹窗；录屏通知缺失弹窗；正文 polite 播报）
  PlayerScreenRecording.kt: 屏幕录制 UI 控制器（consentPending/pendingRecordAudio/showAudioChoiceDialog/recordWithMic 使用 rememberSaveable；结果副作用把 last_shown_result_id 持久化到 player_recording_prefs，离开期间完成的结果返回后只提示一次；保存文案说明正在加入媒体库「录屏」）
  PlayerShareText.kt: 播放器分享文案 UI 本地化构建器（复用 domain 清洗/截断/时钟规则并读取 player_share_* 资源，中文默认与 PlaybackSharePolicy/MediaFileSharePolicy 一致，英文输出自然文本）
  PlayerHaptics.kt: 播放页触觉统一闸门（performPlayerHaptic 与 gatedPlayerHapticFeedback 读取 settings.hapticsEnabled，关闭时全部自定义触觉不触发；覆盖播放暂停、双击快进快退、长按倍速与进度条拖动/磁吸）
  PlayerLockOverlay.kt: 锁定时触控锁定浮层与 PlayerLockEntryButton 锁定入口（AppFocusIconButton 统一焦点环与 ripple，支持 focusUpRequester；触屏 3 秒自动隐藏、TV/键盘不自动隐藏，焦点请求等一帧失败重试一次并记录 AppLog）
  PlayerGestureHost.kt: 手势层宿主（单击对音视频统一切换控制层显隐；doubleTapEnabled 跟随 gestureDoubleTapSeekEnabled；长按倍速/横滑 seek/纵向亮度音量经状态意图方法写入，亮度结束经 onBrightnessCommit 持久化；RTL 镜像、手势与触觉开关过滤、锁定禁用）
  PlayerSheetsBinding.kt: 弹层绑定层（PlayerSheetsCallbacks 汇聚队列/录制/截图/分享/导航回调；只装配七个独立弹层宿主；各弹层数据通过 provider lambda 仅在渲染期间读取；透传外挂字幕编码/偏移与轨道切换失败回调）
  PlayerScreenEffects.kt: 播放副作用集合（KeepScreenOnAndBrightnessEffect 经 IO 读取已存亮度/系统亮度并恢复原值；PlayerSystemBarsEffect 仅紧凑宽度非多窗口隐藏系统栏；RestoreSystemBarsEffect 按最新主题恢复；SleepTimerCountdownEffect 只恢复一次音量；PlaybackProgressEffect 轮询落盘；rememberPlayerTrackUiState 输出轨道描述与 sourceMediaId；音视频统一自动隐藏控制层）
  PlayerAudioLayout.kt: 音频页布局（顶部安全区与 TV 过扫描；按组合字体倍率缩放封面与扩大横屏歌词预留高度；竖屏居中、横屏左封面右控制组；可点击目录行使用「打开所在文件夹」动作、外挂歌词经 lambda 读取位置）
  PlayerControls.kt: 播放控制层组件（顶栏返回/操作区抽共享 TopBarBackButton/TopBarActionButtons，设置按钮支持触发焦点 Modifier；PlayerBottomControlsLive 工具按钮/定时与 A-B 徽标支持触发焦点 Modifier；AppFocusIconButton 统一焦点环与跨区方向边；底部状态行显示定时与可点 A-B 徽标、进度条叠加 A/B 标记高亮并透传键盘步长、时长未知显示「时长未知」；TopBarOverlay/PlayerBottomControls 保留 @Suppress 兼容参数供外部截图测试）
  PlayerSheets.kt: 弹层宿主集合（PlayerBottomSheetHost 统一 surface 底、extraLarge 圆角、outline 拖拽条、appSheetWindowInsets、focusGroup、imePadding，显式关闭先执行 sheetState.hide() 再移出组合，打开后在 Dialog 内以 FocusDirection.Next 聚焦首个控件并失败重试/记日志；七个独立宿主只接收本弹层 provider lambda 与回调）
  PlayerSheetCommon.kt: internal 共享文本操作按钮 SheetTextAction（48dp 最小触达，复用 AppTextButton 统一焦点环、ripple 与禁用配色）
  SpeedSheets.kt: 倍速弹层 SpeedSheetContent（作用域芯片、±0.05x AppFocusIconButton 步进、磁吸滑杆带 contentDescription/stateDescription、预设 ChoiceChip、恢复 1x/完成；标题 heading 与 selectableGroup）
  VolumeSheets.kt: 音量弹层 VolumeSheetContent（音量滑杆带描述与百分比 stateDescription；均衡器开关/预设/5 段滑杆，频段拖动仅预览、松手经 onBandChangeFinished 提交持久化；标题 heading 与 selectableGroup；焦点环统一）
  BrightnessTimerSheets.kt: 亮度弹层 BrightnessSheetContent（滑杆带百分比 stateDescription 与 player_brightness_range_format、预设芯片、跟随系统/完成）与定时弹层 SleepTimerSheetContent（selectableGroup 定时行、选中勾仅装饰、自定义时长步进 AppFocusIconButton、自定义开始、关闭定时），标题带 heading 语义
  TrackSelectionSheet.kt: 音轨与字幕弹层 TrackSelectionSheetContent（音轨/字幕 selectableGroup 单选与乐观选中，1.2 秒未确认回滚并显示/回调失败提示；外挂字幕节展示标签、记住提示、编码 AUTO/UTF-8/GBK/Big5 选择与 ±0.5s/±1s 时间偏移控件；歌词节保留选择/更换/移除；标题带 heading 语义）
  QueueSheet.kt: 精简播放队列弹层 QueueSheetContent（单一 LazyColumn 承载标题、播放顺序、随机播放、撤销移除、队列列表与底部固定「完成」；无嵌套滚动与 300dp 限高；标题/分区带 heading；循环 selectableGroup、随机 toggleable Role.Switch；旧媒体/A-B 参数由 @Deprecated 兼容重载承接）
  PlayerPressRepeat.kt: 长按重复点按（步长键支持焦点与确认键激活） Modifier.seekPressRepeat（按下立即回调一次，350ms 后每 150ms 重复，松手/取消停止；pointerInput 独占处理避免双触发，独立 semantics onClick 保持 TalkBack 单次跳转与涟漪反馈）
  PlayerSeekPreview.kt: 进度条拖动帧预览器（内存缓存 8MB 字节预算 LruCache、磁盘帧 RGB_565 解码；低内存设备跳过时间轴预加载只按需抽帧；注册 ComponentCallbacks2 在内存压力时清空缓存；release 异步释放 retriever 并注销回调；磁盘 64MB/2048 文件上限最旧淘汰）
  PlayerCapture.kt: 视频截图抓帧与落盘器；captureFrame 在主线程校验 SurfaceView，Bitmap 分配下沉 Dispatchers.Default 并捕获 OutOfMemoryError 返回失败，PixelCopy 回调主线程后由 IO 协程按 MediaCapturePolicy.fitDimensions 缩放、缩放后立即回收原图、直接把 PNG 压缩流写入 MediaStore（API 29+）或应用目录（API 26–28）；MediaStore 成功结果携带 shareUri 供分享
  PipModeState.kt: 全局画中画状态单例（isInPip/videoActive/videoAspectRatio StateFlow 与 setInPip/setVideoPlayback/setVideoAspectRatio/clearVideoPlayback），isInPip 由 MainActivity.onPictureInPictureModeChanged 写入、PlayerScreen collectAsStateWithLifecycle 读取；videoActive 与最近视频宽高比由 PlayerScreen 视频播放页写入、离开或切音频时清空，供 MainActivity.onUserLeaveHint 自动进入画中画
  PlayerStateViews.kt: 播放终态与错误视图（PlayerOverlayScaffold 标题带 heading 语义；主按钮焦点经 requestFocusWithRetry 等一帧失败重试一次并返回是否成功、记录 AppLog；按 PlaybackErrorCategory 调整主次操作与可折叠技术详情；PlayerErrorContent 可选「重新加载」「重新输入链接」与「返回媒体库」操作，TV/键盘聚焦主按钮；错误占位容器使用主题 errorContainer）
  PlayerPlaybackError.kt: 播放错误状态扩展（经 PlayerScreenState.setPlaybackError 写入类别与截断详情并展示控制层，clearPlaybackError 经 clearPlaybackErrorState 清空）
  ExternalSubtitleValidation.kt: 外挂字幕内容预检纯规则（前 64KB 样本 BOM/严格 UTF-8 回退 GB18030 解码、SRT/WebVTT/ASS/TTML 结构特征校验，允许截断尾字节），供 PlayerExternalSubtitle 与 JVM 单测使用
  SleepTimerPersistence.kt: 睡眠定时 wall-clock 持久化（StoredSleepTimer、SleepTimerStorage、SharedPreferencesSleepTimerStorage（player_sleep_timer）、NoOpSleepTimerStorage、SleepTimerPersistence 的 elapsed/wall 截止时间双向换算与过期判定），供 PlayerSleepTimerState 与 JVM 单测使用
  PlayerMediaSharePolicy.kt: 媒体外部动作纯规则（isNetworkMediaUri 仅 http/https 为网络直链、actionsForUri 给出分享链接/浏览器打开与文件分享/外部打开分流），供回调与弹层文案共用
  PlayerSessionSnapshot.kt: 进程恢复会话快照（ExternalSessionItem、PlayerSessionSnapshot 队列/原始队列/索引/位置/重复随机/播放状态与 PlayerSessionSnapshotCodec 长度前缀编解码，坏数据返回 null）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
