# 03 · 交互设计、手势、动效与微体验优化清单

> **状态更新（v0.3.2）**：I-127/I-128/I-139/I-166 中浅色主题播放器主控件、音频页与弹窗滑杆、视频进度条主项已修复；R2I-001（按钮加载态转圈）、R2I-002（HUD 进度条）、R2I-003（媒体续播进度条）与 `PaletteContrastTest` 一级文字 ≥7:1 断言已在 v0.3.2 修复/落地。其余仍有效的 P0（300ms 单击延迟与死区、指针取消回滚、HUD 计时不重置、更新弹窗打断/重复弹出、导入页长列表未虚拟化、TalkBack 进度条语义等）见文末 R2I 新条目与 `audits/round2-interaction-audit.md` 事实核验。用户提供的 13 类 123 个交互概念覆盖核对见该审核文件 §B（拆分 §11 后共 130 个概念）。
>
> 基线：v0.3.2。每条一件事一条，附优先级、来源标签与代码定位。

> 基线：`v0.3.0`（commit `ba5bed2`）。只读审计，未运行构建/测试、未改动源码。
> 范围：`docs/interaction-design.md` 的 13 类概念逐一判定 + 基于 `docs/design-system.md`、UI 源码与技能规范（gestures / review-animations / emil-design-eng / interrupt-ui / improve-animations / remove-animations / find-animation-opportunities / nudge / impeccable + reference/android.md）生发的新交互条目。
>
> **状态定义**：`已落地`（代码具备且有测试或明确实现）· `部分落地`（有基础实现但缺关键闭环/边界）· `未做` · `不适用`（当前产品形态无此场景）。
> **优先级**：`P0` 影响可用性/可读性或明显手感缺陷 · `P1` 显著体验提升 · `P2` 打磨/远期。
> **每条格式**：一件事一条，附优先级、来源标签、代码定位（若有）。
> **来源标签**：`[用户: 概念]` 用户 13 类清单概念 · `[Emil: ...]` emil-design-eng · `[ReviewAnim: ...]` review-animations · `[Gestures: ...]` gestures · `[Interrupt: ...]` interrupt-ui · `[ImproveAnim: ...]` improve-animations · `[RemoveAnim: ...]` remove-animations · `[FindAnim: ...]` find-animation-opportunities · `[Nudge: ...]` nudge 16 原则 · `[Impeccable: ...]` impeccable/android.md · `[设计系统: §x]` docs/design-system.md · `[代码: 文件:行]` 源码定位。

### 高优速览（P0）

- **浅色主题播放器对比度事故**：浅色主题下主播放键白圆内图标取 `appColors.background`（近白）、次级圆钮浅底白图标、音频页白字/白滑块落在纸白背景上、亮主题 accent 落在黑遮罩上，均不达对比度（见 I-127、I-128、I-135）。
- **手势输入延迟与死区**：单击需等 300ms 才切换控制层；按住 300–400ms 不移动后松开既非点击也非长按（§1）。
- **快速连点 seek / 切集竞态**：`seekTo` 基于可能未刷新的 `player.currentPosition`，连点会吞步进；切集瞬间连点会把旧位置写进新条目（§1、§4）。
- **无指针取消回滚**：系统中断/来电/手势取消仍提交拖动目标或持久化音量（§1）。
- **HUD 自动隐藏计时不重置**：连续触发 HUD 不延长显示（§2）。
- **更新弹窗打断播放且重启后重复弹出**：全局 `AlertDialog` 可覆盖播放页，`promptDismissed` 未持久化（§7、§13）。
- **导入页长文件夹非虚拟化 + 扫描可并发**：`Column` 全量渲染直属媒体/子文件夹，大目录卡顿（§4）。
- **无障碍关键缺口**：进度条无自定义调节动作、亮度仅能手势且无按钮替代、HUD 不播报、自动隐藏会在专注控件时隐藏（§10）。

---

### 1. 操作手感与交互精度

#### 1.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 触摸容差 | 已落地 | 手势方向判定使用系统 `viewConfiguration.touchSlop`（`PlayerGestures.kt:68`）；但双击窗口 320ms 与点击时长 300ms 为硬编码（`PlayerGestures.kt:56-64, 133-135`）。 |
| 滞回机制 | 未做 | 磁吸为绝对值阈值（`PlayerControlMath.kt:30-39`、`PlaybackSpeedPolicy.kt`、`VolumeGainPolicy.kt:31-35`），无进入/退出双阈值，滑块跨预设无触觉状态去抖。 |
| 输入缓冲 | 部分落地 | 导入有 `isImporting` 守卫（`ImportViewModel.kt:121-123`）、播放/暂停乐观更新（`PlayerScreen.kt:369-379`）；但快进/快退以 `player.currentPosition` 为基准（`PlayerScreen.kt:417-419`），连点不累积；倍速 ±0.05 基于 `draftSpeed` 快照（`PlayerSheets.kt:125-139`）；扫描未防并发（`ImportViewModel.kt:69-74`）。 |
| 手势消歧 | 部分落地 | 横纵轴锁定与 320ms 双击窗口存在；但单击延迟 300ms、按住 300–400ms 无动作死区、窗口未读取系统 `doubleTapTimeoutMillis`。 |
| 指针捕获 | 部分落地 | Compose `pointerInput` 持续接收事件并夹取进度（`PlayerSeekBar.kt:94-123`）；仅跟踪首个 pointer id，无显式多指/清空测试。 |
| 指针取消 | 未做 | `change == null || !pressed` 与正常抬起同路径，均调用 `onScrubEnd`/`onDragEnd`/`onLongPressEnd`（`PlayerSeekBar.kt:114-121`、`PlayerGestures.kt:89-130`），中断仍提交 seek 与音量持久化。 |
| 触觉反馈 | 部分落地 | 仅用 `HapticFeedbackType.LongPress` 与 `TextHandleMove`（`PlayerScreen.kt:373,513,526,532`、`PlayerSeekBar.kt:106,111`）；无分级封装、无开关/强度、滑块磁吸与错误/确认无触觉。 |
| 惯性滚动 | 已落地 | 首页/目录/导入全部 `Lazy*` 默认 fling；缺少 120Hz 真机手感基线记录。 |
| 滚动吸附 | 不适用 | 当前无横向分页容器；最近播放轨道自由滚动。未来若增加横向筛选栏仍建议自由滚动。 |
| 橡皮筋效应 | 部分落地 | 列表使用系统 overscroll；播放器横滑 seek、竖滑亮度/音量在边界硬夹取（`PlayerControlMath.kt:49-56`、`VolumeGainPolicy.kt:37-38`）。 |
| 悬停意图 | 不适用 | 触屏优先；鼠标/触控板/DeX 的悬停与右键在 §14 单列。 |
| 安全三角 | 不适用 | 仅单层 `DropdownMenu` 与底部弹层，无级联子菜单。 |
| 热区扩展 | 部分落地 | 图标按钮/面包屑/进度条 48dp；`ChoiceChip` 44dp（`ChoiceChip.kt:53`）；`PlayerUtilityButton` 间距 4dp（`PlayerControls.kt:382`）、顶栏图标按钮无间距、导入行 Checkbox 与进入区域紧邻（`ImportScreen.kt:624-647`）。 |
| 磁吸档位 | 部分落地 | 进度条 ±1.2%、倍速 ±0.02x、音量滑杆 ±0.02；但竖向音量手势未接磁吸（`VolumeGainPolicy.kt:37-38`），阈值硬编码。 |
| 轴向锁定 | 已落地 | `abs(totalDx) > abs(totalDy)` 后锁定不切换（`PlayerGestures.kt:106`）；无对角线优势滞回，无对角起手测试。 |
| 滚动穿透遏制 | 已落地 | `ModalBottomSheet` 遮罩、`DropdownMenu`、`AlertDialog` 消费外部触摸；缺回归测试。 |

#### 1.2 用户概念深化/补齐条目

- **I-001** [P0] 改用系统 `viewConfiguration.doubleTapTimeoutMillis` 与 `longPressTimeoutMillis` 判定点击/双击/长按，删除 300ms 点击时长硬编码，消除按住 300–400ms 松开的“无响应死区”。[用户: 触摸容差][用户: 手势消歧][Emil: 响应即时][代码: PlayerGestures.kt:132-145]
- **I-002** [P1] 在 `domain` 新增带进入/退出双阈值的磁吸滞回纯函数（拖动进入阈值吸附，需再移出 `threshold + hysteresis` 才解除），用于进度条端点与音量/亮度手势。 [用户: 滞回机制][Gestures: 边界阻尼][代码: PlayerControlMath.kt:30-39]
- **I-003** [P1] 快进/快退与范围 seek 统一基于 `PlayerScreen` 的乐观 `currentPositionMs`（并维护待提交目标）计算，连续双击/连点可累加步进。 [用户: 输入缓冲][Emil: 响应即时][代码: PlayerScreen.kt:417-419,514-520]
- **I-004** [P1] 倍速弹层 ±0.05x 改为基于最新状态函数式步进（`update { clamp(it + step) }`）或本地同步累加，避免快速连点丢步。 [用户: 输入缓冲][ReviewAnim: 中断][代码: PlayerSheets.kt:121-143]
- **I-005** [P0] 单击画面立即切换控制层（首次点击即显隐），双击 seek 时不回滚控制层可见性，删除 300ms 单击判定延迟。 [用户: 手势消歧][Emil: 响应即时][代码: PlayerGestures.kt:56-64]
- **I-006** [P1] 在 `PlayerGestureLayer` 中显式忽略第二指（记录起始 pointer id，其余 pointer 不改变状态），并在首指抬起/取消时判定结束，补多指仪器测试。 [用户: 指针捕获][Gestures: 多指保护][代码: PlayerGestures.kt:89-95]
- **I-007** [P0] 为手势层与进度条新增取消回调（`onHorizontalDragCancel`/`onVerticalDragCancel`/`onLongPressCancel`/`onScrubCancel`）：协程取消或指针流中断时回滚到起手前的进度/音量/亮度/倍速，不 seek、不落盘、不发确认触觉并隐藏气泡。 [用户: 指针取消][Gestures: 可中断][代码: PlayerSeekBar.kt:114-121；PlayerGestures.kt:89-130；PlayerScreen.kt:558-566,621-627]
- **I-008** [P1] 建立 `ui/interaction/Haptics.kt` 分级封装（Tick/Confirm/Reject/GestureStart/GestureEnd），底层用 `View.performHapticFeedback` 或 `VibratorManager` 预定义效果，并按系统触觉设置与 App 开关降级；禁止逐帧触发。 [用户: 触觉反馈][Android: HapticFeedbackConstants][代码: PlayerScreen.kt:513,526,532]
- **I-009** [P2] 为首页最近播放与目录网格建立 120Hz 真机 fling 手感与掉帧基线记录（设备型号、帧率、长度 1000+ 场景）。 [用户: 惯性滚动][Impeccable: Android 真机验证]
- **I-010** [P2] 保留最近播放轨道自由滚动不强制吸附；若未来加横向筛选栏/轮播，采用“距离 >50% 或速度 >500px/s”的 snap fling，不在当前轨道启用。 [用户: 滚动吸附][Gestures: 速度阈值]
- **I-011** [P1] 横滑 seek 与竖滑音量/亮度越界时加入阻尼位移（~0.2 弹性），片头/片尾/0%/100%/200% 边界显示 HUD 边界提示并在触达边界时发一次轻触觉。 [用户: 橡皮筋效应][Gestures: 边界阻尼][ReviewAnim: 物理性]
- **I-012** [P1] 触控间距审计与修正：`PlayerUtilityButton` 间距 4dp→8dp，顶栏 48dp 图标按钮之间加 4dp，导入行 Checkbox 与内容点击区分离并补最小 48dp 热区。 [用户: 热区扩展][设计系统: §1.1-4][代码: PlayerControls.kt:382；ImportScreen.kt:624-647；PlayerControls.kt:112-168]
- **I-013** [P1] `ChoiceChip` 保持 44dp 视觉高度但用 `minimumInteractiveComponentSize` 扩到 48dp 命中区，并验证相邻芯片 8dp 间距。 [用户: 热区扩展][用户: 最小触控目标][设计系统: §4.3][代码: ChoiceChip.kt:53]
- **I-014** [P1] 竖向音量手势在 100%（及 0/200%）附近接入磁吸与滞回，并在吸附状态变化时发一次轻触觉；补 domain 单测。 [用户: 磁吸档位][用户: 触觉反馈][代码: VolumeGainPolicy.kt:37-38]
- **I-015** [P2] 把磁吸阈值（进度端点、倍速预设、音量档位）从硬编码常量收敛为可注入参数并暴露到高级设置（默认保持现值），补默认值回归测试。 [用户: 磁吸档位][用户: 手势参数可调][代码: PlayerControlMath.kt:30；VolumeGainPolicy.kt:19]
- **I-016** [P1] 轴向锁定增加对角优势比（如 `abs(dx) > abs(dy) * 1.2` 才锁定横/纵），并补 45° 斜向起手、锁定后反向拖动不切换的测试。 [用户: 轴向锁定][代码: PlayerGestures.kt:102-113]
- **I-017** [P2] 增加滚动/遮罩穿透遏制回归测试：底部弹层遮罩、`DropdownMenu`、`AlertDialog` 打开时底层按钮不可触发、滚轮/滑动不被底层列表消费。 [用户: 滚动穿透遏制][用户: 焦点陷阱]

#### 1.3 技能与代码审阅新增条目

