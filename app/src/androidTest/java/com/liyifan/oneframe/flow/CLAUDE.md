module: androidTest/flow/
level: L2
parent: ../CLAUDE.md
members:
  AppPlayerFlowTest.kt: 端到端播放链路仪器测试（ComponentActivity 宿主 + 内存 Room + 真实 ExoPlayer + 生产 AppNavHost：首页→目录→播放器自动播放→暂停/恢复→返回目录→返回首页→进度落盘，2.0× 大字号冒烟）
  JourneyTestSupport.kt: 端到端旅程共享夹具（内存 Room + 真实 ExoPlayer + 隔离设置偏好 + 临时 WAV 与 /storage 外部文件 URI、依赖装配与清理）
  SystemJourneyTest.kt: 系统入口旅程仪器测试（目录与播放器深链返回首页、搜索快捷方式、空库继续观看快捷方式进入导入（以导入页标题 heading 识别）、无效深链、外部分享音频临时文件进入播放器、未授权导入引导与暂不授权返回）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
