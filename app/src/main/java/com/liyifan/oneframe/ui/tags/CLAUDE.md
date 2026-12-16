module: ui/tags/
level: L2
parent: ../CLAUDE.md
members:
  TagsViewModel.kt: 观察 MediaRepository 标签摘要（按自然序）并暴露 busy 与单次消息 StateFlow；createTag/renameTag 先经 TagPolicy 校验并返回内联错误，TagWriteResult 映射可读文案，重命名与删除异常写入 Snackbar 消息流并提供 consumeMessage，全部写操作以 busy 防重复提交
  TagsScreen.kt: TagsRoute 收集标签、busy 与消息并消费 Snackbar；TagsScreen 组装 AppTopBar「标签管理」与标签数副标题、新建输入框与 48dp 新建按钮（内联校验错误与 liveRegion）、空态 EmptyState「还没有标签」或标签卡片列表（名称、媒体数、48dp 编辑与删除图标按钮）、编辑 AlertDialog（输入新名称、校验与重名错误）、删除确认 AlertDialog（说明会从所有媒体移除该标签但不删除媒体）与错误色删除按钮
protocol: 变更时更新此头部，然后检查 CLAUDE.md
