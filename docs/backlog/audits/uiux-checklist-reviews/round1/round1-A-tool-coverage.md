# 第 1 轮-A 独立复核：工具与技能覆盖 + 清单结构检查

> 复核日期：2026-12-17 · 复核对象：`docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md`（805 条）与 `docs/backlog/audits/round4-uiux-tooling-audit-2026-12-17.md`
> 复核方式：只读源码、仓库脚本/测试/CI、已装技能定义与只读脚本；未运行 Gradle、未修改任何主清单或源码。

VERDICT: NEEDS_ADDITIONS

## 新增条目

## [R1A-01] 核心用户旅程没有 KLM / 点击成本的量化基线与点击预算
- 优先级：P2
- 类别：UX 流程 / 流程成本度量
- 证据：主清单全文无 KLM、点击预算、任务耗时条目（`grep -ic 'KLM\|点击预算'`=0）；06 域只在 UX-07 现状里定性写「happy-path 成本至少 3 次点按 + 长按」；仓库无 `docs/product/*/flow-audit.md`（`find docs -iname '*flow*'` 无结果）；已装技能 `~/.claude/skills/happy-path-audit/SKILL.md` Phase 3–5 要求逐动作步骤表、KLM 秒数、带节省量的排名削减表与点击预算。
- 现状与影响：`happy-path-audit` 仅在 11 条条目的「技能依据」里被点名，未产出任何可比较的量化基线；「多一步」「深埋」「多次往返」类问题只能按主观排序，无法判定哪个流程最贵，也无法衡量后续改版是变好还是变差。
- 优化建议：对 5–6 条核心旅程（首次导入、找片播放、续播、修改单条标题、打标签、设置改主题/字号）产出步骤表（点击 / 字段 / 字符 / 页面 / 决策 / 等待）与 KLM 估算，附「提案—Δ点击—ΔKLM—工作量—取舍」排名削减表，落入 `docs/` 并作为 R1A-02 的预算来源。
- 技能依据：`happy-path-audit` Phase 3–5（step table / KLM / ranked reductions / click budget）；`ux-review`（Flow cost）。

## [R1A-02] `flow-test` 声明的 UX 预算回归门禁零落地
- 优先级：P2
- 类别：测试门禁 / UX 回归保护
- 证据：06 域头部（主清单第 3057 行）把 `flow-test` 列为依据，但全文除头部与域 intro 外 0 条条目引用；`app/src/androidTest/java/com/liyifan/oneframe/flow/AppPlayerFlowTest.kt:147-261` 只有 2 个 `@Test`，只断言节点可见/文本存在，不统计点击、输入字段或路由切换次数；仓库无 `flow-audit.md` 或 UX 预算断言。
- 现状与影响：流程成本只增不减没有任何机器拦截；后续若在核心路径新增一步确认框或弹窗，测试仍全绿。`flow-test` 已安装却只停留在覆盖表文字，属于工具链黑洞。
- 优化建议：在现有 `androidx.compose.ui.test` 仪器测试上封装轻量 UxMeter（统计真实点击 / 输入 / 页面切换次数），对核心旅程写 `expectWithin(clicks=n, fields=m, navigations=k)` 上界断言（首版预算取当前值，只允许下降）；先接入 `connectedDebugAndroidTest` 与 nightly，再按 CI 成本决定是否进 PR。
- 技能依据：`flow-test` Phase 1–3（UxMeter / ux-budget / `expectWithin`）；`happy-path-audit`（与 `flow-test` 共用点击与字段计数定义）。

## [R1A-03] 运行时取证没有任何性能实测证据（无 Perfetto / jank / 启动 / 内存采样）
- 优先级：P2
- 类别：性能 / 运行时证据
- 证据：`build/checklist-runtime/` 只有 111 个 json、77 个 png、1 个 txt，无任何 trace/perfetto 文件；主清单 08-runtime 全文只记录截图、snapshot 与 accessibility audit；`android-profiler` 只在「技能依据」出现，Perfetto 一词只出现在 AND-68 的优化建议中；`app/src/androidTest` 无 Macrobenchmark（17 个文件均非 benchmark）。
- 现状与影响：AND-49~AND-68、PL-29~PL-35 等性能结论全部来自静态代码推断，缺少「是否真的掉帧 / ANR / 冷启动多久 / 内存峰值多少」的实测数字；无法证明最高优先级的 Main 线程 IO 与 200ms 轮询问题在真机上的实际影响，也无法验证修复收益。
- 优化建议：用 `android-profiler` 在模拟器/真机录制冷启动、首页滚动、进入播放页、主题切换的 Perfetto trace 与内存分配/堆快照，使用 trace_processor 产出启动耗时、帧时延/jank 计数、主线程阻塞区间与内存峰值摘要，归档到 `build/checklist-runtime/` 并在 08-runtime 增补「性能取证」小节；保留代表 trace 作为后续对比基线。
- 技能依据：`android-profiler`（Perfetto trace、UI jank、启动耗时、内存/分配分析）；`anr-audit-and-fix`；`android-cli`（设备取证的配套能力）。

