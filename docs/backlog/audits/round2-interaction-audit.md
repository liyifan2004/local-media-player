# Round 2 · 交互清单事实核验与增量审计（一格 OneFrame）

> 核验基线：`v0.3.1`（commit `e978ca5`，含 `db96a27` 浅色主题适配提交）。只读检查源码与 round1 清单，未运行构建/测试。
> 核验对象：`.tmp/backlog/round1-interaction.md`（I-001 至 I-246）、`docs/interaction-design.md`（13 类共 123 个表行概念）、`docs/design-system.md`、当前 Kotlin 源码与 `androidTest`。
> 结论标签：`已修复于 v0.3.1` · `仍存在` · `需复核/部分`。

---

## A 事实核验

### A.1 round1 全部 P0 条目与高优速览断言

| 条目 | round1 断言 | v0.3.1 结论 | 源码依据与说明 |
|---|---|---|---|
| I-001 | 点击/双击/长按使用硬编码 300ms/320ms，无响应死区 | **仍存在** | `PlayerGestures.kt:56-64,133-145` 仍为 `delay(300L)`、点击时长 `< 300L`、双击窗口 `320L`；仅长按读取 `viewConfiguration.longPressTimeoutMillis`（line 69）。按住 300–400ms 松开仍落入死区。 |
| I-005 | 单击延迟 300ms 后才切换控制层 | **仍存在** | 单击经 `LaunchedEffect(tapState.nonce)` 延迟 300ms 调 `onTap`；`PlayerScreen.kt:507-512` 仍只在 `isVideo` 时切换 `controlsVisible`。 |
| I-007 | 指针取消与正常抬起同路径，取消仍提交 seek/音量 | **仍存在** | `PlayerSeekBar.kt:118-125` 在 `change==null` 或 `!pressed` 时直接 `onScrubEnd`；`PlayerGestures.kt:89-96,127-130` 取消无区分；`PlayerScreen.kt:561-568,624-628` 仍提交 seek 与音量持久化。 |
| I-021 | 长按后拖动需明确优先级，不触发 seek/音量（或滑出取消） | **部分仍存在** | `PlayerGestures.kt:121-123` 在 `MODE_LONG_PRESS` 已消费移动事件，不会触发 seek/音量；但“滑出取消区恢复原速”未实现，`PlayerGestureLayerTest` 6 个测试无长按后拖动/取消用例。建议降为 P1。 |
| I-029 | HUD 连续触发不重新计时 | **仍存在** | `PlayerScreenEffects.kt:210-222` 的 `LaunchedEffect(hudVisible)` 只以布尔值为 key；`showHud`（`PlayerScreen.kt:167-170`）在 `hudVisible` 已为 true 时只替换 `hud`，不重启 1.1s 计时。 |
| I-052 | 进程重建丢失暂停态/兄弟项/画面模式，重建强制自动播放 | **仍存在** | `PlayerScreen.kt:146-147` 仅保存定时；`PlaybackEngine.kt:60-65` 的 `prepareAndPlay` 固定 `playWhenReady = true`；兄弟 id、`wasPlaying`、倍速、画面比例均未入 `SavedStateHandle`。 |
| I-068 | 快速切集把旧位置写入新条目 | **仍存在** | `PlayerScreen.kt:381-389` 仍先 `viewModel.recordPosition(player.currentPosition, player.duration)`；`PlayerViewModel.kt:86-92` 写入当前 `_uiState.value.item`；快速连点“下一个”时第二次调用会把旧媒体位置写入已切到的新条目。 |
| I-070 | 导入页子文件夹/直属媒体未虚拟化 | **仍存在** | `ImportScreen.kt:375-436` 仍是单个 Lazy item 内部 `Column { forEachIndexed }` 全量渲染子文件夹与直属媒体。 |
| I-126 | 更新弹窗可覆盖播放/导入并打断 | **仍存在** | `MainActivity.kt:72-75` 将 `UpdatePromptHost` 置于最外层 `Box`；`UpdatePrompt.kt:47-91` 仍是无路由/播放态判断的 `AlertDialog`，后台恢复后也会直接弹出。 |
| I-127 | 浅色主题播放器主控件对比度不足 | **已修复于 v0.3.1（主项）** | `db96a27`：主播放键图标固定 `PlayerPlayIconInk`（`PlayerControls.kt:70,291`）；视频顶栏/中心/底栏遮罩控件改用白色前景与黑色半透明圆底（`PlayerControls.kt:94-97,332-334,397-413`）；HUD 与长按条图标浅色主题改白（line 469,514）。**残余**：HUD 数值进度条填充仍用 `appColors.accent`（line 486，见 R2I-002）；浅色视频覆盖层“已激活”状态改为白色后与常态同为白色，区分度下降（配合 I-129）。 |
| I-128 | 音频页在浅色主题白字/白进度条落在纸白底 | **已修复于 v0.3.1（功能）** | `PlayerControls.kt:332-334,398-399,409-410` 音频分支改用 `textPrimary`/`textTertiary`/`textSecondary`；`PlayerSeekBar.kt:68-71` 以 `darkBackground=false` 改用主题表面色与 accent；`PlayerScreen.kt:646-648` 音频缓冲转圈改 `textPrimary`。`PlayerSheets.kt:152,333` 滑杆拇指改 `textPrimary`。**未完成**：I-135 语义 Token 化与覆盖层对比度测试未做。 |
| I-135 | 新增播放器覆盖层语义 Token 并加对比度门禁 | **仍存在（未做）** | `Color.kt:23-40` 的 `AppColors` 仍无 `mediaScrim/mediaOnScrim/mediaAccent/mediaControlSurface`；v0.3.1 以 `if (appColors.isLight) Color.White` 等条件分支落地（`PlayerControls.kt:94-97,332-334,469,514`；`PlayerSeekBar.kt:68`）；`PaletteContrastTest.kt:38-57` 仍只有 18 组主题色配对，无覆盖层配对。 |
| I-139 | 视频进度条已播段在浅色主题对比不足 | **已修复于 v0.3.1（功能）** | `PlayerSeekBar.kt:68`：`darkBackground && isLight` 时 accent/thumb 用白色，轨道/缓冲为白 20%/36%；未 token 化、无测试。 |
| I-174 | `PlayerSeekBar` 无自定义步进动作与 `stateDescription` | **仍存在** | `PlayerSeekBar.kt:94-97` 仅 `contentDescription = "播放进度"` 与 `progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)`；无 `customActions`/`setProgress`/时间 stateDescription。 |
| I-175 | 画面手势层无 TalkBack 语义，自动隐藏不避让读屏 | **仍存在** | `PlayerGestures.kt` 无 `semantics`；`PlayerScreenEffects.kt:162-208` 自动隐藏未检查无障碍服务或焦点。 |
| I-176 | 亮度仅左半屏手势，无可聚焦按钮/滑杆替代 | **仍存在** | `PlayerScreen.kt:570-607` 仅竖向手势写窗口亮度；顶栏/更多无亮度入口。 |
| I-219 | 未处理耳机拔出/蓝牙断开暂停 | **仍存在** | `PlaybackEngine.kt:41-52` 未调用 `setHandleAudioBecomingNoisy(true)`；`AndroidManifest.xml` 无 `ACTION_AUDIO_BECOMING_NOISY` 接收器；全仓检索无该符号。 |
| I-232 | 分屏/多窗口/折叠屏适配 | **需复核/部分** | 已有基础：`AndroidManifest.xml` `configChanges` 含 `orientation|screenSize|screenLayout|smallestScreenSize`；`ScreenLayoutPolicy` + `LocalConfiguration` 驱动列数与音频横竖布局；但无 WindowSizeClass、`displayCutout` 避让、铰链/后摄避让、多窗口实测。作为 P0 断言偏重，建议降为 P1 并拆分（另见 R2I-015）。 |
| 速览：快速连点 seek / 切集竞态 | seek 基准与切集竞态 | **部分（切集真实，seek 需复核）** | 切集竞态见 I-068，真实；seek 步进函数仍读 `player.currentPosition`（`PlayerScreen.kt:418,420,517,522`），但 ExoPlayer `seekTo` 后 `currentPosition` 通常同步反映目标，是否“吞步进”需真机连点验证（见 I-003）。 |
| 速览：无指针取消回滚 | 取消仍提交拖动/音量 | **仍存在** | 同 I-007。 |
| 速览：HUD 自动隐藏计时不重置 | 连续触发不延长 | **仍存在** | 同 I-029。 |
| 速览：更新弹窗打断播放/重启重复弹出 | 全局模态 + `promptDismissed` 未持久化 | **仍存在** | 打断见 I-126；`UpdateManager.kt:217-219` 仅内存置 `promptDismissed=true`；`UpdateUiState` 默认 false 且 `loadInitialState`（line 56-80）不恢复，进程重启后再次弹出。 |
| 速览：导入页长文件夹非虚拟化 + 扫描可并发 | `Column` 全量渲染；`loadCandidates` 无并发保护 | **仍存在** | 非虚拟化同 I-070；`ImportViewModel.kt:52-55` 只在 `isImporting` 时 return，未防 `isLoading` 并发与请求倒灌；`ImportScreen.kt:248` 刷新按钮只 `enabled = !isImporting`，首次扫描中仍可点。 |
| 速览：无障碍关键缺口 | 进度条动作/亮度按钮/HUD 播报/自动隐藏避让 | **仍存在** | 同 I-174/I-175/I-176；HUD 无 `liveRegion`（`PlayerScreen.kt:725-739`）；`PlayerScreenEffects.kt:162-208` 无焦点/读屏判断。 |

