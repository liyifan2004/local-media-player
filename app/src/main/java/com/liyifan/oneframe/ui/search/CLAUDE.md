module: ui/search/
level: L2
parent: ../CLAUDE.md
members:
  SearchViewModel.kt: 接收查询并按 200ms 防抖调用 MediaRepository.searchItems（空查询不查库），观察文件夹名称生成位置标签，按 MediaSearchFilter 在内存中筛选并按标题自然序排序，维护 Idle/Loading/Results/Error 阶段并隔离取消与过期查询回写
  SearchScreen.kt: 搜索页；AppTopBar（标题「搜索」与返回）+ 自动聚焦 OutlinedTextField 搜索框（清除按钮、IME 搜索动作）、ChoiceChip 横向筛选分段（全部/视频/音频/未看完）、结果行（缩略图 + 时长角标 + 进度条 + 标题 + 所在目录 + 类型/时长/续播进度等宽数字）、空查询提示、DelayedLoadingIndicator 加载、无结果与筛选无结果救援 EmptyState（清除搜索/查看全部）、错误 EmptyState 与重试
protocol: 变更时更新此头部，然后检查 CLAUDE.md
