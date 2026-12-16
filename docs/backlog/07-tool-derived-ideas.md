# 07 · 由工具、技能与规范原则生发的优化更新项

> 基线：v0.3.2。来源于 qiaomu-ui-learn、logo-generator、nudge、DESIGN.md 1+7 模板、ui-ux-pro-max 及 6 个配套技能、taste-skill、impeccable、22 个 Emil 技能与 13 个 Web 工具映射。Round 1 176 条 + Round 2 去重修订与新增 R2S-001–035。

## 第二部分：由以上来源生发的 OneFrame 优化/更新项

> 说明：每条一行、一件事一条；括号内为依据来源；标注“深化/后续”的条目针对 v0.3.0 已有能力做进一步改进，不重复已有实现本身。共 176 条。

## A. 主题、色彩与视觉语言（001–024）

- [ ] 001 在设置页新增“主题体验台”：用真实首页/目录/播放器迷你截图逐套预览并记录 1–5 星偏好，体验后一键隐藏不想保留的主题（用户风格 + qiaomu: 审美测验/评分 + Emil: prototype）
- [ ] 002 把八套主题改为“先全部启用体验、再筛选保留”，提供“试用全部/只看已选/恢复全部主题”三个入口（用户风格 + qiaomu: 收藏夹 + impeccable: onboard）
- [ ] 003 为每套主题补一句“设计锚点/画面”与适用场景说明，选中时显示（DESIGN.md: 一句具体画面定调 + brand: brand voice）
- [ ] 004 将颜色 Token 重构为三层：primitive（zinc/暖灰/各主题色阶 50–950）→ semantic（现有 appColors）→ component（按钮/卡片/弹层/进度条专用）（design-system: token-architecture）
- [ ] 005 补齐组件级 Token（按钮背景/文字/描边、卡片填充/描边/圆角、输入/弹层、进度轨道/填充），禁止组件直接读 primitive（design-system: component-tokens + brand）
- [ ] 006 增加“跟随系统明暗”开关，把浅色/深色主题成对绑定并即时切换（DESIGN.md: omitted + impeccable: android）
- [ ] 007 用 OKLCH 生成/校验每个主题的感知均匀色阶，替代纯手工取色（qiaomu: 感知均匀性 + interaction-design: OKLCH 待办）
- [ ] 008 增加“高对比度模式/色彩校正”检查：确保描边、选中态、进度、图标在灰度与低视力下仍可辨（interaction-design 待办 + impeccable: android + nudge: 15 Accessibility）
- [ ] 009 为所有主题补全 success 语义色及容器色，并纳入 `PaletteContrastTest` 18 组配对矩阵（design-system: component tokens + nudge: 3 Color）
- [ ] 010 审计深色主题的 `borderSubtle`/outline/禁用态对比度，防止深色下边框消失（ui-ux-pro-max: pro-rules Light/Dark + qiaomu: material-design accessibility）
- [ ] 011 把“强调色占屏 ≤3%/一屏最多 6 处”落成截图或静态扫描规则（taste-skill: Colour + DESIGN.md 1.3）
- [ ] 012 把“禁止蓝色系”从文档常量升级为扫描所有 Kotlin/XML 色值的单测（HSL/OKLCH 相位 180–260 拒绝）（DESIGN.md forbidden_hues + Emil: learn-taste“检查胜过一句话”）
- [ ] 013 把“禁止裸 hex/硬编码颜色”做成 lint/单测门禁，只允许 `ui/theme/Color.kt` 定义色值（design-system: validate-tokens + impeccable: audit.native theming）
- [ ] 014 为八套主题定“气质关键词 + 禁止项”（如宣纸朱砂禁霓虹、锌白石墨禁装饰阴影），写入设计规范（qiaomu: swiss/minimalism + brand: visual identity）
- [ ] 015 设计规范增加“冲突取舍顺序”的具体判定示例（如可读性 vs 品牌色如何裁决）（DESIGN.md: 冲突取舍顺序 + nudge: 8 Order）
- [ ] 016 将 `docs/design-system.md` 的 YAML 头补成完整机器可读参数（主题列表、圆角、间距、运动 token、组件参数、omitted 清空或更新）（DESIGN.md: YAML + omitted + design-system: DTCG）
- [ ] 017 新建 `ui/theme/Motion.kt` 收敛所有时长/曲线/弹簧 token 并全项目引用，禁止散落魔法数（interaction-design 待办 + design-system: token 集中 + Emil: animate 扩展 token）
- [ ] 018 圆角严格执行“外圆角 = 内圆角 + padding”的同心规则，修正嵌套卡片/弹层内控件圆角（nudge: 7 Precision + interaction-design 同心圆角）
- [ ] 019 评估超椭圆圆角（squircle）用于卡片/图标背景，并保留标准圆角作为回退（interaction-design 待办 + qiaomu: 4 liquid-glass 同心几何）
- [ ] 020 把卡片 12dp 圆角、1dp 发丝描边、无装饰阴影写为组件唯一外观，禁止局部加阴影/渐变/模糊（DESIGN.md 1.3 + impeccable: craft-floor Refuse）
- [ ] 021 清理所有“卡片套卡片”与“带圆角的单侧竖线装饰”，改为分组间距/完整边框/前导图标（DESIGN.md 禁忌 + impeccable: craft-floor）
- [ ] 022 禁止使用胶囊形滥用：按 Badge（计数/状态）、Chip（可选/可删）、Tag（只读元数据）语义统一现有角标与筛选控件（qiaomu: badge-chip-pill + DESIGN.md 禁忌）
- [ ] 023 设置页主题卡预览从“色块”升级为“真实组件缩略”（卡片+按钮+进度条+发丝边），并标注浅色/深色（用户风格 + design-system: states-and-variants）
- [ ] 024 为八套主题各产出一张真实页面截图归档，作为设计评审与回归基线（impeccable: polish 取证 + Playwright 映射：截图归档）

## B. Logo、品牌与图标（025–038）

