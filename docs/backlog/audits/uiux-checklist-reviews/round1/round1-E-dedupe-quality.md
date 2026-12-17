# 第 1 轮-E：主清单去重与质量复核

复核对象：`docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md`（805 条 / 6817 行）  
复核日期：2026-12-17 · 方法：全量脚本解析 + 标题/证据行号/关键词相似度聚类 + 关键源码抽查（未修改源码，未运行 Gradle）

VERDICT: NEEDS_ADDITIONS

## 重复与合并清单

> 说明：共识别 **122 个重复/近重复簇**（含 10 个"同根治理"簇）。"保留ID"优先取优先级高、覆盖范围完整、证据最清晰的一条；其余按建议删除、合并证据或降级为交叉引用。同一 ID 可能出现在多个部分重叠的簇中（如 `AND-52`、`DSAD-18`），已在处理建议中标明拆分。

| 保留ID | 重复IDs | 理由 | 处理建议 |
|---|---|---|---|
| CP-01（P1） | CP-12、AND-50、PL-29 | 同一 `PlaybackProgressEffect` 每 200ms 轮询驱动整树重组的重复描述；三份证据几乎相同 | 保留 CP-01，把 CP-12/AND-50/PL-29 的证据与 `AndroidView.update` 细节并入；删除其余三条（PL-32 生命周期问题保留） |
| CP-02（P1） | AND-52（前半）、PL-30 | 均为 `PlayerScreenActions` 每次重组 new 且破坏跳过条件 | 保留 CP-02；AND-52 拆分，前半并入 CP-02，PL-30 的 `remainingText` 下沉建议并入后删除 PL-30 |
| CP-07（P3） | AND-52（后半） | `rememberPlayerScreenState` 不接收 settings key | 保留 CP-07，吸收 AND-52 后半证据后删除 AND-52；与 CP-17（缓存后读旧 settings 的前提）交叉引用 |
| DS-17（P2） | CP-90、A11Y-61、AND-57（高对比度部分） | 同一 `Theme.kt` 在 `remember(context)` 中只读一次 `high_text_contrast_enabled`，运行中不刷新 | 保留 DS-17（合并四处证据）；AND-57 拆分，高对比度部分并入后删除该部分，颜色动画重启部分保留为独立条目 |
| CP-10（P2） | PL-65 | 同一 `PlayerSystemBarsEffect`：`paletteIsLight` 不在 key 且 15 个 key + 空 `onDispose` | 合并为 CP-10（补上 PL-65 的 key 过多/空 onDispose 证据），删除 PL-65 |
| DS-06（P1） | CP-47、TV-07、A11Y-06、SLOP-12（IconButton 部分） | 均为原生 Material3 `IconButton` 未叠加 `AppFocusIndication`，数量 40+ | 保留 DS-06（P1），合并 CP-47/TV-07/A11Y-06/SLOP-12 的清单证据；删除重复条（TextButton/Surface 另见 DS-07） |
| DS-07（P1） | A11Y-06、TV-07（Surface/TextButton 部分） | 均为 Material3 `Surface(onClick)`/`TextButton` 绕过全局焦点环 | 保留 DS-07（P1），把 A11Y-06/TV-07 的相应证据并入后删除这两条（不要与 DS-06 同时重复计数） |
| DS-34（P2） | SLOP-12（按压反馈部分）、DS-71 | SLOP-12 的双机制部分与 DS-34 同题；DS-71 是 DS-34 + DS-24 的综述 | 保留 DS-34（合并 SLOP-12 的双机制证据）；SLOP-12 拆分后删除；DS-71 建议并入 DS-34/DS-24 或仅作 P3 设计方向索引 |
| DS-48（P3） | TV-41 | 同一 `AppFocusDefaults.CornerRadius = 12.dp` 与组件 shape 错位 | 保留 DS-48，合并 TV-41 证据，删除 TV-41 |
| DS-08（P1） | A11Y-03、SLOP-16 | 均为标签芯片与「+」按钮热区 18–22dp，证据同为 `MediaStatusIndicators.kt` | 保留 DS-08（P1），合并 A11Y-03/SLOP-16 证据并删除两者 |
| DS-13（P1） | A11Y-04、TV-37 | 均为播放器顶栏标题点击区 `heightIn(min = 40.dp)`；TV-37 另提 12sp 路径字号可作为 TV 子项 | 保留 DS-13（P1），合并 A11Y-04/TV-37 证据；TV-37 的 TV 字号部分并入 TV-09 或作为子句 |
| DS-35（P2） | CP-46、A11Y-01、SLOP-18 | 均为 `ChipMinHeight = 44.dp` 低于 48dp，及页面覆写不一致 | 保留一条（建议 A11Y-01，升级 P1），合并 DS-35/CP-46/SLOP-18 证据后删除其余；与 A11Y-01 统一优先级 |
| A11Y-02（P1） | UX-44、SLOP-17、FT-104 | 均为 `PlayerSettingsSheet.kt:407` 工具芯片/行 `heightIn(min = 44.dp)` | 保留 A11Y-02（P1），合并其余证据后删除 UX-44/SLOP-17/FT-104 |
| PL-61（P3） | DS-08、DS-13、DS-35、A11Y-02、A11Y-05 | 泛化汇总"多个控件低于 48dp"，与具体条目重复 | 建议删除 PL-61，或改写为索引条并注明不单独派工 |
| DS-36（P2） | AND-02 | 同一问题：NavigationRail 仅首页 ≥840dp、MEDIUM 与其他顶层页无自适应导航 | 保留 DS-36（或 AND-02 作为方案条），把 AND-02 的 NavigationSuiteScaffold 方案并入后删除重复 |
| SLOP-02（P1） | UX-05、RT-18 | 同一问题：手机宽度无主导航，历史/收藏无持久入口（含空库） | 保留 SLOP-02（P1），合并 UX-05 与 RT-18 运行时证据后删除两者 |
| DS-37（P2） | AND-05 | 同一问题：仅设置/关于限宽，其余宽屏页面无限拉伸；两处具体文件清单略不同 | 保留 DS-37，合并 AND-05 证据与 `contentMaxWidthDp` 方案后删除 AND-05 |
| DS-38（P2） | TV-42、A11Y-37、SLOP-20 | 均为首页 `NavigationRailItem(selected = false)` 全选未选中 | 保留 DS-38（或 SLOP-20），合并四份证据；拆分"混入导入动作"另立或并入 DS-36；删除其余三条 |
| DS-39（P2） | AND-06 | 同一问题：直接读 `LocalConfiguration.screenWidthDp`，未使用 WindowSizeClass | 保留 DS-39，合并 AND-06 的折叠姿态/WindowInfoTracker 方案后删除 AND-06 |
| DS-67（P3） | AND-04 | 同一 `ScreenLayoutPolicy` 手算固定列数问题，DS-67 侧重列宽低于 180dp，AND-04 侧重改 `GridCells.Adaptive` | 合并为一条（DS-67 或 AND-04，建议 P2），删除另一条 |
| SLOP-03（P1） | DS-43、SLOP-19 | 均为顶栏堆叠 4 个无文字图标：DS-43 加目录名截断，SLOP-19 加排序状态不可见 | 保留 SLOP-03（P1），合并 DS-43/SLOP-19 证据；UX-26（播放图标语义）保留独立 |
| DS-02（P1） | A11Y-48、A11Y-49 | 同一播放器亮画面文字对比度不足；A11Y-48 顶栏、A11Y-49 底部均被 DS-02 覆盖 | 保留 DS-02（P1），合并 A11Y-48/49 证据（底部遮罩细节更完整）后删除两者 |
| DS-01（P1，建议降级） | A11Y-50 | 同一 Hero 渐变遮罩过浅/白字对比度不足 | 保留 DS-01，合并 A11Y-50 证据后删除 A11Y-50 |
| DS-04（P1） | A11Y-53 | 同一 `PaletteContrastTest` 只测纯黑/纯色 surface，未覆盖遮罩/Widget/进度条 | 保留 DS-04（P1），合并 A11Y-53 的 Widget 与进度条覆盖要求后删除 A11Y-53 |
| DS-05（P1） | DS-16 | DS-05 已含高对比模式 `accent/accentContainer` 不达标；DS-16 是同一问题子集 | 保留 DS-05，合并 DS-16 证据与修复建议后删除 DS-16 |
| DS-15（P2） | DSAD-01、SLOP-08 | 同一 `MediaOverlayTokens` 仅 1 个 token、遮罩/黑白 alpha 裸写；SLOP-08 还含 Hero 四段遮罩非单调 | 保留 DS-15，合并 DSAD-01/SLOP-08 证据；Hero 非单调部分并入 DS-01 修复范围 |
| DS-23（P2） | DSAD-03 | 同一 `RoundedCornerShape` 字面量（3dp/4dp/8dp）脱离 `AppShapes` | 保留 DS-23（或 DSAD-03），合并证据并统一优先级后删除另一条 |
| DS-03（P1） | DSAD-18（v27/v31 AmoledBlack 部分） | DSAD-18 现状明确包含 v27/v31 缺 AmoledBlack | DSAD-18 拆分：AmoledBlack 缺失并入 DS-03，删除该部分 |
| DS-45（P2） | DSAD-18（XML 双份维护部分） | DSAD-18 主体是 XML 主题/colors/Widget 色与 `Color.kt` 双份维护 | 保留 DS-45，合并 DSAD-18 的六处同步证据后删除 DSAD-18 |
| DS-41（P2） | SLOP-30 | 同一 `FolderControls.kt`/`FavoritesFilterControls.kt` 中文排序文案函数与资源化并存 | 保留 DS-41（P2），合并 SLOP-30 证据后删除 SLOP-30 |
| DS-11（P1） | A11Y-21、A11Y-22、A11Y-23、A11Y-24、A11Y-25、A11Y-26 | DS-11 是泛化汇总，后六条是逐输入框具体项（且 DS-11 还含错误关联诉求） | 建议删除 DS-11 或改写为索引；保留逐字段 A11Y-21~26 便于派工；DS-11 中的表单错误关联改并 A11Y-27/28 |
| A11Y-25（目录部分） | RT-03 | A11Y-25 的 `FolderSearchInput` 与 RT-03 运行时证据同指一处 | 保留 A11Y-25 的 ImportSearchInput 部分；RT-03 保留为运行时候选，删除 A11Y-25 的目录搜索句或交叉引用 RT-03 |
| DS-26（P2） | DSAD-05、DSAD-11 | 同一 8 处 `OutlinedTextFieldDefaults.colors` 复制；DSAD-11 另含四套搜索框实现 | 保留 DS-26，合并 DSAD-05 证据；DSAD-11 与 DS-26 合并或改为"搜索框组件"子项，删除重复 |
| DS-27（P2） | CP-88、DSAD-04 | 同一 16 处 `AlertDialog` 模板复制与参数漂移 | 保留 DS-27，合并 CP-88/DSAD-04 证据后删除两者 |
| DS-29、DS-30（P2） | DSAD-07 | DSAD-07 是 DS-29（标签筛选）+DS-30（排序/队列菜单）的聚合 fork 清单 | 删除 DSAD-07 或改为索引；证据分别并入 DS-29/DS-30 |
| DS-33（P2） | CP-25 | 同一 `PlayerSettingsSheet` 私有 `SettingsCard` 与全局组件分叉；DS-33 还捆绑 PlayerToolChip 44dp | 保留 DS-33 的卡片分叉，合并 CP-25 证据后删除 CP-25；44dp 部分拆出并入 A11Y-02 |
| CP-40（P2） | DSAD-06 | CP-40 的三个入口行是 DSAD-06 四个导航行实现的子集 | 保留 DSAD-06（含 SettingsCategoryRow），合并 CP-40 证据后删除 CP-40 |
| ENG-01、ENG-02（P1） | CP-39、CP-42 | CP-39 同时重复 ENG-01/ENG-02 的 800 行拆分；CP-42 重复 ENG-02 的巨型参数签名 | 保留 ENG-01/ENG-02，删除 CP-39；CP-42 并入 ENG-02 后删除或交叉引用 |
| CP-49（P2） | CP-64、CP-80 | 三页同一模式：Snackbar `showSnackbar` 挂起返回后才消费消息，旋转重播 | 保留 CP-49（P2），把 CP-64/CP-80 的页面证据并入后删除；CP-100（抽取统一消息槽）可保留为重构项 |
| CP-57（P2） | FT-24 | 同一 `FolderViewModel.toggleFavorite` 无 try/catch、无失败反馈 | 保留 CP-57（代码缺陷），合并 FT-24 证据与用户可见反馈建议后删除 FT-24 |
| CP-70（P3） | FT-44 | 同一 `HistoryScreen.kt:388` `remember(entries)` 导致跨午夜不刷新 | 保留 CP-70，合并 FT-44 证据后删除 FT-44 |
| DS-19（P2） | DSAD-15 | 同一 `toColorScheme` 折叠 `tertiary/errorContainer/surfaceTint` 等 M3 角色 | 保留 DS-19，合并 DSAD-15 证据与方案后删除 DSAD-15 |
| AND-18（P2） | CP-83 | AND-18 已覆盖 `MainActivity.kt:328-334` 的 SideEffect 重复写系统栏；CP-83 是其性能表现 | 保留 AND-18，合并 CP-83 的"每次重组重设"证据后删除 CP-83 |
| PL-07（P1） | AND-44 | 同一 `PlayerPlaybackLifecycleEffect` 离开播放页无条件 `stopAndClear`，进入设置即中断播放 | 保留 PL-07（P1），合并 AND-44 证据后删除 AND-44 |
| TV-03（P0） | AND-25 | 同一"各页面未声明 TV 初始焦点"；TV-03 覆盖空态主按钮更完整 | 保留 TV-03，合并 AND-25 证据后删除 AND-25 |
| TV-04（P1） | AND-26 | 同一 TV 文本输入自动弹 IME 且未拦截 Back/Escape | 保留 TV-04（P1），合并 AND-26 证据后删除 AND-26 |
| TV-10（P1） | AND-27 | 同一 TV 过扫描安全区/10-foot 间距缺失 | 保留 TV-10（P1），合并 AND-27 证据后删除 AND-27 |
| TV-34（P2） | AND-31 | 同一 TV banner 单密度矢量且无应用名文字 | 保留 TV-34（P2），合并 AND-31 的专项验证要求后删除 AND-31 |
| TV-14（P1） | AND-24 | 同一首页 `LazyRow` 未挂 `Modifier.focusRestorer()` | 保留 TV-14（P1），合并 AND-24 的 BringIntoViewSpec 建议后删除 AND-24 |
| TV-02、TV-24（P0/P2） | AND-29 | AND-29 同时重复 TV-02（控制层无焦点落点）与 TV-24（左右键不 seek） | 删除 AND-29，证据分别并入 TV-02 与 TV-24 |
| TV-19（P1） | A11Y-34 | 同一设置二级页 `AnimatedContent` 切换无焦点移动/无页面标题播报 | 保留 TV-19（P1），合并 A11Y-34 的 paneTitle 证据后删除 A11Y-34 |
| TV-13（P1） | A11Y-33 | 同一路由/页面返回后焦点无管理；TV-13 覆盖弹层/记忆更完整 | 保留 TV-13（P1），合并 A11Y-33 证据后删除 A11Y-33 |
| TV-38（P2） | CP-86 | 均为零 D-pad/Key 输入测试与多页面焦点 UI 测试缺口 | 保留 TV-38（或 CP-86），合并证据并覆盖多页面后删除另一条 |
| AND-59（P0） | ENG-23 | 同一 `OneFrameApplication.onCreate`/`AppContainer` 主线程重初始化 | 保留 AND-59（P0），合并 ENG-23 证据后删除 ENG-23；补实测证据（见修订表） |
| AND-60（P0） | PL-35、ENG-31（主线程部分） | 同一 `ScreenRecordingService` 主线程执行 MediaRecorder/MediaStore；ENG-31 另含失败原因丢失 | 保留 AND-60（P0），合并 PL-35 证据；ENG-31 拆分，主线程部分并入 AND-60，失败原因部分保留独立 |
| AND-47（P1） | PL-33（R8 部分）、ENG-32 | 三处均为 Release 关闭 R8 且无 keep 规则；PL-33 还含 Baseline Profile | 保留 AND-47，合并 ENG-32 证据；PL-33 拆分，R8 部分并入 AND-47，Baseline 部分并入 AND-48 |
| AND-48（P1） | AND-68（Macrobenchmark 部分）、PL-33（Baseline 部分） | 均为缺 Baseline Profile/Macrobenchmark；AND-68 另含 Compose metrics/Trace | 保留 AND-48，合并 PL-33 的 Baseline 部分；AND-68 收窄为"Compose metrics/Trace 埋点"并删去重复的 Macrobenchmark |
| AND-34（P2） | ENG-26、CP-95、CP-98 | 均为 Widget 刷新风暴/重复刷新/查库与主线程刷新 | 保留 AND-34（P2），合并 ENG-26/CP-95/CP-98 证据后删除三者 |
| AND-35（P2） | ENG-24 | 同一 Widget Provider 每次广播新建无界 CoroutineScope/goAsync 无超时 | 保留 AND-35，合并 ENG-24 证据后删除 ENG-24 |
| AND-36（P2） | ENG-30、PL-40 | 同一 `ContinueWatchingWidgetProvider` exported=true 且自定义广播无权限/校验 | 保留 AND-36（P2），合并 ENG-30/PL-40 证据后删除两者 |
| AND-43（P2） | PL-47、ENG-29 | 同一 `PlaybackService`/MediaSession 对所有 controller 开放、缺少控制者限制 | 保留 AND-43（P2），合并 PL-47/ENG-29 证据后删除两者 |
| AND-37（P3） | DS-20、UX-60、DSAD-13 | 同一 Widget 配色硬编码 Zinc/Paper、不随九套主题 | 保留 DS-20（升级/统一 P2），合并 AND-37/UX-60/DSAD-13 证据后删除三者 |
| AND-63（P2） | PL-66 | 同一 `PlayerCapture` 主线程按原始 SurfaceView 尺寸分配 ARGB_8888 Bitmap | 保留 AND-63，合并 PL-66 的压缩/内存证据后删除 PL-66 |
| AND-69（P2） | ENG-37、ENG-50 | 均为测试依赖缺失 + ViewModel/Repository 无法单测；ENG-37 侧重依赖，ENG-50 侧重 8 个 ViewModel | 删除 AND-69 聚合条；保留 ENG-37（测试依赖）与 ENG-50（ViewModel 单测），证据互补 |
| AND-70（P2） | ENG-54 | 同一没有截图回归基础设施、手动脚本 + 有损 JPEG | 保留 AND-70（或 ENG-54），合并证据后删除另一条 |
| AND-71（P1） | ENG-38 | 同一 CI 不跑 connectedDebugAndroidTest/主题像素巡检 | 保留 AND-71（P1），合并 ENG-38 证据后删除 ENG-38（ENG-45 release.sh 门禁保留独立） |
| AND-75（P3） | ENG-40 | 同一无 JaCoCo/Kover 覆盖率统计与门槛 | 保留 ENG-40（P2），合并 AND-75 证据后删除 AND-75 |
| AND-76（P3） | ENG-39 | AND-76 的"CI 不验证 R8 Release/lintRelease"与 ENG-39 的 CI 只跑 Debug/Release 用 Debug 签名重叠 | 建议合并为 ENG-39（P2），删除 AND-76 或改为子项 |
| AND-14（P1） | SLOP-15 | 同一输入页缺少 IME insets/imePadding；AND-14 覆盖全部含输入框页面 | 保留 AND-14，合并 SLOP-15 证据后删除 SLOP-15；AND-13 的 manifest adjustResize 保留独立 |
| AND-19（P2） | TV-40 | 同一 legacy `BackHandler` 未迁移 NavigationEvent；TV-40 还提 TV 返回冲突 | 保留 AND-19（P2），合并 TV-40 证据后删除 TV-40 |
| A11Y-16（P2） | CP-24、PL-62、UX-82 | 同一 `PlayerSettingsSheet.kt:243-269` 媒体信息行双入口/重复交互节点 | 保留 A11Y-16（P2），合并 CP-24/PL-62/UX-82 证据后删除三者 |
| A11Y-17（P2） | UX-77、TV-15 | 同一 `ContinueHeroCard` 整卡可点与内部主按钮/下一个/目录按钮嵌套 | 保留 A11Y-17（P2），合并 UX-77/TV-15（TV 优先级可标 P1 子项）后删除两者 |
| A11Y-30（P3） | SLOP-24 | 同一关于页 GitHub 链接与按钮两个重复入口 | 保留 SLOP-24（P2），合并 A11Y-30 的 TalkBack 证据后删除 A11Y-30 |
| A11Y-40（P2） | RT-11 | 同一顶栏标题在大字号下被截断；RT-11 为 font_scale 2.0 运行时证据 | 保留 A11Y-40（P2），合并 RT-11 运行时证据后删除 RT-11 |
| A11Y-42（P2） | DS-09、CP-48、UX-76 | 四条均为 `ContinueHeroCard` 固定 184/168dp 大字号溢出 | 保留 DS-09（P1），合并 A11Y-42/CP-48/UX-76 证据后删除三者 |
| A11Y-43（P2） | UX-80 | 同一 `SettingsResetSection`/`HiddenMediaRow` 固定 48dp 高度大字号裁切；A11Y-39 为全局按钮条目保留 | 保留 A11Y-43，合并 UX-80 证据后删除 UX-80 |
| A11Y-55（P2） | FT-106 | 同一 `AppIcons` 无 autoMirror，RTL 返回箭头/ChevronRight 未镜像 | 保留 A11Y-55（P2），合并 FT-106 证据后删除 FT-106 |
| A11Y-60（P3） | PL-45 | 同一 `MediaMetadata` 只有 title，缺 artist/artworkUri | 保留 PL-45（P3），合并 A11Y-60 证据后删除 A11Y-60 |
| ENG-49（P2） | A11Y-62 | 同一 `AccessibilityGateTest`：ENG-49 讲解析漏检，A11Y-62 讲覆盖范围窄 | 合并为一条"重写 AccessibilityGateTest"（主 ENG-49），两处证据合并后删除 A11Y-62 |
| ENG-48（P2） | DSAD-17、DS-44 | 同一 `DesignSystemGateTest` 盲区（只拦 `Color(0x` 与 `Modifier.size(N.dp)`） | 保留 ENG-48（或 DSAD-17），合并 DS-44 的图标漏检证据后删除重复条 |
| ENG-21（P1） | PL-34（缓存只增不清部分） | 同一 `PlayerSeekPreview` 磁盘缓存不清/无上限 | 保留 ENG-21，合并 PL-34 的缓存增长证据；PL-34 只保留"进视频即预加载 20 帧与主解码竞争" |
| ENG-15（P2） | ENG-47 | 同一 `design-token-audit.py` 与 `PaletteContrastTest` 配对表双份维护 | 保留 ENG-15（P2），合并 ENG-47 的脚本只读/写入文档问题后删除 ENG-47 |
| ENG-58（P2） | DS-62、ENG-61、ENG-60（八套主题部分） | 同一"八套主题/旧测试数字"文档与测试名称漂移 | 保留 ENG-58（P2），合并 DS-62/ENG-61 证据；ENG-60 删除八套主题句，仅保留 L2 备份版本等剩余部分 |
| DSAD-16（P2） | DS-59、DS-60、DS-62、ENG-58、ENG-60、ENG-61 | DSAD-16 是"6 处以上文档漂移"的元聚合条，具体条目均已单列 | 建议删除 DSAD-16 或改写为"文档漂移索引"；修复以各原子条目为准，避免重复计数 |
| DS-70（P3） | SLOP-05 | 同一"所有分组都装进 1dp 描边 12dp 圆角卡片"模板化问题；优先级 P3 vs P1 冲突 | 合并为一条（建议 SLOP-05，P1 或按规范定 P2），删除另一条 |
| DS-10（P1） | RT-12（标题重叠部分） | 均为主题卡标题/徽标在大字号下重叠或换行错位 | 保留 DS-10，合并 RT-12 大字号标题证据；RT-12 只保留"描述始终截断且无处查看全文" |
| DS-22（P2） | RT-09、RT-10 | 同一等宽 ChoiceChip/分段选项在窄屏与大字号下被截断；RT-10 运行时证据更严重 | 保留 DS-22（建议升级 P1），合并 RT-09/RT-10 运行时证据后删除两者 |
| FT-82（P2） | SLOP-32、UX-84 | 同一更新提示条 6 秒自动收起、不可手动关闭/再次唤出；UX-84 另含下载不可取消 | 保留 FT-82（P2），合并 SLOP-32 证据；UX-84 拆分，提示条部分并入 FT-82，下载取消/自动下载开关保留独立 |
| FT-71（P2） | COPY-03 | 同一备份数据范围说明不一致；COPY-03 版本写错（v2 vs 实际 v3） | 保留 FT-71，合并 COPY-03 并修正版本；COPY-04 的 SharedPreferences 本地存储范围保留独立 |
| COPY-08（P2） | RT-13、FT-110 | 同一英文复数未处理（1 folders / 1 media files 等） | 保留 COPY-08，合并 RT-13 运行时证据与 FT-110 统计范围后删除两者 |
| COPY-01（P1） | FT-65、FT-92 | 同一网络/外部媒体标题回退硬编码中文；COPY-01 覆盖多处且含 M3U | 保留 COPY-01（P1），合并 FT-65/FT-92 证据后删除两者；FT-93 动态快捷方式保留单独文件证据 |
| UX-51（P2） | FT-06、FT-38、CP-63、CP-77、COPY-29 | 均为把原始异常 message/detail 拼入用户可见文案：扫描/导入、搜索、备份 | 保留 UX-51（P2）作为统一错误映射条，合并 FT-06/FT-38/CP-63/CP-77/COPY-29 证据后删除其余；更新错误（COPY-06/FT-84）另册 |
| UX-39（P2） | PL-60 | 均为播放错误详情直接展示原始异常；PL-60 含错误分类过粗与隐私风险 | 保留 PL-60（P3，或升级 P2），合并 UX-39 证据后删除 UX-39 |
| UX-02（P0） | FT-22（标记未观看部分） | 同一批量「标记为未观看」无确认、无撤销，清空进度并移出历史 | 保留 UX-02（P0），合并 FT-22 的标记未观看证据；FT-22 的隐藏部分并入 UX-09 |
| UX-03（P0） | UX-04、FT-69 | 同一备份导入选中文件即覆盖、无确认预览；UX-04 设置分支，FT-69 两者汇总 | 保留 UX-03（P0）为媒体库主条，UX-04 可保留为设置分支（P1）；FT-69 拆分证据并入两者后删除 |
| UX-06（P1） | TV-16 | 同一"多选只能长按、无可见入口提示"；TV-16 为遥控器场景 | 保留 UX-06（P1），合并 TV-16 证据后删除 TV-16（或 TV-16 保留为 TV 子项） |
| UX-10（P1） | PL-16、FT-61 | 同一"仅离线模式"只作用于 UpdateManager，网络媒体仍联网 | 保留 UX-10（P1），合并 PL-16/FT-61 证据与 `NetworkMediaPolicy` 方案后删除两者 |
| UX-11（P2） | FT-78 | 同一设置概览分类行不显示当前值摘要 | 保留 UX-11（P2），合并 FT-78 证据后删除 FT-78 |
| UX-12（P2） | SLOP-13 | 同一设置开关说明默认折叠在「i」图标后，削弱可发现性 | 保留 UX-12（P2），合并 SLOP-13 的误触/间距证据后删除 SLOP-13 |
| UX-16（P2） | FT-18 | 同一文件夹合并/展开无二次确认、无撤销 | 保留 UX-16（P2），合并 FT-18 证据后删除 FT-18 |
| UX-18（P2） | PL-41、FT-105 | 同一通知权限一次性引导后无再次开启入口/设置无状态行 | 保留 UX-18（P2），合并 PL-41/FT-105 证据后删除两者 |
| UX-28（P2） | FT-36 | 同一搜索结果隐藏立即消失、无撤销/无恢复入口 | 保留 UX-28，合并 FT-36 证据后删除 FT-36（FT-43/FT-48 为历史/收藏同类，可并入 UX-09） |
| UX-31（P2） | FT-42、COPY-15 | 同一「重置观看进度」同时移出历史但菜单未说明；FT-42 另提无撤销 | 保留 UX-31（P2），合并 FT-42/COPY-15 证据并补"撤销"建议后删除两者 |
| UX-33（P1） | FT-116 | 同一外部分享媒体不保存进度且界面无说明 | 保留 UX-33（P1），合并 FT-116 证据后删除 FT-116 |
| UX-42（P2） | FT-107 | 同一截图/录屏落盘路径与提示文案不符（Android 8–9 私有目录） | 保留 UX-42（P2），合并 FT-107 证据后删除 FT-107 |
| UX-49（P2） | FT-19 | 同一首页「播放网络媒体」仅链环图标无文字标签 | 保留 UX-49（P2），合并 FT-19 证据后删除 FT-19 |
| UX-56（P2） | FT-57 | 同一隐藏媒体页「全部恢复」无确认无撤销/无防抖 | 保留 UX-56（P2），合并 FT-57 防抖证据后删除 FT-57 |
| UX-58（P3） | FT-30 | 同一横向筛选行无溢出提示、标签筛选入口易藏屏外 | 保留 UX-58（P3），合并 FT-30 证据后删除 FT-30 |
| UX-59（P2） | FT-94 | 同一小组件空态文案/无操作引导；UX-59 侧重点按落点不符 | 保留 UX-59（P2），合并 FT-94 证据后删除 FT-94 |
| UX-61（P2） | FT-87 | 同一小组件播放按钮失败无反馈；FT-87 补充通知权限/冷启动 | 保留 UX-61（或 FT-87，建议 P2），合并证据后删除另一条 |
| UX-66（P2） | FT-68 | 同一字幕设置页无实时预览 | 保留 UX-66（P2），合并 FT-68 证据后删除 FT-68 |
| UX-74（P2） | PL-56 | 同一播放页横竖屏切换与方向设置互相覆盖；PL-56 为代码层实现细节 | 保留 UX-74（P2），合并 PL-56 证据后删除 PL-56 |
| FT-13（P1） | PL-12、FT-17 | 同为 `positionMs=0` 的观看状态口径不一致；PL-12 标题"已看完永远无法出现"与代码不符 | 保留 FT-13（P1）为主条；FT-17 保留为首页卡片子项或合并；PL-12 合并进 FT-13 后删除并修正措辞 |
| PL-57（P3） | AND-42 | 同一 PiP 缺少 RemoteAction 与 Android 12+ AutoEnter 参数；AND-42 另含 onUserLeaveHint 弃用 | 保留 AND-42（P2，或合并后 P2），吸收 PL-57 证据后删除 PL-57 |
| FT-62（P2） | FT-67（部分） | 同一网络媒体历史无法编辑/复制/展开完整地址 | 保留 FT-62（P2），把 FT-67 的复制/查看完整地址并入后删除 FT-67 |
| FT-114（P3） | FT-28（进程重建路径部分） | 同一进程重建后目录路径丢失；FT-28 另含滚动 key 缺搜索词 | 保留 FT-114，合并 FT-28 进程路径证据；FT-28 只保留滚动 key 纳入搜索词问题 |
| PL-10（P2） | FT-90 | PL-10 已明确覆盖外部媒体一次性静态交接进程回收丢失；FT-90 同因 | 保留 PL-10（P2），合并 FT-90 证据后删除 FT-90；FT-64 的错误文案/重新输入入口保留独立 |
| SLOP-25（P2） | FT-102、FT-26 | 同一弹层内嵌 `LazyColumn` 于 `verticalScroll` 的滚动冲突：队列弹层（SLOP-25/FT-102）与标签弹层（FT-26） | 保留 SLOP-25（P2），合并 FT-102 证据与 FT-26 作为跨弹层证据后删除两者 |
| SLOP-31（P3） | DS-60（拖拽条部分） | DS-60 的拖拽条文档句与 SLOP-31 的 controlBorder/文档冲突重叠 | 保留 SLOP-31 处理拖拽条 token；DS-60 只保留次按钮文档过时部分并修改标题/正文 |
| FT-59（P2） | UX-08、UX-50 | FT-59 = UX-08（隐藏后无撤销/入口）+ UX-50（隐藏空态来源文案缺失）的合并重述 | 保留 FT-59（P2）或 UX-08 为主条，合并 UX-50 空态文案后删除重复；各页隐藏无撤销（FT-43/FT-48）并入 UX-09 或作为子证据 |
| FT-117（P3） | DS-53、ENG-16、FT-10、FT-93 | 同根问题：领域层携带展示用中文标签/回退值并绕过 i18n 门禁（非同一代码点） | 保留 FT-117 作为治理主条（建议升级 P2），合并 DS-53/ENG-16/FT-10/FT-93 的证据清单后删除各子项或改为子条目 |
| DS-49（P3） | DSAD-02、DSAD-17 | 同根 token 化问题：离格 dp 值与 240 处 `.dp` 字面量；DS-49 侧重重网格规则，DSAD-02 侧重 48dp token | 建议合并为一条"间距/触控尺寸 token 化"，保留 DSAD-02（建议 P2）+ DS-49 证据，删除重复或保留两个跨引用子项 |

