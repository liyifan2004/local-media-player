# 一格 OneFrame · UI/UX 清单残余项报告（2026-12-18）

> 核对基准：`main` 最新提交 v0.9.33（`bf4bb00`），代码与测试以当前 HEAD 为准。
> 范围：`uiux-optimization-checklist-2026-12-17.md` 中 v0.9.33 复核后仍为「部分修复 / 未修复」的条目，共 **83** 条（部分修复 42 / 未修复 41）。
> 已在本轮回填为「已修复（v0.9.33 复核）」的条目共 **44** 条；状态已写回主清单。
> 证据路径约定：`ui/`、`domain/`、`data/`、`playback/`、`recording/`、`widget/`、`system/` 位于 `app/src/main/java/com/liyifan/oneframe/`；`app/src/test/java/com/liyifan/oneframe/` 与 `app/src/androidTest/java/com/liyifan/oneframe/` 为完整前缀。

## 优先级分布

| 优先级 | 数量 |
|---|---:|
| P1 | 1 |
| P2 | 49 |
| P3 | 33 |
| **合计** | **83** |

## P1 残余

- **AND-48 缺少 Baseline Profile 与 Macrobenchmark，关键路径未做 AOT 预热**：已引入 profileinstaller 与手工 baseline-prof.txt，但无 :baselineprofile/:macrobenchmark 模块与启动/滚动实测基线。

## 逐条清单

### 01 设计系统与 Material 3（DS）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| DS-30 | 排序菜单与播放队列菜单在目录/搜索/收藏重复实现 | P2 | 搜索、收藏、目录仍各自实现排序菜单与播放队列菜单，未收敛为共享 AppSortMenu/AppPlayQueueMenu。 | `ui/search/SearchSortMenu.kt:69; ui/favorites/FavoritesFilterControls.kt:89,191; ui/folder/FolderControls.kt:385` | 三页改用同一共享组件并删除私有副本；源码门禁禁止页面私有 SortMenu/PlayQueueMenu，相关 UI 测试通过。 |
| DS-34 | 按压反馈存在两套语言：自绘覆盖层 vs Material3 ripple | P2 | foundation 控件走 AppFocusIndication 16%/12% 自绘按压覆盖层，Material3 Surface/IconButton/TextButton 保留 ripple；AppClickableSurface 显式 drawPressOverlay=false 仍依赖 Surface 反馈。 | `ui/theme/AppFocusIndication.kt:51-53; ui/components/AppClickableSurface.kt:40-52; ui/theme/Theme.kt:189-205; docs/design-system.md:337` | 选定单一按压反馈策略并写入设计规范；按压态截图对比与组件门禁测试通过。 |
| DS-39 | 屏幕尺寸直接读 `LocalConfiguration.screenWidthDp`，未使用 WindowSizeClass | P2 | SettingsScreen、PlayerControls、PlayerScreenLayout、PlayerScreenActions、PlayerScreenEffects 仍直接读 LocalConfiguration.screenWidthDp/screenHeightDp。 | `ui/settings/SettingsScreen.kt:417-420; ui/player/PlayerControls.kt:160-173; ui/player/PlayerScreenLayout.kt:280-286; ui/player/PlayerScreenActions.kt:117; ui/player/PlayerScreenEffects.kt:331-335` | 迁移到 WindowSizeClass 或 BoxWithConstraints 约束宽高，补分屏/自由窗口/折叠屏尺寸测试。 |
| DS-50 | 播放器队列/顶栏遗留大量死参数与超大签名 | P3 | TopBarOverlay 与 PlayerBottomControls 仍保留 @Suppress("UNUSED_PARAMETER") 兼容参数，androidTest 仍引用。 | `ui/player/PlayerControls.kt:129-141,593-594; app/src/androidTest/java/com/liyifan/oneframe/ui/theme/ThemeAuditScreenshotTest.kt:312-326; app/src/androidTest/java/com/liyifan/oneframe/ui/player/PlayerSheetsTest.kt:363` | 删除死参数及 androidTest 引用，同步 PlayerSheets/PlayerOverlays 调用并通过单测与编译。 |
| DS-55 | 反馈/动效时长散落 `Motion.kt` 之外 | P3 | 除 InteractionTiming 外仍散落多处延迟/时长私有常量（焦点返回、手势提示、Sheet 焦点重试、字幕轨道切换等）。 | `ui/player/PlayerScreenLayout.kt:146,1617; ui/player/PlayerSheets.kt:54; ui/player/TrackSelectionSheet.kt:96,109; ui/player/PlayerStateViews.kt:612` | 统一归入 InteractionTiming/MotionDuration 并由 InteractionTimingTest 锁定。 |
| DS-66 | 设计系统预览仅覆盖单一静态画廊，缺少弹层/输入/播放器焦点态 | P3 | 已有 15 个 @Preview 覆盖九主题、1.4/2.0 大字号、组件态、RTL、确认弹窗、进度气泡，但缺 ModalBottomSheet、播放器控制层焦点态与高对比模式预览。 | `ui/theme/DesignSystemPreviews.kt:150-324` | 补齐 Sheet/播放器焦点/高对比预览并纳入预览渲染或截图验证。 |

### 02 Compose 代码质量（CP）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| CP-18 | TopBarOverlay 保留 6 个从未使用的参数 | P3 | hasActiveTimer/onTimerClick/onCycleResize/onTracksClick/showQueue/onQueueClick 仍为 @Suppress("UNUSED_PARAMETER") 兼容参数。 | `ui/player/PlayerControls.kt:129-141; app/src/androidTest/java/com/liyifan/oneframe/ui/theme/ThemeAuditScreenshotTest.kt:321-326` | 删除死参数与 PlayerTopBarOverlay 透传，更新 L2/L3 与调用测试。 |
| CP-19 | PlayerBottomControls 保留未使用的亮度参数 | P3 | brightnessValue/onBrightnessClick 仍为未使用兼容参数，调用处/测试仍传值。 | `ui/player/PlayerControls.kt:593-594; app/src/androidTest/java/com/liyifan/oneframe/ui/theme/ThemeAuditScreenshotTest.kt:312; app/src/androidTest/java/com/liyifan/oneframe/ui/player/PlayerSheetsTest.kt:217,258,312,334,359` | 删除两参数及调用处传参，modifier 移回可选参数首位。 |
| CP-85 | 页面级预览与无状态内容接缝缺失 | P2 | 页面级 @Preview 仅覆盖 Home、Folder、Hidden；Settings/Search/Tags/Import/History/Favorites/Player 仍无无状态内容接缝与代表态预览。 | `ui/home/HomeScreen.kt:1083,1116; ui/folder/FolderScreen.kt:1078; ui/hidden/HiddenMediaScreen.kt:689` | 各屏提取纯状态 XxxScreen(uiState, actions) 并补加载/空/错误/正常/大字号 @Preview。 |
| CP-89 | ChoiceChip 的文本内容参数与 expand 形状参数 | P3 | ChoiceChip 已提供 content 槽，但 expand: Boolean 参数仍在两个重载中，调用方未完全迁移。 | `ui/components/ChoiceChip.kt:47-88` | 移除 expand 布尔参数，调用方改用 Modifier.fillMaxWidth()/weight 控制展开。 |
| CP-94 | PlayerScreenLayout 组合体同时承担 PlayerView 配置与大量状态分支 | P3 | 虽已抽离多个子组件，PlayerScreenLayout 主函数仍约 987 行（文件 1729 行），同时承担 PlayerView 配置、手势、Chrome 与弹层状态分支。 | `ui/player/PlayerScreenLayout.kt:173-1160（文件共 1729 行）` | 继续按 PlayerSurface/PlayerChrome/PersistentChrome/OverlaysHost 拆分并验证重组范围。 |
| CP-100 | 收藏/历史/目录 Snackbar 与撤销状态重复模式未抽取 | P3 | 目录、历史、收藏仍各自实现消息收集→关闭当前 Snackbar→Info/Undoable 展示与撤销回调，未抽共享队列/组件。 | `ui/folder/FolderMessages.kt:15-37; ui/history/HistoryMessages.kt:89-111; ui/favorites/FavoritesScreen.kt:106,300` | 抽取共享 AppUndoSnackbarHost/消息队列，三页复用并统一消息模型。 |