- **I-018** [P1] 为主按钮、次按钮、圆形工具键、媒体卡片补按压缩放反馈（`0.97`，160ms `CubicBezierEasing(0.23, 1, 0.32, 1)`，仅 `transform`/`scale` + 现有 ripple），减弱动态效果时关闭缩放只留颜色/波纹；保留水波纹。 [Emil: Buttons must feel responsive][FindAnim: 反馈缺口][Nudge: 9 Affordance]
- **I-019** [P1] 进度条拖动开始/结束时让轨道 4→6dp、滑块 6→8dp、光晕透明度做 120ms 过渡（拖动追踪本身保持 1:1 无延迟），时间气泡入场/退场加 100ms 透明度；不逐帧动画。 [Gestures: Track phase 1:1][FindAnim: 手势缝隙][代码: PlayerSeekBar.kt:129,157-196]
- **I-020** [P1] 双击快进/快退时在点击位置播放 200ms 方向箭头/边缘光晕反馈（淡出，不移动布局），让用户明确识别“左侧快退/右侧快进”。 [FindAnim: 反馈缺口][Nudge: 9 Affordance][代码: PlayerScreen.kt:510-523]
- **I-021** [P0] 明确并实现“长按后拖动”手势优先级：长按进入 2x 后继续移动超过 `touchSlop` 不触发 seek/音量，仅保持 2x 并消费事件（或滑出取消区则取消 2x 并恢复原速）；补仪器测试覆盖该冲突。 [用户清单外/手势冲突][Gestures: 空间一致性][代码: PlayerGestures.kt:121-123]
- **I-022** [P1] 新增手势参数设置（每个独立可调）：①横滑 seek 灵敏度倍率 0.5x/1x/1.5x（仅映射增益，不改系统 `touchSlop`）；②竖向亮度/音量灵敏度；③双击左右热区宽度 30%/38%/50%；④长按临时倍速 1.5x/2x/3x（替换仅展示的 `LongPressInfoRow`）；⑤自动隐藏控制层时长（2s/3.5s/5s/常显）；⑥磁吸开关与阈值；⑦触觉开关与轻/标准/强；⑧左右半屏互换（左手模式）；⑨竖向手势开关；⑩恢复默认。 [用户: 手势参数可调与自定义][用户: 触觉分级与开关][用户: 磁吸阈值可配置][Nudge: 9 Affordance]
- **I-023** [P1] 在设置页为新增手势项提供“立即试用手势”预览区（不离开设置页即可试滑并看到 HUD/触觉），并显示每项对现有默认值的说明。 [Nudge: 4 Communication][Nudge: 9 Affordance]
- **I-024** [P2] 进度条拖动提交（松手）时发一次轻微确认触觉，与起步/吸附轻触觉区分，但不逐帧震动。 [用户: 触觉反馈][Emil: 反馈]
- **I-025** [P2] 在倍速/音量弹层滑杆跨越预设/关键档位（0x/100%/200%）时触发一次 `SegmentTick` 类轻触觉，并用“上一次吸附档位”状态做去抖。 [用户: 触觉反馈][用户: 磁吸档位][代码: PlayerSheets.kt:146-157,327-338]
- **I-026** [P1] 在播放器增加指针中断/回滚的统一提示：拖动被系统手势或来电打断并回滚时，以短暂 HUD 说明“已取消本次拖动”，避免用户误以为已跳转。 [用户: 指针取消][Nudge: 16 Responsibility]
- **I-027** [P1] 建立手势冲突清单并补测试矩阵：系统返回边缘 vs 横滑 seek、长按 vs 拖动、进度条热区 vs 画面手势、多指、弹层拖拽 vs 内容滑动、分屏/锁屏恢复。 [用户清单外/手势冲突][Gestures: Touch checklist][Interrupt: 中断检查]
- **I-028** [P2] 亮度/音量竖向手势在到达 0%/100%/200% 时做弹性阻尼而不是硬停，并支持在 HUD 上快速复位到 50%/100% 的点击入口（HUD 期间可点）。 [用户: 橡皮筋效应][Nudge: 9 Affordance]

---

### 2. 响应速度与动效

#### 2.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 感知延迟 | 部分落地 | 延迟加载 180ms、页面 220/140ms、播放暂停乐观更新已做；但单击控制层需 300ms、HUD 连续触发计时不重置（`PlayerScreenEffects.kt:216-221`）。 |
| 帧间隔稳定性 | 部分落地 | Compose + Canvas + `Lazy*` 虚拟化；无 120Hz/掉帧实测；`PlaybackProgressEffect` 每 200ms 轮询并更新多个 state（`PlayerScreenEffects.kt:243-264`）。 |
| 弹簧动画 | 未做 | 仅 `tween` + 强 ease-out；`ModalBottomSheet` 走 M3 原生弹簧；自定义手势释放无弹簧。 |
| 可中断动画 | 部分落地 | `AnimatedVisibility`/`animate*AsState` 可重定向；但 `ErrorOverlay` 无出场动画、`HudAutoHideEffect` 不能延长；无中断回归测试。 |
| 速度连续性 | 已落地 | 底部弹层原生拖拽继承松手速度；进度/音量手势 1:1 跟随；自定义释放无惯性（seek 直接映射合理）。 |
| 对象恒常性 | 已落地 | 缩略图保留占位并淡入；主题原地换肤；但离开页面即卸载导致滚动/焦点状态丢失（见 §3）。 |
| 空间连续性 | 已落地 | 统一进入 220ms fade+轻微纵移、退出 140ms；无共享元素转场。 |
| 乐观更新 | 部分落地 | 播放/暂停立即翻转并刷新图标；设置即时写；seek 有乐观显示但连点基准错误；移除文件夹等待 DB 回推。 |
| 渐进式渲染 | 部分落地 | 占位与延迟转圈；缩略图按需加载；无视口预取；导入扫描无渐进详情。 |
| 多尔蒂阈值 | 已落地 | 播放/暂停、主题切换、芯片选中即时反馈；长任务有加载态；按压缺缩放反馈（I-018）。 |
| FLIP 动画 | 不适用 | Compose 无 Web FLIP；列表变动可用 Compose 布局动画原语（见 I-034）。 |
| 共享元素转场 | 未做 | 缩略图→播放器/音频封面可做共享元素；当前仅统一路由转场（`AppNavHost.kt:68-77`）。 |
| 投机性预加载 | 部分落地 | `ThumbnailStore` 内存 `peek` + LRU/磁盘缓存；无视口外预取与下一项媒体预缓冲。 |
| 防闪烁加载延迟 | 已落地 | `DelayedLoadingIndicator` 180ms 延迟 + 160ms 淡入；但缓冲只在控制层隐藏时显示（`PlayerScreen.kt:643`）。 |

#### 2.2 用户概念深化/补齐条目

- **I-029** [P0] 修复 HUD 自动隐藏：让 `HudAutoHideEffect` 以 HUD 更新序号/内容为 key（或维护递增 tick）重新计时，连续快退/音量调整时从最后一次操作起显示 1.1s。 [用户: 感知延迟][代码: PlayerScreenEffects.kt:211-221；PlayerScreen.kt:167-170]
- **I-030** [P1] 缓冲指示器常显逻辑：只要 `isBuffering && !isEnded && 无错误` 就显示（控制层可见时放在中心上方轻量转圈或在主播放键内显示 loading），延迟 250ms 出现防闪；控制层隐藏时保留现有 44dp 转圈。 [用户: 防闪烁加载延迟][用户: 感知延迟][代码: PlayerScreen.kt:643-650]
- **I-031** [P1] 为 `ErrorOverlay` 增加 180ms 淡入、140ms 淡出且状态切换不等待动画；退出期间立即放行底层事件（无遮罩拦截）。 [用户: 可中断动画][Interrupt: 状态变更在点击时][代码: PlayerScreen.kt:752-757]
- **I-032** [P2] 对底部弹层拖拽、未来迷你播放器/可拖动 HUD 等自定义手势释放使用带初速度的弹簧（Apple 风格 `duration≈0.5s, bounce≈0.2`，弹层除外沿用 M3 原生），补持续速度承接的真机手感验证。 [用户: 弹簧动画][用户: 速度连续性][Gestures: Release phase][Emil: Springs]
- **I-033** [P1] 缩略图淡入从 320ms 缩短到 180ms，命中 `peek` 时不触发淡入；减弱动态效果下只保留透明度短过渡或直接显示。 [用户: 感知延迟][RemoveAnim: 频繁表面][代码: MediaThumbnail.kt:68-84]
- **I-034** [P2] 为移除文件夹、导入新增、最近播放重排启用 `Lazy*` 的 item 位置动画（约 180ms ease-out，同容器一次入场，不阻塞点击）；减弱动态效果下直接切换。 [用户: FLIP 动画][ReviewAnim: 状态指示][RemoveAnim: 延迟上限]
- **I-035** [P1] 移除导入文件夹改为乐观移除：确认后卡片立即以 160ms 淡出/收起，DB 失败时回滚并 Snackbar 提示；配合撤销条目 I-188。 [用户: 乐观更新][Interrupt: 状态变更在点击时][代码: HomeScreen.kt:120-156]
- **I-036** [P1] 缩略图→播放器（视频封面/音频封面）实现共享元素转场：220ms `CubicBezierEasing(0.23,1,0.32,1)`，仅从媒体卡片触发；减弱动态效果降级为 140ms 淡入；需核对当前 Compose 1.7 共享元素 API 稳定性与导航集成。 [用户: 共享元素转场][Impeccable: Material motion][代码: AppNavHost.kt:68-77]
- **I-037** [P1] 视口预加载：`ThumbnailStore` 对 Lazy 列表可见项前后各 2 项预取缩略图，省电模式下关闭；可选在当前项播放/准备完成后预建下一个兄弟项的 ExoPlayer MediaItem（不抢占带宽）。 [用户: 投机性预加载][Gestures: 感知性能][代码: MediaThumbnail.kt:50-58]
- **I-038** [P2] 首次播放媒体前的占位与骨架：仅在导入扫描超过 180ms 时显示静态骨架行（不做无限 shimmer，尊重减弱动态效果）；本地 Room 快速返回不显示骨架。 [用户: 渐进式渲染][RemoveAnim: 骨架门][代码: ImportScreen.kt:271-288；DelayedLoadingIndicator.kt]
- **I-039** [P2] 目录网格/列表视图切换时为切换图标做 150ms 旋转/交叉淡入，并为切换后的内容做 120ms 淡入以表达状态变化；减弱动态效果只保留即时状态切换。 [用户: 空间连续性][FindAnim: 状态指示][Nudge: 10 Motion]
- **I-040** [P2] 新导入完成回到首页时，对新增/补充的文件夹卡做一次 1.2s 的 accent 描边高亮并滚动定位到该卡，满足“操作结果可见”且不循环播放。 [用户: 空间连续性][FindAnim: 稀有成功时刻][Nudge: 16 Responsibility]

#### 2.3 技能与代码审阅新增条目

- **I-041** [P1] 将页面与控件动画时长/曲线全部迁入 `ui/theme/Motion.kt`（`fast=100ms`、`press=160ms`、`exit=140ms`、`enter=180ms`、`pageEnter=220ms`、`EaseOut=cubic-bezier(0.23,1,0.32,1)`、`EaseInOut=cubic-bezier(0.77,0,0.175,1)`、弹簧预设），替换各处 `tween(180/160/140/220/340)` 魔法数；加单测/静态检查禁止文件内散落新曲线。 [ImproveAnim: 7 Cohesion & tokens][设计系统: §7][代码: PlayerScreen.kt；AppNavHost.kt；PlayerScreenEffects.kt]
- **I-042** [P1] 对 `PlayerSeekBar` 与 `PlayerBottomControls` 做重组审计：使用 `snapshotFlow` + `distinctUntilChanged` 只在位置/缓冲/播放状态实际变化时更新 UI；暂停时 `PlaybackProgressEffect` 停止无意义轮询或降到 1s，改为由 `Player.Listener` 事件驱动状态变化。 [用户: 帧间隔稳定性][用户: 省电][代码: PlayerScreenEffects.kt:243-264]
- **I-043** [P2] 在旧设备/省电模式下降低动效与绘制成本：禁用非必要缩放/阴影/共享元素，降低缩略图解码采样尺寸；在开发者选项动画缩放 1x/0.5x/0 下各回归一遍。 [Impeccable: Android 真机验证][Android: 性能降级]
- **I-044** [P1] 面包屑定位滚动去掉固定 60ms 延迟，改为 `LaunchedEffect(crumbs.size)` 立即 `scrollTo(maxValue)`（或 150ms 短过渡）；面包屑是高频导航控件，避免每次跳转等动画。 [RemoveAnim: 高频导航][代码: BreadcrumbBar.kt:58-65]
- **I-045** [P1] 为“可中断”补测试：快速连续开合底部弹层、快速切换视频控制层、连续触发 HUD、快速关闭正在淡入的播完/错误弹层，均从当前状态重定向且最终状态正确。 [Interrupt: Workflow 2][ReviewAnim: 6 Interruptibility]
- **I-046** [P2] 统一动效出场比入场快：所有 `AnimatedVisibility` 入场 180ms/出场 140ms（现有 180/160 的控制层改为 180/140），并复查 `scaleIn` 初始值均在 0.9–0.97 之间而非 0。 [ReviewAnim: 9 Asymmetric][ReviewAnim: 5 Origin]
- **I-047** [P2] 中心控制组入场 `scaleIn(180ms, 0.92)` 与 HUD `scaleIn(150ms, 0.9)` 保持克制；移除 HUD 重触发时的重复入场缩放，改为只更新内容+透明度变化，避免连续操作时“闪”。 [RemoveAnim: 高频表面][ImproveAnim: Missed opportunities]
- **I-048** [P2] 移除不必要的装饰性/高频动效：确认导入页/目录页列表项不做逐项 stagger 入场；主题切换保持原地换肤不加整页转场；加载指示器保留延迟出现而不加无限旋转以外的装饰。 [RemoveAnim: 频率门][ReviewAnim: 1 Justified motion]

---

### 3. 状态管理与体验连续性

#### 3.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 滚动锚定 | 未做（当前无动态顶部插入） | 列表有稳定 key，但最近播放按 `lastPlayedAt` 重排、首页网格无锚定策略；导入扫描/刷新可能改变列表。 |
| 滚动位置恢复 | 部分落地 | 目录页按「视图+路径」记忆（`FolderScreen.kt:122-125, 216-243`）；首页网格与最近轨道、导入页 LazyColumn 未按路径记忆；导入进入子目录不重置也不恢复。 |
| 状态持久化 | 部分落地 | 主题/倍速/双击步长/亮屏/后台/应用内音量/播放进度已持久化；新增交互设置未持久化；导入路径/选择、目录路径、当前播放会话状态未入 `SavedStateHandle`。 |
| 状态恢复 | 部分落地 | 网格/列表模式、定时用 `rememberSaveable`；`FolderScrollMemory` 可恢复；但进程重建后 `prepareAndPlay` 一定自动播放（丢失暂停态），当前兄弟项不在路由/VM 保存，倍速/画面比例丢失。 |
| 焦点管理 | 部分落地 | 原生 Material 控件有语义；无初始焦点、自动隐藏会隐藏当前焦点控件、自定义 `Modifier.clickable` 控件无显式焦点环。 |
| 任务恢复延迟 | 部分落地 | 续播、1s 节流落盘、ON_STOP 保存、后台继续播放已做；但“打开所在目录”会销毁播放页并停止播放/服务；通知点击回到首页而非当前播放页。 |
| 焦点陷阱 | 已落地 | `ModalBottomSheet`/`AlertDialog` 原生；无键盘实测与测试。 |
| 焦点归还 | 部分落地 | 原生弹层返回假设；移除菜单/确认框/更新框关闭后未显式验证焦点回到触发控件。 |
| 漫游索引 | 未做 | 触屏优先；外接键盘/D-pad 无初始焦点、快捷键与空间漫游策略（见 §14）。 |
| URL 状态真源 | 不适用 | 原生单 Activity；路由参数已编码 folderId/path、mediaId；缺系统深链入口（见 §14）。 |

#### 3.2 用户概念深化/补齐条目