## 格式与优先级修订

| 主清单 ID / 范围 | 问题类型 | 问题 | 建议 |
|---|---|---|---|
| 汇总表（L18–33） | 格式缺失 | 正文称"编号前缀对应下表的审计域"，但汇总表无前缀列；06 映射 `UX`+`COPY`、07 映射 `SLOP`+`DSAD` 只能猜测 | 汇总表增加"前缀"列（DS=01，CP=02，AND=03，TV=04，A11Y=05，UX/COPY=06，SLOP/DSAD=07，RT=08，PL=09，FT=10，ENG=11） |
| FT-01–FT-118（118 条） | 字段名不符 | 使用 `功能域：` 而非条目格式规定的 `类别：`；脚本按"类别"统计会误判 118 条缺字段 | 统一改为 `类别：`，或更新"条目格式"说明允许 `功能域` 并同步解析规则 |
| 各域最后一条（DS-72、CP-100、AND-77、TV-42、A11Y-66、COPY-30、DSAD-23、RT-23、PL-72、FT-118、ENG-62） | 结构边界 | 每条后紧跟 `## 检查通过项` 的列表，没有分隔或下沉标题，按条目解析会把通过项误当条目字段 | 将 `检查通过项` 改为 `### 检查通过项` 并置于该域条目之前，或加 `---` 与独立二级标题隔离 |
| DS-01 | 优先级与定义不符 | P0 定义为崩溃/ANR、数据丢失、隐私安全红线、核心功能阻断；本条是 WCAG AA 对比度失败，P1 定义明确含"WCAG AA/48dp 不达标" | P0 → P1 |
| DS-01 | 内部数字不一致 | 现状写"浅色四套主题均触发"，建议写"把三套浅色主题…加入测试" | 统一按 `AppThemeId` 浅色主题实际数量表述并核对九套主题矩阵 |
| UX-01 | 优先级与定义不符 | 长按倍速设置对播放无效属功能失效，但核心播放未阻断、无数据/安全问题 | P0 → P1 |
| PL-01 | 证据强度/措辞 | 标题"可能残留 true"为条件推断（静态证据），却给 P0 | 补一次可复现步骤/录屏证据；无复现前降 P1 或标注"待复现" |
| AND-59 | 证据强度 | P0 依据静态阅读推断主线程耗时，无 StrictMode/Perfetto/ANR 实测数据 | 保留 P0 但补主线程 trace 或启动耗时数据，否则按 P1 |
| AND-60 | 证据强度/优先级冲突 | P0 依据"可能数百 ms–秒级"推断；同题 PL-35 标 P2 | 合并后补主线程耗时/ANR 复现证据，统一为 P0 或 P1 |
| PL-12 | 事实与标题冲突 | 标题"已看完徽标永远无法出现"、正文"目录/历史徽标显示未看"与代码不符：`MediaWatchStatusPolicy` 将 0 判 UNWATCHED，但 `HistoryPolicy` 将 0+有全长判 FINISHED，`HomeRails` 对 0 显示"已看完" | 并入 FT-13 并改为"目录/媒体徽标把自然播完（0+有全长）判为未看，历史/首页判为已看完，跨页口径冲突" |
| UX-79 | 事实依据错误 | 称历史筛选芯片使用"默认 Material 芯片高度（约 32–40dp）"，实际 `ChoiceChip` 统一走 `AppComponentTokens.ChipMinHeight = 44.dp` | 修正为 44dp 未覆写，并合并进 DS-35/A11Y-01 取证 |
| A11Y-25 | 证据冲突（与 RT-01/RT-02） | A11Y-25 称本轮已给搜索页与网络地址输入框补名称；RT-01/RT-02 运行时 audit 仍报 `text-field missing-name`（代码 `SearchScreen.kt:438`、`NetworkMediaDialog.kt:154` 确有 `semantics { contentDescription }`） | 需重新跑运行时 audit 核实语义是否落到同一个可编辑节点；在结论前以 RT-01/RT-02 为准，A11Y-25 收窄到 FolderSearchInput/ImportSearchInput |
| COPY-03 | 版本事实过时 | 称"实际 v2 备份还包含标签关联"；`LibraryBackup.kt` 当前为 v3，含 tags 与 isHidden | 改为 v3 并并入 FT-71 |
| CP-42 / ENG-02 | 参数数量不一致 | CP-42 写 49 参数、ENG-02 标题写 55 参数/正文"超过 50"，实测 `SettingsScreen` 签名为 48 个参数 | 统一改成实测数字并注明统计口径 |
| DS-35 / CP-46 / SLOP-18 | 优先级不一致 | 同为 48dp 不达标，A11Y-01 标 P1、其余标 P2；P1 定义明确包含 48dp 不达标 | 合并后统一 P1（或统一 P2 并修订 P1 定义） |
| A11Y-02 / UX-44 / SLOP-17 / FT-104 | 优先级不一致 | 同 `PlayerSettingsSheet.kt:407` 44dp，优先级 P1/P2/P2/P3 | 合并后统一 P1 |
| DS-13 / A11Y-04 / TV-37 | 优先级不一致 | 同 40dp 热区，P1/P2/P2 | 合并后统一 P1 |
| DS-70 / SLOP-05 | 优先级冲突 | 同卡片模板化问题，P3 vs P1 | 合并后统一（建议 P2；若认为视觉模板化属体验明显受损则 P1） |
| AND-59 / ENG-23 | 优先级冲突 | 同主线程初始化，P0 vs P1 | 合并后统一（见 AND-59 证据要求） |
| AND-47 / ENG-32 / PL-33 | 优先级冲突 | 同 R8 关闭，P1/P1/P2 | 合并后统一 P1 |
| AND-69 / ENG-37 / ENG-50 | 优先级冲突 | P2/P1/P1 | 合并为 ENG-37+ENG-50 后统一 P1（或 P2） |
| AND-75 / ENG-40 | 优先级冲突 | P3 vs P2 | 合并统一 P2 |
| ENG-01 / ENG-02 / CP-39 / CP-42 | 优先级口径 | 同一 800 行拆分，P1 vs P2；P2 定义含"可维护性" | 统一 P2，或在优先级定义中明确"800 行重构信号= P1" |
| DS-15 / DSAD-01 | 优先级冲突 | P2 vs P1 | 合并后统一 P2（token 治理属可维护性）或 P1 |
| DS-23 / DSAD-03 | 优先级冲突 | P2 vs P1 | 合并后统一 P2 |
| DS-17 / CP-90 / A11Y-61 / AND-57 | 优先级冲突 | P2 vs P3 | 合并统一 P2（高对比度设置不生效影响弱视用户） |
| DS-20 / AND-37 / UX-60 / DSAD-13 | 优先级冲突 | P2 vs P3 | 合并统一 P2 |
| SLOP-02 / UX-05 / RT-18 | 优先级冲突 | P1/P1/P2 | 合并统一 P1 |
| UX-10 / FT-61 / PL-16 | 优先级冲突 | P1/P1/P2 | 合并统一 P1 |
| UX-33 / FT-116 | 优先级冲突 | P1 vs P3 | 合并后按 P1 或统一 P2 并说明依据 |
| UX-03 / UX-04 / FT-69 | 优先级冲突 | 同备份覆盖无确认，P0/P1/P2 | 媒体库覆盖保留 P0、设置覆盖 P1（或合并为 P0 并注明）；FT-69 删除 |
| COPY-01 / FT-65 / FT-92 | 优先级冲突 | P1 vs P3 | 合并统一 P1 |
| DS-08 / A11Y-03 / SLOP-16 | 优先级冲突 | P1/P1/P2 | 合并统一 P1 |
| DS-38 / SLOP-20 / TV-42 / A11Y-37 | 优先级冲突 | P2/P2/P3/P3 | 合并统一 P2 |
| DS-41 / SLOP-30 | 优先级冲突 | P2 vs P3 | 合并统一 P2 |
| A11Y-30 / SLOP-24 | 优先级冲突 | P3 vs P2 | 合并统一 P2 |
| A11Y-53 / DS-04 | 优先级冲突 | P3 vs P1 | 合并统一 P1 |
| UX-84 / FT-82 / SLOP-32 | 优先级冲突 | P2/P2/P3 | 合并后统一 P2 |
| TV-04 / AND-26、TV-10 / AND-27、TV-34 / AND-31 | 优先级冲突 | P1/P2、P1/P2、P2/P3 | 分别合并并统一为 TV 条目的优先级 |
| ENG-15 / ENG-47 | 优先级冲突 | P2 vs P3 | 合并统一 P2 |
| RT-19 | 优先级建议 | 关闭子面板按返回出现全黑屏且后台继续播放，虽"偶现"但属核心界面阻断 | 建议 P2 → P1，并补复现条件/频率 |
| AND-52 | 需拆分 | 一条同时含 `PlayerScreenActions` 重复创建与 `rememberPlayerScreenState` 忽略设置两个不相关修复 | 拆为两条或分别并入 CP-02、CP-07（推荐后者） |
| AND-57 | 需拆分 | 一条同时含高对比度读取一次 + 颜色动画全量重启 | 高对比度部分并入 DS-17；颜色动画性能部分保留为独立条目 |
| DS-38 | 需拆分 | 一条同时含 `selected=false` 与"导入混入导航"两个独立信息架构问题 | selected 问题并入本簇；"导入是一次性动作"拆出或并入 DS-36 |
| DS-33 | 需拆分 | 一条同时含 PlayerSettingsSheet 组件分叉与 PlayerToolChip 44dp 触控 | 触控部分拆出并入 A11Y-02 |
| SLOP-12 | 需拆分 | 一条同时含按压反馈双机制与 IconButton 缺焦点环 | 拆为 DS-34 与 DS-06 两个证据来源，原条删除 |
| TV-24 | 需拆分 | 一条同时含控制层隐藏时方向键行为与进度条步长硬编码 10 秒 | 拆为两条或明确主次；步长部分改为读取 `seekStepMs` 独立验收 |
| PL-33 | 需拆分 | 一条同时含 Release 关闭 R8 与缺 Baseline Profile | R8 并入 AND-47，Baseline 并入 AND-48 |
| DSAD-18 | 需拆分 | 一条同时含 XML/Kotlin 双份维护与 v27/v31 缺 AmoledBlack 样式 | 分别并入 DS-45 与 DS-03 |
| ENG-31 | 需拆分 | 一条同时含主线程重配置（ANR）与失败原因丢失（错误处理） | 主线程并入 AND-60；失败原因映射保留独立 |
| FT-14 | 需拆分 | 一条同时含首页移除无撤销与确认文案与恢复账本矛盾 | 撤销部分保留 FT-14；文案部分并入 UX-21 |
| FT-28 | 需拆分 | 一条同时含滚动 key 未含搜索词与进程重建目录路径丢失 | 路径丢失并入 FT-114；滚动 key 保留独立 |
| RT-12 | 需拆分 | 一条同时含主题卡标题换行错位（并入 DS-10）与描述始终截断/无全文入口 | 标题部分并入 DS-10；描述截断保留独立并改标题 |
| UX-84 | 需拆分 | 一条同时含更新提示条 6 秒消失与无取消/自动下载开关 | 提示条并入 FT-82；取消下载/自动下载开关保留独立 |
| DS-60 | 需拆分 | 一条同时含次按钮 outline 文档与拖拽条 outline 文档；拖拽条与 SLOP-31 重叠 | 拖拽条并入 SLOP-31；DS-60 只保留次按钮文档修正并改标题 |
| DSAD-19 | 需拆分 | 一条同时含 M3 型阶偏移与设计文档漏列 `headlineMedium` | 型阶偏移保留；文档漏列并入 DSAD-16/DS-46 文档类条目 |
| AND-42 | 需拆分/重复 | 同时含 `onUserLeaveHint` 弃用/AutoEnter 与缺少 RemoteAction，与 PL-57 重复 | 与 PL-57 合并，必要时拆 AutoEnter 与 RemoteAction 两条验收 |
| FT-59 | 需拆分/重复 | 同时含隐藏后无撤销/恢复入口（UX-08）与空态来源文案不符（UX-50） | 拆分并入 UX-08/UX-50 后删除原条 |
| UX-09 | 计数口径 | 汇总型"撤销不统一"与逐页无撤销条目（UX-28、FT-36、FT-43、FT-47、FT-48 等）重复计数 | 保留 UX-09 为总则/索引，逐页条目保留为子项并明确不重复派工 |