## [R1A-04] 未启用 Compose Compiler metrics / stability reports，unstable 参数与跳过率不可见
- 优先级：P2
- 类别：Compose 性能 / 编译器诊断
- 证据：`app/build.gradle.kts` 无 `composeCompiler {}` 配置、`gradle.properties` 与 `build.gradle.kts` 无 `metricsDestination`/`reportsDestination`、`gradle/libs.versions.toml` 未记录相关参数（grep 全部 0 命中）；主清单只在 AND-68 的优化建议中顺带一句「在 debug 构建配置 Compose Compiler metrics/reports」，无独立条目、无影响分析。
- 现状与影响：项目用 Kotlin 2.0.21 + Compose BOM 2024.12.01（Strong Skipping 默认开启），但没有任何编译器报告，无法量化哪些 Composable/参数稳定、哪些方法不可跳过；CP-01/CP-02/AND-49/AND-52/PL-29/PL-30 等「重组范围」问题只能靠肉眼与经验，改动后也无法用同一指标回归。
- 优化建议：在 debug 构建启用 Compose Compiler reports/metrics（输出到 `build/compose-metrics`，作为 CI 可选 artifact 而不入库）；首轮生成报告，列出不可跳过 Composable 与不稳定参数 Top 榜，驱动 `@Stable`/lambda 稳定化/状态下沉改造；把「关键页面可跳过率不下降」写入性能回归说明。
- 技能依据：`jetpack-compose-performance`（State and stability / skipping）；`chrisbanes compose-performance`（stability/skipping）；`compose-agent`（性能诊断）。

## [R1A-05] 设计系统采用度只有手工近似快照，缺少可复算的自动化指标与基线
- 优先级：P2
- 类别：设计系统采用度 / 度量
- 证据：主清单 07 域头部（第 4029-4034 行）标明「基础采用度快照（近似值，不含 `ui/theme/` 与测试文件）」，硬编码颜色 80 处、约 240 行 `.dp`、10 处圆角等全部为手工统计，无脚本、无 baseline 文件；`scripts/` 仅 `design-token-audit.py`、`theme-audit.sh`、`release.sh`，其中 `design-token-audit.py` 只输出对比度矩阵、不统计 token 采用度；DSAD-17 只建议扩展现有门禁规则，未定义采用度指标口径。
- 现状与影响：采用度数字会随代码漂移且不可复算，无法回答「从多少提到多少」；widget XML、通知/磁贴图标等非 Compose 表面不在快照范围；后续 ratchet 改造缺少统一的「改前/改后」刻度。
- 优化建议：新增只读 adoption 统计脚本（或并入统一门禁入口），按文件/目录输出：主题外 `Color.White/Black` 与裸 hex 数、含数字 `.dp` 行数、`RoundedCornerShape(` 数、内联 `FontWeight` 数、重复组件（AlertDialog/OutlinedTextField/IconButton 裸用）数、token 覆盖率百分比，输出 baseline JSON 并接入 CI 只允许下降。
- 技能依据：`design-system-adoption` Phase 2（measure adoption）与 Phase 5（ratchet with baseline/lint）。

## [R1A-06] 只读 UX 静态扫描脚本未入库、输出未归档、未接入 CI，后续无法复跑
- 优先级：P3
- 类别：审计基础设施 / 复现性
- 证据：05 域只记录一次性命令 `python3 ~/.claude/skills/mobile-app-ux-auditor/scripts/mobile_ux_static_scan.py /Users/liyifan/Projects/oneframe-player`（主清单第 2493 行，460 文件）；仓库 `scripts/` 无该脚本副本，也无扫描输出文件；`.github/workflows/android-ci.yml` 的 5 个 Gradle 步骤不含任何静态 UX 扫描；A11Y-66 与 06 域文末对扫描命中只做了人工口头复核。
- 现状与影响：扫描依赖个人机器上的技能目录，换环境即失效；结果不可审计、不可对比；扫描覆盖的 Android Compose 信号（Icon 描述、clickable role、TextField label/error、Inset handling 等）没有固定基线，后续新增回归无法自动发现。
- 优化建议：把扫描脚本（或等价精简规则）纳入仓库 `scripts/` 并在 CI 运行，输出 JSON/Markdown 归档为 artifact；对确认误报写入白名单/ignore 规则并注明原因；将「新增命中不得增加」设为 ratchet 门槛，与现有 `AccessibilityGateTest` 互补。
- 技能依据：`mobile-app-ux-auditor`（只读静态扫描脚本）；`testing-setup`（CI 门禁落地）；项目 `shackles_constitution`（可机械判定约束下沉为门禁）。

