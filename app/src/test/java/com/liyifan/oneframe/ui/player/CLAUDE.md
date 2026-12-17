module: test/ui/player/
level: L2
parent: ../CLAUDE.md
members:
  PlayerAutoAdvanceControllerTest.kt: 后台自动连播实时状态链式推进、自动连播关闭/定时停止显示结束态、单曲循环重播准备、末项停止 5 个用例
  PlayerHapticsTest.kt: 播放页触觉统一闸门测试（开关过滤与 gatedPlayerHapticFeedback 实时读取最新状态，3 个用例）
  ExternalMediaHandoffTest.kt: 外部媒体交接纯规则测试（负值 id 唯一、isExternalMediaId、单条目兼容构造、消费清空、截断与 startIndex 夹取、空列表处理）
  PlayerNotificationPermissionTest.kt: 通知权限引导纯规则测试（SDK<33/已授权/未询问/已提示/拒绝后不弹/允许条件，6 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
