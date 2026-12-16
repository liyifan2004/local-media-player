# 设计系统规范（local-media-player）

> 适用于全部页面、弹层与播放器控件。新增界面必须先读取本规范并复用既有 Token 与 `ui/components` 组件。

## 1. 设计方向与借鉴来源

气质：**克制的深色媒体工具**。内容优先、单强调色、少装饰、清晰层级；现代但不追逐装饰潮流，长时间观看不疲劳。

| 参考对象 | 借鉴的做法 | 在本项目的落地 |
|---|---|---|
| Material 3（Google） | 深色表面层级、标准顶栏与底部弹层、Selectable/Switch 语义 | `ui/theme/*` 令牌、`AppTopBar`、`ModalBottomSheet`、`ChoiceChip`、`SwitchRow` |
| VLC for Android / Just Player / mpv | 播放控制只保留必要层级；进度条与时间信息清晰；控制层自动隐藏 | 单一白色主播放键 + 深色实色圆底次级键、底部进度/工具行、3.5s 自动隐藏 + 播放器遮罩 |
| Plex / Jellyfin / Infuse | 内容卡片以真实缩略图与标题为主，元信息克制，角标只承载时长与进度 | 首页 Hero、最近播放、封面拼图文件夹卡、目录网格/列表媒体卡 |
| Spotify / Apple Music | 音频页以封面与标题为视觉中心，控制靠近底部便于拇指操作，大数值使用清晰字阶 | 音频页居中封面 + 标题 + 靠近底栏的控制组；倍速/音量弹层的大数值与滑杆层级 |
| YouTube 移动端 | 缩略图时长角标、续播进度条、进度拖动实时时间提示 | `DurationBadge`、`PlaybackProgressBar`、`PlayerSeekBar` 拖动时间气泡 |

不复制第三方代码，仅借鉴公开交互惯例与信息架构，并统一收口为本项目 Token 与组件。

## 2. 设计原则

1. **内容优先**：缩略图、封面、标题占主导；控件只在需要时出现（视频控制层 3.5 秒无操作自动隐藏并隐藏系统栏）。
2. **克制装饰**：不使用装饰性彩色渐变、无意义的圆角卡片堆叠、毛玻璃描边或彩色图标；层级主要靠**表面色阶、字号字重、间距**建立。
3. **单一强调色**：`accent` 只用于主操作、选中态、播放进度与激活图标；`warning` 只用于音量增益提示与提醒；`error` 只用于错误与危险操作。
4. **触控与可达性**：图标按钮、按钮、进度条、底部工具按钮至少 48dp 触控高度；选项芯片至少 44dp；正文与辅助文字对比度达 WCAG AA；可选项暴露选中语义。
5. **同一语言**：所有页面复用同一套顶栏、区块标题、按钮、空状态、面包屑与选项芯片；横竖屏只改变布局密度，不改变语义。

## 3. 色彩系统（Tailwind CSS v3 官方色板）

每个主题 = 一套 Tailwind 中性色阶（Slate / Zinc / Stone / Gray）负责背景、表面、文字与边框 + **单一强调色**（Sky / Blue / Amber / Teal）。

| 主题 | 中性色阶 | 强调色 | 定位 |
|---|---|---|---|
| 极光夜色 Aurora（默认） | Slate | Sky | 冷灰底 + 天蓝强调 |
| 曜石纯黑 Obsidian | Zinc | Blue | 近黑省电高对比 + 蓝色强调 |
| 暖琥珀 Amber Dusk | Stone | Amber | 暖灰低蓝光 + 琥珀强调 |
| 青瓷薄雾 Jade Mist | Gray | Teal | 中性灰 + 青绿强调 |

### 3.1 语义 Token（`ui/theme/Color.kt`）