### A.2 其他高优事实断言抽查

| 条目 | round1 断言 | v0.3.1 结论 | 依据 |
|---|---|---|---|
| I-003 | 快进/快退以 `player.currentPosition` 为基准，连点不累积 | **需复核（代码未改）** | `PlayerScreen.kt:418,420,517,522` 仍读 `player.currentPosition`，但 `seekTo` 同步写 `currentPositionMs` 且 ExoPlayer 通常即时更新 `currentPosition`；建议真机连点验证后再定级。切集竞态（I-068）独立成立。 |
| I-004 | 倍速 ±0.05 基于 `draftSpeed` 快照，快速连点丢步 | **判定错误/需删除** | `PlayerSheets.kt:73-78,124-142`：`draftSpeed` 是 `MutableFloatState` 委托，委托读取每次点击取最新值，`stepUp/stepDown` 为纯函数步进；同一帧连点也会累加。建议降级为补单测，或从清单删除。 |
| I-030 | 缓冲指示器只在控制层隐藏时显示 | **仍存在，且音频页永不显示** | `PlayerScreen.kt:646-653` 条件为 `isBuffering && !isEnded && !controlsVisible && error==null`；音频页 `controlsVisible` 初始 true 且 `AutoHideControlsEffect` 仅在 `isVideo` 时隐藏（`PlayerScreenEffects.kt:202`），故音频页缓冲永远无转圈。 |
| I-031 | `ErrorOverlay` 缺入场/退场动画 | **仍存在** | `PlayerScreen.kt:755-760` 仍是条件直出 `ErrorOverlay`，无 `AnimatedVisibility`；`PlayerStateViews.kt:117-166` 无动画。 |
| I-033 | 缩略图 `peek` 命中仍触发淡入 | **部分错误** | `MediaThumbnail.kt:58-84`：`bitmap` 初始即取 `peek`，`animateFloatAsState` 首帧即以目标值 1f 初始化，`peek` 命中不淡入；只有异步加载从 null→bitmap 时淡入 320ms。保留“缩短到 180ms”建议，删除 `peek` 前提。 |
| I-044 | 面包屑固定延迟 60ms 再滚动 | **仍存在** | `BreadcrumbBar.kt:47-50`：`delay(60L)` 后 `animateScrollTo(maxValue)`。 |
| I-049 | 首页网格/最近轨道未保存滚动位置 | **需复核/部分错误** | `HomeScreen.kt:225` 的 `LazyVerticalGrid` 与 line 451 `LazyRow` 未显式传 state，默认 `rememberLazyGridState()`/`rememberLazyRowState()` 均为 `rememberSaveable`，配合 Navigation Compose 的 SaveableStateHolder 在返回时通常自动恢复。仅“焦点归还”和“路径级记忆”仍可单独提；原断言过宽。 |
| I-058 | “打开所在目录”销毁播放页并停止播放 | **仍存在，且返回后从旧起点重播** | `AppNavHost.kt:166-168` 压栈新目录页；`PlayerScreen` 离开组合触发 `PlayerScreenEffects.kt:339-343` → `engine.stopAndClear()` 与停服务；返回播放页重新组合时 `LaunchedEffect(item.id, playRequestId)` 以 `state.startPositionMs`（切集前旧起点）重新 `prepareAndPlay`，而非 dispose 时保存的最新位置。 |
| I-059 | 通知点击回到首页而非当前播放页 | **需复核/部分错误** | `PlaybackService.kt:179-186` 的 `contentIntent` 是 `MainActivity` + `SINGLE_TOP|CLEAR_TOP`，未显式导航也未被 `onNewIntent` 处理。应用仍在后台时任务栈本就是播放页，返回后仍停在播放页；仅进程重建/任务重建后从 `HOME` 启动（此时播放会话已不存在）。真实缺口是深链（I-122）与进程重建恢复（I-052），原描述需改写。 |
| I-089 | 音量弹层缺少一键恢复 100% | **部分/偏重** | `PlayerSheets.kt:357-371` 预设芯片已含 `100%` 一键选项；缺的是与倍速“恢复 1x”同位置的专用重置文案/静音语义，建议降为 P2 或并入 I-025。 |
| I-099 | 音频页点击封面/空白切换播放暂停 | **仍存在** | `PlayerScreen.kt:507-512` 的 `onTap` 仅 `if (isVideo)` 分支；音频页单点无响应。 |
| I-102 | 导入选中态缺非颜色编码，祖先选中整行禁用 | **判定错误/需改写** | `ImportScreen.kt:560-604,630-696`：Checkbox 勾选态、禁用态与“已包含在上级所选文件夹中”/“已包含在上级中”文案已构成非颜色编码；祖先选中时只有 Checkbox 禁用，内容区仍可进入文件夹（并非整行禁用）。建议删除或仅保留“读屏语义标签”（已被 I-179 覆盖）。 |
| I-133 | HUD 与底部激活态同时出现、横屏压住中心控制 | **仍存在（未改）** | `PlayerScreen.kt:728-739` HUD 固定居中上移 112dp；布局未变。 |
| I-166 | Material 控件硬编码文字色审计（含 Slider 白色拇指） | **部分已修复** | `db96a27` 已将 `PlayerSheets.kt:152,333` 的 Slider 拇指改为 `appColors.textPrimary`；其余硬编码主要剩媒体覆盖层白色/黑色例外（`PlayerScreen.kt`、`PlayerControls.kt`、`PlayerStateViews.kt`），需按 I-135 收口。 |
| I-193 | 进入播放页即无条件请求通知权限 | **仍存在** | `PlayerScreenEffects.kt:42-55` 在 `PlayerScreen` 组合时 `LaunchedEffect(Unit)` 直接 `launcher.launch(POST_NOTIFICATIONS)`，无论是否开启息屏/后台播放。 |
| I-194 | 从系统设置返回未刷新 `permanentlyDenied`，无重新选择媒体入口 | **仍存在** | `ImportScreen.kt:119-123` 的 `LifecycleResumeEffect` 只刷新 `hasPermission`/`limitedAccess`；`permanentlyDenied` 仅在权限回调中计算（line 102-117）；Android 14 部分授权仅提供“去设置”（line 342-349,494-527）。 |
| I-021 / I-006 / I-007 | 多指/取消/长按拖动测试缺口 | **仍存在** | `PlayerGestureLayerTest.kt` 仍只有 6 个用例（单击延迟、双击、长按起止、横拖、左右竖拖），无取消、多指、长按后拖动、双击窗口边界用例。 |
| I-074 | `PlayerScreen.kt` 超过 800 行 | **仍存在** | `wc -l` 当前 805 行（含注释），`PlayerScreen.kt` 仍超出 800 行阈值。 |
| 文档同步 | v0.3.1 修改播放器浅色配色后同步设计文档 | **未同步** | `docs/design-system.md:114,190,236,242` 仍写“播放器控件属于覆盖层，不随主题变色”“进度条与激活态仍使用当前主题 accent”“音频页背景 appColors.background”；`docs/interaction-design.md:75` 仍称导入页全部 Lazy 虚拟化；v0.3.1 仅改 4 个 Kotlin 文件（`git show --stat db96a27`）。 |