## 需修订条目

- **全局格式（118 条）**：`FT-01`~`FT-118` 全部使用 `- 功能域：` 而非头部约定字段 `- 类别：`，与「条目格式」定义不一致（其余 687 条字段 100% 齐全、无空值；编号 13 个前缀无重复、无缺号、无乱序；优先级统计与汇总表完全一致）。建议统一字段名（二选一并在头部说明），或为 FT 同时保留 `类别` 与 `功能域`。
- **工具覆盖表虚标**：头部第 40/44 行与 round4 表列出 `compose-agent`、`jetpack-compose-audit`、`android-benchmark-comparison`、`flow-test`、`kotlin-lsp`；全清单「技能依据」中这 4 项各 0 条引用（`flow-test` 仅在头部与 06 域 intro 各 1 次），`kotlin-lsp` 全文 0 次且 round4 标注「下载中」。建议：要么补跑并补录条目（`flow-test` 已由 R1A-02 补），要么从覆盖表移除并标注「未使用/未完成」。
- **「上轮修复」矛盾（同一输入框）**：DS-11、A11Y-25 与 round4「本轮已落地修复」表称搜索页与网络弹窗输入框已补 `contentDescription`；但 RT-01/RT-02（P1）用 `build/checklist-runtime/17-search-empty.audit.json`、`18-network-dialog.audit.json` 实测仍报 `text-field missing-name`，称命名落在兄弟 View 未合并给 EditText；UX-46 仍表述为「仅靠 contentDescription 覆盖 TalkBack」。建议：DS-11/A11Y-25 改为「代码已设置但运行时实测未生效（见 RT-01/RT-02）」并与 RT 条目交叉引用，UX-46 同步修正前提；A11Y 域 intro 的「已核验通过」需复核。
- **跨域重复（建议合并并统一优先级）**：
  - 继续观看 Hero 固定高度：DS-09(P1)、A11Y-42(P2)、UX-76(P2)、CP-48(P2) → 合并。
  - `ChoiceChip` 44dp：A11Y-01(P1)、DS-35(P2)、SLOP-18(P2)、CP-46(P2) → 合并。
  - `PlayerToolChip` 44dp：A11Y-02(P1)、UX-44(P2)、SLOP-17(P2)、FT-104(P3)、PL-61(P3，泛化多控件) → 合并。
  - 标签芯片/「+」热区：DS-08(P1)、A11Y-03(P1)、SLOP-16(P2) → 合并。
  - 播放器顶栏标题 40dp：DS-13(P1)、A11Y-04(P2)、TV-37(P2) → 合并。
  - M3 内置组件焦点环：DS-06(P1)、DS-07(P1)、A11Y-06(P1)、TV-07(P1)、CP-47(P2)、SLOP-12(P2) → 收敛为「IconButton」与「Surface/TextButton」两条，其余引用。
  - Widget 配色：DS-20(P2)、AND-37(P3)、DSAD-13(P2)、UX-60(P3) → 合并。
  - NavigationRail `selected=false`：DS-38(P2)、A11Y-37(P3)、SLOP-20(P2)、TV-42(P3) → 合并。
  - 200ms 进度轮询重组：CP-01(P1)、AND-50(P2)、PL-29(P2) → 合并。
  - `PlayerScreenActions` 重建：CP-02(P1)、AND-52(P2)、PL-30(P2) → 合并。
  - Hero 遮罩对比度：DS-01(P0) 与 A11Y-50(P2) 同一问题，优先级差两档 → 合并并统一 P0/P1。
  - 播放器顶栏/底部文字对比度：DS-02(P1)、A11Y-48(P1)、A11Y-49(P1) → 合并或明确拆分边界。
  - 输入框无标签：DS-11(P1) 与 A11Y-21~A11Y-26 逐字段条目重叠 → DS-11 改为总纲/门禁条目，字段级留 A11Y。
  - R8 / Baseline Profile：AND-47(P1)、ENG-32(P1)、PL-33(P2) 及 AND-48(P1) 重复 → 合并；CI 变体 AND-76(P3) 与 ENG-39(P2)、CI 仪器 AND-71(P1) 与 ENG-38(P1)、覆盖率 AND-75(P3) 与 ENG-40(P2) 均同题异优先级 → 合并统一。
  - 队列弹层嵌套滚动：SLOP-25(P2) 与 FT-102(P3) → 合并。
