---
meta:
  mode: 视觉与交互设计规范（唯一事实源）
  stage: verified
  version: 2.42
palette:
  themes: [zinc_light, zinc_dark, paper_cinnabar, ink_gilt, pine_persimmon, moon_bamboo, rose_plum, night_berry, amoled_black]
  default: zinc_light
  accent_rule: 只用于主按钮填充、进度条、选中指示、激活图标；普通文字与普通图标不得使用强调色
  forbidden_hues: [blue, sky, cyan, teal]
typography:
  family: system-sans
  scale: { display: 40, headline: 28, title: 20, body: 15, caption: 12 }
  numerals: tabular
shape:
  radius: [6, 10, 12, 16, 24]
  spacing_grid: 4
  touch_min: 48
motion:
  press_feedback: 0-160ms
  enter: 180-220ms
  exit: 140-200ms
  sheet: follow Material3 ModalBottomSheet
  reduced_motion: follow system animator scale
omitted: []
---

# 设计系统规范（一格 OneFrame）

> 本文件是一格 App 设计的唯一事实源。任何视觉、布局、组件状态或交互调整，先修改本规范，再同步 Compose 代码；代码是规范的渲染产物。

## 0. 设计原则（美为第零原则）

**第零原则 · 美**：美是永远不变的第零原则，设计水准必须保证，追求优雅、现代、简洁、克制、和谐。任何功能与实现不得以「能跑就行」降低视觉与交互品质；冲突时先保美，再保一致，最后才堆功能。

下列四条原则优先于局部样式偏好；新增或调整界面时先按此判断，再落到 token 与共享组件。

1. **用够用的最弱方式分隔**：按「留白 → 分割线 → 底色 → 外框」由轻到重尝试，够用即止。留白用 `Spacing`/`AppSpacing`；分割线用 `HorizontalDivider` + `borderSubtle`；成组底色用 `surfaceElevated`/`surfaceHigh`；外框（`BorderStroke`/`CardBorderWidth`）只留给可单独操作的对象（`AppClickableSurface`、`AppCardClickableContainer`、`ChoiceChip` 与选中态 `SelectionBorderWidth`），静态 `AppCardContainer` 不描边。
2. **让位置承担含义**：同一类信息跨页固定位置——卡片左上 `WatchStatusBadge`、右下 `DurationBadge`、底边 `PlaybackProgressBar`；行尾/卡片操作行固定放 `AppFocusIconButton` 与 `AppDropdownMenu`，不随收藏或状态改变位置。
3. **把零散信息组织成块**：短小、同类、常一起看的信息用 `Row`/`FlowRow` 合成一行或两列块，内联用 `tightGap`/`inlineGap`，块间用 `blockGap` 或 `HorizontalDivider`；长标题、路径与文件名独占一行并配 `TextOverflow.Ellipsis`。
4. **让组件匹配信息的类型**：比例用 `PlaybackProgressBar`/`AppLinearProgress`/`PlayerSeekBar`；可修改状态用 `SwitchRow`/`ChoiceChip`/`RadioButton` 或 `AppDropdownMenu` 选择器；操作按使用频率分主次，高频用 `AppPrimaryButton`/`AppSecondaryButton`，低频与破坏操作收进 `AppDropdownMenu` 并配 `AppAlertDialog`。
5. **克制与降噪**：全页只保留 1 个强调色 + 中性黑白灰；去掉多余装饰、角标、边框和废话文案，信息用留白与层级表达。
6. **直觉交互**：用最少控件完成操作，替用户做好最优默认选择；参数按用户心智而非底层技术定义。
7. **严格对齐**：复用现有设计系统变量；同级标题与容器左对齐，同组操作按钮等宽。
8. **轻量操作**：列表行内次要操作用无边框文字或图标，避免一排排框线按钮。
9. **移动端「一级概览 → 二级操作」**：先展示概览，再进入操作；禁止窄条横向滑动。
10. **友好容错**：瞬时异常用中性状态提示并自动静默恢复，禁止向用户暴露红色技术报错。

## 1. 整体设计与全局规则

界面图标统一使用开源 Lucide（ISC）图标集，通过 `ui/theme/AppIcons.kt` 暴露为 24dp 描边 ImageVector，由主题 tint 着色；不再依赖 Material 图标库。

**画面锚点**：熄灯后的一间小型放映厅，幕布是暖纸或干净的白；播放键是唯一最亮的光。

**视觉语言**：Material 3 负责结构、导航与原生控件语义；shadcn/ui 式的干净组件作为表面语言——圆角卡片（12dp）、1dp 发丝描边、克制的单一强调色、无装饰渐变与无意义阴影。

### 1.1 不可违背的全局规则

1. 界面不出现蓝色、天蓝、青色、青绿等冷蓝色相；强调色由各主题的暖调或中性色承担。
2. 一屏只有一个主操作焦点；视频覆盖层的 72dp 白色主播放键权重最高，音频页主播放键使用主题 `accent` 实底 + `onAccent` 图标。
3. 一级文字与背景对比度 ≥ 7:1，二级/三级文字、强调色、警告与错误色 ≥ 4.5:1；由 `PaletteContrastTest` 自动断言。
4. 全部间距使用 4dp 网格；触控目标最小 48dp（`ChoiceChip` 最小宽高均为 48dp），相邻可点控件间距 ≥ 8dp。
5. 所有时间、时长、进度、倍速、音量百分比与计数启用等宽数字 `TextStyle.tabular()`。
6. 颜色只能通过 `appColors` 语义 Token 与 `MediaOverlayTokens` 读取；媒体画面上的中性黑遮罩与白色文字是唯一例外。固定透明度派生色统一声明在 `Color.kt`（`AppColors` 派生 token 与 `MediaOverlayTokens` 派生函数），界面不得就地调用 `copy(alpha = …)`；唯一白名单为 `AppFocusIndication` 按压/焦点覆盖层动画，由 `DesignSystemGateTest` 断言。
7. 底部弹层统一 `ModalBottomSheet`；确认与破坏性操作才使用 `AlertDialog`；瞬时反馈使用 HUD 或 Snackbar。
8. 手势、动画与分布反馈遵循 `docs/interaction-design.md`；系统 Back、边到边安全区与系统字体缩放必须可用。

### 1.2 冲突取舍顺序（从高到低）

1. **内容可读**：标题、时长、文件名不被遮挡或截断。
2. **无障碍与对比度**：WCAG AA、48dp 触控、语义标签、系统减弱动态效果。
3. **信息层级**：一屏一个主焦点。
4. **品牌气质**：暖纸墨色或干净锌灰、单一强调色、编辑感。
5. **组件复用与成本**：优先扩展既有 `ui/components`。
6. **装饰与动效**：永远最后，删掉不影响理解。

### 1.3 设计禁忌

- 禁止蓝色系强调色与 Tailwind 冷灰底（Slate / Zinc + Blue 组合）。
- 禁止高饱和 400 号强调色大面积铺底或一屏出现六处以上。
- 禁止装饰渐变、渐变文字、玻璃描边；仅媒体图上的黑色可读性遮罩例外。
- 禁止卡片套卡片与无意义圆角框；禁止胶囊标签滥用。
- 禁止裸色值；禁止混用图标风格（功能图标统一 Lucide 描边图标，经 `AppIcons` 与 `AppIconSize` 引用；品牌标记只用选定方案一套）。
- 禁止用 emoji 充当图标；禁止颜色成为唯一状态编码。
- 禁止去掉可见按压反馈、焦点态或减少动画降级。

### 1.4 Token 三层架构

| 层级 | 载体 | 职责 |
|---|---|---|
| Primitive | `ui/theme/Color.kt` 中九套调色板原始色值 | 墨/纸色阶原始色，禁止界面直接引用 |
| Semantic | `AppColors`（background/surface/outline/accent/warning/error/text…）与 `Spacing`/`AppSpacing`/`AppTypography`/`AppShapes` | 表达角色与层级，界面唯一可引用的主题语义 |
| Component | `ComponentTokens`、`AppIconSize`、`MotionDuration/MotionEasing/MotionSpring`、`ControlColors`、`MediaOverlayTokens` | 组件级高度/圆角/图标尺寸/动效/开关配色 |

- 新增视觉常量先判断层级，禁止跳过 semantic/component 直接写魔法数（`DesignSystemGateTest` 门禁颜色与动画/图标尺寸）。
- 调色板变更需通过 `PaletteContrastTest` 全部对比度、色弱与表面 ΔL 断言。

## 2. 色彩系统（`ui/theme/Color.kt`）

九套主题 = 一套完整自建中性色阶（浅色或深色） + 一个强调色。全部主题不含蓝色系；浅色主题走 `lightColorScheme`，深色主题走 `darkColorScheme`。Zinc 浅/深保持中性骨架，全部主题的强调色只用于主按钮填充、进度条、选中指示与激活图标，普通文字与普通图标不得使用强调色；其余七套主题保留各自色相，强调色对比度由 `PaletteContrastTest` 自动断言。

| 主题 | 明暗 | 背景 | 表面 | 抬升表面 | 强调色 | 定位 |
|---|---|---|---|---|---|---|
| 锌白石墨（默认） | 浅色 | `#FAFAFA` | `#FFFFFF` | `#F4F4F5` | `#18181B` | shadcn/ui 中性 Zinc · 近黑主色 · 发丝描边 |
| 锌夜石墨 | 深色 | `#09090B` | `#111113` | `#18181B` | `#FAFAFA` | 深 Zinc · 近白主色 · 低对比描边 |
| 宣纸朱砂 | 浅色 | `#F2EDE2` | `#FAF6EE` | `#EBE4D6` | `#A43320` | 暖纸底 + 墨色文字 + 朱砂 |
| 墨夜鎏金 | 深色 | `#100F0D` | `#191714` | `#23201C` | `#D8A25B` | 暖墨底 + 黄铜 · 影院感 |
| 松烟柿渋 | 深色 | `#101713` | `#17211C` | `#202D26` | `#E98C60` | 松墨绿底 + 柿渋橘 |
| 月白竹青 | 浅色 | `#F1F2EC` | `#F9FAF5` | `#E8EBE2` | `#2F6B53` | 月白底 + 深竹青 |
| 藕粉梅子 | 浅色 | `#F6F1F2` | `#FCF9FA` | `#EEE6E8` | `#8E3B5B` | 灰粉纸底 + 梅子紫红 |
| 夜莓酒红 | 深色 | `#120E10` | `#1B1518` | `#261D21` | `#E08A9C` | 近黑紫底 + 莓果玫瑰 |
| 纯黑 OLED | 深色 | `#000000` | `#0A0A0B` | `#151517` | `#FAFAFA` | 纯黑底 + 高对比浅色强调 · 夜间省电 |

### 2.1 语义 Token