| Token | 用途 | Aurora | Obsidian | Amber Dusk | Jade Mist |
|---|---|---|---|---|---|
| `background` | 页面底色（中性 950） | `#020617` | `#09090B` | `#0C0A09` | `#030712` |
| `surface` | 卡片、列表容器、底部弹层基底（900） | `#0F172A` | `#18181B` | `#1C1917` | `#111827` |
| `surfaceElevated` | 次级控件底、输入区、弹层内未选项、图标容器、分隔线（800） | `#1E293B` | `#27272A` | `#292524` | `#1F2937` |
| `surfaceHigh` | 轨道底、开关关闭轨道、强按压层（700） | `#334155` | `#3F3F46` | `#44403C` | `#374151` |
| `outline` | 细描边：次按钮边框、主题卡边框、主题卡未选边框（700） | `#334155` | `#3F3F46` | `#44403C` | `#374151` |
| `accent` | 主操作、选中、进度、激活图标（强调色 400） | `#38BDF8` | `#60A5FA` | `#FBBF24` | `#2DD4BF` |
| `onAccent` | 强调色上的文字/图标（950） | `#082F49` | `#172554` | `#451A03` | `#042F2E` |
| `accentContainer` | 选中行/选中卡/标签的强调容器底（强调色 950） | `#082F49` | `#172554` | `#451A03` | `#042F2E` |
| `onAccentContainer` | 强调容器上的文字（强调色 100） | `#E0F2FE` | `#DBEAFE` | `#FEF3C7` | `#CCFBF1` |
| `warning` | 音量 >100% 软件增益提示（Amber 400；暖琥珀主题用 Orange 400 区分） | `#FBBF24` | `#FBBF24` | `#FB923C` | `#FBBF24` |
| `error` | 错误与危险操作（Red 400） | `#F87171` | `#F87171` | `#F87171` | `#F87171` |
| `textPrimary` | 标题、正文强调（中性 50） | `#F8FAFC` | `#FAFAFA` | `#FAFAF9` | `#F9FAFB` |
| `textSecondary` | 次要文案、未选选项、列表元信息（中性 300） | `#CBD5E1` | `#D4D4D8` | `#D6D3D1` | `#D1D5DB` |
| `textTertiary` | 辅助说明、计数、路径、占位（中性 400） | `#94A3B8` | `#A1A1AA` | `#A8A29E` | `#9CA3AF` |

### 3.2 对比度约定

- 三级文字全部使用中性 300/400，确保最小对比度：`textSecondary` 在 `surfaceElevated` 上 ≥ 9.8:1；`textTertiary` 在 `surfaceElevated` 上 ≥ 5.7:1、在 `background` 上 ≥ 7.8:1（满足 WCAG AA 正文 4.5:1）。
- `accent` 在 `background` 上 ≥ 7.8:1；`onAccent` 在 `accent` 上 ≥ 5.7:1；`accent` 在 `accentContainer` 上 ≥ 5.7:1。
- 不使用 `accent` 作为 `surfaceHigh` 之上的小号正文颜色。

### 3.3 使用约束

- 通过 `appColors` 取色；禁止在界面写裸色值。仅媒体叠加层允许使用中性黑/白透明色（`Color.Black/White` 加 alpha）实现可读性遮罩。
- **描边克制**：常规内容卡片不使用边框，仅靠 `surface` 与 `background` 色差分层；`outline` 用于次按钮、未选主题卡和系统控件；播放器控件不使用玻璃描边。
- **渐变克制**：仅媒体图片/视频上的中性黑色遮罩允许线性渐变，用于保证白字与控件可读；其余界面不使用渐变。
- `AppColors.toColorScheme()` 把 Token 映射到 Material3 `ColorScheme`（含 `surfaceTint = surface`、`inverseSurface = surfaceElevated`），系统组件与自定义 Token 一致。

## 4. 字体与排版（`ui/theme/Type.kt`）

系统无衬线字体（中文由系统回退），标题统一使用 SemiBold（不再全站 Bold）。

| 样式 | 字号 / 行高 / 字重 | 典型用途 |
|---|---|---|
| displaySmall | 32 / 38sp SemiBold，-0.4sp | 弹层大数值（倍速、音量百分比） |
| headlineSmall | 22 / 28sp SemiBold，-0.2sp | Hero 标题、音频页标题 |
| titleLarge | 20 / 26sp SemiBold，-0.1sp | 顶栏页面标题、弹层标题 |
| titleMedium | 16 / 22sp SemiBold | 区块标题、文件夹名、空态标题 |
| titleSmall | 14 / 20sp SemiBold | 卡片/列表标题、行标题、弹层按钮 |
| bodyLarge / bodyMedium | 15 / 22 · 14 / 20sp Normal | 说明正文、弹层说明 |
| bodySmall | 12 / 17sp Normal | 元信息、辅助说明、路径 |
| labelLarge | 14 / 18sp SemiBold | 主/次按钮、面包屑、芯片 |
| labelMedium | 12 / 16sp Medium | 标签、工具按钮文字、胶囊文本 |
| labelSmall | 11 / 14sp Medium | 时长角标、弹层范围标签、小计数 |

