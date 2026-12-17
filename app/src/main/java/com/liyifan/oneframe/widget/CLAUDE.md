module: widget/
level: L2
parent: ../CLAUDE.md
members:
  ContinueWatchingWidgetProvider.kt: 桌面继续观看小组件 AppWidgetProvider（含 48dp 播放/暂停按钮 widget_toggle，内容描述带媒体标题，按实例读取 AppWidgetOptions 在低高度隐藏更新时间并在内容签名未变化时跳过更新；配色经 WidgetThemeStyle 按设置主题动态设置背景 drawable/文字色/进度 tint（API 31+），XML 颜色作为回退；updateAll 600ms 防抖合并；ACTION_TOGGLE_PLAYBACK 需携带私有随机令牌；续播前检查媒体可访问性，失败在字幕区显示 4 秒错误文案；根节点 contentDescription 动态包含标题与进度摘要：按 WidgetPlaybackPolicy 决定 OPEN_APP/PLAY_TARGET/PLAY_CURRENT/PAUSE，显式广播 ACTION_TOGGLE_PLAYBACK 控制 PlaybackEngine 并更新挂件；PLAY_TARGET 经 prepareAndPlay 写入 mediaId=item.id 供 PlaybackService 兜底落盘进度；播放前经 PlaybackService.ensureRunning 拉起服务，后台启动被系统拒绝时以携带媒体 URI 的 ACTION_VIEW 打开 MainActivity 交前台播放器避免无通知后台播放，失败记录 AppLog）；onUpdate 以 goAsync 在共享 SupervisorJob workScope 中运行并以 8 秒 withTimeoutOrNull 保护，主线程直读播放态（无 CountDownLatch），IO 协程读取 MediaRepository.observeHistory() 取最新未看完条目，经 WidgetPolicy 生成标题/进度/时间文案并填充 RemoteViews；有可续播条目时整卡点按经 DynamicShortcutPolicy.deepLinkFor 生成 oneframe://player/{id} 以 ACTION_VIEW 深链直达播放器，空态回退打开 MainActivity，handleToggle 在共享 mainScope 中同样受 8 秒超时保护；查询/渲染/广播异常记录 AppLog 后回退空态，提供 companion updateAll(context) 广播刷新所有实例，MainActivity.onStop/onResume 与 PlaybackEngine 播放状态监听调用它刷新最新播放进度与播放/暂停按钮状态
  WidgetThemeStyle.kt: resolveWidgetThemeStyle(context) 读取 settings 主题与跟随系统/系统深浅解析有效 AppThemeId，映射九套调色板到 widget_background_* drawable、标题/副标题/更新时间/进度色 ARGB；widgetThemeStyle(themeId) 纯映射供 Provider 与测试复用
ContinueWatchingWidgetProvider 文案经 strings_widget 中英资源本地化（进度/未知时长/相对时间/空态与带媒体标题的播放/暂停描述，中文与 WidgetPolicy 输出一致）。
protocol: 变更时更新此头部，然后检查 CLAUDE.md
