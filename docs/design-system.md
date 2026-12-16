# 设计系统规范（local-media-player）

> 版本：v1 · 2026-12-16 · 适用于全部页面与播放器控件。新增界面必须先读取本规范并复用既有 Token 与组件。

## 1. 调研与借鉴来源

| 参考对象 | 借鉴的成熟做法 | 在本项目中的落地 |
|---|---|---|
| Material 3 / Material 3 Expressive（Google） | 深色优先、动态色彩角色、圆角形状层级、状态层与触按反馈 | `ui/theme/Color.kt`、`Type.kt`、`Theme.kt`；全部控件基于 M3 组件并按 Token 覆盖 |
| MX Player / VLC for Android | 手势分区（左右双击快退/快进、左右半屏上下滑动调亮度/音量）、长时间隐藏控制层、横屏全屏沉浸 | `PlayerGestureLayer` + `PlayerControlMath` + 沉浸式系统栏 |
| Just Player / Nova Video Player（开源） | 简洁层级、轻量配色、长按临时倍速、进度条缓冲显示、设置项最小化 | 长按 2x、`PlayerSeekBar` 缓冲轨道、单页设置 |
| Netflix / YouTube 移动端 / Infuse | 内容优先的主视觉卡片、真实封面缩略图、继续观看入口、横向最近播放轨道、底部弹层式选项 | 首页 Hero 卡片、最近播放轨道、封面拼图、倍速/音量/定时统一 `ModalBottomSheet` |
| Android 系统媒体与省电习惯 | 媒体通知、前台服务、定时停止、深色 OLED 省电、低蓝光夜间模式 | `PlaybackService` 前台通知 + 唤醒锁、`SleepTimerPolicy`、曜石纯黑与暖琥珀主题 |
| 无障碍与可达性（WCAG / Android A11y） | 触控目标 ≥ 38–48dp、图标带 `contentDescription`、高对比文字、可配置步长 | 关键按钮 38–76dp；手势按钮均带中文描述；正文对比度为主/次/三级文字分层 |

不复制任何第三方代码；以上仅借鉴公开的交互惯例与信息架构，并统一收口为本项目自己的 Token 与组件。

## 2. 设计原则

1. **内容优先**：画面/封面/标题占主导，控件只在需要时出现；播放中 3.5 秒无操作自动隐藏控制层与系统栏。
2. **深色优先、可长时使用**：四套深色主题覆盖常规、纯黑 OLED、低蓝光暖色、低饱和青绿；无大面积纯白背景与高饱和闪烁。
3. **手势可预期**：同一手势在所有媒体类型与横竖屏下保持一致；手指按下即给出 HUD 反馈，松手才提交结果（拖动类）。
4. **状态自明**：任何设置与模式（倍速作用域、定时剩余、音量增益、主题、长按倍速中）在界面上都有可见反馈，不依赖记忆。
5. **同一语言**：圆角、间距、配色、图标尺寸、动效时长跨页面一致；横竖屏只改变布局密度，不改变语义。

## 3. 色彩系统（配色基准：Tailwind CSS v3 官方色板）

配色不做主观自创：**全部色值直接取自 Tailwind CSS v3 官方色板**（https://tailwindcss.com/docs/customizing-colors）。每个主题 = 一套 Tailwind 中性色阶负责背景/表面/文字/边框 + **单一强调色**负责主操作与选中态；不使用装饰性渐变、不堆叠多色渐变。

| 主题 | 中性色阶（Tailwind） | 强调色（Tailwind） | 定位 |
|---|---|---|---|
| 极光夜色 Aurora（默认） | **Slate** | **Sky** | 冷静清爽的冷灰底 + 天蓝强调 |
| 曜石纯黑 Obsidian | **Zinc** | **Blue** | 近黑省电高对比 + 蓝色强调 |
| 暖琥珀 Amber Dusk | **Stone** | **Amber** | 暖灰低蓝光 + 琥珀强调（夜间） |
| 青瓷薄雾 Jade Mist | **Gray** | **Teal** | 中性灰 + 青绿强调（安静低刺激） |

### 3.1 语义 Token 与 Tailwind 对应色值

