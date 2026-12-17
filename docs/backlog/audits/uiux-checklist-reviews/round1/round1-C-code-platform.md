# 第 1 轮-C 独立复核（代码 / 平台 / 工程）

VERDICT: NEEDS_ADDITIONS

> 复核日期：2026-12-17 · 基线：`b4a7e61` / v0.8.9 · 只读复核，未改动 app 源码/配置/主清单。
> 范围：`app/src/main/java` 全部子包、`AndroidManifest.xml`、`app/build.gradle.kts`、`gradle/libs.versions.toml`、`.github/workflows/android-ci.yml`、`scripts/`、`proguard-rules.pro`、资源 XML 与测试源码。
> 技能参考：chrisbanes（compose-performance / compose-state-and-effects / compose-component-design / compose-focus-navigation / compose-ui-testing-patterns / kotlin-api-design / kotlin-control-flow / kotlin-concurrency-and-flow / simplify-changes）、官方 Android 技能（jetpack-compose-performance / adaptive / edge-to-edge / navigation-event / anr-audit-and-fix / testing-setup / glance-appwidget-updates-and-memory）、compose_skill 与 aldefy compose-expert 参考。
> 新增前已在主清单按关键词检索：`inFlight`、`queries`、`resolveActivity`、`checkJob`、`onHostResumed`、`UpdateLifecycleEffect`、`orchestrator`、`configuration-cache`、`索引/index` 等均无对应条目。

## 新增条目

## [R1C-01] ThumbnailStore.inFlight 按 URI 无限增长且从不清理
- 优先级：P2
- 类别：内存 / 并发
- 证据：`app/src/main/java/com/liyifan/oneframe/data/ThumbnailStore.kt:44-45`（`private val inFlight = mutableMapOf<String, Mutex>()`）、`:62-63`（`inFlight.getOrPut(uri) { Mutex() }`，全文件无任何 `inFlight.remove/clear` 调用）
- 现状与影响：每个加载过的唯一缩略图 URI 都会在进程生命周期内永久保留一个 key 字符串 + `Mutex` 对象；`load()` 完成、失败或协程取消后均不移除。媒体库较大且用户持续浏览首页/目录/搜索时，map 随唯一 URI 数单调增长，属于与磁盘缓存无关的内存对象泄漏；与 ENG-22（磁盘无上限）、AND-64（位图 LRU）是不同问题。
- 优化建议：在 `keyMutex.withLock` 的 `finally` 中按引用计数清理条目，或改用固定分段锁（按 `uri.hashCode()` 映射到 N 个 Mutex）消除 map；补并发/取消单测验证加载结束后 `inFlight` 为空。
- 技能依据：chrisbanes `kotlin-concurrency-and-flow`（结构化并发、取消与共享状态）；`jetpack-compose-performance` Memory/allocation。

