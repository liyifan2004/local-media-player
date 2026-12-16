# OneFrame（一格）Round 2 资料与技能原则审核报告

> 审核对象：`/Users/liyifan/Projects/oneframe-player/.tmp/backlog/round1-sources.md` 第一部分（第 1–334 行）与第二部分标题/条目。
> 交叉核对时间：2026-12-16。只读核对，未改动任何源文件。项目当前提交 `ac54be6`（v0.3.1）。

---

## A 遗漏/错误清单（逐条）

- **A1 版本基线过时**：`round1-sources.md` 第 4 行与第 337 行仍写 **v0.3.0**。仓库实际 `app/build.gradle.kts` 为 `versionCode = 5 / versionName = "0.3.1"`，提交 `db96a27` 已修复浅色主题下视频主播放键图标、音频页顶栏/步长/进度条/工具键、视频遮罩控件与弹层滑杆对比度（`docs/release.md:54`、`docs/feature-ledger.md`）。基线应改为 **v0.3.1**，并把“浅色播放器已修”写入基线避免重复派工。
- **A2 忽略目录现状缺失**：`.gitignore:17` 已忽略 `/.tmp/`、`.gitignore:19` 已忽略 `/.smyw/`（提交 `4dfdbea`），round1 未记录；总览/流程条目涉及 smyw 预览时需以“已 gitignore、不污染工作区”为前提。
- **A3 图标状态需更精确**：round1 写“图标仍待选”**方向正确**（`docs/design-system.md:20` omitted 列“启动图标最终方案（01–07 待选）”，`AndroidManifest.xml:21` 仍引用 `@drawable/ic_launcher`）。但遗漏两点：① 旧占位 `app/src/main/res/drawable/ic_launcher.xml` 内含 **天蓝 `#FF4CC9F0`**，已违反项目 `forbidden_hues`（blue/sky/cyan/teal）；② `.tmp/final/` 已有 `oneframe-master/foreground/background/mono` 等自适应图标导出物、`.tmp/icon-proposals/` 有更早 4 个候选（01-frames/02-fold/03-shelf/04-echo），均未接入，round1 未登记。
- **A4 qiaomu-ui-learn 统计错误**：
  - `src/` 实际 **23 个 `.ts` 文件**（4490 行），不是 26 个（`ls src/*.ts`、`wc -l src/*.ts`）。
  - `data/catalog.json` 的 184 类构成为 **pages 99 + sections 75 + animations 9 + systems 1**；round1 写“pages 约 100+ 类”“animations 10 类”不准确，列出的动画分类也只有 9 个。
  - `learn-view.ts` 文案是 **“每日一学 / Learn today”**（`src/i18n.ts:70-71,286-287`），不是“每日一挑”。
  - `learnui.json` 字段被混写：条目（entries）有 `platform/aka/akaZh/fuzzy/fuzzyZh/description/descriptionZh/prompt/debugPrompt/parts/related`；风格（styles）有 `scope/origin/aliases/code/brief/confusedWith/seeAlso/signals/accessibility`。round1 字段列表把 `parts`（条目字段）与 `accessibilityZh/briefZh`（风格字段）混在一起，并漏掉 `platform`（web 31 / macos 31）、`code`（代码配方）、`origin`。
- **A5 qiaomu 安装位置、隐私与联网域缺失**：插件实际安装在 `~/Documents/Obsidian Vault/.obsidian/plugins/qiaomu-ui-learn/`（版本 1.0.3，`main.js` 约 2.78 MB，另有 `manifest.json/styles.css`）。README“联网与隐私”明确：**无统计/无上报**；仅用到功能时访问 `kombai-assets.b-cdn.net`（缩略图）、`kombai.com` 与 `agent.kombai.com`（打开原页/HTML 源码）、`radio.qiaomu.ai`（设置页打赏/公众号二维码）；评分、点评、收藏夹、测验进度保存在库内 `.obsidian/plugins/qiaomu-ui-learn/data.json`（另有 `update-notes.json`）。版权/来源：图库目录与缩略图属 Kombai Gallery；词典/风格源自 namethatui.com 经 `joeseesun/learnui` 整理，中文译文与插件代码 MIT（`README.md`、`NOTICE.md`）。
- **A6 ui-ux-pro-max 数据口径不完整**：`data/catalog-summary.json` 显示 styles **total 89 / searchable 80 / active 51 / supplemental 29 / deprecated 9**；round1 只写“80 种风格（51 个 active）”，易被误读为总量 80。另实际还有 `googleFonts 1934`、`stackGuidelines 1346`、`upstreamPhosphorIcons 1512`（105 个 curated icons 之外）。round1 未让“完全本地查询/不把私有数据写入 query 或持久化输出”“不得假定技术栈”“空结果重试一次仍失败须说明默认建议”“accessibility 先查可观察结果”等 `SKILL.md` 约束进入总览要点（仅部分提及）。
- **A7 design-system 提炼不完整**：§6.1.7 覆盖了三层 token、命名、部分组件规格与状态优先级，但遗漏：
  - **Table 组件规格与 tokens**（表头 muted、行 hover muted、单元格 padding 16/12）；
  - **Error 状态规格**（输入框 red-500 边框、red/20% 聚焦环、下方 red-600 helper、错误图标、有效后清除）；
  - **ARIA 状态样例**（`aria-disabled="true"`、loading 用 `aria-busy="true"` + `aria-describedby` + sr-only 文本、错误用 `aria-invalid="true"` + `aria-describedby` + `role="alert"`）；
  - **变体覆写模式**（组件内局部自定义属性 `--component-bg/--component-fg` 实现 color/size variant）；
  - **Tailwind 集成**（HSL CSS 变量便于透明度、shadcn/ui 对齐、`@theme`/动画 tokens）与脚本（`generate-tokens.cjs`、`validate-tokens.cjs`、`html-token-validator.py`）；
  - **Slide 决策系统**（BM25 CSV：15 deck strategies、25 layouts、25 copy formulas、25 chart types、情绪弧/1/3 与 2/3 pattern break）。
- **A8 brand 提炼过薄**：§6.1.5 只列主题名，遗漏全部可执行数值与清单：
  - Logo clear space = **图形（mark）高度**；数字最小宽度：完整 Logo **120px**、图标 **24px（favicon）/32px（UI）**，印刷完整 **35mm**、图标 **10mm**；
  - 颜色规则（不改色、不用渐变、不用透明、不加阴影/效果）与 **10 条绝对禁止**（拉伸/旋转/阴影/渐变/未批准颜色/描边/繁忙背景/裁切/重排/加元素）；联名等重视觉重量、可加分隔线；
  - Voice vs Tone 定义与四维光谱（Formal↔Casual、Simple↔Complex、Serious↔Playful、Reserved↔Expressive）；3–5 特质 + voice chart + 场景 tone 表；
  - 一致性审计频率（Website 每月；Social/Email/Sales 每季；全品牌每年）；资产目录命名/`manifest.json` 元数据/审批清单；
  - 脚本全貌：`inject-brand-context.cjs`、`validate-asset.cjs`、`extract-colors.cjs`、`sync-brand-to-tokens.cjs`（round1 只概括“脚本注入/校验/提取/同步”）。