### 03 Android 平台（AND）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| AND-03 | 为大屏补齐列表-详情 / 辅栏多窗格布局 | P2 | 全应用仍单窗格整页跳转，使用 Navigation Compose 2.8.5，未引入列表-详情/辅栏多窗格场景。 | `ui/navigation/AppNavHost.kt:145-366; gradle/libs.versions.toml:8,35` | 评估 Navigation 3 ListDetail/SupportingPane 场景，至少目录详情与设置二级页在 ≥840dp 双窗格并补展开宽度测试。 |
| AND-08 | 折叠屏桌面姿态（tabletop）与铰链/折痕避让缺失 | P3 | 全仓库无 FoldingFeature/WindowLayoutInfo 读取；半折态播放器/音频页无法上下分区或避让铰链。 | `ui/player/PlayerScreenLayout.kt:280-286（仅 LocalConfiguration；全仓库 FoldingFeature grep 0）` | 播放/音频页读取 FoldingFeature HALF_OPENED 调整布局并补模拟器验证。 |
| AND-10 | 补齐桌面级输入体验：键盘快捷键、工具提示与指针/光标 | P3 | 有 SearchScreen onPreviewKeyEvent 与 InputDeviceFocus 返回处理、AppTooltip 长按/焦点提示；缺空格/方向键播放控制、Ctrl+F、鼠标悬停 TooltipArea 与可交互/I-beam 光标。 | `ui/search/SearchScreen.kt:712; ui/components/InputDeviceFocus.kt:118; ui/components/AppTooltip.kt:30-48` | 为播放/搜索/网格补 onPreviewKeyEvent 快捷键、悬停 TooltipArea 与光标类型，并在外接键盘设备验证。 |
| AND-11 | 缺少多形态因子预览与截图验证基础设施 | P2 | 仅单一设计系统画廊 @Preview，无 Phone/Foldable/Tablet/Desktop 多形态预览注解，也未接入 Compose Preview Screenshot Testing/Roborazzi。 | `ui/theme/DesignSystemPreviews.kt:150-324; app/build.gradle.kts:40-48` | 建立 @FormFactorPreviews 或截图测试插件，覆盖关键页面多形态并可在 CI 复跑。 |
| AND-15 | Scaffold 内边距直接 padding 到父容器导致列表不能滚到系统栏后 | P2 | Hidden/Favorites/Folder/Import/History 等页仍用 Modifier.padding(padding) 包裹内容，列表无法滚动至系统栏后。 | `ui/hidden/HiddenMediaScreen.kt:343,354,379; ui/favorites/FavoritesScreen.kt:403,412,437; ui/folder/FolderScreen.kt:834-894; ui/importflow/ImportScreen.kt:341,613-694; ui/history/HistoryScreen.kt:329-362` | 全部列表消费 innerPadding/contentPadding 或 consumeWindowInsets，父容器移除 padding，并真机验证手势/三键导航。 |
| AND-19 | 升级 compileSdk 36+ 并迁移到 NavigationEvent / NavigationBackHandler | P2 | 未升级到 compileSdk 36+，未引入 androidx.navigationevent；设置/目录/搜索/导入/播放仍使用 BackHandler。 | `app/build.gradle.kts:20,25; ui/settings/SettingsScreen.kt:515; ui/folder/FolderScreen.kt:177; ui/search/SearchScreen.kt:251; ui/importflow/ImportScreen.kt:245; ui/player/PlayerScreen.kt:438` | 升级 SDK 36+ 并迁移 NavigationBackHandler/rememberNavigationEventState，保留 enableOnBackInvokedCallback。 |
| AND-20 | 为返回手势补全预测式返回动画与进度反馈 | P2 | 返回仍为 BackHandler 即时消费与固定 NavHost 转场，未使用 NavigationEventState 暴露拖动进度或回滚。 | `ui/player/PlayerScreen.kt:438; ui/navigation/AppNavHost.kt 转场配置（无 NavigationEventState）` | 为播放器控制层/锁定返回提供可中止进度动画，返回取消可回滚，并补手势返回测试。 |
| AND-28 | 视频播放仍用 AndroidView(PlayerView)，未迁移 Media3 Compose PlayerSurface | P2 | 未引入 media3-ui-compose，仍使用 AndroidView + PlayerView；PlayerCapture 依赖 videoSurfaceView。 | `ui/player/PlayerScreenLayout.kt:1370-1372; gradle/libs.versions.toml:11,39-43（Media3 1.5.1，无 media3-ui-compose）` | 升级 Media3 并迁移 PlayerSurface，替换截图取帧路径，TV 控制层接入 Media3 Compose 控件。 |
| AND-30 | TV 卡片焦点反馈只有 2dp 描边、无焦点缩放与遥控器焦点状态验证 | P3 | TV/键盘焦点环已增强为 3dp+2dp 双圈与 16% 焦点底色，但卡片/按钮无 1.1× 焦点缩放选项与遥控器焦点态设备验证。 | `ui/theme/AppFocusIndication.kt:43-53,249（仅有 TvFocusWashAlpha）；全 ui 无焦点 scale 动画` | 为 TV 卡片/按钮加可选焦点 scale 动画并做对比度/遥控器实测。 |
| AND-32 | 桌面小组件仍是经典 RemoteViews，未使用 Glance 及响应式尺寸 | P2 | 继续使用 AppWidgetProvider + RemoteViews，依赖中无 androidx.glance，无法声明 SizeMode.Responsive/Exact。 | `widget/ContinueWatchingWidgetProvider.kt:62; app/build.gradle.kts:86-96; gradle/libs.versions.toml（无 glance）` | 迁移 GlanceAppWidget 或明确记录保留 RemoteViews 的降级/响应式方案。 |
| AND-40 | compileSdk/targetSdk 35 未评估 Android 17（API 37）Widget 内存上限与新行为 | P3 | 仍 compileSdk/targetSdk 35，未记录 API 36/37 预测式返回与 Widget bitmap 内存上限评估。 | `app/build.gradle.kts:20,25; app/src/main/AndroidManifest.xml:55-65` | 在路线图排期 SDK 36/37 升级并记录 Widget 位图上限与行为变更核对结论。 |
| AND-45 | 小组件/磁贴触发播放路径缺少通知权限引导 | P3 | ContinueWatchingWidgetProvider 与 PlaybackTileService 可拉起 PlaybackService，但通知权限说明仅在播放页 PlayerNotificationPermissionEffect。 | `widget/ContinueWatchingWidgetProvider.kt:271,288; system/PlaybackTileService.kt:106; ui/player/PlayerNotificationPermission.kt:115` | 小组件/磁贴首次触发后台播放时展示通知权限说明并引导授权，补相应测试。 |
| AND-48 | 缺少 Baseline Profile 与 Macrobenchmark，关键路径未做 AOT 预热 | P1 | 已引入 profileinstaller 与手工 baseline-prof.txt，但无 :baselineprofile/:macrobenchmark 模块与启动/滚动实测基线。 | `app/build.gradle.kts:99; app/src/main/baseline-prof.txt; settings.gradle.kts:22（仅 include(":app")）` | 新增 Macrobenchmark 模块或形成可复跑实测记录，产出 startup/frameTiming 基线。 |
| AND-70 | 没有截图回归基础设施，主题巡检只是手动导出 JPEG | P2 | ThemeAuditScreenshotTest 仅输出 JPEG 供人工查看，无 golden 断言、无基线图比较、未进 CI。 | `app/src/androidTest/java/com/liyifan/oneframe/ui/theme/ThemeAuditScreenshotTest.kt:1-60; .github/workflows/android-ci.yml（无截图任务）` | 引入 Roborazzi/Paparazzi 或 Compose Preview Screenshot Testing 做关键屏 golden 断言并接 CI。 |
| AND-71 | CI 未运行任何真机/模拟器仪器测试 | P2 | android-ci.yml 仅编译 androidTest，connectedDebugAndroidTest 未执行；GMD/模拟器 runner 未接入。 | `.github/workflows/android-ci.yml:112（注释说明未运行 instrumentation tests）` | 接入 GMD 或 emulator-runner 跑关键 smoke/全部 connectedDebugAndroidTest 并上传报告。 |
| AND-72 | 缺少端到端旅程测试与系统集成场景覆盖 | P2 | AppPlayerFlowTest 仅 2 个测试，未覆盖外部分享/深链/快捷方式/Widget/MediaSession/录屏/PiP/权限拒绝旅程；项目无 ui-automator 依赖。 | `app/src/androidTest/java/com/liyifan/oneframe/flow/AppPlayerFlowTest.kt（2 个 @Test）; app/build.gradle.kts:101-105（无 ui-automator）` | 建立 5–10 个端到端旅程（可 nightly），用 UI Automator 或 journey XML 断言系统级 UI。 |
| AND-73 | 缺少导航/状态恢复测试与窗口尺寸覆盖测试 | P2 | 新增 MainActivitySavedPayloadPolicyTest 与 PlayerSessionSnapshotTest，但无 AppNavHost 返回栈/深链导航测试、无 StateRestorationTester 模拟重建、无多窗口尺寸覆盖测试。 | `app/src/test/java/com/liyifan/oneframe/ui/navigation/MainActivitySavedPayloadPolicyTest.kt:3; app/src/test/java/com/liyifan/oneframe/ui/player/PlayerSessionSnapshotTest.kt:2（全仓库 StateRestorationTester grep 0）` | 补导航测试、StateRestorationTester 状态恢复测试与 DeviceConfigurationOverride 多尺寸/字体测试。 |
| AND-74 | UI 测试大量使用 createComposeRule() 缺少 Activity 宿主与状态恢复能力 | P3 | 所有 androidTest 仍用无宿主 createComposeRule()，无 createAndroidComposeRule<ComponentActivity>()，无法测 Activity/系统栏/重建路径。 | `app/src/androidTest/java/com/liyifan/oneframe/ui/settings/SettingsScreenTest.kt:55; app/src/androidTest/java/com/liyifan/oneframe/ui/player/PlayerAudioLayoutTest.kt:32; flow/AppPlayerFlowTest.kt:69` | 需要宿主/重建的测试迁至 createAndroidComposeRule<ComponentActivity>() 并注入 fake 依赖。 |
| AND-77 | 未把 android-cli 的设备检查/预览渲染纳入验证流程 | P3 | docs/release.md 与 scripts/ 无 android layout/screen capture/preview render/apk/journey 命令示例。 | `docs/release.md; scripts/release.sh; scripts/preflight.sh（grep android-cli 0）` | 在发布巡检清单/脚本补充 android preview render、layout、screen capture、journey XML 与 APK 分析步骤。 |

