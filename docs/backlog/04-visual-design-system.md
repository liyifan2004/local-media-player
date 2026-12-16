# 04 · 视觉设计、主题、图标、排版与设计系统优化清单

> 基线：v0.3.2。Round 1 清单共 187 条（状态：✅ 已做 / 🔧 已做需深化 / ⬜ 待做 / 🔀 需拍板）；Round 2 独立审核补充 69 条（R2PV，追加在文末）。第二轮事实修正见 `audits/round2-product-visual-audit.md` §A（如 themes.xml 导航栏属性、README 版本号等已在维护中校正）。

> 项目基线：v0.3.2（Round 1 清单于 v0.3.0 撰写；`/Users/liyifan/Projects/oneframe-player`）
> 范围：视觉设计、主题体系、配色、字体排版、图标品牌、素材、布局、设计系统治理。
> 状态图例：`✅` v0.3.2 已落地且无需大改 · `🔧` v0.3.2 已落地但需深化或修正 · `⬜` 待做 · `🔀` 需要用户拍板的决策项
> 优先级：`P0` 发布前/阻塞品牌一致性 · `P1` 近期高价值 · `P2` 中期打磨 · `P3` 远期/探索
> 依据来源：`DS` = docs/design-system.md；`ID` = docs/interaction-design.md；`COLOR` = ui/theme/Color.kt；`TYPE` = Type.kt；`SPACE` = Spacing.kt；`THEME` = Theme.kt；`PROP` = .tmp/design-20261216/ui-proposal.html；`ICON` = .tmp/design-20261216/icons-showcase.html 与 icons/；`LOGO` = logo-generator 技能；`QIAOMU` = learnui.json（44 风格 + 62 词典）；`NUDGE` = nudge 16 原则；`IMP` = impeccable 参考；`PRORULE` = ui-ux-pro-max pro-rules；`DSYS` = design-system 技能（三层 Token）；`STYLE` = ui-styling 技能。

### 总览

| 方向 | 条目数 | 已做/深化 | 待做/决策 |
|---|---|---|---|
| A 主题体系 | 32 | 10 | 22 |
| B 图标与品牌 | 32 | 7 | 25 |
| C 排版与字体 | 23 | 9 | 14 |
| D 布局与空间 | 35 | 21 | 14 |
| E 组件与状态视觉 | 18 | 12 | 6 |
| F 设计系统 / Token / 素材 / 治理 | 34 | 6 | 28 |
| G 无障碍与视觉验收 | 13 | 4 | 9 |
| **合计** | **187** | **69** | **118** |

> 状态拆分：`✅` 已做 20 条 · `🔧` 已做需深化 49 条 · `⬜` 待做 111 条 · `🔀` 需拍板 7 条。

---

### A 主题体系（32 条）

| ID | 条目 | 状态 | 优先级 | 依据 / 说明 |
|---|---|---|---|---|
| A1 | 保留八套不含蓝色系主题（4 浅 4 深），默认锌白石墨 | ✅ | — | COLOR；DS §2；PaletteContrastTest |
| A2 | 18 组语义配对 × 8 主题 WCAG AA 4.5:1 单测门禁 | ✅ | — | PaletteContrastTest.kt |
| A3 | 系统栏图标随 `palette.isLight` 切换明暗 | ✅ | — | MainActivity.kt；DS §2.2 |
| A4 | 浅色主题 1dp `borderSubtle` 发丝描边、深色保留描边 | ✅ | — | COLOR；DS §2.2 |
| A5 | 主题切换即时生效并持久化到 SharedPreferences | ✅ | — | SettingsCodecTest |
| A6 | **跟随系统明暗**：新增 `SYSTEM` 模式，按系统 uiMode 解析为浅/深主题 | ⬜ | P1 | DS omitted；feature-ledger 待办 |
| A7 | 为 8 套主题建立「明暗配对」映射（如锌白↔锌夜、宣纸↔墨夜），跟随系统时成对切换 | ⬜ | P1 | 主题体系；A6 的前置 |
| A8 | 评估 8 套主题是否收敛为 4–6 套，降低选择过载 | 🔀 | P2 | NUDGE 11 效率；feature-ledger“保留方案收敛” |
| A9 | 设置页主题网格按「浅色 / 深色」分段或分组，避免 2×4 平铺扫读成本 | ⬜ | P1 | NUDGE 2 网格、5 比例；SettingsScreen.kt chunked(2) |
| A10 | 主题卡迷你预览升级为「真实组件缩略」（Hero 卡+主按钮+文字），替代抽象色块 | 🔧 | P2 | SettingsScreen.kt ThemeMiniPreview；NUDGE 13 视觉 |
| A11 | 主题卡选中态用「2dp accent 边框 + 勾选圆点 + 屏幕阅读器选中」三重编码 | 🔧 | P1 | SettingsScreen.kt；DS §6.4；NUDGE 15 无障碍 |
| A12 | 主题切换增加短促颜色过渡（约 180ms），避免整屏瞬变闪烁 | ⬜ | P2 | NUDGE 10 动效；IMP motion |
| A13 | 主题切换时窗口底色、系统栏、导航栏联动无闪烁 | 🔧 | P1 | MainActivity.kt SideEffect；DS §2.2 |
| A14 | 主题名称与描述文案统一风格与长度（现描述 11–16 字，含“·”分隔） | 🔧 | P2 | AppSettings.kt；NUDGE 4 沟通 |
| A15 | 为每套主题补充一句情绪/场景定位（影院/日间/夜间/护眼）写入选择器说明 | ⬜ | P2 | DS §2 表格“定位”列 |
| A16 | 深色主题 `borderSubtle` 可见性校准：锌夜石墨的 borderSubtle 与 surfaceHigh/outline 同为 `#27272A` | ⬜ | P1 | COLOR L62–66；PRORULE 对比度；NUDGE 3 |
| A17 | 新增「表面层级区分度」测试：背景/表面/抬升/高级四层色阶最小 ΔL 断言 | ⬜ | P2 | NUDGE 3 色彩深度；ID §7 图底关系 |
| A18 | 新增非文本对比度测试：控件边框、图标、开关轨道 ≥ 3:1 | ⬜ | P1 | NUDGE 15；IMP colorize；PRORULE |
| A19 | AMOLED 纯黑深色变体（背景 `#000000`）作为可选开关或独立主题 | ⬜ | P2 | 主题体系待办候选；IMP colorize |
| A20 | 高对比度模式：响应系统高对比度设置或提供「增强对比」开关 | ⬜ | P2 | ID §14 第 6 条；QIAOMU a11y |
| A21 | 色弱友好验证：对红绿/蓝黄缺陷模拟 8 套主题，确认 warning/error/accent 可辨 | ⬜ | P2 | NUDGE 15；QIAOMU 44 皆附 a11y；IMP colorize |
| A22 | warning 与 error 增加形状/图标差异，防止只能靠颜色区分 | ⬜ | P1 | NUDGE 15；DS §1.3 禁颜色唯一编码 |
| A23 | 评估 Material You 动态取色（Android 12+）与「禁用蓝色」规则的兼容方案（去蓝暖化或仅取中性色） | ⬜ | P3 | IMP android.md；DS §1.1 全局规则 1 |
| A24 | 主题导出为 JSON/文本分享，支持从文件导入 | ⬜ | P3 | 主题体系候选 |
| A25 | 自定义主题编辑器：用户选底色/强调色，自动生成全套语义 Token 并校验对比度 | ⬜ | P3 | QIAOMU 12 颜色井；A2 门禁复用 |
| A26 | 以 OKLCH 重新派生全部色阶，消除手工色偏并保证色相感知均匀 | ⬜ | P3 | ID §7 感知均匀性；IMP colorize；DSYS |
| A27 | 主题「收藏/最近使用」机制（仅当主题数量继续增长时） | ⬜ | P3 | NUDGE 11 效率 |
| A28 | 亮暗切换支持按时间/日落自动切换（本地，无网络依赖） | ⬜ | P3 | 主题体系候选 |
| A29 | 启动窗口底色跟随上次主题（当前 themes.xml 固定 `#FAFAFA`） | ⬜ | P1 | res/values/colors.xml、themes.xml；DS §2.2 |
| A30 | `themes.xml` 补齐 `windowLightNavigationBar`（或值资源限定）与主题明暗同步 | ⬜ | P1 | 代码只有 windowLightStatusBar；v0.3.2 已消除 DS §2.2 文档漂移，API 27+ 导航栏明暗现由运行时设置，值资源补齐仍待做 |
| A31 | 播放器内强制白色系统栏图标、退出恢复主题明暗的回归测试 | 🔧 | P2 | PlayerScreenEffects.kt；DS §6.5 |
| A32 | 媒体遮罩上的 accent 元素（进度、定时激活）对比度检查与必要提亮 | 🔧 | P1 | 视频进度条与浅色主题覆盖层已在 v0.3.1/v0.3.2 提亮为白色；定时激活图标等残余覆盖层元素仍需统一 Token 校验 |