- **A9 配套技能细节遗漏**：
  - `design` 图标参考缺“SVG 禁嵌入字体/光栅图、最少 path 节点、12 个类别（navigation/action/communication/media/file/user/commerce/data/development/social/weather/map）、Gemini 3.1 Pro 纯文本生成 SVG”；
  - `banner-design` 缺“文字对比 ≥4.5:1”、精确尺寸表（FB 封面 820×312、X Header 1500×500、LinkedIn 1584×396、YouTube 2560×1440、IG 1080×1920/1080×1080、Google Ads 300×250 等）、印刷与文件名/日期前缀约定；生成视觉提示词须禁文字；
  - `social photos` 尺寸表缺失（FB 1200×630、LinkedIn 1200×627、YT 1280×720、Pinterest 1000×1500，round1 仅 IG 与 X）；
  - `ui-styling` 缺 Canvas 视觉设计层职责、Tailwind v4 `@theme`/container queries、参考文件与 `shadcn_add.py`/`tailwind_config_gen.py` 脚本；
  - `slides` 缺“所有 slide 必须导入 design-tokens.css、仅用 CSS 变量、Chart.js 画图、键盘/点击/进度导航、居中、以说服/转化为目标”的硬性要求。
- **A10 impeccable 关键内容遗漏**：
  - **`reference/operate.md`**（OneFrame 所属 Operate 模式深度规则）几乎未提炼：单一字体家族、固定 rem 比例不使用流体 clamp、更紧字号比例 **1.125–1.2**、丰富语义状态词表（hover/focus/active/disabled/selected/loading/error/warning/success/info）、强调色只用于主操作/当前选中/状态指示、侧栏/工具栏/面板增加**第二中性层**、响应式是结构性重排、骨架屏用于内容加载而非居中 spinner、空态要教用户、浮层必须逃出 `overflow:hidden` 祖先（portal/fixed）、动效 **150–250ms**、Product 禁止编排式入场、Modal 是最后手段、统一组件词汇、labels/buttons/data 禁用 display 字体、不重造标准控件、系统字体可用、一致性优先于惊喜；
  - **`reference/mode-operate.md`**：世界只提供 **type/palette/density/一个具名 signature move**，绝不提供布局/导航/控件；signature move 必须具体命名（不能只剩配色）；
  - **`reference/shape.md`**：每轮 2–3 个问题、默认 1 轮、不问 CSS 值或 canned aesthetic lanes、输出 7 段 brief 后停下确认；
  - **`reference/new-work.md`**：颜色策略四档 Restrained/Committed/Full palette/Drenched、明暗由“谁在什么光线下使用”的物理场景句决定、已耗尽默认字体表（Fraunces/Playfair/Cormorant/Lora/Crimson/Newsreader/Syne/Space Grotesk/Space Mono/IBM Plex/Inter-as-display/DM Sans/DM Serif/Outfit/Plus Jakarta/Instrument Sans）与 AI 默认妆感校准、Direction contract 六段；
  - **`reference/document.md`** 精确约束：frontmatter 顶层只允许 `colors/typography/rounded/spacing/components`（motion/breakpoints/shadows 入 sidecar `extensions`）、组件子 token 最多 8 属性、颜色用描述性 slug、不静默覆盖、最多两轮结构化提问；
  - **`reference/craft-floor.md`**：Refuse 中“几何遮罩伪装有机轮廓”的对策是 **生成 alpha matte/透明裁切资产**（round1 只写禁止项未写修法）；另漏 utilities `hooks`/`doctor`/`pin` 及 `init` 别名 `teach`；
  - x2 帖称“Impeccable 内置 62 条界面质量检查规则”，round1 未标注来源与核实状态；实际 `SKILL.md` 未列 62 条，规则分布在 `reference/*.md` 与 `detect` 引擎，应标为**帖子说法、未逐条核验**。
- **A11 Emil 22 技能核对结论**：`~/.claude/skills/` 与 `/tmp/skill-inspect/skills/skills` 中 **22 个全部存在，且 round1 §6.4 编号 1–22 对每个都有原则摘要，无整项遗漏**。逐项仍有小缺口：
  - `animate-expo` 缺“Setup that silently breaks motion”（用 `npx expo install` 对齐版本、`GestureHandlerRootView` 必须包根、Reanimated 4 需 New Architecture、Expo Go 不是性能环境）与 **120fps**（`CADisableMinimumFrameDurationOnPhone`，帧预算 8ms）；
  - `mobile-native` 缺 Baseline meta/CSS 样板（`viewport ... interactive-widget=resizes-content`、`-webkit-text-size-adjust:100%`、`theme-color` 按 prefers-color-scheme 两条）与 Never Ship 表；
  - `gestures` 缺“第一决策：底部抽屉优先 Base UI Drawer，已有 Vaul 则保留，仅无库覆盖时手写”；
  - `emil-design-eng` 的 `@starting-style`（旧浏览器 `data-mounted` 回退）、`scale()` 同时缩放子元素、3D transform、`clip-path` 的 tabs 双层裁剪/对比滑块等技法只提名词未列做法；
  - `ask-emil`/`ask-sonner` frontmatter 为 `disable-model-invocation: true`（需显式调用），`write-swift` 与项目无关的结论正确。
- **A12 遗漏的来源（项目本地）**：`/Users/liyifan/Projects/oneframe-player/.tmp/icon-design-skill/` 是一份独立克隆的 **Jaksenc/icon-design** 技能（`skills/icon-design/SKILL.md` + 10 份 references + `scripts/icon_tool.py audit` + examples/evals），round1 完全未列；同目录还有 `.tmp/icon-proposals/`（4 个早期图标方案）、`.tmp/final/`（adaptive 图标导出物）、`.tmp/icon-studio.html`、`.tmp/design-20261216/proposal.html`、`.tmp/design-20261216/ui-proposal.html`、`.tmp/design-20261216/build_icons.py` 等过程产物未在总览登记。
- **A13 X 文章来源/媒体口径遗漏**：文章文本提到作者开源了高保真网站复刻 Skill `tanglele110-hash/levision-website-reproduction`，round1 未记录；`x-article.txt` 里的 `[MEDIA/ENTITY]` 占位在 `x-article.json` 中对应媒体实体（含文章封面与插图 URL），round1 未说明未读取/未分析这些图片；`rel.json` 实际是 GitHub API 限流错误信息，不是有效来源，round1 也未说明（建议注明“抓取失败、已弃用”）。
- **A14 logo-generator 工具链遗漏**：`assets/background_library.html`（724 行 WebGL 背景库，6 种动态背景）未列；`scripts/svg_to_png.py` 依赖 `cairosvg`、默认 1024×1024；`scripts/generate_showcase.py` 默认模型 `gemini-3.1-flash-image-preview`、支持 `GEMINI_API_BASE_URL`；`assets/showcase_template.html` 依赖 Tailwind CDN + React 18 UMD + Babel + Google Fonts；产出路径应精确为 `.tmp/design-20261216/icons/svg/*.svg`、`.tmp/design-20261216/icons/exports/*-512.png`、展示页 `.tmp/design-20261216/icons-showcase.html`（不在 `icons/` 内，round1 第 65 行括号易误读）。
- **A15 nudge 许可约束遗漏**：`SKILL.md`/README license 写明“Free to use. Share it unchanged, with this notice and a link to shiftnudge.com/skill. Don't sell it or include it in any paid product.”；round1 只提用法未提不得商用/修改分发要求；另连接 Shift Nudge MCP 时应优先 `read_skill`（round1 提了优先，但未写“以 MCP 为准”）。
- **A16 内部矛盾/伪新增条目**：
  - 第 2 部分 **042**“强制 tabular 防跳动”——`docs/design-system.md` 全局规则 5 与 `Type.kt` 已落地，应改为“回归门禁”，不是新增；
  - **039**“每屏字号层级 ≤3 档”——`docs/design-system.md` §3 已规定“标题层级不超过三档”，应补验证而非新需求；
  - **064** 前半“保持滚动位置（已有）”已实现，只保留“回到顶部”；
  - **071** 要求“分段控件指示器轻量位移 ≤240ms”却引用“Emil: animate-expo tab 不滑动”——两者矛盾。应澄清：**分段控件/选择指示器**可滑动（选择反馈），**内容 tabs 切换**不滑动/仅交叉淡入；且属高频选择（tens/day）应压到 <150ms 或仅轻量指示器；
  - **082/083** 按压反馈与 scale 反馈应合并成一条规格，避免重复派工；
  - **054 与 159** 都是平板主从/分栏，重复；
  - **113 与 115** 都涉及“禁止滚动驱动装饰动效/滚动淡入”，可合并或交叉引用。
