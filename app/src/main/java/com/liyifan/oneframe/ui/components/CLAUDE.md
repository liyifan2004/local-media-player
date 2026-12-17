module: ui/components/
level: L2
parent: ../CLAUDE.md
members:
  AppWindowInsets.kt: appTopSafeInsets()（忽略系统栏显隐的状态栏+横向系统栏+屏幕开孔安全区）与 appSheetWindowInsets()（弹层顶部/横向 + 底部安全区），所有顶栏、播放器顶部浮层与 ModalBottomSheet 共用
  AppTopBar.kt: AppTopBar 统一顶栏（显式 windowInsets = appTopSafeInsets() 与动态 expandedHeight，可选返回、标题/副标题、右侧 48dp 图标操作区，底部 1dp borderSubtle 发丝分隔线；标题带 heading 语义、根容器带 paneTitle，TV/键盘输入隐藏虚拟返回按钮，标题切换进入 EmphasizedDecelerate / 退出 EmphasizedAccelerate，字体倍率 >1.3 时标题与副标题允许 2 行并按行高扩展高度避免截断）
  AppButtons.kt: AppPrimaryButton（加载中保持 accent 底与 onAccent 的 AppSpinner Small、loading 语义 stateDescription/liveRegion）与 AppSecondaryButton（surfaceElevated + controlBorder CardBorderWidth 1dp，可选 destructive 使用 error 文字/描边），显式声明 Role.Button 供 TalkBack 识别为主要按钮，最小高度 48dp 且随大字号内容撑高（heightIn，垂直内边距 8dp）与 10dp 圆角
  AppCardContainer.kt: AppCardContainer 卡片容器统一组件（默认 surface、elevated 变体 surfaceElevated，统一 shapes.medium、CardBorderWidth borderSubtle 描边、无投影与 AppCard 内边距），替代各页面重复手写 Surface 卡片
  AppSpinner.kt: 统一加载指示器 AppSpinner 与 AppSpinnerDefaults（Small 18dp/2dp、Medium 24dp/2.5dp、Large 40dp/3dp 三档尺寸与线宽 token），按钮内、页面级与延迟加载共用
  SectionHeader.kt: SectionHeader 区块标题（titleMedium 且 heading 语义的标题 + 可选 bodySmall 等宽数字计数 + 可选 trailing 操作槽，无装饰色条）
  BreadcrumbBar.kt: BreadcrumbBar 横向滚动路径（domain.Breadcrumb、当前层级 textPrimary、父级可点并自动滚到末尾、每级 48dp 触控高度、切换后延迟 MotionDuration.BreadcrumbScroll 并以 MotionSpring.Smooth 弹性滚动、分隔图标取 AppIconSize.s14）
  EmptyState.kt: EmptyState 空/错误状态组件（图标容器 + heading 语义标题 + 说明 + 可选操作；图标默认 textSecondary，强调色留给主操作）
  ChoiceChip.kt: ChoiceChip 选项芯片/分段选项（文本简写与 content 槽双重重载，accent 实色选中态、surfaceElevated 未选态、CardBorderWidth 描边、默认 shapes.small、可配置 role 语义默认 Role.RadioButton、文字最多 2 行不截断、最小高度 48dp）
  MediaThumbnail.kt: LocalThumbnailStore 注入与 MediaThumbnail 缩略图组件（内存首帧 + 异步加载按 Emphasized 淡入、surfaceElevated 占位与类型图标、占位图标取 appColors.thumbnailPlaceholderIcon、shape 默认 MaterialTheme.shapes.medium、iconSize 默认 AppIconSize.s28、showBorder 控制 AppComponentTokens.CardBorderWidth 描边）
  MediaBadges.kt: DurationBadge 时长角标（MediaOverlayTokens.BadgeScrim 64% 黑底 + OverlayTextPrimary 白字等宽 + shapes.extraSmall）、AppLinearProgress 线性进度条基础组件（CircleShape 胶囊、可配置 height/trackColor/progressColor/trackOverlayColor，暴露 progressBarRangeInfo 进度语义）与委托它的 PlaybackProgressBar 续播进度条（ProgressHeight 4dp、ProgressTrack 55% 黑底轨 + ProgressFill 白填充，trackColor 可选叠加色）
  PlayerSeekBar.kt: PlayerSeekBar 进度条（48dp 热区、MediaOverlayTokens.ScrubTrack/ScrubBufferedTrack 轨道与 ScrubThumbHaloAlpha 光晕、两端 1.2% 磁吸、起步与端点吸附轻触觉反馈、指针取消回滚、TalkBack 前进/后退 10 秒及首尾自定义动作与 components_seek_state_format 拼装的 stateDescription、shapes.small 时间气泡与 shapes.extraSmall 预览圆角、AppComponentTokens.ScrubBubbleWidth 76dp/ScrubBubblePreviewWidth 188dp/ScrubPreviewWidth 176dp/ScrubPreviewHeight 99dp/ScrubPreviewLift 140dp、「播放进度」语义；非拖动时语义进度节流经 SideEffect 写入 snapshot 状态，气泡宽度取 BoxWithConstraints 约束避免布局期回写；左右键步长可经 keyboardSeekStepMs 配置默认 10 秒）
  PlayerGestures.kt: PlayerGestureHandlers 与 PlayerGestureLayer（抬起即时单击、系统 doubleTapTimeout 双击、长按、横/纵轴锁定拖动、取消回滚回调、第二根手指按下立即回滚已触发手势并进入多指忽略模式，TouchBack 触摸探索时可禁用），识别左右半屏亮度/音量并回调位移比例；支持独立禁用横向滑动/双击/长按倍速（禁用横向时忽略拖动且纵向仍可用），开关作为 pointerInput key 运行中切换会取消并回滚进行中手势
  DelayedLoadingIndicator.kt: 延迟 MotionDuration.LoadingDelay（180ms）后以 EmphasizedDecelerate/EmphasizedAccelerate 淡入淡出的 AppSpinner Large 加载指示器（带「加载中」contentDescription 与 polite liveRegion），避免本地数据快速返回时转圈闪现
  HighlightedText.kt: HighlightedText 关键词高亮文本组件（接 text/query/style/highlightColor/modifier/maxLines/overflow/color，经 MediaSearchPolicy.matchRanges 生成 AnnotatedString，命中片段用 highlightColor 与 SemiBold，无命中直接渲染普通 Text，语义文本保持原始文本）
