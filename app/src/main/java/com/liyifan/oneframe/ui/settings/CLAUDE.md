module: ui/settings/
level: L2
parent: ../CLAUDE.md
members:
  SettingsLocal.kt: LocalAppSettingsRepository 与 LocalMediaRepository（默认 null，未注入时禁用媒体库备份按钮）CompositionLocal，由 MainActivity 注入
  SettingsScreen.kt: SettingsRoute 入口（观察设置/标签摘要/observeHiddenCount 隐藏计数/observeLibraryStats SQL 聚合统计、通知权限状态随生命周期刷新并可跳转系统通知设置、仅在图标样式值变化后调用 AppIconManager 并在失败时回滚上次样式与 Snackbar 提示、offlineMode 仅由 LaunchedEffect 单点同步 UpdateManager；一二三级内容使用 AnimatedContent 横向推入/返回动效并已无根级 BoxWithConstraints，内容内入口点击经 currentPage 守卫的 navigateTo 导航防止转场旧页覆盖当前页；概览与二级页使用独立 LazyListState 与 focusRestorer）；主界面为分类入口概览（外观/播放/手势与触控/字幕/屏幕与后台/媒体库/高级设置/软件更新/关于与数据/帮助与功能说明），每行显示当前值摘要；Scaffold 设置页面 paneTitle，内边距保留顶部与横向、底部经 LazyColumn contentPadding 叠加；外观页含主题网格与跟随系统/字体/图标样式；播放页含倍速生效范围 ChoiceChip、方向、自动下一集、常驻标题；手势页含双击步长与手势触觉；字幕页含 SubtitlePreviewSection 实时预览与大小/位置/背景/颜色选项；屏幕与后台含亮屏/后台/自动画中画与播放通知权限状态/跳转；媒体库页含标签/隐藏/统计/失效媒体/缓存；高级设置页含首选语言/续播回退/长按倍速/无痕/仅离线与恢复默认设置；关于与数据页含关于、设置/媒体库备份；帮助页渲染 SettingsHelpSection；页面外挂 BackupImportConfirmDialog、MissingMediaConfirmDialog 与 SettingsResetConfirmDialog
  SettingsComponents.kt: 设置页无状态控件：SettingsEntryRow 统一入口行（AppClickableSurface 焦点环、图标、标题、说明、等宽计数、RTL Chevron），TagsEntryRow/HiddenMediaEntryRow/AboutEntryRow 复用；FontScaleSection、SettingsCard（AppCardContainer 容器）、SettingLabel（标题 heading 语义 + 常显说明）、selectableCardBorder（主题卡与图标样式卡共用选中描边动画）、SwitchRow（整行 toggleable(role=Switch) + 常显说明，无嵌套信息按钮）、LongPressInfoRow（selectableGroup）、AppIconStyleSection（名称最多两行省略号）、LanguagePreferenceSection（选项语义带分组名）与 BackupSection
  SettingsThemeSection.kt: 主题网格 ThemeGrid（按浅/深分组；onSizeChanged 记录宽度经 ScreenLayoutPolicy.themeGridColumns 计算列数，避免 BoxWithConstraints）与 ThemeCard（selectable RadioButton 语义、装饰勾选图标 contentDescription=null、shapes.medium 选中描边经同包 selectableCardBorder 动画）及 ThemeMiniPreview
  SettingsLabelMappings.kt: 主题标题/描述、字体倍率、字幕大小/位置/背景/颜色、播放器方向与首选语言资源 id 映射纯函数
  SettingsHelpSection.kt: 帮助与功能说明页静态内容（导入/播放手势/字幕音轨/搜索筛选/历史收藏/标签隐藏/备份清理/系统入口）
  SettingsResetSection.kt: 恢复默认设置卡片与 rememberSettingsResetControls（确认弹窗状态、IO resetToDefaults 与结果 Snackbar/进行中禁用；危险按钮复用 AppTextButton 错误色描边，heightIn 最小 48dp 随大字号撑高，不嵌套卡片 Surface）
  SettingsMissingMediaSection.kt: 清理失效媒体卡片与 rememberMissingMediaControls（扫描/清理状态、pendingMissing 确认弹窗与结果反馈；无失效/全部可访问只写入卡片 liveRegion 状态行不重复弹 Snackbar；权限类中止标记 permissionRequired、显示「打开系统设置」入口并弹 Snackbar），仓库为 null 时隐藏
  SettingsLibraryStatsSection.kt: 媒体库统计概览卡片与 rememberLibraryStatsState（直接观察 MediaRepository.observeLibraryStats SQL 聚合流，不加载全量媒体条目；统计项以纯文本列排版，不在 SettingsCard 内嵌套 Surface；说明标注不含隐藏媒体）
  SubtitlePositionSection.kt: 字幕垂直位置三档 ChoiceChip 组件（FlowRow/selectableGroup/48dp，内容描述带区块名前缀且不重复设置 stateDescription）
  SubtitleColorSection.kt: 字幕文字颜色四选一 ChoiceChip 组件（FlowRow/selectableGroup/48dp，内容描述带区块名前缀且不重复设置 stateDescription）
  SubtitlePreviewSection.kt: 字幕样式实时预览卡（按 SubtitleStylePolicy 解析当前字号倍率、底部距离、背景色/描边与文字颜色渲染深色画面样张，heading 与 polite liveRegion 语义）
  PlayerGestureSettingsSection.kt: 播放手势设置卡片（三个 SwitchRow 实时写回设置并附说明）
  PlayerOrientationSection.kt: 播放器屏幕方向设置项（SettingLabel + FlowRow 三档 ChoiceChip，selectableGroup/Role 内置选中语义与 48dp 触达，调用 setPlayerOrientation）
  SettingsCacheSection.kt: 缩略图与进度预览缓存管理卡片与 rememberThumbnailCacheControls（合并统计 ThumbnailStore 与 seek_previews 占用、清除时同时清理两处缓存并刷新、读取失败提供重试回调、禁用/结果文案状态）以及纯格式化 formatCacheSize
  SettingsCacheFormat.kt: 缩略图缓存大小格式化纯函数（B/KB/MB/GB）
  SettingsBackupSection.kt: 设置与媒体库备份文件读写与确认层（settingsBackupErrorMessage/libraryBackupErrorMessage 按 BackupDecodeError 映射 settings_backup_error_* 中英资源，未知/缺字段回退通用损坏文案；读写与写库失败映射可读原因而不拼接原始异常 message）：rememberSettingsBackupControls 封装 CreateDocument/OpenDocument 选择器（两处导入统一 */* 过滤后解码校验）、读 JSON 限 64KB/512KB、写/读/预览/恢复流程、settingsBusy/libraryBusy 防重复触发与媒体库备份跳过提示；BackupImportConfirmDialog 经 AppAlertDialog 展示标题/后果/不可撤销说明与导入中禁用、liveRegion 与 stateDescription
protocol: 变更时更新此头部，然后检查 CLAUDE.md
