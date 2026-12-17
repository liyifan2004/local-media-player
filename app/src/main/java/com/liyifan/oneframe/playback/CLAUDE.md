module: playback/
level: L2
parent: ../CLAUDE.md
members:
  GainAudioProcessor.kt: Media3 BaseAudioProcessor 子类，对 PCM16 与 PCM Float 采样应用 1x–2x 软件增益并经 VolumeGainPolicy 软限幅平滑压缩（含奇数剩余字节与非有限值保护），其它编码自动旁路
  PlaybackEngine.kt: 应用级唯一 ExoPlayer 引擎（prepareAndPlay 支持 playWhenReady=false 只准备不开播供进程恢复暂停态）。按 URI 切换网络/本地唤醒模式，配置 HTTP 超时/重试与缓冲阈值，接入软限幅 GainAudioProcessor、音频焦点与拔耳机暂停；提供 applyVolumeLevel、prepareAndPlay（写标题/艺术家/可选封面元数据）、外挂字幕 attachExternalSubtitle（suspend：IO 读取并按 SubtitleFilePolicy 校验编码与结构，非 UTF-8 写缓存 UTF-8 副本，MediaItem 附加固定 track id 并强制选中）、clearExternalSubtitle（不重建媒体项，仅切换轨道选择）、clearExternalSubtitleForNextItem、stopAndClear；ExoPlayer audioSessionId 懒绑定 Android Equalizer，按会话/开关/预设/频段签名避免重复写入，会话变化自动重绑；播放状态变化经 400ms 防抖刷新桌面挂件；进度观察者计数协调 PlaybackService 兜底落盘
  PlaybackService.kt: MediaSessionService 子类。绑定应用级 ExoPlayer 的 MediaSession（仅接受可信控制者；onConnect 补充上一首/下一首可用命令，onPlayerCommandRequest 与 onMediaButtonEvent 经 PlaybackQueueCommands 转发队列切集；sessionActivity 为 oneframe://player/{id} 深链并随媒体更新；通知小图标 ic_notification_oneframe；暂停/seek/兜底观察按 PlaybackResumePolicy 落盘，onDestroy 释放 MediaSession 不释放共享 ExoPlayer）；处理画中画 RemoteAction 的播放/暂停与 ±10 秒 seek 动作；companion 提供 isRunning、sync、ensureRunning、stop 与 ACTION_PIP_* 常量；导出 internal 纯规则 shouldServicePersistProgress
  PlaybackQueueCommands.kt: 队列命令桥单例（PlaybackQueueCommandHandler 接口与 register/unregister/goNext/goPrevious/canGoNext/canGoPrevious，未注册安全返回 false），供 MediaSession 回调转发到 PlayerScreen 持有的 PlayerViewModel 队列
protocol: 变更时更新此头部，然后检查 CLAUDE.md
