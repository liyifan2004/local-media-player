module: ui/history/
level: L2
parent: ../CLAUDE.md
members:
  HistoryViewModel.kt: 合并观察播放历史 Flow 与导入文件夹，用 HistoryPolicy.isEmpty/orderIds 生成去重倒序的 HistoryEntry（含文件夹名），清空调用 MediaRepository.clearRecentlyPlayed 只清 lastPlayedAt 保留 positionMs
  HistoryScreen.kt: 播放历史页；AppTopBar（返回 + 「播放历史」+ 有记录时的 48dp 清空文本按钮）、LazyColumn 虚拟化历史行（112×63 缩略图 + DurationBadge + PlaybackProgressBar + 标题 + 目录标签 + 已看到/已看完等宽进度文案）、点击播放回调、DelayedLoadingIndicator 加载态、EmptyState「还没有播放记录」与返回媒体库按钮、清空确认 AlertDialog
protocol: 变更时更新此头部，然后检查 CLAUDE.md
