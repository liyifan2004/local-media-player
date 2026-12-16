module: domain/
level: L2
parent: ../CLAUDE.md
members:
  MediaType.kt: 媒体类型枚举 VIDEO / AUDIO，由 Room 的 MediaTypeConverter 存为字符串
  MediaCandidate.kt: MediaStore 扫描结果纯值对象 MediaCandidate 与导入汇总 ImportSummary
  NaturalOrder.kt: 文件名/目录名自然排序比较器（数字段按数值、大小写不敏感），被导入树、目录浏览、续播与播放队列共用
  PlaybackResumePolicy.kt: 续播起点与进度落盘规则（距片尾 3 秒内归零）
  MediaFolderTree.kt: 系统文件夹树 ImportFolderTreeNode 构建、查找、面包屑、勾选归一化与导入计划 PlannedImportFolder 生成
  RelativeFolderTree.kt: 导入文件夹内部相对目录索引，按 parentPaths 计算当前目录直接子文件夹、递归媒体数与子文件夹数
  ContinueWatchingPolicy.kt: 首页继续观看建议规则（最近未看完继续 / 已看完给出下一个 / 看完最后一集回退到最近未看完）
  PlayerControlMath.kt: 播放器手势数学规则（横向滑动 seek 目标、纵向滑动亮度与音量档位换算与边界夹取）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
