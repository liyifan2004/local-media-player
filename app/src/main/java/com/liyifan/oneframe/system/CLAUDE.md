module: system/
level: L2
parent: ../CLAUDE.md
members:
  AppIconManager.kt: 桌面图标切换器（清单默认启用 MainActivityBlackFrame，未写入组件状态时以黑框白芯为准；切换 MainActivityDefault/MainActivityInverted/MainActivityBlackFrame 三个 activity-alias 启用状态，DONT_KILL_APP，状态一致时跳过，切换后校验仅目标别名启用并返回 AppIconApplyResult.Success/Failure(error)，异常记录 AppLog）
  PlaybackTileService.kt: 快速设置磁贴服务（BIND_QUICK_SETTINGS_TILE；attachBaseContext 经 withAppLocale 包装当前应用语言上下文，磁贴 label/描述与失败 Toast 经 withAppLocale 读取当前语言；onStartListening 优先读 data.PlaybackStateSnapshotStore 进程内快照，仅在播放器已观测或 PlaybackService 运行中才访问引擎与挂载 Player.Listener，避免冷启动 QS 面板主线程构造 ExoPlayer，读取 isPlaying/mediaItemCount 经 TileStatePolicy 刷新状态、文案与 PLAY/PAUSE/APP 区分图标（ic_tile_play/ic_tile_pause/ic_tile_playback）并回写快照，仅播放中为激活态；短暂 Player.Listener 响应播放变化；点击暂停直接作用于播放器并在服务未运行时按 PlaybackResumePolicy 落盘进度，继续播放前经 PlaybackRestartPolicy 在 STATE_IDLE 先 prepare()、在 STATE_ENDED 先 seekToDefaultPosition() 回到开头，准备成功后经 BackgroundPlaybackNotificationPrompt.markIfNeeded 在 Android 13+ 未授权 POST_NOTIFICATIONS 时置位一次性前台通知引导标记，再经 PlaybackService.ensureRunning 拉起服务后 play()，准备失败不拉起服务并提示与打开前台页面，服务拉起后 play() 抛错时若服务此前未运行则立即停止服务、Toast 提示并打开前台页面，后台启动被拒或播放失败时按 PlayerLaunchRoutePolicy 优先携带当前库内媒体 oneframe://player/{mediaId} 深链、仅外部媒体携带受支持 URI 打开 MainActivity，无媒体时打开首页，失败记录 AppLog；API 34+ 使用 PendingIntent startActivityAndCollapse，低版本 Intent 版）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
