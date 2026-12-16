# 一格 OneFrame · 输入资料、原则与全量优化路线图

## 当前实施进度（滚动更新）

> 更新时间：2026-12-16 · 当前版本：**v0.4.23**（`versionCode=30`）。以下为 v0.3.0–v0.4.18 已发布版本与主要已实现条目；**未完成条目仍以 `99-master-all-items.md` 为准**。

- `v0.3.0`：八套不含蓝色系的浅深主题（默认锌白石墨）、shadcn/ui 式圆角卡片与 1dp 发丝描边、首轮交互优化（磁吸、触觉、乐观更新、延迟加载、目录滚动记忆、48dp 面包屑热区、强 ease-out 转场）、设计系统与交互审计文档。
- `v0.3.1`：修复浅色主题下视频主播放键、音频页顶栏/步长/进度条/时间工具行、弹层滑杆对比度；模拟器实测视频与音频播放页。
- `v0.3.2`：修复主按钮加载态转圈对比度、HUD 音量/亮度进度条与媒体续播进度条浅色可见性；新增一级文字 ≥7:1 对比度测试断言。
- `v0.4.0`：手势即时单击与取消回滚、TalkBack 无障碍动作与语义、HUD 计时修复、导入页虚拟化；更新安全校验（HTTPS 白名单/签名证书 SHA-256/路径边界）、`allowBackup=false`、前台服务异常防护、PCM Float 增益、播放进度 5 秒节流。
- `v0.4.1`：跟随系统深浅、长按倍速 1.5x/2x/3x、自适应单色启动图标与通知小图标、浅色音频主播放键描边。
- `v0.4.2`：全局搜索（标题/文件名、防抖、视频/音频/未看完筛选、零结果救援）、目录排序与筛选、拔耳机自动暂停且通知停止保留进度。
- `v0.4.3`：嵌入音轨与字幕轨道选择、关于/隐私/开源许可页、设置 JSON 导出/导入备份。
- `v0.4.4`：视频画中画、亮度无障碍弹层、媒体收藏与收藏筛选（Room v1→v2 迁移）。
- `v0.4.5`：首页「我的收藏」轨道与清空最近播放、更新下载进度条与「忽略此版本」策略。
- `v0.4.6`：播放队列弹层与循环模式（关闭/列表循环/单曲循环）、播完自动下一集/回绕/单曲重播；GitHub Actions CI、Dependabot、SECURITY、ROADMAP、CONTRIBUTING、发布检查清单。
- `v0.4.7`：静态应用快捷方式（搜索/导入）、播放历史页与清空确认、睡眠定时 3 秒渐弱、弹层焦点与进度语义节流。
- `v0.4.8`：外挂字幕文件选择/加载/移除（srt/vtt/ssa/ass/ttml）与语言标签推断；媒体库播放进度与收藏 JSON 备份/恢复。
- `v0.4.9`：设置首选音轨/字幕语言（跟随默认/中文/英语/日语）、搜索历史持久化与结果收藏切换。
- `v0.4.10`：外挂字幕按媒体 URI 记忆并跨会话自动恢复；续播回退 0/3/5/10 秒设置；设置备份 v2 兼容 v1。
- `v0.4.11`：目录多选批量收藏（长按进入/全选/总时长/返回退出）与 A-B 循环片段（队列弹层内设置/清除）。
- `v0.4.12`：仅离线模式（停止检查/下载并取消排队）与无痕播放（不记录进度/最近播放，顶栏标识）；首页超长文件按职责拆分。
- `v0.4.13`：字幕大小（小/标准/大/超大）与背景（无/描边/半透明/实底）样式设置并实时应用。
- `v0.4.14`：MediaSessionService 系统媒体通知/锁屏控制（标题元数据、AudioBecomingNoisy 自动暂停）；播放历史统计摘要、筛选与收藏切换。
- `v0.4.15`：继续观看桌面小组件；音频均衡器（5 段预设、设备不支持安全降级）与音量弹层入口。
- `v0.4.16`：离开视频时自动进入画中画（可开关）、桌面小组件前后台刷新、PlayerSheets 按职责拆分为 7 个文件。
- `v0.4.17`：FolderScreen、SettingsScreen、ImportScreen 按职责拆分，单个文件均在 600 行以内。
- `v0.4.18`：PlayerScreen 拆分为 9 个职责文件（单文件均 ≤616 行）；目录多选批量从媒体库移除（确认弹窗、不删原始文件、清理缩略图缓存与外挂字幕关联、部分缺失提示）；新增媒体信息纯规则 MediaInfoPolicy 与测试。
- `v0.4.19`：播放队列弹层新增当前媒体信息区（文件名、类型、时长、大小、相对路径、播放进度）。
- `v0.4.20`：目录页当前文件夹内搜索（含子文件夹递归开关、结果计数与空态、多选与返回键适配）；我的收藏聚合页（位置分组、全部/视频/音频计数筛选、取消收藏）。
- `v0.4.21`：视频当前画面截图（PixelCopy、MediaStore/应用专属目录、命名与缩放纯规则）；批量移除 Snackbar 撤销恢复。
- `v0.4.22`：睡眠定时自定义 1–180 分钟（±5 分钟步进、持久化）；全局与目录搜索结果关键词高亮。
- `v0.4.23`：媒体标签体系第一阶段（Room v3 标签与关联表、TagPolicy 纯规则、设置页标签管理、目录多选三态批量打标签与标签内快速新建）。