| Token | 用途 |
|---|---|
| `isLight` | 当前主题是否为浅色；驱动 `lightColorScheme`、系统栏图标明暗与窗口底色 |
| `background` | 页面底色 |
| `surface` | 卡片、列表容器、底部弹层基底 |
| `surfaceElevated` | 次级控件底、输入区、弹层内未选项、图标容器 |
| `surfaceHigh` | 轨道底、开关关闭轨道、强按压层 |
| `outline` | 低对比装饰轮廓（不可用于交互控件描边） |
| `controlBorder` | 交互控件描边（次按钮、输入框、开关与拖拽条，对表面 ≥3:1） |
| `borderSubtle` | 卡片、顶栏底部分隔线、缩略图与列表分隔线的 1dp 发丝描边 |
| `accent` | 仅用于主按钮填充、进度条、选中指示与激活图标；普通文字与普通图标不得使用强调色 |
| `onAccent` | 强调色上的文字/图标 |
| `accentContainer` | 选中行/选中卡/标签的强调容器底 |
| `onAccentContainer` | 强调容器上的文字 |
| `warning` | 仅用于非阻塞限制提示（导入受限横幅图标、网络媒体最近/收藏上限提示）；音量 >100% 软件增益改用中性文字与图标 |
| `error` | 仅用于校验错误与危险操作确认（输入框校验、危险确认按钮、危险操作入口与错误状态） |
| `textPrimary` | 标题、正文强调 |
| `textSecondary` | 次要文案、未选选项、元信息 |
| `textTertiary` | 辅助说明、计数、路径、占位 |
| `themePreviewPrimaryLine` / `themePreviewSecondaryLine` | 主题迷你样张主/次线条：分别固定 90% / 80% 透明度的 `textPrimary` / `textSecondary` 派生 token，由 `Color.kt` 提供，界面不得再对调色板直接 `copy(alpha = …)` |
| `MediaOverlayTokens.scrimSoft` / `scrim` / `scrimStrong` / `scrimDense` | 媒体遮罩四档纯黑半透明：40% 轻量整屏弱化、60% 角标与次级圆底、78% 锁定浮层/提示胶囊/终态、88% 全屏锁定与加重遮罩；全部离散遮罩与渐变遮罩色标只引用这四档 |
| `MediaOverlayTokens.overlayTextSoft` / `overlayText` | 媒体遮罩白色半透明前景两档：64% 弱化与次级提示、88% 次级文字/次级图标/强调文字；一级文字使用纯白 `OverlayTextPrimary` |
| `MediaOverlayTokens.scrimColors(stops)` | 固定黑色渐变遮罩色标转换入口（Hero / 顶栏 / 底栏 / 常驻标题遮罩共用），输出位置→`Color.Black` 半透明色标，色标 alpha 取自四档黑遮罩 |
| `MediaOverlayTokens.disabledOverlayTint(tint)` | 遮罩禁用图标着色：保留着色 RGB，透明度固定为 `overlayTextSoft` 64% |
| `MediaOverlayTokens.emphasizedOverlayText(foreground)` | 遮罩强调文字与步长着色：保留前景 RGB，透明度固定为 `overlayText` 88% |
| `MediaOverlayTokens.scrubThumbHalo(accent)` | 进度条拖动手柄光晕：保留遮罩强调 RGB，透明度固定为 `ScrubThumbHaloAlpha` 24% |
| `MediaOverlayTokens.abLoopHighlight(markerColor)` | A-B 循环区间高亮：保留标记 RGB，透明度固定为 `AbLoopHighlight` 35% |
| `MediaOverlayTokens.HeroScrimStops` | 首页 Hero 四段中性黑遮罩色标（位置→alpha：0→0.78、0.30→0.78、0.60→0.88、1→0.88，取自 `scrimStrong`/`scrimDense`），自顶向下单调加深 |
| `MediaOverlayTokens.TopBarScrimStops` / `BottomBarScrimStops` / `PersistentTitleScrimStops` | 播放器遮罩色标，全部取自四档黑遮罩：顶栏与常驻标题 0.88→0.78→0.60，底栏 0→0.78→0.88→0.88（工具区最低 0.78） |
| `MediaOverlayTokens.OverlayPrimaryBackground` / `OverlayPrimaryContent` | 媒体暗遮罩上的主按钮配色（固定纯白底 + `PlayIconInk` 深墨内容） |
| `MediaOverlayTokens.overlayText` / `PlayIconInk` | 视频透明覆盖层 72dp 主播放键（88% 白底 + 深墨图标） |
| `MediaOverlayTokens.scrim` / `ProgressFill` | 媒体缩略图与常驻进度条（60% 黑底轨 + 固定白填充） |
| `MediaOverlayTokens.SubtitlePreviewBackground` | 字幕实时预览的中灰暖调纯色画面底（`#5E5953`，无渐变）；白色文字约 6.93:1、黄/琥珀约 5.68/4.91:1、绿约 5.16:1（`#FFC8E6C9`），四种文字色均 ≥4.5:1；黑色描边约 3.03:1，白字与黑色描边均可辨，透明底与描边预设可区分 |
| `AppLinearProgress` 默认轨道 | 表面场景使用 `inactiveTrack` + 1dp `inactiveTrackSeparator` 高对比轨道/分隔带；更新下载进度条不得覆写 `trackColor`/`progressColor` |
| `mediaPrimaryButtonColors(onMediaOverlay)` | 播放器 72dp 主播放键三色解析：覆盖层白圆，主题表面 `accent` 底 + `onAccent` 图标 |

### 2.2 对比度与用色规则

- `textPrimary` 对 `background` / `surface` / `surfaceElevated` / `surfaceHigh` ≥ 7:1；`textSecondary`、`textTertiary`、`accent`、`warning`、`error` 对四级表面层（含 `surfaceElevated` / `surfaceHigh`）≥ 4.5:1；`onAccent` / `accent`、`accent` / `accentContainer`、`onAccentContainer` / `accentContainer`、`onError` / `error` ≥ 4.5:1。
- 字幕预览样张：`SubtitlePreviewBackground` 上白 / 黄 / 琥珀 / 绿四种 `SubtitleTextColor` 文字均 ≥4.5:1，黑色描边 ≥3:1；`SubtitleColorSection` 不含青蓝色选项，旧 `cyan` 存储值映射为 `AMBER`。
- 媒体遮罩按真实半透明合成验收：以白、中灰、纯黑缩略图为底，按 `HeroScrimStops` 每段 alpha 合成后，白字、`overlayAccent(darkBackground = true)` 与 `overlayWarning(darkBackground = true)` 均 ≥ 4.5:1；深色主题保留色相并在最坏遮罩合成底上提亮至达标。播放器顶栏/底栏遮罩与常驻标题遮罩（`PlayerControls`、`PlayerScreenLayout`）统一引用 `MediaOverlayTokens.TopBarScrimStops` / `BottomBarScrimStops` / `PersistentTitleScrimStops` 固定色标（alpha 只取自 `scrimSoft`/`scrim`/`scrimStrong`/`scrimDense` 四档），并纳入同一真实合成对比度矩阵验收。
- 强调色只用于：主按钮填充、进度条、选中指示、激活图标。普通文字与普通图标不得使用强调色；Zinc 浅/深保持中性色，其余主题保留各自色相且不引入蓝色系。
- 浅色主题靠 `borderSubtle` 1dp 发丝描边 + 表面色阶分层；深色主题同样保留 1dp `borderSubtle` 描边，维持 shadcn 式的清晰边界。
- 媒体图上的黑遮罩、白色文字与播放器控件属于覆盖层：黑遮罩只取 `scrimSoft`/`scrim`/`scrimStrong`/`scrimDense` 四档，白色前景只取 `overlayTextSoft` 64%、`overlayText` 88% 与纯白 `OverlayTextPrimary` 三档。Hero 主按钮使用 `OverlayPrimaryBackground/Content`（白底深字，边界对遮罩 ≥3:1、文字对比 ≥4.5:1），Hero 圆点使用 `overlayAccent(darkBackground = true)`，进度条使用 `ProgressFill` 白色填充、底轨取 `scrim` 60% 黑；视频覆盖层主播放键为 88% 白 `overlayText` 圆底 + `PlayIconInk`，音频页主播放键使用 `accent` 底 + `onAccent` 图标。
- 焦点环触屏手机固定双色双 2dp 内描边：外圈 `accent` 2dp + 内圈 `onAccent` 2dp；TV/键盘输入启用 `enhancedForTv`：3dp `accent` 外圈 + 2dp `onAccent` 内圈 + 16% `accent` 焦点底色，全部绘制在组件边界内侧避免父级裁剪；焦点环颜色对表面与 accent 实底均 ≥3:1。
- 首页 `NavigationRail`/`NavigationBar` 导航项、所有下拉菜单项（`AppDropdownMenuItem`）、帮助页说明条目与弹窗首个输入控件必须具备统一可见焦点环；`AppDropdownMenuItem` 与帮助页说明条目以共享 `InteractionSource` + `AppFocusIndication` 绘制，禁止裸用 Material3 `DropdownMenuItem`。
- 焦点成功判定禁止使用 `runCatching { requestFocus() }.isSuccess`（`requestFocus` 返回 Unit 恒真）；页面改用 `onFocusChanged`/`FocusState` 实际焦点状态判定，并在失败时重试一次再 `moveFocus(FocusDirection.Next)` 回退；搜索页以 `lastRequestedKey` 记忆首焦点、`LifecycleResume` 无焦点补焦且清空查询与进入/返回共用同一聚焦入口。软件更新卡在离线/检查/下载禁用态保留可聚焦状态行，关于页首屏初始焦点与无焦点补焦目标恒为始终可见的更新卡（不再回退未组合的 GitHub 按钮），更新卡恢复可聚焦后重新请求焦点。
- TV/键盘输入下展开 `AppDropdownMenu` 必须等待一帧聚焦首个可聚焦项（失败重试并 `moveFocus(Next)` 兜底）并保留关闭归还；搜索提交、选择最近搜索与新建标签成功后仅触屏清焦点，TV/键盘保持输入框或聚焦目标项；进入/退出多选时关闭搜索并按 `searchFocused` 归还搜索按钮或内容首项。
- 禁用态图标与文本按钮使用 `textTertiary`（禁止保留 `accent` / `error` 启用色）；按钮保持 48dp 热区与可读标签。
- 系统栏图标在浅色主题为深色、深色主题为浅色；视频播放器内强制白色系统栏图标，离开恢复为当前主题。
- `themes.xml` 的九套主题在 `values-v27` 与 `values-v31` 均有完整覆盖：`windowBackground` 指向 `@color/startup_*`，`windowLightNavigationBar` 按浅深主题设置，`values-v31` 的 `windowSplashScreenBackground` 与窗口底色一致；纯黑 OLED 的启动背景、导航栏与 `colorEdgeEffect` 均为纯黑/深色，不回落到浅色父主题。导航栏图标运行时仍由 `enableEdgeToEdge` 与 `MainActivity` 同步。

## 3. 字体与排版（`ui/theme/Type.kt`）

系统无衬线字体（中文由系统回退）。每个角色字号唯一，标题与正文靠字号与字重同时区分；标题统一 SemiBold，12sp 及以下标签只用 Medium；全部标题字距为 0。

| 样式 | 字号 / 行高 / 字重 | 典型用途 |
|---|---|---|
| displaySmall | 36 / 44sp SemiBold，字距 0 | 大数字（弹层倍速、音量、亮度与统计数值） |
| headlineMedium | 28 / 36sp SemiBold，字距 0 | 大标题（关于页品牌名、首页 Hero 标题） |
| headlineSmall | 24 / 32sp SemiBold，字距 0 | 播放页媒体标题（音频页封面标题） |
| titleLarge | 20 / 28sp SemiBold，字距 0 | 顶栏标题 |
| titleMedium | 17 / 24sp SemiBold | 卡片与列表主标题、设置项标题 |
| titleSmall | 15 / 22sp SemiBold | 次级标题、分组标题 |
| bodyLarge | 16 / 24sp Normal | 长文、弹层正文 |
| bodyMedium | 14 / 21sp Normal | 列表副标题、摘要 |
| bodySmall | 13 / 18sp Normal | 辅助说明、路径、元信息 |
| labelLarge | 14 / 20sp SemiBold | 按钮文字 |
| labelMedium | 12 / 16sp Medium | 角标、芯片、工具按钮文字 |
| labelSmall | 11 / 14sp Medium | 最小标签、时长角标、小计数 |

