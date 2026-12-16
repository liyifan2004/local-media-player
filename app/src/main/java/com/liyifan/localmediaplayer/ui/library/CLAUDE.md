module: ui/library/
level: L2
parent: ../CLAUDE.md
members:
  LibraryViewModel.kt: 观察 MediaRepository 媒体库 Flow，暴露 LibraryUiState，处理移除条目
  LibraryScreen.kt: 媒体库首页；空态引导导入，列表卡片显示类型/文件夹/时长/续播进度，移除前弹确认框，显示导入结果 Snackbar
protocol: 变更时更新此头部，然后检查 CLAUDE.md
