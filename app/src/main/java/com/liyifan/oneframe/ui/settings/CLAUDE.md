module: ui/settings/
level: L2
parent: ../CLAUDE.md
members:
  SettingsLocal.kt: LocalAppSettingsRepository 与 LocalMediaRepository（默认 null，未注入时禁用媒体库备份按钮）CompositionLocal，由 MainActivity 注入
  SettingsScreen.kt: SettingsRoute 入口（观察设置/标签摘要/observeHiddenCount/observeLibraryStats、通知权限状态随生命周期刷新、AppIconManager 失败回滚、offlineMode 单点同步 UpdateManager；AnimatedContent 横向推入/返回，navigateTo 守卫生效，lastOpenedPage 以 rememberSaveable 保留返回焦点，二级页初始焦点按 page 一次性消费（从嵌套页返回不重置），概览与二级页独立 LazyListState 与 focusRestorer）；主界面为分类入口概览，每行显示当前值摘要（两行不裁切，复数汇总）；各 selectableGroup 选项组带区块描述语义；Scaffold 设置页面 paneTitle，内边距保留顶部与横向、底部经 LazyColumn contentPadding 叠加；外观页含主题网格与跟随系统/字体/图标样式；播放页含倍速生效范围 ChoiceChip、自动下一集、常驻标题，播放器屏幕方向项仅在非 TV、非多窗口且最短边属紧凑手机时显示（isPlayerOrientationApplicable）；手势页含双击步长与手势触觉；字幕页含 SubtitlePreviewSection 实时预览与大小/位置/背景/颜色选项；屏幕与后台含亮屏/后台/自动画中画与播放通知权限状态/跳转；媒体库页含标签/隐藏/统计/失效媒体/缓存；高级设置页含首选语言/续播回退/长按倍速/无痕/仅离线与恢复默认设置；关于与数据页含关于、设置/媒体库备份；帮助页渲染 SettingsHelpSection；页面外挂 BackupImportConfirmDialog、MissingMediaConfirmDialog 与 SettingsResetConfirmDialog 并分别接入导入/扫描/恢复按钮 FocusRequester 关闭归还
  SettingsComponents.kt: 设置页无状态控件：SettingsEntryRow 统一入口行（AppClickableSurface 焦点环、图标、标题、说明、复数等宽计数、RTL Chevron），TagsEntryRow/HiddenMediaEntryRow/AboutEntryRow 复用；FontScaleSection、SettingsCard（AppCardContainer 容器）、SettingLabel（titleMedium 区段标题 + heading 语义 + 常显说明）、selectableCardBorder、SwitchRow（整行 toggleable(role=Switch) + 常显说明，无嵌套信息按钮）、LongPressInfoRow（selectableGroup 带区块描述）、AppIconStyleSection（selectableGroup 带区块描述，图标样式卡焦点环经 rememberAppFocusIndicationForShape 按 shapes.medium 推导、名称最多两行省略号）、LanguagePreferenceSection（selectableGroup 区块描述 + 选项语义带分组名）与 BackupSection（内联结果不重复 liveRegion，支持 importModifier 焦点接线）
  SettingsThemeSection.kt: 主题网格 ThemeGrid（按浅/深分组且各组 selectableGroup 带分组标题描述；BoxWithConstraints 约束宽度经 ScreenLayoutPolicy.themeGridColumns 首帧即计算列数，避免 onSizeChanged 状态回写）与 ThemeCard（selectable RadioButton 语义、装饰勾选图标 contentDescription=null、shapes.medium 选中描边经同包 selectableCardBorder 动画、焦点环经 rememberAppFocusIndicationForShape 按 shapes.medium 推导）及 ThemeMiniPreview
  SettingsLabelMappings.kt: 主题标题/描述、字体倍率、字幕大小/位置/背景/颜色、播放器方向与首选语言资源 id 映射纯函数
  SettingsHelpSection.kt: 帮助与功能说明页静态内容（导入/播放手势/字幕音轨/搜索筛选/历史收藏/标签隐藏/备份清理/系统入口）
  SettingsResetSection.kt: 恢复默认设置卡片与 rememberSettingsResetControls（确认弹窗状态经 rememberSaveable 旋转保留、进行中状态不持久化、IO resetToDefaults 与结果 Snackbar/进行中禁用；确认弹窗仅正文保留 liveRegion 并支持 returnFocusRequester；危险按钮复用 AppTextButton 错误色描边、支持 triggerModifier，heightIn 最小 48dp 随大字号撑高，不嵌套卡片 Surface）
  SettingsMissingMediaSection.kt: 清理失效媒体卡片与 rememberMissingMediaControls（扫描/清理中状态不持久化、复数 pendingMissing 缺失 id/计数与状态文案经 rememberSaveable 旋转保留、确认弹窗支持 returnFocusRequester、扫描按钮支持 scanButtonModifier 与结果反馈；无失效/全部可访问/权限类中止只写入卡片 liveRegion 状态行，失败与清理结果仅经 Snackbar 单一播报，权限类中止标记 permissionRequired 并显示「打开系统设置」入口），仓库为 null 时隐藏
  SettingsLibraryStatsSection.kt: 媒体库统计概览卡片与 rememberLibraryStatsState（直接观察 SQL 聚合流，不加载全量媒体条目；复数计数与文件夹元信息；加载/不可用占位带 polite liveRegion；统计项以纯文本列排版且数值允许两行，不嵌套 Surface；说明标注不含隐藏媒体）
  SubtitlePositionSection.kt: 字幕垂直位置三档 ChoiceChip 组件（FlowRow/selectableGroup 带区块描述/48dp，内容描述带区块名前缀且不重复设置 stateDescription）
  SubtitleColorSection.kt: 字幕文字颜色四选一 ChoiceChip 组件（FlowRow/selectableGroup 带区块描述/48dp，内容描述带区块名前缀且不重复设置 stateDescription）
  SubtitlePreviewSection.kt: 字幕样式实时预览卡（按 SubtitleStylePolicy 解析当前字号倍率、底部距离、背景色/描边与文字颜色渲染深色画面样张，heightIn 自适应并同步 lineHeight，heading 与 polite liveRegion 语义）
  PlayerGestureSettingsSection.kt: 播放手势设置卡片（三个 SwitchRow 实时写回设置并附说明）
  PlayerOrientationSection.kt: 播放器屏幕方向设置项与 isPlayerOrientationApplicable（非 TV、非多窗口且最短边属紧凑手机的显示判定，与播放器代理一致）；SettingLabel + FlowRow 三档 ChoiceChip，selectableGroup 带区块描述与 Role 内置选中语义、48dp 触达，调用 setPlayerOrientation
  SettingsCacheSection.kt: 缩略图与进度预览缓存管理卡片与 rememberThumbnailCacheControls（合并统计 ThumbnailStore 与 seek_previews 占用、复数文件数与清除文件数文案、清除时同时清理两处缓存并刷新、读取失败提供重试回调、禁用/结果文案状态）以及纯格式化 formatCacheSize
  SettingsCacheFormat.kt: 缩略图缓存大小格式化纯函数（B/KB/MB/GB）
  SettingsBackupSection.kt: 设置与媒体库备份文件读写与确认层（错误映射按 BackupDecodeError 走中英资源，未知/缺字段回退通用损坏文案）：rememberSettingsBackupControls 封装 CreateDocument/OpenDocument 选择器、读 JSON 限 64KB/512KB、写/读/预览/恢复流程、复数结果文案与 settingsBusy/libraryBusy 防重复；rememberSettingsBackupControls 的待确认导入与结果文案经 rememberSaveable 保存（encode/decodePendingBackupImport 编码恢复，损坏视为缺失）；BackupImportConfirmDialog 经 AppAlertDialog 展示标题/复数后果/不可撤销说明与导入中禁用、仅正文 liveRegion 与 stateDescription，支持 returnFocusRequester
protocol: 变更时更新此头部，然后检查 CLAUDE.md
