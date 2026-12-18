module: test/recording/
level: L2
parent: ../../../../../../../../CLAUDE.md
members:
  ScreenRecordingPolicyTest.kt: 屏幕录制文件名/时区/净化/偶数缩放/旋转尺寸与分段文件名/常量/SDK 阈值、暂停继续计时起点修正、错误映射与遗留 IS_PENDING 条目处置判定测试
  RecordingLibraryImportPolicyTest.kt: 录屏入库纯规则测试（sourcePath 归一化、多分段保序去重、标题回退、元数据负值夹取、非法 URI 过滤、文件夹名回退与分段载荷长度前缀编解码往返/坏数据过滤）
  ScreenRecordingStateTest.kt: 录屏状态总线纯 JVM 单测（publishOutcome 递增编号并推导分段标记与 shareUris 透传、显式 isSegmented 覆盖与 isRecording 状态流切换，2 个用例）
  RecordingPendingCleanupTest.kt: 录屏遗留 IS_PENDING 启动清理测试（remainingPendingUris 仅移除已处置条目且幂等、保留并发新增 URI、应用启动后台 IO 调用 ScreenRecordingDevice.cleanupStalePendingOutputs 与异常 AppLog 源码门禁）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