- `AppTypography` 显式定义上述 12 个在用字体角色且全部使用系统无衬线字体；未被界面引用的 `displayLarge` / `displayMedium` / `headlineLarge` 沿用 Material 3 默认值，不在应用阶梯内。
- 标题层级不超过三档：页面标题 `titleLarge` → 区块/卡片标题 `titleMedium` → 次级标题 `titleSmall`。
- 12sp 及以下的 `labelMedium` / `labelSmall` 只用 Medium，不使用 SemiBold，避免低字号中文笔画粘连。
- 所有时间、时长、进度、倍速、音量百分比与计数使用 `TextStyle.tabular()`（含搜索/历史/收藏结果计数、目录多选总时长、隐藏媒体时长与缓存占用统计）。
- 中英文混排：中文由系统无衬线回退，英文/数字主字体；标题字距归零避免中文紧排，不在中文正文添加额外负字距。
- 标点、行首禁则、省略与对比度分级详见 `docs/copywriting-guide.md`。
- 字号使用 `sp`，跟随系统字体缩放；按钮与关键标签保持 `maxLines = 1` 与省略号保护。

## 4. 间距、圆角与触控尺寸

卡片密度提供两档内边距：标准 `cardPadding`（16dp）与紧凑 `cardPaddingCompact`（12dp），分别用于主要卡片与列表行/紧凑卡片；按钮/芯片尺寸由 `ComponentTokens` 统一。

组件级与页面级 Token 统一在 `ui/theme/ComponentTokens.kt`：
- `AppComponentTokens`：`ButtonHeight 48dp`、`ButtonCornerRadius 12dp`、`ChipMinHeight 48dp`、`ChipMinWidth 48dp`、`IconButtonSize 48dp`、`CardBorderWidth 1dp`、`BadgeRadius 8dp`。
- `AppLayout`：`screenHorizontal 16dp`、`screenBottom 32dp`、`topBarDividerGap 8dp`、`groupedInset 8dp`、`rowContentInset 8dp`。
- `AppList`：`rowMinHeight 52dp`、`rowPaddingHorizontal/Vertical 8dp`、`rowGapCompact 4dp`、`rowGapCard 12dp`、`mediaThumbWidth 112dp`、`mediaThumbHeight 64dp`。
- `AppCard`：`padding 16dp`、`paddingDense 12dp`、`rowPaddingHorizontal 16dp`、`rowPaddingVertical 12dp`。
- `AppSettingsLayout`：`menuRowMinHeight 56dp`、`menuRowPaddingHorizontal 16dp`、`menuRowPaddingVertical 12dp`、`menuRowGap 12dp`、`entryRowMinHeight 52dp`。
- `AppPlayerLayout`：`topClearance 56dp`、`contentHorizontal 24dp`、`bottomReserved 148dp`、`topControlsClearance 44dp`。
`DesignSystemGateTest` 禁止页面散落媒体缩略图硬编码尺寸与 `screenHorizontal -` 边距减法，并要求设置一级菜单引用对应语义 token。

### 4.1 间距（`ui/theme/Spacing.kt`）

`Spacing` 提供 4dp 网格阶梯（仅保留被引用的 `none / s4 / s8 / s12 / s16 / s20 / s24 / s32`，零引用档位已删除）；`AppSpacing` 提供语义间距。组件尺寸与布局阈值拆分为独立令牌对象：

- `AppSize`：组件自身宽高、偏移与占位尺寸（`TouchTarget 48dp`、`NavigationRailWidth 80dp`、`NavigationBarMinHeight 64dp`、`NavigationRailItemMinHeight 56dp`、`NavigationBarIndicatorWidth 64dp`、`NavigationRailIndicatorWidth 56dp`、`NavigationIndicatorHeight 32dp`、`MediaInfoLabelMinWidth 72dp`、`EqualizerFrequencyLabelMinWidth 60dp`、`EqualizerGainLabelMinWidth 64dp`、`PlayerHudVerticalOffset 112dp`、`IconPreviewSize 56dp`、`SelectionBadgeSize 16dp`、`LoadingStateMinHeight 96dp`、`ImportRowDividerInset 56dp`、`SkeletonBarVerticalInset 4dp`、`SkeletonBarMinHeight 8dp`）。
- `AppThreshold`：窄宽退化边界（`CompactRowWidth 308dp`、`MediaInfoTwoColumnMinWidth 304dp`、`FolderDualPaneListMinWidth 280dp`、`FolderDualPaneLargeFontListMinWidth 336dp`）。
- `DesignSystemGateTest` 禁止 `Spacing` 出现在 `width` / `height` / `size` / `offset` 及其 `*In` 变体、像素换算或算术表达式中（`Spacer` 的间距尺寸除外）。

`AppSpacing` 语义间距：

| 语义 Token | 值 | 用途 |
|---|---|---|
| `tightGap` | 4dp | 标题↔副标题、主文案↔辅助文案 |
| `inlineGap` | 8dp | 图标↔文字、按钮图标↔文案 |
| `controlGap` | 8dp | 同级选项/按钮之间 |
| `cardGap` | 12dp | 同级卡片、列表项之间 |
| `sectionHeaderGap` | 12dp | 区块标题与内容之间 |
| `cardPaddingCompact` / `cardPadding` | 12dp / 16dp | 紧凑行 / 卡片内边距 |
| `blockGap` | 16dp | 独立卡片或模块之间 |
| `sectionGap` | 24dp | 不同语义大区块之间、弹层大分段 |
| `screenHorizontal` | 16dp | 全部页面左右栅格基线 |
| `screenTop` | 4dp | 顶栏下首块内容起始 |
| `screenBottom` | 32dp | 列表底部安全留白 |
| `sheetHorizontal` / `sheetBottom` | 20dp / 24dp | 底部弹层左右与底部内边距 |

### 4.2 圆角形状（`AppShapes = MaterialTheme.shapes`）

圆角统一回到 4dp 网格：

| Token | 值 | 用途 |
|---|---|---|
| extraSmall | 8dp | 时长角标、小图标容器、面包屑点击态、工具按钮按压态 |
| small | 12dp | 按钮与输入框、选择芯片、缩略图、列表行、次级容器 |
| medium | 16dp | 内容卡片、文件夹卡、空态图标容器、主题卡 |
| large | 24dp | 首页 Hero 卡片、对话框、底部弹层 |
| extraLarge | 24dp（与 large 同值，Material 3 弹层槽位兼容） | 现有弹层与对话框调用保持 24dp |
| CircleShape / `RoundedCornerShape(percent = 50)` | full 全圆角 | 圆形图标按钮、主播放键、开关、胶囊 |

组件尺寸同步归整：媒体行缩略图高 63→64dp、进度条帧预览高 99→100dp、主题样张色块宽 30→32dp 与强调色条宽 26→28dp、播放器步进按钮圆角 26→28dp。`AppFocusIndication` 焦点环圆角按形状反查同一组圆角令牌，`ImportComponents` 分组行形状引用 `GroupedCardCornerRadius`（= medium 16dp）。

### 4.3 触控目标

- 顶栏图标按钮、主/次按钮、底部工具按钮、进度条热区、更多菜单按钮：48dp。
- 面包屑每一级：48dp 高；选项芯片（`ChoiceChip`）：最小 48dp 宽高（短标签同样保证 48dp 触控热区）；定时选项行：最小高度 52dp。
- 相邻热区保持 ≥ 8dp 间距；媒体卡片整卡可点。
- 主播放/暂停按钮 72dp；半折态（tabletop）下区空间不足时的紧凑主播放键 48dp（`primaryOnly` 仅保留主播放键，位于底栏与净距上方且不重叠；下区连 48dp 也放不下时隐藏中心控制组）；快进/快退步长按钮 52dp（紧凑 48dp）；上一个/下一个 48dp。

## 5. 通用组件（`ui/components`）

| 文件 | 组件 | 规范要点 |
|---|---|---|
| `AppTopBar.kt` | `AppTopBar` | 统一顶栏：返回、标题/副标题、右侧 48dp 操作区；底部 1dp `borderSubtle` 发丝分隔线 |
| `AppButtons.kt` | `AppPrimaryButton` / `AppSecondaryButton` | 实色 `accent` 主按钮（加载态、前置图标）；`surfaceElevated` + 1dp `controlBorder` 次按钮（危险操作改用 `error` 文字与描边）；统一 48dp 高与 12dp 圆角 |
| `SectionHeader.kt` | `SectionHeader` | `titleMedium` 标题 + 可选 `bodySmall` 计数，无装饰色条 |
| `BreadcrumbBar.kt` | `BreadcrumbBar` | 横向滚动路径；当前层级 `textPrimary` SemiBold；父级可点并自动滚到末尾；每级 48dp 热区 |
| `EmptyState.kt` | `EmptyState` | 56dp 图标容器 + 标题 + 说明 + 可选操作 |
| `ChoiceChip.kt` | `ChoiceChip` | 单选芯片/分段选项：选中态 tonal `accentContainer` 底 + `onAccentContainer` 文字 + `accent` 1dp 描边 + 左侧 14dp `Check` 勾选图标（非颜色选中线索，禁用时不显示）；未选 `surfaceElevated` + `textSecondary` + `controlBorder` 1dp 描边；禁用态 `surface` + `textTertiary` + `borderSubtle`；默认 `shapes.small`；`Role.RadioButton` 语义（可配置 `Role.Button`）；`labelMedium` 最多 3 行；最小 48dp 宽高 |
| `MediaThumbnail.kt` | `MediaThumbnail` | 内存首帧 + 异步加载淡入；`surfaceElevated` 占位与类型图标；1dp `borderSubtle` 发丝描边 |
| `MediaBadges.kt` | `DurationBadge` / `PlaybackProgressBar` | `scrim` 60% 黑底白字等宽时长；4dp 进度条，可指定轨道色 |
| `AppDropdownMenu.kt` | `AppDropdownMenu` / `AppDropdownMenuItem` | 菜单项统一入口：共享 `MutableInteractionSource` + `AppFocusIndication` 焦点环、`Role.Button`、最小 48dp 触达；页面禁止裸用 Material3 `DropdownMenuItem` |
| `FilterChips.kt` | `FilterToggleChip` / `TagFilterChip` | 跨页面共享筛选芯片（Switch/Button 角色、48dp 触达、焦点环）；搜索/历史/收藏/目录筛选均复用 |
| `PlayerSeekBar.kt` | `PlayerSeekBar` | 48dp 热区；已播/缓冲/底轨；拖动时轨道 6dp、滑块 8dp + 光晕；两端 1.2% 磁吸；起步与吸附端点轻触觉反馈；指针取消回滚；76dp 纯时间气泡，含 176×100dp 帧预览时扩展为 188dp（`AppComponentTokens.ScrubBubbleWidth` / `ScrubBubblePreviewWidth` / `ScrubPreviewWidth` / `ScrubPreviewHeight`）；「播放进度」内容描述、`stateDescription` 当前/总时长与前进/后退 10 秒、跳转首尾自定义 TalkBack 动作 |
| `PlayerGestures.kt` | `PlayerGestureLayer` | 双击手势开启时，单击延迟到系统 `doubleTapTimeout`（约 300ms 防双击窗口）后触发，窗口内第二击触发双击并取消待定单击；关闭双击时单击抬起立即触发；长按、横纵拖动、取消回调；`touchSlop` 轴锁定；左右半屏亮度/音量；TalkBack 触摸探索开启时禁用手势层 |
| `DelayedLoadingIndicator.kt` | `DelayedLoadingIndicator` | 延迟 180ms 后才淡入转圈；本地数据快速返回时不闪现加载态；首页、目录、导入、播放器加载态共用 |

### 5.1 缩略图比例