| 语义 Token | 用途 | Aurora（Slate+Sky） | Obsidian（Zinc+Blue） | Amber Dusk（Stone+Amber） | Jade Mist（Gray+Teal） |
|---|---|---|---|---|---|
| `background` | 页面底色 / 最底层 | Slate 950 `#020617` | Zinc 950 `#09090B` | Stone 950 `#0C0A09` | Gray 950 `#030712` |
| `backgroundElevated` | 次级背景 | Slate 900 `#0F172A` | Zinc 900 `#18181B` | Stone 900 `#1C1917` | Gray 900 `#111827` |
| `surface` | 卡片、列表项、弹层基底 | Slate 900 `#0F172A` | Zinc 900 `#18181B` | Stone 900 `#1C1917` | Gray 900 `#111827` |
| `surfaceElevated` | 高亮卡片、底部弹层、占位底 | Slate 800 `#1E293B` | Zinc 800 `#27272A` | Stone 800 `#292524` | Gray 800 `#1F2937` |
| `surfaceHigh` | 胶囊按钮、次级选项 | Slate 700 `#334155` | Zinc 700 `#3F3F46` | Stone 700 `#44403C` | Gray 700 `#374151` |
| `surfaceHighest` | 最高层控件/按压态 | Slate 600 `#475569` | Zinc 600 `#52525B` | Stone 600 `#57534E` | Gray 600 `#4B5563` |
| `accent` | 主操作、选中、进度、图标强调 | Sky 400 `#38BDF8` | Blue 400 `#60A5FA` | Amber 400 `#FBBF24` | Teal 400 `#2DD4BF` |
| `onAccent` | 强调色上的文字/图标 | Sky 950 `#082F49` | Blue 950 `#172554` | Amber 950 `#451A03` | Teal 950 `#042F2E` |
| `accentContainer` | 强调色容器（头像底、选中卡） | Sky 950 `#082F49` | Blue 950 `#172554` | Amber 950 `#451A03` | Teal 950 `#042F2E` |
| `onAccentContainer` | 强调容器上的文字 | Sky 100 `#E0F2FE` | Blue 100 `#DBEAFE` | Amber 100 `#FEF3C7` | Teal 100 `#CCFBF1` |
| `accentBlue` | 同色系次级强调/保存态 | Sky 500 `#0EA5E9` | Blue 500 `#3B82F6` | Amber 500 `#F59E0B` | Teal 500 `#14B8A6` |
| `accentViolet` | 同色系浅阶（保留语义位） | Sky 300 `#7DD3FC` | Blue 300 `#93C5FD` | Stone 300 `#D6D3D1` | Gray 300 `#D1D5DB` |
| `accentWarm` | 功能暖色：音量增益、文件夹图标 | Amber 400 `#FBBF24` | Amber 400 `#FBBF24` | Amber 400 `#FBBF24` | Amber 400 `#FBBF24` |
| `accentMint` | 功能成功/继续状态点 | Emerald 400 `#34D399` | Emerald 400 `#34D399` | Emerald 400 `#34D399` | Emerald 400 `#34D399` |
| `textPrimary` | 标题与正文 | Slate 50 `#F8FAFC` | Zinc 50 `#FAFAFA` | Stone 50 `#FAFAF9` | Gray 50 `#F9FAFB` |
| `textSecondary` | 次要文案 | Slate 400 `#94A3B8` | Zinc 400 `#A1A1AA` | Stone 400 `#A8A29E` | Gray 400 `#9CA3AF` |
| `textTertiary` | 辅助说明/禁用说明 | Slate 500 `#64748B` | Zinc 500 `#71717A` | Stone 500 `#78716C` | Gray 500 `#6B7280` |
| `outline` | 边框/分隔线 | Slate 700 `#334155` | Zinc 700 `#3F3F46` | Stone 700 `#44403C` | Gray 700 `#374151` |
| `error` | 错误/危险操作 | Red 400 `#F87171` | Red 400 `#F87171` | Red 400 `#F87171` | Red 400 `#F87171` |
| `glass` / `glassStrong` / `glassBorder` | 视频上叠加层与边框（必要时） | 白色 10% / 20% / 18% 透明叠加 | 同左 | 同左 | 同左 |

### 3.2 使用约束