---

### B 图标与品牌（32 条）

| ID | 条目 | 状态 | 优先级 | 依据 / 说明 |
|---|---|---|---|---|
| B1 | 七个启动图标方向 SVG（01 单格–07 一·口）+ 四配色 + 16/24/32/48 尺寸对照页 | ✅ | — | ICON；icons-showcase.html |
| B2 | 品牌命名统一：中文「一格」、英文「OneFrame」、包名 `com.liyifan.oneframe` | ✅ | — | CLAUDE.md；memory 品牌定名 |
| B3 | 从 01–07 选定唯一启动图标方案（小尺寸优先 01/06/02，05/07 需配字标） | 🔀 | P0 | ICON 结语；DS omitted |
| B4 | 选定图标配色（墨白/朱砂/松烟/鎏金）与 Android 外形（圆角方/圆/超椭圆） | 🔀 | P0 | ICON 结语 |
| B5 | 生成自适应图标三层：前景 108dp、背景色、单色主题层（API 33+） | ⬜ | P0 | ICON launcher 段；DS §8；PRORULE 品牌资产 |
| B6 | 校验 108dp 自适应图标安全区（66dp 直径内核心图形不被裁切） | ⬜ | P0 | IMP android.md；PRORULE |
| B7 | 替换旧占位 `res/drawable/ic_launcher.xml`（现含蓝色 `#FF4CC9F0`，违反无蓝规则） | ⬜ | P0 | drawable/ic_launcher.xml；DS §1.1 |
| B8 | 新建通知小图标 `ic_stat_oneframe`（24dp 单色 alpha 剪影） | ⬜ | P0 | PRORULE vector/contrast；Android 通知规范 |
| B9 | PlaybackService 的 `setSmallIcon` 改用专用通知图标（当前用 `ic_launcher`） | ⬜ | P0 | PlaybackService.kt L188 |
| B10 | 接入 AndroidX SplashScreen（`androidx.core:core-splashscreen`）配置启动页图标与底色 | ⬜ | P1 | DS omitted；IMP android.md |
| B11 | 兼容 Android 12+ 系统 Splash 与 API 26–31 的 `themes.xml` 启动主题一致 | ⬜ | P1 | A29；minSdk 26 |
| B12 | 应用内品牌标记：关于页/设置页顶部加入选定图标或字标 | ⬜ | P1 | PROP“品牌”段；EMPTY 空态 |
| B13 | 空态组件 `EmptyState` 接入品牌图形或品牌色容器（现为 surfaceElevated + accent 图标） | 🔧 | P2 | EmptyState.kt；PROP“品牌”段 |
| B14 | 首页/顶栏是否需要紧凑品牌字标（不挤占页面标题） | 🔀 | P2 | AppTopBar.kt；NUDGE 12 克制 |
| B15 | 制定中文字标「一格」与英文字标「OneFrame」字重、字距、最小尺寸与安全间距 | ⬜ | P2 | 品牌资产；LOGO SKILL |
| B16 | 图标设计网格规范：100×100 keyline、安全边距、描边统一 3.6–4.6 | 🔧 | P2 | ICON 设计原则；LOGO design_patterns.md |
| B17 | 16dp 小尺寸简化版：为 01/06/02 之外方案提供简化稿或限定最小使用尺寸 | ⬜ | P2 | ICON 小尺寸取舍 |
| B18 | 播放三角光学居中与视觉重心校正写入 SVG 源 | 🔧 | P2 | NUDGE 7 精度；ID §9 光学对齐 |
| B19 | 功能图标集统一为 Material Rounded（现有 27 个），建立枚举白名单与用法表 | 🔧 | P1 | DS §1.3；grep Icons.Rounded 27 个 |
| B20 | 图标尺寸 Token（16/20/24/28/36dp）替代各处 `Modifier.size(...)` 魔法数 | ⬜ | P1 | PRORULE 图标一致尺寸；SPACE |
| B21 | 图标可访问性审计：装饰图标 `contentDescription = null`，独立图标按钮带语义 | ⬜ | P1 | PRORULE 语义；QIAOMU 33/57 焦点环 |
| B22 | 图标对比度校验：功能图标与按压缩放后仍 ≥ 3:1 | ⬜ | P1 | NUDGE 15；PRORULE icon contrast |
| B23 | 图标 filled/outlined 层级纪律：同级不混用实心与线框 | ⬜ | P2 | PRORULE；NUDGE 13 视觉 |
| B24 | 播放器步进按钮（10 秒）图标与内嵌文字的光学对齐校准 | 🔧 | P2 | PlayerControls.kt；NUDGE 7 |
| B25 | 通知栏大图标/颜色 accent 与主题一致性 | ⬜ | P2 | PlaybackService.kt；PRORULE |
| B26 | 用 logo-generator 12 背景中的 4 选（纸本编辑/磨砂穹顶/UI 容器/瑞士扁平）产出品牌展示图 | ⬜ | P2 | ICON 展示背景段；LOGO background_styles.md |
| B27 | 评估其余 8 种展示背景（void/frosted/fluid/spotlight/analog_liquid/led_matrix/iridescent/morning/clinical）取舍 | ⬜ | P3 | LOGO background_styles.md |
| B28 | 应用商店图标 512×512、Feature Graphic 1024×500、手机截图模板 | ⬜ | P2 | LOGO SKILL；PRORULE 资产 |
| B29 | 应用内主视觉/商店宣传图统一暖纸编辑或深墨影院两套背景 | ⬜ | P2 | ICON 展示背景；QIAOMU 纸本/编辑风格 |
| B30 | 品牌色定义：墨白、朱砂、松烟、鎏金四色与 8 套主题 accent 的从属关系 | ⬜ | P2 | ICON 配色约束；COLOR |
| B31 | 品牌资产清单与导出流程：SVG master → PNG 24/48/512/1024 → 自适应 XML → 单色层 | ⬜ | P1 | ICON 落地建议；LOGO SKILL 交付 |
| B32 | 编写图标/品牌专项规范（禁止拉伸、改色、旋转、加描边阴影） | ⬜ | P2 | F20 1+7 图标专项；QIAOMU 视觉风格 |

---

### C 排版与字体（23 条）

