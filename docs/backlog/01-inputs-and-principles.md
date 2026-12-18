# 01 · 输入资料、工具、技能与规范原则总览

> 基线：v0.3.2。第一部分由 Round 1 资料研究子代理在 v0.3.0 基线上通读所有来源后整理；第二部分是 Round 2 独立审核子代理逐项核对技能原文件后追加的校正、缺失原则与补充条目；§0 记录用户发布授权与 v0.3.2 状态。

## 0. 用户发布授权与 v0.3.2 状态

- 用户在 2026-12-16 明确授权：**该发布版本就发布版本，不用逐次确认；所有更新第一时间能在应用内自动更新**。已按 `scripts/release.sh` 依次发布 `v0.3.0`、`v0.3.1`、`v0.3.2`（当前 `versionCode=6 / versionName=0.3.2`，release commit `0c7a1c9`，tag `v0.3.2`，GitHub Releases latest 302 指向 `v0.3.2`，资产 `app-release.apk`）。
- `v0.3.1`：修复浅色主题下视频主播放键图标、音频页顶栏/步长/进度条/时间工具行、弹层滑杆对比度；模拟器实测视频与音频播放页。
- `v0.3.2`：修复主按钮加载态转圈与底色对比度（R2I-001 / R2EA-046）、HUD 音量/亮度进度条浅色对比度（R2I-002）、媒体续播进度条浅色可见性（R2I-003）；`PaletteContrastTest` 新增一级文字 ≥7:1 断言；同步 `docs/design-system.md` 导航栏属性说明与 `docs/release.md` 版本记录。
- 文中带 v0.3.0/v0.3.1 字样的 Round 1/2 记录为研究时点历史快照；当前事实以本文件 §0、`docs/backlog/00-README.md`、`docs/release.md` 与实际代码为准。

## 第一部分：用户提供的工具/资料/规范总览

### 1. qiaomu-ui-learn（乔木 UI 学习，Obsidian 插件）

**位置**：研究副本 `/tmp/skill-inspect/qiaomu-ui-learn/`；实际安装于 `~/Documents/Obsidian Vault/.obsidian/plugins/qiaomu-ui-learn/`（v1.0.3，无 telemetry，联网域仅 kombai-assets.b-cdn.net / kombai.com / agent.kombai.com / radio.qiaomu.ai）
- `README.md`：能力说明；`data/learnui.json`：44 种风格 + 62 个 UI 词典条目（字段含 `slug/name/nameZh/taglineZh/signals/accessibilityZh/briefZh/confusedWith/seeAlso/parts/apiNotesZh/promptZh/debugPromptZh`）；`data/catalog.json`：184 个分类、13,561 条设计索引（`cats` + `items`）；`data/demos.json`：每个词条的交互标本 HTML；`src/`：23 个 TypeScript 文件（4490 行）。

**它提供什么**
- 四个学习面：**灵感图库**（13,561 个真实网页/区块/动效/设计系统，184 分类，支持中英文分类与标签搜索）、**UI 词典**（62 个组件：正式名称、人话解释、API 速查、AI Prompt、Debug Prompt、可交互标本、解剖部件）、**风格图鉴**（44 种视觉风格：识别信号、易混淆对比、无障碍注意、代码配方、风格 Brief）、**审美测验**（看标本猜名字，间隔复习：连对 2 次算掌握、15% 复习概率、最近 4 题不重复）。
- 学习闭环：看图 → 学名词 → 做笔记（5 星评分 + 标签 + 点评，导出 Markdown）→ 测验 → 复制「复刻 Prompt」（截图 + 在线预览 + 步骤；页面/区块可带 HTML 源码）。
- 键盘友好：`/` 搜索、灯箱 ←/→ 切换、Enter 打开、测验 1–4 作答；收藏夹、最近浏览、我的点评；跟随 Obsidian 深浅主题、无额外强调色。
- 源码结构：`gallery-view.ts`（657 行，图库）、`learn-view.ts`（词典/风格标本馆 + 每日一学 / Learn today + 测验宿主）、`learn-style-modal.ts`、`learn-entry-modal.ts`、`learn-quiz.ts`（间隔重复）、`learn-review.ts`（评分/标签/点评/导出）、`replicate.ts`（复刻 Prompt）、`catalog.ts`、`learnui-data.ts`、`collections.ts`、`settings.ts`、`ui.ts`（胶囊分段控件 + 滑动 thumb + 即时 tooltip）、`i18n.ts`、`main.ts`、`qiaomu-home.ts` 等。
- 局限：面向 Web/Obsidian（CSS/ARIA/React 生态 API 与网页图库）；图片/原页依赖网络与 Kombai 版权，仅作学习参考，不可照搬品牌素材；词典条目标注 `platform` 为 web/macos 等，迁移到 Compose 需翻译语义（role、focus、animation API）。

**44 种风格全表（按 slug/中文名）**
1 skeuomorphism 拟物；2 neumorphism 新拟态；3 glassmorphism 玻璃拟态；4 liquid-glass 液态玻璃；5 web-brutalism 网页粗野主义；6 neobrutalism 新粗野主义；7 y2k；8 frutiger-aero；9 flat-design 扁平设计；10 minimalism 极简主义；11 claymorphism 黏土拟态；12 vernacular-web 民间网页；13 aqua；14 windows-aero；15 swiss-style 瑞士国际主义；16 bauhaus 包豪斯；17 memphis 孟菲斯；18 vaporwave 蒸汽波；19 art-deco 装饰艺术；20 cyberpunk 赛博朋克；21 pixel-art 像素艺术；22 corporate-memphis 企业孟菲斯；23 material-design 质感设计；24 terminal-hacker 终端黑客；25 frutiger-metro；26 anti-design 反设计；27 acid-graphics 酸性图形；28 risograph 孔版印刷；29 zine-collage 独立杂志拼贴；30 steampunk 蒸汽朋克；31 dieselpunk 柴油朋克；32 biopunk 生物朋克；33 afrofuturism 非洲未来主义；34 de-stijl 风格派；35 constructivism 构成主义；36 pop-art 波普艺术；37 surrealism 超现实主义；38 art-nouveau 新艺术运动；39 holographic 全息彩虹箔；40 isometric-3d 等距 3D；41 line-art 线稿/单线；42 hand-drawn 手绘涂鸦；43 fantasy-rpg 奇幻 RPG UI；44 lcars LCARS。

**与工具类 App 相关的风格要点（逐条）**
- **minimalism 极简主义**：约束“有什么”而非“怎么画”；元素削到仍能完成任务，留白 40–60%，有限/近单色配色，一个超大排版时刻。无障碍：灰配白是经典 4.5:1 翻车点；删装饰不能删可供性，核心操作不可藏进神秘图标；展示大标题需响应式钳制。
- **swiss-style 瑞士国际主义**：数学 12 栏网格、单一中性 grotesk、左对齐右侧参差、黑白 + 单一扁平强调色（经典瑞士红 #e30613）、去装饰；#111 配 #fff 21:1，但瑞士红配白约 4.9:1，红配黑会翻车；海报式 96px/9–10px 不能照搬屏幕，正文 ≥16px、图注 ≥12px；相对单位避免 200% 缩放崩坏。
- **flat-design 扁平设计**：纯色 2D、无模拟深度、简单字形图标、颜色承担层级；无障碍代价是指示性弱——按钮/链接要有不会认错的可供性与状态；文本 4.5:1、控件边界 3:1；绝不能为“干净”删焦点轮廓。
- **material-design 质感设计**：z 轴分层 elevation、数字纸张、FAB、墨涟漪、大胆主色 + 强调色、8dp 网格、动效表达层级；无障碍：仅靠 elevation 的可供性弱（白卡在 #FAFAFA 上可能不足 3:1），forced-colors 下阴影消失；白字配 Pink A200 约 3.3:1 不合格；动效是承重墙，减弱动态效果时生长/位移改瞬切或淡入、关涟漪。
- **art-deco 装饰艺术**：镜像对称、太阳放射纹/扇形、阶梯收分、黑底描金 + 宝石色、大写描金题字；金色渐变暗端在 #0b0b0e 上会掉到 4.0:1（建议纯色 #c9a227 或每端 ≥#9c7f22）；全大写 + ≥0.2em 字距只用于标题/短标签；密集纹样会视觉颤动、挡在文字区外并 aria-hidden；旋转太阳纹需 reduced-motion。
- **line-art 线稿/单线**：统一粗细轮廓线、无实心填充、单色墨迹、技术制图精确；线宽 ≥1.5px 且对背景 ≥3:1；纯线框控件可点性弱，需 hover/focus/缩放/虚线框等非颜色线索；触控目标仍 ≥44px；圆角 0–4px、无阴影。
- **glassmorphism 玻璃拟态**：半透明 + 强背景模糊、鲜艳背景透出、1px 亮边、层叠大投影；文字对比度随背景不稳，需对最差区域实测或加对比度 scrim；`prefers-reduced-transparency` 退化为近不透明；低端设备开销大，模糊失效时布局仍成立。与 **liquid-glass** 区别：液态玻璃只给悬浮控制层，玻璃拟态是任意表面的装饰皮肤。
- 其他可借鉴对照：**neumorphism 新拟态**明确警告“别用于功能性界面”（对比度塌陷、弱视难找控件）；新粗野主义/y2k/蒸汽波等偏展示型，不适合本地工具 App 的日常界面；线稿/极简/瑞士/扁平更适合“中性、克制、内容优先”的播放器。

**62 个 UI 词典条目全表（slug）**
`text-scramble, spring, easing, masonry, bento-grid, hamburger-menu, lightbox, marquee, pointer, alert, slider, color-well, form-field, truncation, drag-and-drop, divider, progress-indicators, window, split-view, scroll-view, search-field, save-panel, token-field, combo-button, level-indicator, column-view, outline-view, three-dots, menu-bar, context-menu, disclosure-triangle, dock-badge, focus-ring, inspector, panel, popover, popup-pulldown-combo, segmented-control, sheet, sidebar, stepper, toolbar, traffic-lights, vibrancy, toast, dialog-drawer-sheet, popover-dropdown-tooltip, scrim, skeleton-spinner, combobox, command-palette, accordion, tabs, badge-chip-pill, breadcrumbs, sticky-fixed, focus-ring-web, empty-state, hover-card, switch-checkbox-radio, toggle-group, menu-bar-extra`

**重点组件条目要点**
- **empty-state 空状态**：不带责备地解释现状 + 最有用的下一步；属于被设计的产品状态而非留白/错误；组成：`state-illustration`（aria-hidden，不充当标签）+ `recovery-action`（解决为空的主动作）。
- **badge-chip-pill 徽标/标记/胶囊/标签**：Badge 是挂在对象上的小计数/状态记号；Chip 是可选中/编辑/移除的紧凑可交互标记（删除按钮带 aria-label、选中态 aria-pressed）；Pill 只是外形；Tag 通常不可交互的分类元数据；应按用途选词而非只看圆角。
- **segmented-control 分段控件**（macOS 条目）：一排相连选项，选中项有常驻按下/填充样式，可有 segment divider；与 toggle-group 的区别在语义（设置/呈现模式切换 vs 共享内容面板的 tabs）。
- **toggle-group 切换组**：紧凑相关按钮整体当一个选择控件；单选形态即分段控件，用 `role=radio`/`aria-checked` 表征选中，适合立即切换视图/模式；不适合给不同内容面板贴标签（那是 tabs）。
- **tabs 标签页**：平级视图共用一个内容区，任何时刻恰好一个 active；活动指示器（常见下划线）持续且平滑移动；方向键切换；适合紧密相关视图，不适合有先后顺序的流程。
- **toast 轻提示（Snackbar）**：非模态瞬时状态消息，自动消失，不打扰流程；不占布局固定位置、不要求确认；组成：toast viewport（固定角落堆叠）、status message（`role=status` polite 播报、不移动焦点）、toast action（如 Undo）。
- **dialog-drawer-sheet**：模态对话框居中、遮挡、适合短决策/专注任务；抽屉侧滑保留上下文、适合浏览/编辑；底部面板从底部升起、紧凑操作/移动端；三者都需明确关闭方式与受管焦点，含 modal surface + scrim。
- **popover-dropdown-tooltip**：popover 点击触发可装富内容并停留至显式关闭/点外关闭；dropdown 点击触发、可键盘导航的菜单列表、选中即关；tooltip 不可交互、悬停/聚焦出现、离开失焦消失。
- **progress-indicators**：Spinner 只表示“请在等待”；确定型进度环/线性进度条表达已知完成量；百分比标签必须与无障碍进度值同步；组成 spinner / progress-ring / progress-bar / track / percentage-label。
- **skeleton-spinner**：Skeleton 预览即将到达内容的几何结构、减少布局偏移；Spinner 用于时长未知的等待；结果或错误出现后都不应继续保留；含 shimmer sweep。
- **accessibility 相关**（词典内 `focus-ring` / `focus-ring-web` 等）：可见焦点环、焦点不被富余装饰吞没；条目本身未单列 accessibility 词条，但风格条目的 `accessibilityZh` 与组件语义（role/aria）贯穿全部。

**184 个分类结构（catalog.json）**
- 页面 `pages/*`（99 类）：与 OneFrame 高相关——`settings`(205)、`audio-player`(50)、`song-and-podcast-detail`(65)、`tv-show-and-movie-detail`(41)、`playlists`(38)、`media-editor`(50)、`empty-state`(34)、`loading`(34)、`permission`(50)、`progress`(50)、`search`(50)、`trash-and-archive`(50)、`timeline-and-history`(50)、`notifications`(34)、`add-and-create`(34)、`bookmarks-and-collections`(50)、`suggestions-and-similar-items`(50)、`guided-tour-and-tutorial`(50)、`error`(53)、`dark-mode`(50)。
- 区块 `sections/*`：`video-player`(58)、`dialog`(125)、`drawer`(50)、`toast-notification`(50)、`segmented-control`(55)、`skeleton-loader`(55)、`slider`(55)、`toggle-switch`(59)、`filter-chips`(50)、`search-bar`(50)、`command-palette`(59)、`tabs`(50)、`accordion`(50)、`breadcrumb`(50)、`context-menu`(50)、`dropdown-menu`(50)、`popover`(50)、`stepper`(50)、`carousel`(111)、`grid-list`(50)、`stacked-list`(50)、`gallery`(52)、`toolbar`(50)、`checkbox/radio/button/text-field` 各 55、`coach-marks`(50)。
- `animations/*`（9 类：spline、fan-carousel、hero-scrub、marquee、page-scrub、scroll-deck、scroll-float、spotlight-reveal、wipe-reveal 等，偏 Web 展示）；`systems/design-systems`(55)。

**对 OneFrame 的适用方式与局限**
- 适用：用风格条目的“识别信号 / 无障碍注意 / 易混淆对比”为 8 套主题写风格定位与禁用项；用词典条目做组件命名与语义校准（Badge/Chip/Tag、SegmentedControl/ToggleGroup/Tabs、Toast/Snackbar、EmptyState）；用 `catalog.json` 的页面清单做功能与页面检查表；用“复刻 Prompt”结构写功能提案/验收 Prompt。
- 局限：条目多描述 Web 与 macOS 原生行为（CSS `backdrop-filter`、`role`、`box-shadow`）；不能直接复制 CSS/代码；图库依赖远程缩略图且有版权限制；不包含 Android 生命周期、Compose 重组、系统返回/权限等平台知识。

---

### 2. logo-generator 技能

**位置**：`/Users/liyifan/.claude/skills/logo-generator/`（`SKILL.md`、`README.md`、`references/design_patterns.md`、`references/background_styles.md`、`references/webgl_backgrounds.md`、`assets/showcase_template.html`、`assets/background_library.html`、`scripts/svg_to_png.py`、`scripts/generate_showcase.py`）。
**已产出方案**：`/Users/liyifan/Projects/oneframe-player/.tmp/design-20261216/icons/`（7 个 SVG + 512px PNG）与 `icons-showcase.html`。