- **I-049** [P1] 首页网格与最近播放轨道接入滚动位置保存（`rememberSaveable` 或 App 级 ViewModel 记忆），从目录/播放器返回首页恢复原位置与焦点。 [用户: 滚动位置恢复][代码: HomeScreen.kt:225-237,451-462]
- **I-050** [P1] 导入页按目录路径记忆滚动位置并进入新目录时从顶部开始（与目录页一致）；实现 `key(currentPath)` + 路径→(index, offset) 记忆。 [用户: 滚动位置恢复][代码: ImportScreen.kt:330-341]
- **I-051** [P2] 目录页将网格/列表视图偏好从路由级 `rememberSaveable` 改为按导入文件夹记忆并持久化（功能账簿待办），进入同一文件夹保持上次视图。 [用户: 状态持久化][代码: FolderScreen.kt:90-100][docs/feature-ledger 待办]
- **I-052** [P0] 进程重建恢复播放暂停态：用 `SavedStateHandle` 保存 `mediaId`、当前兄弟 id、`positionMs`、`wasPlaying`、倍速、画面比例、定时截止；重建后若原为暂停则不自动播放，恢复控制层与画面模式；不能依赖 `prepareAndPlay` 的强制 `playWhenReady = true`。 [用户: 状态恢复][用户: 任务恢复延迟][代码: PlayerScreen.kt:234-251；PlaybackEngine.kt:60-66]
- **I-053** [P1] 切换上一个/下一个兄弟项时同步保存当前媒体 id（`SavedStateHandle` 或路由/VM 状态），避免进程重建后回到最初的 `mediaId` 而不是当前项。 [用户: 状态恢复][代码: AppNavHost.kt:152-170；PlayerViewModel.kt:114-128]
- **I-054** [P1] 导入页把 `currentPath` 与 `selectedPaths` 放入 `SavedStateHandle`，进程重建后保留已选文件夹与所在目录（并处理文件夹已不存在时的清理）。 [用户: 状态持久化][代码: ImportScreen.kt:96-100；ImportViewModel.kt:35-42]
- **I-055** [P1] 播放页防自动隐藏丢失焦点：当键盘/D-pad/TalkBack 焦点落在任一播放控件上、或系统无障碍服务开启时暂停自动隐藏；控制层隐藏前若焦点在控件内则保持可见。 [用户: 焦点管理][用户: 无障碍][代码: PlayerScreenEffects.kt:163-208]
- **I-056** [P1] 进入播放页时为键盘/遥控器设置初始焦点到主播放键（`FocusRequester` + 控制层可见时请求焦点），返回目录时把焦点还给触发的媒体卡片（按 key 恢复）。 [用户: 焦点管理][用户: 焦点归还][用户: 漫游索引][Android: 焦点导航]
- **I-057** [P1] 底部弹层/对话框/下拉菜单关闭后显式归还焦点到触发按钮（如倍速工具键、更多菜单按钮、设置项），并为自定义弹层入口补 `FocusRequester` 测试。 [用户: 焦点归还][Interrupt: Escape 后焦点回触发][ReviewAnim: 焦点]
- **I-058** [P1] 播放页“打开所在目录”不中断播放：改为在播放页之上叠加目录浏览层/底部全屏弹层，或保留播放会话并显示迷你播放条；仅当用户选择新媒体或显式退出时才切换/停止。 [用户: 任务恢复延迟][用户: 空间连续性][代码: PlayerScreen.kt:285-289；AppNavHost.kt:166-168]
- **I-059** [P1] 通知栏/系统媒体入口恢复播放页：`PendingIntent` 指向 `oneframe://player/{currentMediaId}` 并由 NavHost 解析，回到正在播放的媒体页而不是首页。 [用户: 任务恢复延迟][Android: 深链/TaskStack]
- **I-060** [P1] 续播时给出可见反馈：首次进入有 >5s 进度的媒体时显示短 HUD“已从 mm:ss 继续”，并提供一次性“从头播放”动作（HUD 可点或暂停时显示），不阻塞自动续播。 [用户: 任务恢复延迟][Nudge: 16 Responsibility][代码: PlayerScreen.kt:239-248]
- **I-061** [P1] 为目录页/导入页的 `BackHandler` 补预测性返回方案（详见 I-215/I-216），确保层内返回与系统返回手势、返回键行为一致且焦点/滚动状态保持。 [用户: 漫游索引][Android: Predictive Back][代码: FolderScreen.kt:93-95；ImportScreen.kt:131-133]
- **I-062** [P2] 首页最近播放按 `lastPlayedAt` 重排时按 key 做滚动锚定（保持当前可见卡片位置不跳），并补返回首页后顺序变化不跳动的测试。 [用户: 滚动锚定][Android: LazyList keys][代码: HomeScreen.kt:451-462]
- **I-063** [P2] 移除文件夹确认框的 `pendingDelete` 改用 `rememberSaveable`（保存 folderId）或 ViewModel，避免进程重建/旋转边界时对话框状态丢失或误操作。 [用户: 状态恢复][代码: HomeScreen.kt:101-156]

#### 3.3 技能与代码审阅新增条目

- **I-064** [P1] 建立进程重建/配置变化恢复测试矩阵：`StateRestorationTester` + 模拟器“不保留活动”+ `adb shell am kill`，覆盖播放中/暂停、倍速、弹层、定时、导入选择、目录子路径、首页滚动。 [Android: 状态恢复][ReviewAnim: 验证]
- **I-065** [P1] 播放/导入/目录状态统一采用 `SavedStateHandle` 保存“短暂交互状态”，SharedPreferences/Room 保存“长期偏好与进度”，并在架构文档写明边界，避免两套真相。 [Android: 状态管理][设计系统: 单一数据源]
- **I-066** [P2] 离开页面后保留最小必要状态：切到后台/分屏时暂停非必要定时器与轮询（如 HUD 自动隐藏、进度轮询），回前台后按最新状态一次性同步。 [用户: 状态恢复][Android: 生命周期]
- **I-067** [P2] 应用级 Snackbar/提示队列宿主统一处理跨页面消息（导入结果、撤销、更新提示），避免导航后消息丢失或争抢。 [Nudge: 9 Affordance][Interrupt: 中断]

---

### 4. 软件架构与可靠性（交互相关）

#### 4.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 优雅降级 | 部分落地 | 非 PCM16 旁路增益、缩略图失败回退、更新失败保留状态；缺解码失败/触觉不可用/高负载降级的系统化策略。 |
| 渐进增强 | 已落地 | 部分媒体授权可继续、通知权限缺失可本地播放；可扩展到折叠屏/键盘/PiP。 |
| 本地优先 | 已落地 | Room 本地库与进度，无账号/云同步。 |
| 离线优先 | 已落地 | 全部核心流程离线可用；仅更新检查需网络且不阻塞。 |
| 幂等性 | 部分落地 | 导入防重复提交、唯一约束 + IGNORE；`loadCandidates()` 未防并发扫描（`ImportViewModel.kt:69-74`）；重复点击刷新可并发。 |
| 竞态条件 | 部分落地 | `playRequestId` 驱动进度轮询（`PlayerScreenEffects.kt:243`）；但快速切集时 `goNext` 先记录 `player.currentPosition` 到**当前 ViewModel item**，若上一次切集尚未 prepare 完成，会把旧媒体位置写入新条目（`PlayerScreen.kt:381-389`、`PlayerViewModel.kt:86-92,114-128`）。 |
| 最终一致性 | 不适用 | 单机本地数据，无多端同步。 |
| 有限状态机 | 已落地 | `PlayerUiState`/`ImportUiState`/`FolderUiState`/`SleepTimerState`；手势模式仍为函数内局部 `MODE_*` 常量，无独立可测状态机。 |
| CRDT 协同 | 不适用 | 无多人协同。 |
| 单一数据源 | 已落地 | 设置、媒体库、主题色、设计规范各有唯一真相源；动效/触觉/播放器覆盖层 Token 尚未落为唯一文件。 |
| 过期重验证 | 部分落地 | 前台更新检查 60s 节流、权限返回重查；缩略图缓存无时间戳校验（功能账簿待办）；媒体文件被删只能播放时发现。 |
| 虚拟化渲染 | 部分落地 | 首页/目录/最近播放均为 `Lazy*`；导入页子文件夹与直属媒体在单个 Lazy item 内用 `Column { forEachIndexed }` 全量渲染（`ImportScreen.kt:384-434`），大目录会卡顿。 |

#### 4.2 用户概念深化/补齐条目

- **I-068** [P0] 修复快速切集进度竞态：`recordPosition` 改为显式接收条目 id（记录切走前的条目），或在 `PlayerScreen` 切换前同步读取并传入当前 `item.id`；并在新媒体真正 `prepare` 完成前禁止把旧播放器位置写到新条目。 [用户: 竞态条件][用户: 输入缓冲][代码: PlayerScreen.kt:381-389；PlayerViewModel.kt:86-92]
- **I-069** [P1] `ImportViewModel.loadCandidates()` 增加 `isLoading` 守卫与请求序号（只接受最后一次扫描结果），刷新按钮在扫描中禁用/显示加载态，避免并发扫描与结果倒灌覆盖选择。 [用户: 幂等性][用户: 竞态条件][代码: ImportViewModel.kt:69-74；ImportScreen.kt:248-254]
- **I-070** [P0] 导入页虚拟化：将子文件夹分组与当前文件夹直属媒体拆成 `LazyColumn` 的独立 `items(key=...)`（保留分组容器外观可用 sticky/装饰项实现），大目录（1000+）滚动与首次组合耗时达标。 [用户: 虚拟化渲染][Impeccable: Android][代码: ImportScreen.kt:384-434]
- **I-071** [P1] 将手势识别模式抽成 `domain` 纯状态机（Undecided → Horizontal/Vertical/LongPress/Cancelled，含取消事件与非法迁移表），`PlayerGestureLayer` 只负责把指针事件喂给它；补单元测试覆盖取消、多指、长按后拖动。 [用户: 有限状态机][用户: 指针取消][代码: PlayerGestures.kt:80-148]
- **I-072** [P1] 播放错误分类与恢复：按 `PlaybackException.errorCode`/文件存在性区分“文件已移动/删除”“格式不支持”“解码器错误”，错误遮罩提供“重试”“播放下一个（若存在）”“返回媒体库/打开所在目录”三个可行动作。 [用户: 优雅降级][Nudge: 16 Responsibility][代码: PlayerScreenEffects.kt:325-327；PlayerStateViews.kt:118-166]
- **I-073** [P1] 缩略图缓存按媒体 `lastModified`/大小做失效校验，文件变化后重新生成；媒体库刷新时清理已删除条目（先提示影响，不静默丢进度）。 [用户: 过期重验证][用户: 容错][代码: MediaThumbnail.kt；ThumbnailStore]
- **I-074** [P2] `PlayerScreen.kt` 已 802 行超过 800 行阈值：把手势回调装配拆到独立 `PlayerGestureBindings.kt`（仅返回 handlers 与交互状态），保持编排文件 ≤800 行并更新 L3/L2。 [代码: PlayerScreen.kt:1-802][设计系统: 单一职责]
- **I-075** [P1] 更新检查/下载失败状态补充可执行恢复：错误文案下提供“重试”按钮、等待 Wi-Fi 状态说明如何立即下载（切到非计费网络），失败时保留已下载文件与当前版本信息。 [用户: 优雅降级][用户: 容错与反馈][代码: UpdatePrompt.kt:138-155；UpdateManager.kt]
- **I-076** [P2] 为播放器前台服务与 UI 生命周期加保护：离开页面清理只执行一次（幂等），`ON_STOP` 保存与 dispose 清理避免重复写库/覆盖新位置；用测试覆盖快速进出播放页。 [用户: 幂等性][代码: PlayerScreen.kt:285-289；PlayerScreenEffects.kt:330-344]
- **I-077** [P1] 设置写入补充脏检查与批量提交：同一帧内多次切换（主题连续点选、连续调音量）合并为一次持久化写入，StateFlow 立即更新，避免 SharedPreferences 频繁 `apply`。 [用户: 幂等性][用户: 竞态条件][代码: AppSettingsRepository.kt:70-88]

#### 4.3 技能与代码审阅新增条目

- **I-078** [P1] 每个可重复触发的写操作（导入、删除、切集、主题切换、更新安装）统一加幂等守卫/状态机与快速双击测试（UI 测试 + ViewModel 单测）。 [用户: 幂等与防连点][Android: 架构]
- **I-079** [P2] 为交互关键路径补监控式轻日志（debug 构建可开关）：手势取消、切集竞态、恢复失败、扫描耗时，便于真机复现而不记录隐私文件名。 [Nudge: 16 Responsibility]
- **I-080** [P2] 在 `domain` 补手势数学单测：阻尼位移、滞回磁吸、灵敏度映射、双击区域宽、速度阈值，全部纯函数化避免 UI 中散落魔法数。 [用户: 互动规则可测][代码: PlayerControlMath.kt；PlayerGestures.kt]

---

### 5. 人机交互与认知

#### 5.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 直接操纵 | 已落地 | 横滑 seek、竖滑亮度/音量、进度条拖动实时预览（`PlayerScreen.kt:538-627`）；但轴锁定瞬间把已累计的 `touchSlop` 位移计入首帧，会造成一次小跳变。 |
| 自然映射 | 已落地 | 左亮度/右音量、左滑快退右滑快进、进度条左低右高；HUD 以数值/进度条映射；缺方向变化量提示。 |
| 可供性 | 部分落地 | 主/次按钮、可点卡片、原生 Switch/Radio 语义；自定义 `clickable` 控件缺少完整按压/焦点/禁用/加载四态的统一规范；长按菜单能力仅文件夹卡具备。 |
| 意符 | 已落地 | 返回箭头、加号、网格/列表切换、更多三点、进度条滑块；手势本身无任何可见意符与首次提示。 |
| 执行鸿沟 | 部分落地 | 空态给出唯一入口、按钮内嵌“10 秒”步长、设置解释长按倍速；播放器隐式手势只能靠设置页一行文字得知。 |
| 评估鸿沟 | 部分落地 | 导入 Snackbar、HUD、进度保存/续播展示、更新状态卡；异步结果缺少“查看/定位”动作，长耗时缺少阶段反馈。 |
| 模式错误 | 部分落地 | 倍速作用域/长按临时倍速在界面明示；画面比例、手势锁定、左右手模式等新增临时模式若无常驻指示易混淆。 |
| 认知卸载 | 已落地 | 续播进度、剩余时间、导入汇总、设置副标题、定时剩余时间；时间显示不能切换剩余时间视图。 |
| 认知黏滞性 | 已落地 | 主题即时预览、倍速/音量预设与恢复 1x；音量缺少一键恢复 100%。 |
| 过早承诺 | 部分落地 | 权限请求前有说明、移除文件夹说明原文件不删；导入前不显示将新增/跳过数量，提交后才知道结果。 |
| 心智模型 | 已落地 | 系统文件夹层级 + 同目录同类型自然排序队列；界面未解释队列来源与范围。 |
| 希克定律 | 已落地 | 首页仅设置/导入；播放器每排核心控制；手势设置若全部平铺会使设置页失焦，需要分组/子页。 |
| 泰斯勒定律 | 部分落地 | 自动续播、片尾 3 秒归零、自动落盘、自动隐藏、自适应列数；自动行为缺少“发生时可感知、可撤销/可配置”的统一约定。 |
| 雅各布定律 | 部分落地 | 顶栏返回、底部弹层、系统媒体通知、双击/横滑；缺预测性返回、完整系统媒体控制、耳机拔出暂停等 Android 惯例（详见 §14）。 |