| ID | 条目 | 状态 | 优先级 | 依据 / 说明 |
|---|---|---|---|---|
| C1 | 系统无衬线字体、标题 SemiBold、三档标题层级（titleLarge→titleMedium→titleSmall） | ✅ | — | TYPE；DS §3；NUDGE 1 排版 |
| C2 | 时间、时长、进度、倍速、音量与计数统一 `TextStyle.tabular()` | ✅ | — | TYPE；DS §1.1 规则 5 |
| C3 | 评估引入品牌字体或保持系统字体（包体、中文覆盖、动态字重成本） | 🔀 | P2 | DS §8 无字体文件；IMP typeset.md |
| C4 | 明确中英文混排规则：中文字体回退、英文/数字主字体、混排基线与空格 | ⬜ | P2 | Type.kt `FontFamily.SansSerif`；IMP typeset |
| C5 | 数字字体专项：验证 `tnum` 在系统字体及各厂商 ROM 是否生效并提供兜底 | ⬜ | P2 | Type.kt TabularNumberFeature；PRORULE |
| C6 | 核对字阶实际使用面：headlineMedium 26sp、displaySmall 32sp 是否每屏不超过三档字号 | 🔧 | P1 | NUDGE 1 排版；TYPE |
| C7 | 按语言区分字距：负字距仅用于拉丁/数字，中文标题字距归零 | ⬜ | P2 | TYPE displaySmall -0.4sp 等 |
| C8 | 标题平衡换行策略：长标题/空态标题手动断行或 Compose 自适应，避免孤字 | ⬜ | P2 | ID §9 孤字抑制；IMP typeset line breaks |
| C9 | 正文行高校准：15sp/22sp（1.47）接近下限，中文建议 ≥1.5 并实测长句 | 🔧 | P2 | TYPE bodyLarge；IMP typeset |
| C10 | 标点禁则与悬挂：验证 Compose 中文行首避头尾（，。、）表现 | ⬜ | P3 | ID §9 标点悬挂 |
| C11 | 按钮/按钮内文字与关键标签强制单行省略的全量审计 | 🔧 | P1 | DS §3；PRORULE 溢出 |
| C12 | 系统字体缩放 1.3× / 1.5× / 2.0× 全屏截图回归，修复固定高度卡片截断 | ⬜ | P0 | ID §10 动态字号；IMP android.md |
| C13 | 小屏 320dp + 最大字体 + 横屏组合的排版压力测试 | ⬜ | P1 | IMP typeset stress；PRORULE |
| C14 | 三级文字对比度复验：textTertiary 在 surfaceElevated 上（8 主题已测，保留） | ✅ | — | PaletteContrastTest |
| C15 | 大号文字按 3:1 分级：区分正文 4.5:1 与大标题 3:1 的样式白名单 | ⬜ | P3 | IMP colorize 对比表 |
| C16 | 长文件名/目录名省略策略：尾部省略 vs 中间省略，保留扩展名与集数 | ⬜ | P2 | QIAOMU 14 文本截断；NUDGE 16 |
| C17 | 等宽数字覆盖度测试：扫描所有含时间/数值的 Composable 是否调用 `.tabular()` | ⬜ | P2 | DS §1.1 规则 5；ID §9 |
| C18 | 文案标点规范：中英文间空格、全角/半角冒号、括号、省略号统一 | ⬜ | P2 | NUDGE 4 沟通；ASD-STE100 |
| C19 | 播放器 HUD/时间气泡/长按倍速胶囊的字体缩放适配 | 🔧 | P2 | PlayerControls.kt；PlayerSheets.kt |
| C20 | 空态/错误态文案层级：标题 titleMedium + 说明 bodyMedium + 操作按钮，措辞不责备 | 🔧 | P2 | NUDGE 4 沟通；QIAOMU 58 空状态 |
| C21 | 检查中文 SemiBold 在 14sp 以下笔画粘连，必要时改 Medium | ⬜ | P3 | TYPE titleSmall/labelLarge |
| C22 | 主题卡说明文字 `minLines = 2` 与不同字体缩放下的卡片等高对齐 | 🔧 | P2 | SettingsScreen.kt ThemeCard |
| C23 | 设置/关于等说明类长文本最大行宽（平板/横屏不超过 65–75ch） | ⬜ | P2 | IMP craft-floor；PRORULE 可读 measure |

---

### D 布局与空间（35 条）

| ID | 条目 | 状态 | 优先级 | 依据 / 说明 |
|---|---|---|---|---|
| D1 | 4dp 间距网格 + `AppSpacing` 语义间距（screen/card/section/sheet） | ✅ | — | SPACE；DS §4.1 |
| D2 | 圆角阶梯 6/10/12/16/24dp，卡片 12、按钮 10、弹层 24 | ✅ | — | TYPE AppShapes；DS §4.2 |
| D3 | 触控目标 48dp、芯片 44dp、相邻热区 ≥8dp | ✅ | — | DS §4.3；ID §8 |
| D4 | 首页/目录/导入/设置/播放器五屏现有布局与双视图 | ✅ | — | HomeScreen/FolderScreen 等 |
| D5 | 平板/折叠屏布局：展开宽度改用 NavigationRail 或双栏（内容+详情） | ⬜ | P2 | IMP android.md；DS omitted；ID §14 第 5 条 |
| D6 | 统一断点规范：compact <600dp / medium 600–840dp / expanded ≥840dp | ⬜ | P1 | IMP layout adaptation；PRORULE gutters |
| D7 | 宽屏内容最大宽度约束：设置页、空态、列表在平板上居中限宽 | ⬜ | P2 | PRORULE 可读宽度；IMP layout |
| D8 | 平板/横屏下设置页主题网格改为 4 列（现固定 chunked(2)） | ⬜ | P2 | SettingsScreen.kt；NUDGE 2 网格 |
| D9 | 首页文件夹网格列数抽成策略函数并单测（现依赖 `ScreenLayoutPolicy`） | 🔧 | P2 | HomeScreen.kt `GridCells.Fixed(homeColumns)` |
| D10 | 目录网格列数策略统一到同一断点规则，避免首页/目录列数不一致 | 🔧 | P2 | FolderScreen.kt；ScreenLayoutPolicy |
| D11 | 卡片密度模式：紧凑/标准两档内边距（cardPaddingCompact 12 / cardPadding 16）落地 | ⬜ | P2 | SPACE；NUDGE 5 比例 |
| D12 | 列表/网格切换控件视觉统一：分段控件或单选图标按钮，选中态明确 | 🔧 | P2 | FolderScreen.kt；QIAOMU 61 切换组 |
| D13 | 网格项间距 12dp、区块 24dp、组内 4/8dp 的节奏复核（避免所有间距等重） | 🔧 | P2 | NUDGE 5；IMP layout rhythm |
| D14 | 骨架屏组件：首页 Hero、最近轨道、网格/列表加载占位替代纯转圈 | ⬜ | P2 | QIAOMU 49 骨架屏；ID 渐进式渲染 🧪 |
| D15 | 骨架屏 shimmer 动效遵循系统减弱动态效果，退化为静态占位 | ⬜ | P2 | ID §10 减弱动态；IMP motion |
| D16 | 空态插画体系：线稿/几何/品牌图形三选一，统一 56dp 容器与留白 | ⬜ | P2 | QIAOMU 58 空状态；IMP craft |
| D17 | 首页 Hero 四段中性黑遮罩参数固化为常量与暗/亮图可读性实测 | 🔧 | P1 | HomeScreen.kt；DS §6.1 |
| D18 | Hero 标题过长两行截断与底部按钮安全区复核 | 🔧 | P1 | NUDGE 16 真实内容；PRORULE |
| D19 | 最近播放 168dp 卡片与 16:9 缩略图在字体放大时的宽度自适应 | ⬜ | P2 | HomeScreen.kt L478 |
| D20 | 文件夹封面拼图（最多 4 格）间隙/圆角/单格内容视觉规则细化 | 🔧 | P2 | HomeScreen.kt FolderCoverMosaic |
| D21 | 缩略图 1dp borderSubtle 描边在小尺寸(112×63)上的存在感复核 | 🔧 | P2 | MediaThumbnail.kt；DS §5 |
| D22 | 媒体封面裁切焦点策略（人像/居中/顶部）与非常规比例兜底 | ⬜ | P3 | QIAOMU 视觉；NUDGE 13 |
| D23 | 目录媒体卡 16:10 与首页最近播放 16:9 的比例差异统一评估 | ⬜ | P2 | FolderScreen.kt aspectRatio(16/10) |
| D24 | 列表行 112×63 缩略图与文字块的垂直节奏、两行标题对齐 | 🔧 | P2 | FolderScreen.kt L597；NUDGE 7 |
| D25 | 底部弹层布局规范：横屏限宽、标题/内容/底部按钮间距统一 | 🔧 | P1 | PlayerSheets.kt；QIAOMU 46 底部面板 |
| D26 | 导入底部操作栏避开导航栏与手势区域，滚动内容不被遮挡 | 🔧 | P1 | ImportScreen.kt；PRORULE safe-area |
| D27 | 新增「关于」页视觉：品牌标记、版本、开源许可、检查更新入口 | ⬜ | P2 | 页面体系候选；NUDGE 4 |
| D28 | 设置页软件更新卡的状态视觉：检查中/已是最新/可更新/下载中/失败 | 🔧 | P1 | UpdatePrompt.kt；NUDGE 9 可供性 |
| D29 | 设置分组标题与内容间距 12dp、组间 24dp 在横竖屏一致性复核 | 🔧 | P2 | SettingsScreen.kt；DS §6.4 |
| D30 | 播放器控制层横竖屏按钮排布与 8dp 最小间距审计 | 🔧 | P2 | PlayerControls.kt |
| D31 | 音频页竖屏封面 196dp 在矮屏/横屏按可用高度收缩规则验证 | 🔧 | P2 | PlayerAudioLayout.kt；DS §6.6 |
| D32 | 刘海/挖孔/导航栏 inset 全量审计（顶栏、底部栏、播放器、弹层） | 🔧 | P1 | MainActivity edge-to-edge；IMP android.md |
| D33 | overscroll 边缘效果与滚动条视觉是否需主题色适配 | ⬜ | P3 | IMP polish |
| D34 | 分屏/多窗口最小宽度 320dp 的布局降级规则 | ⬜ | P2 | PRORULE 适配；IMP layout |
| D35 | 导入页文件夹分组容器与直属媒体分组的层级视觉（避免卡片套卡片） | 🔧 | P1 | ImportScreen.kt；IMP craft-floor |

