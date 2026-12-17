module: ui/navigation/
level: L2
parent: ../CLAUDE.md
members:
  AppNavHost.kt: ShortcutActions、AppShortcut、Routes（含 KEY_IMPORT_RESULT/KEY_IMPORT_SOURCES）、PlayerOpenDirectoryAction/resolvePlayerOpenDirectoryAction 与 AppNavHost，连接各页面与转场（进入 EmphasizedDecelerate / 退出 EmphasizedAccelerate）；播放页打开所在目录读取上一目录条目 savedStateHandle 的 folder_current_path，folderId 与路径都匹配才 popBackStack 复用，路径不同或不同文件夹时以 popUpTo(FOLDER){inclusive=true} 连同旧目录与播放页替换为带目标路径的目录路由，上一页不是目录时以 popUpTo(PLAYER){inclusive=true} 用目录替换播放页；目录进入播放页保留目录条目（popUpTo(FOLDER){inclusive=false}）；消费快捷方式、外部媒体与深链（委托同包适配器）；目录与导入路由把 backStackEntry.savedStateHandle 传入 ViewModel 支持进程重建；导入完成经 savedStateHandle 回传格式化汇总与来源路径供首页「打开」动作；经有界 observeRecentHistory(HISTORY_FETCH_LIMIT) 在 IO 映射并 300ms 防抖刷新动态快捷方式；播放器 ViewModel 注入 PlaybackEngine、设置仓库与 SharedPreferencesSleepTimerStorage；播放器路由只收集 resumeRewindSeconds 避免其他设置变更重组；消费播放器深链时仅在播放页打开/服务运行/引擎已观测时安全读取当前引擎媒体 id
  DeepLinkNavigator.kt: 应用内深链导航适配层（openDeepLink、shouldIgnorePlayerDeepLink、PLAYER_ROUTE_PATTERN、deepLinkErrorMessageRes）：解析 DeepLinkPolicy 结果导航播放器、会话播放页或目录路由；当前已在播放页且目标 mediaId 与路由参数或引擎当前媒体一致时忽略导航，返回栈已有播放页且引擎正在播放目标时经 popBackStack 恢复保留队列/随机/循环状态；PlayerSession（oneframe://player/external 外部媒体通知）已在播放页时忽略，返回栈存在播放页时 popBackStack 回栈顶，否则导航到外部队列播放页；无效格式与失效目标映射不同 Toast 文案
  ExternalMediaResolver.kt: 外部媒体意图解析适配层（openIncomingExternalMedia、resolveExternalMediaItems、isGenericMimeType）：过滤受支持 URI、IO 查询 displayName/MIME、过滤通用 MIME 后推断类型、整队列写入一次性交接并重建播放页
  ShortcutNavigator.kt: 快捷方式导航适配层（openContinueWatchingShortcut）：在 Dispatchers.IO 经 repository.getRecentHistory(HISTORY_FETCH_LIMIT) 有界读取历史并映射选取最近未看完目标，再回主线程直达播放器；无记录时在 IO 判定媒体库为空则导航导入页、否则回首页并 Toast
  DynamicShortcutUpdater.kt: 动态快捷方式写入薄层（ShortcutManagerCompat 在 IO 创建最多 3 个 recent 快捷方式，缓存 getMaxShortcutCountPerActivity、Mutex 与签名缓存节流，空列表清理并保留静态快捷方式，异常不崩溃可重试；由 MainActivity.onResume/onStop 与 AppNavHost 有界历史流触发）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