#### 5.2 用户概念深化/补齐条目

- **I-081** [P1] 轴锁定瞬间重置手势起点：超过 `touchSlop` 进入横/纵模式时，以当前点为起点（不把滑出阈值前的位移一次性计入 seek/亮度/音量），消除手势开始时的跳变。 [用户: 直接操纵][Gestures: Track phase 1:1][代码: PlayerGestures.kt:102-113]
- **I-082** [P1] 横滑 seek 时在屏幕左右边缘显示方向箭头与 `|Δ| 时长`（如“−00:15”），并显示“起始 → 目标”时间；到片头/片尾显示边界状态。 [用户: 自然映射][Nudge: 9 Affordance][代码: PlayerScreen.kt:544-556]
- **I-083** [P1] 为自定义可点组件（`PlayerIconButton`/`SeekStepButton`/`SheetTextAction`/`TimerOptionRow`/`ChoiceChip`/文件夹更多按钮）补齐统一四态视觉：默认、按下、禁用、加载/选中；禁用态同时提供原因说明（见 I-101）。 [用户: 可供性][Nudge: 9 Affordance][设计系统: §1.1]
- **I-084** [P1] 首次进入视频播放页（尚未看过手势提示时）叠加一次性可跳过手势引导：用半透明示意标出“左/右双击快退快进”“中央双击播放暂停”“长按 2x”“左半屏上下滑亮度/右半屏音量”“横滑 seek”，开始播放或点击“知道了”后淡出并持久化已读。 [用户: 意符][用户: 执行鸿沟][FindAnim: 稀有首次][Nudge: 6 Clarity]
- **I-085** [P2] 设置页增加“手势与播放说明”页面：静态分解图 + 当前参数文案（含自定义后的值），替代只靠一行副标题解释。 [用户: 执行鸿沟][Nudge: 4 Communication]
- **I-086** [P1] 长耗时操作的结果回执：导入/扫描超过 500ms 时在进度区显示当前阶段与计数（扫描中/写入中），完成后 Snackbar 汇总 + 触觉确认；失败保留当前选择。 [用户: 评估鸿沟][Nudge: 9 Affordance][代码: ImportScreen.kt:271-288,445-492]
- **I-087** [P1] 临时/持续模式常驻指示：画面比例（仅非默认时）、手势锁定、临时 2x、定时、非 1x 倍速、软件增益、左右手模式在生效时均有图标/文字徽标；离开播放页自动恢复临时模式并轻提示。 [用户: 模式错误][Nudge: 9 Affordance]
- **I-088** [P1] 时间显示点击切换“已播 / 剩余 / 总时长（循环或菜单）”，拖动气泡同时显示目标时间与剩余时间，等宽数字，会话内记忆选择。 [用户: 认知卸载][Nudge: 5 Proportion]
- **I-089** [P1] 音量弹层增加“恢复 100%”按钮（与倍速“恢复 1x”同位置同层级），并让 0% 预设同时可读作静音；亮度手势 HUD 提供一次性复位入口（见 I-028）。 [用户: 认知黏滞性][Nudge: 9 Affordance]
- **I-090** [P1] 导入提交前预检：读取已有媒体集合后展示“将新增 X 个媒体、跳过 Y 个已存在、复用/新增 Z 个文件夹”，避免提交后才发现“都在媒体库中”。 [用户: 过早承诺][Nudge: 4 Communication][代码: ImportScreen.kt:467-491]
- **I-091** [P1] 播放器新增“播放队列”弹层：列出当前同目录同类型自然排序队列、当前项高亮、可点击切换，并显示“队列规则：同目录 · 同类型 · 自然排序”，让“下一个/上一个”可预期。 [用户: 心智模型][Nudge: 6 Clarity]
- **I-092** [P1] 设置页面对扩张做渐进披露：首屏保留外观、常用播放、屏幕与后台、软件更新；手势灵敏度/触觉/磁吸/左右手/自动隐藏等收进“手势与触觉”子页面，避免单页过长与希克负担。 [用户: 希克定律][Nudge: 11 Efficiency]
- **I-093** [P1] 自动行为统一可配置：自动隐藏控制层、自动续播、未来自动连播、后台继续播放等都有明确默认值与开关；自动行为发生时（如“已自动从 02:15 续播”“定时已暂停”）给出非阻塞 HUD/Snackbar 与撤销/恢复途径。 [用户: 泰斯勒定律][Nudge: 16 Responsibility]
- **I-094** [P2] 在设置新增“系统集成与手势惯例”说明区，列出与 Android 惯例对应项（返回手势、通知媒体控制、耳机拔出、字体缩放、省电模式）及状态，作为平台一致性验收清单。 [用户: 雅各布定律][Impeccable: Android]

#### 5.3 技能与代码审阅新增条目

- **I-095** [P2] 播放/暂停主键的 Play↔Pause 图标做 120ms 交叉淡入 + 0.96→1 缩放，状态在点击时立即切换（乐观更新不等动画），减弱动态效果时即时切换。 [ReviewAnim: 状态指示][Interrupt: 状态变更在点击时][代码: PlayerControls.kt:270-282]
- **I-096** [P2] 时间/倍速/音量/计数等“功能数据”不做数字滚动或逐帧动效，只用等宽数字防抖；状态切换才允许颜色/透明度过渡。 [RemoveAnim: 功能数据门][Emil: 频率][代码: PlayerControls.kt:359-391]
- **I-097** [P2] 长按临时倍速时淡化周边控制层（约 80% 透明度）突出 “2x 播放中” 胶囊，松手立即恢复并恢复原速；淡化不使用布局动画。 [Nudge: 8 Order][ReviewAnim: 2 Frequency]
- **I-098** [P2] 播完弹层显示下一项标题与时长（如“下一个 · 第 2 集 · 03:20”），而非仅“播放下一个”；没有下一项时明确说明“已是队列最后一项”。 [Nudge: 9 Affordance][Nudge: 4 Communication][代码: PlayerStateViews.kt:90-112]
- **I-099** [P1] 音频播放页支持点击封面/空白区域切换播放暂停（带轻触觉与按钮状态同步），保持控制始终可见；避免音频页大面积点击无响应。 [用户: 直接操纵][Nudge: 14 Universal][代码: PlayerScreen.kt:504-509]
- **I-100** [P1] 统一空态/错误态的行动位置与顺序：主操作固定在最上（导入/重试/返回）、次操作在下；文案说明原因与下一步，不出现只有说明没有动作的死路。 [Nudge: 16 Responsibility][Nudge: 4 Communication][代码: EmptyState.kt；PlayerStateViews.kt]
- **I-101** [P2] 禁用按钮说明原因：上一个/下一个在第一项/最后一项时，用 `stateDescription`/Tooltip 或点击反馈说明“已是第一项/最后一项”，而不是沉默无响应。 [Nudge: 9 Affordance][Android: 语义]
- **I-102** [P2] 导入页选中态除背景色外，在 Checkbox、行文字与“已包含在上级中”说明上保持一致的非颜色编码；覆盖祖先选中时整行禁用并提供读屏说明。 [Nudge: 15 Accessibility][代码: ImportScreen.kt:547-606,618-697]

---

### 6. 信息架构与导航

#### 6.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 信息气味 | 已落地 | 文件夹封面拼图 + 媒体数/类型计数；最近播放缩略图 + 进度；缺“最近播放时间/未看完数量”等决策线索。 |
| 信息觅食 | 部分落地 | 继续观看优先、最近播放横向轨道、网格/列表双视图；无搜索、无“查看全部最近”、无排序/筛选。 |
| 渐进式披露 | 已落地 | 设置分组、更多菜单、倍速高级滑杆；播放器顶栏功能密度上升时需分层。 |
| 分面导航 | 未做 | 当前仅按导入文件夹与相对路径浏览（`docs/interaction-design.md:103`）；无类型/进度/时间分面与排序。 |
| 语义距离 | 已落地 | 使用“导入/媒体库/继续播放/倍速”等用户语言；存在“已看完/播放完毕/已播完”等措辞混用需统一。 |
| 命令面板 | 未做 | 无桌面快捷方式、应用内搜索或快捷动作入口。 |
| 寻路定位 | 部分落地 | 顶栏标题+副标题、面包屑、播放器所在目录；面包屑深层路径只能横向滚动，播放器目录文字本身不可点。 |
| 零结果救援 | 部分落地 | 空目录/权限拒绝/加载失败有下一步；无搜索与筛选场景下的零结果救援。 |

#### 6.2 用户概念深化/补齐条目

- **I-103** [P1] 强化信息气味：文件夹卡显示未看完数量或最近播放时间；最近播放卡片显示剩余时长；继续观看卡片保持进度/剩余双信息。 [用户: 信息气味][Nudge: 4 Communication][代码: HomeScreen.kt:291-441,535-668]
- **I-104** [P1] 最近播放轨道末尾增加“查看全部”入口卡片，点击进入按最近播放时间排序的列表页/全屏列表。 [用户: 信息觅食][Nudge: 6 Clarity][代码: HomeScreen.kt:443-464]
- **I-105** [P1] 播放器操作分层：顶栏仅保留返回、标题/目录与「更多」；把定时、画面比例、打开目录、播放队列收进底部“更多”弹层，降低顶栏图标密度与误触。 [用户: 渐进式披露][Nudge: 11 Efficiency][代码: PlayerControls.kt:104-169]
- **I-106** [P1] 目录页新增排序菜单（自然排序、最近播放、添加时间、时长）并持久化每个文件夹的选择；切换时列表以 180ms item 重排动画反馈（减弱动态效果时即时）。 [用户: 分面导航][用户: 输入缓冲][Nudge: 6 Clarity][代码: FolderScreen.kt:130-144]
- **I-107** [P1] 媒体库新增筛选分面：类型（全部/视频/音频）、播放进度（全部/未看完/已看完）、范围（当前文件夹/全部）；顶部用可移除的筛选 Chip 展示并支持一键清除；无结果时走 I-113。 [用户: 分面导航][Nudge: 6 Clarity]
- **I-108** [P2] 全应用文案术语审计与统一：播放完毕/已看完/已播完 → 统一为“已看完”；继续观看/继续播放按场景固定一种；移除/删除仅用于媒体库条目，写文案表防止回流。 [用户: 语义距离][设计系统: ASD-STE100 一词一义][代码: HomeScreen.kt / PlayerStateViews.kt / FolderScreen.kt / SettingsScreen.kt]
- **I-109** [P1] 接入 Android 桌面长按快捷方式：继续播放（有续播项时动态更新，显示媒体名）、导入文件夹、设置；无续播项时隐藏第一项；快捷方式走统一深链（见 I-122）。 [用户: 命令面板][Android: ShortcutManager][Impeccable: Android]
- **I-110** [P1] 新增应用内命令面板/快速动作入口（外接键盘 Ctrl/Cmd+K 或搜索图标触发）：可搜索媒体/文件夹并执行动作（切换主题、打开设置、导入、播放上一个/下一个）；遵循高频操作规则——打开/关闭不做入场动画。 [用户: 命令面板][Emil: keyboard no animation][ReviewAnim: 2 Frequency]
- **I-111** [P1] 深层面包屑折叠：层级超过 3 级时把中间层级收进“…”溢出菜单（DropdownMenu 从触发点缩放 150–200ms），始终保留根目录、当前父级与当前层级。 [用户: 寻路定位][Nudge: 11 Efficiency][Emil: 150-250ms dropdown][代码: BreadcrumbBar.kt:67-92]
- **I-112** [P1] 播放器顶栏的目录文字副标题整块可点击（48dp 热区）并带 `onClickLabel="打开所在目录"`，与旁边的文件夹图标行为一致，扩大寻路可达面积。 [用户: 寻路定位][Nudge: 9 Affordance][代码: PlayerControls.kt:119-142,162-168]
- **I-113** [P1] 搜索/筛选零结果救援：显示查询词与已启用筛选、提供“清除搜索”“清除筛选”“在全部文件夹中搜索”按钮，以及可能的近似名称提示；不使用空白页。 [用户: 零结果救援][Nudge: 16 Responsibility]

#### 6.3 技能与代码审阅新增条目

- **I-114** [P1] 首页增加“刷新媒体库”入口：重新扫描本机媒体、对比 Room 移除已不存在的条目（提示影响数量，保留确认或可撤销），并刷新缩略图失效缓存。 [用户清单外/过期重验证][Nudge: 16 Responsibility][代码: HomeScreen.kt:173-191]
- **I-115** [P1] 最近播放轨道标题右侧增加“清空”文本按钮（48dp 热区），执行前确认或执行后 Snackbar“撤销”；补功能账簿待办“历史清空入口”。 [Nudge: 16 Responsibility][docs/feature-ledger 待办]
- **I-116** [P1] 为媒体卡片/列表行/最近播放卡片增加长按上下文菜单：播放、从头播放、标记已看/重置进度、查看所在目录、详情；长按先轻触觉再弹出，菜单从触点或卡片锚定（`DropdownMenu`），并支持键盘 Menu 键/右键。 [用户: 长按菜单][Nudge: 9 Affordance][Android: 上下文菜单][代码: FolderScreen.kt:462-637；HomeScreen.kt:466-532]
- **I-117** [P2] 媒体详情底部弹层：标题、相对路径、类型、时长、文件大小、导入时间、当前进度，提供“播放/从头播放/打开所在目录/重置进度”操作。 [Nudge: 6 Clarity][用户: 渐进式披露]
- **I-118** [P2] 目录页 SectionHeader 吸顶（文件夹/媒体分组）以在长列表中保持分组上下文；保持 12dp 组间距与不遮挡滚动内容的过渡。 [Nudge: 5 Proportion][Android: sticky header 可核对 Compose 1.7 API]
- **I-119** [P2] 目录页支持“回到顶部”：双击/点击顶栏标题或键盘 Home 键滚动回顶部（长列表快速定位），列表很长时显示轻量滚动位置提示。 [Nudge: 11 Efficiency][Android: 导航惯例]
- **I-120** [P1] 导入页已选汇总可展开为“已选文件夹托盘”：列出所选路径/数量，支持单项移除与“清空选择”，解决选多个后无法复核的问题。 [Nudge: 11 Efficiency][Nudge: 9 Affordance][代码: ImportScreen.kt:445-492]
- **I-121** [P1] 媒体库搜索体验：顶栏搜索入口（或命令面板内），输入 200ms 防抖，结果高亮匹配片段、按文件夹分组、显示类型/时长/进度，可清除关键词并记住最近搜索。 [用户: 信息觅食][Nudge: 11 Efficiency]
- **I-122** [P1] 导航深链化：注册 `oneframe://player/{mediaId}`、`oneframe://folder/{folderId}?path=`、`oneframe://settings` 意图过滤器与 NavHost 路由映射，供快捷方式、通知、未来小组件与测试复用。 [Android: App Links/Deep Link][Nudge: 14 Universal]
- **I-123** [P2] 空媒体库/扫描为空时补充“支持哪些格式、媒体文件可放在哪些系统目录”的可展开说明，保持唯一主按钮“导入文件夹”不变，避免说明挤压主操作。 [Nudge: 4 Communication][Nudge: 16 Responsibility]