## [R1C-02] Manifest queries 只声明 video/* 与 audio/*，Android 11+「用其他应用打开」mkv/m3u8 会误报无应用
- 优先级：P2
- 类别：Android 平台 / 包可见性
- 证据：`app/src/main/AndroidManifest.xml:11-28`（`<queries>` 中 VIEW/SEND 仅声明 `video/*`、`audio/*`）；`AndroidManifest.xml:86-90,107-111`（本应用入口明确支持 `application/x-matroska`、`application/x-mpegurl`、`application/vnd.apple.mpegurl`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerMediaFileActions.kt:69-70`（`viewIntent.resolveActivity(context.packageManager) == null` → 返回 `NO_HANDLER`）
- 现状与影响：Android 11+ 包可见性过滤下，带 `application/x-matroska`、`application/x-mpegurl`、`application/vnd.apple.mpegurl`（以及 `application/octet-stream` 等探测值）的 ACTION_VIEW 对 `resolveActivity` 不可见，即使设备已安装 VLC/MPV 也会提示「无可用处理应用」；这是全设备范围的误判，不同于 TV-36 的 TV 死按钮。
- 优化建议：在 `<queries>` 为 VIEW 补充这三个 MIME（并与外部打开入口的 MIME 列表保持单一来源）；或删除 `resolveActivity` 预检，直接 `Intent.createChooser` 并捕获 `ActivityNotFoundException`；增加 manifest queries 与入口 MIME 一致性的单测/脚本门禁。
- 技能依据：Android 11 包可见性（PackageManager `<queries>`）；官方 `adaptive` 能力探测；`compose-expert` platform integration。

## [R1C-03] 每次回到前台触发两次 onHostResumed，授权返回可能连拉两次安装器
- 优先级：P2
- 类别：生命周期 / 重复副作用
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:191-196`（`onResume` 直接调用 `updateManager.onHostResumed()`）；`MainActivity.kt:347`（组合内 `UpdateLifecycleEffect(container.updateManager)`）+ `app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:83-88`（`LifecycleResumeEffect` 再次调用 `onHostResumed()`）；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:610-645`（`onHostResumed` 每次执行 `canRequestPackageInstalls()` binder IPC；`pendingInstallAfterPermission && canInstall` 分支 `launchInstaller` 后 return，但未写 `autoInstallAttemptedVersion`）
- 现状与影响：同一对象每 RESUME 收到两次调用。常规路径重复执行权限 binder IPC、APK 文件检查与节流检查；从「安装未知应用」设置页返回时，第一次调用在 pending 分支启动安装器并清除 pending，第二次调用立即落入自动安装分支 `maybeAutoRequestInstall → startInstall → launchInstaller`（手动安装路径未设置 `autoInstallAttemptedVersion`），可能连续拉起两次系统安装器。
- 优化建议：只保留 `UpdateLifecycleEffect` 一处入口，删除 `MainActivity.onResume` 中的直接调用；`onHostResumed` 内加同帧/短时重入保护；补「授权返回只启动一次安装器」单测。
- 技能依据：chrisbanes `compose-state-and-effects`（副作用唯一归属与生命周期）；`kotlin-concurrency-and-flow`。

## [R1C-04] UpdateManager.checkJob 在连通性回调线程与主线程间无同步读写
- 优先级：P2
- 类别：并发 / 竞态
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:50`（普通 `private var checkJob: Job? = null`）、`:56-66`（`registerDefaultNetworkCallback` 回调运行在 ConnectivityThread）、`:72-93`（`onNetworkEnvironmentChanged` 内部 `checkJob?.cancel(); checkJob = scope.launch { ... }`）、`:172-183,209-229`（主线程 `setOfflineMode` / `checkOnForeground` / `manualCheck` 同样 cancel+assign）
- 现状与影响：`checkJob` 是非原子、无可见性保证的可变字段，被主线程与网络回调线程并发改写。两条路径交错时可丢失对最新 Job 的引用：开启仅离线模式时取消不到刚由网络回调发起的检查，或残留孤儿检查任务；`mutex` 只串行化 `checkInternal` 执行体，不能保护字段本身。
- 优化建议：把 `checkJob` 的读改写收口到单一串行上下文（`Dispatchers.Main.immediate` / `mainHandler` 或单消费者 Channel/actor），或使用 `AtomicReference<Job?>` + `getAndSet(null)?.cancel()`；补网络回调与手动检查并发触发的单测。
- 技能依据：chrisbanes `kotlin-concurrency-and-flow`（共享可变状态收口、取消语义）；官方 `anr-audit-and-fix`。

## [R1C-05] 导入页每次勾选都在主线程规范化并编码全部已选路径后写入 SharedPreferences
- 优先级：P3
- 类别：性能 / 主线程 IO
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:153-168`（`toggleSelection` 末尾同步 `persistBrowseState()`，`enterDirectory`/`navigateUp`/`clearSearch` 等同样调用）、`:202-211`（同步 `MediaFolderTree.normalizeSelection` 后调用 `browseStateStore.save`）、`:72-73`（构造器同步 `browseStateStore.load()`）、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportBrowseStateStore.kt:25-31`（`ImportBrowseStateCodec.encode` + `edit().apply()` 在调用线程执行）
- 现状与影响：codec 允许最多 500 条路径、单条 4096 字符、编码上限 64KB；每次点击复选框或切换目录都在主线程做 O(选中数 × 路径长度) 的归一化、转义与整串拼接，再触发 SharedPreferences 写入。全选大量文件夹时连续点按有掉帧风险。CP-96 只覆盖首次组合读取，不覆盖每次交互的同步编码写入。
- 优化建议：改为 `snapshotFlow` + `debounce` + `conflate` 在 IO 协程中落盘，或仅在离开页面/开始导入时保存；构造器 `load()` 移到 IO 并在恢复完成前保持初始状态。
- 技能依据：chrisbanes `kotlin-concurrency-and-flow`（阻塞工作 dispatcher、flow 操作符）；官方 `jetpack-compose-performance`。