- **禁止装饰性渐变**：按钮、进度条、头像底、空态插画、主题预览均使用纯色 Token；不使用多色渐变叠加。
- **仅保留功能性中性遮罩**：视频/缩略图上为了让白色文字与控件可读，允许使用**黑色透明**自上而下遮罩（`Color.Black` 透明度渐变）与播放器顶部/底部黑色遮罩；遮罩不含任何彩色。
- **颜色承担固定语义**：`accent` 只用于主操作/选中/进度；`accentWarm` 只用于增益生效与文件夹语义；`error` 只用于错误与移除；不使用其他无依据颜色。
- 界面通过 `appColors`（`LocalAppColors`）或 `MaterialTheme.colorScheme` 取色，禁止在界面文件写裸十六进制色值。
- Material3 ColorScheme 由 `AppColors.toColorScheme()` 生成，保证系统组件（Switch、Dialog、Snackbar 等）与自定义 Token 一致。
- 静态校验：`ui/theme/Color.kt` 是唯一色值来源；新增颜色必须标明 Tailwind 色阶与语义。

## 4. 字体与层级

定义于 `ui/theme/Type.kt`（系统无衬线字体，中文回退由系统处理）：

| 样式 | 字号/行高 | 用途 |
|---|---|---|
| displaySmall | 34/40sp Bold，-0.6sp | 弹层大数值（倍速、音量百分比） |
| headlineSmall | 24/30sp Bold，-0.3sp | 主视觉标题、空态标题 |
| titleLarge | 20/26sp Bold | 页面标题、弹层标题 |
| titleMedium / titleSmall | 16/22 · 14/20 SemiBold | 卡片标题、列表标题 |
| bodyLarge / bodyMedium / bodySmall | 15/22 · 13/19 · 12/17 | 正文与说明 |
| labelLarge / labelMedium / labelSmall | 14 · 12 · 11 SemiBold/Medium | 按钮、胶囊、徽标 |

- 大标题使用负字距增加紧凑感；正文保持默认字距保证中文可读性。
- 时间与数字使用等宽感知的标签样式，避免倒计时/进度跳动。

## 5. 间距、形状与 4dp 网格

所有间距集中在 `ui/theme/Spacing.kt`：基础阶梯 `Spacing` 全部为 **4dp 的倍数**，界面只允许引用 `Spacing` 或语义 `AppSpacing`，不写任意 dp 间距。

### 5.1 基础阶梯（Spacing）

| Token | 值 | 主要用途 |
|---|---|---|
| `Spacing.s4` | 4dp | 极强关联：标题与副标题、图标与角标 |
| `Spacing.s8` | 8dp | 强关联：图标与文字、按钮组、胶囊内边距 |
| `Spacing.s12` | 12dp | 组件之间：网格/列表卡片间距、紧凑卡片内边距 |
| `Spacing.s16` | 16dp | 页面栅格基线、卡片内边距、模块之间 |
| `Spacing.s20` | 20dp | 底部弹层左右内边距 |
| `Spacing.s24` | 24dp | 独立大区块之间、弹层底部 |
| `Spacing.s28` | 28dp | 中大型容器内边距（少量） |
| `Spacing.s32` | 32dp | 列表底部安全留白、大空态间距 |
| `Spacing.s36`–`s56` | 36–56dp | 图标块/控件命中区/大按钮高度等容器尺寸 |
| `Spacing.s60`–`s176` | 60–176dp | 展示型容器尺寸（Hero、缩略图宽度等） |

### 5.2 语义间距（AppSpacing）与格式塔赋值依据