- [ ] 025 从 7 个图标方案中定稿 1 个（A 编号 + B 配色 + C 外形），同步更新设计规范 omitted 清单（logo-generator: Phase 3 + DESIGN.md: omitted）
- [ ] 026 为定稿图标生成 Android 自适应图标：108dp 安全区前景层、背景层、单色主题层（Monochrome）与圆形/圆角方/超椭圆裁切验证（logo-generator + design-system: 8 素材 + impeccable: android）
- [ ] 027 为 16/24/32px 提供简化版图标（若选 04 胶片/05 取景框/07 一·口），并在 `mipmap` 落地全密度资源（logo-generator: scalability + break-ui: 小尺寸）
- [ ] 028 用定稿图标与 Android 12+ SplashScreen API 替换旧占位 `ic_launcher.xml`，窗口底色跟随默认主题（logo-generator Phase 5 + impeccable: android + DESIGN.md omitted）
- [ ] 029 用 logo-generator 的“纸本编辑/磨砂穹顶/UI 容器/瑞士扁平”背景产出一组商店与发布展示图（logo-generator: Phase 4 背景风格 + banner-design）
- [ ] 030 编写一页品牌使用规范：Logo 最小尺寸、安全留白、单色/反白、禁止改色/拉伸、禁用蓝色、品牌语气（brand: logo-usage-rules + logo-generator: 设计原则）
- [ ] 031 统一全 App 图标为 Material Rounded 单一风格与尺寸 token（16/20/24/32dp），禁止混用线性/填充（nudge: 13 Visuals + ui-ux-pro-max: pro-rules 图标纪律）
- [ ] 032 为图标按钮补齐无障碍名称与状态（selected/pressed/expanded），装饰图标从语义树移除（ui-ux-pro-max: pro-rules Contextual Semantics + impeccable: audit.native）
- [ ] 033 全面禁止 emoji 充当图标，修正任何文本 emoji 装饰并加静态检查（DESIGN.md 禁忌 + ui-ux-pro-max: no-emoji-icons）
- [ ] 034 校正播放三角、返回箭头、更多三点在圆形/按钮内的光学居中与视觉重量（nudge: 7 Precision）
- [ ] 035 把播放三角几何统一到应用图标/播放器主键/列表播放项，形成品牌签名符号（nudge: 14 Universal 一个签名时刻 + logo-generator: 07/01）
- [ ] 036 绘制/统一空态与错误态插画体系（单色线稿、≤1 个主形、44% 留白）并标为装饰语义（qiaomu: empty-state + line-art + logo-generator: 8 原则）
- [ ] 037 用 nudge 三问评审最终图标：16px 是否清楚、单色主题层是否成立、是否与同类播放器混淆（nudge: 14 Universal + logo-generator: 检查表）
- [ ] 038 为 App 内品牌标识（设置页/关于页）制定出现规则：只用定稿图标+字标，不出现第二个强调色（brand: consistency-checklist + DESIGN.md 1.3）

## C. 排版与文案（039–052）

- [ ] 039 每屏字号层级压到 ≤3 档：页面标题/区块标题/正文与标签，删除多余字号（nudge: 1 Typography）
- [ ] 040 增加标题平衡换行与孤字抑制（按宽度自动调整换行，避免末行单字）（interaction-design 待办 + ui-ux-pro-max: heading-line-balance）
- [ ] 041 长文件名/目录名/标题：列表尾部省略 + 详情可看全称；路径使用中间省略保留首尾（break-ui: truncate/wrap/clamp 规则）
- [ ] 042 全 App 可比较数字（时间、时长、进度、计数、倍速、音量、文件大小）强制 `tabular()` 防跳动（fix-layout-shift: Jitter + 已有规则深化）
- [ ] 043 大字号按尺寸调整 tracking/line-height（大标题负字距、正文 0、小字微正）并写入 `Type.kt` token（apple-design: 15 Typography）
- [ ] 044 检查非拉丁长文本（中文/Emoji/越南语/泰语）在紧行高与裁切容器下不被切顶切底（break-ui: 失败签名 + harden: i18n）
- [ ] 045 文案术语表统一（导入文件夹/媒体库/继续播放/最近播放/播放列表/倍速/定时停止），禁止同义词混用（impeccable: clarify 术语表 + nudge: 14 Universal）
- [ ] 046 按钮文案统一“动词+对象”（如“导入文件夹”“移除文件夹”“立即更新”），不用“确定/取消/是/否”（impeccable: clarify + nudge: 4 Communication）
- [ ] 047 危险操作文案命名对象与后果（“从媒体库移除 · 不会删除原文件”），确认按钮同文（impeccable: clarify + nudge: 16 Responsibility）
- [ ] 048 空态文案区分首次使用/筛选无结果/权限拒绝/加载失败，各类说明现状+唯一下一步（impeccable: clarify + onboard + qiaomu: empty-state）
- [ ] 049 加载文案写明正在做什么（“正在扫描文件夹”“正在导入 3 个文件夹”“正在检查更新”）（impeccable: clarify Loading states）
- [ ] 050 错误文案三段化：什么失败 + 为什么（已知时）+ 如何恢复/去哪重试（impeccable: clarify Errors + ui-ux-pro-max: error-clarity）
- [ ] 051 设置项副标题解释“为什么/影响什么”，不重复标题；帮助文本回答隐含问题（nudge: 4 Communication + impeccable: clarify）
- [ ] 052 全站文案做一次“朗读检查”：删除冗余标题/引言/重复确认，常规成功反馈保持简短（taste-skill: copy-lint 思路 + impeccable: clarify）

## D. 布局、适配与平台一致性（053–068）