---

### E 组件与状态视觉（18 条）

| ID | 条目 | 状态 | 优先级 | 依据 / 说明 |
|---|---|---|---|---|
| E1 | 通用组件库 12 个（顶栏/按钮/区块标题/面包屑/空态/芯片/缩略图/徽标/进度条/手势/延迟加载等） | ✅ | — | ui/components；DS §5 |
| E2 | 主/次按钮 48dp 高、10dp 圆角、实色/描边两级 | ✅ | — | AppButtons.kt；DS §5 |
| E3 | 修正组件文件头与文档漂移：AppButtons 头部写 12dp 圆角，实际 `shapes.small`=10dp | 🔧 | P1 | AppButtons.kt L3；DS §5 写 10dp，注释需统一 |
| E4 | 按钮全状态规范：默认/按下/禁用/加载/聚焦的视觉与对比检查 | 🔧 | P1 | AppButtons.kt；QIAOMU 状态 |（加载态对比度已在 v0.3.2 修复，其余状态对比校验保留）
| E5 | 禁用态对比度复核：`textTertiary` on `surfaceElevated` 的禁用按钮辨识度 | 🔧 | P2 | AppButtons.kt；NUDGE 15 |
| E6 | 按钮按压 ripple 在浅色 zinc 与深色主题的可见性调校 | ⬜ | P2 | ID §7 变化盲视 🧪；NUDGE 9 |
| E7 | 卡片按压/选中态统一：主题卡、导入文件夹卡、目录卡片 | 🔧 | P2 | SettingsScreen/ImportScreen/FolderScreen |
| E8 | ChoiceChip 44dp 最小高、选中 accent 实色与未选文字对比校验 | 🔧 | P2 | ChoiceChip.kt；DS §4.3 |
| E9 | Switch 关闭轨道/开启轨道与 UI 边界 ≥3:1 非文本对比度 | ⬜ | P1 | NUDGE 15；PRORULE |
| E10 | Checkbox 描边与勾选态在 8 套主题下的可见性 | ⬜ | P2 | ImportScreen.kt；DS §2.1 outline |
| E11 | 时长角标黑底 64% 白字在亮/复杂缩略图上的可读性抽测 | 🔧 | P2 | MediaBadges.kt；DS §5 |
| E12 | 缩略图底部 4dp 续播进度条在浅色图上的可见性（轨道色） | 🔧 | P2 | MediaBadges.kt PlaybackProgressBar |（媒体续播进度条填充已在 v0.3.2 修复，轨道/描边残余保留）
| E13 | Snackbar 容器色/圆角/文字对比度与主题一致化 | ⬜ | P2 | ImportScreen.kt；QIAOMU 45 轻提示 |
| E14 | HUD 视觉规范统一：黑 76% 底、1.1s 淡出、0.92→1 缩放入场 | 🔧 | P2 | PlayerScreen.kt；DS §7 |
| E15 | DropdownMenu 圆角、阴影/描边与菜单项按压态主题化 | ⬜ | P2 | HomeScreen.kt 更多菜单；QIAOMU 30 |
| E16 | ModalBottomSheet 拖拽条颜色 outline 与 24dp 顶部圆角一致性 | 🔧 | P2 | PlayerSheets.kt；DS §6.7 |
| E17 | 更新弹窗按钮层级：AlertDialog TextButton（accent/textSecondary）与主按钮视觉冲突复核 | 🔧 | P2 | UpdatePrompt.kt L73–86；NUDGE 9 |
| E18 | 延迟加载指示器（180ms）与骨架屏策略的共存/替换决策 | 🔀 | P2 | DelayedLoadingIndicator.kt；ID §2 |

---

### F 设计系统 / Token / 素材 / 治理（34 条）