目录媒体卡采用 16:10（信息密度更高），首页继续观看与最近播放卡采用 16:9（与视频帧比例一致）；两者服务场景不同，保留差异并在组件内各自固定。

## 6. 页面布局与交互规范

### 6.1 首页
- `AppTopBar("媒体库")`：右侧手机为搜索（`textSecondary`）、导入文件夹 `+`（`accent`）与溢出更多菜单（`MoreVert`，收纳网络媒体直链入口）；宽屏（≥600dp 展开侧栏布局）隐藏顶栏搜索图标并常驻网络媒体入口（`textSecondary`），导入仍为 `accent`；设置、历史与收藏入口位于底部导航栏（宽屏为侧栏，四项：媒体库/历史/收藏/设置），顶栏不再放置设置图标。
- **继续观看 Hero**：`shapes.large`，竖屏 184dp / 横屏 168dp（宽屏按 16:9 限宽居中）；缩略图满铺 + `MediaOverlayTokens.HeroScrimStops` 四段单调中性黑遮罩（0.78→0.78→0.88→0.88，取自 `scrimStrong`/`scrimDense`）；顶部白色「继续观看/接下来观看」标签与行尾目录按钮（顶部不显示「播放中 N%」）；底部白色标题、时间进度文案与 `PlaybackProgressBar` 白色进度、白底深字 `OverlayPrimaryBackground` 主按钮与深色半透明「下一个」。WATCHED 状态徽标（`WatchStatusBadge`）统一用「已播完 / Finished」，IN_PROGRESS 统一用「播放中 N% / N% played」；未看完统一经 `MediaWatchStatusPolicy.isUnfinished` 判定（含片尾 3 秒阈值），手动标记已播完后 Hero 推进同目录下一个而不是显示 100% 继续播放。
- **最近播放**：横向 `LazyRow`，168dp 卡片、16:9 缩略图、右下时长角标、底部续播进度条；轨道贴边出血滚动；标题行「查看全部/清空」在字号倍率 ≥1.3 时移至标题下方，按钮单行不压缩并保留 48dp 热区与标题 `heading` 语义。
- **已导入文件夹**：自适应双列（每列 ≥180dp）；卡片 `surface` 底色 + `shapes.medium` 16dp 圆角、无描边，上部封面拼图（最多 4 格，内部缩略图关闭自身描边避免卡片双线），右上 48dp 更多按钮作为整卡点击区的同级叠加节点打开 `DropdownMenu`（标题/说明/移除/整理），读屏可独立聚焦且菜单关闭后归还触发按钮焦点；下部文件夹名按 `titleMedium` 两行行高预留最小高度使同行卡片等高、位置说明、分类计数；根文件夹（路径为空）隐藏重命名入口，显示名固定为本地化根名。
- **空状态**：`EmptyState` +「导入文件夹」主按钮，可垂直滚动居中于内容区并叠加底部/IME 安全 padding，2.0× 字体或横屏下按钮仍可达。

### 6.2 目录页
- 顶栏为文件夹名、媒体总数与返回/播放队列/搜索（多选态为已选数量与退出）；子目录路径经 48dp 热区的 `BreadcrumbBar` 展示在列表首项并随列表滚动；排序与网格/列表切换位于顶栏下方第二行的 `surfaceElevated` 胶囊工具栏，行尾为进入多选文本按钮。
- 网格：子文件夹卡（`surface` 底色 + `shapes.medium` 16dp 圆角、无描边，图标置于 `surfaceElevated` 圆角瓦片，标题 `titleMedium` 按两行行高预留最小高度使同行卡片底边对齐）、媒体卡（16:10 缩略图 + 左上观看状态徽标 + 右下时长角标 + 进度条 + 标题/元信息）；收藏星标与 48dp 更多按钮位于信息区底部操作行，不与左上角徽标重叠。
- 列表：子文件夹行与媒体行直接排在页面上，媒体行 112×63 缩略图；行宽低于约 308dp 或字体倍率 ≥1.3 时尾部操作移至正文下方，紧凑标志由列表容器计算后传入行，行内不逐行使用 `BoxWithConstraints`。
- 顶栏只保留标题/返回、播放队列与搜索；排序/视图/多选位于第二行；面包屑、筛选摘要与筛选芯片作为内容列表首个 header 项随列表滚动，横屏（370–425dp 高度）与 IME 弹出时不再挤占顶栏导致结果区被裁剪。
- `PlaybackFilter` 与 `MediaTypeFilter` 两个 `selectableGroup` 分别以分组标题作为 `contentDescription`，TalkBack 可区分分组。
- 排序按钮以 `stateDescription` 播报当前排序字段与方向（`folder_sort_state_description`，随 `uiState` 更新）；搜索展开状态与上次路径使用 `rememberSaveable` 保留，仅 `currentPath` 实际变化时收起搜索（旋转与从播放页返回保留输入与展开）；播放列表导入确认弹窗正文限高可垂直滚动，超大字号把未匹配标题预览折叠为前 2 条并汇总剩余数量。
- 滚动位置：每个「视图 + 目录路径」独立记忆；进入子目录从顶部开始，返回上级恢复原位；Lazy 状态以 `scrollKey` 为键创建（键变化与配置重建都以锚点行或记忆位置新建状态，首帧不先回顶部再跳；位置只取自 `FolderScrollMemory`，不用 Saver 保存 Lazy 状态），滚动位置持续经 `snapshotFlow` 写回 `FolderScrollMemory`（首帧布局完成后写回）；`scrollKey` 末段区分双窗格与单栏，记忆按不含后缀的键保存布局形态与首个可见媒体 id 锚点，布局切换（旋转、折叠展开收起）时按锚点定位到同一媒体所在行，不复用另一形态的条目索引。TV/键盘输入下目录路径等业务 key 变化时重新请求首项焦点；从下级页面返回且页面无焦点时回落请求首项，已有焦点记忆时不覆盖；进入/退出多选时关闭搜索并聚焦操作栏或归还搜索按钮/首项焦点。
- 展开宽度（≥840dp）且当前目录有子文件夹、非搜索态时采用「子文件夹 | 当前目录媒体」双窗格：左栏宽 280dp（字体倍率 ≥1.3× 时加宽 56dp，子文件夹计数允许两行），复用面包屑、返回上级与 `SubfolderListRow` 导航语义（`Role.Button`，点击即进入该子目录），不设选中态、不用 `Role.Tab` 或 `accentContainer` 高亮；左栏切换目录后滚动重置到顶部，配置重建与返回页面保留已存位置；多选态隐藏左栏面包屑与返回上级并禁用子文件夹行。左右栏以 1dp `borderSubtle` 分隔线分隔且两侧栅格间距对称（`AppSpacing.screenHorizontal`），左栏消费起始安全区，右栏内容不再重复叠加起始安全区。右栏复用单栏网格/列表渲染当前目录直属媒体与筛选 header，数据源同为 `uiState.items`；右栏与单窗格列表保留 840dp 可读行宽并起始对齐，列表首列与网格首列同样距起始边缘一个栅格间距；有子文件夹但当前目录无直属媒体且非搜索/筛选态时右栏展示引导空态（提示可从左侧进入子文件夹）。当前目录无子文件夹（纯媒体目录）或搜索态收起左栏直接单窗格，紧凑/中等宽度路径不变；顶栏返回与系统返回都直接返回上级目录。

### 6.3 导入页
- 权限页 `EmptyState`（锁图标）+ 纵向全宽等宽主次按钮：常规拒绝态主按钮为「允许访问媒体」（再次请求权限），永久拒绝时先展示中性说明并将主按钮改为「打开系统设置」；次按钮恒为「暂不授权，返回媒体库」（`AppSecondaryButton`）；`PermissionContent` Scaffold 显式 `contentWindowInsets = WindowInsets.safeDrawing` 并消费内边距避让显示开孔。
- 仅授予部分媒体权限且无媒体文件时，空态直接提供「选择更多视频」「去设置」入口与重新扫描，不仅依赖有媒体时的受限访问横幅。
- 根目录不显示面包屑；进入子目录显示 `BreadcrumbBar`。
- 当前文件夹整夹选择卡：未选 `surfaceElevated` 无描边、选中 `accentContainer` + `accent` 描边；子文件夹与直属媒体分组容器（`GroupedRowContainer`：`surface` 底色 + 分组圆角，无描边，组内以缩进 `borderSubtle` 分隔线分层）内 Checkbox + 内容区进入；直属媒体独立分组。
- 底部操作栏仅在有选中文件夹时出现：汇总 + 全宽主按钮；导入中按钮禁用并显示加载态，ViewModel 防重复提交；配置重建后导入成功终态由 ViewModel 暴露并由当前 ImportRoute 消费后返回首页显示汇总。已选文件夹清单弹窗行与移除读屏描述展示相对根路径（如 `Movies / 2024`）并允许两行省略，底栏预览保留短名。
- TV/键盘输入下进入子目录按 currentPath 重新请求首项焦点并滚到首项；上次路径经 `rememberSaveable` 记忆，仅路径实际变化时列表滚到首项，配置重建由 LazyListState Saver 恢复位置；返回导入页无焦点时回落请求；权限升级触发的强制重扫在首次扫描进行中取消重启。
- 搜索结果标题、路径与卡片统一 16dp 栅格（`groupedInset` 8dp + `rowContentInset` 8dp）；扫描失败错误条左右均为 `safeStart/End + groupedInset + rowContentInset` 的对称 16dp 栅格；无结果空态消费 `bottomInset`/IME 并可滚动居中，避免清除搜索按钮被键盘遮挡。