## [R1C-06] CI 第三方 GitHub Actions 仅引用可变 tag，未固定 commit SHA
- 优先级：P3
- 类别：工程 / 供应链安全
- 证据：`.github/workflows/android-ci.yml:26,29,35,40,59,67`（`actions/checkout@v4`、`actions/setup-java@v4`、`android-actions/setup-android@v3`、`gradle/actions/setup-gradle@v4`、`actions/upload-artifact@v4`）、`:21`（`runs-on: ubuntu-latest`）
- 现状与影响：上游可重新指向 tag，工作流在具备仓库读 token 与构建环境的 runner 上执行这些 action；`ubuntu-latest` 与默认 build-tools 的滚动也会引入未锁定变化。与 ENG-34（Gradle Wrapper 校验和）同属可重复构建/供应链缺口。
- 优化建议：将全部 `uses` 固定为完整 40 位 commit SHA 并保留版本注释，启用 Dependabot 的 `github-actions` 生态自动升级；runner 镜像固定到版本化标签。
- 技能依据：供应链安全基线；官方 `testing-setup` CI 配置建议。

## [R1C-07] media_items 缺少 lastPlayedAt/isFavorite/isHidden 索引，历史/收藏/隐藏查询全表扫描
- 优先级：P3
- 类别：数据层 / 性能
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaItemEntity.kt:27-30`（仅 `uri` 唯一索引与 `(folderId, parentPath)` 索引）；`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:25-32`（`WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC, id DESC`、`WHERE isFavorite = 1 AND isHidden = 0`、`WHERE isHidden = 1`）；`app/schemas/com.liyifan.oneframe.data.MediaLibraryDatabase/5.json` 无对应索引
- 现状与影响：条目达到数万级后，播放进度每次写库都会使 `observeHistory` / `observeFavorites` / `observeHidden` 三个 Flow 重新执行无索引过滤与临时排序，叠加首页/历史的整表流重组放大 IO 与主线程压力。
- 优化建议：新增迁移 5→6 建立 `lastPlayedAt`、`isHidden`、`(isFavorite, isHidden)` 索引；用 Room schema 与 `EXPLAIN QUERY PLAN` 断言走索引，并同步更新迁移测试。
- 技能依据：Room 查询计划与迁移实践；官方 `testing-setup`。

## [R1C-08] 关于页打开链接失败被静默吞掉，无浏览器/TV 设备点按无任何反馈
- 优先级：P3
- 类别：UX / 平台健壮性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:91-107`（`safeUriHandler.openUri` 仅 `runCatching { context.startActivity(intent) }`，无失败分支与提示）、`:96-101`（无 `resolveActivity`/`ActivityNotFoundException` 处理）
- 现状与影响：设备没有浏览器或 TV 无 ACTION_VIEW 接收方时，点击隐私说明链接或 GitHub 入口静默无反应，用户会误判界面失效；与 A11Y-30（重复入口）、TV-39（链接不可 D-pad 聚焦）不同，这是打开失败的反馈缺失。
- 优化建议：失败时弹 Snackbar/HUD 告知原因并展示可复制的仓库地址；或点击前用能力探测决定隐藏/禁用并给出说明。
- 技能依据：官方 `adaptive`（设备能力探测）；`ux-writing` 错误反馈原则。

## [R1C-09] 仪器测试未启用 AndroidX Test Orchestrator，用例间共享进程状态
- 优先级：P3
- 类别：测试基础设施
- 证据：`app/build.gradle.kts:28`（仅声明 `AndroidJUnitRunner`）、`:101-105`（androidTest 依赖无 `androidx.test:orchestrator` / 显式 `runner`、`rules`）；`app/src/androidTest/java/com/liyifan/oneframe/system/AppIconManagerInstrumentedTest.kt`（会修改 activity-alias 组件状态）、`ui/theme/ThemeAuditScreenshotTest.kt` 与 `ui/settings/SettingsScreenTest.kt`（共享应用 SharedPreferences / Room / 播放器单例）
- 现状与影响：全部仪器测试在同一进程顺序执行，前一个用例遗留的组件启用状态、设置、数据库与播放器状态会污染后续用例；开启 Gradle Managed Devices 并行后更易出现顺序依赖与偶发失败。
- 优化建议：加入 `androidTestUtil("androidx.test:orchestrator")` 并配置 `testOptions { execution = ANDROIDX_TEST_ORCHESTRATOR }`（GMD 场景同样开启），每个用例独立进程与清数据；对修改全局状态的用例显式恢复现场。
- 技能依据：官方 `testing-setup`（测试隔离与 runner 配置）。

## 需修订条目