---

### 7. 视觉感知与注意力

#### 7.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 变化盲视 | 部分落地 | 主题切换原地换肤 + 选中描边；控制层淡入淡出；状态变化多为瞬时且部分仅靠颜色；浅色主题激活态 accent 与文字同色。 |
| 无意视盲 | 已落地 | 关键反馈使用 HUD/状态行/角标；但画面比例、锁定、临时 2x 等状态缺少持续可见编码。 |
| 注意力捕获 | 部分落地 | 无闪烁弹窗；但 `UpdatePromptHost` 位于 MainActivity 最外层（`MainActivity.kt:72-75`），播放/导入中下载完成也会弹出 `AlertDialog` 打断。 |
| 凸显效应 | 部分落地 | 单一强调色、唯一实色主按钮已做；**浅色主题播放器主播放键图标取 `appColors.background`（近白）落在白圆上、次级圆钮浅底白图标、亮主题 accent 用于黑遮罩/HUD，对比度不足**（`PlayerControls.kt:270-282,173-236,433-473`）。 |
| 图底关系 | 部分落地 | 四级表面色阶 + 发丝描边；视频覆盖层写死 `Color.White` 与高不透明度黑；**音频页复用同一套白色文字/白色进度条/白色图标，在浅色主题 `appColors.background` 上不可读**（`PlayerControls.kt:101-168,359-391`；`PlayerSeekBar.kt:125-171`；`PlayerAudioLayout.kt`）。 |
| 视觉重量 | 已落地 | 主实色/次描边，标题与正文层级分明；浅色主题“激活 accent”与主文字同色，需辅以字重/形状。 |
| 视觉节奏 | 部分落地 | 4dp 网格与语义间距；仍散落字面量（如 `SettingsScreen.kt:262-263` 的 `RoundedCornerShape(6.dp)`、`PlayerSeekBar.kt:128` 的 `28.dp`、`8.dp`）。 |
| 感知均匀性 | 部分落地 | 8 套主题经对比度单测；未用 OKLCH/APCA 校验，覆盖层配对未纳入门禁。 |
| 格式塔原则 | 已落地 | 语义间距成组、卡片内边距与分组容器统一、操作组件统一；导入页多类卡片需持续保持一致。 |
| 孤立效应 | 已落地 | 一屏一个强调焦点、选中项实色/描边；播放器 HUD 与底栏激活 accent 同时出现时缺乏避让。 |
| 旗帜盲区 | 已落地 | 无广告横幅；提示使用 Snackbar/HUD；需保证提示与系统手势区/底部栏避让。 |

#### 7.2 用户概念深化/补齐条目

- **I-124** [P1] 选中/激活状态切换加 120–160ms 颜色与透明度过渡（主题卡选中框、ChoiceChip 选中、定时生效图标、倍速/音量工具键激活），状态数据在点击时立即变化，动画只负责呈现；减弱动态效果时即时切换。 [用户: 变化盲视][ReviewAnim: 状态指示][代码: ChoiceChip.kt；SettingsScreen.kt:245-256；PlayerControls.kt:374-390]
- **I-125** [P1] 持续状态可视化补齐：画面比例（非 FIT 时）、手势锁定、临时 2x、软件增益、后台播放等状态在控制栏/顶栏有图标或徽标常驻，HUD 消失后仍可判断当前模式。 [用户: 无意视盲][用户: 模式错误][Nudge: 9 Affordance]
- **I-126** [P0] 非关键提示避让播放与导入：`UpdatePromptHost` 在播放页/导入提交中不弹模态框（改为不打断的 Snackbar 或延后到回到首页且非播放时）；应用在后台时不弹窗；避免打断沉浸播放与任务流。 [用户: 注意力捕获][Nudge: 12 Restraint][代码: MainActivity.kt:72-75；UpdatePrompt.kt:60-98]
- **I-127** [P0] 修复浅色主题播放器主控件对比度：72dp 主播放键在白色圆底上固定使用深墨色图标（不再取主题 `background`，暗色主题同色也保持明确对比）；视频次级圆钮在浅色主题改为深色半透明底 + 白色图标或浅色主题专用覆盖层 token；HUD/长按条 accent 在浅色主题改用高亮覆盖层强调色。 [用户: 凸显效应][设计系统: §2.2 播放器覆盖层例外][代码: PlayerControls.kt:173-236,270-282,391,433-473,486-497]
- **I-128** [P0] 修复音频页在浅色主题的图底关系：音频页文字/图标/进度条改用主题语义色（`textPrimary`/`textSecondary`/`outline`/`surfaceHigh`/`accent`），进度条轨道与滑块颜色参数化；仅视频覆盖层继续使用 `Color.White`/黑色遮罩。 [用户: 图底关系][设计系统: §6.6 音频页跟随主题][代码: PlayerControls.kt:101-168,359-391；PlayerSeekBar.kt:125-171；PlayerAudioLayout.kt:64-151]
- **I-129** [P1] 激活态不只靠颜色：倍速/音量/定时/画面工具键在激活时同时改变图标填充/字重/小圆点，弱化与 `textPrimary` 同色的浅色 accent 歧义。 [用户: 视觉重量][Nudge: 3 Color][Nudge: 15 Accessibility]
- **I-130** [P2] 清理视觉字面量：`ThemeMiniPreview` 的 `RoundedCornerShape(6.dp)` 等圆角/间距改用 `AppShapes`/`AppSpacing`；建立静态检查（禁止 UI 文件中出现裸 `Color(0x…)`、散落圆角与非常用间距）。 [用户: 视觉节奏][设计系统: §4][代码: SettingsScreen.kt:323,349,358,366,373]
- **I-131** [P2] 用 OKLCH 转色脚本离线校核 8 套主题的明度梯度与饱和度约束，并把“播放器覆盖层配对（黑底/白字/浅深 accent）”“表面/发丝描边”加入 `PaletteContrastTest` 自动断言。 [用户: 感知均匀性][Impeccable: Android 配色][代码: PaletteContrastTest.kt]
- **I-132** [P2] 导入页与设置页卡片变体审计：当前文件夹选择卡、子文件夹分组、直属媒体分组、主题卡、设置卡在圆角/内边距/描边/选中态上统一到同一组件语义，消除“近似但不同”的变体。 [用户: 格式塔原则][Nudge: 8 Order][代码: ImportScreen.kt:376-436,530-608；SettingsScreen.kt:384-398]
- **I-133** [P2] 播放器 HUD 与底部激活态避让：HUD 可见时不同时出现两个强调色焦点；调整 HUD 垂直锚点为安全区内的比例位置，避免小横屏压住中心控制组。 [用户: 孤立效应][Nudge: 12 Restraint][代码: PlayerScreen.kt:725-736；PlayerControls.kt:433-473]
- **I-134** [P1] Snackbar/HUD 避让系统导航栏、底部操作栏与手势条（Scaffold `snackbarHost` + `navigationBarsPadding` 正确组合），验证导入结果 Snackbar 不遮挡底部主按钮或系统手势区。 [用户: 旗帜盲区][Android: Insets][代码: HomeScreen.kt:169-172；ImportScreen.kt:258-268]

#### 7.3 技能与代码审阅新增条目

- **I-135** [P0] 新增播放器覆盖层语义 Token（`mediaScrim`、`mediaOnScrim`、`mediaAccent`、`mediaControlSurface`、`audioSurfaceOn` 等）并在 `Color.kt`/`AppColors` 落地，播放器全部颜色只读 Token；在 8 套主题 × 视频/音频 × 控制层显隐下加对比度测试。 [设计系统: §2.1 语义 Token][Impeccable: Android 色彩角色][代码: Color.kt；PlayerControls.kt；PlayerSeekBar.kt]
- **I-136** [P1] 系统栏图标对比回归：浅色主题音频页系统栏跟随主题，视频页强制白色图标时确保顶部遮罩足以承托；离线快照/自动断言 8 主题 × 明暗。 [用户: 同时对比][Android: edge-to-edge][代码: PlayerScreenEffects.kt:93-140；MainActivity.kt:42-63]
- **I-137** [P2] 缩略图角标可读性：`DurationBadge` 黑 64% 底白字在极亮/极暗封面上的对比 ≥4.5:1，按需提高到 72% 或加 1dp 描边；`PlaybackProgressBar` 在亮画面加暗色底轨。 [Nudge: 15 Accessibility][设计系统: §2.2][代码: MediaBadges.kt]
- **I-138** [P2] 状态层透明度 token 化：hover 8%、focus 12%、press 16%、drag 20%、selected 24% 统一到设计令牌，供 ripple/自定义控件复用，避免各处手调 alpha。 [设计系统: §2 语义 Token][Impeccable: Android 状态层]
- **I-139** [P1] 视频进度条已播段在浅色主题使用深 accent 落在亮画面/黑遮罩上的对比问题：保持 accent 同时加 1dp 白色外描边或采用覆盖层专用高亮 accent，确保轨道相对底轨可辨（≥3:1 非文本对比）。 [Nudge: 15 Accessibility][用户: 凸显效应][代码: PlayerSeekBar.kt:148-170]
- **I-140** [P2] 视频 30% 黑遮罩在 HDR/高亮画面下的控制层可读性真机验证（8 主题 × 亮/暗视频帧），必要时遮罩提高到 40% 或按主题使用 `mediaScrim` 值。 [Impeccable: Android 真机验证][Nudge: 15 Accessibility][代码: PlayerScreen.kt:488-499]

---

### 8. 人体工学

#### 8.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 菲茨定律 | 部分落地 | 主播放键 72dp、步长键 52dp、其余 48dp、弹层大按钮；窄屏/大字号下中心 5 键总宽约 304dp 无换行保护（`PlayerControls.kt:252-298`）。 |
| 导引定律 | 已落地 | 进度条整条可拖、滑块热区贯穿 48dp；弹层滑杆整宽；没有细长窄通道控件。 |
| 无限边缘 | 不适用 | 无桌面指针边缘直达场景；平板/DeX 指针扩展见 §14。 |
| 拇指热区 | 部分落地 | 播放器底部音量/倍速/定时靠下、设置整行可点；顶栏右侧 3–4 个 48dp 图标在竖屏顶部单手难以触及。 |
| 最小触控目标 | 部分落地 | 设计规范 48dp（芯片 44dp）；需自动化断言与间距核查（见 I-012/I-013/I-144）。 |
| 双手非对称分工 | 部分落地 | 横屏与左右半屏分工可用；无左右手交换、无单手顶栏下沉、横屏弹层与拇指区需验证。 |

#### 8.2 用户概念深化/补齐条目

- **I-141** [P1] 窄屏与大字号下中心控制组自适应：宽 320dp 或字号放大导致 5 键溢出时，压缩 52dp 步长键间距/尺寸或改为两行/收进更多，保证 72dp 主播放键仍是最大视觉焦点且不与边缘重叠。 [用户: 菲茨定律][Nudge: 5 Proportion][代码: PlayerControls.kt:252-298]
- **I-142** [P2] 滑块可拖性强化：进度条/弹层滑杆的整个轨道热区均为 48dp 高并响应点击定位，滑块视觉维持 20dp，不要求精确抓小圆点；补点击轨道两端与轨道中段测试。 [用户: 导引定律][Gestures: hit target][代码: PlayerSheets.kt:146-157,327-338；PlayerSeekBar.kt:85-94]
- **I-143** [P1] 单手模式：新增“顶栏操作下沉”设置/切换——把播放器顶栏的低频操作（定时/画面/目录）收进拇指可达的右下角操作弹层或可切换底栏，减少竖屏顶部边缘操作。 [用户: 拇指热区][Nudge: 11 Efficiency][代码: PlayerControls.kt:104-169]
- **I-144** [P1] 触控目标自动化矩阵：对全部可交互节点断言命中区域 ≥48dp（`ChoiceChip` 视觉 44dp 但热区 ≥48dp）、相邻独立动作间距 ≥8dp，覆盖 8 主题与横竖屏。 [用户: 最小触控目标][设计系统: §4.3][Impeccable: Android 触控目标]
- **I-145** [P2] 底部弹层人机工学：限制弹层最大高度在可用高度的约 80% 内、内容过多时内部可滚动，底部操作/确认不落入系统手势条；横屏时倍速/音量/定时弹层可并排或更紧凑。 [用户: 拇指热区][Gestures: sheet][Impeccable: Android]

#### 8.3 技能与代码审阅新增条目

- **I-146** [P1] 横屏/小屏弹层适配：速度为/音量/定时弹层在高度不足时启用 `verticalScroll`，确保“完成/关闭”与最后一项始终可达；导航栏安全区通过 `navigationBarsPadding` 保留。 [Impeccable: Android insets][Nudge: 5 Proportion][代码: PlayerSheets.kt:80-89,268-277,398-407]
- **I-147** [P1] 视频进度条与系统底部手势导航避让：控制栏底部保留导航栏 inset，进度条热区不压手势条；必要时给进度条区域设置有限的 `systemGestureExclusion` 或上移 8dp。 [Android: gesture navigation][Impeccable: Android][代码: PlayerScreen.kt:706-721；PlayerSeekBar.kt]
- **I-148** [P1] 屏幕左右边缘 24dp 作为系统返回手势保护区：横滑 seek 起手位于边缘保护带时不启动画面 seek（或需更长位移），避免在全面屏手势导航下误触发返回。 [Android: back gesture][Gestures: 冲突][代码: PlayerGestures.kt:71-75]
- **I-149** [P2] 大屏/平板横屏播放器控制层限宽居中（如最大 640dp），防止全宽摊开的按钮难以扫视与点击；音频横屏封面与控制组保持合理比例。 [Nudge: 5 Proportion][Impeccable: Android]
- **I-150** [P2] 音频页竖屏单手握持平衡：确保底部进度条与工具行不贴系统手势条，封面/标题/控制整体视觉重心不过度偏上；横屏封面高度不足时继续收缩且不挤压控制。 [Nudge: 5 Proportion][代码: PlayerAudioLayout.kt:88-131]
- **I-151** [P2] 可点击卡片与内部独立按钮（文件夹卡“更多”、Hero 内“播放/下一个”）边缘间距 ≥8dp 且互不嵌套冲突：整卡点击与内部按钮命中区分离，读屏与键盘焦点节点独立。 [用户: 最小触控目标][Nudge: 9 Affordance][代码: HomeScreen.kt:312-440,548-629]

