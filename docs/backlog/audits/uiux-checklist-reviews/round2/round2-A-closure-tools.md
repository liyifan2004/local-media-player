# 第 2 轮-A 独立复核：第 1 轮落地核对 + 工具/技能榨干度 + 结构性缺失

> 复核日期：2026-12-17 · 复核对象：`docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md`（656 条 / 5909 行）
> 复核方式：只读脚本解析主清单与 `build/checklist-review/round1-*.md`、`build/integrate_checklist.py`、`~/.claude/skills`、`~/.claude/plugins`、`scripts/`、`docs/design-assets/`、`.github/workflows/`；未运行 Gradle、未修改主清单与源码。

VERDICT: NEEDS_ADDITIONS

## 新增条目

## [R2A-01] 主清单缺少修复批次与依赖/冲突顺序，656 条按域平铺无法直接排期
- 优先级：P2
- 类别：清单治理 / 执行结构
- 证据：主清单全文 `grep -c '批次\|依赖关系\|执行顺序'` = 0；12 个审计域 + 复核补充 + 附录直接拼接 656 条；`build/checklist-review/round1-E-dedupe-quality.md` 结构性建议 #3/#5 未被整合脚本采纳；实际存在互斥与先后依赖：`AND-01`/`PL-09`/`TV-33` 的 `configChanges` 移除 vs 补齐，`DS-01`/`DS-02`/`DS-15` 遮罩 token 与对比度修复顺序，`AND-47`/`AND-48` R8 与 Baseline Profile 需同批验证，`DS-06`/`DS-07`/`DS-11` 焦点环与输入框语义改完需重跑 `RT-01`/`RT-02` 运行时 audit。
- 现状与影响：按域派工会让同一根因被多处重复修改、互斥方案各自落地、先改实现再补门禁；656 条平铺也没有「先做什么、后做什么」的入口，排期完全依赖人工记忆。
- 优化建议：在附录后新增「修复批次与依赖关系」小节，按依赖而非按域串联：批次 1 阻断/数据/安全（P0 先复现再修）；批次 2 无障碍与触控基线（`DS-06`/`DS-07`/`DS-35`/`A11Y-02`/`DS-08`/`DS-13`、输入框语义 → 重跑 RT audit 回归）；批次 3 一致性重构（`DS-27`/`DS-26`/`DS-29`/`DS-30`、`ENG-01`/`ENG-02` 等）；批次 4 测试与 CI 门禁（`AND-69`/`AND-71`/`AND-75`、`ENG-37`/`ENG-38`/`ENG-40`/`ENG-48`/`ENG-49`）。同时逐条标注互斥/前后依赖 ID。
- 技能依据：shackles_constitution（可执行门禁与执行顺序）；testing-setup（门禁落地顺序）；ux-review（流程成本）。

## [R2A-02] 主清单缺少逐条验收标准与证据等级标签，条目无法被机器判定关闭
- 优先级：P2
- 类别：清单治理 / 验收门槛
- 证据：656 条字段仅含 `优先级 / 类别 / 证据 / 现状与影响 / 优化建议 / 技能依据`，全文 `grep -c '验收标准\|DoD\|证据等级'` = 0；`round1-E` 结构性建议 #4/#6 未落地；现有证据强度混排：`PL-01`/`AND-59`/`AND-60` 为静态推断，`RT-01`/`RT-02` 为 agent-device 运行时 audit，`R1A-03` 明确尚无 Perfetto/内存实测，`PL-01` 改 P1 后也未标注「待复现」。
- 现状与影响：无法判断一条何时算完成，「改完即关」会让同类问题回归；静态推断与运行时实锤同列，派工时容易按错优先级；P0/P1 中未复现项缺少统一标签，复核无法追溯。
- 优化建议：在「条目格式」增加 `验收：` 与 `证据等级：静态扫描 / 运行时 audit / 实测 profile` 两个字段并回填 P0/P1 条目；验收写成可机检条件（如 48dp Compose 断言、对比度合成矩阵单测、焦点环门禁扫描、`connectedDebugAndroidTest` 结果链接、Perfetto/benchmark 基线）；明确「无验收标准不得关闭」；对 `PL-01`/`A11Y-25`/`AND-59`/`AND-60` 标「待复测」。
- 技能依据：testing-setup（测试与门禁策略）；shackles_constitution（机器可裁决的约束）；accessibility-audit。

