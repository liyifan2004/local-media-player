module: test/quality/
level: L2
parent: ../../../../../../../../CLAUDE.md
members:
  ErrorHandlingGateTest.kt: 错误处理源码门禁（data/playback/update/recording/system/widget/domain/util 禁止 catch (_: Exception) 与空 catch 块，宽泛异常捕获必须记录 AppLog 或重新抛出，全仓 catch (_: Exception) 总数不超过基线 35）
  ProgressFractionGateTest.kt: 进度比例源码门禁（校验首页/历史/收藏/搜索/隐藏六个页面复用统一 progressFraction 且不再内联 progress 除法公式）
  AppLogTest.kt: 统一日志门面测试（d/i/w/e 与 failure 记录级别/标签/消息/异常、DEBUG 开关只抑制 d、测试输出器抛错不外泄、后台导入失败写入 ERROR 日志且保留 Failed 状态）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