### 6.4 设置页
- 顶栏仅标题「设置」；概览页为分类入口列表（每行带当前值摘要），点击进入二级页。
- 二级分组：`SettingsPage` 共 11 个状态（概览 + 10 个二级页）：外观、播放、手势与触控、字幕、屏幕与后台、媒体库、高级设置、软件更新（存在更新管理器时显示）、关于与数据、帮助与功能说明；分类入口与二级页内分组使用统一标题层级与 `selectableGroup` 语义；帮助页每个说明条目以共享 `MutableInteractionSource` + `rememberAppFocusIndicationForShape` 绘制可见焦点环并可聚焦（`focusGroup` + `focusable(interactionSource)` + 标题 `heading`），TV 遥控器可逐项移动焦点并滚动，初始焦点失败时 `moveFocus(Next)` 兜底。应用图标切换在 `Dispatchers.IO` 执行 `AppIconManager.apply`，期间禁用卡片选择并显示加载指示，失败回主线程回滚并 Snackbar 提示；网络媒体「清空最近」确认按钮使用 `appColors.error` 危险色。
- 概览「关于与数据」摘要为「版本 vX，备份与数据」；恢复默认设置位于高级设置页，搜索关键词「重置 / reset」归入高级设置；恢复按钮直接复用 `AppSecondaryButton(destructive = true)`（全宽、最小 48dp 随大字号撑高、进行中禁用并保留 `stateDescription`）。恢复默认设置与清除缩略图/进度预览缓存经 ViewModel 后台任务（IO）执行，旋转后继续并保留结果 Snackbar；恢复默认若切换应用语言触发 Activity 重建，结果事件仍在重建后提示。
- 关于页 GitHub 仓库区：打开仓库为 `AppPrimaryButton` 强调主操作，复制地址为中性 `AppSecondaryButton` 次操作，两按钮在 `FlowRow` 中以 `weight(1f)` 尽可能等宽排列并保持 48dp 最小高度。
- **主题选择**：外观页顶部为「跟随系统 / 浅色 / 深色」三段等宽 `ChoiceChip`（`Row` + `weight(1f)` 等宽控件，`AppearanceModeSection`）作为唯一选中真相源；下方只展示 Zinc Light / Zinc Dark 两张并排主题卡，强调「一浅一深」克制默认；其余 7 套历史调色板仅保留在枚举与资源中兼容旧备份与内部对比度门禁，不再出现在设置界面。卡片保留迷你配色预览，作为 `Role.Button` 快捷入口映射到上方三段模式选择，不携带独立选中态或选中描边；旧存储非 Zinc 主题显示「当前使用旧主题」提示，点任一 Zinc 卡即可切换。
- **概览摘要与搜索**：字幕入口摘要按 `SubtitleStylePolicy` 解析字号/位置/背景并拼装带标签的本地化文本（如「大小标准 · 位置标准 · 半透明背景」）；概览搜索按空白拆词，要求全部词命中同一入口的标题/摘要/关键词，无空格中文复合词由入口已有词条分段覆盖（如「字幕颜色」「清除缓存」）。
- **分段选项**：倍速生效范围（两段）与双击步长（四段）使用 `ChoiceChip(shape = shapes.small)` 经 `Row` + `weight(1f)`（窄屏单列 `fillMaxWidth()`）等宽分段；倍速范围在可用宽度 <300dp 或字体倍率 ≥1.3× 时改为单列等宽，双击步长同条件下由四列降为两列，避免大字号或窄宽截断。
- **系统设置跳转**：通知权限设置与应用详情设置等一去不返的单向跳转经 `launchAppInitiatedExternalActivity(suppressPause = false)` 仅抑制自动画中画、不抑制后台暂停（关闭后台播放后仍会暂停）；备份文件选择器等结果型选择器保持默认抑制短窗口暂停。
- 高级设置页的「应用语言」与首选音轨/字幕语言位于同一卡片内并以 `borderSubtle` 分割线分层：`AppLanguageSection` 提供「跟随系统 / 简体中文 / English」三选一，手动选择覆盖系统每应用语言设置且只影响应用界面；切换后写入设置并重建 Activity 套用新资源 Locale，二级页与概览搜索词经 `rememberSaveable` 保留。设置备份导入时应用语言随备份覆盖（确认弹窗明示「应用语言（导入后界面语言会切换）」）。
- 长按倍速直接铺陈于高级设置播放卡表面（无嵌套底色、无描边），标题 `titleMedium` heading 与说明 `bodySmall` 左对齐下方 `ChoiceChip` 芯片，与续播回退之间以 `borderSubtle` 分割线分层。
- 开关卡片整行 `heightIn(min = 52dp).toggleable(role = Role.Switch).padding(vertical = 4dp)`，保证 ≥48dp 热区且焦点环包整行；分隔线用 `borderSubtle`。
- 更新就绪弹窗使用 `AlertDialog`（`surfaceElevated`，24dp 圆角）；全局更新提示条读取 `CurrentAppRoute.route` 按当前路由顶栏实际结构定位（`appTopSafeInsets()` 状态栏安全区 + `appTopBarHeight()` 顶栏内容高度偏移：搜索页另加搜索输入框高度、目录页按副标题顶栏加第二操作行、标签等带副标题页传 `hasSubtitle = true`、普通页 `hasSubtitle = false`，再叠加 TV 纵向过扫描），不遮挡返回/搜索输入框/目录操作行，关闭与操作按钮保持可达。

### 6.5 播放器（视频）
```
顶栏（顶部黑色遮罩 + 状态栏安全区）
[返回] 标题 / 所在目录        [全屏/退出全屏]* [画中画]* [播放设置]
（* 全屏仅视频且手机紧凑宽度显示；画中画仅视频且设备支持 PiP 时显示；TV 隐藏全屏与画中画）
中心控制组（可见控制层时叠加 40% 黑色遮罩 `scrimSoft`）
[上一个 48] [◀◀ 10秒 52] [播放/暂停 72 白圆] [▶▶ 10秒 52] [下一个 48]
半折态（tabletop）下区空间不足时收缩为紧凑主播放键：
[播放/暂停 48]（仅 `primaryOnly` 主播放键，位于底栏与净距上方；下区更矮时隐藏中心控制组）
底栏（底部黑色遮罩 + 导航栏安全区）
[定时停止 · mm:ss]（仅定时生效时）
━━━━━━●━━━━━━ 48dp 热区 · 已播强调 / 缓冲 / 底轨 · 拖动时间气泡
00:14 / 02:00                             🔊 148%   ⚡ 1.5x
```
- 播放/暂停采用乐观更新：点按后立即刷新图标，不等 200ms 进度轮询；并给轻触觉反馈。
- 次级控制按钮为 `surfaceElevated` 实色圆底、无描边；视频覆盖层主播放为 72dp 88% 白 `overlayText` 圆 + `PlayIconInk` 图标；折叠屏 tabletop 下区空间不足时中心控制组切换 48dp 紧凑 `primaryOnly` 主播放键（按钮始终位于底栏上方，下区高度不足底栏 + 净距 + 48dp 时隐藏中心控制组），音频页 tabletop 复用同一判定且上区仅歌词块按实测剩余高度滚动（详见 §6.6）。
- 音量归零/静音统一 HUD：图标切换为 Lucide `VolumeX`，文案显示「已静音 / Muted」（`player_hud_muted`），不再显示「音量 0%」；键盘音量与静音键、左右半屏音量手势、音量弹层与底部音量按钮保持一致，非零时显示「音量 N%」与 `VolumeUp`。
- 键盘播停 HUD：空格/Enter 切换播放暂停时显示 `PlayArrow` +「开始播放」（`player_hud_playing`）或 `Pause` +「已暂停」（`player_hud_paused`），并刷新控制层计时。
- 进度条靠近 0%/100% 各 1.2% 范围时磁吸到端点，起步与吸附端点触发轻触觉反馈。
- 控制层显示且视频播放中 5 秒无操作后隐藏控制层与系统栏；拖动、手势、弹层、长按、暂停时不隐藏。
- 视频页系统栏图标强制为白色（覆盖层为黑色）；离开播放器恢复当前主题明暗。

### 6.6 播放器（音频）
- 背景为 `appColors.background`，浅色主题使用纸白/白底与墨色文字，深色主题使用深色底；72dp 主播放键经 `mediaPrimaryButtonColors(onMediaOverlay = false)` 使用 `accent` 底 + `onAccent` 图标（不再使用与浅底融为一体的纯白圆）；折叠屏 tabletop 下区空间不足时切换 48dp 紧凑 `primaryOnly` 主播放键，紧凑主播放键仍放不下时隐藏中心控制组，不与底栏重叠。
- 竖屏：封面自适应（请求尺寸上限 256dp，并受可用宽度与剩余高度预算约束收缩）+ 标题 `headlineSmall` + 目录 + 控制组 + 进度时间整体居中；横屏左侧封面信息、右侧控制组，封面按可用高度收缩。
- 折叠屏 tabletop：上区封面、标题、目录与歌词按字体倍率预算布局，放不下时先收缩封面与标题行数；仍不足时仅歌词块以实测剩余高度（weight）垂直滚动且视口至少容纳一行当前歌词，连最小封面与一行歌词都放不下时退回整块上区滚动；下区复用与视频页一致的 tabletop placement/compact 判定并传入 `primaryOnly`。
- 音频页控制始终可见；系统栏图标跟随当前主题明暗。

### 6.7 底部弹层
- 统一 `ModalBottomSheet`：`containerColor = surface`，`shape = shapes.extraLarge`（24dp），拖拽条 `controlBorder`（与交互控件一致，对表面 ≥3:1），内容区左右 20dp、底部 24dp + 导航栏安全区；`contentWindowInsets` 统一使用 `appSheetWindowInsets()` = `WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)`（仅底部安全区，对齐 Material3 BottomSheetDefaults），不得再叠加顶部状态栏或横向安全区，避免弹层顶部空白带与横屏横向偏移。
- 底部弹层显式关闭统一以 `rendered`/`sheetState.hide()` 宿主模式先播放收起动画再移出组合（首页网络媒体、标签弹层与播放器弹层一致），不得直接销毁组合绕过动画；标签弹层以单一 `LazyColumn` 承载标题/预设/输入/错误/标签项/关闭按钮，禁止外层滚动嵌套限高列表。
- 页面顶栏附加行、正文容器与列表 `contentPadding` 必须叠加 `Scaffold` 内边距的起止横向安全区（横屏、刘海与三键导航不遮挡内容）；全部页面 `Scaffold` 显式 `contentWindowInsets = WindowInsets.safeDrawing` 并消费 `padding`，首页展开宽度 `HomeNavigationRail` 内部 `windowInsets` 归零、Rail 与内容只消费单次 `safeStart`/`safeEnd`；搜索页顶栏输入区按目录页模式消费横向 `safeDrawing` 且不与 `AppTopBar` 重复留白；空态/错误态容器（权限页、导入扫描失败/取消/无媒体、首页、目录加载失败/不存在/空目录、隐藏媒体、收藏、历史、导入搜索无结果、标签无标签/搜索无结果）叠加底部/IME 安全区并可滚动居中，2.0× 字体与横屏下按钮不被裁切；`Scaffold` 的 `WindowInsets.safeDrawing` 内边距已包含 IME，全屏空态/错误态不得再叠加 `.imePadding()`（或须先 `consumeWindowInsets(padding)` 再 `imePadding()`），避免双重留白压缩内容。

- 倍速弹层滑杆靠近预设值 ±0.02x 时磁吸；音量弹层滑杆靠近 0% / 100% / 300% ±0.02 时磁吸；±0.05x 微调与预设芯片保留。
- 弹层关闭提交设置；弹层打开时暂停控制层自动隐藏。
- 外挂字幕/歌词自动匹配授权（Android 11+）：仅在无已关联文件、媒体目录可定位且未被已授权树覆盖时于对应节展示「授权文件夹以自动匹配」入口，入口下附选择范围说明（`bodySmall` + `textTertiary`）；已授权文件夹以列表展示目录名并提供「移除」；授权失败、所选文件夹不覆盖媒体目录、缺少文件夹选择器与未命中同名文件各用独立 HUD 文案；文案统一用「文件夹」不用「目录」。

### 6.8 搜索、历史、收藏与标签
- 搜索页在 `uiState` 有订阅者时观察 `observeAllItems()`（离开搜索页停止全表观察），从播放页返回后把最新进度、观看状态与收藏同步回当前 `rawResults` 并按当前筛选排序重建结果，不重置筛选条件。
- 搜索结果隐藏、历史移除与隐藏、收藏取消与隐藏的可撤销 Snackbar 均携带目标媒体 id/查询；ViewModel 按条目 id/查询保存快照，撤销回调只恢复对应条目，连续多条操作各自撤销互不影响；搜索历史删除只按原位置重插被删查询（不恢复整份旧快照），后续新增/清空/删除使旧撤销失效；标签连续合并按 mergeId 定向撤销，不误撤销其他合并。
- 标签页 Loading/Error（重试）/空态/无匹配态与搜索框齐全应用 `bottomInset`/IME 并可滚动居中；标签弹窗、搜索框与导入搜索框的提交仅在触屏清焦点，TV/键盘保持输入框或聚焦首项。
- 搜索、历史、收藏与标签页的 `liveRegion` 只挂在文本节点或带 `mergeDescendants`/`contentDescription` 的语义节点，不挂在无文本未合并容器；空态/错误态统一由 `EmptyState` 内置合并节点播报，页面不再外层重复声明；多选操作栏以独立已选数量 `contentDescription` 加 polite liveRegion 播报；更新横幅 liveRegion 仅播报阶段消息（下载百分比单独文本不逐%打断），全局横幅显示时设置页更新状态卡不重复播报；首焦点按状态 key 变化重新聚焦并在失败时 moveFocus 兜底。
- 播放历史与收藏 ViewModel 注入 `computationDispatcher`（默认 `Dispatchers.Default`），派生链经 `flowOn` 移出主线程。

