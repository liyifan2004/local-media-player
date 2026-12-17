# 第 2 轮-C 独立复核（代码 / 平台 / 设计 / 无障碍）

VERDICT: NEEDS_ADDITIONS

> 复核日期：2026-12-17 · 基线：`b4a7e61` / v0.8.9 · 只读复核，未改动任何 app 源码/配置/主清单。
> 范围：主清单 `docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md`（656 条，含第 1 轮 A–F 新增与修订）、`app/src/main/java`、`app/src/main/res`、`AndroidManifest.xml`、`app/build.gradle.kts`、`.github/workflows/android-ci.yml`、`scripts/`、`docs/design-system.md`。
> 方法：按 chrisbanes compose-state-and-effects / compose-focus-navigation / compose-performance / kotlin-concurrency-and-flow、官方 Android（jetpack-compose-performance / testing-setup / glance-appwidget-updates-and-memory / accessibility）、material-3、accessibility-audit、design-system-adoption 逐项对照源码；新增前已按关键词检索主清单，未发现重复条目。

## 新增条目

## [R2C-01] 搜索使用前导通配 `LIKE '%…%'` 全表扫描，多词最多 8 次串行扫表，缺少 FTS/索引
- 优先级：P2
- 类别：数据层 / 搜索性能
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:69-74`（`WHERE isHidden = 0 AND (title LIKE :pattern ESCAPE '\' OR fileName LIKE :pattern ESCAPE '\') ORDER BY addedAt DESC, id DESC`）；`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:143-157`（逐词元串行调用 `searchByPattern`，最多 `MAX_QUERY_TOKENS = 8` 次，每次返回整行实体再取 id 交集）；`app/src/main/java/com/liyifan/oneframe/data/MediaItemEntity.kt:27-30`（无标题/文件名索引，LIKE 前导 `%` 也无法走 B-tree 索引）
- 现状与影响：每次输入停顿（200ms 防抖）后，单关键词即全表扫描 + 排序；多词查询最多 8 次串行全表扫描，每次都把完整 `MediaItemEntity` 行读入内存再互相交集。条目达到数万级时搜索延迟随词数与库规模线性放大、耗电与 GC 压力显著，且排序 `addedAt DESC, id DESC` 无索引还要临时排序。FT-39 只覆盖输入长度，CP-62 只覆盖内存重算，均未覆盖 SQL 查询计划。
- 优化建议：引入 Room `@Fts4`/`@Fts5` 虚拟表（或等价倒排表）建立标题+文件名索引，搜索直接走 MATCH 并按 token 交集/排序；过渡方案至少让 DAO 只投影 `id`、用 `LIMIT` 与单次查询（OR/AND 组合 `INSTR(lower(...))`），并给 `(addedAt, id)` 建索引；用 1 万/5 万行数据做 `EXPLAIN QUERY PLAN` 与 Macrobenchmark/单元基准断言不走全表扫描。
- 技能依据：Room 查询与索引最佳实践；`android-profiler`（数据库/CPU 热点）；`jetpack-compose-performance`（搜索响应性能）；`testing-setup`（性能基准门禁）。

## [R2C-02] 每次 onResume 刷新动态快捷方式都读取并映射全量播放历史，且无 LIMIT/并发合并
- 优先级：P3
- 类别：数据层 / 性能
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:191-196,198-223`（`onResume` 每次都 `lifecycleScope.launch` 新协程，`repository.observeHistory().first().map { … }` 映射全部历史行）；`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:25-26`（`WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC, id DESC`，无 `LIMIT`）；`app/src/main/java/com/liyifan/oneframe/domain/DynamicShortcutPolicy.kt:40-77`（最终只保留前 3 条）
- 现状与影响：每次回到前台（含从设置/授权页/画中画返回、每次切换应用）都会把整张历史表的全部行反序列化为实体、再映射为 `DynamicShortcutEntry` 列表，最后只取 3 条；叠加 R1C-07 的无索引排序，在历史条目多时产生不必要的主线程后 IO 与分配；连续快速 onResume 还会并发启动多个相同查询（仅靠 `DynamicShortcutUpdater` 的 Mutex 串行写入，查询本身不合并）。
- 优化建议：DAO 增加 `getRecentHistory(limit)`（SQL `LIMIT :limit`，如 12–20 条足够覆盖过滤/去重）供快捷方式与 `AppNavHost.openContinueWatchingShortcut` 共用；在 `MainActivity` 保存单一刷新 Job（新 onResume 取消旧 Job）或合并请求；补大历史量下的查询测试。
- 技能依据：Room 查询裁剪；chrisbanes `kotlin-concurrency-and-flow`（结构化并发与合并）；`android-profiler`（启动/前台过渡开销）。

## [R2C-03] 隐藏媒体过滤放在 SQL 之后的内存 `filterNot`，每次发射都搬运并重新分配
- 优先级：P3
- 类别：数据层 / 查询
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:116-128`（`observeAllItems`、`observeHistory`、`observeItemsByFolder`、`observeFavorites` 均 `.map { items -> items.filterNot { it.isHidden } }`）；`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:19-32`（`observeAll`/`observeHistory`/`observeByFolder` 无 `WHERE isHidden = 0`，`observeFavorites` 已在 SQL 过滤却仍被二次过滤）
- 现状与影响：隐藏条目在 SQL 层全部读出并分配实体，再在 Kotlin 层过滤并构造新列表；隐藏数量多时，首页/历史/收藏/目录每次数据库失效（含播放中每 5 秒进度写入触发的重查）都要多搬一倍数据并产生额外分配。`observeFavorites` 的重复过滤还让「SQL 已是唯一过滤源」的意图失真。
- 优化建议：把 `isHidden = 0` 下推到 `observeAll`/`observeHistory`/`observeByFolder` 的 SQL（保留 `observeHidden()` 专门查询隐藏项），删除仓库层重复 `filterNot`；补 DAO 查询测试断言隐藏项不进入常规流。
- 技能依据：Room 查询下推与单一事实源；`jetpack-compose-performance`（减少无谓分配与 Flow 发射体积）。

## [R2C-04] PlayerSeekPreview.release 在主线程直接释放 MediaMetadataRetriever，且与在途 IO 抽取存在竞态
- 优先级：P2
- 类别：并发 / 主线程 / 播放器预览
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSeekPreview.kt:56-58`（`DisposableEffect(loader) { onDispose { loader?.release() } }` 在组合线程/主线程执行）；`PlayerSeekPreview.kt:205-213`（`release()` 置 `released=true`、`preloadJob?.cancel()`、`scope.cancel()` 后立即 `runCatching { retriever?.release() }` 与 `memory.evictAll()`，不获取 `mutex` 也不等待在途任务结束）；`PlayerSeekPreview.kt:123-190`（`extractFrame` 在 IO 协程内持 `mutex` 调用 `getFrameAtTime`，阻塞且不响应取消）
- 现状与影响：离开播放页/切换条目时，`scope.cancel()` 只是请求取消，正在 `getFrameAtTime` 的 IO 线程不会中断；主线程随即对同一 `MediaMetadataRetriever` 调用 `release()`，可能产生 native use-after-release 崩溃或长阻塞（释放解码器），并把释放成本压在导航转场主线程上。CP-35 只覆盖 8ms 忙等与吞取消，ENG-21 只覆盖磁盘缓存，均未覆盖释放竞态与主线程释放。
- 优化建议：`release()` 改为在 `Dispatchers.IO` 上先 `cancelAndJoin` 预加载/在途任务（或把释放放进 `mutex.withLock` 并先置 `released=true`），再在 IO 线程释放 `retriever` 并清空 LRU；`onDispose` 只触发异步释放；补「抽取进行中切集/退出」的并发测试并验证无主线程长阻塞。
- 技能依据：chrisbanes `kotlin-concurrency-and-flow`（结构化并发、取消与共享状态）；`anr-audit-and-fix`（主线程阻塞）；`android-profiler`。

## [R2C-05] 播放器屏幕方向在首帧组合后的 LaunchedEffect 才应用，进入播放页先按旧方向渲染再翻转
- 优先级：P3
- 类别：播放器 / 屏幕方向 / 体验
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:28-51`（`DisposableEffect(activity)` 只记录并恢复初始方向；实际 `targetActivity.requestedOrientation = orientation.toRequestedOrientation()` 在 `LaunchedEffect(activity, orientation, isInPip)` 中执行）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:104-108`（在 `PlayerScreen` 主体组合后调用）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:176-182`（`LANDSCAPE/PORTRAIT` 映射 `SENSOR_LANDSCAPE/SENSOR_PORTRAIT`）
- 现状与影响：当设置 `playerOrientation = LANDSCAPE/PORTRAIT` 且设备当前方向不同（如竖屏打开横屏偏好），`PlayerScreen` 先以竖屏完成首帧布局与视频 Surface 挂载，随后 `LaunchedEffect` 才改变 `requestedOrientation` 触发旋转与重新布局，用户可见一次方向闪跳/黑边重排，还与「进入播放页即播放」的首帧体验叠加。UX-74/AND-07 只覆盖设置互相覆盖与大屏适配，未覆盖首帧方向延迟。
- 优化建议：在进入播放页路由的同一 apply/commit 阶段（`DisposableEffect` 或组合前的 `remember` 非挂起写入）应用 `requestedOrientation`，或把方向选择提前到导航跳转前/统一在 `MainActivity` 根据当前路由设置；离开恢复仍保留在 dispose；补「竖屏设备 + 横屏设置进入播放」首帧方向与截图测试。
- 技能依据：`adaptive`（方向与窗口适配）；chrisbanes `compose-state-and-effects`（副作用时机）；`android-cli`/`dogfood`（转场录屏验证）。

## [R2C-06] 主题切换动画期间 LocalIndication/AppFocusIndication 每帧重建，当前焦点节点焦点环丢失
- 优先级：P2
- 类别：焦点 / 主题 / 无障碍
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:96,105-111,117,121`（`colors = animatedColors(targetColors)` 每帧插值出新的 `accent/onAccent`；`remember(colors) { AppFocusIndication(...) }` 与 `remember(colors) { colors.toColorScheme() }` 随动画每帧产生新实例；`LocalIndication provides focusIndication`）；`app/src/main/java/com/liyifan/oneframe/ui/theme/AppFocusIndication.kt:98-139`（`AppFocusIndicationNode` 仅在 `onAttach` 收集 `interactionSource.interactions`，依赖一次性 `FocusInteraction.Focus` 置 `focused=true`）
- 现状与影响：切换主题时 180ms 颜色动画每帧生成新的 `AppFocusIndication`，`Modifier.indication` 节点因 indication 变更被重建并重新订阅无回放的 `InteractionSource.interactions`；切换前已聚焦的控件（TV/键盘在设置主题卡上确认切换、或任意保持焦点的交互节点）收不到旧的 `Focus` 事件，动画结束后焦点仍存在但焦点环消失，直到焦点移走再回来；同时 `LocalColorScheme` 每帧更换导致全树重组（与 AND-49 的根因部分重叠，但焦点环丢失是独立可观察缺陷）。
- 优化建议：`AppFocusIndication` 与 `ColorScheme` 应以动画目标色 `targetColors` 为 remember key（或只依赖非动画的 `targetColors.accent/onAccent`），或改为在绘制阶段对颜色做插值而不是替换 CompositionLocal 实例；给 `AppFocusIndicationNode` 在重建时按 `interactionSource` 当前状态初始化（如结合 `collectIsFocusedAsState`）；补「键盘/TV 聚焦主题卡 → 切换主题 → 焦点环仍在」的仪器测试。
- 技能依据：chrisbanes `compose-state-and-effects`（副作用/remember key 与状态身份）、`compose-focus-navigation`（焦点指示连续性）；`accessibility-audit` Pass 3（visible focus）；material-3 Accessibility。

## [R2C-07] 从播放器返回搜索页时搜索框再次自动聚焦并弹出 IME，遮挡恢复的结果与筛选
- 优先级：P2
- 类别：搜索 / 键盘 / 返回体验
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:132-140`（`LaunchedEffect(Unit) { focusRequester.requestFocus(); keyboardController?.show() }` 每次进入组合都会执行）；`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:194-199`（搜索路由的 ViewModel 随 `Routes.SEARCH` 返回栈保留，查询/筛选/排序仍存在）；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:171-200`（输入框固定在顶栏下方，结果列表在其下方）
- 现状与影响：用户在搜索页点开一条结果进入播放器，按返回回到搜索页时，`SearchScreen` 重新进入组合，`LaunchedEffect(Unit)` 再次请求焦点并强制 `show()` 软键盘；此时刚恢复的结果列表/筛选行被弹出的键盘遮挡（FT-37 只在离开搜索页销毁 ViewModel 时丢状态，未覆盖返回还停留在搜索页的场景）。用户每次返回都要手动收键盘才能继续浏览结果，TV/外接键盘也会被强制拉键。
- 优化建议：仅在首次进入搜索页且 `uiState.query` 为空（或无恢复结果）时自动聚焦弹键盘；返回时检测已有查询/结果则不主动 `show()`，最多聚焦输入框但不拉起 IME；把「是否首次进入」放进 `ViewModel`/`SavedStateHandle`：补「搜索→播放→返回」仪器测试断言键盘不自动弹出且结果可见。
- 技能依据：mobile-app-ux-auditor（flow preservation / keyboard behavior）；`unhappy-paths`（Back mid-flow）；`accessibility-audit`（焦点与键盘）。

## 需修订条目

| 主清单 ID | 问题 | 建议 |
|---|---|---|
| R1C-08 | 与 **R1B-12** 完全重复（同一 `AboutScreen.kt:91-107` 的 `safeUriHandler.openUri` `runCatching` 静默失败，同一建议），两条同时计入 656 | 合并：保留 R1B-12（或 R1C-08）一条并并入 TV/无浏览器细节，合并记录写 `R1C-08 ← R1B-12`，总数 656→655 |
| DS-08 | 现状写「TalkBack 也把极小的「+」读作无名称符号」，与 **R1F-04**「实际名称为「+」，问题是无动作语义」自相矛盾 | 改为「「+」读作「加号」但不表达添加标签动作，见 R1F-04」，避免与 R1F-04 重复/冲突 |
| R1F-04 | 证据/现状引用已被合并删除的 **A11Y-03**（已并入 DS-08） | 将「`A11Y-03` 只处理热区」改为引用 `DS-08`；删除对 DS-08 的错误措辞指控或与 DS-08 同步修订 |
| R1F-05 | 引用已被合并删除的 **DS-62**（已并入 ENG-58）；「实际最坏 2.0×1.3=2.6×，不是 2.6×」自相矛盾；`docs/design-system.md:324-325` 中 324 是「减弱动态效果」 | 改引 `ENG-58`；改为「实际最坏 2.0×1.3=2.6×（原文档口径混淆）」；行号改 `325` |
| R1A-05 | 引用已被合并删除的 **DSAD-17**（已并入 ENG-48）；「第 4029-4034 行」已漂移 | 改引 `ENG-48`；改为「07 域头部（第 3444 行起，基础采用度快照在 3449 行）」 |
| R1A-02 | 「主清单第 3057 行」已漂移 | 改为「06 域头部（第 2564 行；flow-test 见于 2568 行）」 |
| R1A-06 | 「主清单第 2493 行」已漂移 | 改为「主清单第 2159 行（05 域扫描命令）」 |
| R1A-03 | 引用已被合并删除的 **AND-68**（已并入 AND-48）；「Perfetto 只出现在 AND-68 优化建议」已不成立（AND-48/59/60/67 均出现）；范围「AND-49~AND-68、PL-29~PL-35」含已删 ID | 改引 `AND-48` 并说明与 AND-48（Macrobenchmark/Baseline Profile）的分工是「一次运行时采样归档」；范围改用现存条目 |
| R1A-04 | 引用已被合并删除的 **AND-68** | 改引 `AND-48` |
| R1C-06 | 优化建议「启用 Dependabot 的 github-actions 生态自动升级」已落地（`.github/dependabot.yml:20-31` 已配置 `github-actions` 每周更新；主清单 5475 行也写明已配置） | 删除该句，仅保留「固定 40 位 SHA + 版本注释 + 版本化 runner」；可注明 Dependabot 更新 SHA PR |
| R1C-07 | 索引建议只列 `lastPlayedAt/isFavorite/isHidden`；同表还缺 `(folderId, relativePath)`（`MediaItemDao.kt:22` `ORDER BY relativePath`）与 `(addedAt, id)`（`observeAll:19`、`observeFavorites:28`、`observeHidden:31`、`searchByPattern:72` 均 `ORDER BY addedAt DESC, id DESC`） | 在优化建议与迁移 5→6 中补齐这两个索引（或说明 `(folderId, parentPath)` 对有目录排序的取舍），并在 `EXPLAIN QUERY PLAN` 断言中覆盖 |
| R1F-02 | 只列横向 seek 与双击快进/快退；纵向手势左右半屏亮度/音量判定（`PlayerGestures.kt:133-136`、`PlayerGestureHost.kt:224-236` 的 `downPosition.x < width/2`）同样未随 RTL 镜像 | 把纵向左右半屏映射纳入本条现状与建议，或确认产品语义后写入文档 |
| R1B-04 | 与 **FT-81** 同根因同修法（都是「下载完成/冷启动自动拉起安装器」，均建议改为仅用户主动触发），存在交叉重复 | 合并进 FT-81（补「打断任意前台页面」影响）或保留时在两条互相注明优先级与验收统一，避免重复派工 |
| R1B-09 | 失败文案部分（no_match / failed 不区分）与 **FT-32**「失败原因不可见」部分重叠；与 FT-99 已正确注明独立 | R1B-09 聚焦「选择器 MIME 过宽 + 无 #EXTM3U/扩展名校验」；错误文案句子与 FT-32 合并或交叉引用 |

## 抽查记录

对第 1 轮新增/修订条目逐条对照源码复核（35/35 条，超过 25 条要求）；结论分为：成立 / 成立但需修订 / 重复。

| 条目 | 结论 | 复核依据要点 |
|---|---|---|
| R1A-01 | 成立 | 仓库无 `docs/**/*flow*`/KLM 基线；happy-path-audit 只在技能依据/覆盖表出现 |
| R1A-02 | 成立（行号需修订） | `AppPlayerFlowTest.kt` 确有 2 个 `@Test`，无点击/字段预算；06 域头行号漂移 |
| R1A-03 | 成立（引 ID 需修订） | `build/checklist-runtime` 实测 111 json / 77 png / 1 txt / 0 trace；引用已删 AND-68 |
| R1A-04 | 成立（引 ID 需修订） | `app/build.gradle.kts`、`gradle.properties`、`libs.versions.toml` 均无 composeCompiler/metrics/reportsDestination |
| R1A-05 | 成立（引 ID/行号需修订） | `scripts/` 仅 `design-token-audit.py`、`theme-audit.sh`、`release.sh`；DSAD-17 已并入 ENG-48 |
| R1A-06 | 成立（行号需修订） | CI 5 个 Gradle 步骤无静态扫描，scripts 无脚本副本；行号 2159 |
| R1B-01 | 成立 | `PlayerMediaFileActions.kt:31-84` 无条件 `ACTION_SEND/VIEW` 处理 https；`MediaFileSharePolicy` 不区分 scheme |
| R1B-02 | 成立 | `UpdatePrompt.kt:410-425` 等待 Wi-Fi 为禁用次按钮、移动网络为启用主按钮；banner `WAITING_WIFI` 动作同为移动网络 |
| R1B-03 | 成立 | strings 中无帮助/引导/教程入口；`EmptyHome` 仅导入按钮；设置 9 分类无帮助页 |
| R1B-04 | 成立但同根 FT-81 | `UpdateManager.kt:396-398,652-666` 下载完成 `postAutoRequestInstall`；`maybeAutoRequestInstall` 只检查 `promptSuspended` |
| R1B-05 | 成立 | `VolumeSheets.kt:321-324` 每次回调 `onBandChange` → `PlayerEqualizerActions.kt:108-128` `saveEqualizerState` |
| R1B-06 | 成立 | `PlaybackTileService.kt:73-90` 图标固定 `ic_tile_playback`；`TileStatePolicy.kt:12-20` PLAY/PAUSE 均 `active=true` |
| R1B-07 | 成立 | `PlayerScreenState.kt:96` `manualTrackOverride` 仅内存；`PlayerScreen.kt:343` 切集重置；无持久化存储 |
| R1B-08 | 成立 | `AppIconManager.kt:26-51` `runCatching` 无返回值；`SettingsScreen.kt:129-131` 直接调用并先写入设置 |
| R1B-09 | 成立（与 FT-32 部分重叠） | `FolderPlaylistImporter.kt:33-39` MIME 含 `text/plain`、`*/*`；读取后无 `#EXTM3U` 校验 |
| R1B-10 | 成立 | `AppSettings.kt:154-155` `PREFERRED_LANGUAGE_CODES = ["", "zh", "en", "ja"]`；`SettingsComponents.kt:763-784` 四等分 Row |
| R1B-11 | 成立 | `MediaFileSharePolicy.kt:22-29` 非空即原样返回；对照 `AppNavHost.kt:478-487` 接收侧已过滤 generic MIME |
| R1B-12 | 成立但重复 | `AboutScreen.kt:91-103` `runCatching { startActivity }` 无失败反馈；与 R1C-08 同点 |
| R1B-13 | 成立 | `AbRepeatPolicy.kt:52-64` `positionMs - a < MIN_GAP_MS` 对 B<A 同样返回 `TOO_CLOSE_TO_A` |
| R1B-14 | 成立 | `SettingsBackupSection.kt:251-263` 设置导入 `application/json,text/plain`，媒体库导入 `*/*` |
| R1C-01 | 成立 | `ThumbnailStore.kt:44-45,62-63` `inFlight.getOrPut` 全文件无 remove/clear |
| R1C-02 | 成立 | `AndroidManifest.xml:11-28` queries 仅 video/audio；`:86-90,107-111` 支持 mkv/m3u8/octet；`PlayerMediaFileActions.kt:69-70` 预检 |
| R1C-03 | 成立 | `MainActivity.kt:191-196` `onResume` 调 `onHostResumed`；`UpdatePrompt.kt:83-88` `LifecycleResumeEffect` 再调；pending 分支未写 `autoInstallAttemptedVersion` |
| R1C-04 | 成立 | `UpdateManager.kt:50,56-66,72-93,172-229` `checkJob` 普通 var，回调线程与主线程 cancel+assign |
| R1C-05 | 成立 | `ImportViewModel.kt:72-73,153-168,202-211` 构造器同步 load、勾选同步 encode+apply |
| R1C-06 | 成立（建议过期） | `.github/workflows/android-ci.yml:26,29,35,40,59,67` 全部 `@v4/@v3`、`:21 ubuntu-latest`；Dependabot 已配置 |
| R1C-07 | 成立（索引清单不全） | `MediaItemEntity.kt:27-30` 仅两索引；DAO `:19-32` 查询无 `lastPlayedAt/isFavorite/isHidden/addedAt` 索引 |
| R1C-08 | 成立但重复 | 同 R1B-12，`AboutScreen.kt:91-107` 同一 `safeUriHandler` 静默失败 |
| R1C-09 | 成立 | `app/build.gradle.kts:28` 仅 `AndroidJUnitRunner`，无 orchestrator 依赖/testOptions execution |
| R1D-01 | 成立 | `build/checklist-review/runtime/R1D-search-enter-xyz.png` 等证据存在；`SearchScreen.kt:475-483` `onSearch` 调 `clearFocus/hide` |
| R1F-01 | 成立 | `SubtitleStylePolicy.kt:40-73,101-124` 4 色 × 4 背景自由组合；复算 SEMI 上 CYAN≈3.70:1、GREEN≈3.49:1；frontmatter 含 cyan |
| R1F-02 | 成立（可补纵向） | `PlayerGestures.kt:127,139` 未读 `LocalLayoutDirection`；`PlayerControlMath.kt:35-42` 固定左右；`PlayerSeekBar.kt` 已 RTL |
| R1F-03 | 成立 | `SearchScreen.kt:233-280` 无 liveRegion；`DelayedLoadingIndicator.kt:51-56` 仅 contentDescription；`FolderTagDialog.kt:242-253` 无名称；`FolderSearchBar.kt:177` 已有 liveRegion 对照 |
| R1F-04 | 成立（引删 ID 需修订） | `MediaStatusIndicators.kt:129-151,163-201` 标签芯片无 `onClickLabel`，「+」为文本；`A11Y-03` 已并入 DS-08 |
| R1F-05 | 成立（文案/引 ID/行号需修订） | `design-system.md:308,325` 与 `AppSettings.kt:50-59` 四档、9 套主题、`AccessibilityGateTest.kt:90-138` 无 Rounded 白名单一致；DS-62 已并入 ENG-58 |

### 重复计数与交叉重复核查

- 精确重复 1 对：**R1B-12 ↔ R1C-08**（About 链接静默失败），合并后总数为 655。
- 部分交叉：R1B-04 ↔ FT-81（同根因同修法）；R1B-09 ↔ FT-32（M3U 失败文案）；R1A-03 ↔ AND-48（性能证据 vs Macrobenchmark）；R2C-06 与 AND-49/DS-72 同源于 `animatedColors`，但焦点环丢失为独立缺陷，已在条目内标注可合并选项。
- 其余 R1 新增条目与既有 621 条无精确重复；ID 全局无重号（已用 `grep '^## \[' | sort | uniq -d` 验证）。
