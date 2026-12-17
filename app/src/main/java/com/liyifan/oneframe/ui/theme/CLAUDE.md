module: ui/theme/
level: L2
parent: ../CLAUDE.md
members:
  AppFocusIndication.kt: 统一键盘/TV 焦点视觉（AppFocusIndication IndicationNodeFactory 监听 Focus/Press Interaction；触屏手机绘制 accent 2dp 焦点环 + onAccent 2dp 内衬，TV/键盘输入读取 rememberTelevisionOrKeyboardInput 启用 3dp accent 外圈 + 2dp onAccent 内圈 + 16% accent 焦点底色与按压覆盖层；rememberAppFocusIndication 读取主题色与设备输入模式）
  ControlColors.kt: 统一开关配色 appSwitchColors()（开启轨道/边框 accent + onAccent 滑块；关闭边框/滑块 textTertiary + surfaceHigh 轨道），设置页与播放器弹层共用
  AppIcons.kt: Lucide ISC 图标唯一来源（68 个 24dp 描边 ImageVector，含 ExitFullscreen，Star 实心变体），界面通过 AppIcons.X 引用由主题 tint 着色；已移除 material-icons-extended 依赖
  ComponentTokens.kt: 组件级与页面级 token：AppComponentTokens（按钮高 48dp、按钮圆角 10dp、芯片 48dp、图标按钮 48dp、卡片边框 1dp、角标圆角 6dp）、AppLayout（页面左右/底部基线、顶栏分隔线间距 8dp、分组 inset）、AppList（行最小高 52dp、内边距 8dp、行距 4/12dp、媒体缩略图 112×63dp）、AppCard（标准/紧凑内边距与行内边距）、AppSettingsLayout（一级菜单行 56dp、入口行 52dp、间距 12dp）、AppPlayerLayout（顶部 56dp、底部预留 148dp 等），供全部页面与门禁测试统一引用
  DesignSystemPreviews.kt: 设计系统组件画廊的 Compose @Preview 样本（九套主题 + 1.4 倍大字号共 10 个预览，只组合已有组件与令牌，供 Android Studio 与 android preview render 无设备出图）
  Color.kt: 九套自建浅深主题 AppColors（isLight/background/surface/surfaceElevated/surfaceHigh/outline/borderSubtle/accent/onAccent/accentContainer/onAccentContainer/warning/error/textPrimary/textSecondary/textTertiary）：锌白石墨/锌夜石墨/宣纸朱砂/墨夜鎏金/松烟柿渋/月白竹青/藕粉梅子/夜莓酒红/纯黑 OLED；MediaOverlayTokens（媒体遮罩固定色 PlayIconInk、ProgressTrack 55% 黑底轨、ProgressFill 白填充、HeroScrimStops、TopBarScrimStops、BottomBarScrimStops、PersistentTitleScrimStops）；LocalAppColors、appColors 与按 isLight 选择 light/darkColorScheme 并修正 inverse/补全 errorContainer/surfaceDim/surfaceBright 角色的 toColorScheme
  IconSize.kt: 图标尺寸 token AppIconSize（s12/s14/s16/s18/s20/s22/s24/s28/s32/s36/s44 与 inline/compact/standard/large/extraLarge 语义别名），界面图标统一引用
  Motion.kt: 全局动效 token（MotionDuration Micro 120 / Fast 140 / Standard 160 / Comfortable 180 / Entrance 220 / Slow 320 毫秒，MotionEasing.Emphasized 强减速曲线 0.23,1,0.32,1，MotionSpring.Snappy/Smooth 弹簧）；页面转场、浮层显隐、缩略图淡入与选中变色统一引用，DesignSystemGateTest 禁止界面散落数字 tween 与自定义曲线
  Spacing.kt: 4dp 基础间距阶梯 Spacing 与按格式塔关系定义的语义间距 AppSpacing（页面/区块/卡片/行内/弹层）
  Type.kt: AppTypography 字体层级（标题 SemiBold、正文 14–15sp）、TabularNumberFeature 与 TextStyle.tabular() 等宽数字扩展、AppShapes 圆角形状体系（6/10/12/16/24dp），computeCombinedFontScale 在 TV 设备叠加 1.2× 字号倍率并保持总倍率 2.0× 封顶（手机不变）
  Theme.kt: OneFrameTheme(themeId, followSystemTheme, fontScale) 主题入口（在 MaterialTheme 内容层提供 LocalIndication 为 AppFocusIndication，TV/键盘输入启用 enhancedForTv 焦点增强），按 isSystemInDarkTheme 解析配对生效主题并读取系统 high_text_contrast_enabled 经 withHighContrast 增强调色板后注入 Material3 ColorScheme、字体与形状，经 computeCombinedFontScale 缩放 LocalDensity 字体倍率（FontScalePolicy 0.8–1.4 夹取，仅 TV 额外 ×1.2，总倍率封顶 2.0×）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