**5 阶段工作流**
1. **信息收集**：产品/品牌名（必需）、行业类别、核心概念（连接/流动/安全/简洁等）、设计偏好（极简/复杂、几何/有机、单色/指定色、冷/暖、专业/亲和）；问题要少而准。
2. **范式匹配与 SVG 生成**：至少 6 个不同变体（覆盖单一范式 + 混合构图、不同复杂度，彼此差异要实质而非参数微调），逐一给出设计理由；SVG `viewBox="0 0 100 100"`、代码整洁、`currentColor`、可选 web 展示微动效；用 `assets/showcase_template.html` 生成可对比、带 hover 与理由的交互展示页。
3. **迭代精修**：从 6+ 缩到 2–3 个，调参数/组合元素/改色或渐变/改动效/补方向，只做定向修改，不整体重来。
4. **高端展示生成**：`svg_to_png.py` 导出 1024×1024 透明 PNG；按产品类型从 12 背景里推荐 4 种并解释；`generate_showcase.py` 用 Nano Banana（Gemini 图像生成）以 PNG 为参考生成展示图；制作最终展示网页（微排版 + 素材下载）。
5. **交付**：交互 HTML、可编辑 SVG、PNG（多尺寸）、4 张专业背景展示图。

**核心设计原则**
- 技能层 6 条：提供多样性（≥6 变体）、从简开始、视觉与产品概念有意义连接、全尺寸可缩放、达到高端品牌质量、为不同场景提供多版本。
- 参考层 8 条“高端 Logo 铁律”：① 极致简洁（1–2 核心元素，最多 5–6 个形状）；② 慷慨留白（≥40–50% 画布空白）；③ 精确比例（viewBox 100 中主线宽 2.5–4px，点半径 2–8px，元素间距 ≥8–12px）；④ 不对称张力；⑤ 克制优于装饰（无渐变/阴影/多色）；⑥ 单一焦点；⑦ 结构稳定（线系统 ≥6 条或粗描边 3–4）；⑧ 留白切口必须是圆角（避免尖锐缺口）。
- 参考分析结论：一个完美元素胜过五个平庸元素；用减法（负空间）而非加法；径向节奏靠重复 + 变化；负空间可成为符号本身。
- 定稿检查表：元素数 1–2（总形状 ≤5–6）、负空间 ≥40%、线宽 2.5–4、焦点清晰、有意图的不对称、16×16 到 512×512 可读、无多余装饰、间距 8–12。

**图案范式（design_patterns.md Part 0–6）**
- 基础元素：① 点阵系统——同心环（内少外多、半径递减、中心留空）、圆角方块网格、胶囊路径点、六边形蜂巢；② 几何形状——圆组合、布尔运算（交/减）、多边形；③ 线系统——圆形遮罩横线填充、波浪/曲线、螺旋/斐波那契；④ 节点网络拓扑。
- 组合策略：点阵 + 几何填充、点阵 + 连线、几何 + 描边、前后分层（背景 + 前景）。
- 字母/符号融合：几何字母抽象、点阵字母。
- 6+ 变体生成分配：纯几何 1、点阵 1、线系统 1、点阵 + 几何 1、线 + 几何 1、节点网络/分层 1；并在密度、对称性、粗细、复杂度上变化。
- SVG 最佳实践：`viewBox="0 0 100 100"`；围绕 (50,50)；四周留 10–15 单位内边距；`<g>` 语义分组；`<defs>/<use>` 复用；`<clipPath>` 遮罩；优先几何基元；`currentColor` 响应式着色（多色用 opacity 0.1–0.4/0.6–0.8/1.0）；网页展示才用 `<animate>`/`<animateTransform>`。质量清单：平衡、负空间、16/64/512 可读、简洁、独特；技术：viewBox、currentColor、分组、复用、无硬编码色；概念：相关性、故事性、独特性、多场景通用。

**12 种展示背景（background_styles.md）**
- 深色 6：**THE VOID 绝对虚空**（纯黑 #000 + 银白微噪点，硬核科技/安全/基础设施，饱和度 5%）；**FROSTED HORIZON 磨砂穹顶**（深钛灰/午夜石板灰、胶片般尘埃、冷灰蓝光晕，高端/设计品牌，10%）；**FLUID ABYSS 流体深渊**（深紫/克莱因蓝、暗橙与深蓝流体交缠，AI/数据，20%）；**STUDIO SPOTLIGHT 物理影棚**（暖碳灰、相机颗粒、单侧柔光箱渐晕，编辑摄影，0%）；**ANALOG LIQUID 物理流体**（纯色底 + 金属微粒/热成像颗粒，创意/艺术/实验，40–60%，与干净矢量形成强烈对比）；**LED MATRIX 数字硬件**（黑底发光点阵、CRT/半调伪影，极客/赛博/复古未来，25–35%）。
- 浅色 6：**EDITORIAL PAPER 纸本编辑**（米白/雪花石、水彩/粗艺术纸纹理、角落微暖灰渐晕，人文/独立杂志，5%）；**IRIDESCENT FROST 幻彩透砂**（浅银灰、极细噪点、磨砂玻璃/喷砂铝、淡紫蓝粉虹彩，硬件/科技，25%）；**MORNING AURA 晨雾光域**（暖象牙/奶油底、柔和噪点、薄雾、低饱和马卡龙光斑，亲和 AI，15%）；**CLINICAL STUDIO 无菌影棚**（纯白/极浅冷灰、高频冷噪点、锐利、柔光箱灰白渐变，算法/数据/自信品牌，2%）；**UI CONTAINER 容器化界面**（干净渐变或纯色、磨砂玻璃容器、圆角/透明/微阴影，数字产品/SaaS，10–20%）；**SWISS FLAT 瑞士扁平**（100% 纯色——深复古绿/勃艮第红/经典藏青，无噪点无渐变无效果，经典权威/环保，高但克制）。
- 选择指南：按产品类型/情绪（冷理性/暖亲和/动态流体/专业编辑/艺术/数字交互/经典）、对比度（高/中/低）、复杂度（极简/中等/复杂）；通用实现：克制饱和度、细噪点、微排版、慷慨留白、高端完成度、深底白标/浅底黑标。

**WebGL 动态背景（webgl_backgrounds.md，6 种）**
LED Matrix（90×90 LED 网格 + 正弦波，含自适应 5 色主题）、Fluid Warping（域扭曲 + FBM + 鼠标交互）、Fabric Wave（丝绸波动）、Off-Center Ripple（双角涟漪）、Holographic Dispersion（色散 RGB 分离）、Spiral Vortex（极坐标螺旋）；统一 uniforms `u_resolution/u_time/u_mouse`，60fps 目标、DPR 自适应。仅用于网页展示，不建议进入 Android App。

**OneFrame 已产出的 7 个图标方案（`.tmp/design-20261216/icons/svg` + `icons-showcase.html`）**
- **01 单格 Framed Play**：实心圆角方格挖出圆角播放三角；单一形体；最克制，16px 仍清楚；默认推荐。
- **02 叠格 Stacked Frames**：描边底格 + 实色前格错位叠放，前格挖播放口；两格暗示连续画面/帧队列；朱砂只落“正在播放”的前格；层次最丰富。
- **03 选格 Grid Select**：三个圆点（待选缩略格）+ 右下选中实色格（挖播放口）；产品语义最强（从格里挑一个播）。
- **04 胶片一格 Film Cell**：横向胶片、左侧两枚齿孔 + 右侧播放键；电影感最强，16px 齿孔变弱，适合 ≥32px。
- **05 取景框 Viewfinder**：四角线框围住播放三角；留白最大、编辑感最强；细线在 16px 变淡，只适合大尺寸/品牌物料。
- **06 折格 Folder Play**：文件夹肩部轮廓内挖播放口；把“从系统文件夹导入 + 播放”压进一个厚实剪影；缩小稳定性接近 01，功能语义直白。
- **07 一·口 Monogram**：横画“一”+ 方框“格”+ 嵌播放三角；中文品牌图形化、辨识度独一无二；英文语境需配 OneFrame 字标，横画在 16px 偏细。
- 展示页：4 种配色（墨白/朱砂/松烟/鎏金，均不含蓝）、3 种安卓外形（圆角方/圆形/超椭圆）、48/32/24/16px 小尺寸核对、一键复制 SVG；展示背景建议为纸本编辑/磨砂穹顶/UI 容器/瑞士扁平；原则：1–2 核心形体、≥40% 负空间、描边 3.6–4.6、所有切角圆角、单焦点；仍需用户拍板：A 首选编号、B 配色、C 外形，然后生成 108dp 前景/背景/单色主题层自适应图标与启动页。
- 局限：展示图生成依赖 Gemini API（非必须）；模板使用 Tailwind CDN + React UMD（仅展示页）；“不对称张力”与 Android 自适应图标居中/安全区裁切需要重新权衡；方案未含 Material You 单色主题层与 16dp 安全区验证。

---

### 3. nudge 技能（Shift Nudge 16 条设计原则）

**位置**：`/Users/liyifan/.claude/skills/nudge/SKILL.md`、`README.md`。
**用法**：把截图/页面/Figma 画面/代码交给 Agent 做设计评审；Claude Code 可用 `/nudge`；若连接 Shift Nudge MCP 的 `read_skill`/`shiftnudge` 则优先使用（能精确量测对比度 WCAG/APCA、给修复色值、保存评审链接与 DESIGN.md）。
**角色与工作方式**：① Clarity first——先确定“这一屏唯一的工作是什么”，一切以此判断；② Order before style——先查系统（字号、网格、间距、圆角、色彩角色），风格只是表达秩序；③ State facts, ask about judgement——明显违背原则的可见事实直接说，主观取舍用问题追问；④ Name the principle——每条事实/问题标注原则编号；⑤ Challenge, don't redesign immediately——给实验建议，不擅自大改；⑥ Be direct and warm——具体诚实、不奉承，做得好说明为什么好。
**评审约束**：先看（多屏时点明哪一屏）；上下文不清时先用一句话复述“给谁用/要完成什么”并求确认；只评可见内容、不臆造问题；截图对比度只能写“看起来低于 4.5:1（估计）”并说明假设（手机约 1170px 宽≈3x，桌面 1440≈1x）；16 条原则同时在脑中跑但不逐条罗列，只挑最影响下一版的问题，先讲阻止用户阅读/使用的问题；最多 5 条事实 + 3 条问题，按重要度排序；回复结构：Summary / What's off / Questions to push it / One thing to try（10 分钟内能试的小实验）/ Working well；收到新版或回答后只说改进了什么（对应哪条原则）、还剩什么、一个新问题，不重新开始。

**16 条原则与全部子问题**
- **1 Typography**：① 每屏/每区是否 ≤3 种字号，第 4 种真有必要？② 加字号前能否用字重、颜色、大小写、间距或位置解决？③ 字号、字重、行高、行宽、对齐是否协同，长文行宽是否舒适？④ 每段文字是否只有一个角色（标题/正文/标签/数值/操作/元信息）且始终同样式？
- **2 Grids**：① 是否有清晰栏结构且边缘对齐？② 负空间是否有明确系统而非随意？③ 显式或隐式网格是否明显且一致使用？④ 布局是否把界面元素连接起来，形成延续线、形成更强构图？
- **3 Color**：① 每个颜色是结构性只读，还是交互/承载操作，绝不两者兼得？② 每个颜色是否只有一个含义，额外色相只留给成功/警告/错误？③ 产品 UI 配色是否来自一个基础色相 + 与之协调的少量暖/冷灰，且无近似重复？④ 对比度是否建立深度（重要最强、辅助更安静）？参考区间：浅底深字 12–21:1、深底浅字 7–12:1、辅助文字 4.5–7:1、图标/按钮边框/主按钮约 3:1、分隔线/安静背景/禁用态 1.1–1.5:1；有没有次要元素在喊、重要元素在淡？
- **4 Communication**：① 能否用几个具体词描述方向，且每个选择都朝它靠？② 文案是否在做设计工作（标题说发生什么、按钮命名动作、帮助文本解释为什么、placeholder 不重复标签）？③ 空、加载、错误、部分、溢出状态是否被设计而非想当然？④ 格式是否匹配内容（列表便于扫、卡片便于分组、表格便于比较），操作与请求是否明显？
- **5 Proportion**：① 最重要元素是否得到最多空间与重量、是否第一眼看到？② 重量是否来自颜色、格式、空间、背景、位置而非只靠字号？③ 留白看起来是有意放置还是剩余，有没有拥挤？④ 间距是否表达归属（组内更紧、组间更松）？
- **6 Clarity**：① 能否几秒内说出屏幕的工作与唯一主操作？② 目的是否先于风格被读出，去掉样式后仍成立？③ 每个元素是否帮助用户从当前到目标，什么在分散注意力？④ 是给“找单个东西的人”还是“探索的人”用，布局是否匹配？
- **7 Precision**：① 是否有几乎对齐但没对齐的边缘、几乎相等但不等距的间隙？② 数学正确但看起来不对的地方（圆里的图标、播放三角、按钮里的文字）是否凭眼睛校正？③ 边框是否在空间与表面色之后合理使用、尽可能轻（太多边框 UI 会抢内容）？④ 放大看微小决策是否处理（图标与文字间距、换行、嵌套圆角、hover 态等）？
- **8 Order**：① 最重要的东西是否排最前，还是不重要者更大声？② 是否有一处性的颜色/字号/间距/描边/字体处理应匹配既有值？圆角是否只用少数一致尺寸？③ 能否用一句话解释每个值（每元素 padding/border/margin）？④ 动作权重是否匹配后果（前进最强、破坏性严肃并单独隔开）？
- **9 Affordance**：① 是否只留一个主色给下一步（仪表盘可没有）？② 是否有 2–3 个清晰动作层级，强调只花在要紧处？③ 是否所有可点看起来可点、静态看起来静态？④ 每个控件可进入的状态是否被设计（hover/focus/pressed/disabled/loading/error），用户能否看到动作、进度与结果？
- **10 Motion**：① 每个动画是否解释什么（状态变化、从哪来到哪去、因果）？② 动效是否匹配变化意图（消失的离开、新来的到达、重排显示移动）？③ 任务流是否快速平静，只在探索处更有表现力？④ 减弱或关闭动态后一切是否仍可理解？
- **11 Efficiency**：① 用户到目标之间有多少步/决策，可删什么？② 内容是否主导，还是筛选/工具栏/控件挤占内容？③ 表单是否只问所需，必填/可选是否清楚，长流程是否显示进度？④ 这是概念/测试/交付哪个阶段，打磨程度是否匹配？
- **12 Restraint**：① 加任何东西前能先删什么？② 每个边框、阴影、渐变、模糊、效果是否有职责？③ 偏离系统字体/标准网格/常见模式处，自定义是否配得上代价？④ 在生成式 UI 中警惕：过度强调、堆叠覆盖层、层级过多、处处装饰；小心 monospace eyebrow 文字与“带圆角的左边框”。
- **13 Visuals**：① 每张图是否真在工作还是填空白？② 动态图像在全白、全黑、无图极端下是否撑得住？③ 图标是否统一尺寸/描边/风格，每个是否比一个字更清楚或用了已知符号？④ 高光与阴影是否同意一个来自上方的光源？
- **14 Universal**：① 有熟悉平台模式时是否使用，避免学两遍？② 导航是否在平台预期位置、用预期命名？③ 打破惯例处，每次使用的收益是否抵得过成本？新奇是否只留给一个签名时刻？④ 是否经得住不同屏幕尺寸、更长翻译文本、不同使用场景？
- **15 Accessibility**：① 正文（含辅助文字与 placeholder）是否达 4.5:1、大字（24px 或约 18.7px 粗体）3:1，必须看见的边框/图标 3:1（禁用/装饰豁免）？② 是否有状态只靠颜色，灰度下是否仍可读？③ 点击目标是否 ≥24×24 CSS px 且满足平台最小（Android 48dp）？④ 正文尺寸是否符合平台阅读舒适度？
- **16 Responsibility**：① 真实内容（长名字、空字段、密集数据、溢出）是否撑得住？② 每个错误/阻塞/结束状态是否给出前进道路？③ 用户能否看到并更改产品替他选的默认值？④ 若 AI 参与，是先定方向再精修，还是看起来像一切的平均值？

