module: ui/settings/
level: L2
parent: ../CLAUDE.md
members:
  SettingsLocal.kt: LocalAppSettingsRepository 与 LocalMediaRepository（默认 null，未注入时禁用媒体库备份按钮）CompositionLocal，由 MainActivity 注入
  SettingsScreen.kt: SettingsRoute 入口（Compose 文案经 stringResource 引用 strings_settings 中英 190 key 资源，ThemeGrid/选项标签按资源映射）（汇聚设置仓库、离线模式同步 UpdateManager、观察标签摘要数量与备份回调、rememberLibraryStatsState 统计媒体库并接入 SettingsLibraryStatsSection、读取 LocalThumbnailStore 缓存统计并接入 SettingsCacheSection，接收 onAboutClick/onTagsClick）与私有 SettingsScreen；Scaffold + AppTopBar + SnackbarHost + LazyColumn 分组编排（外观/播放与手势/字幕/屏幕与后台/软件更新/媒体库/关于与数据），含字体大小 FontScaleSection、字幕文字颜色 SubtitleColorSection、播放器屏幕方向 PlayerOrientationSection（跟随系统/锁定横屏/锁定竖屏 ChoiceChip，仅播放页生效）、播放手势 PlayerGestureSettingsSection（横向滑动/双击快进快退/长按倍速三个 SwitchRow 与触觉反馈开关）、播完自动下一集独立 SwitchRow 卡片、倍速范围、双击步长、续播回退 ChoiceChip、字幕大小与背景 ChoiceChip、字幕颜色 SubtitleColorSection（白/黄/青/绿 ChoiceChip）与字幕位置 SubtitlePositionSection（较低/标准/较高 ChoiceChip）、四个 SwitchRow（亮屏/后台播放/自动画中画/仅离线模式）、UpdateSettingsCard 条件展示、媒体库分组的标签管理入口与隐藏的媒体入口（观察 observeHiddenItems 显示已隐藏数量）、媒体库统计概览卡片（总条目/音视频数/总占用/文件夹数 2×2 与占用前三文件夹、空库/加载态，仓库为 null 时隐藏）、清理失效媒体卡片（检查失效媒体按钮、权限/未知安全策略、发现缺失弹确认框说明仅删记录不删文件、确认后 removeMediaByIds 与结果 Snackbar）与缩略图缓存卡片（占用大小/文件数、清除缓存按钮、清除中禁用防重复、Snackbar 结果提示，LifecycleResumeEffect 刷新统计）、关于入口、恢复默认设置卡片（确认对话框、进行中禁用、Snackbar 结果，仅重置设置不影响媒体库）与两处 BackupSection
  SettingsComponents.kt: 设置页无状态控件：ThemeGrid/ThemeCard/ThemeMiniPreview（浅色主题/深色主题两段分组，2 列网格八套主题卡，selectable RadioButton，68dp 真实配色迷你预览、浅色/深色标注、borderSubtle 未选描边与 accent 2dp 选中描边）、FontScaleSection（字体大小四档 ChoiceChip 与说明）、SettingsCard、SettingLabel、SwitchRow（整行 toggleable 开关）、LongPressInfoRow（长按倍速 1.5x/2x/3x）、LanguagePreferenceSection（首选音轨/字幕语言：跟随默认/中文/英语/日语）、AboutEntryRow、TagsEntryRow（48dp 最小高度行：Sell 图标、标题「标签管理」、副标题、可选右侧「N 个标签」计数与 ChevronRight）、HiddenMediaEntryRow（VisibilityOff 图标、标题「隐藏的媒体」、副标题与可选已隐藏计数）、BackupSection（导出/导入按钮与 liveRegion 结果文案）
  SettingsResetSection.kt: 恢复默认设置卡片与 rememberSettingsResetControls（确认弹窗状态、IO resetToDefaults、结果 Snackbar 与进行中禁用）
  SettingsMissingMediaSection.kt: 清理失效媒体卡片与 rememberMissingMediaControls（扫描状态、pendingMissing 确认弹窗、对话框与结果 Snackbar/liveRegion 状态），仓库为 null 时隐藏
  SettingsMissingMediaFormat.kt: 失效媒体扫描与清理提示文案纯函数
  SettingsLibraryStatsSection.kt: 媒体库统计概览卡片与 rememberLibraryStatsState（观察 observeFolders/observeAllItems 经 LibraryStatsPolicy.compute 计算）
  SubtitlePositionSection.kt: 字幕垂直位置三档 ChoiceChip 组件（FlowRow/selectableGroup/stateDescription/48dp）
  SubtitleColorSection.kt: 字幕文字颜色四选一 ChoiceChip 组件（FlowRow/selectableGroup/stateDescription/48dp）
  PlayerGestureSettingsSection.kt: 播放手势设置卡片（三个 SwitchRow 实时写回设置并附说明）
  PlayerOrientationSection.kt: 播放器屏幕方向设置项（SettingLabel + FlowRow 三档 ChoiceChip，selectableGroup/Role/stateDescription 与 48dp 触达，调用 setPlayerOrientation）
  SettingsCacheSection.kt: 缩略图缓存管理卡片与 rememberThumbnailCacheControls（加载统计、清除缓存并刷新、禁用/结果文案状态）以及纯格式化 formatCacheSize
  SettingsCacheFormat.kt: 缩略图缓存大小格式化纯函数（B/KB/MB/GB）
  SettingsBackupSection.kt: 设置与媒体库备份文件读写层（settingsBackupErrorMessage/libraryBackupErrorMessage 按 BackupDecodeError 映射 settings_backup_error_* 中英资源，未知回退原 message）：rememberSettingsBackupControls 封装 CreateDocument/OpenDocument 文件选择器、SettingsBackupControls 回调与文案状态、写 JSON、读 JSON 限 64KB/512KB，设置导出 oneframe-settings.json 后 applyBackup、媒体库导出 oneframe-library-backup.json（v2 进度/收藏/标签）后按 URI 匹配恢复并回传已导出或恢复/跳过/标签关联恢复/失败条数
protocol: 变更时更新此头部，然后检查 CLAUDE.md
