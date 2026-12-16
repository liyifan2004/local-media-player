module: ui/search/
level: L2
parent: ../CLAUDE.md
members:
  SearchViewModel.kt: 接收查询并按 200ms 防抖调用 MediaRepository.searchItems（空查询不查库），观察文件夹名称生成位置标签，按 MediaSearchFilter 在内存中筛选并按标题自然序排序，维护 Idle/Loading/Results/Error 阶段并隔离取消与过期查询回写；定义 SearchHistoryStore 与 SharedPreferencesSearchHistoryStore（键 search_history，转义文本编解码），搜索成功后经 MediaSearchPolicy 记录最近搜索（置顶、大小写不敏感去重、最多 10 条），支持选择历史立即搜索、删除单条、清空历史；乐观切换结果收藏并调用 repository.setFavorite，写库失败回滚并输出消息
  SearchScreen.kt: 搜索页；AppTopBar（标题「搜索」与返回）+ 自动聚焦 OutlinedTextField 搜索框（清除按钮、IME 搜索动作）、空查询且历史非空时的「最近搜索」列表（每行点击立即搜索、48dp 删除按钮、底部清空历史与确认 AlertDialog）、ChoiceChip 横向筛选分段（全部/视频/音频/未看完）、结果行（缩略图 + 时长角标 + 进度条 + 标题 + 所在目录 + 类型/时长/续播进度等宽数字 + 48dp Star/StarBorder 收藏按钮）、空查询提示、DelayedLoadingIndicator 加载、无结果与筛选无结果救援 EmptyState（清除搜索/查看全部）、错误 EmptyState 与重试、收藏失败 Snackbar
protocol: 变更时更新此头部，然后检查 CLAUDE.md