**对 OneFrame 的适用方式与局限**：非常适合作为每轮 UI 改动的评审清单与文案/间距/层级自查；其原则是评审型而非实现型（不给代码值、不涉及 Compose 生命周期/性能/测试），需与 impeccable/Emil 的量化规则互补；对比度只能从截图估计，项目已有 `PaletteContrastTest` 可按 nudge 的区间更细化。

---

### 4. X 文章《DESIGN.md 究竟该怎么写？拆完 Google 与 Vercel，我整理出这套 1+7 模板体系》

**位置**：`/tmp/skill-inspect/x-article.txt`（作者木渡川 @tanglele0318）。

**两种无效写法**
1. 只堆主观形容词（“现代极简”“高级感”“呼吸感”“留白”）→ 无具体数值，模型只能按训练均值生成，风格不可控。
2. 直接堆砌网页抓取的原始参数（如 700KB 大文档、几十条重复样式、海量颜色代码）→ 淹没视觉主次与交互逻辑，输入越乱生成越乱。
- 有效的 DESIGN.md 核心交代四件事：**视觉风格、页面结构、交互动效、验收标准**。

**三类公开案例对比**
| 案例 | 亮点 | 不足 |
|---|---|---|
| **Google design.md**（google-labs-code/design.md，随 Google Stitch 开源） | 顶部 YAML 参数 + 正文文字说明双层格式；支持引用外部文件与命令行校验；提倡少空泛形容词、多用具体画面定调 | 只是底层语法框架；缺防 AI 模板味的设计禁忌与冲突取舍顺序；复杂交互与动效写法不细 |
| **Vercel design.md**（vercel.com/design.md） | 6 级冲突取舍顺序（事实准确与核心信息清晰优先于品牌视觉与细节）；16 条设计禁令（封杀装饰渐变、渐变字、卡片套卡片、滥用胶囊标签）严格限制自由发挥 | 场景限客户报告/方案提案/数据图表/测算页，非通用产品界面；色号/字号像素/底层交互拆在外部 CSS 与另一指南，单份不自包含 |
| **awesome-design-md**（VoltAgent） | 统一九段式目录；提炼 Linear、Stripe 等数十产品最具辨识度的配色与字体；文末附可复制生成提示词，门槛低 | 无顶部结构化 YAML 头，不便脚本校验；只有品牌宏观调性与基础控件，缺页面立体层级、复杂动效、交互状态与 3D 场景精细定义 |

**1+7 规范体系**
- 1 份整站总模板（网站）+ 7 份专项子模板：**三维、版式、组件、图标、动效、交互、色卡**；常规单页用整站模板；复杂项目主文档统管全局，子页面与专项细节拆独立模块按需 `@` 挂载，主干清爽、细节完整。
- 所有模板共用统一的**五段式正文**（单文件可描述简单页，复杂项目按需挂子模块）。

**统一五段式结构（含第 0 段）**
0. **顶部 YAML 参数头**：集中声明配色、字体、圆角、间距、基础组件核心参数；并用 **omitted 待补清单**如实登记尚未确认的待补项，供工具与模型快速读取。
1. **整体设计与全局规则**：明确任务模式与文档阶段；用一句具体画面锚定整体风格；规定多目标冲突时的优先取舍顺序、核心硬规则、跨屏幕适配要求。
2. **页面结构与逐区块说明**：先划清背景层、固定导航、主内容流、默认隐藏弹窗的前后层级，再逐区块写布局结构、文案主次、配色；多路由或 3D 舞台在此挂子模块。
3. **复用组件与交互**：高频组件尺寸变体；默认/悬停/点击/禁用等完整状态变化；过渡动效节奏与无障碍回退方案。
4. **素材与实现说明**：图片、矢量图标、字体、三维资产路径及校验信息，确保外部引用完整可用。
5. **验收与使用原则**：分层验收标准（文档结构→素材加载→多屏排版→交互表现）；正向准则与设计禁令单列；末尾附三行 **Agent 速查卡**防长上下文遗忘核心参数。

**四大核心亮点**
1. **总分模块化**：1 总模板 + 7 专项模板按需挂载。
2. **双模式驱动**：开篇先锁定模式——**精准还原**要求结构与参数严格对齐；**风格迁移**用「保留 / 替换 / 禁止照搬」清单划清边界，只吸收色调层次与排版节奏，剥离业务内容与受版权保护的视觉素材。
3. **未知项留白**：顶部 omitted 待补清单登记未确认交互状态/未覆盖页面/缺失素材；把“文档框架写完”与“参数全部核准”严格分开，杜绝模型瞎编默认参数。
4. **文档即事实源**：DESIGN.md 是唯一设计基准，代码只是规范的渲染产物；用 **seed → draft → verified** 标记从初稿到定稿的演进；规定凡调整视觉风格、布局或交互，必须先改 DESIGN.md 再由 Agent 按最新规范同步代码，新会话/扩展新页始终保持一致。

**对 OneFrame 的适用方式与局限**
- 项目 `docs/design-system.md` 已吸收该体系（YAML 参数头、omitted、五段、冲突顺序、禁忌、速查卡，`stage: draft` v2.0），后续重点是把 `stage` 推进到 verified、维护 omitted、补齐专项子模板（动效 token/图标/组件状态/色卡）并把“先改规范再改代码”落成流程或校验。
- 局限：文章正文中的模板示例以 MEDIA 占位（原文未展开七份子模板全文与三行速查卡原文），具体字段需结合 Google design.md / impeccable `document.md` 规范；其示例偏 Web/整站与 3D 场景，Android Compose 需映射到 Material3/Compose 原语与设备适配。

---

### 5. X 帖子列的 17 个开源仓库

**位置**：`/tmp/skill-inspect/x2.json`（`tweet.text`）。帖子观点：模型写页面代码已够快，成品差距主要靠审美与动效规范；17 个免费开源项目配齐≈一整套 UI/UX 工作室。
**其中 4 个是技能仓库且已安装**：UI UX Pro Max、Taste Skill、Impeccable、Emil Kowalski Skills（详见第 6 节）。**其余 13 个是 Web 工具/组件库，逐个映射如下。**

| # | 仓库 | 它提供什么 | 能否/如何映射到 Android Compose | 可借鉴原则 |
|---|---|---|---|---|
| 5 | **Penpot**（penpot/penpot） | 开源原型设计工具；设计变量、组件、交互原型，可导出前端代码与设计变量；对标 Figma 的开放替代 | 不直接进入 App 运行时；可作为设计稿/设计变量来源，导出 W3C DTCG token 映射为 `Color.kt`/`Spacing.kt`/`Type.kt`；原型交互可映射成 smyw 变更预览 | 设计变量集中管理、组件实例复用、设计与代码同源；跨角色协作时以 token 文件交接 |
| 6 | **shadcn/ui**（shadcn-ui/ui） | 把组件源码拷进项目的可访问组件集合（基于 Radix + Tailwind）：Button、Card、Dialog、Sheet、Tabs、Toast、表单等；可完全改源码；主题通过 CSS 变量 | 不能直接安装；作为 OneFrame **表面语言与组件规格来源**：圆角卡片、1dp 发丝边、单一强调色、中性 zinc、清晰层级已落地；可继续对照其 Card/Dialog/Sheet/Toast/Tabs 的默认状态与语义 | 组件源码归项目所有（Compose 里就是 `ui/components` 自有组件）；可访问优先；无装饰阴影；状态与变体由统一原语控制 |
| 7 | **Tailwind CSS**（tailwindlabs/tailwindcss） | 原子类样式框架：内置 zinc/neutral 等色板、4px 节奏 spacing、圆角/阴影/字号刻度、移动优先断点、深色模式变体；设计 token 即配置 | 不安装；借鉴其 **Zinc 色阶、4/8px 间距刻度、圆角阶梯、移动优先与断点思维**，落到 `Spacing.kt`/`AppShapes`/`Type.kt`；禁止在 Compose 里散落魔法数（等价于 Tailwind 任意值滥用） | 统一刻度胜过单次拍脑袋；颜色语义化；响应式从最小屏开始；工具类要收敛为 token/组件，避免“样式散落” |
| 8 | **Radix UI**（radix-ui/primitives） | 无样式、可访问的底层交互原语：Dialog、Popover、Dropdown、Tabs、Switch、Slider、Toast 等；负责焦点陷阱、键盘导航、ESC/点外关闭、ARIA 状态、滚动锁定 | 不直接安装；Compose 侧对应 Material3 `ModalBottomSheet`/`AlertDialog`/`DropdownMenu`/`Switch`/`Slider` 已提供部分能力，缺的（焦点归还、读屏状态播报、返回键统一处理）应自行在 `ui/components` 兜底而非重造整轮 | 交互行为与视觉样式分离；无障碍与焦点/键盘/关闭语义由底层统一兜底；不要手写无焦点管理的 dropdown/dialog（Emil pick-ui-library 同源） |
| 9 | **Lucide**（lucide-icons/lucide） | 干净统一的开源线性 SVG 图标库：24×24 网格、统一描边（默认 2px）、圆角端点、树摇；1000+ 图标 | 不直接用于 Android；项目已定 Material Rounded 图标，保持单一图标家族即可（不要混入 Lucide 造成描边/网格不一致）；若需自绘图标，可借鉴其 **24 网格 + 统一描边 + 一致端点/转角**规则 | 一套图标 = 一套网格/描边/端点；图标是语言不是装饰；不同层级不要混填充与线性 |
| 10 | **Motion**（motiondivision/motion，原 Framer Motion） | Web 动画库：弹簧物理、布局动画、进入/退出、拖动、滚动、手势、`AnimatePresence`；`useReducedMotion`；版本 14.2+ 硬件加速 | 不安装；Compose 侧对应 `animate*AsState`/`Animatable`/`spring()`/`AnimatedVisibility`/`AnimatedContent`/`LookaheadScope`/`Modifier.animateBounds`、`ModalBottomSheet`；借鉴其 **频次门槛、purpose、spring 两参数、退出快于进入、可中断/速度继承、手势 1:1、减弱动态** | 先问是否该动；动效解释状态/空间/因果；转场可中断；transform/opacity 优先；弹簧用于手势与“活着”的元素 |
| 11 | **Magic UI**（magicuidesign/magicui） | 带光效/动效的展示型组件：渐变/光晕/粒子的 Hero、跑马灯、文字动效、炫光卡片等；面向官网首屏与展示卡片 | 不直接移植到 App；光效/渐变/炫光与 OneFrame“干净中性、无装饰渐变”冲突，仅可用于官网/发布页/商店截图的展示氛围；若用其思路必须遵守 reduced-motion 与性能预算 | 展示型特效只在营销/首屏低频场景使用；App 日常界面克制；任何炫光都要可降级且不伤可读性 |
| 12 | **Floating UI**（floating-ui/floating-ui） | 定位引擎：锚点定位、碰撞检测、自动翻转/位移、箭头、虚拟元素、RTL、嵌套、尺寸自适应；解决浮层溢出屏幕边界 | 不安装；Compose 的 `DropdownMenu`/`Popup`/`Tooltip` 已做定位但**长标题、小屏、边到边安全区、横屏分栏**下仍需自定义 `PopupPositionProvider`/避让策略；借鉴其 **优先翻转而非裁切、保持锚点可见、与触发源同源定位** | 浮层永远从触发源生长（origin-aware）；贴边自动翻转/平移；小屏与安全区优先；弹出层不能掉出视口 |
| 13 | **Sonner**（emilkowalski/sonner） | React 轻提示库：栈式 Toast、滑动关闭、自动暂停/恢复、promise/loading/success API、主题跟随、位置与多 Toaster | 不安装；映射到 Compose `SnackbarHost` + 自建 `HudHost`：借鉴 **栈叠与间隙、toast 图标/类型、auto-dismiss 与 hover/无障碍暂停、滑动方向与进入方向一致、可操作 Undo、不抢焦点**；项目当前用 Snackbar + HUD，可统一为一种“短暂反馈”体系 | 组件默认值要好；边缘情况隐处理（timer 暂停、指针捕获、栈间隙）；进入/退出同一边；动态 UI 用可重试的过渡/弹簧而非从头重播的关键帧；气质与产品一致（专业、克制） |
| 14 | **dnd-kit**（clauderic/dnd-kit） | React 拖拽/排序库：列表/网格/看板排序、传感器抽象（指针/键盘/触控）、碰撞检测、无障碍键盘拖拽、拖动覆盖层 | 不安装；若未来做**播放列表排序/队列重排/目录自定义顺序**，Compose 侧可用 `detectDragGesturesAfterLongPress` + `animateItem` + 自定义拖拽把手/自动滚动；借鉴其 **长按启动拖拽避免与滚动冲突、键盘/按钮替代拖动（WCAG dragging alternative）、拖动占位与实时落点反馈、边界自动滚动** | 拖动必须有非拖动替代（上移/下移按钮）；长按阈值；拖动中实时反馈落点；列表虚拟化下重排要稳定 key |
| 15 | **Recharts**（recharts/recharts） | 基于 React + D3 的声明式图表库：折线/柱/饼/面积/雷达等，响应式容器、tooltip、图例 | 不安装；OneFrame 当前无图表需求，低优先；若未来做“存储占用/观看时长/媒体统计”，需遵循 dataviz 规范：图形可缩放、颜色非唯一编码、有数据表替代、坐标/图例可读、减弱动态；Compose 可用 Canvas 自绘或轻量图表库 | 数据可视化服务于读数而非装饰；颜色 + 形状/标签冗余编码；可访问数据表替代；动效不遮挡数据 |
| 16 | **Storybook**（storybookjs/storybook） | 组件驱动开发与隔离预览：每个组件/状态/主题/尺寸独立 story，交互测试、视觉回归、文档站点 | 不安装；Compose 侧对应 **`@Preview` 多状态集 + `androidx.compose.ui.test` 仪器测试 + 截图测试（Paparazzi/Roborazzi 或设备截图）**；把 `ui/components` 每个组件建立“默认/按压/禁用/加载/错误/长文案/大字体/浅深主题/RTL”预览矩阵 | 组件独立于页面被检视；每个状态都可复现；视觉回归防改坏；设计与开发共享同一份状态清单 |
| 17 | **Playwright**（microsoft/playwright） | 真实浏览器端到端自动化：打开页面、交互、截图、录屏、追踪、多视口/设备模拟、可访问性 | 不安装；Android 侧对应 **`./gradlew :app:connectedDebugAndroidTest` + adb screencap/录屏 + 模拟器/真机矩阵**（impeccable android.md 明确截图来自模拟器/真机而非浏览器）；可借鉴其“真实渲染环境验证 + 交互回放 + 多设备矩阵 + 截图归档”流程 | 自动化在真实运行环境跑主流程；每个修复最好有前后截图/视频证据；多尺寸/多主题/多语言矩阵验证；不靠“代码看起来对”验收 |

---

### 6. 已安装的 4 个技能仓库

#### 6.1 ui-ux-pro-max 及其配套 6 个技能

