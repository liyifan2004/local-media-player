module: ui/history/
level: L2
parent: ../CLAUDE.md
members:
  HistoryViewModel.kt: 合并观察播放历史 Flow 与标签摘要/关联对（selectedTagId/tags 状态、setTagFilter/clearTagFilter/clearFilters，标签删除自动回落 null，统计仍基于全量记录；结果/失败消息经 HistoryMessage.LocalizedInfo/LocalizedUndoable 资源化，旧 Info/Undoable 与纯函数常量保留兼容）、导入文件夹与筛选状态；用 HistoryPolicy 生成去重倒序 HistoryEntry 与统计；提供 setFilter、toggleFavorite（同媒体防重复提交，写库失败提示）、markWatched、resetProgress（重置进度并移出历史，同媒体防重复提交）、removeEntry（保存可撤销快照 HistoryUndoSlot）、undoRemove、hideEntry（写 isHidden 隐藏、保存隐藏快照并发带「撤销」消息，同媒体防重复提交）、undoHide（恢复显示）、undoLastAction（有隐藏快照时优先撤销隐藏否则撤销移除）与 clearHistory（清 lastPlayedAt、清空两类撤销快照并重置筛选）
  HistoryScreen.kt: 播放历史页（Compose 文案经 stringResource 引用 strings_history 中英资源；日期标题先 dateLabel 再本地化；位置标签空目录回退「根目录」）；Scaffold 设置页面 paneTitle；AppTopBar（返回 + 「播放历史」+ 有记录时的 48dp 清空/导出按钮）、统计摘要卡片（三块指标：记录总数、已播完数、累计播放时长，大号等宽数字配小标签）、HistoryFilterChips（历史筛选分段与标签下拉）、按本地日期分组与 HistoryDateHeader、挂 focusRestorer 的 LazyColumn 历史行（缩略图 + 进度 + 标题 + 位置 + 中性播放进度文案 + 48dp 收藏星标 + HistoryRowMenu「标记为已播完」「重置进度并移出历史」「隐藏此媒体」「从历史中移除」）、点击播放、筛选无结果 EmptyState、加载态、空态、消息经 showHistoryMessage（撤销回调 undoLastAction）、清空确认 AppAlertDialog（默认聚焦取消并归还焦点）
  HistoryEntryActions.kt: 历史行进度快捷操作纯规则（HistoryRowProgressKind FINISHED/IN_PROGRESS/PLAYED；isHistoryFinished/canMarkWatched/canResetProgress/rowProgressKind/rowStateDescription/historyStats 委托 HistoryPolicy；结果提示文案函数）
  HistoryRowMenu.kt: 历史行尾 48dp 更多操作按钮与 DropdownMenu（菜单与无障碍描述经 stringResource；标记为已播完/重置进度并移出历史/隐藏此媒体/错误色从历史中移除，48dp 项、禁用态、contentDescription 与进度 stateDescription，关闭后焦点归还触发按钮）
  HistoryDateHeader.kt: 历史日期分组标题行（结构化 HistoryDateLabel 经 formatHistoryDateLabel 与 history_date_* 中英资源渲染，条数文案资源化）（日期标签 + N 条等宽数字、heading/paneTitle 语义、单行省略）
  HistoryFiltering.kt: 历史标签筛选纯规则（effectiveHistoryTagId、filterHistoryByTag、filterHistoryRecords 叠加 HistoryFilter 与 MediaBrowsePolicy 标签规则并保持顺序）
  HistoryFilterControls.kt: 历史筛选控件 HistoryFilterChips（48dp ChoiceChip 单选筛选、selectableGroup、标签下拉菜单带 stateDescription 与关闭后焦点归还触发芯片，资源化文案）
  HistoryPlaylistExporter.kt: 历史 M3U 导出协调器（按日期分组展示顺序展平可见历史、CreateDocument audio/x-mpegurl、IO UTF-8 写 buildM3u、导出中防重复）
  HistoryExportAction.kt: 历史顶栏导出按钮与清空按钮组件（48dp FileDownload、stateDescription、独立 Channel Snackbar 队列）
（M3U 导出复用 ui.components.M3uPlaylistExportController，仅保留条目映射与结果文案）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