## 7. 交互与动效规范

| 主题 | 规范 |
|---|---|
| 手势参数 | `touchSlop` 来自系统；双击手势开启时单击在系统 `doubleTapTimeout`（约 300ms 防双击窗口）后触发，第二次按下在窗口内触发双击并取消待定单击（防双击误触）；关闭双击时单击抬起立即触发；长按使用系统 `longPressTimeoutMillis`；一次手势锁定横轴或纵轴；手势取消调用 cancel 回调回滚；TalkBack 触摸探索开启时禁用手势层 |
| 触觉反馈 | 双击跳转、长按倍速起止：`LongPress`；播放/暂停、进度条起步与端点吸附：`TextHandleMove` 轻反馈；不逐帧震动 |
| 磁吸档位 | 进度条 0%/100% ±1.2%；倍速预设 ±0.02x；音量 0%/100%/300% ±0.02；规则在 `domain` 纯函数并有单测 |
| 图标尺寸 | 统一引用 `AppIconSize`（12/14/16/18/20/22/24/28/32/36/44dp 与 inline/compact/standard/large/extraLarge 语义别名）；`DesignSystemGateTest` 禁止界面散落数字 dp 图标尺寸 |
| 按压覆盖层 | 全局唯一按压反馈为 `AppFocusIndication` 16% accent + 12% onAccent 圆角覆盖层（与焦点环同一 indication 节点），禁用 Material3 ripple；所有交互项（含底部导航与侧栏导航项）均使用同一覆盖层，经 `LocalIndication` 或 `clickable/selectable/toggleable(indication = focusIndication)` 接入，禁止再写 `drawPressOverlay = false` 或叠加 ripple，新控件使用非点击 Surface/Box + clickable(indication = focusIndication, role = …)；`AppFocusRing` 仅叠加焦点环，相应用户控件经共享 indication 覆盖层统一绘制按压反馈 |
| 动效时长 | 统一引用 `ui/theme/Motion.kt` 的 `MotionDuration`：Micro 120 / Fast 140 / Standard 160 / Comfortable 180（同时作为延迟加载指示器出现前等待阈值）/ Entrance 220 / Slow 320ms；路由前进横向轻推 220ms+淡入、退出 160ms 淡出；播放器路由缩放淡入 0.92→1；设置一级/二级页 `AnimatedContent` 横向推入与返回；顶栏标题淡入淡出；主题卡边框与说明展开动画；横竖屏切换图标 0/90° 旋转并显示 HUD；控制层淡入 180ms / 淡出 160ms；HUD 显示 1.1s；自动隐藏 5s |
| 缓动 | 同类进入与淡入统一 `MotionEasing.EmphasizedDecelerate`，退出与淡出统一 `MotionEasing.EmphasizedAccelerate`；位置与尺寸变化用 `MotionEasing.Standard`，滚动落位用 `MotionSpring.Smooth`；不使用 ease-in 做界面进入；HUD 缩放入场从 0.9 起；`DesignSystemGateTest` 门禁禁止界面散落数字 tween 与自定义曲线 |
| 可中断与连续性 | 全部使用 Compose 动画 API（`AnimatedVisibility`/`tween`/`animate*AsState`）与系统 `ModalBottomSheet` 手势；弹簧/过渡可中断，不手写关键帧 |
| 减弱动态效果 | Compose 动画自动遵循系统动画时长缩放（设为 0 时跳过动画）；不使用自定义无限装饰动画 |
| 加载感知 | Room/本地查询加载指示器延迟 `MotionDuration.Comfortable`（180ms）出现，快速返回不闪现；转圈淡入 160ms、淡出 120ms |
| 状态连续性 | 目录页按「视图 + 路径」记忆并恢复滚动位置；设置、主题、倍速、亮度开关、后台播放、应用内音量持久化；播放位置 5s 节流落盘（仅位置变化时写库，暂停/退出/切后台另存）；进程重建保留网格/列表模式与定时状态 |
| 破坏性操作 | 移除导入文件夹先 `AlertDialog` 确认并说明原文件不被删除；导入防重复提交（`isImporting` 守卫 + 按钮禁用/加载态） |
| TV 10-foot 适配 | 仅 TV 设备字号倍率额外 ×1.2（叠加应用 0.8–1.4 夹取，总倍率封顶 2.0×）；过扫描安全边距统一 32dp 横向 / 24dp 纵向，`AppNavHost` 对全部非播放页统一叠加并经 `LocalAppOverscanInsetsConsumed` 避免顶栏重复叠加，播放器路由由播放器内部处理过扫描，独立窗口与弹层经 `appTopSafeInsets`/`appSheetWindowInsets` 补齐 |
| 反馈梯度 | HUD（1.1s 淡出）→ Snackbar（导入结果）→ 弹层（倍速/音量/定时）→ AlertDialog（移除确认、更新就绪） |

主题切换时 LocalAppColors 在浅色或深色同侧主题间逐字段经 `animateColorAsState` 以 `MotionDuration.Comfortable` + `MotionEasing.Standard` 过渡，跨明暗立即取目标值。

更完整的交互概念审计与后续清单见 `docs/interaction-design.md`。

## 8. 素材与交付

- 字体：系统无衬线字体，无额外字体文件。
- 启动图标：临时手绘文件夹+播放图标提供三款可切换样式（设置 → 外观 → 应用图标）：浅色原版、深色反色、黑框白芯（外围涂黑、中央播放三角纯黑）；每款含自适应前景/背景/单色层与 API 26/33 资源，通过 activity-alias 免重启切换；启动画面使用 `Theme.OneFrame.Splash.*`；图标母版与提案归档在 `docs/design-assets/`。
- 系统表面图标：通知小图标 `ic_notification_oneframe`、快速设置磁贴 `ic_tile_playback` / `ic_tile_play` / `ic_tile_pause`、桌面小组件 `ic_widget_play` / `ic_widget_pause` 统一采用与 `AppIcons` 相同的 Lucide 描边几何（24dp 视口、2dp 线宽、Round 线帽与圆角连接、透明填充、无渐变）。着色按表面语义区分：通知小图标描边取 `@android:color/white` 的纯白单色 alpha 矢量；磁贴描边取 `@android:color/white` 由系统着色；小组件描边取 `@color/widget_progress`，浅色 Zinc 为 `#18181B`、深色为 `#FAFAFA`，在各自挂件表面可辨。例外：三款可切换启动图标（浅色原版 / 深色反色 / 黑框白芯）与自适应/启动画面资源属于品牌标记，保持独立绘制体系，不纳入 Lucide 描边规范；`AppIcons.Star` 为 Lucide 实心变体。`AppIcons.kt` 路径以 lucide-static v0.468.0 的 24×24 SVG 为基准，少量图标为按同一规约手写的等价路径，属性名按界面语义以 UpperCamelCase 命名并保留既有 Material 风格语义名；新增或替换图标不得另起第三套描边风格。`ThemeResourceConsistencyTest` 断言上述六个系统表面图标的网格、线宽、圆角、描边色与共享路径。
- 主题色板：`ui/theme/Color.kt`；对比度门禁：`app/src/test/java/com/liyifan/oneframe/ui/theme/PaletteContrastTest.kt`；派生色一律在 `Color.kt` 定义，`DesignSystemGateTest` 禁止在 `Color.kt` 与 `AppFocusIndication` 之外调用 `copy(alpha = …)`。

## 9. 验收、设计禁忌与速查卡

### 9.1 验收清单

- [ ] `./gradlew testDebugUnitTest` 通过：`PaletteContrastTest`（9 套主题文字/语义色含 `surfaceElevated`/`surfaceHigh` 与 `onError/error` ≥4.5:1、字幕四种文字色对 `SubtitlePreviewBackground` ≥4.5:1 且黑色描边 ≥3:1、一级文字 ≥7:1、图形与控件边框与焦点环 ≥3:1、开关边界 ≥3:1、媒体遮罩按白/灰/黑合成后白字与 overlay 色 ≥4.5:1、Hero 遮罩单调且顶部/正文 ≥0.78、黑遮罩只暴露四档与白叠层两档、高对比模式全配对 ≥4.5:1、无蓝紫相位、派生色 token 固定透明度与 RGB 一致性）、`ThemeResourceConsistencyTest`（九套主题在 values/v27/v31 与启动色/强调色资源一致，纯黑 OLED 无浅色回落，res 下全部色值字面量与 Color.kt 调色板同源，系统表面图标 24dp/2dp 圆角描边规范与着色语义）、`DesignSystemGateTest`（仅主题内硬编码颜色、仅 `Color.kt`/`AppFocusIndication` 允许 `copy(alpha = …)`、Motion token、AppIconSize 尺寸 token、多形态预览覆盖与首页列数/导航侧栏及设置概览分组摘要保真）、`AccessibilityGateTest`（Icon contentDescription 与图标按钮可访问名称、Rounded 图标白名单）。
- [ ] 多形态因子预览：`ui/theme/FormFactorPreviews.kt` 提供 Phone / Foldable / Tablet / Desktop 四档 `@Preview`（各覆盖首页文件夹网格组件、目录列表行、设置概览、播放控制层），与 `DesignSystemPreviews.kt` 共 34 个预览；首页为组件级样张（复用 `ScreenLayoutPolicy.gridColumns` 真实列数并在 ≥600dp 接入 `HomeNavigationRail`，不声称为完整首页），设置概览经 `SettingsOverviewPreviewContent` 复用真实 `settingsOverviewGroups`、摘要生成与搜索框；仅用于 Android Studio 与 `android preview render` 无设备出图，不引入截图测试依赖。
- [ ] `./gradlew assembleDebug`、`./gradlew lintDebug` 通过；`compileDebugAndroidTestKotlin` 与 `connectedDebugAndroidTest` 通过。
- [ ] 浅色与深色主题分别检查：状态栏/导航栏图标明暗、卡片描边、弹层、输入与选中态对比度。
- [ ] 触控目标 ≥48dp（芯片 ≥48dp），相邻热区 ≥8dp；屏幕阅读器标签与选中语义完整。
- [ ] 动态字号：设置页、隐藏管理页在 1.5×/2.0× 字号可见，首页/目录/播放器 2.0× 端到端冒烟通过；提交前补充 320dp 小屏 + 横屏 + 最大字号排版压力检查与固定高度卡片截断检查。
- [ ] 主题巡检：九套主题 × 四屏（设置/目录/首页/播放器）36 张 + 字号巡检 6 张共 42 张基线已归档在 `docs/design-assets/theme-screens/`（`./scripts/theme-audit.sh` 重新生成）；`./scripts/theme-audit.sh --compare` 使用 ImageMagick RMSE 自动像素对比（默认阈值 0.03，解析失败或截图缺失即失败）；`scripts/docs-gate.py` 断言基线数量 = `AppThemeId.entries.size × 4 + 6`。
- [ ] golden 截图回归：`app/src/test/screenshots` 共 72 张（Roborazzi）。首页、目录网格、设置概览、音频播放页：宽度 400/600/840dp × 字号 1.0/1.5 × 浅深 Zinc（48 张）；搜索页：3 宽度 × 1.0/1.5 浅色（6 张）；视频控制层：3 宽度 × 1.0/1.5 深色（6 张）；音轨弹层无外挂字幕态与已关联字幕态：400dp × 1.0/1.5/2.0 浅色（6 张）；目录空态与首页错误态：400dp × 1.0/1.5 浅色（4 张）；首页 RTL：400dp × 1.0/1.5 浅色（2 张）。`./gradlew :app:verifyRoborazziDebug` 校验；设置概览版本号在截图中固定为 0.0.0 以免随发版漂移。
- [ ] 非文本对比与图标对比：开关、控件边框、功能图标、焦点环在各主题下 ≥3:1；媒体遮罩强调色按真实半透明合成底（白/灰/黑）≥4.5:1。
- [ ] 交互规则（磁吸、触觉、乐观更新、延迟加载、滚动恢复）由单元测试或模拟器实测验证。

