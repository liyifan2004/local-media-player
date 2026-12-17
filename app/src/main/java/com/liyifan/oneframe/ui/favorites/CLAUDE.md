module: ui/favorites/
level: L2
parent: ../CLAUDE.md
members:
  FavoritesViewModel.kt: contentState 仅在收藏、文件夹、浏览选项与标签上下文变化时重算筛选排序分组与统计（favoritesStats 按当前标签筛选范围计数，Ready.allFavoritesCount 保留未筛选收藏总数），uiState 再与一次性消息合并为 Ready.copy(message) 而不触发收藏全量重算；标签删除自动回落 null；按文件夹 sourcePath 为空且 parentPath 为空写入结构化 isLibraryRoot；提供 setFilter、setTagFilter、clearFilters、setSortField、setSortDirection、toggleSortDirection、removeFavorite、hideFavorite（同媒体防重复提交，成功保存可撤销快照并提示结果/失败）、undoLastAction、clearAllFavorites（setFavoriteBatch 批量取消收藏并出 ClearedAll/ClearAllFailed 消息）、consumeMessage 与 factory；收藏页顶栏 FavoritesPlayQueueMenu 支持播放全部/随机播放/导出 M3U/清除全部收藏并写入 PlaybackQueueHandoff
  FavoritesScreen.kt: 收藏聚合页（文案引用 strings_favorites 中英资源；宽屏按 ScreenLayoutPolicy 限宽居中，内边距保留顶部与横向、底部经 FavoritesGroupList bottomInset 进入 contentPadding）；FavoritesRoute 用单一有界 Channel 串行展示操作消息与导出结果消息（离开组合关闭），消息先复制并 consumeMessage 后再展示避免旋转重播，取消收藏与隐藏带「撤销」回调 undoLastAction，清除全部收藏经确认 AppAlertDialog 调用 clearAllFavorites；FavoritesScreen 以 allFavoritesCount 判定空库并作为清除全部确认数量，筛选无结果保留筛选栏与顶栏菜单并显示筛选空态，清空确认弹窗经 rememberSaveable 保存；组装 AppTopBar、paneTitle、加载态、无收藏空态、筛选芯片行、筛选无结果空态（两者带 liveRegion）与分组列表，TV/键盘输入下首次就绪才聚焦空态主按钮或首条收藏（返回不覆盖焦点记忆）
  FavoritesComponents.kt: 收藏筛选芯片行（标签下拉入口复用共享 TagFilterChip 固定行首、行尾菜单使用 AppDropdownMenuItem 统一焦点环、内层 selectableGroup 的全部/视频/音频计数 ChoiceChip、48dp 最小高度）、挂 focusRestorer 的分组 LazyColumn（header/row contentType、底部 contentPadding 叠加 bottomInset、进度条底轨取 MediaOverlayTokens.ProgressTrack）与收藏行（缩略图 + 时长角标 + 进度条 + 两行标题与位置 + 由 isLibraryRoot 判定的位置标签 + 48dp 更多操作菜单收纳取消收藏与隐藏 + WatchStatusBadge 与 MediaTagChips 使用 FlowRow 换行 + 主体 Role.Button；行宽低于约 308dp 或字体倍率 ≥1.3 时操作移至正文下方）
  FavoritesFilterControls.kt: 收藏页排序与播放菜单控件（标签芯片已迁移至共享 TagFilterChip；排序菜单与播放队列菜单全部使用 AppDropdownMenuItem 焦点环，含清除全部收藏并按 libraryCount 在无可见收藏时保留清除入口，Check 高亮、复数 stateDescription，经 returnFocusRequester 关闭后归还触发控件）
  FavoritesPlaylistExporter.kt: 收藏 M3U 导出协调器（rememberFavoritesPlaylistExport：CreateDocument audio/x-mpegurl、缓存可见收藏快照、IO UTF-8 写 buildM3u、favoritePlaylistEntries 纯映射）
（M3U 导出复用 ui.components.M3uPlaylistExportController，仅保留条目映射与结果文案）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