### 尚未完成的重点方向（仍待后续版本推进）

- 在线字幕/字幕下载、完整播放列表与 M3U、按标签筛选浏览与标签合并。
- 蓝牙/耳机线控、通知进度条、DLNA/Chromecast/WebDAV/SMB 等外部媒体生态。
- 逐帧/慢放、录屏、音频波形、音频直通输出。
- 播放异常文件失效恢复、拼音搜索与跨文件夹高级搜索。
- 全量字符串资源化与多语言/RTL、动态字体大字号回归、高对比度与色弱校验、平板/折叠屏/Android TV 适配。
- 首页/播放器/搜索更多视觉打磨，AI 交互边界（本地优先、默认关闭）与社区/商业化治理仍在清单中。
- 完整 1580 条逐项清单见 `99-master-all-items.md`，本段仅列下一批优先方向。

> 当前基线：**v0.4.23**（`versionCode=30`，已发布到 GitHub Releases 并通过应用内自动更新链路分发；latest 指向 `v0.4.18`）。
> 本文档集合回答两件事：① 用户提供过哪些工具、技能、文章、清单与原则方向；② 接下来可以为 OneFrame 做的所有优化与更新（一件事一条，总计 **1580 条**：Round 1 的 1281 条 + Round 2 独立审核新增 268 条 + Round 3 终审补漏 31 条）。

## 已发布版本（第一时间可自动更新）

- `v0.3.0`：八套不含蓝色系的浅深主题（默认锌白石墨）、shadcn/ui 式圆角卡片与 1dp 发丝描边、首轮交互优化（磁吸、触觉、乐观更新、延迟加载、目录滚动记忆、48dp 面包屑热区、强 ease-out 转场）、设计系统与交互审计文档。release：<https://github.com/liyifan2004/oneframe-player/releases/tag/v0.3.0>
- `v0.3.1`：修复浅色主题下视频主播放键、音频页顶栏/步长/进度条/时间工具行、弹层滑杆的对比度；模拟器实测视频与音频播放页。release：<https://github.com/liyifan2004/oneframe-player/releases/tag/v0.3.1>
- `v0.3.2`：修复主按钮加载态转圈对比度、HUD 音量/亮度进度条与媒体续播进度条浅色可见性；新增一级文字 ≥7:1 对比度测试断言。release：<https://github.com/liyifan2004/oneframe-player/releases/tag/v0.3.2>
- 应用内检查更新读取 `releases/latest` 的 302 跳转，当前指向 `v0.3.2`，APK 资产名为 `app-release.apk`。

