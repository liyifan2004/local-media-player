module: ui/home/
level: L2
parent: ../CLAUDE.md
members:
  HomeViewModel.kt: 合并观察文件夹、全部条目与收藏条目，计算 FolderSummary（含最多 4 个封面条目）、HomeLibraryPolicy 排序截断的最近播放列表、收藏列表、ContinueCardState 与 totalMediaCount，处理移除文件夹与清空最近播放记录
  HomeScreen.kt: 首页；AppTopBar（搜索/设置/导入图标，搜索 48dp）、延迟加载指示器、HomeLibraryPolicy.visibleSections 驱动的区块顺序与空态、继续观看 Hero（缩略图 + 四段黑遮罩 + 进度 + 主/次按钮）、最近播放横向轨道（168dp 卡片、SectionHeader trailing 48dp「查看全部」与清空文本按钮 + 确认 AlertDialog、贴屏幕边缘滚动）、我的收藏横向轨道（168dp 卡片、标题计数等宽数字、时长角标、进度条、目录与类型元信息、点击播放）、自适应列数文件夹卡（封面拼图 + borderSubtle 描边 + 更多菜单 DropdownMenu 移除）、空态 EmptyState、移除确认 AlertDialog 与导入结果 Snackbar
protocol: 变更时更新此头部，然后检查 CLAUDE.md
