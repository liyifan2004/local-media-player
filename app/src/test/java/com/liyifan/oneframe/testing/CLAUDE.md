module: test/testing/
level: L2
parent: ../../../../../../CLAUDE.md
members:
  MainDispatcherRule.kt: JUnit TestWatcher 规则，测试前 setMain 为测试调度器（默认 StandardTestDispatcher）并在结束后 resetMain
  FakeMediaStorage.kt: 内存 Fake DAO（FakeImportedFolderDao/FakeMediaItemDao/FakeTagDao）与 makeMediaItem 工厂，支持失败注入与 Flow 推送，供 ViewModel 单测构造真实 MediaRepository
protocol: 变更时更新此头部，然后检查 CLAUDE.md