- **ENG-19（P1）→ 证据数字过期**：主清单写「`app/src/main` 共 242 处 `runCatching`」，实际当前基线 `rg -c runCatching app/src/main` 合计 **251 处**（逐文件统计一致），建议更正为 251；典型位置与结论成立。
- **AND-71（P1）→ 证据数字过期**：主清单写「17 个仪器测试文件、约 70+ `@Test`」；17 个文件准确，`@Test` 实际 **68 个**（`grep -rn '@Test' app/src/androidTest | wc -l` = 68），建议改为 68。
- **CP-42（P2）与 ENG-02（P1）→ 同一问题重复且参数数量/行号均不准**：实际 `SettingsScreen.kt` 私有 `SettingsScreen(` 位于第 215 行，参数为 **48 个**（`:216-263`），` ) {` 结束于第 264 行；CP-42 写 49 个、ENG-02 写「55 个 / 超过 50 个 / :216-267」均不实。建议合并为 ENG-02 一条并更正为「48 个参数，签名 :215-264」，删除 CP-42 或改为交叉引用。
- **重复条目组（建议保留一条权威条目并交叉引用，避免双倍排期与统计虚高）**：
  - `DS-06`（P1）≈ `CP-47`（P2）≈ `TV-07`（P1）≈ `A11Y-06`（P1）：同一批 41 处裸 `IconButton` / M3 组件缺焦点环，四个域重复计数；建议保留 `DS-06` 为主，合并 A11Y-06 的语义补充。
  - `DS-09`（P1）≈ `CP-48`（P2）≈ `A11Y-42`（P2）：Hero 固定 184/168dp 高度大字号溢出，三处同源。
  - `A11Y-04`（P2）≈ `DS-13`（P1）≈ `TV-37`（P2）：播放器顶栏标题点击区 40dp，三处同源；建议保留 `DS-13`（或 A11Y-04）为主。
  - `AND-47`（P1）≈ `ENG-32`（P1）≈ `PL-33`（P1）：Release 关闭 R8 与资源瘦身，三处重复；建议保留 `AND-47`，ENG-32/PL-33 改为引用。
  - `AND-59`（P0）≈ `ENG-23`（P1）：Application.onCreate 主线程重初始化，同一缺陷两个优先级；建议保留 AND-59 并合并优化建议。
  - `UX-10`（P1）≈ `FT-61`（P1）≈ `PL-16`（P2）：「仅离线模式」未约束网络媒体，三处同源，建议保留 `UX-10` 并合并离线拦截建议。
  - `ENG-01`（P1）≈ `CP-39`（P2）：Settings 文件超 800 行重构，两处同源；建议以 ENG-01 为准。
  - `AND-71`（P1）≈ `ENG-38`（P1）：CI 不跑仪器测试，两处同源，建议合并保留一条。
  - `TV-03`（P0）≈ `AND-25`（P2）：各页面缺初始焦点，两处同源。
  - `DS-03`（P1）≈ `DSAD-18`（P2）：AmoledBlack 缺失于 v27/v31，建议合并。
- **补充核实（无误报，无需修改）**：DS-01、DS-03、DS-06、DS-09、CP-01、CP-02、CP-09、CP-33、AND-01、AND-13、AND-41、AND-47、AND-54、AND-60、AND-71、TV-01、TV-02、TV-05、TV-11、A11Y-01、A11Y-21、A11Y-25、A11Y-39、UX-01、UX-02、UX-03、UX-10、COPY-01、SLOP-01、PL-01、PL-02、PL-04、PL-07、PL-08、FT-01、FT-02、FT-79、ENG-01、ENG-02、ENG-09、ENG-17、ENG-18、ENG-19、ENG-21、ENG-42、ENG-46、ENG-50 的 file:line 与事实均成立（仅上述计数项需更正）。

## 抽查记录

抽查方法：按 P0/P1 分层抽取 46 条（超过要求的 30 条），逐条读取所引 `file:line` 与上下文、运行 `rg`/`grep` 复核计数类证据，并核对代码行为与结论一致性。