- [ ] 053 接入 Material3 WindowSizeClass：compact/medium/expanded 驱动导航与分栏（impeccable: android + adapt.native）
- [ ] 054 平板/大屏首页与目录采用主-从分栏（左列表/右内容），播放器横屏左侧封面信息右侧控制（adapt.native + DESIGN.md omitted 平板分栏）
- [ ] 055 折叠屏按 posture/铰链适配：折叠/展开/桌面姿态布局与相机/控制区避让（adapt.native + impeccable: audit.native Adaptivity）
- [ ] 056 横屏手机底部弹层改为限宽/双栏布局，避免拉伸过宽（feature-ledger 待办 + adapt.native）
- [ ] 057 所有页面做一次 edge-to-edge 与 WindowInsets 审计（状态栏/导航栏/刘海/IME/分屏）（impeccable: android + ui-ux-pro-max: pro-rules）
- [ ] 058 启用并验证 Android Predictive Back（`enableOnBackInvokedCallback`），返回手势先预览上一屏（interaction-design 待办 + impeccable: android）
- [ ] 059 修复/验证所有页面系统 Back 行为：不拦截、不重置导航栈、不意外退出（ui-ux-pro-max: back-behavior + impeccable: android）
- [ ] 060 320dp 小屏、平板、横屏、分屏四矩阵回归：无横向溢出、无碰撞、无按钮被挤出（taste-skill: 320 检查 + break-ui）
- [ ] 061 固定高度卡片与列表项在字体 1.3x/2x、显示大小最大时改为可伸缩或自适应高度（ui-ux-pro-max: pro-rules dynamic type + break-ui）
- [ ] 062 所有滚动列表底部预留安全留白，内容不被底部操作栏/系统手势条遮挡（ui-ux-pro-max: pro-rules scroll & fixed） 
- [ ] 063 设置页主题网格在横屏/平板自动切为 4×2 或更多列，卡片不拉伸变形（qiaomu: Grids + adapt.native）
- [ ] 064 目录切换视图/目录时保持滚动位置（已有）并补齐“回到顶部”快捷入口（Emil: apple-design 效率 + 用户高频路径）
- [ ] 065 检查全部触控目标 ≥48dp（芯片 ≥44dp）、相邻 ≥8dp，视觉小图标用热区扩展（impeccable: android + ui-ux-pro-max: touch-target）
- [ ] 066 平台控件优先：底部弹层/对话框/菜单/开关/滑块使用 Material3 原生语义，不模仿 iOS（impeccable: android slop test）
- [ ] 067 若未来加底部导航，限制 ≤5 项且图标+文字，大屏改 NavigationRail（ui-ux-pro-max: bottom-nav-limit + impeccable: android）
- [ ] 068 右侧/左侧手势区与系统边缘返回手势避让，不让播放器手势吞掉系统手势（ui-ux-pro-max: system-gestures + harden）

## E. 组件、交互与状态（069–100）

- [ ] 069 为 `ui/components` 每个组件建立状态矩阵与规格表：default/pressed/focus/disabled/loading/error/长文案/大字体/浅深主题（design-system: component-specs + states-and-variants）
- [ ] 070 分段控件/芯片选择器统一为 `ChoiceChip` 的滑动指示器或按压状态，并区分 ToggleGroup（模式切换）与 Tabs（内容切换）语义（qiaomu: segmented-control/toggle-group/tabs）
- [ ] 071 分段控件切换动画仅轻量指示器位移（≤240ms），内容面板即时切换或极短交叉淡入（taste-skill: tabs + Emil: animate-expo tab 不滑动）
- [ ] 072 优化 `ModalBottomSheet` 手势：内容区与拖拽区分离，按钮/滑杆/横向滚动子元素不误触发抽屉拖动（Emil: gestures data-swipe-ignore）
- [ ] 073 弹层关闭或取消时把焦点归还触发控件，并验证 TalkBack 焦点顺序（ui-ux-pro-max: dialog-focus + interaction-design 焦点归还）
- [ ] 074 弹层打开/关闭途中允许打断与反向抓起，不加“动画中禁用”守卫（Emil: interrupt-ui + Apple: §3）
- [ ] 075 弹层打开时背景不可点击/不可滚动；关闭开始时立即释放触摸（Emil: interrupt-ui 遮罩 pointer-events）
- [ ] 076 弹层内状态切换（如倍速/音量）用同族计时与交叉淡入，禁止父级+子级双层入场（Emil: choreograph 规则 1）
- [ ] 077 弹层高度变化按距离缩放过渡时长（clamp），小尺寸变化不闪烁（Emil: choreograph Step 4）
- [ ] 078 底部弹层增加拖拽把手区域语义与“可下滑关闭”提示，TalkBack 可执行关闭动作（qiaomu: dialog-drawer-sheet + ui-ux-pro-max: modal-escape）
- [ ] 079 把瞬时反馈统一成一套体系：HUD（手势/播放态）/Snackbar（结果+可选 Undo）/弹层（设置）/AlertDialog（破坏确认）（DESIGN.md 反馈梯度 + qiaomu: toast/dialog-drawer-sheet）
- [ ] 080 Snackbar 支持“撤销”动作（如移除文件夹/清空历史在安全范围内），自动消失 3–5s，悬停/触摸/无障碍焦点时暂停（ui-ux-pro-max: undo-support/toast-dismiss + qiaomu: toast + ask-sonner）
- [ ] 081 Snackbar 不抢焦点、用礼貌播报、定位避让 FAB/底部栏与安全区（ui-ux-pro-max: toast-accessibility + ask-sonner mobileOffset）
- [ ] 082 为所有可点控件提供按下即时反馈（不抬手才响应），按压视觉不改变布局边界（ui-ux-pro-max: pro-rules tap feedback + apple-design §1）
- [ ] 083 为主播放键/图标按钮增加轻微 scale 按压反馈（0.94–0.98，100–160ms ease-out），与 Material 状态层保持统一（Emil: emil-design-eng 按钮 + apple-design §1）
- [ ] 084 禁用态使用语义 `disabled` + 降低不透明度，视觉清晰且不响应点击；只读态与禁用态区分（ui-ux-pro-max: pro-rules + quick-reference read-only）
- [ ] 085 异步按钮保持宽度不跳动（文本切换加载态不挤压邻居），防重复提交（fix-layout-shift: Save→Saving + ui-ux-pro-max: loading-buttons）
- [ ] 086 构建统一 `Haptics` 封装：刻度/选择（TextHandleMove）、轻吸附（Light）、破坏/重物（Medium）、成功/失败（Success/Error）（animate-expo §8 + interaction-design 待办）
- [ ] 087 触觉与视觉同帧、每语义事件只发一次、绝不逐帧；无触觉设备视觉反馈仍完整（animate-expo §8 + apple-design §13）
- [ ] 088 进度条拖动保持 1:1 预览，松手带速度/磁吸，拖动中显示时间气泡（已有，补速度感知与边界橡皮筋）（Emil: gestures + apple-design §9）
- [ ] 089 进度条两端/音量/倍速磁吸加入轻微阻尼与触觉确认，避免硬吸附跳动（apple-design §9 + 已有磁吸深化）
- [ ] 090 进度条增加 TalkBack 自定义 `setProgress`/增大减小语义动作（interaction-design 待办 4）
- [ ] 091 明确长按倍速与横向拖动/纵向手势的优先级并在手势测试覆盖（interaction-design 待办 9）
- [ ] 092 系统中断（来电/边缘返回/多任务）时正确回滚或结束手势，恢复后下一次手势可用（interaction-design 待办 + harden: interrupted gestures）
- [ ] 093 手势多指保护：第二指落下不抢占首指拖动，首指继续或干净结束（Emil: gestures + harden）
- [ ] 094 单击/双击消歧延迟按实际需要最小化；无双击语义的控件不加延迟（apple-design §10 + nudge: 11 Efficiency）
- [ ] 095 为“移除文件夹/清空历史/批量移除”等破坏操作评估“按住确认”或明确后果确认，不用无差别频繁确认（apple-design Agency + Emil: gestures hold-to-delete）
- [ ] 096 设置项变化即预览、即时持久化；提供“恢复默认值”与单项重置（nudge: 16 Responsibility + ui-ux-pro-max: undo）
- [ ] 097 设置项显示当前值/默认值/影响范围（如倍速作用域、双击步长、长按倍速）并在改动后给轻量确认（nudge: 16 Responsibility + clarify）
- [ ] 098 定时停止增加“自定义时长/±5 分钟快捷调整”，截止前状态行持续可见（SleepTimerPolicy 深化 + nudge: 11 Efficiency）
- [ ] 099 播放完成弹层提供“下一集/重播/自动连播开关”，与自动连播设置同一数据源（feature-ledger + nudge: 12 Restraint）
- [ ] 100 长按倍速临时态显示明确胶囊与 HUD，松手恢复并避免误触进入（已有，深化：首次使用 coach mark 说明）（qiaomu: coach marks + ui-ux-pro-max: progressive-disclosure）

