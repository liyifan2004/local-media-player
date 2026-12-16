module: ui/favorites/
level: L2
parent: ../CLAUDE.md
members:
  FavoritesViewModel.kt: 合并观察收藏 Flow、导入文件夹、当前筛选与消息，用 HomeLibraryPolicy.filterFavorites 生成筛选并稳定排序的收藏项、favoritesStats 汇总总数与类型计数、groupFavoritesByLocation 生成位置分组；提供 setFilter、removeFavorite（写库失败提示消息）与 consumeMessage
  FavoritesScreen.kt: 收藏聚合页；FavoritesRoute 收集状态并消费操作消息到 Snackbar；FavoritesScreen 组装 AppTopBar（返回 + 「我的收藏」）、paneTitle 语义、加载态 DelayedLoadingIndicator、无收藏 EmptyState「还没有收藏」与返回媒体库、筛选芯片行、筛选无结果 EmptyState「查看全部」重置与分组列表
  FavoritesComponents.kt: 收藏筛选芯片行（全部/视频/音频带计数 ChoiceChip、48dp 最小高度、selectableGroup 语义）、分组 LazyColumn（位置标题 SectionHeader 与条目计数）与收藏行（112×63 缩略图 + 时长角标 + 进度条 + 标题 + 位置标签 + 进度文案 + 48dp 星标取消收藏、合并语义与播放点击）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
