module: ui/player/
level: L2
parent: ../CLAUDE.md
members:
  PlayerViewModel.kt: 按 mediaId 加载条目，暴露 PlayerUiState，经 PlaybackResumePolicy 过滤后后台保存进度
  PlayerScreen.kt: 播放页；创建/释放 ExoPlayer 与 PlayerView，按续播起点设置 MediaItem，每秒、ON_STOP 与离开页面时保存进度，音频显示标题占位，播放错误弹出返回提示
protocol: 变更时更新此头部，然后检查 CLAUDE.md
