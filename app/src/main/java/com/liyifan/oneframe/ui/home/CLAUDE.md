module: ui/home/
level: L2
parent: ../CLAUDE.md
members:
  HomeViewModel.kt: 合并观察文件夹与全部条目，计算 FolderSummary（含最多 4 个封面条目）、最近播放列表与 ContinueCardState，处理移除文件夹
  HomeScreen.kt: 首页；AppTopBar（搜索/设置/导入图标，搜索 48dp）、延迟加载指示器、继续观看 Hero（缩略图 + 四段黑遮罩 + 进度 + 主/次按钮）、最近播放横向轨道（168dp 卡片、时长角标、进度条、贴屏幕边缘滚动）、自适应列数文件夹卡（封面拼图 + borderSubtle 描边 + 更多菜单 DropdownMenu 移除）、空态 EmptyState、移除确认 AlertDialog 与导入结果 Snackbar
protocol: 变更时更新此头部，然后检查 CLAUDE.md
