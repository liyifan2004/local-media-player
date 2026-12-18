module: recording/
level: L2
parent: ../CLAUDE.md
members:
  ScreenRecordingPolicy.kt: 屏幕录制纯规则（音频编码常量与 shouldRecordAudio、adjustedChronometerStartMs 暂停继续后修正计时起点、foregroundMode 按 API 与音频选择前台服务类型；输出文件名 OneFrame_yyyyMMdd_HHmmss.mp4、uniqueSegmentFileName 同秒分段序号、orientedSize 按 0/90/180/270 旋转定位、非法字符净化/时区/偶数缩放上限 1920 与 MIME/目录/通知常量、MediaStore SDK 阈值、错误结果映射、pendingMediaDisposition 遗留 IS_PENDING 条目处置判定与 remainingPendingUris 幂等剩余集合计算）
  ScreenRecordingState.kt: 屏幕录制全局状态与带单调编号的结果事件 StateFlow（isRecording/result/segmentCount/isSegmented/shareUris，shareUris 为已保存分段 content:// URI），供前台服务与播放器页面共享
  ScreenRecordingDevice.kt: 录屏设备/输出 helper（显示尺寸密度、MediaStore/应用目录输出目标创建提交丢弃、MediaStore 待提交 URI 记录与提交/删除后移除、cleanupStalePendingOutputs 按待清理记录扫描并删除遗留 IS_PENDING 条目且经 remainingPendingUris 仅移除本次已处置 URI 保留并发新增、可重复调用幂等并记录 AppLog、应用启动与录屏服务启动均调用、MediaRecorder 视频可选 MIC AAC 音频配置与失败降级重启，各系统调用异常记录 AppLog 后降级）
  RecordingLibraryImportPolicy.kt: 录屏入库纯规则（RecordingSavedSegment 与 buildPlan 生成 sourcePath=Movies/OneFrame、本地化文件夹名的 PlannedImportFolder，过滤非法 URI/去重保序/标题与元数据映射；encodeSegment/decodeSegment/encodeSegments/decodeSegments 长度前缀编解码供 WorkManager 载荷往返）
  RecordingLibraryImportWorker.kt: WorkManager 一次性后台 Worker，解码分段载荷构建导入计划并调用 MediaRepository.importFolders，记录 ImportSummary 或失败（最多重试 3 次，取消继续重抛）
  RecordingLibraryImporter.kt: 录屏入库调度器（经 app.withAppLocale() 按当前应用语言读取本地化文件夹名构建计划；常规路径以唯一任务名向 WorkManager 排队 RecordingLibraryImportWorker 并配置指数退避，载荷超 7000 字符或入队失败回退进程级 IO 作用域导入，导入结果与失败均记录 AppLog，不阻塞录屏结果与资源释放）
  ScreenRecordingNotifications.kt: 录屏前台通知构建器（ensureRecordingNotificationChannel 按当前应用语言同名创建/更新渠道；通知标题/正文/暂停继续与停止 Action 经 withAppLocale 本地化、含麦克风提示、setUsesChronometer 已录时长计时且暂停时隐藏，刷新失败记录 AppLog）与 areRecordingNotificationsVisible（Android 13+ 运行时权限、通知总开关与渠道重要性判定）
  ScreenRecordingService.kt: MediaProjection 前台服务。attachBaseContext 经 withAppLocale 包装当前应用语言上下文，通知不可见 Toast 用当前语言上下文；按 ScreenRecordingPolicy 选择前台服务类型并校验录音权限，VirtualDisplay + MediaRecorder H264 MP4/MIC AAC 写入 MediaStore（API 29+）或应用专属目录；ACTION_PAUSE/ACTION_RESUME 经 MediaRecorder pause/resume 暂停继续并跨分段保持，继续时修正计时起点不含暂停时长，停止前自动恢复暂停态；旋转/尺寸变化时先在旧段录制中准备新尺寸 MediaRecorder 再收尾切换，新段准备失败保留当前尺寸继续录制；单一串行后台命令队列执行状态机与阻塞 I/O，停止或系统结束投影时发布结果并经 RecordingLibraryImporter 排队导入媒体库
protocol: 变更时更新此头部，然后检查 CLAUDE.md
