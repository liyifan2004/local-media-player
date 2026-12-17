module: oneframe/（应用源码根）
level: L2
parent: ../../../../../../../CLAUDE.md
members:
  AppContainer.kt: AppDependencies（MediaRepository 注入 mediaResumeStateDao） 接口（repository、thumbnailStore、settingsRepository、playbackEngine）与手动依赖注入容器 AppContainer，全部重型依赖（Room 数据库、ThumbnailStore、SubtitleAssociationStore、LyricsAssociationStore、MediaRepository、AppSettingsRepository、PlaybackEngine、UpdateManager 单例）按首次访问 by lazy 线程安全初始化，仅急切持有进度写入与后台导入用的应用级协程作用域；MediaRepository 注入缩略图与外挂字幕/歌词存储用于移除清理、TagDao 提供标签持久化、ContentResolverMediaAccessChecker 供失效媒体扫描
  OneFrameApplication.kt: Application 子类，onCreate 仅创建唯一 AppContainer，把经 ScreenRecordingDevice.cleanupStalePendingOutputs 幂等清理启动遗留 IS_PENDING 录屏条目、应用持久化桌面图标样式（经后台读取设置）与向 WorkManager 注册周期更新检查提交到后台 IO 协程各执行一次，失败记录 AppLog 不崩溃
  MainActivity.kt: 唯一 Activity，不声明 configChanges，配置变化走系统标准重建；浅色主题在 API 26 导航栏改用 60% 黑半透明 scrim 深色样式兼容白图标，API 27+ 保持透明浅色；SavedState 待消费外部媒体/深链载荷与指纹经纯策略限长限额（超限丢 payload 或 SHA-256 指纹收敛，恢复时安全过滤）防 Binder 超限崩溃；onCreate 安装 SplashScreen 并以 keepOnScreenCondition 保活等待 IO 协程经 container.settingsRepository 与 StartupThemePolicy 异步预读启动主题（不阻塞主线程），预读完成后先校验 isDestroyed 再应用启动主题样式、系统栏明暗与窗口底色并释放 Splash，PiP 参数与主题内容在预读完成后才访问设置仓库；启用 edge-to-edge（根 Box 收集 PipModeState.isInPip 并仅在非 PiP 时挂载 UpdateStatusBannerHost 与 UpdatePromptHost），根 Box 铺设当前主题 background 防透明黑屏，装配主题（传入设置中的 fontScale 字体倍率即时生效）、通过 LocalPlaybackEngineProvider 惰性提供应用级播放引擎（冷启动不构造 ExoPlayer）、AppNavHost、更新 CompositionLocal、前台更新检查/续装生命周期与更新提示弹窗；按主题 isLight 同步系统栏图标明暗与窗口底色；重写 onPictureInPictureModeChanged 把 PiP 进出状态写入 PipModeState；重写 onUserLeaveHint 先校验 FEATURE_PICTURE_IN_PICTURE 且非 TV 再经 AutoPipPolicy 在开启自动画中画且视频播放中按 PipModeState 宽高比进入 PiP（runCatching 防崩溃），MainActivity 收集 PipModeState.appInitiatedActivityLaunchMarked StateFlow 在抑制标记变化时刷新 PiP 参数（抑制期间关闭 setAutoEnterEnabled），maybeEnterAutoPip 与 PiP 参数刷新读取 PipModeState 应用内主动启动外部 Activity 抑制标记跳过误触发，onResume 清除该标记；PiP 参数刷新路径仅在播放器已观测、PlaybackService 运行、视频活跃或处于 PiP 时惰性访问 container.playbackEngine.player 并挂载 isPlaying 监听，冷启动未观测播放直接返回，onDestroy 仅移除已挂载监听；onStop/onResume 在进程级 IO 作用域异步调用 ContinueWatchingWidgetProvider.updateAll 刷新桌面小组件并记录 AppLog；外部 content:// URI 的 takePersistableUriPermission 持久授权在同一进程级 IO 作用域异步执行；前台恢复由 UpdateLifecycleEffect 单次触发 updateManager.onHostResumed，onResume/onStop 经 getRecentHistory(HISTORY_FETCH_LIMIT) 有界读取并在 IO 映射刷新 DynamicShortcutUpdater 动态快捷方式；onSaveInstanceState 保存尚未消费的快捷方式/外部媒体/深链载荷、请求序号与最近处理的 Intent 指纹并在重建后恢复，带 savedInstanceState 重建时仅处理指纹不同或未记录的新外部 Intent（不跳过新分享/深链/快捷方式也不重放旧载荷）；解析 oneframe:// Deep Link 与快捷方式传入 pending 并清空 Intent；解析 ACTION_VIEW/SEND/SEND_MULTIPLE 收集全部受支持 URI 传入 PendingExternalMedia 并重置 Intent 防止重播；画中画 RemoteAction 经 PlaybackService.createCommandIntent 构造带私有命令令牌的服务 Intent
  data/CLAUDE.md: 数据层子包（Room 实体/DAO/数据库、MediaStore 扫描、缩略图缓存、设置持久化、仓库）
  domain/CLAUDE.md: 纯业务规则子包（模型、导入目录树、相对目录索引、续播/继续观看、手势/倍速/音量/定时/布局/字幕样式/设置规则）
  playback/CLAUDE.md: 播放子包（应用级 ExoPlayer 引擎、音频增益处理器、前台播放服务）
  ui/CLAUDE.md: 界面层子包（导航、首页、搜索、设置、标签管理、导入、目录浏览、播放器、主题、组件、更新提示）
  system/CLAUDE.md: 系统集成子包（快速设置播放控制磁贴服务）
  recording/CLAUDE.md: 屏幕录制子包（MediaProjection 前台服务、MediaRecorder MP4 输出与录制状态/纯规则）
  update/CLAUDE.md: 自动更新子包（GitHub Release 检查、APK 下载校验、更新状态与安装引导、WorkManager 调度）
  widget/CLAUDE.md: 桌面小组件子包（继续观看挂件 Provider、RemoteViews 文案刷新与点按打开 MainActivity）
  util/CLAUDE.md: 统一日志门面子包（AppLog 分级日志、异常辅助与测试注入，被 data/playback/update/recording/system/widget 捕获点调用）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
