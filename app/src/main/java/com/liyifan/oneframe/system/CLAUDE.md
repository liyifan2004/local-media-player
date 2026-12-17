module: system/
level: L2
parent: ../CLAUDE.md
members:
  AppIconManager.kt: 桌面图标切换器（切换 MainActivityDefault/MainActivityInverted/MainActivityBlackFrame 三个 activity-alias 启用状态，DONT_KILL_APP，状态一致时跳过，切换后校验仅目标别名启用并返回 AppIconApplyResult.Success/Failure(error)，异常记录 AppLog）
  PlaybackTileService.kt: 快速设置磁贴服务（BIND_QUICK_SETTINGS_TILE；onStartListening 优先读 data.PlaybackStateSnapshotStore 进程内快照，仅在播放器已观测或 PlaybackService 运行中才访问引擎与挂载 Player.Listener，避免冷启动 QS 面板主线程构造 ExoPlayer，读取 isPlaying/mediaItemCount 经 TileStatePolicy 刷新状态、文案与 PLAY/PAUSE/APP 区分图标（ic_tile_play/ic_tile_pause/ic_tile_playback）并回写快照，仅播放中为激活态；短暂 Player.Listener 响应播放变化；点击暂停直接作用于播放器并在服务未运行时按 PlaybackResumePolicy 落盘进度，继续播放前若 player 处于 STATE_IDLE 先 prepare() 回到缓冲/就绪态再经 PlaybackService.ensureRunning 拉起服务后 play()，后台启动被拒或无媒体时打开 MainActivity，失败以 Toast 提示并记录 AppLog；API 34+ 使用 PendingIntent startActivityAndCollapse，低版本 Intent 版）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
