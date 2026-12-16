module: recording/
level: L2
parent: ../CLAUDE.md
members:
  ScreenRecordingPolicy.kt: 屏幕录制纯规则（输出文件名 OneFrame_yyyyMMdd_HHmmss.mp4、非法字符净化/时区/偶数缩放尺寸上限 1920 与 MIME/目录/通知常量、MediaStore SDK 阈值与错误结果映射）
  ScreenRecordingState.kt: 屏幕录制全局状态与带单调编号的结果事件 StateFlow（isRecording/result），供前台服务与播放器页面共享
  ScreenRecordingService.kt: MediaProjection 前台服务（FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION、通知渠道与停止 Action、VirtualDisplay + MediaRecorder H264 MP4 6Mbps/30fps，API 29+ 写入 Movies/OneFrame MediaStore，旧版应用专属目录，异常安全清理与失败删除）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
