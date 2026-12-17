module: ui/navigation/
level: L2
parent: ../CLAUDE.md
members:
  AppNavHost.kt: ShortcutActions、AppShortcut、Routes（含 TAGS 标签管理、HIDDEN 隐藏媒体路由）与 AppNavHost，连接首页/搜索/播放历史/收藏聚合页/设置/标签管理/隐藏媒体/关于/导入/目录浏览/播放器十二屏并配置 220ms 进入 / 140ms 退出强 ease-out 转场，消费 pendingShortcut 导航到搜索/导入并回调清空，创建各 ViewModel（播放器工厂从 settingsRepository 读取 resumeRewindSeconds 换算为毫秒传入，标签管理工厂注入 MediaRepository），传递导入结果提示、首页搜索/历史/收藏入口（FAVORITES 路由带返回）、设置到标签管理、隐藏媒体与关于页跳转、搜索结果/历史/收藏点击播放跳转、收藏页返回媒体库及播放器到所在目录的跳转
AppNavHost 消费 pendingDeepLink：DeepLinkPolicy 解析 player/folder 目标导航（同路由先 pop 再入，无效 Toast）；接收 PendingExternalMedia：IO 逐项查询 displayName/MIME、经本地化回退标题生成标题并构建外部队列写入 ExternalMediaHandoff 后导航 player/-1（同路由先 pop 再入），并 Toast external_media_no_progress 告知外部媒体为临时播放不保存进度；快捷方式消费新增 CONTINUE_WATCHING：扫描历史经 latestResumable 选未看完条目导航播放器（popUpTo HOME），无记录回首页并 Toast 资源提示。
  DynamicShortcutUpdater.kt: 动态快捷方式写入薄层（ShortcutManagerCompat 创建最多 3 个 recent_{id} 快捷方式指向 oneframe://player/{id}，Mutex 与签名缓存节流，空列表清理动态快捷方式并保留静态快捷方式，异常不崩溃可重试）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