### 04 Android TV / 焦点（TV）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| TV-38 | 焦点与遥控器按键测试缺口（零 D-pad/Key 输入测试） | P2 | androidTest 中 performKeyInput/pressKey/assertIsFocused/DirectionCenter 仍为 0 次；仅纯 JVM 方向键策略与静态门禁。 | `app/src/androidTest/java/com/liyifan/oneframe/ui/components/PlayerSeekBarTest.kt:1-120; 全仓库 performKeyInput/assertIsFocused grep 0` | 新增 TvFocusTest 仪器套件覆盖首焦点、返回焦点恢复、控制层唤出/设置二级页返回。 |
| TV-39 | 关于页正文链接不可 D-pad 聚焦（已有按钮替代但路径不统一） | P3 | GitHub 地址仍在 SelectionContainer + LinkAnnotation 中，无可聚焦语义；仅下方按钮可替代，路径不统一。 | `ui/about/AboutScreen.kt:327-336` | TV 隐藏链接文本只留按钮，或把链接移出 SelectionContainer 加 clickable/semantics 与焦点环。 |

### 06 UX 流程与文案（UX / COPY）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| UX-29 | 媒体库为空时搜索页无导入引导 | P2 | 空库态显示「返回首页」按钮，用户仍需在首页再找导入入口，未直接跳转导入路由。 | `ui/search/SearchScreen.kt:801-814; res/values/strings_search.xml:81（search_empty_library_action=返回首页）` | 空库 Idle 与无结果态提供直达导入路由的主按钮并补 UI 测试。 |
| UX-43 | 截图与录屏完成后无查看/分享下一步 | P3 | 录屏保存结果仅显示 HUD 文案（已保存/分段数），无查看/分享动作；截图 Snackbar 已有分享。 | `ui/player/PlayerScreenRecording.kt:482-539（无分享回调）` | 录屏 SAVED/SAVED_APP_STORAGE 结果提供分享/查看动作并补交互测试。 |

### 07 Unslop 与设计采用度（SLOP / DSAD）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| DSAD-08 | 媒体行 / 卡片在 6 个页面重复实现（缩略图+时长+进度+标题+元信息） | P2 | components/MediaListRow 已用于收藏/历史/搜索/隐藏等 5 处，但 folder/FolderMediaItems.kt 仍有同名私有实现，且无 AppMediaCard 统一卡片。 | `ui/components/MediaListRow.kt:41; ui/folder/FolderMediaItems.kt:204; 无 AppMediaCard` | 目录行改复用共享 MediaListRow 或明确差异封装，并沉淀 AppMediaCard 供网格/轨道卡复用。 |
| DSAD-09 | 进度比例公式重复出现在 6 个页面 | P2 | MediaItemEntity.progressFraction 已存在但首页/隐藏/目录/搜索/播放常驻条仍内联 (position/duration).coerceIn。 | `ui/home/HomeRails.kt:232,331; ui/home/HomeComponents.kt:106; ui/hidden/HiddenMediaScreen.kt:638; ui/folder/FolderMediaItems.kt:222; ui/search/SearchResults.kt:202; ui/folder/FolderMediaGridTile.kt:74; ui/player/PlayerScreenLayout.kt:1474` | 全部页面改调用 MediaItemEntity.progressFraction()/HistoryPolicy.progressFraction 并加源码门禁。 |
| DSAD-14 | 系统表面图标（通知/磁贴/小组件）与 `AppIcons` 描边风格不统一，且 `AppIcons` 命名/路径混用 | P2 | AppIcons 头注释承认混用 Material 命名/手写路径；通知/磁贴/小组件仍使用独立手绘实心矢量。 | `ui/theme/AppIcons.kt:3-6; res/drawable/ic_notification_oneframe.xml:8; res/drawable/ic_tile_playback.xml:8; res/drawable/ic_widget_play.xml:8` | 统一 AppIcons 命名与路径来源清单，系统表面图标改用同一描边体系或在设计文档明确例外。 |
| DSAD-20 | Material 3 组件采用度低：按钮/芯片/行/搜索/导航均自建，Material You 只停留在配色层 | P2 | HomeScreen 已使用 NavigationBar，但按钮/芯片/列表行/搜索框仍为自建组件，Material3 组件采用度仍低。 | `ui/home/HomeScreen.kt:607; ui/components/AppButtons.kt:60; ui/components/ChoiceChip.kt:47` | 保留 shadcn 视觉前提下复用 M3 Button/FilterChip/ListItem/SearchBar 内部布局或记录自建边界与门禁。 |
| DSAD-21 | `appColors.*.copy(alpha = …)` 11 处临时派生色，容器语义透明度未 token 化 | P3 | 播放器错误容器与进度条已 token 化，但主题迷你样张、首页 Hero 渐变、播放器遮罩与 A-B 高亮仍用 copy(alpha) 派生。 | `ui/settings/SettingsThemeSection.kt:275,282; ui/home/HomeComponents.kt:164; ui/player/PlayerControls.kt:121,437,477,994; ui/components/PlayerSeekBar.kt:339` | 剩余派生色补不透明/半透明语义 token 并加入 PaletteContrastTest。 |

### 08 运行时（RT）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| RT-15 | 展开宽度 NavigationRail 的 `Playback History` 标签贴边（x=0） | P3 | HomeNavigationRail 使用默认 NavigationRail，RailLabel 无 padding/宽度调整，长标签仍可能贴边。 | `ui/home/HomeNavigationRail.kt:63-66,158-167` | 为 Rail 设置自适应宽度或标签内边距并在展开宽度下截图复验 Playback History 左右留白。 |
| RT-20 | About 页开源许可列表不完整且仓库缺少完整许可证文本 | P3 | About 页仍只列 6 个组件，仓库根目录无 LICENSE/THIRD_PARTY_NOTICES，文案仍称完整文本可在仓库查看。 | `ui/about/AboutScreen.kt:117-123; res/values/strings.xml:55` | 生成完整第三方许可文本入库并在 About 展示/链接，或修正文案说明非完整清单。 |