（通用组件文案资源化到 strings_components 中英资源：返回/加载中/进度条无障碍动作/进度状态格式/标签编辑与添加等；ChevronRight 等方向箭头与 PlayerSeekBar 支持 RTL 镜像/反向拖动；AppPrimaryButton/AppSecondaryButton/AppTopBar 返回按钮/AppFocusIconButton/AppTextButton/AppClickableSurface 叠加统一 AppFocusIndication 焦点环）
PlayerSeekBar 支持焦点与 D-pad 左右键 ±10 秒（遵循 RTL 镜像）。
  M3uPlaylistExportController.kt: 公共 M3U 导出协调器（rememberM3uPlaylistExport：CreateDocument audio/x-mpegurl、待导出快照、导出中状态、IO UTF-8 以本地化回退标题写 buildM3u、Success/Failure 回调；launch/launchWithSuggestedName，过滤空白/控制字符 URI）
  AppFocusRing.kt: Modifier.appFocusRing(interactionSource, cornerRadius, drawPressOverlay) 统一焦点环/按压覆盖 modifier，供自定义交互控件复用
  SkeletonPlaceholder.kt: 静态骨架屏占位（SkeletonPlaceholder/HomeSkeletonPlaceholder，无无限 shimmer，天然遵循减弱动态效果；Hero 占位按横竖屏取 168/184dp，文件夹占位按 1.9:1 比例与真实卡片同高；首页骨架根节点带「加载中」contentDescription 与 polite liveRegion），首页加载态使用
  AppHaptics.kt: 触觉反馈语义封装 AppHaptics（light=TextHandleMove、confirm/warning=LongPress，统一 enabled 开关），PlayerHaptics 委托 perform
  MediaStatusIndicators.kt: 媒体状态标注原子（WatchStatusBadge 接受可选 lastPlayedAt 经 MediaWatchStatusPolicy 显示未看/观看中%/已看完且百分比用 tabular() 等宽数字，描边引用 CardBorderWidth；MediaTagChips 显示最多 2 个标签 +N 与添加标签入口，点击标签的 onClickLabel 为 components_edit_tags_named、添加入口 contentDescription 为 components_tags_add；小胶囊视觉不变，外层 48dp 热区、相邻可点控件间距 8dp）
  AppDropdownMenu.kt: 主题化下拉菜单容器（surfaceElevated 容器、medium 圆角、AppComponentTokens.MenuShadowElevation 3dp 阴影、无色调抬升），各页面 DropdownMenu 统一复用；TV/键盘输入下关闭后经 rememberFocusReturnOnDismiss 归还到可选 returnFocusRequester 或下一个可聚焦节点
  AppSnackbarHost.kt: 主题化 SnackbarHost（Material3 inverseSurface 反色容器、inverseOnSurface 文本、inversePrimary 操作色、small 圆角），各页面统一复用
  AppStatusMessage.kt: 内联状态提示原子（AppMessageSeverity ERROR/WARNING；错误带 ErrorOutline 图标、警告带 WarningAmber 图标，颜色+形状双重编码与 polite liveRegion），供表单校验与提示区复用
  AppFocusIconButton.kt: 保留 Material3 ripple 的 IconButton 焦点环包装（共享 interactionSource；支持 enabled 启用态与 tooltip/tooltipDescription 长按提示），是 ui/ 下唯一允许的图标按钮实现
  AppTextButton.kt: 保留 Material3 TextButton 文字/颜色/形状/48dp 触控与内置 ripple 的文本按钮焦点环包装（共享 interactionSource，支持 enabled/shape/colors/elevation/border/contentPadding）
  AppClickableSurface.kt: 保留 Material3 Surface 配色/形状/边框/启用态与内置 ripple 的可点击表面焦点环包装（共享 interactionSource，支持 focusCornerRadius，显式声明 Role.Button），供卡片、Hero 次级按钮与设置分类行复用
  AppAlertDialog.kt: 统一对话框包装（保留 M3 AlertDialog 全参数与外观，支持自定义 content 重载；AlertDialogInitialFocus CONFIRM/DISMISS/NONE 控制打开后初始焦点、危险操作默认取消、输入弹窗 NONE 保留输入框焦点；DialogProperties 透传；关闭时经 returnFocusRequester 归还触发节点、失败清焦点回退；rememberFocusReturnOnDismiss 提供弹层关闭焦点兜底）
  AppTooltip.kt: AppTooltip 统一长按提示包装（Material3 TooltipBox + PlainTooltip，显示按钮名称与可选简要说明）
  AppOutlinedTextField.kt: 统一输入框组件（OutlinedTextField 包装：surfaceElevated 容器、controlBorder/accent/error 边框、可选 label/placeholder/supportingText/errorMessage、错误时经 semantics.error 关联错误说明、前置图标 AppComponentTokens.FieldLeadingIconSize、shapes.small 圆角，配色取自 appOutlinedTextFieldColors()）
  InputDeviceFocus.kt: 统一 TV/非触控/键盘输入判定 isTelevisionUi(context, configuration)、rememberTelevisionDevice() 与 rememberTelevisionOrKeyboardInput()，TV 过扫描边距 32dp 横向 / 24dp 纵向（rememberTelevisionOverscanHorizontal/Vertical，手机 0dp），Modifier.releaseFocusOnBack 在 TV/键盘输入下先消费 Back/Escape 并释放焦点与软键盘，以及 rememberInitialScreenFocusRequester(isReady, key, enabled) 和 Modifier.initialFocusGroup(requester) 确定性初始焦点辅助（触屏手机不请求焦点）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