## [R2A-03] 主清单缺少目录/锚点导航与筛选说明，656 条 / 5909 行无法快速定位
- 优先级：P3
- 类别：文档可读性 / 导航
- 证据：主清单 5909 行、656 条、12 个审计域 + 复核补充 + 附录；头部仅有优先级定义 / 条目格式 / 汇总表 / 火力覆盖，全文无目录、无锚点索引、无按优先级跳转说明；跨域去重后新增 119 条合并记录与 182 个被合并 ID 只能全文检索。
- 现状与影响：后续 Agent 与协作者接续主题需要通读 5900 行才能建立全局索引；检索合并去向与复核来源成本高，长上下文易漏读。
- 优化建议：在头部「汇总」后增加按前缀/域的锚点目录（DS/CP/AND/TV/A11Y/UX/COPY/SLOP/DSAD/RT/PL/FT/ENG/R1*）与优先级快速入口；附录 A 合并索引拆为独立小节并可折叠；在条目格式中说明「合并记录」字段含义。
- 技能依据：GEB 宣言（L1/L2 导航性）；shackles_constitution（文档阅读信噪比）。

## [R2A-04] 图标导出脚本 `docs/design-assets/build_icons.py` 不可直接运行且与导出文档脱节
- 优先级：P3
- 类别：设计资产 / 可复现性
- 证据：`docs/design-assets/build_icons.py:6-7,52-64` 固定写入 `icons/svg/` 与 `icons/exports/`，但两目录当前不存在且脚本无 `mkdir`；依赖本机 `~/.claude/skills/logo-generator/.venv/bin/python` 与 `scripts/svg_to_png.py`；只导出 512×512 PNG，而 `docs/design-assets/README.md:33-38` 声称导出 24/48/512/1024 PNG 并同步自适应图标；主清单正文 0 次引用 `build_icons`，`docs/design-assets/icons/` 只有 7 个 `*-export.svg`。
- 现状与影响：换机器或新 Agent 按 README 重导出图标会立刻 `FileNotFoundError`，且依赖个人技能目录；图标母版与导出链不可复现，后续改图标只能手改资源，无法验收一致性。
- 优化建议：脚本开头 `mkdir(parents=True, exist_ok=True)`；把转换逻辑改为仓库内依赖或明确记录外部前提与可重复命令；按 README 输出多尺寸/自适应，或把 README 改成实际流程；把该脚本纳入设计资产文档校验或导出冒烟测试，并在工具覆盖表标注审计状态。
- 技能依据：logo-generator（SVG→PNG 导出 CLI）；design-system-extract（设计资产规范）；GEB 宣言（文档与资产同构）。

## [R2A-05] 商店素材命名与 `docs/design-assets/asset-naming.md` 规范不一致
- 优先级：P3
- 类别：设计资产 / 商店素材
- 证据：`docs/design-assets/asset-naming.md:21-33` 规范示例为 `feature-graphic-1024x500.png`、`theme-light-editorial.png`；实际 `docs/design-assets/store/` 仅有 `feature-graphic-ink.png`、`feature-graphic-warm.png`（实测均 1024×500）、`icon-512.png`、`phone-01-home.png`、`phone-02-settings.png`（1080×2400），无 `theme-light-editorial.png`，文件名未按规范写尺寸；`docs/design-assets/README.md` 仍称「正式商店素材待发布前生成」但 store 已存在 5 份素材；主清单正文 0 次引用 `asset-naming`/`brand-guidelines`。
- 现状与影响：发布前按规范找素材会找不到或误用非规范命名文件；商店素材与九套主题、手机/TV 尺寸口径无校验，后续替换易再次漂移。
- 优化建议：统一命名（重命名 `feature-graphic-1024x500[-ink|-warm].png` 或更新规范）；补齐尺寸/平台/主题清单并在 README 同步；把素材命名与尺寸校验纳入发布前检查（脚本或清单）。
- 技能依据：`docs/design-assets/asset-naming.md`；GEB 宣言（文档与资产同构）；`scripts/release.sh` 发布流程。

