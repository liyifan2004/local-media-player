module: test/ui/update/
level: L2
parent: ../CLAUDE.md
members:
  UpdateErrorMessagesTest.kt: 更新错误映射纯 JVM 测试（结构化 detailKind 优先、空白详情回退 RETRY_LATER、旧中文文案原样保留、27 种错误资源不随 Locale 变化、状态字段写入、安装不兼容错误中性友好文案门禁、下载失败/HTTP/重定向/地址校验文案中性无技术词且不传状态码，8 个用例）
  UpdatePromptProgressContrastTest.kt: 更新提示进度条对比度源码门禁（两处 AppLinearProgress 不得覆盖 trackColor/progressColor 或关闭分隔带，默认轨道引用 inactiveTrack 与 inactiveTrackSeparator，2 个用例）
  UpdateCancelDownloadPolicyTest.kt: 取消自动下载源码契约测试（横幅与设置卡均调用 cancelWaitingDownload、下载中横幅也提供取消、不再裸调调度器或 skipCurrentVersion）与 isCancelledDownloadOffer 纯状态判定，2 个用例
  UpdatePromptCopyConsistencyTest.kt: 需安装权限的更新提示文案与按钮名一致门禁（中文引用「去开启安装权限」、英文引用 “Open install permission”，不再写立即更新/Update now，1 个用例）
  UpdateBannerLayoutGateTest.kt: 更新横幅与设置卡单源 liveRegion 判定、按 Search/Folder/带副标题/普通路由计算横幅偏移纯规则（TV 顶部过扫描仅由 appTopSafeInsets 提供、偏移不再重复叠加）与 token 高度、resolveGlobalBannerVisible 在播放页（Routes.PLAYER 与 player/ 路由）隐藏全局横幅纯规则与宿主接线门禁、CurrentAppRoute.route 读取及 AppTopBar/AppWindowInsets 共用 AppTopBarMetrics.computeAppTopBarExpandedHeight 源码门禁、错误提示中性 textSecondary 样式与离开/关闭时 clearTransientError 源码门禁（6 个用例）
  UpdateSettingsCardFocusabilityTest.kt: 更新卡可聚焦操作状态矩阵纯规则（下载中取消、就绪忽略与离线关闭入口可聚焦）与禁用态可聚焦状态行、恢复可聚焦重请求焦点、离线模式说明与关闭入口接线源码门禁（3 个用例）
  UpdatePromptActionStyleTest.kt: 操作按钮配色门禁（忽略版本确认等可逆操作使用 accent 主色、UpdatePrompt 不出现 appColors.error 危险红、忽略确认保持可逆措辞，1 个用例）
  UpdateRound12AccessibilityTest.kt: 更新就绪弹窗正文限高可滚动并 imePadding 避让软键盘、横幅与设置卡进度条带更新下载上下文 contentDescription 与进度 stateDescription、资源键中英完整源码门禁（2 个用例）
  UpdateRound13GateTest.kt: 断网重试先经 hasNetworkConnection 与 resolveUpdateRetryNetworkAction 判定并无网络时写网络错误不放任 0% 下载态、就绪横幅缺安装权限切换「去开启安装权限」与说明资源门禁（2 个用例）
<<<<<<< HEAD
  UpdateInstallLaunchGuardTest.kt: 更新安装权限设置与安装器启动统一经 markAppInitiatedExternalIntent 与 launchAppInitiatedExternalActivity 抑制自动画中画、失败保留错误回调、横幅安装委托 startInstall 源码门禁，UpdatePrompt 通知设置与应用详情回退两处单向外部跳转显式传 suppressPause=false 且禁用默认重载，2 个用例
  UpdateNotificationPermissionGuideTest.kt: Android 13+ 未授权通知权限引导规则矩阵、更新卡与下载横幅「开启通知」入口/系统通知设置双回退均 suppressPause=false 守卫与详情回退/播放与更新同权及下载继续文案源码门禁、设置页通知卡文案与启动守卫门禁、中英资源键完备（4 个用例）
||||||| parent of 5d9ce19 (fix(settings,docs): 第二十轮验收修复)
  UpdateInstallLaunchGuardTest.kt: 更新安装权限设置与安装器启动统一经 markAppInitiatedExternalIntent 与 launchAppInitiatedExternalActivity 抑制自动画中画、失败保留错误回调且横幅安装委托 startInstall 源码门禁（1 个用例）
  UpdateNotificationPermissionGuideTest.kt: Android 13+ 未授权通知权限引导规则矩阵、更新卡与下载横幅「开启通知」入口/系统通知设置守卫与详情回退/播放与更新同权及下载继续文案源码门禁、设置页通知卡文案与启动守卫门禁、中英资源键完备（4 个用例）
=======
  UpdateInstallLaunchGuardTest.kt: 更新安装权限设置与安装器启动统一经 markAppInitiatedExternalIntent 与 launchAppInitiatedExternalActivity 抑制自动画中画、失败保留错误回调且横幅安装委托 startInstall 源码门禁（1 个用例）
  UpdateNotificationPermissionGuideTest.kt: Android 13+ 未授权通知权限引导规则矩阵、更新卡与下载横幅「开启通知」入口/系统通知设置守卫与详情回退/播放与更新同权及下载继续文案源码门禁、设置页通知卡文案与 suppressPause = false 启动守卫门禁、中英资源键完备（4 个用例）
>>>>>>> 5d9ce19 (fix(settings,docs): 第二十轮验收修复)
  UpdatePromptLayoutGateTest.kt: 更新弹窗与横幅大字号布局门禁：忽略/稍后按钮 FlowRow 自动换行、等待 Wi-Fi 两个全宽按钮间距 8dp 与横幅操作 FlowRow 纵向间距 8dp 源码门禁（2 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