| ID | 条目 | 状态 | 优先级 | 依据 / 说明 |
|---|---|---|---|---|
| F1 | `docs/design-system.md` v2.0 唯一事实源：YAML 参数头 + omitted + 五段正文 + 速查卡 | ✅ | — | DS 全文 |
| F2 | `PaletteContrastTest` 作为配色硬门禁 | ✅ | — | PaletteContrastTest.kt |
| F3 | Token 三层架构落地：primitive（墨/纸色阶）→ semantic（`AppColors`）→ component（按钮/卡片/角标） | ⬜ | P1 | DSYS token-architecture.md；IMP colorize |
| F4 | 新增组件级 Token（按钮高、卡片内边距、角标圆角、图标尺寸等）替代散落常量 | ⬜ | P2 | DSYS component-tokens.md；SPACE 现有语义间距可扩展 |
| F5 | 新建 `ui/theme/Motion.kt`：时长、缓动（EaseOut 0.23,1,0.32,1）、弹簧 Token | ⬜ | P1 | ID §14 第 8 条；AppNavHost 私有 EaseOut |
| F6 | 收敛动画魔法数：`tween(220/140/180/160/120/320)` 全部改为 Motion Token 引用 | ⬜ | P1 | AppNavHost/PlayerScreen/DelayedLoadingIndicator/MediaThumbnail |
| F7 | 触觉反馈封装 `Haptics`（轻点/确认/警告）统一调用 | ⬜ | P2 | ID §14 第 7 条 |
| F8 | Elevation/Shadow 规范：明确本项目「平面发丝、无投影」策略与弹层例外 | ⬜ | P2 | DS §1 视觉语言；IMP craft-floor |
| F9 | 若引入阴影：规定「偏移+柔化模糊、单一光源」，禁零偏移彩色光晕 | ⬜ | P3 | NUDGE 13 光源；IMP craft-floor |
| F10 | Spacing 阶梯审计：`s44/s52/s60/s104/s112/s176` 等非连续值是否保留并文档化 | 🔧 | P1 | SPACE L14–38；NUDGE 8 秩序 |
| F11 | 清理规范残余表述：提案期「浅色 55% 透明描边 / 深色无边框」已被现行发丝描边取代 | ⬜ | P2 | PROP 系统段 vs DS §2.2 现行规则 |
| F12 | 硬编码颜色门禁：静态检查 `Color(0x` 仅允许出现在 `ui/theme` | ⬜ | P1 | DS §1.1 规则 6；当前 grep 为 0，需防回归 |
| F13 | 硬编码间距门禁：检查 UI 层 `.dp` 直接使用，推动引用 Spacing/AppSpacing | ⬜ | P2 | SPACE 头部声明；DSYS validate |
| F14 | 图标白名单门禁：仅允许 Material Rounded 图标集 + 品牌资产 | ⬜ | P2 | DS §1.3；PRORULE 图标一致 |
| F15 | 设计禁令机械检查：扫描 Gradient / blur / glass 使用 | ⬜ | P3 | DS §1.3；IMP craft-floor |
| F16 | PR 模板加入设计评审检查清单（对比度、48dp、描边、等宽数字、字号缩放） | ⬜ | P2 | DS §9.1 验收清单 |
| F17 | 截图回归测试（Roborazzi/Paparazzi）覆盖 8 主题关键屏与 1.3× 字体 | ⬜ | P2 | IMP craft-floor server surfaces；ID 待办 |
| F18 | 视觉设计资产归档：`.tmp/design-20261216` 提案/图标/导出迁入版本化目录 | ⬜ | P1 | DS §8；当前位于被 gitignore 语义的 `.tmp/` |
| F19 | DESIGN.md 治理定位：确认 `docs/design-system.md` 继续作为唯一源或收敛到根 `DESIGN.md` | 🔀 | P3 | PROP 04 段；IMP document.md |
| F20 | 按「1+7」模板扩展专项模块：总纲 + 色卡/版式/组件/图标/动效/交互/布局 7 专项 | ⬜ | P2 | x-article 1+7；PROP 04 段 |
| F21 | 定期清零 `design-system.md` YAML `omitted` 待补清单（现 5 项） | ⬜ | P1 | DS L25–30 |
| F22 | 编写 OKLCH→Hex 色阶生成与对比度报告脚本（只读校验，不手改） | ⬜ | P3 | IMP colorize；A26 |
| F23 | 生成 8 主题 × 18 配对对比度矩阵可视化文档 | ⬜ | P3 | PaletteContrastTest；NUDGE 15 |
| F24 | `design-system.md` 版本号与变更日志规范（seed→draft→verified） | ⬜ | P2 | DS meta stage: draft；x-article |
| F25 | 设计系统与 GEB L2/L3 同步审计：theme/CLAUDE.md、组件 L3 与代码一致 | 🔧 | P1 | ui/theme/CLAUDE.md；GEB 同构 |
| F26 | 品牌插画/占位图规范：空态、错误态、无封面三种占位素材 | ⬜ | P2 | QIAOMU 58；DS §8 |
| F27 | 图片素材规范：缩略图尺寸阶梯、格式、压缩、暗色适配 | ⬜ | P2 | DS §8；PRORULE vector-only 原则 |
| F28 | 商店/宣传素材目录与命名规范（图标、feature graphic、截图、展示图） | ⬜ | P2 | B26–B28 |
| F29 | 每套主题建立标准巡检截图（首页/目录/设置/播放器 4 屏） | ⬜ | P1 | feature-ledger 待办；IMP polish |
| F30 | 全局动画时长/缓动枚举检查：避免新增页面复制粘贴曲线 | ⬜ | P1 | F5；AppNavHost 私有 EaseOut |
| F31 | 颜色单一职责审计：结构色 vs 交互色不混用 | 🔧 | P2 | NUDGE 3 色彩；DS accent 规则 |
| F32 | 设计系统文档补齐 8 套主题的完整色值表（background/surface/accent 等全 Token） | 🔧 | P2 | DS §2 仅列 6 列 |
| F33 | 沉淀「禁用渐变/玻璃后的替代手法库」：发丝描边、色阶、负空间、单一强调色 | ⬜ | P2 | DS §1.3；QIAOMU 极简/瑞士国际主义风格 |
| F34 | 设计系统验收清单补项：动态字号、主题巡检、非文本对比、图标对比 | ⬜ | P1 | DS §9.1；ID §10 |

---

### G 无障碍与视觉验收（13 条）

| ID | 条目 | 状态 | 优先级 | 依据 / 说明 |
|---|---|---|---|---|
| G1 | 8 主题文本与语义色 4.5:1 自动断言 | ✅ | — | PaletteContrastTest |
| G2 | 非文本对比度（图标、控件边框、开关、焦点）3:1 自动断言 | ⬜ | P1 | NUDGE 15；PRORULE |
| G3 | 色觉缺陷模拟截图评审（红绿/蓝黄）并记录结果 | ⬜ | P2 | IMP colorize；QIAOMU a11y |
| G4 | 系统高对比度文字/色彩校正模式适配确认 | ⬜ | P2 | ID §14 第 6 条 |
| G5 | 减弱动态效果下所有状态变化仍清晰可辨 | ⬜ | P2 | ID §10；IMP motion |
| G6 | TalkBack 语义审计：图标按钮名称、选中/展开状态、装饰图标隐藏 | ⬜ | P1 | PRORULE；QIAOMU 空状态 |
| G7 | 200% 字体缩放全屏无截断验收 | ⬜ | P1 | IMP android.md font_scale；ID §10 |
| G8 | 触控目标 48dp 截图/代码审计（含相邻 ≥8dp） | 🔧 | P2 | DS §4.3；PRORULE |
| G9 | 状态非纯色编码审计：选中、进度、错误、定时、当前主题 | 🔧 | P2 | DS §1.3；ID §10 |
| G10 | 深色主题对比度独立评审（不沿用浅色结论） | ✅ | — | PaletteContrastTest；PRORULE |
| G11 | 外接键盘/焦点遍历可见性与焦点归还测试 | ⬜ | P3 | ID §3 焦点管理 🧪 |
| G12 | 横竖屏、分屏、小屏回归矩阵文档化 | ⬜ | P2 | DS §9.1；PRORULE pre-delivery |
| G13 | APCA 对比度补充评估（可选，作为 WCAG 之外的参考） | ⬜ | P3 | QIAOMU / IMP colorize |

---

### 视觉风格参考索引（来自 Qiaomu 44 风格与 12 展示背景）