## 需修订条目

| # | 主清单 ID / 位置 | 问题 | 建议 |
|---|---|---|---|
| M1 | 正文 CP 域 L1285 `## 检查通过项` | 9 处检查通过项中仅此处仍为二级标题（脚本只替换 trail 内 `\n## 检查通过项`，而 raw 02 无 `---` 分隔，`strip()` 后开头就是 `##`），与其余 8 处 `###` 不一致，仍会被条目解析器误当域级标题 | 改为 `### 检查通过项` |
| M2 | 附录 A L5908 | `其余具体修订见 docs/backlog/audits/uiux-checklist-reviews/round1/` 路径不存在（仓库无此目录，复核原文在 `build/checklist-review/round1-*.md`）；同句声称已修正「CP-42/ENG-02 参数数量、A11Y-38 倍率上限」与正文不符 | 改为指向 `build/checklist-review/round1-*.md` 或复制归档；随 M3/M4 修复后更新措辞 |
| M3 | ENG-02 L5107（+ 附录 L5908） | 标题仍写「55 参数」，证据仍写 `:216-267`「超过 50 个回调/状态参数」；R1C 已实测为 48 参数、签名 `:215-264`，`integrate_checklist.py` 的替换串（`55 个参数` 等）未命中原文，CP-42 已并入后信息失真 | 标题改「48 参数」，证据改 `:215-264`「48 个回调/状态参数」；同步附录声明 |
| M4 | A11Y-38 L2362、R1F-05 L5770 | A11Y-38 标题/正文仍写应用 `1.4×` 上限并称「2.0× + 1.4× 实际达到 2.6×」（算术不成立；R1F 已核实应用四档为 0.9/1.0/1.15/1.3，0.8–1.4 仅为 clamp 兜底）；全局把 `2.8×` 替换成 `2.6×` 又误伤 R1F-05，使「实际最坏 2.0×1.3=2.6×，不是 2.6×」自相矛盾 | A11Y-38 改为「应用四档最大 1.3×、clamp 兜底 0.8–1.4；最坏 2.0×1.3=2.6×」；R1F-05 改回「不是 2.8×」 |
| M5 | ENG-19 L5236 | 标题仍写「242 处 runCatching/getOrDefault」，正文证据已改 251 处，标题与正文矛盾 | 标题改「251 处」 |
| M6 | UX-79 L3150 | 事实仍错：写「默认 Material 芯片高度（约 32–40dp）」，R1E/R1F 核实 `ChoiceChip` 继承 `ChipMinHeight=44dp`；且与 DS-35（P1）同一问题重复计数，R1E 修订表要求合并进 DS-35/A11Y-01 但未执行 | 改为 44dp 事实，删除或并入 DS-35（保留交叉引用），同步汇总计数 |
| M7 | DS-11 L148、A11Y-25 L2287 | 整合脚本按 E 表「保留ID」列保留泛化 DS-11、删除了逐字段 A11Y-21/22/23/24/26，却在 DS-11 追加复核备注「见下文逐字段 A11Y-21~26，复核建议以逐字段条目派工」；这些条目已不存在（仅 A11Y-25 因是另一簇保留项幸存），与 R1E 建议（保留逐字段、删除/改写 DS-11）相反 | 恢复 A11Y-21/22/23/24/26 逐字段条目（或把其字段明细并入 DS-11 并删掉不存在的引用），再按「一条主条目」处理 DS-11；同步汇总与附录 |
| M8 | 去重保留项与优先级（AND-69 L1736、AND-75 L1787、AND-76 L1796、AND-37 L1521、PL-57 L4242、A11Y-42 L2395、A11Y-30 L2321、DS-70 L578、DS-22 L226、DS-49） | 多簇按「保留ID」列取了低优先级/原汇总条，与 R1E「处理建议」指定的保留项相反并导致优先级下降：AND-69(P2) 保留而删 ENG-37/ENG-50(P1)；AND-75(P3) 删 ENG-40(P2)；AND-76(P3) 删 ENG-39(P2)；AND-37(P3) 删 DS-20/DSAD-13(P2)；PL-57(P3) 删 AND-42(P2)；A11Y-42(P2) 删 DS-09(P1)；A11Y-30(P3) 删 SLOP-24(P2)；DS-70(P3) 删 SLOP-05(P1)；DS-22(P2) 删 RT-10(P1，E 建议升 P1)；DS-49(P3) 删 DSAD-02(P2) | 按 R1E 建议恢复指定保留 ID，或把保留条优先级统一提到原最高档；逐项核对并与 `优先级定义` 的 P1 含「WCAG AA/48dp 不达标」对齐；重算汇总与附录 |
| M9 | 去重合并部分丢失（AND-57、RT-12、FT-28、ENG-31、UX-84、DS-60、DSAD-18、A11Y-49、A11Y-53） | 脚本对「XX（...部分）」也整条删除，未按 R1E 拆分保留：AND-57「颜色动画全量重启」未进 DS-17/DS-72；RT-12「主题描述始终截断且无全文入口」未进 DS-10；FT-28「scrollKey 未含搜索词」未进 FT-114；ENG-31「录屏失败原因折叠丢失」未进 AND-60；UX-84「自动下载更新开关/取消下载」FT-83 只覆盖取消、缺设置开关；DS-60 次按钮/拖拽条拆分部分未落；DSAD-18 XML 双份维护证据未落 DS-45；A11Y-49 PlayerSeekBar 对比度细节未进 DS-02；A11Y-53 Widget/进度条覆盖要求未进 DS-04 | 把被拆分的子问题补回对应保留条（或另立条目），补全证据与建议；重算计数 |
| M10 | 合并记录（CP-07、DS-07、DS-45、SLOP-31、DS-34、FT-13 L4451/4458） | 122 簇中 4 簇（CP-07←AND-52后半、DS-07←A11Y-06/TV-07 Surface 部分、DS-45←DSAD-18、SLOP-31←DS-60）因重复项已被前序簇删除而无任何 `合并记录`；DS-34 合并记录缺 SLOP-12；FT-13 有两条重复 `合并记录` 且都含 PL-12；系统性问题是合并记录只列 ID，未按 R1E 要求「合并证据」，182 条被删条目的证据/建议多数未转入保留条 | 为上述保留条补合并记录与缺失证据；FT-13 合并两行为一条；对被删条目建立「保留条 ← 重复条」证据转移抽样核对（至少高优先级簇） |
| M11 | R1B-12 L5625 / R1C-08 L5708；FT-81 L4847 / R1B-04 L5561；PL-48 / AND-66 / R1B-05 | 第 1 轮新增条目未参与去重：R1B-12 与 R1C-08 是同一 `AboutScreen.safeUriHandler.openUri` 静默失败（均 P3）；FT-81 与 R1B-04 同源自动拉起安装器（R1B 明确建议合并）；R1B-05 与 PL-48/AND-66 重叠且缺交叉引用 | 合并 R1B-12/R1C-08 为一条；FT-81 与 R1B-04 合并或明确主条与交叉引用；R1B-05 补充引用并更新汇总计数 |
| M12 | R1F/R1B 证据修订未落地（DS-03 L86、DS-12 L158、DS-14 L175、DS-18 L201、A11Y-51 L2429、DS-01 L66、A11Y-56 L2467 的 A11Y-46 引用、A11Y-55、COPY-04、UX-40、FT-117/ENG-16、DS-04、PL-01、A11Y-55/56） | 多项复核修订未写入：DS-03 仍称缺 `colorEdgeEffect` 限定覆盖（默认 AmoledBlack 已定义可解析，真正缺 `windowLightNavigationBar=false` 与 `windowSplashScreenBackground`）；A11Y-51 仍只写浅色主题（R1F 实测九套主题全 <3:1）；DS-14 写 1.5–2.8:1（实际 alpha 0.55 约 1.32:1）、DS-18 写 1.2–1.8:1（实际 1.27–2.01）、DS-12 未注明 1dp `onAccent` 内环仍可见；DS-01「四套均触发」未区分圆点仅 Paper/Moon/Rose 失败；A11Y-55 未补 QueueMediaInfoSection/PlayerSettingsSheet 方向图标；COPY-04 缺字幕/歌词关联与更新状态；UX-40 缺「每次录制提供麦克风开关并记住」；ENG-16 的 M3U 中文兜底证据在并入 FT-117 后丢失；PL-01 改 P1 未标注「待复现」；A11Y-49/53 细节并入后缺失 | 按 `build/checklist-review/round1-{B,F}-*.md` 逐项回填；优先修正事实/数字错误（DS-03/DS-14/DS-18/A11Y-51/DS-01/DS-12），再补证据与拆分点；PL-01 标题/证据补「待复现」 |
| M13 | ENG-58 L5439（+ 设计资产文档） | 合并记录写已合并 DS-62，但 ENG-58 证据未包含 `docs/design-assets/color-vision-audit.md:3,7`（仍写八套主题）与 `docs/design-assets/README.md:21,26-34`（仍写八套主题/32 张基线/导出脚本能力）；`brand-guidelines.md:30` 仍称 `AccessibilityGateTest`「白名单」而非 AppIcons-only 门禁 | 扩展 ENG-58 证据与优化建议覆盖 `docs/design-assets/README.md`、`color-vision-audit.md`、`brand-guidelines.md`，并加入文档主题数/基线数一致性门禁 |
| M14 | 正文悬空 ID 引用：A11Y-56 L2467、DS-45 L411、DS 域导语 L606、DSAD-16 L3653，以及多处证据引用 | `A11Y-56` 仍引用已误报删除的 A11Y-46；`DS-45` 与 DS 域导语仍引用已并入 AND-37 的 DS-20；`DSAD-16` 正文/合并记录引用的 DS-59/DS-60/DS-62 已删 | 改为替代 ID（如 DS-20→AND-37）或删除已撤销引用；对正文中 `A11Y-46`/`A11Y-47`/`DS-20` 等全量 grep 清理 |
| M15 | 来源小节 L5736 | 标题为 `## 来源：VERDICT: NEEDS_ADDITIONS`（脚本取 round1-F 首行作标题，而该文件首行是 VERDICT 不是 H1） | 改为 `## 来源：第 1 轮-F 设计无障碍独立复核` |
| M16 | 工具与技能火力覆盖 L42-58 + 附录 L5909 | 表格仍将 `compose-agent`（正文 1 次，仅 R1A-04）与 `jetpack-compose-audit`（正文 0 次）列为「规则参考」，R1A 复核已判虚标；未列项目脚本/设计资产覆盖行（`scripts/`、`docs/design-assets/`、`.github/workflows/`）；已装可用但 0 产出技能 `break-ui`、`emil-design-eng`、`review-animations`、`improve-animations`、`find-animation-opportunities`、`interrupt-ui`、`gestures` 未说明不适用原因；`docs/design-assets/build_icons.py`、`brand-guidelines.md`、`asset-naming.md`、`store/`、`proposals/` 正文 0 引用；附录称 product-engineer「6 技能」（实为 7 个审计技能）；`kotlin-lsp` 未完成说明存在且准确，保留 | 将 compose-agent/jetpack-compose-audit 标注「仅规则参考，未产出条目」或移除；增加「项目脚本与设计资产」覆盖行，标注 `build_icons.py` 失修（R2A-04）、其余资产已核对/待核对；加「已装未使用技能及原因」脚注（把 `break-ui` 列入可补跑或明确由 unhappy-paths 覆盖）；修正 product-engineer 技能计数；保留 kotlin-lsp 说明 |
| M17 | 优先级定义与冲突口径（L8-13、AND-59/P0、AND-60/P0、PL-01/P1） | 头部未补 R1E 结构性建议 #7 的优先级校准：P1 定义含「WCAG AA/48dp 不达标」，但 A11Y-42、PL-61、UX-79 等仍 P2/P3；ENG-01/ENG-02 等 800 行重构无统一优先级约定；AND-59/AND-60 为静态推断的 P0 未标「先实测再定级」；PL-01 未标待复现；P0 7 条与 R1E 复核的 5 条符定义 + 2 条条件推断存在口径差 | 在优先级定义下补充校准说明：48dp/WCAG AA 缺陷统一 P1（例外列白名单）；800 行重构统一 P2 或写明 P1 条件；P0 仅保留「已验证的阻断/数据/安全/ANR」，静态推断标「待实测」；逐条处理 M8 剩余优先级冲突 |