## F. 动效与性能（101–124）

- [ ] 101 建立动效频次门槛评审：播放/暂停、进度拖动、开关/芯片、返回、列表滚动等 100+/天操作不加动画或 <150ms 极轻（Emil: animate/emil-design-eng 频率表）
- [ ] 102 页面转场沿用 220ms 进入 / 140ms 退出强 ease-out，前进/后退方向与触发源一致（已有，检查所有路由与弹层统一）（DESIGN.md + apple-design §7 + ui-ux-pro-max: exit-faster-than-enter）
- [ ] 103 所有进入动画用强 ease-out 自定义曲线，禁止 ease-in 或系统默认弱曲线（Emil: animate + review-animations 标准 3）
- [ ] 104 所有弹层/卡片入场从 0.92–0.95 + opacity 开始，禁止 scale(0) 或纯淡入无位移（Emil: emil-design-eng + animate）
- [ ] 105 弹层从触发控件位置 origin 生长（origin-aware），居中对话框保持中心（Emil: emil-design-eng + apple-design §7）
- [ ] 106 手势释放/弹层 snap 用弹簧并继承释放速度，默认无回弹 damping 1.0，带惯性松手才 0.8（apple-design §4-6 + animate-expo）
- [ ] 107 拖动/甩动按“距离 OR 速度/动量投影”决定落点，不只看距离阈值（apple-design §6 + gestures）
- [ ] 108 拖动越过边界使用橡皮筋阻尼而非硬停（apple-design §9 + gestures track phase）
- [ ] 109 按住确认类操作：按住阶段 linear 2s 诚实进度，提前松开 200ms ease-out 回弹（Emil: gestures hold 不对称 + emil-design-eng）
- [ ] 110 减少动态效果：系统动画缩放为 0 时保留 opacity/颜色/状态变化，移除位移/弹簧/过冲/视差（apple-design §14 + DESIGN.md + android.md）
- [ ] 111 检查所有仅靠动画结束才提交状态/移动焦点的代码，改为事件触发（Emil: interrupt-ui + review-animations）
- [ ] 112 快速连点/打断测试：弹层开关、主题切换、播放控制、芯片切换连续触发后状态等于最后一次点击（Emil: interrupt-ui 清单）
- [ ] 113 删除所有无目的循环动画/脉冲/发光/装饰粒子，加载循环仅在 loading 时运行且离屏/隐藏暂停（Emil: remove-animations + ui-ux-pro-max: motion.csv）
- [ ] 114 列表入场若保留则仅偶发列表使用 30–80ms 非均匀 stagger、总 <300ms、不阻塞交互；高频列表无 stagger（Emil: choreograph + remove-animations）
- [ ] 115 禁止滚动驱动的逐节淡入、文字视差、scroll-jacking，页面内容默认可见（taste-skill: motion Never + Emil: remove-animations）
- [ ] 116 骨架屏与最终内容几何完全一致，快于 300ms 的操作不显示骨架/转圈（qiaomu: skeleton-spinner + remove-animations + fix-layout-shift）
- [ ] 117 骨架 shimmer 只保留一组同步循环，进入/退出时淡入淡出不突现（ui-ux-pro-max: motion.csv 15 + qiaomu: skeleton-spinner）
- [ ] 118 动画属性仅用 transform/opacity（`graphicsLayer`），避免 width/height/margin/padding/top/left 与阴影逐帧动画（Emil: animation-performance + animate-expo Android elevation）
- [ ] 119 Compose 动画值在绘制/布局 lambda 中读取，避免每帧重组；用 `derivedStateOf`/稳定 key/不可变状态（ui-ux-pro-max: jetpack-compose.csv + animation-performance React 类比）
- [ ] 120 120Hz 真机测量所有动效帧预算（8ms），慢速/逐帧回看并修复掉帧（animation-performance + Emil: emil-design-eng 调试）
- [ ] 121 布局偏移专项审计：缩略图固定宽高比占位、文字数字 tabular、按钮加载态不变宽、错误文案不推挤按钮、横幅不挤压内容（fix-layout-shift + break-ui）
- [ ] 122 弹层/抽屉/页面转场使用可中断 API（Animatable/AnimatedContent/ModalBottomSheet），禁止一次性 keyframes 用于动态 UI（Emil: animate + interrupt-ui）
- [ ] 123 给动画/动效术语建立项目词汇表并映射到 Compose API（Fade/Slide/Scale/Pop/Stagger/Crossfade/SharedElement/Origin-aware/Rubber-band/Spring）（Emil: animation-vocabulary + design-system: 文档）
- [ ] 124 每次动效改动后按“第 50 次使用会嫌烦吗”复核并记录移除项（Emil: remove-animations + choreograph）

