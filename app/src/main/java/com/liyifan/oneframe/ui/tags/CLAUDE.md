module: ui/tags/
level: L2
parent: ../CLAUDE.md
members:
  TagsViewModel.kt: 观察 MediaRepository 标签摘要（按自然序）并结合 searchQuery 派生 TagsUiState（visibleTags 经 TagPolicy.filterSummaries 过滤、isSearchActive；setSearchQuery/clearSearch），暴露 busy 与单次消息 StateFlow；createTag/renameTag 先经 TagPolicy 校验并返回内联错误，TagWriteResult 映射可读文案，重命名与删除异常写入 Snackbar 消息流并提供 consumeMessage，全部写操作经 launchExclusive 单飞闸门在 finally 复位 busy；mergeTags(sourceId, targetId, targetName, onResult) 先经 TagPolicy.validateMerge 校验再调用 repository.mergeTags，成功发「已合并到「目标」」消息、失败回调可读错误
  TagsScreen.kt: TagsRoute 收集 uiState、busy 与消息并消费 Snackbar；TagsScreen 以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距并按 ScreenLayoutPolicy 宽屏限宽居中，设置页面 paneTitle，组装 AppTopBar「标签管理」与标签数副标题、新建输入框（持久 label、IME 完成键提交、实时校验、字数计数 N/24、错误语义关联字段并在写库失败回焦）与 48dp 新建按钮、标签搜索框与命中数 liveRegion、空态或标签卡片列表、经 AppAlertDialog 包装的编辑/合并/删除弹窗（编辑弹窗打开时自动聚焦并全选名称、失败后回焦与 error 语义；合并与删除默认聚焦取消；标签列表挂 focusRestorer）
  TagsFeedback.kt: 标签页错误与消息模型 TagsError/TagsMessage 及其 Composable 资源映射（strings_tags 中英资源）
  TagsComponents.kt: 标签管理页无状态组件；带持久可见标签与可访问名称的 TagsSearchField、标签搜索无匹配空态、TagRow（标签名/媒体数/48dp 编辑删除入口）与 tagFieldColors
protocol: 变更时更新此头部，然后检查 CLAUDE.md