- 与「暖纸编辑 + 干净影厅」气质一致的候选：极简主义（minimalism）、瑞士国际主义（swiss-style）、线稿/单线（line-art）、扁平设计（flat-design）。当前主方向仍为 shadcn/ui 中性 + 东方纸墨强调色，不切换到 44 风格中的具象皮肤。
- 明确不采用：拟物、新拟态、玻璃/液态玻璃、粗野主义、蒸汽波、赛博朋克、全息箔等与「无装饰渐变、发丝描边」禁令冲突的风格。
- 展示背景已筛 4 种：纸本编辑（editorial）、磨砂穹顶（frosted）、UI 容器（ui_container）、瑞士扁平（swiss_flat）。

### 备注（已核实的现状缺口）

1. `res/drawable/ic_launcher.xml` 仍是旧占位且含蓝色 `#FF4CC9F0`，与全局无蓝规则冲突（B7）。
2. `PlaybackService` 通知 `setSmallIcon(R.drawable.ic_launcher)` 会把彩色启动图标当通知小图标（B9）。
3. `themes.xml` 只有 `windowLightStatusBar`，未声明 `windowLightNavigationBar`（API 27+ 运行时可设置；v0.3.2 已同步 DS §2.2 说明，值资源补齐仍见 A30）。
4. 跟随系统明暗、SplashScreen、平板分栏、Motion.kt、Haptics、骨架屏、色弱/高对比度均未落地（对应 A6/A7/B10/D5/F5/F7/D14/A20/A21）。
5. `docs/design-system.md` 的 `omitted` 五项（启动图标最终方案、自适应图标生成、跟随系统明暗、预测性返回、平板分栏）全部仍待完成（F21）。

---

### B 新增产品与视觉条目

> 说明：每条只描述一件事。优先级 P0 阻断/明显缺陷，P1 近期高价值，P2 中期打磨，P3 远期。依据中的 NUDGE=Shift Nudge 16 原则，QIAOMU=qiaomu 风格/词典，IMP=impeccable（android/craft-floor），DSYS=design-system 技能，STYLE=ui-styling/shadcn 规范，LOGO=logo-generator 技能。

#### B1 播放器控件与浮层视觉（12 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-001 | 定义 320dp 窄屏下视频五键控制组（48+52+72+52+48 + 4×8dp=304dp，加两侧 16dp 栅格=336dp）的溢出收缩规则：缩间距或步长键改 48dp | 播放器视觉 | P1 | PlayerControls.kt PlayerCenterControls；NUDGE 16；IMP craft-floor |
| R2PV-002 | 修复 `PlayerHudPill` 音量/亮度进度条填充在浅色主题的近黑不可见问题：改用白色或专用 HUD 填充 token（v0.3.2 已修复，残余覆盖层 Token 化见 03 文档） | 播放器视觉 | P0 | PlayerControls.kt L486；NUDGE 15 对比度；IMP android |
| R2PV-003 | 建立三套浮层的视觉角色 token 表：瞬时 HUD（78% 黑底、0.9 缩放入场）、长按倍速条（76% 黑底、无缩放）、进度拖动气泡（surfaceElevated、8dp 圆角），禁止互相混用 | 播放器视觉 | P2 | PlayerScreen.kt L733、PlayerControls.kt L459/L504、PlayerSeekBar.kt；NUDGE 13 视觉；DSYS component tokens |
| R2PV-004 | 音量超过 100% 时 HUD 与音量弹层统一用 `warning` 色并显示「软件增益 ×N.NN」标识，区分普通音量与增益音量 | 播放器视觉 | P1 | VolumeGainPolicy、PlayerControls HUD；DS §2 warning 用途；NUDGE 4 沟通 |
| R2PV-005 | 为左右半屏纵向手势加入首次使用引导浮层（左侧亮度/右侧音量图标 + 文案，可永久关闭），并让调节中 HUD 带左/右位置提示 | 播放器视觉 | P2 | PlayerGestureHandlers；NUDGE 9 可供性；IMP craft-floor |
| R2PV-006 | 把 HUD 垂直定位偏移 `-112dp`（PlayerScreen.kt L732）改为相对底栏高度的锚点规则，覆盖横屏/矮屏与字幕安全区，避免遮挡中心控制组 | 播放器视觉 | P2 | PlayerScreen.kt；IMP layout adaptation；QIAOMU 词典「光学居中」 |
| R2PV-007 | 设计控制层锁定状态的视觉：锁定按钮激活色、锁定后隐藏其他控制、长按解锁进度提示；解锁前后主播放键可见性规则 | 播放器视觉 | P2 | 产品清单 L160；NUDGE 9；DS §1.3 非颜色唯一编码 |
| R2PV-008 | 定义字幕默认样式 token：字号 16sp/20sp 两档、行高 1.35、白字 + 70% 黑底或黑描边、底部安全距离 48dp、最多 2 行；写入 DS §6.5 | 播放器视觉 | P1 | 产品清单字幕 115–125；NUDGE 1 排版/15 对比度；IMP craft-floor |
| R2PV-009 | 字幕样式设置页提供实时预览小窗：至少在白底、深色底、复杂画面三种背景上即时展示字号/颜色/描边/位置效果 | 播放器视觉 | P2 | 产品清单 L122；NUDGE 13 视觉；QIAOMU 词典 |
| R2PV-010 | 定义音轨/字幕轨道选择弹层视觉：轨道名 + 语言/声道标签 + 选中勾选 + 「关闭字幕」行 + 默认轨道标记 | 播放器视觉 | P2 | 产品清单 L114–115；UI-styling/shadcn 选择列表规范；NUDGE 2 网格 |
| R2PV-011 | 规范控制层与顶栏/底栏/中心组显隐的分层时间（中心先 160→180ms，栏 180/160ms）并与系统栏显隐节奏一致，避免同帧齐跳 | 播放器视觉 | P2 | PlayerScreen.kt L491–725；NUDGE 10 动效；IMP motion |
| R2PV-012 | 规定视频顶栏最多 3 个操作图标，超出功能（如投屏、音轨、字幕、更多）统一收进「更多」菜单，并定义菜单图标与排序 | 播放器视觉 | P2 | PlayerControls.kt TopBarOverlay；产品 L175；NUDGE 11 希克定律 |