- **A17 圆角表述不精确**：round1 §8 写 shadcn `rounded-lg` 的“8/10/12dp 阶梯”，但项目 `docs/design-system.md` 实际 `shape.radius: [6,10,12,16,24]`（无 8dp），卡片为 12dp；应写“项目圆角阶梯 6/10/12/16/24dp，卡片取 12dp”。
- **A18 项目测试/状态核对（供校准）**：`docs/interaction-design.md` 状态分布 ✅82 / 🧪15 / ⬜9 / —17 与 round1 完全一致；仪器测试 @Test 合计 20（8 个文件）与 round1 一致；`docs/design-system.md` 仍为 `stage: draft`、`version: 2.0`、`omitted` 含图标/跟随系统/预测性返回/平板分栏，round1 描述准确。

---

## B 缺失原则补充（逐条，含来源）

- **B1 图标制作基线（Jaksenc/icon-design，`.tmp/icon-design-skill/skills/icon-design/references/vector-construction.md`）**：先复用宿主图标集/尊重现有 Binding；无宿主规范时默认 16×16 网格 1.25 描边、24×24 网格 1.5 描边；结构以 0°/45°/90° 为主、圆角克制；按 `stroke_width × use_size / viewBox_height` 计算实际渲染描边；切口用透明 path/mask 而非双缝硬切；小尺寸合并/闭合细节时另画一个 Master；独立导出物不含脚本、远程资源、嵌入位图、宿主属性；`currentColor` 或平台语义 token；inline mask/clip/gradient 的 id 必须实例内唯一。
- **B2 图标光学评审（`icon-design/references/optical-review.md` + `design-principles.md`）**：线-圆接头避免端点突出成结；深色拐角先排查重叠描边/急性转角/短突檐；空隙按膨胀后最近绘边测量；实心圆/方块略缩进边界并重新居中旋转图形以等化视觉质量；filled 变体只删有意义的内部标记，保留足够实体；在文字旁的真实使用尺寸、浅色/深底（深底细线因 irradiation 显重）双背景检查；用 Squint（模糊）看整行光学质量；关键地标在最小尺寸必须保留。
- **B3 Logo 使用硬规范（`brand/references/logo-usage-rules.md`）**：clear space = logo mark 高度；数字最小宽度 完整 120px / 图标 24px（favicon）/32px（UI）；印刷完整 35mm / 图标 10mm；颜色版本 Full Color/Reversed/Monochrome Dark/Monochrome Light；禁止改变品牌色、渐变、透明、阴影/效果、拉伸、旋转、描边、繁忙背景、裁切、重排、加元素；联名时等高、留出分隔、双方各用批准色；文件按 full-horizontal/icon-only 分目录并提供 SVG/PNG/PDF 等格式。
- **B4 品牌 Voice/Tone 与审计（`brand/references/voice-framework.md`、`consistency-checklist.md`、`asset-organization.md`、`approval-checklist.md`）**：Voice=稳定人格，Tone=随场景变化；四维光谱（Formal↔Casual、Simple↔Complex、Serious↔Playful、Reserved↔Expressive）；3–5 个“是…不是…”特质、voice chart（Trait/Do/Don't）、场景 tone 表、4 条 voice 测试问题；一致性检查覆盖 Logo/Colors/Typography/Imagery/Voice/Channel；审计频率 Website 月度、Social/Email/Sales 季度、全量年度；资产目录命名与 manifest 元数据（id/版本/状态/标签）、审批清单与归档规则。
- **B5 三层 Token 与组件规格补全（`design-system/references/component-specs.md`、`component-tokens.md`、`states-and-variants.md`、`token-architecture.md`）**：Table tokens（表头 muted/行 hover muted/单元格 padding 16×12）；Error 态（输入边框 red-500、聚焦环 red/20%、helper red-600、图标 red-500、在输入下方、有效后清除）；ARIA 示例（`aria-disabled`、`aria-busy`+`aria-describedby`+sr-only、`aria-invalid`+`aria-describedby`+`role="alert"`）；颜色/尺寸变体用组件局部自定义属性覆写；Tailwind 集成采用 HSL 变量（便于透明度）并与 shadcn/ui 同构；校验脚本 `generate-tokens.cjs` / `validate-tokens.cjs` / `html-token-validator.py`；无障碍对比阈值 4.5:1 / 大字 3:1 / UI 组件 3:1 / 焦点指示 3:1。
- **B6 Design-system Slide 决策系统（`design-system/SKILL.md` 与 `data/slide-*.csv`）**：15 套 deck strategies + 情绪弧与 sparkline beats；25 布局 + 组件变体/动画；25 文案公式（PAS/AIDA/FAB 等）；25 图表类型 + Chart.js 配置；按 1/3 与 2/3 位置做 pattern break（What Is 挫折 ↔ What Could Be 希望）；所有 slide 导入 `design-tokens.css`、只用 CSS 变量、Chart.js 绘图（非 CSS 柱）、带键盘/点击/进度导航、居中、以说服/转化为目标；用 `slide-token-validator.py` 校验。
- **B7 Impeccable Operate 模式规则（`impeccable/reference/operate.md`）**：Product UI 的失败模式不是平，而是“无目的的陌生感”；One family 通常足够（无需 display/body 配对）；固定 rem 标度不使用 clamp 流体标题；字号步进比例 1.125–1.2；颜色默认 Restrained（单表面可 Committed），必须标准化 10 个状态语义（hover/focus/active/disabled/selected/loading/error/warning/success/info），accent 仅用于主操作/当前选中/状态指示，第二中性层用于侧栏/工具栏/面板；响应式是结构性（折叠侧栏/表格/列）；每个交互组件必须齐 7 态（default/hover/focus/active/disabled/loading/error）；内容加载用 skeleton 而非居中 spinner；空态要教界面；浮层不能被 `overflow:hidden/auto` 祖先裁切（dialog/popover/fixed/portal）；动效 150–250ms、只传状态、无编排式页面入场；Modal 是最后手段，先试 inline/渐进替代；禁止装饰动效、跨屏组件词汇不一致、labels/buttons/data 用 display 字体、重造标准控件、非激活态高饱和色；可接受系统字体、标准导航（顶栏+侧栏、面包屑、tabs、命令面板）、高密度、一致性优先。
- **B8 Impeccable Operate 世界边界（`impeccable/reference/mode-operate.md`）**：世界只能借四样：**type、palette、density、一个具名 signature move**；绝不提供布局、导航模型、控件；每次先写产品 shell/工作区/首要数据与状态，再放 signature move；signature move 必须具体（如“服务健康画成地铁图”“日程按时刻表列律排”）；标准平台控件；comp 必须是工程师能从平台标准组件构建的真实屏幕，不是世界的绘画道具；自检“盖住名字仍像本类产品、能完成工作、至少和品类标杆一样干净且更独特”。
- **B9 Impeccable Shape 与新视觉工作（`impeccable/reference/shape.md`、`new-work.md`）**：Shape 每轮 2–3 个相关问题、默认 1 轮、不倾倒问卷、不问 CSS 值/审美选项、不提前选视觉方向；输出 7 段 brief（Job/audience、Outcome/proof、Selected direction、Scope/boundaries、States/ranges、Interaction/layout、Constraints/open decisions）并停下确认；New-work 颜色策略四档 Restrained/Committed/Full palette/Drenched；明暗由一句物理场景（谁/在哪/什么光）决定；除非有非同类的理由，避开已耗尽默认字体表（Fraunces、Playfair、Cormorant、Lora、Crimson、Newsreader、Syne、Space Grotesk、Space Mono、IBM Plex、Inter-as-display、DM Sans、DM Serif、Outfit、Plus Jakarta、Instrument Sans）；避免 cream+serif、near-black+neon、broadsheet、flat saturated ink 等 AI 集群外观；改版保留产品真相并替换旧视觉世界而非抛光；在相关 brief 写 Direction contract 六块（THESIS/OWN-WORLD/STORY/FIRST VIEWPORT/FORM/FINISH）。
- **B10 Impeccable Document/Craft-floor 补充（`impeccable/reference/document.md`、`craft-floor.md`）**：DESIGN.md frontmatter 顶层只允许 `colors/typography/rounded/spacing/components`（motion/breakpoints/shadows 放 sidecar `.impeccable/design.json` 的 extensions）；组件可引用 primitive（`{colors.primary}`），primitive 不互相引用；颜色用描述性 slug；组件子 token ≤8 属性；最多两轮、每轮 ≤3 个结构化问题（Creative North Star/Overview 语气/颜色性格/elevation 与组件哲学）；已有 DESIGN.md 不静默覆盖（先展示再问 refresh/overwrite/merge）；镜像/CSS 侧变化先验当前 tokens/组件/资源新鲜度；craft-floor 对“几何遮罩伪装有机轮廓”的修法是生成 alpha matte/透明裁切资产，而不是仅禁止。
- **B11 Taste-skill 系统与排版数字（`.claude/skills/taste-skill/references/system.md`、`SKILL.md`）**：全页唯一系统（一个按钮形状/圆角家族/卡片配方/发丝线/角控件尺寸/link 外观/区块模板）；间距标度 4/8/12/16/24/32/48/64/96/128；标题到内容 48px（手机 32）、卡片间距 24px（手机 12）；正文 16px+、行高 1.5–1.8、`--ink` ≥7:1、`--muted` ≥4.5:1（仅 labels/dates/meta/标题灰色续句）；大字号 muted/hover 至少 3:1；sentence case；labels 13px@500，不用 tracked caps/small caps；斜体仅引用/署名/联系人；行宽 ≤62ch；任何文字不低于 13px；禁止 marker 式彩色高亮；fine pointer 才做 hover；焦点环 2px、3:1、不隐藏于固定 header 下；skip link 第一 Tab 可见；HTML `lang` 与页面语言一致。
- **B12 Taste-skill 文案硬规则（`.claude/skills/taste-skill/references/copy.md`、`copy-tells.md`、`copy-moves.md`）**：h1 2–8 词说清品类 + 买家/地点；首屏一个硬事实（数字/地点/价格/日期）；每个标题含名词；按钮 1–5 词动词+对象，禁 Learn more/Read more/Discover/Explore/More/Click here；每页最多 10 个不同动作标签、每屏主操作最多出现 2 次；hero 子行 15–30 词；正文不用比喻/诗/自造术语/广告话；禁问句标题（FAQ 除外）、冒号标题、全大写标签、感叹号、自造大写概念、footer 收尾语/pun；填充词清单（seamless、effortless、cutting-edge、unlock、elevate、supercharge、reimagine、next-generation、game-changing、powerful、robust 等）；假设事实标 `data-assumed`；无 open-now 行从假设事实生成；`copy-lint` FAIL/WARN 分类。
- **B13 Taste-skill Gate 机制（`.claude/skills/taste-skill/references/gate.md`、`SKILL.md`）**：gate 在写页面前启动；默认最多 3 轮；WARN 默认不阻断，但 `hero-enter` 与 `moment-none` 按 FAIL 持有；`waivers.json` 每条 waiver 只覆盖一个 finding，`reason` ≥12 字符，目标需唯一匹配；检测器防绕过：`kit-edited`（kit 文件与 skill 副本不一致/旧版本）、`checker-gaming`（页面检测 webdriver/Playwright 钩子）、`gaming-suspect`（user-agent 检测 headless 等）；构建产物检查以构建后页面为准；copy-lint 的 FAIL 阻断、WARN 列出不阻断。
- **B14 ui-ux-pro-max 的 WCAG 2.2 与数据规则（`.claude/skills/ui-ux-pro-max/references/quick-reference.md`、`pro-rules.md`、`SKILL.md`）**：新增/易漏规则：`focus-not-obscured`（sticky/overlay 不遮焦点）、`focus-appearance`（焦点指示面积与 3:1）、`dragging-alternative`（拖动须有单指针/键盘替代）、`accessible-authentication`（允许密码管理器与粘贴、提供非认知替代）、`auto-rotation-controls`（自动轮播可暂停，聚焦/减弱动态时停止）、`redundant-entry`、`consistent-help`、`contextual-live-badge-updates`（完整上下文短语、不移动焦点、atomic）；pre-delivery 清单包含“提交后聚焦关联的 error summary”“认证允许密码管理器与粘贴”；查询契约：本地数据查询**不包含私有项目数据**、不持久化未验证输出、检测栈不得假定、一次重试仍无匹配要明说默认建议；数据口径：styles 89 总（80 searchable/51 active/29 supplemental/9 deprecated）、1934 Google fonts、1346 stack guidelines、105 curated icons + 1512 upstream Phosphor。
- **B15 qiaomu 学习机制与隐私实现（`qiaomu-ui-learn/README.md`、`src/learn-quiz.ts`、`src/settings.ts`、`NOTICE.md`）**：审美测验常数 `MASTER_STREAK=2`、`REVIEW_RATIO=0.15`、`RECENT=4`（最近 4 题不重复）；题池小于 4 返回空；全掌握后无题；本地数据 `.obsidian/plugins/qiaomu-ui-learn/data.json`（评分/点评/收藏/测验进度）与 `update-notes.json`；**无统计/无上报**；远程域仅 `kombai-assets.b-cdn.net`、`kombai.com`、`agent.kombai.com`、`radio.qiaomu.ai`；图库版权 Kombai、词典/风格源自 namethatui via learnui（中文译文与插件 MIT）；UI 分段控件用 `role=tablist`+`role=tab`+`aria-selected`，thumb 滑动，`ResizeObserver` 重测；tooltip 即时显示。
- **B16 Logo-generator 工程约束（`~/.claude/skills/logo-generator/SKILL.md`、`scripts/*.py`、`assets/*`）**：`svg_to_png.py` 需 `cairosvg`、默认 1024×1024 透明 PNG；`generate_showcase.py` 需 `GEMINI_API_KEY`、支持 `GEMINI_API_BASE_URL`、默认 `gemini-3.1-flash-image-preview`、`--all-styles`；`background_library.html` 为 6 种 WebGL 动态背景库，仅网页展示不进 Android；`showcase_template.html` 用 Tailwind CDN + React 18 UMD + Babel + Google Fonts；背景参考 12 种已覆盖，另有“深底白标/浅底黑标、克制饱和度、细噪点、微排版、慷慨留白”通用实现注记。
- **B17 Banner/Social/Icon 资产规格（`banner-design/SKILL.md`、`design/references/icon-design.md`、`social-photos-design.md`）**：banner 安全区中央 70–80%、单 CTA 右下最小 44px、最多 2 字体、正文 ≥16px/标题 ≥32px、广告文字 <20%、印刷 300DPI/CMYK/3–5mm 出血、文字对比 ≥4.5:1、不把文字画进生成图、文件名 kebab-case `{style}-{WxH}`、时间敏感活动加 `{YYMMDD}-` 前缀、按 campaign 建目录；社交图尺寸 FB 1200×630、IG 1080×1080/1080×1920/1080×1350、X 1200×675、LinkedIn 1200×627、YT 1280×720、Pinterest 1000×1500；导出后必须打开 PNG 核验；图标 SVG：viewBox 24 或 16、currentColor、`<title>`、无嵌入字体/位图、最少节点、round caps/joins、24px 设计并 16/48 验证。
- **B18 animate-expo 工程坑与 120fps（`~/.claude/skills/animate-expo/SKILL.md` §Setup/120fps）**：用 `npx expo install react-native-reanimated react-native-worklets` 对齐 SDK 版本（Expo 由 babel-preset-expo 自动配置 worklets 插件，裸 RN 需手动放最后）；`GestureHandlerRootView` 必须包裹根组件否则手势静默失效；Reanimated 4 需 New Architecture；Expo Go 不是性能环境，必须在 release build + 最慢支持设备判断手感；ProMotion iPhone 需 `CADisableMinimumFrameDurationOnPhone: true` 才可 120fps（帧预算 8ms）。
- **B19 mobile-native 网页端基线（`~/.claude/skills/mobile-native/SKILL.md`）**：viewpoint 使用 `width=device-width, initial-scale=1, viewport-fit=cover, interactive-widget=resizes-content`；`theme-color` 按 prefers-color-scheme 提供浅/深两条；`html { -webkit-tap-highlight-color: transparent; -webkit-text-size-adjust: 100%; overscroll-behavior: none; }`；输入 16px；控件 `touch-action: manipulation`；`user-select:none` 只给按钮/role=button 不给 body；所有 `:hover` 放 `@media (hover:hover) and (pointer:fine)`；Never Ship 表（禁 user-scalable=no、100vh 用于应用壳、`touchmove` preventDefault、无 viewport-fit 的 safe-area、桌面 UA 嗅探、只凭模拟器判定）。
- **B20 手势第一决策（`~/.claude/skills/gestures/SKILL.md`）**：抽屉/底部弹层默认使用成熟库/平台组件（Base UI Drawer；已有 Vaul 则保留），只在无库覆盖的自定义滑动卡片/特殊拖拽才手写；手势可中断是底线；释放用弹簧带速度，禁止 keyframe；回弹快且不在按钮关闭时弹跳。
- **B21 nudge 许可与评审细则（`~/.claude/skills/nudge/SKILL.md`）**：免费使用但须原样分享并保留声明与链接、不得出售或放入付费产品；接 Shift Nudge MCP 的 `read_skill` 时优先遵循它；回复首轮提供 Summary / What's off / Questions to push it / One thing to try / Working well，最多 5 事实 + 3 问题，后续轮次只说改进/剩余/一个新问题并省略页脚；截图对比度只能写估算并说明设备倍率假设。
- **B22 Impeccable Critique 执行规则（`impeccable/reference/critique.md`、`critique-rubric.md`）**：原生平台只运行 Assessment A（设计评审），不跑 `detect`（对原生返回空会被误读为干净）；web 有子代理时 A/B 必须独立并行，退化运行须首行标 `⚠️ DEGRADED: single-context (<reason>)`；每条缺陷独立编号 F1… 带 P0–P3、启发式、位置、问题与修法，不合并/不设上限；每个低于 4 分的启发式列出拿到下一分所需 finding；从 PRODUCT.md 派生 1–2 个项目 persona；报告末尾放提问或 `Questions skipped: <reason>`。
- **B23 brand 排版规范（`brand/references/typography-specifications.md`）**：行高 1.5（正文）/1.2（标题）；字距大标题负、小字微正；最大行长 45–75ch；正文最小 16px、注释最小 12px；字重层级与 font loading/fallback；可作为 `Type.kt` 与发布物料排版对照。
- **B24 pick-ui-library 选型细节（`~/.claude/skills/pick-ui-library/SKILL.md`）**：按任务而非用户点名的库匹配；先查已有依赖；只推荐一个并一句话说明用途；不在清单要明说已离开清单；图表实时流用 Liveline、否则 recharts；样式条件类用 clsx、真正多变体用 cva；手写 toast/无焦点 div 下拉/逐帧重渲染数字/直接渲染 1000+ 行/网状 props 都是典型错配。
- **B25 break-ui 资产化规则（`~/.claude/skills/break-ui/SKILL.md` Phase 3/6）**：开关固定底部居中、灰轨/白 pill、切换即时无动画、URL 持久、仅 dev；最坏 fixture 保留为回归测试；修复后需切回 Demo 确认不回归；报告分 What broke（Broken/Ugly/Fragile）/Decisions for you/What held up。