### 9.2 Agent 速查卡

三行速查：**默认锌白石墨**；**强调色只给主按钮填充/进度条/选中指示/激活图标，普通文字与图标不用**；**浅深双主题 + 48dp + 发丝描边**。

### 9.3 系统辅助功能适配

- **高对比度文字**：`OneFrameTheme` 读取系统 `high_text_contrast_enabled`（Secure/Global）后经 `AppColors.withHighContrast` 将次要/三级文字以及 `outline`/`borderSubtle` 并入 `textPrimary`，并把 `accentContainer` 映射到 `surfaceHigh`、`onAccentContainer` 映射到 `textPrimary`；`PaletteContrastTest` 断言增强后全部语义配对（含 `accent`/`accentContainer`、`onAccentContainer`/`accentContainer`、`surfaceHigh` 前景）≥4.5:1。
- **减弱动态效果**：全部显隐/转场使用 Compose `tween`/`animate*AsState`，自动遵循系统 animator duration scale（设为 0 时跳过动画），无自定义无限装饰动画。
- **大字号**：`FontScalePolicy` 将 1.3×/1.5×/2.0× 夹取到 0.8–1.4 后叠加系统字体缩放；TV 设备经 `computeCombinedFontScale` 再叠加 1.2× 且总倍率封顶 2.0×；字号巡检截图与端到端冒烟覆盖关键页面。

### 9.4 平面层次与替代手法

- **无投影策略**：全应用采用平面发丝描边与色阶层次，卡片与页面不使用投影；仅系统弹层/模态底部弹层保留平台阴影，`AppDropdownMenu` 保留 `AppComponentTokens.MenuShadowElevation = 3dp` 的平台下拉菜单低阴影。
- **阴影例外规则**：默认无投影；平台浮层阴影必须采用单一光源（统一向下偏移 + 柔化模糊），禁止零偏移彩色光晕。
- **禁用渐变/玻璃后的替代手法库**：1dp `borderSubtle` / `controlBorder` 发丝描边、`background → surface → surfaceElevated → surfaceHigh` 四层色阶、留白与负空间、单一 `accent` 强调色、等宽数字与图标形状编码。


### 9.5 空态与中文小字号

- **空态素材体系**：统一采用 Lucide 图标（`AppIcons`，经 `AppIconSize` 着色）+ 56dp 圆角容器（`EmptyState`），空态默认使用 textSecondary 中性图标与 surfaceElevated 容器（可显式传入 error/warning 色），强调色只留给主操作；不使用额外插画色板，保持九套主题一致。
- **中文小字号字重**：SemiBold 仅用于 14sp 及以上的 `titleSmall` / `labelLarge` 等；12sp/11sp 及以下标签统一 Medium（`labelMedium` / `labelSmall`），禁止在 `NetworkMediaDialog` 收藏标志、`FolderTagDialog` 预设芯片、`FilterChips` 等小字号处覆盖 SemiBold，避免低字号中文笔画粘连；`ChoiceChip` 选中态由组件统一处理。
- **多窗口最小宽度**：320dp 宽度归类 COMPACT，网格保持最小两列、主题网格两列、内容不强制限宽，由 `ScreenLayoutPolicy.widthClass` 统一判定。

模块化导航见 `docs/design-system-modules.md`；未实施项决策见 `docs/decision-log.md`；素材与命名规范见 `docs/design-assets/asset-naming.md`。


### 9.6 评估记录（Material You / 可读行宽 / APCA / 品牌展示背景）

- **Material You 动态取色（VIS-A23）**：不启用系统动态取色，避免引入用户壁纸中的蓝色/青色系与对比度不可控风险；保留九套人工校准主题。若未来提供动态中性色，须先经过 `PaletteContrastTest` 的对比度、色弱与表面 ΔL 门禁。
- **可读行宽（VIS-C23）**：设置页与关于页在 expanded 宽度通过 `contentMaxWidthDp = 840dp` 居中限宽，约 65–75ch；长说明文本不跨满屏。目录页列表同样限宽 840dp 但起始对齐，使列表首列与网格首列共享基线；其余列表页居中。
- **APCA 补充评估（VIS-G13）**：当前以 WCAG 2.1 AA（4.5:1 文本 / 3:1 非文本）作为强制门禁；APCA 仅作为后续可选参考，不替代现有自动断言。
- **品牌展示背景（VIS-B27）**：采用暖纸编辑（浅色）与深墨影院（深色）两套背景；其余 8 种展示背景（void/frosted/fluid/spotlight/analog_liquid/led_matrix/iridescent/morning/clinical）不纳入应用内视觉，避免玻璃/流体效果与无渐变原则冲突。

## 10. 变更记录

