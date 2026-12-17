module: widget/
level: L2
parent: ../CLAUDE.md
members:
  ContinueWatchingWidgetProvider.kt: 桌面继续观看小组件 AppWidgetProvider（含 48dp 播放/暂停按钮 widget_toggle，配色引用 values/widget_colors.xml 并随系统深色模式切换，根节点 contentDescription 动态包含标题与进度摘要：按 WidgetPlaybackPolicy 决定 OPEN_APP/PLAY_TARGET/PLAY_CURRENT/PAUSE，显式广播 ACTION_TOGGLE_PLAYBACK 控制 PlaybackEngine 并更新挂件；PLAY_TARGET 经 prepareAndPlay 写入 mediaId=item.id 供 PlaybackService 兜底落盘进度；播放前经 PlaybackService.ensureRunning 拉起服务，后台启动被系统拒绝时以携带媒体 URI 的 ACTION_VIEW 打开 MainActivity 交前台播放器避免无通知后台播放，失败记录日志）；onUpdate 用 goAsync 在 IO 协程读取 MediaRepository.observeHistory() 取最新未看完条目，经 WidgetPolicy 生成标题/进度/时间文案并填充 RemoteViews，点按以 PendingIntent 打开 MainActivity，查询/渲染/广播异常记录 AppLog 后回退空态，提供 companion updateAll(context) 广播刷新所有实例，MainActivity.onStop/onResume 与 PlaybackEngine 播放状态监听调用它刷新最新播放进度与播放/暂停按钮状态（PlaybackEngine 侧捕获异常记录 AppLog）
ContinueWatchingWidgetProvider 文案经 strings_widget 中英资源本地化（进度/未知时长/相对时间/空态，中文与 WidgetPolicy 输出一致）。
protocol: 变更时更新此头部，然后检查 CLAUDE.md