---

## C 建议补入总览的新条目（直接可合并进最终文档）

- **C1 基线行（替换 round1-sources.md 第 4/337 行）**：`项目当前基线（用于避免重复）：v0.3.1（commit e978ca5/ac54be6），Kotlin + Jetpack Compose Material3 + Media3 + Room；8 套非蓝浅深主题；已落地 shadcn/ui 式圆角卡片与 1dp 发丝描边；v0.3.1 已修复浅色主题下播放器主播放键、音频页控件、进度条与弹层滑杆对比度并在模拟器验证；docs/design-system.md 为 stage:draft v2.0（YAML + omitted + 五段正文 + 冲突取舍顺序 + 禁忌 + 速查卡）；docs/interaction-design.md 已审计 13 大类 123 个交互概念（✅82/🧪15/⬜9/—17）；Compose 仪器测试 20 项已实现；.smyw/ 与 .tmp/ 已在 .gitignore；启动图标仍待从 7 方案中定稿（ic_launcher.xml 仍为旧蓝色占位）。`
- **C2 qiaomu-ui-learn 段落修订**：把“src 26 个 TS”改为“23 个 TS（4490 行）”；把“animations 10 类”改为“9 类（pages 99 + sections 75 + animations 9 + systems 1 = 184）”；“每日一挑”改“每日一学”；补“安装位置 `~/Documents/Obsidian Vault/.obsidian/plugins/qiaomu-ui-learn` v1.0.3；无 telemetry；仅联网 kombai-assets.b-cdn.net / kombai.com / agent.kombai.com / radio.qiaomu.ai；本地数据 data.json；词典/风格 62 条平台 web 31 + macOS 31；图库版权 Kombai，词典/风格源自 namethatui via learnui（中文译文/插件 MIT）”。
- **C3 新增来源行「icon-design（Jaksenc/icon-design）」**：位置 `/Users/liyifan/Projects/oneframe-player/.tmp/icon-design-skill/`（项目本地克隆，未装到全局）；`skills/icon-design/SKILL.md` + 10 references（choose-a-symbol、system-decisions、design-principles、vector-construction、optical-review、review-loop、interface-design、reference-matching、delivery、tooling）+ `scripts/icon_tool.py audit`。提供：宿主图标系统优先、16/24 网格描边默认、SVG 构造、光学修订、family contract/Calibration specimen、导出与迁移、audit 工具。适用：图标定稿评审（01–07 方案）与未来自绘图标/空态插画；局限：偏静态图标系统与 SVG 工程，不覆盖 Android 自适应图标掩膜/启动页，`icon_tool.py` 需人工按工具说明运行。
- **C4 项目 .tmp 图标过程物登记**：`.tmp/icon-proposals/`（早期 4 方案：frames/fold/shelf/echo，各 mono/night/paper）、`.tmp/design-20261216/icons/`（当前 7 方案 SVG+512 PNG）、`.tmp/design-20261216/icons-showcase.html`（展示页）、`.tmp/final/`（adaptive 图标导出物，未接入应用）、`.tmp/icon-studio.html` / `proposal.html` / `ui-proposal.html`（旧提案页）；状态以用户待选的 7 方案为准，其余仅作历史记录，不进入应用资源（`design-system.md:20` omitted 仍列 01–07 待选）。
- **C5 design-system 补条**：在 §6.1.7 末尾补“另含 Table tokens/规格、Error 状态、ARIA `aria-disabled/aria-busy/aria-invalid/role=alert` 样例、局部自定义属性变体、Tailwind HSL 变量与 shadcn 对齐、`generate-tokens/validate-tokens/html-token-validator` 脚本，以及 Slide BM25 决策 CSV（15 strategies/25 layouts/25 copy formulas/25 charts + 1/3、2/3 pattern break）”。
- **C6 brand 补条**：在 §6.1.5 末尾补“Logo 硬数值：clear space=mark 高度；最小尺寸数字 120/24/32px、印刷 35/10mm；10 条绝对禁止；联名等高等重；Voice vs Tone 四维光谱与 voice chart；一致性审计频率（月/季/年）；资产目录+manifest+审批清单；4 个脚本”。
- **C7 ui-ux-pro-max 补条**：§6.1.1 数据规模补“styles 总 89（80 searchable/51 active/29 supplemental/9 deprecated）、1934 Google fonts、1346 stack guidelines、105 curated + 1512 upstream Phosphor”；规则补“WCAG 2.2 focus-not-obscured/dragging-alternative/accessible-authentication/auto-rotation-controls/redundant-entry/consistent-help/contextual-live-badge-updates；pre-delivery 认证与 error summary；本地查询不写入私有项目数据、不假定栈、重试一次失败须明示默认建议”。
- **C8 taste-skill 补条**：在 §6.2 内加“系统/文案/gate 细则”：严格单一 system + 间距/行宽/对比数值（见 B11）；标题品类+买家、首屏硬事实、禁问句标题/填充词/自造概念、`data-assumed`（见 B12）；gate 默认 3 轮、waiver 单条单 finding + 理由 ≥12 字符、WARN 不阻断但 `hero-enter`/`moment-none` 按 FAIL、`kit-edited`/`checker-gaming` 防绕过（见 B13）。
- **C9 impeccable 补条**：§6.3 头部/命令矩阵后补“Operate 深度规则（operate.md）、世界四要素与 signature move（mode-operate.md）、shape 提问与 7 段 brief、new-work 颜色策略/物理场景明暗/耗尽字体表/Direction contract、document frontmatter 5 顶层组 + 8 属性上限 + sidecar、craft-floor 几何遮罩修法=alpha matte；utilities hooks/doctor/pin、init 别名 teach；critique 双评估与原生禁用 detect；62 条为 X 帖说法未逐条核验”。
- **C10 Emil 补条**：§6.4 说明“22 个技能全部在 `~/.claude/skills` 与 `/tmp/skill-inspect/skills/skills`，逐项摘要完整”；在对应条目补 animate-expo Setup/120fps、mobile-native Baseline/Never Ship、gestures 默认 Base UI Drawer、emil-design-eng 的 `@starting-style`/3D transform/`clip-path` tabs 对比滑块技法。
- **C11 X 文章/帖子补条**：§4 补“文中提到作者开源 skill `tanglele110-hash/levision-website-reproduction`；x-article.txt 的 MEDIA 占位对应 x-article.json 媒体（未分析图片）”；§5 补“x2.json 的 Impeccable 62 条为原帖说法，未逐条核实；13 个 Web 工具均已有映射与不可直接安装/仅借鉴边界，建议表格增设‘局限’列以统一口径；rel.json 为 GitHub API 限流错误，丢弃”。
- **C12 其他细节补条**：§2 logo-generator 补 assets/background_library.html、svg_to_png 需 cairosvg 默认 1024、generate_showcase 模型/环境变量、showcase_template 依赖、精确产出路径；§3 nudge 补 license 不可商用/须原样分发；§6.1.2/6.1.6 补 banner/social/icon/slides 的具体数值与硬性要求（见 B17）；§8 圆角改“项目 6/10/12/16/24dp，卡片 12dp”。