## G. 无障碍、容错与真实数据（125–146）

- [ ] 125 为核心流程建立 TalkBack 手动回归清单：首页→导入→目录→播放器→设置（ui-ux-pro-max: pro-rules Accessibility + impeccable: audit.native）
- [ ] 126 给所有图标按钮补内容描述与状态描述；给缩略图提供“文件名+时长”语义或标为装饰（ui-ux-pro-max: alt-text/icon-context）
- [ ] 127 动态状态（导入结果、更新状态、进度、定时）用礼貌 live region 播报且不移动焦点（ui-ux-pro-max: contextual-live-badge-updates + qiaomu: toast）
- [ ] 128 确保所有状态不只靠颜色编码（选中/警告/错误/进度同时有文字/图标/形状）（nudge: 15 Accessibility + DESIGN.md 禁忌）
- [ ] 129 焦点环 2px、与背景 ≥3:1、不随主题消失，键盘/外接设备可完整操作（ui-ux-pro-max: focus-appearance + qiaomu: focus-ring）
- [ ] 130 支持外接键盘/方向键遍历列表、弹层、播放器控制并验证焦点顺序（interaction-design 待办 + ui-ux-pro-max: keyboard-nav）
- [ ] 131 建立“最坏数据”测试夹具：超长文件名、无空格路径、Emoji/CJK/阿拉伯语、0/1/1000+ 条、缺失元数据（Emil: break-ui 清单）
- [ ] 132 开发态增加“Demo / Worst case / Empty / One / 1,000 行”数据切换（仅 debug）（Emil: break-ui 3–4 阶段）
- [ ] 133 处理 0 条/1 条/大量边界：空态、单复数文案、列表虚拟化、计数格式本地化（Emil: break-ui + harden）
- [ ] 134 修复长内容布局：头像/图标不压缩、中间文字 `min-width:0`/弹性可缩、尾部操作不被挤出（Emil: break-ui 失败签名）
- [ ] 135 处理缺失可选字段（不显示孤破折号/空行）；缩略图失败回退占位图标（break-ui + harden）
- [ ] 136 所有错误路径给出恢复路径（重试/打开系统设置/更换格式/返回上一级/下一个媒体）（ui-ux-pro-max: error-recovery + nudge: 16 Responsibility）
- [ ] 137 导入部分成功/部分失败时列出逐项结果与重试入口（harden: error scenarios + impeccable: clarify）
- [ ] 138 权限申请前解释用途、在真实需要时请求；永久拒绝时解释原因与去设置路径（apple-design Responsibility + impeccable: android）
- [ ] 139 导入/更新下载防重复提交与取消入口，取消/中断后状态一致（harden: concurrent operations + interrupt-ui）
- [ ] 140 为缩略图缓存增加失效校验/时间戳或手动刷新入口（feature-ledger 待办 + harden: stale data）
- [ ] 141 RTL/Dir 镜像验证（返回箭头/布局/进度方向）与长翻译 30–40% 空间预留（interaction-design 待办 + harden: i18n）
- [ ] 142 日期/时间/数字按系统 Locale 格式化，避免硬编码单位与分隔符（harden: date/number formatting）
- [ ] 143 首次启动增加可跳过、可重看的轻引导（1–3 步：导入文件夹→继续观看→手势），不阻塞使用（impeccable: onboard + qiaomu: coach marks）
- [ ] 144 空态五要素：这里会出现什么、为什么有用、如何开始、视觉、情境帮助；首次与用户清空采用不同强度（impeccable: onboard 空态设计）
- [ ] 145 更新检查/下载/安装各态（检查中/有更新/等待 Wi-Fi/下载进度/就绪/失败）使用确定型进度与清晰原因（qiaomu: progress-indicators + clarify）
- [ ] 146 隐私与数据说明：明确本地优先、无账号、仅更新联网；设置页可见（apple-design Responsibility + brand: voice）

## H. 功能、信息架构与未来演进（147–160）

