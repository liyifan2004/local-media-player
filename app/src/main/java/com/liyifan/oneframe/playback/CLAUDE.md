module: playback/
level: L2
parent: ../CLAUDE.md
members:
  GainAudioProcessor.kt: Media3 BaseAudioProcessor 子类，对 PCM16 与 PCM Float 采样应用 1x–2x 软件增益与削波保护（含奇数剩余字节与非有限值保护），其它编码自动旁路
  PlaybackEngine.kt: 应用级唯一 ExoPlayer（自定义 DefaultRenderersFactory + DefaultAudioSink 接入 GainAudioProcessor、媒体音频属性、本地唤醒模式），提供 applyVolumeLevel / prepareAndPlay / attachExternalSubtitle / clearExternalSubtitle / stopAndClear 与 LocalPlaybackEngine；外挂字幕以 MediaItem.SubtitleConfiguration（DEFAULT 选择标志）附加并在原位重建当前媒体项，保留播放位置与 playWhenReady 且启用文本轨道
  PlaybackService.kt: 前台播放服务（媒体通知使用单色小图标 ic_notification_oneframe：标题、播放/暂停、停止，FOREGROUND_SERVICE_IMMEDIATE；PARTIAL_WAKE_LOCK 仅在 playWhenReady 时持有），由 PlayerScreen 启动同步并在离开时停止；前台启动与 startForeground 异常均降级不崩溃
protocol: 变更时更新此头部，然后检查 CLAUDE.md