---

## D 对 round1-sources 第二部分条目（源于技能的想法）的去重与增补（新增编号 R2S-001...）

### D.1 去重与修订（不新增编号，直接改原条目）

1. **042** 改为“tabular 数字已有（design-system 规则 5 + Type.kt），补回归检查/镜头点校验”，删除“新增”语义。
2. **039** 与 design-system §3“标题层级不超过三档”重复，改为“核查所有页面实际字号不超过三档（验证既有规则）”。
3. **064** 删除“目录切换保持滚动位置（已有）”描述，仅保留“回到顶部快捷入口”。
4. **071** 修正矛盾：分段控件/ChoiceChip 指示器轻量位移（≤150–240ms，按频次取低值）；**内容 tabs 切换不做滑动**（即时或极短交叉淡入）；不再引用“animate-expo tab 不滑动”作为滑动依据。
5. **082 + 083** 合并为一条“按压反馈统一规格”：按下即时视觉（Material ripple 或 scale 0.97/100–160ms，二选一并保持一致），按压不改变布局边界，不抬手才亮。
6. **058 + 059** 交叉引用：058 只负责 `enableOnBackInvokedCallback` 与预览动画接入；059 负责所有页面 Back 行为不拦截/不重置栈。
7. **113 + 115** 合并/交叉引用：App 内禁止无目的循环/装饰动效与滚动驱动逐节淡入，保留 loading 循环但离屏暂停。
8. **054 + 159** 重复（平板主从分栏），159 合并入 054 或改为“折叠屏/大屏扩展验证”。
9. **101 + 124 + 172** 交叉引用：101 为频次门槛评审，124 为改后复核，172 为自动门禁，不重复拆三项派工。
10. **121** 作为布局偏移总项，085/133/134/135 标为其子项或交叉引用。
11. **131 + 132 + 171** 合并为一个“最坏数据夹具”工作包：夹具 + Demo/Worst/Empty/One/1,000 toggle + 回归资产。
12. **143 + 144 + 048** 交叉引用：048 只管文案分类；143/144 管首启引导与空态组件行为，共用空态五要素定义。
13. **161 与 016** 交叉引用：016 负责 YAML 机器可读头，161 负责 stage/omitted 生命周期。
14. **172 + 173 + 012 + 013 + 033** 归口为一个“静态门禁入口”（颜色/裸值/蓝相/emoji/动效禁值/触控/对比/语义），避免 5 套重叠脚本。
15. **001 + 023**：023 主题卡“真实组件缩略”并入 001 主题体验台实现清单；001/002 保留（评分 vs 试用/隐藏开关）。

