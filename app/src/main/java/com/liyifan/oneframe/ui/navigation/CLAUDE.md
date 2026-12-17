module: ui/navigation/
level: L2
parent: ../CLAUDE.md
members:
  AppNavHost.kt: ShortcutActions、AppShortcut、Routes 与 AppNavHost，连接首页/搜索/历史/收藏/设置/标签/隐藏媒体/关于/导入/目录/播放器页面与转场；消费快捷方式（continue_watching 经历史 latestResumable）、外部媒体（IO 解析 displayName/MIME、本地化回退标题、交接写入与 no_progress 提示）与深链（Player/Folder 导航、无效 Toast）；播放器路由只收集 resumeRewindSeconds（map+distinctUntilChanged）避免其他设置变更重组；导入结果经 savedStateHandle 回传首页
AppNavHost 消费 pendingDeepLink：DeepLinkPolicy 解析 player/folder 目标导航（同路由先 pop 再入，无效 Toast）；接收 PendingExternalMedia：IO 逐项查询 displayName/MIME、经本地化回退标题生成标题并构建外部队列写入 ExternalMediaHandoff 后导航 player/-1（同路由先 pop 再入），并 Toast external_media_no_progress 告知外部媒体为临时播放不保存进度；快捷方式消费新增 CONTINUE_WATCHING：扫描历史经 latestResumable 选未看完条目导航播放器（popUpTo HOME），无记录回首页并 Toast 资源提示。
  DynamicShortcutUpdater.kt: 动态快捷方式写入薄层（ShortcutManagerCompat 创建最多 3 个 recent_{id} 快捷方式指向 oneframe://player/{id}，Mutex 与签名缓存节流，空列表清理动态快捷方式并保留静态快捷方式，异常不崩溃可重试）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