## 核对记录

### 1. 第 1 轮新增条目与格式专项核对

- **新增条目 35/35 全部存在**：R1A-01~06（6）、R1B-01~14（14）、R1C-01~09（9）、R1D-01（1）、R1F-01~05（5）；R1E 无新增条目（汇总表 0 条）。复核补充区 5 个来源，条目均保持主清单字段格式。
- **格式统一**：`功能域：` 残留 0 处，`类别：` 656 处；656 条均有 `优先级 / 类别 / 证据 / 现状与影响 / 优化建议 / 技能依据` 六字段；汇总表含「前缀」列；`### 检查通过项` 8 处，仅 CP 域 L1285 仍为 `## 检查通过项`（见 M1）。
- **优先级调整**：DS-01、UX-01、PL-01、RT-19 均已是 P1；脚本另把 DS-35、A11Y-02、DS-13、DS-08（及已删 A11Y-01）统一到 P1，与 R1E 要求一致。其余去重簇的优先级冲突未生效（见 M8/M17）。
- **误报/撤销**：A11Y-46、A11Y-47、PL-12 正文均不存在；附录撤销列表 2 条（A11Y-46/47），PL-12 计入去重删除 182 条中的 FT-13 簇，统计自洽；FT-13 已并入 PL-12（有重复合并记录，见 M10）；但 `A11Y-56` 仍引用 A11Y-46（见 M14）。
- **RT-20 纠正**：主清单 L3831 已是「许可列表不完整且仓库缺少完整许可证文本」修订块，原「页面无许可证内容」撤回说明保留，生效。
- **汇总计数一致性**：脚本解析 656 个唯一条目；17 行来源汇总逐行与实际前缀/P0–P3 交叉核对 **0 处不匹配**；合计 656 = P0 7 + P1 90 + P2 346 + P3 213；算术 805（原始）+ 35（新增）- 182（去重）- 2（误报/撤销）= 656，与附录 L5785 一致。