- **一条多点（建议拆分或收窄）**：AND-68 同时包含 Compose 指标、Trace 埋点、Macrobenchmark、Perfetto SQL 四件事，且与 AND-48 重叠（Compose 指标已由 R1A-04 独立成条）；A11Y-53 同时覆盖叠层媒体、Widget、进度条三类对比度缺口；ENG-41 同时包含 Git hooks、docs-gate、账簿虚假声明；DS-04 同时建议新增遮罩合成矩阵测试与提取遮罩 token。
- **证据路径错误**：AND-30 引用 `app/src/main/java/com/liyifan/oneframe/ui/theme/AppFocusRing.kt` 不存在，实际文件为 `app/src/main/java/com/liyifan/oneframe/ui/components/AppFocusRing.kt`。
- **证据行号越界（抽查 59 处；建议统一重定位）**：COPY-08 引 `values-en/strings_import.xml:172`（文件 62 行）、`strings_folder.xml:214`（173 行）；PL-54 引 `PlayerScreenSessionEffects.kt:742`（187 行）；UX-43 引 `PlayerScreenRecording.kt:225`（177 行）；UX-05 引 `HomeNavigationRail.kt:119`（84 行）；TV-20 引 `MainActivity.kt:380`（365 行）；TV-34 引 `tv_banner.xml:40`（27 行）；TV-36 引 `PlayerMediaFileActions.kt:120`（97 行）；TV-30 引 `ScreenLayoutPolicy.kt:56`（54 行）；TV-10 引 `AppWindowInsets.kt:34`（32 行）；AND-37 引 `values-night/widget_colors.xml:14`（10 行）；AND-46 引 `DynamicShortcutUpdater.kt:108`（91 行）；AND-48/AND-68 引 `settings.gradle.kts:28`（24 行）；CP-100 引 `FolderMessages.kt:60`（52 行）；ENG-54 引 `theme-audit.sh:80`（78 行）；ENG-55 引 `MigrationInstrumentedTest.kt:120`（109 行）。
- **优先级不一致（按头部定义应为同一档）**：AND-76(P3) vs ENG-39(P2)；AND-75(P3) vs ENG-40(P2)；A11Y-02(P1) vs FT-104(P3)；TV-03(P0) vs AND-25(P2)（同一初始焦点缺失）；DS-01(P0) vs A11Y-50(P2)；AND-37(P3) vs DS-20(P2)。建议按重复组统一。

## 已核对无遗漏覆盖点

