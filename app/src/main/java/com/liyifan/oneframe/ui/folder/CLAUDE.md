module: ui/folder/
level: L2
parent: ../CLAUDE.md
members:
  FolderUiState.kt: 目录页状态模型 FolderUiState（含当前文件夹全部媒体 allItems 供 M3U 匹配、tagsByMediaId 供卡片显示标签、显式 selectionMode 标志支持零选中进入多选）、FolderMessage（Info/Undoable/Localized）、MediaUndo 与移除提示纯函数
  FolderTitleController.kt: 单选媒体标题编辑控制器（状态、校验、防重复提交、成功清空多选并发送「标题已更新」、失败保留弹窗与错误）
  RenameMediaDialog.kt: 媒体显示标题重命名弹窗经 AppAlertDialog（NONE 保留输入框焦点）；输入框 error 语义关联、校验/服务端失败聚焦输入框、IME 完成提交、保存中禁用、48dp 按钮
  FolderViewModel.kt: 偏好恢复与持久化；folderContent 后台按浏览选项/标签上下文计算过滤排序与标签映射，选中集合独立叠加避免点选重算；消息经 Channel BUFFERED 交付；批量收藏/隐藏/播完/未播放/移除/撤销经 launchBatch 统一互斥、取消重抛与异常日志；openTitleEditorForMedia 支持单条重命名；toggleFavorite 按 id 去重
  FolderScreen.kt: 目录页顶层编排（FolderUiActions 收敛全部回调、snackbarHost 槽位、collectLatest 消息收集、BackHandler 仅在内部状态存在时启用、滚动记忆按 scrollKey 保存恢复且不重建列表、单条长按菜单入口、paneTitle、空态与筛选空态、删除/未播放确认弹窗、预览）
  FolderMessages.kt: 目录页 Snackbar 消息展示器；showFolderMessage 先关闭当前 Snackbar，再按 FolderMessage 类型展示（Info 短时消息；Undoable 带「撤销」操作、SnackbarDuration.Long，ActionResult.ActionPerformed 时回调 onUndo），导出 UNDO_ACTION_LABEL
  FolderContent.kt: 网格/列表双视图渲染（保留组合挂 focusRestorer 与 scrollKey 滚动恢复、网格 TV 最小瓦片 280dp、folder/media contentType、多选态禁用子文件夹）；搜索与筛选空态
  FolderSearchBar.kt: 目录内搜索控件；FolderSearchInput（触屏下一帧重试聚焦并弹软键盘，TV/键盘 Back/Escape 先释放焦点，持久 label、清除按钮、ImeAction.Search）与 FolderSearchOptionsRow（「包含子文件夹」Checkbox 角色芯片与复数资源 liveRegion 结果计数）
  FolderMediaItems.kt: 子文件夹网格卡/列表行（enabled 禁用、Role.Button 与打开文件夹标签、内联图标）与媒体网格卡/列表行（无描边缩略图、时长角标、进度条、收藏星标、非多选态长按操作菜单：重命名标题/编辑标签/收藏/进入多选、选中视觉、搜索高亮、标签芯片；列表行非名称排序才追加排序依据小字）；子文件夹 ChevronRight RTL 镜像
  FolderControls.kt: 资源化排序文案、PlayQueueMenu（导出项显示当前可见条数）、筛选芯片行（playable/type selectableGroup、收藏 Checkbox 角色、标签 Button 角色）、SelectionActionBar（收藏、编辑标题、标签、更多菜单内已播完/未播放/隐藏、滚动区外固定错误色移除）、移除与未播放确认弹窗
  FolderTagController.kt: 多选批量打标签状态控制器（三态计算、乐观更新、失败回滚与消息、快速新建关联失败返回 ASSOCIATE_FAILED）；dismiss/reset 取消加载、写入与新建任务
  FolderTagDialog.kt: 单条/批量标签底部弹层：仅无标签时展示快捷预设并标明点击创建，新建输入支持 IME Done 提交、error 语义关联与失败聚焦，imePadding 避让键盘，AppSpinner 加载态，三态标签行、初始焦点与 focusRestorer
  FolderPreferences.kt: 目录偏好模型 FolderPreferences（sortField/sortDirection/gridMode）与 FolderPreferencesStore/SharedPreferencesFolderPreferencesStore 及纯 Kotlin FolderPreferencesCodec
  FolderPlaylistExporter.kt: 目录 M3U 导出协调器（rememberFolderPlaylistExport：CreateDocument、条目快照、IO UTF-8、导出中禁用、成功/失败经 FolderMessage 提示）
  FolderPlaylistImporter.kt: M3U 导入协调器（OpenDocument 多 MIME、1MB 上限 UTF-8、isValidM3uDocument 校验 #EXTM3U 头区分无效播放列表与无匹配、matchPlaylistToLibrary、待确认状态与提示）
  FolderPlaylistImportDialog.kt: M3U 导入确认弹窗（已匹配/未匹配/重复跳过摘要与顺序播放说明，取消不播放、开始播放回调，48dp/liveRegion/stateDescription）
  FolderErrorMessages.kt: 可组合错误文案映射（folderAliasErrorMessage/folderTitleErrorMessage/folderTagErrorMessage，含 ASSOCIATE_FAILED 映射）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
