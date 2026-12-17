module: ui/tags/
level: L2
parent: ../CLAUDE.md
members:
  TagsViewModel.kt: 观察 MediaRepository 标签摘要（按自然序）并结合 searchQuery 派生 TagsUiState（visibleTags 经 TagPolicy.filterSummaries 过滤、isSearchActive；setSearchQuery/clearSearch），暴露 busy 与单次消息 StateFlow；createTag/renameTag 先经 TagPolicy 校验并返回内联错误，TagWriteResult 映射可读文案，重命名与删除异常写入 Snackbar 消息流并提供 consumeMessage，全部写操作以 busy 防重复提交；mergeTags(sourceId, targetId, targetName, onResult) 先经 TagPolicy.validateMerge 校验再调用 repository.mergeTags，成功发「已合并到「目标」」消息、失败回调可读错误
  TagsScreen.kt: TagsRoute 收集 uiState、busy 与消息并消费 Snackbar；TagsScreen 以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距（内容 Column 应用并 consume innerPadding，空态与搜索无匹配空态可纵向滚动，键盘弹出时标签列表收缩到键盘上方可滚动到全部内容），组装 AppTopBar「标签管理」与标签数副标题、新建输入框（持久 label「新建标签」）与 48dp 新建按钮（内联校验错误与 liveRegion）、标签数大于 0 时的搜索框（自动清除按钮、ImeAction.Search 收起键盘、找到 N 个 liveRegion）与无匹配 EmptyState「未找到匹配的标签」+ 清除搜索、空态 EmptyState「还没有标签」或标签卡片列表（名称、媒体数、48dp 编辑与删除图标按钮）、经 AppAlertDialog 包装的编辑弹窗（输入框持久 label「标签名称」、校验与重名错误，并含 48dp「合并到其他标签…」入口）、MergeTagDialog 合并标签对话框（说明 liveRegion、排除来源自身的单选目标标签列表含媒体数、确认禁用防重复与失败内联提示）、删除确认 AppAlertDialog（说明会从所有媒体移除该标签但不删除媒体，默认聚焦取消；标签列表挂 focusRestorer）与错误色删除按钮（TV/键盘输入下聚焦新建按钮、首个标签行或搜索空态清除按钮）
  TagsFeedback.kt: 标签页错误与消息模型 TagsError/TagsMessage 及其 Composable 资源映射（strings_tags 中英资源）
  TagsComponents.kt: 标签管理页无状态组件；标签搜索无匹配空态、TagRow（标签名/媒体数/48dp 编辑删除入口）与 tagFieldColors（含 label 配色）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
