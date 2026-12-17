module: recording/
level: L2
parent: ../CLAUDE.md
members:
  ScreenRecordingPolicy.kt: 屏幕录制纯规则（音频编码常量与 shouldRecordAudio、foregroundMode 按 API 与音频选择前台服务类型；输出文件名 OneFrame_yyyyMMdd_HHmmss.mp4、uniqueSegmentFileName 同秒分段序号、orientedSize 按 0/90/180/270 旋转定位、非法字符净化/时区/偶数缩放上限 1920 与 MIME/目录/通知常量、MediaStore SDK 阈值、错误结果映射与 pendingMediaDisposition 遗留 IS_PENDING 条目处置判定）
  ScreenRecordingState.kt: 屏幕录制全局状态与带单调编号的结果事件 StateFlow（isRecording/result/segmentCount/isSegmented），供前台服务与播放器页面共享
  ScreenRecordingDevice.kt: 录屏设备/输出 helper（显示尺寸密度、MediaStore/应用目录输出目标创建提交丢弃、MediaStore 待提交 URI 记录与提交/删除后移除、cleanupStalePendingOutputs 按待清理记录扫描并删除遗留 IS_PENDING 条目、MediaRecorder 视频可选 MIC AAC 音频配置与失败降级重启，各系统调用异常记录 AppLog 后降级）
  RecordingLibraryImportPolicy.kt: 录屏入库纯规则（RecordingSavedSegment 与 buildPlan 生成 sourcePath=Movies/OneFrame、本地化文件夹名的 PlannedImportFolder，过滤非法 URI/去重保序/标题与元数据映射；encodeSegment/decodeSegment/encodeSegments/decodeSegments 长度前缀编解码供 WorkManager 载荷往返）
  RecordingLibraryImportWorker.kt: WorkManager 一次性后台 Worker，解码分段载荷构建导入计划并调用 MediaRepository.importFolders，记录 ImportSummary 或失败（最多重试 3 次，取消继续重抛）
  RecordingLibraryImporter.kt: 录屏入库调度器（读取本地化文件夹名构建计划；常规路径以唯一任务名向 WorkManager 排队 RecordingLibraryImportWorker 并配置指数退避，载荷超 7000 字符或入队失败回退进程级 IO 作用域导入，导入结果与失败均记录 AppLog，不阻塞录屏结果与资源释放）
  ScreenRecordingNotifications.kt: 录屏前台通知构建器（渠道/标题/含麦克风提示/停止 Action，刷新失败记录 AppLog）与 areRecordingNotificationsVisible（Android 13+ 运行时权限、通知总开关与渠道重要性判定）
  ScreenRecordingService.kt: MediaProjection 前台服务（前台通知不可见时 Toast 提示离开播放器后可能无法从通知栏停止录屏；FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION 可选叠加 MICROPHONE、按实际权限校验录音频、通知渠道与停止 Action、VirtualDisplay + MediaRecorder H264 MP4 6Mbps/30fps；onCreate 在后台命令队列首项清理遗留 IS_PENDING 记录；DisplayListener 与 API34 onCapturedContentResize 监听旋转，尺寸变化时停止当前段并保留 MediaProjection 用 resize/setSurface 重绑新 Recorder 自动分段，API 29+ 写入 Movies/OneFrame MediaStore，旧版应用专属目录，异常安全清理与失败删除）；单一串行后台命令队列执行状态机与 MediaRecorder/MediaStore 阻塞 I/O，主线程仅处理 Service 生命周期、前台通知、MediaProjection/VirtualDisplay 调用与 Handler 回调；停止或系统结束投影时发布结果并经 RecordingLibraryImporter 排队导入媒体库
protocol: 变更时更新此头部，然后检查 CLAUDE.md