- [ ] 147 媒体库搜索（文件名/文件夹名）+ 最近搜索 + 无结果恢复动作（qiaomu: search-field/empty-state + ui-ux-pro-max: search-accessible）
- [ ] 148 目录页排序（名称自然序/添加时间/时长/最近播放）与筛选 Chips，可换行不截断（ui-ux-pro-max: chip-collection-reflow + qiaomu: filter-chips）
- [ ] 149 最近播放增加“清空历史”入口，使用 Undo Snackbar 而非硬确认（feature-ledger 待办 + ui-ux-pro-max: undo-support）
- [ ] 150 引入播放列表（自建/排序/循环/随机/自动连播开关），拖拽排序必须有上移/下移非拖动替代（feature-ledger + dnd-kit 可访问映射 + WCAG dragging-alternative）
- [ ] 151 字幕：外挂同名 srt/ass/vtt 自动发现、内嵌轨道切换、字号/描边/位置设置（feature-ledger 待办 + harden 长文本）
- [ ] 152 升级 MediaSessionService：锁屏/通知进度条/蓝牙与耳机控制（interaction-design 待办 + impeccable: android 平台一致）
- [ ] 153 音频焦点与耳机拔出处理：来电/拔出自动暂停并显示 HUD（interaction-design 待办）
- [ ] 154 首页 Hero 深化：继续观看优先 + “已看 N%”与剩余时间 + 片尾完成态“重新播放/下一集”（nudge: 5 Proportion + ContinueWatchingPolicy 深化）
- [ ] 155 导入页进度细化：扫描进度、文件夹数、已导入媒体数、可取消（feature-ledger 待办 + qiaomu: progress-indicators）
- [ ] 156 导入页/目录页长列表使用稳定 key 与虚拟化，缩略图按尺寸解码 + 内存/磁盘缓存（ui-ux-pro-max: jetpack-compose.csv + animation-performance）
- [ ] 157 目录页/媒体项长按快捷菜单：播放、加入播放列表、标记已播、移除（qiaomu: context-menu + impeccable: critique-rubric Alex）
- [ ] 158 列表多选批量操作模式（移除/标记/加入列表），选择计数与退出清晰（impeccable: Alex persona + ui-ux-pro-max: bulk actions）
- [ ] 159 为平板/折叠屏设计主从浏览与播放器分栏，不以拉伸手机布局敷衍（adapt.native + impeccable: audit.native Adaptivity）
- [ ] 160 为未来 AI 功能预留边界但不引入：若做推荐/整理，遵循人机回环/上下文显性/可调节自主性（interaction-design 第 11 类 + impeccable: Responsibility）

## I. 流程、文档与门禁（161–176）

- [ ] 161 把 `docs/design-system.md` 从 `stage: draft` 推进到 `verified`，补全 omitted 清单（图标、跟随系统、返回动画、平板分栏）（DESIGN.md: seed→draft→verified）
- [ ] 162 将“改视觉/布局/交互先改 DESIGN.md 再改代码”写成提交前检查与评审清单（DESIGN.md: 文档即事实源）
- [ ] 163 按 1+7 思路补专项子模板：动效规范、图标规范、组件状态规范、色卡（以 `@` 或文档内 linked modules 引用）（DESIGN.md: 1+7）
- [ ] 164 为“风格迁移”写保留/替换/禁止照搬清单（借鉴 shadcn/zinc/线稿等时的边界）（DESIGN.md: 双模式 + taste Never）
- [ ] 165 设计评审固定用 nudge 16 原则：每条发现标注原则编号，最多 5 事实 + 3 问题 + 1 个 10 分钟实验（nudge: How to work/reply）
- [ ] 166 每次大改后用 impeccable `critique-rubric` 给 Nielsen 10 项 0–4 分并列出下一分所需 finding（impeccable: critique-rubric）
- [ ] 167 用 `audit.native` 5 维 0–20 做一次基线审计并记录 P0–P3 问题清单（impeccable: audit.native）
- [ ] 168 用 `android.md` 的“slop test”和暗色/字体缩放 adb 流程纳入真机回归（impeccable: android 验证）
- [ ] 169 建立 Compose `@Preview` 矩阵：每个共享组件覆盖 8 主题/浅深/字体 1.3x/RTL/长文案/按压焦点禁用加载错误（Storybook 映射 + design-system: component-specs）
- [ ] 170 建立截图回归测试（Paparazzi/Roborazzi 或模拟器截图）覆盖首页/目录/导入/设置/播放器关键态（impeccable: polish + Playwright 映射）
- [ ] 171 建立最坏数据仪器测试/预览（长文件名、0/1/1000 条、emoji、缺失元数据）作为回归资产（break-ui: 保留 fixture）
- [ ] 172 建立动效自动门禁：扫描禁用的 `ease-in`、`scale(0)`、`transition` 等价物、图标/颜色硬编码、蓝色色相（Emil: review-animations 触发清单 + learn-taste: 检查胜过句子）
- [ ] 173 建立触控/对比度/语义静态检查（Lint 自定义规则或单测），失败即阻断合并（design-system: validate-tokens + shackles_constitution）
- [ ] 174 用 `learn-taste` 在每轮评审后把用户纠偏沉淀为 DESIGN.md 规则 + 日期/原话 + 可执行检查（Emil: learn-taste）
- [ ] 175 设计规范“速查卡”更新为：默认锌白石墨 · 强调色只给主操作/选中/进度/激活 · 浅深双主题 + 48dp + 发丝边 + 不出现蓝色（DESIGN.md 速查卡 + 用户风格）
- [ ] 176 将本轮来源与取舍写入功能账簿/架构文档的待办区，逐项排期并标注验证方式（GEB 文档闭环 + 项目 docs/）

---

> 条目统计：176 条（A 24 + B 14 + C 14 + D 16 + E 32 + F 24 + G 22 + H 14 + I 16）。

---

## 第二轮新增与修订（R2S）

#### D.2 新增条目（R2S-001...R2S-035）