### 2. R1E 去重执行核对（122 簇 / 182 条）

- **删除数量**：原始 805 个 ID 中 184 个正文移除；其中 182 个为 R1E「重复IDs」列中的 ID（含 PL-12，FT-13 合并），另 2 个为误报 A11Y-46/47；与 R1E 表 188 个重复 ID 中 6 个作为别簇保留项（DS-08、DS-13、DS-35、A11Y-02、A11Y-25、ENG-58）一致。**182 条删除目标达成**。
- **合并记录**：正文 119 行 `合并记录`（118 簇脚本生成 + FT-13 手工 1 行）；122 簇中 4 簇（CP-07、DS-07、DS-45、SLOP-31）因重复项已被前序簇删除而无记录（见 M10）；3 个「同根/元聚合」簇（PL-61、DS-11、DSAD-16）因重复项均为别簇保留项而未删除对应保留项，但其中 DS-11 导致了逐字段条目误删（见 M7），PL-61/DSAD-16 仍保留为泛化汇总条（与 R1E「删除或改写索引」建议不符，且 PL-61 P3 与 DS-35/DS-13/A11Y-02 重复计数）。
- **保留项与建议不一致**：脚本无脑取「保留ID」列首 ID，未读「处理建议」列，造成 10 个簇保留项与 R1E 建议相反并普遍降级（见 M8）；另 CP-40 簇保留 CP-40、删 DSAD-06（建议称为保留 DSAD-06），同优先级且问题已解，但保留 ID 与建议不一致。
- **证据转移缺失**：所有合并记录只写被合并 ID，未将 R1E 要求「合并证据/建议」的明细写入保留条目；部分拆分簇的独立子问题被整条删除（见 M9），属于实质性信息丢失。

