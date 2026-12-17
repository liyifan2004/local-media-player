module: ui/history/
level: L2
parent: ../CLAUDE.md
members:
  HistoryViewModel.kt: 注入 computationDispatcher（默认 Dispatchers.Default），播放历史/文件夹观察流经 retryTrigger.flatMapLatest + catch 捕获异常转为 HistoryUiState.Error 并支持 retryLoad 重订阅，标签摘要与媒体标签关联流同受 retryTrigger.flatMapLatest 驱动在 retry 时重启，historyBase 与 uiState 派生链经 flowOn(computationDispatcher) 在后台计算，historyBase 单独派生历史条目、索引、记录与统计（仅在历史/文件夹流变化时重算），再与筛选选项和标签上下文合并输出筛选结果；标签删除自动回落 null，清空历史单飞并捕获异常，成功后再重置筛选与撤销快照、失败发清空失败资源消息；removeEntry 按媒体 id 写入 HistoryUndoSlot 并发出携带 undoMediaId 的资源化可撤销消息，undoRemove(mediaId) 只恢复对应快照；hideEntry 按媒体 id 保存隐藏快照并发出携带 undoMediaId 的资源化消息，undoHide(mediaId) 只恢复对应媒体；undoLastAction(mediaId) 按目标媒体 id 分派隐藏或移除撤销并以最近快照兜底；结果/失败消息经 HistoryMessage.LocalizedInfo/LocalizedUndoable 资源化；提供 setFilter、toggleFavorite、markWatched、resetProgress、removeEntry、undoRemove、hideEntry、undoHide、undoLastAction 与 clearHistory；buildEntries 按文件夹 sourcePath 为空且 parentPath 为空写入 isRootLocation；单条操作按媒体 id 防重复提交
  HistoryScreen.kt: 播放历史页（文案引用 strings_history 中英资源；宽屏按 ScreenLayoutPolicy 限宽居中）；Scaffold 设置页面 paneTitle 并显式 contentWindowInsets = WindowInsets.safeDrawing；AppTopBar 返回、标题与清空/导出操作；统计摘要卡片经 AppCardContainer elevated 渲染，在启用筛选时显示「统计基于全部历史记录」说明；HistoryFilterChips 筛选与标签下拉；按本地日期分组并每分钟刷新时间基准；挂 focusRestorer 且底部 contentPadding 叠加 bottomInset 的 LazyColumn 历史行（进度条底轨取 MediaOverlayTokens.ProgressTrack）、行 Role.Button 与两行标题/位置、点击播放、按结构化 isRootLocation 渲染根目录标签、筛选无结果/加载/错误重试/空态（错误态/空历史/筛选无结果容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding），标题说明由 EmptyState 统一播报 polite liveRegion）与经 rememberSaveable 保留的清空确认弹窗；按状态 key 变化（error↔content、filtered-empty↔list）将首焦点挂到主操作/首条历史行，经 onFocusChanged 实际焦点状态判定成功后才记录 lastRequestedKey，失败重试并 moveFocus(Next) 回退，返回页面保留焦点记忆且页面无焦点时回落请求；列表容器经 shouldStackHistoryRowActions 计算行紧凑标志传入行，行内不逐行 BoxWithConstraints
  HistoryEntryActions.kt: 历史行进度快捷操作纯规则（HistoryRowProgressKind FINISHED/IN_PROGRESS/PLAYED；isHistoryFinished/canMarkWatched/canResetProgress/rowProgressKind/rowStateDescription/historyStats 委托 HistoryPolicy；结果提示文案函数）
  HistoryRowMenu.kt: 历史行尾 48dp 更多操作按钮与 AppDropdownMenu/AppDropdownMenuItem（统一焦点环，描述带媒体标题、收藏/取消收藏、标记为已播完/重置进度并移出历史/隐藏此媒体/错误色从历史中移除，48dp 项、禁用态、进度 stateDescription，经 returnFocusRequester 归还触发按钮）
  HistoryDateHeader.kt: 历史日期分组标题行（结构化 HistoryDateLabel 经 formatHistoryDateLabel 与 history_date_* 中英资源渲染，复数条数文案、仅保留 heading 语义、单行省略）
  HistoryFiltering.kt: 历史标签筛选纯规则（effectiveHistoryTagId、filterHistoryByTag、filterHistoryRecords 叠加 HistoryFilter 与 MediaBrowsePolicy 标签规则并保持顺序）
  HistoryFilterControls.kt: 历史筛选控件 HistoryFilterChips（横向滚动，标签下拉复用共享 TagFilterChip，类型 48dp ChoiceChip 单选筛选位于内层 selectableGroup）
  HistoryPlaylistExporter.kt: 历史 M3U 导出协调器（按日期分组展示顺序展平可见历史、CreateDocument audio/x-mpegurl、IO UTF-8 写 buildM3u、导出中防重复）
  HistoryExportAction.kt: 历史顶栏导出按钮与清空按钮组件（48dp FileDownload、stateDescription、独立 Channel Snackbar 队列）
  HistoryMessages.kt: 历史一次性消息模型（Undoable/LocalizedUndoable 携带 undoMediaId 目标）、按媒体 id 保存并可定向消费的 HistoryUndoSlot 快照规则与单一 Snackbar 展示循环
（M3U 导出复用 ui.components.M3uPlaylistExportController，仅保留条目映射与结果文案）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