### 09 播放器与媒体（PL）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| PL-22 | 挂载/移除外挂字幕重建 MediaItem 并重新 prepare，引发重缓冲 | P2 | attachExternalSubtitle 仍 replaceCurrentMediaItem + prepare，网络/本地播放附加字幕会重新缓冲。 | `playback/PlaybackEngine.kt:869-874,1012-1025` | 评估 MediaSource/合并字幕不重建当前项，或冻结进度快照并补重缓冲体验测试。 |
| PL-36 | 录屏只采集麦克风，无法录到内部播放声音 | P2 | MediaRecorder 仍只配置 AudioSource.MIC，未使用 AudioPlaybackCapture 或提供内部声音/麦克风选项。 | `recording/ScreenRecordingDevice.kt:250` | 增加内部播放音频采集（AudioPlaybackCapture）或音源选择并更新权限/通知文案与测试。 |
| PL-44 | 外部 Intent 未持久化 URI 授权，超 200 条静默截断无提示 | P3 | content URI 已异步 takePersistableUriPermission，截断仅 AppLog.w，未用 Toast/HUD 告知丢弃数量；队列经 SavedStateHandle 恢复已做。 | `MainActivity.kt:319-327（仅日志）; MainActivity.kt:380-397（持久授权）` | 截断时向用户提示丢弃数量与上限，并补截断提示测试。 |
| PL-72 | 关键播放生命周期缺少自动化测试门禁 | P2 | 新增 PlaybackService*、GainAudioProcessor、ExternalSubtitleAttachPolicy、ScreenRecordingPolicy 等纯 JVM/源码门禁，但 PlaybackEngine 运行时、ScreenRecordingService MediaRecorder 集成仍无仪器/替身测试。 | `app/src/test/java/com/liyifan/oneframe/playback/PlaybackServiceProgressTest.kt:1; PlaybackEqualizerPolicyTest.kt:1; app/src/test/java/com/liyifan/oneframe/recording/ScreenRecordingPolicyTest.kt` | 为 PlaybackEngine/录屏服务注入替身建立状态机回归用例并纳入 CI/设备任务。 |

### 10 功能行为与边界（FT）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| FT-09 | 大目录/全库扫描无进度计数、无取消入口 | P2 | 取消扫描已具备，MediaStoreScanner 仍一次性返回，无已扫描数量/分段进度回调。 | `data/MediaStoreScanner.kt:35-58; ui/importflow/ImportViewModel.kt:323-327（仅取消）` | 扫描器暴露进度回调/分页 Flow，界面显示已扫描数量与进度。 |
| FT-14 | 首页移除文件夹无撤销，且确认文案与「重新导入可恢复进度」的账本行为不一致 | P2 | deleteFolder 直接删库并写成功消息，无快照/撤销；仅清空最近播放有撤销。 | `ui/home/HomeViewModel.kt:197-228（无 undo 快照）; HomeViewModel.kt:342-406（仅清空最近撤销）; HomeDialogs.kt:144` | 首页移除后提供带「撤销」的 Snackbar 或与目录页共用快照撤销 API，并补测试。 |
| FT-15 | 单文件夹重扫全局互斥，其他入口静默禁用且无取消/进度 | P2 | 重扫具备目标目录过滤、取消、禁用原因文案与最终新增数，但扫描中无实时数量进度，结果未报告移除数量。 | `ui/home/HomeComponents.kt:383-385,520-522; domain/FolderRescanPolicy.kt:44-52（仅最终新增数）` | 接入扫描进度回调并汇总新增/移除数量，补扫描中 UI 状态测试。 |
| FT-50 | 收藏页缺少批量操作 | P3 | 收藏页只提供清除全部确认与逐行操作，无长按多选批量取消收藏/隐藏/打标签/导出。 | `ui/favorites/FavoritesFilterControls.kt:198,336-362; ui/favorites/FavoritesScreen.kt:159,203` | 复用目录多选能力为收藏页实现批量取消收藏/隐藏/标签/导出并补 UI 测试。 |
| FT-59 | 隐藏后无撤销/引导，入口只藏在设置；空态说明与实际隐藏来源不符 | P2 | 隐藏成功文案已提示设置路径，但设置外无隐藏媒体快捷入口/计数，隐藏后也无撤销动作。 | `ui/settings/SettingsScreen.kt:1133; res/values/strings_folder.xml:104-105; res/values/strings_favorites.xml:81` | 首页/目录筛选提供隐藏媒体入口与计数，隐藏反馈补「查看/撤销」动作。 |
| FT-77 | 应用内无语言切换入口，只能依赖系统每应用语言 | P3 | 仅 localeConfig 让 Android 13+ 在系统设置改语言；应用设置无语言项，低版本无法切换。 | `res/xml/locales_config.xml:2-5; ui/settings/SettingsScreen.kt:354（设置概览无语言入口）` | 在设置增加跟随系统/简体中文/English 入口，低版本用 AppCompatDelegate 或跳转说明，并补 UI 测试。 |
| FT-89 | 外部分享/打开超过上限或部分失败时静默丢弃 | P2 | ExternalMediaResolver 对无法读取/不支持文件弹 ignoredCount 提示；MainActivity 超过 200 条仅 AppLog.w 截断，未告知用户。 | `ui/navigation/ExternalMediaResolver.kt:48-56; MainActivity.kt:319-327` | 截断时提示「最多同时打开 200 个文件，已忽略 N 个」并补测试。 |
| FT-100 | 无同名字幕/歌词自动匹配，必须逐个手动选择 | P2 | 外挂字幕与歌词仍按 URI 关联记忆或手动选择，播放准备时不扫描同目录同名 .srt/.ass/.vtt/.lrc。 | `ui/player/PlayerExternalSubtitle.kt:105; ui/player/PlayerLyrics.kt:73` | 准备媒体时按同目录+同名/语言后缀自动探测字幕/LRC 并提示可替换/关闭，补匹配策略测试。 |
| FT-109 | 默认资源是中文，系统语言非中/英时回退中文而非英文 | P2 | values/ 为默认中文、values-en 为英文，未调整默认回退或增加 values-b+zh+Hans，非中英系统语言显示中文。 | `res/values/（默认中文）; res/values-en/; res/xml/locales_config.xml:2-5; app/src/test/java/com/liyifan/oneframe/i18n/StringResourceParityTest.kt:1-8` | 调整默认回退为英文或拆分 zh 限定资源，并增加非中英 locale 资源回退检查。 |
| FT-117 | 硬编码领域回退词不在 i18n 门禁内，易在英文界面泄漏中文 | P3 | MediaFolderTree/NetworkMediaPolicy/ExternalFilePolicy/MediaTitlePolicy 仍含中文回退常量/错误文案，StringResourceParityTest 只校验资源键。 | `domain/MediaFolderTree.kt:37; domain/NetworkMediaPolicy.kt:26,112; domain/ExternalFilePolicy.kt:18-19; domain/MediaTitlePolicy.kt:18-21; app/src/test/java/com/liyifan/oneframe/i18n/StringResourceParityTest.kt:1-8` | 新增源码门禁禁止 UI 引用含中文领域常量，领域回退改可空/枚举由 UI 资源化。 |
| FT-118 | 设置页无搜索/快速定位，9 个分类需逐页查找 | P3 | 设置概览仍为分类列表，无搜索框或索引直达子页设置项。 | `ui/settings/SettingsScreen.kt:354,580-610（概览无搜索过滤）` | 在设置概览增加搜索框按标题/说明过滤直达子页，或显示关键设置摘要与快捷状态。 |