- **等宽数字**：所有时间、时长、进度、倍速、音量百分比与计数使用 `TextStyle.tabular()`（`fontFeatureSettings = "tnum"`），防止刷新抖动。
- 标题层级不超过三档：页面标题 `titleLarge` → 区块标题 `titleMedium` → 卡片标题 `titleSmall`；正文与辅助信息用字号和 `textSecondary / textTertiary` 区分。

## 5. 间距、圆角与触控尺寸

### 5.1 间距（`ui/theme/Spacing.kt`）

间距与内边距引用 `Spacing` 基础阶梯（4dp 网格：`s4 / s8 / s12 / s16 / s20 / s24 / ...`）或语义 `AppSpacing`：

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

页面结构：页面左右 16 → 大区块 24 → 卡片内 16 → 行内 4–8。控件固定尺寸（顶栏高度由 `TopAppBar` 决定、按钮 48dp、图标 16–24dp、缩略图比例）以具名 dp 表达。

### 5.2 圆角形状（`AppShapes = MaterialTheme.shapes`）

| Token | 值 | 用途 |
|---|---|---|
| extraSmall | 8dp | 时长角标、小图标容器、面包屑点击态、工具按钮按压态 |
| small | 12dp | 按钮、缩略图、列表行、分隔选项片、次级容器 |
| medium | 16dp | 内容卡片、文件夹卡、空态图标容器、音频封面 |
| large | 20dp | 首页 Hero 卡片 |
| extraLarge | 28dp | 对话框、底部弹层 |
| CircleShape | 全圆角 | 选项胶囊、圆形图标按钮、主播放键 |

### 5.3 触控目标

- 顶栏图标按钮、主/次按钮、底部工具按钮、进度条热区、更多菜单按钮：48dp。
- 选项芯片（`ChoiceChip`）：最小高度 44dp；定时选项行最小高度 52dp。
- 主播放/暂停按钮 72dp；快进/快退步长按钮 52dp；上一个/下一个 48dp。

## 6. 通用组件（`ui/components`）

| 文件 | 组件 | 使用页面 |
|---|---|---|
| `AppTopBar.kt` | `AppTopBar`：统一顶栏，可返回、可选副标题、右侧 `IconButton` 操作区（无圆形外框） | 首页、设置、导入、目录 |
| `AppButtons.kt` | `AppPrimaryButton`（实色强调、加载态、前置图标）、`AppSecondaryButton`（`surfaceElevated` + `outline` 1dp） | 首页空态/Hero、导入、目录空态、播完/错误弹层 |
| `SectionHeader.kt` | `SectionHeader`：`titleMedium` 标题 + 可选 `bodySmall` 计数（无装饰色条） | 首页、目录、导入、设置 |
| `BreadcrumbBar.kt` | `BreadcrumbBar`：横向滚动路径，当前层级 `textPrimary` SemiBold，父级可点并自动滚到末尾，无外框 | 目录页（子目录）、导入页（子目录） |
| `EmptyState.kt` | `EmptyState`：图标容器 + 标题 + 说明 + 可选操作 | 首页空库、目录空/不存在、导入权限/扫描/错误、播放器加载失败 |
| `ChoiceChip.kt` | `ChoiceChip`：单选芯片/分段选项，选中 `accent` 实色 + `onAccent`，未选 `surfaceElevated` + `textSecondary`，`Role.RadioButton` 语义 | 设置页选项、倍速预设、音量预设 |
| `MediaThumbnail.kt` | `MediaThumbnail`：内存首帧 + 异步加载淡入，`surfaceElevated` 占位与类型图标，默认 12dp 圆角 | 首页、目录、音频封面 |
| `MediaBadges.kt` | `DurationBadge`（黑底 64% 白字等宽时长）、`PlaybackProgressBar`（4dp 进度条，可指定轨道色） | 最近播放、目录网格/列表、Hero |
| `PlayerSeekBar.kt` | `PlayerSeekBar`：48dp 热区；20% 白底轨、36% 白缓冲、`accent` 已播；滑块常态半径 6dp、拖动 8dp + 光晕；拖动时轨道加粗至 6dp 并在上方显示 76dp 时间气泡；带「播放进度」内容描述与 `progressBarRangeInfo` 语义 | 播放器底部控制栏 |
| `PlayerGestures.kt` | `PlayerGestureLayer`：单击/双击/长按/横纵拖动识别（300ms 单击延迟、touchSlop 方向锁定） | 播放器视频与音频页 |

