module: ui/tags/
level: L2
parent: ../CLAUDE.md
members:
  TagsViewModel.kt: 观察 MediaRepository 标签摘要（按自然序）与媒体标签关联对（合并前快照来源/目标关联），结合 searchQuery 派生 TagsUiState（visibleTags 经 TagPolicy.filterSummaries 过滤、isSearchActive；setSearchQuery/clearSearch），暴露 busy 与单次消息 StateFlow（重命名失败只走回调内联错误，不写 Snackbar 消息）；createTag/renameTag 先经 TagPolicy 校验并返回内联错误，TagWriteResult 映射可读文案，重命名与删除异常写入 Snackbar 消息流并提供 consumeMessage，全部写操作经 launchExclusive 单飞闸门在 finally 复位 busy；mergeTags(sourceId, targetId, targetName, onResult) 先经 TagPolicy.validateMerge 校验再调用 repository.mergeTags，成功发「已合并到「目标」」并保存撤销快照、失败回调可读错误；undoMerge 重建来源标签、恢复来源关联、仅从原本不含目标标签的媒体移除目标关联，成功/失败发 MergeUndone/MergeUndoFailed 消息
  TagsScreen.kt: TagsRoute 收集 uiState、busy 与消息并消费 Snackbar，合并成功消息带「撤销」动作调用 undoMerge；TagsScreen 以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距并按 ScreenLayoutPolicy 宽屏限宽居中，设置页面 paneTitle，组装 AppTopBar「标签管理」与标签数副标题、新建输入框（AppOutlinedTextField、持久 label、IME 完成键提交、实时校验、字数计数 N/24、错误语义关联字段并在写库失败回焦）与 48dp 新建按钮、标签搜索框与命中数 liveRegion、空态或标签卡片列表（items contentType）、经 AppAlertDialog 包装的编辑（重命名）/合并/删除弹窗（编辑弹窗打开时自动聚焦并全选名称、失败后回焦与 error 语义；合并弹窗目标列表可搜索过滤（AppOutlinedTextField）并使用 appRadioButtonColors，编辑与合并弹窗带 imePadding；合并与删除默认聚焦取消；标签列表挂 focusRestorer）
  TagsFeedback.kt: 标签页错误与消息模型 TagsError/TagsMessage（含 Merged/MergeUndone/MergeUndoFailed；改名/创建错误仅走回调内联反馈）及其 Composable 资源映射（strings_tags 中英资源）
  TagsComponents.kt: 标签管理页无状态组件；统一 AppOutlinedTextField 的 TagsSearchField（持久可见标签与可访问名称）、标签搜索无匹配空态、TagRow（标签名/媒体数/48dp 编辑删除入口）与 tagFieldColors（委托主题 appOutlinedTextFieldColors）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
