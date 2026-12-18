module: test/testing/
level: L2
parent: ../../../../../../CLAUDE.md
members:
  MainDispatcherRule.kt: JUnit TestWatcher 规则，测试前 setMain 为测试调度器（默认 StandardTestDispatcher）并在结束后 resetMain
  FakeMediaStorage.kt: 内存 Fake DAO（FakeImportedFolderDao/FakeMediaItemDao/FakeTagDao）与 makeMediaItem 工厂，支持失败注入（含 insertAllFailureUri）与 Flow 推送，FakeMediaItemDao 对齐 DAO 契约在观察流排除隐藏条目并提供 observeRecentHistory、getRecentHistory 与含隐藏条目的 getHistoryIncludingHidden、searchIdsByPattern、searchIdsByFts（按 MATCH 表达式词元做前缀交集，支持 ftsSearchFailure 注入并统计 ftsSearchCalls/likeSearchCalls）、observeHiddenCount、observeVisibleTotals、observeVisibleFolderSummaries 聚合投影，FakeImportedFolderDao.runImportTransaction 失败或取消时回滚文件夹与媒体条目快照，供 ViewModel 单测构造真实 MediaRepository
  KotlinSourceScanner.kt: 门禁测试共用词法扫描器（resolveMainJavaDir/kotlinSources/relativePath、保留行号注释剥离 stripComments、注释与字符串遮蔽 maskNonCode、跳过声明的 callBlocks 与 trailingLambdaBlocks、contentDescription 非空与 semantics 块判定、顶层命名参数检测）
  KotlinSourceScannerTest.kt: 扫描器正反例自测（行注释/嵌套块注释/字符串保留、遮蔽长度与括号、字符串内括号与尾随 lambda 调用块、空描述/null/空白字符串判定、semantics 块与顶层命名参数）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