---

### 9. 视觉工艺与字体排版

#### 9.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 光学对齐 | 已落地 | 播放图标视觉居中、时间气泡限位、网格等边；缺 Play/Pause 图标在圆形按钮内的光学微调验证。 |
| 光学居中 | 已落地 | 空态/加载态/播放器控制组居中，时间/百分比等宽；未考虑系统栏/分屏安全区后的内容区中心。 |
| 光学尺寸 | 不适用 | 系统无衬线字体自动渲染，无可变字体光学尺寸需求。 |
| 字形超调 | 不适用 | 系统字体自行处理字形超调。 |
| 基线对齐 | 已落地 | `Row` 垂直居中 + 标题/副标题对齐；不同字号/图标组合需基线验证。 |
| 等宽数字 | 部分落地 | `TextStyle.tabular()` 覆盖播放器时间/进度/倍速/音量；但 `SectionHeader.meta`、`FolderTile.footerText`、`ImportBottomBar` 汇总、目录副标题等动态计数仍为比例数字。 |
| 字偶间距 | 不适用 | 中文 UI 以系统默认排版为主；不单独调中文/西文字偶。 |
| 标点悬挂 | 不适用 | Android 文本布局不提供可移植标点悬挂，交由系统处理。 |
| 同心圆角 | 部分落地 | `AppShapes` 6/10/12/16/24；但嵌套圆角未按 outer = inner + padding 计算，`ThemeMiniPreview` 还手写 6dp/固定圆角。 |
| 超椭圆圆角 | 未做 | 全部为 `RoundedCornerShape`；无 squircle 形状 token。 |
| OKLCH 色空间 | 未做 | 色值手工校核 + WCAG 对比度测试；无感知均匀性/APCA 校验。 |
| 同时对比 | 已落地 | 浅/深分别定义文字层级与 `onAccent`；缺“跟随系统明暗”的浅深配对映射，覆盖层配对未测试。 |
| 孤字抑制 | 部分落地 | 标题 `maxLines` + 省略号；未设置平衡换行/避头尾策略，中文长标题可能孤字。 |

#### 9.2 用户概念深化/补齐条目

- **I-152** [P2] 播放键三角图标在 72dp 圆内做光学居中校准（按字形边界向左/右微调 1–2dp 并截图对比），Play/Pause 切换时不发生视觉跳动。 [用户: 光学对齐][Nudge: 7 Precision][代码: PlayerControls.kt:270-282]
- **I-153** [P2] 空态/加载态/错误态在内容可用区域（扣除系统栏、底部操作栏/弹层）内居中，而不是整屏居中；分屏/横屏/大字号下重新校准。 [用户: 光学居中][Nudge: 7 Precision][代码: EmptyState.kt；PlayerStateViews.kt]
- **I-154** [P2] 图标与文本对齐统一：按钮/芯片/工具键的 leading icon 使用一致的基线/中心对齐参数，字号放大到 2x 时图标不漂移；在 AppButtons/ChoiceChip/PlayerUtilityButton 集中实现。 [用户: 基线对齐][Nudge: 1 Typography][代码: AppButtons.kt；ChoiceChip.kt；PlayerControls.kt:396-430]
- **I-155** [P1] 全量动态数字补 `.tabular()`：`SectionHeader.meta`、`FolderTile` 计数行、`ImportBottomBar` 已选/共 N 个、目录页副标题“共 N 个媒体文件”、首页 SectionHeader 计数、面包屑计数等，防止数字变化时宽度抖动。 [用户: 等宽数字][设计系统: §3][代码: SectionHeader.kt；HomeScreen.kt:261-264,659-665；FolderScreen.kt:132；ImportScreen.kt:467-480]
- **I-156** [P2] 同心圆角规则落地：定义“嵌套圆角 = 外圆角 − 内边距（或明确统一的嵌套策略）”，修正 ThemeCard 预览（外 12dp、padding 12dp、内 6dp）、Hero 内按钮（外 16/内 10）、卡片内缩略图等；形成检查清单与截图对比。 [用户: 同心圆角][Nudge: 7 Precision][代码: SettingsScreen.kt:256-263,311-380；HomeScreen.kt:312-439]
- **I-157** [P2] 超椭圆（连续曲率）圆角实验：为 Hero 卡片/主题迷你预览/音频封面提供可选 squircle Shape Token，先在单页做视觉对比，不全面替换；实现前评估绘制性能与裁剪兼容。 [用户: 超椭圆圆角][Nudge: 7 Precision]
- **I-158** [P2] 离线 OKLCH 校核：编写仅用于测试/工具脚本的 OKLCH 转换，校验 8 套主题明度阶梯、色度上限与文本对比度（含覆盖层配对），输出报告并断言；不采用会引入禁用蓝色系的 Material You 动态取色。 [用户: OKLCH 色空间][设计系统: §1.3 禁止蓝色系][Impeccable: Android 配色]
- **I-159** [P1] “跟随系统明暗”方案：为八套主题建立浅/深配对（默认锌白石墨 ↔ 锌夜石墨；其余主题逐一定义或仅允许单套），新增“跟随系统暗色模式”开关，系统切换时原地换肤并同步系统栏图标。 [用户: 同时对比][设计系统: omitted 跟随系统明暗][代码: AppSettings.kt；MainActivity.kt:54-63]
- **I-160** [P1] 标题/说明文本启用 Compose `LineBreak` 标题/段落策略与平衡换行（可用 API），配合现有 `maxLines`+省略号；在中英文混排、大字号、窄屏（320dp）下测试不出现孤字成行、不截断主操作文案。 [用户: 孤字抑制][Nudge: 1 Typography][设计系统: §3]

#### 9.3 技能与代码审阅新增条目

- **I-161** [P2] 字号体系审计：每屏标题层级 ≤3 档（Nudge 1）；评估 11sp `labelSmall` 在时长角标/范围标签上的可读性，必要时提高到 12sp 或仅保留给极辅助信息；检查是否与系统字体缩放叠加后溢出。 [Nudge: 1 Typography][设计系统: §3][代码: Type.kt:105-114]
- **I-162** [P1] 格式化函数统一：`MediaFormat.kt` 扩展剩余时间、双时间、百分比、增益倍率、队列 “2/8” 等，所有界面通过统一函数 + `.tabular()`，去除页面内联 `String.format`/拼接，保证 Locale 与宽度一致。 [Nudge: 1 Typography][代码: MediaFormat.kt；PlayerSheets.kt:318；PlayerScreen.kt:354-357]
- **I-163** [P2] 截断与完整信息规则：列表/卡片单行省略，详情/弹层/读屏可获取完整标题；为超长英文/无空格文件名与长中文标题写下 `maxLines`/`overflow` 规范并测试极端数据（超长、emoji、连字符、多语言）。 [Nudge: 16 Responsibility][Break-UI 思路]
- **I-164** [P2] 字重与文字样式统一：移除页面内临时 `FontWeight.SemiBold`/颜色覆盖（如 `HomeScreen.kt:147`、`UpdatePrompt.kt:88`），统一走 Typography/TextButton token，避免同一语义不同视觉。 [设计系统: §3 唯一事实源][Nudge: 8 Order]
- **I-165** [P2] 中英混排排版适配：核对行高与垂直居中在英文文件名、数字、中文混排下不跳动；必要时为首行/末行应用 `TextAlign` 与行高补偿；保持系统字体回退。 [Nudge: 1 Typography]
- **I-166** [P1] Material 组件内硬编码文字颜色审计：Checkbox/TextButton/Slider/Switch 等已显式传色（`ImportScreen.kt:564-570`、`PlayerSheets.kt:151-155`、`SettingsScreen.kt:487-495`），检查浅色/深色 8 主题下禁用态与次要色对比，补齐缺失 token。 [Nudge: 3 Color][设计系统: §2.2]

---

### 10. 无障碍与包容性设计

#### 10.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 动态字号 | 部分落地 | 全部使用 `sp`（`Type.kt`）；但存在固定高度卡片/弹层（`HomeScreen.kt:315`、`SettingsScreen.kt:260`、`ImportScreen.kt:445-492`、`PlayerSheets.kt` 非滚动列），大字号可能裁切/溢出。 |
| 情境性能力受限 | 已落地 | 大触控目标、底部操作、横屏、深色主题；可加强户外强光/单手/弱光情境。 |
| 减弱动态效果 | 已落地 | Compose 动画遵循系统动画缩放（`MotionDurationScale`）；无自定义无限装饰动画；需补自定义交互与测试。 |
| 键盘焦点可见 | 部分落地 | 原生 Material 控件默认焦点；自定义 `Box.clickable` 控件无显式焦点环，需键盘/D-pad 实测。 |
| 非纯色编码 | 已落地 | 选中/警告/错误同时有文字/图标/形状；新交互状态需持续遵守并补灰度测试。 |
| 镜像布局 | 部分落地 | `supportsRtl="true"`、仅返回图标 `AutoMirrored`；面包屑/目录/导入的 `ChevronRight` 未镜像（`BreadcrumbBar.kt:86`、`FolderScreen.kt:569`、`ImportScreen.kt:690`）；时间轴与手势方向未定义 RTL 行为。 |

#### 10.2 用户概念深化/补齐条目

- **I-167** [P1] 动态字号回归与修复：在 `font_scale=1.3/2.0` 与显示大小最大下，修复固定高度导致的裁切（ContinueHero 216/176dp → `heightIn(min=…)`、ThemeCard 预览 68dp 保持、PlayerCenterControls 52dp 步长标签、ImportBottomBar、FolderTile 元信息）；弹层支持滚动；补 `adb shell settings put system font_scale` 截图回归。 [用户: 动态字号][Impeccable: Android font_scale][代码: HomeScreen.kt:315；SettingsScreen.kt:260；PlayerControls.kt:206-236]
- **I-168** [P2] 户外强光/夜间弱光情境：亮度 HUD 增加“一键 100% / 恢复系统默认”快捷；高亮度主题（月白）与深色主题在强光/暗光的对比复核；避免纯白大面积在夜间刺眼（默认已有深色主题）。 [用户: 情境性能力受限][Nudge: 15 Accessibility]
- **I-169** [P1] 减弱动态效果专项验证：系统动画缩放设为 0/0.5 时，路由转场、控制层淡入、HUD、缩略图淡入、未来共享元素/按压缩放/列表动画均走即时或仅透明度方案；确保状态反馈不完全消失；补 Compose `MotionDurationScale` 测试与真机回归。 [用户: 减弱动态效果][ReviewAnim: 8 Accessibility][Android: Remove animations]
- **I-170** [P1] 键盘焦点可见规范：为自定义可点控件加 `onFocusChanged` 焦点环（2dp，视频覆盖层用白色/音频与页面用 accent，内缩 2dp 避免裁切），仅在焦点来自键盘/D-pad 时显示；Tab/D-pad 实测对比度 ≥3:1。 [用户: 键盘焦点可见][Impeccable: Android][代码: PlayerControls.kt:173-236；PlayerSheets.kt:214-257,449-488；ChoiceChip.kt]
- **I-171** [P2] 灰度与色觉缺陷审计：8 套主题截图去色后确认选中/激活/警告/错误/进度仍可区分（勾选图标、字重、形状、文案）；补非颜色编码检查表，防止未来筛选 Chip/队列项回归。 [用户: 非纯色编码][Nudge: 15 Accessibility][设计系统: §1.3]
- **I-172** [P1] RTL 完整适配：所有方向性图标改 `Icons.AutoMirrored`（ChevronRight/返回/未来前进箭头）；明确时间轴保持物理左→右、横滑 seek 物理方向不变，但亮度/音量半屏与列表/面包屑/弹层布局随 RTL 镜像；用 `ar` 伪本地化或布局方向覆盖测试截图。 [用户: 镜像布局][Android: RTL][代码: BreadcrumbBar.kt:86；FolderScreen.kt:569；ImportScreen.kt:690；PlayerSeekBar.kt:158-195]

#### 10.3 技能与代码审阅新增条目

- **I-173** [P1] TalkBack 实时播报：为 HUD（快退/快进/音量/亮度/倍速/定时/续播）设置 `liveRegion = Polite` 或发送 `TYPE_ANNOUNCEMENT` 无障碍事件，确保视觉反馈同时可听见、且不重复刷屏。 [用户: 无障碍语义动作][Android: AccessibilityEvent][代码: PlayerScreen.kt:725-736,167-170]
- **I-174** [P0] `PlayerSeekBar` 无障碍动作：添加“快进 10 秒/快退 10 秒/增大/减小进度”自定义动作或 `setProgress` action、设置 `stateDescription = "01:32 / 02:00（77%）"`，支持 TalkBack 手势步进；补语义 UI 测试。 [用户: TalkBack 进度调节语义][Android: semantics][代码: PlayerSeekBar.kt:90-93]
- **I-175** [P0] 播放画面手势层可访问性：为 `PlayerGestureLayer` 增加语义 onClick“显示/隐藏播放控制”，并在 TalkBack/触摸探索开启时不让控制层自动隐藏（否则读屏用户无法发现如何重新唤出）。 [Android: TalkBack][用户: 焦点管理][代码: PlayerGestureLayer；PlayerScreenEffects.kt:163-208]
- **I-176** [P0] 亮度控制按钮替代：为左半屏竖向亮度手势提供可聚焦的按钮/滑杆入口（放入“更多/显示”底部弹层或顶栏），显示当前百分比并可恢复默认，与手势写同一亮度状态。 [用户: 无障碍语义动作][Nudge: 16 Responsibility][代码: PlayerScreen.kt:567-604]
- **I-177** [P1] 全手势能力替代入口清单：双击快进/快退↔中心步长按钮、长按 2x↔倍速弹层、横滑 seek↔进度条、竖滑音量↔音量弹层、竖滑亮度↔新增亮度滑杆、点击显隐控制↔返回/更多菜单；逐项验证无“只能手势”功能。 [Android: 无障碍][Nudge: 14 Universal]
- **I-178** [P1] 媒体卡片 TalkBack 语义：合并为单一可点节点，`contentDescription` 包含标题、类型、时长、进度（如“已看 01:32，共 02:00”），`onClickLabel` 为“播放/继续播放”，并暴露自定义动作（从头播放、标记已看、详情）。 [Android: TalkBack][Nudge: 15 Accessibility][代码: FolderScreen.kt:462-637；HomeScreen.kt:291-532]
- **I-179** [P1] 导入页读屏体验：扫描中/选中汇总/错误信息使用 polite liveRegion；Checkbox 与“进入文件夹”分别有清晰语义标签（如“勾选文件夹 X 以导入”与“进入文件夹 X”），避免两个动作被读成同一项。 [Android: 语义][Nudge: 15][代码: ImportScreen.kt:610-697]
- **I-180** [P1] 高对比度文字/颜色校正/强制深色适配：测试 Android 高对比度文字与色彩校正模式，确保自定义 `appColors` Token、发丝描边、禁用态与媒体覆盖层仍可辨；必要时在高对比度下提升 `borderSubtle`/次要文字对比。 [Android: 无障碍][Impeccable: Android]
- **I-181** [P1] 控件角色与状态语义：统一检查 `Role.Switch`/`Role.RadioButton`/`Role.Button` 与 `stateDescription`（已选中/已开启、第 x 项共 y 项），对自定义 `selectable`/`toggleable` 组件补语义测试。 [Android: 语义][代码: SettingsScreen.kt:454-498；ChoiceChip.kt:45-56；PlayerSheets.kt:448-488]
- **I-182** [P2] 字幕无障碍规划（未来字幕功能）：支持系统 Captioning 样式/字号、开关字幕的可达入口与快捷键、醒目对比；在播放器更多菜单与设置中均可控。 [Android: 无障碍][docs/feature-ledger 待办]
- **I-183** [P2] 焦点顺序与 Switch Access：定义每屏焦点顺序（顶栏→内容→底部操作），导入底部栏出现时焦点不被列表吞掉；用 Tab/D-pad/Switch Access 走查并写测试。 [Android: Switch Access][Nudge: 11 Efficiency]
- **I-184** [P2] 无障碍质量门禁：把 48dp 命中区、语义动作、liveRegion、焦点归还、大字号、RTL、减弱动态、对比度纳入统一仪器测试/CI，与设计系统验收清单同步。 [Android: 测试][shackles_constitution: 镣铐宪法][设计系统: §9.1]

