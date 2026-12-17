module: playback/
level: L2
parent: ../CLAUDE.md
members:
  GainAudioProcessor.kt: Media3 BaseAudioProcessor 子类，对 PCM16 与 PCM Float 采样应用 1x–2x 软件增益与削波保护（含奇数剩余字节与非有限值保护），其它编码自动旁路
  PlaybackEngine.kt: 应用级唯一 ExoPlayer（新增 clearExternalSubtitleForNextItem 仅清空下一条待附加字幕配置）（自定义 DefaultRenderersFactory + DefaultAudioSink 接入 GainAudioProcessor、媒体音频属性、本地唤醒模式与拔耳机自动暂停），提供 applyVolumeLevel / prepareAndPlay(uri, startPositionMs, speed, title, displayTitle) / attachExternalSubtitle / clearExternalSubtitle / stopAndClear 与 LocalPlaybackEngine；prepareAndPlay 将标题写入 MediaItem MediaMetadata 供系统媒体通知展示；外挂字幕以 MediaItem.SubtitleConfiguration（DEFAULT 选择标志）附加并在原位重建当前媒体项，保留播放位置与 playWhenReady 且启用文本轨道；按 ExoPlayer audioSessionId 懒创建 Android Equalizer（ensureEqualizer 处理 session 为 0、session 变化重建与设备不支持静默降级），提供 restoreEqualizerState（会话未就绪时保存期望状态并静默降级，会话就绪后绑定）/ setEqualizerEnabled / applyEqualizerPreset(preset, customBands) / applyEqualizerBandValues（自定义 5 段值归一化、同步归属预设、按设备段数映射并夹取毫贝范围）/ isEqualizerEnabled / currentEqualizerPreset / currentEqualizerBandValues / isEqualizerAvailable / equalizerBandCount / equalizerBandRange / releaseEqualizer，stopAndClear 关闭并释放均衡器并重置会话状态，prepareAndPlay 在已开启时尝试重绑；Player.Listener 在播放状态/媒体切换时刷新桌面小组件按钮
  PlaybackService.kt: MediaSessionService 子类，持有绑定应用级 ExoPlayer 的 MediaSession（sessionActivity 指向 MainActivity，媒体通知小图标 ic_notification_oneframe，系统自动管理媒体通知/锁屏/媒体中心控制与前台状态）；onDestroy 只释放 MediaSession 不释放共享 ExoPlayer；companion sync(context, title) 启动服务、stop(context) 停止服务，启动与停止异常均降级不崩溃
protocol: 变更时更新此头部，然后检查 CLAUDE.md