- **R2S-001** （已完成：v0.3.2 交付已取代本历史记录）基线同步：将总览与最终文档基线统一为当前版本（原写 v0.3.1；现基线 v0.3.2）；把 v0.3.1 已修的浅色播放器/音频页/滑杆对比度列为“已验证基线”不重复派工；注明 `.smyw/`、`.tmp/` 已入 `.gitignore`（仓库现状 + docs/release.md + commit db96a27）
- **R2S-002** 旧启动图标蓝色清理：在图标定稿前把 `res/drawable/ic_launcher.xml` 的旧天蓝 `#FF4CC9F0` 占位替换为无蓝中性占位；把禁蓝相位扫描从 Kotlin/XML 扩到所有资源文件；与 012/028 交叉（当前 `ic_launcher.xml` + DESIGN.md forbidden_hues）
- **R2S-003** 引入 icon-design 流程：图标评审/新图标绘制按 Jaksenc/icon-design 执行：宿主 Material Rounded 优先、`stroke_width × use_size / viewBox_height` 有效描边、16px 1.25/24px 1.5 默认、0/45/90° 结构、透明切口 mask、小尺寸另画 Master、`icon_tool.py audit --use-size`；用于 025–036（`.tmp/icon-design-skill/skills/icon-design/SKILL.md` + references）
- **R2S-004** 图标光学质量验收：实心圆/方略缩、旋转图形重居中、深浅底 irradiation 校重、关键地标最小尺寸保留、文字并排同尺寸检查、Squint 模糊看整行质量；产出 16/24/32/48dp 光学质量记录（icon-design `optical-review.md`/`design-principles.md` + logo-generator 检查表）
- **R2S-005** 图标候选登记与清理：登记 `.tmp/icon-proposals`（4 旧方案）→ `.tmp/design-20261216/icons`（7 方案，用户待选）→ `.tmp/final`（adaptive 导出物，未接入）→ 旧提案 HTML；只保留 7 方案作为候选，防止误用旧方案/旧蓝色占位（仓库 `.tmp/` + `docs/design-system.md:20` omitted）
- **R2S-006** 品牌 Logo 规范落地：把 clear space=mark 高度、数字最小尺寸 120/24/32px、印刷 35/10mm、10 条绝对禁止、无渐变/透明/阴影、联名等高等重写进品牌规范与发布物料检查（brand `logo-usage-rules.md`）
- **R2S-007** 品牌 Voice/Tone 与审计制度：Voice 固定人格/Tone 随场景，3–5 特质 + voice chart + 场景表；一致性审计月/季/年计划；发布素材命名目录+manifest+审批登记（brand `voice-framework.md`/`consistency-checklist.md`/`asset-organization.md`/`approval-checklist.md`）
- **R2S-008** 组件规格补 Table/Error/ARIA：补 Table tokens 与行 hover、Error 四件套（red-500 边框、red/20% 焦点环、red-600 下方 helper、图标）与清除规则、ARIA `aria-disabled`/`aria-busy`+hidden 文本/`aria-invalid`+`aria-describedby`+`role=alert`；纳入 069/125–129（design-system `component-specs.md`/`component-tokens.md`/`states-and-variants.md`）
- **R2S-009** 组件变体局部 token 覆写：颜色/尺寸变体用组件局部自定义属性覆写而非散落分支；映射为 Compose `CompositionLocal`/语义 token；禁组件级硬编码；与 004/005/069 联动（design-system `states-and-variants.md`）
- **R2S-010** 设计 token 校验脚本化：将 `validate-tokens.cjs`/`html-token-validator.py` 思想落为项目测试/脚本：检查裸 hex、非法蓝相、魔法圆角/间距、未登记 token；并入 172/173 统一门禁但保持单一入口（design-system scripts）
- **R2S-011** Operate 产品 UI 规则写入设计系统：补 one family、固定 rem 标度、字号比 1.125–1.2、10 态语义词表、accent 仅 primary/current/state、第二中性层、骨架屏替代内容 spinner、空态教学、浮层逃出 overflow 祖先、动效 150–250ms、无编排式入场、Modal 最后手段、labels/buttons/data 禁 display 字体（impeccable `operate.md`）
- **R2S-012** 定义每套主题/主屏的 signature move：世界元素只借 type/palette/density + 一个具名 signature move，不借布局/导航/控件；每个主题/主屏写一句可施工的 signature move，避免“只换配色”（impeccable `mode-operate.md` + 用户多主题体验）
- **R2S-013** 建立设计发现 brief 模板：shape 规则（每轮 2–3 问、默认 1 轮、不问 CSS 值/审美选项、输出 7 段 brief 后停下确认）用于主题体验台/图标定稿/改版需求（impeccable `shape.md`）
- **R2S-014** 改版方向约束：先选颜色策略（Restrained/Committed/Full palette/Drenched），明暗由物理使用场景一句决定；避开已耗尽默认字体表；写 Direction contract 六段；保留产品真相不抛光旧视觉（impeccable `new-work.md`）
- **R2S-015** 拒绝项修法补全与证据新鲜度：有机轮廓须用 alpha matte/透明裁切资产而非几何遮罩；验证截图/golden 与当前 token/组件/资源同步；主题/变体双份截图（impeccable `craft-floor.md`/`audit.md`/`polish.md`）
- **R2S-016** 把 taste-skill 系统数字映射进设计规范：唯一 system、spacing 4/8/12/16/24/32/48/64/96/128、正文 16px+/行高 1.5–1.8/ink 7:1/muted 4.5:1、sentence case、label 13px@500、行宽 ≤62ch、最小 13px、无彩色高亮（taste-skill `system.md` + `SKILL.md`；与 039/043/069 对照）
- **R2S-017** 文案规则本地化与 lint：标题含名词/品类+对象、首屏硬事实、按钮动词+对象、禁问句标题/自造大写概念/填充词清单、假设标 `data-assumed`；把禁词/占位/未证实断言做成静态文案检查，与 045–052/172 合并（taste-skill `copy.md`/`copy-tells.md`）
- **R2S-018** 设计验收 Gate 机制：评审默认 3 轮、waiver 每条只对应一个 finding 且理由 ≥12 字符、WARN 不阻断但关键项（如首启/主题体验/空态）可升 FAIL、防绕过检查（kit-edited/checker-gaming）；映射到项目评审/CI 流程（taste-skill `gate.md`）
- **R2S-019** WCAG 2.2 补充检查项：focus-not-obscured、dragging-alternative、accessible-authentication、auto-rotation-controls、redundant-entry、consistent-help、contextual-live-badge-updates；多错误表单提交后聚焦 error summary；并入 125–130/173（ui-ux-pro-max `quick-reference.md`/`pro-rules.md`）
- **R2S-020** 查询与隐私流程约束：ui-ux-pro-max 只查本地数据，不把项目私有数据写入 query 或持久化输出；先检测技术栈不得假定；一次重试仍无匹配须明示默认建议；与 146 隐私说明一致（ui-ux-pro-max `SKILL.md`）
- **R2S-021** 借鉴 qiaomu 本地学习机制：测验/评分采用间隔重复参数（连对 2 次掌握、15% 复习、最近 4 题不重复）；本地 JSON 保存无 telemetry；远程缩略图按需加载；用于主题体验台评分/排序与本地持久化设计（qiaomu `README.md`/`learn-quiz.ts`/`settings.ts`/`NOTICE.md`）
- **R2S-022** logo-generator 工具链约束入验收：`svg_to_png.py` 需 `cairosvg`/默认 1024；`generate_showcase.py` 需 `GEMINI_API_KEY`、`GEMINI_API_BASE_URL`、默认 `gemini-3.1-flash-image-preview`；showcase 依赖 Tailwind CDN + React UMD + Google Fonts 仅展示页；`background_library.html` WebGL 不进 App；产出路径精确登记（logo-generator `SKILL.md`/scripts/assets）
- **R2S-023** 发布素材规格补齐：banner 安全区中央 70–80%、单 CTA 右下 ≥44px、最多 2 字体/正文 ≥16px/标题 ≥32px、文字对比 ≥4.5:1、广告文字 <20%、印刷 300DPI/CMYK/3–5mm 出血、文件名 `{style}-{WxH}` + 活动目录；社交图全尺寸表；导出后必须开图核验（banner-design `SKILL.md` + design `social-photos-design.md`/`icon-design.md`）
- **R2S-024** 图标 SVG 生产约束：viewBox 24/16、currentColor、`<title>`、无嵌入字体/位图、最少节点、round caps/joins、24 设计并 16/48 验证；仅用于自绘/品牌图标，不混入 Material Rounded 功能图标（design `references/icon-design.md` + 031）
- **R2S-025** 真机/Release 性能验证基线：判断手感/性能只在 release 构建 + 最慢支持设备；ProMotion/120Hz 确认高刷开关设置（RN/Expo 对应 `CADisableMinimumFrameDurationOnPhone`，Android 原生按现有 120Hz 真机项）；Expo Go/dev 构建不能作为依据（animate-expo `SKILL.md` + animation-performance + 120）
- **R2S-026** 网页端移动原生基线（若发布页/网页端出现）：viewport `interactive-widget=resizes-content`、`-webkit-text-size-adjust:100%`、`touch-action: manipulation`、`user-select:none` 仅控件、双 `theme-color`、hover 仅 fine pointer、Never Ship 清单（mobile-native `SKILL.md`）
- **R2S-027** 手势实现优先平台/库：底部弹层/抽屉优先 Compose `ModalBottomSheet`（Web 对应 Base UI Drawer；已有 Vaul 保留），仅无覆盖时手写；自定义手势补充 10px hysteresis/命中填充/拖离取消再拖回/并行识别失败者取消（gestures `SKILL.md` + apple-design §10）
- **R2S-028** 动效审计与减法流程：只读审计按 HIGH/MEDIUM/LOW leverage 排序、最多 4 条 missed、每项计划含精确文件/代码摘录/目标值/验证/手感检查；删除前排查隐藏初始态、依赖 animationend/transitionend 的代码、孤儿 keyframes/导入/配置；并入 172/174（improve-animations/remove-animations `SKILL.md`）
- **R2S-029** 评审输出模板与 learn-taste 泛化：nudge 固定输出 Summary / What's off / Questions / One thing to try / Working well + 原则编号 + 最多 5 事实 3 问题；learn-taste 规则按 Instance→Class→Universal 泛化、只记录用户表达过的规则、推断标 inferred 并确认、附日期与用户原话、长章节移 skill；细化 165/174（nudge `SKILL.md` + learn-taste `SKILL.md`）
- **R2S-030** 最坏数据回归资产化：Demo/Worst/Empty/One/1,000 rows 夹具保留为回归测试；修复后切回 Demo 回归；dev-only 开关底部居中灰轨白 pill、切换无动画、URL 持久；合并 131/132/171 执行（break-ui `SKILL.md` Phase 3/6）
- **R2S-031** Impeccable Critique 流程：原生只跑 Assessment A（不跑 detect）；web 必须 A/B 独立（否则标 DEGRADED）；finding 独立编号 + P0–P3 + heuristic + 位置 + 修法，低分启发式列出下一分所需 finding；从 PRODUCT.md 派生 1–2 项目 persona；细化 166/167（impeccable `critique.md`/`critique-rubric.md`）
- **R2S-032** 品牌排版规范对照 Type.kt：字重层级、行高 1.5/1.2、字距随字号、最大行宽 45–75ch、正文最小 16px/注释最小 12px；只补项目 `Type.kt` 缺失项，不另起第二套字体系统（brand `typography-specifications.md` + 043）
- **R2S-033** 图标审计门禁：对自绘/品牌 SVG 运行 `icon_tool.py audit --use-size` 并附 Light/Dark 并排截图证据；未通过不合并（Jaksenc/icon-design `tooling.md`/`review-loop.md`；与 R2S-003 配套）
- **R2S-034** qiaomu 页面/区块对照表：按 catalog 高相关分类（settings 205、audio-player 50、video-player 58、empty-state 34、error 53、dialog 125、segmented-control 55、command-palette 59、slider 55、filter-chips 50 等）建立 OneFrame 逐项对照表（已有/差距/不做），服务 147–158 功能排期（qiaomu `data/catalog.json`）
- **R2S-035** 设计系统 Slide 决策系统（低优先）：若产出发布复盘/设计评审演示，使用 15 strategies/25 layouts/25 copy formulas/25 charts 与 token 校验，不手写演示样式（design-system `SKILL.md` + `data/slide-*.csv`）

---
