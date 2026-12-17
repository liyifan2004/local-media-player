module: ui/navigation/
level: L2
parent: ../CLAUDE.md
members:
  AppNavHost.kt: ShortcutActions、AppShortcut、Routes（含 KEY_IMPORT_RESULT/KEY_IMPORT_SOURCES）与 AppNavHost，连接各页面与转场；消费快捷方式、外部媒体与深链（无效深链按格式错误/目标失效给出原因与下一步 Toast）；导入完成经 savedStateHandle 回传格式化汇总与来源路径供首页「打开」动作；播放器路由只收集 resumeRewindSeconds 避免其他设置变更重组
  DynamicShortcutUpdater.kt: 动态快捷方式写入薄层（ShortcutManagerCompat 创建最多 3 个 recent 快捷方式，Mutex 与签名缓存节流，空列表清理并保留静态快捷方式，异常不崩溃可重试）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