| 语义 Token | 值 | 格式塔原则 | 赋值对象（嵌套层级） |
|---|---|---|---|
| `tightGap` | 4dp | 接近性（强） | 标题↔副标题、主文案↔辅助文案、图标↔角标 |
| `inlineGap` | 8dp | 接近性（强） | 图标↔文字、按钮内图标↔文案、进度条标签 |
| `controlGap` | 8dp | 相似性 | 同级按钮/选项组之间（弹层预设胶囊、底部控件胶囊） |
| `cardGap` | 12dp | 接近性（中） | 同级网格卡片、列表项、搜索结果之间（属于同一集合） |
| `cardPaddingCompact` | 12dp | 共同区域 | 紧凑列表行/次级卡片内边距 |
| `cardPadding` | 16dp | 共同区域 | 卡片、设置分组、首页区块内部统一内边距 |
| `blockGap` | 16dp | 接近性（中弱） | 独立卡片/模块之间（设置页不同分组卡片） |
| `sectionHeaderGap` | 12dp | 连续性 | 区块标题与紧随内容之间的节奏 |
| `sectionGap` | 24dp | 接近性（弱） | 不同语义大区块之间（主题区→播放区→屏幕省电区） |
| `screenHorizontal` | 16dp | 连续性/对齐 | 全部页面左右栅格基线（首页、目录、导入、设置、播放器底栏） |
| `screenTop` | 4dp | 图底关系 | 顶栏下方首块内容起始 |
| `screenBottom` | 32dp | 图底关系 | 列表底部安全留白，避免最后一项贴底 |
| `sheetHorizontal` / `sheetBottom` | 20dp / 24dp | 图底关系 | 底部弹层内容内边距，使弹层浮于页面之上 |
| `sheetTitleGap` / `sheetOptionGap` | 4dp / 8dp | 接近性 | 弹层标题↔说明、选项之间 |

嵌套原则：**页面（16 外边距）→ 区块（24 分隔）→ 卡片（16 内边距）→ 卡片内行（8–12）→ 行内元素（4–8）**。外层容器永远不小于内层间距，形成清晰的视觉层级。

### 5.3 其他尺寸与形状

- 界面的图标、控件高度、圆角与装饰尺寸同样归整到 4 的倍数（仅边框与描边保留 1dp/1.5dp/2dp 细线）。
- 圆角阶梯：`8 / 12 / 16 / 24 / 28dp`（`AppShapes`）；卡片 16–24dp、缩略图 12–16dp、胶囊为全圆角、弹层 28dp。
- 触控目标：图标按钮视觉 40–52dp，主播放按钮 76dp；进度条热区高度 36dp；胶囊按钮垂直内边距 ≥ 4–8dp。
- 阴影极少，优先使用细边框 `glassBorder` 与层级背景色区分。

## 6. 布局与横竖屏

| 页面 | 竖屏 | 横屏 |
|---|---|---|
| 首页 | 2 列自适应网格，Hero 高 224dp，最近播放横向轨道 | 网格按宽度自动增列（`ScreenLayoutPolicy.gridColumns`，每列 ≥180dp），Hero 高 184dp，同屏显示更多内容 |
| 目录页 | 2 列网格 / 单列列表可切换 | 网格自动 4 列左右；列表保持单列；面包屑与顶栏不变 |
| 导入页 | 单列文件夹树 + 底部固定操作栏 | 单列自适应宽度，底部操作栏保持可达 |
| 播放器（视频） | 顶部标题栏、中心控制组、底部进度/胶囊；隐藏控制层时进入沉浸全屏 | 顶部与底部水平内边距增至 16dp，弹层与播完卡片最大宽度 460dp 不拉伸变形 |
| 播放器（音频） | 封面居中上方，标题/文件名在下，控制组居中 | 左侧固定 240dp 封面信息栏 + 右侧控制组居中，封面尺寸按高度压缩（`audioArtworkSizeDp`） |
| 弹层 | 底部 `ModalBottomSheet`，`skipPartiallyExpanded`，内容带导航栏安全区 | 同样从底部弹出，内容宽度跟随系统底部弹层规范 |

- 旋转由 `MainActivity` 的 `configChanges` 接管，不重建 Activity，状态（播放进度、倍速、定时、面板开关）保持连续。
- 所有页面使用 edge-to-edge：顶栏处理 `statusBarsPadding`，底部操作区/控制区处理 `navigationBarsPadding`。

## 7. 播放器控件布局

```
┌ 顶栏（中性黑色遮罩 + 状态栏安全区）──────────────────────────┐
│ [返回] 标题 / 相对路径                 [定时] [画面比例] [目录] │
└──────────────────────────────────────────────────────────┘
                    [上一个] [快退 N 秒] (播放/暂停) [快进 N 秒] [下一个]
└ 底栏（中性黑色遮罩 + 导航栏安全区）───────────────────────────┘
│ ━━━━━━━●━━━━━━━━━━━━ 缓冲轨道 · 实色已播 · 发光滑块 ━━━━━━━━ │
│ 00:36 / 02:00          [⏱ 14:58] [🔊 100%] [倍速 1.5x]      │
└──────────────────────────────────────────────────────────┘
```