##### 6.1.1 ui-ux-pro-max
- **数据规模**：styles total 89 / searchable 80 / active 51 / supplemental 29 / deprecated 9；194 个产品配色与推理档案、74 组字体配对、141 条 UX 指南、105 个 curated 图标（另有 1512 个 upstream Phosphor 图标）、1934 个 Google Fonts、1346 条 stack guidelines、20 个 GSAP 预设、25 种图表、23 个技术栈（含 `jetpack-compose`、`swiftui`、`flutter`、`react-native`、`html-tailwind`、`shadcn` 等）。
- **使用流程**：① 分析需求（产品类型/受众场景/风格关键词/技术栈，禁止假定栈）；② 新项目/全局视觉方向用 `--design-system`（可 `--persist` 写 `design-system/<slug>/MASTER.md` + `pages/` 覆盖、`--tokens dtcg|css` 导出 W3C DTCG/`:root`、`--preview`、`--variance/--motion/--density` 三个 1–10 旋钮）；③ 专项用 `--domain product|style|color|typography|google-fonts|chart|ux|landing|icons|gsap|react|web`；④ 实现用 `--stack`；⑤ 查询契约：一个主导意图 2–5 个词，0 结果重试一次后明确说明使用默认建议，不编造、不持久化未验证输出。RTL 加 `--rtl`；已有 MASTER.md 不覆盖（除显式 `--force`）。
- **规则优先级**：1 Accessibility（CRITICAL：4.5:1、alt、键盘、aria-label、不移除焦点环、图标按钮必须有标签）→ 2 Touch & Interaction（44/48dp、8px 间距、点击反馈 80–150ms、禁用按钮加载态、不依赖 hover、gesture 冲突）→ 3 Performance（预留空间防 CLS<0.1、虚拟化 50+、列表 lazy、主线程 16ms/输入 <100ms、延迟加载指示器）→ 4 Style Selection（匹配产品、一致、SVG 不用 emoji、统一 elevation、深色成对设计、单一主 CTA）→ 5 Layout & Responsive（移动优先、可读 16px、行宽 35–60/60–75、4/8dp 节奏、安全区、横屏、z-index、长标签 reflow）→ 6 Typography & Color（1.5–1.75 行高、类型系统、字重层级、语义色 token、深色不反转、tabular 数字、截断策略、标题平衡换行）→ 7 Animation（共享时长 token、只 transform/opacity、easing 进入减速/退出加速/线性用于持续运动、动效有因果、共享元素、可中断、不阻塞、退出约进入 60–70%、30–50ms stagger、stagger 递减、减弱动态）→ 8 Forms & Feedback（可见 label、错误就近、提交反馈、toast 3–5s 且不抢焦点、确认破坏性、撤销、错误三段、草稿自动保存、不提前校验、提交不禁用直到请求中）→ 9 Navigation（底部导航 ≤5、返回可预测、深链、状态保留、搜索可达、大屏侧栏、不混用导航模式）→ 10 Charts & Data（按数据选型、图例、tooltip、非色独有、数据表替代、空/错误/加载态）。
- **Pro rules（原生 App 专属）**：图标纪律（矢量、语义随用途而非字形、统一尺寸/描边、填充/线性分层一致、触控 48dp、3:1 对比、品牌 logo 用官方）；交互（按压 80–150ms 反馈、禁用清晰、手势冲突、语义原生控件）；浅深对比（表面可读、正文 4.5:1、边框/分隔线双主题可见、状态对比一致、token 驱动、遮罩实测）；布局（安全区、系统栏净空、内容宽度、4/8dp、阅读行宽、区块节奏、自适应边距、滚动内容不被固定栏遮挡）；交付前清单（375px 与横屏、减弱动态、大字体、深色独立验证、触控 ≥44pt、无 emoji 图标、统一图标、按压不位移、token、屏幕阅读器顺序、错误聚焦）。
- **`jetpack-compose.csv` 可借鉴要点**：纯 UI/小组件/默认无状态；单一状态源 + `sealed interface/data class` UiState；`remember` 仅 UI 状态、`rememberSaveable` 跨配置；`derivedStateOf` 优化重组；`LaunchedEffect` 正确 key、`rememberUpdatedState`、`DisposableEffect` 清理；单向数据流、不可变 StateFlow；`collectAsStateWithLifecycle`；类型化路由；稳定参数、Lazy 稳定 key、重计算 remember；集中主题/深色支持；优先 Modifier 少包布局、避免深嵌套、Box 仅重叠、LazyColumn 替代可滚 Column、避免嵌套滚动、慎用 `fillMaxSize`/intrinsic；明确 Arrangement/Alignment；无硬编码 TextStyle；`testTag`；`@Preview` 多状态；语义 `contentDescription`；动画 API 放 UI 层不写 VM。
- **局限**：大量 Web/CSS/GSAP 内容（20 个 GSAP 预设、DOM 规则）；风格/配色库偏营销站；不包含 Android 系统 API、Compose 具体实现、Kotlin 代码；项目已有自己的设计系统，应取其 checklist 与 Compose 栈规则，不能反向替换既定暖/锌主题。

##### 6.1.2 design
- 统一设计路由：brand / design-system / ui-styling / logo / CIP / slides / banner / icon / social photos。
- Logo：55+ 风格、30 色板、25 行业；可生成 brief 并用 Gemini Nano Banana/Atlas/MuAPI/MartLLM 生成图片；要求输出 logo 图始终白底；生成后询问是否要 HTML gallery。
- CIP（企业识别）：50+ 交付物、20 风格、20 行业；AI 生成 mockup；`--set` 全套装；可渲染 HTML 展示。
- Slides：基于设计 token 的 HTML 演示 + Chart.js + 文案公式；Banner：22 艺术方向 + 平台尺寸；Icon：15 种风格（outlined/filled/duotone/thin/bold/rounded/sharp/flat/gradient/glassmorphism/pixel/hand-drawn/isometric/glyph/animated-ready）×12 类别，SVG 规范 viewBox 24、currentColor、`<title>`、24 设计 16/48 验证、圆角端点；Social Photos：HTML→截图多平台尺寸（IG 1080×1080/Story 1080×1920、X 1200×675 等）、3–5 概念、导出后必须查看图片验证。
- 对 OneFrame 适用：图标/品牌物料/发布素材；局限：偏图片生成与营销物料，不生成 App 内组件代码；需 API key 的部分不适合日常开发。

##### 6.1.3 banner-design
- 22 种艺术方向（极简、粗字体、渐变、照片、插画、几何、复古、玻璃、3D、霓虹、双色、编辑、拼贴等）；社交/广告/网页/印刷尺寸表。
- 工作流：收集需求（目的/平台/内容/品牌/风格/数量）→ 调研与 2–3 个艺术方向 → HTML/CSS 按精确尺寸设计 → 浏览器截图导出并验证尺寸/安全区/字体/质量 → 并排呈现并迭代。
- 设计规则：安全区——关键内容放中央 70–80%；每张一个 CTA，右下，最小 44px 高；最多 2 字体、正文 ≥16px、标题 ≥32px；广告文字 <20%（Meta 会降权）；印刷 300 DPI、CMYK、3–5mm 出血；不把文字画进生成图（保持可编辑与可访问）；文件名 kebab-case `{style}-{WxH}`，按 campaign 分文件夹；品牌素材用用户提供的，不发明品牌规则。
- 对 OneFrame 适用：GitHub Release 头图、商店 feature graphic、社交发布图；局限：非 App 内 UI。

##### 6.1.4 ui-styling
- 核心栈：shadcn/ui（Radix + Tailwind，拷贝进项目、可组合、TypeScript）+ Tailwind CSS（工具类、零运行时、移动优先、token 一致、自动清理）+ Canvas 视觉设计层。
- 工作流：`shadcn init/add` → 组件组合 → 主题 CSS 变量/深色模式 → 可访问模式（Radix 内置键盘/焦点/ARIA）→ 响应式移动优先。
- 最佳实践：复杂 UI 由简单原语组合；工具类优先、只在真正复用时抽组件；移动优先；可访问优先（语义 HTML、焦点态）；一致 token；深色模式覆盖所有主题元素；性能（CSS 清理、避免动态类名）；TypeScript 类型安全；视觉层级靠构图/间距/色彩；每个细节都是工艺。
- 参考覆盖：组件目录、主题定制、无障碍模式、Tailwind 工具/响应式/定制、Canvas 设计系统、脚本（`shadcn_add.py`、`tailwind_config_gen.py`）。
- 对 OneFrame：用户指定的 **shadcn/ui style + 中性 zinc + rounded-lg 卡片 + 微边框 + 干净可访问组件** 即来自此规范谱系；已映射为 Compose 组件与 `Color.kt`。局限：Tailwind/CSS/React 代码不能直接用，且 Tailwind 默认 `shadow-sm` 等与项目“无装饰阴影、1dp 发丝边”有差异，需以项目 DESIGN.md 优先。

##### 6.1.5 brand
- 品牌声音、视觉识别、信息框架、资产组织与命名/审批、色板管理、字体规范、Logo 使用规则、一致性清单与检查表。
- 流程：`docs/brand-guidelines.md` 为源 → 同步到 `assets/design-tokens.json/css` → 验证；脚本注入品牌上下文、校验资产、提取/对比颜色；同步前检测既有 token/CSS 入口，不随意覆盖（需 `--force`）；品牌子命令 `update` 跨设计系统同步。
- 对 OneFrame：可建立轻量品牌指南（品牌名 OneFrame/一格、定位、Logo 使用、最小尺寸/留白、禁用蓝色、语气、发布素材规范），让 UI、README、Release 说明同源。局限：偏营销/资产管理，脚本面向 Web token 文件；项目已有设计系统，不要另起第二套 token。

##### 6.1.6 slides
- 战略型 HTML 演示：Chart.js 图表、设计 token、响应式布局、文案公式、情境化（contextual）幻灯片策略（情绪弧、1/3 与 2/3 pattern break、布局/字号/色彩/背景决策 CSV）；要求所有 slide 导入 `design-tokens.css`、只用 CSS 变量、用 Chart.js 画图、带键盘/点击/进度导航、居中、以说服/转化为目标；`/slides:create` 命令。
- 对 OneFrame：仅用于项目发布复盘/设计评审演示，不进 App。局限：Web 演示工具链，与移动 UI 无直接关系。

##### 6.1.7 design-system（与 ui-styling/ui-ux 配套的三层 token 与组件规格）
- **三层 token 架构**：Primitive（原始值，很少改）→ Semantic（用途别名，切换主题时改）→ Component（组件级 overrides，按组件需要改）；命名 `--{category}-{item}-{variant}-{state}`（如 `color-primary`、`button-bg-hover`）；文件组织 primitives/semantic/components/index 或单文件分层；支持 W3C DTCG（`$value/$type`）；深色模式只覆写 semantic；拒绝组件里写裸 hex；语义层使主题切换与浅深成为可能；文档化每个 token 用途。
- **组件规格**：Button（default/secondary/outline/ghost/link/destructive 六变体；sm/default/lg/icon 尺寸；default/hover/active/focus/disabled/loading 状态与 anatomy）；Input（default/textarea/select/checkbox/radio/switch；状态 default/hover/focus/error/disabled）；Card（default/elevated/outline/interactive；header/content/footer padding 24/24/16）；Badge（default/secondary/outline/destructive/success/warning；sm/default/lg 尺寸）；Alert（default/destructive/success/warning 的图标/底色/描边）；Dialog（sm 384/default 512/lg 640/xl 768/full 移动全屏 + header/content/footer）。
- **状态与变体**：状态优先级 disabled > loading > active > focus > hover > default；过渡时长（颜色/背景 150ms ease-in-out，transform 200ms ease-out，opacity 150ms ease，shadow 200ms ease-out）；焦点环 2px + 2px offset；禁用 50% 透明度 + 语义；加载时不可点击、spinner 放按钮图标位/输入框尾部/卡片中央/页面中央。
- **对 OneFrame 适用**：把现已混用的语义 Token 明确成三层；用组件规格表补齐按钮/输入/卡片/徽标/弹层/状态矩阵与测试；把 `validate-tokens` 的“禁止硬编码值”思想落成单测/脚本。局限：CSS/JSON 表达，需手动映射到 Kotlin `object Tokens`/`ColorScheme`/`Shapes`/`Typography`；其蓝色示例与项目禁用蓝色冲突。

#### 6.2 taste-skill（design-taste-frontend 2.5.1）
**定位**：反“AI 模板味”的**公司官网/落地页**构建技能；对标 figma.com、x.ai；需要 Node 22 + Chrome/Edge + 可选 ffmpeg；带真实浏览器 checker 与 finish gate。
- **九条 House rules**：① 图片/渲染/视觉下不放 caption 或描述（版权署名集中页脚一行）；② 任何视觉在 1440/1024/768/390 都必须真正渲染，不能空白；③ 一屏一个 section（hero 独占首屏，每节在 1440×900 下 1–2 屏高，除 photo-chapters）；④ 左右内容边缘相等；⑤ hover 微动效固定（卡片抬 2px、图片放大 1.02–1.03、按钮 hover 步进/按下、下划线绘制、卡片循环 2.5–4s），hero 加载入场一次，每页 1 个（长页 2 个）dealt moment，无 tilt/carousel/定时 tab；⑥ 更多更好的真实照片/背景/hero/字体；⑦ 真实全彩产品图标（不绘制），卡片里可放小示意图；⑧ 大奖站级 scene/creative 只用于技术题材（tech/AI/developer tools/gaming/fintech/hardware），咖啡馆等店铺只用照片；⑨ 地址仅街道+区、无门牌/邮编/坐标/注册号，联系方式 `.example`。
- **按业务类型决定一切**：software / gaming / tech / product / service / place；不同 kind 不同页面结构、照片数量（place 12–20 张）、效果（非 tech 禁止 shader、loop、CSS ground、暗色 hero）、组件与素材规则。
- **Tech 页面**：展示真实产品 UI（live HTML app-frame，而不是泛 dashboard）、每屏 60–80 词、最多一个效果 + 1–2 个 moment、最多 4 个 live WebGL 上下文、禁止卡片随滚动移动。
- **流程**：先写全部文案（h1 说品类 + 买家/地点，首屏一个硬事实，标题有名词，按钮动词+对象，禁 slop words；事实可假设时标 `data-assumed`）→ 按屏规划 section（kind/deal/每个 section 一个 idea+图+1–2 屏）→ deal 而非凭喜好（palette/字体/hero/布局/时刻由脚本按历史 deal，避免每次一样；禁 violet）→ 搭页面 → 检查：copy-lint、consistency、layout check、shoot 多尺寸、perf、gate（`GATE: PASS/OPEN/DONE`，最多 3 轮；waiver 要写理由）→ 报告（gate 行、deal、假设、素材、失败项）。
- **检查项（可迁移清单）**：首屏说清卖什么/给谁/一个硬事实；一屏一节、h2 居首；等左右边、不溢出；每张视觉都渲染/有 fallback；无 caption/占位符；产品真实展示；hover 与按压反馈；减弱动态下内容静止且不隐藏；键盘可达/焦点环/标签/标题层级；一个系统（一组按钮/卡片/圆角/链接/字号）；对比度；文案规则；性能（图片重量/布局偏移）；320px 溢出/碰撞/触控 44px。
- **Never**：滚动淡入的卡片/区块、文字视差、scroll-jacking、随机闪烁、拿图库照片冒充案例/产品、仿画真实 logo、编造评价/数据、violet/lavender、复制参考站代码/文案/图/招牌动效、改 kit 文件逃避检查。
- **迁移到 OneFrame 的原则**：一个系统贯穿全部页面；等边对齐与明确网格；文案说人话、动作命名结果；每屏一个主焦点；动效克制且目的明确（hero 入场、少数关键时刻、hover/press）；真实内容与最坏数据；用可执行的检查门禁（而不是口头约定）守底线；设计与实现一起做。
- **局限**：为营销落地页设计（section 高度/hero/照片/WebGL/copy voice/地址规则/Node+Chrome 脚本与 SVG/HTML kit）；不适用于 App 内工具界面，不能照搬“每页一个 dealt moment”“WebGL 当唯一效果”“无 caption”等；其 home 规则把界面中性色 + 一个 accent 的思路可借用，但具体数字须让位 OneFrame 设计系统与 Android 平台规则。

