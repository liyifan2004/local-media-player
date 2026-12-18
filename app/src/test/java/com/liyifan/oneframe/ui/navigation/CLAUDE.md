module: test/ui/navigation/
level: L2
parent: ../CLAUDE.md
members:
  PlayerNavigationPolicyTest.kt: 导航栈策略与结构门禁（播放页打开目录按 folderId 与路径双匹配回退复用否则替换、播放器目标导航 IGNORE/POP_TO_EXISTING_PLAYER/REPLACE_CURRENT_PLAYER/NAVIGATE_NEW 决策、深链/外部媒体替换播放页按返回栈含 FOLDER 保留目录下层栈的 resolvePlayerNavigationPopUpTo 规则、Folder 深链在播放页时先按 shouldStopPlaybackBeforeFolderDeepLink 停播且 AppNavHost 落盘进度/清睡眠定时/停引擎与前台服务、继续观看快捷方式复用 navigateToPlayerTarget 与 resolveObservedEngineMediaId、AppNavHost 目录-播放器返回栈与 savedStateHandle 路径读取，7 个用例）
  MainActivityIntentPolicyTest.kt: MainActivity 带 savedInstanceState 重建的入口 Intent 指纹策略纯 JVM 测试（已消费旧载荷/空指纹跳过，新分享/深链/快捷方式按指纹不同处理，3 个用例）
  ImportCompletionPolicyTest.kt: 导入完成返回首页纯规则与 AppNavHost 结构门禁（来自首页复用上一首页条目 popBackStack，来自快捷方式等非首页路径 popBackStack 到 HOME 或导航首页并把汇总/来源写入首页 savedStateHandle，2 个用例）
  MainActivityNavigationBarPolicyTest.kt: API 26 浅色主题导航栏深色半透明 scrim 兼容策略纯规则与 MainActivity 分别应用状态栏/导航栏样式结构门禁（2 个用例）
  MainActivitySavedPayloadPolicyTest.kt: SavedState 待消费外部媒体/深链载荷与指纹限长限额纯 JVM 测试（URI 数量/单条/总字符上限、深链 raw 上限、SHA-256 指纹收敛、恢复过滤非法与超限载荷、MainActivity 保存恢复入口使用纯策略，4 个用例）
  MainActivityRepositoryWarmupTest.kt: MainActivity 仓库预热源码门禁（AppContainer 保持 repository 懒初始化并暴露 warmUpRepository/isRepositoryWarmedUp、MainActivity 在 onCreate 经进程 IO 作用域预热并在组合前等待完成、缓存重建守卫与不主线程读 SharedPreferences，2 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