- 图标按钮统一 `GlassCircleButton`：深色玻璃圆底 + 1dp 玻璃描边，禁用态透明度 32%。
- 播放主按钮白底深色图标，保持全屏最高视觉权重。
- 底部胶囊（定时/音量/倍速）统一 `#CC0B1118` 圆底，点击打开对应底部弹层；音量 > 100% 时音量图标与数值变暖色提示增益生效。
- 长按倍速中在顶部显示持久胶囊「2x 倍速播放中 · 松手恢复」。
- 播完弹层：主按钮「播放下一个」（若定时为播完停止或无下一集则显示「返回媒体库」），副按钮「重新播放」。

## 8. 手势规范

定义与判定集中在 `ui/components/PlayerGestures.kt` 与 `domain/PlayerControlMath.kt`；数学换算在 `PlayerControlMath` / `VolumeGainPolicy` 并有单元测试。

| 手势 | 区域/条件 | 行为 | 反馈 |
|---|---|---|---|
| 单击 | 画面任意处 | 显示/隐藏控制层（300ms 延迟用于区分双击） | 控件淡入/淡出；隐藏后视频进入沉浸系统栏 |
| 双击 | 左侧 < 38% 宽度 | 快退一个步长（设置可选 5/10/15/30 秒，默认 10） | HUD：「快退 N 秒」 |
| 双击 | 右侧 > 62% 宽度 | 快进一个步长 | HUD：「快进 N 秒」 |
| 双击 | 中间 38%–62% | 播放/暂停切换 | 主按钮图标切换 |
| 长按 | 画面任意处按住 ≥ 系统长按时长 | 临时 2x 倍速，松手恢复原倍速（不写入记忆速度） | 顶部持久胶囊 + 松手后 HUD「恢复 Nx 倍速」 |
| 横向拖动 | 画面任意处，水平位移优先 | 按整屏宽度映射整个时长，实时预览目标时间，松手 seek | HUD：「mm:ss / 总时长」；进度条滑块同步预览 |
| 纵向拖动（左半屏） | 起点在左侧 50% | 调节窗口亮度，范围 1%–100%，离开播放器恢复原亮度 | HUD：太阳图标 + 进度条 + 百分比 |
| 纵向拖动（右半屏） | 起点在右侧 50% | 调节应用内音量 0–200%，全屏高度对应 200% 变化 | HUD：音量图标 + 进度条 + 百分比（可显示增益） |
| 拖动进度条 | 底部进度条热区 | 按下即预览，左右拖动，松手 seek | 滑块放大 + 内点；时间文本实时更新 |
| 长按倍速/滑动阈值 | 移动超过 `touchSlop` 后锁定方向 | 方向锁定后不再切换手势类型 | 无抖动 |

手势冲突裁决顺序：长按计时器在按下时启动；移动超过 touchSlop 立即取消长按并锁定横/纵方向；抬起时若仍为未决状态才进入单击/双击判定。

## 9. 音频与音量增益设计

- **应用内音量 0–200%**（`VolumeGainPolicy`）：
  - 0–100%：映射到播放器音量 `player.volume = level`，可低于系统最小音量档位解决「原声过大」。
  - 100–200%：播放器音量保持 1.0，同时 `GainAudioProcessor`（Media3 `BaseAudioProcessor`）对 PCM16 采样乘以增益并做削波保护，最高 2 倍，解决「原声过小/系统最大仍不够」。
  - 系统音量仍由硬件音量键独立控制，两者叠加；弹层文案与 HUD 明确标注「软件增益生效中 / 增益 ×1.49」。
- **定时停止**（`SleepTimerPolicy`）：15/30/45/60 分钟或「播完当前媒体后停止」；倒计时以 `elapsedRealtime` 截止时间计算，每 500ms 刷新底部胶囊；到点自动暂停并 HUD 提示；播完停止模式下播完当前媒体后清空定时且播完弹层不提供下一集。

## 10. 长时间使用与省电