### 3. 已装工具/技能榨干度核对

- **技能目录**：`~/.claude/skills` 66 个本地技能 + 插件市场 `compose_skill`（compose-agent、jetpack-compose-audit）、`material-3-skill`、`aldefy-compose-skill`（compose-expert）、`chrisbanes-skills`（23）、`product-engineer-skills`（15）、`unslop-anything`。
- **已落地（正文引用数）**：mobile-app-ux-auditor 157、ux-writing 114、unhappy-paths 104、ux-review 65、accessibility-audit 64、material-3 60、compose-expert 50、testing-setup 40、jetpack-compose-performance 33、adaptive 30、leanback 30、android-profiler 26、nudge 25、design-system-adoption 24、design-system-extract 14、unslop 20、impeccable 14、agent-device 16、anr 15、android-cli 11、happy-path 16、navigation-event 8、flow-test 7、dogfood 13、glance 系列 5–20、edge-to-edge 15、ui-ux-pro-max 2、compose-agent 1（仅 R1A-04）、compose-focus-navigation 21、chrisbanes 其余 12 项有引用。
- **虚标/未产出**：`jetpack-compose-audit` 正文 0 引用（覆盖表 L44 仍列「规则参考」）；`android-benchmark-comparison` 已在表内注明不适用（合格）；`kotlin-lsp` 已在 L58 注明未完成安装、不计入覆盖（合格）。
- **已装未使用且未说明**：本地技能 `break-ui`（最坏数据压力测试）、`emil-design-eng`、`review-animations`、`improve-animations`、`find-animation-opportunities`、`interrupt-ui`、`gestures` 正文均 0 引用且覆盖表无「不适用/未使用」说明；`brand`/`design`/`slides`/`logo-generator`/`prototype`/`smyw`/`humanizer-zh` 等属非审计流程或非 Android 栈可视为不适用但未在表内声明。`product-engineer` 其余流程型技能（ab-test-design 等）不适用本只读审计。
- **项目脚本与资产**：`scripts/design-token-audit.py`（5 次）、`scripts/theme-audit.sh`（8 次）、`scripts/release.sh`（13 次）、`.github/workflows/android-ci.yml`（7 次）、`docs/design-assets/contrast-matrix.md`（3 次）已覆盖；`docs/design-assets/build_icons.py` 0 次（且实测缺输出目录/依赖个人路径，见 R2A-04）；`brand-guidelines.md`、`asset-naming.md`、`proposals/`、`store/`（1 次泛提）未系统覆盖（store 命名问题见 R2A-05）；`color-vision-audit.md` 在 DS-62 被删后正文无有效引用（见 M13）。
- **其他**：主清单 `round1-*` 复核原文仍在 `build/checklist-review/`，附录引用路径失效（M2）；`kotlin-lsp` 状态说明可保留。

### 4. 结构性缺失核对

- 修复批次与依赖/冲突顺序：缺失（新增 R2A-01）。
- 逐条验收标准 / DoD / 证据等级标签：缺失（新增 R2A-02）。
- 长度与阅读导航（目录/锚点/筛选入口）：缺失（新增 R2A-03）。
- 优先级定义一致性：优先级定义存在，但未按 R1E #7 校准，且 M8 的降级冲突与 P1 定义不一致（见 M17）。
- 第 1 轮 6 份复核中未落地的结构性建议还有：#2 被合并项指针（仅附录索引，正文位置无 `→ 已并入 XXX` 指针）、#3/#5/#7（见 R2A-01/M17）；#4/#6（见 R2A-02）。
