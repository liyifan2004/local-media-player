module: androidTest/ui/player/
level: L2
parent: ../CLAUDE.md
members:
  PlayerSheetsTest.kt: 倍速弹层（预设/步进/恢复/关闭）、音量弹层（预设/软件增益提示/关闭）、定时弹层（选中/关闭定时）、播放队列弹层（当前项/循环模式/含标题移除名称/撤销移除按可见文本可访问，副标题数量经 plurals）、逐帧按钮视频显示音频隐藏与播放器顶栏两行元数据（标题 + 完整相对路径，不单列文件名/目录行）仪器测试
  PlayerFeedbackTest.kt: 长按手势与 LongPressSpeedBanner/PlayerHudPill 集成仪器测试（长按提示条、松手恢复 HUD）
  PlayerAudioLayoutTest.kt: ComponentActivity 宿主下 AudioPlayerLayout 竖屏整体顺序与居中、横屏左右分布、隐藏控制层插槽移除仪器测试
  PlaybackQueueHandoffInstrumentedTest.kt: 整目录混合队列交接仪器测试（handoff 顺序与起始索引、跨音视频切换、一次性消费回退兄弟队列、缺失 id 跳过与当前项回退）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
