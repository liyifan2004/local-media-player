module: ui/tags/
level: L2
parent: ../CLAUDE.md
members:
  TagsViewModel.kt: 观察 MediaRepository 标签摘要（按自然序）与媒体标签关联对（合并前快照来源/目标关联），结合 searchQuery 派生 TagsUiState（visibleTags 经 TagPolicy.filterSummaries 过滤、isSearchActive；setSearchQuery/clearSearch），暴露 busy 与单次消息 StateFlow（重命名失败只走回调内联错误，不写 Snackbar 消息）；createTag/renameTag 先经 TagPolicy 校验并返回内联错误，TagWriteResult 映射可读文案，重命名与删除异常写入 Snackbar 消息流并提供 consumeMessage，全部写操作经 launchExclusive 单飞闸门在 finally 复位 busy；mergeTags(sourceId, targetId, targetName, onResult) 先经 TagPolicy.validateMerge 校验再调用 repository.mergeTags，成功发「已合并到「目标」」并保存撤销快照、失败回调可读错误；undoMerge 重建来源标签、恢复来源关联、仅从原本不含目标标签的媒体移除目标关联，成功/失败发 MergeUndone/MergeUndoFailed 消息
  TagsScreen.kt: TagsRoute 先复制并消费消息后在独立作用域展示 Snackbar（旋转不重播），合并成功带「撤销」调用 undoMerge；TagsScreen 以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距并按 ScreenLayoutPolicy 宽屏限宽居中，设置页面 paneTitle，AppTopBar 副标题为复数标签数，新建输入框（AppOutlinedTextField、errorMessage = createErrorText 作为唯一错误展示、持久 label、IME 完成键提交、实时校验、字数计数 N/24、写库失败回焦，创建成功焦点回输入框）与顶对齐 56dp 新建按钮（Row Alignment.Top 使按钮与输入框轮廓顶部对齐且不挤压输入）、标签搜索框与复数命中数 liveRegion、空态（首次进入聚焦新建输入框）或标签卡片列表、经 AppAlertDialog 包装的编辑/合并/删除弹窗（目标按标签 id 经 rememberSaveable 保存，标题 heading 且不重复 liveRegion，编辑弹窗统一 AppOutlinedTextField、输入经 rememberSaveable 保留、打开聚焦、失败经 errorMessage 关联并回焦，合并弹窗可搜索过滤、合并目标行名称允许两行并用 appRadioButtonColors，带 imePadding；合并与删除默认聚焦取消；标签列表挂 focusRestorer）
  TagsFeedback.kt: 标签页错误与消息模型 TagsError/TagsMessage（含 Merged/MergeUndone/MergeUndoFailed；改名/创建错误仅走回调内联反馈）及其 Composable 资源映射（strings_tags 中英资源）
  TagsComponents.kt: 标签管理页无状态组件；统一 AppOutlinedTextField 的 TagsSearchField（持久可见标签与可访问名称，清除/提交后保持输入框焦点）、带 liveRegion 的标签搜索无匹配空态、TagRow（经 AppCardContainer 渲染、两行标签名/复数媒体数/48dp 编辑删除入口）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
