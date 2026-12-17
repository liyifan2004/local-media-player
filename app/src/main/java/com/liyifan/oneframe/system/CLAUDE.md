module: system/
level: L2
parent: ../CLAUDE.md
members:
  AppIconManager.kt: 桌面图标切换器（切换 MainActivityDefault/MainActivityInverted/MainActivityBlackFrame 三个 activity-alias 启用状态，DONT_KILL_APP，状态一致时跳过，切换异常记录 AppLog）
  PlaybackTileService.kt: 快速设置磁贴服务（BIND_QUICK_SETTINGS_TILE；onStartListening 读取应用级 PlaybackEngine player isPlaying/mediaItemCount 经 TileStatePolicy 刷新状态与文案，短暂 Player.Listener 响应播放变化；点击暂停直接作用于播放器，继续播放先经 PlaybackService.ensureRunning 拉起服务、后台启动被拒或无媒体时打开 MainActivity，API 34+ 使用 PendingIntent startActivityAndCollapse，低版本 Intent 版，失败与读取异常记录 AppLog）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