#### B2 媒体库 / 聚合 / 历史 / 检索视觉（15 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-013 | 设计剧集/系列聚合卡片：封面、集数徽标「12 集」、整季进度条、继续观看主按钮，与普通文件夹卡视觉区分 | 媒体库视觉 | P1 | 产品 L27；NUDGE 2 网格/5 比例；QIAOMU 卡片词典 |
| R2PV-014 | 设计剧集详情/分季页：季切换芯片、每集行（S01E01 + 标题 + 时长 + 进度）、当前集 accent 高亮、批量/连续播放入口 | 媒体库视觉 | P1 | 产品 L27；NUDGE 2/7；DS §4.2 形状 |
| R2PV-015 | 设计完整「播放历史」页：按日期分组标题（今天/昨天/本周）、条目行信息层级、进度条、空态与加载骨架 | 媒体库视觉 | P1 | 产品 L31；QIAOMU 49/58 空态；NUDGE 16 |
| R2PV-016 | 历史页清除操作视觉：单条滑动/长按删除、顶部「清空全部」用次要文字按钮 + 危险确认弹层，成功后 Snackbar 提供撤销 | 媒体库视觉 | P2 | 产品 L31/L264；NUDGE 9/15；IMP craft-floor |
| R2PV-017 | 定义收藏星标视觉：缩略图/列表行角标与时长角标避让、未选/已选图标切换与触觉反馈、收藏页空态 | 媒体库视觉 | P1 | 产品 L23–24；DS §1.3 非颜色唯一编码；NUDGE 15 |
| R2PV-018 | 设计批量多选模式视觉：顶栏计数/全选/取消、缩略图选中遮罩 + 勾选圈、未选/禁用态对比度 | 媒体库视觉 | P1 | 产品 L39；DS §6.4；NUDGE 15 |
| R2PV-019 | 设计批量底部操作栏：最多 4 个主操作 + 「更多」溢出、危险项 error 色、避开导航栏安全区 | 媒体库视觉 | P1 | 产品 L40；IMP android.md safe-area；DS §4.3 |
| R2PV-020 | 设计批量/移除操作影响确认弹层视觉：条目数量突出、说明「仅移除库记录，不删除原文件」、主次按钮层级 | 媒体库视觉 | P2 | 产品 L41；NUDGE 4 沟通/9；QIAOMU 46 底部面板 |
| R2PV-021 | 设计播放队列弹层视觉：当前播放项 accent 高亮、拖拽把手、40dp 缩略图、单条移除按钮、循环/随机切换入口 | 媒体库视觉 | P1 | 产品 L103–106；QIAOMU 46 底部面板；NUDGE 2 |
| R2PV-022 | 设计播放列表/合集封面视觉：自动取前 4 项拼图（复用 FolderCoverMosaic 规则）、空列表插画与新建入口 | 媒体库视觉 | P2 | 产品 L29；HomeScreen FolderCoverMosaic；QIAOMU 58 |
| R2PV-023 | 规定搜索界面视觉：顶栏搜索框激活/清除按钮、结果高亮用 accentContainer 底不改排版、长路径中间省略、高亮片段上下文省略规则 | 媒体库视觉 | P1 | 产品 L8–9；QIAOMU 14 文本截断；NUDGE 16 |
| R2PV-024 | 规定筛选/排序芯片栏视觉：横向滚动边缘渐隐、已选筛选计数徽标、芯片 44dp 高、与排序按钮同一行时的换行规则 | 媒体库视觉 | P1 | 产品 L12/16；DS §4.3；QIAOMU 61 切换组 |
| R2PV-025 | 规范排序下拉菜单视觉：当前排序项勾选、升降序切换用图标按钮 + 文案、菜单项 48dp 高与按压态主题化 | 媒体库视觉 | P2 | 产品 L15–16；QIAOMU 30 下拉菜单；NUDGE 9 |
| R2PV-026 | 设计媒体详情底部弹层视觉：元数据键值两列对齐、路径小字可复制、观看进度条与「标记为已看完/重置」按钮区 | 媒体库视觉 | P2 | 产品 L33/L38；DS §4.2；IMP craft-floor |
| R2PV-027 | 统一媒体长按快捷菜单视觉：图标 + 文字、分组分隔线、危险项 error 色、长按预览缩略图（可选） | 媒体库视觉 | P2 | 产品 L228；QIAOMU 30；NUDGE 15 |

#### B3 空态 / 文案 / 插画（6 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-028 | 建立空态文案矩阵：为空库、空目录、搜索无结果、收藏空、历史空、已隐藏空、导入无媒体、加载失败 8 个场景各定义标题（≤12 字）/说明（≤30 字）/唯一主按钮 | 文案与空态 | P1 | 产品 L13/261；NUDGE 4 沟通；QIAOMU 58 空状态；ASD-STE100 |
| R2PV-029 | 建立产品术语表并单测：导入/媒体库/目录/文件夹/继续观看/续播/历史等固定用词，界面与文档禁止同义词混用 | 文案与空态 | P1 | DS 写作规则；NUDGE 4；QIAOMU 词典 |
| R2PV-030 | 设计音频大尺寸封面占位（196dp 竖屏/160dp 横屏）：用几何唱片/声波品牌图形替代居中放大的 48dp MusicNote 图标 | 文案与空态 | P2 | PlayerAudioLayout.kt、MediaThumbnail.kt；QIAOMU 58；IMP craft-floor |
| R2PV-031 | 设计视频无缩略图占位：在 16:10/16:9 横幅内保持图形比例与占位文字条，不与音频方形占位共用同一构图 | 文案与空态 | P2 | MediaThumbnail.kt；NUDGE 5 比例；F26 |
| R2PV-032 | 设计媒体权限预说明页视觉：逐条说明视频/音频权限用途、拒绝后的降级入口、与系统权限弹窗时机衔接说明 | 文案与空态 | P2 | 产品 L64/223/252；NUDGE 9 可供性；EMPTY 空态体系 |
| R2PV-033 | 规范错误态视觉分级：可重试错误（网络/播放失败）用主按钮重试；不可恢复错误（文件失效）用「重新定位/移除」次按钮，错误色只用于图标/边框 | 文案与空态 | P2 | 产品 L42/169；NUDGE 9；DS §1.3 |

#### B4 系统集成视觉（10 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-034 | 设计通知栏媒体样式视觉（MediaStyle）：64dp 封面、标题/副标题单行、进度条、上一集/播放暂停/下一集图标、通知 accent 着色 | 系统集成视觉 | P1 | 产品 L132–133；PlaybackService.kt；IMP android |
| R2PV-035 | 设计锁屏/系统媒体中心控制样式：封面、进度条与控件排布适配主题 accent，并与应用内 72dp 主键比例逻辑一致 | 系统集成视觉 | P2 | 产品 L132/L177；IMP craft-floor |
| R2PV-036 | 设计通知权限预说明卡片/弹层视觉（解释用途 + 继续/暂不），与系统首次请求时机分离，避免进入播放器即弹系统框 | 系统集成视觉 | P2 | 产品 L199；PlayerScreenEffects.kt NotificationPermissionEffect；NUDGE 9 |
| R2PV-037 | 设计分享/接收落地页视觉：多文件列表预览、数量/大小汇总、「直接播放」主按钮与「导入媒体库」次按钮 | 系统集成视觉 | P1 | 产品 L186；NUDGE 9；QIAOMU 46 |
| R2PV-038 | 设计 ACTION_VIEW 外部打开单文件的进入过渡与失败态视觉，标题缺省值/返回行为与内部播放页一致 | 系统集成视觉 | P2 | 产品 L185；IMP motion；NUDGE 4 |
| R2PV-039 | 设计桌面小部件 4×2「继续观看」视觉：跟随系统动态圆角、封面 + 黑遮罩、进度条、播放按钮、浅/深/纯黑背景适配 | 系统集成视觉 | P1 | 产品 L196；Widget 需独立资源不可直接读 Compose token；QIAOMU；IMP android |
| R2PV-040 | 设计桌面小部件 2×2 快捷入口（继续播放/最近导入）与多尺寸缩放规则，规定最小尺寸下隐藏文字只留图标与进度 | 系统集成视觉 | P2 | 产品 L197；NUDGE 5 比例；IMP craft-floor |
| R2PV-041 | 规定动态 App Shortcuts 图标与标题规范：每项 ≤10 个中文字符、单色矢量图标、最多 4 项 | 系统集成视觉 | P3 | 产品 L195；NUDGE 11；DS §1.3 |
| R2PV-042 | 设计 PiP 画中画小窗视觉：进入/退出动效、小窗内播放/暂停/关闭控件与圆角裁切 | 系统集成视觉 | P2 | 产品 L126；IMP android |
| R2PV-043 | 规范预测性返回手势预览的视觉转场：上一屏缩放 0.9 + 16dp 圆角，与当前 220/140ms 转场曲线统一 | 系统集成视觉 | P2 | 产品 L253；interaction-design §14 第 1 条；IMP motion |

