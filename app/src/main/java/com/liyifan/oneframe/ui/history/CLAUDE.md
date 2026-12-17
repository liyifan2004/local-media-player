module: ui/history/
level: L2
parent: ../CLAUDE.md
members:
  HistoryViewModel.kt: 合并观察播放历史 Flow 与标签摘要/关联对（selectedTagId/tags 状态、setTagFilter/clearTagFilter/clearFilters，标签删除自动回落 null，统计仍基于全量记录；（结果/失败消息经 HistoryMessage.LocalizedInfo/LocalizedUndoable 资源化，旧 Info/Undoable 与纯函数常量保留兼容）、导入文件夹、筛选状态与提示消息，用 HistoryPolicy.isEmpty/orderIds 生成去重倒序的全部 HistoryEntry（含文件夹名），用 HistoryPolicy.filter 输出当前筛选列表、用 HistoryPolicy.stats 汇总全部记录统计（总条数/已看完/观看中/收藏/累计观看时长）；提供 setFilter、toggleFavorite（写库失败提示消息）、markWatched（标记已看完写 positionMs=durationMs）、resetProgress（重置进度并移出历史，按 PlaybackProgressResult 提示成功/时长未知/失败，同媒体防重复提交）、removeEntry（经 MediaRepository.removeHistoryEntry 移除单条记录并保存最近一条可撤销快照 HistoryUndoSlot）、hideEntry（经 MediaRepository.setHidden 隐藏媒体并提示标题，隐藏后自动退出历史流）与 undoRemove（恢复时间戳或提示重试），经历史事件 SharedFlow（HistoryMessage.Info/Undoable）输出消息；清空调用 MediaRepository.clearRecentlyPlayed 只清 lastPlayedAt 保留 positionMs、清空撤销快照并重置筛选为全部
  HistoryScreen.kt: 播放历史页（Compose 文案经 stringResource 引用 strings_history 中英资源；日期标题先 dateLabel 再本地化；位置标签空目录回退「根目录」使用 history_location_root 资源）；AppTopBar（返回 + 「播放历史」+ 有记录时的 48dp 清空文本按钮）、统计摘要卡片（总条数/已看完/观看中与累计观看/收藏等宽数字，经 HistoryEntryActions.historyStats 委托 HistoryPolicy）、HistoryFilterChips（HistoryFilterControls.kt）ChoiceChip 横向筛选分段（全部/视频/音频/收藏/未看完 + 标签下拉：全部标签/名称+媒体数/Check 高亮，无标签隐藏）、按本地日期分组（HistoryGroupingPolicy）插入 HistoryDateHeader 日期标题行、LazyColumn 虚拟化历史行（112×63 缩略图 + DurationBadge + PlaybackProgressBar + 标题 + 目录标签 + 已看到/已看完等宽进度文案 + 48dp 收藏星标 + 48dp MoreVert 更多操作按钮：HistoryRowMenu 提供「标记为已看完」（已看完禁用）、「重置观看进度」（无进度且未看完禁用）、「隐藏此媒体」（VisibilityOff）与错误色「从历史中移除」；进度分组与文案由 HistoryEntryActions 委托 HistoryPolicy）、点击播放回调、筛选无结果 EmptyState「查看全部」重置、DelayedLoadingIndicator 加载态、EmptyState「还没有播放记录」与返回媒体库按钮、收藏失败 Snackbar、清空确认 AlertDialog（TV/键盘输入下聚焦空态主按钮或首条历史行）；HistoryMessages.kt 提供 showHistoryMessage（接收 Context 与资源化 actionLabel）（Info 短提示，Undoable 带「撤销」actionLabel 与 SnackbarDuration.Long，ActionPerformed 回调撤销）
  HistoryEntryActions.kt: 历史行进度快捷操作纯规则（HistoryRowProgressKind FINISHED/IN_PROGRESS/PLAYED；isHistoryFinished/canMarkWatched/canResetProgress/rowProgressKind/rowStateDescription/historyStats 委托 HistoryPolicy；结果提示文案函数）
  HistoryRowMenu.kt: 历史行尾 48dp 更多操作按钮与 DropdownMenu（菜单与无障碍描述经 stringResource）（标记已看完/重置观看进度/错误色从历史中移除，48dp 项、禁用态、contentDescription「更多操作」与进度 stateDescription）
  HistoryDateHeader.kt: 历史日期分组标题行（结构化 HistoryDateLabel 经 formatHistoryDateLabel 与 history_date_* 中英资源渲染，条数文案资源化）（日期标签 + N 条等宽数字、heading/paneTitle 语义、单行省略）
  HistoryFiltering.kt: 历史标签筛选纯规则（effectiveHistoryTagId、filterHistoryByTag、filterHistoryRecords 叠加 HistoryFilter 与 MediaBrowsePolicy 标签规则并保持顺序）
  HistoryFilterControls.kt: 历史筛选控件 HistoryFilterChips（48dp ChoiceChip、标签下拉菜单与 stateDescription，资源化文案）
  HistoryPlaylistExporter.kt: 历史 M3U 导出协调器（按日期分组展示顺序展平可见历史、CreateDocument audio/x-mpegurl、IO UTF-8 写 buildM3u、导出中防重复）
  HistoryExportAction.kt: 历史顶栏导出按钮与清空按钮组件（48dp FileDownload、stateDescription、独立 Channel Snackbar 队列）
（M3U 导出复用 ui.components.M3uPlaylistExportController，仅保留条目映射与结果文案）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