## 7. 页面布局规范

### 7.1 首页
- `AppTopBar(title = "媒体库")`：右侧设置图标（`textSecondary`）与导入 `+` 图标（`accent`）。
- **继续观看 Hero**：`shapes.large`，竖屏高 216dp / 横屏 176dp；缩略图满铺 + 中性黑四段遮罩（顶部 52% → 12% → 36% → 90%）；顶部为 `accent` 圆点 + 「继续观看/接下来观看」与「已看 N%」；底部为标题、已看/还剩时间、进度条、`AppPrimaryButton`（继续播放/播放下一个）与深色半透明「下一个」按钮。
- **最近播放轨道**：横向 `LazyRow`，卡片宽 168dp、16:9 缩略图，右下 `DurationBadge`，底部续播进度条（黑色 40% 轨道），标题 `titleSmall`，元信息「已看到 mm:ss / 已看完」；轨道突破页面 16dp 栅格贴屏幕边缘裁切，首尾通过列表 `contentPadding` 保持 16dp 对齐。
- **已导入文件夹**：自适应双列（每列 ≥180dp）；卡片 `shapes.medium`，上部封面等比 1.5（单文件夹为 2.2）拼图（最多 4 格，不足补底色），右上 48dp 热区的更多按钮（32dp 半透明圆底 + 竖排三点）打开 `DropdownMenu`「从媒体库移除」；下部依次为文件夹名、位置说明（嵌套目录显示相对路径，顶层目录显示「内部存储」，根目录显示「内部存储根目录」）、分类计数；无覆盖文字与渐变遮罩。
- **空状态**：`EmptyState` +「导入文件夹」主按钮，垂直居中于顶栏下方内容区。

### 7.2 目录页
- 顶栏标题为导入文件夹名，副标题「共 N 个媒体文件」，右侧网格/列表切换图标。
- 面包屑仅在进入子目录后显示于顶栏下方，根目录不重复显示。
- 网格：子文件夹卡（`surface`、40dp 图标容器、名称、媒体/子文件夹计数）；媒体卡无外框，16:10 缩略图 + 时长角标 + 进度条，标题与「已看到 / 视频·音频 · 时长」元信息。
- 列表：子文件夹行与媒体行直接排在页面上（无逐行卡片边框），媒体行 112×63 缩略图 + 文本列；卡片/行点击为 12dp 圆角 ripple。
- 空目录与不存在目录使用 `EmptyState`，按路径层级提供「返回上一级」或「返回媒体库」。

### 7.3 导入页
- 权限页：`EmptyState`（锁图标）+「允许访问媒体」主按钮；永久拒绝时追加错误说明与「打开系统设置」次按钮。
- 根目录不显示面包屑；进入子目录后显示 `BreadcrumbBar`，点击任意父级跳转。
- 当前文件夹整夹选择卡：`surface`，选中后变 `accentContainer` 且文字切换 `onAccentContainer`；整行与 Checkbox 均可切换（被上级覆盖时禁用并说明）。
- 子文件夹放入一个 `surface` 分组容器，行间 1dp `surfaceElevated` 分隔线（起点 `s56` 与图标容器对齐）；每行 = Checkbox（切换选中）+ 可点击内容区（进入文件夹，含 40dp 图标容器、名称、计数、右箭头）。选中行背景 `accentContainer`，文字、箭头与图标容器（`accent` 16% 叠色）切换为强调色系。
- 直属媒体放入另一个 `surface` 分组容器，行高约 48dp：32dp 类型图标容器 + 标题 + 等宽时长。
- 底部操作栏**仅在有选中文件夹时出现**：`surface` 底栏 + 导航栏安全区，汇总「已选 N 个文件夹 / 共 M 个媒体文件 · 保留原有层级」+ 全宽 `AppPrimaryButton`（导入中显示加载态）；导入错误显示在按钮上方。