## 用户提供的输入与资料（详细原则见 `01-inputs-and-principles.md`）

1. **`qiaomu-ui-learn`（乔木 UI 学习）Obsidian 插件**：13,561 条真实设计索引（184 分类）、44 种风格图鉴、62 个 UI 词典条目、审美测验与复刻 Prompt；用于风格定位、组件命名与语义校准。
2. **`logo-generator` 技能**：5 阶段 Logo 工作流、8 条高端 Logo 原则、点阵/几何/线系统等范式、12 种展示背景；已产出 7 个 OneFrame 图标方向（01–07）与四配色/三外形/小尺寸核对页。
3. **X 文章《DESIGN.md 究竟该怎么写？》**：Google `design.md`、Vercel `design.md`、awesome-design-md 对比；1+7 模板、YAML 参数头、`omitted`、冲突取舍顺序、设计禁忌、速查卡、`seed→draft→verified`、还原/风格迁移双模式、文档即事实源。
4. **X 帖子列出的 17 个开源仓库**：4 个技能仓库已安装并研究——
   - `ui-ux-pro-max` 及其 6 个配套技能（ui-ux-pro-max、design、banner-design、ui-styling、brand、slides、design-system）；
   - `taste-skill`（design-taste-frontend 2.5.1，Web 落地页导向）；
   - `impeccable`（含 Android 原生参考、craft-floor、audit/critique 等 24 个命令）；
   - Emil Kowalski 的 22 个技能（animate、animate-expo、gestures、review-animations、improve-animations、remove-animations、interrupt-ui、animation-performance、apple-design、mobile-native、break-ui、learn-taste 等）。
   - 其余 13 个（Penpot、shadcn/ui、Tailwind CSS、Radix UI、Lucide、Motion、Magic UI、Floating UI、Sonner、dnd-kit、Recharts、Storybook、Playwright）是 Web 工具/组件库而非 Agent Skill，未安装为技能；已在 `01-inputs-and-principles.md` 中逐个说明其提供内容与 Android Compose 映射/局限。
5. **`nudge`（Shift Nudge 16 条设计原则）**：随 `nudge.zip` 提供并安装，用于视觉评审（Typography、Grids、Color、Communication、Proportion、Clarity、Precision、Order、Affordance、Motion、Efficiency、Restraint、Visuals、Universal、Accessibility、Responsibility）。
6. **用户提供的 13 类交互术语清单**（操作手感、响应速度与动效、状态管理、软件架构、人机交互与认知、信息架构、视觉感知、人体工学、视觉工艺与字体、无障碍、AI 交互、容错反馈、设计系统与行为伦理，共 123 个概念；拆分后 130 项）：已逐项给出状态判定与后续条目，见 `docs/interaction-design.md`、`03-interaction-ux.md`。
7. **用户明确的风格方向**：shadcn/ui style、neutral zinc palette、rounded-lg cards、subtle borders、clean accessible components；极度讨厌蓝色；希望多主题进入 App 实际体验后筛选保留。

## 文档地图

| 文件 | 内容 | 条目数 |
|---|---|---|
| `01-inputs-and-principles.md` | 所有输入资料/工具/技能/文章/仓库的能力、原则、局限与第二轮审核补遗 | 输入资料总览 |
| `02-product-features.md` | 媒体库、导入、播放、系统集成、页面功能等产品功能优化 | 304 |
| `03-interaction-ux.md` | 13 类交互概念逐项审计 + 手势/动效/状态/无障碍交互/微体验 | 246 + 41 = 287 |
| `04-visual-design-system.md` | 主题、颜色、图标品牌、排版、布局、组件状态视觉、设计系统治理 | 187 + 69 = 256 |
| `05-engineering-reliability.md` | Android 平台集成、播放可靠性、架构性能、更新发布、测试质量、隐私安全 | 181 + 21 = 202 |
| `06-ai-ethics-accessibility.md` | 无障碍、包容性、信息架构文案、容错反馈、AI 交互、行为伦理、研究治理 | 187 + 25 = 212 |
| `07-tool-derived-ideas.md` | 由上述工具、技能与规范原则直接生发的优化项（含第二轮去重修订） | 176 + 35 = 211 |
| `08-blind-spots-brainstorm.md` | 第二轮盲区头脑风暴 77 条 + 第三轮「榨干」终审新增 31 条（R3B） | 77 + 31 = 108 |
| `99-master-all-items.md` | 以上全部条目的扁平化逐条总清单（一件事一条，保留编号与依据） | **1580** |
| `audits/round2-*.md` | 第二轮 5 个独立审核子代理的事实核验、遗漏补充与去重建议原始记录（历史基线 v0.3.1，仅供追溯） | 审核记录 |
| `audits/round3-final-audit-*.md` | 第三轮独立一致性/覆盖审查与新鲜盲区「榨干」终审原始记录 | 审核记录 |
| `99-verification.md` | 多轮子代理梳理/复核记录、计数校验与剩余风险 | 验证记录 |