### A.3 v0.3.1 浅色主题提交逐项结论

- **主播放键白圆内图标**：已修（固定深墨 `PlayerPlayIconInk`，浅/深主题均可见）。
- **视频次级圆钮（上一个/快退/快进/下一个）**：已修（统一黑色 56% 圆底 + 白色前景；音频页改 `surfaceElevated` + `textPrimary`）。
- **视频顶栏/底栏文字与图标**：已修（遮罩模式白色、音频模式主题色）。
- **视频进度条**：已修（浅色主题用白色已播段/滑块与白 20%/36% 轨道）。
- **音频页文字/图标/进度条/缓冲转圈**：已修（改用主题语义色）。
- **弹层滑杆滑块**：已修（`textPrimary`）。
- **仍残留的对比度缺口**：HUD 胶囊数值进度条填充仍为 `appColors.accent`（浅色主题近黑落在黑色 78% 胶囊上，见 R2I-002）；媒体卡片 `PlaybackProgressBar` 填充在浅色主题为近黑落在黑遮罩/深色缩略图上（R2I-003）；浅色主题音频页 72dp 白圆主播放键落在近白背景上边界弱（R2I-004）。

---

## B 概念覆盖核对

对 `docs/interaction-design.md` 第 1–13 类表格逐行提取并与 `round1-interaction.md` 的状态表比对：

