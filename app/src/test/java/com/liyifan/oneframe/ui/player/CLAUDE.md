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
  PlayerLifecyclePolicyTest.kt: 播放生命周期与 TV 锁屏纯规则测试（退出清理仅在退出/Activity 结束触发与配置重建豁免、服务端进度落盘准入要求正 mediaId/已知时长/无前台观察者/非无痕、解锁浮层仅触屏非 TalkBack 自动隐藏，3 个用例）
  PlayerViewModelTest.kt: 播放 ViewModel 单测：兄弟队列自然序与循环切集、队列交接消费与回退、外部队列与缺失错误、媒体不存在错误、进度记录与重播/重试起点、随机播放切换、队列移除下标调整与撤销恢复（9 个用例）
  ExternalSubtitleValidationTest.kt: 外挂字幕预检纯规则单测（SRT UTF-8/GB18030/UTF-16 BOM、WebVTT、ASS、TTML、二进制与空样本拒绝、截断尾字节容错 9 个用例）
  SleepTimerPersistenceTest.kt: 睡眠定时持久化纯规则单测（elapsed/wall 截止时间往返换算、过期返回 null、过去截止时间剩余夹取 3 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
