module: ui/folder/
level: L2
parent: ../CLAUDE.md
members:
  FolderUiState.kt: 目录页状态模型 FolderUiState（含当前文件夹全部媒体 allItems 供 M3U 匹配、tagsByMediaId 供卡片显示标签、显式 selectionMode 标志支持零选中进入多选、loadFailed 加载失败标志）、FolderMessage（Info/Undoable/Localized，Localized 支持可选复数 quantity）、MediaUndo 与移除提示纯函数
  FolderTitleController.kt: 单选媒体标题编辑控制器（状态含由文件名派生的 defaultTitle、校验、防重复提交、成功清空多选并发送「标题已更新」、失败保留弹窗与错误）
  RenameMediaDialog.kt: 媒体显示标题重命名弹窗经 AppAlertDialog（NONE 保留输入框焦点，首焦点 withFrameNanos 等待后重试一次并 moveFocus(Next) 兜底）；AppOutlinedTextField 输入框 error 语义关联、校验/服务端失败聚焦输入框、支持恢复默认名称、滚动 + imePadding、IME 完成提交、保存中禁用、48dp 按钮
  FolderViewModel.kt: 偏好恢复与持久化；从 SavedStateHandle 恢复/保存目录路径、搜索词、筛选与网格状态支持进程重建；首次载入校验初始相对路径（resolveFolderInitialPath）不存在回落根目录并提示；folderContent 后台按浏览选项/标签上下文计算过滤排序与标签映射，选中集合独立叠加避免点选重算，观察流异常转 loadFailed 并支持 retryLoad；消息经 Channel BUFFERED 交付；批量收藏/隐藏/播完/未播放/移除/撤销经 launchBatch 统一互斥、取消重抛与异常日志；openTitleEditorForMedia 支持单条重命名；toggleFavorite 按 id 去重
  FolderScreen.kt: 目录页顶层编排（FolderUiActions 收敛全部回调含 onRetryLoad、snackbarHost 槽位、collectLatest 消息收集、BackHandler 仅在内部状态存在时启用、顶栏返回只负责层级返回、顶栏附加行经 windowInsetsPadding 消费横向安全区、单条点击播放前把当前可见 uiState.items 顺序写入 PlaybackQueueHandoff（不在可见列表时清空）、顶栏仅队列/搜索且排序视图与多选位于第二行、根路径标题与面包屑使用本地化内部存储名、Scaffold safeDrawing 与列表 imePadding、首次就绪焦点只在请求成功后置 consumed 并带 moveFocus(Next) 回退，多选切换焦点只在 selectionMode 实际变化时请求、TV/键盘门控搜索关闭焦点、标签弹层选择模式下归还操作栏触发焦点、单条入口关闭后 TV/键盘兜底移焦；移除/标记未看确认弹窗状态经 rememberSaveable 保留、激活筛选摘要行、加载失败错误态与重试、滚动记忆、单条长按菜单入口、paneTitle、复数多选标题、空态与筛选空态、确认弹窗、预览）
  FolderMessages.kt: 目录页 Snackbar 消息展示器；showFolderMessage 先关闭当前 Snackbar，再按 FolderMessage 类型展示（Info 短时消息；Undoable 带「撤销」操作、SnackbarDuration.Long，ActionResult.ActionPerformed 时回调 onUndo），导出 UNDO_ACTION_LABEL
  FolderContent.kt: 网格/列表双视图渲染（列表宽屏按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，BoxWithConstraints 可用宽度计算列数、网格 TV 最小瓦片 280dp、contentPadding 叠加 Scaffold innerPadding 的顶部/底部与起止横向安全区支持滚到系统栏后、保留组合挂 focusRestorer 与 scrollKey 滚动恢复、所有项与标题 contentType、多选态禁用子文件夹）；搜索与筛选空态
  FolderSearchBar.kt: 目录内搜索控件；FolderSearchInput（AppOutlinedTextField、触屏下一帧重试聚焦并弹软键盘，TV/键盘 Back/Escape 先释放焦点，持久 label、清除按钮、ImeAction.Search）与 FolderSearchOptionsRow（「包含子文件夹」复用共享 FilterToggleChip 经 toggleable 提供 Switch 角色芯片与复数资源 liveRegion 结果计数）
  FolderMediaItems.kt: 子文件夹网格卡/列表行（enabled 禁用、Role.Button 与打开文件夹标签、内联图标）与媒体网格卡/列表行（combinedClickable Role.Button、非多选态提供可见 48dp 更多操作按钮（保留长按快捷方式，按钮与卡片/行点击为同级节点不嵌套）、操作菜单统一 AppDropdownMenuItem 且关闭后焦点归还触发节点、「添加于」本地化、无描边缩略图、时长角标、MediaOverlayTokens.ProgressTrack 进度条、类型元信息（总时长只保留角标、进度文字仅由 WatchStatusBadge 承担）、仅在已收藏时显示收藏星标（移出整卡、可访问名称带标题）、标签芯片仅展示不嵌套点击、列表行与隐藏媒体行在行宽低于约 308dp 或大字号时操作移至正文下方（RowScope 共享 MediaListRowBody）、观看状态与标签芯片 FlowRow 换行、非多选态长按操作菜单、选中视觉、搜索高亮、标题两行；列表行非名称排序才追加排序依据小字）；子文件夹 ChevronRight RTL 镜像
  FolderControls.kt: 资源化排序文案、PlayQueueMenu（复数状态与导出项文案显示当前可见条数）、筛选芯片行（标签筛选复用共享 TagFilterChip 前置、playable/type selectableGroup、收藏筛选复用共享 FilterToggleChip 经 toggleable 提供 Switch 角色、标签 Button 角色）、菜单项统一 AppDropdownMenuItem、PlayQueueMenu/标签筛选芯片/多选更多菜单关闭后经 returnFocusRequester 归还触发控件、ActiveFiltersSummaryRow、SelectionActionBar（支持外部焦点 requester、liveRegion 播报、收藏/标题/标签/更多菜单/固定移除）、移除与未播放确认弹窗（单正文 liveRegion、复数文案、显式 containerColor）
  FolderTagController.kt: 多选批量打标签状态控制器（三态计算、乐观更新、失败回滚与消息、快速新建关联失败返回 ASSOCIATE_FAILED）；dismiss/reset 取消加载、写入与新建任务
  FolderTagDialog.kt: 单条/批量标签底部弹层（显式关闭与关闭按钮先 sheetState.hide() 播放收起动画再回调 onDismiss）：仅无标签时展示快捷预设（Role.Button、48dp 最小尺寸、两行文案）并标明点击创建，拖拽条取 appColors.controlBorder，标题/预设标题 heading，新建错误经 rememberSaveable 保存错误名，新建输入统一 AppOutlinedTextField 并支持 IME Done 提交、error 语义关联与失败聚焦，imePadding 避让键盘，单一 liveRegion 加载态，标签 LazyColumn contentType、三态标签行（名称允许两行）、初始焦点与 focusRestorer
  FolderPreferences.kt: 目录偏好模型 FolderPreferences（sortField/sortDirection/gridMode）与 FolderPreferencesStore/SharedPreferencesFolderPreferencesStore 及纯 Kotlin FolderPreferencesCodec
  FolderPlaylistExporter.kt: 目录 M3U 导出协调器（rememberFolderPlaylistExport：CreateDocument、条目快照、IO UTF-8、导出中禁用、成功/失败经 FolderMessage 提示）
  FolderPlaylistImporter.kt: M3U 导入协调器（OpenDocument 多 MIME、1MB 上限 UTF-8、isValidM3uDocument 校验 #EXTM3U 头区分无效播放列表与无匹配、matchPlaylistToLibrary 精确 URI 优先 + 文件名/标题兜底匹配并统计文件名命中与未匹配标题摘要、待确认状态经 rememberSaveable 编码保存恢复与提示）
  FolderPlaylistImportDialog.kt: M3U 导入确认弹窗（复数已匹配/未匹配/重复跳过摘要、文件名兜底命中说明、未匹配标题预览与顺序播放说明，取消不播放、开始播放回调，48dp/liveRegion/stateDescription）
  FolderErrorMessages.kt: 可组合错误文案映射（folderAliasErrorMessage/folderTitleErrorMessage/folderTagErrorMessage，含 ASSOCIATE_FAILED 映射）
  FolderAddedDate.kt: 列表「添加于」日期本地化纯规则（时间戳按当前时区分解为年月日，按 folder_list_meta_full_date_format 渲染与历史页一致的本地日期，非正时间戳返回未知）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