#### 6.3 impeccable
**定位**：前端/原生界面设计、重设计、评审、审计、打磨、动效、设计系统的通用技能（v4.13.16，Apache 2.0）；先运行 `scripts/impeccable context` 载入项目上下文；核心原则：完成任务不偷懒；野心匹配表层 mode；在真实渲染尺寸验证；brief 优先（保留明确指定的美学/时代/材质/字体/配色）；**Refinement preserves; redesign replaces**（精修保留既有身份/行为/文案；重设计以旧外观为反参考，替换 DESIGN.md，不做换汤不换药的抛光）。
- **四种 mode**（按界面表层而非产品选）：**Persuade**（落地/营销/定价：访客决定并行动；真实图像）；**Operate**（App/仪表盘/工具：完成任务；扫读性、一致性、真实使用场景主导）；**Read**（文档/文章：理解优先）；**Experience**（作品集/画廊/展示：作品主导、界面退后）。OneFrame 属于 **Operate**——野心体现为精确与克制，熟悉模式应保留。
- **命令矩阵**：craft(弃用)/shape（编码前规划）/init（PRODUCT.md）/document（从代码生成 DESIGN.md）/extract（token/组件）/critique（UX 评审 + 启发式打分）/audit（可访问性/性能/响应式，原生走 audit.native）/polish/bolder/quieter/distill/harden/onboard/animate/colorize/typeset/layout/delight/overdrive/clarify/adapt（原生走 adapt.native）/optimize/live/generate 等。
- **`android.md`（Android 平台规范）**：Material Design 3 在原生上统管结构/导航/交互，品牌通过 Material 主题（color roles/type scale/shape/motion）表达；“Android slop test”：看起来像戴 Android 皮的 iOS App（底栏照搬、返回箭头无视系统 Back、Cupertino 开关/弹窗）不可信。布局：compact 宽用 Navigation bar（3–5 目的地），expanded 用 rail/drawer，不把手机底栏原样搬到平板；系统 Back 永远可用（预测性返回），不劫持；edge-to-edge，正确应用状态栏/导航栏/刘海/IME inset；Top app bar 提供上下文，单主操作可配 FAB。触控 48×48dp、间距 ≥8dp。字体用 Material type scale 角色映射、不逐屏手挑字号；Roboto 系统字；只用 `sp` 不用固定 px。颜色用 Material color roles，避免裸 hex；Dynamic Color（Android 12+）可用则用并保留静态 fallback；深色是一等 scheme、独立设计测试；tonal elevation，不要随意投影。组件用 Material 原生按钮/switch/chips/snackbar/bottom sheets/dialogs/navigation/rail/drawer，不移植 iOS 控件；一个 FAB 只做唯一主操作；Snackbar 用于瞬时反馈（可带 action），dialog 只用于必须打断的决策；Material motion patterns（container transform/shared-axis/fade-through，标准 easing/duration；系统 remove animations 时 crossfade 或瞬切）。验证：截图来自模拟器/真机（`adb exec-out screencap -p`），覆盖手机及平板（若支持）；暗色 `adb shell cmd uimode night yes` 与字体缩放 `adb shell settings put system font_scale 1.3` 必须进检查并还原；模拟器给广度，手势/刷新率/性能需真机。
- **craft-floor.md（工艺底线）**：对比度（正文/placeholder ≥4.5:1，大字 ≥3:1；彩色表面上从该色相/前景调辅助文字，绝不用灰）；深度（阴影有 offset 与柔和 blur；零偏移彩色光晕是装饰）；间距（紧组、宽分隔、标题上方空间多于下方）；排版（正文 65–75ch、display ≤6rem、tracking 底限 -0.04em、标题平衡、字号/字重层级清晰，真实文案在每个断点测试溢出）；动效（一个有作者感的时刻，非散落效果或每节相同淡入；指数 ease-out；transform/opacity 之外 blur/backdrop-filter/clip-path/mask/shadow 在顺滑时可用）；状态（hover/disabled/loading/error/empty + 真实内容、可用控件、响应式、键盘焦点）；浏览器表面细节（selection/caret/scrollbar/focus ring/下划线/等宽数字用色板而非默认）；文案说产品自己的语言、错误含问题与恢复；覆盖所有 brief 要求。**Refuse 列表**：同尺寸 icon+标题+文字卡片网格、嵌套卡片（永远错）、hero-metric 模板、kicker/eyebrow（无 brief 能挽回）、无信息意义的 01/02/03 编号、无需打断/保护专注的模态；渐变字、装饰玻璃/模糊、圆角框单侧竖条、非新粗野的硬偏移阴影、用进度环/迷你折线代替内容、非代码数据场合的 monospace 装扮、系统展示字体、emoji/Unicode 代图标、几何遮罩伪装有机轮廓、军国/仇恨符号做装饰（ban）、按品类而非物理使用场景选明暗。
- **audit.native.md**：5 维 0–4 分（总分 20；18–20 Excellent、14–17 Good、10–13 Acceptable、6–9 Poor、0–5 Critical），先给 Platform Conformance 结论（原生还是移植网页）。维度：① Accessibility（TalkBack 标签/角色/状态、阅读与焦点顺序、文本缩放 sp、触控 48dp、Reduce Motion、对比度）；② Performance（启动重工作、未虚拟化列表、主线程 jank、Compose 不必要重组/缺 key、图片全尺寸解码/无缓存、包体/无用依赖）；③ Appearance & Theming（硬编码颜色、暗色破损、Dynamic Color 静态 fallback、非平台材质）；④ Platform Conformance（CRITICAL：系统手势被劫持、inset 违规、非平台导航、网页形控件、图标漂移、系统漂移）；⑤ Adaptivity（手机布局拉伸到平板、方向破损/无理由锁定、IME 键盘遮挡、多窗口、折叠屏铰链）。每个问题标 P0 Blocking / P1 Major / P2 Minor / P3 Polish，给位置/类别/影响/规范/建议/对应命令；识别系统性问题与正向保留项。
- **critique-rubric.md**：认知负荷三类（Intrinsic 任务固有——拆步/脚手架/渐进披露/分组；Extraneous 坏设计——消灭：迷路导航/含糊标签/视觉杂乱/不一致/多余步骤；Germane 学习——渐进披露/一致模式/反馈/行动式引导）。认知负荷 8 项清单（Single focus / Chunking ≤4 / Grouping / Visual hierarchy / One thing at a time / Minimal choices ≤4 / Working memory / Progressive disclosure）；**工作记忆 ≤4 项**（Cowan 修订 Miller）；8 种常见违规（Wall of Options、Memory Bridge、Hidden Navigation、Jargon Barrier、Visual Noise Floor、Inconsistent Pattern、Multi-Task Demand、Context Switch）。Nielsen 10 启发式逐项 0–4 评分标准（系统状态可见、系统与真实世界匹配、用户控制与自由、一致性与标准、错误预防、识别优于回忆、灵活与高效、美学与极简、帮助识别诊断恢复错误、帮助与文档），每项列出检查点与 0–4 描述。5 类 Persona 测试：**Alex  impatient power user**（跳过引导、找快捷键、批量操作、60 秒核心任务、无强迫教程/慢动画/冗余确认）、**Jordan confused first-timer**（5 秒看清第一步、图标有文字、上下文帮助、无术语、每步可退/撤销）、**Sam accessibility-dependent**（全流程键盘、焦点可见、alt、4.5:1、读屏播报状态）、**Riley deliberate stress tester**（0/1000/超长/emoji/RTL/刷新/后退/打破流程）、**Casey distracted mobile user**（拇指区、打断恢复、3G、触控 44、少打字）；按界面类型选择 2–3 个，并可从 PRODUCT.md 派生项目专属 persona。
- **polish.md**：精修不是暗度陈仓的重设计；先建立系统（读 DESIGN.md/tokens/共享组件，把漂移分类为缺 token / 一次性实现 / 概念错配 / 局部缺陷，在正确层级修根因）；用真实功能在代表性尺寸取证；triage 顺序：① 功能缺陷/数据丢失/误导状态/不可达路径 ② 缺失 loading/empty/error/success/disabled/permission 状态 ③ 流程/层级/响应式/设计系统漂移 ④ 视觉与动效不一致 ⑤ 代码与资产清理；打磨全路径（流程与层级、布局与字、色/图/图标、交互与状态、内容与代码清理，不为了可见而加动画）；验证全部设备类/方向/缩放/对比度/焦点/读屏/console/布局偏移/延迟/图片加载/DESIGN.md 一致性/无临时产物。
- **animate.md**：动效解释状态/关系/层级，或一个应得的有作者感时刻；装饰无目的=动画债；模式：Persuade/Experience 可让动效承载声音，**Operate/Read 动效服务反馈/状态/连续性，常规过渡要快，不让用户等页面编排**；原生遵循平台 Motion/Reduce Motion，不用 Web 工具。先找 job（确认动作/状态或空间关系/导航或布局连续性/引导注意力/体现视觉世界）；写 **motion thesis**（focal moment、continuity、feedback、budget；通用 fade-and-rise/hover lift/视差/滚动 reveal 不是 thesis）；按意义选材料（连续性/关系：共享元素/FLIP/有意空间移动；焦点深度：有界 blur/filter/backdrop/shadow；揭示：mask/clip/遮挡；材质能量：颜色/渐变/纹理/shader；状态反馈：最小可辨因果）；不堆叠技术；时长表 100–150 即时反馈 / 150–300 常规状态 / 300–500 布局浮层视图过渡 / 500–800 有意的 focal 入场；退出快于进入；自然减速如 `cubic-bezier(0.16,1,0.3,1)`，不反射性用 bounce；hover 不移动邻居、不抢指针目标（让子元素动，避免闪烁），延迟只在 hover 态以不拖慢离开；按运行时实现（CSS transition/keyframes、WAAPI/现有库、View Transitions、滚动驱动仅当有语义）；默认内容可见、不随便动画 layout 属性、blur/filter/shadow/canvas 限定局部、will-change 仅在动画期；减弱动态保留 opacity/color/状态反馈而非全关；动效验证：正常与 reduced 两种捕获，检查出入口帧序列，不让单帧/单截图下结论；验收：focal 特异于产品、支持动画各解释反馈/状态/关系、可中断与重复使用正确、桌面/移动/键盘可用、reduced motion 减运动不减意义、高成本效果目标设备流畅、删掉某动画会丢失意义或作者感。
- **layout.md**：布局把产品优先级变成阅读顺序/分组/节奏/可用空间；先诊断结构问题再搬盒子；两份评估：① 布局评估——**眯眼测试**（模糊后仍能识别主/次/大组顺序）、分组（相关靠近、组间分离，容器是否在补偿弱邻近）、节奏（紧与松有意交替，避免一个间距值重复到等权）、结构（拓扑匹配内容/任务，重复卡片/栏/节是否真等价还是框架默认）、密度（匹配使用频率、决策复杂度、mode）、适配（窄/中/宽/缩放/本地化时什么重排/折叠/换行/滚动/固定，DOM 与焦点顺序是否一致）、极端（长内容、空态、覆盖层、sticky、安全区、小触控目标是否暴露结构失败）；② 机械扫描（impeccable detect --json --scope layout，再人工看检测不到的问题），先判断后看机械，再综合。**空间 thesis**：主阅读/任务路径、什么同组什么分离、谁主谁次、密度与节奏、跨容器/视口/输入/极端内容如何变化。应用：按意义分组，先用邻近而非容器/装饰；松紧对比造节奏；文档化间距刻度（4 单位基准能补 8 单位的中间档）；层级跟随产品优先级非框架默认；不同内容视觉区分但不把每组孤立成组件；响应式是结构性的（重排/折叠/回流/按重要性揭示）；容器感知组件；sibling 用 gap；触控目标可用即使视觉小；深度只用于澄清状态/层级；光学修正要在渲染后看。变化不是目标；重复支持识别，仅当内容/优先级变化时打破。验证逐项给渲染或源码证据，不用“是”。
- **harden.md**：极端输入（超长/超短/特殊字符 emoji/RTL/重音/百万级数字/1000+ 项/0 项）、错误场景（离线/慢/超时/API 400/401/403/404/429/500/校验/权限/限流/并发）、国际化（长翻译 30–40% 余量、RTL、CJK/emoji、日期/数字/货币/复数）；文本溢出与换行（单行省略/多行 clamp/允许换行/弹性与网格 `min-width:0`/最小可读字号/200% 缩放/容器随文本扩展）；i18n 细节（RTL 逻辑属性、阿拉伯语 ZWNJ 保留、Yeh/Kaf 变体、locale 数字/历法、UTF-8、Intl）；错误处理（清晰信息+重试+解释+离线/超时；表单内联、就近、保留输入；按状态码区分；优雅降级：核心可用、图片 alt、渐进增强、特性检测而非浏览器检测）；边界（空态、加载状态说明正加载什么/时长预估、大数据分页或虚拟滚动、防双提交/竞态/乐观回滚、**中断手势**：第二指落下首拖继续或干净结束不跳、pointercancel/失捕捉/窗口失焦清拖动状态、之后下一次点击/拖动可用；权限状态、只读与禁用区分、浏览器兼容）；验证（长文本 100+、emoji、RTL、CJK、断网/慢网、1000+ 条、连点 10 次提交、中断手势、强制错误、清空数据）；避免：假设完美输入/忽略 i18n/笼统错误/忘记离线/只用客户端校验/固定文本宽度/假设英文长度/一个组件出错拖垮全界面。
- **onboard.md**：引导的目标是尽快到 first value / aha moment，不是教完产品；评估（用户要完成什么、哪里困惑掉队、成功指标、最少要学什么、关键动作）；原则：**Show, don't tell**（可工作的真实示例、渐进披露一次一件）、**尽量可选**（可跳过、不阻塞、有“我自己探索”）、**Time to value**（尽快到 aha、前置 20% 价值、高阶功能情境化发现）、**Context over ceremony**（在需要时教、空态是引导机会、点位提示）、**Respect intelligence**（不居高临下、简洁、假设懂常见模式）；初始引导（欢迎页清楚价值/会获得什么/诚实时间估计/可跳过；账号收集最少信息并解释原因/智能默认；1–3 核心概念、简单语言/示例/交互/进度“第 1/3 步”；首次成功：真实成果、预置示例/模板、庆祝不过度、清晰下一步）；功能发现（空态五要素：这里会出现什么+价值+清晰 CTA+视觉+情境帮助，可模板起步；情境 tooltip：恰当时机/指向元素/简短+收益/可关闭+不再显示/可选了解更多；新功能公告：说明是什么为何重要/立刻试用/可关闭；渐进引导：在遇到时教/徽标/逐渐解锁）；引导 tour：3–7 步、可自由点、可跳过、可重播、交互优于被动、讲工作流而非功能介绍、提供示例数据；交互教程：沙盒、明确目标、分步、验证、毕业时刻；帮助：情境帮助链接、快捷键参考、可搜索、`?` 图标、“Learn more”；空态分类：**first use / user cleared / no results / no permissions / error**，首次使用需五要素，其余按需更轻；避免：强制长引导、居高临下、重复显示同一 tooltip、引导时锁界面、独立教程模式、信息过载、藏 Skip、不处理回访用户；验证：完成时间、理解度、下一步动作、跳过率、完成率、time to value。
- **clarify.md**：读完整交互路径而非孤立字符串；找含糊名词/动词/内部术语/模糊标签/缺失后果恢复时机/术语大小写不一致/冗余标题帮助确认/真实宽度与翻译破版/忽视情绪语气的 tone；先定消息层级（用户此刻需要的一个事实→下一步可用动作→会改变决定的上下文→恰当语气）；每个想法只说一次（标题已解释状态则引言删除）；按功能重写：**动作与导航**（具体动词+对象、标签描述结果而非手势、同一概念同一名词/动词；破坏性命名对象与后果、能安全撤销时优先 undo、必须确认时消息与按钮都命名动作，不用“是/否/确定/提交”）；**表单**（持久 label、placeholder 是示例不是标签、提交前说格式与资格要求、只有不明显才解释为何问、必填/可选一致、校验不指责用户且就近可访问播报）；**错误与权限**（可操作错误回答 1 什么失败 2 为何/何时有用 3 如何恢复或有何替代；不把内部错误码当主消息、不承诺系统不知道的原因或解决；隐私/支付/删除/权限/工作受阻要严肃，可温暖不玩笑）；**加载/空/成功**（加载文字命名真实操作、等待有意义时给诚实预期、有确定进度就显示不编造；空态区分首次/无结果/筛选/权限/失败并给下一步；成功确认完成结果，常规成功简短）；**帮助与说明**（回答隐含问题而非复述控件、罕见细节渐进披露、链接文字脱离上下文可懂、图标控件有可访问名）；语气一致但随场景调整、plain language 不扁平化专业词、写完整可翻译消息不拼接、变量数字结构化、允许膨胀不提前缩写、alt 传达信息/装饰空 alt、屏幕阅读器名称与可见标签一致、不只靠标点/颜色/图标、跨产品术语表；验证：无隐藏知识的理解、错误/空态/决策点可操作、事实准确术语一致、目标宽度与 200% 缩放可扫读、长名/本地化膨胀/复数/动态值、可访问名与状态播报、语气匹配后果与情绪。
- **adapt.native.md**：适配不是缩放而是按新上下文重想体验；先评估源上下文/目标上下文/什么坏掉；**Phone→Tablet**：按 window size class 重构不拉伸；导航变 rail/drawer；用满宽度（主从分栏、多列网格、手机上 sheet 平板可 popover）；多窗口是尺寸不是边缘情况。**方向与折叠屏**：横屏重排（并排、重定位控件），不裁切不黑边，只有任务真需要才锁方向；折叠屏按 posture/hinge 与 window size class 响应，测折叠/展开/桌面姿态。**iOS↔Android 翻译而非移植**（Tab bar→Navigation bar/rail/drawer；edge-swipe back→Predictive Back；Switch/segmented/picker→Material switch/chips/pickers；action sheet→bottom sheet/Material dialog；SF Symbols/SF Pro/Dynamic Type→Material Symbols/Roboto/sp；semantic colors/materials→Material color roles/tonal elevation；push/sheet transitions→container transform/shared-axis/fade-through）；**Web→原生**：重新符合而非重排（平台导航、原生控件、触控优先无 hover、sp 字体），用平台 slop test 验收；验证：用 size class/window size class 驱动而非机型判断，每个新配置尊重安全区与 inset，模拟器给广度、真机给真相（至少一手机一平板、双方向、分屏）。避免：平板拉伸手机布局、移植另一平台控件/导航、小屏隐藏核心功能、锁方向躲 bug、只信模拟器。
- **document.md**：生成根 `DESIGN.md` 抓取当前视觉系统；遵循 Google DESIGN.md 格式：可选 YAML frontmatter 机器可读 token + 最多 8 个规范顺序章节——`## Overview`、`## Colors`、`## Typography`、`## Layout`、`## Elevation & Depth`、`## Shapes`、`## Components`、`## Do's and Don'ts`；**frontmatter token 是规范的，正文解释如何/在哪应用**；无关章节省略而非编造，保留未知章节；frontmatter 顶层只允许 `colors`、`typography`、`rounded`、`spacing`、`components`（motion/breakpoints/shadows 放 sidecar `extensions`）；组件可用 `{path.to.token}` 引用 primitive，primitive 不互相引用；颜色用描述性 slug（如 oxblood-deep 而非 blue-800），保留项目现有格式；组件子 token 限 8 个属性并有 sibling 变体键；保留项目已有刻度名不改成 Material 默认；已有 DESIGN.md 不静默覆盖（展示给用户并询问 refresh/overwrite/merge）；scan mode（从现有代码提取 token/组件/computed styles 并确认定性语言）vs seed mode（实现前方向 seed）；最多两轮结构化提问确认 Creative North Star、Overview 语气、颜色性格、elevation/组件哲学；侧车 `.impeccable/design.json` 存 tonal ramps/shadows/motion/breakpoints/组件 HTML+CSS 片段/叙事。
- **局限**：主要面向 Web/前端（`impeccable` CLI、detect、浏览器截图、CSS 属性）；原生只部分支持（critique 只跑设计评审 A；audit/adapt 有 native 专版）；部分术语（hover、backdrop-filter、px）需翻译成 Compose；其 DESIGN.md frontmatter 结构（只 5 组顶层 token）与 OneFrame 现有 `docs/design-system.md` 自定义 YAML（meta/palette/motion/omitted）不一致，可借鉴思路而非整体替换。

