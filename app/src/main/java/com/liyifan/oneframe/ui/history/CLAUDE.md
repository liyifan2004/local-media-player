module: ui/history/
level: L2
parent: ../CLAUDE.md
members:
  HistoryViewModel.kt: 合并观察播放历史 Flow、导入文件夹、筛选状态与提示消息，用 HistoryPolicy.isEmpty/orderIds 生成去重倒序的全部 HistoryEntry（含文件夹名），用 HistoryPolicy.filter 输出当前筛选列表、用 HistoryPolicy.stats 汇总全部记录统计（总条数/已看完/观看中/收藏/累计观看时长）；提供 setFilter、toggleFavorite（写库失败提示消息）、removeEntry（经 MediaRepository.removeHistoryEntry 移除单条记录并保存最近一条可撤销快照 HistoryUndoSlot）与 undoRemove（恢复时间戳或提示重试），经历史事件 SharedFlow（HistoryMessage.Info/Undoable）输出消息；清空调用 MediaRepository.clearRecentlyPlayed 只清 lastPlayedAt 保留 positionMs、清空撤销快照并重置筛选为全部
  HistoryScreen.kt: 播放历史页；AppTopBar（返回 + 「播放历史」+ 有记录时的 48dp 清空文本按钮）、统计摘要卡片（总条数/已看完/观看中与累计观看/收藏等宽数字）、ChoiceChip 横向筛选分段（全部/视频/音频/收藏/未看完，selectableGroup 语义）、LazyColumn 虚拟化历史行（112×63 缩略图 + DurationBadge + PlaybackProgressBar + 标题 + 目录标签 + 已看到/已看完等宽进度文案 + 48dp 收藏星标 + 48dp Close「从历史中移除」按钮）、点击播放回调、筛选无结果 EmptyState「查看全部」重置、DelayedLoadingIndicator 加载态、EmptyState「还没有播放记录」与返回媒体库按钮、收藏失败 Snackbar、清空确认 AlertDialog；HistoryMessages.kt 提供 showHistoryMessage（Info 短提示，Undoable 带「撤销」actionLabel 与 SnackbarDuration.Long，ActionPerformed 回调撤销）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