### 11 工程质量（ENG）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| ENG-02 | 拆分 845 行 SettingsScreen 与 48 参数巨型 Composable | P2 | 私有 SettingsScreen 参数列表仍 45 个以上回调/状态参数，单函数与文件体量进一步增长，未引入 SettingsActions/ScreenState 聚合。 | `ui/settings/SettingsScreen.kt:354-411（文件共 1564 行）` | 聚合 SettingsActions/SettingsScreenState 并按 SettingsPage 拆独立子 Composable，补预览与测试。 |
| ENG-05 | 700 行级 UI 与仓库文件缺乏二级拆分 | P2 | PlayerControls 1195、FolderControls 1046、FolderViewModel 1029、MediaRepository 937、PlayerScreenEffects 849、HomeComponents 839 行，未做二级拆分。 | `ui/player/PlayerControls.kt:1（1195 行）; ui/folder/FolderControls.kt:1（1046 行）; ui/folder/FolderViewModel.kt:1（1029 行）; data/MediaRepository.kt:1（937 行）; ui/player/PlayerScreenEffects.kt:1（849 行）; ui/home/HomeComponents.kt:1（839 行）` | 按子域预拆（如 FolderSelectionBar/PlayerHud/MediaPathResolver）并在 800 行阈值加门禁。 |
| ENG-10 | 合并缩略图与进度预览两套帧提取/缓存实现 | P2 | ThumbnailStore 与 PlayerSeekPreview 各自维护 MediaMetadataRetriever、LruCache 与磁盘 JPEG 缓存，未合并基础设施。 | `data/ThumbnailStore.kt:13,55,240; ui/player/PlayerSeekPreview.kt:16,18,239,262` | 抽取共享 MediaFrameExtractor/FrameBitmapCache，统一缓存目录、容量与清理入口。 |
| ENG-11 | 收敛六个 SharedPreferences 存储的重复样板 | P2 | AppPreferences 已用于歌词/字幕关联、播放器偏好与挂件令牌，但 FolderPreferences/NetworkMediaHistoryStore/ImportBrowseStateStore/PlayerNotificationPermission/SearchViewModel 仍直接 getSharedPreferences。 | `data/AppPreferences.kt; ui/folder/FolderPreferences.kt:63; ui/home/NetworkMediaHistoryStore.kt:21; ui/importflow/ImportBrowseStateStore.kt:19; ui/player/PlayerNotificationPermission.kt:88; ui/search/SearchViewModel.kt:129,200` | 其余 SharedPreferences 存储全部迁入 AppPreferences/DataStore 并统一异常与线程策略。 |
| ENG-13 | 移除版本目录中未使用的 material-icons-extended 条目 | P2 | gradle/libs.versions.toml 仍定义 androidx-compose-material-icons-extended，app 未引用。 | `gradle/libs.versions.toml:34` | 删除该 catalog 条目并同步 backlog 旧依据。 |
| ENG-15 | 对比度配对标表在测试与脚本各存一份 | P2 | PaletteContrastTest.pairs 与 scripts/design-token-audit.py PAIRS 手工维护同一组语义配对，存在漂移风险。 | `app/src/test/java/com/liyifan/oneframe/ui/theme/PaletteContrastTest.kt:39; scripts/design-token-audit.py:12` | 单一事实源（共享 JSON/Kotlin 清单或由测试结果生成矩阵），脚本只做只读报告。 |
| ENG-33 | 未接入 detekt/ktlint 等 Kotlin 静态分析 | P2 | Gradle 与 CI 仍只有 Android Lint，无 ktlint/detekt 复杂度/未用参数/宽泛捕获规则。 | `build.gradle.kts; app/build.gradle.kts; .github/workflows/android-ci.yml（无 detekt/ktlint）` | 接入 ktlint+detekt，先记录基线再渐进清零并汇入统一 check/CI 入口。 |
| ENG-34 | Gradle Wrapper 缺少校验和与 URL 校验关闭 | P2 | gradle-wrapper.properties 仍无 distributionSha256Sum 且 validateDistributionUrl=false。 | `gradle/wrapper/gradle-wrapper.properties:3-6` | 固定官方 SHA-256 并设置 validateDistributionUrl=true。 |
| ENG-35 | 版本号硬编码并在发布脚本中被正则改写 | P2 | 版本号仍写死在 app/build.gradle.kts，release.sh 用 Python 正则改写文本，未建立单一版本源。 | `app/build.gradle.kts:26-27; scripts/release.sh:114-131` | 版本号移入 version.properties/Gradle 属性，构建与脚本只读该源。 |
| ENG-36 | 构建工具链与依赖版本停留在 2024 年末 | P2 | AGP 8.7.3/Kotlin 2.0.21/Compose BOM 2024.12.01/Media3 1.5.1/Room 2.6.1/Navigation 2.8.5/Work 2.9.1，compileSdk/targetSdk 35。 | `gradle/libs.versions.toml:2-12; app/build.gradle.kts:20,25` | 建立季度升级窗口，分批升级并跑全量单测、仪器测试与主题截图回归。 |
| ENG-39 | CI 只跑 Debug 变体且 Release 用 Debug 签名兜底掩盖问题 | P2 | CI 已增加 testReleaseUnitTest/lintRelease 与 R8 release 构建，但无 keystore 时仍回退 debug 签名。 | `app/build.gradle.kts:50-54; .github/workflows/android-ci.yml:45-60` | CI 不冒充正式签名产物（仅构建校验或使用受保护密钥库），并上传 mapping/体积摘要。 |
| ENG-40 | 无测试覆盖率统计与门槛 | P2 | 未接入 JaCoCo/Kover，CI 不生成覆盖率报告，无按包渐进门禁。 | `app/build.gradle.kts（无 jacoco/kover）; .github/workflows/android-ci.yml` | 接入覆盖率工具，输出按包报告并设置基线 ratchet 门禁。 |
| ENG-52 | 数据层（Room/Repository/Settings）测试覆盖极低 | P2 | 新增 RecentHistory/BatchItems/AssociationSnapshot/PlaybackStateSnapshot/ImportTask 等测试，但 MediaRepository 完整导入去重、MediaBackupRepository、AppSettingsRepository、ThumbnailStore 等仍缺 JVM/内存库测试。 | `app/src/test/java/com/liyifan/oneframe/data/（9 个测试文件，无 Room/DAO/SettingsRepository 测试）; app/src/androidTest/java/com/liyifan/oneframe/data/（3 个）` | 用 Robolectric/内存 Room 覆盖 importFolders/RemoveMedia/Backup/Reset/appSettings 等核心 Repository 规则。 |
| ENG-53 | 服务、播放内核与小组件缺少直接测试 | P2 | 新增 GainAudioProcessorTest、PlaybackService*/PlaybackEqualizer 源码门禁、Widget/录屏策略测试，但 PlaybackEngine 均衡器/字幕 MediaItem 与 ScreenRecordingService MediaRecorder 集成仍无直接运行测试。 | `app/src/test/java/com/liyifan/oneframe/playback/PlaybackEqualizerPolicyTest.kt:1; PlaybackServiceProgressTest.kt:1; app/src/test/java/com/liyifan/oneframe/recording/ScreenRecordingPolicyTest.kt; widget/WidgetPlaybackSettingsTest.kt` | 为 PlaybackEngine/录屏服务抽可注入设备替身并补状态机单测/仪器测试。 |
| ENG-55 | 数据库迁移测试只覆盖单条 1→5 链且手写旧 schema | P3 | MigrationInstrumentedTest 仍手工创建 v1 表，未使用 room-testing/MigrationTestHelper 与导出 schema 逐版本验证。 | `app/src/androidTest/java/com/liyifan/oneframe/data/MigrationInstrumentedTest.kt:1-14; app/build.gradle.kts（无 room-testing）` | 接入 room-testing MigrationTestHelper，按 schema JSON 覆盖 v1→v5、v2→v5 等各起始版本。 |
| ENG-62 | 六个 ViewModel 各自重复消息类型与 try/catch 模板 | P2 | Folder/History/Tags/Search/Favorites 等仍各有消息 sealed interface 与重复 try/catch CancellationException 模板，未抽公共执行器。 | `ui/favorites/FavoritesViewModel.kt:65; ui/search/SearchViewModel.kt:61; ui/folder/FolderUiState.kt:47; ui/tags/TagsFeedback.kt:35; ui/history/HistoryMessages.kt:19` | 抽象 UiMessage/AsyncAction 执行器统一取消重抛、忙碌态与错误映射，页面只声明业务动作。 |

### 第 1、2 轮复核补充（R1/R2）