| 版本 | 阶段 | 内容 |
|---|---|---|
| 2.42 | verified | 第四十轮验收：授权入口与已授权文件夹列表的焦点与播报收敛（入口消失按实际焦点状态重试交还稳定按钮、移除后焦点交还首行或稳定按钮、移除按钮带目录名可访问名称、移除结果播报），目录名剥离存储卷前缀，歌词节已关联时仍展示已授权文件夹列表，golden 覆盖清单按实际矩阵改写 |
| 2.41 | verified | 第三十九轮验收：外挂字幕/歌词自动匹配授权入口仅在无关联、目录可定位且未被已授权树覆盖时展示并附选择范围说明，已授权文件夹列表可移除，授权失败/选错文件夹/选择器缺失/未命中各有独立提示，文案统一为「文件夹」；golden 截图回归扩至 72 张并固定设置概览版本号 |
| 2.40 | verified | 第三十五轮验收：目录 Lazy 状态不再用 Saver 保存，位置只取自滚动记忆（键变化与配置重建都以锚点行或记忆位置新建状态），避免布局来回切换时命中过期保存态 |
| 2.39 | verified | 第三十四轮验收：目录滚动恢复收敛为单一机制——Lazy 状态以 `scrollKey` 为输入与保存键创建，布局切换与换目录首帧直接落在锚点行或记忆位置，不再先回顶部再跳；写回等待首帧布局完成，锚点取首个可见媒体项键 |
| 2.38 | verified | 第三十三轮验收：目录列表限宽 840dp 并起始对齐（单窗格与双窗格右栏均使列表首列与网格首列共享基线），滚动记忆按不含布局后缀的键保存布局形态与首个可见媒体 id 锚点，布局切换时按锚点定位而不复用另一形态的条目索引 |
| 2.37 | verified | 第三十二轮验收：双窗格滚动与对齐修正——`scrollKey` 末段区分双窗格与单栏使右栏与单栏列表的条目索引基准不混用，左栏仅在路径相对上一次组合变化时重置滚动（配置重建与返回页面保留位置），右栏列表不限宽居中使首列与网格同样距分隔线一个栅格间距，左栏在字体倍率 ≥1.3× 加宽 56dp 且子文件夹计数允许两行 |
| 2.36 | verified | 第三十一轮验收：展开宽度目录双窗格改为「子文件夹导航 | 当前目录媒体」模型——左栏复用 `SubfolderListRow` 导航语义进入子目录并保留面包屑/返回上级、切换目录重置左栏滚动、多选隐藏面包屑与返回上级，右栏复用单栏网格/列表与筛选 header 且与单栏同源 `uiState.items`、不重复叠加起始安全区并保持分隔线两侧间距对称，无子文件夹/搜索态收起左栏，有子文件夹无直属媒体展示引导空态；移除 detail 选中模型与返回清空分支 |
| 2.35 | verified | 第二十七轮验收：同步半折态 48dp `primaryOnly` 紧凑主播放键（底栏与净距上方不重叠，空间不足隐藏中心控制组、音频 tabletop 复用同一 placement/compact 判定）、静音 HUD「已静音」文案与 `VolumeX` 图标（键盘/音量手势/弹层一致）、键盘播停 HUD、tabletop 音频歌词区按实测剩余高度（weight）滚动且视口至少容纳一行当前歌词并支持整块上区滚动兜底 |
| 2.34 | verified | 第二十五轮验收：字幕绿色提亮为 `#FFC8E6C9`（对 `SubtitlePreviewBackground` `#5E5953` 约 5.16:1，白/黄/琥珀/绿四色均 ≥4.5:1、黑色描边 ≥3:1），`SettingsRound22GateTest` 与 `PaletteContrastTest` 收紧四色预览对比度门禁；多形态预览保真：首页文件夹网格复用 `ScreenLayoutPolicy.gridColumns` 真实列数并在 ≥600dp 接入 `HomeNavigationRail`，设置概览经共享 `SettingsOverviewPreviewContent` 复用真实 `settingsOverviewGroups`、摘要生成、`SettingsEntryRow` 与搜索框（首页明确为组件级样张）；文档同步 2.33 隐藏标签槽为 `appColors.hiddenLabelSlotColor`、通知小图标描边为 `@android:color/white` |
| 2.33 | verified | 残余清单批次：固定透明度派生色收敛为 `Color.kt` token（主题迷你样张主/次线条、`scrimColors`、`disabledOverlayTint`、`emphasizedOverlayText`、`scrubThumbHalo`、`abLoopHighlight`），`DesignSystemGateTest` 禁止界面新增 `copy(alpha = …)`（仅 `AppFocusIndication` 动画白名单），`PaletteContrastTest` 锁定派生 token 取值，`AppOutlinedTextField` 隐藏标签槽改用 `appColors.hiddenLabelSlotColor`；通知/磁贴/小组件六个系统表面图标统一为 Lucide 24dp/2dp 圆角描边并同步 `AppIcons` 命名与路径来源头注释，`ThemeResourceConsistencyTest` 增加表面图标门禁；新增 `FormFactorPreviews.kt` Phone/Foldable/Tablet/Desktop 四档 16 个多形态预览覆盖首页文件夹卡、目录列表行、设置概览与播放控制层 |
| 2.32 | verified | 第二十四轮验收：字幕预览改中灰暖调纯色底 `SubtitlePreviewBackground`（删渐变与 `SubtitlePreviewBackdropDim`）并登记 §2.1；设置概览高级设置摘要去语言前缀、用紧凑分隔符且三字段摘要恒允许两行；高级设置语言分组标题升 `titleMedium`/`textPrimary` 并去重「应用语言」；冷进程通知取消等待 `commit` 写盘后再 finish；挂件/磁贴后台播放通知权限待引导标记持久化并在消费或响应后清除 |
| 2.31 | verified | 第二十三轮验收：字幕预览样张改亮画面并新增 SubtitlePreviewBackdropDim 使描边可辨、内联文字按钮统一继承 labelLarge、统计数值去重复、概览摘要带出应用语言并区分界面语言与轨道语言、比例选择器当前项 accent 与已选中语义、RTL 快退快进 HUD 镜像、宽屏 Hero 显式定高 |
| 2.30 | verified | 第二十二轮验收：同步首页顶栏搜索/导入/溢出网络媒体与底部导航设置入口、目录第二行排序/视图工具栏、导入权限页主次按钮与当前文件夹卡 `surfaceElevated`、高级设置应用语言入口与长按倍速无嵌套描边；媒体库统计文件夹专用复数、应用图标选中卡勾选徽标、备份确认列出应用语言、字幕无背景/描边真透明与琥珀色替换青色 |
| 2.29 | verified | 第二十一轮验收：设置备份导出/导入按钮进行中文案与加载/读屏状态、设置概览首块顶留白收敛 8dp、字幕预览标题统一 titleMedium、统计视频/音频值资源占位符化、媒体库统计后台 flowOn 聚合、设计规范与实现同构（播放器遮罩 token、Hero 顶部无百分比、导入分组无描边、竖屏音频封面上限 256dp、按压覆盖层覆盖导航项、主题卡 controlBorder 注释） |
| 2.28 | verified | 第二十轮验收：统一 AppFocusIndication 按压覆盖层并禁用 ripple、空态唯一救援动作统一 AppPrimaryButton、SectionHeader 标题权重与 meta 大字号下移、步进按钮语义与 RTL 进度/气泡、播放器 modalVisible 单宿主、PlayerView 释放解绑、PlaybackService 全路径非粘性、设置等宽分段与搜索分词 |
| 2.27 | verified | 第二十轮验收：设置搜索按空白分词与中文复合词覆盖、倍速范围/双击步长等宽分段与窄宽大字号降列、字幕概览带标签摘要、单向系统设置跳转 suppressPause=false 保留后台暂停、设计规范芯片 tonal 与 48dp 基线对齐实现 |
| 2.26 | verified | 第十九轮验收：Snackbar 按钮独立语义、标签/弹层焦点归还与窗口焦点管理、步长/倍速芯片/底栏定时自适应大字号窄屏、音频控制组紧凑布局、列表与卡片共享焦点环、输入框占位居中、导入失败中性化、设置摘要与关于操作主次、播放页隐藏更新横幅 |
| 2.25 | verified | 第十九轮验收：应用图标已应用样式偏好改为 lazy(SYNCHRONIZED) 首次 IO 读写时获取、关于摘要改「备份与数据」并将「重置 / reset」归入高级设置关键词、恢复默认按钮复用 AppSecondaryButton(destructive = true)、关于页 GitHub 打开改主操作且与复制按钮等宽、warning/error 语义与首页文件夹卡/子文件夹卡无描边 shapes.large 同步实现 |
| 2.24 | verified | 第十八轮验收：设置入口行统一复用 SettingsEntryRow、图标样式大字号单列、设置搜索关键词与结果数播报、非危险操作去红、相邻操作按钮 ≥8dp、选项组标题间距统一、多按钮空态等宽、播放步长按钮回归 52dp、顶栏/标签计数等宽、进展文案与 RTL 箭头修正 |
| 2.23 | verified | 残余清单批次：设置概览搜索、关于页许可全文与可聚焦入口、隐藏恢复撤销与空态来源、Room v6 查询索引、五页滚动内容内边距（可滚到系统栏后）、统一进度比例函数、移除未用依赖、Gradle Wrapper 校验和 |
| 2.22 | verified | 第十七轮收口：搜索空库直达导入、输入框标签槽固定高度与内置返回释放焦点、更新/备份文案中性化与离线关闭引导、忽略按钮非危险色、隐私文案再收敛、主题网格大字号单列、FilterToggleChip 勾选线索、侧栏选中配色、返回焦点统一校验兜底、设置二级页滚动保持、导入扫描进度、首页文件夹移除撤销 |
| 2.21 | verified | 第十七轮验收同步：搜索空库主按钮直达导入、输入框预留标签行高保持高度稳定并内置 TV/键盘 Back/Escape 释放焦点、更新下载与备份导入统一中性错误文案（技术码仅记日志）、离线模式提供关闭入口与说明、忽略确认改 accent 主色、隐私说明收敛为普通用户表述、音量磁吸同步 0%/100%/300% 与主题卡改 Role.Button 无独立选中态 |
| 2.20 | verified | 浅色观感与可辨性收口：controlBorder 改按调色板回混至约 3.2:1（避免 textTertiary 过重深边）、未选可点主题/图标卡用 controlBorder、底部导航选中态改 accent 指示器 + onAccent 图标提高对比、设置通知未开启状态改中性 textTertiary |
| 2.19 | verified | 无障碍与 Compose 收口：填充输入框叠加共享焦点环、选中芯片补勾选标记与紧凑内边距、底部导航/侧栏大字号 heightIn 与两行、设置摘要大字号两行、关于页隐私标题 heading、设置根焦点改非快照持有器、弹层媒体信息展开旋转保留、横屏音频安全区与预算 |
| 2.18 | verified | 设计/验收收口：音量 ≤100% 直通不改写采样、应用级与启动页图标统一黑框白芯、更新通知权限引导与失败重试/取消复位、播放服务随机会话 ID 与活跃校验、外观三段单一选中模型、输入框空值仅占位提示、标签删除图标中性、多选操作栏 FlowRow、隐私说明去术语 |
| 2.17 | verified | 设计收口：更新安装不兼容自动静默与中性文案、隐藏后目录状态修正、历史筛选分组换行、浅色 accentContainer 区分 tonal 选中态、目录筛选分组排版、播放器工具两列等宽/菜单图标槽对齐/音量增益中性色/音频封面 256dp 居中 |
| 2.16 | verified | 细节打磨：英文分隔符尾随空格修正、外观主题/图标文案精简防截断、Snackbar 四周内缩浮动呈现 |
| 2.15 | verified | 友好容错与去横向筛选条：八页加载错误空态与播放器错误视图中性化（不留红色告警，表单校验/危险确认保留 error）；收藏与历史筛选由横向滚动改为 FlowRow 换行 |
| 2.14 | verified | 设计三批精修：设置概览三分组（观看/媒体库/其他）与单行摘要、外观页系统/浅色/深色三段选择、底部导航 64dp、控制层自动隐藏对齐 5000ms（ui-research 调研结论） |
| 2.13 | verified | 现代设计升级二期：输入框改填充式、芯片选中改 tonal、关于页几何品牌标记；首页合并收为行尾文字、清空改中性色、单类型文件夹单图标、目录筛选可折叠、视频顶栏两行元数据、音频封面自适应与占位徽章；补充克制降噪/直觉交互/严格对齐/轻量操作/一级概览二级操作/友好容错六条原则 |
| 2.12 | verified | 现代设计升级一期：外观主题精简为 Zinc 浅/深双卡，设置概览改为单容器发丝分组列表；首页/目录卡片去描边改底色与 16dp 圆角，底部导航短标签单行紧凑；播放器手势提示移至顶栏下方并精修控制/音频/弹层视觉；关于与帮助页去卡片墙 |
| 2.11 | verified | 用户追加设计原则：分隔由弱到强（外框只留给可操作对象）、位置固定承担含义、同类信息成块与长内容独占行、组件匹配信息类型；同步默认图标黑框白芯、音量上限 300%、更新下载与后台播放通知规范 |
| 2.10 | verified | 第十三轮验收同步：TV 过扫描已由 `AppNavHost` 全局接入全部非播放页（播放器内部处理，独立窗口/弹层经安全区助手补齐），同步过扫描段落描述 |
| 2.9 | verified | 第九轮复验修复：页面焦点成功判定改用 onFocusChanged 实际焦点状态并修正 requestFocus isSuccess 恒真；软件更新/关于页更新卡禁用态保留可聚焦状态行与 GitHub 回退并恢复重聚焦；帮助页条目补共享焦点环；目录页搜索展开经 rememberSaveable 保留且仅路径变化收起；导入已选文件夹清单使用相对根路径；目录排序按钮补 stateDescription；网络媒体清空最近确认改用 error 色；播放列表导入确认弹窗限高可滚动并折叠大字未匹配标题；六页全屏空态/错误态去除重复 imePadding；设置页应用图标切换移至 IO 线程并保留加载/回滚提示 |
| 2.8 | verified | 第七轮复验修复：弹层 contentWindowInsets 仅底部安全区；导入受限空态补选择更多视频/去设置入口；liveRegion 迁至 Text/合并语义节点并加源码门禁；更新横幅阶段播报与计费网络重试确认；大字体主题卡单列与多行标题；目录筛选分组语义与面包屑/筛选行移入列表首项；导入权限页 safeDrawing；小字号统一 Medium；搜索历史位置撤销与订阅感知库观察；标签合并 mergeId 定向撤销与 Loading/Error 重试；历史/收藏 Error+重试与按状态 key 重聚焦；备份超限专门文案；隐藏空态返回设置；网络媒体删除撤销与标题保留；设置页离线模式重复同步早返回 |
| 2.7 | verified | 第六轮复验修复：导入搜索/标签空态避让 bottomInset/IME 并可滚动；继续观看改用 MediaWatchStatusPolicy.isUnfinished 且手动标记播完推进下一项；搜索/历史/收藏按目标 id/查询定向撤销；搜索观察库同步播放进度；TV/键盘菜单初始聚焦与提交保焦；隐藏页失败重试恢复焦点；历史/收藏派生链注入 computationDispatcher；目录/导入滚动仅 key 变化时恢复并持续保存；六页 Scaffold safeDrawing 与首页 Rail 安全区去重；导入搜索 16dp 栅格、禁用态 textTertiary、FolderCoverMosaic 去双描边与最近播放大字号标题换行 |
| 2.6 | verified | 文档与代码同构校正：补齐 15 档字体角色与品牌偏移说明、次按钮描边改为 `controlBorder`、设置页 11 态与播放器顶栏实际按钮、强调色允许清单、下拉菜单阴影例外、42 张主题巡检基线说明与进度气泡 76/188dp 尺寸；版本元数据与变更记录倒序纳入 `scripts/docs-gate.py` 校验 |
| 2.5 | verified | TV 10-foot 适配：焦点环 TV/键盘增强（3dp + 2dp 双圈 + 16% 焦点底色，手机不变）、TV 字号 ×1.2（总倍率 2.0× 封顶）、32dp/24dp 过扫描安全边距 helper 并接入播放器与搜索页、TV 隐藏画中画/横竖屏入口、播放器遥控器媒体键/Info 键消费、文本输入 Back/Escape 先释放焦点 |
| 2.4 | verified | 补齐 v27/v31 纯黑 OLED 启动与导航栏资源；Hero 遮罩 token 化并提亮至单调深遮罩、白底深字主按钮与 `overlayAccent` 对比保证；焦点环内圈 2dp 修复 accent 实底可见性；`surfaceHigh/Elevated` 配对与高对比模式门禁；`mediaPrimaryButtonColors` 播放器主键配色 token；PaletteContrastTest 新增真实遮罩合成与资源一致性测试 |
| 2.3 | verified | 三款可切换桌面图标（浅色原版/深色反色/黑框白芯含实心黑色播放三角）；文档台账同步至 v0.8.7 |
| 2.2 | verified | 建立 AppLayout/AppList/AppCard/AppSettingsLayout/AppPlayerLayout 页面语义 token 与门禁；新增路由分层转场、设置二级页转场、播放器路由过渡与横竖屏旋转反馈；缩略图时间轴预加载与磁盘/内存缓存；首页文件夹分组/合并/展开与移除重导入继承账本；自动更新冷启动检查/自动下载/安装请求 |
| 2.1 | verified | 收敛 Motion/IconSize/ControlColors/MediaOverlayTokens，补充非文本对比度、图标白名单与无障碍门禁；验收清单补齐动态字号、主题巡检、非文本对比、图标对比；新增系统辅助功能适配说明；补充 §9.4 平面层次、阴影例外与替代手法库，新增 §1.4 Token 三层架构说明与 §9.5 空态/小字号/多窗口说明与 §9.6 技术选型评估记录 |
| 2.0 | draft | 九套无蓝主题、4dp 间距、圆角与组件规范初版 |