| 类别 | 文档表行数 | round1 状态行数 | 遗漏概念 | 说明 |
|---|---:|---:|---|---|
| §1 操作手感与交互精度 | 16 | 16 | 无 | 名称逐项一一对应 |
| §2 响应速度与动效 | 14 | 14 | 无 | 一一对应 |
| §3 状态管理与体验连续性 | 10 | 10 | 无 | 一一对应 |
| §4 软件架构与可靠性 | 12 | 12 | 无 | 一一对应 |
| §5 人机交互与认知 | 14 | 14 | 无 | 一一对应 |
| §6 信息架构与导航 | 8 | 8 | 无 | 一一对应 |
| §7 视觉感知与注意力 | 11 | 11 | 无 | 一一对应 |
| §8 人体工学 | 6 | 6 | 无 | 一一对应 |
| §9 视觉工艺与字体排版 | 13 | 13 | 无 | 一一对应 |
| §10 无障碍与包容性设计 | 6 | 6 | 无 | 一一对应 |
| §11 AI 交互设计 | 1 行（含 8 个概念） | 8 | 无 | round1 将合并行拆为 8 行逐项判定 |
| §12 容错与反馈设计 | 6 | 6 | 无 | 一一对应 |
| §13 设计系统与行为伦理 | 6 | 6 | 无 | 一一对应 |
| **合计** | **123 行 / 130 个概念** | **130** | **无** | 全部概念均有状态判定 |

**遗漏**：无。

**判定错误或需修订的状态/论断**：

1. **§7 图底关系 / 凸显效应**：round1 基于 v0.3.0 判为“部分落地”，其中音频页白字/白进度条、主播放图标、视频次级按钮问题已在 v0.3.1 修复；应改为“部分修复于 v0.3.1”，并保留 HUD 进度条填充、媒体卡进度条等残余（R2I-002/003）。
2. **§9 同时对比**：判为“已落地”，但同格备注“覆盖层配对未测试”，且 v0.3.1 修复未进入对比度门禁，实际应判“部分落地”。
3. **§1 输入缓冲**：关于“倍速 ±0.05 基于 `draftSpeed` 快照丢步”不成立（`draftSpeed` 为实时可变状态），应删除该论据；seek 连点基准需复核（A.2）。
4. **§2 乐观更新 / §4 竞态条件**：seek 连点“基准错误”需限定为需复核；切集竞态真实；两处应分开表述避免混淆。
5. **§3 滚动位置恢复**：把首页网格/最近轨道一并判为未保存不准确（默认 `Lazy*State` 为 saveable，导航返回由 SaveableStateHolder 恢复）；真实缺口是导入页路径级记忆与焦点恢复。
6. **§10 无障碍语义动作相关**（用户清单外但 round1 已覆盖 I-174/175/176）无遗漏；但 `PlayerGestureLayer` 无 TalkBack 语义、音频页无缓冲转圈等新事实需纳入修订。
7. **I-033、I-049、I-059、I-102、I-089** 的原始事实前提存在偏差，详见 A.2 与 D。

---

## C 新增交互条目（R2I-001 至 R2I-041）

> 均未出现在 round1 I-001 至 I-246。每条一件事一条，附优先级与依据；代码定位为 v0.3.1 当前文件。

### C.1 P0（明显可用性/可读性缺陷）

- **R2I-001** [P0] 修复主按钮“加载中 + 禁用”状态：`AppPrimaryButton` 在 `loading=true` 且 `enabled=false` 时底色退到 `surfaceElevated`，而转圈仍用 `onAccent`，浅色主题下近白转圈落在近白底几乎不可见；导入进行中 `ImportBottomBar` 正是这种组合（`enabled = folderCount > 0 && !isImporting`, `loading = isImporting`），应使加载态保持 accent 底或按实际底色选择转圈色，并补加载态对比度测试。[Android: 状态可见][代码: AppButtons.kt:29-70；ImportScreen.kt:483-489]
- **R2I-002** [P0] 修复 HUD 胶囊内 `levelFraction` 进度条填充：在浅色主题下仍使用 `appColors.accent`（近黑）绘制在黑色 78% 胶囊上，音量/亮度调节数值条实际不可见；与 HUD 图标一致在浅色主题使用白色（或覆盖层专用 token），并纳入覆盖层对比度测试。[Nudge: 15 Accessibility][代码: PlayerControls.kt:473-488；Color.kt:23-40]

### C.2 P1（显著体验提升）