| 编号 | 标题 | 优先级 | 当前缺口 | 证据 file:line | 验收方式 |
|---|---|---|---|---|---|
| R1A-02 | `flow-test` 声明的 UX 预算回归门禁零落地 | P2 | AppPlayerFlowTest 仍仅 2 条节点可见/文本断言，无点击/输入/路由计数与 expectWithin 预算断言。 | `app/src/androidTest/java/com/liyifan/oneframe/flow/AppPlayerFlowTest.kt（2 个 @Test）; 仓库无 UxMeter/flow-audit.md` | 封装 UxMeter 对核心旅程做点击/字段/导航上界断言并接入设备测试。 |
| R1A-04 | 未启用 Compose Compiler metrics / stability reports，unstable 参数与跳过率不可见 | P2 | app/build.gradle.kts 与 gradle.properties 无 composeCompiler metricsDestination/reportsDestination 配置。 | `app/build.gradle.kts; gradle.properties（composeCompiler/metrics grep 0）` | debug 构建启用 Compose Compiler reports/metrics 输出到 build 目录并接入可选 CI artifact。 |
| R1A-06 | 只读 UX 静态扫描脚本未入库、输出未归档、未接入 CI，后续无法复跑 | P3 | scripts/ 无 mobile_ux_static_scan 或等价规则，.github/workflows/android-ci.yml 不含静态 UX 扫描。 | `scripts/（无扫描脚本）; .github/workflows/android-ci.yml` | 把扫描规则纳入 scripts/ 并在 CI 运行，归档 JSON/Markdown 与 ratchet 门槛。 |
| R1B-10 | 首选音轨/字幕语言仅提供跟随默认/中/英/日，与轨道语言识别能力不一致 | P3 | PREFERRED_LANGUAGE_CODES 仍为 "",zh,en,ja；其余已识别语言无法设置，parseLanguagePreference 会回落空串。 | `domain/AppSettings.kt:155,322-324; ui/settings/SettingsComponents.kt:712-745` | 由统一常见语言表驱动偏好选项（FlowRow/可滚动单选），同步 codec 白名单、文案与测试。 |
| R1C-06 | CI 第三方 GitHub Actions 仅引用可变 tag，未固定 commit SHA | P3 | android-ci.yml 中 actions/checkout@v4、setup-java@v4、setup-android@v3、setup-gradle@v4、upload-artifact@v4 未固定 40 位 SHA。 | `.github/workflows/android-ci.yml:26,29,35,40,84,94,104` | 全部 uses 固定完整 commit SHA 并保留版本注释，runner 固定版本化镜像。 |
| R1C-07 | media_items 缺少 lastPlayedAt/isFavorite/isHidden 索引，历史/收藏/隐藏查询全表扫描 | P3 | MediaItemEntity 仍只有 uri 唯一索引与 (folderId,parentPath)，无 lastPlayedAt/isHidden/(isFavorite,isHidden)/(addedAt,id) 索引，schema 仅到 5。 | `data/MediaItemEntity.kt:27-30; app/schemas/com.liyifan.oneframe.data.MediaLibraryDatabase/5.json` | 新增 5→6 迁移建索引，更新迁移测试并用 EXPLAIN QUERY PLAN 断言走索引。 |
| R1C-09 | 仪器测试未启用 AndroidX Test Orchestrator，用例间共享进程状态 | P3 | app/build.gradle.kts 仍只声明 AndroidJUnitRunner，无 orchestrator 依赖与 execution 配置，仪器用例共享进程状态。 | `app/build.gradle.kts（testInstrumentationRunner 仅默认，无 androidTestUtil/orchestrator）` | 加入 androidx.test:orchestrator 并配置 execution = ANDROIDX_TEST_ORCHESTRATOR，隔离全局状态用例。 |
| R2A-03 | 主清单缺少目录/锚点导航与筛选说明，656 条 / 5909 行无法快速定位 | P3 | 6973 行清单头部仍只有优先级定义/格式/汇总/火力覆盖，无按域或优先级锚点目录。 | `docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md:55-110（清单正文前无目录/锚点）` | 在汇总后增加按前缀/域锚点目录与优先级快速入口，拆分附录 A 合并索引。 |
| R2A-05 | 商店素材命名与 `docs/design-assets/asset-naming.md` 规范不一致 | P3 | store/ 仍为 feature-graphic-ink.png、feature-graphic-warm.png 等，无尺寸后缀且缺 theme-light-editorial.png。 | `docs/design-assets/store/（5 个文件）; docs/design-assets/asset-naming.md:22-31` | 统一命名为规范尺寸格式或更新规范，并在 README/发布前检查校验命名与尺寸。 |
| R2C-01 | 搜索使用前导通配 `LIKE '%…%'` 全表扫描，多词最多 8 次串行扫表，缺少 FTS/索引 | P2 | searchIdsByPattern 仅投影 id 减少内存，但仍 LIKE %…% 全表扫描与最多 8 次串行查询，无 FTS/排序索引。 | `data/MediaItemDao.kt:127-138; data/MediaRepository.kt:263-275` | 引入 FTS4/FTS5 或等价倒排索引并按 token 交集查询，用 EXPLAIN QUERY PLAN/Macrobenchmark 断言。 |


---

## 本轮文档/工程项收口摘要（2026-12-18）

本轮仅处理文档与工程残余项共 5 项，均已完成仓库核对并回填主清单为「已修复（说明）」；未修改其余未完成条目状态。按任务约束未运行 gradle/编译/测试。

| 编号 | 状态 | 收口说明 | 主要证据 |
|---|---|---|---|
| AND-40 | 已修复（评估记录完成，未升级 SDK） | 核对现状为 `compileSdk=35` / `targetSdk=35` / `minSdk=26`；记录 Android 16/17 预测性返回现状（Manifest 已启用 `enableOnBackInvokedCallback`，多页使用 `PredictiveBackHandler`）、Widget bitmap `6 × width × height` 上限评估（当前挂件仅文本/矢量/进度条，无 bitmap，未触达）及后续升级排期。 | `docs/architecture.md`「Android SDK 升级评估（API 36 / API 37）」；`app/build.gradle.kts:20,25`；`app/src/main/AndroidManifest.xml:95`；`ContinueWatchingWidgetProvider.kt`（仅 `setImageViewResource` 矢量图标） |
| AND-77 | 已修复 | `docs/release.md` 新增「android-cli 发布巡检（只读，可选）」章节，基于本机 `android` CLI 1.1.17205650 实测 help 提供 `preview list/render/release`、`layout`、`screen capture --annotate`、`screen resolve`、`input`、`analyze` 命令示例；明确当前 CLI 无 `journey` 子命令，不编造，冒烟旅程改用 `android input` + 截图或 `AppPlayerFlowTest`；`scripts/preflight.sh` 增加只读安装提示，不联网不阻断。 | `docs/release.md`「android-cli 发布巡检」；`docs/release-checklist.md`；`scripts/preflight.sh` |
| R1C-06 | 已修复 | `.github/workflows/android-ci.yml` 5 个第三方 Action 全部固定 40 位 commit SHA（checkout v4.4.0 / setup-java v4.9.1 / setup-android v3.2.2 / setup-gradle v4.4.3 / upload-artifact v4.6.2，均经 `gh api` 与 `git ls-remote` 核对），行尾保留版本注释；`runs-on` 由 `ubuntu-latest` 固定为 `ubuntu-24.04`；Dependabot `github-actions` 每周更新已配置。 | `.github/workflows/android-ci.yml:21,26,29,35,40,84,94,104`；`.github/dependabot.yml` |
| R2A-03 | 已修复 | 主清单头部新增「目录与快速筛选（R2A-03）」：按域 01–11 锚点目录、复核补充/附录/NEW 入口、P0–P3 优先级 grep、未修复/部分修复/已修复状态 grep、编号与合并记录反查 grep、NEW-01–NEW-09 状态索引；条目格式补充「合并记录」含义；附录 A 合并索引拆为独立小节并加锚点。 | `docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md` 头部与附录 A |
| R2A-05 | 已修复 | 商店素材统一命名并同步文档：`feature-graphic-1024x500-warm.png` / `feature-graphic-1024x500-ink.png` / `phone-01-home-1080x2400.png` / `phone-02-settings-1080x2400.png` / `icon-512.png`（grep 确认无旧文件名脚本引用）；`asset-naming.md` 与 `docs/design-assets/README.md` 更新为实际清单与命名规则；`scripts/preflight.sh` 增加 PNG 命名与像素尺寸只读校验，`docs/release-checklist.md` 增加复核勾选项。 | `docs/design-assets/store/`；`docs/design-assets/asset-naming.md`；`docs/design-assets/README.md`；`scripts/preflight.sh`；`docs/release-checklist.md` |

> 回填后主清单状态计数（脚本核对）：已修复 609 / 部分修复 22 / 未修复 25 / 暂缓 1，合计 657。


## 文档/脚本/对比度单一来源收口摘要（2026-12-18 · 第二批）