| 编号 | 抽查证据位置 | 结论 |
|---|---|---|
| DS-01 | `HomeComponents.kt:110-180`、`Color.kt:195-230` | 成立：遮罩色标 0.52/0.16/0.36/0.9、圆点 `appColors.accent`、标题白字与 `overlayAccent` 摘要一致 |
| DS-03 | `values/themes.xml:99-109`、`values-v31/themes.xml:1-75`、`values-v27/themes.xml:50-66` | 成立：v31/v27 均止于 NightBerry，AmoledBlack 仅存在于默认目录 |
| DS-06 | `rg '\bIconButton\(' app/src/main/java/.../ui` | 成立：精确命中 41 处 |
| DS-09 | `HomeComponents.kt:118-123` | 成立：`height(if (isLandscape) 168.dp else 184.dp)` |
| CP-01 | `PlayerScreen.kt:424-457`、`PlayerScreenEffects.kt:266-294` | 成立：200ms 轮询 onSnapshot 改写 ui 状态 |
| CP-02 | `PlayerScreen.kt:160-184`、`PlayerScreenActions.kt:50-71` | 成立：每次重组直接构造 `PlayerScreenActions` |
| CP-09 | `PlayerRoute.kt:47-91` | 成立：AnimatedContent 内容闭包读取外层状态 |
| CP-33 / PL-04 | `PlayerExternalSubtitle.kt:187-227` | 成立：`restoreForItem` 仅以 `restoreHandledItemId` 去重，无 generation 序号 |
| AND-01 | `AndroidManifest.xml:69` | 成立：MainActivity 声明 configChanges（orientation/screenSize/...） |
| AND-13 | `AndroidManifest.xml:66-74` | 成立：无 `windowSoftInputMode` |
| AND-41 | `PlaybackService.kt:61-67`、`ContinueWatchingWidgetProvider.kt:141-175` | 成立：`sync` 用 `startService` 并被 `runCatching` 吞掉 |
| AND-47 / ENG-32 | `app/build.gradle.kts:42-49` | 成立：`isMinifyEnabled = false`，无 `isShrinkResources`，proguard-rules 仅注释 |
| AND-54 | `HomeViewModel.kt:106-117,262-315` | 成立：`combine(...).stateIn(viewModelScope)` 无 `flowOn(IO)`，`buildReadyState` 全量分组排序 |
| AND-60 | `ScreenRecordingService.kt:90-219,289-381` | 成立：`onStartCommand`/`handleStart`/`finishRecording` 在主线程同步 prepare/start/stop/MediaStore 提交 |
| AND-71 | `.github/workflows/android-ci.yml:42-73`、`find app/src/androidTest` | 成立（数量需更正：17 文件 / 68 `@Test`，非 70+） |
| TV-01 | `PlayerScreenEffects.kt:195-240`、`PlayerScreenLayout.kt:108-116` | 成立：自动隐藏 LaunchedEffect 无焦点/按键检查，3.5s 后无条件隐藏 |
| TV-02 | `PlayerScreenLayout.kt:222-235,525-539`、`PlayerScreen.kt:527-530` | 成立：控制层唤出无显式焦点落点请求 |
| TV-05 | `AndroidManifest.xml:30-35,47-48` | 成立：仅声明 leanback/touchscreen 非必需，RECORD_AUDIO 未声明 microphone uses-feature 非必需 |
| TV-11 | `PlayerOverlays.kt:75-77`、`PlayerControls.kt:167-182` | 成立：PiP 入口仅以 `isVideo` 控制，未按 FEATURE_PICTURE_IN_PICTURE 守卫 |
| A11Y-01 | `ComponentTokens.kt:18`、`ChoiceChip.kt:40-70` | 成立：`ChipMinHeight = 44.dp` 且 `heightIn(min = ...)` |
| A11Y-21 | `RenameMediaDialog.kt:100-125` | 成立：OutlinedTextField 仅 placeholder，无 label/contentDescription |
| A11Y-25 | `FolderSearchBar.kt:60-85` | 成立：仅 placeholder，无 label/contentDescription |
| A11Y-39 | `AppButtons.kt:60-80,130-145` | 成立：主/次按钮 `.height(height)` 固定 48dp |
| UX-01 | `PlayerGestureHost.kt:113-118`、`PlaybackSpeedPolicy.kt:17,43-44`、`SettingsScreen.kt` | 成立：长按始终 `effectiveSpeed(..., true)` → 常量 2x；`settings.longPressSpeed` 未传入播放链路 |
| UX-02 | `FolderControls.kt:623-635`、`FolderScreen.kt:187`、`FolderViewModel.kt:474-495` | 成立：`onMarkSelectedUnwatched = viewModel::resetSelectedWatched` 直接执行批量清零无确认/无撤销 |
| UX-03 | `SettingsBackupSection.kt:180-240` | 成立：解码成功后直接 `importLibraryBackup` 覆盖写回，无确认步骤 |
| UX-10 | `strings_settings.xml:132-133`、`NetworkMediaDialog.kt:104-119` | 成立：文案承诺不发起任何网络请求，网络媒体入口未受离线模式拦截 |
| COPY-01 | `NetworkMediaPolicy.kt:25`、`ExternalFilePolicy.kt:17-18`、`M3uPlaylistPolicy.kt:29` | 成立：中文兜底常量硬编码在 domain |
| SLOP-01 | `PlayerControls.kt:388-430` | 成立：主播放键 72dp 白底，浅色主题仅 1dp outline 区分 |
| PL-01 | `PipModeState.kt:17-30`、`MainActivity.kt:77-83` | 成立：仅依赖 `onPictureInPictureModeChanged` 写回，无 onStop/onResume 兜底校正 |
| PL-02 | `PlayerViewModel.kt:229-237` | 成立：`recordPosition` 使用 `_uiState.value.item` 当前条目写入进度 |
| PL-07 | `PlayerScreen.kt:401-422`、`PlayerScreenEffects.kt:397-401` | 成立：`onDisposeCleanup` 无条件 `engine.stopAndClear()` 与 `PlaybackService.stop` |
| PL-08 | `ContinueWatchingWidgetProvider.kt:148-175,168` | 成立：widget 直接 `engine.prepareAndPlay(...)`，不创建 ViewModel，不落盘进度 |
| FT-01 | `ImportViewModel.kt:171-190`、`MediaRepository.kt:166-239` | 成立：`viewModelScope.launch` 导入，页面销毁取消协程，导入循环无事务 |
| FT-02 | `MediaPermissions.kt:31-42` | 成立：API 34+ `hasPermission` 要求 READ_MEDIA_AUDIO 与 VIDEO/VISUAL_USER_SELECTED 同时满足 |
| FT-79 | `UpdateManager.kt:221-229,354-356`、`UpdatePrompt.kt:458` | 成立：manual 与 background 均走 `!forceDownload` 的 skipped 提前返回，无提示按最新版本处理 |
| ENG-01 | `wc -l SettingsComponents.kt` | 成立：937 行 |
| ENG-02 / CP-42 | `SettingsScreen.kt:215-264` | 成立但数字不准：实际 48 参数，非 55/49 |
| ENG-09 | `AppSettingsBackup.kt:331`、`LibraryBackup.kt:273` | 成立：两套独立手写 JSON 解析器与各自异常类 |
| ENG-17 | `UpdateErrorMessages.kt:110-160` | 成立：按中文字符串相等匹配映射错误资源 |
| ENG-18 | `grep -rn 'catch (_: Exception)' app/src/main` | 成立：精确 49 处 |
| ENG-19 | `rg -c runCatching app/src/main` | 成立但数字过期：实际 251 处（清单写 242） |
| ENG-21 | `PlayerSeekPreview.kt:94-98` | 成立：`cacheDir/seek_previews` 未纳入清除缓存 |
| ENG-42 | `scripts/release.sh:55-58` | 成立：apksigner 缺失时跳过 verify 继续提交/推送/发布 |
| ENG-46 | `scripts/theme-audit.sh:45-62` | 成立：解析失败 `normalized="0"`，compare `|| true` |
| ENG-50 | `find app/src/test -name '*ViewModel*'` | 成立：8 个 ViewModel 均无 JVM 单测 |

### 技能覆盖映射（本轮新增条目）

| 技能 | 用于确认的新增点 |
|---|---|
| chrisbanes `kotlin-concurrency-and-flow` | R1C-01（inFlight 泄漏与取消清理）、R1C-03（副作用归属）、R1C-04（checkJob 跨线程竞态）、R1C-05（主线程编码落盘） |
| chrisbanes `compose-state-and-effects` | R1C-03（MainActivity.onResume 与 LifecycleResumeEffect 双重副作用） |
| 官方 `adaptive` / `jetpack-compose-performance` | R1C-02（queries 包可见性）、R1C-08（无浏览器/TV 设备能力探测）、R1C-05（主线程工作） |
| 官方 `testing-setup` | R1C-09（Test Orchestrator 隔离）、R1C-06（CI 配置加固） |
| 官方 `anr-audit-and-fix` | R1C-04（跨线程状态与主线程回调） |
| `glance-appwidget-updates-and-memory` / `navigation-event` / `edge-to-edge` / `compose-focus-navigation` | 对照复核：widget Memory/CountDownLatch、Back 事件、Insets 与 TV 焦点问题已分别被 AND-34/35/36、AND-19/21、AND-13/14/15、TV-01~24 覆盖，未见需追加项 |
