module: util/
level: L2
parent: ../CLAUDE.md
members:
  AppLog.kt: 统一日志门面（AppLog d/i/w/e/failure 与 AppLogLevel、AppLogWriter），标签统一加 OneFrame/ 前缀；DEBUG 构建才输出 d，w/e 始终输出，failure 记录操作名与关键上下文；支持 installWriterForTest 测试注入与 JVM 单测桩安全降级
protocol: 变更时更新此头部，然后检查 CLAUDE.md
