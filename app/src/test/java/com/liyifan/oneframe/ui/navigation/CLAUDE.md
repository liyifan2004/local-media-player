module: test/ui/navigation/
level: L2
parent: ../CLAUDE.md
members:
  PlayerNavigationPolicyTest.kt: 导航栈策略与结构门禁（播放页打开目录按 folderId 与路径双匹配回退复用否则替换、播放器目标导航 IGNORE/POP_TO_EXISTING_PLAYER/REPLACE_CURRENT_PLAYER/NAVIGATE_NEW 决策、深链/外部媒体替换播放页按返回栈含 FOLDER 保留目录下层栈的 resolvePlayerNavigationPopUpTo 规则、Folder 深链在播放页时先按 shouldStopPlaybackBeforeFolderDeepLink 停播且 AppNavHost 落盘进度/清睡眠定时/停引擎与前台服务、继续观看快捷方式复用 navigateToPlayerTarget 与 resolveObservedEngineMediaId、AppNavHost 目录-播放器返回栈与 savedStateHandle 路径读取，7 个用例）
  MainActivityIntentPolicyTest.kt: MainActivity 带 savedInstanceState 重建的入口 Intent 指纹策略纯 JVM 测试（已消费旧载荷/空指纹跳过，新分享/深链/快捷方式按指纹不同处理，3 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