### 7.4 设置页
- 顶栏仅标题「设置」。
- 分组：外观 → 播放与手势 → 屏幕与后台，使用 `SectionHeader`，分组间距 24dp。
- 主题选择 2×2 卡片：卡片内 68dp 主题迷你预览（缩略图块、标题/副标题条、主/次按钮与续播进度条），右上角选中勾；`Role.RadioButton` 语义，选中主强调色描边 2dp。
- 倍速生效范围与双击步长使用 `ChoiceChip(shape = shapes.small, expand = true)` 等宽分段，不再使用对勾图标造成文字偏移。
- 长按倍速为 `surfaceElevated` 信息行（快进图标 + 标题 + 说明）。
- 开关卡片：整行 `toggleable(role = Role.Switch)`，Switch 自身不单独接收点击；行间细分隔线。
- 软件更新分组：`UpdateSettingsCard` 显示当前版本、检查/下载/等待 Wi‑Fi/就绪/错误状态；非就绪时提供「检查更新」次按钮，就绪时提供「立即更新到 vX」主按钮。
- 更新就绪弹窗：`UpdatePromptHost` 使用 `AlertDialog`（`surfaceElevated`、28dp 圆角），标题「新版本 vX 已就绪」，主操作「立即更新」、次操作「稍后」；首次缺少安装权限时文案说明将先前往系统设置授权。
- 不出现面向开发者的文案或文档路径。

### 7.5 播放器（视频）
```
顶栏（顶部黑色遮罩 + 状态栏安全区）
[返回] 标题 / 所在目录（不含重复文件名）        [定时] [画面比例] [所在目录]
中心控制组（可见控制层时叠加 30% 黑色遮罩）
[上一个 48] [◀◀ 10秒 52] [播放/暂停 72 白圆] [▶▶ 10秒 52] [下一个 48]
底栏（底部黑色遮罩 + 导航栏安全区）
[定时停止 · mm:ss]（仅定时生效时）
━━━━━━●━━━━━━ 48dp 热区 · 已播强调 / 缓冲 / 底轨 · 拖动时间气泡
00:14 / 02:00                             🔊 148%   ⚡ 1.5x
```
- 顶栏操作均为 48dp 无底色 `IconButton`（白色图标，激活定时为 `accent`）；文字与图标靠中性黑遮罩保证可读。
- 次级控制按钮为 `surfaceElevated` 实色圆底、无描边（不在高饱和画面上透出彩色玻璃感）；主播放/暂停为白色实心 72dp 圆，深色图标，全屏唯一最高视觉权重；快退/快进按钮内直接标注当前步长「N 秒」。
- 底部时间左对齐（当前时间 `labelLarge`，总时长 `labelMedium` + 64% 白）；右侧音量与倍速为 48dp 热区图标文字按钮，非默认值时分别以 `warning` / `accent` 着色提示激活。
- 定时生效时在进度条上方显示可点击状态行「定时停止 · 剩余时间」，不挤占底部工具行。
- 控制层显示且视频播放中 3.5 秒无操作后隐藏控制层与系统栏；拖动进度条、纵向手势、长按倍速、弹层打开或暂停时不隐藏。

### 7.6 播放器（音频）
- 背景为 `appColors.background`；顶栏不重复显示标题，仅保留返回、定时、所在目录图标。
- 竖屏：封面 196dp（`shapes.medium`）+ 标题 `headlineSmall` + 所在目录 + 控制组 + 进度条与时间/工具行作为一组，在顶栏下方的可用区域内整体垂直居中；整页控制始终可见（单击背景不隐藏控制层）。
- 横屏：左侧约 44% 宽度展示封面与标题，右侧居中控制组；封面尺寸按可用高度收缩（不小于 72dp），底部进度与工具行横跨全宽。
- 音频背景上次级圆钮使用 `surfaceElevated` 实色底，保证结构可见。

### 7.7 底部弹层
统一 `ModalBottomSheet`：`containerColor = surface`，`shape = shapes.extraLarge`，拖拽条 `outline`，内容区左右 20dp、底部 24dp + 导航栏安全区。

