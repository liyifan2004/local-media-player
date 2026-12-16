module: playback/
level: L2
parent: ../CLAUDE.md
members:
  GainAudioProcessor.kt: Media3 BaseAudioProcessor 子类，对 PCM16 采样应用 1x–2x 软件增益与削波保护，非 PCM16 自动旁路
  PlaybackEngine.kt: 应用级唯一 ExoPlayer（自定义 DefaultRenderersFactory + DefaultAudioSink 接入 GainAudioProcessor、媒体音频属性、本地唤醒模式），提供 applyVolumeLevel / prepareAndPlay / stopAndClear 与 LocalPlaybackEngine
  PlaybackService.kt: 前台播放服务（媒体通知：标题、播放/暂停、停止；PARTIAL_WAKE_LOCK 仅在 playWhenReady 时持有），由 PlayerScreen 启动同步并在离开时停止
protocol: 变更时更新此头部，然后检查 CLAUDE.md
