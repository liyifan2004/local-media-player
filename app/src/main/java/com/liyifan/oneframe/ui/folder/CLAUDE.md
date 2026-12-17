module: ui/folder/
level: L2
parent: ../CLAUDE.md
members:
  FolderUiState.kt: 目录页状态模型 FolderUiState（含当前文件夹全部媒体 allItems 供 M3U 匹配、tagsByMediaId 供卡片显示标签、显式 selectionMode 标志支持零选中进入多选）、FolderMessage（Info/Undoable）、MediaUndo 与移除提示纯函数
  FolderTitleController.kt: 单选媒体标题编辑控制器（状态、校验、防重复提交、成功清空多选并发送「标题已更新」、失败保留弹窗与错误）
  RenameMediaDialog.kt: 媒体显示标题编辑弹窗经 AppAlertDialog（NONE 保留输入框焦点）；输入框 error 语义关联、校验/服务端失败聚焦输入框、IME 完成提交、保存中禁用、48dp 按钮
  FolderViewModel.kt: 偏好恢复与持久化、后台筛选排序与标签映射；标签被删除清除筛选时发送提示消息；toggleFavorite 按媒体 id 去重并在异常时 AppLog 与失败消息；markSelectedWatched 区分全量/部分跳过/全部时长未知；批量收藏/隐藏/观看/移除撤销沿用 batchJob 互斥
  FolderScreen.kt: 目录浏览页顶层编排（多选顶栏、返回键优先级、消息 Snackbar 与撤销、滚动记忆、确认弹窗）；paneTitle 播报，关闭搜索后焦点归还搜索按钮；根空目录提供返回媒体库动作；顶栏 PlayQueueMenu 常驻；筛选行与内容区呈现标签被删/无直属媒体空态
  FolderMessages.kt: 目录页 Snackbar 消息展示器；showFolderMessage 先关闭当前 Snackbar，再按 FolderMessage 类型展示（Info 短时消息；Undoable 带「撤销」操作、SnackbarDuration.Long，ActionResult.ActionPerformed 时回调 onUndo），导出 UNDO_ACTION_LABEL
  FolderContent.kt: 网格/列表双视图渲染（挂 focusRestorer），搜索态与排序元信息传入条目；搜索无结果空态（清除搜索/按需清除筛选）；筛选激活且无直属结果（含仅子文件夹目录）展示无直属媒体说明与清除筛选动作
  FolderSearchBar.kt: 目录内搜索控件；FolderSearchInput 单行 OutlinedTextField（触屏自动聚焦并弹软键盘；TV/键盘输入不自动聚焦/不弹 IME，Back/Escape 先释放输入焦点；持久 label「搜索当前文件夹中的媒体」、前置 Search 图标、placeholder「搜索当前文件夹」、非空时 48dp 清除按钮、ImeAction.Search 收起键盘）与 FolderSearchOptionsRow（「包含子文件夹」ChoiceChip 带 stateDescription 与带 liveRegion 的等宽结果计数文本），只接受状态与回调
  FolderMediaItems.kt: 子文件夹网格卡/列表行与媒体网格卡/列表行的视觉与手势组件，列表行按可选 sortField 展示 FolderListMetaPolicy 元信息小字（防重复副标题、maxLines 1 省略），含缩略图、时长角标、续播进度条、元信息、收藏星标（网格右上、列表尾，48dp 热区与动态描述）、长按多选 combinedClickable 与选中视觉（accent 描边 + Check 圆形标记、selected 语义），媒体标题经 HighlightedText 按可选 highlightQuery（默认空串）高亮命中片段；卡片与列表行显示 WatchStatusBadge（传入 lastPlayedAt，未看/观看中%/已看完）与 MediaTagChips 标签，点击标签区打开单条标签弹层；子文件夹不参与多选
  FolderControls.kt: 资源化排序文案、PlayQueueMenu（PlaylistPlay 图标常驻入口，空媒体时禁用播放全部/随机/导出并保留导入 M3U）、筛选芯片行（全部观看/全部类型区分）、SelectionActionBar（收藏、编辑标题、标签、更多操作菜单内标记已看完/未观看/隐藏、错误色移除；paneTitle/stateDescription）、移除与未观看确认弹窗
  FolderTagController.kt: 多选批量打标签状态控制器（三态计算、乐观更新、失败回滚与消息）；dismiss/reset 取消加载、写入与新建在途任务并重置状态
  FolderTagDialog.kt: 单条/批量标签底部弹层：预设标签缺失时显示「＋ 名称（新建）」，新建输入支持 IME Done 提交、error 语义关联与失败聚焦；加载态带 contentDescription 与 liveRegion；三态标签行、initialFocusGroup 与 focusRestorer
  FolderPreferences.kt: 目录偏好模型 FolderPreferences（sortField/sortDirection/gridMode）与 FolderPreferencesStore/SharedPreferencesFolderPreferencesStore（folder_preferences 键 sort_field/sort_direction/grid_mode，异常 runCatching 回退默认）及纯 Kotlin FolderPreferencesCodec 解析/编码（枚举小写忽略大小写与空白，未知回退默认）
  FolderPlaylistExporter.kt: 目录 M3U 导出协调器（rememberFolderPlaylistExport：CreateDocument、条目快照、IO UTF-8、导出中禁用、成功/失败经 FolderMessage 提示）
  FolderPlaylistImporter.kt: M3U 导入协调器（rememberFolderPlaylistImport：OpenDocument 多 MIME 选择、1MB 上限 UTF-8 读取、parseM3u/matchEntries 匹配 allItems 快照；部分匹配/重复时生成 PendingPlaylistImport 待确认，全部匹配直接写入 PlaybackQueueHandoff 后导航；无匹配/过大/读取失败提示）
  FolderPlaylistImportDialog.kt: M3U 导入确认弹窗（展示已匹配/未匹配/重复跳过摘要与顺序播放说明，取消不播放、开始播放回调，48dp/liveRegion/stateDescription）
  FolderErrorMessages.kt: 可组合错误文案映射（folderAliasErrorMessage/folderTitleErrorMessage/folderTagErrorMessage 按 domain 错误枚举映射 strings_folder/strings_tags 中英资源）
（M3U 导出复用 ui.components.M3uPlaylistExportController，仅保留条目映射与结果文案）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
