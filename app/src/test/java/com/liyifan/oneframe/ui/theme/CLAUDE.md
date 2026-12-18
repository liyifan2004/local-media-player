module: test/ui/theme/
level: L2
parent: ../CLAUDE.md
members:
  PaletteContrastTest.kt: 读取测试资源 app/src/test/resources/theme/contrast-pairs.txt（与 scripts/design-token-audit.py 共用唯一事实源，26 组配对含 surfaceHigh 与派生 onError），遍历 AppThemeId 全部九套调色板断言文字/强调/警告/错误语义配对对比度 ≥4.5:1，断言 accent/warning/error 对全部表面层与功能图标与控件边框对表面 ≥3:1、inactiveTrack 对 surface/background/surfaceElevated ≥3:1 且 inactiveTrackSeparator 对 accent/轨道 ≥3:1 并以亮度差/低彩度与 accent 区分、thumbnailPlaceholderIcon 对 surfaceElevated ≥3:1 且不透明、errorContainerColor 与 ColorScheme.errorContainer 同源且对 background/surface/surfaceElevated/surfaceHigh ≥3:1 且不透明、audioProgressTrack/Buffered/Fill 对表面/背景/抬升与互相对比 ≥3:1、无蓝紫色相门禁、开关轨道/边框 ≥3:1 与媒体遮罩强调色对黑底 ≥4.5:1 对比度、芯片 tonal 选中/未选/禁用文字与描边 ≥4.5:1/≥3:1 且选中容器与 surfaceElevated 可区分、角标 64% 遮罩白字 ≥4.5:1、ScrubTrack/ScrubBufferedTrack/ScrubFill 在白帧+最低底栏遮罩上的 ≥3:1 与 HudTrack/HudFill 最坏 HUD 合成底 ≥3:1、锁定遮罩白字/次级图标 ≥4.5:1、挂件 WidgetThemeStyle 图标色对表面 ≥3:1 / 进度填充对底轨 ≥3:1 / 底轨对表面 ≥3:1、ColorScheme outline/outlineVariant 映射与 secondary/tertiary/error 容器独立性和文字对比、Snackbar inverse 配对对比与 inversePrimary 不复用 onAccent/不撞正文，深色主题 borderSubtle 与 outline/surfaceHigh 区分断言，并核对浅色/深色标记
  AppTypographyTest.kt: AppTypography 全部 15 个 Material3 字体角色均使用 SansSerif 字体族且 displayLarge/displayMedium/headlineLarge 字号定义存在
  DesignSystemGateTest.kt: 经 KotlinSourceScanner 词法遮蔽注释与字符串，含顶部安全区、裸 dp 与页面布局语义门禁（ui/theme 之外禁止任意裸 dp 字面量，页面布局禁止散落 112/63dp 与 screenHorizontal 减法；设置一级菜单必须引用 AppSettingsLayout/AppLayout token），并锁定 DesignSystemPreviews 至少 18 个 @Preview 且每个声明 name/group/widthDp/heightDp/showBackground，覆盖底部弹层样张、播放器控制层焦点态与高对比度预览
  DesignSystemGateTest.kt 详情: 同时扫描 app/src/main/java 全部 Kotlin 源码，门禁 ui/theme 之外硬编码颜色、数字 tween/曲线/裸 spring、非 token 图标尺寸（含 requiredSize）、裸 dp 字面量、模糊效果、顶部安全区与页面布局语义、滑块与 AppLinearProgress 默认轨道必须引用 inactiveTrack、设计系统预览覆盖底部弹层/播放器焦点态/高对比度并保持 @Preview 格式
  ThemeResourceConsistencyTest.kt: values / values-v27 / values-v31 九套主题样式、导航栏明暗、启动色与强调色一致性，AndroidManifest 应用级 icon/roundIcon 与九套 Splash 主题及 values-v31 启动图标必须为黑框白芯资源且黑框 mipmap 引用黑框前景/纯黑背景断言，values/widget_colors.xml 与 values-night/widget_colors.xml 对齐 ZincLight/ZincDark 调色板字段（含 widget_progress_track=inactiveTrack）断言，九套挂件背景 drawable 与调色板 surface 一致且 API 31+ 挂件进度底轨/填充对实际背景与彼此 ≥3:1，widget_progress_drawable 中性底轨对九套主题表面 ≥3:1、填充对底轨 ≥3:1 且布局不使用 progressTint 断言
  AppFocusDefaultsTest.kt: 焦点环圆角随 AppShapes 各档 radius 推导、RectangleShape 推导 0dp 与未知形状回退 10dp 单测，AppShapes 与 AppComponentTokens 圆角 token 同源及 ButtonCornerRadius 对齐断言
  TvTypographyPolicyTest.kt: TV 10-foot 字号策略测试（1.2× 仅 TV 生效、手机倍率不变、应用夹取与总倍率 2.0× 封顶、非法输入回退）
  ThemePreviewTokensTest.kt: 主题迷你样张尺寸单测（AppThemePreviewTokens.previewHeight 覆盖上下内边距与双行内容所需高度，且高于 48dp 触控基线）
  FocusStabilityAndOverlayTokensTest.kt: 焦点环跨主题/输入模式稳定性与新增播放器遮罩 token 纯 JVM 测试（rememberUpdatedState 动态颜色、节点绘制期读取、新增次级文字与遮罩 alpha 及白字对比度 ≥4.5:1，2 个用例）
  MediaOverlayTokensGateTest.kt: MediaOverlayTokens 孤立 token 与对比度源码门禁（Color.kt 声明的每个 token 在 Color.kt 外至少被引用一次、AbLoopHighlight 35% 纯白属性、次级文字/强调文字/次级图标与全部深色遮罩 alpha 顺序及最坏合成底对比度 ≥4.5:1 或 ≥3:1，2 个用例）
  ThemeHighContrastPolicyTest.kt: 高对比度主题读取测试（Secure/Global 开关纯规则、Theme 首帧安全默认 false、组合期经 Dispatchers.IO 读取后写回状态、ContentObserver 回调仅调度后台刷新不主线程查 Settings，2 个用例）
  PlayerLayoutTokensTest.kt: 播放器布局 token 纯 JVM 单测（横屏音频页 landscapeLyricsReserve 72dp、landscapeArtworkChromeReserve 64dp、landscapeArtworkMinSize 72dp 数值与关系断言，1 个用例）
  PressFeedbackPolicyTest.kt: 按压反馈单一策略纯 JVM 测试（AppFocusDefaults 16% accent + 12% onAccent token、AppFocusIndication 默认 drawPressOverlay = true 且在 Press 时叠画两层圆角覆盖层、OneFrameTheme 经 LocalIndication 注入覆盖层且不引入 ripple，2 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