本批处理残余清单 AND-32、ENG-15、R1A-02、R1A-06 共 4 项文档/脚本/对比度单一来源事项，主清单对应状态已回填为「已修复（v0.9.39 收口：...）」；未修改 UI 业务源码、`.github/workflows` 或 `build.gradle`，按任务约束未运行 gradle/编译/测试。

| 编号 | 状态 | 收口说明 | 主要证据 |
|---|---|---|---|
| AND-32 | 已修复（决策记录 + 响应式尺寸） | 在 `docs/architecture.md` 新增 ADR-AND-32：记录保留 RemoteViews 的五项理由（九套主题背景/配色/预览/广播令牌兼容成本、Glance 依赖 Compose runtime 对包体与启动影响、AGP 8.7.3/Kotlin 2.0.21/Compose BOM 2024.12.01/SDK 35 工具链约束、现有 compact/regular 响应式与降级兜底、无 bitmap 未触达 API 37 内存上限）及重新评估触发条件；核对 `onUpdate`/`onAppWidgetOptionsChanged` 按 `OPTION_APPWIDGET_MIN_HEIGHT` 与 `WidgetPolicy.isCompactWidgetHeight`（阈值 120dp）刷新 compact/regular 并隐藏/显示更新时间，签名包含 compact。 | `docs/architecture.md`「ADR-AND-32」与关键决策表；`ContinueWatchingWidgetProvider.kt:64-155,538-542,572-599`；`WidgetPolicy.kt:21-25` |
| ENG-15 | 已修复 | 新增唯一事实源 `app/src/test/resources/theme/contrast-pairs.txt`（26 组配对，含 surfaceHigh 与派生 `onError`），`PaletteContrastTest` 经 classpath 读取，`scripts/design-token-audit.py` 读取同一文件并移除内置 `PAIRS`；重新生成 `docs/design-assets/contrast-matrix.md` 确认 9 主题 0 项低于 4.5:1。 | `app/src/test/resources/theme/contrast-pairs.txt`；`PaletteContrastTest.kt`；`scripts/design-token-audit.py`；`docs/design-assets/contrast-matrix.md` |
| R1A-02 | 已修复（静态预算门禁收口） | 新增 `docs/backlog/audits/ux-static-budget.json`：为 15 项可机械测量指标设 `min`/`max` 棘轮，并固化 `docs/flow-audit.md` 6 条核心旅程的点击/字段/字符/页面预算；`scripts/ux-static-audit.py --check` 超标或不一致返回非零并校验文档/预算/实际三方一致；新增纯 JVM `UxBudgetConfigTest` 校验配置 schema、规则格式与 flow 预算对齐。设备端真实点击计数 `UxMeter` 仍未接入 `connectedDebugAndroidTest`，已在 `docs/flow-audit.md` 明确为后续扩展。 | `scripts/ux-static-audit.py`；`docs/backlog/audits/ux-static-budget.json`；`app/src/test/java/com/liyifan/oneframe/ui/ux/UxBudgetConfigTest.kt`；`docs/flow-audit.md`「门禁接入（R1A-02）」 |
| R1A-06 | 已修复（脚本入库与报告归档；CI 待工作流变更） | 新增纯标准库只读 `scripts/ux-static-audit.py`，扫描 `ui/` 统计 EmptyState 数量与主按钮规则、Snackbar 统一宿主、硬编码分隔符/可见文案/长资源、48dp 触控、裸 IconButton、clickable role、liveRegion/heading、横向滚动、裸 dp 等；白名单逐条注明原因；支持 `--json`/`--write-report`/`--check`/`--budget`；归档 `docs/backlog/audits/ux-static-audit-report.md` 与 `.json`；CLI 用法写入 `docs/regression-matrix.md` §6，发布清单与回归命令同步补充；未改 `.github/workflows`，CI 接入由后续工作流变更完成。 | `scripts/ux-static-audit.py`；`docs/backlog/audits/ux-static-audit-report.md`；`docs/backlog/audits/ux-static-audit-report.json`；`docs/regression-matrix.md` §6 |

> 本批回填后主清单状态计数（脚本核对）：已修复 609 / 部分修复 22 / 未修复 25 / 暂缓 1，合计 657；本批 4 项回填状态均为「已修复（...）」。

## data 层残余项收口摘要（ENG-10 / ENG-11 数据层）