## 抽查核对

| 抽查项 | 源码/脚本核对 | 结果 |
|---|---|---|
| 数量与编号 | 脚本解析 805 条：唯一边号 805、无重复 ID；各前缀连续无缺号；各域条目数与 P0–P3 分布逐项与汇总表一致（合计 805 / 10 / 112 / 430 / 253） | 一致；但汇总表缺"前缀"列，且 06/07 域各用两个前缀 |
| 六字段完整性 | 脚本逐条检查标题、优先级、类别/功能域、证据、现状与影响、优化建议、技能依据 | 805 条均有值；FT 118 条字段名为"功能域"而非"类别" |
| 证据路径存在性 | 抽查 CP-01、DS-01、DS-06、DS-08、DS-17、DS-35、DS-48、UX-01、UX-03、AND-47、PL-01 | 路径与行号均存在，数值/描述与源码一致 |
| CP-01 / AND-50 / PL-29 | `PlayerScreenEffects.kt:265-296` 核对 `PlaybackProgressEffect` 的 `delay(200L)` 循环与快照写入 | 属实，三条确为同一根因 |
| DS-06 / CP-47 | `rg -n '\bIconButton\(' app/src/main/java/com/liyifan/oneframe/ui \| wc -l` | 41 处，与"40+ / 41 处"一致 |
| DS-08 / A11Y-03 / SLOP-16 | `MediaStatusIndicators.kt:125-201` 核对 `labelSmall` + `padding(vertical = 2.dp)` 的 Surface.clickable | 属实，热区约 18–22dp；"+" 同样 2dp 内边距 |
| DS-35 / A11Y-01 | `ComponentTokens.kt:18` 核对 `ChipMinHeight = 44.dp` | 属实；UX-79 所称 32–40dp 不成立 |
| DS-48 / TV-41 | `Theme/AppFocusIndication.kt` 核对 `AppFocusDefaults.CornerRadius = 12.dp` | 属实 |
| DS-17 / CP-90 / A11Y-61 / AND-57 | `Theme.kt:82-95` 核对 `remember(context)` 读取 `high_text_contrast_enabled`，无 ContentObserver | 属实 |
| DS-38 / SLOP-20 / TV-42 / A11Y-37 | `HomeNavigationRail.kt` 核对所有 `NavigationRailItem(selected = false)`；L3 文件头仍写 `Icons.Rounded`（DS-65 属实） | 属实 |
| DS-01 / SLOP-08 | `HomeComponents.kt:136-141` 核对渐变 0.52/0.16/0.36/0.9，白色标题与 accent 圆点 | 属实；文字"四套"与建议"三套"不一致 |
| UX-01 | `PlaybackSpeedPolicy.kt:17,43-44` 核对 `LONG_PRESS_SPEED = 2f`，`PlayerGestureHost.kt:116` 固定传入 2x | 属实 |
| AND-47 / PL-33 / ENG-32 | `app/build.gradle.kts:44` 核对 `isMinifyEnabled = false` | 属实 |
| UX-03 / UX-04 / FT-69 | `SettingsBackupSection.kt:113-119,185-231` 核对解码成功后直接 `applyBackup` / `importLibraryBackup`，无确认 | 属实 |
| PL-01 | `PipModeState.kt` 核对仅 MutableStateFlow + `setInPip`，无 `reset()`；写入源为 `MainActivity.onPictureInPictureModeChanged` | 静态属实；"可能残留"为条件推断，缺复现证据 |
| RT-01 / RT-02 vs A11Y-25 | `SearchScreen.kt:426-438`、`NetworkMediaDialog.kt:148-157` 确有 `semantics { contentDescription = fieldDescription }`；但 RT-01/02 运行时 audit 报 missing-name | 存在静态修复与运行时结论冲突，需复测确认（见修订表） |
| PL-12 / FT-13 / FT-17 | `MediaWatchStatusPolicy.kt:17-24`（0→UNWATCHED）、`HistoryPolicy.kt:86-93`（0+时长→FINISHED）、`HomeRails.kt:249-256`（0→已看完） | FT-13/FT-17 与代码一致；PL-12 "已看完徽标永远无法出现/历史显示未看"不准确 |
| CP-42 / ENG-02 | `SettingsScreen.kt:215-263` 实测参数列表 48 个 | 清单写 49 / 55 与实际不符 |
| UX-79 | `ChoiceChip.kt:55` 使用 `AppComponentTokens.ChipMinHeight`，`HistoryFilterControls.kt` 未覆写 | 实际继承 44dp，非 32–40dp |
| COPY-03 / FT-71 / ENG-60 | `LibraryBackup` L2 与 `LibraryBackup.kt` 说明当前为 version=3（含 tags/isHidden），兼容 v1/v2 | COPY-03 的 v2 说法过时 |
| 汇总"检查通过项" | 各域最后条目后紧跟 `## 检查通过项` 列表 | 内容不在 805 条内，但层级易被脚本误解析为最后条目子项 |
| 优先级 P0 复核 | 10 条 P0 逐条对照定义 | 5 条符合定义（TV-01/02/03、UX-02、UX-03）；2 条建议降级（DS-01、UX-01）；3 条为条件/风险推断需补实测（AND-59、AND-60、PL-01） |