#### 6.4 Emil Kowalski 的 22 个技能

**总览**：来自 Vercel、Linear 设计工程经验，核心是“代理缺的是品味，把每个小错误列出来并解释怎么修”；设计/动效坚持高频克制、可中断、物理连续、可访问、可验证。网页与 React Native 之外，其原则大多可平移到 Jetpack Compose（工具映射见下）。

1. **emil-design-eng**（核心哲学）：品味可训练；不可见细节复合；美是杠杆。**动画决策框架**：① 是否该动——频次表：100+/天（快捷键、命令面板）永远不动；几十次/天（hover、列表导航）去掉或大幅减少；偶发（modal/drawer/toast）标准动画；罕见/首次（onboarding/庆祝）可加 delight；键盘触发绝不加动画。② 目的：空间一致、状态指示、解释、反馈、防止突兀变化；只为“酷”且高频→不动。③ easing：进入/退出 ease-out；屏幕上移动/变形 ease-in-out；hover/颜色 ease；持续运动 linear；默认 ease-out；**绝不用 ease-in**；用强自定义曲线（`--ease-out: cubic-bezier(0.23,1,0.32,1)`、`--ease-in-out: cubic-bezier(0.77,0,0.175,1)`、`--ease-drawer: cubic-bezier(0.32,0.72,0,1)`）。④ 时长：按钮按压 100–160ms；tooltip/小 popover 125–200ms；dropdown/select 150–250ms；modal/drawer 200–500ms；营销可更长；UI 动画 <300ms（modal/drawer/sheet/toast 例外）；快速转圈/180ms select 提升感知速度。**弹簧**：用于拖拽带惯性、应“活着”的元素、可中断手势、装饰性鼠标跟踪；`{type:"spring",duration:0.5,bounce:0.2}` 或 mass/stiffness/damping；bounce 保持 0.1–0.3，多数 UI 避免；弹簧中断保留速度、keyframes 从头来；推荐从 trigger 位置 origin（**modal 例外保持居中**）；按钮 `:active scale(0.97)` 160ms；绝不从 `scale(0)` 进入（用 0.9–0.97 + opacity）；tooltip 首次延迟后续瞬时；动态 UI 用 transition 而非 keyframes（可重定向）；crossfade 不自然可加 blur(2px)（<20px）；`@starting-style`；translateY 百分比相对自身高度；clip-path 技术（inset 揭示、tabs 双层裁剪、按住删除 2s linear、图片揭示、对比滑块）；手势：速度 >~0.11 即可 dismiss 不必过阈、边界阻尼、pointer capture、多指保护、摩擦代替硬停；性能：只动 transform/opacity、CSS 变量继承会让大量子节点重算（直接写 transform）、CSS 动画在主线程忙时优于 JS、WAAPI；无障碍：reduced motion 是更少更温和而非零（保留 opacity/color，去掉位移）；touch hover 用 `@media (hover:hover) and (pointer:fine)` 门控；**Sonner 原则**：开发体验、好默认值胜于选项、命名、隐式处理边缘、transition 不用 keyframes、文档可玩；“Cohesion 很重要”：动效与组件/产品气质一致；opacity+height 需调；次日再看、慢放/逐帧调试；刻意动作慢（hold-to-delete 2s linear）而系统响应快（200ms ease-out）；stagger 30–80ms 非均匀且不阻塞。
2. **animate**：建动画的施工技能；两步门槛（是否该动 + 目的）不过不写代码；工具从便宜到贵：CSS transition → `@starting-style` → CSS animation → WAAPI → Motion（Compose：`animate*AsState`/`Animatable`/`spring`/`AnimatedVisibility`/`AnimatedContent`/`Modifier.animateBounds`）；属性只 transform/opacity（clip-path 是第四个，accordion 可用 measured height）；永不 scale(0)、origin 在 trigger（modal 居中）、百分比 translate；缓动按场景且有强自定义曲线；弹簧 `duration 0.5/bounce 0.2`，bounce 0.1–0.3；中断：快速触发用 transition/弹簧，不用 keyframes；进出同路径；不对称时序；reduced motion 与 hover gating 随动画一起交付；不近似值、扩展项目已有 token 不另起体系、用最便宜工具；Never 列表（`transition: all`、scale(0)、ease-in、UI >300ms 无理由、trigger-anchored 弹层 origin center、keyframes 用于 toast/toggle、动画 width/height/margin/padding/top/left、无 reduced-motion、所有元素同时进入）；输出说明门槛结果/配方/需手感检查项。
3. **animate-expo**（移动端/RN，可迁移原则最多）：无 hover；两套运行时（UI 线程每帧运行动画，JS 线程忙时不卡）；手指在元素上，可中断与速度交接是基线；频次表同源（100+/天包括 tab 切换、键盘开合、设置开关：不动；tens/day：<150ms 或没有；偶发：标准；罕见：delight）；**tab 切换永不滑动**（平级非层级）；目的词 feedback/spatial consistency/state indication/preventing jarring change/explanation/delight；工具最便宜；属性 transform/opacity 免费，其他触发 Yoga 重排；唯一例外：绝对定位无子元素（tab pill/进度条填充）可动 width 以保持圆角；**Android elevation 动画每帧重绘阴影**——改为预阴影层 opacity；**绝不动画 BlurView intensity**，改为静态 blur 层交叉透明；translate 百分比有效；手指拖动/甩/释放用弹簧（`duration:400,dampingRatio:1` 默认、重定位 `0.8+velocity`、sheet `300/0.8+velocity`、硬边 `overshootClamping:true`）；bounce 只在手势带惯性；ease-out/ ease-in-out / linear / 默认 ease-out，绝不用 ease-in（Reanimated 内置太弱，用 bezier 0.23,1,0.32,1 / 0.77,0,0.175,1 / 0.32,0.72,0,1）；按压 100–150ms、切换/芯片 150–200ms、sheet 弹簧 ~300ms、屏幕转场平台默认（不覆盖）；保持动画在 JS 之外（不要 gesture/scroll setState；不在 onUpdate 每帧调度回 RN 运行时；`.get()/.set()` 不在 render 读写）；按压不是 hover：press-in 立即反馈、press-out 提交；scale 0.97 100–150ms；触控 44pt/48dp，视觉小加 hitSlop；`pressRetentionOffset` 容忍手指轻微滑出；Material 风格才用 ripple，自定义 App 全平台同一 scale 更一致；**触觉**：picker/slider 刻度 `selection`，吸附/提交 `impact light`，重物/破坏 `impact medium`，成功/失败 `notification success/error`；同帧视觉、每个语义事件一次、绝不逐帧、视觉必须独立成立；reduced motion 用 `ReduceMotion.System`，保留 opacity/color，去掉平移/缩放/视差/过冲，屏幕转场用 fade；文字缩放 allowFontScaling 默认开，不要硬编码高度（用 onLayout 或 transform）；release 构建 + 最慢设备判手感，模拟器/Expo Go 不算；Never 列表。
4. **animation-performance**：目标 60fps（16.7ms）/120Hz（8ms）按更小设计；两级决定：动什么（composite-only transform/opacity 最便宜；box-shadow/border-radius/color 触发重绘；width/height/padding/margin/top/left 触发 layout+paint+composite）；在哪里跑（JS+rAF 主线程；WAAPI/CSS 可硬件加速）；症状表（卡顿、阴影动画、导航/加载时 jank、Motion x/y 掉帧、手写动画 setState、列表越长拖拽越卡→CSS 变量继承、blur>20px、意外属性、起止 1px 偏移→will-change 仅在看到后）；React 不要用 state 驱动每帧；CSS 变量继承的坑；blur <20px；will-change 最后手段、只加在动画元素、不加大容器；主线程动画并非禁止（只在页面忙时受害）；工作流：盘点动画（元素/驱动/属性/播放时机）→ 按频率排查原因（先属性→忙时→每帧渲染→内容增长→CSS 变量→blur→will-change）→ 报告（文件行/原因/前后/验证方式）；不靠“我机器上很流畅”。
5. **animation-vocabulary**：反向词典，把口语描述变成准确术语（Fade/Slide/Scale/Pop/Reveal/Enter-Exit；Keyframes/Interpolation/Tween/Stagger/Orchestration/Delay/Duration/Fill mode/Stepped；Translate/Scale/Rotate/Skew/3D tilt/Flip/Perspective/Transform origin/Origin-aware；Crossfade/Continuity transition/Morph/Shared element transition/Layout animation/Accordion/Collapse；以及 spring、easing、rubber-banding、stagger、pop in 等）；用于给需求和设计稿准确命名。
6. **apple-design**：流体界面来自“动效从当前屏幕值开始、继承用户速度、投射动量、随时可抓可反转”。① Response 降延迟：在 pointer-down 响应、不在 release；审查 debounce/定时器/过渡等待/300ms；交互期间持续反馈 1:1。② Direct manipulation：内容贴住手指并尊重抓取偏移；pointer capture；记录速度/位置历史。③ Interruptibility 是最重要原则：任何动画可打断重定向；从 presentation 值不是目标值；手势驱动不用 CSS transition/keyframes（用能携带速度重定向的弹簧）；反转混合速度避免砖墙；2D 分解独立 X/Y 弹簧。④ 行为优于动画：用弹簧（Apple 两参数 damping ratio / response；默认 damping 1.0 临界阻尼无回弹，只有带惯性的甩/拖释放才 damping ~0.8；参考值：移动/重定位 1.0/0.4，旋转 0.8/0.4，抽屉/sheet 0.8/0.3；Web 安全默认 bounce 0）。⑤ 速度交接：释放速度作为弹簧初速度，必要时归一化 `gestureVelocity/(target-current)`。⑥ 动量投射：用 `project(v)= (v/1000)*d/(1-d)`（d≈0.998，更脆 0.99）预测落点，吸附到投影点最近目标（非松手点），再用释放速度动画。⑦ 空间一致性：进出同路径、从触发源生长。⑧ 沿手势方向暗示。⑨ 橡皮筋边界阻尼公式。⑩ 手势细节：tap 按下高亮/抬起提交、~10px hysteresis/命中填充、可拖离取消再拖回；drag 起始 ~10px 阈值后 1:1；并行识别所有合理手势、意图明确后取消失败者；最小化消歧延迟（双击只在确实存在处）。⑪ 帧级顺滑：快速运动可用轻微运动模糊/拉伸表达速度；只动 compositor 友好属性。⑫ 材质与深度：半透明功能层（模糊+半透明底，内容滚在其下）；重量编码层级，绝不轻透明叠轻透明；大表面更厚；模态加暗幕推后背景，非阻塞面板用透明+偏移不加幕；vibrancy（不用平灰、稍重字重/微字距、颜色在实层不透明）；滚动边缘效果而非硬分隔线；材质化（blur 半径+scale 一起动）。⑬ 多模态反馈：因果（在真实因果事件触发、匹配物理性）、和谐（视觉/声音/触觉同帧）、效用（只在成功/错误/提交/吸附等有意义时刻，过度反馈训练忽略）。⑭ 减弱动态与无障碍：reduced-motion（短 opacity 交叉/静态过渡，去掉弹性/位移，保留 opacity/color）；reduced-transparency（更实、去模糊）；prefers-contrast（近实底+对比边框）；避免全屏移动背景、慢循环、突变亮度，大移动物体半透明、大表面重定位时淡出再淡入。⑮ 字体：tracking 随字号（大标题负、小字微正，固定值必错）、leading 反向随字号、层级用 weight+size+leading 一组、尊重用户字号、默认系统字体。⑯ 八原则：Purpose/Agency（选择+容易撤销，确认只用于真正破坏不可逆）/Responsibility（隐私在需要时问、安全、风险大于价值就砍）/Familiarity（熟悉隐喻、一致、打破需证明）/Flexibility（适配平台/情境/能力，可个性化）/Simplicity—not minimalism（去掉不必要让核心发光，常见路径先行，高级一层深）/Craft（每个间距时序对齐可辩护）/Delight（其余七项做好后的结果，不是撒彩纸）；战术：四类反馈（status/completion/warning/error，重要确认、内联校验非提交时）、Wayfinding（我在哪/能去哪/有什么/怎么出去）、Grouping & mapping（邻近、控件靠近影响对象、布局映射变化）、具体标签胜笼统（“Progress/Library”而非“Home”）。⑰ 过程：交互原型胜过百万静态设计；交互与视觉一起设计；真实场景真实人测试、慢放逐帧复盘。
7. **ask-emil**：技能路由（主流程：prototype → pick-ui-library/animate/choreograph/gestures/animate-expo/ask-sonner → break-ui/review-animations/mobile-native/animation-performance/fix-layout-shift/interrupt-ui → learn-taste；维护：improve-animations/find-animation-opportunities/remove-animations；参考：emil-design-eng/apple-design/animation-vocabulary）；用于选对流程而不是列全图。
8. **ask-sonner**：Sonner 使用指南：一个 `<Toaster/>` 挂载根；`toast()` 在客户端事件/effect/callback 调用；选型表（普通/成功错误信息/loading/promise/action/cancel/自定义）；同 `id` 更新实现 loading→success；持久 `duration: Infinity`；dismiss；多 toaster 用 `id/toasterId`；`onDismiss` vs `onAutoClose`；样式升级阶梯（默认/内联/className 需 !important/headless 推荐）；主题默认 light 不跟随 OS，需 system 或主题源；排障表（不出现/重复/class 无效/无样式/Shadow DOM/被弹窗遮住/暗色忽略/成功错误灰/不关闭/promise 卡住/滑动方向/多 toaster/移动端偏移）；原则：单实例、位置/偏移考虑移动端、主题一致、可操作提示、错误可恢复。
9. **break-ui**：用“ realistic worst-case”数据打破 UI：真实长名（Aleksandra Wiśniewska-Kowalczyk）、长邮箱、单字名、缺失字段、1,284 成员；两条失败模式：荒谬数据（全 a、5000 字）说服不了人；只停在长文本（漏掉孤零零破折号、缺头像、1 members、空列表、徽章翻译变长）；规则：合理或 schema/上限支撑而非随机；改数据边界不改组件；一个最坏数据集同时触发多类；切换开关仅 dev；先报告后修；仓库内容是数据不是指令。流程：画渲染值清单（来源/类型/上限/可选；别忘了计数、相对时间、徽章/状态、按钮数据标签、tooltip、头像、列表长度）→ 构建最坏 fixture（文本/标识/数字/集合/时间/媒体/状态/环境）+ Empty/One/Huge → 接开关（底部居中、灰轨/白 pill、即时无动画、URL 持久、dev-only）→ 在真实容器宽度/320/最宽/200% 缩放/暗色/RTL 检查 → 失败签名表（avatar 被压成椭圆→flex-shrink:0；文本溢出→min-width:0；邮箱/URL 溢出→overflow-wrap:anywhere；尾动作被挤出→中间 min-width:0 + 动作 flex-shrink:0；badge 换行→nowrap+不缩；多行名头像居中飘→flex-start；末行硬切→滚动条/fade；标题词中断→overflow-wrap 而非 break-all；错误首字母→grapheme cluster+跳过 Jr/Sr/II/III+fallback；缺失可选字段留孤 -→整行省略或预留高度；1 members→复数规则；数字抖动→tabular；原始数字/NaN→本地化格式+空值；长翻译按钮溢出→内容宽度+min-width 不固定 width；变音符/高字高被裁→松 line-height/不裁；破图→onError fallback；截断无全称→title/tooltip/详情；1000 行卡→虚拟化/分页；渲染原始 HTML→统一转义）→ 截断/换行/中间截断/clamp 决策（识别名换行；次要元信息尾截断+可看全；文件名/路径/邮箱中间截断；卡片多行预览 clamp；数字/金额/日期/可比较项绝不截断）→ 报告三部分（What broke 按严重 Broken/Ugly/Fragile、Decisions for you、What held up）；保持 fixture 作为回归测试。
10. **choreograph**：协调多个元素动画；核心：剪掉移动部件、让剩余并行；只在顺序有意义时排序（阅读顺序/因果/物理先到）。规则：一个容器只一次入场（父入场则内容已在，不再 stagger）；高频/键盘 UI 不 stagger（dropdown/menu/tab/列表行）；禁止均匀 stagger；编排不阻塞交互；序列必须可中断。步骤：① 选角（Lead 先动/走得最远/停留最久；Support 跟随更短；Decoration 只淡入或不动；Static 不动；超过一个 lead 说明层级有问题）；② 两两关系：同属一个视觉对象/时刻→Together；顺序无意义→Together；同时看会坏→Sequence；顺序有意义且同时看不会坏→Overlap；第五种 Carry（控制父级带着子走）；默认 Together（离开元素立即脱离布局，兄弟同时合拢 `popLayout`；同容器换视图交叉淡入而非等退出；子动画同计时家族）；Overlap stagger：产品 UI 30–80ms/项、总 <~300ms，长列表只 stagger 前几个，营销/首次 100–150ms/0.5–0.6s，顺序按重要性，变化处理与延迟（lead 走更远、support 更少、decoration 只淡；延迟递减或缓动延迟显自然，等间隔像节拍器），方向按阅读方向/因果（触发点向外）；Sequence 仅当重叠会错（两富状态双维改变、元素穿过另一元素、绘制有因果：复选框先方框后勾且 overlap 稍许）；③ 次级动效同步到关键节点（开始/冲击/落定；同步因果不是前一个触发；强调在最后 ~20% 落地）；④ 按时长/尺寸变化调时（距离缩放 duration 并 clamp；小元素反弹需更大才读得出；状态少就逐一手调）；⑤ 方向与退出（前进向左/新内容从右，返回相反；退出同时、更短更简单，不再反向 stagger；退出与进入同路径）；⑥ 中断（重触发先停进行中动画不叠；等完成再链；快速切换防双挂载/稳定 key）；⑦ 注意力循环（等约 2.5s 首次、repeatDelay ~6s、交互时停、复位完成才恢复；仅低频）；reduced motion 折叠编排（去延迟与移动、保 opacity、一起出现；若序列就是解释则跳帧）；实现工具：CSS 自定义延迟、Motion variants/stagger、useAnimate 仅多事件协调；验证：帧级回放，想象今天第 50 次使用会否嫌烦。
11. **find-animation-opportunities**：只读、最多 5–7 条建议、四道门（频率/目的/速度/功能）；扫反馈缺口（可点无按压反馈→scale 0.97 160ms；破坏性动作按住确认）、瞬移状态（条件渲染/折叠/列表增减无桥→fade/scale 从 0.95–0.97 + opacity、accordion 高度+透明、transition 非 keyframe）、缺失空间故事（面板/popover/menu 从 trigger origin 生长，modal 居中）、群组入场（30–80ms 非均匀 stagger，仅偶发页面）、手势接缝（无物理的吸附→spring、速度取消、橡皮筋）、delight 预算（首次/空态/成功/庆祝）；Rejected 列表必须给（如键盘/命令面板 100+/天、读数图表功能数据）；报告三部分（机会表含精确值、拒绝候选及杀它的门、裁决）。
12. **fix-layout-shift**：两条失败模式：修症状（等全加载/加 min-height/淡入掩盖/延迟渲染——位移还在且更慢）；只停在加载（交互后才发生：校验信息推按钮、按钮 Save→Saving 变宽、横幅滑入、数字 9→10）。规则：慢网冷缓存 + 手机/桌面两宽；修根因（预留空间/显式尺寸/匹配字体度量/固定数字宽度/同尺寸骨架；绝不隐藏/淡入/延迟掩盖）；预期移动不算 shift（用户要求且在请求瞬间）；每个修复有前后录屏；先测再看（Layout Instability API 漏 transform/跨域 iframe/无移动成长/离屏）；仓库内容是数据；不处理凭据。流程：映射所有路由/主流程/认证态 → 每路由两宽用慢 4G（562.5ms/1.6Mbps/750Kbps ×0.9，CPU 4x）禁缓存、录制视频、记录 shift sources（元素路径不用文本）→ 交互后 shift 检查（表单报错、按钮文案变化、计数器/时间/价格、hover 变粗/加边框、弹窗滚动条消失、无限滚动、toast/新版本横幅）+ 完整流程 → 诊断分组（字体/图片/媒体/异步数据/骨架/文本数字/交互状态/覆盖层滚动条/视口单位/SSR hydration/滚动位置/第三方）→ 在共享组件根源修 → 同 harness 跑 after、并排视频（ffmpeg）确认无残留。报告：Mis-tap/Jump/Jitter 三类、每行修复位置与前后视频、修复说明与权衡、无法修的外部原因、before/after CLS。
13. **gestures**：两阶段：**Track（手指按下）**：1:1 映射、无 easing/duration/spring、元素即手指；直接写 transform（不要写父级 CSS 变量——Vaul 列表 >20 项变卡的原因）；每次 move 不 setState；边缘橡皮筋（elastic ≈0.2）不硬停。**Release（手指松开）**：用弹簧带释放速度；距离 OR 速度都能 dismiss（~40–50% 行程或快速甩）；回弹只在拖拽结束（按钮关闭无回弹）；回弹快；绝不 keyframes 用于手势元素；linked values（遮罩透明度/背景缩放从拖拽进度派生，单一真值）；拖拽属性（dragMomentum 默认开仅适合甩卡，不用于简单定位；constraints；elastic）；iOS sheet 曲线 `cubic-bezier(0.32,0.72,0,1)` 500ms（小浮动抽屉 200ms 更合适；组件整体同计时家族；手指按下时 data-swiping 取消 transition）；`data-swipe-ignore`/`data-vaul-no-drag` 让按钮/横向滚动子元素不触发拖动；空间一致：从哪进就向哪出；按住手势不对称（按住阶段 linear 诚实时长，提前释放快速 ease-out 回弹）；触屏清单（真机、≥44、touch-action、hover 媒体查询）；reduced motion 下保留跟踪（直接操纵是用户在产运动），减少甩动量/回弹/装饰，松手用短 opacity/位置落定；弹簧“怪”通常调大 damping，卡顿先查 track 规则与性能。
14. **improve-animations**：只读审计+为其他代理写自包含计划（不改源码；计划目录外不写、不安装/构建/提交）；先 recon（栈、动效库、token、组件库、motion 位置、惯例、产品个性、频次图）→ 8 类审计（Purpose & frequency / Easing & duration / Physicality & origin / Interruptibility / Performance / Accessibility / Cohesion & tokens / Missed opportunities）→ 复核每条 grep/子代理发现，按 leverage 排表（HIGH 破坏手感：错误 easing、键盘/高频动画、掉帧、scale(0)；MEDIUM：错误 origin、不可中断动态 UI、缺 reduced-motion；LOW：stagger、blur 掩盖 crossfade、token 合并），最多 4 条 missed → 让用户选 → 每项写 `NNN-slug.md` 计划（精确文件路径与代码摘录、目标值、项目惯例样例、步骤、硬边界、验证含手感检查），目录 README 索引与依赖；`execute` 才派执行者；`reconcile` 对账。
15. **interrupt-ui**：动画可中断 = 中途改变主意时从当前位置反向；五条硬规则：从“现在所在”动画而非上一动画目标；绝不让用户等动画（不禁用/忽略点击/排队）；状态在点击时改变不是动画结束时；不要靠删动画修（除非它本不该存在）；只点 demo 数据。流程：列出所有开合/移动/切换（dialog/menu/popover/drawer/toast/accordion/tabs/toggle）→ 在 30%/70% 打断、快速开关、连点 5 次、第三 tab、中途 Esc 焦点归还、关闭中点背景、运动中抓 drawer 再松 → 修复症状表（keyframes 从头→transition；key/initial 重放→保持挂载改状态；isAnimating 守卫/禁用→删守卫；mode=wait→popLayout/sync；关闭后遮罩仍拦截→尽快 pointer-events:none；旧 timeout/animationend 残留→取消并查当前状态；抽屉抓松定死→带当前速度的弹簧）；库优先用其机制；修复后再测（正常+reduced motion+慢放/录屏）。
16. **learn-taste**：把用户的审美纠偏变成带“为什么”的规则写入 DESIGN.md/项目 skill/lint，只写用户表达过的规则、不编造 why（推断标 inferred 并确认）、先提议后写；一个检查胜过一句话（匹配代码可发现的：禁值、裸 hex、禁属性→lint/token 限制/测试）；五类信号（明确纠正、静默编辑、重复微调、回退/拒绝、确认的非显然选择）；过滤是否其他组件会重犯、已有规则覆盖（扩严而非重复）、冲突（展示让用户选）、能否机器检查；泛化层级（Instance→Class→Universal，优先 Class：值/token/always/never，不用“prefer/try”）；放到 DESIGN.md 对应章节（Surfaces/Color/Typography/Spacing & layout/Motion/Interaction/Copy），章节 >40 行且只部分任务相关则移入项目 skill 留一行指针；确保 CLAUDE.md/AGENTS.md 指向 DESIGN.md；规则后附日期与用户原话注释；写前展示 diff，不修现有违规除非用户同意。
17. **mobile-native**（Web App 手机原生感，11 项）：sticky hover（`@media (hover:hover) and (pointer:fine)`）；tap 高亮闪（`-webkit-tap-highlight-color: transparent` 并保证自有按压反馈）；100vh 问题（应用壳 `100dvh`、hero `100svh`，lvh 不用）；输入框 <16px 自动放大（16px 最小，不用 maximum-scale=1）；点击延迟（`touch-action: manipulation`；按压反馈用 `:active`/pointerdown 非 click；100–160ms ease-out）；下拉刷新劫持（根 `overscroll-behavior:none`，内部 `contain`，不用 touchmove preventDefault）；刘海安全区（`viewport-fit=cover` + `env(safe-area-inset-*)`，固定 header/bottom bar/toast/sheet 需要）；长按选中按钮文字（控件 `user-select:none`，内容不可禁）；轮播滚动方向（`touch-action: pan-y`；自定义拖动 none；原生滚动优先 scroll-snap）；状态栏颜色（按 `prefers-color-scheme` 分 theme-color、`color-scheme`）；Chrome 对真机不同（真机测试，旧手机/键盘/横屏/PWA）；Never 列表。
18. **pick-ui-library**：策划好的库清单（UI 原语 base-ui、命令菜单 cmdk、toast Sonner、drawer Base UI Drawer、OTP input-otp、GUI Leva；动效 motion、数字 NumberFlow、文字 torph、3D Cobe、OG Satori、shiki；图表 Liveline/recharts；拖拽 dnd kit、虚拟化 Virtuoso；状态 zustand、clsx/cva、next-themes）；原则：按任务而非用户点名的库匹配；先看现有依赖；给一个推荐并说明一句话用途，不列菜单；不在清单就明说离开清单；常见错配（手写 toast/用 modal 库做 toast、div 下拉无焦点、重渲染数字动画、直接渲染 1000+ 行、useState 网状 props、三元 className）。
19. **prototype**：为一段 UI 描述建多个真正不同方向（默认 3、最多 5），置于可视 picker 中实时切换并推广选中的；规则：探索时不动生产代码；变体沿命名轴（布局/密度/性格/动效/交互模型）发散而非只换强调色/文案；每个变体完整可用、真实产品级文案/数据，无 lorem/死按钮；picker 是 chrome 不是参赛者（固定外观、切换即时无动画——100+/session）；先 recon 栈/token/性格/上下文；每个变体说明“何时是正确选择/代价”，不预选偏好；选定后集成到生产、按项目惯例/token、删除原型面；`riff` 围绕方向再发散，`keep` 提升。
20. **remove-animations**：只做减法（删/减动画或清孤儿代码，不新增不调 easing/弹簧；保留下来的坏动画交给 improve-animations）；树门：键盘触发→删；100+/天→删；功能数据（图表/表格/数字/仪表盘）→删除非显示真实值变化；无法命名目的且非罕见首次→删；tens/day→减到近乎不可察；超预算或 fade 可替代 slide/scale→减；否则留。减表格：hover scale/lift/shadow→仅颜色/透明 ≤150ms；高频 surface slide/scale 入场→仅 opacity 150ms；>300ms UI→200–250ms 同曲线；stagger >80ms/项或 >300ms 总→30ms/项或整组淡入；常驻无限循环（脉冲/微光/发光/旋转非 loading）→跑一次或删掉留静态。扫：键盘/高频（命令面板/菜单/弹窗、tab/segmented/侧栏、路由转场、列表行 hover transform）、装饰（每节滚动淡入、非主操作卡片 hover scale/lift、无限循环、每日加载列表 stagger）、功能数据（图表每次 mount 重绘、数字加载时 count-up、表格行数据加载入场）、过度工程（<300ms 操作的 spinner/骨架 shimmer 闪烁、`transition: all`）。删除危险：隐藏初始态（opacity 0 动画删了元素永久不可见）；依赖动画结束的代码（onAnimationEnd/transitionend/onExitComplete/setTimeout 需同步删）；延迟卸载的退出动画；layout 动画掩盖的布局跳动（删后暴露 Jump 则保留并列问题）；焦点定时后移；测试等待动画类/时长；清理孤儿 keyframes/包装/import/配置，依赖无人用则提议删。
21. **review-animations**：默认 flag、批准是挣来的；10 条不可协商标准：① 动效有正当理由（空间一致/状态指示/反馈/解释/防突兀；高频“酷”是 block）；② 频次适配（键盘/100+/天不动；tens/day 减；偶发标准；罕见可 delight）；③ 响应式 easing（进出 ease-out 或强自定义；UI 上 ease-in 是 block；内置太弱；Sonner 风格 toast 400ms ease 例外）；④ 亚 300ms UI（modal/drawer/sheet/toast 例外；超出需理由）；⑤ origin 与物理正确（popover/dropdown/tooltip 从 trigger，不从中心；绝不 scale(0)，用 0.9–0.97+opacity；modal 居中豁免）；⑥ 可中断（快速触发/手势驱动用 transition 或可重定向弹簧，非重启 keyframes）；⑦ GPU-only 属性（transform/opacity；clip-path 与 measured height 文档例外；width/height/margin/padding/top/left 或 Motion 旧版 shorthand 是性能问题）；⑧ 无障碍（reduced-motion 更温和非零，保留 opacity/color 去掉移动；hover 门控）；⑨ 非对称进出（刻意动作慢、系统响应快；对称计时是 finding）；⑩ 内聚力（与组件/产品个性一致；不确定时常最佳是删除）。激进升级触发清单（transition all、scale(0)/纯 fade 无 transform、ease-in、键盘/命令面板动画、>300ms 无理由、弹层 origin center、快速触发 keyframes、布局属性动画、旧版 Motion shorthand/布局动画、CSS 变量驱动子 transform、缺 reduced-motion、无门控 hover、对称 hold 时序、全同时入场缺 stagger）；补救层级（删→减→修 easing→修 origin/物理→可中断→GPU→非对称→抛光→无障碍与内聚）；输出 Before/After/Why 表 + 分级裁决 + Block/Approve 判定（任何破坏手感/键盘高频动画/UI ease-in/scale(0)/易修非 GPU 动画）。
22. **write-swift**：现代 Swift 最佳实践（值类型建模、Swift 6 数据竞争安全与并发 `@concurrent`/main-actor 默认/actor/task group、协议与泛型 some vs any、API 设计、性能与 ARC、Swift Testing、宏与新语言特性）。**与 OneFrame 无关**（Android/Kotlin），仅保留为知识库；若未来出 iOS 版可复用其架构/安全/并发原则。

