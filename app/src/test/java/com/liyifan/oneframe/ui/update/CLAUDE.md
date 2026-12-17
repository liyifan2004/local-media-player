module: test/ui/update/
level: L2
parent: ../CLAUDE.md
members:
  UpdateErrorMessagesTest.kt: 更新错误映射纯 JVM 测试（结构化 detailKind 优先、空白详情回退 RETRY_LATER、旧中文文案原样保留、27 种错误资源不随 Locale 变化、状态字段写入，6 个用例）
  UpdateCancelDownloadPolicyTest.kt: 取消自动下载源码契约测试（横幅与设置卡均调用 cancelWaitingDownload、不再裸调调度器或 skipCurrentVersion）与 isCancelledDownloadOffer 纯状态判定，2 个用例
protocol: 变更时更新此头部，然后检查 CLAUDE.md
