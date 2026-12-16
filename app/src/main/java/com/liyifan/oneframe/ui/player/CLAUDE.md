module: ui/player/
level: L2
parent: ../CLAUDE.md
members:
  PlayerViewModel.kt: 按 mediaId 加载条目与同目录同类型兄弟队列（自然排序），持有循环模式 repeatMode（setRepeatMode）与队列条目跳转 playIndex，经 PlaybackQueuePolicy 解析用户手动上一个/下一个及 hasPrevious/hasNext，管理重播切换、各自续播起点与会话内最新位置，上报并后台保存进度
  PlayerRoute.kt: 播放页路由入口，按 PlayerUiState 分发延迟加载指示器、媒体加载失败 PlayerErrorContent 与 PlayerScreen
  PlayerScreen.kt: 播放页编排；持有播放与界面状态、构建手势（取消回滚、TalkBack 时禁用手势层、HUD 方向图标与计时重置）、播放/暂停乐观更新与轻触觉反馈、播放页期间暂缓更新弹窗（LocalUpdateManager）、对齐弹层开关与自动隐藏，监听当前媒体内嵌音轨/字幕并装配轨道弹层，装配视频控制层、音频布局、弹层宿主与终态视图；播放结束由 handlePlaybackEnded 经 PlaybackQueuePolicy 按 repeatMode 自动前进下一集、列表循环回绕或单曲循环重播当前项，定时停止播完优先显示 EndedOverlay 且不自动切集，无下一项时显示 EndedOverlay；定时倒计时向副作用传入当前音量级别与引擎音量回调，到期前渐弱且不改变界面音量状态；顶栏「播放队列」入口仅当兄弟队列多于 1 个时显示，队列弹层可切换条目与循环模式，打开时暂停自动隐藏并显示系统栏；顶栏画中画入口按 player.videoSize 经 PipAspectPolicy 计算宽高比并 runCatching 调用 enterPictureInPictureMode，失败弹 HUD「无法进入画中画」；订阅 PipModeState 在 PiP 中关闭全部弹层并隐藏全部控制层与手势层，退出恢复控制并重置自动隐藏；底部亮度弹层实时调整窗口亮度、预设 25/50/75/100% 与「跟随系统」恢复 -1f
  PlayerScreenEffects.kt: 播放副作用集合（通知权限、亮屏与亮度恢复、系统栏显隐与图标明暗（PiP 中不触碰系统栏）、控制层自动隐藏与轨道/亮度/队列弹层联动、HUD 定时隐藏（revision 重置计时）、进度轮询与 5 秒节流落盘、定时停止倒计时（到期前 3 秒按 FADE_STEP_INTERVAL_MS 逐级渐弱、暂停后恢复音量，协程取消时 finally 恢复；END_OF_CURRENT 不渐弱）、播放监听与 ON_STOP/离开清理，PiP 中 ON_STOP 不暂停）及 PlayerResizeModes/applyWindowBrightness/resolveSystemBrightness、PlayerTrackUiState、rememberPlayerTrackUiState（Tracks 监听与选项转换）、selectAudioChoice/selectSubtitleChoice/resetTrackSelection（TrackSelectionOverride 与字幕禁用）
  PlayerAudioLayout.kt: 音频页竖屏将封面/标题/控制组/进度时间组整体居中，横屏左封面信息、右控制组并按可用高度收缩封面，AudioArtwork 封面占位
  PlayerControls.kt: 顶栏遮罩与图标（无底色，音量图标使用 AutoMirrored VolumeUp，showQueue 时显示 48dp「播放队列」QueueMusic 入口，有音轨/字幕选项时显示「音轨与字幕」入口，视频时显示 48dp「画中画」按钮；视频标题与目录整块可点击打开所在目录，无标题时保留「打开所在目录」按钮以将顶栏控制在最多 6 个图标）、居中控制组（72dp 白色主键、52dp 步长键带 N 秒标签、48dp 上一个/下一个）、底部控制栏（48dp 进度条透传取消/无障碍 seek、定时状态行、等宽时间可收缩、48dp 亮度/音量/倍速工具键与紧凑内边距）、HUD 与长按倍速提示条（polite liveRegion）、PlayerHud、formatBrightnessPercent、displayDirectory 路径辅助
  PlayerSheets.kt: 倍速弹层（范围标签、±0.05x、预设磁吸滑杆、预设 ChoiceChip、恢复 1x/完成）、音量弹层（软件增益标签、大号百分比与增益倍数、关键档位磁吸滑杆与预设）、亮度弹层（0.01–1 步进 0.01 滑杆带百分比 stateDescription、25/50/75/100% 预设、跟随系统/完成）、定时停止弹层（左对齐可选中行、强调色选中态与关闭定时）、音轨与字幕弹层（音轨/字幕两节、关闭字幕项、RadioButton 单选行、乐观选中态与无轨道说明）、播放队列弹层（「同目录同类型 · 共 N 个」副标题、循环模式 ChoiceChip、最高 360dp LazyColumn 条目列表、当前项强调色高亮与「正在播放」标记、条目点击回调并关闭）与统一装配六个 ModalBottomSheet 的 PlayerSheetsHost（surface 底、24dp 圆角）
  PipModeState.kt: 全局画中画状态单例（isInPip StateFlow 与 setInPip），由 MainActivity.onPictureInPictureModeChanged 写入、PlayerScreen collectAsStateWithLifecycle 读取
  PlayerStateViews.kt: 播完弹层 EndedOverlay（纵向全宽主/次按钮）、播放错误遮罩 ErrorOverlay（两者带 paneTitle 语义与主按钮 FocusRequester 自动聚焦）、媒体加载失败 PlayerErrorContent（EmptyState）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