- **播放速度**：标题 + 作用域胶囊（`accentContainer`）；说明「0.25x–4x，步进 0.05x；长按画面临时 2x 加速」；48dp ± 微调按钮围绕 `displaySmall` 等宽速度值；滑杆 + 两端 `0.25x / 4x` 标签；10 档 `ChoiceChip` 预设；底部「恢复 1x」（等于 1x 时禁用）与「完成」。
- **播放音量**：标题 + >100% 时显示「软件增益」胶囊；说明「0–200%，超过 100% 时启用软件增益突破系统最大音量」；大号百分比（>100% 用 `warning`）与右侧「增益 ×1.48 / 标准范围」；滑杆与 0%/200% 标签（>100% 激活色为 `warning`）；0/50/100/150/200% 预设芯片；底部说明「系统音量由音量键单独控制，应用内音量叠加其上」与「完成」。
- **定时停止**：标题 +「到点自动暂停，息屏后依然生效」；选项行（15/30/45/60 分钟、播完当前媒体后停止）为左对齐标题的 `selectable` 行，选中态以 `accent` 文字 + 右侧 `accent` 对勾表达，不使用整行色块；已有定时时追加错误色文字行「关闭定时」。
- 弹层底部「恢复 1x / 完成」为 48dp 高度的文字动作，不用默认带内边距的 TextButton。
- 滑杆拖动、预设点击、微调按钮立即生效；弹层关闭（完成/下滑/返回）时提交当前倍速与音量设置。

### 7.8 终态与错误视图
- 播完弹层：全屏 70% 黑遮罩 + 360dp 限宽卡片（`surfaceElevated`，28dp 圆角），标题「播放完毕」、媒体标题、纵向全宽按钮——有下一集时主按钮「播放下一个」+ 次按钮「重新播放」，否则主按钮「返回媒体库」+ 次按钮「重新播放」。
- 播放错误弹层：84% 黑遮罩 + 卡片（标题「播放遇到问题」、原因说明、主按钮「返回媒体库」）。
- 媒体加载失败页：`EmptyState`（错误图标 + 错误容器色）+ 返回主按钮。

## 8. 手势与反馈

定义集中于 `ui/components/PlayerGestures.kt` 与 `domain/PlayerControlMath.kt`。

| 手势 | 区域/条件 | 行为 | 反馈 |
|---|---|---|---|
| 单击 | 视频画面任意处 | 显示/隐藏控制层（300ms 延迟区分双击） | 控制层与 30% 遮罩淡入淡出；隐藏时系统栏隐藏 |
| 单击 | 音频页画面 | 不改变控制层可见性 | 控件始终可见 |
| 双击 | 左侧 < 38% / 右侧 > 62% / 中间 | 快退 N 秒 / 快进 N 秒 / 播放暂停 | 触觉反馈 + HUD 文案 |
| 长按 | 画面任意处按住 ≥ 系统长按时长 | 临时 2x 倍速，松手恢复 | 触觉反馈 + 顶部提示条「2x 倍速播放中 · 松手恢复」+ 松手 HUD |
| 横向拖动 | 画面，水平位移优先 | 全屏宽度映射时长，松手 seek | HUD「mm:ss / 总时长」，进度滑块同步 |
| 纵向拖动（左半屏） | 起点在左侧 50% | 调节窗口亮度 1%–100%，离开恢复 | HUD：亮度图标 + 进度条 + 百分比 |
| 纵向拖动（右半屏） | 起点在右侧 50% | 调节应用内音量 0–200% | HUD：音量图标 + 进度条 + 百分比 |
| 拖动进度条 | 底部 48dp 进度条 | 按下即预览，拖动更新目标，松手 seek | 轨道加粗 + 滑块放大光晕 + 上方时间气泡 + 底部时间实时更新 |
| 双击画面比例按钮 | 顶栏画面比例图标 | 适应 / 铺满裁剪 / 拉伸填充循环 | HUD「画面 · 模式名」 |

- 拖动进度条或纵向调节期间暂停自动隐藏计时。
- 按钮与行均有 Material ripple；弹层打开时视频控制层暂停自动隐藏。
- 操作反馈文本具体可读（「快进 10 秒」「音量 149%」「倍速 1.5x」），不依赖纯图标闪烁。

## 9. 动效

| 场景 | 动效 | 时长 |
|---|---|---|
| 页面切换 | 淡入 + 轻微上滑 1/18；返回淡出 + 下滑 | 180–300ms |
| 控制层 / 顶栏 / 底栏 | 淡入淡出；中心控制组 0.92→1 缩放 | 140–180ms |
| 视频控制遮罩 | 淡入淡出 30% 黑 | 160–180ms |
| HUD | 淡入 + 0.9→1 缩放，停留 1.1s 后淡出 | 130–180ms |
| 缩略图加载完成 | 透明度 0→1 | 320ms |
| 导入选择态背景 | 颜色过渡 | 默认 spring |

## 10. 应用内音量与定时设计