- **R2I-003** [P1] 媒体卡片续播进度条 `PlaybackProgressBar` 的填充色在浅色主题为近黑 accent，叠在缩略图黑 40% 底轨与深色画面上对比不足；为媒体覆盖层提供浅色主题白色/高亮进度色或加暗色底轨与描边，覆盖首页 Hero、最近播放与目录网格/列表。[Nudge: 15 Accessibility][Impeccable: Android 色彩角色][代码: MediaBadges.kt:73-92；HomeScreen.kt:392,504；FolderScreen.kt:498,617]
- **R2I-004** [P1] 浅色主题音频页 72dp 白色主播放圆落在 `#FAFAFA`/`#F4F4F5` 近白背景上形状边界几乎消失（图标已可见但按钮轮廓不清）；为音频页浅色主题主播放键增加 1dp `borderSubtle`/轻量容器边框，或改用 accent 实色圆 + `onAccent` 图标，并截图验证 4 套浅色主题。[Emil: Affordance/对比][Impeccable: Android 主题适配][代码: PlayerControls.kt:281-294；PlayerScreen.kt:641-642]
- **R2I-005** [P1] 单击待定定时器（300ms）短于双击窗口（320ms）且不随新触摸取消：两次点击间隔 300–320ms 时会先触发 `onTap` 再触发 `onDoubleTap`（控制层闪烁 + 误跳转），单击后在 300ms 内起手拖动也会在拖动中补发 `onTap`；任何新 `down`/手势开始即取消待定单击，并使单击判定延迟不短于双击窗口，补 300–320ms 与“单击后立即拖动”仪器测试。[Gestures: 手势消歧][Interrupt: 取消正确][代码: PlayerGestures.kt:56-64,71-149]
- **R2I-006** [P1] 控制层空白区域不消费指针，触摸会穿透到 `PlayerGestureLayer`：底栏渐变容器（时间行右侧空白、定时状态行留白）、顶栏标题空白处等无 `pointerInput`，在那里点按会切换/隐藏控制层，起手横/竖滑会触发 seek 或亮度/音量；为控制层容器加事件消费者（仅控件有效区外不穿透），避免靠近按钮时的误操作。[Android: 触摸分发][代码: PlayerScreen.kt:497-502,667-725；PlayerControls.kt:335-415]
- **R2I-007** [P1] 横滑 seek 的 HUD 图标无论方向都用 `Icons.Rounded.FastForward`：向左拖动（快退）仍显示快进图标；按目标与起始位置比较切换 FastRewind/FastForward，并与时间显示方向一致。[Nudge: 9 Affordance][代码: PlayerScreen.kt:547-560]
- **R2I-008** [P1] 亮度竖向手势在音频播放页仍然生效（左半屏上下滑直接改窗口亮度，但音频页无视频画面且不需要亮度调节）；将亮度手势限定为视频页，或为音频页定义专属手势语义（如避免无意义亮度变化），并明确右半屏音量手势在音频页的去留。[Nudge: 12 Restraint][Android: 平台惯例][代码: PlayerScreen.kt:505-633；PlayerGestureLayer]
- **R2I-009** [P1] `EndedOverlay` 在存在下一项时只有“播放下一个”和“重新播放”，没有可见的“返回媒体库”；全屏可点击遮罩又拦截了顶栏返回，用户只能靠系统返回键退出；补充次级“返回媒体库”按钮或允许顶栏返回可达。[Nudge: 16 Responsibility][代码: PlayerStateViews.kt:44-115；PlayerScreen.kt:741-753]
- **R2I-010** [P1] `EndedOverlay`/`ErrorOverlay` 显示时底层播放控件仍留在无障碍语义树中（如视频/音频顶栏按钮仍可被 TalkBack 聚焦），且未把读屏焦点移入弹层；对底层控制层使用 `clearAndSetSemantics`/移出组合，并在弹层出现时请求焦点、关闭归还。[Android: TalkBack/模态焦点][Impeccable: 无障碍][代码: PlayerScreen.kt:667-760；PlayerStateViews.kt:44-191]
- **R2I-011** [P1] 导入进行中 `isImporting` 只禁用导入按钮：复选框、进入子目录、返回仍可操作；且 `ImportViewModel.importSelected` 用 `runCatching` 捕获协程 `CancellationException`，用户中途返回会取消写库并可能留下跨文件夹部分导入；导入期间锁定选择与导航（或提供明确取消/确认），显式重抛 `CancellationException`，失败时明确报告已完成数量。[Android: 协程取消][Nudge: 16 Responsibility][代码: ImportScreen.kt:131-133,243-256,556,645；ImportViewModel.kt:120-148]
- **R2I-012** [P1] 播放通知使用启动图标 `R.drawable.ic_launcher` 作 smallIcon（含实心背景方块与蓝色占位图形，状态栏会显示为白块），操作按钮用系统框架图标（`android.R.drawable.ic_media_pause` 等），与全应用 Material Rounded 线性图标风格不一致；补充专用单色通知小图标与统一动作图标资源。[Android: Notification smallIcon][设计系统: §1.3 禁止混用图标风格][代码: PlaybackService.kt:187-203；res/drawable/ic_launcher.xml]
- **R2I-013** [P1] 定时状态行插入/移除于进度条上方会让底部控制栏瞬间上下跳动 48dp（开启/关闭/到期时）；为该行预留固定槽位或使用高度/透明度过渡展示，减弱动态效果下即时切换但仍避免布局跳变。[Nudge: 10 Motion][ReviewAnim: 布局稳定][代码: PlayerControls.kt:341-366；PlayerScreen.kt:433]
- **R2I-014** [P1] 设置页“双击快进/快退步长”4 个 `ChoiceChip` 单行等宽且水平内边距 16dp，在 320dp 窄屏或字体放大后“10 秒”等标签会被省略号截断；改为可换行 `FlowRow`、减小窄屏内边距或改用短标签，并补 320dp / font_scale 2x 截图验证。[Android: 小屏与大字号][ui-ux-pro-max: Responsive][代码: SettingsScreen.kt:157-168；ChoiceChip.kt:53-64]
- **R2I-015** [P1] 音频竖屏封面固定 196dp（`ScreenLayoutPolicy.audioArtworkSizeDp` 竖屏恒定返回 196），在分屏/小高度窗口下封面+标题+控制组+底部栏总高超出可用高度导致挤压或溢出；像横屏分支一样用 `BoxWithConstraints` 按可用高度收缩封面并保持控制可见。[Impeccable: Android 多窗口][Nudge: 5 Proportion][代码: ScreenLayoutPolicy.kt:22-25；PlayerAudioLayout.kt:91-124]
- **R2I-016** [P1] 可选中项内的勾选图标带 `contentDescription = "已选中"/"当前主题"`，而父级 `selectable`/`RadioButton` 已播报选中状态，TalkBack 会重复播报“已选中”；将 `TimerOptionRow` 与 `ThemeCard` 选中勾图标设为装饰（`contentDescription = null`），仅由父节点提供状态语义。[Android: TalkBack][Nudge: 15 Accessibility][代码: PlayerSheets.kt:479-486；SettingsScreen.kt:276-281]
- **R2I-017** [P1] 单选组缺少 `Modifier.selectableGroup()` 语义集合：主题网格、倍速范围、双击步长、倍速/音量预设、定时选项均逐项 `selectable(Role.RadioButton)`，但读屏不会播报“共 N 项、第 M 项”与组内导航；为每组补齐 `selectableGroup` 并加语义测试。[Android: 语义集合][Nudge: 15 Accessibility][代码: SettingsScreen.kt:133-168,212-234；PlayerSheets.kt:176-190,357-371,427-444]
- **R2I-018** [P1] 页面标题与 `SectionHeader` 未标记无障碍标题（`heading()`），面包屑当前层级也没有 `selected/current` 语义；读屏用户无法按标题跳转或识别当前位置；在 `AppTopBar` 标题、`SectionHeader` 加 `heading()`，在 `BreadcrumbBar` 当前项加 `selected` 语义。[Android: TalkBack 导航][Nudge: 15 Accessibility][代码: AppTopBar.kt:42-52；SectionHeader.kt:37-50；BreadcrumbBar.kt:62-87]
- **R2I-019** [P1] 导入页已勾选多个文件夹后按返回会静默丢弃全部选择；在存在选择时返回主页面给出“放弃已选 N 个文件夹？”确认，或暂存草稿选择直至导入/显式清空。[Nudge: 16 Responsibility][Android: 破坏性返回][代码: ImportScreen.kt:131-133,243-256；AppNavHost.kt:106-123]
- **R2I-020** [P1] 播放器工具按钮语义重复：`SeekStepButton` 同时暴露图标 `contentDescription = "快进 10 秒"` 与文本“10秒”，`PlayerUtilityButton` 同时暴露图标描述“播放音量”与 `onClickLabel = "播放音量"` 及文本“100%”，TalkBack 可能拼接/重复播报；统一为一个清晰节点标签（如“快进 10 秒”“播放音量 100%”），图标纯装饰。[Android: TalkBack][Nudge: 4 Communication][代码: PlayerControls.kt:229-242,429-452]
- **R2I-021** [P1] 导入页点“重新扫描”后 `uiState.isLoading` 分支直接把已有文件夹树替换为整屏“正在扫描本机媒体…”，丢失当前滚动位置与浏览上下文并产生闪烁；已有 `root` 时保留列表并显示顶部轻量线性/行内进度，只首次加载显示整屏加载态。[Emil: 状态连续性][Nudge: 11 Efficiency][代码: ImportScreen.kt:248-254,270-288]
- **R2I-022** [P1] 在倍速/音量底部弹层内调节时仍调用 `showHud`，HUD 绘制在 `PlayerScreen` 主窗口的遮罩下方，被 `ModalBottomSheet` 对话框窗口遮挡却每帧更新状态；弹层打开期间抑制 HUD（数值已在弹层内展示），或把反馈移入弹层内。[Impeccable: 避免隐藏反馈][代码: PlayerScreen.kt:772-790；PlayerSheets.kt:66-212,261-391]