### D.2 新增条目（R2S-001...R2S-035）

- [ ] **R2S-001 基线同步**：将总览与最终文档基线统一为 v0.3.1；把 v0.3.1 已修的浅色播放器/音频页/滑杆对比度列为“已验证基线”不重复派工；注明 `.smyw/`、`.tmp/` 已入 `.gitignore`（仓库现状 + docs/release.md + commit db96a27）
- [ ] **R2S-002 旧启动图标蓝色清理**：在图标定稿前把 `res/drawable/ic_launcher.xml` 的旧天蓝 `#FF4CC9F0` 占位替换为无蓝中性占位；把禁蓝相位扫描从 Kotlin/XML 扩到所有资源文件；与 012/028 交叉（当前 `ic_launcher.xml` + DESIGN.md forbidden_hues）
- [ ] **R2S-003 引入 icon-design 流程**：图标评审/新图标绘制按 Jaksenc/icon-design 执行：宿主 Material Rounded 优先、`stroke_width × use_size / viewBox_height` 有效描边、16px 1.25/24px 1.5 默认、0/45/90° 结构、透明切口 mask、小尺寸另画 Master、`icon_tool.py audit --use-size`；用于 025–036（`.tmp/icon-design-skill/skills/icon-design/SKILL.md` + references）
- [ ] **R2S-004 图标光学质量验收**：实心圆/方略缩、旋转图形重居中、深浅底 irradiation 校重、关键地标最小尺寸保留、文字并排同尺寸检查、Squint 模糊看整行质量；产出 16/24/32/48dp 光学质量记录（icon-design `optical-review.md`/`design-principles.md` + logo-generator 检查表）
- [ ] **R2S-005 图标候选登记与清理**：登记 `.tmp/icon-proposals`（4 旧方案）→ `.tmp/design-20261216/icons`（7 方案，用户待选）→ `.tmp/final`（adaptive 导出物，未接入）→ 旧提案 HTML；只保留 7 方案作为候选，防止误用旧方案/旧蓝色占位（仓库 `.tmp/` + `docs/design-system.md:20` omitted）
- [ ] **R2S-006 品牌 Logo 规范落地**：把 clear space=mark 高度、数字最小尺寸 120/24/32px、印刷 35/10mm、10 条绝对禁止、无渐变/透明/阴影、联名等高等重写进品牌规范与发布物料检查（brand `logo-usage-rules.md`）
- [ ] **R2S-007 品牌 Voice/Tone 与审计制度**：Voice 固定人格/Tone 随场景，3–5 特质 + voice chart + 场景表；一致性审计月/季/年计划；发布素材命名目录+manifest+审批登记（brand `voice-framework.md`/`consistency-checklist.md`/`asset-organization.md`/`approval-checklist.md`）
- [ ] **R2S-008 组件规格补 Table/Error/ARIA**：补 Table tokens 与行 hover、Error 四件套（red-500 边框、red/20% 焦点环、red-600 下方 helper、图标）与清除规则、ARIA `aria-disabled`/`aria-busy`+hidden 文本/`aria-invalid`+`aria-describedby`+`role=alert`；纳入 069/125–129（design-system `component-specs.md`/`component-tokens.md`/`states-and-variants.md`）
- [ ] **R2S-009 组件变体局部 token 覆写**：颜色/尺寸变体用组件局部自定义属性覆写而非散落分支；映射为 Compose `CompositionLocal`/语义 token；禁组件级硬编码；与 004/005/069 联动（design-system `states-and-variants.md`）
- [ ] **R2S-010 设计 token 校验脚本化**：将 `validate-tokens.cjs`/`html-token-validator.py` 思想落为项目测试/脚本：检查裸 hex、非法蓝相、魔法圆角/间距、未登记 token；并入 172/173 统一门禁但保持单一入口（design-system scripts）
- [ ] **R2S-011 Operate 产品 UI 规则写入设计系统**：补 one family、固定 rem 标度、字号比 1.125–1.2、10 态语义词表、accent 仅 primary/current/state、第二中性层、骨架屏替代内容 spinner、空态教学、浮层逃出 overflow 祖先、动效 150–250ms、无编排式入场、Modal 最后手段、labels/buttons/data 禁 display 字体（impeccable `operate.md`）
- [ ] **R2S-012 定义每套主题/主屏的 signature move**：世界元素只借 type/palette/density + 一个具名 signature move，不借布局/导航/控件；每个主题/主屏写一句可施工的 signature move，避免“只换配色”（impeccable `mode-operate.md` + 用户多主题体验）
- [ ] **R2S-013 建立设计发现 brief 模板**：shape 规则（每轮 2–3 问、默认 1 轮、不问 CSS 值/审美选项、输出 7 段 brief 后停下确认）用于主题体验台/图标定稿/改版需求（impeccable `shape.md`）
- [ ] **R2S-014 改版方向约束**：先选颜色策略（Restrained/Committed/Full palette/Drenched），明暗由物理使用场景一句决定；避开已耗尽默认字体表；写 Direction contract 六段；保留产品真相不抛光旧视觉（impeccable `new-work.md`）
- [ ] **R2S-015 拒绝项修法补全与证据新鲜度**：有机轮廓须用 alpha matte/透明裁切资产而非几何遮罩；验证截图/golden 与当前 token/组件/资源同步；主题/变体双份截图（impeccable `craft-floor.md`/`audit.md`/`polish.md`）
- [ ] **R2S-016 把 taste-skill 系统数字映射进设计规范**：唯一 system、spacing 4/8/12/16/24/32/48/64/96/128、正文 16px+/行高 1.5–1.8/ink 7:1/muted 4.5:1、sentence case、label 13px@500、行宽 ≤62ch、最小 13px、无彩色高亮（taste-skill `system.md` + `SKILL.md`；与 039/043/069 对照）
- [ ] **R2S-017 文案规则本地化与 lint**：标题含名词/品类+对象、首屏硬事实、按钮动词+对象、禁问句标题/自造大写概念/填充词清单、假设标 `data-assumed`；把禁词/占位/未证实断言做成静态文案检查，与 045–052/172 合并（taste-skill `copy.md`/`copy-tells.md`）
- [ ] **R2S-018 设计验收 Gate 机制**：评审默认 3 轮、waiver 每条只对应一个 finding 且理由 ≥12 字符、WARN 不阻断但关键项（如首启/主题体验/空态）可升 FAIL、防绕过检查（kit-edited/checker-gaming）；映射到项目评审/CI 流程（taste-skill `gate.md`）
- [ ] **R2S-019 WCAG 2.2 补充检查项**：focus-not-obscured、dragging-alternative、accessible-authentication、auto-rotation-controls、redundant-entry、consistent-help、contextual-live-badge-updates；多错误表单提交后聚焦 error summary；并入 125–130/173（ui-ux-pro-max `quick-reference.md`/`pro-rules.md`）
- [ ] **R2S-020 查询与隐私流程约束**：ui-ux-pro-max 只查本地数据，不把项目私有数据写入 query 或持久化输出；先检测技术栈不得假定；一次重试仍无匹配须明示默认建议；与 146 隐私说明一致（ui-ux-pro-max `SKILL.md`）
- [ ] **R2S-021 借鉴 qiaomu 本地学习机制**：测验/评分采用间隔重复参数（连对 2 次掌握、15% 复习、最近 4 题不重复）；本地 JSON 保存无 telemetry；远程缩略图按需加载；用于主题体验台评分/排序与本地持久化设计（qiaomu `README.md`/`learn-quiz.ts`/`settings.ts`/`NOTICE.md`）
- [ ] **R2S-022 logo-generator 工具链约束入验收**：`svg_to_png.py` 需 `cairosvg`/默认 1024；`generate_showcase.py` 需 `GEMINI_API_KEY`、`GEMINI_API_BASE_URL`、默认 `gemini-3.1-flash-image-preview`；showcase 依赖 Tailwind CDN + React UMD + Google Fonts 仅展示页；`background_library.html` WebGL 不进 App；产出路径精确登记（logo-generator `SKILL.md`/scripts/assets）
- [ ] **R2S-023 发布素材规格补齐**：banner 安全区中央 70–80%、单 CTA 右下 ≥44px、最多 2 字体/正文 ≥16px/标题 ≥32px、文字对比 ≥4.5:1、广告文字 <20%、印刷 300DPI/CMYK/3–5mm 出血、文件名 `{style}-{WxH}` + 活动目录；社交图全尺寸表；导出后必须开图核验（banner-design `SKILL.md` + design `social-photos-design.md`/`icon-design.md`）
- [ ] **R2S-024 图标 SVG 生产约束**：viewBox 24/16、currentColor、`<title>`、无嵌入字体/位图、最少节点、round caps/joins、24 设计并 16/48 验证；仅用于自绘/品牌图标，不混入 Material Rounded 功能图标（design `references/icon-design.md` + 031）
- [ ] **R2S-025 真机/Release 性能验证基线**：判断手感/性能只在 release 构建 + 最慢支持设备；ProMotion/120Hz 确认高刷开关设置（RN/Expo 对应 `CADisableMinimumFrameDurationOnPhone`，Android 原生按现有 120Hz 真机项）；Expo Go/dev 构建不能作为依据（animate-expo `SKILL.md` + animation-performance + 120）
- [ ] **R2S-026 网页端移动原生基线（若发布页/网页端出现）**：viewport `interactive-widget=resizes-content`、`-webkit-text-size-adjust:100%`、`touch-action: manipulation`、`user-select:none` 仅控件、双 `theme-color`、hover 仅 fine pointer、Never Ship 清单（mobile-native `SKILL.md`）
- [ ] **R2S-027 手势实现优先平台/库**：底部弹层/抽屉优先 Compose `ModalBottomSheet`（Web 对应 Base UI Drawer；已有 Vaul 保留），仅无覆盖时手写；自定义手势补充 10px hysteresis/命中填充/拖离取消再拖回/并行识别失败者取消（gestures `SKILL.md` + apple-design §10）
- [ ] **R2S-028 动效审计与减法流程**：只读审计按 HIGH/MEDIUM/LOW leverage 排序、最多 4 条 missed、每项计划含精确文件/代码摘录/目标值/验证/手感检查；删除前排查隐藏初始态、依赖 animationend/transitionend 的代码、孤儿 keyframes/导入/配置；并入 172/174（improve-animations/remove-animations `SKILL.md`）
- [ ] **R2S-029 评审输出模板与 learn-taste 泛化**：nudge 固定输出 Summary / What's off / Questions / One thing to try / Working well + 原则编号 + 最多 5 事实 3 问题；learn-taste 规则按 Instance→Class→Universal 泛化、只记录用户表达过的规则、推断标 inferred 并确认、附日期与用户原话、长章节移 skill；细化 165/174（nudge `SKILL.md` + learn-taste `SKILL.md`）
- [ ] **R2S-030 最坏数据回归资产化**：Demo/Worst/Empty/One/1,000 rows 夹具保留为回归测试；修复后切回 Demo 回归；dev-only 开关底部居中灰轨白 pill、切换无动画、URL 持久；合并 131/132/171 执行（break-ui `SKILL.md` Phase 3/6）
- [ ] **R2S-031 Impeccable Critique 流程**：原生只跑 Assessment A（不跑 detect）；web 必须 A/B 独立（否则标 DEGRADED）；finding 独立编号 + P0–P3 + heuristic + 位置 + 修法，低分启发式列出下一分所需 finding；从 PRODUCT.md 派生 1–2 项目 persona；细化 166/167（impeccable `critique.md`/`critique-rubric.md`）
- [ ] **R2S-032 品牌排版规范对照 Type.kt**：字重层级、行高 1.5/1.2、字距随字号、最大行宽 45–75ch、正文最小 16px/注释最小 12px；只补项目 `Type.kt` 缺失项，不另起第二套字体系统（brand `typography-specifications.md` + 043）
- [ ] **R2S-033 图标审计门禁**：对自绘/品牌 SVG 运行 `icon_tool.py audit --use-size` 并附 Light/Dark 并排截图证据；未通过不合并（Jaksenc/icon-design `tooling.md`/`review-loop.md`；与 R2S-003 配套）
- [ ] **R2S-034 qiaomu 页面/区块对照表**：按 catalog 高相关分类（settings 205、audio-player 50、video-player 58、empty-state 34、error 53、dialog 125、segmented-control 55、command-palette 59、slider 55、filter-chips 50 等）建立 OneFrame 逐项对照表（已有/差距/不做），服务 147–158 功能排期（qiaomu `data/catalog.json`）
- [ ] **R2S-035 设计系统 Slide 决策系统（低优先）**：若产出发布复盘/设计评审演示，使用 15 strategies/25 layouts/25 copy formulas/25 charts 与 token 校验，不手写演示样式（design-system `SKILL.md` + `data/slide-*.csv`）

---

### 审核统计

- 核对来源：qiaomu-ui-learn（README/data/src/安装位置）、logo-generator（SKILL/3 references/assets/scripts）、nudge（SKILL/README）、x-article.txt/json、x2.json、ui-ux-pro-max + 6 配套技能、taste-skill、impeccable、22 个 Emil 技能（全部在 `~/.claude/skills` 与 `/tmp/skill-inspect/skills/skills`）、项目本地 `.tmp/icon-design-skill` 与图标过程物、项目当前仓库（v0.3.1）。
- 22 个 Emil 技能：全部存在且 round1 均有摘要；无整项缺失。
- 17 仓库：4 技能均安装；13 个 Web 工具均已在 §5 表格有映射与“不可直接安装/仅借鉴”边界说明。
- A 项 18 条；B 项 25 条；C 项 12 条；D 去重/修订 15 组；新增 **R2S-001–R2S-035 共 35 条**。
