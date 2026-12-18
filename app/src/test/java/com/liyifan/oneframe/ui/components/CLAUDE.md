module: test/ui/components/
level: L2
parent: ../CLAUDE.md
members:
  M3uPlaylistExportControllerTest.kt: 公共 M3U 导出控制器纯函数与进程内缓存测试及源码门禁（条目过滤、空载荷、数量顺序、建议文件名与时区规则、条目数上限边界 M3U_EXPORT_MAX_ENTRY_COUNT 与超限拒绝、字节上限边界 M3U_EXPORT_MAX_PAYLOAD_BYTES 与超限拒绝、轻量保存状态 encode/decode 往返与损坏回退、快照字节统计、进程内 token 恢复与消费/缺失、最多 4 份逐出最旧与 discard、rememberSaveable 仅存 token 元数据及 Rejected/缺失 token 回调 Failure、进程级 M3uPlaylistExportExecutor 后台写入与成功/失败结果恢复、组合收集必须使用 collectAsStateWithLifecycle 源码门禁，12 个用例）
  ComponentRound15GateTest.kt: 第十五轮组件与主题源码门禁（ui 与 MainActivity 禁止 collectAsState()/非生命周期导入必须使用 collectAsStateWithLifecycle、AppTopBar actions 槽经 Row 与 Arrangement.spacedBy(Spacing.s8) 间隔 8dp 且垂直居中不叠加尾部内边距、所属 ui/theme、ui/components、ui/navigation 与根文件所有 tween 调用必须显式传 easing、Color.kt 顶层导出 AppColors.errorContainerColor 且 toColorScheme 复用并与不透明 textTertiary thumbnailPlaceholderIcon 匹配，4 个用例）
  AppHapticsTest.kt: AppHaptics 语义触觉映射与禁用过滤测试（2 个用例）
  AppTopBarFontScaleTest.kt: AppTopBar 大字号换行阈值边界与顶栏高度纯规则测试（FontScaleOption.XLARGE.scale=1.3 触发，1.299/1.25/1.15 不触发，1.31/1.4/2.0 持续触发；普通字号恒取最小高度、大字号无副标题只预留两行标题、有副标题增加两行副标题、不低于最小高度；AppTopBar 与 appTopBarHeight 同源共用 computeAppTopBarExpandedHeight 源码门禁）
  PlayerSeekBarSemanticsTest.kt: PlayerSeekBar 纯逻辑单测（SemanticProgressThrottle 1 秒差值/拖动实时/松手节流、clampSeekBubbleOffset 两端夹取、ScrubBubbleWidth 最小宽与 ProgressSeparatorWidth token 断言、resolveSeekStepMs/seekStepLabelSeconds 步长解析与动态秒数、clampSetProgressFraction 夹取、seekRelativeTargetPositionMs 夹取、SetProgress 语义与动态本地化动作文案源码门禁，9 个用例）
  WatchStatusBadgeVisibilityTest.kt: WatchStatusBadge 可见性纯规则测试（未看返回 null 隐藏、观看中与片尾阈值已看完返回状态、零进度有播放时间按已看完判定）
  MediaBadgesTest.kt: 续播进度条叠加轨纯规则测试（透明与同色 ProgressTrack 叠加轨不绘制避免双重轨道、异色叠加轨绘制）
  AppDropdownMenuFocusGateTest.kt: 菜单与导航焦点环及焦点判定源码门禁（整个 ui/ 禁止裸 Material3 DropdownMenuItem/DropdownMenu（仅 AppDropdownMenu.kt 豁免）、AppDropdownMenuItem 必须有 AppFocusIndication 与 Role.Button 且始终保留固定 20dp 前导图标槽使全部菜单文字左对齐、AppDropdownMenu 展开时 TV/键盘以 onFocusChanged 实际 hasFocus 判定聚焦首项并保留关闭归还、首页 NavigationRail/NavigationBar 导航项必须使用 appFocusRing 与共享 interactionSource、整个 ui/ 禁止用 runCatching 的 isSuccess/isFailure 判定 requestFocus/moveFocus 成败、共享焦点组件必须以 onFocusChanged/FocusObservationRegistry 实际 hasFocus 与 moveFocus Boolean 回退，7 个用例）
  ChipFocusGateTest.kt: 芯片与焦点环源码门禁（appFocusRingForShape 委托 rememberAppFocusIndicationForShape、ChoiceChip/FilterToggleChip 形状焦点环与 48dp 宽高、TagFilterChip Button 角色与焦点归还、FilterToggleChip 委托 ChoiceChip appChipColors/appChipContainer 并支持 enabled 禁用态、tonal 选中态 accentContainer/onAccentContainer/accent 描边与未选态 surfaceElevated/controlBorder 断言、页面筛选控件复用共享芯片且禁止重定义同名芯片、收藏与历史筛选行经 FlowRow 换行且禁止横向滚动、ui/components 的 11/12sp labelSmall/labelMedium 文本不覆盖字重）
  ChipVisualStateTest.kt: 芯片视觉状态纯规则与源码门禁（resolveChipVisualState 禁用优先于选中/未选、ChoiceChip tonal 选中态/未选态/禁用态配色与统一 1dp 描边、禁止回退实色 accent 选中底，2 个用例）
  InputFieldVisualGateTest.kt: 输入框视觉与语义纯规则及源码门禁（resolveTextFieldVisualState 禁用/错误/聚焦/默认优先级、label 仅非空值显示且空值提示优先 placeholder 回退 label 纯规则、BasicTextField+decorationBox 填充式外观 surfaceElevated/1dp 描边/48dp 最小高度/error 语义/空值 contentDescription 可访问名称与完整参数 API 兼容，3 个用例）
  TextFieldLabelPolicyTest.kt: 输入框标签显隐纯 JVM 测试（浮动小标签仅非空值与有效 label 时显示、空值提示 placeholder 优先且缺省回退 label、空白裁剪，2 个用例）
  WatchStatusTerminologyTest.kt: 观看状态术语资源门禁（WATCHED 统一已播完/Finished、IN_PROGRESS 统一播放中/N% played，2 个用例）
  ComponentRound11GateTest.kt: 组件交互与无障碍源码门禁（AppAlertDialog 安全归还/弹窗内首焦兜底/标题 heading 与 AppDialogTitle、AppAlertDialog 默认 24dp extraLarge 形状与 appColors 语义色 token 及显式覆盖透传、AppSnackbarHost 合并 liveRegion 与 AppTextButton 操作、ChoiceChip 禁用色与 tonal 选中态、HighlightedText 无内联字重、输入模式不重跑首焦且 LaunchedEffect 仅 isReady/key 为键、TV 判定仅按 UI 模式/Leanback/电视特性不误判无触屏桌面、MediaStatusIndicators 已有标签添加入口使用 AppIcons.Add、TV 弹层过扫描与设置图标卡禁用/等高/图标尺寸，10 个用例）
  InitialScreenFocusPolicyTest.kt: 首焦请求准入纯 JVM 测试（未就绪/触屏不请求、同 key 只请求一次、状态 key 变化重新请求，3 个用例）
  MediaRowStackPolicyTest.kt: 共享媒体行紧凑阈值纯 JVM 测试（307/308/309dp 与 1.29/1.3/1.31× 边界切换、宽行普通字号不堆叠，3 个用例）
  ComponentRound14GateTest.kt: 第十四轮组件源码门禁（AppDropdownMenu 焦点兜底改用弹窗内容区自身 LocalFocusManager 不逃向父窗、AppClickableSurface/AppCardClickableContainer onClickLabel 语义写入、TagFilterChip 计数 tabular() 等宽、AppTextButton 默认禁用内容色 appColors.textTertiary 且保留显式 colors 覆盖、PlayerSeekBar 以 onSizeChanged 宽度持有器替代 BoxWithConstraints 并保留气泡夹取/RTL/语义，5 个用例）
  DesignPrincipleSeparationGateTest.kt: 设计原则源码门禁（静态 AppCardContainer 不描边且可点击 AppCardClickableContainer 保留 borderSubtle 外框、非交互 WatchStatusBadge 无描边且可点击标签保留 controlBorder、LongPressInfoRow 无 Surface/额外底色与描边且直接铺陈在 SettingsCard 表面、LimitedAccessBanner/全局更新横幅底色分层无外框、FolderGroupHeader 留白标题分级与行尾合并按钮、Hero 顶部不重复百分比、受改动组件无内联 FontWeight，6 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