- **应用内音量 0–200%**：0–100% 映射 `player.volume`；>100% 启用 `GainAudioProcessor` 对 PCM16 采样乘增益并削波保护，播放器音量保持 1.0；系统音量键独立叠加。弹层与 HUD 明确显示百分比、增益倍数与「软件增益」标签；底部工具按钮 >100% 以 `warning` 着色。
- **定时停止**：15/30/45/60 分钟或播完当前媒体后停止；以 `elapsedRealtime` 计算截止时间，每 500ms 刷新状态行；到点自动暂停并 HUD 提示；播完停止时播完弹层不显示「播放下一个」。

## 11. 设置项（SharedPreferences `app_settings`）

| 设置 | 选项 | 默认 | 生效位置 |
|---|---|---|---|
| 主题配色 | 极光夜色 / 曜石纯黑 / 暖琥珀 / 青瓷薄雾 | 极光夜色 | `LocalMediaPlayerTheme` 全局即时切换 |
| 倍速生效范围 | 仅当前音视频 / 全局记住倍速 | 全局记住倍速 | `SpeedScopePolicy` + 播放器初始化 |
| 双击步长 | 5 / 10 / 15 / 30 秒 | 10 秒 | 双击手势与中心快进/快退按钮 |
| 长按倍速 | 固定 2x | 2x | `PlaybackSpeedPolicy.LONG_PRESS_SPEED` |
| 视频播放时保持亮屏 | 开 / 关 | 开 | `PlayerScreen` keepScreenOn |
| 息屏 / 切后台继续播放 | 开 / 关 | 开 | `ON_STOP` 行为与前台服务 |

## 12. 实施映射

| 规范 | 代码 |
|---|---|
| 主题 Token、字体、圆角 | `ui/theme/Color.kt`、`Type.kt`、`Spacing.kt`、`Theme.kt` |
| 通用组件 | `ui/components/AppTopBar.kt`、`AppButtons.kt`、`SectionHeader.kt`、`BreadcrumbBar.kt`、`EmptyState.kt`、`ChoiceChip.kt`、`MediaThumbnail.kt`、`MediaBadges.kt`、`PlayerSeekBar.kt`、`PlayerGestures.kt` |
| Compose UI 仪器测试 | `app/src/androidTest/java/com/liyifan/localmediaplayer/ui/components/PlayerGestureLayerTest.kt`、`PlayerSeekBarTest.kt`、`.../player/PlayerSheetsTest.kt`、`PlayerFeedbackTest.kt`、`PlayerAudioLayoutTest.kt`、`.../settings/SettingsScreenTest.kt`、`.../flow/AppPlayerFlowTest.kt` |
| 首页 / 目录 / 导入 / 设置 | `ui/home/HomeScreen.kt`、`ui/folder/FolderScreen.kt`、`ui/importflow/ImportScreen.kt`、`ui/settings/SettingsScreen.kt` |
| 播放器编排与控件 | `ui/player/PlayerRoute.kt`、`PlayerScreen.kt`、`PlayerScreenEffects.kt`、`PlayerAudioLayout.kt`、`PlayerControls.kt`、`PlayerSheets.kt`、`PlayerStateViews.kt` |
| 播放规则与增益 | `domain/PlaybackSpeedPolicy.kt`、`VolumeGainPolicy.kt`、`SleepTimerPolicy.kt`、`SpeedScopePolicy.kt`、`PlayerControlMath.kt`、`playback/GainAudioProcessor.kt` |
| 横竖屏与列数策略 | `domain/ScreenLayoutPolicy.kt` |

## 13. 新增界面检查清单

1. 颜色只用 `appColors` / `MaterialTheme`，时间数字使用 `tabular()`。
2. 复用 `AppTopBar`、`SectionHeader`、`AppPrimaryButton/AppSecondaryButton`、`ChoiceChip`、`EmptyState`、`BreadcrumbBar`，不重新发明样式。
3. 卡片不随意加边框；不使用装饰性渐变、色条或多色图标；圆角只取 `AppShapes` 阶梯或 `CircleShape`。
4. 触控目标 ≥ 48dp（选项芯片 ≥ 44dp），图标按钮提供中文 `contentDescription`，可选控件使用 `selectable` / `toggleable` 语义。
5. 所有状态（空、加载、错误、禁用、选中、激活）都有明确视觉反馈；弹层关闭时提交修改。
6. 竖屏与横屏均不溢出、不遮挡；弹层卡片限宽。
7. 完成后同步本文件、`docs/feature-ledger.md`、README、架构文档与各级 `CLAUDE.md`。