#### B5 本地化与多设备布局（9 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-044 | 英文界面排版审计：设置分段芯片（如「仅当前音视频」）、按钮与顶栏英文长标签的换行/缩字/等宽分配规则 | 本地化与多设备 | P1 | 产品 L249/310；DS §3；C11；NUDGE 16 真实内容 |
| R2PV-045 | RTL 镜像视觉回归：返回箭头使用 AutoMirrored、进度条方向、播放器左右手势分区映射翻转与截图验证 | 本地化与多设备 | P2 | interaction-design §10 镜像布局（🧪）；产品 L310 |
| R2PV-046 | 时间/日期本地化宽度规则：12 小时制 AM/PM 与长月份名称下时间轴、卡片角标、历史分组的等宽占位与截断策略 | 本地化与多设备 | P2 | 产品 L311；DS §1.1 等宽数字；C16 |
| R2PV-047 | 中英混排规范落地：中文标题 letterSpacing 归零、英文/数字用负字距、中英间空格与混排基线在 Type.kt 和文案模板统一 | 本地化与多设备 | P2 | 视觉 C4/C7/C18；IMP typeset；DS §3 |
| R2PV-048 | 折叠屏展开/合拢时布局切换的视觉连续性：保留列表位置与选中态，双栏之间用 1dp borderSubtle 分隔，不做整屏重建闪跳 | 本地化与多设备 | P2 | 产品 L210；视觉 D5；IMP android layout |
| R2PV-049 | 折叠屏书本模式/铰链避让规则：双栏内容不跨铰链，播放器视频在单侧居中且控制栏不跨折痕 | 本地化与多设备 | P3 | 产品 L260；IMP layout adaptation |
| R2PV-050 | 建立 Android TV 遥控器焦点态 token：2dp accent 外框 + 1.04 缩放、无触摸 ripple 依赖、默认焦点落在第一个可操作卡片 | 本地化与多设备 | P2 | 产品 L204；G11；IMP android；DS §1.3 焦点态 |
| R2PV-051 | 定义 TV 10-foot 排版与安全区：标题 ≥24sp、卡片最小宽 160dp、5% 过扫描边距、横屏目录网格列数规则 | 本地化与多设备 | P3 | 产品 L204；NUDGE 1 排版/5 比例 |
| R2PV-052 | 规范分屏/自由窗口下（可用高度 <400dp）播放器控制组与底部弹层的密度降级：按钮 48dp 行、隐藏次要说明、弹层允许全高 | 本地化与多设备 | P2 | 产品 L210；D34；IMP android |

#### B6 设计系统 / Token / 工具治理（8 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-053 | 建立 Token 单一源导出管道：用 `tokens.json` 或 Kotlin 源生成/校验 Color.kt、Type.kt、Spacing.kt 与 DS 表格，CI 阻断 docs↔代码漂移 | 设计系统治理 | P1 | DSYS 三层 Token；视觉 F3/F12/F25；GEB 同构 |
| R2PV-054 | 编写 shadcn/ui ↔ Material3 组件映射表：AlertDialog、ModalBottomSheet、Switch、Slider、Chip、DropdownMenu 的 shape/color/ripple/focus 覆盖规则，杜绝默认 Material 紫与默认形状泄漏 | 设计系统治理 | P1 | STYLE/ui-styling；IMP craft-floor；DS §1 表面语言 |
| R2PV-055 | 将浮层/控制组入场缩放起始值（中心 0.92、HUD 0.9、退场 0.94）收进 Motion token，禁止组件内联写死 | 设计系统治理 | P2 | PlayerScreen.kt；视觉 F5；IMP motion |
| R2PV-056 | 建立 `@ThemePreviews` 多主题 Compose 预览样本集：8 主题 × 12 个通用组件（按钮/芯片/卡片/空态/顶栏/角标/弹层等）入版本库 | 设计系统治理 | P2 | 视觉 F17；IMP craft-floor；DSYS |
| R2PV-057 | 设计 QA 截图回归接入 CI：失败基线自动产出并排 diff 图与 HTML 报告，PR 模板要求附 8 主题关键屏截图链接 | 设计系统治理 | P2 | 视觉 F17/F29；IMP craft-floor；产品 L255 |
| R2PV-058 | 编写通用组件 12 状态矩阵文档：default/hover/focus/pressed/selected/disabled/loading/error/light/dark/RTL/200% 字体逐项标注期望视觉与测试覆盖 | 设计系统治理 | P2 | STYLE；IMP craft-floor；DS §9.1 |
| R2PV-059 | 建立 shadcn CSS 变量 ↔ AppColors 语义映射表（--background/--foreground/--card/--muted/--border/--ring），便于未来 Web/桌面端复用同一语义体系 | 设计系统治理 | P3 | STYLE；DSYS；视觉 F3 |
| R2PV-060 | 修复文档漂移：DS §2.2 断言、视频/音频播放器主题规则、7:1 对比度断言；同步 README 状态与 feature-ledger 主题名/测试数（v0.3.2 已完成 DS 断言、README 状态与 7:1 测试；feature-ledger 等残余项继续） | 设计系统治理 | P0 | A2–A6；GEB 同构；DS 作为唯一事实源 |

#### B7 品牌 / 商店 / 帮助（9 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-061 | 设计首次启动 3 页引导视觉：品牌图形/插画、标题、正文、分页点、跳过与主按钮；风格与无封面占位插画统一 | 品牌与帮助 | P2 | 产品 L252；LOGO；QIAOMU 极简/线稿 |
| R2PV-062 | 设计启动页品牌过渡：系统 SplashScreen 图标/底色到首页的衔接，遵守减弱动态效果，退出前不出现空白帧 | 品牌与帮助 | P2 | 视觉 B10/B11；IMP motion/android |
| R2PV-063 | 编写应用商店截图叙事脚本：8 张截图内容（首页 Hero/目录层级/播放器手势/主题/设置/自动更新/本地隐私/横屏）+ 每张 ≤8 字卖点字幕 + 设备框模板 | 品牌与帮助 | P2 | 视觉 B28；LOGO；QIAOMU 版式 |
| R2PV-064 | 准备商店列表文案：标题 ≤30 字、简短说明 ≤80 字、完整描述分段、ASO 关键词与中英文版本 | 品牌与帮助 | P2 | 视觉 F28；品牌规范；LOGO |
| R2PV-065 | 设计应用内帮助中心排版模板：可折叠 FAQ 分组、步骤编号、内嵌截图 12dp 圆角 + 1dp borderSubtle、离线可用 | 品牌与帮助 | P2 | 产品 L314；IMP craft-floor；DS §4.2 |
| R2PV-066 | 设计「支持格式与权限」说明表视觉：格式/容器/编解码支持级别、权限用途表、窄屏宽表自动转卡片 | 品牌与帮助 | P2 | 产品 L94/314；NUDGE 16；IMP android |
| R2PV-067 | 规范隐私政策与开源许可页排版：长文行宽 ≤72ch、标题 h2/h3 层级、链接用 accent + 下划线、更新日期置顶 | 品牌与帮助 | P2 | 产品 L312–313；视觉 C23；IMP typeset |
| R2PV-068 | 产出 README/GitHub Release 头图与预览截图规范：用 logo-generator 暖纸/深墨两套背景导出 1280×640 头图，截图按主题配对 | 品牌与帮助 | P3 | 视觉 B26/B27；LOGO 展示背景；B29 |
| R2PV-069 | 规范更新日志呈现排版：版本号 + 日期 + 分组条目 + Markdown 链接；更新弹窗限 4 行摘要并附「查看完整日志」 | 品牌与帮助 | P2 | 产品 L286–288；DS §3；NUDGE 4 |