## 结构性建议

无新增产品条目；只建议补充以下清单元数据与执行结构，不改变产品范围。

1. **编号前缀映射表**：在汇总表增加"前缀"列并说明 06 域含 `UX`+`COPY`、07 域含 `SLOP`+`DSAD`，修复"编号前缀对应下表审计域"但表中无前缀的问题。
2. **主条目 + 子证据分层**：对重复簇建议采用"一条主条目 + 证据列表（`多文件/多页面`）"，并在被合并项位置保留一行 `→ 已并入 XXX` 指针，避免后续派工时重复实现，同时不丢失各页面定位信息。
3. **修复批次与依赖建议**：在正文末尾增加"建议修复批次"小节，按依赖串联批次而非按域：
   - 批次 1（阻断/数据/安全，先测再修）：P0 及 PL-07/AND-43/AND-36 等；
   - 批次 2（无障碍与触控基线，含统一焦点环组件 + ChoiceChip/TextButton/图标按钮 + 输入框语义）：DS-06/07、A11Y-01/02/05、DS-11~13、A11Y-21~26，完成后跑 RT audit 回归；
   - 批次 3（一致性重构）：DS-27/26/29/30、DSAD-03/05/06、ENG-01/02 等；
   - 批次 4（测试与 CI 门禁）：AND-69/70/71/75、ENG-37/38/40/48/49，先落门禁再收敛剩余 P2/P3。
4. **验收标准（DoD）**：为每条补充"可机器验证的完成条件"至少一列/一行，例如触控目标 ≥48dp 的 Compose 测试、对比度合成矩阵单测、焦点环门禁扫描、`connectedDebugAndroidTest` 结果链接；无验收标准不得关闭条目。
5. **依赖与冲突标注**：显式标注互斥/先后关系，例如 `AND-01/PL-09/TV-33` 关于 `configChanges` 的策略冲突（移除 vs 补齐）、DS-01/DS-02/DSAD-01/DS-15 遮罩 token 与对比度修复的先后、AND-47/AND-48 R8 与 Baseline Profile 同批验证。
6. **证据等级标签**：为条目增加 `静态扫描 / 运行时 audit / 实测 profile` 标签，将 PL-12、A11Y-25、AND-59、AND-60、PL-01 等"静态推断与运行时结论冲突或未复现"的条目标为待复测，避免按错优先级派工。
7. **优先级校准**：按本轮修订表中的优先级冲突项统一主条目优先级；特别把"48dp/WCAG AA 不达标统一 P1""P0 仅保留已验证的阻断/数据/安全/ANR"写入头部说明，并补充 800 行拆分等可维护性条目的优先级约定。
