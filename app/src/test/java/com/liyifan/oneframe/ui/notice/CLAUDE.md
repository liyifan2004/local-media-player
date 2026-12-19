module: test/ui/notice/
level: L2
parent: ../CLAUDE.md
members:
  AppNoticeQueuePolicyTest.kt: 纯 JVM 提示队列规则单测（同屏单条与排队顺序、上限 3 淘汰最旧无动作提示、带动作提示永不丢弃与全保护溢出、同 id 去重、动作只认领一次、4000/6000ms 到期与提升计时、关闭指定项，8 个用例）
  AppNoticeHostTest.kt: Robolectric + Compose 提示宿主行为测试（显示文案、关闭按钮关闭、上滑关闭、动作回调触发一次、启动恢复撤销提示并执行撤销，5 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