### C.3 P2（打磨与边界）

- **R2I-023** [P2] 切换上一个/下一个媒体时 `LaunchedEffect(item.id, playRequestId)` 未清空 `hud`/`hudVisible`，上一项的“快进 10 秒/音量”等 HUD 会在新媒体开头残留至多 1.1s；切换时显式隐藏 HUD。[Interrupt: 状态重置][代码: PlayerScreen.kt:234-251,325-327]
- **R2I-024** [P2] 视频控制层隐藏时双击画面中央切换播放/暂停只发触觉，没有任何视觉反馈；在控制层隐藏状态增加短促播放/暂停 HUD 或图标闪现，让用户确认操作结果。[Nudge: 9 Affordance][代码: PlayerScreen.kt:513-526；PlayerControls.kt]
- **R2I-025** [P2] `SpeedSheetContent` 用 `remember(currentSpeed)` 初始化 `draftSpeed`，而每次滑杆/步进预览都会回写父级 `currentSpeed`，导致拖动期间每帧重建本地状态对象；改为在弹层可见时建立草稿状态、仅在外部实际变化时同步（或在弹层内以草稿为唯一源，关闭时提交），避免状态抖动。[Emil: 可控状态][代码: PlayerSheets.kt:73-78；PlayerScreen.kt:770-776]
- **R2I-026** [P2] 设置页主题卡同一行仅 `minLines = 2`，不同主题描述换行数不同会让同排卡片高度不齐；为每行卡片设置等高约束（`fillMaxHeight`/`IntrinsicSize.Min`）保持 2 列网格底边对齐。[Nudge: 7 Precision][代码: SettingsScreen.kt:212-308]
- **R2I-027** [P1] 短文案文本按钮与短面包屑宽度不足 48dp：`SheetTextAction("完成")` 内容宽约 36dp（仅 `heightIn(min=48)`，`padding(horizontal=4)`），面包屑短名称如“A”同样只有内容宽；补充 `widthIn(min=48.dp)`/最小交互尺寸，保持高度 48dp。[Android: 最小触控目标][设计系统: §4.3][代码: PlayerSheets.kt:214-234；BreadcrumbBar.kt:62-79]
- **R2I-028** [P2] 在设置页且“软件更新”卡片已显示“立即更新到 vX”时，`UpdatePromptHost` 还会再弹同内容的全局 `AlertDialog`，造成重复主操作与打断；在更新卡片可见的路由抑制模态弹窗，只保留设置页内联入口。[Nudge: 12 Restraint][Impeccable: 避免重复模态][代码: MainActivity.kt:72-75；UpdatePrompt.kt:47-143；SettingsScreen.kt:196-206]
- **R2I-029** [P2] 导入底部操作栏仅在有选中文件夹时出现/消失，会改变 `Scaffold` 内容区高度并使列表内容整体跳动；为底栏增加高度/位移过渡（减弱动态效果即时切换），并保持列表滚动锚点与足够底部留白。[ReviewAnim: 布局稳定][Emil: 不跳动][代码: ImportScreen.kt:258-268,330-341,445-492]
- **R2I-030** [P2] 导入页面包屑放在 `LazyColumn` 内，深层浏览向上滚动后即消失，无法像目录页那样固定跳转层级；把导入面包屑固定在顶栏下方（与目录页一致）或做吸顶项。[Nudge: 6 Clarity][代码: ImportScreen.kt:350-357；FolderScreen.kt:145-155]
- **R2I-031** [P2] 更新下载只有“正在下载新版本 vX…”文案，`UpdateManager` 状态无下载进度/已下载大小，用户无法估计等待时间；为下载器补充字节进度回调并在设置卡显示进度条与大小（读屏提供进度语义）。[Nudge: 9 Affordance][Android: 进度反馈][代码: UpdateManager.kt:140-183；UpdatePrompt.kt:145-155；UpdateDownloader.kt]
- **R2I-032** [P2] 导入媒体权限首次被拒绝后没有说明为何需要权限，只有再次点击并永久拒绝后才出现错误文案与“打开系统设置”；首次拒绝后显示简短 rationale 解释用途（仅本机读取、不上传）再提供再次授权按钮。[Nudge: 16 Responsibility][Android: 权限最佳实践][代码: ImportScreen.kt:102-143,167-219]
- **R2I-033** [P2] 播放器底部“时间 + 音量 + 倍速”同一行无换行/收缩策略，大字号或窄分屏下容易被挤压截断；为该行增加自适应布局（必要时工具项换行或压缩间距），在 font_scale 2x / 窄宽度下回归。[Android: 动态字号][ui-ux-pro-max: Responsive][代码: PlayerControls.kt:377-413]
- **R2I-034** [P2] 目录页子文件夹行/网格卡只有文字与无描述箭头图标，未提供 `onClickLabel`；为可点文件夹项补“打开文件夹 X”动作描述，读屏能区分当前名称与动作。[Android: TalkBack][代码: FolderScreen.kt:414-459,519-575]
- **R2I-035** [P2] 首页文件夹卡右上角“更多”按钮 `contentDescription = "文件夹操作"` 未包含文件夹名，多个文件夹连续朗读无法分辨归属；改为“X 的文件夹操作”，菜单项保留上下文。[Android: TalkBack][代码: HomeScreen.kt:583-628]
- **R2I-036** [P2] `MediaRepository.importFolders` 按文件夹循环逐条插入、未包在事务中；导入中途异常（或取消）会留下部分文件夹已入库、界面只显示“导入失败”，用户重试行为不可预期；改为单次 `.withTransaction` 原子写入，或明确报告已完成数量并保留可恢复的选择状态。[Android: Room 事务][Nudge: 16 Responsibility][代码: MediaRepository.kt:61-107；ImportViewModel.kt:129-146]
- **R2I-037** [P2] 音量弹层 `Slider` 的 `onValueChangeFinished = { onCommit(level) }` 读取的是当前组合捕获的 `level` 参数，快速拖到末尾立即松手时可能提交上一帧数值；改读最新可变状态或本地 draft，与 `SpeedSheetContent` 的 `draftSpeed` 一致。[Gestures: 输入缓冲][代码: PlayerSheets.kt:327-338]
- **R2I-038** [P2] 图标按钮缺少当前状态描述：顶栏“切换画面比例”不播报当前是适应/铺满/拉伸，“定时停止”进行中只播报“进行中”不播报剩余时间；通过 `stateDescription` 或更新 `contentDescription` 暴露当前值与下一步动作。[Android: 语义][Nudge: 9 Affordance][代码: PlayerControls.kt:153-175；PlayerScreen.kt:680-688]
- **R2I-039** [P2] 导入页“仅能读取部分视频”的 `LimitedAccessBanner` 放在 `LazyColumn` 首项，滚动后消失，用户可能忘记还存在未授权范围；改为吸顶/固定在顶栏下（或与 R2I-030 固定区合并布局）。[Nudge: 16 Responsibility][代码: ImportScreen.kt:342-349,494-527]
- **R2I-040** [P2] 自动更新只显示版本号不显示更新内容：`ReleaseInfo.releaseNotes` 已抓取但未进入 `UpdateUiState`/弹窗/设置卡；在更新弹窗与设置卡提供可折叠/可滚动的“更新说明”（无说明时省略），让用户在安装前知道变化。[Nudge: 4 Communication][Android: 更新惯例][代码: UpdateModels.kt:11-18；UpdateManager.kt:106-168；UpdatePrompt.kt:57-90,94-143]
- **R2I-041** [P2] 首页 Hero 在“上次已看完”状态下主按钮叫“播放下一个”（实际是紧邻下一项），旁边的次按钮又写“下一个”（实际是再下一项），两个按钮指向不同条目却都叫“下一个”；按是否为续播改成语义明确的文案（或显示条目标题/序号）避免误触。[Nudge: 4 Communication][用户: 语义距离][代码: HomeScreen.kt:310,354-356,407-436；ContinueWatchingPolicy.kt:64-92]