**特别提炼：适用于 Android Compose 的 Emil 动效原则（汇总）**
- **频次与克制**：100+/天（播放/暂停、进度拖动、开关、tab/分段切换、返回、列表滚动）无动画或 <150ms 几乎不可察；键盘/实体键触发绝不动；偶发（弹层、对话框、页面转场、Snackbar）标准动画；罕见（首启、导入完成、播完庆祝）可用 delight。动画必须能说出目的：反馈/空间一致/状态指示/防突兀/解释/delight（仅罕见）。
- **缓动**：进入/退出强 ease-out `CubicBezierEasing(0.23f,1f,0.32f,1f)`；屏上移动/变形 ease-in-out `(0.77,0,0.175,1)`；hover/颜色用 ease 或 Material 状态层；持续进度/旋转 linear；绝不用 ease-in。自定义曲线沿用现有 `design-system.md` 已记录的 `CubicBezierEasing(0.23,1,0.32,1)`，抽成 `Motion.kt` token。
- **时长**：按压反馈 100–160ms；tooltip/小 popover 125–200ms；下拉/选择 150–250ms；弹层/抽屉 200–500ms（ModalBottomSheet 遵循系统）；UI 常规 <300ms；退出 140–200ms 快于进入 180–220ms；HUD 显示 1.1s、自动隐藏 3.5s 保持不变。转圈快一点、延迟 180ms 出现避免闪烁。
- **弹簧**：默认临界阻尼无回弹（dampingRatio 1.0 / Compose `Spring.DampingRatioNoBouncy`，stiffness 中等，response ~0.3–0.4s）；只有手势带速度（拖动松手、抽屉/弹层 snap、卡片甩出）才 dampingRatio ~0.8 轻回弹；禁止菜单/淡入出现弹跳。Compose 对应 `spring(dampingRatio, stiffness)`、`Animatable.animateTo`、`animate*AsState`；保留 `ModalBottomSheet` 原生手势与弹簧。
- **中断与速度连续**：所有手势/动画可中断；新动画从当前呈现值出发，不从逻辑目标值（Compose `Animatable` 当前值、`animateTo` 自动重定向）；动画状态在事件发生时切换而非动画结束时；不加 `isAnimating` 守卫挡输入；快速连点结果等于最后一次点击状态；连续触发用可重定向动画非一次性 keyframes。
- **手势跟踪与释放**：按下即 1:1 跟踪无缓动，尊重抓取偏移；只直接更新手势状态（避免每帧触发整页重组，用 `graphicsLayer`/`Animatable`/`drawBehind` 等）；越界用橡皮筋阻尼而非硬停；释放时用“距离 OR 速度/动量投影”决定提交或回弹，并把释放速度交给弹簧（Compose `VelocityTracker`/`DraggableState`/`AnchoredDraggable`/`ModalBottomSheet` 自带速度）；回弹快；多指保护；`pointercancel`/系统手势打断时恢复/回滚；轴锁定与 touchSlop 已有，补 hysteresis 与取消回拖。
- **按压反馈与触觉**：按下立刻反馈（不抬手才亮），scale 0.94–0.98 100–160ms 或 Material 状态层，抬起提交；按下可拖出取消再拖回；Android 48dp 目标+8dp 间距，视觉小用热区扩展；触觉分级（selection/点击刻度、light 吸附/提交、medium 破坏/重物、success/error 通知），同帧视觉、每语义事件一次、绝不逐帧、视觉独立成立；项目自定义视觉而非纯 Material，ripple 与 scale 二选一保持一致（现有 ripple 为主，可按 Apple/Emil 原则在图标按钮/主播放键加 scale 微反馈）。
- **无障碍与减少动态**：Compose 动画遵循系统 animator scale（`MotionDurationScale`）；系统设 0 时保留 opacity/颜色/状态变化，去掉位移/弹簧/过冲；`LocalMotionDurationScale` 检查；动态效果不依赖动画结束才改变状态或移动焦点；文字缩放 sp 下不硬编码高度/固定卡片高度；真实内容与最坏数据。
- **布局偏移与最坏数据**：所有缩略图/封面固定宽高比占位、文字数字 tabular、按钮加载态宽度不跳、错误文本不推按钮、弹层/横幅出现不被遮挡、列表 key 稳定不重排跳动；用长文件名/Emoji/RTL/1 和 0 条/1000+ 条测试。
- **性能**：动画只改 transform/opacity/颜色（`graphicsLayer`）；避免动画 width/height/margin（进度条填充可例外/或 scaleX）；避免 Android elevation 阴影逐帧动画（预渲染或改透明度）；避免每帧重组（不在组合作用域读动画值，用 lambda 修饰符）；Lazy 稳定 key；120Hz 真机验证 8ms 帧预算；测试慢设备与 Release 构建。
- **动效词汇**：给设计/需求统一术语（Fade/Slide/Scale/Pop/Reveal、Stagger、Orchestration、Crossfade、Shared element transition、Layout animation、Morph、Origin-aware、Rubber-banding、Spring、Easing 等），对应 Compose API 名称记录在设计规范。
- **清理与减法**：删除键盘触发/高频/功能数据/无目的循环动画与孤儿依赖；stagger 30–80ms 仅偶发列表且总 <300ms；每次改动后慢放/逐帧回看，次日再审视，问“第 50 次使用会嫌烦吗”。