---

### 11. AI 交互设计

#### 11.1 用户概念审计

| 概念 | 状态 | 说明 |
|---|---|---|
| 混合主动性 | 不适用 | 本 App 为本地媒体播放器，当前无 AI 功能（`docs/interaction-design.md:169`）。 |
| 可调节自主性 | 不适用 | 无 AI 自动化/推荐。 |
| 信任校准 | 不适用 | 无 AI 输出。 |
| 人在回路 | 不适用 | 无 AI 决策链。 |
| 幽灵文本 | 不适用 | 无文本生成输入。 |
| 差异审阅 | 不适用 | 无 AI 生成内容修改。 |
| 上下文显性化 | 不适用 | 无 AI 上下文。 |
| 生成式界面 | 不适用 | 无生成式 UI。 |

#### 11.2 预留治理条目（仅在引入 AI 时触发）

- **I-185** [P2/远期] 若未来引入本地 AI（字幕生成/智能分类/推荐）：默认离线本地推理、显式开关、不上传媒体与文件名，可完全关闭且不影响基础播放与本地库。 [用户: AI 交互设计][Nudge: 12 Restraint][Android: 隐私]
- **I-186** [P2/远期] 若未来引入 AI 推荐/整理：标注 AI 来源与可解释原因，提供纠正/撤销与关闭入口，不自动播放、不静默改变默认排序，信任校准与人在回路可验证。 [用户: 混合主动性/信任校准/人在回路][Nudge: 16 Responsibility]

---

### 12. 容错与反馈设计

#### 12.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 撤销优于确认 | 部分落地 | 设置项即时可逆；移除导入文件夹保留确认弹窗并说明原文件不删（`HomeScreen.kt:120-156`）；无统一 Snackbar 撤销机制，删除后无法恢复进度。 |
| 刻意摩擦 | 已落地 | 移除文件夹 AlertDialog 说明影响、首次安装未知来源需系统授权；缺对批量不可逆操作的按住确认模式。 |
| 宽容输入 | 不适用 | 当前无自由文本输入；未来搜索输入宽容在 I-121/I-113 中规划。 |
| 早奖励晚惩罚 | 不适用 | 当前无表单校验场景（导入只有选择与系统权限）。 |
| 打扰梯度 | 已落地 | HUD → Snackbar → 底部弹层 → AlertDialog 分级；更新弹窗在播放中仍为模态框，Snackbar/HUD 需避让元素（见 I-126/I-134）。 |
| 防呆设计 | 已落地 | 导入防重复提交、长按倍速不写记忆、删除只移媒体库条目；新增手势锁/重置确认等待补齐。 |

#### 12.2 用户概念深化/补齐条目

- **I-187** [P1] 建立统一 Snackbar 撤销基础设施：支持 action 文案、5s 可操作时长、可排队/替换、读屏实时播报、避让底部栏与手势条；可逆操作优先用“立即执行 + 撤销”。 [用户: 撤销优于确认][Android: Snackbar][Nudge: 16 Responsibility]
- **I-188** [P1] 移除导入文件夹提供撤销：确认后先乐观移除并保留数据库快照/延迟提交，Snackbar“已移除 · 撤销”5s 内可完整恢复文件夹与播放进度；超时提交删除（与现有确认弹窗按影响二选一或并存）。 [用户: 撤销优于确认][用户: 明确可逆性][代码: HomeScreen.kt:120-156；HomeViewModel.kt]
- **I-189** [P1] 可逆操作清单化：清空最近播放、重置单条播放进度、标记已看/未看、移除缓存均提供撤销 Snackbar；仅不可逆的“重置全部进度/清空全部数据”保留确认或按住确认。 [用户: 撤销优于确认][Nudge: 12 Restraint]
- **I-190** [P1] 刻意摩擦用于批量不可逆操作：为“重置全部播放进度/清空全部最近播放”设计 2s 线性按住确认（进度填充线性表达时间，提前松手 200ms ease-out 回弹；减弱动态效果用静态进度条+倒计时文案替代），普通单条删除不增加摩擦。 [用户: 刻意摩擦][Emil: Hold-to-delete][Gestures: hold asymmetric]
- **I-191** [P1] 打扰梯度落地与测试：瞬时 HUD（手势/调节）→ Snackbar（导入完成/撤销）→ 底部弹层（选择）→ AlertDialog（不可逆/更新）；更新弹窗在播放中降级为不打断提示（I-126），导入错误用底部栏内联而非弹窗（I-195）。 [用户: 打扰梯度][Nudge: 12 Restraint]
- **I-192** [P2] 防呆补齐：手势锁（I-224）、重置单条进度确认/撤销（I-189）、批量清空按住确认（I-190）、导入未选/导入中禁用保持；补按钮禁用态与误触回归测试。 [用户: 防呆设计][Nudge: 16 Responsibility]

#### 12.3 技能与代码审阅新增条目

- **I-193** [P1] 通知权限请求时机与说明：不要首次进入播放页即无条件弹系统权限；在用户开启“息屏/后台继续播放”或首次将进入后台播放时解释用途再请求，拒绝后在设置卡显示状态与“去开启”入口。 [Android: 通知权限][Nudge: 12 Restraint][代码: PlayerScreenEffects.kt:42-55]
- **I-194** [P1] 权限拒绝完整恢复：从系统设置返回后同时刷新 `permanentlyDenied`（当前只刷新 `hasPermission`/`limitedAccess`）；Android 14 部分授权提供“重新选择媒体”系统入口，而不仅是“去设置”。 [用户: 容错与反馈][Android: READ_MEDIA_VISUAL_USER_SELECTED][代码: ImportScreen.kt:98-129,167-219]
- **I-195** [P1] 导入失败内联错误与重试：底部错误文案配“重试”按钮、选择变更时清除旧错误、错误通过 polite liveRegion 播报；失败保留已选文件夹与滚动位置。 [Nudge: 16 Responsibility][Android: 语义][代码: ImportScreen.kt:459-466；ImportViewModel.kt:145-148]
- **I-196** [P2] 媒体库刷新结果反馈：刷新后 Snackbar/状态提示“已移除 N 个失效条目、更新 M 个缩略图”，无变化则静默或极轻提示；带进度的移除可撤销（复用 I-188）。 [Nudge: 9 Affordance][用户: 过期重验证]
- **I-197** [P1] 设置项反馈克制：立即生效不弹 Toast/不阻塞；主题切换/关键开关给可选轻触觉确认（可关闭）；存储失败时给可读错误与重试，不吞异常。 [Nudge: 12 Restraint][设计系统: 冷静技术][代码: AppSettingsRepository.kt:70-88]
- **I-198** [P2] 播放错误后的前进路径：错误遮罩除“重试/返回”外提供“播放下一个（存在时）”；可选“遇到坏文件自动跳过”开关（默认关闭，跳过后 HUD 说明）。 [Nudge: 16 Responsibility][用户: 容错与反馈][代码: PlayerStateViews.kt:118-166]
- **I-199** [P2] 缩略图失败/文件失效状态：加载失败保留类型占位并可重试；刷新扫描时在媒体卡/详情标出“文件已失效”，不静默显示空占位。 [Nudge: 16 Responsibility][代码: MediaThumbnail.kt]
- **I-200** [P2] 用户可见错误中文化：`ImportViewModel` 的扫描/导入错误不再直接拼接 `error.message`（可能英文/技术栈信息），统一映射为中文原因与下一步动作。 [Nudge: 4 Communication][代码: ImportViewModel.kt:98-103,141-147]

---

### 13. 设计系统与行为伦理

#### 13.1 用户概念审计

| 概念 | 状态 | 现状与代码依据 |
|---|---|---|
| 语义设计令牌 | 已落地 | `AppColors` + `isLight` + `borderSubtle`、Material `ColorScheme`、`AppSpacing`/`AppShapes`；缺 Motion/Haptics/播放器覆盖层 Token，仍有裸字面量（`SettingsScreen.kt:323`、`PlayerSeekBar.kt:128`）。 |
| 容器查询 | 不适用 | Compose 无 CSS 容器查询；当前用 `LocalConfiguration.screenWidthDp` 计算列数（`ScreenLayoutPolicy.kt:19-20`），未引入 WindowSizeClass。 |
| 无头组件 | 已落地 | `ui/components` 封装交互与语义、样式由 `appColors`/`AppShapes` 控制；部分组件内部直连全局状态（`LocalHapticFeedback`/`LocalThumbnailStore`），可测性可增强。 |
| 峰终定律 | 已落地 | 导入完成 Snackbar 汇总、播完弹层下一集/重播、友好空态与加载态；可增加导入完成触觉确认与结果定位。 |
| 冷静技术 | 已落地 | 无广告、无自动播放诱导、无无限循环、无强制登录；自动更新检查无开关，通知权限自动请求需克制。 |
| 暗黑模式反模式 | 部分落地 | 无虚假紧迫/诱导点击/隐藏取消；但更新弹窗“稍后”状态不持久化（`UpdateManager.kt:217-219`），重启后可能再次弹出形成纠缠。 |

#### 13.2 用户概念深化/补齐条目

- **I-201** [P1] 令牌门禁：`PaletteContrastTest` 扩展为令牌完整性 + 对比度 + 覆盖层配对测试；新增 Motion/Haptics/覆盖层/状态层常量后，用静态检查确保页面不绕过 Token。 [用户: 语义设计令牌][设计系统: §2.2][代码: PaletteContrastTest.kt]
- **I-202** [P1] Compose 自适应替代容器查询：引入 WindowSizeClass/`BoxWithConstraints` 驱动网格列数、播放器布局、双栏与弹层最大高度；`ScreenLayoutPolicy` 接收窗口尺寸类而非只读屏幕宽度。 [用户: 容器查询][Impeccable: Android][Android: WindowSizeClass 需在 gradle 增加 material3-window-size-class 或自建尺寸类]
- **I-203** [P2] 组件可测化与无头化：交互组件通过参数接收状态与回调（如 `PlayerSeekBar` 可注入 haptic/semantics、`AppPrimaryButton` 完整覆盖 default/loading/disabled/pressed），减少组件内直连全局而难以单测/复用。 [用户: 无头组件][Android: 组件测试][代码: PlayerSeekBar.kt:79-82；AppButtons.kt]
- **I-204** [P1] 峰终体验打磨：导入成功加一次触觉确认与新增文件夹定位高亮（I-040），播放结束/错误终态保持主行动明确与语气一致；首次空态→导入→返回首页的转场保持顺畅，不加入阻塞式欢迎页。 [用户: 峰终定律][Nudge: 16 Responsibility]
- **I-205** [P1] 自动更新“冷静”设置：新增“自动检查更新”开关（默认保持现状）与“仅 Wi‑Fi 下载”说明；关闭后只在设置页手动检查；检查失败不反复打扰。 [用户: 冷静技术][Nudge: 12 Restraint][代码: UpdateScheduler；UpdateManager]
- **I-206** [P1] 更新提示去纠缠：`promptDismissed` 按版本持久化，“稍后”后本次/本版本不再自动模态弹出（设置页仍可手动更新），增加“跳过此版本”；避免每次重启/回到前台重复弹窗与隐藏取消入口。 [用户: 暗黑模式反模式][Nudge: 12 Restraint][代码: UpdateManager.kt:155-168,217-219；UpdatePrompt.kt:60-98]

#### 13.3 技能与代码审阅新增条目

- **I-207** [P1] 自适应布局体系：用 WindowSizeClass 划分 compact/medium/expanded，落实手机单列、平板双栏（目录列表-详情）、展开宽度导航轨，替换仅按屏宽算列数的零散规则；补窗口尺寸测试。 [Impeccable: Android 导航与布局][Nudge: 14 Universal]
- **I-208** [P1] 设置页信息架构与默认值管理：分区为外观 / 播放 / 手势与触觉 / 屏幕与后台 / 通知 / 软件更新 / 关于；新增“恢复默认设置”（确认后不影响媒体库与进度）与可选设置搜索。 [Nudge: 11 Efficiency][用户: 手势参数可调][代码: SettingsScreen.kt]
- **I-209** [P1] 文档双相闭环：每个交互条目落地后同步更新 `docs/design-system.md`（参数头/§7）、`docs/interaction-design.md` 状态、`docs/feature-ledger.md`、本清单勾选与相关 L2/L3 头，禁止只改代码不更文档。 [GEB: FATAL-001/SEVERE-001][设计系统: 唯一事实源]
- **I-210** [P1] 交互测试门禁统一收口：手势取消/连点/竞态、磁吸滞回、播放器对比度、无障碍语义、大字号、RTL、减弱动态、状态恢复全部落为单测/Compose UI 测试/截图测试并接入统一 CI 入口；清理失效/冗余规则与 disable/skip。 [shackles_constitution: 镣铐宪法][用户: 测试覆盖]
- **I-211** [P2] 关键主题截图回归：8 主题 ×（设置页、视频播放控制层、音频播放页、首页、空态、导入选中态）建立基准截图，覆盖系统栏与覆盖层，防止主题与布局回归。 [Impeccable: Android 截图][设计系统: §9.1]
- **I-212** [P2] 交付交互状态矩阵文档：每个控件列出默认/按压/焦点/禁用/加载/选中/错误 × 触屏/键盘/鼠标/TalkBack 的状态与 Token，作为设计与测试共同清单。 [Nudge: 9 Affordance][设计系统: §5]
- **I-213** [P2] Token 静态检查：禁止 UI 文件裸色值/裸时长曲线/裸圆角间距（媒体覆盖层通过 Token 封装），豁免需显式注释并集中登记；避免设计系统与代码漂移。 [设计系统: §1.1-6][shackles_constitution]
- **I-214** [P2] 性能预算与真机基线：将启动首帧、页面切换、长列表滚动、手势跟手、120Hz 掉帧率纳入 Macrobenchmark/手工基线表，版本发布前核对。 [Impeccable: Android 真机验证][用户: 帧间隔稳定性]

