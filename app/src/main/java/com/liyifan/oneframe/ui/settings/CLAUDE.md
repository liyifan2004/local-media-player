module: ui/settings/
level: L2
parent: ../CLAUDE.md
members:
  SettingsLocal.kt: LocalAppSettingsRepository 与 LocalMediaRepository（默认 null，未注入时禁用媒体库备份按钮）CompositionLocal，由 MainActivity 注入
  SettingsScreen.kt: SettingsRoute 入口（新增 LaunchedEffect(settings.appIconStyle) 调用 AppIconManager 实时切换桌面图标；外观页新增应用图标样式卡片）（一二三级内容使用 AnimatedContent 横向推入/返回动效；一级菜单使用 AppSettingsLayout 56dp 行高/16dp 横内边距/12dp 间距与 AppLayout 顶部 8dp 基线）（概览与二级页使用独立 LazyListState，进入子页回到顶部；跟随系统主题开启时点击具体主题卡会关闭跟随并直接选中点击的主题）（Compose 文案经 stringResource 引用 strings_settings 中英资源；汇聚设置仓库、离线模式同步 UpdateManager、观察标签摘要数量与隐藏数量、备份/缓存/统计/清理/重置控制，接收 onAboutClick/onTagsClick/onHiddenClick，并在页面外按待确认备份状态挂载 BackupImportConfirmDialog）与私有 SettingsScreen；主界面为分类入口概览，点击进入二级页面（SettingsPage：外观/播放/手势与触控/字幕/屏幕与后台/媒体库/高级设置/软件更新/关于与数据），顶栏返回与系统 BackHandler 回到概览；高级设置收拢首选语言、续播回退、长按倍速、无痕播放与仅离线模式；紧凑卡片与间距；跟随系统主题时 ThemeGrid 选中与点选均按当前系统明暗归一化，开启时把当前基础主题对齐为生效主题；播放页倍速作用域已迁至倍速弹层，设置页保留播放器方向、续播回退、长按倍速说明、首选音轨/字幕语言、播完自动下一集、常驻标题与进度条、无痕播放、手势开关与触觉、字幕大小/位置/背景/颜色、亮屏/后台/自动画中画/仅离线、更新卡片、标签/隐藏/统计/失效媒体/缓存、关于/备份/恢复默认；概览与二级页 LazyColumn 挂 focusRestorer；TV/键盘输入下概览聚焦首个分类行、二级页聚焦首项交互控件、返回概览恢复上次进入的分类行
  SettingsComponents.kt: 设置页无状态控件（新增 AppIconStyleSection 三款图标预览单选卡，浅色原版/深色反色/黑框白芯）（ThemeCard 边框 animateColor/DP，SettingLabel/SwitchRow 说明 AnimatedVisibility 展开；入口行统一 52dp token）：ThemeGrid/ThemeCard/ThemeMiniPreview（浅色主题/深色主题两段分组，按 ScreenLayoutPolicy.themeGridColumns 在宽屏 4 列其余 2 列渲染九套主题卡，selectable RadioButton，48dp 紧凑配色迷你预览、浅色/深色标注、borderSubtle 未选描边与 accent 2dp 选中描边）、FontScaleSection（字体大小四档 ChoiceChip 与说明）、SettingsCard、SettingLabel、SwitchRow（整行 toggleable(role=Switch) + 独立 48dp 信息按钮 + 非交互 Switch 指示）、LongPressInfoRow（长按倍速 1.5x/2x/3x）、LanguagePreferenceSection（首选音轨/字幕语言：跟随默认/中文/英语/日语）、AboutEntryRow、TagsEntryRow（48dp 最小高度行：Sell 图标、标题「标签管理」、副标题、可选右侧「N 个标签」计数与 ChevronRight）、HiddenMediaEntryRow（VisibilityOff 图标、标题「隐藏的媒体」、副标题与可选已隐藏计数）、BackupSection（导出/导入按钮与 liveRegion 结果文案）
  SettingsResetSection.kt: 恢复默认设置卡片与 rememberSettingsResetControls（确认弹窗状态、IO resetToDefaults、结果 Snackbar 与进行中禁用）
  SettingsMissingMediaSection.kt: 清理失效媒体卡片与 rememberMissingMediaControls（扫描状态、pendingMissing 确认弹窗、对话框与结果 Snackbar/liveRegion 状态），仓库为 null 时隐藏
  SettingsMissingMediaFormat.kt: 失效媒体扫描与清理提示文案纯函数
  SettingsLibraryStatsSection.kt: 媒体库统计概览卡片与 rememberLibraryStatsState（观察 observeFolders/observeAllItems 经 LibraryStatsPolicy.compute 计算）
  SubtitlePositionSection.kt: 字幕垂直位置三档 ChoiceChip 组件（FlowRow/selectableGroup/stateDescription/48dp）
  SubtitleColorSection.kt: 字幕文字颜色四选一 ChoiceChip 组件（FlowRow/selectableGroup/stateDescription/48dp）
  PlayerGestureSettingsSection.kt: 播放手势设置卡片（三个 SwitchRow 实时写回设置并附说明）
  PlayerOrientationSection.kt: 播放器屏幕方向设置项（SettingLabel + FlowRow 三档 ChoiceChip，selectableGroup/Role/stateDescription 与 48dp 触达，调用 setPlayerOrientation）
  SettingsCacheSection.kt: 缩略图与进度预览缓存管理卡片与 rememberThumbnailCacheControls（合并统计 ThumbnailStore 与 seek_previews 占用、清除时同时清理两处缓存并刷新、禁用/结果文案状态）以及纯格式化 formatCacheSize
  SettingsCacheFormat.kt: 缩略图缓存大小格式化纯函数（B/KB/MB/GB）
  SettingsBackupSection.kt: 设置与媒体库备份文件读写与确认层（settingsBackupErrorMessage/libraryBackupErrorMessage 按 BackupDecodeError 映射 settings_backup_error_* 中英资源，未知回退原 message）：rememberSettingsBackupControls 封装 CreateDocument/OpenDocument 文件选择器、SettingsBackupControls 回调与文案状态、写 JSON、读 JSON 限 64KB/512KB，设置导出 oneframe-settings.json、媒体库导出 oneframe-library-backup.json（进度/收藏/标签/隐藏）；设置与媒体库导入解码成功后分别写入 PendingBackupImport.SettingsImport/LibraryImport 待确认状态并弹窗确认（媒体库以现有可见与隐藏媒体 URI 经 LibraryBackup.mergeIntoExisting 预览覆盖/跳过/含标签条数），确认后经导入中禁用防重复再调用 applyBackup 或 importLibraryBackup 并回传已导出或恢复/跳过/标签关联恢复/失败条数，取消仅清空待确认状态；BackupImportConfirmDialog 共用确认弹窗（标题/后果与不可撤销说明、取消/错误色确认按钮、导入中禁用与 48dp 高度、liveRegion 与 stateDescription 语义）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
