module: widget/
level: L2
parent: ../CLAUDE.md
members:
  ContinueWatchingWidgetProvider.kt: 桌面继续观看小组件 AppWidgetProvider；onUpdate 用 goAsync 在 IO 协程读取 MediaRepository.observeHistory() 取最新未看完条目，经 WidgetPolicy 生成标题/进度/时间文案并填充 RemoteViews，点按以 PendingIntent 打开 MainActivity，查询或渲染失败回退空态，提供 companion updateAll(context) 广播刷新所有实例
protocol: 变更时更新此头部，然后检查 CLAUDE.md