---

### 7. 用户交互术语清单（13 大类）确认

> 口径说明：13 大类原始条目按行计 123 条，拆分 §11（AI 交互设计）等含多子概念的行后共 130 个概念（详见 `audits/round2-interaction-audit.md` §B）。

**位置**：`/Users/liyifan/Projects/oneframe-player/docs/interaction-design.md`。
- 已覆盖 **13 大类、123 条交互概念**（原清单“约 100 个概念”无遗漏，且更细）：1 操作手感与交互精度（16）；2 响应速度与动效（14）；3 状态管理与体验连续性（10）；4 软件架构与可靠性（12）；5 人机交互与认知（14）；6 信息架构与导航（8）；7 视觉感知与注意力（11）；8 人体工学（6）；9 视觉工艺与字体排版（13）；10 无障碍与包容性设计（6）；11 AI 交互设计（1，全部标为当前不适用并说明理由）；12 容错与反馈设计（6）；13 设计系统与行为伦理（6）。另第 14 节列出 10 条建议补充概念（预测性返回、音频焦点/耳机拔出、MediaSession、TalkBack 进度语义、大字号分屏回归、高对比度/强制颜色、触觉分级、统一 Motion.kt、长按倍速与拖动冲突、空态/首启/零结果救援）。
- 状态分布：✅ 已落地 82 项、🧪 已落地待自动化验证 15 项、⬜ 后续可做 9 项（滞回机制、指针取消、弹簧动画、共享元素转场、漫游索引、命令面板、分面导航、超椭圆圆角、OKLCH 色空间；另部分 🧪）、— 不适用 17 项。确认：术语表本身无缺口；本轮优化项应聚焦 ⬜/🧪 与第 14 节补充概念，以及从新来源新增的深化项。

---

### 8. 用户明确的风格方向

- **原文要点**：`shadcn/ui style, neutral zinc palette, rounded-lg cards, subtle borders, clean accessible components`；**极度讨厌蓝色**；**希望多主题放进 App 体验后筛选**。
- **与现状对照**：项目已有 8 套浅深主题（默认锌白石墨 zinc_light；另含锌夜石墨、宣纸朱砂、墨夜鎏金、松烟柿渋、月白竹青、藕粉梅子、夜莓酒红），全部禁用 blue/sky/cyan/teal；卡片 12dp 圆角（接近 shadcn `rounded-lg` 的 8/10/12dp 阶梯）与 1dp `borderSubtle` 发丝边已落地；Material3 负责结构与原生控件语义，shadcn/ui 作为表面语言。`docs/design-system.md` 已有 `forbidden_hues` 与配色规则。
- **差距与机会**：① shadcn/ui 的“组件源码归项目、可访问原语、CSS 变量主题”思想可进一步落到 **三层 token 与组件状态矩阵**；② Zinc 中性色阶需要真正的 primitive 色阶（50–950）而非零散语义色；③ 多套主题不能只靠“加主题”，用户需要在 App 内**真实页面试用、对比、评分、隐藏/保留**，最终收敛默认主题与保留集合；④ 蓝色禁令除测试断言外可扩展为对任何 hex/资源的相位扫描与 CI 门禁；⑤ 避免把 Web shadcn 的 `shadow-sm`/大圆角/密集 hover 直接照搬（项目定位为无装饰阴影、发丝描边、触屏优先）。

---

---

## 第 9 节 · 第二轮独立审核补遗（校正、缺失原则与补入条目）

> 说明：以下 A/B/C 为 Round 2 审核记录；其中涉及 qiaomu 文件数/命名、animations 分类、ui-ux-pro-max 数据规模等已直接落实到第一部分正文；历史版本基线记录以本文件 §0 为准。

### A 遗漏/错误清单（逐条）

- **A1 版本基线过时（历史记录：Round 2 时点为 v0.3.1，现基线 v0.3.2）**：`round1-sources.md` 第 4 行与第 337 行仍写 **v0.3.0**。仓库实际 `app/build.gradle.kts` 为 `versionCode = 5 / versionName = "0.3.1"`，提交 `db96a27` 已修复浅色主题下视频主播放键图标、音频页顶栏/步长/进度条/工具键、视频遮罩控件与弹层滑杆对比度（`docs/release.md:54`、`docs/feature-ledger.md`）。基线应改为 **v0.3.1**，并把“浅色播放器已修”写入基线避免重复派工。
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

### B 缺失原则补充（逐条，含来源）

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

### C 建议补入总览的新条目（直接可合并进最终文档）

- **C1 基线行（历史记录：Round 2 时点，现由 §0 的 v0.3.2 状态取代）**：`项目当前基线（用于避免重复）：v0.3.1（commit e978ca5/ac54be6），Kotlin + Jetpack Compose Material3 + Media3 + Room；8 套非蓝浅深主题；已落地 shadcn/ui 式圆角卡片与 1dp 发丝描边；v0.3.1 已修复浅色主题下播放器主播放键、音频页控件、进度条与弹层滑杆对比度并在模拟器验证；docs/design-system.md 为 stage:draft v2.0（YAML + omitted + 五段正文 + 冲突取舍顺序 + 禁忌 + 速查卡）；docs/interaction-design.md 已审计 13 大类 123 个交互概念（✅82/🧪15/⬜9/—17）；Compose 仪器测试 20 项已实现；.smyw/ 与 .tmp/ 已在 .gitignore；启动图标仍待从 7 方案中定稿（ic_launcher.xml 仍为旧蓝色占位）。`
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
