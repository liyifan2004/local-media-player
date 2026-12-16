module: ui/home/
level: L2
parent: ../CLAUDE.md
members:
  HomeViewModel.kt: 合并观察文件夹与全部条目，计算 FolderSummary（含最多 4 个封面条目）、最近播放列表与 ContinueCardState，处理移除文件夹
  HomeScreen.kt: 首页；媒体库头部、主视觉继续观看卡片（缩略图背景、进度与继续/下一个）、最近播放横向轨道、双列文件夹封面拼图网格、空态引导、移除确认弹窗与导入结果 Snackbar
protocol: 变更时更新此头部，然后检查 CLAUDE.md
