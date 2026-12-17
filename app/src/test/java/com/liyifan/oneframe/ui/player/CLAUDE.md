module: test/ui/player/
level: L2
parent: ../CLAUDE.md
members:
  PlayerAutoAdvanceControllerTest.kt: 后台自动连播实时状态链式推进、自动连播关闭/定时停止显示结束态、单曲循环重播准备、末项停止 5 个用例
  PlayerHapticsTest.kt: 播放页触觉统一闸门测试（开关过滤与 gatedPlayerHapticFeedback 实时读取最新状态，3 个用例）
  ExternalMediaHandoffTest.kt: 外部媒体交接纯规则测试（负值 id 唯一、isExternalMediaId、单条目兼容构造、消费清空、截断与 startIndex 夹取、空列表处理）
  PlayerNotificationPermissionTest.kt: 通知权限引导纯规则测试（SDK<33/已授权/未询问/已提示/拒绝后不弹/允许条件，6 个用例）
  SeekPreviewDiskCacheTest.kt: seek_previews 磁盘缓存策略测试（目录统计、字节/文件数上限最旧淘汰、空子目录清理、clear 结果与写入裁剪节流，8 个用例）
  PlayerOverlayContrastTest.kt: 播放器顶栏/底栏/常驻标题遮罩 token 对比度门禁测试（白/中灰/黑帧合成白字 ≥4.5:1、顶栏与常驻标题 ≥0.65、底部工具区 ≥0.75，2 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