---

### 14. 用户清单之外的新交互概念

- **I-215** [P1] 启用 Android 预测性返回：`AndroidManifest` 增加 `android:enableOnBackInvokedCallback="true"`，核对 Navigation Compose 2.8.x 返回预览与 `ModalBottomSheet`/`AlertDialog` 的预测性返回动画，并在 API 34/35 模拟器实测。 [Android: Predictive Back][用户: 预测性返回手势][AndroidManifest.xml:22-30]
- **I-216** [P1] 目录/导入页层内返回接预测性返回：用 `PredictiveBackHandler`（或把路径层级做成导航回退栈）替代普通 `BackHandler`，让子目录返回父级的手势有预览并支持中途取消，同时保持滚动位置恢复。 [Android: Predictive Back][代码: FolderScreen.kt:93-95；ImportScreen.kt:131-133]
- **I-217** [P1] 播放器返回键优先级：视频控制层可见时，返回先收起控制层/退出沉浸（不退出播放页），再次返回才退出；与预测性返回/底部弹层打开时的优先顺序统一并测试。 [Android: 返回惯例][Nudge: 14 Universal]
- **I-218** [P1] 音频焦点策略显式化：ExoPlayer 已通过 `setAudioAttributes(..., true)` 开启自动焦点管理（`PlaybackEngine.kt:46-51`），补充来电/其他应用临时打断时的暂停-恢复与 duck 行为验证、状态恢复 HUD（“因其他音频暂停”）与蓝牙/耳机焦点切换测试。 [Android: AudioFocus][用户: 打断与恢复][代码: PlaybackEngine.kt:46-51]
- **I-219** [P0] 耳机拔出/蓝牙断开自动暂停：启用 ExoPlayer `setHandleAudioBecomingNoisy(true)` 或监听 `ACTION_AUDIO_BECOMING_NOISY`，自动暂停并显示 HUD，恢复需用户明确播放（防止外放尴尬）。 [用户: 容错与反馈][Android: ACTION_AUDIO_BECOMING_NOISY][docs/interaction-design 值得补充 #2]
- **I-220** [P1] 升级 MediaSession/MediaSessionService：获得锁屏进度条、通知栏拖动/上一首/下一首、耳机按键、系统媒体中心与 Android 13 媒体卡片，替代当前自定义通知 `PlaybackService`（仅播放/暂停/停止）。 [Android: Media3 MediaSessionService][docs/architecture 后续演进][代码: PlaybackService.kt]
- **I-221** [P1] 后台播放返回应用时的“正在播放”入口：若用户从后台/多任务回到应用而播放仍在继续，首页顶部显示迷你播放条（标题、进度、播放/暂停、点击回播放页、关闭停止），避免找不到正在播放的媒体。 [Android: 后台播放][Nudge: 11 Efficiency]
- **I-222** [P1] 视频画中画（Picture-in-Picture）：视频播放时 Home/上滑自动进入 PiP 或提供按钮，PiP 内支持播放/暂停/关闭与宽高比设置，点击恢复回到播放页且状态连续；API 26+ 设置 `PictureInPictureParams` 与 `onUserLeaveHint`。 [Android: PiP][用户: 离开应用继续看]
- **I-223** [P1] 播放器旋转锁定：提供“自动旋转/锁定横屏/锁定竖屏”切换（`requestedOrientation`），离开播放页恢复跟随系统；横屏时避免提供“锁定横屏”造成无法转回的迷惑，用状态提示。 [Android: 旋转][docs/feature-ledger 待办][代码: MainActivity.kt；ScreenLayoutPolicy.kt]
- **I-224** [P1] 手势与控制锁定：播放器增加“锁定”按钮（更多菜单或长按播放键），锁定后屏蔽画面单击/双击/滑动/拖动与系统边缘手势冲突，仅保留锁图标；解锁需长按/双击并显示解锁提示与常驻徽标。 [Nudge: 9 Affordance][find-anim: 反馈缺口][用户: 防误触]
- **I-225** [P2] 视频双指缩放与平移：在铺满/裁剪模式支持双指捏合缩放 + 拖动平移，双击或按钮复位；与现有双击 seek/横纵滑动的手势优先级写入规范并避免冲突。 [Gestures: 空间一致性][Android: 视频播放器惯例]
- **I-226** [P1] 拖动进度显示预览帧：拖动进度条/横滑 seek 时在时间气泡上方显示目标位置缩略帧（节流采样 + 内存缓存，失败降级为纯时间）；拖动停止 150ms 后才取帧，避免逐帧解码卡顿。 [Nudge: 6 Clarity][用户: 预览反馈][代码: PlayerSeekBar.kt:173-196]
- **I-227** [P2] 章节/片头标记：若媒体含章节元数据，在进度条绘制章节刻度并在 HUD 显示章节名，支持“跳过片头 N 秒”（本地记忆）；无章节时隐藏不占位。 [Nudge: 6 Clarity][Android: Media3 metadata]
- **I-228** [P1] 播放器硬件键盘快捷键：Space/K 播放暂停、←/→ 快退/快进步长、↑/↓ 音量、+/− 倍速、M 静音、F 画面比例、L 锁定、T 定时、Esc/Back 收起控制层；键盘触发动作不加动画，锁屏/输入法打开时不响应。 [Emil: keyboard no animation][Android: KeyEvent][用户: 快捷键]
- **I-229** [P2] 全局键盘快捷方式与帮助浮层：`?` 打开快捷键说明（非动画或极淡入），S 搜索、Ctrl/Cmd+K 命令面板、数字键切主题/选档；为外接键盘用户提供可发现入口。 [Android: 键盘导航][Nudge: 11 Efficiency]
- **I-230** [P1] 鼠标/触控板/DeX 增强：仅在 `pointer: fine`/有鼠标设备时启用悬停状态层与 `TooltipArea` 图标提示、右键上下文菜单（等同长按菜单）、滚轮调节进度条/滑杆、指针手型；触屏不触发悬停假象。 [Impeccable: Android][ReviewAnim: hover gating][用户: 右键/滚轮]
- **I-231** [P1] D-pad/TV 遥控器焦点漫游：列表/网格/播放器/弹层支持方向键空间导航，进入播放器焦点落在主播放键，返回键优先关闭弹层再逐级返回，焦点移动自动滚动可视区；可评估 Android TV leanback 最低支持清单。 [Android: D-pad/TV][用户: 漫游索引]
- **I-232** [P0] 分屏/多窗口/折叠屏适配：Compose 随窗口尺寸实时重排（目录网格列数、播放器横竖布局、弹层高度上限），折叠/展开不重建 Activity 且不丢播放/输入状态；检测铰链/后置相机区域避让；Android 15/16 大屏多窗口实测。 [Impeccable: Android][Android: 多窗口与折叠屏][AndroidManifest.xml:23-29]
- **I-233** [P2] 平板双栏布局：展开宽度下采用目录列表-详情或导航轨布局，播放器控制层限宽居中；避免直接把手机单列界面拉宽。 [Impeccable: Android 布局][Nudge: 5 Proportion]
- **I-234** [P2] 音量键策略：播放器前台时提供设置项选择音量键调“系统音量（默认）”或“应用内音量（0–200%）”，选择应用内时显示统一 HUD 且不与系统音量弹层叠层；后台/其他页面恢复默认系统行为。 [Android: 音量键][用户: 自然映射]
- **I-235** [P2] 睡眠定时增强：到期前 3–5 秒音量平滑渐隐再暂停（线性渐弱）、定时 HUD/底栏状态行可一键“+15 分钟”，后台时定时状态在通知中可见；保持 `elapsedRealtime` 不准漂移。 [Nudge: 5 Proportion][用户: 反馈梯度][代码: PlayerScreenEffects.kt:267-293]
- **I-236** [P2] 自动连播下一集（可选）：默认可关闭或默认关闭，开启后在播完前 5s 显示可取消倒计时（任何触摸/按键取消），设置与播完弹层一致；不制造自动播放诱导。 [Android: 媒体惯例][用户: 冷静技术]
- **I-237** [P1] 导入扫描可取消与分阶段进度：扫描超过阈值后显示已扫描媒体数/当前目录与“取消”按钮，取消恢复空闲且不破坏已有选择；导入写入阶段同样可显示进度并禁止重复提交。 [Nudge: 11 Efficiency][Android: 协程取消][代码: ImportViewModel.kt:69-107]
- **I-238** [P1] 高音量安全提醒：首次将应用内音量调到 >100%（软件增益）时给出一次非阻塞说明“超过 100% 为软件增益，注意听力与扬声器”，之后仅保留 warning 色标签；HUD/弹层可一键回到 100%。 [Nudge: 13 Responsibility][Android: 听力保护][代码: VolumeGainPolicy.kt；PlayerSheets.kt:285-297]
- **I-239** [P2] 无振动设备/勿扰模式降级：触觉封装检测无 Vibrator 或系统关闭触觉时静默降级，依赖视觉 HUD/状态变化补偿，不重复尝试振动。 [Android: Vibrator.hasVibrator][Nudge: 15 Accessibility]
- **I-240** [P2/远期] 若未来播放列表支持拖拽排序：拖动 1:1 跟手、边缘自动滚动、松手弹簧落位（带速度）、长按激活触觉、取消回滚、并保持拖拽期间不触发点击；按 Gestures/Interrupt 规范实现。 [Gestures: Track/Release][Interrupt: 可中断][用户: 拖拽排序]
- **I-241** [P2/远期] 桌面小组件“继续观看”：展示当前继续观看封面、标题与进度，点击通过深链（I-122）直达播放页；无续播项显示“导入媒体”。 [Android: 桌面小组件][用户: 寻路定位]
- **I-242** [P2/远期] 目录多选模式：长按媒体卡片进入多选（批量标记已看/重置进度），顶栏切换为“已选 N 项/取消/全选”，系统返回退出多选，批量操作可撤销（I-189）。 [Android: 上下文操作模式][Nudge: 11 Efficiency]
- **I-243** [P1] 横屏挖孔/刘海避让：视频播放器顶栏/底栏/中心控件使用 `displayCutout` 安全区 padding（横屏时尤其），避免摄像头挖孔遮挡返回/定时按钮或进度条端点。 [Android: DisplayCutout/WindowInsets][Impeccable: Android edge-to-edge][代码: PlayerControls.kt:104-169；PlayerScreen.kt:706-721]
- **I-244** [P1] 画面比例选择弹层替代循环点击：点击“画面比例”打开单选弹层（适应屏幕/铺满裁剪/拉伸填充，未来原始比例），显示当前选中并即时预览，避免多次点击循环误选；顶栏或 HUD 同时显示当前模式。 [Nudge: 9 Affordance][用户: 模式错误][代码: PlayerScreen.kt:680-685；PlayerScreenEffects.kt:347-352]
- **I-245** [P2] 长按快进/快退按钮连续快进：按住步长按钮进入连续 seek（释放停止并恢复原速/原进度语义），HUD 持续显示目标时间；触觉起始一次，避免逐帧震动；与长按 2x 手势不冲突（按钮在上层）。 [Gestures: 加速与边界][Nudge: 9 Affordance][代码: PlayerControls.kt:206-236]
- **I-246** [P2] 定时图标长按快捷重复：长按定时图标直接重复上一次定时选项（无历史时打开弹层），触发 HUD“定时停止 · 30 分钟”并可点击撤销；点击仍打开定时弹层。 [Nudge: 11 Efficiency][用户: 认知卸载][代码: PlayerControls.kt:146-152]

---

### 附：落地建议顺序（供排期）

1. **先修正确性与对比度 P0**：I-001/I-005（手势延迟与死区）、I-007（取消回滚）、I-014/I-016 关联、I-003/I-068（连点与切集竞态）、I-029（HUD 计时）、I-070（导入虚拟化）、I-126（更新弹窗避让）、I-127/I-128/I-135（播放器浅色对比度）、I-174/I-175/I-176（无障碍动作与亮度替代）、I-215（预测性返回开关）、I-219（拔耳机暂停）、I-232（多窗口/折叠）。
2. **再建立交互基础设施 P1**：I-008（Haptics 封装 + 设置）、I-022（手势自定义设置页）、I-035/I-188/I-187（乐观删除 + 撤销 + Snackbar 基础设施）、I-036（共享元素）、I-052/I-053（状态恢复）、I-058（不中断播放的目录跳转）、I-155（等宽数字补齐）、I-159（跟随系统明暗）、I-220/I-221（MediaSession + 迷你播放器）、I-226（拖动预览帧）。
3. **最后做体验打磨 P1/P2**：动效 Token/精简、长按菜单、搜索/筛选/排序、键盘/鼠标/D-pad 支持、PiP、旋转锁定、手势锁、双指缩放、性能基线。

---

### C 新增交互条目（R2I-001 至 R2I-041）

> 均未出现在 round1 I-001 至 I-246。每条一件事一条，附优先级与依据；代码定位为 v0.3.1 当前文件。

#### C.1 P0（明显可用性/可读性缺陷）

- **R2I-001** [P0] 修复主按钮“加载中 + 禁用”状态：`AppPrimaryButton` 在 `loading=true` 且 `enabled=false` 时底色退到 `surfaceElevated`，而转圈仍用 `onAccent`，浅色主题下近白转圈落在近白底几乎不可见；导入进行中 `ImportBottomBar` 正是这种组合（`enabled = folderCount > 0 && !isImporting`, `loading = isImporting`），应使加载态保持 accent 底或按实际底色选择转圈色，并补加载态对比度测试。[Android: 状态可见][代码: AppButtons.kt:29-70；ImportScreen.kt:483-489]
- **R2I-002** [P0] 修复 HUD 胶囊内 `levelFraction` 进度条填充：在浅色主题下仍使用 `appColors.accent`（近黑）绘制在黑色 78% 胶囊上，音量/亮度调节数值条实际不可见；与 HUD 图标一致在浅色主题使用白色（或覆盖层专用 token），并纳入覆盖层对比度测试。[Nudge: 15 Accessibility][代码: PlayerControls.kt:473-488；Color.kt:23-40]

#### C.2 P1（显著体验提升）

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

#### C.3 P2（打磨与边界）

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