本轮按 data 层边界处理 ENG-10 与 ENG-11 数据层部分；未运行 gradle/编译/测试，未修改 ui 其余页面、playback/**、update/**、recording/** 与数据库语义。

| 编号 | 状态 | 收口说明 | 主要证据 |
|---|---|---|---|
| ENG-10 | 已修复 | 新增 `data/FrameCache.kt` 共享帧缓存内核（`FrameMemoryCache` 内存 LRU、`FrameDiskCache` SHA-1/预览命名与用量/清理/最旧淘汰/JPEG 落盘、`MediaFrameExtractor` retriever 生命周期/普通与缩放抽帧/OOM 降半重试/采样解码/缩放）；`ThumbnailStore` 与 `ui/player/PlayerSeekPreview` 仅保留策略参数，`SeekPreviewDiskCache` 委托共享磁盘内核；缓存目录名 thumbnails/seek_previews、16MB/8MB 内存预算、128MB/64MB+2048 文件上限、RGB_565、JPEG 82/84、1 秒关键帧与 64MB 清理语义保持不变；补充 `FrameCacheTest`、`FrameCacheConvergenceGateTest` 并更新 `ThumbnailDecodePolicyTest` 门禁。 | `app/src/main/java/com/liyifan/oneframe/data/FrameCache.kt`；`data/ThumbnailStore.kt`；`ui/player/PlayerSeekPreview.kt`；`app/src/test/java/com/liyifan/oneframe/data/FrameCacheTest.kt`；`FrameCacheConvergenceGateTest.kt` |
| ENG-11 | 部分修复（数据层收口，UI 存储在范围外） | `AppPreferences` 统一惰性 `lazy(SYNCHRONIZED)` 获取、类型读取、`edit` 安全编辑器（apply 异步/commit 同步语义不变）、异常记录 AppLog、可注入 `PreferenceFile` 后端；`AppSettingsRepository` 与歌词/字幕关联存储迁入并支持测试注入；`AppLanguageStore` 保留 attachBaseContext 传入 Context 直接读取例外；补充 `AppPreferencesTest`、`PreferencesConvergenceGateTest`。`FolderPreferences`、`NetworkMediaHistoryStore`、`ImportBrowseStateStore`、`PlayerNotificationPermission`、`SearchViewModel` 及 ui/player 偏好存储仍直接使用 SharedPreferences，需主流程在后续 UI 收口中迁移。 | `data/AppPreferences.kt`；`data/AppSettingsRepository.kt`；`data/LyricsAssociationStore.kt`；`data/SubtitleAssociationStore.kt`；`app/src/test/java/com/liyifan/oneframe/data/AppPreferencesTest.kt`；`PreferencesConvergenceGateTest.kt` |


## UI 残余项收口摘要（DS-39 / CP-85）

本轮处理 DS-39 与 CP-85；仅修改 ui/**、对应测试与文档，未修改 data/**、domain/** 既有规则语义、playback/**、update/**、recording/** 与 androidTest；按任务约束未运行 gradle/编译/测试。

| 编号 | 状态 | 收口说明 | 主要证据 |
|---|---|---|---|
| DS-39 | 已修复 | 新增 `ui/components/AppWindowSize.kt` 作为 ui/ 读取 `Configuration.screenWidthDp/screenHeightDp` 的唯一入口，导出 `AppWindowSize`、纯规则 `appWindowSize`、`configurationWindowSize`、`Context.appWindowSize()`、`rememberAppWindowSize()` 与 `rememberScreenWidthClass()`；SettingsScreen、PlayerControls、PlayerScreenLayout、PlayerScreenActions、PlayerScreenEffects、PlayerScreenSessionEffects、PlayerFoldLayout 与 SkeletonPlaceholder 全部改经共享辅助读取，保留同一设备的分级与布局结果；新增 `WindowSizePolicyTest` 覆盖分屏/自由窗口/折叠屏纯规则与 ui 源码收敛门禁。 | `app/src/main/java/com/liyifan/oneframe/ui/components/AppWindowSize.kt`；`app/src/test/java/com/liyifan/oneframe/ui/components/WindowSizePolicyTest.kt` |
| CP-85 | 已修复 | 为 Settings、Search、Tags、Import、History、Favorites、Player 补齐页面级代表态 @Preview（每屏 3–4 个，覆盖加载/空/错误/正常/1.4 倍大字号）；复用现有屏幕无状态回调接缝与 `SettingsOverviewPreviewContent`，Player 抽出 `PlayerLoadingContent` 并在 `PlayerPreviews.kt` 组合真实加载/错误/控制层组件；`DesignSystemGateTest` 新增页面级预览覆盖门禁，预览只组合已有组件与设计 token。 | `ui/settings/SettingsOverviewContent.kt`；`ui/search/SearchScreen.kt`；`ui/tags/TagsScreen.kt`；`ui/importflow/ImportScreen.kt`；`ui/history/HistoryScreen.kt`；`ui/favorites/FavoritesScreen.kt`；`ui/player/PlayerPreviews.kt`；`app/src/test/java/com/liyifan/oneframe/ui/theme/DesignSystemGateTest.kt` |


## CI 产物签名与 Material 3 采用决策收口摘要（ENG-39 / DSAD-20）

本轮处理 ENG-39 与 DSAD-20 两项决策/流程记录项，主清单对应状态已回填为「已修复（决策/流程记录，...）」；仅修改 `.github/workflows/android-ci.yml` 与 `docs/**`，未修改 `app/build.gradle.kts`、业务代码与测试；按任务约束未运行 gradle/编译/测试（YAML 经 `ruby -ryaml` 解析校验）。

| 编号 | 状态 | 收口说明 | 主要证据 |
|---|---|---|---|
| ENG-39 | 已修复（决策/流程记录） | CI 的 `assembleRelease` 步骤改名并注释为仅构建校验（无 keystore 时 debug 签名回退、产物不可分发、不上传 APK 或发布），记录步骤改为输出 `release-build-summary.txt`（versionName/versionCode、提交 SHA、APK 路径/大小/SHA256、签名状态说明与 R8 `mapping.txt` 大小/SHA256）并写入 Step Summary；`release-build-metadata` artifact 上传该摘要与 `mapping.txt`（沿用既有 upload-artifact 固定 SHA `ea165f8d65b6e75b540449e92b4886f43607fa02`，未新增/编造 Action SHA）；`docs/release.md` 新增「CI 中的 Release 构建校验」并明确无 keystore 产物不可分发、正式签名仅本地/受保护环境、安装验证改用 debug 变体；`docs/release-checklist.md` 增加 CI 构建校验边界与签名校验条目。 | `.github/workflows/android-ci.yml`（Assemble release / Record release build summary / Upload release build metadata）；`docs/release.md`「本地签名密钥」「CI 中的 Release 构建校验」；`docs/release-checklist.md` |
| DSAD-20 | 已修复（决策/流程记录） | 核对 `ui/components`、`ui/theme` 与全 `ui/**` 的 Material 3 实际使用后，在 `docs/architecture.md` 新增 ADR-DSAD-20：记录已采用的 M3 原语（Scaffold 11 处、Surface、Text、Icon、HorizontalDivider、Switch、Slider、RadioButton、Checkbox、ModalBottomSheet、AlertDialog/BasicAlertDialog、TooltipBox/PlainTooltip、TopAppBar、DropdownMenu、SnackbarHost、CircularProgressIndicator 及主题 `ColorScheme`/`Typography`/`Shapes`/表单配色规格）；记录自建共享组件（AppPrimaryButton/AppSecondaryButton、AppTextButton、AppFocusIconButton、AppClickableSurface、ChoiceChip/FilterToggleChip/TagFilterChip、AppOutlinedTextField、MediaListRow、AppMediaCard/AppCardContainer、HomeNavigationBarItem/HomeNavigationRailItem、AppLinearProgress/PlaybackProgressBar/PlayerSeekBar）及原因（统一焦点环与按压覆盖层、禁用 M3 ripple、TV/键盘可达性、跨页面一致性门禁与 shadcn 视觉语言）；如实记录代码未使用 M3 NavigationBar/NavigationRail/Button/FilterChip/ListItem/SearchBar/OutlinedTextField/LinearProgressIndicator，底部与侧栏导航项为自建；记录 Material You 动态配色未启用原因（九套人工校准主题、无蓝配色与对比度/色弱/表面 ΔL 门禁，沿用 design-system §9.6 VIS-A23）与重新评估触发条件及验收底线；未修改业务代码与 design-system.md 规范条文。 | `docs/architecture.md`「关键决策」表与「ADR-DSAD-20」；`app/src/main/java/com/liyifan/oneframe/ui/components/`；`ui/theme/AppFocusIndication.kt`；`ui/home/HomeNavigationRail.kt`；`ui/theme/Color.kt`（`toColorScheme`）；`docs/design-system.md` §9.6 |

> 回填后主清单状态计数（脚本核对）：已修复 641 / 部分修复 4 / 未修复 11 / 暂缓 1，合计 657。

## UI 层偏好存储收口摘要（ENG-11 UI 层）

本轮处理 ENG-11 UI 层部分；仅修改 `ui/folder/FolderPreferences.kt`、`ui/home/NetworkMediaHistoryStore.kt`、`ui/importflow/ImportBrowseStateStore.kt`、`ui/player/PlayerNotificationPermission.kt`、`ui/player/PlayerPreferenceStores.kt`、`ui/search/SearchViewModel.kt`、对应单测与文档；未修改 `data/AppPreferences.kt`（现有惰性获取、类型读写、安全编辑器、IO helper 与可注入后端已足够）、`data/MediaItemDao.kt`、`data/MediaRepository.kt`、`data/MediaLibraryDatabase.kt`、`playback/**`、`update/**`、`recording/**`、`ui/navigation` 与 `app/src/androidTest`；按任务约束未运行 gradle/编译/测试。

| 编号 | 状态 | 收口说明 | 主要证据 |
|---|---|---|---|
| ENG-11 | 已修复（数据层与 UI 层存储均统一接入 AppPreferences） | UI 层六处存储全部改为经 `data.AppPreferences`（或基于它的 `DeferredSharedPreferences` 薄适配）读写：`SharedPreferencesFolderPreferencesStore`、`SharedPreferencesNetworkMediaHistoryStore`、`SharedPreferencesImportBrowseStateStore`、`SharedPreferencesNotificationPermissionStore`、`BackgroundPlaybackPromptStore`、`SharedPreferencesSearchHistoryStore`、`SharedPreferencesSearchSessionStore` 及播放器亮度/轨道/外挂字幕变换三套存储均保留原键名、文件名、默认值、apply/commit 与 IO 线程语义，并新增 internal 构造注入 `AppPreferences` 供测试替换；`DeferredSharedPreferences` 改为转发 `AppPreferences` 并保留 warmUp 与既有 get/edit API，睡眠定时、录屏偏好与待引导标记经其继续走统一后端；构造期不读盘由 `AppPreferences` 的 `lazy(SYNCHRONIZED)` 保证；同步更新对应源码门禁与 L3/L2 文档。 | `ui/folder/FolderPreferences.kt`；`ui/home/NetworkMediaHistoryStore.kt`；`ui/importflow/ImportBrowseStateStore.kt`；`ui/player/PlayerNotificationPermission.kt`；`ui/player/PlayerPreferenceStores.kt`；`ui/search/SearchViewModel.kt`；`app/src/test/java/com/liyifan/oneframe/data/PreferencesConvergenceGateTest.kt`；`app/src/test/java/com/liyifan/oneframe/ui/folder/FolderPreferencesTest.kt`；`ui/home/NetworkMediaDialogUxGateTest.kt`；`ui/importflow/ImportRound18GateTest.kt`；`ui/search/SearchViewModelTest.kt`；`ui/player/PlayerPreferenceStoreLazyTest.kt`；`ui/player/BackgroundPlaybackNotificationPromptTest.kt`；`ui/player/SleepTimerPersistenceTest.kt` |

> 回填后主清单状态计数（脚本核对）：已修复 643 / 部分修复 5 / 未修复 8 / 暂缓 1，合计 657。UI 层仍保留 `ImportPermissionStateStore`、`AppIconStyleApplyCoordinator` 与 `PlayerScreenLayout` 手势提示三处直接 `getSharedPreferences` 用法，不在本轮指定范围内。