---

## D 对原清单的修订建议（去重/合并/降级）

### D.1 可关闭或标记“已修复于 v0.3.1”

- **I-127**：主项已修，可将原条目关闭；残余对比度缺口改挂 R2I-002 / R2I-004，激活态区分度并入 I-129。
- **I-128**：音频页浅色适配已修，关闭；Token 化与测试保留在 I-135 / I-201。
- **I-139**：视频进度条浅色已修（白色覆盖层强调），关闭或并入 I-135 的“收口为覆盖层 Token”。
- **I-166**：Slider 拇指硬编码已修，条目缩窄为“其余媒体覆盖层硬编码颜色收口到 I-135”，可降为 P2 或合并。
- **I-074**：仍有效（805 行 > 800），但优先级与 I-042/I-045 测试项并列即可。

### D.2 判定错误/事实前提不成立，建议删除或重写

- **I-004（删除或降级）**：`draftSpeed` 并非快照，快速连点步进不会丢失；保留为“弹层步进单测”或删除。
- **I-102（删除/改写）**：Checkbox 勾选 + “已包含在上级”文案已提供非颜色编码，且祖先选中并非整行禁用（仅 Checkbox 禁用）；读屏标签缺口由 I-179 覆盖。
- **I-033（改写）**：`peek` 命中不会触发淡入（首帧即目标透明度），只保留“320ms → 180ms”时长优化与“新加载才淡入”的验收条件。
- **I-049（改写）**：首页 `LazyVerticalGrid`/`LazyRow` 已有默认 saveable 状态，导航返回通常自动恢复；改写为“焦点归还 + 明确测试返回首页滚动/焦点位置”，或与 I-056 合并。
- **I-059（改写）**：通知 `contentIntent` 并未强制回到首页，只是任务恢复；真实需求是“通知/桌面入口统一深链 + 进程重建恢复播放页”，因此并入 I-122 + I-052，可删除原条目独立 P1。
- **I-089（降级/合并）**：音量弹层已有 100% 预设芯片；只保留“静音语义与专用重置位置”作为 P2 打磨，可与 I-025 合并。
- **I-058（补强事实）**：确定“打开所在目录”会停止引擎且返回播放页从旧 `startPositionMs` 重播；修订条目验收里加上“返回后恢复当前进度与暂停态”，并与 I-052 的恢复模型共用会话保存。
- **I-003（降级为需复核）**：先写连点仪器/真机测试验证 ExoPlayer `currentPosition` 同步性；若成立则删除“连点吞步进”，保留 I-068 切集竞态。
- **I-021（降级 P1）**：`MODE_LONG_PRESS` 已阻止拖动转 seek/音量，只剩“滑出取消区”与测试；去掉 P0 标签。
- **I-232（降级/拆分）**：已有 `configChanges` + `LocalConfiguration` 基础适配；拆成“WindowSizeClass/折叠屏与挖孔避让/多窗口实测”并降 P1，避免与 I-202/I-207/I-243 重叠。