- 纯黑 OLED 主题（曜石纯黑）与暖琥珀/青瓷薄雾低刺激主题。
- 视频播放默认保持亮屏，可在设置关闭；音频播放不强制亮屏，允许自然息屏。
- 息屏/后台播放：`PlaybackService` 前台服务 + 媒体通知（标题、播放/暂停、停止），仅在 `playWhenReady` 时持有 `PARTIAL_WAKE_LOCK`，暂停即释放。
- 控制层自动隐藏、无循环动画常驻、无高帧率背景动画。
- 缩略图内存 LRU 16MB + 磁盘 JPEG 缓存，限制并发 2 路。

## 11. 动效与反馈

| 场景 | 动效 | 时长 |
|---|---|---|
| 页面切换 | 淡入 + 轻微上滑 1/18 高度；返回淡出 + 轻微下滑 | 180–300ms |
| 控制层显示/隐藏 | 淡入 + 缩放 0.92→1；退出淡出缩小 | 140–180ms |
| HUD 提示 | 淡入 + 缩放 0.9→1，停留 1.1s 后淡出 | 130–180ms |
| 缩略图加载完成 | 透明度 0→1 | 320ms |
| 选择态颜色（导入页） | 背景/边框颜色过渡 | 默认 spring |
| 触控反馈 | Material ripple；关键胶囊/按钮带明确按下态 | 系统默认 |

- 所有 HUD 文本具体可读（例如「快进 10 秒」「音量 149%」「倍速 1.5x」），禁止只有图标闪烁。

## 12. 设置项（持久化于 SharedPreferences `app_settings`）

| 设置 | 选项 | 默认 | 生效位置 |
|---|---|---|---|
| 主题配色 | 极光夜色 / 曜石纯黑 / 暖琥珀 / 青瓷薄雾 | 极光夜色 | 全局 `LocalMediaPlayerTheme` |
| 倍速生效范围 | 仅当前音视频 / 全局记住倍速 | 全局记住倍速 | `SpeedScopePolicy` + 播放器初始化 |
| 双击步长 | 5 / 10 / 15 / 30 秒 | 10 秒 | 双击手势与中心快进/快退按钮 |
| 长按倍速 | 固定 2x（展示说明） | 2x | `PlaybackSpeedPolicy.LONG_PRESS_SPEED` |
| 视频播放时保持亮屏 | 开 / 关 | 开 | `PlayerScreen` keepScreenOn |
| 息屏 / 切后台继续播放 | 开 / 关 | 开 | `ON_STOP` 行为与前台服务 |

## 13. 实施映射

| 规范 | 代码 |
|---|---|
| 主题 Token | `ui/theme/Color.kt`、`Type.kt`、`Theme.kt` |
| 设置模型与解析 | `domain/AppSettings.kt`、`data/AppSettingsRepository.kt`、`ui/settings/*` |
| 手势识别 | `ui/components/PlayerGestures.kt`、`domain/PlayerControlMath.kt` |
| 进度条 | `ui/components/PlayerSeekBar.kt` |
| 倍速/音量/定时规则 | `domain/PlaybackSpeedPolicy.kt`、`VolumeGainPolicy.kt`、`SleepTimerPolicy.kt`、`SpeedScopePolicy.kt` |
| 应用内音量增益 | `playback/GainAudioProcessor.kt`、`playback/PlaybackEngine.kt` |
| 后台/息屏播放 | `playback/PlaybackService.kt`、`AndroidManifest.xml` |
| 布局与横竖屏 | `domain/ScreenLayoutPolicy.kt`、`ui/player/PlayerScreen.kt`、`ui/home/HomeScreen.kt`、`ui/folder/FolderScreen.kt` |

## 14. 新增界面检查清单

1. 只使用 `appColors` / `MaterialTheme` 取色与 `AppTypography` 字体，不写裸色值。
2. 触控目标 ≥ 38dp；图标按钮必须提供中文 `contentDescription`。
3. 横竖屏均能完整操作；弹层内容不横向拉伸变形。
4. 任何新交互先写 domain 纯规则与失败测试（TDD），再接入 UI。
5. 交互同时给出视觉/文本反馈；可配置项进入设置页并持久化。
6. 完成后同步 `docs/feature-ledger.md`、README、架构文档与 GEB 分形文档。
