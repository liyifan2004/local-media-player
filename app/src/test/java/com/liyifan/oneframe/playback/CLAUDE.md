module: test/playback/
level: L2
parent: ../../../../../../../../CLAUDE.md
members:
  GainAudioProcessorTest.kt: 软件增益处理器缓冲测试（PCM16/Float 增益放大、1x 原样透传，纯 JVM 不依赖 ExoPlayer）
  PlaybackQueueCommandsTest.kt: MediaSession 队列命令桥测试（未注册安全返回 false、上一首/下一首转发到处理器、只解除匹配处理器）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