## 优先级与状态说明

- 优先级：**P0** 阻断/明显可读性或可用性缺陷；**P1** 近期高价值；**P2** 中期打磨；**P3** 远期/探索。
- 状态：`✅` 已落地且无需大改；`🔧` 已落地需深化；`⬜` 待做；`🔀` 需用户拍板；`🧪` 已实现待自动化验证；`—` 当前产品形态不适用。
- 跨领域少量主题会从不同切面出现（例如 MediaSession 在产品、工程、交互各有一条），这是为保留各自上下文，不代表重复派工；可按 `audits/round2-*.md` 的合并建议收口为实施批次。
- 每条清单都遵循“一件事一条”；除 v0.3.1/v0.3.2 已修复项外，均视为候选待办，不代表已实现。

## 推荐读取与下一批开工顺序

1. 先看本文件与 `01-inputs-and-principles.md`，确认方向与原则。
2. 若要立即派工，直接从 `audits/round2-interaction-audit.md` §D.4 和 `audits/round2-engineering-ai-audit.md` §D 的 P0 清单挑第一批；当前仍真实存在的交互 P0：单击延迟/双击窗口冲突与死区（I-001/I-005/R2I-005）、指针取消回滚（I-007）、HUD 计时重置（I-029/R2I-022/023）、切集竞态（I-068）、重建自动播放（I-052）、导入页长列表未虚拟化（I-070）、更新弹窗打断/重复弹出（I-126/I-075）、TalkBack 进度语义与亮度按钮替代（I-174/I-175/I-176）、拔耳机不暂停（I-219）。
3. 工程 P0（由第二轮核验确认）：更新下载缺少 APK 签名证书与 SHA-256 校验、`allowBackup=true` 备份失效 MediaStore 引用与隐私冲突、前台服务启动异常未捕获、每秒进度落库触发全表 Flow 重载、浮点输出设备软件增益旁路；另见冷启动深色主题白闪与旧蓝色启动图标占位。

## 方法说明与验证

- 第一轮 6 个并行子代理：资料/技能研究、产品功能、交互与微体验、视觉与设计系统、工程架构与可靠性、无障碍/文案/AI 与伦理。
- 第二轮 5 个独立审核子代理：交互事实核验与补漏、资料与技能原则完整性、产品与视觉补漏、工程与无障碍/AI 事实核验、全清单盲区头脑风暴；本轮新增 268 条并校正多处事实断言。
- 第三轮 2 个独立审核子代理：最终一致性/覆盖审核（1549 条计数、编号唯一、域文档↔总清单双向覆盖与输入覆盖全部通过；6 项一致性问题已修复）+ 新鲜盲区「榨干」终审（新增 31 条 R3B，判断主体已榨干、无大型产品功能空白，剩余空白集中 5 个外围区块）。最终共 **1580 条**，详见 `99-verification.md`。
- 来源文档中保留的 `/tmp/skill-inspect/...` 等路径是研究时的工作副本；原始仓库地址、已安装位置与 Obsidian 库位置均在各来源条目中注明。