- **官方 Android 技能 11 项**：`android-cli`（AND-77/AND-71/AND-72）、`adaptive`（AND-01~AND-10 等 28 条依据）、`edge-to-edge`（AND-12~AND-18 等 9 条）、`glance-appwidget-updates-and-memory`（AND-32~AND-41 等 15 条）、`glance-canonical-layouts`（AND-32/33/37/38，4 条引用）、`leanback-to-compose-tv-migration`（TV 37 条）、`navigation-event`（AND-19/21/TV-40 等）、`jetpack-compose-performance`（AND-49~AND-56 等 33 条）、`android-profiler`（AND-68/PL-29、35 等 31 条，但仅静态引用→R1A-03）、`anr-audit-and-fix`（AND-59~AND-61/PL-35 等 15 条）、`testing-setup`（AND-69~AND-76/ENG 等 34 条）均已在正文落地。
- **chrisbanes 23 技能**：实际被引用 13 项（compose-state-and-effects 34、compose-performance 56、compose-component-design 25、compose-animations 4、compose-ui-testing-patterns 3、compose-focus-navigation 28、kotlin-api-design 21、kotlin-control-flow 18、kotlin-concurrency 40、simplify-changes 30、to-plan 7、gradle-run 9、android-benchmark-comparison 0）；其余 `changelog`/`delegation`/`grounded-writing`/`implement-with-subagents`/`lead-task`/`release-kotlin-library`/`shepherd`/`using-chrisbanes-skills` 为流程型/库发布型技能，不适用于本仓审计；`android-benchmark-comparison` 属虚标（见需修订）。
- **material-3**：61 条「技能依据」引用，覆盖 MD3 Compliance Audit、Theming、Accessibility、Color/typography 参考、Motion。
- **hamen compose_skill**：`compose-agent` 与 `jetpack-compose-audit` 各有 1 次仅出现在头部覆盖表，正文 0 引用，无 `COMPOSE-AUDIT-REPORT.md`（见需修订）；其四维评分与焦点/测试参考未被独立落地。
- **aldefy compose-expert**：52 条依据引用（accessibility/tv-compose/media3-compose 等）。
- **unslop-anything**：07 域已运行 `detect.js app/src/main --platform mobile --json`（复核重跑：330 文件、18 命中：`unvirtualized-list` 10、`breadcrumbs-in-app` 3、`status-dot` 2、`oops-error` 1、`icon-tile` 1、`narrated-ui` 1），18 条均在 07 域「检查通过项」逐条裁决（SLOP-25/26/27/06/07 与误报说明），且 tells.md 各章（old default/new default/copy/truthfulness）已有 SLOP/DSAD 对应条目；无检测器规则漏项。
- **mobile-app-ux-auditor（含 scripts/mobile_ux_static_scan.py）**：183 条条目引用其方法；静态扫描已按 05 域头部执行（460 文件），Android Compose 信号（Icon 描述、clickable role、TextField label/error、Inset）已由 A11Y/AND 条目覆盖，误报已在 A11Y-66/06 文末记录；未入库/未入 CI 已单列 R1A-06。
- **product-engineer 7 技能**：`ux-review` 70、`happy-path-audit` 11、`unhappy-paths` 112、`accessibility-audit` 82、`design-system-adoption` 35、`design-system-extract` 18 均已在正文引用；`flow-test` 0 条落地（已列 R1A-02）；happy-path 的 KLM/点击预算缺口已列 R1A-01；adoption 自动度量已列 R1A-05。
- **ux-writing**：121 条依据引用（含 references），COPY 30 条 + 文案类条目覆盖表单、错误、确认、术语、本地化。
- **agent-device + dogfood / android-emulator**：08-runtime 23 条、证据 40+ 文件，`agent-device` 15 条、`dogfood` 16 条、`android-emulator` 6 条依据；D-pad/焦点截图与 audit 已用于 RT-01~RT-23、TV-38 的自动化缺口已记录。
- **android CLI**：`android preview list :app` 已在 round4 执行；`android layout` 失败转 `agent-device snapshot` 已在 round4 记录；`android preview render`/`android screen` 未纳入流程已由 AND-77 覆盖；`android profiler`/设备性能取证缺口已由 R1A-03 补充。
- **项目脚本与设计资产**：`scripts/design-token-audit.py`（ENG-15/ENG-47）、`scripts/theme-audit.sh`（AND-70/ENG-45/ENG-46/ENG-54）、`docs/design-assets/contrast-matrix.md`（DS-04/DS-05/DS-72 通过项）、`docs/design-assets/color-vision-audit.md`（DS-62）均已核对。
- **CI 与门禁测试**：`.github/workflows/android-ci.yml`（5 个 Gradle 步骤、无 connected 测试）由 AND-71/AND-76/ENG-38/ENG-39/ENG-40/ENG-41 覆盖；`ThemeAuditScreenshotTest`（6 个 @Test，9 主题/字号）由 ENG-54/ENG-61/AND-70 覆盖；`AccessibilityGateTest`（4 个 @Test）由 A11Y-62/ENG-49 覆盖；`DesignSystemGateTest`（7 个 @Test）由 DSAD-17/ENG-48/DS-44/DS-45 覆盖；`PaletteContrastTest`（14 个 @Test）由 DS-04/DS-05/A11Y-53 覆盖；`androidTest` 17 个文件/68 个 `@Test`（实测计数）由 AND-71/AND-72/AND-73/AND-74/PL-72/TV-38/A11Y-63/ENG-55 覆盖。
- **其他任务提及维度**：Baseline Profile（AND-48/PL-33）、Perfetto/jank 证据（AND-68 建议，运行时缺口→R1A-03）、Glance 官方样例（AND-32~AND-38 已引 `glance-canonical-layouts` 的 Checklist/Prerequisites/Guidance/Theme）、TV D-pad 测试（TV-38）、R8 分析（AND-47/AND-76/ENG-32/ENG-39）、android preview 渲染（AND-11/AND-77/DS-66）、设计令牌提取/采用度（07 域快照 + DSAD-01~03/17，自动度量缺口→R1A-05）、反 AI 味规则逐条（07 域检测器 18 命中全裁决 + tells 各章对应条目）、Compose 编译器 stability 报告（AND-68 一句话，独立缺口→R1A-04）。