### D.3 去重/合并建议

- **I-030**：补充“音频页 `controlsVisible` 恒为 true，缓冲转圈永不出现”的事实与验收；与 R2I-003 无关。
- **I-012 + I-013 + I-144 + R2I-027**：触控目标问题统一收口到 I-144（自动化矩阵）与一份修复清单；R2I-027 是具体缺陷，可保留为修复项但不再单列测试项。
- **I-014 + I-025 + I-024**：触觉磁吸/确认/节拍相关条目合并为一份“触觉分级规范 + 订阅场景表”，减少条目碎化。
- **I-167 + R2I-014 + R2I-033**：大字号/窄屏回归统一为一个验收矩阵（设置芯片、播放器底部行、音频封面、主题卡等高），避免分散。
- **I-125 + I-129 + R2I-038**：播放器持续状态与激活态区分合并为“状态可见性（视觉 + 读屏）”一组；R2I-002/004 作为具体对比度修复单列。
- **I-029 + R2I-022**：两者都涉及 `showHud` 生命周期（计时重置 + 弹层内抑制 + 切集清理 R2I-023），建议由一次 HUD 状态重构统一解决（`HudState` 带 tick、来源与可见性条件）。
- **I-075 + I-205 + I-206 + R2I-031 + R2I-040**：自动更新体验一组收口（失败重试/等待 Wi-Fi 说明、下载进度、更新说明、去重弹窗、稍后持久化、跳过版本），避免拆成 6 个独立小需求。
- **I-069 + R2I-011 + R2I-019 + R2I-021 + R2I-036**：导入可靠性一组收口（并发扫描守卫、扫描中保留列表 + 取消、导入中锁定导航 + 原子事务 + 取消处理、退出选择确认）。
- **I-070 + I-050 + R2I-030 + R2I-039**：导入页 LazyColumn 重构时一次处理虚拟化、路径滚动记忆、固定面包屑与权限横幅。
- **I-135 + I-201 + I-213**：覆盖层 Token 化后由同一条测试门禁统一断言（8 主题 × 视频/音频 × 控件显隐 + 媒体卡片进度条 + HUD），并同步更新 `docs/design-system.md`（当前仍写播放器控件不随主题变色，与 v0.3.1 实现不一致）。

### D.4 建议优先级重排（按 v0.3.1 现状）

1. **先修真实 P0 缺陷**：I-001/I-005（叠加 R2I-005）、I-007、I-029（叠加 R2I-022/023）、I-052、I-068、I-070、I-126、I-174/I-175/I-176、I-219，以及新增 R2I-001、R2I-002。
2. **再修 P1 手感/可读性/无障碍**：R2I-003～R2I-022、I-127 残余项、I-135 覆盖层 Token 化与测试、I-193/I-194、I-058 播放会话保持。
3. **最后做 P2 打磨与远期功能**：R2I-023～R2I-041、I-105～I-123 信息架构类、I-228～I-246 平台增强类。
