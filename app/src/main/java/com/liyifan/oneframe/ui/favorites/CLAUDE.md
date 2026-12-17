module: ui/favorites/
level: L2
parent: ../CLAUDE.md
members:
  FavoritesViewModel.kt: 合并观察收藏 Flow（FavoritesMessage Removed/Restored/RemoveFailed/Hidden/Unhidden/HideFailed/UndoFailed 资源化消息）、导入文件夹、标签摘要与媒体标签关联对、当前筛选（类型/标签/排序）与消息，标签删除自动回落 null，用 HomeLibraryPolicy.filterFavorites 生成筛选并排序的收藏项、favoritesStats 汇总总数与类型计数、groupFavoritesByLocation 生成位置分组；提供 setFilter、setTagFilter、clearFilters、setSortField、setSortDirection、toggleSortDirection、removeFavorite 与 hideFavorite（同媒体防重复提交，成功保存可撤销快照并提示结果/失败）、undoLastAction（恢复收藏或恢复显示，失败保留快照并提示）与 consumeMessage；收藏页顶栏 FavoritesPlayQueueMenu 支持播放全部/随机播放/导出 M3U 并写入 PlaybackQueueHandoff
  FavoritesScreen.kt: 收藏聚合页（Compose 文案经 stringResource 引用 strings_favorites 中英资源）；FavoritesRoute 收集状态并消费操作消息到 Snackbar（取消收藏与隐藏消息带「撤销」长时动作并回调 undoLastAction），导出消息经独立 Channel 串行提示；FavoritesScreen 组装 AppTopBar（返回 + 「我的收藏」）、paneTitle 语义、加载态、无收藏空态、筛选芯片行与 FavoritesFilterControls、筛选无结果空态与分组列表（TV/键盘输入下聚焦空态主按钮或首条收藏焦点组）
  FavoritesComponents.kt: 收藏筛选芯片行（全部/视频/音频带计数 ChoiceChip、48dp 最小高度、selectableGroup 语义）、挂 focusRestorer 的分组 LazyColumn（位置标题 SectionHeader 与条目计数）与收藏行（112×63 缩略图 + 时长角标 + 进度条 + 标题 + 位置标签 + 进度文案 + 48dp VisibilityOff 隐藏按钮 + 48dp 星标取消收藏、WatchStatusBadge（传入 lastPlayedAt 统一自然播完归零状态） + MediaTagChips 标签、合并语义与播放点击）
  FavoritesFilterControls.kt: 收藏页筛选与排序控件（标签/排序文案资源化）；48dp 标签下拉芯片、排序菜单与播放队列菜单（Check 高亮、stateDescription，关闭后焦点归还触发控件）
  FavoritesPlaylistExporter.kt: 收藏 M3U 导出协调器（rememberFavoritesPlaylistExport：CreateDocument audio/x-mpegurl、缓存可见收藏快照、IO UTF-8 写 buildM3u、favoritePlaylistEntries 纯映射）
（M3U 导出复用 ui.components.M3uPlaylistExportController，仅保留条目映射与结果文案）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
