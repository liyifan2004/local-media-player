# 一格 OneFrame · UI/UX 全量优化清单（2026-12-17）

> 记录时间：2026-12-17 · 代码基准：`bbb77a6` / v0.8.9（工作区干净）
> 范围：Android 手机 + Android TV 本地音视频播放器的全部 UI/UX、操作逻辑、无障碍、性能、边界状态、Widget/系统集成、测试门禁与工程质量可优化点。
> 性质：**只梳理不修复**。本清单是后续排期与派工的唯一入口；每条只写一个独立优化点，不合并多个问题。
> 生成方式：11 路并行审计（build/checklist-raw/）+ 三轮独立复核确认（build/checklist-review/：第 1 轮 6 路 + 第 2 轮 5 路 + 第 3 轮终检 4 路，复核记录归档于 docs/backlog/audits/uiux-checklist-reviews/）。若正文与复核修订记录冲突，以复核修订台账为准。
> 编号缺号说明：去重合并/撤销的条目保留原编号不重排，缺号即已被合并或撤销，去向见附录 A。

## 优先级定义

- **P0**：崩溃/ANR、数据丢失或不可恢复、隐私与安全红线、核心功能阻断；应最先处理。
- **P1**：核心体验明显受损、WCAG AA/48dp 不达标、高概率用户困惑或主要性能回归；应在近期版本处理。
- **P2**：明确的体验摩擦、不一致、边界状态缺口、可维护性问题；按域排期处理。
- **P3**：打磨、细节优化、机会点与低风险改进。

## 优先级校准

- P0 仅保留「已复现/可验证的阻断、数据丢失、安全红线、ANR 风险」；静态推断的 P0（AND-59、AND-60）需先补实测再最终定级。
- 48dp 触控不达标、WCAG AA 文本/非文本对比度不达标统一按 P1（汇总型索引条不单独计分）；可访问名称/组件语义缺陷按 P1（WCAG AA 1.3.1/4.1.2）；直接导致核心链路单测/回归缺失的测试依赖与核心更新链路测试缺口按 P1，其余测试基建/工程门禁/流程效率/文案一致性默认 P2；800 行以上拆分类可维护性统一按 P2（除非同时造成功能阻断）。
- 标有「复核修订」「复核备注」「合并记录」的条目以复核结论为准。

## 条目格式

每条包含：`编号 / 标题 / 优先级 / 类别 / 证据（源码路径:行号或命令证据）/ 现状与影响 / 优化建议 / 技能依据 / 验收 / 证据等级`。编号前缀对应下表的审计域。已合并重复条目保留在保留条目中并带「合并记录」；「合并记录」列出已并入本条的旧编号/重复条目，旧编号不在正文单独出现，可在附录 A 合并索引用 grep 反查去向。
- `验收`：可机检的关闭条件（对应单元/仪器/门禁测试、脚本或运行时复测记录）；**无验收标准不得关闭**。
- `证据等级`：`静态扫描` / `运行时 audit` / `实测 profile`；未复现或缺少运行时证据的 P0/P1 条目额外标「待复测」。

## 汇总

| 来源 | 前缀 | 领域 | 条目数 | P0 | P1 | P2 | P3 |
|---|---|---|---:|---:|---:|---:|---:|
| `01-design-system-m3.md` | DS | 01 设计系统与 Material 3 审计清单 | 59 | 0 | 14 | 26 | 19 |
| `02-compose-code.md` | CP | Compose 与 Kotlin 代码质量审计清单 | 73 | 0 | 4 | 36 | 33 |
| `03-android-platform.md` | AND | Android 平台能力与系统集成审计清单（OneFrame Player v0.8.9） | 56 | 2 | 8 | 30 | 16 |
| `04-tv-focus.md` | TV | TV / 遥控器 / 键盘 / D-pad 体验审计清单 | 35 | 3 | 15 | 16 | 1 |
| `05-accessibility.md` | A11Y | 05 无障碍审计清单（WCAG 2.2 AA） | 46 | 0 | 11 | 24 | 11 |
| `06-ux-flows-copy.md` | COPY, UX | 06 UX 流程与文案审计清单（一格 OneFrame Player） | 101 | 2 | 7 | 68 | 24 |
| `07-unslop-design-adoption.md` | DSAD, SLOP | 07 · Unslop / 设计系统采用度 / 设计评论审计（一格 OneFrame Player） | 33 | 0 | 6 | 19 | 8 |
| `08-runtime.md` | RT | 运行时取证清单（08-runtime） | 17 | 0 | 5 | 7 | 5 |
| `09-player-media.md` | PL | 播放器与媒体子系统只读审计清单 | 53 | 0 | 8 | 25 | 20 |
| `10-features-edgecases.md` | FT | 10 · 功能行为与边界细节审计清单 | 82 | 0 | 5 | 40 | 37 |
| `11-engineering-quality.md` | ENG | 工程质量与可维护性审计清单（只读） | 49 | 0 | 9 | 37 | 3 |
| `round1-A-tool-coverage.md` | R1A | 复核补充条目 | 5 | 0 | 0 | 4 | 1 |
| `round1-B-ux-features.md` | R1B | 复核补充条目 | 14 | 0 | 0 | 5 | 9 |
| `round1-C-code-platform.md` | R1C | 复核补充条目 | 8 | 0 | 0 | 4 | 4 |
| `round1-D-runtime.md` | R1D | 复核补充条目 | 1 | 0 | 0 | 1 | 0 |
| `round1-E-dedupe-quality.md` | - | 复核补充条目 | 0 | 0 | 0 | 0 | 0 |
| `round1-F-design-a11y.md` | R1F | 复核补充条目 | 4 | 0 | 1 | 3 | 0 |
| `round2-A-closure-tools.md` | R2A | 复核补充条目 | 5 | 0 | 0 | 2 | 3 |
| `round2-B-ux.md` | R2B | 复核补充条目 | 8 | 0 | 1 | 1 | 6 |
| `round2-C-code-design.md` | R2C | 复核补充条目 | 7 | 0 | 0 | 4 | 3 |
| `round2-D-runtime.md` | - | 复核补充条目 | 0 | 0 | 0 | 0 | 0 |
| `round2-E-quality.md` | - | 复核补充条目 | 0 | 0 | 0 | 0 | 0 |
| `round3-D-coverage-closure.md` | R3D | 复核补充条目 | 1 | 0 | 0 | 1 | 0 |
| **合计** | — | — | **657** | **7** | **94** | **353** | **203** |

## 目录与快速筛选（R2A-03）

> 本清单当前 657 条（2026-12-19 收口后：已修复 653 / 部分修复 3 / 未修复 0 / 暂缓 0 / 不修 1）。点击下方锚点跳转；正文每条均为 `## [编号] 标题`，状态行以 `- 状态：` 开头，优先级行以 `- 优先级：` 开头。

### 按域锚点（01–11）

| 域 | 前缀 | 条目数 | 锚点入口 |
|---|---|---:|---|
| 01 设计系统与 Material 3 | `DS` | 59 | [01 设计系统与 Material 3](#domain-01-ds) |
| 02 Compose 与 Kotlin 代码质量 | `CP` | 73 | [02 Compose 与 Kotlin 代码质量](#domain-02-cp) |
| 03 Android 平台能力与系统集成 | `AND` | 56 | [03 Android 平台能力与系统集成](#domain-03-and) |
| 04 TV / 遥控器 / 键盘 / D-pad | `TV` | 35 | [04 TV / 遥控器 / 键盘 / D-pad](#domain-04-tv) |
| 05 无障碍 | `A11Y` | 46 | [05 无障碍](#domain-05-a11y) |
| 06 UX 流程与文案 | `COPY`、`UX` | 101 | [06 UX 流程与文案](#domain-06-copy-ux) |
| 07 Unslop / 设计采用度 / 设计评论 | `DSAD`、`SLOP` | 33 | [07 Unslop / 设计采用度 / 设计评论](#domain-07-dsad-slop) |
| 08 运行时取证 | `RT` | 17 | [08 运行时取证](#domain-08-rt) |
| 09 播放器与媒体子系统 | `PL` | 53 | [09 播放器与媒体子系统](#domain-09-pl) |
| 10 功能行为与边界细节 | `FT` | 82 | [10 功能行为与边界细节](#domain-10-ft) |
| 11 工程质量与可维护性 | `ENG` | 49 | [11 工程质量与可维护性](#domain-11-eng) |

### 复核补充、附录与新增需求

- [第 1、2 轮独立复核补充条目](#review-supplement)（`R1A`、`R1B`、`R1C`、`R1D`、`R1F`、`R2A`、`R2B`、`R2C`、`R3D`，共 53 条）
- [附录 A：复核与去重记录](#appendix-a) ｜ [现行有效去重合并索引](#appendix-a-merge-index)
- [附录 B：多轮独立复核确认记录](#appendix-b) ｜ [附录 C：修复批次与依赖关系](#appendix-c)
- [用户新增需求 NEW-01 – NEW-09（2026-12-18）](#new-requirements-2026-12-18)

### 按优先级筛选（P0–P3）

```bash
# 单优先级（把 P0 换成 P1/P2/P3）
grep -n "^- 优先级：P0" docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md

# P0 + P1 高优先
grep -n -E "^- 优先级：P[01]" docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md
```

### 按状态筛选

```bash
# 待处理：未修复 + 部分修复（-B 5 同时看到编号、标题与优先级）
grep -n -B 5 -E "^- 状态：(未修复|部分修复)" docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md

# 仅未修复 / 仅部分修复 / 已修复
grep -n "^- 状态：未修复" docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md
grep -n "^- 状态：部分修复" docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md
grep -n "^- 状态：已修复" docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md
```

### 按编号/前缀与合并记录定位

```bash
# 某域全部条目标题
grep -n "^## \[AND-" docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md

# 单条完整内容（含标题、证据、状态）
grep -n -A 14 "^## \[AND-40\]" docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md

# 反查被合并旧编号的去向（附录 A 合并索引）
grep -n "AND-52" docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md
```

### 用户新增需求索引（NEW）

| 编号 | 主题 | 当前状态 |
|---|---|---|
| NEW-01 | 最弱方式分隔 | 已落地 |
| NEW-02 | 位置承担含义 | 部分落地 |
| NEW-03 | 零散信息成块 | 已落地 |
| NEW-04 | 组件匹配信息类型 | 部分落地 |
| NEW-05 | 默认应用图标黑框白芯 | 已修复 |
| NEW-06 | 通知栏更新进度与后台播放控制 | 已修复（待真机复验） |
| NEW-07 | 应用内音量上限 300% | 已修复 |
| NEW-08 | 整体设计升级（美为第零原则） | 进行中 |
| NEW-09 | 六条补充原则 | 部分落地 |

> 详见 [用户新增需求（2026-12-18 追加）](#new-requirements-2026-12-18)。


## 工具与技能火力覆盖

| 审计域 | 已使用技能 / 工具 |
|---|---|
| 01 设计系统与 Material 3 | `material-3`（十维 MD3 合规审计）、`design-system-extract`、`design-system-adoption`、`accessibility-audit`（UI/对比度）、`docs/design-system.md`、`contrast-matrix.md` |
| 02 Compose 代码与性能 | `chrisbanes/skills`（state-and-effects / performance / component-design / animations / ui-testing-patterns / kotlin-api-design / control-flow / concurrency-and-flow / simplify-changes / to-plan / gradle-run）、`compose-agent` 与 `jetpack-compose-audit`（仅规则参考，未产出条目）、`compose-expert` 参考库；`android-benchmark-comparison` 不适用于本仓审计 |
| 03 官方 Android 平台 | 官方技能 `adaptive`、`edge-to-edge`、`glance-appwidget-updates-and-memory`、`glance-canonical-layouts`、`leanback-to-compose-tv-migration`、`navigation-event`、`jetpack-compose-performance`、`android-profiler`、`anr-audit-and-fix`、`testing-setup`、`android-cli` |
| 04 Android TV 与焦点 | `chrisbanes compose-focus-navigation`、官方 TV/adaptive/navigation-event 技能、`compose-expert` tv-compose、源码清单 |
| 05 无障碍 | `accessibility-audit`（WCAG 2.2 AA）、`mobile-app-ux-auditor` + 只读静态扫描脚本、`material-3` Accessibility、`compose-expert` accessibility、`impeccable` audit.native、`AccessibilityGateTest` |
| 06 操作流程与文案 | `mobile-app-ux-auditor`、`happy-path-audit`、`unhappy-paths`、`ux-review`、`flow-test`、`ux-writing`（含 references）、`copywriting-guide.md`、中英 strings |
| 07 Unslop 与设计采用度 | `unslop-anything`（detect.js 只读运行 + Android 规则）、`design-system-adoption`、`design-system-extract`、`ui-ux-pro-max`（jetpack-compose / app-interface / ux-guidelines 数据）、`nudge`（16 原则）、`impeccable` android.md |
| 08 运行时取证 | `agent-device` v0.22.5（dogfood / android-emulator / agent-device 技能）、官方 `android` CLI、模拟器 emulator-5554、截图/快照/无障碍 audit |
| 09 播放器与媒体生命周期 | `compose-expert`（media3-compose/accessibility）、`mobile-app-ux-auditor` 媒体生命周期、`android-profiler`、`anr-audit-and-fix`、`jetpack-compose-performance` |
| 10 全功能细节与边界 | `mobile-app-ux-auditor`、`unhappy-paths`、`ux-review`、`ux-writing`、`docs/feature-ledger.md`、`docs/regression-matrix.md`、全部测试清单 |
| 11 工程质量与测试 | `chrisbanes kotlin-api-design / kotlin-control-flow / kotlin-concurrency-and-flow / simplify-changes / to-plan / gradle-run`、`testing-setup`、`anr-audit-and-fix`、`android-profiler`、Release/CI/脚本/门禁测试源码 |
| 项目脚本与设计资产 | `scripts/design-token-audit.py`、`scripts/theme-audit.sh`、`scripts/release.sh`、`.github/workflows/android-ci.yml`、`docs/design-assets/`（contrast-matrix、color-vision-audit、build_icons.py、asset-naming.md、store/） |

> 说明：`kotlin-lsp` 已于 2026-12-17 完成安装（/opt/homebrew/bin/kotlin-lsp + 官方插件）；本轮清单基于静态源码与运行时取证，未使用 LSP 诊断产出条目，不计入火力覆盖。已装但未用于本轮（面向 Web 动效/交互或流程型）的 `break-ui`、`emil-design-eng`、`review-animations`、`improve-animations`、`find-animation-opportunities`、`interrupt-ui`、`gestures`、`changelog`、`delegation`、`grounded-writing`、`implement-with-subagents`、`lead-task`、`release-kotlin-library`、`shepherd`、`using-chrisbanes-skills`、`jetpack-compose-audit` 详见附录脚注。

## 清单正文

---

<a id="domain-01-ds"></a>

# 01 设计系统与 Material 3 审计清单

> 审计日期：2026-12-17。范围：`docs/design-system.md`、`docs/design-assets/contrast-matrix.md`、`app/src/main/java/com/liyifan/oneframe/ui/theme/*`、`ui/components/*` 与全部屏幕源码、`res/values*/themes.xml`、`widget_colors.xml`。只读审计，不修改源码。已在本轮 commit `b4a7e61` 修复的点不列为缺陷。

## [DS-01] 继续观看 Hero 顶部文字与强调色圆点在亮缩略图上跌破对比度
- 合并记录：已合并去重重复条目 A11Y-50
- 优先级：P1
- 类别：Color tokens / Accessibility
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:136-141`（遮罩 0.52→0.16→0.36→0.9）、`:153-163`（圆点用 `appColors.accent`、标题白字）、`:167-171`（已看百分比白色 0.88）；`app/src/main/java/com/liyifan/oneframe/ui/theme/Color.kt:224-225`（已有 `overlayAccent`）
- 现状与影响：白底缩略图在顶部约 24dp 处遮罩仅约 0.36，合成背景约 `#A3A3A3`；白字对比约 2.5:1（<4.5:1），浅色主题 `accent` 圆点在 Paper/Moon/Rose 上约 2.5–2.8:1（<3:1 非文本）。亮色画面时「继续观看」标签、已看百分比与状态圆点几乎不可读，浅色四套主题均触发。
- 优化建议：加深并重排遮罩色标（顶部 ≥0.65、正文区 ≥0.75，且保持单调）；圆点、激活进度、标题区文字统一改用 `overlayAccent(darkBackground = true)` 与白色 token；把浅色主题在纯白/中灰缩略图上的合成对比度加入自动测试。
- 技能依据：material-3 SKILL「MD3 Compliance Audit」Accessibility（verifies contrast 4.5:1/3:1）；accessibility-audit Pass 1 Contrast and color（含背景合成后的对比度）；WCAG 2.2 1.4.3、1.4.11。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [DS-02] 播放器视频顶栏与常驻标题在亮画面上对比度不足
- 合并记录：已合并去重重复条目 A11Y-48, A11Y-49
- 优先级：P1
- 类别：Color tokens / Accessibility
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:121-130`（顶部遮罩 0.46→0.14→透明，路径文字白色 0.78）、`:219-231`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:406-416`（底部渐隐从透明开始）、`:438-441`（常驻标题遮罩 0.42→透明）、`:447-463`（路径白色 0.78）
- 现状与影响：白帧顶部 0.46 遮罩合成约 `#8A8A8A`，白色 `titleSmall` 约 3.5:1（<4.5:1），白色 0.78 的 `bodySmall` 路径约 2.7:1；底部控制栏上沿从全透明过渡，进度/工具行文字在亮画面上同样可能低于 4.5:1。用户在明亮视频上难以辨认文件名、目录与时间。
- 优化建议：将顶部与底部遮罩改为移动端可读的固定深色底（顶栏区 ≥0.65、底部工具区 ≥0.75）或给文字加统一的文字阴影/描边 token；禁止白色 0.78 路径文字直接压在透明渐变上；补充白帧合成测试。
- 技能依据：material-3 references/color-system.md（surface 与内容配对需维持对比度）；accessibility-audit Pass 1；WCAG 2.2 1.4.3。
- 复核补回（R2A）：来源 A11Y-49——PlayerSeekBar 白色 thumb/active 位于底部透明渐变上沿时对比仅约 1.47:1，轨道 1.08:1。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [DS-03] 纯黑 OLED 样式缺失于 values-v27/v31，API 27+ 启动与导航栏回落父主题
- 合并记录：已合并去重重复条目 DSAD-18
- 优先级：P1
- 类别：Theming / 深色适配
- 证据：`app/src/main/res/values/themes.xml:99-109`（仅默认目录定义 `Theme.OneFrame.AmoledBlack` 与 Splash）；`app/src/main/res/values-v31/themes.xml:68-75`（止于 NightBerry，无 AmoledBlack；父 `Theme.OneFrame` 第 4-9 行设置 `android:windowSplashScreenBackground=@color/app_background` 即 `#FFFAFAFA`）；`app/src/main/res/values-v27/themes.xml:60-66`（同样缺失）
- 现状与影响：Android 12+ 使用纯黑 OLED 主题冷启动时，`Theme.OneFrame.AmoledBlack` 不含 `android:windowSplashScreenBackground`，继承 v31 父主题的亮白 `#FAFAFA` 启动背景，纯黑主题用户会看到白屏闪烁；API 27+ 缺少 `windowLightNavigationBar=false` 与 `colorEdgeEffect` 的限定覆盖，首帧导航栏与边缘效果可能按浅色默认呈现。
- 优化建议：在 `values-v27/themes.xml` 与 `values-v31/themes.xml` 同步补齐 `Theme.OneFrame.AmoledBlack`（含 `windowBackground`、`windowSplashScreenBackground=@color/startup_amoled_black`、`windowLightNavigationBar=false`、`colorEdgeEffect`）；增加资源测试校验 `AppThemeId.entries` 每个主题在 v27/v31 限定目录均有定义。
- 技能依据：material-3 SKILL「Theming」light/dark 与平台资源一致性；references/theming-and-dynamic-color.md；design-system-extract Phase 2 dark-mode values。
- 复核修订（R1F/R3）：colorEdgeEffect 已在 values/themes.xml:102 的 AmoledBlack 定义可解析；真实缺口为 v27 缺 windowLightNavigationBar=false 与 v31 缺 windowSplashScreenBackground=@color/startup_amoled_black（冷启动白屏）。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [DS-04] 媒体遮罩对比度测试只对纯黑校验，未覆盖真实半透明合成
- 合并记录：已合并去重重复条目 A11Y-53
- 优先级：P1
- 类别：Accessibility / Governance
- 证据：`app/src/test/java/com/liyifan/oneframe/ui/theme/PaletteContrastTest.kt:126-141`（`overlayAccent/overlayWarning` 只与 `Color.Black` 比较）；`docs/design-system.md:308`（验收声称「媒体遮罩对黑底 ≥4.5:1」）
- 现状与影响：`overlayAccent` 对纯黑全部 ≥4.5:1，但实际遮罩是黑色 alpha 叠加在缩略图/视频帧上，白帧下遮罩只有 0.14–0.52；DS-01、DS-02 的真实失败完全绕过门禁，后续调整遮罩透明度无法被机器拦截。
- 优化建议：在 `PaletteContrastTest` 增加遮罩合成矩阵：以 `#FFFFFF`、`#808080`、`#000000` 为底，按代码中每个 scrim/gradient stop alpha 合成后断言白字、`overlayAccent`、`overlayWarning` 对合成背景 ≥4.5:1（大号文字与图形 ≥3:1）；把遮罩色标提取为 token 供代码与测试共用。
- 技能依据：accessibility-audit Pass 1「Compute ratios from resolved token values, including dark mode and hover or disabled states」；shackles_constitution「可机械判定的约束下沉为测试门禁」。
- 复核补回（R2A）：来源 A11Y-53——遮罩合成矩阵需同时覆盖 Widget 进度条与播放器进度条。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [DS-05] 对比度门禁漏测 surfaceElevated/surfaceHigh 等配对，多主题已不达标
- 合并记录：已合并去重重复条目 DS-05
- 优先级：P1
- 类别：Color tokens / Governance
- 证据：`app/src/test/java/com/liyifan/oneframe/ui/theme/PaletteContrastTest.kt:31-50`（warning/error 只测 background 与 surface；未测 surfaceElevated/surfaceHigh、textTertiary/surfaceHigh、onError/error）；`app/src/main/java/com/liyifan/oneframe/ui/theme/Color.kt:205-217`（高对比模式 `accentContainer=surfaceHigh`）
- 现状与影响：按现色板计算，`warning/surfaceHigh` 在 ZincLight 3.96、Paper 4.03、Moon 4.33、Rose 4.08；`error/surfaceHigh` 在 Paper 4.44；`textTertiary/surfaceHigh` 在 Paper 4.34、Moon 4.02、Rose 3.87、Pine 4.45；高对比模式 `accent/accentContainer`（surfaceHigh）在 Paper 4.29、Pine 3.73。一旦 warning/error/强调文字用于 `surfaceHigh` 容器或高对比页面，即跌破 4.5:1 且门禁放行。
- 优化建议：将 `warning`、`error`、`textTertiary`、`accent` 对 `surfaceElevated`/`surfaceHigh` 以及 `onError/error`、高对比模式全量配对加入 `PaletteContrastTest`；修复未达标配色（表面容器改用可读前景或调整色阶）。
- 技能依据：material-3 references/color-system.md（tonal pairing）；accessibility-audit Pass 1；WCAG 2.2 1.4.3。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [DS-06] 40+ 处裸 Material3 IconButton 未叠加统一焦点环
- 合并记录：已合并去重重复条目 A11Y-06, CP-47, SLOP-12, TV-07
- 优先级：P1
- 类别：Components / Accessibility
- 证据：`rg -n '\bIconButton\(' app/src/main/java/com/liyifan/oneframe/ui` 命中 41 处；仅 `ui/components/AppFocusIconButton.kt:18-43`、`ui/components/AppTopBar.kt:87-96` 显式叠加 `AppFocusIndication`；其余分布在 `ui/home/HomeScreen.kt:196-231`、`ui/folder/FolderScreen.kt:360-420`、`ui/importflow/ImportScreen.kt:290-312`、`ui/search/SearchResults.kt:216-235`、`ui/history/HistoryScreen.kt:560-585`、`ui/tags/TagsComponents.kt:164-186`、`ui/favorites/FavoritesComponents.kt:275-295`、`ui/home/NetworkMediaDialog.kt:339-367` 等
- 现状与影响：Material3 的 `IconButton` 使用内置 ripple，不读取 `LocalIndication` 中的 `AppFocusIndication`；键盘/TV 遥控器聚焦首页顶栏搜索/设置/导入、目录搜索/排序/视图、历史与收藏的行内操作时看不到焦点环，与播放器内 `AppFocusIconButton` 行为不一致。
- 优化建议：把 `AppFocusIconButton` 提升为所有页面顶栏与行内操作按钮的唯一图标按钮组件（或提供统一 `Modifier.appFocusRing` 包装）；在 `AccessibilityGateTest` 增加规则：除白名单外禁止裸 `IconButton`，或要求相邻出现 `appFocusRing`/`AppFocusIconButton`。
- 技能依据：material-3 SKILL「MD3 Compliance Audit」Accessibility（focus order/visible focus）；accessibility-audit Pass 3「A visible focus indicator, never removed without a replacement」；chrisbanes compose-focus-navigation。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.4）


## [DS-07] 可点击 Surface / TextButton 等 Material3 组件完全绕过全局焦点环
- 优先级：P1
- 类别：Components / Accessibility
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:105-121`（仅把 `AppFocusIndication` 注入 `LocalIndication`，注释自述「不触碰 Material3 组件自带的 ripple」）；`ui/home/HomeComponents.kt:308-314`（FolderTile `Surface(onClick)`）；`ui/home/HomeComponents.kt:235-241`（Hero「下一个」）；`ui/settings/SettingsScreen.kt:803-810`（SettingsCategoryRow）；`ui/settings/SettingsResetSection.kt:124-137`；`ui/player/PlayerSettingsSheet.kt:400-407`；16 处 `AlertDialog` 的 `TextButton` 均未叠加焦点环
- 现状与影响：Material3 `Surface(onClick)`/`TextButton` 使用内置 ripple，不消费 `LocalIndication`；D-pad/TV 与键盘用户在首页文件夹卡、设置分类卡、重置按钮、恢复默认、对话框确认/取消、播放器工具卡上没有任何可见焦点指示。文档宣称的「全局 AppFocusIndication」只覆盖 foundation `clickable/selectable/toggleable`。
- 优化建议：抽象 `AppClickableSurface` / `AppTextButton` 包装并把 `AppFocusIndication` 作为显式 indication 叠加（保留 ripple 时 `drawPressOverlay=false`）；或将 `LocalRippleConfiguration` 统一替换为自定义 Indication；在门禁测试扫描 `Surface(onClick`、`TextButton(` 是否带焦点环。
- 技能依据：material-3 SKILL「MD3 Compliance Audit」Accessibility；accessibility-audit Pass 3；Theme.kt 自述的焦点策略一致性。
- 合并记录：原 A11Y-06/TV-07 的 Surface/TextButton 部分已并入。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.4）


## [DS-08] 媒体卡片标签芯片与「+」按钮触控热区仅约 18–22dp
- 合并记录：已合并去重重复条目 DS-08, SLOP-16
- 优先级：P1
- 类别：Components / Accessibility
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaStatusIndicators.kt:125-154`（`labelSmall` 11sp + 上下 2dp → 高约 18dp，`clickable` 覆盖整颗芯片）、`:164-201`（「+」圆按钮同样 2dp 内边距）；调用处 `ui/folder/FolderMediaItems.kt:224-229`、`:393-397`、`ui/search/SearchResults.kt:227-235`、`ui/favorites/FavoritesComponents.kt:268-273`
- 现状与影响：标签芯片可点击进入打标签弹层，但热区高度/宽度远低于 48dp（甚至低于 24dp WCAG 最低值），且嵌套在整卡 `combinedClickable` 内，手指稍偏就播放媒体；TalkBack 也把极小的「+」读作无名称符号。
- 优化建议：给 `MediaTagChips` 增加至少 48dp 的可点击外框（视觉保持小芯片，热区通过 `minimumInteractiveComponentSize`/`clickable` 外层 padding 扩展，且与卡片点击分离）；「+」改为带 `contentDescription` 的 48dp `IconButton` 或把整块标签区收敛为单一 48dp 入口。
- 技能依据：accessibility-audit Pass 4「Targets at least 24 × 24 CSS px; aim for 44 × 44 on touch」；WCAG 2.2 2.5.8；material-3 SKILL Accessibility「touch targets ~48dp」。
- 复核修订（R3）：删去「TalkBack 把『+』读作无名称符号」；实际『+』读作「加号」但不表达添加标签动作（见 R1F-04）。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [DS-09] 继续观看 Hero 固定 184/168dp 高度，大字号下内容溢出
- 优先级：P1
- 类别：Layout / Typography
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:118-123`（`.height(if (isLandscape) 168.dp else 184.dp)`）；内部 `:146-261` 固定包含顶栏行、标题、进度行、48dp 按钮行
- 现状与影响：系统字体 2.0× 与应用倍率 1.3× 叠加后，标题 `headlineSmall` 与标签、按钮同步放大，Column `fillMaxSize` 在固定高度内只能挤压或裁切，底部按钮/进度可能被截断；这是设计文档 §9.1 自认待补的「固定高度卡片截断检查」场景。
- 优化建议：把 Hero 改为 `heightIn(min = 184.dp)` 或使用 `BoxWithConstraints`/自适应高度；大字号下将按钮行改为 `FlowRow`，标题 `maxLines` 与阴影/遮罩同步适配；为 2.0× 添加 Compose 截图/布局测试。
- 技能依据：material-3 references/typography-and-shape.md（typescale 与动态字体）；accessibility-audit Pass 1「Text resized to 200% and reflow without loss of content」；design-system-adoption 组件变体清单。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [DS-10] 主题卡标题与「浅色/深色」标注在大字号下重叠或断词
- 合并记录：已合并去重重复条目 RT-12
- 优先级：P1
- 类别：Typography / Layout
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:407-421`（标题 `weight(1f)` 无 `maxLines`/`overflow`，右侧 `labelSmall` 无收缩保护）；`:423-429`（描述 `maxLines=2`）；`:381`（预览固定 48dp）
- 现状与影响：第 4 轮模拟器在系统字体 2.0× 已观察到外观页主题卡文字断词并与「深色」标签重叠；长英文/中文主题名在 2 列卡片（约 150dp 宽）也会挤压。
- 优化建议：标题加 `maxLines=1 + TextOverflow.Ellipsis` 或让「浅色/深色」标签换行到下一行；在 `ScreenLayoutPolicy.themeGridColumns` 结合字体倍率回退单列/增加卡高；补充 1.4×/2.0× 主题网格截图测试。
- 技能依据：accessibility-audit Pass 1 200% reflow；material-3 references/typography-and-shape.md。
- 复核补回（R2A）：来源 RT-12——主题描述文字在 1.3× 字号已始终截断且无全文查看入口。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）

## [DS-12] 实色主按钮与选中芯片的焦点环外圈同色不可见
- 优先级：P1
- 类别：Accessibility / Components
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/AppFocusIndication.kt:166-193`（外圈 2dp `accentColor` + 内衬 1dp `onAccentColor`）；`ui/components/AppButtons.kt:61-74`（主按钮底色 `appColors.accent`）；`ui/components/ChoiceChip.kt:44-50`（选中底色 `appColors.accent`，LocalIndication 默认 12dp 焦点环）
- 现状与影响：在 accent 填充的按钮/选中芯片上，2dp accent 焦点环与背景同色完全消失，只剩 1dp `onAccent` 细线（且焦点环半径与 10dp 形状不匹配）；TV/键盘用户难以判断焦点位置，设计文档要求的 2dp+1dp 双色焦点环只兑现一半。
- 优化建议：给 `AppFocusIndication` 增加 `isFilled` 模式（如反转为 `onAccent` 2dp 外环 + `accent`/透明内衬或在外侧留 2dp offset 绘制对比色环）；按组件形状传入 `cornerRadius`；补充聚焦态截图的视觉基线。
- 技能依据：accessibility-audit Pass 3「A visible focus indicator」；material-3 SKILL Accessibility focus order；WCAG 2.2 2.4.7 / 2.4.11。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [DS-13] 播放器顶栏标题点击区最小高度 40dp，低于 48dp 触控基线
- 合并记录：已合并去重重复条目 A11Y-04, TV-37
- 优先级：P1
- 类别：Accessibility / Components
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:201-216`（`titleBlock` 使用 `heightIn(min = 40.dp)` 且整体 `clickable` 打开所在目录）
- 现状与影响：视频/音频页顶栏的文件名与路径可点击跳转目录，但单行场景下点击区域仅 12dp padding + 40dp 下限；手指或遥控器容易点空，且与同栏 48dp 返回按钮不一致。
- 优化建议：将 `heightIn(min = 48.dp)` 或把可点击范围扩展到整行/整块 48dp 区域；`clip` 与焦点环圆角改为与 `shapes.extraSmall` 一致；保留 `semantics` 点击标签。
- 技能依据：accessibility-audit Pass 4「Targets at least 24 × 24, aim 44 × 44」；material-3 SKILL Accessibility「touch targets ~48dp」；design-system.md §4.3「触控目标 48dp」。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [DS-14] 浅色主题 Hero 主 CTA 在暗遮罩上使用深色 accent，按钮边界消失
- 优先级：P1
- 类别：Color tokens / Accessibility
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:229-233`（`AppPrimaryButton` 在 Hero 内复用主题 accent）；`ui/components/AppButtons.kt:69-70`（底色 `appColors.accent`）；`ui/theme/Color.kt:87,147,167` 等浅色主题 accent 为深色；`Color.kt:224-225` 已有 `overlayAccent` 但未使用
- 现状与影响：Paper/Moon/Rose 的深色 accent 按钮放在被压暗的缩略图上，按钮填充与暗底对比约 1.5–2.8:1（<3:1），主操作反而比旁边半透明「下一个」更不显眼，违背「一屏一个主操作焦点」与媒体遮罩提亮规则。
- 优化建议：为媒体遮罩上的主按钮提供 `overlayPrimary` 变体（浅色主题用白色底 + `PlayIconInk` 文字，深色主题保持 accent）或整体用白色主按钮；把 `overlayAccent/overlayOnAccent/overlaySurface` 补入 `MediaOverlayTokens`。
- 技能依据：material-3 references/color-system.md（on-accent 配对与对比度）；accessibility-audit Pass 1 非文本 3:1；WCAG 2.2 1.4.11。
- 复核修订（R1F/R3）：按钮区遮罩 alpha≈0.55 时对比约 1.32–1.51:1（0.9 底边才 2.45–2.80:1），浅色四套全部失败。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [DS-15] `MediaOverlayTokens` 只有 1 个 token，40+ 处遮罩透明度裸写
- 合并记录：已合并去重重复条目 DSAD-01, SLOP-08
- 优先级：P2
- 类别：Color tokens / Components
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Color.kt:198-202`（仅 `PlayIconInk`）；`rg -n 'Color\.(Black|White)\.copy' app/src/main/java/com/liyifan/oneframe/ui` 约 46 处，例如 `ui/player/PlayerControls.kt:126-131,649,670,695`、`ui/player/PlayerScreenLayout.kt:413-414,440,474`、`ui/player/PlayerLockOverlay.kt:158,187,210,232`、`ui/player/PlayerStateViews.kt:71,153`、`ui/components/MediaBadges.kt:35,52`、`ui/components/PlayerSeekBar.kt:121-123`、`ui/home/HomeComponents.kt:138-141,238,351`、`ui/folder/FolderMediaItems.kt:207,400`、`ui/history/HistoryScreen.kt:528`
- 现状与影响：alpha 值出现 0.14/0.16/0.2/0.24/0.3/0.32/0.36/0.4/0.42/0.45/0.46/0.52/0.56/0.64/0.68/0.7/0.72/0.76/0.78/0.82/0.84/0.86/0.88/0.9 等二十余档，同一语义（视频遮罩、角标底、进度轨、锁徽标）在不同页面深浅不一，无法统一审计对比度；`DesignSystemGateTest.kt:48-62` 只禁 `Color(0x...)`，放行 `Color.Black/White`。
- 优化建议：扩充 `MediaOverlayTokens`（scrimTop/Bottom、badgeScrim、controlScrim、track、bufferedTrack、overlayTextPrimary/Secondary）并规定少量 alpha 档位；把 `Color.Black/White.copy` 纳入静态门禁白名单；遮罩 token 与对比度测试共用。
- 技能依据：design-system-extract Phase 2「Consolidate near-duplicates, propose canonical value」；design-system-adoption Phase 2 token adoption；shackles_constitution 可执行约束。
- 状态：已修复（v0.9.33 复核：Color.kt 扩展 MediaOverlayTokens 30+ 遮罩/文本 token，MediaOverlayTokensGateTest 校验引用与对比度；非 token 的 Black/White.copy 仅余个别处）

## [DS-17] 系统高对比度设置只在首次组合读取一次，运行中切换不生效
- 合并记录：已合并去重重复条目 DS-17, AND-57, CP-90
- 优先级：P2
- 类别：Theming / Accessibility
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:82-95`（`remember(context)` 内读取 `Settings.Secure/Global.getInt(high_text_contrast_enabled)`，无 `ContentObserver`、无 key 变化）
- 现状与影响：用户从系统设置开启/关闭高对比文字后返回应用，`OneFrameTheme` 不会重组刷新，`withHighContrast` 仍保持旧值，必须杀进程或销毁 Activity 才生效；「高对比模式」开关实际是启动快照。
- 优化建议：用 `DisposableEffect` + `ContentObserver` 监听对应 Uri，把结果写入 `mutableStateOf`；或在 Activity `onResume` 重新读取；把读取逻辑封装为 `rememberHighTextContrastState()` 并测试状态变化。
- 技能依据：material-3 references/theming-and-dynamic-color.md（用户对比度偏好响应）；accessibility-audit Phase 3 对比度状态。
- 状态：已修复（v0.9.6：动态监听系统高对比度设置）

## [DS-18] `ColorScheme.outline` 映射低对比装饰色而非交互控件边框，Material3 默认边框全部失效
- 优先级：P2
- 类别：Theming / Color tokens
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Color.kt:220-221`（`controlBorder = textTertiary` ≥3:1）与 `:302`（`outline = outline`）；`docs/design-system.md:106-107`（明确 `outline` 是低对比装饰轮廓，不可用于控件描边）；M3 组件默认 `OutlinedTextField`/`OutlinedButton` 边框读取 `colorScheme.outline`
- 现状与影响：目前每个输入框都手动覆盖 `unfocusedBorderColor = controlBorder` 才避免低对比边框；一旦新增任何未覆盖的 Material3 组件（OutlinedButton、DatePicker、默认 OutlinedTextField），就会拿到 1.2–1.8:1 的装饰 outline，违反非文本 3:1 对比要求。
- 优化建议：在 `toColorScheme()` 中把 `outline = controlBorder`，另设 `outlineVariant = borderSubtle`；若需保留低对比装饰色，可用 `surfaceVariant` 或私有 token，不要占用 M3 `outline` 语义角色。
- 技能依据：material-3 SKILL「Color Tokens」`outline` 用于重要边界（text field borders）、`outline-variant` 用于分割线；references/color-system.md。
- 复核修订（R1F/R3）：outline 对 surface 实测 1.27–2.01:1；controlBorder 对全部表面 ≥3:1。
- 状态：已修复（v0.9.6：outline/outlineVariant 映射控件边框与装饰边框并加对比度测试）

## [DS-19] `ColorScheme` 多个角色被折叠，Material3 组件默认语义失真
- 合并记录：已合并去重重复条目 DSAD-15
- 优先级：P2
- 类别：Theming / Color tokens
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Color.kt:277-284`（`secondary`/`tertiary` 均等于 `accent`，`secondaryContainer = surfaceHigh`）、`:306-307`（`errorContainer = surfaceHigh`、`onErrorContainer = textPrimary`）、`:291`（`surfaceTint = surface` 禁用色调抬升）
- 现状与影响：任何依赖 `secondaryContainer`/`tertiaryContainer`/`errorContainer` 的 Material3 组件（如 NavigationRailItem 默认 indicator、Chip、Dialog 错误态、Badge）失去层级区分；例如 `HomeNavigationRail.kt:43-81` 后四项未显式给 indicatorColor 时默认用 `secondaryContainer=surfaceHigh`，与第一项 `accentContainer` 不一致；`errorContainer` 变成中性灰，错误语义退化。
- 优化建议：至少为 `secondaryContainer`、`tertiaryContainer`、`errorContainer/onErrorContainer` 提供独立且通过对比度的语义色（可基于 accent/error 派生容器）；为 `toColorScheme` 增加角色断言测试（例如 errorContainer 必须与 surfaceHigh 不等、容器文字对比度 ≥4.5）。
- 技能依据：material-3 SKILL「Color Tokens」角色配对；references/color-system.md；design-system-extract Phase 3 两层 token。
- 状态：已修复（v0.9.6：次要/第三/错误容器角色独立混色派生并保对比度）

## [DS-20] 桌面 Widget 配色硬编码为 Zinc/Paper，不随九套主题
- 优先级：P2
- 类别：Theming / Color tokens
- 证据：`app/src/main/res/values/widget_colors.xml:3-9`（背景 `#FAFAFA`、标题 `#18181B` 为 ZincLight；`widget_progress` 为 `#FFAD3622` 宣纸朱砂红；`widget_updated` `#FF71717A` 不在任何调色板）；`app/src/main/res/values-night/widget_colors.xml:3-9`（固定 ZincDark）；仓库主题九套见 `Color.kt:39-249`
- 现状与影响：用户选 Ink Gilt/Pine Persimmon/Night Berry/纯黑 OLED 时桌面小组件始终是 Zinc 或亮底 + 朱砂红进度，与 App 内主题割裂；`widget_updated` 偏离 ZincLight 的 `textTertiary #52525B`。浅色进度用朱砂红无来源说明，默认主题却是近黑 accent。
- 优化建议：为 Widget 提供可随 `settings.themeId` 切换的 RemoteViews 配色（按当前主题写入背景/文字/进度色，至少导出与 `AppColors` 对应的颜色资源并由测试校验映射）；或者明确文档声明 Widget 固定跟随系统深浅，但将进度色统一为 Zinc accent。
- 技能依据：material-3 SKILL「Theming」主题一致性；design-system-extract Phase 2 dark-mode values；design-system.md 九套主题唯一事实源。
- 状态：已修复（v0.9.33 复核：WidgetThemeStyle.kt 按九套主题映射背景/文字/图标/进度色，九份 widget_background_*.xml 就绪；ContinueWatchingWidgetProvider.kt:85 动态取色）

## [DS-21] Snackbar 使用 `surfaceElevated` 容器，在浅/深底上与页面几乎融为一体
- 优先级：P2
- 类别：Color tokens / Elevation
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppSnackbarHost.kt:24-32`（`containerColor = appColors.surfaceElevated`）；背景 `background` 与 `surfaceElevated` 对比：ZincLight `#F4F4F5`/`#FAFAFA` ≈1.07:1，ZincDark `#18181B`/`#09090B` ≈1.12:1；`AppTooltip.kt:37-38` 正确使用 `inverseSurface/inverseOnSurface`
- 现状与影响：导入结果、撤销移除、备份结果等瞬时反馈只在底部出现一条与卡片底色几乎相同的浮层，暗色主题下边界只能靠平台阴影，用户容易错过；与同一应用内 Tooltip 的反色策略不一致。
- 优化建议：Snackbar 改用 `inverseSurface/inverseOnSurface`（并补 `inversePrimary` 操作色）或加 1dp `controlBorder` 描边并提高容器与背景的明度差；把 Snackbar 容器对比加入对比度测试。
- 技能依据：material-3 SKILL「Color Tokens」`inverse-surface/on-surface` 用于对比元素（snackbars）；references/color-system.md。
- 状态：已修复（v0.9.6：Snackbar 改用反色表面配对）

## [DS-23] 圆角字面量脱离 `AppShapes`，出现 8dp/4dp/3dp 等阶外值
- 合并记录：已合并去重重复条目 DSAD-03
- 优先级：P2
- 类别：Shape
- 证据：`ui/components/PlayerSeekBar.kt:314`（`RoundedCornerShape(8.dp)` 气泡）、`:328`（`6.dp`）；`ui/update/UpdatePrompt.kt:331`（`RoundedCornerShape(Spacing.s4)` = 4dp）、`:379`（`3.dp`）；`ui/components/MediaThumbnail.kt:52`（`12.dp` 默认）；`ui/components/MediaBadges.kt:36`（`6.dp`）；`ui/importflow/ImportComponents.kt:171,200-207`（`GroupedCornerRadius = 12.dp`）；`ui/settings/SettingsComponents.kt:447`（`6.dp`）；`ui/player/PlayerSheetCommon.kt:28`（`6.dp`）
- 现状与影响：`AppShapes` 阶梯为 6/10/12/16/24dp，但 8dp 气泡角、3dp 进度条圆角等不在体系内；主题调整圆角时这些组件不会跟随，且 3dp/4dp 圆角在 6dp 高进度条上视觉不一致。
- 优化建议：全部改为 `MaterialTheme.shapes.*` 或新增 `AppShapes`/`ComponentTokens` 命名 token；对 `RoundedCornerShape(` 字面量加门禁；进度条圆角用 `CircleShape`/`RoundedCornerShape(percent=50)`。
- 技能依据：material-3 SKILL「Anti-Patterns」Use shape tokens / Shape 审计「avoid magic numbers」；design-system-extract Phase 2 radii。
- 状态：已修复（v0.9.33 复核：全 ui 非 theme 目录 RoundedCornerShape 数字字面量 grep 为 0，圆角改走 AppShapes/ComponentTokens）

## [DS-24] 按钮与芯片形状偏离 Material 3 规范（10dp 而非 full/pill）
- 优先级：P2
- 类别：Shape / Components
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/ComponentTokens.kt:29-30`（`ButtonCornerRadius = 10.dp`）；`ui/components/AppButtons.kt:68,131`（`MaterialTheme.shapes.small` 10dp）；`ui/components/ChoiceChip.kt:40`（默认 `shapes.small` 10dp）；`ui/theme/Type.kt:113-119`（shapes 6/10/12/16/24）
- 现状与影响：Material 3 按钮默认 `shapes.full`（胶囊），芯片默认 8dp（`shapes.small`）或 full；当前 10dp 按钮/芯片与 M3 Dialog 24dp、M3 TextButton 默认形状混用，形成 shadcn 式圆角 + Material 弹层外壳的混合语言，也是「Web 感」来源之一。
- 优化建议：二选一并写入设计规范：要么把按钮/芯片对齐 M3（按钮 `CircleShape`/full，芯片 8dp），要么明确记录「自建 shadcn 表面语言」的偏离理由，并让 `AppDialog/AppMenu` 等 M3 组件形状也统一到同一阶梯。
- 技能依据：material-3 SKILL「MD3 Compliance Audit」Shape「Buttons: full; cards: medium; avoid magic numbers」；references/typography-and-shape.md。
- 状态：已修复（v0.9.33 复核：docs/design-system.md:55,215-220,238 明确 shadcn 表面语言，按钮/芯片 10dp shapes.small 已写入规范）

## [DS-25] 设置页出现卡片套卡片，违反设计禁忌
- 优先级：P2
- 类别：Components / Layout
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsLibraryStatsSection.kt:207-213`（`StatTile` 在 `SettingsCard` 内再画 Surface + 1dp 边框）；`ui/settings/SettingsResetSection.kt:124-137`（重置按钮 Surface 嵌套在 `SettingsCard` 内）；`docs/design-system.md:65`（「禁止卡片套卡片」）
- 现状与影响：设置页媒体库统计与高级设置里同一信息出现双层边框/双层圆角，违反设计系统明文规则，也削弱 `surface`/`surfaceElevated` 色阶的层次意义。
- 优化建议：`SettingsCard` 内的统计块改用无边框 `surfaceElevated` 区块或纯文本网格；重置按钮改为无外框的 `AppSecondaryButton` 危险变体；在 Review 清单/截图测试中覆盖设置子页。
- 技能依据：design-system.md §1.3 设计禁忌；material-3 references/component-catalog.md Card/List containment。
- 状态：已修复（v0.9.7：设置页去除卡片套卡片嵌套 Surface）

## [DS-26] OutlinedTextField 配色配置复制 8 份，无共享输入框组件
- 合并记录：已合并去重重复条目 DSAD-05, DSAD-11
- 优先级：P2
- 类别：Components / Design system adoption
- 证据：8 处独立 `OutlinedTextFieldDefaults.colors(...)`：`ui/search/SearchScreen.kt:483-497`、`ui/folder/RenameMediaDialog.kt:128-142`、`ui/importflow/ImportSearchBar.kt:109-123`、`ui/folder/FolderSearchBar.kt:119-133`、`ui/tags/TagsComponents.kt:193-207`、`ui/home/NetworkMediaDialog.kt:178-192`、`ui/home/HomeDialogs.kt:231-245`、`ui/folder/FolderTagDialog.kt:193-207`；`ui/tags/TagsScreen.kt` 另复用 `tagFieldColors()`
- 现状与影响：输入框的边框、占位、光标、图标色靠复制维护；新增字段易漏配 `errorBorderColor`/`disabled` 色；搜索框与对话框字段的 leading/trailing icon 配色已出现差异，主题微调需要改 8 处。
- 优化建议：在 `ui/components` 新增 `AppOutlinedTextField`（统一 shapes、颜色、error supporting text、语义标签）；所有搜索框/对话框输入框改用；门禁禁止页面直接调用 `OutlinedTextFieldDefaults.colors`。
- 技能依据：design-system-adoption Phase 3「Local look-alikes / forks」、Phase 4 候选组件、Phase 5 lint 防回归；material-3 references/component-catalog.md Text field。
- 状态：已修复（v0.9.33 复核：AppOutlinedTextField.kt 统一输入框已用于搜索/标签/重命名/网络弹窗等 10+ 处，页面无 OutlinedTextFieldDefaults.colors）

## [DS-27] 16 处 AlertDialog 模板复制，且一处漏设容器色
- 合并记录：已合并去重重复条目 CP-88, DSAD-04
- 优先级：P2
- 类别：Components / Design system adoption
- 证据：`rg -n '\bAlertDialog\(' app/src/main/java/com/liyifan/oneframe/ui | wc -l` = 16；绝大多数重复 `shape = MaterialTheme.shapes.extraLarge`、`containerColor = appColors.surfaceElevated`、`titleContentColor/textContentColor` 与 `TextButton` + 手动 `FontWeight.SemiBold`（如 `ui/home/HomeDialogs.kt:63-68`、`ui/history/HistoryScreen.kt:134-139`、`ui/update/UpdatePrompt.kt:104-109`）；`ui/folder/FolderControls.kt:680-684`（RemoveSelectedMediaDialog) 仅设 shape/title/text 色，未设 `containerColor`
- 现状与影响：按钮颜色、危险色、高度、圆角、加载禁用态在各弹窗间靠手写保持一致；`FolderControls` 弹窗当前依赖 `surfaceContainerHigh` 恰好映射到 `surfaceElevated` 才不出错，一旦 ColorScheme 重排就漂移；按钮普遍未统一 `heightIn(min=48dp)` 与焦点环。
- 优化建议：新增 `AppAlertDialog`/`AppConfirmDialog` 封装（标题/正文/确认/取消/危险态/loading/48dp 按钮/焦点环）；16 处迁移并删除本地颜色样板；门禁禁止新增裸 `AlertDialog`。
- 技能依据：design-system-adoption Phase 3/4/5；material-3 references/component-catalog.md Dialog。
- 状态：已修复（v0.9.9：核验弹窗已统一 AppAlertDialog 与容器色）

## [DS-28] 卡片容器重复实现且底色两套，层级语义不清
- 优先级：P2
- 类别：Components / Color tokens
- 证据：表面色 `surface` 版本：`ui/settings/SettingsComponents.kt:512-516`、`ui/about/AboutScreen.kt:247-251`、`:299-303`、`ui/update/UpdatePrompt.kt:348-352`；表面色 `surfaceElevated` 版本：`ui/player/PlayerSettingsSheet.kt:329-338`、`ui/history/HistoryScreen.kt:342-348`；均重复 `shapes.medium + 1dp borderSubtle + fillMaxWidth`
- 现状与影响：「卡片」在不同页面出现 surface 与 surfaceElevated 两种底色、内边距 12/16/20 混用，用户无法从视觉推断卡片的同级语义；未来改圆角或描边需改 6+ 处。
- 优化建议：建立 `AppCard`（surface 默认、`elevated` 变体）统一形状/描边/内边距；页面改用 `AppCard`，SettingsCard/AboutCard/SummaryCard 等别名收敛。
- 技能依据：design-system-adoption Phase 4「cards … appear at least three times without a DS component」；material-3 references/component-catalog.md Card。
- 状态：已修复（v0.9.33 复核：卡片统一 AppCardContainer.kt（surface/elevated 变体），Settings/History/Tags/Update 等已迁移；About/播放器改为分组列表无重复卡片）

## [DS-29] 标签筛选芯片与菜单项在四个页面各写一套
- 合并记录：已合并去重重复条目 DSAD-07
- 优先级：P2
- 类别：Components / Design system adoption
- 证据：`ui/folder/FolderControls.kt:196-250`、`ui/search/SearchFilterControls.kt:120-190`、`ui/history/HistoryFilterControls.kt:100-170`、`ui/favorites/FavoritesFilterControls.kt:88-150`
- 现状与影响：同一「标签：名称 / 全部标签 / 媒体数 / Check 高亮」交互在四页独立实现，文案前缀、48dp 高度、`stateDescription` 文案、空标签隐藏条件各自演化；修一次无障碍要改四遍，已出现 Search/History/Folder 芯片文案与高度不一致。
- 优化建议：抽成 `AppTagFilterChip(tags, selectedTagId, onSelect)` 纯展示组件（文案资源归并到 strings_components），四页替换；删除四份私有实现。
- 技能依据：design-system-adoption Phase 3/4「local look-alikes / forks」；DRY / 单一真相源。
- 状态：已修复（v0.9.33 复核：FilterChips.kt:103 TagFilterChip 共享实现，Favorites/Folder/Search/History 四页均调用）

## [DS-30] 排序菜单与播放队列菜单在目录/搜索/收藏重复实现
- 优先级：P2
- 类别：Components / Design system adoption
- 证据：排序菜单：`ui/folder/FolderControls.kt:283-470`、`ui/search/SearchSortMenu.kt:77-133`、`ui/favorites/FavoritesFilterControls.kt`（`FavoritesSortMenu`）；播放队列菜单：`ui/folder/FolderControls.kt:342-480`（PlayQueueMenu）、`ui/favorites/FavoritesFilterControls.kt`（FavoritesPlayQueueMenu）；`ui/search/SearchSortMenu.kt:11-12` 注释自述「独立实现以隔离包边界」
- 现状与影响：菜单项高度、选中 Check 语义、禁用态与 stateDescription 各写一套，三页排序菜单外观/焦点行为需同步维护；包边界不是复制组件的理由，共享组件已位于 `ui/components`。
- 优化建议：把排序菜单抽为 `AppSortMenu(fields, direction, onField, onDirection)`，把「播放全部/随机/导出」抽为 `AppPlayQueueMenu`，各页只传回调与字段集；删除私有副本。
- 技能依据：design-system-adoption Phase 3/4/5；material-3 references/component-catalog.md Menu。
- 状态：已修复（v0.9.38 抽共享 AppSortMenu/AppPlayQueueMenu 并删除页面私有副本）

## [DS-31] 四个筛选芯片行在 `selectableGroup` 与 48dp 高度上不一致
- 合并记录（R2）：已合并 A11Y-10, UX-78（R2E：筛选芯片行缺 selectableGroup/一致高度同源）
- 优先级：P2
- 类别：Components / Accessibility
- 证据：Search：`ui/search/SearchFilterControls.kt:65-108`（无 `selectableGroup`，显式 48dp）；Folder：`ui/folder/FolderControls.kt:266-335`（无 `selectableGroup`，未设 48dp，默认 44dp）；History：`ui/history/HistoryFilterControls.kt:66-95`（有 `selectableGroup`，主体芯片未设 48dp）；Favorites：`ui/favorites/FavoritesComponents.kt:73-126`（有 `selectableGroup` + 48dp）
- 现状与影响：同为横向单选筛选，TalkBack 是否按单选组播报随页面变化；触控高度在 44/48dp 间跳变，视觉密度不统一。
- 优化建议：抽象 `AppFilterChipRow` 统一 `selectableGroup`、`Role.RadioButton`、48dp 最小高度与间距；四页共用。
- 技能依据：accessibility-audit Pass 2/4（自定义 widget 使用正确语义模式、44–48 目标）；material-3 references/component-catalog.md Chips。
- 状态：已修复（v0.9.7：搜索/历史/目录筛选芯片组补 selectableGroup 与 48dp 高度）

## [DS-32] 设置页 6 组 ChoiceChip 单选组缺少 `selectableGroup`
- 合并记录（R2）：已合并 A11Y-12（R2E：设置页单选组缺 selectableGroup 同源）
- 优先级：P2
- 类别：Accessibility / Components
- 证据：缺失组：`ui/settings/SettingsScreen.kt:489-502`（双击步长）、`:560-571`（字幕大小）、`:585-596`（字幕背景）、`:755-766`（续播回退）、`ui/settings/SettingsComponents.kt:615-625`（长按倍速）、`:772-783`（语言偏好）；已加组：`SettingsComponents.kt:644,748`、`SubtitlePositionSection.kt:47`、`SubtitleColorSection.kt:47`、`PlayerOrientationSection.kt:47`
- 现状与影响：同一设置页内一半单选组有组语义、一半没有；TalkBack 在缺失组里逐个把每个芯片当独立 RadioButton，不播报「1/4」组位置，键盘左右键切换也不会按组管理。
- 优化建议：所有单选组统一包 `Modifier.selectableGroup()`；抽取 `SettingsChoiceRow` 封装自动加组语义与 48dp；加测试覆盖。
- 技能依据：accessibility-audit Pass 2/3；material-3 references/component-catalog.md Chips / Segmented button 语义。
- 复核补回（R2）：A11Y-12 ThemeGrid 缺失 selectableGroup 组。
- 状态：已修复（v0.9.7：设置页多组 ChoiceChip 补 selectableGroup）

## [DS-33] 播放器设置弹层自建 `SettingsCard`/`PlayerToolChip`，与全局设置组件分叉
- 合并记录：已合并去重重复条目 CP-25
- 优先级：P2
- 类别：Components / Design system adoption
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:329-338`（私有 `SettingsCard` 用 `surfaceElevated`，全局 `SettingsComponents.kt:512-516` 用 `surface`）；`:399-424`（`PlayerToolChip` 最小 44dp、自建 Surface 边框按钮，未复用 `AppSecondaryButton`/`ChoiceChip`）；`:355-397`（`PlayerSettingsRow` 独立实现 52dp 行/图标/Cevron）
- 现状与影响：同名「SettingsCard」在两处底色、内边距不同；工具芯片 44dp 低于 48dp 且不响应深浅强调色规范；同一类行控件未来改样式需两处维护。
- 优化建议：PlayerSettingsSheet 复用 `SettingsCard`/`SettingsRow`/`AppSecondaryButton`（或把共享卡片提升到 `ui/components`）；`PlayerToolChip` 改为 `ChoiceChip` 或 48dp `AppSecondaryButton` 变体；删私有副本。
- 技能依据：design-system-adoption Phase 3 forks、Phase 4 候选组件；material-3 references/component-catalog.md List/Button。
- 状态：已修复（v0.9.7：播放器设置弹层复用全局 SettingsCard/AppSecondaryButton）

## [DS-34] 按压反馈存在两套语言：自绘覆盖层 vs Material3 ripple
- 合并记录：已合并去重重复条目 DS-71
- 优先级：P2
- 类别：Motion / Components
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:105-121`（foundation 组件用 `AppFocusIndication` 按压覆盖层 16% accent + 12% onAccent）；`ui/theme/AppFocusIndication.kt:154-164`；`ui/components/AppFocusRing.kt:4`（Material3 组件保留 ripple）；Material3 `Surface(onClick)`/`IconButton`/`TextButton` 等使用内置 ripple
- 现状与影响：列表行、芯片、主题卡、文件夹行按下是「颜色叠加」，而按钮、对话框文字按钮、文件夹 Surface 卡、顶栏 IconButton 按下是「水波纹」；同屏相邻可点控件触感不一致，且部分 Android 平台感被削弱（Web 化）。
- 优化建议：统一按压反馈策略：要么全量使用 M3 ripple + 焦点环叠加，要么统一使用 flat overlay 并覆盖 M3 组件（自定义 indication/`LocalRippleConfiguration`）；写入设计规范并截图对比按压态。
- 技能依据：material-3 SKILL「Motion」「Anti-Patterns」组件状态一致性；design-system-adoption 组件一致性。
- 合并记录：原 SLOP-12 的按压反馈部分已并入。
- 状态：已修复（v0.9.38 统一 AppFocusIndication 16%+12% 按压覆盖层并禁用 ripple）

## [DS-35] `ChoiceChip` 最小高度 44dp，与全局 48dp 触控规则及其他页面 48dp 覆盖矛盾
- 合并记录：已合并去重重复条目 A11Y-01, CP-46, DS-35
- 优先级：P1
- 类别：Accessibility / Components
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/ComponentTokens.kt:18`（`ChipMinHeight = 44.dp`）；`ui/components/ChoiceChip.kt:55`；`docs/design-system.md:45`（写 48dp，括号例外 44dp）；`ui/search/SearchFilterControls.kt:90`、`ui/favorites/FavoritesComponents.kt:123`、`ui/history/HistoryFilterControls.kt:119` 额外强制 48dp，而 `ui/folder/FolderControls.kt:286-330`、`ui/settings/SettingsComponents.kt:617` 保持 44dp
- 现状与影响：同一种芯片在不同页面高度 44 或 48dp；44dp 不满足项目自定的 48dp 最小触控目标（也低于 M3 48dp 建议），仅满足 44dp 触摸建议下限；视觉密度与点击容错不一致。
- 优化建议：把 `ChipMinHeight` 提到 48dp（或 `ChoiceChip` 外层加 `minimumInteractiveComponentSize()` 保持视觉 44dp 但热区 48dp）；删除各页零散的 `heightIn(min=48.dp)`；同步更新设计文档例外说明。
- 技能依据：material-3 SKILL Accessibility「touch targets (~48dp)」；accessibility-audit Pass 4「aim 44×44 on touch」；design-system.md §4.3。
- 验收：对应设计系统门禁断言通过（PaletteContrastTest / DesignSystemGateTest / ThemeResourceConsistencyTest / AccessibilityGateTest 或模拟器截图与 theme-audit.sh --compare 基线），并在状态中记录证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [DS-36] 导航仅覆盖 ≥840dp 首页，MEDIUM 宽度与其它顶层页无自适应导航
- 合并记录：已合并去重重复条目 AND-02
- 优先级：P2
- 类别：Layout / Navigation
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:185-187`（仅 `widthClass == EXPANDED` 判定）、`:259-267` 与 `:296-304`（仅首页挂 `HomeNavigationRail`）；`domain/ScreenLayoutPolicy.kt:14-21`（COMPACT <600 / MEDIUM 600–840 / EXPANDED ≥840）；`ui/navigation/AppNavHost.kt` 为线性 NavHost，无全局导航容器
- 现状与影响：M3 指导 MEDIUM（600–839dp）应使用 Navigation Rail、COMPACT 可用 Navigation Bar；当前平板竖屏/折叠屏展开（600–839dp）仍用手机顶栏，首页需点多个顶栏图标，搜索/历史/收藏/设置页彼此不可直达只能返回；EXPANDED 下进入历史/收藏后 NavigationRail 消失。
- 优化建议：在 `Scaffold` 顶层按 WindowSizeClass 挂载 NavigationRail（MEDIUM+）或 NavigationBar（COMPACT）承载首页/搜索/历史/收藏/设置五个顶层目的地；二级页保留返回；首页顶栏改为低频操作。
- 技能依据：material-3 references/navigation-patterns.md（Navigation bar/rail per size class）、layout-and-responsive.md（5 window size classes）；material-3 SKILL Layout/Navigation 审计。
- 状态：已修复（v0.9.8：首页 NavigationRail 扩展到中等宽度）

## [DS-37] 仅设置与关于页限宽，搜索/历史/收藏/标签/隐藏/目录列表在宽屏无限拉伸
- 合并记录：已合并去重重复条目 AND-05
- 优先级：P2
- 类别：Layout
- 证据：`ScreenLayoutPolicy.contentMaxWidthDp` 仅被 `ui/settings/SettingsScreen.kt:321-329` 与 `ui/about/AboutScreen.kt:124-130` 使用；`ui/search/SearchScreen.kt:202-235`、`ui/history/HistoryScreen.kt:243-268`、`ui/favorites/FavoritesScreen.kt:150-210`、`ui/hidden/HiddenMediaScreen.kt:150-170`、`ui/tags/TagsScreen.kt:146-155`、`ui/folder/FolderContent.kt:180-300` 列表均 `fillMaxSize` 无最大宽度
- 现状与影响：在 1200dp+ 平板/桌面/横屏上，单行卡片、历史行、标签行被拉到满屏 1000dp+，阅读行宽过长、操作按钮被推到屏幕最右，违背 M3「Large/Extra-large 限制内容最大宽度 840–1040dp」。
- 优化建议：抽取 `AppContentContainer(maxWidthDp = 840)` 统一包裹设置/关于/搜索/历史/收藏/标签/隐藏/目录列表；播放器全屏场景除外。
- 技能依据：material-3 SKILL「Anti-Patterns」Stretch content to fill wide screens；references/layout-and-responsive.md。
- 状态：已修复（v0.9.7：搜索/历史/收藏/标签页宽屏限宽居中）

## [DS-38] 首页 NavigationRail 全部 `selected=false`，且混入一次性动作「导入」
- 合并记录：已合并去重重复条目 A11Y-37, SLOP-20, TV-42
- 优先级：P2
- 类别：Navigation
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeNavigationRail.kt:29-83`（五个 `NavigationRailItem` 全部 `selected = false`；第 73-82 行 `onImportClick` 为导入动作而非目的地；第一项 `NavigationRailItemDefaults.colors` 设置了永不生效的 selected 配色）
- 现状与影响：导航栏不表达当前所在页面，TalkBack 不播报「当前选中项」，键盘/遥控器无法知道焦点位于哪个目的地；「导入」是一次性流程，放进导航栏与「设置/历史」等目的地混淆；selected 配色成为死代码，且第二项起默认 indicator 走 `secondaryContainer=surfaceHigh` 与第一项 `accentContainer` 不一致。
- 优化建议：把 Rail 改为真正的顶层目的地并绑定 `selected = currentDestination == route`；「导入」移回顶栏/浮动操作或独立按钮；删除无效的 selected 配色。
- 技能依据：material-3 references/navigation-patterns.md（Navigation rail 语义与选中态）；material-3 SKILL Navigation 审计。
- 状态：已修复（v0.9.7：宽屏导航栏移除导入并正确标记选中项）

## [DS-39] 屏幕尺寸直接读 `LocalConfiguration.screenWidthDp`，未使用 WindowSizeClass
- 合并记录：已合并去重重复条目 AND-06
- 优先级：P2
- 类别：Layout
- 证据：`ui/home/HomeScreen.kt:184-187,278-281`、`ui/player/PlayerScreenLayout.kt:117-125`、`ui/player/PlayerControls.kt:136-138`、`ui/folder/FolderContent.kt:115-119` 均从 `LocalConfiguration.current` 取屏幕宽高；`ScreenLayoutPolicy` 只接收单点 `screenWidthDp`
- 现状与影响：多窗口、自由窗口、折叠屏悬停/展开时，屏幕级别 Configuration 与实际可用窗口尺寸可能不同步；布局列数、横竖屏音频封面与导航切换可能拿错尺寸，导致网格过挤或 Rail 不出现。
- 优化建议：迁移到 `calculateWindowSizeClass`/`WindowSizeClass` 或 `BoxWithConstraints` 的最大约束宽高；`ScreenLayoutPolicy` 改为接受窗口约束；补充折叠屏/分屏测试。
- 技能依据：material-3 references/layout-and-responsive.md（window size classes）；android adaptive / edge-to-edge 指南。
- 状态：已修复（v0.9.48 屏幕尺寸读取收敛到 ui/components/AppWindowSize.kt（宽度分级/横竖屏/最短边纯规则 + 门禁），设置与播放器不再直接读 LocalConfiguration）

## [DS-40] 所有退出动画共用「强减速」Emphasized 曲线，缺少 M3 退出加速曲线
- 优先级：P2
- 类别：Motion
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Motion.kt:37-40`（仅一个 `Emphasized = CubicBezierEasing(0.23f,1f,0.32f,1f)`）；`ui/navigation/AppNavHost.kt:152-162`（`exitTransition`/`popExitTransition` 也用 `MotionEasing.Emphasized`）；页面退出、弹层退出同理
- 现状与影响：Material 3 规范进入用 Emphasized decelerate（约 `(0.05,0.7,0.1,1)`），退出用 Emphasized accelerate（约 `(0.3,0,0.8,0.15)`）；当前退出也强减速，页面/遮罩退出显得拖沓，离开屏幕的物体不应在末尾减速。
- 优化建议：在 `MotionEasing` 增加 `EmphasizedDecelerate`/`EmphasizedAccelerate`/`Standard` 并对进入/退出分别使用；`DesignSystemGateTest` 保持禁止散落曲线；同步设计文档 §7。
- 技能依据：material-3 SKILL「Motion」表（Emphasized accelerate 200ms exit）；references/typography-and-shape.md Motion。
- 状态：已修复（v0.9.8：页面转场使用进入减速/退出加速曲线）

## [DS-41] 目录/收藏仍保留硬编码中文排序文案函数
- 合并记录：已合并去重重复条目 SLOP-30
- 优先级：P2
- 类别：Components / i18n
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:63-74`（`sortFieldLabel`/`sortDirectionLabel` 返回「名称/添加时间/升序」等）；`ui/favorites/FavoritesFilterControls.kt:48-62`（同款中文 + `"按${...}"`）；`ui/search/SearchSortMenu.kt` 已全部资源化
- 现状与影响：英文界面若调用这些函数会露出中文；且与同文件内的 `sortFieldLabelText` 资源映射形成双份排序词汇，修改排序字段名需同步两处。
- 优化建议：删除非 Composable 中文映射（如纯逻辑测试需要，改用 `@StringRes` 枚举或返回 `MediaSortField` 本身）；用 `strings_*` 资源统一；加 lint 门禁禁止 UI 包出现中文字符串字面量。
- 技能依据：design-system-extract 单一词汇/DRY；material-3 SKILL 文字角色；项目 `docs/copywriting-guide.md` 资源化约定。
- 状态：已修复（v0.9.6：移除目录硬编码中文排序文案函数）

## [DS-42] 恢复默认设置按钮自建 Surface 按钮，未复用 AppSecondaryButton/危险语义
- 优先级：P2
- 类别：Components / Accessibility
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsResetSection.kt:124-155`（`Surface(onClick, height(48.dp), color=surfaceElevated, contentColor=error, border=error/outline)` 自绘 Row）
- 现状与影响：该破坏性按钮没有加载态、没有共用焦点环（`Surface(onClick)` 走 ripple），固定 `height(48.dp)` 在大字号下会裁切；禁用边框使用装饰色 `outline`；与全局 `AppPrimaryButton/AppSecondaryButton` 的按压/焦点/加载反馈不一致。
- 优化建议：为共享按钮增加 `destructive` 变体（error 描边/文字 + `heightIn(min=48.dp)` + 焦点环 + loading），设置页直接复用；删除自建 Surface。
- 技能依据：design-system-adoption Phase 3 forks；material-3 references/component-catalog.md Button。
- 状态：已修复（v0.9.33 复核：SettingsResetSection.kt 改用共享 AppTextButton + error 边框/禁用 borderSubtle/heightIn(min=48dp)/stateDescription，焦点环统一）

## [DS-45] 资源 XML 中的色值未与 `Color.kt` 做一致性门禁
- 优先级：P2
- 类别：Governance / Theming
- 证据：`app/src/main/res/values/colors.xml:7-24`（手抄九套 startup 背景与 accent）；`values/widget_colors.xml` / `values-night/widget_colors.xml` 另手抄一套；`app/src/test/java/com/liyifan/oneframe/ui/theme/DesignSystemGateTest.kt:33-34,48-62` 只扫描 Kotlin 源码，不读 `res/`
- 现状与影响：Widget 已经出现 `#71717A`、`#AD3622` 等与九套主题不一致的色值（DS-20）；未来调整 `Color.kt` 调色板时，启动窗口、EdgeEffect、Widget 资源会静默过期，造成冷启动/桌面与 App 内主题色差。
- 优化建议：新增单测解析 `Color.kt` 与 `themes.xml`/`colors.xml`/`widget_colors.xml`，断言九套 startup/accent/Widget 色值与 `AppColors` 对应字段一致；资源由脚本生成或至少测试阻断漂移。
- 技能依据：design-system-extract Phase 1/3；shackles_constitution 形式化门禁。
- 复核补回（R2A）：来源 DSAD-18——XML 主题/启动色/小组件色与 Color.kt 双份维护证据。
- 合并记录：原 DSAD-18 的 XML/Kotlin 双份维护部分已并入。
- 状态：已修复（v0.9.6：新增主题色资源一致性门禁测试）

## [DS-47] 多处计数、百分比未启用等宽数字 `tabular()`
- 优先级：P3
- 类别：Typography
- 证据：`ui/components/SectionHeader.kt:47-54`（meta 数量 `bodySmall` 无 tabular）；`ui/components/MediaStatusIndicators.kt:102-106`（「观看中 45%」`labelSmall` 无 tabular）；`ui/settings/SettingsComponents.kt:138-145,191-198`（标签/隐藏数量 `labelMedium` 无 tabular）；`ui/favorites/FavoritesComponents.kt:115-124`（计数芯片文本未加 tabular）；`ui/tags/TagsScreen.kt:136-142`（标签总数副标题未加 tabular）；`ui/update/UpdatePrompt.kt:380-383`（直接用 `copy(fontFeatureSettings = "tnum")` 绕过 `tabular()`/`TabularNumberFeature`）
- 现状与影响：违反设计系统 §1.1 第 5 条；数字变化时宽度抖动，计数/百分比与同屏其他等宽数字不统一；硬编码 `"tnum"` 与 token 脱钩。
- 优化建议：所有含计数/百分比的 Text 样式统一 `.tabular()`；`UpdatePrompt` 改用 `.tabular()`；在代码评审/门禁中检查 `format` 含 `%d`/`%%` 的文本样式。
- 技能依据：design-system.md §1.1/§3；material-3 references/typography-and-shape.md（tabular/numeric 排版）。
- 状态：已修复（v0.9.7：计数与百分比启用 tabular 数字）

## [DS-48] 焦点环默认圆角 12dp 与 6dp/10dp 组件形状错位
- 合并记录：已合并去重重复条目 TV-41
- 优先级：P3
- 类别：Shape / Accessibility
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/AppFocusIndication.kt:31-36`（`CornerRadius = 12.dp`）；`ui/components/ChoiceChip.kt:40,46`（形状 10dp 但 LocalIndication 默认 12dp）；`ui/player/PlayerControls.kt:201-205`（标题 `extraSmall` 6dp，默认 12dp 焦点环）；`ui/player/PlayerControls.kt:613-618`（工具按钮 6dp）；`ui/settings/SettingsComponents.kt:114`（入口行 `shapes.small` 10dp 使用默认 12dp）
- 现状与影响：键盘/TV 聚焦时焦点环圆角比控件本身更圆，在 6dp 芯片/工具按钮/顶栏标题上出现明显「套圈」错位；也说明焦点环不是随组件形状自动派生。
- 优化建议：通过 CompositionLocal 或 `Modifier.appFocusRing(cornerRadius = shape)` 让每个组件传入真实形状圆角；`ChoiceChip`/入口行/标题/工具按钮显式传参；清理默认 12dp 兜底。
- 技能依据：material-3 references/typography-and-shape.md Shape tokens；accessibility-audit Pass 3 可见焦点。
- 状态：已修复（v0.9.33 复核：AppFocusDefaults.cornerRadiusFor + rememberAppFocusIndicationForShape 按 Shape 推导焦点环圆角，按钮/芯片/设置行/导入行均接入）

## [DS-50] 播放器队列/顶栏遗留大量死参数与超大签名
- 优先级：P3
- 类别：Components / API
- 证据：`ui/player/QueueSheet.kt:61-75`（15 个 `@Suppress("UNUSED_PARAMETER")` 旧参数）；`ui/player/PlayerControls.kt:98-117`（`onTimerClick`、`onCycleResize`、`onTracksClick`、`showQueue`、`onQueueClick` 不再渲染/调用）；`ui/player/PlayerSheets.kt:29-113`（`PlayerSheetsHost` 约 80 个可选参数）
- 现状与影响：注释称「仅为源码兼容」，但项目内无外部调用方；死参数扩大重构面、误导新组件调用者，也让 `QueueSheetContent` 签名与真实交互（仅循环/随机/列表）不一致。
- 优化建议：直接删除 QueueSheet 旧参数与 TopBarOverlay 旧回调，更新 `PlayerSheetsBinding`/调用处；把 `PlayerSheetsHost` 拆分为 `PlayerSheetsState` 数据类 + 分组回调接口；删除对应 L2/L3 描述。
- 技能依据：design-system-adoption「inventory components / eliminate drift」；KISS/YAGNI（CLAUDE 全局规范）。
- 状态：已修复（v0.9.38 删除 TopBarOverlay/PlayerBottomControls 死参数并同步调用与测试）

## [DS-51] 菜单阴影 3dp 为魔法数且与「无投影策略」例外边界不清
- 优先级：P3
- 类别：Elevation
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppDropdownMenu.kt:29-32`（`shape=medium`、`tonalElevation=0.dp`、`shadowElevation=3.dp`）；`docs/design-system.md:329-330`（全应用无投影，仅系统弹层/模态底部弹层保留平台阴影）；`:135`（M3 elevation 等级 2 为 3dp 菜单）
- 现状与影响：3dp 阴影与 M3 菜单高度一致，但未纳入任何 token，且规范只提到「底部弹层」例外未提 DropdownMenu；后续统一阴影/改无阴影策略需搜码。
- 优化建议：在 `ComponentTokens` 定义 `MenuShadowElevation`（并注明这是允许的 M3 菜单例外）；更新设计文档 §9.4 阴影例外清单包含 DropdownMenu/AlertDialog。
- 技能依据：material-3 SKILL Elevation（菜单 3dp tonal+shadow）；design-system-extract Phase 2 shadows。
- 状态：已修复（v0.9.33 复核：ComponentTokens.kt:103 新增 MenuShadowElevation 3dp，AppDropdownMenu.kt:102 引用）

## [DS-52] 主题卡选中勾选图标带独立内容描述，与父级单选语义重复
- 优先级：P3
- 类别：Accessibility / Components
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:373-403`（卡片 `selectable` 已暴露 RadioButton 选中态，内部 `Icon(contentDescription = "当前主题")`，未合并语义）
- 现状与影响：TalkBack 浏览主题网格时除「已选中」状态外还会额外读到一个非交互的「当前主题」节点，增加遍历噪音；该图标本质上只是选中态的视觉复述。
- 优化建议：把勾选 `Icon` 的 `contentDescription` 改为 `null`（装饰），选中状态继续由 `selectable(selected=...)` 播报；补充 Compose semantics 测试断言主题卡只有一个可访问节点且带 selected 状态。
- 技能依据：accessibility-audit Pass 2「Accessible names / decorative images」；material-3 references/component-catalog.md Radio/Selection。
- 状态：已修复（v0.9.8：主题卡选中图标改为装饰性描述）

## [DS-54] `MotionSpring` 定义但零使用，文档仍宣称弹簧物理
- 优先级：P3
- 类别：Motion
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Motion.kt:42-49`（`MotionSpring.Snappy/Smooth`）；全仓除 `Motion.kt` 与 `ui/theme/CLAUDE.md（原引行号越界，已按当前源码移除行号）` 外无任何引用（`rg -n 'MotionSpring' app/src/main/java` 只命中定义与文档）；`docs/design-system.md:288` 宣称「MotionSpring.Snappy/Smooth 弹簧」「可中断」
- 现状与影响：声称使用 M3 Expressive 弹簧物理但实际所有过渡都是 tween；死 token 误导审计/后续开发者；文档与代码真相不一致。
- 优化建议：选择其一：在按压/卡片/浮层位置过渡中真实使用 `MotionSpring`，或删除 `MotionSpring` 与文档宣称；若保留，增加 `DesignSystemGateTest` 验证至少存在使用点。
- 技能依据：material-3 SKILL「Motion」（spring-based motion physics）；shackles_constitution 无用规则代谢；GEB 纯真相律。
- 状态：已修复（v0.9.8：MotionSpring.Smooth 用于 BreadcrumbBar 自动滚动）

## [DS-55] 反馈/动效时长散落 `Motion.kt` 之外
- 优先级：P3
- 类别：Motion
- 证据：`ui/components/BreadcrumbBar.kt:53`（`delay(60L)`）；`ui/update/UpdatePrompt.kt:340`（`GLOBAL_BANNER_VISIBLE_MS = 6_000L`）；`ui/player/PlayerLockOverlay.kt:57`（`3_000L`）；`ui/player/PlayerScreenEffects.kt:294,346`（`delay(200L)`/`delay(500L)`）；`domain/PlayerControlMath.kt`（长按重复 350/150ms）；`ui/player/PlayerScreenEffects.kt` 中 HUD 1.1s/自动隐藏 3.5s
- 现状与影响：`Motion.kt` 自称唯一动效真相源，但 HUD 停留、自动收起、长按重复、面包屑滚动等待等交互时长分散在组件/domain；调统一节奏时漏改，设计文档 §7 数值也可能过期。
- 优化建议：将交互延迟/停留/自动隐藏时长归入 `MotionDuration` 或 `InteractionTiming` token（含 HUD、自动隐藏、长按重复、延迟加载），组件与 domain 共用；补测试锁定时长。
- 技能依据：design-system-extract Phase 2 Motion（durations/easing 单一来源）；shackles_constitution。
- 状态：已修复（v0.9.38 播放器延迟/动效时长统一归入 InteractionTiming 并门禁）

## [DS-56] 缩略图淡入使用默认缓动，与全局 `MotionEasing.Emphasized` 不一致
- 优先级：P3
- 类别：Motion
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaThumbnail.kt:84-88`（`tween(durationMillis = MotionDuration.Slow)` 未指定 easing，使用 Compose 默认 `FastOutSlowInEasing`；而 `AppTopBar`/`SettingsComponents`/`PlayerControls` 等显式 `MotionEasing.Emphasized`）
- 现状与影响：图片淡入曲线与页面/卡片动画曲线不同，视感节奏轻微割裂；`DesignSystemGateTest` 只检查数字 tween/自定义曲线，无法发现漏传 easing。
- 优化建议：统一传入 `easing = MotionEasing.Emphasized`（或新建 `MotionEasing.SoftEnter`）；给 `MediaThumbnail` 添加预览/截图测试；门禁要求 `tween(` 必须带 `easing = MotionEasing.*`（除有意默认）。
- 技能依据：material-3 references/typography-and-shape.md Motion 缓动体系；design-system.md §7。
- 状态：已修复（v0.9.33 复核：MediaThumbnail.kt:97 tween 显式传入 easing = MotionEasing.Emphasized）

## [DS-57] `MediaThumbnail` 默认圆角/图标尺寸裸写，调用方也散落 `iconSize=24.dp`
- 优先级：P3
- 类别：Components / Shape
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaThumbnail.kt:52-54`（`shape: Shape = RoundedCornerShape(12.dp)`、`iconSize: Dp = 28.dp`）；调用方 `ui/search/SearchResults.kt:173`、`ui/history/HistoryScreen.kt:515`、`ui/favorites/FavoritesComponents.kt:217`、`ui/folder/FolderMediaItems.kt:387`、`ui/importflow/ImportComponents.kt` 等传 `iconSize = 24.dp`
- 现状与影响：组件表面与形状 token 脱钩（12dp 应取 `MaterialTheme.shapes.medium`）；图标尺寸 24dp 应取 `AppIconSize.standard`/`AppIconSize.large`，但门禁漏检命名参数（ENG-48）。
- 优化建议：默认值改为 `MaterialTheme.shapes.medium`（或 `AppShapes.medium`）与 `AppIconSize.large`；调用方改用 `AppIconSize` 别名；移除裸 `24.dp`/`28.dp`。
- 技能依据：material-3 SKILL Shape 审计（shape tokens）；design-system-adoption Phase 2 token adoption。
- 状态：已修复（v0.9.33 复核：MediaThumbnail.kt:55-60 默认 MaterialTheme.shapes.medium 与 AppIconSize.s28；调用方无裸 iconSize=24.dp）

## [DS-58] DurationBadge 圆角与前景色使用裸值，未复用组件 token
- 优先级：P3
- 类别：Components / Shape
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaBadges.kt:33-44`（`RoundedCornerShape(6.dp)`、`Color.Black/White`）、`:52`（`trackColor = Color.White.copy(alpha=0.24f)`）、`:65`（`if (appColors.isLight) Color.White else appColors.accent`）
- 现状与影响：虽然媒体覆盖层允许固定黑白，但圆角应来自 `MaterialTheme.shapes.extraSmall`/`AppComponentTokens.BadgeRadius`；`PlaybackProgressBar` 与 `PlayerSeekBar`/`PlayerHudPill` 各自复制同一套覆盖层填充/轨道逻辑，改遮罩对比度需多处同步。
- 优化建议：`DurationBadge` 形状改用 `MaterialTheme.shapes.extraSmall`；将覆盖层进度条提取为 `OverlayProgressBar` 并统一使用 `MediaOverlayTokens`；`PlaybackProgressBar` 颜色决策仅在一处定义。
- 技能依据：material-3 SKILL Shape tokens / Anti-Patterns；design-system-extract Phase 3 consolidation。
- 状态：已修复（v0.9.33 复核：MediaBadges.kt:39-56 DurationBadge 使用 MediaOverlayTokens.BadgeScrim + shapes.extraSmall，进度条统一 AppLinearProgress/MediaOverlayTokens）

## [DS-61] 设计文档称未写入 `windowLightNavigationBar`，实际 v27/v31 已写入
- 优先级：P3
- 类别：Design docs drift / Theming
- 证据：`docs/design-system.md:126`（「`windowLightNavigationBar` 需要 API 27，未写入 values/themes.xml」）；实际 `app/src/main/res/values-v27/themes.xml:12-14,63` 与 `values-v31/themes.xml:8,10-11` 均写入 `windowLightNavigationBar`
- 现状与影响：文档否认的资源覆盖实际存在，且 DS-03 表明 v27/v31 的覆盖不完整（缺 AMOLED）；维护者按文档会误判启动导航栏处理逻辑。
- 优化建议：修正 §2.2 描述为「values-v27/v31 已为九套主题写入 windowLightNavigationBar，运行时由 MainActivity/edge-to-edge 同步」；与 DS-03 一起补全缺失主题。
- 技能依据：GEB 纯真相律；material-3 Theming 系统栏。
- 状态：已修复（v0.9.9：设计规范 §2.2 与 values-v27/v31 九套主题资源及运行时同步说明对齐）

## [DS-63] 进度气泡文档尺寸（76/112dp）与代码（188/176dp）不符
- 优先级：P3
- 类别：Design docs drift / Components
- 证据：`docs/design-system.md:213`（「76dp 时间气泡」）；`ui/components/CLAUDE.md（原引行号越界，已按当前源码移除行号）`（「传入 scrubPreview 时扩展为 112dp 帧缩略图 + 时间气泡」）；代码 `ui/components/PlayerSeekBar.kt:302`（`bubbleWidth = if (hasPreview) 188.dp else 76.dp`）、`:326-327`（缩略图 `width(176.dp).height(99.dp)`）；`ui/player/CLAUDE.md` 写 176×99dp
- 现状与影响：L2 文档给出了过时的 112dp 尺寸，与播放器 L2、设计规范和代码互相矛盾；后续改气泡尺寸无法确定基线。
- 优化建议：统一文档为「76dp 纯时间气泡 / 188dp 含 176×99dp 帧预览」，并把尺寸提取为 `PlayerSeekBar` 私有常量/组件 token 便于三处同步。
- 技能依据：GEB L2/L3 同构；material-3 references/component-catalog.md Slider/Tooltip。
- 状态：已修复（v0.9.9：设计规范同步 76dp 纯时间气泡 / 188dp 含 176×99dp 预览，并引用 AppComponentTokens）

## [DS-64] 设计规范 frontmatter 版本 2.1 与变更记录最新 2.3 不一致且顺序错乱
- 优先级：P3
- 类别：Design docs drift
- 证据：`docs/design-system.md:5`（`version: 2.1`）；`:352-357`（变更记录顺序 2.0 → 2.3 → 2.2 → 2.1，最新为 2.3）
- 现状与影响：唯一事实源的版本元数据失真，工具/评审无法判断当前规范版本；变更记录倒序，阅读时容易误读最新条目。
- 优化建议：frontmatter 更新为实际最新版本（或每次变更统一递增），变更记录改为时间/版本倒序（2.3 在前）；加脚本校验 frontmatter 版本与首行记录一致。
- 技能依据：GEB 纯真相律；文档元数据一致性。
- 状态：已修复（v0.9.9：设计规范版本 2.6 与变更记录倒序一致，并纳入 scripts/docs-gate.py 校验）

## [DS-65] `HomeNavigationRail.kt` L3 文件头仍写 Material Icons Rounded
- 优先级：P3
- 类别：Design docs drift / GEB L3
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeNavigationRail.kt:2`（「图标 Icons.Rounded（Search、History、Star、Settings、Add）」）；同文件 `:17,33,46,56,66,76` 实际全部使用 `AppIcons`
- 现状与影响：L3 文件头与代码依赖不符，违反 GEB L3 契约与「禁止混用图标风格」的单一事实描述；新 Agent 会误以为存在 Material Icons 依赖。
- 优化建议：更新 L3 `[INPUT]` 为 `ui.theme.AppIcons`，删除 Rounded 描述；全仓扫描其他遗留 `Icons.Rounded` 文案。
- 技能依据：GEB L3 文件头契约；AccessibilityGateTest 已禁止 Material 图标库。
- 状态：已修复（v0.9.7：HomeNavigationRail L3 文件头同步图标体系）

## [DS-66] 设计系统预览仅覆盖单一静态画廊，缺少弹层/输入/播放器焦点态
- 优先级：P3
- 类别：Design system governance
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/DesignSystemPreviews.kt:137-195`（9 套主题 + 1.4× 大字号共 10 个 @Preview，全部复用同一个 `DesignSystemPreviewContent` 静态组件栈）；未包含 Dialog、ModalBottomSheet、OutlinedTextField 错误态/大字号、播放器控制层、高对比模式、RTL
- 现状与影响：视觉回归依赖模拟器截图测试（4 屏 × 9 主题），但输入框、主题卡、对话框、底部弹层这些改动最频繁的组件没有可快速预览的 @Preview；设计系统评审成本高。
- 优化建议：补充组件级 @Preview（Dialog、Sheet、TextField 正常/错误/聚焦、ChoiceChip 组、高对比模式、RTL、2.0× 字号）；按组件分组；UI 截图测试增加这些关键态。
- 技能依据：material-3 SKILL Compose preview；design-system-extract Phase 5 报告与评审。
- 状态：已修复（v0.9.38 设计系统预览新增弹层/播放器焦点态/高对比预览）

## [DS-67] 网格列数公式忽略页面内边距与间距，宽屏实际瓦片低于 180dp 下限
- 合并记录：已合并去重重复条目 AND-04
- 优先级：P3
- 类别：Layout
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/ScreenLayoutPolicy.kt:43-44`（`maxOf(2, floor(widthDp / minTileWidthDp).toInt())`）；`ui/home/HomeScreen.kt:278-281` 与 `ui/folder/FolderContent.kt:115-119` 传入 `screenWidthDp` 与 180f；1280dp 时 7 列，扣除 `screenHorizontal` 32dp 与 6 个 12dp 间距后每列约 168dp < 180dp；320dp 时强制 2 列每列约 140dp
- 现状与影响：设计文档 §6.1/§9.5 声称每列 ≥180dp（320dp 最小两列为例外），宽屏实际列宽低于下限，缩略图更小、标题更易截断。
- 优化建议：列数按「可用宽度 = widthDp - 2*screenHorizontal - 间距」计算，或改用 `GridCells.Adaptive(minSize = 180.dp)`；明确 320dp 两列例外。
- 技能依据：material-3 references/layout-and-responsive.md（grid / breakpoints）；design-system.md §6.1。
- 状态：已修复（v0.9.8：网格列数公式扣除页面内边距与列间距）

## [DS-68] 首页骨架屏尺寸与真实 Hero/文件夹卡不一致，加载结束产生跳动
- 优先级：P3
- 类别：Layout / Motion
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/SkeletonPlaceholder.kt:52-67`（Hero 占位高 176dp，文件夹占位固定 140dp）；真实 Hero `ui/home/HomeComponents.kt:121` 竖屏 184dp、横屏 168dp；文件夹卡封面 `aspectRatio(1.9f)`，高度随列宽变化
- 现状与影响：本地数据加载 >180ms 时展示骨架，替换为真实内容时首屏高度跳变（fix layout shift）；横屏下差值更明显。
- 优化建议：骨架复用真实卡片的尺寸公式（184/168dp、列宽/1.9 比例），或用同一 `FolderTile` 布局加占位灰块；补截图/布局测试对比加载前后高度。
- 技能依据：material-3 Motion/加载状态一致性；fix-layout-shift 原则。
- 状态：已修复（v0.9.7：首页骨架屏比例与真实 Hero/文件夹卡对齐）

## [DS-69] 桌面 Widget 字号/字重未对齐 `AppTypography`
- 优先级：P3
- 类别：Typography / Theming
- 证据：`app/src/main/res/layout/widget_continue_watching.xml:37-40`（标题 15sp `bold`）；`ui/theme/Type.kt:62-68`（`titleSmall` 14sp SemiBold）；Widget 副标题 12sp 与 `bodySmall` 一致，底部时间 12sp；`widget_layout` 内边距 16/8/4dp
- 现状与影响：桌面组件标题比 App 内卡片标题更大且使用 Bold，与九套主题的排版语言不一致；RemoteViews 无法直接读取 Compose Typography，需要显式同步规范。
- 优化建议：统一为 14sp/12sp 并尽量使用 SemiBold（RemoteViews 仅支持 normal/bold，可评估 14sp bold 或保持 15sp 并写入设计规范例外）；在 `docs/design-system.md` 记录 Widget 排版与颜色映射表。
- 技能依据：material-3 references/typography-and-shape.md typescale；design-system-extract Typography。
- 状态：已修复（v0.9.8：挂件标题字号对齐 AppTypography）

## [DS-72] 主题切换瞬间系统栏图标与颜色动画不同步
- 优先级：P3
- 类别：Theming / Motion
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:31-67`（15 个颜色 180ms 动画，`:50` `isLight = target.isLight` 立即取目标值）；`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:324-333`（`palette` 直接取目标主题，`SideEffect` 立即切换 `isAppearanceLightStatusBars/NavigationBars` 并设置窗口底色）
- 现状与影响：浅色↔深色主题切换时系统栏图标与窗口底色瞬间变为目标值，而页面背景还在 180ms 中插值，短暂出现浅底浅图标/深底深图标的低对比闪烁。
- 优化建议：深/浅切换时禁用颜色插值或仅在同为浅色/同为深色主题间做 180ms 动画；系统栏明暗随动画结束（或设置窗口背景与 `isLight` 同步到过渡中点）；补主题切换录屏检查。
- 技能依据：material-3 references/theming-and-dynamic-color.md（theme transition 一致性）；accessibility-audit Pass 1 状态对比度。

---

## 已确认通过项

- **色板对比度**：`docs/design-assets/contrast-matrix.md` 九套主题 18 组核心 pairing 全部 ≥4.5:1，`PaletteContrastTest` 的 `AppThemeId.entries` 覆盖九套；`primary` 文本对 background/surface ≥7:1；控件边框、开关、媒体遮罩对纯黑达标（但遮罩合成与 elevated 配对有缺口，见 DS-04/DS-05）。
- **无蓝/青强调色与无蓝紫相位门禁**：`PaletteContrastTest.palettes_avoid_blue_accent_hues` 通过；九套主题均无冷蓝强调。
- **硬编码颜色**：`ui/theme` 之外无 `Color(0x...)` 字面量（`DesignSystemGateTest.hardcoded_color_literals_only_allowed_in_theme_package`）；但 `Color.Black/White.copy(alpha)` 遮罩未覆盖（见 DS-15）。
- **字体缩放**：`Type.kt` 是唯一 `sp` 来源；`FontScalePolicy.clampedThemeScale` 夹取 0.8–1.4 并与系统 `fontScale` 相乘；`DesignSystemPreviews` 提供 1.4× 预览；系统字体 1.3/1.5/2.0× 截图基线已归档（但固定高度/主题卡问题见 DS-09/DS-10）。
- **图标体系**：全仓统一 `AppIcons`（Lucide 描边），`AccessibilityGateTest` 禁止 Material 图标库导入；`Icon` 调用均声明 `contentDescription`。
- **形状/间距/组件 token**：`AppShapes` 5 档、`Spacing`/`AppSpacing` 4dp 阶梯、`ComponentTokens`/`AppList`/`AppCard`/`AppSettingsLayout`/`AppPlayerLayout` 已建立并被设置一级菜单强制引用；`AppFocusIconButton`、`AppTopBar`、`AppButtons`、`ChoiceChip`、`PlayerSeekBar` 均具备焦点/语义实现（缺口见 DS-06/07/12/48）。
- **顶部安全区与边缘到边缘**：`AppTopBar`、`PlayerTopBarOverlay`、常驻标题、`UpdateStatusBannerHost` 统一 `appTopSafeInsets()`；`DesignSystemGateTest` 禁止裸 `statusBarsPadding`；`MainActivity.enableEdgeToEdge` 与主题 `isLight` 同步系统栏图标（运行时切换瞬态见 DS-72）。
- **九套主题一致性**：九套主题均定义完整 `AppColors`、Material3 `ColorScheme` 映射、`themes.xml` 启动样式与 Splash 样式；`PaletteContrastTest.surface_layers_have_minimum_perceptual_lightness_steps` 通过；`AMOLED_BLACK` 已纳入明暗解析与 `AppThemeId`（v27/v31 资源缺口见 DS-03，Widget 缺口见 DS-20）。
- **动态取色**：未启用系统 Material You 动态取色，理由（避免壁纸蓝/青与不可控对比度）已记录在设计文档 §9.6，保留九套人工校准主题，符合项目「禁用蓝色」约束。
- **高对比文字模式**：`withHighContrast` 已实现并覆盖主要文本/边框增强，测试断言 borderSubtle/surface ≥4.5、onAccentContainer/accentContainer ≥4.5（遗漏与实时性见 DS-05/DS-17）。
- **聚焦/无障碍基础**：`AccessibilityGateTest` 扫描图标描述与图标按钮名称；TalkBack 探索时禁用播放手势；`PlayerSeekBar` 自定义动作/stateDescription/RTL/键盘 ±10s 完整；`AppStatusMessage` 提供错误/警告图标+文案双编码与 liveRegion；未发现颜色作为唯一状态编码（标签/进度均有文字或图标）。
- **动效基准**：未发现无限装饰动画、模糊/玻璃效果（`DesignSystemGateTest.no_blur_or_glass_effects_in_ui` 通过）；时长/曲线集中 `Motion.kt`，页面/顶栏/播放器转场全部引用 token；`animate*AsState` 已接入（细节见 DS-40/54/55/56）。
- **布局**：`ScreenLayoutPolicy` 提供 COMPACT/MEDIUM/EXPANDED 断点、内容限宽 840dp、主题网格 4 列、横屏音频封面收缩；设置/关于已应用限宽；主页/目录网格已适配多列（缺口见 DS-36/37/39/67）。
- **组件复用**：`AppTopBar`、`AppPrimaryButton/AppSecondaryButton`、`SectionHeader`、`EmptyState`、`ChoiceChip`、`MediaThumbnail`、`DurationBadge`、`PlayerSeekBar`、`DelayedLoadingIndicator`、`AppSnackbarHost`、`AppDropdownMenu`、`AppStatusMessage`、`AppTooltip` 已集中并跨屏使用（重复实现见 DS-26~34、42、50）。
- **本轮 `b4a7e61` 已修复不复报**：设计系统 10 个 @Preview 画廊、设置信息按钮 48dp、SwitchRow 单一语义、Search/Network 输入框 contentDescription、`requestFocus` 防护、状态遮罩 `pointerInput`、帧预览副作用、缩略图 alpha 绘制相位、ColorScheme inverse/surfaceDim/surfaceBright/errorContainer 补齐、拖拽条与进度缓冲轨 `controlBorder`、关于页 GitHub 按钮、宽屏空库导航入口、Widget 48dp 播放键/12sp/深色资源/动态描述。

---

<a id="domain-02-cp"></a>

# Compose 与 Kotlin 代码质量审计清单

> 审计日期：2026-12-17；范围：`app/src/main/java/com/liyifan/oneframe` 全部 Kotlin，重点 `ui/**`、`playback/**`、`MainActivity`。只读审计，基于当前源码重新核验，已排除 round4 已修复项（FocusRequester runCatching、PlayerSeekPreview 拖动 effect、MediaThumbnail 绘制相位 alpha、SwitchRow 单一语义、M3 ColorScheme）。
> ID：CP-01 起；每条仅一个优化点。
- 状态：已修复（v0.9.8：主题浅深切换跳过颜色插值同步系统栏）

## [CP-01] 200ms 进度轮询驱动播放页与弹层绑定层整树重组
- 合并记录：已合并去重重复条目 CP-01, CP-12, CP-01
- 优先级：P1
- 类别：性能 / 状态读取相位
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:424-457`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:139-147`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheetsBinding.kt:126-128`
- 现状与影响：`PlaybackProgressEffect` 每 200ms 写 `currentPositionMs/bufferedPositionMs/isPlaying` 等快照状态；`PlayerScreenLayout` 在组合中读取 `displayedPositionMs` 并传给 `rememberSeekFramePreview`、`AudioPlayerLayout`，`PlayerSheetsBinding` 在组合中读取 `ui.currentPositionMs/durationMs`，导致播放中每秒约 5 次重算整页布局与弹层参数。
- 优化建议：把位置/缓冲读取下沉到绘制阶段（`Modifier.drawBehind` 或 `graphicsLayer`、`Text` 的 `text = { ... }` 延迟 lambda），弹层只在可见时读取位置；`rememberSeekFramePreview` 改为内部收集位置而不把位置当作组合输入。
- 技能依据：compose-performance（deferred reads / 跨相位回写）、compose-state-and-effects（最低责任所有者）
- 验收：对应 JVM 单测或 Compose 仪器测试通过（必要时 connectedDebugAndroidTest），并记录重组/行为回归证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [CP-02] PlayerScreenActions 每次重组重建并跨层传递
- 合并记录：已合并去重重复条目 CP-02/CP-07, CP-02
- 优先级：P1
- 类别：重组 / 稳定性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:163-184`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:50-71`
- 现状与影响：`PlayerScreenActions` 未 `remember`，每次 `PlayerScreen` 重组都 new 一个含约 40 个闭包与 3 个子动作委托的对象，作为参数传给 Layout、GestureHost、SheetsBinding 与多个弹层；进度或睡眠定时刷新时整条子树被迫重组。
- 优化建议：用 `remember` 固定动作对象（对可变输入改为读取 `settingsRepository.settings.value` 或 `rememberUpdatedState`），或将动作拆分为稳定的小接口/状态持有者方法引用。
- 技能依据：compose-performance（stability/skipping）、compose-state-and-effects
- 验收：对应 JVM 单测或 Compose 仪器测试通过（必要时 connectedDebugAndroidTest），并记录重组/行为回归证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [CP-03] PlayerSheetsBinding 在弹层关闭时仍读取进度与大量状态
- 优先级：P1
- 类别：性能 / 重组范围
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheetsBinding.kt:23-52`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheetsBinding.kt:125-174`
- 现状与影响：绑定层在组合中无条件读取 `ui.currentPositionMs`、`ui.durationMs`、`itemUi.abRepeatState`、`settings` 等，并每次重建 `settingsSheetContent` lambda；播放进度每秒 5 次变化时连同 8 个弹层宿主参数列表一起重算。
- 优化建议：各弹层内容改为只在可见时组合并各自读取所需状态；`settingsSheetContent` 用 `remember` 或直接内联在设置弹层分支；删除已死的队列弹层参数透传。
- 技能依据：compose-performance（最小重组范围）、compose-component-design（槽位与参数形状）
- 验收：对应 JVM 单测或 Compose 仪器测试通过（必要时 connectedDebugAndroidTest），并记录重组/行为回归证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [CP-05] PlayerScreenState 的 Long/Int 状态使用装箱 mutableStateOf
- 优先级：P2
- 类别：状态原语
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:49-51`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:75`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:81`
- 现状与影响：`currentPositionMs`、`bufferedPositionMs`、`dragSeekPositionMs`、`horizontalDragStartPositionMs` 等 Long 每 200ms 装箱写入；文件已导入 `mutableLongStateOf` 却只用于 `lastAbLoopSeekAtMs`。
- 优化建议：所有 Long/Int/Float 可变状态改用 `mutableLongStateOf/mutableIntStateOf/mutableFloatStateOf`。
- 技能依据：compose-performance（state read phase / 基本原语）
- 状态：已修复（v0.9.6：播放状态原语改 primitive state）

## [CP-06] PlayerScreenState 是 40+ 个公开可变字段的上帝状态容器
- 优先级：P2
- 类别：状态所有权 / API 设计
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:37-91`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:93-140`
- 现状与影响：播放状态、弹层可见性、HUD、手势初值、PiP 标记、锁定态、均衡器、错误详情全部平铺成 `var`，任何文件可随意写；行为分散在 PlayerScreen、Actions、GestureHost、Effects 中，难以推理与测试。
- 优化建议：按播放进度、控制层/弹层、手势、锁定、HUD 拆分为带私有 setter 的集中状态类型或状态持有者，暴露意图方法（如 `showHud`、`collapseControls`）而非裸字段。
- 技能依据：compose-state-and-effects（state hoisting/屏幕状态持有者）、kotlin-api-design
- 状态：已修复（v0.9.7：PlayerScreenState 私有 setter 与意图方法并收敛弹层单源）

## [CP-07] rememberPlayerScreenState 的参数未作为 remember 键
- 优先级：P3
- 类别：状态 / 易错契约
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:142-162`
- 现状与影响：函数接收 `item/settings/engine`，内部却 `remember {}` 无键，初值只在首次组合生效；后续 item/settings 变化靠 PlayerScreen 手工重置维持，命名让人误以为会随参数重建。
- 优化建议：要么显式无参工厂/改名表明仅初始化一次，要么对真正需要跟随的初值建立明确重置契约并集中在一处。
- 技能依据：compose-state-and-effects（remember 键与状态所有权）
- 合并记录：原 CP-02/CP-07 后半（rememberPlayerScreenState 未将参数作为 remember 键）已并入。
- 状态：已修复（v0.9.8：remember 工厂更名并明确仅首次读取参数）

## [CP-08] PlayerView 引用存入 snapshot 状态
- 优先级：P2
- 类别：状态 / 平台视图互操作
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:124-127`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:238-282`
- 现状与影响：`AndroidView` 创建时把 Activity 级 `PlayerView` 写入 `mutableStateOf`，触发整页重组，也让 Compose 状态持有可能泄漏的 View；释放逻辑依赖另一个 `DisposableEffect(Unit)`。
- 优化建议：用普通 holder（`remember { PlayerViewHolder() }`）保存非快照引用，或通过 `onPlayerViewAvailable` 直接交给截图逻辑，避免进入 snapshot 状态。
- 技能依据：compose-state-and-effects（Compose 运行时对象归属）、compose-performance
- 状态：已修复（v0.9.6：PlayerView 引用迁出 snapshot 状态）

## [CP-09] PlayerRoute 的 AnimatedContent 内容捕获外层状态
- 优先级：P1
- 类别：动画 / 状态一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerRoute.kt:47-91`
- 现状与影响：`targetState` 是字符串 `contentKey`，但内容 lambda 直接读取外层 `state`、`loadErrorMessage`、`fallbackErrorMessage`；转场期间旧内容可能渲染新状态（例如错误文案/加载态错位），且字符串 key 无编译期穷尽校验。
- 优化建议：用 sealed 的页面阶段类型作为 `AnimatedContent` target，并在内容 lambda 中只依据 `target` 渲染（错误文案与 loading 状态随 target 携带），避免捕获外层状态。
- 技能依据：compose-animations（AnimatedContent 渲染从 lambda target 取值）、kotlin-control-flow（闭合域穷尽）
- 验收：对应 JVM 单测或 Compose 仪器测试通过（必要时 connectedDebugAndroidTest），并记录重组/行为回归证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [CP-10] PlayerSystemBarsEffect 的主题依赖不在 DisposableEffect key 中
- 合并记录：已合并去重重复条目 PL-65
- 优先级：P2
- 类别：副作用生命周期 / 正确性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:111-133`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:154`
- 现状与影响：`paletteIsLight` 在 effect 外读取并用于设置系统栏图标明暗，但未进入 DisposableEffect keys；播放中切换主题/深浅色时不会重新应用，状态栏图标颜色可能残留错误；且 `onDispose {}` 为空，DisposableEffect 无清理职责。
- 优化建议：把 `paletteIsLight` 加入 key（或改用 `LaunchedEffect` 并在其中做仅副作用操作），并移除空 `onDispose`。
- 技能依据：compose-state-and-effects（effect 生命周期与语义 key）
- 复核补回（R2A）：来源 AND-57 的颜色动画部分——paletteIsLight 不在 key 且 15 个 key 导致主题颜色过渡全量重启/空 onDispose。
- 状态：已修复（v0.9.6：系统栏 effect 正确读取主题依赖）

## [CP-11] PlayerSystemBarsEffect / AutoHideControlsEffect 超长布尔参数列表
- 优先级：P2
- 类别：Composable API 形状
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:94-110`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:178-197`
- 现状与影响：两个副作用组件分别接收 15 与 17 个位置参数，调用处是一长串布尔值，新增弹层/状态需要全链路改签名，极易错位。
- 优化建议：接收 `PlayerScreenState` 或专用的小状态数据类（如 `PlayerChromeState`），由组件内部计算 `shouldHideSystemBars`/是否启动自动隐藏。
- 技能依据：compose-component-design（避免参数增殖）、kotlin-api-design
- 状态：已修复（v0.9.6：系统栏与自动隐藏参数收敛到 PlayerChromeState）

## [CP-13] SleepTimerCountdownEffect 成功路径重复恢复音量且直接耦合 player
- 优先级：P3
- 类别：副作用 / 可读性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:320-348`
- 现状与影响：淡出结束后先调用 `currentRestoreVolumeLevel()` 再触发 `onTimerFinished`，`finally` 因 `fadeStarted=true` 又调用一次；`player.pause()` 直接写进 effect 而非回调，职责混杂。
- 优化建议：只在成功完成淡出后恢复一次（`finally` 仅在协程被取消时回滚），把暂停动作改成 `onPauseRequested` 回调或由上层 action 统一处理。
- 技能依据：kotlin-control-flow（早返回/清理路径清晰）、compose-state-and-effects
- 状态：已修复（v0.9.7：定时倒计时去重恢复音量并解耦 player）

## [CP-14] 轨道 UI 与技术信息注册两套 Player.Listener
- 优先级：P2
- 类别：重复逻辑 / 性能
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:597-637`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerTechInfo.kt:100-118`
- 现状与影响：同一 player 上有两个独立监听器分别响应 `onTracksChanged`/`onVideoSizeChanged`，各自写入 snapshot 状态并触发 `rememberPlayerTrackUiState` 重算；监听生命周期重复管理，切集时两处重置。
- 优化建议：合并为一个轨道状态收集器，从一份 `Tracks+VideoSize+disabledTrackTypes` 快照派生 `PlayerTrackUiState` 与 `techInfo`。
- 技能依据：compose-state-and-effects、simplify-changes（重复逻辑）
- 状态：已修复（v0.9.6：轨道 UI 与视频尺寸监听合并为单 Listener）

## [CP-15] 弹层显式关闭直接翻布尔值绕过 sheetState.hide()
- 优先级：P2
- 类别：动画 / 弹层生命周期
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:432-473`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:118-281`
- 现状与影响：所有 `close*Sheet` 和打开其他弹层前的切换都直接设 `*SheetVisible=false`，`ModalBottomSheet` 立即从组合移除，没有下滑收起动画；`SheetState` 仍被下次打开复用。
- 优化建议：使用 `sheetState.hide()` 的挂起动画后再置 false（动作改为挂起或在路由/弹层宿主统一处理 dismiss 动画），并在关闭完成回调里更新可见性。
- 技能依据：compose-animations（动效生命周期）、compose-state-and-effects
- 状态：已修复（v0.9.7：弹层显式关闭先 hide 动画再移除状态）

## [CP-16] PlayerScreenActions.togglePlayPause 重复触觉分支且行为不对称
- 优先级：P3
- 类别：控制流 / 简化
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:269-283`
- 现状与影响：两个分支都调用同一 `performPlayerHaptic(...)`，重复代码掩盖差异；仅更新 `playWhenReady` 未同步 `isPlaying`，状态一致性依赖后续轮询。
- 优化建议：触觉调用提到分支前；按播放器真实状态同步 `isPlaying/playWhenReady` 或由统一回调更新。
- 技能依据：kotlin-control-flow、simplify-changes
- 状态：已修复（v0.9.8：togglePlayPause 统一单次触觉并同步状态）

## [CP-17] PlayerScreenActions 捕获构造期 settings 快照，依赖整页重建保持新鲜
- 优先级：P2
- 类别：状态所有权 / 脆弱设计
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:56-57`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:175-177`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:264`
- 现状与影响：`settings` 是构造时值；`applySpeed` 读 `settings.speedScope`、`replayCurrent` 读 `incognitoPlayback`、触觉读 `hapticsEnabled`。当前靠 PlayerScreen 每次重组重建 Actions 才拿到最新值，一旦按 CP-02 缓存即会读到旧设置。
- 优化建议：动作对象改为读取 `settingsRepository.settings.value` 的实时值，或通过 `rememberUpdatedState` 提供最新设置，与对象生命周期解耦。
- 技能依据：compose-state-and-effects（`rememberUpdatedState` 与生命周期）、kotlin-api-design
- 状态：已修复（v0.9.7：核验 PlayerScreenActions 已实时读取设置快照）

## [CP-18] TopBarOverlay 保留 6 个从未使用的参数
- 优先级：P3
- 类别：Composable API / 死参数
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:98-118`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerOverlays.kt:42-66`
- 现状与影响：`hasActiveTimer`、`onTimerClick`、`onCycleResize`、`onTracksClick`、`showQueue`、`onQueueClick` 在函数体内无引用；`PlayerTopBarOverlay` 还专门透传 `hasActiveTimer`，读起来误导调用方以为顶栏有定时/画面比例/队列入口。
- 优化建议：删除死参数与 `PlayerTopBarOverlay` 的对应传参，同步 L3/L2 描述。
- 技能依据：compose-component-design（API 形状）、simplify-changes
- 状态：已修复（v0.9.38 移除 TopBarOverlay 6 个死参数）

## [CP-19] PlayerBottomControls 保留未使用的亮度参数
- 优先级：P3
- 类别：Composable API / 死参数
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:462-485`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:200-201`
- 现状与影响：`brightnessValue` 与 `onBrightnessClick` 在 `PlayerBottomControls` 体内从未渲染或调用，但 `PlayerScreenLayout` 仍传入 `ui.brightnessValue`（导致不必要的状态读取与重组）。
- 优化建议：删除这两个参数及调用处传参；同时把 `modifier` 放回规则位置（可选参数首位）。
- 技能依据：compose-component-design（modifier 约定与死参数）、simplify-changes
- 状态：已修复（v0.9.38 移除 PlayerBottomControls 未用亮度参数）

## [CP-20] QueueSheetContent 用 13 个 @Suppress UNUSED_PARAMETER 维持兼容
- 优先级：P2
- 类别：死参数 / API 设计
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/QueueSheet.kt:61-75`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:250-264`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheetsBinding.kt:125-139`
- 现状与影响：A-B、媒体信息、录屏、截图、分享等 13 个参数被 suppress 掉且不再渲染，但宿主层仍完整传递（含读取 `ui.currentPositionMs` 等），既污染 API 又制造无效重组。
- 优化建议：直接删除 `QueueSheetContent`、`PlayerSheetsHost`、`PlayerSheetsBinding` 中对应参数与透传，媒体工具只走设置弹层。
- 技能依据：kotlin-api-design（最小公开面）、compose-component-design、simplify-changes
- 状态：已修复（v0.9.7：QueueSheetContent 单一 LazyColumn 并删除死参数）

## [CP-21] PlayerSheetsHost 约 80 个参数的上帝签名
- 优先级：P2
- 类别：Composable API / 上帝组件
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:31-113`
- 现状与影响：六个弹层的可见性、SheetState、内容数据与回调全部平铺，任何弹层改参数都会牵动 80 行签名和绑定层；空洞洞的默认回调也掩盖了哪些调用方真正订阅。
- 优化建议：为每个弹层拆成独立宿主 composable，按弹层传入聚焦的参数组/状态对象；`PlayerSheetsBinding` 只负责装配对应宿主。
- 技能依据：compose-component-design（组件边界）、kotlin-api-design
- 状态：已修复（v0.9.7：拆分为七个独立弹层宿主收敛参数）

## [CP-22] PlayerSheetsHost 在 if 分支内条件 rememberModalBottomSheetState
- 优先级：P3
- 类别：状态 / 组合结构
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:179-181`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:198-200`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:224-226`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:268-270`
- 现状与影响：fallback 的 `SheetState` 只在可见分支创建，关闭即丢（每次打开重新初始化动画状态）；真实调用方始终传入 `sheetStates`，这段是死风险路径。
- 优化建议：移除 `SheetState?` 可空兜底与分支内 remember，统一要求调用方持有并传入 `SheetState`。
- 技能依据：compose-state-and-effects（状态归属与回忆结构）
- 状态：已修复（v0.9.8：核验弹层无非空兜底 SheetState）

## [CP-23] PlayerSheetsBinding 29 个参数且每次重建 settingsSheetContent lambda
- 优先级：P3
- 类别：Composable API / 重组
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheetsBinding.kt:23-52`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheetsBinding.kt:143-175`
- 现状与影响：绑定层平铺 29 个参数，并在每次重组创建新的 `settingsSheetContent` lambda 传给宿主；进度每 200ms 变化都参与重建。
- 优化建议：合并为弹层状态对象/槽位参数，按 CP-03 缩小读取范围后绑定层本身只在相关状态变化时重组。
- 技能依据：compose-component-design（槽位 API）、compose-performance
- 状态：已修复（v0.9.9：PlayerSheetsBinding 参数合并为 PlayerSheetsCallbacks）

## [CP-26] PlayerSeekBar 在 layout 阶段用 onSizeChanged 回写状态
- 优先级：P2
- 类别：性能 / 跨相位回写
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:150`、`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:175`
- 现状与影响：测量/布局阶段的 `onSizeChanged` 写入 snapshot 状态 `barWidthPx`，再被组合阶段读取计算气泡偏移，造成额外失效/重算轮次；每帧尺寸变化触发 compose 回写。
- 优化建议：气泡偏移改在 `Modifier.offset { }` 或 `layout`/`graphicsLayer` 的测量 lambda 中用局部宽度计算，或使用 `BoxWithConstraints`/`onGloballyPositioned` 的局部变量避免 snapshot 回写。
- 技能依据：compose-performance（cross-phase back-writing）
- 状态：已修复（v0.9.7：PlayerSeekBar 改用 BoxWithConstraints 移除布局阶段状态回写）

## [CP-27] PlayerSeekBar 在组合阶段修改非快照节流器并每 200ms 重算
- 优先级：P2
- 类别：性能 / 副作用纯度
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:124-140`、`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:248-298`
- 现状与影响：`semanticThrottle.update()` 在组合阶段修改内部可变字段，组合被跳过/重试时不幂等；`fraction/bufferedFraction` 在组合阶段计算，进度每 200ms 变化都会重组并重绘 Canvas。
- 优化建议：把节流计算放进 `derivedStateOf` 或只读纯函数，Canvas 内通过 `drawBehind` 直接读取位置状态并计算分数；`semantics` 仅依赖节流后的语义值。
- 技能依据：compose-performance（deferred reads / 组合纯度）、compose-state-and-effects
- 状态：已修复（v0.9.7：无障碍进度节流经 SideEffect 写入不污染组合阶段）

## [CP-28] PlayerSeekBar 无障碍状态字符串硬编码分隔符
- 优先级：P3
- 类别：i18n / 一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:179`
- 现状与影响：`stateDescription = "${formatPlaybackTime(semanticPositionMs)} / ${formatPlaybackTime(durationMs)}"` 直接拼接，未走资源格式串；本地化或格式调整时易与界面其他计时文案不一致。
- 优化建议：新增带占位符的字符串资源并使用 `stringResource` 格式化。
- 技能依据：compose-component-design（语义文案资源化）
- 状态：已修复（v0.9.6：进度条无障碍状态文案资源化）

## [CP-29] PlayerGestureHost 每次重组重建手势回调并在组合内读取音量/倍速
- 优先级：P2
- 类别：重组 / 稳定性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:49-57`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:65-272`
- 现状与影响：`volumeHudText` 与 `restoreSpeedHudText` 在组合中读取 `ui.volumeLevel/itemUi.speed`，音量拖动/倍速变化会重组整个手势宿主并重建 14 个 lambda 的 `PlayerGestureHandlers`；`PlayerGestureLayer` 的 `pointerInput` 依赖设置开关，但 handlers 每次引用变化也触发比较。
- 优化建议：文案与百分比在事件回调内按需 `context.getString`（亮度百分比复用 `formatBrightnessPercent`），handlers 用 `remember` 并读取 `rememberUpdatedState` 的最新状态/动作，避免组合阶段依赖高频状态。
- 技能依据：compose-performance（稳定性/跳过）、compose-state-and-effects（rememberUpdatedState）
- 状态：已修复（v0.9.6：手势 HUD 文案延迟到回调避免重组读取）

## [CP-30] 亮度百分比格式化逻辑重复两处
- 优先级：P3
- 类别：重复逻辑 / 简化
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:190`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:216`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:640-641`
- 现状与影响：手势 HUD 内联 `"${(value * 100f).roundToInt()}%"`，控制栏另设 `formatBrightnessPercent`，两套实现与取整规则容易漂移。
- 优化建议：统一复用 `formatBrightnessPercent`（最好为纯函数并由测试覆盖），删除内联拼接。
- 技能依据：simplify-changes（复用既有 helper）
- 状态：已修复（v0.9.7：亮度百分比格式化逻辑复用）

## [CP-31] TopBarOverlay 双分支重复返回按钮与操作区
- 优先级：P3
- 类别：组件结构 / 重复逻辑
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:239-294`
- 现状与影响：竖屏与横屏两支各自复制 `AppFocusIconButton` 返回按钮、`actionButtons()()` 调用与 Row/Column 布局，约 55 行重复；局部函数 `actionButtons()` 返回 lambda 再调用 `()()` 也增加阅读成本。
- 优化建议：抽取共享的 `TopBarActionRow` 与返回按钮组件，分支只决定标题摆放位置。
- 技能依据：simplify-changes（结构简化）、compose-component-design
- 状态：已修复（v0.9.8：顶栏返回与操作区抽共享组件）

## [CP-32] EndedOverlay 与 ErrorOverlay 重复遮罩骨架
- 优先级：P2
- 类别：重复逻辑 / 组件设计
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:53-133`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:135-226`
- 现状与影响：全屏遮罩 Box、paneTitle、pointerInput 拦截、safeDrawing padding、Surface 与可滚动 Column 几乎逐行复制；两者的 `LaunchedEffect(Unit)` 焦点请求也相同。
- 优化建议：提取私有 `PlayerOverlayScaffold(title, onPrimaryFocus, content)`；焦点请求改为可随主按钮切换触发的 key（焦点请求 key 设为主按钮/状态变化值）。
- 技能依据：simplify-changes、compose-component-design（槽位 API）
- 复核修订（R3）：已删除原 CP-121 引用。
- 状态：已修复（v0.9.6：错误/结束遮罩共用 PlayerOverlayScaffold）

## [CP-34] 字幕/歌词控制器在组合阶段写入 pickerLauncher
- 优先级：P3
- 类别：副作用纯度 / 组合副作用
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:257`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLyrics.kt:223`
- 现状与影响：每次重组执行 `controller.setPickerLauncher { launcher.launch(...) }`，在组合中修改控制器内部可变字段，属于非幂等组合副作用，违反单向数据流。
- 优化建议：在 `remember` 时创建控制器并用 `rememberUpdatedState`/`LaunchedEffect` 注入 launcher，或将 launcher 回调保留在组合侧、控制器只暴露事件。
- 技能依据：compose-state-and-effects（组合不应有副作用）
- 状态：已修复（v0.9.7：字幕/歌词 pickerLauncher 改 LaunchedEffect 写入）

## [CP-35] PlayerSeekPreview 预加载吞取消异常并 8ms 忙等
- 优先级：P2
- 类别：协程 / 控制流
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSeekPreview.kt:117-132`
- 现状与影响：`runCatching { mutex.withLock { ... } }` 会把 `CancellationException` 一并吞掉，取消后的预加载循环可能继续尝试后续时间桶；与用户拖动并发时用 `while (...) delay(8)` 轮询 `demandCount`，产生不必要的唤醒与调度。
- 优化建议：捕获时显式 `catch (c: CancellationException) { throw c }`，用 `Mutex`/`Channel`/`CompletableDeferred` 或可取消条件变量替代 8ms 忙等；循环每次检查 `ensureActive()`。
- 技能依据：kotlin-concurrency-and-flow（取消边界、避免轮询）
- 状态：已修复（v0.9.6：PlayerSeekPreview 重抛取消并用 StateFlow 替代轮询）

## [CP-36] PlayerViewModel.retryCurrent 的死参数 persistProgress
- 优先级：P2
- 类别：死参数 / API 设计
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:417-439`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:267`
- 现状与影响：`retryCurrent(persistProgress: Boolean = false)` 标注 `@Suppress("UNUSED_PARAMETER")`，参数从未使用；注释还声称可控制进度写入，误导调用方。
- 优化建议：删除参数与 suppress；如后续需要控制进度，明确加到最小接口并实现。
- 技能依据：kotlin-api-design（最小公开抽象）、simplify-changes
- 状态：已修复（v0.9.6：删除 retryCurrent 死参数）

## [CP-37] PlayerViewModel 队列加载逐条查询与结果属性重复计算
- 优先级：P3
- 类别：性能 / 数据访问
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:172-177`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:58-72`
- 现状与影响：`loadHandoffQueue` 对每个 id 串行 `repository.getItemById`（大队列 N 次 DB 往返）；`hasPrevious/hasNext` 每次读取运行一遍 `PlaybackQueuePolicy.resolve*`，在组合中多次访问会重复计算。
- 优化建议：仓储提供批量 `getItemsByIds(ids)` 单次查询；把 `hasPrevious/hasNext/nextItem/previousItem` 在状态构造时算好或 `remember` 派生。
- 技能依据：kotlin-api-design、compose-performance（避免重复计算）
- 状态：已修复（v0.9.7：播放队列 hasNext/hasPrevious 改 lazy 计算）

## [CP-38] AppNavHost 播放器路由收集完整 settings 流
- 优先级：P3
- 类别：状态订阅 / 重组
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:347-358`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:80-84`
- 现状与影响：整个播放器 destination 因 `->` 订阅完整 `settings` 流，任意设置变化（主题、字体、手势开关等）都会重组该 composable；而 `resumeRewindMs` 只在 ViewModel 创建时使用，变化后也不会生效，造成“看似响应实则冻结”的假契约。
- 优化建议：用 `collectAsStateWithLifecycle` 前 `.map { it.resumeRewindSeconds }.distinctUntilChanged()` 只订阅所需字段，并明确续播回退设置是否需在会话中即时生效（如需，由 ViewModel 读取实时值）。
- 技能依据：compose-performance（最小观察范围）、kotlin-concurrency-and-flow（Flow 共享语义）
- 状态：已修复（v0.9.33 复核：AppNavHost.kt:551-556 仅 map { resumeRewindSeconds }.distinctUntilChanged() 收集续播回退字段）

## [CP-40] SettingsComponents 三个入口行复制粘贴
- 合并记录：已合并去重重复条目 DSAD-06
- 优先级：P2
- 类别：重复逻辑 / 组件设计
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:103-154`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:156-207`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:209-242`
- 现状与影响：`TagsEntryRow`、`HiddenMediaEntryRow`、`AboutEntryRow` 约 140 行结构几乎相同（图标/标题/副标题/可选计数/RTL Chevron），仅文案与计数不同；后续改触达高度或 RTL 处理要改三处。
- 优化建议：抽取 `SettingsEntryRow(icon, title, subtitle, trailingCount, onClick)`，三个调用处只提供文案资源与计数。
- 技能依据：simplify-changes（复用既有 helper）、DRY
- 状态：已修复（v0.9.7：抽取 SettingsEntryRow 供三个入口行共用）

## [CP-41] 设置页展开说明与选中边框动画代码重复
- 优先级：P3
- 类别：重复逻辑 / 动画
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:556-574`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:818-836`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:359-368`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:680-689`
- 现状与影响：`SettingLabel` 与 `SwitchRow` 复制同一段 AnimatedVisibility expandVertically/fadeIn 规格；`ThemeCard` 与 `AppIconStyleCard` 复制同一套 `animateColorAsState/animateDpAsState` 选中边框规格，动画参数漂移风险高。
- 优化建议：抽取 `ExpandableSubtitle` 与 `SelectableCardBorder` 辅助或统一用 `updateTransition` 封装，复用 `MotionDuration` 规格。
- 技能依据：compose-animations（同步值使用同一 transition）、simplify-changes
- 状态：已修复（v0.9.9：抽取选中描边动画复用）

## [CP-43] SettingsScreen AnimatedContent 内容点击写外层 page
- 优先级：P2
- 类别：动画 / 状态一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:295-316`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:342-406`
- 现状与影响：`AnimatedContent` 的 lambda 参数为 `currentPage`，但分支内所有入口按钮回调写外层 `page`；转场重叠期间旧页面仍在组合中，点击旧页面/新页面可能把当前页改写为意外值，且内容未完全从 lambda target 派生。
- 优化建议：内容 lambda 内全部基于 `currentPage` 渲染和导航（通过局部 `onNavigate: (SettingsPage) -> Unit`），不直接捕获外层可变 `page` 作为内容身份来源。
- 技能依据：compose-animations（AnimatedContent identity 与 target 渲染）、compose-state-and-effects
- 状态：已修复（v0.9.7：设置页 AnimatedContent 内容切换用 currentPage 守卫）

## [CP-45] SettingsScreen offlineMode 双写与启动图标冗余应用
- 优先级：P3
- 类别：副作用 / 重复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:126-131`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:188-191`
- 现状与影响：`onOfflineModeChange` 立即调用 `updateManager?.setOfflineMode(enabled)`，同时 `LaunchedEffect(settings.offlineMode)` 也会在状态更新后再次调用；`LaunchedEffect(settings.appIconStyle)` 在首次进入设置页也执行一次桌面图标切换（启动时已应用），产生重复外部副作用。
- 优化建议：只保留 `LaunchedEffect(settings.offlineMode)` 一处同步；图标样式只在值变化时应用（记录上次值或用 `snapshotFlow().drop(1)`），或由仓库状态变化统一驱动。
- 技能依据：compose-state-and-effects（单一效果来源）
- 状态：已修复（v0.9.8：设置离线模式单 LaunchedEffect 同步并去冗余图标应用）

## [CP-49] HomeRoute Snackbar 关闭后才消费消息导致旋转重播
- 合并记录：已合并去重重复条目 CP-64, CP-80
- 优先级：P2
- 类别：状态与事件 / 生命周期
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:82-93`、`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:166-176`
- 现状与影响：`LaunchedEffect` 中 `showSnackbar` 挂起直到长度结束才调用 `onImportResultMessageShown/consumeRescanMessage`；期间旋转/重建会重新触发 Effect 再次展示同一条消息，且连续消息被阻塞排队。
- 优化建议：展示前先消费（复制文本→清空状态→showSnackbar），或把一次性消息建模为 `Channel(BUFFERED).receiveAsFlow()` 事件队列。
- 技能依据：compose-state-and-effects（事件与状态分离）、kotlin-concurrency-and-flow（one-shot event Channel）
- 状态：已修复（v0.9.6：首页/导入消息先消费再展示防旋转重播）

## [CP-50] HomeViewModel.deleteFolder/clearRecentlyPlayed 无异常处理与反馈
- 优先级：P2
- 类别：错误处理 / 协程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:127-131`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:211-215`
- 现状与影响：两处 `viewModelScope.launch` 直接调用仓储且没有 try/catch；数据库异常会以未捕获协程异常崩溃或静默失败，用户点击移除/清空后没有任何成功/失败反馈。
- 优化建议：统一捕获异常（先重抛 CancellationException），结果映射为 `HomeMessage` 走 Snackbar，并提供可撤销操作的提示。
- 技能依据：kotlin-concurrency-and-flow（结构化并发与异常）、项目规范（禁止吞异常）
- 状态：已修复（v0.9.6：首页删除/清空异常处理并提示失败）

## [CP-52] HomeViewModel 保留硬编码中文兼容函数
- 优先级：P3
- 类别：死代码 / i18n
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:360-366`
- 现状与影响：`folderRenameErrorMessage` 返回硬编码中文常量，注释写明“仅供既有纯逻辑测试与兼容保留”，运行时已改用资源映射；遗留代码与中文字符串污染 ViewModel。
- 优化建议：把相关测试迁移到 `folderRenameResultMessage` 的资源断言后删除该兼容函数。
- 技能依据：simplify-changes（消除死代码）
- 状态：已修复（v0.9.7：删除 HomeViewModel 硬编码中文兼容函数）

## [CP-54] FolderScreen 38 参数且页面状态不可预览
- 优先级：P2
- 类别：Composable API / 测试性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:217-257`
- 现状与影响：私有 `FolderScreen` 接收 38 个参数，把 ViewModel 的数十个 setter 直接展开成回调；无 `@Preview` 且依赖 `SnackbarHostState` 运行时对象，难以做无状态 UI 测试与预览。
- 优化建议：定义 `FolderUiActions`（或直接用状态持有者接口）收敛回调；新消息用事件/槽位参数传入；将 Screen 设为 internal 并添加预览。
- 技能依据：compose-state-and-effects（previewable content 边界）、compose-component-design
- 状态：已修复（v0.9.7：FolderScreen 收敛为 FolderUiActions 并补空目录预览）

## [CP-56] FolderViewModel 选中集合变化触发全量过滤排序重算
- 优先级：P2
- 类别：性能 / Flow 派生
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:142-247`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:358-379`
- 现状与影响：`uiState` 把 `selectedIds` 并入同一个 `combine`，每次点选/全选/清空都重新执行 `allItems.filter`、子目录计算、`sortedWith`、`tagsByMediaId.groupBy` 与全量 `MediaSelectionPolicy.retainSelectable`；大目录多选时明显卡顿。
- 优化建议：把选中集合与筛选结果分开建模：基础过滤排序结果只在目录/筛选/标签变化时计算并缓存，选中状态用独立的派生 `StateFlow` 叠加（`combine(base, selectedIds)`）。
- 技能依据：compose-performance（派生状态最小化）、kotlin-concurrency-and-flow
- 状态：已修复（v0.9.7：FolderViewModel 拆 selectedIds 避免勾选触发全量重算）

## [CP-57] FolderViewModel.toggleFavorite 无异常处理
- 合并记录：已合并去重重复条目 FT-24
- 优先级：P2
- 类别：错误处理
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:338-342`
- 现状与影响：单位收藏写库直接 `launch { repository.setFavorite(...) }`，未捕获异常，失败时无反馈且可能以未处理协程异常终止进程。
- 优化建议：捕获异常、重抛取消，失败通过 `_messages` 发送资源化失败消息并保留原收藏状态。
- 技能依据：kotlin-concurrency-and-flow、kotlin-control-flow
- 状态：已修复（v0.9.6：目录收藏写库异常处理并提示失败）

## [CP-58] FolderViewModel 六处批量操作样板重复
- 优先级：P2
- 类别：重复逻辑 / 简化
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:442-613`
- 现状与影响：收藏、隐藏、标记已看、重置未看、移除、撤销六个方法都在重复“取可见选中 id → batchJob 防重 → try/catch（Cancel 重抛）→ clearSelection → tryEmit 资源化消息”的模板，约 170 行；各处成功/失败分支细节容易漂移。
- 优化建议：抽取 `runSelectionBatch(successMessage, failureMessage, action)` 辅助，统一异常处理与取消重抛，保留各操作独有的结果映射。
- 技能依据：simplify-changes（重复逻辑）、kotlin-control-flow
- 状态：已修复（v0.9.7：目录批量操作抽取 launchBatch 集中互斥与异常）

## [CP-59] FolderViewModel 消息流使用 tryEmit 且忽略失败
- 优先级：P3
- 类别：事件交付 / Flow 语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:85`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:137-140`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:464`
- 现状与影响：`MutableSharedFlow(extraBufferCapacity = 8)` 上 `tryEmit` 返回值被忽略，缓冲满或没有订阅者时消息会静默丢失；`SharedFlow` 默认不缓存订阅间隔事件。
- 优化建议：单消费者 Snackbar 消息改用 `Channel(Channel.BUFFERED)` 并以 `receiveAsFlow()` 暴露（参考 `FavoritesRoute` 导出通道思路），或至少检查 `tryEmit` 结果并定义 drop 策略。
- 技能依据：kotlin-concurrency-and-flow（one-consumer event Channel）
- 状态：已修复（v0.9.7：目录消息流改 Channel BUFFERED 并记录发送失败）

## [CP-60] FolderTagController.dismiss 只取消 loadJob 不取消写任务
- 优先级：P2
- 类别：协程所有权 / 取消
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagController.kt:111-125`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagController.kt:155`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagController.kt:209`
- 现状与影响：弹层关闭时 `mutationJob/createJob` 继续运行，关闭后仍可能回调 `onResult`、写 `creating=false` 或发送失败 Snackbar；`open()` 先 `dismiss()` 再 update 造成两次状态发射。
- 优化建议：按“关闭即取消 UI 等待任务、保留必要写库”策略显式取消或标记代次丢弃回调；`open()` 合并为单次 `_state.update`。
- 技能依据：kotlin-concurrency-and-flow（取消边界）、kotlin-control-flow
- 状态：已修复（v0.9.6：FolderTagController dismiss 取消写任务）

## [CP-61] 目录/历史路由消息收集串行阻塞
- 优先级：P3
- 类别：协程 / 事件消费
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:78-88`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:102-112`
- 现状与影响：`collect { showFolderMessage(...) }` 中 `showSnackbar` 挂起直到当前 Snackbar 消失，后续消息只能在队列里等待；若连续批量操作，提示显著滞后。
- 优化建议：消息消费使用 `collectLatest`/独立 Channel 状态机或合并为“最新消息覆盖展示”，并明确撤销消息的保留优先级。
- 技能依据：kotlin-concurrency-and-flow（收集与背压语义）
- 状态：已修复（v0.9.7：目录消息收集改 collectLatest 避免 Snackbar 串行阻塞）

## [CP-62] SearchViewModel.buildResultsPhase 在 update 内读取自身状态并重复分组
- 优先级：P2
- 类别：状态一致性 / 性能
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:353-364`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:407-480`
- 现状与影响：`_uiState.update { ... }` 的 lambda 内调用 `buildResultsPhase`，后者又读取 `_uiState.value.tags`（在更新中间重入读状态）；每次筛选/排序/标签变化都重新 `associateBy`/`groupBy`/`buildLocationLabel`，结果集大时重复开销明显。
- 优化建议：把 `tags`、`folderNames`、`tagPairs` 作为参数显式传入构建函数，预处理 `tagsById/tagsByMedia` 只在新数据到达时计算；update 内用局部变量避免重入读取。
- 技能依据：kotlin-control-flow、compose-performance（避免重复计算）、kotlin-concurrency-and-flow
- 状态：已修复（v0.9.7：SearchViewModel 显式传入标签/文件夹快照并缓存索引）

## [CP-65] 最近搜索行嵌套删除按钮语义未合并
- 优先级：P3
- 类别：可访问性 / 交互语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:359-393`
- 现状与影响：`RecentSearches` 每行整体 `clickable` 触发搜索，行尾又嵌套 48dp 删除 `IconButton`；父行未声明合并语义，TalkBack 焦点会先落在整行再落到删除按钮，且两个点击目标的热区相邻。
- 优化建议：让主区域单独可点击、删除按钮作为兄弟节点（或明确 `mergeDescendants` + 独立操作语义），统一“主操作 + 行尾按钮”的可访问性约定。
- 技能依据：compose-component-design、accessibility
- 状态：已修复（v0.9.7：最近搜索行与删除按钮拆为兄弟无障碍节点）

## [CP-66] 根目录标签以本地化原始字符串比较且三处重复
- 优先级：P3
- 类别：重复逻辑 / 脆弱契约
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:56-59`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:133-137`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:80-83`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:306-310`
- 现状与影响：三处各自计算 `MediaSearchPolicy.buildLocationLabel("", "")` 等原始本地化字符串，再用相等比较反推“根目录”并以 `stringResource` 替换；一旦 domain 文案或语言切换变化，判断静默失效。
- 优化建议：domain 返回结构化位置类型（`LocationLabel.Root` / `LocationLabel.Path(folder, parent)`），UI 直接按类型取资源，删除三份字符串比对常量。
- 技能依据：kotlin-api-design（领域类型替代原始字符串）
- 状态：已修复（v0.9.8：搜索/历史/收藏改用结构化根位置字段）

## [CP-67] 最近搜索 Lazy key 使用 locale 敏感 lowercase
- 优先级：P3
- 类别：i18n / 稳定性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:355-358`
- 现状与影响：`key = { it.lowercase() }` 依赖默认 Locale（土耳其语等 i/İ 规则下可能产生不同 key），跨语言切换时 key 变化导致列表项重建；且与搜索历史去重规则需保持一致。
- 优化建议：使用 `lowercase(Locale.ROOT)` 或直接以规范化后的稳定 ID/索引作为 key，并与 `MediaSearchPolicy` 去重函数共享规范化逻辑。
- 技能依据：kotlin-control-flow、compose-performance（稳定 key）
- 状态：已修复（v0.9.7：最近搜索 Lazy key 改用 Locale.ROOT）

## [CP-68] HistoryViewModel.clearHistory 无异常处理
- 合并记录（R2）：已合并 FT-46（R2E：HistoryViewModel.clearHistory 无异常处理/无反馈同源）
- 优先级：P2
- 类别：错误处理
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt:310-317`
- 现状与影响：清空历史先重置筛选与撤销槽，再 `launch { repository.clearRecentlyPlayed() }`；异常未捕获会崩溃且界面状态已提前清空，用户无失败提示。
- 优化建议：捕获异常并发送失败消息；成功后再清空撤销槽/筛选，或失败时恢复原筛选状态。
- 技能依据：kotlin-control-flow（错误路径）、kotlin-concurrency-and-flow
- 状态：已修复（v0.9.7：HistoryViewModel.clearHistory 单飞异常处理与成功后再重置）

## [CP-69] HistoryViewModel 保留硬编码中文兼容常量与重复 KDoc
- 优先级：P3
- 类别：死代码 / 可读性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt:40-42`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt:230-237`
- 现状与影响：`REMOVE_FAILED_MESSAGE` 等中文常量仅“供兼容”保留，运行时已资源化；`removeEntry` 上方遗留另一段被错位的 `hideEntry` KB 文档注释，误导维护者。
- 优化建议：清理兼容常量与错位 KDoc，测试迁移到资源消息模型。
- 技能依据：simplify-changes（清死代码与失真注释）
- 状态：已修复（v0.9.7：历史 ViewModel 移除错位重复文档）

## [CP-70] 历史列表 nowMs 仅随 entries 记忆跨午夜过期
- 合并记录：已合并去重重复条目 FT-44
- 优先级：P3
- 类别：状态 / 时间边界
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:387-399`
- 现状与影响：`nowMs = remember(entries) { System.currentTimeMillis() }`，页面停留跨过午夜后“今天/昨天”分组与日期标签不会更新，直到条目列表变化。
- 优化建议：把时间基准提升到 ViewModel（按分钟更新或生命周期恢复时刷新），或使用 `produceState` 定期/在午夜刷新 `nowMs`。
- 技能依据：compose-state-and-effects（状态归属与生命周期）
- 状态：已修复（v0.9.7：历史日期分组时间基准每分钟刷新跨午夜更新）

## [CP-71] HistoryViewModel.uiState 每次标签流变化全量重算
- 优先级：P2
- 类别：性能 / 派生状态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt:130-158`
- 现状与影响：`combine` 内每次重新 `buildEntries`（含排序去重）、`associateBy`、`map toRecord`、筛选、统计与分组；任何标签关联变化都触发全量 O(n log n) 计算，即便筛选条件与历史项未变。
- 优化建议：将“历史条目/统计”与“筛选/标签过滤”分层派生：基础列表与 stats 只在历史/文件夹流变化时计算并缓存，筛选结果基于缓存列表得出；标签映射只在需要时构建。
- 技能依据：compose-performance、kotlin-concurrency-and-flow（Flow 派生最小化）
- 状态：已修复（v0.9.7：历史条目/索引/统计拆流标签变化不重建）

## [CP-72] FavoritesViewModel 把消息放进 uiState 触发收藏全量重算
- 优先级：P2
- 类别：性能 / 状态建模
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesViewModel.kt:133-155`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesViewModel.kt:253-321`
- 现状与影响：`message` 被并入 4 路 `combine`，每次提示消息产生/清除都会重新执行 `filterFavorites`、排序分组与 `favoritesStats`；同时消息作为 StateFlow 持久存在，存在旋转重播风险。
- 优化建议：消息移出 `uiState`，改为独立的一次性事件 `Channel`（单消费者）或独立 `StateFlow`；`uiState` 只保留渲染数据。
- 技能依据：kotlin-concurrency-and-flow（事件与状态分离）、compose-performance
- 状态：已修复（v0.9.7：收藏内容派生与消息分离避免全量重算）

## [CP-73] FavoritesRoute 双 Snackbar 通道并发且 Channel 不关闭
- 优先级：P2
- 类别：并发 / 资源
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesScreen.kt:55-74`
- 现状与影响：`uiState.message` 与 `exportMessages` 两个 `LaunchedEffect` 同时调用同一个 `snackbarHostState.showSnackbar`，顺序不可控、可能交错等待；`remember { Channel(Channel.UNLIMITED) }` 未在离开组合时 close，且 UNLIMITED 无界缓存。
- 优化建议：合并为单一消息队列（一个 Channel/SharedFlow + 一个 collector），使用 `BUFFERED` 并 `DisposableEffect` 关闭；提示文案在事件入队时生成。
- 技能依据：kotlin-concurrency-and-flow（共享事件交付语义）
- 状态：已修复（v0.9.7：收藏页 Snackbar 合并为单一有界 Channel）

## [CP-75] ImportScreen 每行重复归一化已导入集合
- 优先级：P2
- 类别：性能 / 重复计算
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:253`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:449`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:483`、`app/src/main/java/com/liyifan/oneframe/domain/ImportedFolderMarkerPolicy.kt:29-38`
- 现状与影响：`importedStatusForPath` 在每行组合时调用 `ImportedFolderMarkerPolicy.importedStatus`，该函数每次都对整个 `importedPaths` 做 `normalizeImportedPaths` 分配新集合并遍历；已导入文件夹多、目录大时呈 O(行数 × 已导入数) 且每次重组重复。
- 优化建议：在 ViewModel/remember 中一次性归一化已导入路径并预处理为集合/前缀集合（或父子路径映射），行查询改为 O(1)/O(段数)。
- 技能依据：compose-performance、kotlin-api-design（纯函数性能）
- 状态：已修复（v0.9.7：导入已导入标记预归一化集合降为 O(路径段数)）

## [CP-76] ImportViewModel 用 runCatching 吞取消异常
- 优先级：P2
- 类别：协程 / 控制流
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:105-125`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:169-188`
- 现状与影响：`runCatching { MediaStoreScanner.scan(...) }` 与 `runCatching { repository.importFolders(plans) }` 的 `onFailure` 会把 `CancellationException` 当业务失败，写入错误状态并可能在 ViewModel 清理后继续更新 StateFlow。
- 优化建议：改用 try/catch，先 `catch (c: CancellationException) { throw c }`，其余异常映射为 `ImportError`；同时确认取消后不持久化浏览状态。
- 技能依据：kotlin-concurrency-and-flow（取消不吞）、kotlin-control-flow
- 状态：已修复（v0.9.6：ImportViewModel 重抛 CancellationException）

## [CP-79] HiddenMediaRoute 把业务、IO 与错误处理写在 Composable 回调
- 优先级：P2
- 类别：状态所有权 / 可测试性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:64-108`
- 现状与影响：取消隐藏/全部取消隐藏直接在 `rememberCoroutineScope().launch` 里调用仓储、拼接文案与展示 Snackbar，未捕获异常（`setHidden/setHiddenBatch` 抛错会崩溃），无防重复提交、无 ViewModel，无法单测业务逻辑。
- 优化建议：引入 `HiddenMediaViewModel`（或复用通用状态持有者）负责加载、防重复与错误映射为资源消息，Screen 保持纯状态与回调。
- 技能依据：compose-state-and-effects（屏幕状态持有者）、kotlin-concurrency-and-flow
- 状态：已修复（v0.9.7：新增 HiddenMediaViewModel 接管隐藏页业务与错误处理）

## [CP-81] TagsViewModel 重复 busy/try 模板且 createTag 未在 finally 复位 busy
- 优先级：P2
- 类别：控制流 / 协程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsViewModel.kt:88-185`
- 现状与影响：create/rename/delete/merge 四处重复 busy 守卫、try/catch 与错误映射；`createTag` 在协程体末尾顺序写 `_busy.value = false` 再回调，若协程取消或回调异常会留下永久 busy 锁死整个标签页。
- 优化建议：抽取 `runExclusive(action, onError)` 统一用 `try/finally { _busy.value = false }`，并在 panic 时保持可恢复状态。
- 技能依据：kotlin-control-flow、kotlin-concurrency-and-flow
- 状态：已修复（v0.9.7：TagsViewModel 统一 launchExclusive 并 finally 复位 busy）

## [CP-82] TagsViewModel.renameTag 同时走消息与回调双反馈
- 合并记录（R2）：已合并 FT-51（R2E：TagsViewModel.renameTag 失败双反馈同源）
- 优先级：P3
- 类别：状态/事件模型
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsViewModel.kt:140-157`
- 现状与影响：重命名失败既设置 `_message = TagsMessage.Error(error)` 触发 Snackbar，又 `onResult(error)` 触发编辑弹窗内联错误；用户同时收到两处重复错误提示。
- 优化建议：保留弹窗内联错误回调，删除 `_message` 写入；成功提示如需统一 Snackbar 再单走通知。
- 技能依据：kotlin-concurrency-and-flow（单一事件契约）
- 复核补回（R2）：FT-51 TagsScreen.kt:384 位置、Snackbar 被遮罩挡住与测试缺口。
- 状态：已修复（v0.9.9：核验标签重命名仅保留单一路反馈）

## [CP-84] UpdateStatusBannerHost 用本地状态机模拟一次性横幅
- 优先级：P3
- 类别：状态所有权 / 副作用
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:179-232`
- 现状与影响：`UpdateStatusBannerHost` 每次重组读取完整 `UpdateUiState`，并维护 `activeKind/activeKey` 两份快照状态 + `LaunchedEffect` 延时清空来模拟“展示 N 秒后消失”的全局横幅；状态机分散在 UI 层，配置变更或状态抖动难推理。
- 优化建议：把全局横幅的展示/计时状态下沉到 `UpdateManager` 或独立状态持有者（暴露 `banner: StateFlow<UpdateBanner?>`），UI 只渲染当前横幅；必要时通过 key 触发一次性展示。
- 技能依据：compose-state-and-effects（状态归属与效果生命周期）
- 状态：已修复（v0.9.9：核验更新提示条已由状态流驱动）

## [CP-85] 页面级预览与无状态内容接缝缺失
- 优先级：P2
- 类别：测试 / 预览
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/DesignSystemPreviews.kt:137-191`（全仓库仅 12 个 `@Preview`，全部在设计系统文件）；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:214-264`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:164-183`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:217-257`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:110-130`
- 现状与影响：Home/Folder/Settings/Search/Tags/Import/History/Favorites/Player 等页面均以私有/ViewModel 耦合 + 大量回调参数形式存在，没有可直接注入样例状态的无状态 composable，也没有页面级 `@Preview`；UI 改版只能靠整机仪器测试或真机验证。
- 优化建议：为每个屏幕提取 `internal` 的纯状态 `XxxScreen(uiState, actions)` 并添加代表态 `@Preview`（加载/空/错误/正常/大字号），Route 只做 wiring。
- 技能依据：compose-state-and-effects（previewable content composable）、compose-ui-testing-patterns
- 状态：已修复（v0.9.48 为设置、搜索、标签、导入、历史、收藏、播放补页面级代表态 @Preview 并加预览覆盖门禁）

## [CP-87] 页面把 SnackbarHostState 当参数传入私有 Screen
- 优先级：P2
- 类别：Composable API / 可预览性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:75`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:167`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:221`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:180`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesScreen.kt:129`、`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:115`、`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:93`
- 现状与影响：Scaffold/SnackbarHost 的运行时宿主状态从 Route 传入 Screen，Screen 必须与真实 Material Snackbar 绑定，预览与单元测试无法脱离 Activity 运行；也让 Screen 需要接收“运行对象”而非纯数据。
- 优化建议：Screen 自带 `remember { SnackbarHostState() }` 并接收 `message: String?`/`onMessageShown` 槽位，或把 Snackbar 交由外层 Host 统一管理；Screen 只接受不可变状态与回调。
- 技能依据：compose-state-and-effects（composition 运行时对象归属、可预览边界）
- 状态：已修复（v0.9.7：目录/首页/导入 SnackbarHost 改为槽位参数）

## [CP-89] ChoiceChip 的文本内容参数与 expand 形状参数
- 优先级：P3
- 类别：Composable API 设计
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/ChoiceChip.kt:37-46`、`app/src/main/java/com/liyifan/oneframe/ui/components/ChoiceChip.kt:55-68`
- 现状与影响：`ChoiceChip(text: String, expand: Boolean)` 只支持纯文本并把排列开关做成布尔形状参数；无法在选项内放置图标/计数等调用方内容，`expand` 与 `modifier.weight` 混用造成布局约束来源不清。
- 优化建议：保留 `text` 作为语义简写或改为 `content: @Composable () -> Unit` 槽位，使用 `Modifier.fillMaxWidth()` 由调用方控制展开，移除 `expand` 布尔参数。
- 技能依据：compose-component-design（槽位 API、避免布尔形状参数）
- 状态：已修复（v0.9.39 ChoiceChip 移除 expand 参数并迁移全部调用）

## [CP-92] 音频歌词与播放器布局在组合阶段读取 200ms 位置
- 优先级：P3
- 类别：性能 / 重组范围
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLyrics.kt:228-244`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:328-329`
- 现状与影响：`AudioLyricsView` 接收 `positionMs` 并在组合中 `remember(lines, positionMs)` 重算当前行下标；配合 CP-01，每次位置更新都重算歌词行与文本布局，实际只需在行切换时重组。
- 优化建议：把当前行索引计算移到 `LaunchedEffect`/`snapshotFlow` 或 `derivedStateOf` 只暴露当前行与下一行，减少无变化的文本重组。
- 技能依据：compose-performance（派生状态最小化、延迟读取）
- 状态：已修复（v0.9.7：歌词位置读取下沉 derivedState 避免组合读取）

## [CP-93] PlayerScreen 返回键与控制层可见性处理重复逻辑
- 优先级：P3
- 类别：控制流 / 可读性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:186-200`
- 现状与影响：两个 `BackHandler` 分别处理锁定与“隐藏控制层”，第二个 handler 在 `ui.controlsVisible=false` 后又调用 `actions.touchControls()` 重置自动隐藏计时（此时控制层已隐藏，没有计时意义），逻辑分散在入口层。
- 优化建议：将返回键策略归并到状态持有者/动作层（单一 `BackHandler` 按优先级分发），移除隐藏后的无意义计时重置。
- 技能依据：kotlin-control-flow（分支归类）、simplify-changes
- 状态：已修复（v0.9.7：播放页返回键处理合并单一 BackHandler）

## [CP-94] PlayerScreenLayout 组合体同时承担 PlayerView 配置与大量状态分支
- 优先级：P3
- 类别：上帝组件 / 可读性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:80-105`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:237-297`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:425-483`
- 现状与影响：540 行单函数同时负责 AndroidView 配置（视频/字幕样式）、手势层、音频布局、控制层显隐、常驻标题进度条、HUD、结束/错误遮罩与锁定层；任何局部状态变化都重组整块大函数并重建多个 lambda。
- 优化建议：按层拆分子 composable（PlayerSurface、PlayerChrome、PersistentChrome、PlayerOverlaysHost）并让各层只读取所需状态，降低重组范围。
- 技能依据：compose-performance（最小重组范围）、compose-component-design
- 状态：已修复（v0.9.62：视频表面层、常驻标题进度条、浮层宿主、控制层装配、音频层、键盘动作拆为 6 个文件后，再把焦点目标与焦点/弹层归还/表面重建副作用、手势提示与 Snackbar 副作用、键盘事件路由、错误移除状态、常驻文案与 tabletop 控制组拆为 6 个文件，PlayerScreenLayout.kt 2013→587 行，主编排函数 1160→499 行）

## [CP-96] 首次组合中同步读 SharedPreferences/磁盘数据
- 优先级：P3
- 类别：性能 / 副作用
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:92-101`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerNotificationPermission.kt:102-104`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:123-125`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:74-75`
- 现状与影响：多处 `remember { store.load() }` 或 ViewModel 构造函数同步读 SharedPreferences/解析数据，在组合/主线程阶段完成磁盘或 ContentResolver 相关工作，冷启动或低端机有掉帧风险。
- 优化建议：把存储读取放到 ViewModel/应用级 IO 协程并通过状态流暴露（Loading→Ready），组合层只 observe 状态。
- 技能依据：kotlin-concurrency-and-flow（阻塞工作归属）、compose-state-and-effects
- 状态：已修复（v0.9.33 复核：NetworkMediaDialog.kt:295-301 经 withContext(IO) 读取历史，FolderViewModel.kt:206 使用 preferencesDispatcher，SearchViewModel.kt:342 IO 加载；组合层无同步磁盘读）

## [CP-97] 亮度弹层硬编码「1%–100%」范围文案
- 优先级：P3
- 类别：i18n / 一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/BrightnessTimerSheets.kt:106`
- 现状与影响：亮度范围文案直接写成字符串常量，未走 `stringResource`；切换英文界面或后续调整范围时无法本地化且与其他弹层文案来源不一致。
- 优化建议：新增字符串资源（必要时带范围占位符）并改用 `stringResource`，范围常量与 `BRIGHTNESS_MIN/MAX` 共享避免漂移。
- 技能依据：compose-component-design（文案资源化）
- 状态：已修复（v0.9.7：亮度弹层范围文案资源化）

## [CP-99] 播放器弹层 Sheet 状态与可见性双源真相
- 优先级：P3
- 类别：状态所有权 / 一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:59-65`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:102-112`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:336-342`
- 现状与影响：每个弹层的可见性由 `PlayerScreenState` 布尔值维护，同时 `PlayerSheetStates` 又持有 Material3 `SheetState`，两者可能不同步（例如手势下滑触发 onDismissRequest 与显式关闭竞态），切集时需手写 7 行布尔重置。
- 优化建议：封装单弹层开关状态（`show/hide` 方法同时协调布尔与 `SheetState`），切集调用统一 `closeAllSheets()`；避免两套状态分散在各处重置。
- 技能依据：compose-state-and-effects（单一最低责任所有者）
- 状态：已修复（v0.9.7：弹层单源 activeSheet 管理）

## [CP-100] 收藏/历史/目录 Snackbar 与撤销状态重复模式未抽取
- 优先级：P3
- 类别：重复逻辑 / 简化
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMessages.kt（原引行号越界，已按当前源码移除行号）`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryMessages.kt:1-80`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesScreen.kt:55-74`
- 现状与影响：三个页面各自实现“消息收集 → 关闭当前 Snackbar → 显示 Info/Undoable + actionLabel → 回调撤销”的流程，重复处理 SnackbarDuration 与撤销槽语义，容易出现行为不一致。
- 优化建议：抽取共享 `AppUndoSnackbarHost`/`SnackbarMessageQueue`（单 Channel + 取消旧消息 + 撤销动作），三页复用并统一消息模型。
- 技能依据：kotlin-concurrency-and-flow（单一交付语义）、simplify-changes
- 状态：已修复（v0.9.38 抽共享 AppUndoSnackbar 模型/宿主供目录历史收藏复用）

### 检查通过项
- 播放器状态容器已普遍使用 `@Stable` 标注，`PlayerSheetStates/PlayerSleepTimerState` 明确集中管理；睡眠定时以 `rememberSaveable` 保存选项/截止时间/自定义分钟。
- `PlayerScreen` 的进度落盘已按 `PlaybackResumePolicy.shouldPersist` 做 5 秒节流，无痕播放经 `IncognitoPolicy` 跳过写库。
- `PlayerRoute` 三态切换使用 `AnimatedContent` 且带稳定 key，无 AnimatedVisibility/AnimatedContent 误用为纯淡入淡出的明显问题（仅有捕获外层状态问题见 CP-09）。
- `rememberSeekFramePreview` 已改为 `LaunchedEffect(loader, active)` + `snapshotFlow` + `collectLatest`，拖动才启动精确抽取；`SeekFramePreviewLoader` 在 `DisposableEffect` 中 `release()` 并取消作用域。
- `MediaThumbnail` 淡入 alpha 已在 `graphicsLayer` 绘制相位读取，没有逐帧重组。
- `SettingsComponents.SwitchRow` 已合并为整行 `toggleable(Role.Switch)` + 非交互 `Switch(onCheckedChange = null)`，无重复焦点节点。
- `PlayerSeekBar` 已实现 48dp 热区、RTL 镜像、指针取消回滚、1 秒差异节流语义、D-pad 左右 10 秒、无障碍自定义动作，并有对应仪器测试（`PlayerSeekBarTest`、`PlayerSeekBarRtlTest`）。
- `PlayerGestureLayer` 以 `pointerInput` 为键并在取消时回调回滚；手势取消/长按/HUD 已有 `PlayerFeedbackTest` 与 `PlayerGestureLayerTest` 覆盖。
- 离线/无网络/取消/权限拒绝等错误路径在多数数据层 ViewModel 中均按 `CancellationException` 重抛后捕获其余异常；`PlaybackEngine` 的 Equalizer 创建与释放均以 `runCatching` 静默降级并有状态复位。
- `MainActivity` 的 Intent 解析已重置外部 Intent 防重播；深链/外部媒体/快捷方式通过 `LaunchedEffect` 消费并回调清空，Activity 无静态 Context/View 泄漏。
- `PlaybackService` 只持有 MediaSession，不释放共享 ExoPlayer；`PlayerCapture` 在失败/取消路径回收 Bitmap，无 `!!` 强制解包（全源码未发现 `!!`）。
- 图标/字符串资源基本全部使用 `stringResource` 与 `AppIcons`；`PlayerOverlays`、`PlayerStateViews`、`PlayerLockOverlay`、`PlayerAudioLayout` 等已接入 `appTopSafeInsets`/`safeDrawing` 安全区。

---

<a id="domain-03-and"></a>

# Android 平台能力与系统集成审计清单（OneFrame Player v0.8.9）

> 审计日期：2026-12-17 · 只读审计 · 未运行 gradle/模拟器
> 依据技能：`adaptive`、`edge-to-edge`、`glance-appwidget-updates-and-memory`、`glance-canonical-layouts`、`leanback-to-compose-tv-migration`、`navigation-event`、`jetpack-compose-performance`、`android-profiler`、`anr-audit-and-fix`、`testing-setup`、`android-cli`

## [AND-01] 移除 MainActivity 的 configChanges，让系统正常重建并验证状态保持
- 优先级：P1
- 类别：自适应布局 / 状态保持
- 证据：`app/src/main/AndroidManifest.xml:69`
- 现状与影响：`MainActivity` 声明 `android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden"`。`adaptive` 技能明确禁止用 `configChanges` 抑制重建：它会掩盖状态丢失缺陷、阻断自适应资源重载，也让系统无法按新窗口尺寸重建行为；折叠屏/多窗口/旋转时只靠 Composable 重组，`remember` 状态与 ViewModel 生命周期偏离标准路径。
- 优化建议：删除该属性；随后系统审计每个 `remember`/滚动/播放器状态并按 AND-09 迁移为 `rememberSaveable` 或 ViewModel 持有；为旋转、折叠展开、多窗口缩放补 `DeviceConfigurationOverride` / 设备测试。
- 技能依据：`adaptive`（Step 7 明确要求不得添加 `configChanges` / `screenOrientation`）
- 裁决（R2E/R3）：先按 PL-07 将播放所有权移出 Activity 组合生命周期并用 AND-09/AND-73 恢复状态，再执行本条删除 configChanges；PL-09/TV-33 的 configChanges 诉求以本条为准，不再扩大 configChanges。
- 验收：模拟器/真机实测记录 + 相关单测或仪器测试通过；资源/Manifest 变更需 lintDebug 与 assembleDebug 通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）


## [AND-03] 为大屏补齐列表-详情 / 辅栏多窗格布局
- 优先级：P2
- 类别：自适应布局 / 多窗格
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:145-366`、`gradle/libs.versions.toml:9`（navigationCompose 2.8.5）
- 现状与影响：全应用十二屏均为单窗格整页跳转，项目使用 Navigation Compose 2.8.5 而非 Navigation 3 `SceneStrategy`；目录列表→播放器/详情、设置一级→二级、搜索→结果在展开宽度（≥840dp）下仍整屏替换，浪费平板/折叠屏/桌面横向空间。
- 优化建议：评估 Navigation 3 与 `ListDetailSceneStrategy` / `SupportingPaneSceneStrategy`；优先把「目录媒体网格 + 媒体信息/操作」和「设置分类 + 设置详情」做成双窗格；详情处于列表-详情模式时隐藏返回箭头并关闭全屏沉浸；注意播放器等需要全屏媒体空间的详情默认保持单窗格。
- 技能依据：`adaptive`（Step 4）
- 状态：已修复（v0.9.50 展开宽度 ≥840dp 目录列表-详情双窗格：左栏子文件夹单选、右栏详情媒体，紧凑/中等宽度零改动）

## [AND-07] 播放器屏幕方向锁定与全屏旋转在大屏/折叠屏上的适配
- 优先级：P2
- 类别：自适应布局 / 屏幕方向
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:46-50,183-187`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:92-97`
- 现状与影响：播放器按设置调用 `Activity.requestedOrientation`（含 `SENSOR_LANDSCAPE`/`SENSOR_PORTRAIT` 与全屏按钮 `toggleFullscreenOrientation`），并配合清单 `configChanges` 原地旋转；在平板/折叠屏/多窗口上系统（targetSdk 36 大屏起）会忽略方向锁定或产生窗口重排闪跳，旋转按钮在大屏上也失去意义；`PlayerOrientationEffects` 在离开时恢复初始方向，但折叠展开/收起时无姿态适配。
- 优化建议：仅在紧凑宽度设备应用横竖屏偏好；大屏（EXPANDED/MEDIUM）隐藏或禁用「横竖屏切换」按钮并允许自由缩放窗口；移除 `configChanges` 后让方向变化走正常重建+状态恢复；折叠屏 tabletop 姿态下使用铰链信息将视频放上半屏、控件放下半屏（可参考 `adaptive` 的 foldable-tabletop 参考）。
- 技能依据：`adaptive`（Step 7、Step 9、letterboxing）
- 状态：已修复（v0.9.7：非紧凑宽度隐藏横竖屏按钮并适配方向）

## [AND-08] 折叠屏桌面姿态（tabletop）与铰链/折痕避让缺失
- 优先级：P3
- 类别：自适应布局 / 折叠屏
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:218-297`（无 FoldingFeature / WindowLayoutInfo 读取）
- 现状与影响：全项目未监听 `WindowInfoTracker.windowLayoutInfo` / `FoldingFeature`；折叠屏半折放置时播放器与音频页无法把画面/封面放上半屏、把进度条/播放控制放下半屏，控件也可能跨越铰链区域。
- 优化建议：在播放页与音频页读取 `FoldingFeature`（`HALF_OPENED` / `isSeparating`）并基于铰链位置调整布局；无折叠姿态时回退现有布局；为双屏/铰链添加测试或模拟器验证。
- 技能依据：`adaptive`（Step 9、foldable-tabletop）
- 状态：已修复（v0.9.44 折叠屏 tabletop 半折态播放/音频页上下分区并避让铰链（androidx.window 1.3.0））

## [AND-09] 补全可保存状态与进程死亡恢复（含外部媒体/队列交接）
- 优先级：P2
- 类别：状态保持
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:76-79`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:136`、`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:125-128`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:289-290`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:38-90`、`app/src/main/java/com/liyifan/oneframe/ui/player/ExternalMediaHandoff.kt`
- 现状与影响：大量交互状态（首页重命名/删除对话框与网络媒体弹窗、搜索清空确认、标签弹窗、排序菜单、导入权限标记等）使用 `remember { mutableStateOf }` 而非 `rememberSaveable`；`PlayerScreenState`、`PlayerItemState`、`PlayerScreen` 的 `playerView/lastPlayedItemId/hasPreparedOnce` 全为 `remember`；`ExternalMediaHandoff` 与 `PlaybackQueueHandoff` 是进程内单例，进程被回收后路由仍指向 `player/-1`，恢复时只剩「外部媒体已丢失」错误。移除 `configChanges` 后若仍不补 `rememberSaveable`，旋转/折叠即可复现状态丢失。
- 优化建议：按 `adaptive` Step 7.1/7.2 系统审计所有 `remember`，把用户输入、对话框开关、页面内模式迁为 `rememberSaveable`（复杂对象用 `stateSaver`/`@Serializable`）；播放器会话状态放 ViewModel 或 `SavedStateHandle`；外部媒体交接/队列交接改由 `SavedStateHandle` 或持久缓存恢复；滚动状态保持 `rememberLazyListState/rememberLazyGridState`（已达标）。
- 技能依据：`adaptive`（Step 7）、`jetpack-compose-performance`（状态与 effects）
- 状态：已修复（v0.9.33 复核：PlayerViewModel.kt:562-618 将队列/索引/位置/外部条目经 PlayerSessionSnapshot 写入 SavedStateHandle 并在重建时恢复；PlayerSessionSnapshotTest/ExternalMediaHandoffTest 覆盖）

## [AND-10] 补齐桌面级输入体验：键盘快捷键、工具提示与指针/光标
- 优先级：P3
- 类别：自适应布局 / 桌面输入
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSeekPreview.kt`（无按键映射）、`app/src/main/java/com/liyifan/oneframe/ui/components/AppTooltip.kt`（仅长按提示）、全项目无 `KeyEvent` 全局快捷键处理
- 现状与影响：应用声明 `resizeableActivity=true` 可在桌面模式/ChromeOS/外接键盘设备运行，但除播放器方向键唤出控制层与进度条 D-pad 微调外，没有空格/方向键播放控制、返回到处、搜索快捷键（Ctrl+F）等桌面键盘快捷键；工具提示仅是 long-press 语义，鼠标悬停不显示；默认箭头光标未按可交互/文本区域调整。
- 优化建议：为播放页、搜索页、网格列表添加 `onPreviewKeyEvent` 快捷键映射并给出 `TooltipArea`（悬停+长按）提示；对 `clickable` 卡片使用可交互光标或手型光标，文本区使用 I-beam；在桌面/平板外接键盘设备上验证。
- 技能依据：`adaptive`（Step 8 及 keyboard_shortcuts / tooltips / custom_cursors 参考）
- 状态：已修复（v0.9.44 播放页键盘快捷键、图标按钮鼠标悬停提示与手型光标）

## [AND-11] 缺少多形态因子预览与截图验证基础设施
- 优先级：P2
- 类别：自适应布局 / 验证
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/DesignSystemPreviews.kt:1-195`、`app/build.gradle.kts:44-48`、`gradle/libs.versions.toml:2`（AGP 8.7.3）
- 现状与影响：仅有一套设计系统画廊 `@Preview`，没有 Phone/Foldable/Tablet/Desktop 多形态预览注解，也没有接入 Compose Preview Screenshot Testing 或 Paparazzi/Roborazzi；`ThemeAuditScreenshotTest` 只是把 JPEG 写到外部存储供人工查看（见 AND-70），布局回归无法自动拦截。
- 优化建议：按 `adaptive` Step 1 建立 `@FormFactorPreviews`（PHONE/FOLDABLE/TABLET/DESKTOP）与关键页面预览；AGP 8.7.3 低于 9.5.0-alpha03，按 `testing-setup` 采用已弃用的独立插件 `com.android.compose.screenshot` 或先用 Robolectric/Roborazzi 本地方案；不要为此升级 AGP，单独排期。
- 技能依据：`adaptive`（Step 1）、`testing-setup`（Step 8、Step 3）
- 状态：已修复（v0.9.44 新增 Phone/Foldable/Tablet/Desktop 多形态预览（FormFactorPreviews））

## [AND-12] 宽屏/多窗口下仍强制沉浸式隐藏系统栏
- 优先级：P2
- 类别：自适应布局 / 全屏模式
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:129-153`
- 现状与影响：`PlayerSystemBarsEffect` 在所有设备上只要视频控制层隐藏就调用 `controller.hide(systemBars)`；`adaptive` 要求全屏沉浸模式在较大屏幕（平板/桌面/多窗口）上应停用，否则桌面模式/ChromeOS 窗口会失去顶部窗口控制条、状态栏与导航手势区，影响多任务操作。
- 优化建议：结合窗口尺寸类/桌面模式判断：紧凑手机竖屏保持沉浸；MEDIUM/EXPANDED 或自由窗口仅让视频撑满窗口内容区而不隐藏系统栏（或保底显示窗口装饰）；保留进入/退出全屏的显式手势与返回恢复。
- 技能依据：`adaptive`（Step 3：全屏模式在大屏停用）
- 状态：已修复（v0.9.7：仅紧凑宽度且非多窗口隐藏系统栏）

## [AND-13] MainActivity 缺少 windowSoftInputMode="adjustResize"
- 优先级：P1
- 类别：Edge-to-edge / IME
- 证据：`app/src/main/AndroidManifest.xml:66-74`（无 `android:windowSoftInputMode`）
- 现状与影响：应用已 `enableEdgeToEdge()` 且 targetSdk 35；清单未声明 `adjustResize`。`edge-to-edge` 技能要求所有使用软键盘的 Activity 显式设置 `adjustResize`，否则 IME insets 的分发/动画在部分系统版本与主题下不稳定，输入框被键盘遮挡或出现跳动。
- 优化建议：在 `MainActivity` 增加 `android:windowSoftInputMode="adjustResize"`（不要用已弃用的 `SOFT_INPUT_ADJUST_RESIZE` 代码设置）；随后按 AND-14 在 Compose 层消费 IME insets。
- 技能依据：`edge-to-edge`（Step 2、IME）
- 验收：模拟器/真机实测记录 + 相关单测或仪器测试通过；资源/Manifest 变更需 lintDebug 与 assembleDebug 通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [AND-14] 所有含输入框的页面缺少 IME insets 消费
- 合并记录：已合并去重重复条目 SLOP-15
- 优先级：P1
- 类别：Edge-to-edge / IME
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:157-186,426-483`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:178+`、`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:131,158,332`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderSearchBar.kt:64`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportSearchBar.kt:54`
- 现状与影响：这些页面的 `Scaffold` 均使用默认 `contentWindowInsets`（不含 IME），输入框、结果列表与底部操作栏没有 `imePadding()`、`fitInside(WindowInsetsRulers.Ime.current)` 或 `contentWindowInsets = WindowInsets.safeDrawing`；展开键盘后列表底部条目/搜索历史/底部汇总栏会被键盘遮挡，无法滚到可见区域。
- 优化建议：按 `edge-to-edge` IME 模式二选一：`Scaffold(contentWindowInsets = WindowInsets.safeDrawing)` 并把 `innerPadding` 通过 `consumeWindowInsets` + `contentPadding` 传给列表；或在内容容器使用 `Modifier.fitInside(WindowInsetsRulers.Ime.current)`（优先）或 `imePadding()` 置于 `verticalScroll` 之前，严禁同时用 `contentWindowInsets=safeDrawing` 和 `imePadding()` 造成双倍留白。
- 技能依据：`edge-to-edge`（Step 1、IME）
- 运行时实锤（R1D）：Gboard 弹出时搜索空态最后一行被遮挡且页面不可滚动（本条已并入原 SLOP-15）。
- 验收：模拟器/真机实测记录 + 相关单测或仪器测试通过；资源/Manifest 变更需 lintDebug 与 assembleDebug 通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [AND-15] Scaffold 内边距直接 padding 到父容器导致列表不能滚到系统栏后
- 优先级：P2
- 类别：Edge-to-edge / 列表
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:233-243,257,294`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:189-195`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:299-307`
- 现状与影响：多屏把 `Scaffold` 的 `padding` 作为 `Modifier.padding(padding)` 加到父容器上，且列表 `contentPadding` 只写视觉基线（`screenBottom=32dp`）不含系统栏底部 inset；这既裁剪了滚动内容（无法 edge-to-edge 滚到导航栏后面），又可能在手势导航/三键导航不同高度下底部留白不一致（`edge-to-edge` Lists 要求把 inset 给 `contentPadding` 而非父容器）。
- 优化建议：让列表/滚动容器直接消费 `innerPadding`：`Modifier.fillMaxSize()` + `contentPadding = innerPadding + 视觉基线`，或使用 `Modifier.consumeWindowInsets(innerPadding)`；父容器不再统一 `.padding(padding)`；非滚动页面才保留内边距。
- 技能依据：`edge-to-edge`（Step 3、Lists）
- 状态：已修复（v0.9.35 Hidden/Favorites/Folder/Import/History 改滚动内容内边距）

## [AND-16] 底部弹层与对话框中的输入框未处理 IME 与横屏系统栏/开孔
- 优先级：P2
- 类别：Edge-to-edge / 弹层
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:101,174`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:125-277`、`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:133-166`、`app/src/main/java/com/liyifan/oneframe/ui/folder/RenameMediaDialog.kt:91-128`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:187-231`
- 现状与影响：`ModalBottomSheet` 仅设置 `contentWindowInsets = appSheetWindowInsets()`（顶部/横向/底部 safeDrawing），未给内部输入框加 `imePadding`/`fitInside`；`AlertDialog` 输入框（重命名、网络 URL、标签新建、文件夹别名）无任何 IME insets 处理，键盘弹出时按钮/输入框被遮住；横屏时对话框与弹层也没有针对开孔/横置导航栏做额外避让验证。
- 优化建议：底部弹层的内容容器在 `verticalScroll` 之前加 `Modifier.imePadding()` 或 `fitInside(WindowInsetsRulers.Ime.current)`，并确认不与 `contentWindowInsets` 重复；对话框表单把内容放到 `Modifier.verticalScroll(rememberScrollState()).imePadding()` 的可滚动列；横屏平板/开孔设备用模拟器验证。
- 技能依据：`edge-to-edge`（Step 3、IME、Dialogs）
- 状态：已修复（v0.9.33 复核：输入弹窗/弹层均补 imePadding/verticalScroll：HomeDialogs.kt:244、RenameMediaDialog.kt:135、FolderTagDialog.kt:170、NetworkMediaDialog.kt:328/651、PlayerSheets.kt:111；FullScreenImePaddingGateTest 门禁）

## [AND-17] 未设置 isNavigationBarContrastEnforced=false，三键导航栏出现额外半透明遮罩
- 优先级：P3
- 类别：Edge-to-edge / 系统栏
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:304-315`（`enableEdgeToEdge` 后未调整 `window.isNavigationBarContrastEnforced`）
- 现状与影响：`edge-to-edge` 指出 `enableEdgeToEdge()` 会把 `isNavigationBarContrastEnforced` 设为 true，在 SDK 29+ 三键导航下系统会叠加半透明底部遮罩，削弱自绘底部栏/弹层背景的主题色一致性；自定义九套主题与纯黑 OLED 主题尤其受影响。
- 优化建议：在每个使用 Scaffold/底部栏/底部弹层的 Activity（当前仅 MainActivity）在 API 29+ 将 `window.isNavigationBarContrastEnforced = false`，并在三键/手势导航与深色/纯黑主题下验证系统栏图标对比度。
- 技能依据：`edge-to-edge`（Navigation Bar Contrast & System Bar Icons）
- 状态：已修复（v0.9.33 复核：MainActivity.kt:706 设置 window.isNavigationBarContrastEnforced=false，MainActivityNavigationBarPolicyTest 覆盖）

## [AND-18] 系统栏图标明暗存在三处互相覆盖的控制源
- 合并记录：已合并去重重复条目 CP-83
- 优先级：P2
- 类别：Edge-to-edge / 系统栏
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:304-315,328-334`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:94-156,159-175`
- 现状与影响：`MainActivity` 使用 `ComponentActivity.enableEdgeToEdge(...)`（技能说明其会自动管理图标颜色），同时又在 `SideEffect` 中通过 `WindowCompat.getInsetsController` 反复写入 `isAppearanceLightStatusBars/NavigationBars`；播放页 `PlayerSystemBarsEffect`/`RestoreSystemBarsEffect` 再写同一控制器，且 `RestoreSystemBarsEffect` 的 `onDispose` 使用的是离开组合时的 `paletteIsLight`。主题动画/系统深浅切换/播放器进出期间可能出现图标明暗竞争与闪烁。
- 优化建议：确定单一控制源：若继续用 `ComponentActivity.enableEdgeToEdge`，移除 `SideEffect` 中重复设置（或改为仅跟随主题动画重建时调用 `enableEdgeToEdge`）；播放器视频强制浅色图标逻辑集中到一个 Effect，并在离开时以当前主题色恢复；`PlayerSystemBarsEffect` 改为 `SideEffect`（同步窗口操作），移除空的 `onDispose { }`。
- 技能依据：`edge-to-edge`（Navigation Bar Contrast）、`jetpack-compose-performance`（Effects）
- 状态：已修复（v0.9.7：系统栏明暗按最新主题统一来源）

## [AND-19] 升级 compileSdk 36+ 并迁移到 NavigationEvent / NavigationBackHandler
- 合并记录：已合并去重重复条目 TV-40
- 优先级：P2
- 类别：导航事件 / 预测式返回
- 证据：`app/build.gradle.kts:20,25`（compileSdk/targetSdk 35）、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:267`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:106`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:117`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:186-200`
- 现状与影响：项目仍用 `androidx.activity.compose.BackHandler`（4 个页面共 5 处）且 compileSdk 35 低于 `navigation-event` 要求的 36；没有 `androidx.navigationevent` 依赖与 `NavigationBackHandler`，无法为手势返回提供连续进度与可中断动画，未来 SDK 36+ 默认启用预测式返回时行为与视觉仍是旧式。
- 优化建议：升级 compileSdk/targetSdk 到 36+ 并引入 `androidx.navigationevent`；将 `BackHandler` 迁为 `NavigationBackHandler` + `rememberNavigationEventState`，在 `onBackCompleted` 内做条件分支；保留 `enableOnBackInvokedCallback=true`；`ComponentActivity` 自带 dispatcher，不要自建 owner，Dialog/ModalBottomSheet 使用自动 `ComponentDialog` owner，不要重复 `CompositionLocalProvider`。
- 技能依据：`navigation-event`（Step 1–4、Checklist）
- 状态：已修复（v0.9.60：compileSdk 与 targetSdk 升至 36；引入 androidx.navigationevent 1.2.0，六页返回拦截迁至 AppNavigationBackHandler（NavigationBackHandler + rememberNavigationEventState），MainActivity 提供 LocalNavigationEventDispatcherOwner，保留 enableOnBackInvokedCallback）

## [AND-20] 为返回手势补全预测式返回动画与进度反馈
- 优先级：P2
- 类别：导航事件 / 预测式返回
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:145-163`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:186-200,459-478`
- 现状与影响：屏幕转场是固定 220ms/140ms 普通 `NavHost` 动画；播放页返回会依据锁定/控制层/弹层分支消费返回，但 `BackHandler` 不暴露预测进度，用户无法在手指拖动时预览「隐藏控制层」「解锁」「退出页面」将发生哪一种，属于预测式返回缺失。
- 优化建议：评估迁移到 Navigation 3 或配合 `NavigationEventState` 为播放器锁定/控制层提供可中止的返回进度动画（如控制层随 `progress` 淡出）；`NavHost` 转场改为基于 `NavBackStackEntry` 的预测返回进度或等 Nav3 场景 API 支持；返回手势取消时要能回滚状态。
- 技能依据：`navigation-event`（handle-back 指南、Checklist）
- 状态：已修复（v0.9.60：播放页返回手势进行中按 NavigationEventState 过渡进度预览淡出控制层（仅绘制阶段读取，取消手势自动恢复），其余页面在手势完成后执行动作）

## [AND-21] FolderScreen/ImportScreen 的 BackHandler 始终启用且多分支，拦截了系统返回预览
- 优先级：P3
- 类别：导航事件
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:106-130`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:117-135`
- 现状与影响：`FolderScreen` 的 `BackHandler` 无 `enabled` 条件，根目录时也在回调里再调用 `onBack()`；`ImportScreen` 同样把所有返回逻辑塞进单个始终启用回调。对外部容器而言，返回事件永远被拦截且无法区分「页面内消费」与「交给 NavHost」，预测式返回与返回栈测试都更难实现。
- 优化建议：改为单一 `NavigationBackHandler`（或 `BackHandler(enabled = canHandleBack) { ... }`），只在确有待处理内部状态时启用；根目录时 `isBackEnabled = false` 让事件自然冒泡给 NavHost；条件分支统一放在 `onBackCompleted` 内，确保 1:1 state/handler。
- 技能依据：`navigation-event`（多 handler 规则、handle-back）
- 状态：已修复（v0.9.7：目录 BackHandler 仅在存在弹层/多选/搜索/子目录时启用）

## [AND-22] Activity 一次性载荷在重建/进程恢复时丢失
- 优先级：P2
- 类别：状态保持 / 入口意图
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:71-75,286-293,347-357`
- 现状与影响：`pendingShortcut/pendingExternalMedia/pendingDeepLink` 是 Activity 字段中的 `MutableStateFlow`，仅在 `savedInstanceState == null` 时解析初始 Intent；一旦用户旋转/折叠（移除 `configChanges` 后必发生）或进程被回收重建，`savedInstanceState != null` 跳过解析且原 Intent 已在 `handleIncomingIntent` 中被 `setIntent(Intent(ACTION_MAIN))` 清空，正在进行的分享队列/深链跳转丢失。
- 优化建议：把待处理载荷写入 `SavedStateHandle`（或 `onSaveInstanceState`）并在重建时恢复后再调用 `onShortcutHandled/onExternalMediaHandled/onDeepLinkHandled`；`setIntent(ACTION_MAIN)` 可保留一个标记位说明已消费；分享队列数据可放 `SavedStateHandle`/持久化临时文件。
- 技能依据：`adaptive`（Step 7 状态保持）、`navigation-event`（setup）
- 状态：已修复（v0.9.7：核验重建恢复快捷方式/外部媒体/深链载荷已实现）

## [AND-23] Android TV 入口仍使用手机 Material3，没有引入 androidx.tv.material3
- 优先级：P1
- 类别：Android TV / Compose for TV
- 证据：`app/src/main/AndroidManifest.xml:30-35,131-134`（声明 leanback 特性与 LEANBACK_LAUNCHER）、`app/build.gradle.kts:86-96`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt`
- 现状与影响：清单明确支持 Android TV（`LEANBACK_LAUNCHER` 别名、banner、`leanback required=false`），但依赖中只有 `androidx.compose.material3`，没有 `androidx.tv:tv-material:1.1.0`；TV 上使用的是触屏 M3 组件（`NavigationRail`、普通卡片、DropdownMenu），缺少 TV Material3 内置的 D-pad 焦点处理、焦点缩放（`CompactCard`/`ClassicCard` + `CardDefaults.scale(focusedScale=1.1f)`）与 10-foot 排版/形状，遥控器体验明显低于 TV 规范。
- 优化建议：按 `leanback-to-compose-tv-migration` 分阶段引入 `androidx.tv:tv-material:1.1.0` 与 `TvMaterialTheme`，把浏览/卡片/列表/设置页面替换为 `CompactCard`、`ListItem`、TV Button 等；明确 import 不用通配符；文件名按屏幕命名；保留移动端 M3 或通过设备类型切换主题组件。
- 技能依据：`leanback-to-compose-tv-migration`（Core architecture、Component mapping、Phased migration）
- 验收：模拟器/真机实测记录 + 相关单测或仪器测试通过；资源/Manifest 变更需 lintDebug 与 assembleDebug 通过。
- 证据等级：静态扫描
- 状态：部分修复（v0.9.66 第一阶段：引入 androidx.tv:tv-material:1.1.0 与 ui/components/tv 子包（TvCard/TvFolderCard/TvMediaCard/TvMediaListRow/TvButton + 局部 TvMaterialThemeScope），首页文件夹卡、目录子文件夹网格卡与目录媒体网格卡/列表行经 shouldUseTvComponents(rememberTelevisionDevice()) 分流，手机/平板路径不变；待真实 TV 设备验收 D-pad 焦点/TalkBack/视觉并继续迁移设置、导航与播放控制）

## [AND-28] 视频播放仍用 AndroidView(PlayerView)，未迁移 Media3 Compose PlayerSurface
- 优先级：P2
- 类别：Android TV / Media3 Compose
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:55-60,238-284`、`app/build.gradle.kts:92-96`、`gradle/libs.versions.toml:11`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerCapture.kt:58-66`
- 现状与影响：播放页通过 `AndroidView { PlayerView(...) }` 包装旧 View 播放器控件；项目未引入 `androidx.media3:media3-ui-compose` 与 `media3-ui-compose-material3`（技能要求 1.9.0+），也没有使用 `PlayerSurface` 与标准 `PlayPauseButton`/`SeekBackButton`/`SeekForwardButton` 传输控制；`PlayerCapture` 又强依赖 `PlayerView.videoSurfaceView`，迁移成本被放大；`AndroidView` 的 `update` 块每次重组都会重设 player/resizeMode/字幕样式（见 CP-01）。
- 优化建议：先升级 Media3 到 1.9.0+（可利用 1.11.1），用 `PlayerSurface(player, Modifier.fillMaxSize())` 替代 `PlayerView`；在底部控制层叠加 `media3-ui-compose-material3` 的 `PlayPauseButton`/`SeekBackButton`/`SeekForwardButton` 作为 TV 最低控制集；截图方案改用 Media3 帧/`PixelCopy` 从 `PlayerSurface` 对应 SurfaceView（或 Compose TextureView/`VideoFrameMetadataListener`）获取，替换 `PlayerView` 依赖。
- 技能依据：`leanback-to-compose-tv-migration`（Media3 video playback、Prohibition of legacy AndroidView wrappers）
- 复核修订（R3）：原 AND-50 已并入 CP-01。
- 状态：不修（v0.9.64 用户拍板：保持 PlayerView 承载视频；字幕视图、画面缩放与截图均依赖 PlayerView 且工作稳定，迁移到 PlayerSurface 需重写截图与字幕安全区并回归 PiP 与 TV，用户几乎感知不到收益）

## [AND-30] TV 卡片焦点反馈只有 2dp 描边、无焦点缩放与遥控器焦点状态验证
- 优先级：P3
- 类别：Android TV / 焦点视觉
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/AppFocusIndication.kt`、`app/src/main/java/com/liyifan/oneframe/ui/components/AppFocusRing.kt`、`app/src/main/java/com/liyifan/oneframe/ui/theme/ComponentTokens.kt`
- 现状与影响：TV 焦点反馈统一由自绘 `AppFocusIndication` 画 2dp accent 焦点环；没有 TV 标准的 1.1x 缩放焦点动画（`CardDefaults.scale`/`ClickableSurfaceDefaults.scale`），在 3 米观看距离下焦点变化不够醒目；焦点环颜色/对比度也未在 TV 低对比度面板上验证。
- 优化建议：为 TV 卡片/按钮引入焦点 scale（基于 `androidx.tv.material3` 或自绘 `graphicsLayer` 动画，且提供关闭缩放选项）；焦点环可加粗/加内衬并做对比度验证；添加 TV 截图或设备验证用例检查聚焦态可辨识度。
- 技能依据：`leanback-to-compose-tv-migration`（10-foot Color contrast、Focus zoom animation）
- 状态：已修复（v0.9.44 TV/键盘输入下主要卡片与按钮 1.05× 焦点缩放（graphicsLayer，不改布局），触屏不缩放）

## [AND-32] 桌面小组件仍是经典 RemoteViews，未使用 Glance 及响应式尺寸
- 优先级：P2
- 类别：小组件 / Glance
- 证据：`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:43-69,283-304`、`app/build.gradle.kts:86-96`、`gradle/libs.versions.toml`
- 现状与影响：小组件由 `AppWidgetProvider` + `RemoteViews` 手写，依赖中完全没有 `androidx.glance:glance-appwidget` / `glance-material3`；无法声明 `SizeMode.Responsive`/`SizeMode.Exact` 响应式布局、无法用 `provideGlance`/`DataStore` 状态同步与组合式 UI，且没有后续卡片/多种配置扩展能力；经典 provider 缺少 `onCompositionError` 类零位图降级兜底（当前无位图，仅文本，风险低）。
- 优化建议：按 `glance-appwidget-updates-and-memory` Step 1 引入 Glance 1.2.0+（保留现有包名/工具链，必要时单独评估 compileSdk 37），将 Provider 迁移为 `GlanceAppWidget` + `GlanceAppWidgetReceiver`；使用 `SizeMode.Responsive`/`Exact` 与 `LocalSize` 做响应式排版；状态通过 `updateAppWidgetState`/DataStore 更新后显式 `update(context, glanceId)/updateAll(context)`；若保留 RemoteViews，则补齐 `onCompositionError` 同类降级（更新失败回退纯文本布局）。
- 技能依据：`glance-appwidget-updates-and-memory`（Step 1–3）、`glance-canonical-layouts`（Prerequisites、Checklist）
- 状态：已修复（v0.9.39 收口：docs/architecture.md ADR-AND-32 记录保留 RemoteViews 决策，核对 onUpdate/onAppWidgetOptionsChanged 按 OPTION_APPWIDGET_MIN_HEIGHT 刷新 compact/regular 与更新时间）

## [AND-33] widget info 使用裸 dp 且缺 previewLayout/previewImage，最小高度下内容被裁切
- 优先级：P2
- 类别：小组件 / 尺寸与规范
- 证据：`app/src/main/res/xml/widget_continue_watching_info.xml:5-13`、`app/src/main/res/layout/widget_continue_watching.xml:3-11,64-85`
- 现状与影响：`minWidth/minHeight/minResizeWidth/minResizeHeight` 全是裸 dp 字面量而非 `@dimen` 引用，且缺 `android:previewLayout`（API 31+）与 `android:previewImage`，在小组件选择器里没有真实预览；布局固定 16dp padding + 标题 15sp + 副标题 12sp + 进度条 + 更新时间约需 84dp 高，但 `minResizeHeight=70dp` / `targetCellHeight=2` 的小高度下底部时间行会被裁切或压缩。
- 优化建议：把尺寸落为 `dimens.xml` 资源引用；为不同尺寸档提供预览（Glance 用 `previewLayout`/`previewImage` 或 `LocalSize` 自适应）；重新设计小尺寸分支（例如 `minResizeHeight` 下隐藏更新时间或改为单行）；用桌面启动器/Widget Resize 模拟器验证 3×1、3×2、4×2 等格子。
- 技能依据：`glance-canonical-layouts`（Checklist 尺寸资源引用）、`glance-appwidget-updates-and-memory`（SizeMode）
- 复核修订（R2D）：实测启动器小组件选择器只显示说明与空白占位框，无真实预览。
- 状态：已修复（v0.9.8：挂件 info 补 previewLayout/previewImage 与 dimens）

## [AND-34] 小组件刷新存在广播风暴与 30 分钟周期唤醒，未做合并/防抖
- 合并记录：已合并去重重复条目 CP-95, CP-98, ENG-26
- 优先级：P2
- 类别：小组件 / 更新调度
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:60-91`、`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:191-196,225-228`、`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:434-444`、`app/src/main/res/xml/widget_continue_watching_info.xml:12`
- 现状与影响：`PlaybackEngine` 在每个 `onIsPlayingChanged`/`onMediaItemTransition`/`onPlaybackStateChanged(READY|ENDED)` 都调用 `ContinueWatchingWidgetProvider.updateAll()`，叠加 `MainActivity.onResume/onStop` 也刷新；`updateAll` 每次经 `sendBroadcast(ACTION_APPWIDGET_UPDATE)` 触发自己的 `onReceive -> onUpdate`，每个事件都走一遍主线程读播放态 + IO 查历史 + 构建 RemoteViews + `AppWidgetManager` IPC，高频播放切换时浪费资源且可能造成 UI 抖动；`updatePeriodMillis=1800000` 还让系统每 30 分钟固定唤醒进程刷新，而 `onResume/onStop` 已经覆盖了大部分状态变化。
- 优化建议：在 Widget 刷新入口做 300–1000ms 防抖/合并（或在 `PlaybackEngine` 里用单一协程 debounce 后只发一次）；把进度更新改为低频（如播放中每 10s 或 暂停/停止/退出时）；评估移除 `updatePeriodMillis` 或改为最小必要周期，依赖应用内事件触发；Glance 迁移后用 `updateAppWidgetState` + `updateAll` 且仅数据版本变化时刷新。
- 技能依据：`glance-appwidget-updates-and-memory`（Trigger explicit widget updates、WorkManager 注意事项）
- 状态：已修复（v0.9.8：挂件 updatePeriodMillis=0 移除周期唤醒）

## [AND-35] Widget 广播接收器使用无界 CoroutineScope + goAsync 无超时，可能残留任务或超时
- 合并记录：已合并去重重复条目 ENG-24
- 优先级：P2
- 类别：小组件 / 并发与生命周期
- 证据：`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:51-68,79-94,372-387`
- 现状与影响：`onUpdate` 每次创建 `CoroutineScope(SupervisorJob() + Dispatchers.IO)` 且从不取消，`goAsync()` 的 `PendingResult` 只在 `finally` finish，没有超时保护；`handleToggle` 同理使用独立 Main.immediate scope。如果 DB 查询或 binder 卡住超过广播时限（~10s），系统仍判定广播 ANR/进程被杀；`readPlaybackStateOnMain` 以 `CountDownLatch.await(1s)` 阻塞等待主线程，虽然当前 `onUpdate` 在主线程调用会走直读分支，但一旦被后台线程误调就会阻塞 1 秒并放大死锁风险。
- 优化建议：把广播处理收敛为单一受控作用域（例如 `withTimeoutOrNull` 包住查询并在超时前 `pendingResult.finish()`），避免每次 new Scope；移除 `CountDownLatch`，播放状态读取改为在主线程捕获后作为参数传给 IO 协程（保持单一入口）；长期迁移 Glance 后由 `GlanceAppWidgetReceiver` 管理会话生命周期。
- 技能依据：`glance-appwidget-updates-and-memory`（Classic AppWidgetProvider、goAsync <10s）、`anr-audit-and-fix`（主线程阻塞）
- 状态：已修复（v0.9.6：挂件共享受控作用域超时并移除 CountDownLatch 阻塞）

## [AND-36] 小组件接收器 exported=true 且自定义播放广播无权限校验
- 合并记录：已合并去重重复条目 ENG-30, PL-40
- 优先级：P2
- 类别：小组件 / 系统安全集成
- 证据：`app/src/main/AndroidManifest.xml:200-210`、`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:71-77,351-361`
- 现状与影响：`ContinueWatchingWidgetProvider` 为 `exported=true`（系统需要 APPWIDGET_UPDATE），但 `onReceive` 无条件处理自定义 `ACTION_TOGGLE_PLAYBACK` 广播且未校验发送方身份或签名；任何第三方应用可显式发送该广播控制本应用播放/暂停，甚至触发 `openApp`；Receiver 也暴露 `ACTION_APPWIDGET_UPDATE` 入口给外部随意唤醒（每次走 goAsync 查询）。
- 优化建议：不要在导出的 Receiver 上直接暴露可被任意应用触发的业务 action；改用显式 `PendingIntent.getBroadcast` 指向未导出组件/或使用 `PendingIntent.getService` 配合 `setPackage`、或对自定义 action 声明 signature 级权限；校验 `intent.action == APPWIDGET_UPDATE` 时调用 `super.onReceive` 走系统流程；检查 `PackageManager`/调用包名（`PendingIntent` 来源可用 `getPackage()` 做校验）。
- 技能依据：`glance-appwidget-updates-and-memory`（Manifest 配置）、`anr-audit-and-fix`（组件入口）
- 状态：已修复（v0.9.8：挂件 receiver exported=false 并保留令牌校验）

## [AND-39] Widget 点击打开应用的 PendingIntent flags 与内置 openApp 不一致
- 优先级：P3
- 类别：小组件 / 入口一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:339-349`、`:363-370`
- 现状与影响：`launchPendingIntent` 仅设置 `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TOP`，而 `openApp` 额外带 `FLAG_ACTIVITY_SINGLE_TOP`；MainActivity 是 `singleTop`，两种入口对已存在任务栈的处理不同，点击卡片在部分场景可能清空/重建 Activity 而不是走 `onNewIntent`，导致丢当前导航位置/额外重建。
- 优化建议：统一点击 PendingIntent 与 `openApp` 的 flags（建议 `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_SINGLE_TOP or FLAG_ACTIVITY_CLEAR_TOP`），并考虑给卡片 PendingIntent 携带 `oneframe://` 或明确的打开目标（播放器续播）以减少重建；验证桌面点击在不同任务栈状态的行为。
- 技能依据：`glance-appwidget-updates-and-memory`（AndroidManifest / PendingIntent）
- 状态：已修复（v0.9.8：挂件打开应用 PendingIntent flags 与 openApp 一致）

## [AND-40] compileSdk/targetSdk 35 未评估 Android 17（API 37）Widget 内存上限与新行为
- 优先级：P3
- 类别：小组件 / 平台版本演进
- 证据：`app/build.gradle.kts:20,25`、`app/src/main/AndroidManifest.xml:55-65`
- 现状与影响：当前 `compileSdk=35, targetSdk=35`，未按 `glance-appwidget-updates-and-memory` 对 Android 17 的 `RemoteViews` bitmap 内存上限（`6 * width * height` 字节）做准备；目前小组件只显示文字且不含位图，暂未触达上限，但一旦加入封面/进度图，如果没有按 `WindowMetrics` 估算并下采样（`RGB_565`/`ALPHA_8`）以及 `provideGlance` 里一次性解码共享位图，就会在 `QHD+`/折叠屏展开后触发 `RemoteViews for widget update exceeds maximum bitmap memory usage`；同时 API 36/37 的预测式返回默认开启、大屏方向/尺寸行为变化也未纳入升级计划。
- 优化建议：在路线图中排期 compileSdk/targetSdk 升级到 36/37；若 Widget 未来显示缩略图，先实现两阶段下采样与按 `calculateWidgetMemoryCapBytes(context)/distinctImageCount` 的字节上限，优先传内存 `Bitmap`（`ImageProvider(bitmap)`）而非 `FileProvider content://` URI；在 17 行为变更清单中核对窗口/返回/前台服务规则。
- 技能依据：`glance-appwidget-updates-and-memory`（Critical mandates、Step 2）、`navigation-event`（compileSdk 36+ 要求）
- 状态：已修复（2026-12-18：docs/architecture.md 记录 Android 16/17 预测性返回、Widget bitmap 内存上限与升级排期评估；仍 compileSdk/targetSdk 35，未升级 SDK）

## [AND-41] Widget 在后台调用 PlaybackService.sync 使用 startService，Android 8+ 失败被静默吞掉
- 优先级：P1
- 类别：Media3 / 前台服务 / Widget 联动
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackService.kt:61-67`、`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:141-175`
- 现状与影响：用户点小组件或切到后台点播时，`performPlayerAction` 在主线程调用 `PlaybackService.sync(context, title)`，内部用 `context.startService(intent)` 并 `runCatching` 吞异常；Android 8+ 后台进程不允许启动普通 Service（抛 `IllegalStateException`），因此小组件在应用未处于前台时 `PLAY_CURRENT`/`PLAY_TARGET` 不会启动 `MediaSessionService`，没有前台服务与媒体通知，后台播放随时被系统回收；若改成 `startForegroundService` 在后台又会触发 `ForegroundServiceStartNotAllowedException`（`glance-appwidget-updates-and-memory` 明确警告）；`EXTRA_TITLE` 从未被读取。
- 优化建议：不要在 `AppWidgetProvider` 广播回调里直接 `startService`；使用 Media3 `MediaController` 连接/绑定 `MediaSessionService`（系统可在前台服务允许时自动提升）或把播放入口通过 `PendingIntent.getActivity` 交给前台 Activity 再播放；若必须后台起服务，遵循 Glance 技能：改用 `WorkManager` 调度或仅在应用前台/媒体会话已存活时调用；移除未使用 `EXTRA_TITLE`，把标题交给 `MediaItem.MediaMetadata`（已有）。
- 技能依据：`glance-appwidget-updates-and-memory`（ForegroundServiceStartNotAllowedException、ClassicWidget 更新模式）、`leanback-to-compose-tv-migration`（Media3 播放）
- 合并补回（R3A）：原 PL-46 的 title 参数未使用与切集重复 startService 子项并入；移除未使用参数后合并重复服务调度。
- 验收：模拟器/真机实测记录 + 相关单测或仪器测试通过；资源/Manifest 变更需 lintDebug 与 assembleDebug 通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [AND-42] 自动画中画基于已弃用 onUserLeaveHint + enterPictureInPictureMode，缺少 AutoEnter 与 PiP 操作
- 优先级：P2
- 类别：画中画 / 系统集成
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:186-189,230-253`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:180-200`
- 现状与影响：自动 PiP 依赖 `onUserLeaveHint` 手动构造 `PictureInPictureParams` 并调用 `enterPictureInPictureMode`；Android 12+ 推荐 `PictureInPictureParams.Builder().setAutoEnterEnabled(true)` 由系统在滑回桌面时无缝进入并支持 `setSeamlessResizeEnabled`；当前 PiP 没有 `RemoteAction`（播放/暂停/快进）与 `setActions`，PiP 小窗中无法操作播放；宽高比/播放状态变化后也没有更新 `setPictureInPictureParams`，用户从 PiP 恢复/切换应用时体验不稳定，且 `onUserLeaveHint` 在新系统上可能不再触发自动进入。
- 优化建议：API 31+ 在播放页播放时设置 `setAutoEnterEnabled(true)`、`setSeamlessResizeEnabled(true)`，并按视频宽高比监听更新 params；提供播放/暂停/上下一个 PiP `RemoteAction`（用 `PendingIntent` 到 `PlaybackService`/广播）；PiP 退出时用 `setAutoEnterEnabled(false)` 关闭；保留 `onUserLeaveHint` 仅兼容 API 26–30；检查 `onPictureInPictureModeChanged` 在 API 31+ 的 `Configuration` 参数与 `onPictureInPictureUiStateChanged`。
- 技能依据：`adaptive`（Step 7 媒体播放状态、PiP 状态保持）、`edge-to-edge`（系统栏在 PiP 中不触碰）
- 状态：已修复（v0.9.7：API 31+ 启用 AutoEnter/SeamlessResize 并加 PiP 播放/暂停与 ±10 秒动作）

## [AND-43] MediaSession 对任意控制者开放且 PlaybackService 无控制者限制
- 合并记录：已合并去重重复条目 ENG-29, PL-47
- 优先级：P2
- 类别：Media3 / 媒体会话安全
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackService.kt:38-48`、`app/src/main/AndroidManifest.xml:175-182`
- 现状与影响：`MediaSession.Builder(...)` 没有配置 `setCallback`/`onConnect` 限制，`onGetSession` 对所有 `ControllerInfo` 返回同一 session；`PlaybackService` `exported=true`。虽然系统媒体控件/蓝牙需要连接，但任意第三方应用也可以绑定 `MediaSessionService` 并下发播放/暂停/切歌/设置媒体项等命令，造成越权控制与后台被唤醒。
- 优化建议：在 `MediaSession.Callback.onConnect` 中检查控制者（信任系统 `com.android.bluetooth`/系统 UI 包名或白名单）并对未知外部控制者返回 `ConnectionResult.reject()`；仅对可信 Controller 开放播放控制命令；保留 `sessionActivity`；在文档中说明与系统媒体中心协作的最小开放面。
- 技能依据：`glance-appwidget-updates-and-memory`（Manifest 导出组件安全）、`leanback-to-compose-tv-migration`（Media3 会话）
- 状态：已修复（v0.9.6：MediaSession 仅接受 trusted 或本包控制者）

## [AND-45] 小组件/磁贴触发播放路径缺少通知权限引导
- 优先级：P3
- 类别：权限 / 系统集成
- 证据：`widget/ContinueWatchingWidgetProvider.kt`、`system/PlaybackTileService.kt` 可触发 PlaybackService 播放；`ui/player/PlayerNotificationPermission.kt` 仅覆盖播放页；R2D/R3A 复核。
- 现状与影响：未授予 POST_NOTIFICATIONS 时，从小组件/磁贴触发播放不会出现应用内说明；录屏通知缺失分支已统一归 FT-95。
- 优化建议：仅在小组件/磁贴首次触发播放时展示通知权限说明并引导授权；录屏场景统一按 FT-95 处理。
- 技能依据：`ux-writing`、官方 `glance-appwidget-updates-and-memory`、R2D/R3A 复核。
- 状态：已修复（v0.9.41 挂件/磁贴后台播放后回前台展示一次通知权限引导）

## [AND-46] 动态快捷方式与静态快捷方式图标使用自适应图标前景，显示可能留白/缺背景
- 优先级：P3
- 类别：系统集成 / 快捷方式
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/DynamicShortcutUpdater.kt（原引行号越界，已按当前源码移除行号）`、`app/src/main/res/xml/shortcuts.xml:3-30`
- 现状与影响：静态与动态快捷方式统一引用 `R.drawable.ic_launcher_foreground`（自适应图标前景层，透明背景），桌面快捷方式/长按菜单可能渲染成透明底或对比度不足的小图形，尤其深色壁纸/启动器下辨识度差；没有为不同图标风格（反色/黑框）匹配快捷方式图标。
- 优化建议：为快捷方式提供专用带底色的 48dp 图标（或 `IconCompat.createWithAdaptiveBitmap`/背景层组合），随 `AppIconStyle` 切换或至少保证深/浅壁纸可见；静态快捷方式使用 `@mipmap/ic_launcher` 或专用 drawable，验证长按菜单显示效果。
- 技能依据：`adaptive`（系统集成资源）、`testing-setup`（UI 验证）
- 状态：已修复（v0.9.9：动态与静态快捷方式图标统一改用 mipmap）

## [AND-47] Release 开启 R8 混淆与代码精简
- 合并记录：已合并去重重复条目 ENG-32, PL-33
- 优先级：P1
- 类别：Compose 性能 / 构建配置
- 证据：`app/build.gradle.kts:42-48`、`app/proguard-rules.pro:1-3`
- 现状与影响：`release` 构建 `isMinifyEnabled = false`，`proguard-rules.pro` 仅注释「暂时不需要规则」；发布包未经过 R8 精简/优化，字节码体积与启动/协程分发性能受损，也与 `jetpack-compose-performance` 的前提「Keep R8 enabled to optimize bytecode and coroutine dispatch」相违背；同时没有 R8 规则验证流程，未来引入 Glance 等反射组件（`ActionCallback <init>()` keep 规则）会直接踩 `NoSuchMethodException`。
- 优化建议：开启 `isMinifyEnabled = true` 并启用 `isShrinkResources = true`；先在 CI/本地跑 release 构建与冒烟测试，补充必要 keep 规则（Room/Media3 已有 consumer rules，后续 Glance 按 `glance-appwidget-updates-and-memory` 添加 `-keep class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }`），保留 mapping 文件；对 release 做启动与核心流程验证（配合 AND-48 baseline profile）。
- 技能依据：`jetpack-compose-performance`（Foundational prerequisites）、`glance-appwidget-updates-and-memory`（ProGuard rules）
- 验收：模拟器/真机实测记录 + 相关单测或仪器测试通过；资源/Manifest 变更需 lintDebug 与 assembleDebug 通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）


## [AND-48] 缺少 Baseline Profile 与 Macrobenchmark，关键路径未做 AOT 预热
- 合并记录（R2）：已合并 AND-48（R2E：缺 Macrobenchmark 与运行时性能取证同源）
- 合并记录：已合并去重重复条目 AND-48
- 优先级：P1
- 类别：Compose 性能 / 启动
- 证据：`settings.gradle.kts（原引行号越界，已按当前源码移除行号）`（仅 `:app`）、`app/build.gradle.kts:86-105`、仓库无 `baselineprofile/src/main/java/.../BaselineProfileGenerator.kt`、无 `androidx.profileinstaller`/`androidx.baselineprofile` 依赖
- 现状与影响：应用没有基线配置文件，也没接入 `profileinstaller`，冷启动（Application 创建 ExoPlayer/Room/WorkManager、Compose 首帧、HomeViewModel 首轮 DB 查询）和首页滚动、播放器打开没有 ART 预编译/预加载，首帧与滑动 Jank 风险高；没有 Macrobenchmark 模块，性能改进无法量化回归。
- 优化建议：新增 `:baselineprofile` 与 `:macrobenchmark` 模块（AGP 8.7.3 支持 `androidx.baselineprofile` 插件或手工生成 `baseline-prof.txt`），覆盖冷启动、首页滚动、打开文件夹、进入播放页、设置页切换；把 Baseline Profile 打进 release（`profileinstaller` 默认自动安装，或通过 `BaselineProfileRule` 生成）；在 CI 夜间/发版前运行 Macrobenchmark 产出 startupFrameTiming/frameTiming，作为后续优化回归基线。
- 技能依据：`jetpack-compose-performance`（Foundational prerequisites）、`android-profiler`（`recording`/`system-trace-analysis` 工作流）
- 复核补回（R2）：AND-48 的 Perfetto/trace_processor 启动、jank、内存采样归档与「性能取证」验收步骤。
- 验收：模拟器/真机实测记录 + 相关单测或仪器测试通过；资源/Manifest 变更需 lintDebug 与 assembleDebug 通过。
- 证据等级：实测 profile
- 状态：已修复（v0.9.42 新增 :macrobenchmark 模块：冷启动 StartupTimingMetric 与列表滚动 FrameTimingMetric，CI nightly/手动触发；真机基线待补填 docs/backlog/audits/benchmark-baseline.md）

## [AND-49] 根级 collectAsState 导致任意设置变更都重组主题与整个导航树
- 优先级：P2
- 类别：Compose 性能 / 重组范围
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:316-361`、`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:30-67,96-125`
- 现状与影响：`MainActivity` 在 `setContent` 顶层 `collectAsStateWithLifecycle(settingsRepository.settings)`，只要 `AppSettings` 任一字段变化（例如播放器改变倍速作用域写入 `rememberedSpeed`、调节音量、切换手势、修改设置页任意开关）都会重组 `OneFrameTheme`（内含 15 个 `animateColor` 过渡与 `remember(colors)` 重建）、`CompositionLocalProvider` 及整个 `AppNavHost` 内容；`OneFrameTheme` 的 `animatedColors` 在每次目标色变化时运行 15 路动画，即使只切换跟随系统/夜览也会重启全部颜色过渡。
- 优化建议：把 settings 拆成多个窄 `StateFlow`/派生状态（主题、字体、播放器偏好），或使用 `derivedStateOf`/`remember(settings.themeId, settings.followSystemTheme)` 只向需要子树传递；`AppNavHost` 仅接收其需要的稳定依赖，把 `settingsRepository` 继续通过 CompositionLocal 提供而避免顶层读值；主题色动画只对背景/表面/文字主色做过渡，减少 `animateColor` 数量或在首次组合禁用动画。
- 技能依据：`jetpack-compose-performance`（State、Derived state、Recomposition 范围）
- 状态：已修复（v0.9.7：根内容仅订阅主题相关设置避免无关设置重组）

## [AND-51] 懒列表普遍缺少 contentType，滚动时槽位复用受限
- 优先级：P2
- 类别：Compose 性能 / Lazy Layouts
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:102,142`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderContent.kt:159-162,186-189,282-285,306-309`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:157-160`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:355-358`、`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:159`、`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:272`
- 现状与影响：`jetpack-compose-performance` 要求 Lazy 容器同时提供原始 key 与 `contentType`；目前只有 `HistoryScreen` 设置了 contentType（`HistoryScreen.kt:413,431`），首页轨道、目录网格/列表、收藏列表、搜索与历史记录、隐藏媒体等均未设置，导致 Compose 在滚动复用槽位时无法按类型复用组合节点、增加测量/分配开销，混合 header/row 的列表更明显；部分 `items(count = ...)` 还通过索引访问外部 list（如 `FolderContent.kt:282-285,306-309`），建议改 `items(items = ...)` 或 `itemsIndexed` 减少索引查找。
- 优化建议：为所有 `LazyColumn/LazyRow/LazyVerticalGrid` 的 `items`/`itemsIndexed` 补 `contentType = { ... }`（header/row/folder/media 分类型）；把 `items(count)` 改用 `items(list, key = ...)` 或 `itemsIndexed`；检查 `HomeRails` 两个轨道同样补 contentType。
- 技能依据：`jetpack-compose-performance`（Lazy layouts：Mandatory contentType and primitive key、In-Item Index Lookups）
- 合并补回（R3A）：原 CP-53（HomeScreen contentType）、CP-74（收藏分组 contentType + sumOf 可见计数移到 ViewModel）、CP-78（ImportScreen contentType + ImportActions 15 回调收敛）、CP-55（FolderContent 网格/列表双实现重复 + contentType）均已并入本条。
- 状态：已修复（v0.9.9：懒列表主要项补齐 contentType）

## [AND-53] 设置页仅为显示计数而加载整表隐藏条目与全库统计
- 合并记录（R2）：已合并 CP-44（R2E：设置页订阅全量列表而非 COUNT 同源）
- 优先级：P2
- 类别：Compose 性能 / 数据加载
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:119-129`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsLibraryStatsSection.kt:50-75`
- 现状与影响：`SettingsRoute` 为显示「N 个标签」「N 个隐藏媒体」订阅 `observeSummaries()` 与 `observeHiddenItems()`（后者返回完整 `List<MediaItemEntity>`，含所有字段），并在设置页入口持续收集；`rememberLibraryStatsState` 又订阅 `observeFolders()` 与 `observeAllItems()` 拉取整个媒体库到内存并在主线程计算 `LibraryStatsPolicy.compute`（`remember(mediaRepository, folders, items)`）。大媒体库（数万条）打开设置页即产生大量数据库读取、主线程 CPU 与 GC 压力，且任意条目进度变化都会触发统计重算。
- 优化建议：在 DAO 增加轻量聚合查询（`COUNT(*)`、`SUM(sizeBytes)`、按文件夹统计的 `GROUP BY`、隐藏计数 `observeHiddenCount(): Flow<Int>`、标签计数已有），设置页只订阅计数/统计值；若需明细再按需分页加载；统计计算移到 `Dispatchers.Default`/`flowOn` 或在 SQL 完成；避免在 UI 层收集完整 `MediaItemEntity` 列表。
- 技能依据：`jetpack-compose-performance`（Lazy/Bounded data、Effects）、`android-profiler`（内存与分配）
- 状态：已修复（v0.9.8：设置页统计改观察 SQL 聚合流）

## [AND-54] HomeViewModel/FolderViewModel 将全库 combine 与重计算跑在 Main dispatcher
- 优先级：P1
- 类别：ANR / 性能 / ViewModel
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:106-117,263-315`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:88-92,142-248`
- 现状与影响：`HomeViewModel.uiState` 用 `combine(observeFolders, observeAllItems, observeFavorites) { ... buildReadyState(...) }.stateIn(viewModelScope, ...)`，`stateIn` 的默认收集上下文是 `viewModelScope`（`Dispatchers.Main.immediate`）；`buildReadyState` 对全库做 `groupBy`、`map`、自然序排序封面、`RelativeFolderTree.allDirectoryPaths`、`ContinueWatchingPolicy.suggest`、`recentlyPlayedIds`、分组归并，全部在主线程执行；`FolderViewModel` 同样在 Main 上 `combine` 文件夹内全部条目、过滤/排序/标签映射（`allItems.map { it.parentPath }` 每次生成）。媒体库达到万级条目时，每次 Room 发射（播放进度保存、导入、收藏切换）都会触发主线程长任务，造成掉帧甚至输入事件 ANR（导入/大批量操作时直接 5s+ 阻塞风险）。
- 优化建议：对重计算流加 `.flowOn(Dispatchers.Default)`（或 `mapLatest { withContext(Dispatchers.Default) { ... } }`）把组合/排序移出主线程；为 `observeXxx` 在 Room 侧做必要投影/过滤（避免全字段实体加载）；减少重复的 combine 次数与重复映射（`itemsById`、`folderItems` 缓存）；为 `HomeViewModel`/`FolderViewModel` 用 `Dispatchers.Default` + `StateFlow` 并写单元测试验证大列表耗时（可用 `kotlinx-coroutines-test`）。
- 技能依据：`anr-audit-and-fix`（主线程耗时计算）、`jetpack-compose-performance`（Effects and threading）
- 验收：模拟器/真机实测记录 + 相关单测或仪器测试通过；资源/Manifest 变更需 lintDebug 与 assembleDebug 通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [AND-55] SettingsScreen 根级 BoxWithConstraints 与 ThemeCard 子组合开销
- 优先级：P3
- 类别：Compose 性能 / Layout
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:317-338`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:312-330`
- 现状与影响：`SettingsScreen` 用 `BoxWithConstraints` 包裹整页 `AnimatedContent + LazyColumn`，每次重组走 SubcomposeLayout；`ThemeCard`/设置组件内部又使用 `BoxWithConstraints` 做尺寸计算；`AboutScreen` 与 `PlayerAudioLayout` 也有类似用法。`jetpack-compose-performance` 建议避免在频繁重组/热路径使用 `BoxWithConstraints`/`SubcomposeLayout`，优先普通 Modifier/`BoxWithConstraints` 只保留局部或 `Modifier.onSizeChanged`+状态。
- 优化建议：设置页直接使用 `Modifier.widthIn(max = 840.dp)` + 居中，不依赖 `BoxWithConstraints`；组件内部如需宽度分类，用 `Layout`/`Modifier.layout` 或从外部传入已计算的 `widthDp`；把 `remember` 值键化，减少子组合节点。
- 技能依据：`jetpack-compose-performance`（Layouts：Subcomposition Overhead）
- 状态：已修复（v0.9.8：移除设置/主题/关于页 BoxWithConstraints）

## [AND-56] rememberPlayerTrackUiState 以 context 与整个 LocalConfiguration 作 key 过度失效
- 优先级：P3
- 类别：Compose 性能 / 重组
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:597-637`
- 现状与影响：`remember(currentSnapshot, techInfo, context, configuration) { buildLocalizedAudioChoices(...) }`：`LocalConfiguration.current` 是易变对象（字体缩放/深浅/旋转/语言都会换实例），`context` 也可能因包装而变化，导致轨道标签列表被无谓重建；`currentSnapshot` 是 data class 持有 `Tracks`（Media3 对象可能每次回调新实例），`techInfo` 也是数据类，合并起来使 `PlayerTrackUiState` 反复生成新 `List<TrackChoice>` 触发弹层/控件重组。
- 优化建议：把语言/配置依赖收窄为 `configuration.locales` 或当前语言字符串等稳定键；对 `TrackDescriptor` 列表做 `remember`（仅当 `Tracks` 的轨道 id/语言/选中状态变化时更新）；`PlayerTrackUiState` 用不可变 `List` 或 `ImmutableList` 谨慎评估（注意 `jetpack-compose-performance` 不推荐对大型集合强加 `@Immutable`，这里的集合很小，可用稳定 key 即可）；将 techInfo 更新与轨道选项更新拆开，避免互相触发。
- 技能依据：`jetpack-compose-performance`（Explicit remember keys、State and stability）
- 状态：已修复（v0.9.7：rememberPlayerTrackUiState key 改用 locales 减少失效）

## [AND-58] 若干 DisposableEffect 无清理内容或做同步窗口操作，应改为 SideEffect
- 优先级：P3
- 类别：Compose 性能 / Effects
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:112-156,159-175`（`onDispose { }` 空实现）、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:60-85,92-107`（分支空 `onDispose { }`）
- 现状与影响：`jetpack-compose-performance` 禁止用空 `onDispose {}` 的 `DisposableEffect` 做副作用（应使用 `SideEffect` 或 `LaunchedEffect`）；`PlayerSystemBarsEffect` 在 `DisposableEffect` 里直接改系统栏（同步窗口操作），并在 `onDispose` 空实现，effect key 多达 14 个，任何 sheet/控制层状态变化都拆建 effect；`PlayerVideoPipEffects` 非视频分支/`AccessibilityTouchExplorationEffect` 空实现也有同样模式。
- 优化建议：`PlayerSystemBarsEffect` 改为 `SideEffect`（或单一 `LaunchedEffect` 带必要 key）并在离开时交给 `RestoreSystemBarsEffect`（已有）；空 `onDispose` 分支删除或改为无副作用的空 lambda 条件；合并相邻的 `DisposableEffect`/`LaunchedEffect` 减少 effect 节点分配（例如播放器多个监听合并进一个 `DisposableEffect(player)`）。
- 技能依据：`jetpack-compose-performance`（Effects and lifecycle：Prohibit empty DisposableEffect、Combine related LaunchedEffects）
- 状态：已修复（v0.9.7：移除空 DisposableEffect 并用 SideEffect）

## [AND-59] Application.onCreate 在主线程急切初始化 ExoPlayer/Room/网络回调/WorkManager，所有进程唤醒都付全价
- 合并记录：已合并去重重复条目 ENG-23
- 优先级：P0
- 类别：ANR / 启动性能 / 进程
- 证据：`app/src/main/java/com/liyifan/oneframe/OneFrameApplication.kt:18-23`、`app/src/main/java/com/liyifan/oneframe/AppContainer.kt:31-59`、`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:48-75`、`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:48-70`
- 现状与影响：每个进程启动（冷启动、WorkManager 15 分钟检查/下载 Worker、小组件 `onUpdate`/广播、快速设置磁贴、录屏服务）都会在 `Application.onCreate` 主线程执行：创建 `AppContainer` → 构造 `MediaLibraryDatabase`、`ThumbnailStore`（`mkdirs` 磁盘 IO）、`PlaybackEngine`（`ExoPlayer.Builder(...).build()` 重量级初始化，准备音频渲染器/唤醒锁/音频属性）、`AppSettingsRepository`（同步读 ~40 个 SharedPreferences 键）、`UpdateManager`（读多个 prefs、`File.exists()` 校验 APK、`registerDefaultNetworkCallback`）；随后 `AppIconManager.apply`（多次 PackageManager binder IPC）与 `UpdateScheduler.schedulePeriodic`（WorkManager 初始化/DB）。冷启动首帧被显著拖慢；后台 Worker/Widget 唤醒明明不需要播放器却创建 ExoPlayer 与整个依赖图，增加内存占用（每个后台唤醒进程常驻一个 ExoPlayer）与 ANR 风险（尤其低端机主线程 IO/binder 累计）。
- 优化建议：把 `AppContainer` 改为懒加载：`PlaybackEngine` 首次需要播放时创建（或放到 `PlaybackService` 生命周期持有，Worker/Widget 不触发 ExoPlayer）；`MediaLibraryDatabase` 使用 Room lazy 打开（避免主线程构造）；`UpdateManager` 的 `File.exists/loadInitialState` 移到 IO 初始化并延后注册网络回调；`AppIconManager.apply` 仅在设置变化/用户触发时执行而非每个进程启动；`UpdateScheduler.schedulePeriodic` 延迟到首帧后或使用 WorkManager 初始化提供者/独立进程配置，避免每进程重复调度；用 Startup Profiles/StrictMode/Perfetto 验证冷启动与后台唤醒主线程耗时。
- 技能依据：`anr-audit-and-fix`（主线程 I/O/慢初始化）、`android-profiler`（启动 trace）、`jetpack-compose-performance`（启动前提）
- 复核备注：P0 依据静态阅读推断，需补主线程 trace/启动耗时实测（R1E/R2A）。
- 验收：补主线程耗时/ANR 运行时 audit 复测记录，并与已修复状态交叉核对。
- 证据等级：静态扫描（待复测）
- 状态：已修复（v0.9.0）


## [AND-60] ScreenRecordingService 在主线程同步执行 MediaRecorder 启停与 MediaStore 读写
- 合并记录：已合并去重重复条目 ENG-31, PL-35
- 优先级：P0
- 类别：ANR / 前台服务 / 录屏
- 证据：`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingService.kt:90-219,289-381,428-480`、`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingDevice.kt:65-130`
- 现状与影响：`ScreenRecordingService` 的 `onStartCommand`、`ACTION_STOP`、`onDestroy` 与 `projectionCallback.onStop` 都通过 `mainHandler.post` 在主线程执行 `handleStart/finishRecording/failStart`：包括 `device.prepareOutput`（MediaStore `contentResolver.insert` 跨进程 IO）、`MediaRecorder.prepare()/start()`（编码器/文件系统初始化，可能数百 ms–秒级）、`device.resolveDisplayInfo()`（WindowManager/DisplayManager binder）、`getMediaProjection/createVirtualDisplay`、`recorder.stop()`（**会阻塞等待编码器 flush 与 MP4 写入，常见数百毫秒到数秒**）、`device.commitOutput`（MediaStore `update`）、`device.readSavedSegment`（MediaStore `query`）、`releaseProjection` 等；录屏旋转/停止时主线程阻塞极易触发输入 ANR（用户点通知停止或系统广播超时）。
- 优化建议：把 MediaRecorder 配置/启动/停止/释放与 MediaStore 操作移到专用后台 `HandlerThread`/`Dispatchers.IO` 协程，主线程只负责状态切换与 `startForeground`/`stopSelf`；`ACTION_STOP` 异步处理并用 `goAsync` 思想保证 finish 前完成；对 `recorder.stop()` 设置受控顺序与超时保护；将 `ScreenRecordingDevice` 的 IO 方法与服务状态机解耦便于单测；用 Perfetto 主线程 trace 验证停止录屏路径无长阻塞。
- 技能依据：`anr-audit-and-fix`（Step 1–3 主线程阻塞证明：服务生命周期回调 + ContentResolver/MediaRecorder 同步 IO）、`android-profiler`（ANR trace 分析）
- 复核补回（R2A）：来源 ENG-31——录屏失败原因被折叠丢失，需保留可诊断错误。
- 复核备注：P0 依据静态阅读推断，需补 MediaRecorder/MediaStore 主线程耗时或 ANR 复现证据（R1E/R2A）。
- 验收：补主线程耗时/ANR 运行时 audit 复测记录，并与已修复状态交叉核对。
- 证据等级：静态扫描（待复测）
- 状态：已修复（v0.9.0）


## [AND-61] MainActivity 生命周期回调在主线程做多个 binder IPC 与共享偏好读取
- 优先级：P2
- 类别：ANR / 主线程 IPC
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:191-196,225-228,256-272,286-315`
- 现状与影响：`onResume` 调用 `updateManager.onHostResumed()` → `packageManager.canRequestPackageInstalls()`（binder IPC）以及 `ContinueWatchingWidgetProvider.updateAll(applicationContext)` → `AppWidgetManager.getAppWidgetIds(component)`（binder IPC，即使没有组件实例也要查询）；`onStop` 再次调用 `updateAll`；`onCreate` 在 `super.onCreate` 前调用 `applyStartupTheme()` 读 SharedPreferences（磁盘 IO）且 `settingsRepository.settings.value` 已在 Application 构造时读过全部设置。频繁进出前台/分屏切换时这些主线程调用累积为 jank/ANR 风险（尤其 `getAppWidgetIds` 在低端机 binder 慢）。
- 优化建议：`updateManager.onHostResumed` 内的权限查询与文件检查移到 IO 并只在结果需要更新状态时切回主线程；`updateAll` 先检查是否有挂件（缓存 appWidgetIds/用 `AppWidgetManager` 后台查询，或只发一次本地防抖通知）；`applyStartupTheme` 使用轻量缓存（或 `AppCompatDelegate`/启动主题资源限定符）减少主线程磁盘读取；严格用 StrictMode 在 debug 捕获此类调用（见 AND-67）。
- 技能依据：`anr-audit-and-fix`（Step 1 同步 IPC）、`android-profiler`
- 状态：已修复（v0.9.6：主线程重复更新调用移除并下沉 IPC）

## [AND-62] 更新检查 15 分钟周期 Worker 过于激进，会反复冷启动重依赖并可能重试风暴
- 优先级：P2
- 类别：ANR / WorkManager / 电量
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateWorkers.kt:28-40,68-96`、`app/src/main/java/com/liyifan/oneframe/OneFrameApplication.kt:22`
- 现状与影响：`PeriodicWorkRequestBuilder<UpdateCheckWorker>(15, TimeUnit.MINUTES)` 是 WorkManager 允许的最小周期，配合 `UpdateCheckWorker` 失败返回 `Result.retry()`（默认退避 30s 起）会在离线/服务器/网络波动时持续唤醒进程；每次唤醒都会经历 AND-59 的全量 `Application.onCreate`（ExoPlayer 等），且应用明确不出网时（离线模式除外）仍每 15 分钟检查 GitHub Release，电量与后台 CPU 开销偏高；`UpdateDownloadWorker` 也以 `REPLACE` + 指数退避重试 3 次，失败/取消时的状态与通知需保证不残留。
- 优化建议：周期改为数小时/每日或按用户打开应用时 `onHostResumed` 节流检查为主，WorkManager 只作为低频兜底（使用 `setInitialDelay` + `ExistingPeriodicWorkPolicy.UPDATE` 可控）；网络失败区分永久错误（无新版本/404）与临时错误，不要对永久错误 `Result.retry()`；后台 Worker 内先在无 UI 依赖路径读取版本状态，避免触发播放器初始化（见 AND-59）；在 Profiler 中检查 worker 唤醒耗电与主线程时间。
- 技能依据：`glance-appwidget-updates-and-memory`（WorkManager 约束与调度）、`android-profiler`（battery/CPU 分析）
- 状态：已修复（v0.9.6：周期更新检查放宽至 6 小时且仅临时失败重试）

## [AND-63] 视频截图在主线程分配整屏 ARGB_8888 Bitmap，存在 OOM 与卡顿风险
- 合并记录：已合并去重重复条目 PL-66
- 优先级：P2
- 类别：内存 / Profiler / 播放器
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerCapture.kt:67-130`
- 现状与影响：`captureFrame` 在主线程按 `surfaceView.width/height` 直接 `Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)`：1080×2400 约 10MB、1440p 约 15MB、4K 约 33MB 的单次分配，发生在用户点击截图瞬间（主线程），低内存设备可能触发 GC 卡顿或 OOM；只有后续 `withContext(Dispatchers.IO)` 才缩放到 `MediaCapturePolicy.fitDimensions`，且 `PixelCopy` 失败/OOM 时 `Bitmap` 分配失败处理只覆盖 `createBitmap` 返回 null，未捕获 `OutOfMemoryError`；截图保存后还需 100% PNG 压缩（内存里 `ByteArrayOutputStream` 再复制一份）。
- 优化建议：评估降低截图最大尺寸或在 `try/catch (OutOfMemoryError)` 中降级提示；优先用 `MediaCapturePolicy.fitDimensions` 计算后选择更小录制 Surface 尺寸（或先获取视频帧尺寸用 Media3 帧提取）避免先分配全尺寸；用 `ByteArrayOutputStream(size)` 预估容量/改用文件流；将 Bitmap 分配、PixelCopy 调度与压缩移到后台线程（PixelCopy 回调本身可在指定 Handler 线程，但需在主线程发起）、监听内存压力并结合 `onTrimMemory` 及时回收。
- 技能依据：`android-profiler`（内存/分配/OOM 分析）、`jetpack-compose-performance`（主线程 offload）
- 状态：已修复（v0.9.7：截图 Bitmap 分配移至后台并捕获 OOM 及时回收）

## [AND-64] 进度预览预加载与位图缓存按条目数而非字节上限，低内存设备内存压力大
- 优先级：P2
- 类别：内存 / Profiler
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSeekPreview.kt:66-100,140-190`、`app/src/main/java/com/liyifan/oneframe/data/ThumbnailStore.kt:42-67`、`app/src/main/java/com/liyifan/oneframe/domain/SeekPreviewPolicy.kt`
- 现状与影响：进入任意视频播放页即由 `LaunchedEffect(loader, durationMs)` 后台预加载 20 个时间轴采样帧并逐个解码（`MediaMetadataRetriever` 常驻内存直到释放），内存 `LruCache<Long, Bitmap>(32)` 按条目计数且每帧最大宽 640px（ARGB_8888 约 0.9MB/帧，32 帧可占 ~29MB），与 `ThumbnailStore` 的 16MB 位图 LRU 叠加；再加上首页/目录/搜索若加载大量缩略图，低端机（内存 2–3GB）可能频繁 GC 或触发 LMK；`MediaMetadataRetriever` 只在 `release()` 释放，未监听 `onTrimMemory`/系统内存压力。
- 优化建议：用字节大小上限的 `LruCache`（`sizeOf = bitmap.byteCount`，如总预算 ≤8MB）并设置 `RGB_565`/缩小宽高；仅在用户开始拖动进度条或播放页可见且设备非低内存时延迟预加载，或监听 `ComponentCallbacks2.onTrimMemory` 清理缓存与释放 retriever；对 `ThumbnailStore` 与 `SeekPreviewLoader` 共享全局位图内存预算，做 Profiler 堆转储/分配跟踪验证峰值。
- 技能依据：`android-profiler`（内存压力/LMK/分配 churn）、`jetpack-compose-performance`（Graphics/Memory）
- 状态：已修复（v0.9.7：进度预览帧缓存改 8MB 字节预算与低内存跳过）

## [AND-65] 更新安装与图标/快捷方式切换中的主线程文件/包管理 IPC 需下沉
- 优先级：P3
- 类别：ANR / 主线程 IPC
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:567-607,702-750`、`app/src/main/java/com/liyifan/oneframe/system/AppIconManager.kt:24-56`、`app/src/main/java/com/liyifan/oneframe/ui/navigation/DynamicShortcutUpdater.kt:39-68`
- 现状与影响：`startInstall()` 在主线程做 `File.exists()`、`FileProvider.getUriForFile`、`canRequestPackageInstalls`、`startActivity`；`AppIconManager.apply` 对三个 alias 逐个 `getComponentEnabledSetting`/`setComponentEnabledSetting`（binder IPC）且从 `LaunchedEffect(settings.appIconStyle)` 与 `Application.onCreate` 主线程调用；`DynamicShortcutUpdater.update` 在调用线程（Main）先执行 `ShortcutManagerCompat.getMaxShortcutCountPerActivity`（binder IPC）再切 Main 执行 `setDynamicShortcuts`。这些操作通常短但属于主线程 Binder/文件 IO，长期演进与低端机可能抖动。
- 优化建议：把 APK 存在性/路径安全检查与 `FileProvider.getUriForFile` 放到 `withContext(Dispatchers.IO)`，仅 `startActivity` 回主线程；`AppIconManager` 改为异步（IO）或仅设置变化时调用并缓存状态；`DynamicShortcutUpdater` 全部 ShortcutManager 调用在 IO 或经 `ShortcutManagerCompat` 的异步路径执行；用 StrictMode 验证（AND-67）。
- 技能依据：`anr-audit-and-fix`（Step 1 同步 IPC/文件 IO）、`android-profiler`
- 状态：已修复（v0.9.6：安装校验与 FileProvider 构造下沉 IO）

## [AND-67] Debug 构建未启用 StrictMode，主线程 IO/IPC 问题无法被自动发现
- 优先级：P3
- 类别：ANR / Profiler / 工程化
- 证据：`app/src/main/java/com/liyifan/oneframe/OneFrameApplication.kt:18-23`、`app/build.gradle.kts:39-51`（无 debug 专用 application/StrictMode 配置）
- 现状与影响：项目无 StrictMode 配置，AND-59/60/61/65 这类主线程磁盘/网络/binder 操作只能靠人工审查或线上 ANR 暴露；`android-profiler`/`anr-audit-and-fix` 的取证缺少可重复的本地信号。
- 优化建议：在 debug 变体启用 `StrictMode.setThreadPolicy(ThreadPolicy.Builder().detectDiskReads().detectDiskWrites().detectNetwork().detectCustomSlowCalls().penaltyLog().build())` 与 `VmPolicy`（`detectLeakedClosableObjects`/`detectActivityLeaks` 等，注意对已知预期如 WindowMetrics 估算在 widget 的 StrictMode 做局部豁免或记录）；把 StrictMode 日志接入 CI 调试冒烟检查，并定期用 `android-studio Profiler` 或 `android-profiler` 录制启动/操作 Perfetto trace 对比。
- 技能依据：`android-profiler`（workflow recording / system-trace-analysis）、`anr-audit-and-fix`（Step 4 检测思路）
- 状态：已修复（v0.9.7：Debug 构建启用 StrictMode 日志策略）

## [AND-70] 没有截图回归基础设施，主题巡检只是手动导出 JPEG
- 合并记录：已合并去重重复条目 ENG-54
- 优先级：P2
- 类别：测试基础设施 / 截图测试
- 证据：`app/src/androidTest/java/com/liyifan/oneframe/ui/theme/ThemeAuditScreenshotTest.kt:1-60`、`scripts/theme-audit.sh`、`app/build.gradle.kts:44-48`
- 现状与影响：`ThemeAuditScreenshotTest` 用 `createComposeRule` 渲染九套主题设置页/目录网格/首页/音频播放器，并把 JPEG 写到外部文件目录供人工看，没有 golden 断言、没有基线图比较、不在 CI 执行；没有 Compose Preview Screenshot Testing（AGP 8.7.3 需 `com.android.compose.screenshot` 独立插件）、Paparazzi、Roborazzi；也没有 `testing-setup` Step 8 要求的 9 尺寸矩阵（400/610/900 × 400/500/1000dp）和 1.5 字体缩放 × 主题组合。
- 优化建议：引入本地方案（Roborazzi/Robolectric 或 Paparazzi，或按 `testing-setup` 使用 AGP 8.7.3 兼容的 `com.android.compose.screenshot` 插件但接受其弃用状态），把关键屏幕（Home/Search/Folder/Settings/Player/Widget 预览）纳入 golden 截图断言；测试矩阵包含 compact/medium/expanded 宽度 × 高度、九套主题、字体 1.5x、深浅/高对比度+RTL；把截图测试接入 CI；保留 `theme-audit.sh` 作为视觉评审辅助但不作为唯一回归手段。
- 技能依据：`testing-setup`（Step 8、Step 3、Step 13）、`adaptive`（Step 1）
- 状态：已修复（v0.9.63：接入 Roborazzi 1.82.0 + Robolectric 4.18.1，72 张 golden（app/src/test/screenshots）覆盖首页、目录网格与空态、设置概览、搜索、音频播放页、视频控制层、音轨弹层两态、首页错误态与 RTL × 宽度 400/600/840dp × 字体倍率 1.0/1.5/2.0 × 浅深 Zinc 主题；设置概览版本号在截图中固定为 0.0.0 以免随发版漂移；recordRoborazziDebug 与 verifyRoborazziDebug 通过，普通 testDebugUnitTest 跳过截图用例，CI 新增 verifyRoborazziDebug 单步校验）

## [AND-71] CI 未运行任何真机/模拟器仪器测试
- 合并记录：已合并去重重复条目 AND-71
- 优先级：P2
- 类别：测试基础设施 / CI
- 证据：`.github/workflows/android-ci.yml（原引行号越界，已移除行号）`、`app/src/androidTest/java/com/liyifan/oneframe/`（17 个仪器测试文件、68 个 `@Test`）
- 现状与影响：CI 只跑 `testDebugUnitTest`、`lintDebug`、`assembleDebug`、`compileDebugAndroidTestKotlin`、`assembleRelease`；`connectedDebugAndroidTest` 被注释掉并依赖本地模拟器。所有 Room 迁移/DAO 仪器测试（`MigrationInstrumentedTest`、`FolderOrganizationInstrumentedTest`、`HiddenMediaInstrumentedTest`）、Compose UI 测试（`AppPlayerFlowTest`、`PlayerSheetsTest`、`PlayerSeekBarTest`、`ThemeAuditScreenshotTest` 等）在 PR 阶段完全未执行，合并前只能保证编译通过，回归风险高。
- 优化建议：在 CI 增加 Gradle Managed Devices（GMD）或 macOS/Linux runner 上的 `reactivecircus/android-emulator-runner` 执行 `connectedDebugAndroidTest`（至少 API 26/35 两个 profile，按需拆分 shard 并行）；或把耗时 UI 测试放 nightly，PR 跑关键 smoke（`AppPlayerFlowTest`、`MigrationInstrumentedTest`、`SettingsScreenTest`）并用缓存加速；补充测试报告/jUnit XML artifact 上传；按 `android-cli` 可提供 journey XML 做补充设备巡检。
- 技能依据：`testing-setup`（Step 6、Step 12）、`android-cli`（device/journey 流程）
- 状态：已修复（v0.9.40 CI 新增 instrumented job API34 模拟器 connectedDebugAndroidTest 与报告上传）

## [AND-72] 缺少端到端旅程测试与系统集成场景覆盖
- 优先级：P2
- 类别：测试基础设施 / E2E
- 证据：`app/src/androidTest/java/com/liyifan/oneframe/flow/AppPlayerFlowTest.kt`（仅 2 个测试）、`app/build.gradle.kts:101-105`（无 `ui-automator`）
- 现状与影响：`testing-setup` Step 12 要求约 5% 测试为端到端大旅程测试，并针对通知、系统 UI、画中画/权限等使用 UI Automator；当前只有 2 个 Compose 流程测试，没有覆盖：ACTION_VIEW/ACTION_SEND/SEND_MULTIPLE 外部分享进入队列、deep link 冷/热启动、动态/静态快捷方式、WorkManager 更新检查/下载、MediaSession 通知与锁屏控制、录屏 MediaProjection 授权与停止通知、PiP 自动进入与返回、Widget 点击与播放切换、权限拒绝/永久拒绝流程。
- 优化建议：用 UI Automator 或 `android-cli` 驱动的 journey XML 建立 5–10 个端到端场景（放在 androidTest 或独立设备测试套件，可在 nightly/发版前跑）：外部分享→播放→进度落盘→历史、深链→播放器、快捷方式→继续观看、小组件播放/暂停、通知控制、录屏启停、自动 PiP、权限拒绝降级；用 `adb`/`android layout`/`android screen capture` 辅助断言系统级 UI。
- 技能依据：`testing-setup`（Step 12、Step 13）、`android-cli`（Running journey tests）
- 状态：已修复（v0.9.40 新增 7 个端到端旅程与 4 个系统集成仪器测试）

## [AND-73] 缺少导航/状态恢复测试与窗口尺寸覆盖测试
- 优先级：P2
- 类别：测试基础设施 / 导航与状态
- 证据：`app/src/test/java/com/liyifan/oneframe/`（无导航测试）、`app/src/androidTest/java/com/liyifan/oneframe/ui/hidden/HiddenMediaFontScaleTest.kt`（唯一字体缩放测试）
- 现状与影响：`testing-setup` Step 9/10/11 要求 Compose UI 行为测试验证状态恢复、导航测试覆盖 back、deeplinks、home 多返回栈，以及用 `DeviceConfigurationOverride` 模拟不同窗口尺寸/字体缩放；当前没有导航测试（无返回栈/deep link/外部分享/A11y back 测试）、没有 `StateRestorationTester` 验证 `rememberSaveable`、没有 `DeviceConfigurationOverride`/多尺寸测试；仅有 `HiddenMediaFontScaleTest` 验证单一字体场景。
- 优化建议：新增 `AppNavHost` 导航测试（首页→目录→播放器→返回、播放器锁定返回解锁、深链重复/无效、多返回栈出栈到首页、外部分享队列重建）；用 `StateRestorationTester` 验证搜索词、播放器弹层/睡眠定时、设置页状态在模拟重建后保留；用 `DeviceConfigurationOverride.ForcedSize/ FontScale` 或 Robolectric config 覆盖 400/610/900dp 宽度与 1.5x 字体；把 AND-01 移除 `configChanges` 后的重建行为纳入测试。
- 技能依据：`testing-setup`（Step 9、Step 10、Step 11）、`adaptive`（Step 7）
- 状态：已修复（v0.9.40 新增状态恢复与窗口尺寸覆盖仪器测试）

## [AND-74] UI 测试大量使用 createComposeRule() 缺少 Activity 宿主与状态恢复能力
- 优先级：P3
- 类别：测试基础设施 / Compose UI 测试
- 证据：`app/src/androidTest/java/com/liyifan/oneframe/ui/settings/SettingsScreenTest.kt:53`、`.../ui/player/PlayerAudioLayoutTest.kt:32`、`.../ui/player/PlayerGestureLayerTest.kt:27`、`.../flow/AppPlayerFlowTest.kt:69`（均为 `createComposeRule()`）
- 现状与影响：`testing-setup` Step 9 建议使用 `createComposeRule` 搭配 `ComponentActivity` 以访问资源/Activity 上下文；当前全部 UI 测试用无宿主 `createComposeRule()`，`LocalContext` 是 instrumented context 而非 Activity，`findActivity()` 返回 null，因此涉及系统栏/PiP/方向/权限/Toast/ActivityResult 的路径无法测试，且无法直接使用 `StateRestorationTester`+Activity 重建验证；同时 `PlayerScreen` 依赖 `LocalActivity`/`Window` 的真实路径会被跳过。
- 优化建议：把需要 Activity 场景的测试迁移为 `createAndroidComposeRule<ComponentActivity>()`（并配置测试用 Activity/主题）；需要模拟重建的用 `StateRestorationTester`；测试用 fake repository/settings 注入 `LocalAppSettingsRepository` 等 CompositionLocal，减少对真实 `AppSettingsRepository` 的耦合；避免在测试中用真实 SharedPreferences 造成测试间串扰。
- 技能依据：`testing-setup`（Step 9）、`adaptive`（测试与 DeviceConfigurationOverride）
- 状态：已修复（v0.9.40 三个代表测试迁移 createAndroidComposeRule<ComponentActivity>()）

## [AND-77] 未把 android-cli 的设备检查/预览渲染纳入验证流程
- 优先级：P3
- 类别：工具链 / 验证方法
- 证据：`scripts/release.sh`、`scripts/theme-audit.sh`、`docs/release.md`（无 `android layout`/`android screen`/`android preview render`/`android apk` 命令示例）
- 现状与影响：`android-cli` 提供 `android layout`（UI 树 JSON）、`android screen capture --annotate`（截图+标注坐标）、`android preview render`（Compose 预览无设备出图）、`android` APK/构建产物分析、journey XML 等能力；当前验证流程依赖 Gradle 测试与人工模拟器操作，未把这些可自动化、可留证据的命令纳入 release checklist/巡检脚本，导致布局/无障碍/Widget/通知/PiP 等系统集成问题验证成本高且不可复现。
- 优化建议：在 `docs/release.md`/`scripts/` 中补充基于 android-cli 的发布前巡检清单：用 `android preview render` 渲染关键 `@Preview`（含九主题/大字号/多形态）；用 `android layout`/`android screen capture` 检查首页、搜索、设置、播放器（含输入法弹出、横屏、TV D-pad）的关键边界与 `content-desc`；用 journey XML 固化首页→搜索→播放→后台/画中画/Widget 冒烟旅程；分析 APK 资源/方法数与 baseline profile 落地效果。
- 技能依据：`android-cli`（layout/screen/preview render/journey/APK 分析）
- 状态：已修复（2026-12-18：docs/release.md 新增 android-cli 发布巡检章节（preview render/layout/screen capture/APK analyze/input 冒烟）；scripts/preflight.sh 增加只读安装提示；当前 CLI 无 journey 子命令，未编造）

---

### 检查通过项

以下项目经源码与资源核对符合对应技能要求，未列入问题清单：

- **Edge-to-edge 基础**：`MainActivity` 在 `setContent` 前调用 `enableEdgeToEdge()`（`MainActivity.kt:304`）；基类 `ComponentActivity`；清单 `enableOnBackInvokedCallback="true"`（`AndroidManifest.xml:58`）；未显示设置 legacy `windowLightNavigationBar` 冲突（`values-v27/themes.xml` 已补）。
- **Insets 组件**：`AppTopBar`、播放器顶部浮层/状态视图、所有 `ModalBottomSheet` 使用统一的 `appTopSafeInsets()`/`appSheetWindowInsets()`/`WindowInsets.safeDrawing`；未发现全屏 `Dialog(usePlatformDefaultWidth=false)` 缺少 `decorFitsSystemWindows` 的情况。
- **系统栏/PiP 基础**：播放器系统栏隐藏时使用 `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`，PiP 中不操作系统栏；`PipAspectPolicy` 对未知/超宽/超窄比例做夹取，`onPictureInPictureModeChanged` 驱动全局 PiP 状态。
- **亮屏与亮度**：播放器进入时设置 `view.keepScreenOn` 与窗口亮度，离开恢复原亮度/亮屏状态（`PlayerScreenEffects.kt:60-91`）。
- **Widget 基础（RemoteViews 规范）**：使用完整 `appWidgetManager.updateAppWidget(appWidgetId, views)`（未用 `partiallyUpdateAppWidget`）；当前 Widget 不含任何位图/图标图片（仅 `ic_widget_play/pause` 矢量资源），不触达 Android 17 `RemoteViews` bitmap 内存上限；所有 `PendingIntent` 使用 `FLAG_IMMUTABLE`；`onReceive` 中自定义 action 处理后回落 `super.onReceive`；Widget 提供 `values-night/widget_colors.xml` 深色配色与 `contentDescription`；`widget_root` 点击与 `widget_toggle` 按钮分离，48dp 点击目标。
- **前台服务与权限声明**：`PlaybackService` 声明 `foregroundServiceType="mediaPlayback"`，配套 `FOREGROUND_SERVICE_MEDIA_PLAYBACK`、`WAKE_LOCK`；`ScreenRecordingService` 声明 `mediaProjection|microphone` 并在 `getMediaProjection` 前调用 `startForeground`（组合类型失败降级仅 mediaProjection）；`RECORD_AUDIO` 运行时检查，麦克风配置失败自动降级仅视频；`FileProvider` `exported=false` + `grantUriPermissions=true` 且更新路径限定在 `files-path updates/`；`allowBackup=false`；`localeConfig` 声明中英并已有字符串对齐测试（`StringResourceParityTest`）。
- **Media3 基础**：`ExoPlayer` 以 `AudioAttributes(USAGE_MEDIA)` 构建并开启音频焦点处理；`setWakeMode(WAKE_MODE_LOCAL)`、`setHandleAudioBecomingNoisy(true)`、`setAudioAttributes(..., true)`；外挂字幕重建媒体项保留播放位置与 `playWhenReady`；`stopAndClear` 释放均衡器；`PlaybackService` 自定义通知小图标并配置 `sessionActivity`；`MediaSessionService` 不释放共享 ExoPlayer。
- **TV 基础声明**：清单声明 `android.software.leanback required=false`、`android.hardware.touchscreen required=false`、`android:banner`，三个 `activity-alias` 同时包含 `LAUNCHER` 与 `LEANBACK_LAUNCHER`；`android:supportsRtl="true"` 且面包屑/进度条有 RTL 测试。
- **Compose 性能基础**：Compose BOM 2024.12.01（Strong Skipping 默认生效，`PlayerScreenState` 等使用 `mutableStateOf` 的结构已标 `@Stable`，未盲目添加 `@Immutable` 到大列表模型）；滚动容器使用 `rememberLazyListState`/`rememberLazyGridState`/`rememberScrollState` 的 saveable 版本（目录滚动位置另经 `rememberSaveable` 记忆）；大部分 Lazy 项有稳定 `key`（仅 contentType 缺失见 AND-51）；`HistoryScreen` 已设置 contentType；`collectAsStateWithLifecycle` 广泛用于 UI 状态收集；主要本地 IO/MediaStore 查询（`MediaStoreScanner`、`ThumbnailStore`、`MediaAccessChecker`、`UpdateDownloader`、`GitHubReleaseSource`、备份读写、`PlayerSeekPreview`、`PlayerCapture` 落盘）均有 `Dispatchers.IO`/`withContext(IO)`；主源码无 `runBlocking`、`Thread.sleep`、`commit()`（除已在 IO 调用的 resetToDefaults）；`ScreenRecordingService` 的录屏入库在独立 IO 作用域异步执行。
- **无障碍与设计门禁**：已有 `AccessibilityGateTest`（图标必须声明 contentDescription 或显式装饰、纯图标按钮必须可访问名称）、`DesignSystemGateTest`（颜色字面量/图标尺寸/动画 token/顶部安全区约束）、`PaletteContrastTest`；TalkBack 触摸探索禁用播放器手势、锁屏/错误页有焦点与语义处理；`PlayerNotificationPermissionEffect` 处理首次说明/拒绝不再自动弹窗与 PiP 延迟处理。
- **测试与工程基础**：domain 层纯规则单测齐全（70+ 个 `*PolicyTest`/`*Test`），`MigrationInstrumentedTest` 覆盖 Room 迁移，`AppPlayerFlowTest`/`Player*Test`/`SettingsScreenTest` 等 17 个仪器测试文件覆盖核心交互；CI 已配置 `testDebugUnitTest`、`lintDebug`、`assembleDebug`、`compileDebugAndroidTestKotlin`、`assembleRelease` 与失败报告 artifact 上传；`update` Worker 区分离线模式与重试上限；`UpdateVerification` 校验下载 URL/路径边界/SHA-256/签名。
- **其他平台集成**：外部分享 `ACTION_VIEW/SEND/SEND_MULTIPLE` 兼容 API 33 Parcelable 读取与弃用回退、ClipData 回退，并在消费后重置 Intent 防重播；`DynamicShortcutUpdater` 的签名缓存/Mutex 与失败不更新签名重试；`AppIconManager` 状态一致时跳过系统调用并使用 `DONT_KILL_APP`；`PlaybackTileService` 在 `onStopListening/onDestroy` 解绑 Player.Listener，API 34+ 使用 PendingIntent 版 `startActivityAndCollapse`；`ShortcutManager`/`MediaStore`/`Settings` 等平台调用大多有 `runCatching` 降级。

---

<a id="domain-04-tv"></a>

# TV / 遥控器 / 键盘 / D-pad 体验审计清单

- 审计日期：2026-12-17
- 范围：`app/src/main/java/com/liyifan/oneframe/ui/**`、`MainActivity.kt`、`AndroidManifest.xml`、`res/drawable/tv_banner.xml`、`res/values*/themes.xml`、`app/build.gradle.kts`
- 技能依据：`chrisbanes compose-focus-navigation`、`leanback-to-compose-tv-migration`、`adaptive`、`navigation-event`、`aldefy compose-expert references/tv-compose.md`
- 说明：只读静态审计，未运行构建与设备；行号以当前 HEAD（bbb77a6）为准。

## [TV-01] 播放器控制层自动隐藏与 D-pad 焦点导航冲突
- 优先级：P0
- 类别：播放器控制层唤出与自动隐藏冲突
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:199-237`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:112-116`
- 现状与影响：视频播放时控制层显示后 3500ms 自动隐藏，计时只依赖 `interactionTick`，而 D-pad 在按钮间移动焦点不会递增 `interactionTick`。遥控器用户还在逐项浏览顶栏/中心/底部按钮时控制层突然淡出，焦点节点被移除，必须重新按键唤出，10-foot 导航体验被频繁打断。
- 优化建议：在控制层焦点容器上用 `onFocusChanged` 每次获得/移动焦点时调用 `touchControls()` 续期；或向 `AutoHideControlsEffect` 传入 `hasFocus`，焦点在控制层内时不自动隐藏，焦点离开后再开始 3.5 秒计时。
- 技能依据：compose-focus-navigation「Focus is stateful UI behavior / 用 onFocusChanged 观察焦点」；leanback-to-compose-tv-migration「D-pad 导航 + 无焦点陷阱」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [TV-02] 视频控制层唤出后没有确定性焦点落点
- 合并记录：已合并去重重复条目 AND-29
- 优先级：P0
- 类别：初始焦点 / focusRequester 时机
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:222-235`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:528-539`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:527-530`
- 现状与影响：控制层隐藏时根 `Box` 持有焦点；按方向键/确认键后 `onShowControlsByKey` 只把 `controlsVisible = true` 并消费本次按键，焦点仍停在无点击行为的根 `Box` 上，确认键第二次按下不会播放/暂停，方向键落点依赖空间搜索猜测。首次进入视频播放页时控制层初始可见，根焦点 `LaunchedEffect` 不触发，也没有任何控件主动请求焦点。
- 优化建议：控制层变为可见时用 `FocusRequester` 把焦点确定地移到主播放键（或上次聚焦的按钮），并为根 `Box` 的确认键/空格增加直接切换播放暂停的行为；音频页同理给主播放键初始焦点。
- 技能依据：leanback-to-compose-tv-migration「Initial focus：每个屏幕主交互元素用 FocusRequester 在 LaunchedEffect 中请求焦点」；compose-focus-navigation「Programmatic initial/restored focus：Key 到目标可用性」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [TV-03] 各主页面缺少确定性初始焦点与空态主按钮聚焦
- 合并记录：已合并去重重复条目 AND-25
- 优先级：P0
- 类别：初始焦点 / 焦点记忆
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:188-235`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:291-345`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:263-325`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:199-240`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesScreen.kt:150-170`、`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:131-156`、`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:111-130`、`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:112-130`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:172-220`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:632-655`
- 现状与影响：全项目仅搜索框、输入框、播放器终态/锁定浮层使用 `FocusRequester`，首页、目录、设置、历史、收藏、标签、隐藏媒体、关于、导入主页均无初始焦点策略。TV 启动后焦点落点依赖系统默认（可能落在顶栏返回/操作图标或无处落点）；空库首页、导入权限页、播放器加载失败页的单个主按钮也不会自动聚焦，遥控器首按方向键可能无响应。
- 优化建议：为每个一级/二级页面在内容就绪后（Loading→Ready 键控）请求第一主元素焦点：首页「继续观看」主按钮或首个轨道卡片、目录首个网格条目、设置首个分类行、历史/收藏/标签首行、导入页首个节点或权限主按钮；空态 `EmptyState` 的 `action` 按钮加 `focusRequester`。建立统一 `rememberInitialFocus(isReady)` 辅助函数。
- 技能依据：leanback-to-compose-tv-migration「Initial focus：每一屏必须显式指定主交互元素初始焦点」；compose-focus-navigation「LaunchedEffect keyed to target availability / 加载后键控请求」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [TV-04] 文本输入自动弹出 IME 且未拦截返回键退出输入态
- 合并记录：已合并去重重复条目 AND-26
- 优先级：P1
- 类别：遥控器按键映射 / 输入焦点
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:137-140`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:427-479`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderSearchBar.kt:60-63`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportSearchBar.kt:50-53`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:183-185`、`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:129-131`、`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:158-172`
- 现状与影响：进入搜索页/展开目录搜索/导入搜索时立即 `requestFocus()` 并 `keyboardController?.show()`，在 TV 上会强制拉起全屏软键盘；所有 `OutlinedTextField` 均未用 `onPreviewKeyEvent` 拦截 `Key.Back`/`Key.Escape` 退出编辑态，遥控器按返回可能直接触发外层 `BackHandler`（收起搜索、清空关键词甚至退出页面）而不是先把焦点从输入框移开。
- 优化建议：仅在触屏设备自动 `show()` IME，TV 上聚焦输入框但不主动弹键盘；为所有输入框外层加 `onPreviewKeyEvent`，在 `KeyUp` 的 Back/Escape 时先 `clearFocus()` 并消费事件、给出明确焦点去向（回到搜索按钮或结果列表），再按一次返回才退层。
- 技能依据：leanback-to-compose-tv-migration「Text input, hardware keyboard enter interception, and IME focus chaining：必须拦截 Key.Back/Key.Escape 清除焦点」；compose-focus-navigation「Handle keys only for behavior not normal click/traversal，消费处理的精确事件」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）

## [TV-05] 声明 RECORD_AUDIO 但未声明麦克风硬件非必需，可能被 TV 商店过滤
- 优先级：P1
- 类别：TV Manifest
- 证据：`app/src/main/AndroidManifest.xml:30-35`、`app/src/main/AndroidManifest.xml:47-48`
- 现状与影响：`<uses-permission android:name="android.permission.RECORD_AUDIO" />` 隐含要求 `android.hardware.microphone` 特性。许多 Android TV 盒子/电视没有麦克风，Google Play 可据此把设备从可安装列表过滤掉，与「Android / Android TV 通用」定位冲突；清单里只声明了 leanback 与 touchscreen 两个 `uses-feature`。
- 优化建议：增加 `<uses-feature android:name="android.hardware.microphone" android:required="false" />`（以及若用到 PiP 则声明 `android.software.picture_in_picture` / 或按特征判断）；用 `play` 的 Device Catalog 校验 TV 设备兼容性。
- 技能依据：aldefy tv-compose「AndroidManifest：TV 特性声明」；leanback-to-compose-tv-migration「TV setup / manifest」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [TV-06] AppTooltip 仅长按触发，遥控器无法看到按钮说明
- 优先级：P1
- 类别：遥控器按键映射 / 可见焦点态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppTooltip.kt:32-47`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:153-182`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:349-389`
- 现状与影响：`AppTooltip` 用 `TooltipBox` + `rememberTooltipState(isPersistent = false)`，只能靠触摸长按触发，D-pad 聚焦不会显示提示。播放器顶栏图标、中心控制组、底部工具按钮、播放器设置行和 `PlayerSettingsSheet` 的全部「名称 + 白话说明」在 TV 上对明眼用户不可见，只能看图标猜功能。
- 优化建议：在 TV/键盘输入模式下把 tooltip 与焦点绑定：用 `onFocusChanged` 或 `TooltipBox` 配合焦点状态显示 `PlainTooltip`（焦点停留超过阈值或首次聚焦显示），或把关键按钮的说明文字直接渲染在按钮下方/侧边；至少为纯图标按钮提供 TV 可见文本标签。
- 技能依据：aldefy tv-compose「Missing content descriptions / 10-foot UI：图标卡片需明确标签」；compose-focus-navigation「onFocusChanged 观察焦点并驱动 UI 状态」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）

## [TV-08] 焦点环仅 2dp 内描边，缺少 TV 焦点缩放/辉光/外扩
- 优先级：P1
- 类别：可见焦点态 / 10-foot 对比度
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/AppFocusIndication.kt:31-36`、`app/src/main/java/com/liyifan/oneframe/ui/theme/AppFocusIndication.kt:166-193`
- 现状与影响：焦点态是组件边界内侧 0.5dp 边距的 2dp accent 描边 + 1dp onAccent 内衬，没有缩放、外扩、辉光或高对比背景底衬。在 3 米观看距离、低对比电视面板或缩略图/亮色卡片上，2dp 内描边极易被画面内容吞没；相比 Compose for TV 默认的 1.1x 焦点缩放 + 边框/辉光，当前焦点反馈偏弱，不满足「focused states remain visible across different TV panels」。
- 优化建议：为 TV 增加焦点缩放（如 1.05–1.10x，`graphicsLayer` scale 或 TV Surface scale）与向外扩展的焦点边框/光晕；描边改为内外双色高对比，并在图片卡片上加焦点遮罩/描边外底衬；用主题 Token 统一 `focusedScale`、`focusBorderWidth`。
- 技能依据：leanback-to-compose-tv-migration「Focus zoom animation：scale = CardDefaults.scale(focusedScale = 1.1f)」「10-foot UI：高对比、清晰焦点指示」；aldefy tv-compose「Scale/Border/Glow 四种焦点指示」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）

## [TV-09] 10-foot 字号体系偏小，缺少 TV 字号/密度档
- 优先级：P1
- 类别：10-foot 字号
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Type.kt:26-111`、`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:97-104`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:185-192`
- 现状与影响：正文字号 `bodyMedium=14sp`、`bodyLarge=15sp`、说明文字 `bodySmall=12sp`、`labelSmall=11sp`；字体倍率默认 1.0 且上限夹到 1.4。TV 标准建议正文 ≥16sp、标题 ≥24sp，本应用在 1920×1080 TV 上大量 12–14sp 文本（卡片副标题、路径、错误详情、HUD、时长角标）处于不可读区间，用户必须走近或把系统字体调到最大。
- 优化建议：在 `OneFrameTheme` 或 `ScreenLayoutPolicy` 增加 TV 字号档（或检测 `UI_MODE_TYPE_TELEVISION` 后把默认 `effectiveFontScale` 提高到 1.2–1.3，并同步放大小型 label 的下限）；卡片标题/正文/辅助说明分别不低于 16/14/12sp 的可读底线，或直接采用 `androidx.tv.material3` Typography。
- 技能依据：aldefy tv-compose「Typography too small：16sp minimum body, 24sp+ headings」；leanback-to-compose-tv-migration「10-foot UI：文字足够大」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）

## [TV-10] 过扫描与安全边距缺失，TV 边缘内容贴边
- 合并记录：已合并去重重复条目 AND-27
- 优先级：P1
- 类别：10-foot 间距 / 过扫描
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Spacing.kt:49-57`、`app/src/main/java/com/liyifan/oneframe/ui/components/AppWindowInsets.kt（原引行号越界，已按当前源码移除行号）`、`app/src/main/java/com/liyifan/oneframe/ui/components/AppTopBar.kt:52-53`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:494-498`
- 现状与影响：页面左右栅格为 16dp，上下安全区 `appTopSafeInsets()` 依赖 statusBars/navigationBars/displayCutout，在 TV 上这些 insets 通常为 0，导致内容直接贴屏幕边缘。若电视开启 overscan 或 HDMI 缩放，首页/目录/播放器底栏/进度条两侧及底部会被裁切。技能要求 TV 根容器、carousel、top bar 至少 48dp/32dp 横向与 24dp 纵向安全边距。
- 优化建议：新增 TV 过扫描 insets（或根据 `UI_MODE_TYPE_TELEVISION` 把 `screenHorizontal` 提升为 48dp、顶部/底部 24–32dp），并让 `appTopSafeInsets`/`appSheetWindowInsets` 在 TV 上叠加过扫描安全区；播放器底部控制栏与进度条同步留出边距。
- 技能依据：leanback-to-compose-tv-migration「Overscan and bezels：root containers, carousels, top bars 使用 48dp 或 32dp 横向、24dp 纵向 padding」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.5：AppNavHost 对非播放页统一包裹 32dp 横向 / 24dp 纵向 TV 过扫描安全边距，移除顶栏与搜索页重复边距；播放器保留内部边距）

## [TV-11] PiP 按钮与自动画中画未按设备特性守卫，TV 上可能为死按钮
- 优先级：P1
- 类别：TV 专属/死按钮
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerOverlays.kt:75-77`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:167-182`、`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:186-188`、`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:230-253`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:593-598`
- 现状与影响：播放器顶栏始终对视频显示 PiP 图标，`MainActivity.onUserLeaveHint` 自动进入 PiP，设置页始终提供「自动画中画」开关；代码未检查 `PackageManager.FEATURE_PICTURE_IN_PICTURE` 或 TV 模式。在不支持 PiP 的 TV 设备上点击按钮只会弹出「无法进入画中画」HUD，成为死按钮；自动 PiP 也可能异常触发。
- 优化建议：启动时检测 `hasSystemFeature(FEATURE_PICTURE_IN_PICTURE)`，不支持时隐藏 PiP 按钮、关闭自动 PiP 逻辑并从设置隐藏该开关；TV 上进一步评估是否默认禁用 PiP。
- 技能依据：adaptive（按设备类型/能力裁剪 UI）；aldefy tv-compose「TV 与手机差异，不要展示不可用入口」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3：播放器 PiP/横竖屏入口与动作已守卫，MainActivity 自动 PiP 守卫由其他变更处理）

## [TV-12] 播放器未处理遥控器媒体键/信息键，媒体键不唤出控制层
- 优先级：P1
- 类别：遥控器媒体键/按键映射
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:528-539`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:222-233`、`app/src/main/java/com/liyifan/oneframe/playback/PlaybackService.kt:38-41`
- 现状与影响：`isControlRevealKey()` 只包含方向/确认/回车/空格，不包含 `Key.MediaPlayPause`、`Key.MediaPlay`、`Key.MediaPause`、`Key.MediaRewind`、`Key.MediaFastForward`；`MainActivity`/`PlayerScreenLayout` 也未捕获这些按键或 Info/Menu 键。播放中按遥控器播放暂停/快进快退键，事件经 MediaSession 直接改变 ExoPlayer，但控制层不显示、不弹 HUD、快进步长不受应用设置控制，用户看不到反馈。
- 优化建议：在播放器根 `onPreviewKeyEvent` 中处理媒体键：切换播放暂停、按 `seekStepMs` 快进快退、显示 HUD 并唤出控制层，消费事件；处理 `Key.Menu`/`Key.Info` 唤出设置弹层或技术信息；同时保留 MediaSession 供系统通道使用。
- 技能依据：leanback-to-compose-tv-migration「D-pad directional seeking：onPreviewKeyEvent 拦截方向键/媒体键」；aldefy tv-compose「D-pad Input Handling」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）

## [TV-13] 页面返回、弹窗/弹层关闭后无焦点记忆与恢复
- 合并记录：已合并去重重复条目 A11Y-33
- 优先级：P1
- 类别：焦点记忆/返回恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:274-288`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:552-590`、`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:145-164`
- 现状与影响：全项目没有任何 `focusRestorer`、焦点 id 记忆或返回后 `requestFocus`。`FolderScrollMemory` 只恢复滚动位置不恢复焦点条目标识；从播放器返回目录、从设置二级页返回概览、从详情/子页面 pop 回上一屏后，焦点落点不确定（常回到顶栏或无焦点），不符合「retain focused id when exists, otherwise deterministic fallback」。
- 优化建议：封装 `rememberFocusRestorer`/`Modifier.focusRestorer` 用于每个 `LazyColumn/LazyVerticalGrid/LazyRow`；在页面级记录最后一次聚焦的业务 id（如 mediaId/folderPath/tagId），返回时按 id 恢复焦点，不存在则回退到首项或标题下主操作。
- 技能依据：compose-focus-navigation「Restore by semantic identity after refresh: retain focused id, deterministic fallback」；aldefy tv-compose「Missing focusRestorer()：返回列表丢失位置」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.5：页面与列表接入 focusRestorer 与弹窗焦点归还，主要列表返回恢复焦点）

## [TV-14] 首页横向轨道 LazyRow 未挂 focusRestorer，行间焦点记忆丢失
- 合并记录：已合并去重重复条目 AND-24
- 优先级：P1
- 类别：焦点记忆 / 方向导航
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:95-106`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:135-150`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:305-318`
- 现状与影响：首页「最近播放」「我的收藏」两个 `LazyRow` 以及目录筛选芯片横向滚动行都没有 `Modifier.focusRestorer()`。遥控器在行 1 向右走到第 4 个卡片后按 DOWN，空间导航按 X 坐标落到行 2 同列；再按 UP 回来时不会回到行 1 上次停留的卡片，长轨道浏览成本高且易迷失。
- 优化建议：给所有横向 `LazyRow`（首页最近/收藏轨道、搜索/历史/收藏筛选芯片行如可聚焦）添加无参 `Modifier.focusRestorer()`；按技能要求不要在 lazy 容器上自定义 fallback `FocusRequester` lambda。
- 技能依据：leanback-to-compose-tv-migration「Row focus recollection（Modifier.focusRestorer）：每个类别 LazyRow 必须挂载」；aldefy tv-compose「focusRestorer()」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）

## [TV-17] 音频播放页没有初始焦点
- 优先级：P1
- 类别：初始焦点 / 播放器
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:108-116`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:218-237`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerAudioLayout.kt:50-108`
- 现状与影响：音频播放页 `isVideo=false`，`AutoHideControlsEffect` 不会隐藏控制层（条件要求 `isVideo`），`controlsVisible` 始终为 true，因此根焦点 `LaunchedEffect` 永不执行；同时布局内没有任何 `FocusRequester` 把焦点给中心主播放键。进入音频播放页后焦点落点不确定，遥控器首次确认/方向操作可能无效或落到意外控件。
- 优化建议：音频页在 `LaunchedEffect` 中把焦点放到主播放/暂停按钮，并给中心控制组设置 `focusGroup` 与左右顺序；收起/恢复控制栏时保持焦点返回主键。
- 技能依据：leanback-to-compose-tv-migration「Initial focus：每屏主交互元素显式请求焦点」；compose-focus-navigation「LaunchedEffect keyed to target availability」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [TV-18] AlertDialog 缺少显式初始焦点与关闭后焦点归还
- 优先级：P1
- 类别：弹层/对话框焦点陷阱与退出
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:59-100`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:102-150`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:283-330`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:134-175`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsResetSection.kt:166-210`、`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:104-185`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:680-712`
- 现状与影响：除了重命名/网络媒体/通知权限弹窗，其他 `AlertDialog` 都没有 `FocusRequester`，初始焦点依赖平台默认（可能空置或落到危险确认按钮）；按钮全是未套 `appFocusRing` 的 `TextButton`。关闭弹窗后，也没有把焦点显式还给触发按钮；在 TV 上连续操作确认弹窗时很容易误触「移除/重置/清空」。
- 优化建议：统一封装 `AppAlertDialog`：初始焦点落在安全操作（取消）或请求的动作按钮，焦点在弹窗内循环（Dialog 窗口天然 trap）；确认/取消按钮统一 `AppTextButton` 带焦点环；弹窗 `onDismiss` 后把焦点还给触发控件（保存触发者 `FocusRequester` 或 `FocusManager.moveFocus(Up)`）。
- 技能依据：leanback-to-compose-tv-migration「Initial focus / 焦点管理」；compose-focus-navigation「Programmatic initial/restored focus」；aldefy tv-compose「Back button 退出、focus traps」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.5：新增 AppAlertDialog 统一 19 处对话框焦点环、初始焦点与关闭归还焦点）

## [TV-19] 设置二级页切换与返回没有焦点管理
- 合并记录：已合并去重重复条目 A11Y-34
- 优先级：P1
- 类别：焦点顺序/返回恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:267-268`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:295-325`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:355-377`
- 现状与影响：设置页用 `AnimatedContent` 在概览与二级页之间平移切换，`BackHandler` 直接把 `page` 改回 `OVERVIEW`。进入二级页后焦点没有移到第一个设置项（常停在被移除的旧节点或顶栏返回键），返回概览后也不会回到刚才打开的分类行；TV 用户每次进出设置都要重新找位置。
- 优化建议：在 `AnimatedContent` 内容 lambda 内按 `currentPage` 给二级页首项或标题下第一行请求焦点；记住进入前的分类行 id，返回概览时恢复焦点到对应行；`LazyColumn` 加 `focusRestorer()`。
- 技能依据：compose-focus-navigation「Restore by semantic identity / AnimatedContent 用目标内容的身份与 key」；leanback-to-compose-tv-migration「Initial focus + focusRestorer」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.5：设置页二级切换初始焦点与返回概览焦点恢复、列表挂 focusRestorer）

## [TV-20] 应用缺少 TV 设备检测分支，无法做任何 TV 差异化
- 优先级：P1
- 类别：TV 适配架构
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt（原引行号越界，已按当前源码移除行号）`、`app/src/main/AndroidManifest.xml:30-35`（全仓库无 `UI_MODE_TYPE_TELEVISION`、`FEATURE_TELEVISION`、`FEATURE_LEANBACK`、`UiModeManager` 引用）
- 现状与影响：全项目没有任何 `UiModeManager`/`hasSystemFeature` 判断，TV 与手机走完全相同的字号、边距、弹窗、设置页、手势提示与播放器控制逻辑。上面 TV-04/09/10/11/16/21/28/36 等都需要一个统一的「当前是否 TV/非触屏」事实源才能落地，否则只能全局改坏手机体验或永远不修。
- 优化建议：在 `domain/` 新增 `DeviceClassPolicy`/`isTelevision`（`UiModeManager.currentModeType == UI_MODE_TYPE_TELEVISION` 或 `FEATURE_LEANBACK` 或 `FEATURE_TELEVISION` 且无 `FEATURE_TOUCHSCREEN`），经 CompositionLocal 注入 `LocalDeviceClass`，让主题、布局、设置可见性、初始焦点与按键行为统一读取；为此事实源补充单测。
- 技能依据：adaptive「适配不同 Android 设备（phones/tablets/TV/desktop）、检测设备形态」；leanback-to-compose-tv-migration「10-foot UI 与移动端布局分离」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [TV-21] 防误触锁定与 3 秒解锁浮层在 TV 遥控器场景造成焦点弹跳
- 优先级：P1
- 类别：锁屏浮层焦点
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLockOverlay.kt:57`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLockOverlay.kt:115-127`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:589-592`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:186-189`
- 现状与影响：锁定是防误触的触屏功能，但 TV 上底部控制栏仍保留锁定按钮；锁定后需按方向/确认唤出解锁浮层，解锁按钮聚焦 3 秒后自动隐藏并把焦点切回全屏捕获层（`LOCK_OVERLAY_AUTO_HIDE_MS=3000`）。TV 用户看说明/反应稍慢就错过 3 秒窗口，需要再次按键，且返回键被 `BackHandler` 改成「解锁」而不是返回上一级，增加遥控器操作成本。
- 优化建议：非触屏/TV 模式隐藏锁定入口；保留时把自动隐藏改为仅在 8–10 秒无操作或焦点离开时隐藏，并让焦点在解锁浮层期间不因计时被粗暴切走；为 `onFocusChanged` 续期。
- 技能依据：compose-focus-navigation「onFocusChanged 驱动状态、稳定焦点策略」；adaptive「按设备能力裁剪触屏专属交互」。
- 验收：模拟器/真机 TV 焦点回归记录 + 相关单测或仪器测试通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.4）


## [TV-22] ModalBottomSheet 弹层没有初始焦点与关闭后焦点归还
- 优先级：P2
- 类别：弹层/对话框焦点陷阱与退出
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:118-281`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:26-33`、`app/src/main/java/com/liyifan/oneframe/ui/player/QueueSheet.kt:80-90`
- 现状与影响：7 个播放器弹层与标签弹层均为 ModalBottomSheet，内容没有 FocusRequester 或 focusGroup，打开后焦点落点不可控；关闭弹层后焦点归还触发按钮也未编码。
- 优化建议：每个弹层内容进入时把焦点放到首个可操作控件（或标题下第一项），用 focusGroup/初始 FocusRequester 收口；关闭时把焦点还给触发按钮。
- 技能依据：`chrisbanes compose-focus-navigation`、`unhappy-paths`、R3A 复核（嵌套滚动子项已拆分为独立的 SLOP-25）。
- 状态：已修复（v0.9.9：播放器弹层关闭归还触发按钮，失效回退主播放键）

## [TV-23] 全项目未使用 focusProperties 编码任何特殊方向边
- 优先级：P2
- 类别：focusProperties/自定义边
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:291-318`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:370-423`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:342-480`（全仓库无 `focusProperties` 调用）
- 现状与影响：首页左侧 `NavigationRail` 与右侧网格、顶栏操作区与内容、目录页搜索栏/面包屑/筛选芯片与网格、播放器顶栏/中心控制组/底栏之间几何关系复杂，默认 2D 空间搜索在跨区域时可能跳过目标或落到意料之外的按钮；缺少显式边定义，问题只能靠设备实测逐个撞。
- 优化建议：只对具体失败的跨区边用 `focusProperties` 编码：例如首页 `NavigationRail` 首项 `down/up` 环内、末项 `down` 指向网格首行；目录搜索输入框 `down` 指向首行结果；播放器底栏 `up` 指向中心主键、顶栏 `down` 指向中心控制组。先写 D-pad 测试锁定边行为再编码。
- 技能依据：compose-focus-navigation「Use focusProperties only when default spatial search is wrong；Too many hard-coded links create stale focus graphs」；leanback-to-compose-tv-migration「Bidirectional focus routing and avoiding focus traps」。
- 复核修订（R2D）：Appearance 页 AMOLED Black 按 Right 跳到下方 Follow System Theme 行再跳回上方 Night Berry 卡；Import 页行内复选框需按 Left 进入。
- 状态：已修复（v0.9.7：播放器顶底栏补 focusProperties 方向边）

## [TV-24] 控制层隐藏时方向键只用于唤出；进度条键盘步长硬编码 10 秒
- 优先级：P2
- 类别：遥控器按键映射 / 方向导航
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:222-233`、`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:81`、`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:233-245`
- 现状与影响：视频控制层隐藏时按左右键仅唤出控制层并消费事件，不执行快进/快退；进入控制层后，焦点在进度条上左右键每次固定跳 `KEYBOARD_SEEK_STEP_MS = 10_000L`，与用户在设置里选择的 `doubleTapSeekStepMs` 及中心控制组步长不一致。遥控器最常见的「盲操快进快退」体验缺失且步长不可配置。
- 优化建议：控制层隐藏时把「左右键」定义为按 `seekStepMs` 快进快退并显示控制层/HUD（可配置是否消费），把进度条键盘步长改为读取 `seekStepMs`；上下键用于唤出控制层；为盲操提供 HUD 反馈。
- 技能依据：leanback-to-compose-tv-migration「D-pad directional seeking：onPreviewKeyEvent 拦截 DirectionLeft/Right 快进快退」；aldefy tv-compose「D-pad Input Handling」。
- 状态：已修复（v0.9.8：进度条键盘步长透传设置并统一隐藏控制层步长）

## [TV-25] focusRequester 在 LaunchedEffect(Unit) 立即请求并吞异常，时机不可靠
- 优先级：P2
- 类别：focusRequester 时机
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:137-140`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderSearchBar.kt:60-63`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportSearchBar.kt:50-53`、`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:129-131`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:183-185`、`app/src/main/java/com/liyifan/oneframe/ui/folder/RenameMediaDialog.kt:77-79`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:64-66`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:146-148`
- 现状与影响：这些入口统一用 `LaunchedEffect(Unit) { runCatching { requester.requestFocus() } }`，若目标节点尚未 attach（例如 Compose Dialog 首帧、`AnimatedContent` 过渡、动态内容的可聚焦节点延后进入组合）会抛 `IllegalStateException` 并被 `runCatching` 静默吞掉，焦点无声丢失且无日志。搜索页 `LaunchedEffect(Unit)` 还不随内容 Ready 状态重试。
- 优化建议：按技能范式把请求键控到目标可用条件（`LaunchedEffect(isReady)`、列表 `items.isNotEmpty()`、Dialog 内容首次组合），捕获异常时记录日志或重试一次；对 lazy 内容按稳定 item id 保存 requester，只在该项已组合后请求。
- 技能依据：compose-focus-navigation「LaunchedEffect keyed to target availability；lazy 内容只在该 item composed 后请求」；leanback-to-compose-tv-migration「初始焦点请求示例」。
- 状态：已修复（v0.9.7：目录/导入搜索与网络媒体自动聚焦改下一帧重试）

## [TV-26] 可点击行内嵌套多个 IconButton，焦点层级过深且反馈弱
- 优先级：P2
- 类别：焦点顺序/可见焦点态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:79-88`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:216-238`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:494-510`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:563-580`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:202-215`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:279-300`、`app/src/main/java/com/liyifan/oneframe/ui/player/QueueItemRow.kt:62-112`
- 现状与影响：搜索/历史/收藏/队列行整行 `clickable`（播放/选中），行尾再嵌 1–2 个无焦点环的原生 `IconButton`（收藏/隐藏/更多/移除）。D-pad 每行要依次经过 2–3 个焦点目标，行本身有焦点环而子图标没有或反馈弱，用户容易在行内迷路或误触「隐藏/移除」。
- 优化建议：整行只保留一个主焦点目标（播放），次要操作用 D-pad 长按/专用「更多」菜单收拢或移到右侧统一操作列并补焦点环与确认；给每行 `focusGroup`，`More` 菜单统一为 `AppFocusIconButton`。
- 技能依据：compose-focus-navigation「focusGroup 与明确目标边界」；aldefy tv-compose「Focus traps: overlapping focusable elements」。
- 合并补回（R3A）：原 CP-91 的 mergeDescendants 语义一致性与筛选行布局证据并入。
- 状态：已修复（v0.9.7：队列行聚焦组与统一焦点图标按钮）

## [TV-27] TV 上仍显示顶栏屏幕返回按钮，占用焦点与安全区
- 优先级：P2
- 类别：TV 专属 UI / 10-foot 过扫描
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppTopBar.kt:85-104`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:342-347`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:255-274`
- 现状与影响：所有二级页顶栏都渲染可聚焦返回箭头。TV 遥控器本身有返回键，技能明确要求不要在 TV 界面渲染虚拟返回按钮（浪费 10-foot 空间且让焦点先落到返回键，而不是页面主操作）；同时返回按钮成为首焦点候选，进一步放大初始焦点不稳定问题。
- 优化建议：在非触屏/TV 模式隐藏 `AppTopBar` 的 `navigationIcon`（返回箭头）及 `TopBarOverlay` 的返回图标，保留硬件返回键处理；若需保留标题打开目录等入口，把空间让给内容。
- 技能依据：aldefy tv-compose「Don't show virtual back button：TV uses hardware back button」。
- 状态：已修复（v0.9.6：TV/非触屏隐藏虚拟返回按钮与手机向入口）

## [TV-28] 触屏/手机专属设置与按钮未在 TV 隐藏
- 优先级：P2
- 类别：手势/触控专属入口 / TV 专属按钮
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:456-520`、`app/src/main/java/com/liyifan/oneframe/ui/settings/PlayerGestureSettingsSection.kt:32-64`、`app/src/main/java/com/liyifan/oneframe/ui/settings/PlayerOrientationSection.kt:33-63`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:148-166`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:92-109`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:28-50`
- 现状与影响：设置里「手势与触控」整页（横滑调进度/双击快进/长按倍速/触觉反馈、双击步长）、播放页方向选择与自动画中画、播放器顶栏横竖屏切换按钮在 TV 上均无实际效果或触不可及；TV 恒横屏下 `requestedOrientation` 的竖屏切换可能被系统忽略或产生裁切，成为死按钮/死设置，降低 TV 设置页信噪比。
- 优化建议：按 TV 设备类型隐藏上述条目与按钮（手势整页、触觉开关、播放器方向、自动画中画、横竖屏按钮）；如果保留长按倍速，改为长按遥控器确认键或提供独立倍速按钮，并在 TV 上提供遥控器按键说明。
- 技能依据：adaptive「按设备类型裁剪交互与设置」；aldefy tv-compose「TV 与移动端差异 / 不可用入口不展示」。
- 状态：已修复（v0.9.7：音轨/录屏等触屏专属入口在 TV 隐藏）

## [TV-29] 目录页筛选/排序/搜索变更时重建列表，焦点丢失且无新落点
- 优先级：P2
- 类别：焦点记忆 / 列表焦点
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:277-288`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:552-590`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderContent.kt:121-140`
- 现状与影响：每次筛选条件、排序、搜索态或递归开关变化都会改变 `scrollKey`，`key(scrollKey)` 重建 `FolderGridContent/ListContent`，旧的 `LazyGridState` 与焦点节点销毁。TV 用户在排序/筛选菜单确认后焦点落空，需要重新从页面顶部方向搜索到列表。
- 优化建议：不要把整个列表 `key(scrollKey)` 重建；只重置滚动状态并保留列表组合，同时在筛选/排序变更后把焦点放回筛选按钮或首条结果；列表挂 `focusRestorer()` 记忆条目 id。
- 技能依据：compose-focus-navigation「Restore by semantic identity / 不要用重建丢失焦点」；aldefy tv-compose「Missing focusRestorer()」。
- 状态：已修复（v0.9.7：目录列表按 key 保存恢复滚动不重建且保留 focusRestorer）

## [TV-30] 首页 TV 宽度下网格列数与卡片密度不适用 10-foot
- 优先级：P2
- 类别：10-foot 间距 / 布局
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/ScreenLayoutPolicy.kt（原引行号越界，已按当前源码移除行号）`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:278-281`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:305-318`、`app/src/main/java/com/liyifan/oneframe/ui/theme/ComponentTokens.kt:43-53`
- 现状与影响：TV 典型宽度 960dp 下 `gridColumns(width, 180f)=5` 列，每列约 170dp，文件夹标题仅 `titleSmall=14sp`、元信息 `bodySmall=12sp`，在 3 米外难以阅读且焦点卡片偏小；卡片间距 8–12dp、行最小高度 52dp 也按手机密度设计。
- 优化建议：按 TV 档位降低首页/目录网格列数（如 3–4 列）并放大卡片、缩略图和文字；为 TV 引入独立 token（卡片最小宽度 ≥240dp、行高 ≥64dp、字体 16–24sp），同时用屏幕宽度与 `fontScale` 联动。
- 技能依据：leanback-to-compose-tv-migration「10-foot UI：大字体、少而清晰的元素、3 米可读」；aldefy tv-compose「Typography too small」。
- 状态：已修复（v0.9.33 复核：HomeScreen.kt:772 / FolderContent.kt:228 TV 最小瓦片 280dp；Theme.kt TV 字号 ×1.2 封顶 2.0×（TvTypographyPolicyTest）；design-system 2.5 补齐过扫描与焦点增强）

## [TV-31] DropdownMenu 关闭/选择后焦点归还触发按钮未编码
- 优先级：P2
- 类别：弹层/菜单焦点
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppDropdownMenu.kt:19-34`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:362-403`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:382-428`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:196-245`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryRowMenu.kt:53-73`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchSortMenu.kt:77-95`
- 现状与影响：`AppDropdownMenu` 只是 M3 `DropdownMenu` 薄封装，菜单项点击后直接 `expanded=false`，没有 `FocusRequester` 把焦点还原到触发图标/行；菜单展开时初始焦点也未指定（缺少 `focusRequester` 到首项）。TV 上关闭菜单后焦点可能落到根或无焦点，尤其在「更多操作」这类行内菜单中会丢失所在行位置。
- 优化建议：封装 `AppDropdownMenu` 时维护触发者 `FocusRequester`，菜单打开后把焦点移到首个菜单项，关闭/选择后请求触发者焦点；或使用 M3 更新版本中菜单自带焦点恢复并验证；对行内菜单关闭后应把焦点还给该行。
- 技能依据：compose-focus-navigation「Programmatic initial/restored focus」；aldefy tv-compose「D-pad 导航 + focus traps」。
- 状态：已修复（v0.9.9：各页面菜单关闭后归还触发控件焦点）

## [TV-32] 播放器加载失败与空态主操作缺少初始焦点
- 优先级：P2
- 类别：初始焦点
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:228-252`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerRoute.kt:74-79`、`app/src/main/java/com/liyifan/oneframe/ui/components/EmptyState.kt:36-85`
- 现状与影响：`PlayerErrorContent`（媒体加载失败/不存在）用 `EmptyState` + `AppPrimaryButton` 渲染，未请求焦点；与 `EndedOverlay/ErrorOverlay`（有 `FocusRequester`）不一致。TV 打开一个不可用媒体后停在只有「返回媒体库」按钮的页面，遥控器可能找不到焦点，必须盲按方向键。
- 优化建议：`EmptyState` 的 `action` 槽支持传入 `FocusRequester` 或自动在单按钮空态请求焦点；`PlayerErrorContent` 在进入 error 态时聚焦「返回媒体库」；首页/目录/收藏/历史/导入所有空态同样处理。
- 技能依据：leanback-to-compose-tv-migration「Initial focus on primary action」；compose-focus-navigation「keyed to target availability」。
- 状态：已修复（v0.9.6：播放失败与空态主操作自动聚焦）

## [TV-33] 外接键盘/遥控器输入设备变化触发重建时缺少播放器状态恢复
- 优先级：P2
- 类别：Android TV / 配置变更
- 证据：`app/src/main/AndroidManifest.xml:69`（既声明 configChanges 又缺 keyboard/navigation）；`ui/player/PlayerScreenLayout.kt`、`ui/player/PlayerScreenState.kt`；R2E/R3C 复核。
- 现状与影响：原建议把 keyboard/navigation/uiMode 继续加入 configChanges，与 AND-01 删除 configChanges 的裁决直接冲突；标准重建后播放器 UI 焦点与状态会丢失。
- 优化建议：不再扩大 configChanges；按 AND-01 删除 configChanges 后，标准重建通过 AND-09/AND-73 恢复播放器 UI 状态与焦点（重点覆盖外接键盘/遥控器切换）。
- 技能依据：官方 `adaptive`、`navigation-event`、`chrisbanes compose-focus-navigation`、R2E/R3C 复核。
- 状态：已修复（v0.9.7：播放页状态/条目/定时器使用 rememberSaveable/Saver）

## [TV-34] TV banner 为单密度矢量图且无应用名文字
- 合并记录：已合并去重重复条目 AND-31
- 优先级：P2
- 类别：TV Manifest / Leanback / 横幅 / 图标
- 证据：`app/src/main/res/drawable/tv_banner.xml（原引行号越界，已按当前源码移除行号）`、`app/src/main/AndroidManifest.xml:68`、`app/src/main/AndroidManifest.xml:120`、`app/src/main/AndroidManifest.xml:139`、`app/src/main/AndroidManifest.xml:158`
- 现状与影响：`android:banner` 指向 320×180dp 的矢量 `VectorDrawable`，仅含图形标志与底部细线、无「一格 / OneFrame」文字；TV Launcher 的 banner 通常以位图展示并要求 320×180dp（xhdpi 640×360px），部分 TV 启动器对 VectorDrawable 支持不一致，且无文字会让用户在 TV 主屏无法拼读应用名称。
- 优化建议：提供 `drawable-xhdpi/tv_banner.png`（640×360）并在 banner 内加入应用名文字（安全区内），清单继续指向统一 banner；三套 `activity-alias` 共享同一 banner 可接受，但需确认切换图标样式后 TV Launcher 刷新正常。
- 技能依据：aldefy tv-compose「AndroidManifest：android:banner」；leanback-to-compose-tv-migration「TV setup「banner」」。
- 状态：已修复（v0.9.8：生成带应用名的 640x360 TV banner）

## [TV-35] 导入页权限/空态/底部栏焦点流未定义
- 优先级：P2
- 类别：初始焦点 / 方向导航
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:172-220`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:255-300`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:407-440`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:71-130`
- 现状与影响：导入页无初始焦点策略：权限页「授权/去设置」按钮、无媒体/扫描失败空态按钮、底部 `ImportBottomBar` 的「导入到媒体库」主按钮均未主动聚焦。底部栏与上方 `LazyColumn` 相隔整屏，空间导航从列表向下跳到底部栏可能跳过或需要多次按键，TV 上完成导入流程的焦点路径不可预测。
- 优化建议：权限页/空态自动聚焦唯一主按钮；列表就绪后聚焦首个文件夹节点或当前文件夹行；用 `focusProperties` 让列表末项 `down` 直达底部导入按钮、底部按钮 `up` 回到列表首项；导入成功后返回首页并恢复首页焦点。
- 技能依据：leanback-to-compose-tv-migration「Initial focus + 避免 focus traps」；compose-focus-navigation「focusProperties only when default spatial search is wrong」。
- 状态：已修复（v0.9.7：导入底栏主按钮接入 FocusRequester）

## [TV-36] 分享、录屏、用其他应用打开等手机向入口在 TV 上大概率不可用
- 优先级：P2
- 类别：TV 专属按钮 / 死按钮
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:206-235`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerMediaFileActions.kt（原引行号越界，已按当前源码移除行号）`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt:1-80`
- 现状与影响：播放器设置弹层把「录制屏幕」「分享时间点」「分享文件」「用其他应用打开」直接暴露给所有设备；TV 上通常没有 ACTION_SEND 接收应用、MediaProjection 授权流程受限，点击后只能弹失败 HUD 或进入无接收方的选择器，形成死按钮；同时这些项占用 10-foot 弹层空间。
- 优化建议：用 `PackageManager` 能力探测（`resolveActivity` 无结果 / `FEATURE_PICTURE_IN_PICTURE` / TV 标志）在 TV 上隐藏「分享」「用其他应用打开」「录屏」或在点击前给出明确不可用原因；保留 TV 常用的截图、倍速、字幕、音轨、队列。
- 技能依据：adaptive「按设备/能力裁剪」；aldefy tv-compose「不要显示不可用入口」。
- 状态：已修复（v0.9.6：手机向分享/录屏/外部打开入口在 TV 隐藏）

## [TV-38] 焦点与遥控器按键测试缺口（零 D-pad/Key 输入测试）
- 合并记录：已合并去重重复条目 CP-86
- 优先级：P2
- 类别：性能与焦点测试缺口
- 证据：`app/src/androidTest/java/com/liyifan/oneframe/ui/components/PlayerSeekBarTest.kt:1-120`、`app/src/test/java/com/liyifan/oneframe/ui/a11y/AccessibilityGateTest.kt:89-142`、`app/src/androidTest/java/com/liyifan/oneframe/ui/player/PlayerFeedbackTest.kt:1-80`
- 现状与影响：全仓库 `performKeyInput`/`pressKey`/`assertIsFocused`/`DirectionCenter` 出现 0 次；现有 androidTest 只测触摸拖动/RTL/字体缩放，AccessibilityGateTest 只静态检查 Icon `contentDescription` 与 IconButton 名称，不检查焦点环覆盖、初始焦点、焦点恢复或无焦点门禁。TV 回归完全靠人工，上述 P0/P1 问题无自动化保护。
- 优化建议：新增 `TvFocusTest` 套件：用 `performKeyInput { pressKey(Key.DirectionDown) }` + `assertIsFocused()` 覆盖首页首焦点、目录返回焦点恢复、搜索框 Back 释放焦点、播放器控制层唤出/自动隐藏焦点、设置二级页返回；把「禁止裸 IconButton/TextButton（需 appFocusRing）」加入静态门禁或自定义 Lint。
- 技能依据：compose-focus-navigation「Test with one concrete key/D-pad interaction and focused semantics，不要用状态直改替代用户输入」；chrisbanes compose-ui-testing-patterns。
- 状态：已修复（v0.9.40 新增 TV 焦点/遥控器按键仪器测试套件）

## [TV-39] 关于页正文链接不可 D-pad 聚焦（已有按钮替代但路径不统一）
- 优先级：P3
- 类别：遥控器按键映射 / 可聚焦性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:211-237`
- 现状与影响：关于页 GitHub 地址放在 `SelectionContainer` + `LinkAnnotation.Url` 里，Compose 文本 `LinkAnnotation` 在 TV 上通常不是可聚焦目标，遥控器无法走到该链接；虽然下面有 `AppSecondaryButton`「打开 GitHub 仓库」可替代，但同一操作出现可聚焦与不可聚焦两种呈现，焦点路径冗余。
- 优化建议：TV 上把链接文本移出 `SelectionContainer` 加 `clickable`/semantics 或在 TV 隐藏该文本链接只保留 `AppSecondaryButton`；确保所有可操作文本都有可聚焦与焦点环。
- 技能依据：aldefy tv-compose「Missing content descriptions / 交互必须可聚焦」。
- 状态：已修复（v0.9.35 关于页链接统一可聚焦按钮/行）

---

### 检查通过项

- Manifest 已声明 `android.software.leanback required=false` 与 `android.hardware.touchscreen required=false`（`app/src/main/AndroidManifest.xml:30-35`），三个图标别名均含 `LEANBACK_LAUNCHER`（`AndroidManifest.xml:133、152、171`）。
- 三个 activity-alias 与 MainActivity 均配置 `android:banner="@drawable/tv_banner"`（`AndroidManifest.xml:68、120、139、158`）。
- `MainActivity` 单 Activity + `launchMode=singleTop`，`enableOnBackInvokedCallback=true`；首页（start destination）返回直接退出，无退出确认弹窗（符合 tv-compose 反模式要求）。
- `PlayerSeekBar` 已实现 D-pad 左右键 ±10 秒（`PlayerSeekBar.kt:233-245`）与 `appFocusRing` 焦点环（`PlayerSeekBar.kt:176`），并保留 TalkBack `customActions`（`PlayerSeekBar.kt:177-191`）。
- `seekPressRepeat` 步长键支持聚焦 + 确认/回车/空格激活并消费事件（`PlayerPressRepeat.kt:105-112`），共享 InteractionSource 绘制圆形焦点环（`PlayerPressRepeat.kt:48-52`）。
- 播放器中心控制组/底部工具行/顶栏均使用 `AppFocusIconButton` 或共享 InteractionSource 的 `appFocusRing`（`PlayerControls.kt:153-182、297-339、342-376、418-439、598-637`）。
- 音量/倍速/亮度弹层 Slider 已把 `interactionSource` 传入 `appFocusRing`（`VolumeSheets.kt:137-153`、`SpeedSheets.kt:171-185`、`BrightnessTimerSheets.kt:117-127`）。
- `EndedOverlay` 与 `ErrorOverlay` 使用 `FocusRequester` 自动聚焦主按钮并设置 `paneTitle`（`PlayerStateViews.kt:62-66、144-148`），遮罩可纵向滚动适配大字号。
- `PlayerLockOverlay` 锁定态可聚焦，TalkBack 下自动聚焦 56dp 解锁按钮，锁徽标/解锁按钮有 `appFocusRing` 与语义描述（`PlayerLockOverlay.kt:121-236`）。
- `PlayerNotificationPermissionDialog` 两个 `TextButton` 均已共享 `InteractionSource` + `appFocusRing`（`PlayerNotificationPermission.kt:176-210`），是其他对话框按钮可复用的正确样例。
- `AppTopBar` 返回键使用 `appFocusRing`（`AppTopBar.kt:85-104`）；`AppPrimaryButton`/`AppSecondaryButton`/`AppFocusIconButton` 已接入焦点环（`AppButtons.kt:61-73、123-138`、`AppFocusIconButton.kt:27-37`）。
- Theme 通过 `LocalIndication` 把 `AppFocusIndication` 注入 foundation 的 `clickable/selectable/toggleable`，因此 `ChoiceChip`、`SwitchRow` 整行、`ThemeCard`、`TrackOptionRow`、`FolderMediaItems` 卡片、设置分类行、`PlayerSettingsRow` 等基础组件天然获得焦点双描边（`Theme.kt:105-123`）。
- 全局已支持系统高对比度文字增强 `withHighContrast`（`Theme.kt:83-95`）、字体缩放夹取 0.8–1.4（`Theme.kt:97-104`）与九套主题对比度基线。
- 页面集合/布尔控件具备 `stateDescription`、`liveRegion` 等无障碍语义（各页与组件普遍覆盖），静态 `AccessibilityGateTest` 已对 Icon `contentDescription` 与 IconButton 可访问名称建立门禁。
- 播放器 `BackHandler` 在视频控制层可见时先收起控制层、再按返回才退出（`PlayerScreen.kt:190-200`）；锁定态返回优先解锁，切集/进入 PiP 自动解锁（`PlayerScreen.kt:186-189`）。
- 媒体键经 Media3 `MediaSessionService`（`PlaybackService.kt:38-44`）具备系统级播放/暂停/快进快退通道基础（仅缺应用内 UI 反馈与按键拦截，见 TV-12）。
- 播放器触控手势层在 `touchExplorationEnabled` 或 PiP/结束/错误/锁定时禁用（`PlayerScreenLayout.kt:308-311`），不会干扰遥控器焦点操作。
- 所有主要弹窗通过 M3 `AlertDialog` / `ModalBottomSheet` 托管在独立窗口，系统返回键可关闭（`onDismissRequest` 全量接入），未见确认弹窗阻挡首页退出。

---

<a id="domain-05-a11y"></a>

# 05 无障碍审计清单（WCAG 2.2 AA）

- 审计日期：2026-12-17
- 审计方式：只读静态审计（未改源码、未跑 Gradle）
- 扫描工具：`python3 ~/.claude/skills/mobile-app-ux-auditor/scripts/mobile_ux_static_scan.py /Users/liyifan/Projects/oneframe-player`（460 文件；Accessibility 信号逐条人工核验，过滤 `.tmp/` 误报）
- 依据技能：`accessibility-audit/SKILL.md`（WCAG 2.2 AA 四阶段法）、`mobile-app-ux-auditor/SKILL.md` 与 `references/mobile-ux-audit-reference.md`、`aldefy compose-expert references/accessibility.md`、`material-3 SKILL.md` Accessibility 段、`impeccable/reference/audit.native.md` 第 1 维 Accessibility
- 条目总数：66（P0=0 / P1=14 / P2=36 / P3=16）
- 说明：本轮已修复的四项（信息按钮 48dp、SwitchRow 双节点、Search/网络地址输入框名称、说明按钮重名）均已核验通过，列入文末「检查通过项」，不重复计为缺陷。

## [A11Y-02] PlayerToolChip 最小高度 44dp，低于 48dp 触摸目标
- 合并记录：已合并去重重复条目 FT-104, SLOP-17, UX-44
- 优先级：P1
- 类别：触摸目标
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:407`
- 现状与影响：播放器设置弹层「保存画面 / 上一帧 / 下一帧 / 录屏 / 分享 / 外部打开」工具芯片使用 `heightIn(min = 44.dp)`，在大屏或触屏设备上连续误触率高，不符合 48dp 最小触摸目标。
- 优化建议：改为 `heightIn(min = 48.dp)`，并复用统一组件 token；可顺带检查内部图标+文字垂直居中在大字号下不裁切。
- 技能依据：aldefy accessibility.md Touch Target Sizing；Material 3 Accessibility 48dp；impeccable audit.native.md 第 1 维「Touch targets below 48dp」；WCAG 2.5.5。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-07] FolderTagDialog 多选标签芯片使用 RadioButton 角色
- 优先级：P1
- 类别：角色与状态语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:142`、`:152`、`:158`
- 现状与影响：预设标签可以同时选多个（点击调用 `onToggleTag`），但渲染为 `ChoiceChip`，语义为 `selectable(role = Role.RadioButton)`。TalkBack 会播报为「单选按钮」，用户误以为只能选一个；且与真实单选芯片混用会误导操作。
- 优化建议：多选标签入口改为 `toggleable`/`triStateToggleable(role = Role.Checkbox)` 或增加 `ChoiceChip` 的 `role` 参数（默认 RadioButton，多选传 Checkbox），与下方标签行的三态复选框语义保持一致。
- 技能依据：accessibility-audit Pass 2「Custom widgets follow ARIA patterns / native roles」；aldefy accessibility.md State Descriptions；WCAG 4.1.2。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-08] 独立开关型 ChoiceChip 使用 RadioButton 角色且组缺少语义
- 优先级：P2
- 类别：角色与状态语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:318`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchFilterControls.kt:94`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderSearchBar.kt:158`
- 现状与影响：目录「仅收藏」、搜索「仅收藏」、「包含子文件夹」是独立开关，却使用 `ChoiceChip` 的 `Role.RadioButton` 语义且没有 `stateDescription`；TalkBack 只读「单选按钮 已选中/未选中」，无法表达「开关」行为，也听不出它与其它筛选的关系（搜索页「仅收藏」选中态还额外叠加 `stateDescription`）。
- 优化建议：独立开关改为基础 `toggleable(role = Role.Switch)` 的 FilterChip；若继续复用 `ChoiceChip`，增加 `role: Role` 参数，并仅在需要时补 `stateDescription`（开启/关闭）。
- 技能依据：accessibility-audit Pass 2；aldefy accessibility.md 语义角色；WCAG 4.1.2。
- 状态：已修复（v0.9.7：筛选芯片分组补 selectableGroup 并修正开关角色）

## [A11Y-09] QueueSheet 随机播放芯片角色错误且状态重复播报
- 优先级：P2
- 类别：角色与状态语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/QueueSheet.kt:137`、`:141`、`:142`、`:143`
- 现状与影响：随机播放是开关状态，却与循环模式（单选）放在同一 `FlowRow` 并共用 `ChoiceChip(RadioButton)`；同时手写 `contentDescription = shuffleLabel` 与 `stateDescription = 开启/关闭`，与 `selectable` 内置选中态叠加，TalkBack 可能重复朗读状态；循环模式三选一同组内也没有分组语义。
- 优化建议：循环模式 3 个芯片包在 `Modifier.selectableGroup()` 内；随机播放改为 `toggleable(role = Role.Switch)` 且去掉冗余 `contentDescription`，只保留 `stateDescription` 或让内置选中态表达。
- 技能依据：accessibility-audit Pass 2；aldefy accessibility.md Semantics/State Descriptions；WCAG 4.1.2。
- 状态：已修复（v0.9.6：随机播放芯片改 toggleable Switch 语义）

## [A11Y-11] 播放器弹层预设芯片组缺少 selectableGroup 与分组标签
- 优先级：P2
- 类别：分组语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/SpeedSheets.kt:204`、`:208`；`app/src/main/java/com/liyifan/oneframe/ui/player/VolumeSheets.kt:170`、`:174`；`app/src/main/java/com/liyifan/oneframe/ui/player/VolumeSheets.kt:275`、`:280`；`app/src/main/java/com/liyifan/oneframe/ui/player/BrightnessTimerSheets.kt:155`、`:159`；`app/src/main/java/com/liyifan/oneframe/ui/player/QueueSheet.kt:126`
- 现状与影响：倍速预设、音量预设、均衡器预设、亮度预设、循环模式都是 `ChoiceChip` 单选芯片，放在 `FlowRow` 中但没有 `selectableGroup()`，同级标题也未用 `heading()`；TalkBack 无法获知「这是一组预设选项」。
- 优化建议：所有单选芯片组所在 `FlowRow` 加 `Modifier.selectableGroup()`，组标题加 `semantics { heading() }`；「倍速/音量预设」补充组级描述。
- 技能依据：accessibility-audit Pass 2；aldefy accessibility.md Headings/grouping；WCAG 1.3.1。
- 状态：已修复（v0.9.6：播放器预设芯片组补 selectableGroup 与分组标签）

## [A11Y-13] 音轨/字幕与定时选项单选列表缺少 selectableGroup
- 优先级：P2
- 类别：分组语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/TrackSelectionSheet.kt:102`、`:110`、`:139`、`:270`、`:279`；`app/src/main/java/com/liyifan/oneframe/ui/player/BrightnessTimerSheets.kt:238`、`:252`、`:407`、`:412`
- 现状与影响：音轨列表、字幕列表、定时选项列表均为 `selectable(role = Role.RadioButton)` 的行，但未用 `selectableGroup()` 包裹；标题（「音轨」「字幕」「定时停止」）也没有 `heading()`。TalkBack 无法感知分组数量与当前选中项。
- 优化建议：每组列表外层加 `Modifier.selectableGroup()`，标题加 `semantics { heading() }`，并为「音轨」「字幕」列表补充 `contentDescription` 上下文（如「音轨选项」）。
- 技能依据：accessibility-audit Pass 2；aldefy accessibility.md Headings/grouping；WCAG 1.3.1。
- 状态：已修复（v0.9.6：音轨/字幕/定时选项补 selectableGroup）

## [A11Y-14] 选中态 stateDescription 与 selectable 内置选中状态重复播报
- 优先级：P3
- 类别：重复语义/状态播报
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SubtitlePositionSection.kt:60`、`:64`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SubtitleColorSection.kt:60`、`:64`；`app/src/main/java/com/liyifan/oneframe/ui/settings/PlayerOrientationSection.kt:57`、`:61`
- 现状与影响：`ChoiceChip` 内部 `selectable(selected = selected)` 已向 TalkBack 暴露「已选中/未选中」，外层又设置 `stateDescription = 已选中/未选中`，会造成「已选中，已选中」重复朗读。
- 优化建议：删除三处手写的 `stateDescription`，保留 `selectable` 内置状态；若需要更具体的状态文案，修改字符串并确保不与系统「已选中」重复。
- 技能依据：accessibility-audit Pass 2「Dynamic updates are announced」与避免重复 announcements；mobile-app-ux-auditor Quality Bar「screen reader output」；WCAG 4.1.2。
- 状态：已修复（v0.9.8：移除字幕设置重复 stateDescription）

## [A11Y-15] TimerOptionRow 选中勾选图标的 contentDescription 与单选状态重复
- 优先级：P3
- 类别：重复语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/BrightnessTimerSheets.kt:437`、`:440`、`:412`
- 现状与影响：定时选项行已通过 `selectable(role = Role.RadioButton)` 播报选中状态，行尾 `Check` 图标又声明 `contentDescription = 已选中`，TalkBack 会读两次选中信息，且图标不参与点击易让用户误解为单独按钮。
- 优化建议：将勾选图标 `contentDescription` 设为 `null`（由 `selectable` 表达状态），保留视觉勾选。
- 技能依据：accessibility-audit Pass 2；aldefy accessibility.md「Icon next to label: null」；WCAG 4.1.2。
- 状态：已修复（v0.9.7：定时选项勾选图标描述去重）

## [A11Y-16] PlayerSettingsSheet 媒体信息行存在重复交互节点且缺展开状态
- 合并记录：已合并去重重复条目 CP-24, PL-62, UX-82
- 优先级：P2
- 类别：重复语义节点/状态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:243`、`:247`、`:258`、`:265`
- 现状与影响：整行 `Row.clickable(role = Role.Button)` 切换 `infoExpanded`，行内又放一个 `AppFocusIconButton` 触发同一动作；TalkBack 与 D-pad 焦点会经历两个可操作节点执行同一件事，且行本身没有「展开/收起」状态描述，TalkBack 无法知道当前是否已展开。
- 优化建议：合并为单一触发点（整行 `toggleable` 或仅保留 48dp 图标按钮），行语义增加 `stateDescription = 已展开/已收起` 或 `toggleableState`，去掉重复的 `AppFocusIconButton`。同时确保 `PlayerSettingsRow` 的 `ChevronRight` 做 RTL 镜像。
- 技能依据：accessibility-audit Pass 2「duplicate semantics」；aldefy accessibility.md State Descriptions；WCAG 4.1.2。
- 状态：已修复（v0.9.6：媒体信息行单一 toggleable 节点与展开状态）

## [A11Y-17] ContinueHeroCard 卡片整体可点与内部主按钮重复动作、嵌套点击
- 合并记录：已合并去重重复条目 TV-15, UX-77
- 优先级：P2
- 类别：重复语义节点/嵌套点击
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:118`、`:123`、`:229`、`:235`
- 现状与影响：外层 `Box.clickable(onClickLabel = primaryLabel)` 播放主条目，内部又放置同动作的 `AppPrimaryButton` 与「下一个」`Surface(onClick)`，还嵌套「打开所在目录」`IconButton`。TalkBack 焦点顺序会先读到整卡播放，再读到主按钮播放，动作重复；嵌套可点区域对读屏与 TalkBack 双击激活易产生歧义。
- 优化建议：卡片外层不设 `clickable`，只保留内部明确的主按钮/下一项按钮/目录按钮；或在卡片级使用 `semantics(mergeDescendants = false)` 让内部按钮成为独立焦点，并在文案上区分动作。
- 技能依据：accessibility-audit Pass 2「Clickable Without Semantics / native controls」；impeccable audit.native.md「Reading and focus order」；WCAG 4.1.2。
- 状态：已修复（v0.9.6：继续观看 Hero 移除整卡嵌套点击仅保留内部按钮）

## [A11Y-18] SeekStepButton 图标描述与可见秒数文本重复朗读
- 优先级：P3
- 类别：重复语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:360`、`:363`、`:367`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerPressRepeat.kt:96`
- 现状与影响：`seekPressRepeat` 使用 `semantics(mergeDescendants = true)` 合并子节点；按钮内 `Icon(contentDescription = "快退 15 秒")` 与 `Text("15 秒")` 合并后可能播报成「快退 15 秒 15 秒」，信息重复。
- 优化建议：图标 `contentDescription = null`（由 `contentDescription` 参数单独作为按钮名称或通过语义层设置一次），或把可见文本设为 `clearAndSetSemantics {}` 不进入合并文本。
- 技能依据：accessibility-audit Pass 2；mobile-app-ux-auditor「Confirm captions and spoken text are not rendered twice」的同类原则；WCAG 4.1.2。
- 状态：已修复（v0.9.7：步长按钮图标描述与可见秒数去重朗读）

## [A11Y-19] 播放器工具按钮 onClickLabel 与 contentDescription 重复
- 优先级：P3
- 类别：重复语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:614`、`:616`、`:626`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLockOverlay.kt:103`、`:105`、`:110`
- 现状与影响：`PlayerUtilityButton` 的 `Icon(contentDescription = "播放音量")` 已提供名称，容器又设 `onClickLabel = 播放音量`；`PlayerLockEntryButton` 同时设置 `contentDescription = lockLabel` 与 `onClickLabel = lockLabel`。TalkBack 可能朗读「播放音量 100%，播放音量，双击即可激活」。
- 优化建议：`onClickLabel` 仅在按钮名不足以说明动作时使用（如「播放音量 100%」→ `onClickLabel = 调整音量`），避免与内容名称相同。
- 技能依据：accessibility-audit Pass 2「Accessible names」；aldefy accessibility.md contentDescription；WCAG 4.1.2。
- 状态：已修复（v0.9.7：播放器工具按钮 onClickLabel 去重）

## [A11Y-20] paneTitle 被误用于列表分组与子区块
- 优先级：P3
- 类别：语义误用
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryDateHeader.kt:70`、`:75`；`app/src/main/java/com/liyifan/oneframe/ui/player/QueueMediaInfoSection.kt:69`、`:74`
- 现状与影响：`paneTitle` 用于声明窗口/面板标题；把它加在每个日期分组标题和弹层内媒体信息子区块上，TalkBack 在滚动或重组时可能反复播报面板切换提示，干扰正常列表浏览。
- 优化建议：HistoryDateHeader 保留 `heading()`，去掉 `paneTitle`；QueueMediaInfoSection 改用 `heading()`/区域描述，`paneTitle` 仅保留给真正的窗口级容器（如 EndedOverlay/ErrorOverlay、文件夹多选栏）。
- 技能依据：accessibility-audit Pass 2「Landmarks」；aldefy accessibility.md Headings；WCAG 1.3.1。
- 状态：已修复（v0.9.7：移除媒体信息子区块 paneTitle 误用）

## [A11Y-21] RenameMediaDialog 输入框无持久标签/可访问名称
- 优先级：P1
- 类别：表单标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/RenameMediaDialog.kt:105`、`:117`
- 现状与影响：`OutlinedTextField` 只有 `placeholder`，没有 `label` 或 `semantics { contentDescription }`；placeholder 在输入后消失，TalkBack 聚焦时无法稳定知道这是「媒体标题」字段，属于无标签输入框。
- 优化建议：补充 `label = { Text(stringResource(R.string.folder_rename_dialog_title)) }` 或 `semantics { contentDescription = ... }`，并复用 `supportingText` 展示错误与提示。
- 技能依据：accessibility-audit Pass 4「Every input has a programmatic label (placeholder is not a label)」；WCAG 3.3.2、1.3.1、4.1.2。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-22] RenameFolderDialog 输入框无标签/可访问名称
- 优先级：P1
- 类别：表单标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:201`、`:213`
- 现状与影响：文件夹重命名弹窗的 `OutlinedTextField` 仅有 placeholder，输入后 TalkBack 不再给出字段名称；读屏用户只能靠弹窗标题猜测。
- 优化建议：添加 `label`/`semantics contentDescription`（如「文件夹显示名称」），同时用 `supportingText` 承载错误与帮助文案。
- 技能依据：accessibility-audit Pass 4；WCAG 3.3.2、1.3.1、4.1.2。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-23] FolderTagDialog 新建标签输入框无标签/可访问名称
- 优先级：P1
- 类别：表单标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:174`、`:183`
- 现状与影响：底部标签弹层的新建输入框只靠 placeholder 提示；输入中或读屏聚焦时无字段名称，用户难以确认正在输入新标签名称。
- 优化建议：加 `label` 或 `semantics { contentDescription = 新建标签名称 }`，并把 `createError` 通过 `supportingText` 关联到输入框。
- 技能依据：accessibility-audit Pass 4；WCAG 3.3.2、4.1.2。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-24] TagsScreen 新建与编辑标签输入框无标签/可访问名称
- 优先级：P1
- 类别：表单标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:158`、`:167`、`:332`、`:341`
- 现状与影响：标签管理页顶部新建输入框与编辑标签弹窗输入框均只有 placeholder，TalkBack 无法获知输入用途；编辑弹窗内字段名完全依赖弹窗标题。
- 优化建议：两处补充 `label` 或语义 `contentDescription`（「新标签名称」「标签名称」），`isError` 时通过 `supportingText` 或 `semantics { error(...) }` 关联错误文案。
- 技能依据：accessibility-audit Pass 4；WCAG 3.3.2、4.1.2。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-25] FolderSearchInput 与 ImportSearchInput 只有 placeholder，无标签/可访问名称
- 合并记录：已合并去重重复条目 RT-03
- 优先级：P1
- 类别：表单标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderSearchBar.kt:64`、`:76`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportSearchBar.kt:54`、`:66`
- 现状与影响：本轮修复只给搜索页 `SearchInput`（`SearchScreen.kt:438`）和网络地址输入框（`NetworkMediaDialog.kt:154`）补了名称；目录内搜索与导入页搜索仍只有 placeholder，TalkBack 聚焦时只说「编辑框」而不说明用途。
- 优化建议：参照 `SearchInput` 为两个 `OutlinedTextField` 增加 `semantics { contentDescription = ... }` 或 `label`，与 `clean` 文案资源对齐。
- 技能依据：accessibility-audit Pass 4；WCAG 3.3.2、4.1.2。
- 复核修订（R1A/R1D）：搜索页/网络弹窗输入框代码已设 `contentDescription` 但运行时仍报 missing-name（见 RT-01/RT-02）；本条聚焦未加名称的 FolderSearchInput / ImportSearchInput 等字段。
- 验收：FolderSearchInput 语义断言或 AccessibilityGateTest 通过，并补运行时 audit 复测记录。
- 证据等级：静态扫描（待复测）
- 状态：已修复（v0.9.1）


## [A11Y-26] TagsSearchField 只有 placeholder，无可访问名称
- 优先级：P2
- 类别：表单标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsComponents.kt:59`、`:63`
- 现状与影响：标签搜索框仅靠 placeholder 表达用途，输入关键词后字段名称对 TalkBack 消失。
- 优化建议：添加 `label` 或 `semantics { contentDescription = stringResource(搜索标签) }`。
- 技能依据：accessibility-audit Pass 4；WCAG 3.3.2、4.1.2。
- 状态：已修复（v0.9.7：TagsSearchField 持久 label 与可访问名称）

## [A11Y-27] 表单错误未通过程序化方式关联到输入框
- 优先级：P2
- 类别：错误提示可读性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/RenameMediaDialog.kt:116`、`:145`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:212`、`:248`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:190`、`:227`；`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:174`、`:201`、`:348`、`:358`；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:156`、`:181`
- 现状与影响：错误文案通过独立 `AppStatusMessage`（liveRegion Polite）展示，`OutlinedTextField` 只设了 `isError = true`，没有使用 `supportingText` 或 `semantics { error(...) }` 把错误与字段关联。TalkBack 聚焦错误字段时读不到错误原因，用户需移动焦点到下方才能听到错误。
- 优化建议：使用 Material3 `supportingText`（错误时显示错误，平时显示帮助）或 `Modifier.semantics { error(errorMessage) }`，并保留 liveRegion 播报。
- 技能依据：accessibility-audit Pass 4「errors are linked with aria-describedby and say what to fix」；WCAG 3.3.1、3.3.3、1.3.1。
- 状态：已修复（v0.9.9：弹窗表单错误关联语义并在失败回焦）

## [A11Y-28] 表单提交失败后焦点不移动到首个错误字段/错误摘要
- 优先级：P2
- 类别：错误提示可读性/焦点
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/RenameMediaDialog.kt:77`、`:78`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:183`、`:184`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:174`；`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:332`
- 现状与影响：这些弹窗只在打开时请求一次焦点；校验失败后只显示错误文案，不把焦点移回输入框或错误摘要，键盘/读屏用户需要自己寻找错误位置。
- 优化建议：提交校验失败时调用 `focusRequester.requestFocus()` 聚焦该字段，同时保留 liveRegion 播报；多字段表单将焦点移到错误摘要。
- 技能依据：accessibility-audit Pass 3「After a failed submit, focus moves to the first invalid field or the error summary」；WCAG 3.3.1、2.4.3。
- 状态：已修复（v0.9.7：标签新建/编辑失败关联错误语义并回焦输入框）

## [A11Y-29] 自定义可点行缺少 Role.Button 与 onClickLabel（NetworkMediaHistoryRow 等）
- 优先级：P3
- 类别：角色/可访问名称
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:313`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:262`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:252`
- 现状与影响：网络媒体历史行、最近播放卡片、子文件夹列表行使用裸 `clickable` 无 `role` 与 `onClickLabel`，TalkBack 只读内容与「双击即可激活」，不说明「播放此条」「打开文件夹」等动作，也不声明按钮角色。
- 优化建议：为这些自定义可点容器统一传 `role = Role.Button` 与 `onClickLabel`（如「播放」「打开文件夹」），与媒体卡片的 `onClickLabel = 播放` 模式保持一致。
- 技能依据：accessibility-audit Pass 2「Native elements for their role」；aldefy accessibility.md Semantics；WCAG 4.1.2。
- 状态：已修复（v0.9.7：自定义可点行补 Role.Button 与 onClickLabel）

## [A11Y-31] 屏幕与区块标题缺少 heading() 语义
- 优先级：P2
- 类别：标题结构/读屏导航
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppTopBar.kt:64`、`:72`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:536`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:314`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:313`；`app/src/main/java/com/liyifan/oneframe/ui/player/TrackSelectionSheet.kt:84`
- 现状与影响：全仓库只有 4 处 `heading()`（SectionHeader、EmptyState、HistoryDateHeader、ThemeGrid 分组）。页面顶栏标题、设置项标题、播放器弹层分区标题（「画面与播放」「工具」「媒体信息」「音轨」「字幕」）、搜索「最近搜索」等都不是标题节点，TalkBack 无法用「按标题导航」跳转，读屏用户只能线性遍历整页。
- 优化建议：AppTopBar 标题统一加 `semantics { heading() }`；设置页各 `SettingLabel` 标题、`SettingsSectionLabel`、播放器弹层分区标题、搜索历史标题、详情弹层标题统一加 `heading()`。
- 技能依据：aldefy accessibility.md Headings（Screen readers announce "heading" and allow jumping）；accessibility-audit Pass 2；WCAG 1.3.1、2.4.6。
- 状态：已修复（v0.9.33 复核：heading() 已覆盖顶栏/设置分组与入口/弹窗标题/搜索历史等 30+ 处（SettingsComponents.kt:330、HomeComponents.kt:699、NetworkMediaDialog.kt:337、SearchScreen.kt:540 等））

## [A11Y-32] 多数页面缺少 paneTitle，路由切换不播报新页面
- 优先级：P2
- 类别：页面上下文/动态播报
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:145`；`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesScreen.kt:151`（唯一带页面 paneTitle 的顶级页）；`app/src/main/java/com/liyifan/oneframe/ui/components/AppTopBar.kt:58`
- 现状与影响：仅收藏页 Scaffold 设置 `paneTitle = favorites_title`；首页、目录、搜索、历史、设置、导入、标签、关于等页面均无 `paneTitle`。TalkBack 用户导航到新页面时，不会收到「已进入 XX 页面」的窗口标题变化提示，只能靠逐个朗读节点判断。
- 优化建议：在 `AppTopBar` 或各页面根容器统一设置 `Modifier.semantics { paneTitle = title }`（含页面标题），与设置二级页标题联动，让路由切换可被 TalkBack 播报。
- 技能依据：accessibility-audit Pass 2「route changes move focus or announce the new page title」；mobile-app-ux-auditor「screen reader output」；WCAG 2.4.2、4.1.3。
- 状态：已修复（v0.9.9：主要页面补齐 paneTitle）

## [A11Y-35] 关闭搜索后焦点不回到搜索按钮
- 优先级：P2
- 类别：焦点恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:358`、`:360`、`:442`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:276`、`:297`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderSearchBar.kt:57`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportSearchBar.kt:47`
- 现状与影响：打开搜索时输入框自动获取焦点（`focusRequester.requestFocus()`），关闭搜索时输入框从组合树移除，但没有把焦点还给顶栏搜索切换按钮，键盘/TV 焦点可能丢失到根节点。
- 优化建议：在关闭搜索（`searchExpanded = false`）后通过 `FocusRequester` 将焦点移回搜索 IconButton；关闭时同样恢复列表滚动/焦点位置。
- 技能依据：accessibility-audit Pass 3「return focus to its trigger」；WCAG 2.4.3。
- 状态：已修复（v0.9.6：关闭搜索后焦点归还搜索按钮）

## [A11Y-36] 首页加载骨架屏没有可访问名称/加载播报
- 优先级：P2
- 类别：加载状态播报
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:238`、`:239`；`app/src/main/java/com/liyifan/oneframe/ui/components/SkeletonPlaceholder.kt:29`、`:42`
- 现状与影响：首页 `Loading` 分支使用纯 `Box` 骨架屏，没有任何 `contentDescription` 或 `liveRegion`；TalkBack 用户进入首页加载阶段时听不到「加载中」提示，而其他页面使用带「加载中」描述的 `DelayedLoadingIndicator`。
- 优化建议：给 `HomeSkeletonPlaceholder` 根节点添加 `Modifier.semantics { contentDescription = stringResource(R.string.components_loading) }`，或在加载分支挂载带 `liveRegion` 的隐藏描述，加载完成后移除。
- 技能依据：accessibility-audit Pass 2「Dynamic updates are announced」；aldefy accessibility.md Live Regions；WCAG 4.1.3。
- 状态：已修复（v0.9.6：首页骨架屏加载语义与 liveRegion）

## [A11Y-38] 系统字体 2.0× 与应用最大 1.3× 叠加无上限，dp 布局固定
- 优先级：P1
- 类别：字体缩放
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:97`、`:99`、`:102`；`app/src/main/java/com/liyifan/oneframe/domain/AppSettings.kt:61`、`:64`、`:65`、`:86`
- 现状与影响：`Density(fontScale = baseDensity.fontScale * effectiveFontScale)` 把系统字体倍率与应用倍率直接相乘（UI 四档最大 1.3×，clamp 兜底 0.8–1.4）；系统 2.0× + 应用最大档 1.3× 实际达到 2.6×（兜底 1.4 时为 2.8×）；只放大 sp 文本而 dp 布局不变，固定高度组件（按钮、顶栏、卡片）会裁切/溢出。WCAG 1.4.4 要求的 200% 文本可读性在极端组合下无法保证。
- 优化建议：给叠加后的总字体倍率设置上限（如 `coerceAtMost(2.0f)`），或让应用倍率在系统倍率较高时自动收窄；增加系统 2.0× + 应用 1.4× 的大字号截图/UI 回归覆盖核心页面。
- 技能依据：accessibility-audit Pass 1「Text resized to 200% and reflow without loss of content」；impeccable audit.native.md「Text scaling: fixed point sizes / layouts that clip or overlap at large sizes」；WCAG 1.4.4。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-39] AppPrimaryButton 与 AppSecondaryButton 固定 height(48dp) 大字号裁切文字
- 优先级：P1
- 类别：字体缩放/布局
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppButtons.kt:74`、`:138`
- 现状与影响：两个主按钮统一 `.height(height)`（默认 48dp）而非 `heightIn(min = ...)`。`labelLarge` 14sp 在 2.6× 下约 39sp，行高约 50dp，超出 48dp 容器，文字上下被裁切。
- 优化建议：改为 `heightIn(min = height)` 并允许随内容增长（或用 `defaultMinSize(minHeight = height)`），同时保持整行可点与居中对齐；补大字号 UI 测试断言按钮内文字完整显示。
- 技能依据：accessibility-audit Pass 1 字体缩放；impeccable audit.native.md「Text scaling」；WCAG 1.4.4。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-40] AppTopBar 标题/副标题单行省略，大字号截断
- 合并记录：已合并去重重复条目 RT-11
- 优先级：P2
- 类别：字体缩放/文本截断
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppTopBar.kt:70`、`:79`
- 现状与影响：顶栏标题 `titleLarge(20sp)` 与副标题 `bodySmall(12sp)` 都 `maxLines = 1`，TopAppBar 高度固定；大字号下标题被省略号截断，页面名称不可完整读出（TalkBack 虽读全文，但视觉/放大镜用户丢失信息）。
- 优化建议：大字号或窄屏下允许标题换行（`maxLines = 2`）并使用自定义顶栏高度，或按字体缩放自动缩小行数/提供长按查看完整标题。
- 技能依据：accessibility-audit Pass 1「reflow without loss of content」；WCAG 1.4.4、1.4.10。
- 状态：已修复（v0.9.7：AppTopBar 大字号标题/副标题允许两行并按行高扩高）

## [A11Y-41] ChoiceChip maxLines=1 省略，大字号选项文字被截断
- 优先级：P2
- 类别：字体缩放/文本截断
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/ChoiceChip.kt:65`
- 现状与影响：所有 ChoiceChip 文本固定单行 + `TextOverflow.Ellipsis`；在「较大/超大」字体或系统 2.0× 下，字体档位、方向、预设等选项标签会被截断（如「跟随系统」变「跟…」），用户无法确认选项。
- 优化建议：允许 `maxLines = 2` 或大字号下自动换行/增高芯片；为芯片设置自适应高度与 `TextAlign.Center`，并补大字号 UI 测试。
- 技能依据：accessibility-audit Pass 1；impeccable audit.native.md「layouts that clip or overlap at large sizes」；WCAG 1.4.4。
- 状态：已修复（v0.9.6：ChoiceChip 允许两行不截断）

## [A11Y-43] SettingsResetSection 与 HiddenMediaRow 固定 height(48dp) 按钮大字号裁切
- 合并记录：已合并去重重复条目 UX-80
- 优先级：P2
- 类别：字体缩放/布局
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsResetSection.kt:136`；`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:215`
- 现状与影响：重置设置按钮与隐藏页「取消隐藏」TextButton 使用固定 `.height(48.dp)`，大字号下 `labelLarge` 文本超出 48dp 被裁切。
- 优化建议：改为 `heightIn(min = 48.dp)`；对 HiddenMediaRow 同时去掉 `height` 固定约束并保留 `semantics contentDescription`（已含标题，继续保持）。
- 技能依据：accessibility-audit Pass 1；WCAG 1.4.4。
- 状态：已修复（v0.9.7：设置重置与隐藏页按钮改 min 高度防大字号裁切）

## [A11Y-44] Widget 文本 maxLines=1 与固定 sp，大字号下信息截断
- 优先级：P2
- 类别：字体缩放/Widget
- 证据：`app/src/main/res/layout/widget_continue_watching.xml:30`、`:33`、`:42`、`:45`、`:83`、`:86`
- 现状与影响：桌面 Widget 标题/副标题/更新时间都是 `maxLines="1"` + 省略号，固定 15sp/12sp；系统字体放到 2.0× 时标题、进度副标题、更新时间被大幅截断，TalkBack 依赖的根 `contentDescription` 与可见文本不一致（根节点仍读完整文本，但弱视用户看不清）。
- 优化建议：Widget 内关键文本允许 `maxLines="2"` 或根据系统 fontScale 动态降低固定行数并保证进度摘要可见；保留根节点动态 `contentDescription` 作为读屏兜底。
- 技能依据：accessibility-audit Pass 1；mobile-app-ux-auditor「dynamic type/font scaling」；WCAG 1.4.4。
- 状态：已修复（v0.9.33 复核：widget_continue_watching.xml:32,43,83 标题/副标题/更新时间 maxLines=2，字号 14/12/12sp）

## [A11Y-45] 字体缩放测试仅覆盖 1.5×/2.0× 应用倍率与 2 个页面
- 优先级：P3
- 类别：字体缩放验证
- 证据：`app/src/androidTest/java/com/liyifan/oneframe/ui/hidden/HiddenMediaFontScaleTest.kt:51`、`:84`；`app/src/androidTest/java/com/liyifan/oneframe/ui/settings/SettingsScreenTest.kt:126`、`:154`；`app/src/androidTest/java/com/liyifan/oneframe/ui/theme/ThemeAuditScreenshotTest.kt`
- 现状与影响：现有大字号测试只在应用内 `fontScale = 1.5/2.0` 下验证隐藏页和设置主题页；未覆盖系统 2.0× × 应用 1.4× 组合，也未覆盖首页 Hero、目录卡片、播放器控制层、标签/重命名弹窗等固定高度区域。
- 优化建议：扩展字体缩放测试矩阵（1.0/1.4/2.0/叠加 2.8），断言关键文本可见、按钮不裁切；把截图对比纳入 `ThemeAuditScreenshotTest` 覆盖九套主题 × 大字号。
- 技能依据：accessibility-audit Phase 2/4「verification」；mobile-app-ux-auditor「Adaptive verification covers a large-text phone」；WCAG 1.4.4。
- 状态：已修复（v0.9.9：新增大字号组件渲染测试并扩展倍率覆盖）

## [A11Y-51] 浅色主题 PlaybackProgressBar 白色填充在亮缩略图上不可见
- 优先级：P1
- 类别：非文本对比度/颜色编码
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaBadges.kt:58`、`:64`、`:65`
- 现状与影响：`PlaybackProgressBar` 在浅色主题用纯白填充 + 半透明白轨道，直接叠在任意缩略图上；遇到亮色/白色封面时进度条与背景融为一体，用户无法判断续播进度，且仅靠颜色/位置表达进度。
- 优化建议：浅色主题也使用深色底轨 + 高对比强调色（如 accent 或黑底白填充），或给进度条加 1dp 深色描边/阴影；同时补语义进度值（见 A11Y-54）。
- 技能依据：accessibility-audit Pass 1「Icons, indicators at least 3:1」「No information carried by color alone」；WCAG 1.4.11、1.4.1。
- 复核修订（R1F/R3）：九套主题在纯白缩略图上全部 <3:1（深色 accent 填充同样失败；轨道 White 24% 叠白 1.34:1）；修复需覆盖 appColors.accent 分支。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-52] Widget 进度条轨道对比度仅 1.22:1 / 1.27:1
- 优先级：P1
- 类别：非文本对比度
- 证据：`app/src/main/res/values/widget_colors.xml:8`、`app/src/main/res/values-night/widget_colors.xml:8`
- 现状与影响：进度条轨道 `#E4E4E7` 对浅色背景 `#FAFAFA` 对比度 1.22:1，深色 `#27272A` 对 `#111113` 对比度 1.27:1，均远低于 3:1，进度条未完成部分在桌面挂件上几乎看不出边界。
- 优化建议：加深/提亮 `widget_progress_track` 至对背景 ≥3:1（如浅色 `#71717A`、深色 `#52525B` 以上），或给进度条加可见描边。
- 技能依据：accessibility-audit Pass 1「UI components 3:1」；WCAG 1.4.11。
- 验收：AccessibilityGateTest 或 Compose 语义断言通过 + 模拟器 TalkBack 检查记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [A11Y-54] 进度条无语义进度值，FavoriteCard 仅以颜色条表达续播进度
- 优先级：P2
- 类别：状态播报/非颜色编码
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaBadges.kt:60`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:213`、`:239`
- 现状与影响：`PlaybackProgressBar` 只是两个 `Box`，没有 `progressBarRangeInfo` 或 `contentDescription`。收藏卡（FavoriteCard）只显示进度条、没有进度文字，TalkBack 用户完全无法获知该媒体播放到多少；其余卡片虽有文字进度，进度条本身也不被读屏识别为进度控件。
- 优化建议：为 `PlaybackProgressBar` 添加 `Modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) }` 并在 FavoriteCard 中补可见+可读的进度文本（如「已看 12:34 / 45:00」）。
- 技能依据：accessibility-audit Pass 2「Dynamic updates announced / native state」；mobile-app-ux-auditor「screen-reader labels」；WCAG 1.4.1、4.1.2。
- 状态：已修复（v0.9.33 复核：MediaBadges.kt:79 PlaybackProgressBar 暴露 progressBarRangeInfo；WatchStatusBadge（MediaStatusIndicators.kt:77-118）显示可见进度文本）

## [A11Y-55] AppIcons 无 autoMirror，RTL 下返回箭头与 ChevronRight 未镜像
- 合并记录：已合并去重重复条目 FT-106
- 优先级：P2
- 类别：RTL
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/AppIcons.kt:20`、`:26`、`:91`；`app/src/main/java/com/liyifan/oneframe/ui/components/AppTopBar.kt:98`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:257`、`:282`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:383`
- 现状与影响：自定义 Lucide `ImageVector` 未设置 `autoMirror = true`；部分位置手动 `scaleX` 镜像了 ChevronRight（BreadcrumbBar/列表/设置行），但 AppTopBar 返回箭头、播放器返回箭头、PlayerSettingsSheet 的 ChevronRight 未镜像。RTL 语言下箭头仍指向 LTR 方向，违反方向一致的视觉语义。
- 优化建议：可镜像图标（ArrowBack、ChevronRight、SkipNext/SkipPrevious 视规范）在 `AppIcons` 中提供 `AutoMirrored` 版本或统一 `Modifier.rtlMirror()`；在 RTL 下做截图回归测试。
- 技能依据：mobile-app-ux-auditor「adaptive layout / RTL」；WCAG 1.3.4 方向性；impeccable audit.native.md 平台一致性。
- 状态：已修复（v0.9.2）

## [A11Y-56] 页面转场方向不随 RTL 镜像
- 优先级：P3
- 类别：RTL
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:148`、`:150`、`:158`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:303`、`:305`
- 现状与影响：`NavHost` 的 `slideInHorizontally { it / 12 }` 与 Settings `AnimatedContent` 的 `direction * width / 10` 写死为 LTR 方向，RTL 下前进仍从左/向右滑，与系统预期方向相反。
- 优化建议：转场动画读取 `LocalLayoutDirection`，RTL 时取反符号；动画缩放交给系统 animator_duration_scale 自动适配。
- 技能依据：WCAG 1.3.4；mobile-app-ux-auditor 平台适配。
- 复核修订（R3）：已删除原 A11Y-46 的减少动效统一封装建议（该条已判误报撤销）；Compose 自动适配系统 animator_duration_scale，转场方向读取 LocalLayoutDirection。
- 状态：已修复（v0.9.2）

## [A11Y-57] 视频字幕由 PlayerView.SubtitleView 绘制，读屏无法获取
- 优先级：P2
- 类别：字幕可访问性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:255`、`:261`、`:271`、`:275`
- 现状与影响：字幕通过 `PlayerView` 的 `SubtitleView` 设置 `CaptionStyleCompat`、字号与位置，由 Canvas 绘制，未向 Compose 语义树或无障碍节点暴露当前字幕文本；TalkBack 用户无法朗读字幕内容，低视力用户也不能让字幕参与应用内字体缩放（字号为固定分数）。
- 优化建议：把当前字幕文本镜像到 Composable 层并以 `liveRegion` / 可读取节点暴露（或接管 `SubtitleView` 输出到带语义的文本节点）；字幕字号同时参考系统/应用字体缩放。
- 技能依据：mobile-app-ux-auditor「Media has intentional playback…one caption presentation, screen-reader labels」；accessibility-audit Pass 2；WCAG 1.2.2、1.4.4。
- 状态：已修复（v0.9.7：监听 onCues 镜像字幕到 liveRegion 语义节点）

## [A11Y-58] 音频歌词当前行更新未用 liveRegion 播报
- 优先级：P2
- 类别：媒体可访问性/播报
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLyrics.kt:228`、`:245`、`:251`、`:263`
- 现状与影响：`AudioLyricsView` 随播放位置替换当前行与下一行文本，但没有 `liveRegion`（Polite），TalkBack 用户不会被告知歌词变化；歌词也没有区域标题/可访问名称，读屏无法主动定位。
- 优化建议：仅在用户正在阅读歌词区域或提供「歌词自动播报」开关时对当前行加 `liveRegion = Polite`（避免高频打断音乐播放），并给歌词容器加 `contentDescription`/`heading` 标识。
- 技能依据：aldefy accessibility.md Live Regions；mobile-app-ux-auditor「captions and spoken text」；WCAG 4.1.3。
- 状态：已修复（v0.9.6：歌词当前行更新加 liveRegion）

## [A11Y-59] 缓冲中指示器无 contentDescription/liveRegion
- 优先级：P2
- 类别：状态播报
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:332`、`:337`
- 现状与影响：视频控制层隐藏时的 `CircularProgressIndicator` 仅绘制转圈，无 `contentDescription` 或 liveRegion；TalkBack 用户遇到网络/本地加载卡顿时听不到「正在缓冲」状态，只能猜测画面冻结。
- 优化建议：给缓冲指示器添加 `semantics { contentDescription = stringResource(R.string.buffering) }` 并在 `isBuffering` 变化时通过 polite liveRegion 播报一次。
- 技能依据：accessibility-audit Pass 2「Dynamic updates announced」；aldefy accessibility.md Live Regions；WCAG 4.1.3。
- 状态：已修复（v0.9.6：缓冲指示器加 contentDescription/liveRegion）

## [A11Y-60] 媒体通知/锁屏元数据只有标题，缺艺术家与封面
- 合并记录：已合并去重重复条目 PL-45
- 优先级：P3
- 类别：媒体通知可访问性
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:279`、`:283`、`:284`；`app/src/main/java/com/liyifan/oneframe/playback/PlaybackService.kt:43`
- 现状与影响：`MediaMetadata` 只写入 `title`/`displayTitle`，未设置 artist（可填文件夹或「本地媒体」）与 artworkUri；系统媒体通知与锁屏只朗读一个标题，信息不完整，且没有媒体描述的上下文。
- 优化建议：在 `prepareAndPlay` 中补充 `setArtist`（如目录名/应用名）与封面 `setArtworkUri`（缩略图 URI），让通知与锁屏读屏信息完整；确认 Media3 默认通知按钮本地化资源覆盖中英文。
- 技能依据：mobile-app-ux-auditor「Media…screen-reader labels」；Material3 平台媒体通知实践；WCAG 1.1.1（等效替代）。
- 状态：已修复（v0.9.33 复核：PlaybackEngine.kt:745-750 MediaMetadata 写入 artist 与 artworkUri）

## [A11Y-63] 缺少 Compose 无障碍 UI 测试（触摸目标、角色、标签断言）
- 优先级：P2
- 类别：自动化测试
- 证据：`app/src/androidTest/java/com/liyifan/oneframe/ui/hidden/HiddenMediaFontScaleTest.kt:51`；`app/src/androidTest/java/com/liyifan/oneframe/ui/settings/SettingsScreenTest.kt:178`；`app/src/test/java/com/liyifan/oneframe/ui/importflow/ImportScreenSemanticsTest.kt:20`
- 现状与影响：现有测试只覆盖大字号可见性和少量 stateDescription 文案映射，没有使用 `assertTouchHeightIsAtLeast(48.dp)`、`assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, ...))`、`hasContentDescription`、`isHeading`、`selectableGroup` 等 Compose 无障碍断言，回归只能靠人工发现。
- 优化建议：在 `androidTest/ui/a11y/` 新增 Compose 无障碍断言套件：覆盖关键页面（首页、目录、设置、播放器控制层、弹层、对话框）的可访问名称、角色、选中态、最小触摸目标、标题语义；在 CI 可选跑截图+语义检查。
- 技能依据：aldefy accessibility.md Testing Semantics；accessibility-audit Phase 2/4；mobile-app-ux-auditor「VoiceOver/TalkBack, widget/UI tests」。
- 状态：已修复（v0.9.9：新增组件无障碍仪器测试覆盖角色/高度/语义）

## [A11Y-64] AlertDialog 标题与正文同时设置 liveRegion 可能重复播报
- 优先级：P3
- 类别：重复播报
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:659`、`:671`；`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:114`、`:125`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerNotificationPermission.kt:180`、`:189`；`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:327`、`:445`
- 现状与影响：`AlertDialog` 打开时系统已播报弹窗与标题，上述弹窗又对标题和正文分别加 `liveRegion = Polite`，TalkBack 可能重复播报标题/正文；多个 liveRegion 并发时还可能打断。
- 优化建议：弹窗内容本身依靠 Dialog 语义播报即可，移除静态标题的 liveRegion，只在异步结果/错误文案变化时保留单一 liveRegion。
- 技能依据：accessibility-audit Pass 2 避免重复 announcements；aldefy accessibility.md Live Regions；WCAG 4.1.3。
- 状态：已修复（v0.9.7：对话框标题移除重复 liveRegion）

## [A11Y-65] Widget 播放/暂停按钮描述不含媒体名称
- 优先级：P3
- 类别：Widget 可访问名称
- 证据：`app/src/main/res/layout/widget_continue_watching.xml:55`；`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:335`
- 现状与影响：Widget 根节点有动态「继续观看：标题，进度」描述，但内部播放/暂停 `ImageButton` 的 `contentDescription` 仅为「播放/暂停」，TalkBack 顺序聚焦到该按钮时不知道它控制的是哪条媒体。
- 优化建议：按钮描述拼接媒体标题（如「播放：{title}」「暂停：{title}」），或让按钮与根节点描述关联；同时保持 48dp 热区（已通过）。
- 技能依据：aldefy accessibility.md contentDescription「Specific, not generic」；WCAG 2.4.4、4.1.2。
- 状态：已修复（v0.9.8：挂件播放/暂停按钮描述含媒体标题）

## [A11Y-66] 媒体卡内嵌可点标签芯片与整卡 combinedClickable 嵌套
- 优先级：P2
- 类别：嵌套交互/焦点顺序
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:160`、`:239`、`:357`、`:425`；`app/src/main/java/com/liyifan/oneframe/ui/components/MediaStatusIndicators.kt:130`
- 现状与影响：`MediaGridTile` 与 `MediaListRow` 整卡使用 `combinedClickable`（点击播放/长按多选），卡片内部又嵌入可点 `MediaTagChips` 与收藏 `IconButton`。读屏焦点顺序在「卡片播放」与「标签编辑」之间嵌套，TalkBack 双击/长按手势可能触发错误层级；视觉上小标签芯片也与整卡点击热区重叠。
- 优化建议：把标签编辑入口移出整卡可点区域（放入卡片外独立 48dp 操作，或放到长按菜单/详情），或在语义树将卡片可点节点与内部标签节点清楚分层（卡片 `mergeDescendants = false` + 独立语义节点），避免嵌套点击热区重叠。
- 技能依据：accessibility-audit Pass 2/3「Custom widgets / focus order」；mobile-app-ux-auditor「target size / screen-reader labels」；WCAG 2.4.3、4.1.2。

---

### 检查通过项

- 本轮修复核验通过：`SettingLabel` 与 `SwitchRow` 信息按钮使用 `AppComponentTokens.IconButtonSize`（48dp）且 `focusCornerRadius = 24dp`，描述经 `components_show_details_format` / `components_hide_details_format` 拼接标题唯一化（`SettingsComponents.kt:525-557`、`:787-855`；`ComponentTokens.kt:23`）。
- 本轮修复核验通过：`SwitchRow` 整行 `toggleable(role = Role.Switch)`，内部 `Switch(onCheckedChange = null)` 不再生成第二个可切换节点（`SettingsComponents.kt:796-814`、`:851-856`）。
- 本轮修复核验通过：`SearchInput` 与 `NetworkMediaDialog` 输入框已有 `semantics { contentDescription = fieldDescription }`（`SearchScreen.kt:438`；`NetworkMediaDialog.kt:154`）；其余输入框缺标签已另列 A11Y-21 至 A11Y-26。
- `PlayerSeekBar`：48dp 触控高度、`contentDescription`、`stateDescription`、`progressBarRangeInfo`、4 个 TalkBack 自定义动作（±10 秒/首尾）、D-pad 左右键 10 秒跳转、RTL 镜像，且有 `PlayerSeekBarRtlTest`/`PlayerSeekBarTest` 覆盖（`PlayerSeekBar.kt:78`、`:171-246`）。
- 手势层在触摸探索（TalkBack）开启时自动禁用（`PlayerScreenLayout.kt:308`），避免与读屏手势冲突。
- 锁定浮层：全屏捕获层可聚焦、方向/确认键唤出解锁浮层、TalkBack 下常显并自动聚焦解锁按钮，锁定入口 48dp、解锁按钮 56dp（`PlayerLockOverlay.kt:92-230`）。
- 播放终态/错误遮罩：`paneTitle` + 自动聚焦主按钮 + `WindowInsets.safeDrawing` + 可滚动；主/次按钮 48dp（`PlayerStateViews.kt:62-72`、`:150-230`）。
- `AppStatusMessage` 使用「图标 + 文字 + 颜色」双重编码与 polite liveRegion；错误/警告不只靠颜色（`AppStatusMessage.kt`）。
- `WatchStatusBadge` 文本+图标+颜色；主题选中卡有 Check 图标与 2dp 边框；导入选中/文件夹选中均有 checkbox 形状编码；选中态不以颜色为唯一编码。
- 表单/标签：`FolderTagDialog` 标签行使用 `triStateToggleable` + `Role.Checkbox` + 52dp 行高（`FolderTagDialog.kt:332-338`）；`ImportComponents` 文件夹勾选区 48dp + `toggleable(role = Role.Checkbox)` + `stateDescription`（`ImportComponents.kt:400-415`）；标签合并弹窗目标单选组带 `selectableGroup()`（`TagsScreen.kt:460`）；历史筛选/收藏筛选/字体/应用图标/字幕位置/字幕颜色/播放器方向均有 `selectableGroup()`。
- 触控目标已达标项：播放器主控制按钮 48dp/52dp/72dp、播放器锁定与解锁按钮 48/56dp、Widget 播放键 48dp、设置入口行 52dp、分类行 56dp、目录行 52dp、历史行 48dp 图标按钮、收藏/搜索行 48dp 图标按钮、弹窗按钮（本轮新增各处）48dp。
- 字体资源化完整：`values` 与 `values-en` 各 1232 个 string key 完全一致，无缺漏；UI 代码未发现硬编码中文文案（仅 `DesignSystemPreviews.kt` 样本与少量纯逻辑标签）。
- 九套主题配色门禁通过：正文/次要/三级/强调/警告/错误/容器文字 ≥4.5:1，主文字 ≥7:1，图形色/开关边界/功能图标/控件边框 ≥3:1，并有色弱模拟与无蓝色相约束（`PaletteContrastTest.kt`）。
- 系统高对比度文字模式接入 `withHighContrast`（`Theme.kt:83`，`Color.kt:204-217`），当前仅发现动态刷新问题（DS-17）。
- 骨架屏为静态占位，无无限 shimmer 动画（`SkeletonPlaceholder.kt`），天然符合减少动效的一部分要求；但加载态缺语义已列 A11Y-36。
- Widget：`widget_root` 动态 `contentDescription` 包含标题与进度摘要，播放键 48dp，浅/深配色资源化并随系统深色切换（`ContinueWatchingWidgetProvider.kt:283-336`；`widget_continue_watching.xml:50-55`）。
- 屏幕录制通知：渠道名/标题/正文/停止操作文案均资源化，`setOnlyAlertOnce`、低优先级、不可取消前台通知；媒体会话使用 Media3 `DefaultMediaNotificationProvider` 系统控件并设置小图标（`ScreenRecordingNotifications.kt:87-122`；`PlaybackService.kt:43-54`）。
- 通知权限引导弹窗：资源化文案、48dp 按钮、`stateDescription`、polite liveRegion、可选放弃不阻塞播放（`PlayerNotificationPermission.kt:168-213`）。
- 双语文案值、`localeConfig` 声明、`supportsRtl="true"`、`leanback`/`touchscreen` 非必需特性声明正确（`AndroidManifest.xml`）；PlayerSeekBar/BreadcrumbBar 的 RTL 交互有测试覆盖（`BreadcrumbBarRtlTest.kt`、`PlayerSeekBarRtlTest.kt`）。
- `AccessibilityGateTest` 已守护：每个 `Icon` 声明 `contentDescription`、图标按钮具备可访问名称、禁止 Material 图标库并统一 Lucide `AppIcons`（`AccessibilityGateTest.kt:89-138`）。
- `PlayerTopBarOverlay` 顶栏、`PlayerHudPill`（polite liveRegion）、`LongPressSpeedBanner`（polite liveRegion）、`PlayerStateViews` 按钮、`AppPrimaryButton` 加载态（`stateDescription + liveRegion`）均已带语义。
- 本轮静态扫描中报告的 Icon contentDescription/IconButton tooltip 信号（如 `HomeComponents.kt`、`FolderControls.kt` 等大量命中）经逐一核验均为 `contentDescription = null` 装饰图标或已有可见文本/语义名称，或已由 `AccessibilityGateTest` 校验，属扫描器启发式误报，不计为缺陷。

---

<a id="domain-06-copy-ux"></a>

# 06 UX 流程与文案审计清单（一格 OneFrame Player）

> 审计日期：2026-12-17 ｜ 只读审计，未修改任何源码/配置 ｜ 覆盖：首次启动与权限、导入、首页、目录浏览、搜索、播放、续播、切集、后台/画中画、收藏、历史、标签、隐藏、网络媒体、备份/恢复、自动更新、Widget、快捷方式、深链、设置/关于 ｜ 依据：mobile-app-ux-auditor、ux-review、happy-path-audit、unhappy-paths、flow-test、ux-writing（含 references）。
- 状态：已修复（v0.9.8：媒体卡标签与收藏星标移出嵌套点击）

## [UX-01] 「长按临时倍速」设置项对实际播放无效
- 优先级：P1
- 类别：操作逻辑 / 承诺与行为一致
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:116`、`app/src/main/java/com/liyifan/oneframe/domain/PlaybackSpeedPolicy.kt:43`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:678`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:712`
- 现状与影响：设置页「长按倍速」可选 1.5x/2x/3x 并写入 `settings.longPressSpeed`，但播放页长按固定调用 `PlaybackSpeedPolicy.effectiveSpeed`（恒为常量 2x），提示条也固定显示 2x。用户选择 1.5x/3x 后毫无变化，属于可感知的功能失效与信任损失。
- 优化建议：将 `settings.longPressSpeed` 传入 `PlayerGestureHost` 与 `LongPressSpeedBanner`，长按起止与恢复提示均按该值计算；补一条覆盖 1.5x/3x 的仪器或单测。
- 技能依据：ux-review（Copy / 承诺与行为一致）、mobile-app-ux-auditor（任务成功与信任）
- 验收：模拟器流程验收记录 + 相关逻辑/字符串单测通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [UX-02] 多选「标记为未观看」无确认、无撤销即清空进度并移出历史
- 合并记录：已合并去重重复条目 FT-22
- 优先级：P0
- 类别：危险操作 / 数据丢失
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:623-635`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:474`
- 现状与影响：多选操作栏的 Replay 图标「标记为未观看」点按即批量重置播放进度并把条目移出播放历史，无二次确认、无撤销（同页「移除」有确认 + 撤销）。用户误触不可恢复。
- 优化建议：二选一——(a) 加入 Snackbar「撤销」（记录被重置条目的原 position/lastPlayedAt 快照）；(b) 弹确认框说明「将清零 N 项进度并移出播放历史」，按钮写「标记为未观看」。
- 技能依据：unhappy-paths（危险操作与恢复）、ux-review（确认框后果）
- 验收：模拟器流程验收记录 + 相关逻辑/字符串单测通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [UX-03] 媒体库备份导入直接覆盖现有进度/收藏/标签，无确认
- 合并记录：已合并去重重复条目 FT-69（媒体库分支）；设置备份分支见 R2B-01（原 UX-04）
- 优先级：P0
- 类别：危险操作 / 数据丢失
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:185-231`
- 现状与影响：选择文件后立即 `importLibraryBackup` 写库，成功才弹 Snackbar。用户无法预估会覆盖多少现有进度/收藏，也无法取消；与「恢复默认设置」有确认的体验不一致。
- 优化建议：解码成功后先弹确认框：展示「将覆盖 X 条现有记录、跳过 Y 条，不可撤销」及备份摘要（条目数/是否含标签），确认后再写库；或写库前保留快照支持一次性撤销。
- 技能依据：unhappy-paths（破坏性操作）、ux-writing（Cautious 语气）
- 复核修订（R3）：合并记录中的设置备份分支已单列为 R2B-01（原 UX-04 设置分支）；本条只管媒体库备份。
- 验收：模拟器流程验收记录 + 相关逻辑/字符串单测通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [UX-06] 进入多选只能靠长按，界面无任何可见提示
- 合并记录：已合并去重重复条目 TV-16
- 优先级：P1
- 类别：可发现性 / 隐藏功能
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:144-165`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:340-362`
- 现状与影响：批量收藏、标记、隐藏、移除、打标签、改标题全部依赖长按进入多选；屏幕无「选择」按钮或首次提示，仅 TalkBack 的 `onLongClickLabel` 提到「进入多选」。普通用户基本发现不了。
- 优化建议：顶栏增加「选择」文本/勾选图标入口；首次进入目录页显示一次轻量提示（可关闭）；或在排序/视图切换旁提供多选入口。
- 技能依据：mobile-app-ux-auditor（隐藏主要入口）、ux-review（发现性）
- 验收：模拟器流程验收记录 + 相关逻辑/字符串单测通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [UX-07] 修改单个媒体显示标题路径过长（长按→多选→铅笔）
- 优先级：P2
- 类别：操作逻辑 / 流程成本
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:581-595`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:160-165`
- 现状与影响：用户重命名一条媒体需先长按进入多选，再点铅笔图标；没有单条菜单，且多选态才出现。happy-path 成本至少 3 次点按 + 长按，且与「无法发现多选」叠加。
- 优化建议：将「编辑标题」放入单条媒体长按菜单或收藏/目录条目的更多菜单；保留多选入口作为批量扩充。
- 技能依据：happy-path-audit（移除步骤/缩短路径）、ux-review（Flow cost）
- 状态：已修复（v0.9.7：目录媒体卡/行非多选长按菜单提供重命名标签等操作）

## [UX-10] 仅离线模式文案承诺「不发起任何网络请求」，网络媒体仍会联网
- 合并记录：已合并去重重复条目 FT-61, PL-16
- 优先级：P1
- 类别：文案 / 承诺与行为一致 / 隐私信任
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:700-705`、`app/src/main/res/values/strings_settings.xml:133`、`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:104-119`
- 现状与影响：开关副标题与更新状态写「不发起任何网络请求」，但 `offlineMode` 只传给 `UpdateManager`，首页「播放网络媒体」仍会发起 HTTPS 请求且无提示。用户在飞机/省流量场景会意外联网。
- 优化建议：要么在离线模式下禁用网络媒体入口并解释原因；要么把文案改为「仅停止更新检查与下载，本地媒体播放不联网；网络媒体播放由你主动发起」。
- 技能依据：ux-writing（Clear / 承诺一致）、mobile-app-ux-auditor（Trust）
- 验收：模拟器流程验收记录 + 相关逻辑/字符串单测通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [UX-11] 设置分类入口只有标题，不显示当前值摘要
- 合并记录：已合并去重重复条目 FT-78
- 优先级：P2
- 类别：可发现性 / 认知成本
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:343-409`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:795-845`
- 现状与影响：9 个分类（外观/播放/手势/字幕/屏幕与后台/媒体库/高级/更新/关于与数据）点进去才发现内容；查找「自动播放下一集」「离线模式」「字幕颜色」必须逐个打开，认知成本高（希克定律/信息气味）。
- 优化建议：每个分类行右侧加一句当前摘要（如「宣纸朱砂 · 标准」「自动下一集 开」「离线 关」），并给关键设置提供一行直达入口。
- 技能依据：mobile-app-ux-auditor（Information architecture）、ux-review（认知成本）
- 状态：已修复（v0.9.6：设置分类行显示当前值摘要）

## [UX-12] 设置项说明默认折叠在「i」图标后，削弱理解
- 合并记录：已合并去重重复条目 SLOP-13
- 优先级：P2
- 类别：可发现性 / 文案可读性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:543-573`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:860-895`
- 现状与影响：`SettingLabel`/`SwitchRow` 的副标题默认隐藏，只留一个无文字说明的 i 图标；对高风险开关（后台播放、离线模式、常驻标题）用户看不到后果说明，容易误以为无说明或误触。
- 优化建议：核心开关副标题默认展示 1–2 行；仅低频技术项折叠；或折叠时在标题下方给简短关键词而非纯图标。
- 技能依据：ux-writing（Hide instructions 反模式）、mobile-app-ux-auditor（clarity）
- 状态：已修复（v0.9.6：设置项说明改为常显文本）

## [UX-13] 倍速生效范围只能从播放器倍速弹层进入，设置页无入口
- 优先级：P2
- 类别：可发现性 / 信息架构
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:456-485`、`app/src/main/java/com/liyifan/oneframe/ui/player/SpeedSheets.kt:112-139`
- 现状与影响：设置页「播放」仅剩方向、自动下一集、常驻标题三项；「倍速生效范围」设置只在播放页倍速弹层里。用户按直觉去设置找「倍速」会找不到；设置页还保留未见的 `settings_speed_scope_*` 资源造成维护误判。
- 优化建议：在设置「播放」页补回「倍速生效范围」只读/可选项（与弹层读写同一数据），或在该分类行副标题注明「在播放页倍速弹层中修改」。
- 技能依据：ux-review（信息架构）、mobile-app-ux-auditor（discoverability）
- 状态：已修复（v0.9.6：设置播放页补倍速生效范围入口）

## [UX-14] 亮度调节入口被移出底部工具行，只剩设置弹层与手势
- 优先级：P2
- 类别：可发现性 / 手势隐藏
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:461-595`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:122-128`
- 现状与影响：底部只留音量、倍速、锁定；亮度需打开右上「设置 → 亮度」或在左侧半屏上下滑。新用户不知道左半屏手势时，很难找到亮度。
- 优化建议：首次进入播放页给出一次性手势提示（单击/双击/左右滑/左半亮度/右半音量），或在设置弹层亮度行标注「或在画面左侧上下滑」。
- 技能依据：mobile-app-ux-auditor（可发现性与手势）、ux-writing（onboarding）
- 状态：已修复（v0.9.6：补充亮度使用提示）

## [UX-15] 播放页手势无任何可发现提示
- 优先级：P2
- 类别：可发现性 / 手势隐藏
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:70-215`、`app/src/main/java/com/liyifan/oneframe/ui/settings/PlayerGestureSettingsSection.kt`
- 现状与影响：双击快进、横滑进度、左半屏调亮度、右半屏调音量、长按倍速均无视觉提示；设置里的手势说明又被默认折叠。用户很可能只会用播放按钮与进度条。
- 优化建议：首次播放视频时显示可关闭的 3 秒手势提示条；在播放器设置弹层为手势项增加轻量「手势」标识。
- 技能依据：mobile-app-ux-auditor（onboarding、discoverability）
- 状态：已修复（v0.9.6：补充首次手势可发现提示）

## [UX-16] 文件夹「归入父级 / 按子文件夹展开」无确认、无撤销
- 合并记录：已合并去重重复条目 FT-18
- 优先级：P2
- 类别：危险操作 / 可逆性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:167-216`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:465-495`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:550`
- 现状与影响：点击后立即重组导入文件夹结构，仅弹一条 Snackbar 结果（如「已合并 3 个文件夹、120 个媒体到…」），无确认也无撤销；误触后需重新导入才能恢复原状。
- 优化建议：对这两个整理操作增加 Snackbar「撤销」或确认弹窗（说明将影响哪些文件夹与媒体），并解释与路径继承的关系。
- 技能依据：unhappy-paths（破坏性操作）、ux-review（确认框后果）
- 状态：已修复（v0.9.6：展开/合并文件夹增加确认弹窗）

## [UX-17] 同一整理操作出现两个名称：「合并到「X」」与「归入父级文件夹」
- 优先级：P2
- 类别：术语一致性 / 可发现性
- 证据：`app/src/main/res/values/strings_home.xml:83`、`app/src/main/res/values/strings_home.xml:85`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:504`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:550`
- 现状与影响：分组标题右侧按钮叫「合并到「父目录」」，单个文件夹菜单叫「归入父级文件夹」，英文分别为 Merge into / Move into parent folder。用户难以确认是否同一动作。
- 优化建议：统一为一个动词短语（如「合并到「父目录名」」/「Merge into “parent”」），菜单项与分组按钮相同。
- 技能依据：ux-writing（一词一义）、ux-review（Consistent naming）
- 状态：已修复（v0.9.6：统一合并文件夹文案）

## [UX-18] 通知权限「暂不」后没有再次开启的入口
- 合并记录：已合并去重重复条目 FT-105, PL-41
- 优先级：P2
- 类别：边界状态 / 权限
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerNotificationPermission.kt:104-142`
- 现状与影响：首次进入播放页弹一次说明，之后无论「暂不」还是拒绝，`markPrompted()` 写入后永不再提示；设置页没有「播放通知」开关或说明，用户以后想用锁屏控制只能去系统设置找应用权限。
- 优化建议：在设置「后台播放」副标题下增加「通知权限：未开启 · 去开启」状态行；说明权限用途并跳转应用通知设置。
- 技能依据：unhappy-paths（Permission denied 的恢复路径）、mobile-app-ux-auditor
- 状态：已修复（v0.9.6：设置页新增通知权限状态与系统设置入口）

## [UX-19] 通知权限说明在首次进入播放页就弹出，早于后台播放意图
- 优先级：P2
- 类别：首次启动 / 权限时机
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:252`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerNotificationPermission.kt:121-143`
- 现状与影响：只要打开任意视频/音频播放页就弹「开启播放通知」，用户当前只是前台观看，媒体尚未播放。打断第一次播放体验，转化也低。
- 优化建议：推迟到首次切后台/息屏播放、或首次开启「后台播放」设置时再请求；文案按触发时机说明收益。
- 技能依据：mobile-app-ux-auditor（value-timed permission）、ux-writing（Permission errors）
- 状态：已修复（v0.9.33 复核：PlayerNotificationPermission.kt:176-184 仅在 playbackStarted 且首选项加载完成后展示说明，PlayerNotificationPermissionTest 覆盖）

## [UX-20] 首页「最近播放」标题行「清空」与「查看全部」同权重并列
- 优先级：P2
- 类别：危险操作 / 视觉层级
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:86-111`
- 现状与影响：两个文本按钮字号、颜色完全一致紧邻排列，破坏性「清空」易被误点（虽然后续有确认框）。
- 优化建议：将「清空」移入历史页或更多菜单，使用错误色或更弱化样式并保持与「查看全部」间距。
- 技能依据：ux-review（destructive affordance）、mobile-app-ux-auditor（Visual hierarchy）
- 状态：已修复（v0.9.6：清空最近播放改为错误色弱化与查看全部分层）

## [UX-21] 移除导入文件夹确认文案未说明收藏/标签/隐藏会一并受影响
- 优先级：P2
- 类别：危险操作 / 后果说明
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:125-131`、`app/src/main/res/values/strings_home.xml:48`
- 现状与影响：弹窗只说移除文件夹及其 N 个媒体条目与播放进度；实际上媒体的收藏、标签关联、隐藏状态也会随条目删除。用户无法评估全部损失。
- 优化建议：补充「该文件夹内媒体的收藏、标签关联与隐藏记录也会移除；原文件不会被删除」，并让确认按钮写明「移除 N 项」。
- 技能依据：ux-writing（Confirmations 后果清晰）、unhappy-paths
- 状态：已修复（v0.9.6：移除导入文件夹确认补齐收藏/标签/隐藏影响说明）

## [UX-22] 导入成功后无「打开/查看」动作
- 优先级：P2
- 类别：反馈 / 下一步
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:279-286`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:82-87`
- 现状与影响：导入完成直接回首页并弹 Snackbar 汇总，无「打开文件夹」按钮；用户仍需自己在首页找到刚导入的文件夹（多文件夹时困难）。
- 优化建议：Snackbar 增加「打开」动作，直达最新导入文件夹；或导入完成后直接进入单文件夹（仅导入 1 个时）。
- 技能依据：happy-path-audit（Remove steps）、ux-writing（空态/成功反馈的下一步）
- 状态：已修复（v0.9.7：导入完成首页 Snackbar 提供打开文件夹动作）

## [UX-23] 根目录为空时页面无任何下一步动作
- 优先级：P2
- 类别：空态 / 死路
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:528-548`
- 现状与影响：进入一个已导入但无媒体的根目录，空态只写「这个文件夹中没有可播放的视频或音频」，`action` 为 null（仅非根路径显示「返回上一级」）。用户只能返回；无法从空态重新扫描或移除该文件夹。
- 优化建议：根空态提供「重新扫描」或「返回媒体库」按钮，并提示文件可能被移走。
- 技能依据：unhappy-paths（Empty 状态需要下一步动作）
- 状态：已修复（v0.9.6：根空目录提供返回媒体库动作）

## [UX-24] 递归搜索无结果时建议「关闭包含子文件夹缩小范围」，逻辑相反
- 优先级：P1
- 类别：文案 / 错误恢复
- 证据：`app/src/main/res/values/strings_folder.xml:83`、`app/src/main/res/values-en/strings_folder.xml:83`
- 现状与影响：已递归搜索全部子文件夹仍无结果时，文案建议关闭递归来缩小范围——缩小范围不可能找到结果，误导用户；同段还堆叠了 4 个排查项。
- 优化建议：改为「可检查标签/观看/类型/收藏筛选，或清除搜索返回目录」；去掉关闭递归的建议；长文案拆成主次按钮。
- 技能依据：ux-writing（Clear / 可执行建议）、unhappy-paths（恢复路径）
- 验收：模拟器流程验收记录 + 相关逻辑/字符串单测通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [UX-25] 目录筛选行出现两个同名「全部」芯片
- 优先级：P2
- 类别：操作逻辑 / 标签歧义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:285-310`、`app/src/main/res/values/strings_folder.xml:16`
- 现状与影响：「观看」组和「类型」组各自的 ALL 都显示「全部」，且可同时选中；横滑时两组标签（观看/类型）离开视口后，用户不知道自己点的是哪个「全部」。
- 优化建议：改为「全部观看」「全部类型」或把分组做成下拉/分段控件，并在激活筛选时显示「清除筛选」胶囊。
- 技能依据：ux-writing（Consistent terminology）、ux-review（歧义控件）
- 状态：已修复（v0.9.6：目录筛选芯片改为全部观看/全部类型消除同名）

## [UX-26] 目录顶栏播放按钮用「▶」图标却打开菜单
- 优先级：P2
- 类别：可发现性 / 意符误导
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:375-392`
- 现状与影响：顶栏强调色 PlayArrow 图标看起来是「直接播放全部」，实际打开包含播放全部/随机/导出/导入的 DropdownMenu；用户预期落空，且该按钮是目录页最显眼的强调色元素。
- 优化建议：改为明确的「播放选项/播放列表」图标（如 PlaylistPlay 或 MoreVert）并加 tooltip；或直接点击即播放全部、长按/箭头展开更多。
- 技能依据：mobile-app-ux-auditor（affordance）、ux-review（Copy/意符）
- 状态：已修复（v0.9.6：目录播放菜单改用 PlaylistPlay 图标）

## [UX-27] 收藏筛选在三处页面出现三个名字：收藏 / 仅收藏
- 优先级：P2
- 类别：术语一致性
- 证据：`app/src/main/res/values/strings_folder.xml:24`、`app/src/main/res/values/strings_history.xml:27`、`app/src/main/res/values/strings_search.xml:29`
- 现状与影响：目录筛选芯片叫「收藏」，历史筛选叫「收藏」，搜索叫「仅收藏」，同一概念不一致，且「仅收藏」与页面标题「我的收藏」不呼应。
- 优化建议：统一为「收藏」（开关类可写「只看收藏」并保持一致），或所有筛选统一「仅收藏」。
- 技能依据：ux-writing（Consistent terminology）、ux-review（Copy）
- 状态：已修复（v0.9.7：搜索/目录/历史收藏筛选文案统一为收藏）

## [UX-28] 搜索结果隐藏即时消失且无撤销，结果计数同步变化无提示
- 合并记录：已合并去重重复条目 FT-36
- 优先级：P2
- 类别：反馈 / 可恢复性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:227-240`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:150-154`
- 现状与影响：点击隐藏后结果行立即消失，Snackbar 只说「已隐藏「标题」」，没有撤销；用户想恢复需自行猜测去设置里找。
- 优化建议：同 FT-59/UX-28 等撤销模式，Snackbar 加「撤销」动作；隐藏成功后保留占位并淡出更易懂。
- 技能依据：unhappy-paths（恢复成本）、mobile-app-ux-auditor
- 复核修订（R3）：汇总条 UX-09 已撤销；无撤销问题分散于 UX-28/FT-43/FT-47/FT-48，本条为主入口之一。
- 状态：已修复（v0.9.6：搜索结果隐藏提供撤销并恢复原位置）

## [UX-29] 媒体库为空时搜索页无导入引导
- 优先级：P2
- 类别：空态 / 死路
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:214-231`、`app/src/main/res/values/strings_search.xml:22`
- 现状与影响：搜索页空查询只显示「搜索媒体库 / 输入标题或文件名关键词…」，没有「媒体库为空 · 去导入」的引导；无结果态也只建议检查关键词/确认文件夹已导入，用户必须自己返回首页再找导入。
- 优化建议：当媒体库条目数为 0 时，Idle 与无结果态直接显示「还没有导入媒体」+「导入文件夹」主按钮。
- 技能依据：unhappy-paths（Empty 状态给出创建动作）、mobile-app-ux-auditor
- 状态：已修复（v0.9.34 搜索空库直达导入）

## [UX-30] 从搜索结果进入播放器后，下一个/上一个按同目录同类型而非搜索顺序，未说明
- 优先级：P2
- 类别：操作逻辑 / 预期管理
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:195-224`、`app/src/main/res/values/strings_player.xml:117`
- 现状与影响：用户在搜索结果（可能按大小/进度排序或带筛选）点播一条，播放队列会退回同目录同类型自然序；只有打开队列弹层才看到「同目录同类型 · 共 N 个」副标题。用户以为会按搜索结果切上/下一个。
- 优化建议：从搜索/收藏/历史进入时把可见结果集作为播放队列传入（类似目录的 `PlaybackQueueHandoff`），或至少在首次切集 HUD 提示队列来源。
- 技能依据：mobile-app-ux-auditor（心智模型）、happy-path-audit
- 状态：已修复（v0.9.9：搜索结果播放队列按可见顺序写入 PlaybackQueueHandoff）

## [UX-31] 「重置观看进度」会同时把条目移出播放历史，菜单未说明
- 合并记录：已合并去重重复条目 COPY-15, FT-42
- 优先级：P2
- 类别：操作逻辑 / 后果说明
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryRowMenu.kt:119-140`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt`（resetProgress 注释）
- 现状与影响：点击「重置观看进度」后该条从历史列表消失（同时清位置与最近播放时间），但菜单项文字只像清零进度；用户会以为它还在列表里只是进度归零。
- 优化建议：改为「重置进度并移出历史」并在确认或子标题说明；或保留历史记录仅清零进度。
- 技能依据：ux-writing（Clear / 明确动作后果）、unhappy-paths
- 状态：已修复（v0.9.6：历史菜单文案明确重置会移出历史）

## [UX-32] 队列「撤销移除」只在队列弹层内可见，关闭弹层后无法撤销
- 优先级：P2
- 类别：反馈 / 可恢复性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/QueueSheet.kt:168-197`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:267-305`
- 现状与影响：移除队列条目后，撤销按钮只在重新打开队列弹层时出现；主界面无 Snackbar，用户移除后根本不知道可撤销。
- 优化建议：移除后弹 Snackbar「已从队列移除「X」 · 撤销」，或在队列弹层外提供一次性入口。
- 技能依据：happy-path-audit（undo）、unhappy-paths
- 状态：已修复（v0.9.6：队列撤销移除后再给 Snackbar 撤销）

## [UX-33] 系统分享/「用其他方式打开」的外部媒体不保存进度，界面未告知
- 合并记录：已合并去重重复条目 FT-116
- 优先级：P1
- 类别：边界状态 / 承诺与行为一致
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:455-467`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:100-150`、`app/src/main/res/values/strings_home.xml:67`
- 现状与影响：网络媒体弹窗明确说明「不记录播放进度」；但从系统文件管理器/相册分享进来的本地视频同样使用负 id 临时条目、不写入库也不保存进度，界面只少了「打开目录/标签」，无任何说明。用户看完关掉后进度丢失。
- 优化建议：播放外部/分享媒体时在顶栏或设置弹层展示「临时播放 · 不保存进度」提示；或为外部 URI 记录临时进度（同一 URI 可续播）。
- 技能依据：unhappy-paths（数据丢失风险与告知）、mobile-app-ux-auditor（Resume behavior）
- 验收：模拟器流程验收记录 + 相关逻辑/字符串单测通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [UX-34] 播放器顶栏显示原始文件名，不显示用户改过的显示标题
- 优先级：P2
- 类别：文案 / 一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:119`、`app/src/main/java/com/liyifan/oneframe/ui/folder/RenameMediaDialog.kt:5`
- 现状与影响：目录/收藏/历史/搜索都显示编辑后的 `title`，播放页顶栏与常驻标题取 `fileName`，改标题后播放页仍显示旧文件名（含扩展名），用户以为修改没生效。
- 优化建议：播放页顶栏优先显示 `title`，文件名作为媒体信息/副行保留。
- 技能依据：ux-review（Consistent naming）、ux-writing
- 状态：已修复（v0.9.6：播放器顶栏优先显示用户标题并保留文件名副行）

## [UX-35] 音频播放页无法直接进入所在目录
- 优先级：P2
- 类别：音频场景 / 可发现性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerOverlays.kt:76`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:202-210`
- 现状与影响：`TopBarOverlay` 对音频传 `showTitle = isVideo`，标题块（点击打开所在目录）在音频页不渲染；用户听音乐想回文件夹只能打开播放设置弹层找「打开所在目录」。
- 优化建议：音频页在封面目录文字或设置入口附近提供「打开所在目录」按钮/点击路径跳转。
- 技能依据：mobile-app-ux-auditor（Adaptive to audio job）、happy-path-audit
- 状态：已修复（v0.9.6：音频播放页可点击标题进入所在目录）

## [UX-36] 音频页启用双击快进/纵滑音量手势但无任何说明，且与触控直觉不同
- 优先级：P2
- 类别：音频场景 / 可发现性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:298-312`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:125-200`
- 现状与影响：音频页同样绑定左右半屏纵滑与双击 seek；单点画面在音频页不切换控件（无反馈），用户容易误以为手势失效或误触。
- 优化建议：为音频页提供与视频页不同的轻量手势提示；或在音频页默认关闭横滑 seek（设置可开）；单击封面区给出播放/暂停反馈。
- 技能依据：mobile-app-ux-auditor（Audio behavior）、ux-review
- 状态：已修复（v0.9.6：音频页补充手势说明）

## [UX-37] 锁定触控后无即时确认提示
- 优先级：P2
- 类别：反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:110-127`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLockOverlay.kt:170-215`
- 现状与影响：点锁定后控制层瞬间隐藏并清空 HUD，屏幕只剩 48dp 半透明锁徽标；用户可能以为播放器卡死，直到再点一下出现解锁提示。
- 优化建议：锁定瞬间显示一个短 HUD「已锁定触控 · 点击屏幕解锁」（1 秒），与解锁行为一致。
- 技能依据：ux-writing（Success messages）、mobile-app-ux-auditor（Feedback）
- 状态：已修复（v0.9.6：锁定触控即时 HUD 反馈）

## [UX-38] 不支持格式的错误仍以「重试播放」为主按钮
- 优先级：P2
- 类别：边界状态 / 错误恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:195-211`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerPlaybackError.kt:32-36`
- 现状与影响：四种错误（文件不可用、格式不支持、读取失败、未知）共用同一弹层结构，主按钮恒为「重试播放」；「当前设备无法解码此媒体格式」重试无意义，真正有效动作（播放下一个 / 返回媒体库）被降级为次按钮或文本。
- 优化建议：按错误类别调整主按钮：不可用/不支持时主按钮为「播放下一个」（有下一项）或「返回媒体库」，重试降为次按钮。
- 技能依据：unhappy-paths（错误恢复与下一步）、ux-review
- 状态：已修复（v0.9.6：错误主操作按可恢复类别调整）

## [UX-39] 播放错误弹层展示原始异常详情
- 合并记录：已合并去重重复条目 PL-60
- 优先级：P2
- 类别：文案 / 技术术语
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:183-193`、`app/src/main/res/values/strings_player.xml:52`
- 现状与影响：详情行直接拼接 ExoPlayer 原始错误文本（源码/错误码/英文异常），普通用户看不懂且可能误导，可折叠或去掉。
- 优化建议：默认不展示技术详情；提供「查看技术详情」折叠项或复制按钮，供反馈问题时使用。
- 技能依据：ux-writing（Avoid technical codes without explanation）
- 状态：已修复（v0.9.6：播放错误技术详情折叠）

## [UX-40] 录屏先请求麦克风权限，无任何前置说明
- 优先级：P2
- 类别：隐私 / 权限时机
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt:100-140`
- 现状与影响：点「录制屏幕」立刻触发系统麦克风权限弹窗；用户不知道为何录屏要麦克风、是否可选，容易直接拒绝，且拒绝后每次点击仍重复请求麦克风再申请录屏授权。
- 优化建议：先展示应用内说明「是否同时录制麦克风声音？」提供「仅画面 / 画面+麦克风」选择；拒绝后记住偏好，不再重复请求。
- 技能依据：ux-writing（Permission benefit before request）、mobile-app-ux-auditor
- 复核修订（R2B）：每次录制提供麦克风开关并记住上次选择；通知文案在启动前说明是否录麦克风。
- 状态：已修复（v0.9.6：录屏麦克风权限前置说明弹窗并记住偏好）

## [UX-41] 录屏进行中播放页无屏内指示
- 优先级：P2
- 类别：隐私 / 状态可见性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:206-214`、`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingNotifications.kt`
- 现状与影响：录屏状态只体现在设置弹层的按钮文字与系统通知；用户关闭通知权限后播放页看不到正在录制，隐私状态不透明。
- 优化建议：在播放页顶栏/角落显示持续可见的「REC · 录屏中」标识，点击可停止；不依赖通知权限。
- 技能依据：mobile-app-ux-auditor（state visibility、trust）
- 状态：已修复（v0.9.6：录屏中播放页显示 REC 标识）

## [UX-42] 截图/录屏落盘位置文案与实际路径不符，难查找
- 合并记录：已合并去重重复条目 FT-107
- 优先级：P2
- 类别：文案 / 承诺与行为一致
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerCapture.kt:213-227`、`app/src/main/res/values/strings_player.xml:184`、`app/src/main/res/values/strings_player.xml:254`
- 现状与影响：Android 8–9 截图写入应用私有外部目录 `Android/data/.../Pictures/OneFrame`，文案却写「截图已保存至 Pictures/OneFrame」（像是相册公共目录）；录屏只写「录屏已保存至应用专属目录」不说明路径，用户在相册里找不到文件。
- 优化建议：按实际路径写清「已保存到应用专属目录（相册不可见）」并在完成 HUD/通知提供「打开位置/分享」动作；API 29+ 与旧版文案区分表述。
- 技能依据：ux-writing（Clear / 准确承诺）、unhappy-paths
- 状态：已修复（v0.9.6：截图/录屏落盘路径文案精确化）

## [UX-43] 截图与录屏完成后无查看/分享下一步
- 优先级：P3
- 类别：反馈 / 下一步
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerCapture.kt:202-208`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt（原引行号越界，已按当前源码移除行号）`
- 现状与影响：只弹 1 秒 HUD「截图已保存」，没有缩略图预览或「分享/查看」。用户不知道截图效果，也需自己进相册找。
- 优化建议：成功时显示带缩略图的小浮层，提供「分享」与关闭；或 Snackbar 带「分享」。
- 技能依据：ux-writing（Success messages 与下一步）、mobile-app-ux-auditor
- 状态：已修复（v0.9.40 录屏完成后 Snackbar 分享动作）

## [UX-45] 设置开关行内嵌独立「i」按钮，读屏焦点与朗读易混淆
- 优先级：P2
- 类别：可访问性 / 语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:858-905`
- 现状与影响：整行 `toggleable(role = Switch)` 内又放一个可聚焦 `IconButton`；TalkBack 会在同一行读出「开关 + 查看说明按钮」两个可操作项，但视觉上无文字，且说明折叠后 Switch 的 accessibility 名称不含副标题。
- 优化建议：将说明纳入同一语义节点（`stateDescription` 或可展开文本合并语义），或让整行点击只切换开关、说明作为卡片下方静态可见文本。
- 技能依据：mobile-app-ux-auditor（TalkBack semantics）、unhappy-paths
- 状态：已修复（v0.9.6：移除开关行内嵌信息按钮合并语义）

## [UX-46] 搜索框与网络媒体输入框只有占位符，无持久可见标签
- 优先级：P2
- 类别：可访问性 / 表单
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:426-445`、`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:148-163`
- 现状与影响：输入内容后占位提示消失，失去字段用途提示；仅靠 `contentDescription` 覆盖 TalkBack，读屏用户听不到占位与错误关联，视觉用户也少了上下文。
- 优化建议：网络媒体弹窗使用可见的 `label = { Text("媒体链接") }`；搜索框在有内容时保留紧凑标题或 `semantics` 使用 `hint`/`error` 而非覆盖 `contentDescription`。
- 技能依据：ux-writing（Form labels；避免 placeholder-only）、accessibility
- 复核备注：搜索/网络输入框仅依赖 contentDescription 的覆盖在运行时未生效（RT-01/RT-02），本条前提同步修正。
- 状态：已修复（v0.9.7：搜索与标签搜索框提供持久可见标签）

## [UX-47] 更新按钮忙碌态文案与 stateDescription 重复朗读
- 优先级：P3
- 类别：可访问性 / 反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:427-451`、`app/src/main/res/values/strings_update.xml:22`
- 现状与影响：按钮文本已变为「正在检查更新…」，`stateDescription` 又写「正在检查更新…，请稍候」，TalkBack 会连读两遍相似内容。
- 优化建议：忙碌态把按钮文本保留为动作名（如「检查更新」）+ 禁用 + `stateDescription` 说明进行中；或仅保留文本变化不重复设置 stateDescription。
- 技能依据：ux-writing（Accessibility）、mobile-app-ux-auditor
- 状态：已修复（v0.9.7：更新按钮忙碌保留动作名并说明进行中）

## [UX-48] 失效媒体扫描权限不足时只报错，没有「去设置」
- 优先级：P2
- 类别：边界状态 / 权限恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsMissingMediaSection.kt:236-250`、`app/src/main/res/values/strings_settings.xml:158`
- 现状与影响：文案提示「请确认已授予媒体权限」，但卡片只有「检查失效媒体」按钮，没有像导入页那样的「去设置」按钮，用户不知道去哪授权；重复点击只会重复报错。
- 优化建议：权限类错误（`PERMISSION_DENIED` / `UNKNOWN_RATIO_TOO_HIGH`）时在状态文案下方显示「打开系统设置」按钮；或扫描前检测权限并直接引导。
- 技能依据：unhappy-paths（Permission denied 恢复路径）、ux-writing
- 状态：已修复（v0.9.6：失效扫描权限不足提供打开系统设置）

## [UX-49] 首页「播放网络媒体」只有链条图标，无文字标签
- 合并记录：已合并去重重复条目 FT-19
- 优先级：P2
- 类别：可发现性 / 意符
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:207-216`
- 现状与影响：顶栏四个 48dp 图标中链条图标语义模糊（复制链接？分享？），且它旁边是搜索/设置/导入，新用户不会想到这是「播放网络媒体」。全应用唯一入口只有这个图标 + 空态无说明。
- 优化建议：首次进入首页时在空态或顶栏 menu 中给出带文字的「播放网络媒体」；或收进「更多」菜单并配文字。
- 技能依据：mobile-app-ux-auditor（iconography/discoverability）、ux-review（Copy）
- 状态：已修复（v0.9.8：紧凑顶栏与空态含网络媒体文字入口）

## [UX-51] 扫描/搜索/备份错误直接拼接原始异常 message
- 合并记录：已合并去重重复条目 COPY-29, CP-63, CP-77, FT-06, FT-38
- 优先级：P2
- 类别：文案 / 错误提示
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:522-531`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:573-578`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:280-324`
- 现状与影响：失败文案形如「扫描媒体文件失败：<RuntimeException 英文原文>」，未说明原因与是否影响数据，部分备份字段错误直接把 JSON 字段名/原始 message 给用户。
- 优化建议：按错误类型映射用户可懂原因（权限不足、存储不可读、文件损坏），原始详情收进「详情」折叠或日志；未知错误才回退通用文案。
- 技能依据：ux-writing（System errors 模式：What/Why/What to do）、unhappy-paths
- 状态：已修复（v0.9.7：导入/搜索/备份/更新错误不再拼接原始异常 message）

## [UX-52] 标签弹窗空态指引的路径「设置 > 标签管理」缺一层
- 优先级：P2
- 类别：文案 / 导航路径
- 证据：`app/src/main/res/values/strings_folder.xml:123`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:379-385`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:604-611`
- 现状与影响：实际入口为「设置 → 媒体库 → 标签管理」，文案写「设置 > 标签管理」，用户照路径找不到。
- 优化建议：改为「设置 › 媒体库 › 标签管理」，并提供可点按钮直接跳转（若有导航上下文）。
- 技能依据：ux-writing（Clear / 准确导航指引）
- 状态：已修复（v0.9.6：标签弹层空态路径补全设置>媒体库>标签管理）

## [UX-53] 首页文件夹重新扫描失败只给笼统提示，未区分权限/空目录
- 优先级：P2
- 类别：边界状态 / 错误恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:218-258`、`app/src/main/res/values/strings_home.xml:26-29`
- 现状与影响：除「无媒体/已是最新/文件夹已不存在」外，所有异常都落成「扫描失败，请重试」；权限被收回时用户反复重试仍失败，且不告知授权方式。
- 优化建议：扫描前检查媒体权限，无权限时提示「需要媒体权限」并提供「去设置」；扫描异常按原因区分文案。
- 技能依据：unhappy-paths（Permission denied、错误可恢复）
- 状态：已修复（v0.9.6：首页重扫前校验权限并区分提示）

## [UX-54] 标签弹层点击「预设标签」会静默新建标签
- 优先级：P2
- 类别：操作逻辑 / 后果不可见
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:142-165`
- 现状与影响：预设芯片（精选/重要/稍后看/待处理）在库里不存在时，点击即创建同名标签并关联所选媒体，无任何「将新建」提示；用户可能只是想筛选/查看，却意外给标签库新增条目，且该操作没有撤销。
- 优化建议：不存在的预设显示「＋ 精选（新建）」或加区分样式；创建成功后 Snackbar 提供撤销（删除刚建的标签关联）。
- 技能依据：ux-review（动作后果可见）、ux-writing（Buttons 写清会发生什么）
- 状态：已修复（v0.9.6：标签弹层预设标签不存在的显示新建标记）

## [UX-55] 新建标签的输入框缺少键盘「完成」提交
- 优先级：P2
- 类别：操作逻辑 / 键盘
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:158-178`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:174-208`
- 现状与影响：标签管理页新建输入与标签弹层新建输入仅 `singleLine = true`，未设置 `ImeAction.Done` / `KeyboardActions`；而重命名标题、重命名文件夹、网络媒体弹窗都支持键盘完成提交。用户输完按键盘回车无反应，必须移动到按钮点按。
- 优化建议：为两个新建标签输入增加 `ImeAction.Done` → 触发创建；与现有创建按钮一致地走校验与防重复。
- 技能依据：happy-path-audit（Keyboard 减少步骤）、ux-review（表单一致）
- 状态：已修复（v0.9.6：标签弹层新建输入支持 IME 完成提交）

## [UX-56] 「全部恢复」隐藏媒体一键执行，无确认无撤销
- 合并记录：已合并去重重复条目 FT-57
- 优先级：P2
- 类别：危险操作 / 可逆性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:86-99`、`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:118-126`
- 现状与影响：顶栏「全部恢复」点击立即恢复全部隐藏条目，若隐藏条目很多（例如故意隐藏的大量文件），会一次性涌回目录/搜索/收藏；误触后需逐条重新隐藏。
- 优化建议：恢复后 Snackbar 提供「撤销」；或在条目较多时先确认「将恢复全部 N 项」。
- 技能依据：unhappy-paths（危险操作）、ux-review
- 状态：已修复（v0.9.6：隐藏媒体全部恢复增加确认弹窗）

## [UX-57] 目录多选批量操作栏横向滚动，移除/隐藏藏在最右且无提示
- 优先级：P2
- 类别：可发现性 / 触控
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:563-661`
- 现状与影响：多选态操作栏从「收藏所选」到「编辑/标签/已看完/未观看/隐藏/移除」共 7 个按钮排成横向滚动区；窄屏上「移除」「隐藏」默认在屏外，无渐隐或滑动提示，用户找不到操作。
- 优化建议：改为两行/底部操作面板（BottomAppBar 或 ModalBottomSheet 更多操作），或把低频项收进「更多」菜单并保持移除可见。
- 技能依据：happy-path-audit（可发现性）、mobile-app-ux-auditor（Visual hierarchy）
- 状态：已修复（v0.9.7：多选操作栏移除固定可见并低频项收入更多菜单）

## [UX-58] 标签筛选入口排在筛选行最右，横滑难发现
- 合并记录：已合并去重重复条目 FT-30
- 优先级：P3
- 类别：可发现性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:323-336`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchFilterControls.kt:118-127`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryFilterControls.kt:97-105`
- 现状与影响：目录/历史/搜索的筛选行都是横向滚动，标签入口位于「全部/视频/音频/未看完/仅收藏」之后；标签多时更后，用户不知道可以横滑。
- 优化建议：将标签筛选改为固定在行首或独立「标签」按钮；在横向滚动容器边缘提供渐隐提示。
- 技能依据：mobile-app-ux-auditor（Scrolling affordance）、ux-review
- 状态：已修复（v0.9.8：标签筛选芯片移至筛选行最前）

## [UX-59] 小组件空态写「点此打开一格导入媒体」，点按只打开首页
- 合并记录：已合并去重重复条目 FT-94
- 优先级：P2
- 类别：文案 / 承诺与行为一致
- 证据：`app/src/main/res/values/strings.xml:20`、`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:339-349`
- 现状与影响：小组件没有观看记录时副标题承诺「点此打开一格导入媒体」，但点击 PendingIntent 打开 MainActivity 首页，不进入导入页；且若用户有导入文件夹只是无历史，首页并不显示导入引导。
- 优化建议：将 PendingIntent 指向导入快捷方式/路由（或带 `import` action 启动）；或把文案改为「点此打开一格」。
- 技能依据：ux-writing（承诺一致）、ux-review（Copy）
- 状态：已修复（v0.9.7：挂件空态文案与点击打开首页行为一致）

## [UX-61] 小组件播放按钮可在应用未打开时直接续播，失败无反馈
- 合并记录：已合并去重重复条目 FT-87
- 优先级：P2
- 类别：边界状态 / 反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:96-131`、`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:148-175`
- 现状与影响：点击桌面播放会静默调用 `prepareAndPlay`；若文件已删除/无权限/解码失败，播放器在后台报错，小组件无任何「失败/文件不可用」提示，用户只看到按钮状态没变。
- 优化建议：续播前检查条目可访问性；失败时在小组件显示错误文案/打开应用并带错误提示（或发送通知）。
- 技能依据：unhappy-paths（缺失错误状态）、mobile-app-ux-auditor
- 状态：已修复（v0.9.7：挂件续播前检查可访问并在挂件显示错误提示）

## [UX-62] 外部/网络媒体在播放设置弹层静默缺少「标签」「打开所在目录」
- 优先级：P2
- 类别：操作逻辑 / 预期一致
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:558-565`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:151-169`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerOverlays.kt:75-95`
- 现状与影响：同一「播放设置」弹层对本地媒体有标签与目录两项，对网络/分享媒体直接消失且无解释；顶栏标题也无法点击。用户不知道这些能力为何不存在。
- 优化建议：对临时媒体显示禁用行并附一行说明「临时媒体不写入媒体库，无法打标签/打开目录」。
- 技能依据：unhappy-paths（Disabled 控件说明原因）、ux-review
- 状态：已修复（v0.9.6：外部临时媒体播放设置说明）

## [UX-63] 无效深链只弹 Toast「无法打开链接」，无原因与下一步
- 优先级：P2
- 类别：错误恢复 / 文案
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:408-417`、`app/src/main/res/values/strings.xml:16`
- 现状与影响：链接格式错误/被截断/指向旧数据时，用户只看到一句「无法打开链接」的短 Toast，不知道是链接坏了还是应用不支持，也无从重试。
- 优化建议：区分「链接格式不正确」「内容已不在媒体库」并在应用内 Snackbar 给出「返回首页」动作；保留 Toast 作为补充。
- 技能依据：ux-writing（Error messages 模式）、unhappy-paths
- 状态：已修复（v0.9.7：无效深链区分原因与下一步提示）

## [UX-64] 快捷方式「继续观看」无记录时 Toast 后停在首页，无导入引导
- 优先级：P3
- 类别：边界状态 / 空态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:527-562`、`app/src/main/res/values/strings.xml:14`
- 现状与影响：无未看完记录时提示「没有可继续播放的记录」并回首页；若媒体库为空，首页空态才有导入按钮，用户需自行意识到要去导入。
- 优化建议：无记录但媒体库为空时直接跳到导入页；有媒体库无记录时给出「去播放历史或媒体库选择」的指引。
- 技能依据：unhappy-paths（Empty 状态下一步）、ux-writing
- 状态：已修复（v0.9.8：继续观看无记录且空库时导航到导入页）

## [UX-65] 播放页标签弹层保存后无任何成功反馈
- 优先级：P3
- 类别：反馈 / 不一致
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:114-118`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:574-580`
- 现状与影响：播放页创建 `FolderTagController` 时 `messageSink = {}`（吞掉消息），目录页同一弹层操作会弹「标题已更新/标签更新失败」等 Snackbar；播放页只有弹层内联错误，成功切换无确认（乐观更新有视觉但对读屏无播报）。
- 优化建议：成功切换通过 `liveRegion` 播报或轻 HUD「已更新标签」；失败同时用 HUD 提示（播放页 Snackbar 被弹层遮挡）。
- 技能依据：unhappy-paths（Partial success/反馈）、ux-writing
- 状态：已修复（v0.9.8：播放页标签弹层保存成功接入 HUD 与播报）

## [UX-66] 设置字幕页无实时预览，只能去播放页反复验证
- 合并记录：已合并去重重复条目 FT-68
- 优先级：P2
- 类别：操作逻辑 / 反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:524-573`
- 现状与影响：字幕大小、位置、背景、颜色均为静态芯片选择，无样张预览；同时受字体大小全局缩放影响，用户必须进入视频播放页打开字幕才能比较效果（多次往返）。
- 优化建议：在字幕页顶部放一个真实样张预览区（移动端常见做法），切换选项即时更新预览；可显示当前「实际生效字号/位置」。
- 技能依据：mobile-app-ux-auditor（Feedback / direct manipulation）、happy-path-audit（减少往返）
- 状态：已修复（v0.9.6：字幕设置页新增实时样式预览）

## [UX-67] 字幕设置与全局字体大小叠加关系未说明
- 优先级：P3
- 类别：文案 / 可理解性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:435-445`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:524-573`、`app/src/main/res/values/strings_settings.xml:128`
- 现状与影响：字幕大小副标题只写「相对播放器画面的字号」，实际还会受「字体大小」全局倍率与系统字体影响；大字号下用户可能觉得字幕设置「失灵」。
- 优化建议：在字幕页标注「受系统字体与应用字体大小影响」并在预览区体现实际效果。
- 技能依据：ux-writing（Clear）、mobile-app-ux-auditor
- 状态：已修复（v0.9.8：字幕大小说明补充与字体大小叠加关系）

## [UX-68] 「恢复默认设置」藏在「关于与数据」子页且紧邻备份按钮
- 优先级：P2
- 类别：信息架构 / 误触
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:718-756`
- 现状与影响：重置属于设置维护动作，却与关于、设置备份、媒体库备份同页放在底部；用户按「高级设置」直觉找不到；同时「导出设置/导入设置」与重置相邻，误触风险增加（虽有确认）。
- 优化建议：将「恢复默认设置」放在「高级设置」末尾或「关于与数据」独立「危险区」分组并加大间距与说明。
- 技能依据：mobile-app-ux-auditor（Information architecture）、ux-review
- 状态：已修复（v0.9.6：恢复默认设置移至高级设置末尾）

## [UX-69] 失效媒体无异常时卡片状态文本与 Snackbar 重复提示
- 优先级：P3
- 类别：反馈 / 冗余
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsMissingMediaSection.kt:86-105`
- 现状与影响：扫描无失效时同时写入 `statusMessage`（卡片内 liveRegion 文本）并弹 Snackbar；两项内容重复，读屏会读两遍。
- 优化建议：只保留卡片内状态行（持久可回看）或只弹 Snackbar；清理成功类保持 Snackbar 即可。
- 技能依据：unhappy-paths（反馈不冗余）、mobile-app-ux-auditor
- 状态：已修复（v0.9.8：失效扫描正常结果仅更新卡片状态不重复 Snackbar）

## [UX-70] 导入页底部汇总只显示数量，不显示已选文件夹名称
- 优先级：P2
- 类别：操作逻辑 / 确认成本
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:93-115`
- 现状与影响：跨目录搜索勾选多个文件夹后，底栏只写「已选 3 个文件夹 / 共 N 个媒体 / 预计占用 X」，用户无法确认具体选了哪几个，尤其搜索态结果分散时容易漏选/错选。
- 优化建议：底栏或点击展开的清单展示已选文件夹名（前 2 个 + 数量），支持逐项取消。
- 技能依据：ux-review（确认框/摘要清晰）、happy-path-audit
- 状态：已修复（v0.9.6：导入底栏展示已选文件夹名并支持逐项移除）

## [UX-71] 导入页部分授权说明不足：为何必须音频+视频都授权未解释
- 优先级：P2
- 类别：边界状态 / 权限
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/MediaPermissions.kt:31-42`、`app/src/main/res/values/strings_import.xml:5-8`
- 现状与影响：Android 13+ 同时申请视频+音频，Android 14 只允许部分视频时因缺 `READ_MEDIA_AUDIO` 仍落入「需要读取本机媒体」整页权限引导；文案没有解释为何需要两项，用户拒绝音频后无法继续导入视频。
- 优化建议：说明「视频与音频分开授权；只授权视频也可浏览视频，音频用于导入本机音乐」；或在仅缺音频权限时允许继续并局部提示。
- 技能依据：ux-writing（Permission 先讲收益）、mobile-app-ux-auditor（Partial permission）
- 状态：已修复（v0.9.6：权限页解释视频与音频分开授权）

## [UX-72] 导入搜索无结果只有文字建议，没有「清除搜索」按钮
- 优先级：P3
- 类别：空态 / 下一步
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportSearchResults.kt`（空态）、`app/src/main/res/values/strings_import.xml:51-52`
- 现状与影响：无匹配空态描述「换个关键词试试，或清除搜索查看全部文件夹」，但页面空态无操作按钮；用户需自己找到顶部搜索框的清除（×）或返回键逻辑。
- 优化建议：空态加入「清除搜索」主按钮（与搜索页、目录页空态一致）。
- 技能依据：unhappy-paths（Empty state 提供动作）、ux-review（一致模式）
- 状态：已修复（v0.9.7：导入搜索无结果提供清除搜索按钮）

## [UX-73] 导入页/目录页返回按钮在同一位置承担 4–5 种不同语义
- 优先级：P2
- 类别：操作逻辑 / 导航
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:260-273`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:106-124`
- 现状与影响：返回箭头依次变成「清空搜索 → 关闭搜索 → 返回上级 → 返回媒体库」；目录页还叠加「关弹窗 → 退出多选 → 清空搜索 → 上一级 → 退出」。视觉上始终是返回箭头，用户（含 TalkBack，仅靠 contentDescription）难以预测一次返回会做什么，尤其搜索词存在时返回只清词不收起键盘。
- 优化建议：搜索态把关闭/清除搜索做成独立控件并收起搜索框；多选/弹窗由各自 UI 处理返回；返回箭头只负责层级返回。
- 技能依据：mobile-app-ux-auditor（Platform-native back behavior）、ux-review
- 状态：已修复（v0.9.8：页面返回与搜索关闭语义分离）

## [UX-74] 播放器「屏幕方向」设置与播放页「横屏放大」互相覆盖且无说明
- 合并记录：已合并去重重复条目 PL-56
- 优先级：P2
- 类别：状态一致 / 文案
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/PlayerOrientationSection.kt`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:91-108`、`app/src/main/res/values/strings_settings.xml:56`
- 现状与影响：设置里锁定横屏/竖屏，播放页顶栏按钮又能直接切到相反方向（`requestedOrientation` 覆写），离开播放页恢复进入前方向；设置页却说「仅在播放页生效」，用户不清楚两者优先级，且横屏放大离开播放页是否记住无提示。
- 优化建议：在按钮/设置里说明两者关系；或让播放页切换同时更新设置值（若希望记住），否则标注「仅本次」。
- 技能依据：ux-writing（Clear）、ux-review（Behavior consistency）
- 状态：已修复（v0.9.6：横竖屏切换提示标注仅本次）

## [UX-75] 播放中再次进入「无痕播放」无快捷关闭方式
- 优先级：P3
- 类别：可发现性 / 模式可见性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerOverlays.kt:99-125`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:693-698`
- 现状与影响：无痕播放徽标只在控制层可见时出现，且不可点击；想临时关闭必须退出播放页 → 设置 → 高级设置 → 无痕播放。控制层隐藏时（自动隐藏）连徽标也不可见，用户忘记自己处于无痕状态。
- 优化建议：徽标可点按弹出确认「关闭无痕播放」，并在常驻标题条（若开启）或 HUD 中保留；关闭播放页时提示「无痕播放中，进度未保存」。
- 技能依据：mobile-app-ux-auditor（Mode visibility）、ux-writing
- 状态：已修复（v0.9.8：无痕徽标常驻可点并可确认关闭无痕）

## [UX-81] 图标样式卡片名称 `maxLines = 1` 无省略号处理，长语言/大字号被裁切
- 优先级：P3
- 类别：可访问性 / 截断
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:752-758`
- 现状与影响：`Text(..., maxLines = 1)` 未设置 `overflow = TextOverflow.Ellipsis`；英文「Black frame」/「Light original」在窄屏或大字体下会被硬裁剪。
- 优化建议：补充 `overflow = TextOverflow.Ellipsis` 并允许大字号换行（`maxLines = 2`）。
- 技能依据：mobile-app-ux-auditor（Dynamic type / truncation）
- 状态：已修复（v0.9.7：应用图标样式名称允许两行并省略号）

## [UX-83] 从收藏/历史点播后进入播放器，返回仍停在原页但播放器队列与页面筛选不一致
- 优先级：P3
- 类别：操作逻辑 / 预期
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesScreen.kt:84-101`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:433-441`
- 现状与影响：收藏/历史点击单条只清空 handoff，播放器回退同目录同类型队列；用户从「收藏」顺序点播后按「下一个」跳到同目录里未收藏甚至被隐藏之外的条目，筛选上下文丢失。
- 优化建议：从收藏/历史/搜索进入时把当前可见列表作为队列传入；或在队列弹层副标题明确「来自所在目录」并提供「按当前列表播放」。
- 技能依据：happy-path-audit（用户心智连续性）、mobile-app-ux-auditor
- 状态：已修复（v0.9.8：收藏/历史点播使用当前可见列表作为队列）

## [UX-85] 导入页权限被拒后无「暂不授权，跳过」返回路径的说明
- 优先级：P2
- 类别：边界状态 / 权限
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:131-160`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:171-221`
- 现状与影响：权限页只有「允许访问媒体」与（永久拒绝时）「打开系统设置」；首次点击「不允许」后无任何错误/解释（`permanentlyDenied` 仅在 runtime rationale 全无时显示），页面保持原样，用户不知道刚发生了什么、下一步该做什么。
- 优化建议：任何拒绝后都显示一行可见说明（拒绝后仍可返回首页，应用部分功能不可用），并在第二次拒绝后引导系统设置；文案区分「本次拒绝」与「永久拒绝」。
- 技能依据：unhappy-paths（Permission denied 说明与恢复）、ux-writing
- 状态：已修复（v0.9.6：权限拒绝提供暂不授权返回路径）

## [UX-86] 目录页空目录/筛选后全屏只剩内容，无返回顶部/重置浮动入口
- 优先级：P3
- 类别：操作逻辑 / 恢复成本
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:467-479`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderContent.kt:55-86`
- 现状与影响：应用筛选后结果为空，顶部筛选芯片仍保留选中项，但页面只在空态给「清除筛选」；如果空态处于滚动容器下方视觉上不明显；筛选芯片横向滚动离开视口时更易迷失。
- 优化建议：筛选激活时在标题行显示当前筛选摘要胶囊（可一键清除），空态按钮保持在可视中央。
- 技能依据：mobile-app-ux-auditor（Zero-results rescue）、ux-writing
- 状态：已修复（v0.9.8：目录页常驻筛选摘要行可一键清除）

## [UX-87] 目录列表排序为「名称」时额外显示相对路径副行，与主标题信息重复
- 优先级：P3
- 类别：信息密度 / 可扫描性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:326-335`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:510-520`
- 现状与影响：列表行在标题、类型/时长、观看状态之外，又追加排序依据小字（名称排序时为相对路径）；单行信息最多 5 行，信息噪声大，且当前文件夹列表内相对路径重复。
- 优化建议：仅当排序字段非「名称」时显示排序依据（新字段是「添加时间/大小/进度」真正帮助比较），名称排序不追加副行。
- 技能依据：ux-writing（Concise）、mobile-app-ux-auditor（Visual hierarchy）
- 状态：已修复（v0.9.7：目录按名称排序不再重复显示相对路径副行）

## [UX-88] 目录筛选激活后切换目录仍保留筛选与标签，用户难察觉
- 优先级：P3
- 类别：状态可见性 / 认知
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:4`（切换目录保留标签筛选并清空搜索词与选择）
- 现状与影响：进入子目录/上级后标签筛选继续生效，若新目录无匹配项会显示空态且筛选芯片可能在横滑外；用户误以为文件夹确实没有内容。
- 优化建议：切换目录时在顶部显示「当前筛选：标签 X · 仅收藏」可清除摘要条；或进入新目录默认清空标签筛选（保留排序）。
- 技能依据：ux-writing（状态可见性）、unhappy-paths
- 状态：已修复（v0.9.8：目录筛选摘要跨目录可见）

## [COPY-01] 网络/外部分享媒体的标题回退值是中文硬编码，英文界面会出现中文
- 合并记录：已合并去重重复条目 FT-65, FT-92
- 优先级：P1
- 类别：文案 / 国际化
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/NetworkMediaPolicy.kt:25`、`app/src/main/java/com/liyifan/oneframe/domain/ExternalFilePolicy.kt:17-18`、`app/src/main/java/com/liyifan/oneframe/domain/M3uPlaylistPolicy.kt:29`
- 现状与影响：URL 末段为空、分享 URI 无 displayName 时，标题回退为「网络媒体」「未命名媒体」「共享媒体」常量；英文系统下播放器标题、队列、分享文本仍是中文，且与已本地化的 `player_untitled_media`（「Untitled Media」）不一致。
- 优化建议：domain 返回语义枚举/空串，由 UI 层按资源本地化；或复用现有 `player_untitled_media` 等字符串资源。
- 技能依据：ux-writing（Clear / 本地化）、mobile-app-ux-auditor
- 验收：StringResourceParityTest 通过 + 模拟器对应界面截图或文案核对记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [COPY-02] 关于页隐私说明称网络仅用于「未来」在线能力，未提已上线的网络媒体
- 优先级：P1
- 类别：文案 / 隐私与信任
- 证据：`app/src/main/res/values/strings.xml:36`、`app/src/main/res/values-en/strings.xml:36`、`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:72-80`
- 现状与影响：应用已支持 HTTPS 网络媒体播放与 GitHub 仓库外链，但隐私说明仍写「以及未来用户主动发起的在线能力」，内容已过期；用户无法确认网络媒体播放的联网与数据范围。
- 优化建议：更新为「网络仅用于：检查更新与从 GitHub 下载安装包、打开 GitHub 仓库，以及你主动输入并播放的 HTTPS 网络媒体直链」；并说明直链不写入媒体库、不记录进度。
- 技能依据：ux-writing（Trust / 准确）、mobile-app-ux-auditor（Privacy）
- 验收：StringResourceParityTest 通过 + 模拟器对应界面截图或文案核对记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [COPY-04] 关于页隐私说明的本地存储范围不完整
- 优先级：P2
- 类别：文案 / 隐私与信任
- 证据：`app/src/main/res/values/strings.xml:34-39`、`app/src/main/java/com/liyifan/oneframe/data/AppSettingsRepository.kt`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt`
- 现状与影响：说明只提「设置与更新状态」保存在 SharedPreferences，实际还有搜索历史、网络媒体地址历史、导入浏览状态、通知权限引导标记等；用户会误以为不会保存搜索/URL 记录。
- 优化建议：改为「设置、更新状态、搜索历史、网络媒体访问记录与导入浏览进度保存在本机 SharedPreferences」，或按类别简述并给出一键清除入口。
- 技能依据：ux-writing（Clear / 信任文案）、mobile-app-ux-auditor
- 复核修订（R2B）：SharedPreferences 还包括网络媒体历史 URL、字幕/歌词关联、目录偏好、通知引导标记、更新状态。
- 状态：已修复（v0.9.6：隐私说明补齐本地存储范围）

## [COPY-05] 更新文案版本号前缀「v」时有时无
- 优先级：P2
- 类别：文案 / 一致性
- 证据：`app/src/main/res/values/strings_update.xml:3`（无 v）、`:15`、`:26`（有 v）、`:61`（有 v）
- 现状与影响：「新版本 %1$s 已就绪」与「立即更新到 v%1$s」「新版本 v%1$s 已下载」混用；同一弹窗/卡片出现「新版本 0.8.9 已就绪」和「v0.8.9」。英文同样混用。
- 优化建议：统一为带 `v` 前缀（或都不带），检查所有 `update_*` 与 `about_version_format`。
- 技能依据：ux-writing（一词一义 / 一致格式）、ux-review（Copy）
- 状态：已修复（v0.9.6：更新文案版本号统一 v 前缀）

## [COPY-06] 更新错误文案暴露 versionCode、包名、HTTP、签名等技术术语
- 优先级：P2
- 类别：文案 / 错误提示
- 证据：`app/src/main/res/values/strings_update.xml:48-52`、`app/src/main/res/values/strings_update.xml:59-60`
- 现状与影响：「更新包与应用包名不匹配」「更新包 versionCode 不高于当前版本」「下载服务器返回 HTTP 404」等对普通用户无意义，也未告诉用户可以做什么；部分还含「签名不一致」等恐慌词。
- 优化建议：改为用户语言（「这个更新包不适用于当前应用，请前往设置重新检查更新」「更新包已损坏或来源不可信」），原始错误码放入技术详情。
- 技能依据：ux-writing（Avoid technical codes / Error patterns）
- 状态：已修复（v0.9.6：更新错误文案去除技术术语）

## [COPY-07] 音频内容仍使用「观看 / 未观看 / 已看完」等视频措辞
- 优先级：P2
- 类别：文案 / 音频场景适配
- 证据：`app/src/main/res/values/strings_components.xml:11-13`、`app/src/main/res/values/strings_folder.xml:17-19`、`app/src/main/res/values/strings_history.xml:59`、`app/src/main/res/values/strings_widget.xml:1`
- 现状与影响：目录筛选、状态徽标、历史进度、小组件对音乐/播客也显示「观看中/已看完/未观看/已看 35%」。听音频的用户被反复称为「观看/看完」，语义别扭，也影响对音乐场景的信任。
- 优化建议：提供中性词（「已播放 / 播放中 / 未播放 / 进度 35%」）或按媒体类型切换文案（视频用观看，音频用收听/播放）。
- 技能依据：ux-writing（Conversational / 用户语言）、mobile-app-ux-auditor（Audio behavior）
- 状态：已修复（v0.9.7：各模块进度与播放措辞改为中性播放）

## [COPY-08] 英文复数不处理，单条时出现「1 folders」「1 media files」
- 合并记录：已合并去重重复条目 FT-110, RT-13
- 优先级：P2
- 类别：文案 / 英文质量
- 证据：`app/src/main/res/values-en/strings_home.xml:61`、`app/src/main/res/values-en/strings_import.xml（原引行号越界，已按当前源码移除行号）`、`app/src/main/res/values-en/strings_folder.xml（原引行号越界，已按当前源码移除行号）`
- 现状与影响：所有 `%1$d folders / media files / items` 在 1 时仍为复数形式，英语母语用户一眼看出机器翻译感；中文「1 个」无此问题。
- 优化建议：为英文使用 `<plurals>`（one/other）或至少提供单数形式；中文保持现状。
- 技能依据：ux-writing（Clear / 本地化质量）、ux-review（Copy）
- 状态：已修复（v0.9.33 复核：主要计数已迁 <plurals>（tags/favorites/settings/import/player/player 等），values-en 无 "%1$d folders/media files/items" 清残留）

## [COPY-09] 英文大小写风格不统一（Title Case 与 sentence case 混用）
- 优先级：P2
- 类别：文案 / 英文质量
- 证据：`app/src/main/res/values-en/strings_update.xml:1`（New Version %1$s Is Ready）vs `:100`（Turn on playback notifications）、`strings-en/strings_player.xml:166`（Save Current Frame）vs `:65`（Player settings）
- 现状与影响：按钮与标题时而 Title Case 时而 sentence case，整体显杂乱；ux-writing 推荐统一 sentence case。
- 优化建议：统一英文标题/按钮为 sentence case，逐一清理 `values-en`；可加一条 lint/脚本校验首字母大写规则。
- 技能依据：ux-writing（Quick Reference: sentence case）、ux-review（Copy）
- 状态：已修复（v0.9.7：全模块英文资源统一 sentence case）

## [COPY-10] 英文图标样式名称表意不清且与中文含义不等
- 优先级：P2
- 类别：文案 / 英文质量
- 证据：`app/src/main/res/values-en/strings_settings.xml:247-249`、`app/src/main/res/values/strings_settings.xml:243-245`
- 现状与影响：中文「浅色原版 / 深色反色 / 黑框白芯」清楚描述外观，英文却是 "Light original / Dark inverted / Black frame"；"Light original" 不知所云，"Black frame" 漏掉白芯。
- 优化建议：改为 "Light icon / Inverted dark icon / Black frame, white center"（或 "Original / Inverted / Black frame" 配预览卡即可）。
- 技能依据：ux-writing（Clear）、ux-review
- 状态：已修复（v0.9.7：英文图标样式名称表意清晰）

## [COPY-11] 「打开所在目录 / 进入所在目录」与「目录 / 文件夹」混用
- 优先级：P2
- 类别：文案 / 术语一致性
- 证据：`app/src/main/res/values/strings_home.xml:9`、`app/src/main/res/values/strings_player.xml:4`、`app/src/main/res/values/strings_hidden.xml:5`
- 现状与影响：同一动作首页写「进入所在目录」、播放器写「打开所在目录」；页面概念时而「目录」（目录页、打开目录）时而「文件夹」（导入文件夹、文件夹操作），英文统一为 folder，中文用户会犹豫两者是否同一层级。
- 优化建议：统一用「文件夹」作为对象名词（或统一「目录」），动作统一「打开所在文件夹」。
- 技能依据：ux-writing（一词一义）、ux-review（Consistent naming）
- 状态：已修复（v0.9.9：统一文件夹术语）

## [COPY-12] 「继续观看 / 继续播放」同一模块两种叫法
- 优先级：P3
- 类别：文案 / 术语一致性
- 证据：`app/src/main/res/values/strings_home.xml:10-12`、`app/src/main/res/values/strings.xml:11`
- 现状与影响：首页区块叫「继续观看」、主按钮叫「继续播放」、快捷方式叫「继续观看」；同一动作两个词，读屏与用户记忆增加负担。
- 优化建议：统一为「继续播放」或「继续观看」，按钮与标题保持一致。
- 技能依据：ux-writing（Consistent terminology）
- 状态：已修复（v0.9.8：根资源与挂件统一继续播放措辞）

## [COPY-13] 播放器速度说明把长按写死为 2x，与可配置长按倍速冲突
- 优先级：P2
- 类别：文案 / 承诺与行为一致
- 证据：`app/src/main/res/values/strings_player.xml:63`、`app/src/main/res/values-en/strings_player.xml:63`、`app/src/main/res/values/strings_settings.xml:73-74`
- 现状与影响：倍速弹层副标题写「长按画面临时 2x 加速」，但设置里可把长按倍速改为 1.5x/3x（且设置副标题会动态显示当前值）。即使修复了 UX-01，这里仍会矛盾。
- 优化建议：改为「长按画面临时加速（倍速可在设置中调整）」或动态传入当前 `longPressSpeed`。
- 技能依据：ux-writing（Clear / 一致）、ux-review（Copy）
- 状态：已修复（v0.9.6：倍速说明去写死 2x）

## [COPY-14] 手势总说明称关闭后「不再触发」，但中间双击播放暂停始终生效
- 优先级：P2
- 类别：文案 / 承诺与行为一致
- 证据：`app/src/main/res/values/strings_settings.xml:92`、`app/src/main/res/values/strings_settings.xml:96`、`app/src/main/java/com/liyifan/oneframe/domain/PlayerGesturePolicy.kt:12-18`
- 现状与影响：关闭「双击快进/快退」后左右双击失效，但中间双击播放/暂停保留（合理），总说明却说「关闭后对应手势在播放页不再触发」，与实际不符。
- 优化建议：说明改为「关闭后对应手势不再触发；双击画面中间播放/暂停始终可用」。
- 技能依据：ux-writing（Clear）、ux-review
- 状态：已修复（v0.9.7：手势说明补充双击中间播放暂停始终可用）

## [COPY-16] 恢复默认设置的危险说明冗长且「等」字模糊范围
- 优先级：P3
- 类别：文案 / 危险确认
- 证据：`app/src/main/res/values/strings_settings.xml:236-237`
- 现状与影响：弹窗正文 80+ 字且用「等」概括被重置项；用户无法快速确认是否包含自己关心的项（如离线模式、无痕播放、应用图标）。
- 优化建议：用简短要点列出主要受影响项（外观、播放、手势、字幕、高级开关），再保留「不受影响：媒体库、进度、收藏、标签、缓存」，去掉「等」。
- 技能依据：ux-writing（Cautious 语气、Concise）
- 状态：已修复（v0.9.7：重置默认说明去模糊等字并明确范围）

## [COPY-17] 设置长副标题单段超长，难扫读
- 优先级：P2
- 类别：文案 / 可读性
- 证据：`app/src/main/res/values/strings_settings.xml:21`（跟随系统深浅）、`:28`（首选音轨）、`app/src/main/res/values-en/strings_settings.xml:23`
- 现状与影响：「跟随系统深浅」副标题约 60 个中文字符 / 英文 150 字符挤在一段，包含三条规则（跟随、点选匹配、系统切换配对）；用户需要逐字读才能理解。
- 优化建议：拆成 1 句主说明 + 简短补充（如「自动跟随系统明暗；手动选择主题会关闭跟随」），删除实现细节。
- 技能依据：ux-writing（Concise / 40–60 字符行）
- 状态：已修复（v0.9.6：精简设置长副标题）

## [COPY-18] 「避免错过片头衔接」措辞不清
- 优先级：P3
- 类别：文案 / 可读性
- 证据：`app/src/main/res/values/strings_settings.xml:70`、`app/src/main/res/values-en/strings_settings.xml:71`
- 现状与影响：续播回退副标题「避免错过片头衔接」容易被理解为电视剧片头曲；实际意思是避免续播跳过头几秒内容。
- 优化建议：改为「继续播放时向前回退几秒，避免错过上次停下的位置」，并标注当前默认 0 秒。
- 技能依据：ux-writing（Conversational / Clear）
- 状态：已修复（v0.9.7：续播回退说明改为避免错过上次停下位置）

## [COPY-19] 「点按」与「点击」混用
- 优先级：P2
- 类别：文案 / 术语一致性
- 证据：`app/src/main/res/values/strings_folder.xml:120-121`（点按）、`app/src/main/res/values/strings_player.xml:43`（点击解锁）、`app/src/main/res/values/strings_player.xml:263`（点「停止录制」）、`app/src/main/res/values/strings_update.xml:5`（点击「立即更新」）
- 现状与影响：同一 App 内有的文案写「点按」（多用于 TalkBack stateDescription），有的写「点击」（可见文案与通知）；英文统一为 tap。中文用户不混淆，但文案一致性测试/风格评审会反复挑刺。
- 优化建议：可见文案统一「点击」，无障碍 stateDescription 与长按说明统一「点按」或统一为「点按」。
- 技能依据：ux-writing（一词一义）
- 状态：已修复（v0.9.7：可见文案统一使用点击）

## [COPY-20] M3U 播放列表术语不统一：历史页缺「M3U」且缺「导入」对应
- 优先级：P3
- 类别：文案 / 术语一致性
- 证据：`app/src/main/res/values/strings_history.xml:4`、`app/src/main/res/values/strings_folder.xml:46-47`、`app/src/main/res/values-en/strings_history.xml:6`
- 现状与影响：目录/收藏页按钮叫「导出 M3U 播放列表」「导入 M3U 播放列表」，历史页叫「导出播放列表」「Export Playlist」；同一格式两种叫法，用户不确定是否相同格式。
- 优化建议：统一为「导出 M3U 播放列表」。
- 技能依据：ux-writing（Consistent terminology）
- 状态：已修复（v0.9.8：历史导出统一称 M3U 播放列表）

## [COPY-21] 导入结果文案重复且未告知「无需操作」
- 优先级：P3
- 类别：文案 / 反馈清晰度
- 证据：`app/src/main/res/values/strings_import.xml:55-58`、`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:564-595`
- 现状与影响：重复导入同一文件夹时结果拼成「所选文件夹已在媒体库中，5 个媒体文件都已在媒体库中」；重复表达同一事实，且没有结论「无需重复导入」。
- 优化建议：合并为「这些文件夹已在媒体库中，已跳过 5 个已有媒体」，并去掉冗余分句。
- 技能依据：ux-writing（Concise / Success messages）
- 状态：已修复（v0.9.9：导入汇总复用并提示无需重复导入）

## [COPY-22] 标签弹层副标题对多选三态行为说明不足
- 优先级：P2
- 类别：文案 / 操作可预期
- 证据：`app/src/main/res/values/strings_folder.xml:118`（`folder_tag_dialog_subtitle`）、`app/src/main/java/com/liyifan/oneframe/domain/TagPolicy.kt:140-150`
- 现状与影响：副标题只写「已选 N 个媒体，点按标签切换关联」；当所选媒体部分带标签（半选态）时点按会「全部添加」，全选态点按「全部移除」。用户无法从文案预知会加还是减。
- 优化建议：按当前状态给出动作说明（如「部分已有 · 点按为全部添加」），或用更明确的「全部添加 / 全部移除」状态文案。
- 技能依据：ux-writing（Buttons say what happens）、ux-review
- 状态：已修复（v0.9.6：标签弹层副标题说明三态切换行为）

## [COPY-23] 主题描述使用设计术语，普通用户难懂
- 优先级：P2
- 类别：文案 / 用户语言
- 证据：`app/src/main/res/values/strings_settings.xml:31-46`、`app/src/main/res/values-en/strings_settings.xml:32-48`
- 现状与影响：主题描述出现「中性 Zinc 灰阶」「近黑主色」「发丝描边」「低对比描边」等设计系统术语；用户主要想知道「白天/夜晚/护眼/省电」场景，而不是设计 token 名。
- 优化建议：改成场景化短句（如「日间通用 · 中性灰 · 清晰描边」「夜间省电 · 纯黑底」），设计术语留在 design-system 文档。
- 技能依据：ux-writing（Plain language / 用户语言）
- 状态：已修复（v0.9.6：主题描述改为场景化短句）

## [COPY-24] 主题英文名与中文诗意名落差较大且缺少对应关系
- 优先级：P3
- 类别：文案 / 本地化
- 证据：`app/src/main/res/values/strings_settings.xml:31-46`、`app/src/main/res/values-en/strings_settings.xml:31-48`
- 现状与影响：中文「宣纸朱砂 / 墨夜鎏金 / 松烟柿渋 / 藕粉梅子」在英文里变成 "Paper Cinnabar / Ink Gilt / Pine Persimmon / Rose Plum"，英语用户看不出颜色倾向，选主题成本更高。
- 优化建议：英文名补颜色/场景提示（如 "Warm Paper · Cinnabar accent"）或在卡片文案中直接描述明暗与强调色。
- 技能依据：ux-writing（Clear / 本地化）
- 状态：已修复（v0.9.33 复核：values-en/strings_settings.xml:42-55 为九套主题补充明暗与配色描述）

## [COPY-25] 「无法访问文件/不支持格式」等错误仍写「请重试」，给假希望
- 优先级：P2
- 类别：文案 / 错误提示
- 证据：`app/src/main/res/values/strings_player.xml:53-56`、`app/src/main/res/values-en/strings_player.xml:53-56`
- 现状与影响：「当前设备无法解码此媒体格式」「无法访问媒体文件，可能已被移动或删除」都没有「重试」能解决的路径，却与一般错误共用弹层直接给「重试播放」。文案应引导「播放下一个 / 返回媒体库」。
- 优化建议：对不可恢复错误文案去掉「请重试」语气，直接给可行的下一步动作（见 UX-38）。
- 技能依据：ux-writing（Error pattern: recovery step 必须真实可执行）
- 状态：已修复（v0.9.6：不可恢复错误文案去除假重试）

## [COPY-26] 编辑/重命名类弹窗标题与提示动词不统一
- 优先级：P3
- 类别：文案 / 术语一致性
- 证据：`app/src/main/res/values/strings_home.xml:50`（重命名文件夹）、`app/src/main/res/values/strings_folder.xml:126`（编辑显示标题）、`app/src/main/res/values/strings_tags.xml:16`（编辑标签）
- 现状与影响：同样是改名称，文件夹用「重命名」，媒体和标签用「编辑」；媒体编辑弹窗正文写「只修改媒体库中的显示标题」，按钮写「保存」。用户不确定「重命名」与「编辑」是否同一类行为。
- 优化建议：统一动词（媒体与文件夹都用「重命名显示名称」，标签用「重命名」），或按影响对象一致命名。
- 技能依据：ux-writing（Consistent terminology）
- 状态：已修复（v0.9.8：重命名弹窗标题与语义统一）

## [COPY-27] 若干成功提示缺少对象名，用户难以对应刚操作项
- 优先级：P3
- 类别：文案 / 反馈
- 证据：`app/src/main/res/values/strings_home.xml:63`（已重命名为「X」好）、`app/src/main/res/values/strings_folder.xml:113`（「已恢复 N 项」无对象）、`app/src/main/res/values/strings_hidden.xml:7`（「已恢复显示「X」」好）
- 现状与影响：批量移除/恢复/隐藏只报数量不报对象名或所在目录，连续操作时用户不确定是哪一批生效。
- 优化建议：批量操作 Snackbar 保持数量 + 简要上下文（如「已从「课程」移除 3 项」），单条操作保留标题。
- 技能依据：ux-writing（Success messages: specific）
- 状态：已修复（v0.9.9：成功提示补充对象数量与名称）

## [COPY-28] 英文分享文案与中文模板句式不一致，含「I'm watching ... on OneFrame」
- 优先级：P3
- 类别：文案 / 英文质量
- 证据：`app/src/main/res/values/strings_player.xml:210`、`app/src/main/res/values-en/strings_player.xml:210-213`
- 现状与影响：中文「我正在用一格播放《%1$s》」自然，英文 "I'm watching %1$s on OneFrame" 把应用名放进句子且没书名引号，与同一段中文结构不平行；分享到聊天时品牌露出生硬。
- 优化建议：英文改为 "Watching %1$s in OneFrame" 或 "Currently playing: %1$s"，保持与进度/位置两行结构一致。
- 技能依据：ux-writing（Conversational）
- 状态：已修复（v0.9.7：英文分享模板与中文句式对齐）

## [COPY-30] 分组/文件夹副标题与按钮文字中的「合并到目标」未提示会影响文件夹层级
- 优先级：P3
- 类别：文案 / 后果说明
- 证据：`app/src/main/res/values/strings_home.xml:83-89`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:504-570`
- 现状与影响：「合并到「X」」「按子文件夹展开」只描述动作名，不说明会改变首页文件夹分组、可能合并多个已导入文件夹（原文件不动）；与危险操作说明标准相比信息不足。
- 优化建议：菜单项副文或确认框写清「只调整媒体库中的文件夹分组，不改动设备上的原文件」。
- 技能依据：ux-writing（Consequence clarity）、ux-review

---

### 检查通过项

- 中英字符串资源完整性由 `StringResourceParityTest` 守护，本次扫描中 `values/` 与 `values-en/` 键数量一一对应。
- 几乎所有交互控件提供 `contentDescription` / `stateDescription` / `liveRegion`（如筛选芯片、播放器长按提示、HUD、更新状态），TalkBack 基础覆盖良好。
- 空态引导：首页空媒体库、目录不存在、播放历史为空、收藏为空、隐藏为空、扫描无媒体均有明确标题/描述/主按钮。
- 破坏性确认已覆盖：移除导入文件夹、清空最近播放、清空播放历史、清空搜索历史、移除所选媒体、删除标签/合并标签、清理失效媒体、恢复默认设置。
- 撤销已覆盖：目录批量移除媒体、播放历史移除条目、播放队列移除条目（弹层内）。
- 防重复提交已覆盖：导入、重命名文件夹/标题、标签写操作、批量标记、缓存清理、失效媒体扫描/移除、备份读写、更新检查/下载/安装、恢复默认设置、录屏授权链。
- 加载与慢状态：统一 `DelayedLoadingIndicator`（180ms 延迟 + 淡入）、骨架占位、导入/清理/更新进度文案、搜索 200ms 防抖。
- 播放生命周期：后台播放、自动画中画、PiP 隐藏控件、锁屏/返回键、定时停止渐弱、进度节流落盘、切集清理、播完自动下一集/结束页、错误重试与播放下一个、拔耳机暂停均已实现。
- 权限：媒体权限区分部分授权并有横幅引导；通知权限有应用内说明；录屏音频拒绝后降级仅录画面；首次更新安装有权限引导。
- 深链/分享/快捷方式/小组件：均有入口与失败 Toast/HUD；动态快捷方式最多 3 个并节流写入；小组件提供进度、剩余时间、播放/暂停与空态。
- 可访问性：绝大多数按钮 48dp；播放器进度条支持 TalkBack 直接 seek；弹层有 paneTitle/自动聚焦；大字号有四档并即时生效；退场/自动隐藏不阻塞任务。
- 主题与系统：9 套主题对比度经测试；跟随系统深浅即时刷新；启动窗口主题预加载防闪白；edge-to-edge 安全区统一。
- 隐私承诺与实现相符：无账号、无广告、无统计、allowBackup=false、备份/设置导出仅本地主动发起；媒体库备份不含文件名与路径。

---

<a id="domain-07-dsad-slop"></a>

# 07 · Unslop / 设计系统采用度 / 设计评论审计（一格 OneFrame Player）

- 审计日期：2026-12-17
- 审计方式：只读源码审阅（未运行 gradle / 未启动模拟器 / 未截图）；`node <unslop-anything>/skills/unslop-anything/scripts/detect.js app/src/main --platform mobile --json`（纯读脚本，无写入）
- 审计范围：`app/src/main/java/com/liyifan/oneframe/ui/**`、`app/src/main/res/**`、`docs/design-system.md`
- 基础采用度快照（近似值，不含 `ui/theme/` 与测试文件）：
  - 硬编码颜色：`Color(0x…)` 0 处；`Color.Black / Color.White / Color.Transparent` **80 处、14 个文件**（`PlayerControls.kt` 25、`HomeComponents.kt` 15、`PlayerScreenLayout.kt` 14 为前三热点）；`Color.kt` 中媒体覆盖层 token 仅 `PlayIconInk` 1 个。
  - 间距/尺寸：含数字 `.dp` 字面量 **约 240 行**（`48.dp` 87 处未引用 `AppComponentTokens.IconButtonSize` / `Spacing.s48`）；`.sp` 字面量 **0 处**（通过）；`RoundedCornerShape(...)` 字面量 **10 处**，出现 3dp / 8dp 非阶梯圆角。
  - 组件重复：`AlertDialog(` 16 处、`OutlinedTextFieldDefaults.colors(` 8 处、裸 `IconButton(` 约 42 处（`AppFocusIconButton` 仅 11 处调用）、搜索输入框 4 套、筛选/排序/菜单控件 4 套。
  - 文档同步度：`docs/design-system.md` 存在多处与代码不符（见 DSAD-16）。
- 条目数：SLOP 32 条 + DSAD 23 条 = 55 条。

---
- 状态：已修复（v0.9.9：合并/展开说明补充原文件不动）

## [SLOP-01] 浅色主题音频页的 72dp 白色主播放键与浅底几乎融为一体
- 优先级：P1
- 类别：对比度 / 主操作可见性 / 无障碍
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:395`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:424`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:325`
- 现状与影响：音频页以 `transparentBackground = false` 调用中心控制组，`primaryBackground` 固定为纯白，浅色主题（如锌白 `#FAFAFA`、宣纸 `#F2EDE2`）上白色圆与背景对比约 1.0–1.1:1，唯一描边是低对比 `appColors.outline`（约 1.4:1）。设计文档把「72dp 白色主播放键」当作全屏最亮的锚点，但在浅色音频页它几乎不可见，主操作失去焦点。
- 优化建议：非媒体暗底场景改用语义主色（`appColors.accent` + `onAccent`）或给白色按钮配 `controlBorder`/阴影；把「白圆主键」只限定在媒体覆盖层（`transparentBackground = true` 或视频暗底），由 token 决定而非场景硬编码。
- 技能依据：unslop-anything `reference/android.md`（Color roles，不用硬编码白；主操作权重）；nudge 第 9 条 Affordance、第 15 条 Accessibility（主按钮非文本对比 ≥3:1）；impeccable `reference/android.md`（Material color roles）。
- 验收：scripts/design-adoption-audit.py --check 通过 + 视觉核对记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [SLOP-02] 手机端缺少主导航栏，历史 / 收藏等目的地被藏在轨道和顶栏里
- 合并记录：已合并去重重复条目 RT-18, UX-05
- 优先级：P1
- 类别：平台导航（Android 原生适配）
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:189`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:259`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeNavigationRail.kt:27`
- 现状与影响：`NavigationRail` 仅在 expanded 宽度（≥840dp）渲染；手机宽度没有底部 `NavigationBar`，搜索 / 历史 / 收藏 / 设置分别散落在顶栏和「查看全部」文本按钮里，历史与收藏在空库或单屏下甚至没有可见入口。Android 用户预期顶部 3–5 个平级目的地以标签页或底栏常驻，这里需要先知道「轨道头部有查看全部」才能到达。
- 优化建议：手机 compact 宽度补 Material 3 `NavigationBar`（首页 / 历史 / 收藏 / 设置，3–5 项），expanded 宽度保留 rail；把「搜索」作为全局入口固定或放进顶栏唯一位置；导入保持为页面主操作而非导航目的地。
- 技能依据：unslop-anything `reference/android.md` Structure（Navigation bar for three to five top destinations）；nudge 第 14 条 Universal、第 6 条 Clarity；impeccable `reference/android.md`。
- 验收：scripts/design-adoption-audit.py --check 通过 + 视觉核对记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）


## [SLOP-03] 顶栏堆叠四个无文字图标按钮，主次操作失衡
- 合并记录：已合并去重重复条目 DS-43, SLOP-19
- 优先级：P1
- 类别：信息层级 / 顶部栏密度
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:195`（搜索、网络媒体、设置、导入）、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:347`（队列播放、搜索、排序、视图切换）
- 现状与影响：首页手机顶栏并列 4 个 icon-only 按钮，其中「导入」用 `accent` 突出，与另外三个同级图标竞争，且「网络媒体」入口用链条图标不易被理解；目录页顶栏同样塞入 4 个图标。用户要在无标签的图标间猜测功能，排序状态与当前视图也只能靠点开菜单确认，违背「一屏一个主焦点」。
- 优化建议：首页顶栏收敛为「搜索 + 设置」，导入作为页面内唯一主操作（空态主按钮 + 有内容时的单 FAB/主按钮）；网络媒体入口移入导入或播放器设置；目录页把排序/视图切换合并为一个「筛选与排序」菜单或底部弹层入口，减少顶栏到 2 个图标以内。
- 技能依据：unslop-anything `reference/tells.md`（too many controls / one primary action）；nudge 第 6 条 Clarity、第 9 条 Affordance、第 11 条 Efficiency。
- 验收：scripts/design-adoption-audit.py --check 通过 + 视觉核对记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）


## [SLOP-04] 强调色被当装饰色使用：入口图标、子文件夹、分组头、项目符号、小圆点
- 优先级：P1
- 类别：色彩角色 / 强调色纪律
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:121`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:174`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:825`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:92`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:268`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:157`、`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:317`
- 现状与影响：设计文档规定强调色只用于「主操作、选中态、进度、激活图标与主题选中边框」，但设置入口、子文件夹、文件夹分组头、导入文件夹图标、EmptyState 图标、关于页项目符号、Hero 标题前圆点都用了 `appColors.accent`。多个页面同时出现 5–8 处强调色，主操作不再跳出来，也强化了「到处点缀」的 AI 生成感。
- 优化建议：装饰性图标一律改用 `textSecondary` / `textTertiary`；强调色只保留在可点击主操作、选中态、进度与当前激活状态；同步把文档 `docs/design-system.md:122` 的清单当作唯一准入表并在门禁中限制新用法。
- 技能依据：nudge 第 3 条 Color（颜色不能同时是装饰与行动）、第 9 条 Affordance、第 12 条 Restraint；unslop-anything `reference/styles/material-you.md`（primary 只给一个填充主操作与选中态）。
- 验收：scripts/design-adoption-audit.py --check 通过 + 视觉核对记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.4）


## [SLOP-05] 「所有分组都装进 1dp 灰边圆角卡片」呈模板化新默认外观
- 优先级：P1
- 类别：表面语言 / 模板感（new default）
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:512`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:309`、`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:247`、`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsComponents.kt:138`、`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:173`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:226`
- 现状与影响：源码中 15 处内联 `Surface(shape = shapes.medium, color = surface, border = BorderStroke(1.dp, borderSubtle))`，设置页单页可同时出现十余张同款卡片，首页文件夹、关于页、标签行、隐藏行、导入分组全部套同一张 12dp 圆角+1dp 灰边卡片。这正是 unslop「新默认」清单里的「everything on off-white, every group in a rounded card with a 1px gray border」，看起来干净但换到任何效率工具都成立，缺少本产品的放映厅/编辑感。
- 优化建议：把设置页改为 M3 `ListItem` 直接排在 `surface` 上，用分组标题与间距分组；仅让独立内容（封面卡、主题预览卡、Hero）保留卡片；统一用 `AppCard` token 组件而不是每处手写 Surface；弱化大面积 1dp 描边，改用 `surface/surfaceElevated` 色阶分层。
- 技能依据：unslop-anything `reference/tells.md` §6（new default：rounded card + 1px gray border）；material-you.md Do（Lists as ListItem rows on the surface；Don't put every row in a card）；nudge 第 7 条 Precision、第 12 条 Restraint。
- 验收：scripts/design-adoption-audit.py --check 通过 + 视觉核对记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.4）


## [SLOP-06] 图标加着色圆角方块的「每行一个图标瓦片」模板感
- 优先级：P2
- 类别：图标容器 / 模板感（icon-tile）
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:84`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:260`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:442`（detector `icon-tile` 命中）、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:501`
- 现状与影响：子文件夹网格卡/列表行、导入文件夹行、直属媒体行都在每行/每格开头放一个 32–40dp 着色圆角方块再嵌图标。这是 unslop 明确点名的生成式模板；同时在列表行里方块占据视觉重量，压缩了名称与元信息空间。
- 优化建议：列表行内图标直接内联用 `textSecondary` 着色，不带底色方块；仅保留真正承载图像语义的方块（空态 56dp 容器、专辑封面以外的真实缩略图）。网格卡的子文件夹可用更小的裸图标或统一样式而非统一瓦片。
- 技能依据：unslop-anything `reference/tells.md` §6 `icon-tile` 与 detector 报告；nudge 第 13 条 Visuals、第 12 条 Restraint。
- 状态：已修复（v0.9.9：移除各行图标瓦片模板）

## [SLOP-07] 装饰性圆点无状态语义（关于页项目符号、首页 Hero 圆点）
- 优先级：P2
- 类别：装饰 / 状态编码（status-dot）
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:312`（`BulletLine` 每行 4dp accent 圆点）、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:153`（6dp accent 圆点）
- 现状与影响：detector 报出 2 处 `status-dot`。关于页的隐私条款每行前都有 accent 圆点，只是项目符号却使用「行动/状态色」；首页 Hero 标题前的圆点也不表达可操作状态（文档称其为「状态圆点」）。圆点既没携带用户可操作信息，又消耗强调色预算。
- 优化建议：关于页项目符号改用 `textTertiary` 小圆点或直接用 `bodySmall` 行距+无符号列表；Hero 圆点删除，或改成带文字的状态标签（如「继续观看」文本本身已足够）。
- 技能依据：unslop-anything `reference/tells.md` §6 `status-dot`（仅真实状态且不靠颜色单独表达才保留）；nudge 第 3 条 Color、第 12 条 Restraint。
- 状态：已修复（v0.9.8：关于页改文本项目符号去除装饰圆点）

## [SLOP-09] 选中态与圆角 / 描边值碎片化（1.5dp、2dp、50% alpha、3dp、8dp）
- 优先级：P2
- 类别：形状 / 状态视觉一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:155`（2dp）、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:352`（1.5dp）、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:461`（1.5dp）、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:298`（accent 50%）、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:365`（2dp）、`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:379`（3dp 圆角）、`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:314`（8dp 圆角）
- 现状与影响：同一个「已选中」语义在网格卡用 2dp 实色描边、列表行用 1.5dp、当前文件夹卡用 accent 50% 描边、主题卡用 2dp、图标样式卡用 2dp；拖拽气泡/进度条又出现 3dp、6dp、8dp 圆角，超出 `AppShapes` 的 6/10/12/16/24 阶梯。跨页面的选中反馈不能形成统一肌肉记忆。
- 优化建议：把「选中描边宽度/颜色/容器色」定为 `AppColors` + `ComponentTokens` 的 `SelectionBorderWidth`/`SelectionBorderColor`；删除 1.5dp/1.45 alpha 等一次性值；所有圆角改走 `MaterialTheme.shapes` 或补入 `AppShapes` 阶梯。
- 技能依据：nudge 第 8 条 Order（one-off stroke 应对齐已有值；圆角只用少数几档）；unslop-anything `reference/tells.md` §6 `token-sprawl`。
- 状态：已修复（v0.9.33 复核：ComponentTokens.kt:43-46 定义 SelectionBorderWidth/Compact；FolderMediaGridTile/ImportComponents/SettingsComponents 等改用 token，RoundedCornerShape 数字字面量清零）

## [SLOP-10] 进度条五套实现，高度 / 圆角 / 配色规则不一
- 优先级：P2
- 类别：组件一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaBadges.kt:52`（4dp 无圆角）、`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:252`（4/6dp 轨道）、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:473`（2dp 常驻条）、`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:322`（4dp 圆角 4dp）、`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:378`（6dp 圆角 3dp）
- 现状与影响：进度类组件出现 5 个独立实现与 4 种视觉规格；更新卡片与更新横幅同页出现 6dp/3dp 与 4dp/4dp 两种进度条；`PlaybackProgressBar` 用 `isLight` 决定白/强调色，而 `overlayAccent(true)` 已有现成工具函数却未复用。用户看到的进度表达不统一，维护上也容易再分叉。
- 优化建议：定义一个 `AppLinearProgress` 基础组件与高度/圆角 token（如 `ProgressHeight` 4dp / `ProgressThin` 2dp、`shapes.extraSmall`），`PlaybackProgressBar`、更新进度条、常驻细条全部复用；颜色改走 `appColors.overlayAccent(darkBackground = true)`。
- 技能依据：nudge 第 8 条 Order、第 4 条 Communication（format fits content）；design-system-adoption Phase 4（≥3 次重复模式应成为组件）。
- 状态：已修复（v0.9.33 复核：MediaBadges.kt:59-130 AppLinearProgress 统一进度条与 ProgressHeight/ProgressThinHeight token；UpdatePrompt.kt:777/950、HomeRails/HomeComponents 已迁移）

## [SLOP-11] 加载指示器六种尺寸与线宽各自为政
- 优先级：P2
- 类别：组件一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppButtons.kt:94`（18dp/2dp）、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:381`（20dp/2dp）、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:526`（12dp/1.5dp）、`app/src/main/java/com/liyifan/oneframe/ui/components/DelayedLoadingIndicator.kt:37`（40dp/3dp）、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:337`（44dp 默认线宽）
- 现状与影响：按钮内转圈、文件夹扫描、文件夹菜单项扫描、全局延迟加载、播放器缓冲、对话框内转圈各写一套尺寸与 `strokeWidth`（1.5 / 2 / 3 / 默认 4dp），其中 12dp/1.5dp 几乎看不清。视觉节奏不统一，大字号与低端屏下的表现不可预期。
- 优化建议：收敛为 `AppSpinner(size = Small/Medium/Large, strokeWidth = …)` 单一组件，尺寸与线宽引用 `AppIconSize` 与 `ComponentTokens`；删除各处内联 `CircularProgressIndicator` 参数。
- 技能依据：nudge 第 8 条 Order、第 13 条 Visuals（图标/元素统一尺寸与风格）；design-system-adoption Phase 4。
- 状态：已修复（v0.9.9：加载指示统一 AppSpinner）

## [SLOP-14] 网络媒体弹窗用居中 AlertDialog 承载长表单 + 可滚动历史列表
- 优先级：P2
- 类别：弹层选型 / 平台习惯
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:133`、`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:146`
- 现状与影响：输入 URL、说明、帮助文案、最近/收藏可滚动列表、操作按钮全部塞进 `AlertDialog`。Alerts 适合打断式决策，不适合输入 + 列表探索；小屏/大字号下内容被限制在居中窄框，历史列表滚动体验差，也偏离「弹层任务走 `ModalBottomSheet` 或页面」的文档约定。
- 优化建议：改为 `ModalBottomSheet`（含 IME 避让）或独立路由页面，历史列表用 `LazyColumn`；仅保留一个 URL 输入 + 主「播放」按钮作为主操作。
- 技能依据：unslop-anything `reference/android.md` Controls（dialogs only for decisions that must interrupt）；`reference/tells.md` §3（centered modals for tasks that belong in a sheet）；nudge 第 14 条 Universal。
- 状态：已修复（v0.9.9：网络媒体表单改 ModalBottomSheet 整体滚动）

## [SLOP-21] 历史页统计摘要用两行元信息句堆叠 5 个数字，难扫读
- 优先级：P2
- 类别：内容排版 / 信息格式
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:343`、`app/src/main/res/values/strings_history.xml:22`、`app/src/main/res/values/strings_history.xml:23`
- 现状与影响：摘要卡把「共 N 条记录 · 已看完 N · 观看中 N」「累计观看 X · 收藏 N」压成两行小字，5 个指标横向串排且用「 · 」分隔。用户无法一眼比较或抓重点，屏幕宽度变化时还会整段换行；这也落入「stat row of three numbers + meta joined with middle dots」的模板观感。
- 优化建议：改为 2–3 个数字优先的指标块（大号等宽数字 + 小标签，如「已看完 / 总数」「累计观看」），或只保留最有用的一项摘要，其余放筛选芯片计数；避免句子式串排。
- 技能依据：nudge 第 4 条 Communication（格式匹配内容，列表/卡片便于扫读）、第 1 条 Typography（层级最多三档）；unslop-anything `reference/tells.md` §6（stat row / template-punctuation）。
- 状态：已修复（v0.9.6：历史统计摘要改三块指标）

## [SLOP-22] 多处用「 · 」拼接元信息，读起来像网页元标签
- 优先级：P2
- 类别：文案 / 信息表达
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:298`、`app/src/main/java/com/liyifan/oneframe/ui/player/QueueSheet.kt:163`、`app/src/main/java/com/liyifan/oneframe/ui/player/QueueMediaInfoSection.kt:476`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:420`
- 现状与影响：文件夹计数、队列模式说明、技术信息、外挂字幕标签都用「 · 」拼成一行字符串。元信息串在窄屏上容易被截断成不完整片段，视觉上像网页面包屑/模板标签；对屏幕阅读器也少了语义停顿。
- 优化建议：用独立小标签、换行分行或真正的列表项表达多个属性；同一行最多两个属性，并明确标签词（如「视频 12」而非「视频 12 · 音频 3 · 文件夹 2」长串）；字幕/音轨语言与文件名分两行显示。
- 技能依据：unslop-anything `reference/tells.md` §6 `template-punctuation`（middle dots joined meta）；nudge 第 4 条 Communication。
- 状态：已修复（v0.9.8：清理所有权内中点拼接元信息）

## [SLOP-23] 导入扫描失败空态的唯一重试操作是次按钮，主次权重倒置
- 优先级：P2
- 类别：操作层级 / 错误恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:338`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:343`
- 现状与影响：错误态 `EmptyState` 把 `AppSecondaryButton` 作为唯一操作（与其他空态/错误态使用主按钮不一致），主操作视觉权重不足；图标容器用 `appColors.error.copy(alpha = 0.12f)` 临时混色，与 `EmptyState` 默认容器规则/其他错误态可能不一致。
- 优化建议：错误恢复的唯一主操作改为 `AppPrimaryButton`「重试」；为错误容器新增 `errorContainer` 语义 token（不透明色板值）并在 EmptyState 统一使用；图标改用 `AppIcons.ErrorOutline` 与错误色。
- 技能依据：nudge 第 8 条 Order（action weight match consequence）、第 9 条 Affordance（forward progress strongest）；material-you.md（error/errorContainer token）。
- 状态：已修复（v0.9.6：导入扫描失败空态改错误图标与主按钮重试）

## [SLOP-24] 关于页同一个 GitHub 仓库出现链接与按钮两个重复入口
- 优先级：P2
- 类别：冗余操作 / 无障碍
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:214`、`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:234`
- 现状与影响：同一段内容里先给 `LinkAnnotation` 可点击 URL 文本，下面又放一个 `AppSecondaryButton`「在浏览器中打开 GitHub 仓库」，两者打开同一个 `REPOSITORY_URL`。重复按钮占用空间并让用户犹豫，且链接文字很小、按钮却是次按钮样式，视觉层级打架。
- 优化建议：二选一：保留一个可复制文本的 URL 行 + 一个主/次按钮，删除可点击链接；或只留按钮。URL 文本保留可选中复制即可。
- 技能依据：nudge 第 9 条 Affordance、第 11 条 Efficiency；unslop-anything `reference/tells.md` §6（duplicate buttons doing the same job）。
- 状态：已修复（v0.9.8：核验关于页仅保留单一下载入口）

## [SLOP-25] 播放队列弹层嵌套滚动容器（`verticalScroll` 内嵌 `LazyColumn` 限高 300dp）
- 合并记录：已合并去重重复条目 FT-102, FT-26
- 优先级：P2
- 类别：布局 / 滚动行为 / 性能
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/QueueSheet.kt:83`、`app/src/main/java/com/liyifan/oneframe/ui/player/QueueSheet.kt:213`、`app/src/main/java/com/liyifan/oneframe/ui/player/QueueSheet.kt:216`
- 现状与影响：整个弹层 Column 使用 `verticalScroll`，内部队列列表又是 `LazyColumn` 且 `heightIn(max = 300.dp)`。同方向嵌套滚动在 Compose 中会产生手势竞争与测量问题，300dp 固定上限在大字号/小屏下会截断行或让列表区过窄；也为后续内容增长埋下性能隐患。
- 优化建议：整个弹层改为单一 `LazyColumn`（头部项 + 队列 `items`），移除内部固定 300dp 高度与 `verticalScroll`；弹层高度交给 `ModalBottomSheet` 与内容自适应，并确保「完成/关闭」操作固定可见。
- 技能依据：ui-ux-pro-max `jetpack-compose.csv` #29 Avoid nested scroll containers（High）、#28 Prefer LazyColumn over Column scroll；unslop-anything detector `unvirtualized-list`。
- 状态：已修复（v0.9.7：播放队列弹层移除嵌套滚动容器）

## [SLOP-26] 标签空态文案叙述界面位置（「在上方输入名称…」）
- 优先级：P3
- 类别：文案（narrated UI）
- 证据：`app/src/main/res/values/strings_tags.xml:8`、`app/src/main/res/values-en/strings_tags.xml:8`
- 现状与影响：空态说明「在上方输入名称创建标签，之后可在目录多选中为媒体添加或移除标签」在向用户描述界面布局（above），屏幕阅读器顺序或布局变化时「上方」可能不再成立；detector 亦命中 `narrated-ui`。后半句还在描述未来才可用的功能。
- 优化建议：改为结果导向短句：「创建标签后，可在目录多选里为媒体归类。」省去方位词与操作指引；输入框自身的 placeholder 已说明如何创建。
- 技能依据：unslop-anything `reference/tells.md` §7 `narrated-ui`；nudge 第 4 条 Communication。
- 状态：已修复（v0.9.7：标签空态文案改为结果导向短句）

## [SLOP-27] 通用读取失败英文文案仍为含糊的「There was a problem…」
- 优先级：P3
- 类别：文案（错误提示）
- 证据：`app/src/main/res/values-en/strings_player.xml:54`（`player_error_read_failed`）
- 现状与影响：detector 命中 `oops-error`：「There was a problem reading the media. Please try again.」未说明是权限、文件损坏还是解码失败，只给泛化重试；对比同文件其他错误已区分文件不可用、格式不支持、文件不存在。虽界面上有「重试播放」按钮，但用户无法判断重试是否有意义。
- 优化建议：补充可行动原因（如「无法读取此媒体，文件可能已损坏或位于不可访问的存储」），并保留重试按钮；如已有错误详情 `detail`，在展开区显示原始错误。
- 技能依据：unslop-anything `reference/tells.md` §7 `oops-error`；nudge 第 4 条 Communication、第 16 条 Responsibility。
- 状态：已修复（v0.9.7：通用读取失败英文文案去含糊表述）

## [SLOP-28] 33 处内联 `FontWeight` 覆盖标题 / 按钮字重，绕过 AppTypography
- 优先级：P3
- 类别：排版 token 采用度
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:86`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:139`、`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:143`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:706`、`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:396`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:162`
- 现状与影响：`Text` 已继承 `labelLarge`（SemiBold）或 `bodyMedium`，但大量弹窗按钮/标题又手写 `fontWeight = FontWeight.SemiBold/Medium`，全源码 25 处 `FontWeight.` 中 22 处在 `ui/theme` 之外。这既与 typography token 重复，也让以后调整字重规则需要逐文件改。
- 优化建议：删除冗余 `fontWeight`，按角色改用 `MaterialTheme.typography.labelLarge/titleSmall`；如确有按钮强调样式，新增 `AppTypography.buttonEmphasis` 或组件封装，禁止页面级 `FontWeight` 覆盖。
- 技能依据：ui-ux-pro-max `jetpack-compose.csv` #34 No hardcoded text style、#22 Design system；design-system-adoption Phase 2（font weight 采用度）。
- 状态：已修复（v0.9.8：移除所有权内内联 FontWeight）

## [SLOP-29] 卡片内缩略图自带 1dp 描边，形成「卡中卡」双重轮廓
- 优先级：P3
- 类别：精度 / 克制
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaThumbnail.kt:68`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:612`
- 现状与影响：`MediaThumbnail` 无条件添加 1dp `borderSubtle` 描边。放在带 1dp 描边的 `FolderTile` 卡片内（封面拼图）或已带选中描边的网格卡里时，出现外层卡片描边 + 内层缩略图描边 + 拼图四格各自的描边/接缝，细节显脏；在图片本身有浅色内容时还会切出硬边。
- 优化建议：为 `MediaThumbnail` 增加 `showBorder: Boolean = true`，卡片或封面拼图内关闭描边并依赖卡片裁切；只在裸缩略图（列表行、轨道）保留 1dp 发丝描边。
- 技能依据：nudge 第 7 条 Precision（borders after space/surface；as light as possible）、第 12 条 Restraint。
- 状态：已修复（v0.9.9：卡片内缩略图关闭双层描边）

## [SLOP-31] 底部弹层拖拽条使用 `controlBorder`，与文档「拖拽条 outline」冲突且语义错位
- 优先级：P3
- 类别：语义 token 误用 / 文档漂移
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:116`、`docs/design-system.md:274`
- 现状与影响：`controlBorder` 的语义是「交互控件描边，对表面 ≥3:1」，被用来画 `BottomSheetDefaults.DragHandle`（纯装饰拖动指示），对比度过强、抢视觉；而文档 §6.7 写的是拖拽条 `outline`。语义 token 被跨角色借用，后续调 `controlBorder` 会误伤弹层外观。
- 优化建议：新增 `dragHandle` token（取 `outline` 或 `textTertiary` 降一档）并统一应用到所有 `ModalBottomSheet`；同步修正设计文档与 `PlayerSheets.kt` 头注释。
- 技能依据：docs/design-system.md §1.4/§2.1（语义 token 按角色使用）；nudge 第 3 条 Color（structural vs interactive）。
- 复核补回（R2A）：来源 DS-60——次按钮文档仍写 `outline`，代码已用 `controlBorder`；本条的拖拽条文档修正之外需同步该处。
- 合并记录：原 DS-60 的拖拽条部分已并入。
- 状态：已修复（v0.9.7：底部弹层拖拽条改用 outline 语义色）

## [DSAD-02] 约 240 行 `.dp` 字面量，`48.dp` 出现 87 次未走 token
- 优先级：P1
- 类别：设计系统采用度 · 间距/尺寸
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:365`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:354`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:379`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:155`、`app/src/main/java/com/liyifan/oneframe/ui/components/MediaStatusIndicators.kt:79`、`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:327`
- 现状与影响：主题目录外包含数字 `.dp` 的源码约 240 行；`48.dp` 87 处（热点：`FolderControls.kt` 9、`FavoritesFilterControls.kt` 8、`PlayerControls.kt` 7、`QueueMediaInfoSection.kt` 6、`HomeComponents.kt` 5、`HistoryRowMenu.kt` 5），没有引用已有的 `AppComponentTokens.IconButtonSize` / `Spacing.s48` / `AppSettingsLayout.entryRowMinHeight`。另有 2dp（`MediaStatusIndicators.kt:79,100,138,146,172,180,199`）、1.5dp（`FolderMediaItems.kt:352,461`）、26/30dp 主题缩略线条（`SettingsComponents.kt:445,474`）等偏离 4dp 网格的值。
- 优化建议：先补 `AppComponentTokens.TouchTarget`、`IconButtonSize`、`PlayerPrimaryButtonSize`、`PlayerStepButtonSize`、`BadgePaddingVertical` 等语义 token，再批量替换 48dp/52dp/72dp 与徽标内边距；禁止页面直接用裸 dp 做内边距/触控尺寸；加 Lint/测试只允许 `Spacing`/`AppSpacing`/`AppComponentTokens`/`AppList`/`AppCard`。
- 技能依据：design-system-adoption Phase 2/Phase 5（ratchet lint）；docs/design-system.md §1.1 第 4 条（4dp 网格）；nudge 第 2 条 Grids、第 8 条 Order。
- 验收：docs-gate.py 通过 + 设计文档与代码同构核对记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.9：ui 源码裸 dp 235 处全部替换为 50 个语义 token，theme 包外 0 处；新增纯 JVM 门禁测试禁止 theme 外 dp 字面量）

## [DSAD-08] 媒体行 / 卡片在 6 个页面重复实现（缩略图+时长+进度+标题+元信息）
- 优先级：P2
- 类别：设计系统采用度 · 候选组件
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:190`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:205`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:358`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:120`、`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:473`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:606`
- 现状与影响：最近播放卡、收藏卡、收藏行、目录列表行、搜索结果行、历史行各自拼装「112×63 或 16:9 缩略图 + DurationBadge + PlaybackProgressBar（统一写 `trackColor = Color.Black.copy(alpha = 0.4f)`）+ 标题/元信息 + 进度文案」，样式差异（行内间距、字号、是否显示标签）靠复制维护，一处调整要同步 6 个文件。
- 优化建议：沉淀 `AppMediaRow`（列表行）与 `AppMediaCard`（轨道/网格卡）两个布局组件，接收 `title/meta/progress/badges/trailing` 插槽与尺寸 variant；进度轨道颜色由组件内部取 `MediaOverlayTokens`，页面不再传 `Color.Black.copy(...)`。
- 技能依据：design-system-adoption Phase 4（出现 ≥3 次的 UI 模式应成为组件）；jetpack-compose.csv #33；nudge 第 8 条 Order。
- 状态：已修复（v0.9.47 目录媒体行改用共享 MediaListRow，新增 AppMediaCard 供目录网格卡与首页轨道卡复用）

## [DSAD-09] 进度比例公式重复出现在 6 个页面
- 优先级：P2
- 类别：设计系统采用度 · 重复逻辑
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:160`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:244`、`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:193`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:135`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:321`、`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:105`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:428`
- 现状与影响：`(positionMs.toFloat() / durationMs).coerceIn(0f, 1f)` 在 7 处重复，`HomeComponents.kt:159` 还有第 8 份；而 `HistoryPolicy.progressFraction` 已存在（`HistoryScreen.kt:460` 正在使用），其余页面没有复用。若未来进度定义变化（如忽略未开始/已看完阈值）会出现多处不一致。
- 优化建议：统一调用 `HistoryPolicy.progressFraction`（或提升为 `MediaProgressPolicy`），并提供 `MediaItemEntity.progressFraction()` 扩展；页面只消费结果，不内联公式。
- 技能依据：design-system-adoption Phase 4（重复模式抽公共）；nudge 第 8 条 Order；项目规范 DRY。
- 状态：已修复（v0.9.35 六页统一复用 progressFraction）

## [DSAD-10] 图标按钮与焦点环实现 4 套，`indication = null` 手绘焦点 7 处
- 优先级：P2
- 类别：设计系统采用度 · 组件 fork
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppFocusIconButton.kt:21`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:295`（私有 PlayerIconButton）、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLockOverlay.kt:67`（PlayerLockEntryButton）、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheetCommon.kt:47`、`app/src/main/java/com/liyifan/oneframe/ui/player/SpeedSheets.kt:261`、`app/src/main/java/com/liyifan/oneframe/ui/player/BrightnessTimerSheets.kt:390`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLockOverlay.kt:80`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLockOverlay.kt:167`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLockOverlay.kt:218`
- 现状与影响：存在 `AppFocusIconButton`、`PlayerIconButton`、`PlayerLockEntryButton`、各弹层的 `SheetTextAction`/圆角按钮等 4 套图标或文本按钮实现，圆角焦点半径各自手填 6/24/26/28/32/36dp；`PlayerSeekBar` 等又用默认 12dp 焦点环。焦点环对圆角与尺寸不匹配时，TV 遥控与键盘焦点的观感不统一，新增按钮时容易漏套焦点环。
- 优化建议：以 `AppFocusIconButton` / `AppButton` 为唯一入口，增加 `shape` 参数自动推导焦点圆角；移除 `PlayerIconButton` 与 `PlayerLockEntryButton` 的重复实现，或在内部委托统一原子组件；禁止页面直接写 `indication = null`。
- 技能依据：design-system-adoption Phase 3（forks）；jetpack-compose.csv #33；nudge 第 9 条 Affordance、第 8 条 Order。
- 状态：已修复（v0.9.33 复核：PlayerControls.kt:411-440 PlayerIconButton 与 PlayerLockOverlay.kt:79-119 PlayerLockEntryButton 均委托 AppFocusIconButton；全 ui 无 indication = null）

## [DSAD-12] 开关有 `ControlColors` token，Checkbox / RadioButton / Slider 配色仍散落内联
- 优先级：P2
- 类别：设计系统采用度 · 表单控件 token
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/ControlColors.kt:1`（仅 `appSwitchColors`）、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:320`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:420`、`app/src/main/java/com/liyifan/oneframe/ui/player/VolumeSheets.kt:142`、`app/src/main/java/com/liyifan/oneframe/ui/player/VolumeSheets.kt:327`、`app/src/main/java/com/liyifan/oneframe/ui/player/SpeedSheets.kt:176`、`app/src/main/java/com/liyifan/oneframe/ui/player/BrightnessTimerSheets.kt:123`、`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:480`（RadioButton 未定制色）
- 现状与影响：Switch 已收敛到 `ControlColors`，但 Checkbox 配色在导入页复制两遍，Slider 配色在 4 处手写（含 `boosted` 警告色分支），RadioButton 在其他主题色控制下用 M3 默认。控件激活色/轨道色/禁用色的规则无法保证一致（如 RadioButton 依赖 `colorScheme.primary` 而非 `appColors.accent`，虽 toColorScheme 已映射但仍绕开显式 token）。
- 优化建议：在 `ControlColors.kt` 增加 `appCheckboxColors()`、`appRadioButtonColors()`、`appSliderColors(warning = false)`，全部页面引用；为控件 token 增加单测断言激活/轨道/禁用色与主题一致。
- 技能依据：design-system-adoption Phase 2（采用度）与 Phase 5（ratchet）；docs/design-system.md §1.4 Component Token。
- 状态：已修复（v0.9.33 复核：ControlColors.kt:22-51 新增 appCheckboxColors/appRadioButtonColors/appSliderColors，ImportComponents/TagsScreen/VolumeSheets/SpeedSheets/BrightnessTimerSheets 全部引用）

## [DSAD-14] 系统表面图标（通知/磁贴/小组件）与 `AppIcons` 描边风格不统一，且 `AppIcons` 命名/路径混用
- 优先级：P2
- 类别：设计系统采用度 · 图标一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/AppIcons.kt:19`、`app/src/main/java/com/liyifan/oneframe/ui/theme/AppIcons.kt:22`、`app/src/main/res/drawable/ic_notification_oneframe.xml:8`、`app/src/main/res/drawable/ic_tile_playback.xml:8`、`app/src/main/res/drawable/ic_widget_play.xml:8`
- 现状与影响：设计文档声明「界面图标统一使用 Lucide 24dp 描边 ImageVector」，但通知栏与快捷设置磁贴图标是手写实心矢量（简单路径近似、圆角矩形用 A 弧拼接），小组件播放图标是实心红色三角；`AppIcons` 内部也混用 Material 命名（`PlayArrow`、`FastForward`、`ArrowBack`、`MoreVert`、`CheckBox`、`ViewAgenda`、`GridView` 等）和手工近似的路径（如 `AspectRatio`、`MoreVert` 的圆点用 arc 路径），与「lucide-static v0.468.0 严格生成」的头注释不完全一致。
- 优化建议：为系统表面（通知/磁贴/挂件）准备一套经主题着色的 Lucide 单色资产或使用 Android 自适应图标规范；统一 `AppIcons` 命名与来源清单（自动生成或保留生成脚本），避免手写路径漂移；设计文档如实注明哪些是品牌/系统专用资产。
- 技能依据：docs/design-system.md §1.3 禁止混用图标风格；material-you.md（Material Symbols one style）；nudge 第 13 条 Visuals（icons share one size/stroke/style）。
- 状态：已修复（v0.9.44 通知/磁贴/小组件图标统一为 24dp/2dp 描边体系并记录规范与例外）

## [DSAD-16] 设计系统文档与代码存在 6 处以上漂移
- 合并记录（R2）：已合并 R1F-05（R2E：设计文档 §9 漂移同段）
- 合并记录：已合并去重重复条目 DS-59, DS-60
- 优先级：P2
- 类别：文档与代码同构（GEB/设计事实源）
- 证据：`docs/design-system.md:122`（强调色清单）、`docs/design-system.md:206`（次按钮 outline）、`docs/design-system.md:244`（设置分组列 4 组）、`docs/design-system.md:253`（播放器顶栏按钮）、`docs/design-system.md:308`（写「8 套主题」）、`docs/design-system.md:329`（只系统弹层有阴影）、`app/src/main/java/com/liyifan/oneframe/ui/components/AppButtons.kt:134`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:782`（10 个 SettingsPage 枚举）、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:145`（顶栏实际为返回/全屏/画中画/设置/队列）、`app/src/main/java/com/liyifan/oneframe/ui/components/AppDropdownMenu.kt:32`（shadowElevation = 3.dp）、`app/src/main/java/com/liyifan/oneframe/ui/theme/Type.kt:45`（headlineMedium 26sp 未入文档表）
- 现状与影响：设计文档自称「唯一事实源」，但：① §2.2 强调色允许清单未覆盖代码中新增的入口图标/子文件夹/项目符号用法；② §5 说次按钮用 `outline`，代码用 `controlBorder`；③ §6.4 描述 4 组设置分组，实际是概览 + 9 个二级页（`SettingsPage` 共 10 态）；④ §6.5 播放器顶栏按钮清单与 `TopBarOverlay` 不一致；⑤ §9.1 写 8 套主题，实际 9 套；⑥ §9.4 写仅系统弹层有阴影，`AppDropdownMenu` 自设 3dp 阴影；⑦ §3 字体表漏列 `headlineMedium 26sp`。后来者按文档改代码会改错。
- 优化建议：把设计文档更新为与当前代码一致（校正清单/分组/按钮/主题数/阴影例外/字体表），并将文档中可机检的条目（主题数、token 表、按钮 border 角色、字体档位）接入 `DesignSystemGateTest` 或生成脚本；禁止文档保留已废弃约束。
- 技能依据：GEB 宣言（代码与文档两相同构、纯真相）；design-system-extract Phase 5（报告产品与自身规范的分歧）；design-system-adoption Phase 1（Locate the system）。
- 复核补回（R2）：R1F-05 §9 漂移：docs/design-system.md:324-325 字体档位 0.9/1.0/1.15/1.3 vs 文档 1.3/1.5/2.0；:308 Rounded 图标白名单已删（AccessibilityGateTest 现为 AppIcons-only）。
- 状态：已修复（v0.9.9：设计规范校正强调色清单、次按钮 controlBorder、设置 11 态、播放器顶栏、42 张基线、下拉菜单阴影例外与字体表）

## [DSAD-19] `AppTypography` 自定义 12 档与 Material 3 型阶偏移，文档漏列 `headlineMedium`
- 合并记录（R2）：已合并 DS-46（R2E：AppTypography 缺样式是角色折叠的子集）
- 优先级：P2
- 类别：Material 3 采用度 · 字体
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Type.kt:31`、`app/src/main/java/com/liyifan/oneframe/ui/theme/Type.kt:45`、`app/src/main/java/com/liyifan/oneframe/ui/theme/Type.kt:72`、`app/src/main/java/com/liyifan/oneframe/ui/theme/Type.kt:98`、`docs/design-system.md:130`
- 现状与影响：M3 标准 bodyLarge 为 16/24sp，代码为 15/22sp；titleLarge 20/26 而非 22/28；新增 `headlineMedium 26/32sp` 未写进设计文档字体表；`displayLarge/Medium`、`headlineLarge` 未定义，沿用 M3 默认（57/45/32sp），一旦 M3 组件使用这些角色会出现未预期的巨型字号，与自建文档型阶脱节。
- 优化建议：要么完整定义 `Typography` 所有 15 个角色并把文档表补全（含 headlineMedium），要么在文档明确「只允许使用已定义 12 档」并给未用角色设定安全值；将自定义偏移与 M3 规范的差异记录为品牌决策而非遗漏。
- 技能依据：material-you.md Type scale；impeccable `reference/android.md` Typography（Material type scale，never hand-pick）；docs/design-system.md §3。
- 复核补回（R2）：DS-46 AppTypography 缺 displayLarge/displayMedium/headlineLarge 三样式；门禁断言全部角色使用 AppFontFamily。
- 状态：已修复（v0.9.9：设计规范补全 15 档字体表与品牌偏移说明，AppTypography 全角色已定义并受门禁守护）

## [DSAD-20] Material 3 组件采用度低：按钮/芯片/行/搜索/导航均自建，Material You 只停留在配色层
- 优先级：P2
- 类别：Material 3 / Material You 采用机会
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/AppButtons.kt:65`、`app/src/main/java/com/liyifan/oneframe/ui/components/ChoiceChip.kt:38`、`app/src/main/java/com/liyifan/oneframe/ui/components/AppTopBar.kt:52`、`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:189`、`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:104`
- 现状与影响：全 `ui/**` 未使用 `Button` / `FilledTonalButton` / `OutlinedButton` / `ListItem` / `FilterChip` / `SegmentedButton` / `SearchBar` / `FloatingActionButton` / `NavigationBar`；`Surface` 自建按钮、自建 `ChoiceChip`、`Row` 自建列表行、`OutlinedTextField` 自建搜索框、顶部栏承担导航。Material You 目前只体现在调色板，平台组件的 state layer、disabled/elevation、无障碍语义、大字号适配都需要自己重新实现并持续维护。
- 优化建议：在保留「shadcn 表面语言（圆角/描边/无阴影）」的视觉前提下，改用 M3 组件 + 主题参数化（`Button(shape=shapes.small, colors=ButtonDefaults.buttonColors(...))`、`FilterChip`、`ListItem`、`NavigationBar`、`SearchBar`）；或至少让自建组件复用 M3 `ButtonDefaults`/`ChipDefaults`/`ListItem` 内部布局，减少自维护面积。先试点设置页列表与首页底栏。
- 技能依据：material-you.md Components（Jetpack Compose 指定组件清单）；impeccable `reference/android.md`（Material components）；design-system-adoption Phase 3（native re-implementations 统计）。
- 状态：已修复（决策/流程记录：`docs/architecture.md` 新增 ADR-DSAD-20，如实记录 M3 原语采用边界（Scaffold/Surface/Text/Icon/Switch/Slider/ModalBottomSheet/AlertDialog/Tooltip 等）、自建共享组件原因（统一焦点环与按压覆盖层、TV/键盘可达性、禁用 M3 ripple、跨页面一致性门禁）与 Material You 动态配色未启用理由及重新评估条件；核对当前底部/侧栏导航项均为自建 HomeNavigationBarItem/HomeNavigationRailItem，未使用 M3 NavigationBar/NavigationRail）

## [DSAD-21] `appColors.*.copy(alpha = …)` 11 处临时派生色，容器语义透明度未 token 化
- 优先级：P3
- 类别：设计系统采用度 · 颜色派生
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:259`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:298`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:445`、`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:219`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:343`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:245`、`app/src/main/java/com/liyifan/oneframe/ui/components/MediaThumbnail.kt:80`
- 现状与影响：`onAccentContainer.copy(alpha = 0.86f / 0.8f)`、`accent.copy(alpha = 0.5f / 0.16f)`、`error.copy(alpha = 0.12f)`、`surface.copy(alpha = 0.85f / 0.9f)`、`textTertiary.copy(alpha = 0.55f)` 共 11 处临时透明度。半透明叠加后的对比度不在 `PaletteContrastTest` 断言范围，浅深主题或高对比模式可能低于 4.5:1；透明度数值也各写各的。
- 优化建议：为这些角色补不透明容器 token（`errorContainer`、`accentSubtle`、`onAccentContainerMuted`、`thumbnailPlaceholder` 等），把 `0.86/0.8` 收敛为 `onAccentContainer` 的次级文字色，并在 `PaletteContrastTest` 对新 token 加成对断言。
- 技能依据：docs/design-system.md §2.2（对比度规则）；material-you.md（角色 token，error container）；design-system-adoption Phase 2。
- 状态：已修复（v0.9.44 展示用派生色收敛为显式 token 并由门禁禁止新增 copy(alpha)）

## [DSAD-22] 组件级局部常量遮蔽语义 token（6dp/12dp/76dp/黑色遮罩）
- 优先级：P3
- 类别：设计系统采用度 · 局部常量
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheetCommon.kt:28`、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:171`、`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:79`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:84`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLockOverlay.kt:64`
- 现状与影响：`SheetActionCornerRadius = 6.dp`、`GroupedCornerRadius = 12.dp`、`ScrubBubbleWidth = 76.dp`、`ControlBackground = Color.Black.copy(alpha = 0.56f)`、`LOCK_OVERLAY_AUTO_HIDE_MS` 等作为文件私有常量存在，与 `ComponentTokens`/`AppShapes`/`MotionDuration` 并行。它们没有名称冲突但绕开 token 层，后续主题/圆角统一时搜不到。
- 优化建议：把通用值上移至 `AppComponentTokens`/`AppShapes`/`MediaOverlayTokens`；仅保留真正只在该文件有意义的布局尺寸并加注释说明来源；`LOCK_OVERLAY_AUTO_HIDE_MS` 归入 `MotionDuration` 或 `PlayerTokens`。
- 技能依据：docs/design-system.md §1.4（禁止跳过 semantic/component 直接写魔法数）；design-system-adoption Phase 2。
- 状态：已修复（v0.9.33 复核：原局部常量已收敛到 AppComponentTokens/InteractionTiming（GroupedCardCornerRadius/ScrubBubbleWidth/LockAutoHideMs），无平行定义）

## [DSAD-23] Material You 动态中性色机会（仅作为可评估选项，需先过对比度门禁）
- 优先级：P3
- 类别：Material You / 品牌取舍
- 证据：`docs/design-system.md:345`（VIS-A23 决定不启用系统动态取色）、`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:93`、`app/src/main/java/com/liyifan/oneframe/ui/theme/Color.kt:251`
- 现状与影响：完全关闭动态取色是文档化决定（避免壁纸蓝/青与对比度风险），九套人工主题是品牌资产。不过 Material You 的「动态中性色」并不必须引入蓝/青：可以只把壁纸/系统色用于中性表面微调（surface/surfaceElevated 色相向当前主题 accent 靠拢），或提供「跟随系统动态色（仅中性色阶）」开关，让 Android 12+ 用户感到系统原生归属，同时不破坏无蓝红线和 `PaletteContrastTest`。
- 优化建议：作为可选实验（设置 → 外观 → 高级）：基于 `dynamicDarkColorScheme/dynamicLightColorScheme` 提取中性 surface/outline 并夹到当前主题 accent 色相，生成后必须通过 `PaletteContrastTest` 与 ΔL 门禁才生效；默认保持现有九套，并明确标注「实验」。若评估后仍不采纳，在设计文档记录具体原因即可。
- 技能依据：material-you.md Brand/Tokens（Dynamic color ask first，保留 fallback）；impeccable `reference/android.md` Color & theming；unslop-anything SKILL 规则（改视觉身份/新系统前先问）。
- 状态：已修复（v0.9.33 复核：docs/design-system.md:397 记录 VIS-A23 评估结论：不启用系统动态取色，保留九套人工校准主题并保留对比度门禁）

---

### 检查通过项（已核查且无需条目化的问题）

- **无蓝/青/紫模板色**：`Color.kt` 九套主题无一冷蓝/青/紫色相；默认主题不是模板紫（`Purple40/80` 不存在）；`PaletteContrastTest.kt` 源码包含九套调色板 AA 与非蓝相位断言（本次未运行测试，仅源码核查）。
- **无装饰渐变 / 渐变文字 / 玻璃 / 模糊**：全 `ui/**` 仅 4 处 `Brush.verticalGradient`，全部是媒体可读性遮罩；`DesignSystemGateTest.no_blur_or_glass_effects_in_ui` 门禁存在且源码无 `.blur(`。
- **字号全部走 sp 与 Typography**：主题外 `.sp` 字面量 0 处；时间/进度/倍速/计数均用 `.tabular()`（仅 `UpdatePrompt.kt:389` 一处原始 `fontFeatureSettings = "tnum"` 等价写法，纳入 DSAD/低优先即可）。
- **无卡片投影滥用**：全应用无自定义 `.shadow()`；仅 `AppDropdownMenu.shadowElevation = 3.dp` 属平台浮层阴影（与文档措辞不符已记入 DSAD-16）。
- **返回与预测式返回**：`AndroidManifest.xml:58` 开启 `enableOnBackInvokedCallback="true"`；`BackHandler` 仅用于多选/搜索/锁定/设置子页等有状态返回，未出现 `onBackPressed` 覆盖。
- **顶部安全区统一**：全 `ui/**` 无裸 `statusBarsPadding()`/`WindowInsets.statusBars`（仅 `AppWindowInsets.kt` 内部实现）；`AppTopBar`、播放器浮层、`UpdateStatusBannerHost` 均使用 `appTopSafeInsets()`；弹层用 `appSheetWindowInsets()`。
- **Snackbar 统一主题**：9 处 `snackbarHost` 全部使用 `AppSnackbarHost`，无裸 `SnackbarHost` 直出；`AppStatusMessage` 提供错误/警告图标+颜色双编码与 `liveRegion`。
- **空/加载/错误态齐备**：`EmptyState` 统一空态与错误态信息结构；`DelayedLoadingIndicator` 延迟 180ms 防闪烁；首页骨架屏不使用无限闪烁动画，天然兼容减弱动态。
- **减弱动态效果**：全部动画基于 Compose `tween`/`spring`/`AnimatedVisibility`，无自定义无限装饰动画；动画时长/缓动统一经 `MotionDuration/MotionEasing/MotionSpring`（门禁存在）。
- **文案本地化覆盖完整**：14 对 `values*/strings*.xml` 与 `values-en` 的 `<string>` 数量逐文件相等（例如 folder 170/170、player 325/325、settings 226/226）；中文/英文均无感叹号、emoji、营销口号。
- **触控目标与语义门禁**：`AccessibilityGateTest.kt` 覆盖 Icon `contentDescription` 与图标按钮可访问名称；`AppButtons` 加载态有 `stateDescription` + `liveRegion`；`AppTopBar` 返回按钮与主/次按钮热区为 48dp（`ChoiceChip` 44dp 例外已单列为 DS-35）。
- **面包屑（detector `breadcrumbs-in-app`）**：判为文件树目录浏览的合理层级导航（物理文件夹路径），每级 48dp、可横滚、自动滚到末尾；属于文件管理器常规模式，不要求删除，建议保留并在文档标注为对 unslop 规则的有意例外。
- **检测器 `unvirtualized-list` 命中**：`FolderTagDialog.kt:103`、`BrightnessTimerSheets.kt:77/203`、`SpeedSheets.kt:78`、`TrackSelectionSheet.kt:73`、`VolumeSheets.kt:74`、`TagsScreen.kt:455`、`NetworkMediaDialog.kt:146/243` 均为短固定列表（预设/档位/固定上限历史），非长列表，属规则误报；仅 `QueueSheet.kt:80/213` 的嵌套滚动为真实问题（已记入 SLOP-25）。
- **README/设计文档主色板与代码数值**：`docs/design-system.md` §2 表格中九套主题背景/表面/抬升/强调色值逐项与 `Color.kt` 对应调色板一致。

---

<a id="domain-08-rt"></a>

# 运行时取证清单（08-runtime）

- 取证日期：2026-12-17
- 目标包：`com.liyifan.oneframe`（最新 debug APK，v0.8.9 + b4a7e61）
- 设备：emulator-5554（1080x2400，density 420；展开宽度用 `wm density 200`；横屏 2400x1080）
- 证据目录：`build/checklist-runtime/`（截图、snapshot JSON、audit JSON）
- 说明：均为空库态 + 网络播放实测，未实际导入本地文件夹。模拟器设置已还原（font_scale 1.0、density 420、size 默认、user_rotation 0、night no），已执行 `agent-device close`。

## [RT-01] 搜索页输入框无可访问名称（上轮修复未生效）
- 优先级：P1
- 类别：无障碍 / 表单
- 证据：`build/checklist-runtime/17-search-empty.audit.json`（`text-field missing-name` @e27）、`17-search-empty.png`、`17b-search-typed.audit.json`、`17-search-empty.snapshot.json`（EditText 无 label，label 落在同级 View "Search media"）
- 现状与影响：Search 页 EditText 的 accessibility label 为空，文案 `Search media` 挂在与输入框同 rect 的兄弟 View 上，未合并进输入框；已输入时只读出值 `movie` 而无名称。TalkBack 聚焦输入框无法告知用途，audit 在空查询和已输入状态均报 missing-name，上轮修复未生效。
- 优化建议：将语义 label 绑定到同一个可编辑节点（`Modifier.semantics { contentDescription = ... }` 或 `TextField` 的 label/semantics 合并），不要拆成同 rect 兄弟节点；用 `agent-device audit` 回归。
- 技能依据：`agent-device`（accessibility）/ `dogfood`
- 复核修订（R1D）：当前 APK 仍报 `text-field missing-name`；`contentDescription` 落在 EditText 子节点而非可编辑节点，需合并语义到 EditText 本身并用 agent-device audit 回归。
- 验收：agent-device 运行时 audit 复测记录（截图/快照/日志）并有前后对比。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [RT-02] 网络播放弹窗 URL 输入框无可访问名称（上轮修复未生效）
- 优先级：P1
- 类别：无障碍 / 表单
- 证据：`build/checklist-runtime/18-network-dialog.audit.json`（`text-field missing-name` @e19）、`18-network-dialog.png`、`39b-font200-network-dialog.audit.json`
- 现状与影响：Play Network Media 弹窗内 URL EditText 无 label，`Network media URL` 仅是占位/兄弟节点；默认、出错与 2.0 字体下均报 missing-name。TalkBack 无法识别该字段。
- 优化建议：把 `Network media URL` 作为 TextField 的语义名称合并到可编辑节点，错误提示与 helper 通过 `error`/`supportingText` 提供。
- 技能依据：`agent-device`（accessibility）/ `dogfood`
- 复核修订（R1D）：仍报 `text-field missing-name`，原因同 RT-01（名称落在子节点）；软键盘弹出与 Gboard 场景同样复现。
- 验收：agent-device 运行时 audit 复测记录（截图/快照/日志）并有前后对比。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [RT-04] 文件夹搜索左上角返回按钮被命名为 Clear/Close Search，且与清除按钮重名
- 优先级：P2
- 类别：无障碍 / 命名一致性
- 证据：`build/checklist-runtime/15-folder-search.audit.json`（`Close Search` count=2：返回箭头与关闭图标 @e36/@e39）、`15b-folder-search-typed.audit.json`（`Clear Search` count=2：返回箭头 @e35 与输入框清除按钮 @e16）、`15b-folder-search-typed.png`
- 现状与影响：开启搜索后左上角返回箭头依次被命名 `Close Search` → `Clear Search`，与右上角关闭/输入框清除重名；TalkBack 列出多个同名按钮，用户无法判断哪个是返回上级。
- 优化建议：返回箭头固定命名 `Back` 或 `Back to Parent Folder`；输入框清除按钮命名为 `Clear search text`；关闭搜索图标命名 `Close search`。
- 技能依据：`agent-device`（accessibility）/ `dogfood`
- 状态：已修复（v0.9.6：目录搜索清除按钮与关闭搜索命名分离）

## [RT-05] Import Folder 子文件夹复选框无可访问名称
- 优先级：P2
- 类别：无障碍 / 控件语义
- 证据：`build/checklist-runtime/14-import-folder-browser.audit.json`（`checkbox missing-name` @e25、@e30）、`14-import-folder-browser.png`、`14b-import-folder-movies.audit.json`、`14c-import-folder-checked.audit.json`
- 现状与影响：根目录 `Current Folder` 行把文本合并成了带名称的 checkbox，但每个子文件夹行左侧 checkbox 是独立无名节点（`[checkbox] [unchecked]`），名称只在右侧行按钮上；TalkBack 无法知道"勾选的是哪个文件夹"。选中态 audit 仍报 missing-name。
- 优化建议：将 checkbox 与文件夹名绑定同一语义节点（`toggleable` + `mergeDescendants`，contentDescription 用文件夹名+"选择导入"），或把整行做成单个 checkbox 角色。
- 技能依据：`agent-device`（accessibility）/ `dogfood`
- 状态：已修复（v0.9.6：导入页复选框带文件夹名可访问名称）

## [RT-06] 网络播放最近记录操作按钮重名，缺少条目名上下文
- 优先级：P2
- 类别：无障碍 / 命名一致性
- 证据：`build/checklist-runtime/18-network-dialog.audit.json`（`Favorite` count=2、`Remove this entry` count=2）、`18-network-dialog.png`、`39b-font200-network-dialog.audit.json`
- 现状与影响：两条最近记录各有 `Favorite` 与 `Remove this entry` 按钮，audit 报 ambiguous-name；TalkBack 用户不知道收藏/删除的是哪条 URL。移除操作还涉及数据丢失但名称不带目标。
- 优化建议：命名包含条目名，如 `Favorite trailer.mp4`、`Remove trailer.mp4 from recent`；移除时考虑确认或撤销提示。
- 技能依据：`agent-device`（accessibility）/ `dogfood`
- 复核修订（R2D）：最近记录当前 3 条 audit 报 Favorite ×3 / Remove this entry ×3；重名数量随 MAX_RECENT 动态增长。
- 状态：已修复（v0.9.9：网络历史操作按钮描述含条目标题）

## [RT-07] 字幕设置中两个"Standard"单选同名
- 优先级：P2
- 类别：无障碍 / 命名一致性
- 证据：`build/checklist-runtime/09-Subtitles.audit.json`（`radio ambiguous-name`：`Standard` count=2 @e23/@e36）、`09-Subtitles.png`
- 现状与影响：Subtitle Size 与 Subtitle Position 各有 `Standard` 选项，语义上未带分组名，TalkBack 无法区分；1.0/1.5/2.0 字体下均复现。
- 优化建议：为单选组加分组语义（`selectableGroup` + 组标题）或把选项命名成 `Standard subtitle size` / `Standard subtitle position`。
- 技能依据：`agent-device`（accessibility）
- 状态：已修复（v0.9.33 复核：字幕大小/位置选项经 settings_option_content_description_format 加区块前缀（SettingsScreen.kt:863/985/1023、SubtitlePositionSection.kt:54）并带 selectableGroup）

## [RT-08] Advanced Settings 音轨/字幕语言选项 8 处重名
- 优先级：P2
- 类别：无障碍 / 命名一致性
- 证据：`build/checklist-runtime/09-Advanced_Settings.audit.json`（`Follow Default/Chinese/English/Japanese` 各 count=2，共 8 条）、`09-Advanced_Settings.png`
- 现状与影响：Preferred Audio Language 与 Preferred Subtitle Language 两组选项名称完全相同，无分组上下文；audit 报 8 条 ambiguous-name，TalkBack 无法判断当前调整的是音轨还是字幕语言。
- 优化建议：给每个分段组加组语义/collectGroup，或把选项名称加上前缀（Audio: Chinese / Subtitle: Chinese）。
- 技能依据：`agent-device`（accessibility）
- 状态：已修复（v0.9.33 复核：TrackSelectionSheet.kt:162-167/201-206 音轨/字幕组 selectableGroup + 组名 contentDescription；首选语言选项带分组前缀（SettingsComponents.kt:731））

## [RT-10] 系统字体放大 1.5/2.0 后分段选项缩成 1–3 个字母，不可用
- 优先级：P1
- 类别：无障碍 / 自适应布局
- 证据：`build/checklist-runtime/35b-font150-subtitles.png`（`Sta...`、`Extr...`、`Outl...`、`Tran...`）、`36-font150-advanced.png`（`Foll...`、`Chin...`、`Engl...`、`Jap...`）、`38b-font200-subtitles.png`（`S...`、`St...`、`La...`、`Ex...`、`No...`、`Ou...`、`Tr...`、`So...`）
- 现状与影响：系统字体 2.0 下 Subtitles 页面所有分段选项失去可读性（只剩首字母+省略号），Advanced 语言选项同样截断；属于大字号无障碍核心设置失效。
- 优化建议：分段控件在文字放大时自动换行（`FlowRow` / 2 列网格）或垂直列表，禁止依赖固定等分宽度裁切；补充 font_scale 2.0 截图回归。
- 技能依据：`agent-device`（accessibility large text）/ `android-emulator`
- 复核修订（R1D）：1.3 字号已开始截断（Stan.../Extra.../Tran...），1.5/2.0 更严重；问题集中在固定四等分/三等分行。
- 验收：agent-device 运行时 audit 复测记录（截图/快照/日志）并有前后对比。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [RT-14] 文件夹搜索结果面包屑层级错位堆叠、第二组缺根节点
- 优先级：P2
- 类别：视觉 / 信息层级
- 证据：`build/checklist-runtime/15b-folder-search-typed.png`、`15b-folder-search-typed.snapshot.json`
- 现状与影响：搜索 `Trip` 返回 2 条结果，画面显示 `内部存储`（整行）→ `Movies` → Trip 卡片 → `Music` → Trip 卡片，但第二个结果的根节点 `内部存储` 未重复显示；各层横条边框左右不齐、以缩进窄条堆叠，视觉上像 Music 挂在第一个 Trip 之下，层级关系难以辨认。
- 优化建议：每个搜索结果独立呈现完整路径（可一行 `内部存储 › Movies › Trip` 或统一卡片缩进+分隔），避免共享/缺失父级行与断裂边框。
- 技能依据：`dogfood`
- 状态：已修复（v0.9.7：导入搜索结果改为独立命中卡片展示完整路径）

## [RT-15] 展开宽度 NavigationRail 的 `Playback History` 标签贴边（x=0）
- 优先级：P3
- 类别：视觉 / 布局
- 证据：`build/checklist-runtime/02-home-empty-expanded-rail.png`、`02-home-empty-expanded-rail.snapshot.json`（label rect x=0 宽 119，rail 宽 120px @density 200）、`31c-theme-paper-cinnabar-home.png`
- 现状与影响：Rail 宽度仅 96dp，"Playback History" 文字几乎顶到屏幕最左 0px，左右无内边距；与其他标签留白不一致，浅色主题下更显拥挤。
- 优化建议：Rail 宽度按最长标签自适应（如 104–112dp）或对过长标签使用两行/更短文案（History）。
- 技能依据：`dogfood` / `android-emulator`
- 状态：已修复（v0.9.40 侧栏导航标签水平内边距与居中布局）

## [RT-16] 横屏下 NavigationRail 纵向溢出，Import Folder 入口被完全裁掉
- 优先级：P1
- 类别：布局裁切 / 功能可达性
- 证据：`build/checklist-runtime/43-landscape-home.png`、`43-landscape-home.snapshot.json`（`Settings` label 高 2px、`Import Folder` label 高 3px 被裁切）、`43-landscape-home.audit.json`（clickable small-target 80x37dp）
- 现状与影响：横屏（2400x1080，411dp 高）宽度触发 expanded 布局显示 NavigationRail，但 5 个导航项总高超过可用高度，最下方 Import Folder 完全掉出屏幕，且 Rail 不可滚动；顶栏在 expanded 下又不提供 Import 按钮，横屏空库用户无法从主界面导入文件夹。Settings 项也被截成 37dp 高并触发 audit 告警。
- 优化建议：Rail 在高度不足时支持垂直滚动或自动压缩间距/改图标模式；或高度不足时退回 bottom bar / compact 顶栏布局。
- 技能依据：`agent-device`（audit）/ `android-emulator`
- 复核修订（R1D）：横屏 2400×1080 仍裁掉 Import Folder（标签高 3px）且 Rail 不可滚动，顶栏 expanded 仅剩 Play Network Media。
- 验收：agent-device 运行时 audit 复测记录（截图/快照/日志）并有前后对比。
- 证据等级：静态扫描
- 状态：已修复（v0.9.1）


## [RT-17] 横屏下 Network Media 弹窗第二条最近记录被压成 1px 高
- 优先级：P2
- 类别：布局裁切 / 弹窗
- 证据：`build/checklist-runtime/45-landscape-network-dialog.png`、`45-landscape-network-dialog.snapshot.json`（@e35/@e36/@e37 rect 高度 0–1px）、`45-landscape-network-dialog.audit.json`（small-target 0.4dp / missing-name）
- 现状与影响：横屏时弹窗高度受系统视口限制，两条最近记录区域只保留了第一条，第二条标题/URL/收藏/删除按钮被压成 1px 不可见也不可点，audit 报 4 条 missing-name/small-target。
- 优化建议：弹窗内容整体可滚动（或限制最近列表高度并明确滚动区），保证条目最小 48dp 高度不被压缩；大高度不足时优先收缩说明区。
- 技能依据：`agent-device`（audit）/ `dogfood`
- 复核修订（R1D）：横屏弹窗仅首条可见，第二/三条被压成 0.4dp，audit 7 条告警。
- 状态：已修复（v0.9.6：网络媒体弹窗历史列表随正文整体滚动）

## [RT-19] 播放器关闭子面板后按系统返回出现全黑屏且后台继续播放（偶现）
- 优先级：P1
- 类别：播放器 / 稳定性
- 证据：`build/checklist-runtime/23b-after-player-back.png`（全屏纯黑、snapshot 仅 1 节点）、`build/checklist-runtime/player-black-episode-logcat.txt`（22:48:58 Press Back 后 MediaSession 仍 PLAYING 到 00:52 才 STOPPED）
- 现状与影响：网络播放 trailer.mp4（约 00:34）→ 打开 Player settings → Audio & Subtitles → 点 Done → 按系统 Back，界面变为全黑无任何控件（snapshot 1 节点），音频继续播放至结束（约 20 秒），结束后才重新出现 Playback Finished 浮层。再次常规 Back 复现未命中，判断为状态/动画竞争偶现；黑屏期间用户无退出或重播操作入口。
- 优化建议：梳理 player 子面板返回栈与系统 Back 回调（Done 后清理 back callback/状态），Back 应稳定回到媒体库或最小化小窗，绝不能保留无内容黑窗；加回归/D-pad 返回测试。
- 技能依据：`agent-device`（logs/screenshot）/ `dogfood`
- 验收：agent-device 运行时 audit 复测记录（截图/快照/日志）并有前后对比。
- 证据等级：静态扫描
- 状态：已修复（v0.9.4）


## [RT-20] About 页开源许可列表不完整且仓库缺少完整许可证文本
- 优先级：P3
- 类别：内容 / 信息完整
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:82-89,165-238` 仅列出 6 个组件（Kotlin / Coroutines、Jetpack Compose / Material3、Media3 ExoPlayer、Room、WorkManager、Navigation Compose）与 Apache-2.0；`app/build.gradle.kts（原引行号越界，已按当前源码移除行号）` 还依赖 core-ktx、core-splashscreen、lifecycle-*、activity-compose、media3-ui/session、work-runtime 等未列出；`strings.xml:48` 称完整许可证文本可在仓库中查看，但仓库根目录无 LICENSE / THIRD_PARTY_NOTICES 文件。原始「页面无许可证内容」经 R1D 复测撤回（LazyColumn 懒加载致滚动未生效，About 页实际有 Open-Source Licenses 区块）。
- 现状与影响：用户与合规审计无法从应用或仓库获得完整第三方许可文本，入口承诺与内容完整性不符。
- 优化建议：从 Gradle 依赖生成完整第三方许可清单/文本并入库，在 About 页展示与链接；或明确标注列表非完整并链接到仓库文件。
- 技能依据：`dogfood`、`ux-writing`、`design-system-adoption`；R1B/R1D 复核修订。
- 状态：已修复（v0.9.35 完整许可证全文与可聚焦许可清单）

## [RT-21] 搜索筛选芯片行默认宽度裁切 `Favorites Only`
- 优先级：P3
- 类别：视觉 / 布局
- 证据：`build/checklist-runtime/17b-search-typed.png`（右侧芯片显示 `Favorites On` 被屏幕边缘截断，无渐变/箭头的可滚动提示）
- 现状与影响：输入关键词后出现 5 个筛选芯片，横向排布在最右端被硬裁切，用户不易发现可横向滚动并可能误以为按钮残缺。
- 优化建议：使用可换行 `FlowRow`，或在滚动容器两端加渐隐/留白提示，并保证首尾项有滚动偏移。
- 技能依据：`dogfood`
- 状态：已修复（v0.9.8：搜索筛选芯片改 FlowRow 防裁切）

## [RT-22] 字体 2.0 下网络弹窗与搜索页排版拥挤、标题/说明多行挤压
- 优先级：P3
- 类别：自适应布局
- 证据：`build/checklist-runtime/39b-font200-network-dialog.png`（标题两行、`Recent & Favorites` 两行与 Clear recent 并排、文件名截成 `trailer....`/`ForBig...`）、`39-font200-search.png`（占位文字两行且光标停在首行中间）
- 现状与影响：虽然未溢出屏幕，但弹窗信息密度过高、URL/文件名几乎不可辨认；搜索框占位文字折行后出现多余竖线光标。
- 优化建议：大字号下弹窗改为全屏/底部 sheet 并允许滚动，列表项保留名称优先；输入框占位文案缩短或大字号自动缩为单行。
- 技能依据：`agent-device`（accessibility large text）
- 复核修订（R2D）：2.0 字号下 Network 弹窗标题/Recent 标题换行，第三条记录被纵向裁切并报 small-target 42.7dp/33.1dp。
- 状态：已修复（v0.9.33 复核：NetworkMediaDialog.kt:107 大字号/窄宽行操作堆叠、:328-329 与 :650-651 verticalScroll+imePadding，NetworkMediaDialogUxGateTest 覆盖阈值）

## [RT-23] 主要 CTA 按钮在无障碍树中角色为 group 而非 button
- 优先级：P3
- 类别：无障碍 / 控件语义
- 证据：`build/checklist-runtime/13-import-folder-flow.snapshot.json`（空态 Import Folder 为 hittable View/group）、`14c-import-folder-checked.snapshot.json`（`Import to Library` 在 `snapshot -i` 为 `[group]`）、`23c-after-player-back2.png` + 对应 `snapshot -i`（`Back to Library` / `Replay` 均为 `[group]`）
- 现状与影响：这些自定义主按钮可点击但没有 Button 角色，TalkBack 不会播报“按钮”，服务类型/外部辅助技术也无法按 button 定位核心导入与播放完成操作。
- 优化建议：统一在这类自定义按钮上声明 `Role.Button`（或用 Material Button semantics 封装），并让 audit/snapshot 回归确认角色为 button。
- 技能依据：`agent-device`（accessibility）/ `dogfood`

---

## 已验证修复项（上轮修复复核）

- 展开宽度空库已出现 NavigationRail（`02-home-empty-expanded-rail.png`）：含 Search Media / Playback History / Favorites / Settings / Import Folder，展开态顶栏保留 Play Network Media。
- 顶栏 4 个图标与空态 CTA 热区为 126x126px（48dp），首页 audit 无告警（`01-home-empty-phone.snapshot.json`）。
- Settings 各 `Show details` 信息按钮外层热区 126x126px（48dp），名称唯一（`Show details: Font Size` / `Show details: Follow System Theme` / `Show details: App icon`），展开后变为 `Hide details: ...`；点击不误触 SwitchRow（`05/06-appearance-*.png`、`05` audit 无 small-target）。
- SwitchRow 在 agent-device 逻辑快照中为单一节点 `[group] "Follow System Theme" [unchecked]`（`snapshot -i`），无重复开关节点；下层 UIAutomator 仍保留 row/text/info 子节点，但 info 按钮热区与命名独立正确。
- 其余 audit 干净页面：Settings 主页/Playback/Gestures/Screen & Background/Media Library/Software Update/About & Data/About OneFrame/History/Favorites/Player 控件；网络 URL 非 HTTPS 内联错误文案清晰有效（`18b-network-http-error.png`）。
- D-pad 焦点在首页顶栏、空态 CTA、Settings 列表、Appearance 主题卡片均有可见高亮/描边（`41/41b/41c/42d/42e-*.png`）。
- 浅色（Paper Cinnabar）与 AMOLED Black 主题切换正常，状态栏/导航栏对比正常，已还原 Zinc Dark。

## 未覆盖 / 限制

- 未实际导入本地媒体，媒体库有数据态、本地播放器进度/续播与 History/Favorites 有数据列表未验证。
- 未验证 Follow System Theme 跟随系统深浅色切换（仅确认默认独立主题与浅/深主题切换）。
- TalkBack 顺序为 audit 估算，未做真机手势朗读实测；系统字体的 1.5/2.0 仅截取关键页，横屏仅验证首页/Settings/Network 弹窗。
- 模拟器应用数据中保留了上轮与本次搜索历史（`test`、`movie`），未清空用户数据。

---

<a id="domain-09-pl"></a>

# 播放器与媒体子系统只读审计清单

> 审计日期：2026-12-17；范围：playback/**、ui/player/**、ui/components/Player*、recording/**、system/**、MainActivity/AndroidManifest 与相关 domain 策略/测试。只读审计，未修改源码、未运行 Gradle。
- 状态：已修复（v0.9.8：主次按钮与可点表面显式声明 Button 角色）

## [PL-01] 画中画退出后 PipModeState 可能残留 true，控制层与手势永久失效
- 优先级：P1
- 类别：画中画 / 全局状态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PipModeState.kt:27-29`、`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:77-83`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:126-130`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:308-311`
- 现状与影响：`isInPip` 只靠 `onPictureInPictureModeChanged` 写入单例对象；用户点画中画窗口关闭按钮直接 finish/销毁 Activity 时该回调可能不触发，`isInPip` 保持 true。之后再次进入播放页会同时命中 `controlsShown=false`、`enabled=!isInPip=false`，控制层与手势层全部不可用，且 `maybeEnterAutoPip` 里的 `isInPip` 永远为 true 导致自动画中画也被阻断，只能杀进程恢复。
- 优化建议：在 `MainActivity.onCreate/onResume/onDestroy` 以 `isInPictureInPictureMode` 校准写入 `PipModeState.setInPip(...)`，并在 `PipModeState` 提供 `reset()`；播放页使用 `isInPictureInPictureMode` 与 flow 的合并值作为唯一判据。
- 技能依据：compose-expert media3-compose（生命周期边界与状态所有权）；mobile-app-ux-auditor（中断/恢复一致性）。
- 复核备注：静态推断，需补复现步骤/录屏后再评估是否升 P0（R1E/R2A）。
- 验收：待复测（补 Perfetto/实测 profile 或稳定复现记录后复核；未复测不得关闭）。
- 证据等级：静态扫描（待复测）
- 状态：已修复（v0.9.0）


## [PL-02] 进度落盘使用 ViewModel 当前条目而非播放源条目，切集瞬间会写错条目进度
- 优先级：P1
- 类别：进度持久化 / 竞态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:230-237`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:288-293`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:289-299`
- 现状与影响：`recordPosition` 以 `_uiState.value.item` 作为写入 id，不接收播放器当前媒体或 `playRequestId`。`switchToIndex` 先改状态再等 Compose 重组取消旧 `LaunchedEffect`，旧媒体的 200ms 轮询若在窗口内触发，会把旧媒体的 `player.currentPosition` 写入新条目的 `positionMs`，造成续播进度污染；离开播放页的 `onDisposeCleanup` 同样存在该竞态。
- 优化建议：把 `recordPosition(itemId, positionMs, durationMs)` 改为显式传入快照所属 itemId（轮询闭包固定捕获 `itemId`），落盘前校验 `playRequestId` 与 `player.currentMediaItem` 一致；为切集竞态补单测。
- 技能依据：mobile-app-ux-auditor（进程/网络/中断恢复与数据一致性）；compose-expert media3-compose（观察 Player 合同）。
- 验收：对应 domain 单测或仪器测试通过 + 模拟器播放回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [PL-03] 外部媒体/网络直链重试后从头播放
- 优先级：P1
- 类别：外部媒体 / 续播
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:230-237`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:418-439`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:441-460`
- 现状与影响：`recordPosition` 对 `current.id <= 0L` 直接返回，`latestPositions` 从不记录外部条目（负 id 的网络直链与系统分享文件）。`retryCurrent` 优先读 `latestPositions`，取不到时回退到 `state.startPositionMs`（外部条目初始化恒为 0），网络抖动重试时用户已经看了很久的进度被清零。
- 优化建议：所有条目都更新内存 `latestPositions`，仅把数据库写入限制在 `id > 0`；外部条目同时保存内存级 `durationMs` 供 `retryCurrent` 使用。
- 技能依据：mobile-app-ux-auditor（网络丢失后恢复）。
- 验收：对应 domain 单测或仪器测试通过 + 模拟器播放回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [PL-04] 外挂字幕异步附加/恢复无 generation 与条目校验，切集时可能挂到错误媒体
- 合并记录（R2）：已合并 CP-33（R2E：外挂字幕恢复无 generation 同源）
- 优先级：P1
- 类别：字幕 / 竞态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:100-159`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:187-227`
- 现状与影响：选文件后先 IO 探测可读再调用 `engine.attachExternalSubtitle`，全程没有类似 `PlayerLyricsController.generation` 的令牌，也不校验当前 `itemId/playRequestId`。用户在探测期间切到下一集，字幕会被附加到新媒体，但 `subtitleStore.put` 仍写到旧 `mediaUri`，同时 `source` 标签与 UI 状态错位；`restoreForItem` 在快速连续切集时也可能把旧条目的恢复结果挂到新媒体。
- 优化建议：引入 `generation`（在 `resetForItem` 递增）并在 `attachExternalSubtitle` 前捕获 `player.currentMediaItem` 与条目 id，不匹配即放弃；存储/提示改用本次捕获的 `mediaUri`，为切集竞态补测试。
- 技能依据：mobile-app-ux-auditor（媒体生命周期与恢复）；compose-expert media3-compose（UI 只观察共享 Player 合同）。
- 验收：对应 domain 单测或仪器测试通过 + 模拟器播放回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [PL-05] 连续更换外挂字幕会累积旧 SubtitleConfiguration，移除只能删最新一条
- 优先级：P1
- 类别：字幕 / 状态一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:302-330`、`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:359-360`
- 现状与影响：`attachExternalSubtitle` 用新的 `subtitleConfig` 覆盖 `externalSubtitleConfig`，却把 `existing + subtitleConfig` 追加到当前媒体项；旧外挂字幕仍留在 `localConfiguration.subtitleConfigurations` 里。`clearExternalSubtitle` 只移除与最新配置匹配的一条，旧配置成为永久无法移除的“幽灵字幕轨”并出现在音轨/字幕弹层中，选择它后移除外挂字幕也不会消失。
- 优化建议：附加前按“非内置/非当前 external”过滤掉旧的 `externalSubtitleConfig`（或记录所有外挂 URI 集合统一删除）；`clearExternalSubtitle` 移除全部外挂配置；补“连续更换两次再移除”的单元测试。
- 技能依据：compose-expert media3-compose（媒体项与字幕配置一致）；mobile-app-ux-auditor（单一字幕呈现）。
- 验收：对应 domain 单测或仪器测试通过 + 模拟器播放回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [PL-06] 视频首次缓冲/网络缓冲时缓冲指示器被隐藏，黑屏无反馈
- 优先级：P1
- 类别：首帧体验 / 反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:332-343`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:218-234`
- 现状与影响：缓冲指示器条件是 `ui.isBuffering && (!isVideo || !ui.controlsVisible)`；视频进入时 `controlsVisible=true`，而 `AutoHideControlsEffect` 要求 `isPlaying=true` 才倒计时隐藏。因此首次打开本地大文件或网络流时控制层不会自动隐藏、转圈也被抑制，用户只看到黑屏与控件，误以为卡死。
- 优化建议：缓冲指示器只与 `isBuffering && !isEnded && !isInPip` 挂钩（或把控件区已显示时改为按钮内进度/顶部提示），并让首次缓冲期间也允许控制层按交互计时隐藏。
- 技能依据：mobile-app-ux-auditor（加载、慢网、首屏反馈）；compose-expert accessibility（状态可感知）。
- 验收：对应 domain 单测或仪器测试通过 + 模拟器播放回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [PL-07] 离开播放页的清理无条件 stopAndClear，前往设置/目录/配置重建都会中断播放
- 合并记录：已合并去重重复条目 AND-44
- 优先级：P1
- 类别：生命周期 / 后台播放
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:401-422`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:397-401`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:566-572`
- 现状与影响：`PlayerPlaybackLifecycleEffect` 的 `onDispose` 无条件执行 `persistProgress → engine.stopAndClear() → PlaybackService.stop()`。播放页点“打开全局设置/打开所在目录”会销毁播放页组合，返回后需重新 `prepare()` 缓冲、重建通知，且新组合无条件下 `playWhenReady=true`，用户此前暂停或锁定状态全部丢失；与 `backgroundPlayback` 设置语义不一致。
- 优化建议：把播放会话所有权提升到 Activity/ViewModel/Service 级（离开页面仅暂停或保留会话），至少区分“返回退出”和“导航到设置/目录”，并在重新进入时恢复 playWhenReady 与锁定态。
- 技能依据：compose-expert media3-compose（在生命周期边界持有 Player，勿依赖叶子 DisposableEffect）；mobile-app-ux-auditor（后台/恢复）。
- 验收：对应 domain 单测或仪器测试通过 + 模拟器播放回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.4）


## [PL-08] 桌面挂件直接调用引擎播放，不创建 ViewModel，进度完全不落盘
- 优先级：P1
- 类别：挂件 / 后台播放 / 进度
- 证据：`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:148-175`、`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:363-370`、`app/src/main/java/com/liyifan/oneframe/playback/PlaybackService.kt:30-37`
- 现状与影响：挂件 `PLAY_TARGET` 直接 `engine.prepareAndPlay` 并 `PlaybackService.sync`，没有 `PlayerScreen`/`PlayerViewModel`，所以 `PlaybackProgressEffect` 的 5 秒落盘与 `onDisposeCleanup` 都不存在；从挂件起播后暂停或结束的观看进度不会保存。点挂件卡片打开 MainActivity 只会进入首页，用户还需要自己找条目，且页面内播放器状态与后台播放器无同步。
- 优化建议：抽出不依赖 Compose 的播放会话控制器（统一队列、进度落盘、通知、ViewModel 绑定），挂件/磁贴调用同一控制器；挂件打开使用带 player 目标的深链或恢复 Intent，并在播放页挂载时接管已有 player 状态。
- 技能依据：mobile-app-ux-auditor（后台/恢复/入口一致）；compose-expert media3-compose（生命周期所有者持有 Player）。
- 验收：对应 domain 单测或仪器测试通过 + 模拟器播放回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.4）


## [PL-09] 主题/字体/语言切换的播放不中断未被验证，不应通过扩大 configChanges 掩盖
- 优先级：P2
- 类别：播放生命周期 / 配置变更
- 证据：`app/src/main/AndroidManifest.xml:69`（MainActivity 声明 configChanges）；`ui/player/PlayerScreen.kt`、`ui/player/PlayerScreenEffects.kt` 播放生命周期依赖 Activity 组合；R2E/R3C 复核。
- 现状与影响：原建议要求继续补齐 uiMode/fontScale/locale 等 configChanges，与 adaptive/AND-01 删除 configChanges 的方向相反，会导致两套互斥修改。
- 优化建议：按 AND-01 裁决统一：先按 PL-07 把播放所有权移出 Activity 组合生命周期，并用 AND-09/AND-73 恢复 UI 与播放状态；以「主题/字体/语言切换不打断播放」为验收条件，不再扩大 configChanges。
- 技能依据：官方 `adaptive`、`navigation-event`、R2E/R3C 复核。
- 状态：已修复（v0.9.33 复核：AndroidManifest 已移除 configChanges；PlaybackEngine 由 AppContainer 持有，PlayerViewModel.kt:562-618 经 SavedStateHandle 恢复播放会话）

## [PL-10] 进程回收后无播放状态恢复，且内部媒体会自动开播
- 合并记录：已合并去重重复条目 FT-90
- 优先级：P2
- 类别：进程恢复 / 状态一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:94-121`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:125-133`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:277-367`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:193-199`
- 现状与影响：外部媒体一次性交接保存在静态对象，进程回收后重建只会显示 `EXTERNAL_MEDIA_MISSING`；内部媒体由路由 id 重建 ViewModel 后，`LaunchedEffect` 无条件调用 `prepareAndPlay` 并把 `playWhenReady=true`，即使用户离开前已暂停也会自动出声。队列、循环/随机、A-B、倍速、锁定态、睡眠定时全部不恢复（睡眠定时仅 Activity 级 `rememberSaveable`）。
- 优化建议：用 `SavedStateHandle` 持久化播放队列、当前条目、播放位置、暂停状态与睡眠截止时间；进程恢复只恢复 UI/暂停态不自动播放，外部 URI 用持久化授权恢复；抽离可测试的会话恢复器。
- 技能依据：mobile-app-ux-auditor（进程/网络丢失后恢复）；compose-expert media3-compose（进程重建与播放状态保持）。
- 状态：已修复（v0.9.9：新增 PlayerSessionSnapshot 持久化并经 SavedStateHandle 恢复队列位置与暂停态）

## [PL-11] 暂停时不立即落盘进度，文档声明未兑现
- 优先级：P2
- 类别：进度持久化
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/PlaybackResumePolicy.kt:19-21`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:288-293`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:269-283`
- 现状与影响：`shouldPersist` 只在 `isPlaying && 间隔≥5s` 时返回 true，`togglePlayPause` 暂停、seek 完成、通知/磁贴/耳机暂停都不会触发保存。用户暂停后进程被系统回收或直接杀任务时最多丢 5 秒进度；注释“暂停/退出/切后台另行落盘”与实现不符。
- 优化建议：在暂停、seek 完成、音频焦点丢失（ON_STOP 之外的 player 暂停事件）时立即调用一次节流后的保存；实现单飞/latest-wins 落盘器避免并发写；与暂停相关的单元测试覆盖。
- 技能依据：mobile-app-ux-auditor（暂停/恢复与进度可靠性）。
- 状态：已修复（v0.9.6：播放暂停/seek 立即节流落盘）

## [PL-13] 后台/息屏自动连播绕过轨道偏好重置，字幕关闭与旧覆盖残留
- 优先级：P2
- 类别：自动连播 / 音轨
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:351-372`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:346-358`
- 现状与影响：`prepareItemForBackgroundAutoAdvance` 直接 `engine.prepareAndPlay`，没有执行 `resetTrackSelection`（清除旧 overrides、恢复文本轨道启用）与 `applyTrackLanguagePreferences`。在息屏/后台自动切集时，上一集被手动关闭的字幕禁用标志（`disabledTrackTypes` 含 TEXT）或手动覆盖会带入下一集，导致下一集无字幕/音轨偏好失效；而 UI 激活时的正常切集路径会重置，两个路径行为不一致。
- 优化建议：统一所有准备入口为同一 `prepareItem` 流程（含重置轨道选择与语言偏好），在后台路径也调用；为 Background auto-advance 轨道参数补测试。
- 技能依据：mobile-app-ux-auditor（后台持续行为一致）；compose-expert media3-compose（播放状态与轨道过渡）。
- 状态：已修复（v0.9.6：后台连播重置轨道覆盖与语言偏好）

## [PL-14] 网络媒体使用 WAKE_MODE_LOCAL，息屏后台播放可能因无 WifiLock 断流
- 优先级：P2
- 类别：后台播放 / 网络 / 耗电
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:57-59`
- 现状与影响：应用支持 HTTPS 网络媒体但 player 固定 `setWakeMode(C.WAKE_MODE_LOCAL)`，只申请 Partial WakeLock，不持有 WifiLock。开启后台播放并息屏后，Wi-Fi 省电策略可能挂起连接导致网络流卡顿/缓冲失败。
- 优化建议：按当前媒体 URI scheme 切换 `C.WAKE_MODE_NETWORK`（本地媒体保持 LOCAL），在切集时更新；避免对纯本地播放长期持有 WifiLock。
- 技能依据：compose-expert media3-compose（form factors and power / screen-off playback）；android-profiler（耗电与唤醒锁）。
- 状态：已修复（v0.9.6：网络直链切 WAKE_MODE_NETWORK 并持 WifiLock）

## [PL-15] 网络媒体无超时、重试与缓冲策略配置
- 优先级：P2
- 类别：网络媒体 / 错误处理
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:48-56`、`app/src/main/java/com/liyifan/oneframe/domain/PlaybackErrorPolicy.kt:148-156`
- 现状与影响：`ExoPlayer.Builder` 未配置 `DefaultHttpDataSource.Factory` 超时、`LoadErrorHandlingPolicy`（默认重试次数少）或 `DefaultLoadControl` 缓冲阈值。弱网/移动网络下首次连接或短时抖动直接进入 `PlaybackException`，用户只能手动点“重试播放”；大缓冲与快速起播的权衡也未按场景调整。
- 优化建议：为网络媒体配置可调连接/读取超时、指数退避重试与合理起播/最大缓冲（区分本地与网络），并暴露离线/仅 Wifi 策略；补网络错误恢复测试。
- 技能依据：mobile-app-ux-auditor（慢网/离线/恢复）；compose-expert media3-compose（播放错误与过渡）。
- 状态：已修复（v0.9.6：配置网络超时/重试与缓冲阈值）

## [PL-17] 均衡器只在 isPlaying 变化与 prepareAndPlay 时重绑，音频会话变化后可能失绑
- 优先级：P2
- 类别：均衡器 / 音频状态
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:135-160`、`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:292`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:174-180`
- 现状与影响：`ensureEqualizer()` 在 `prepareAndPlay` 里紧跟 `setMediaItem` 调用，此时 `player.audioSessionId` 往往仍是旧会话（或 0）；新音频轨随后重建会得到新 session id。而 UI 侧只在 `ui.isPlaying` 翻转时再调用 `ensureEqualizer`，无缝切集或音轨切换若保持 playing 不翻转，均衡器继续绑定已释放/旧 session，用户设置的均衡器无声失效（跨曲目才偶发恢复）。
- 优化建议：监听 ExoPlayer `onAudioSessionIdChanged`（或封装 listener）立即重绑，并在 `prepareAndPlay` 后通过 player listener 延迟确认；`ensureEqualizer` 失败时给出可感知状态而非静默。
- 技能依据：compose-expert media3-compose（观察 Player 合同）；mobile-app-ux-auditor（状态与恢复）。
- 状态：已修复（v0.9.6：监听音频会话变化重绑均衡器）

## [PL-18] 超过 100% 的软件增益为硬削波，大音量失真
- 优先级：P2
- 类别：音频质量
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/GainAudioProcessor.kt:67-77`、`app/src/main/java/com/liyifan/oneframe/domain/VolumeGainPolicy.kt:47-63`
- 现状与影响：`VolumeGainPolicy.applyGainPcm16` 与 `applyGainPcmFloat` 直接 `sample * gain` 后夹取到最大值，200% 增益遇到接近满幅的音频会严重削波失真；既无软限幅/前级衰减，也无对高增益状态的提示或动态范围保护。PCM16 路径还会在整数与短整型间逐样本转换放大。
- 优化建议：优先走 Float 输出并在处理器内实现软限幅/简易动态压缩（或接入 `LoudnessEnhancer`/AudioEffect 预置），或提供“增益前先降低链路增益”的余量；为 200% 增益补失真回归测试。
- 技能依据：compose-expert media3-compose（AudioSink 处理器链）；mobile-app-ux-auditor（平台音频质量）。
- 状态：已修复（v0.9.6：高增益改 tanh 软限幅消除硬削波）

## [PL-19] MediaSession 只绑单条目 Player，系统/蓝牙上一首下一首与通知切集无效
- 优先级：P2
- 类别：媒体会话 / 队列
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackService.kt:38-44`、`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:289`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:294-313`
- 现状与影响：队列由 `PlayerViewModel` 自己维护，ExoPlayer 每次只 `setMediaItem(单个)`。MediaSession 暴露的 timeline 只有 1 项，锁屏/耳机/蓝牙/车机的“下一首/上一首”、通知切歌以及系统媒体控件都不会驱动 App 的队列切集，Media3 的播放队列 UI 也无法显示后续条目。
- 优化建议：在 `PlaybackService` 注册 MediaSession Callback，将 `onSeekToNext/Previous` 转发到共享队列控制器；或把队列同步为 ExoPlayer playlist（配合自定义 `MediaSource`）保持单 MediaItem 与队列映射一致。
- 技能依据：compose-expert media3-compose（共享 Player 合同/Cast 与队列）；mobile-app-ux-auditor（平台原生媒体控件）。
- 状态：已修复（v0.9.9：PlaybackService 暴露媒体会话上一首/下一首并转发到 ViewModel 队列）

## [PL-20] 通知/锁屏点击只启动 MainActivity 无目标路由，无法回到当前播放页
- 优先级：P2
- 类别：媒体通知 / 导航
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackService.kt:30-37`、`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:286-293`
- 现状与影响：`sessionActivity` 是裸 `Intent(this, MainActivity::class.java)`，不带 `oneframe://player/{id}` 或播放目标。若应用在首页、设置页或进程重建后从通知进入，会打开上一位 Activity 或首页而不是正在播放的页面，用户无法直接看到控制层，且新组合可能重新准备/覆盖后台播放会话。
- 优化建议：为 `sessionActivity` 设置指向当前媒体/播放器的深链 extras 或 `ACTION_VIEW` 数据，由 `handleIncomingIntent`/AppNavHost 恢复到当前播放页；在 `PlaybackEngine` 变更当前媒体时通过 `MediaSession.setSessionActivity` 更新 PendingIntent；避免重建时重复 prepare。
- 技能依据：mobile-app-ux-auditor（返回路径与平台原生 fit）；compose-expert media3-compose（media session 与 UI 导航）。
- 状态：已修复（v0.9.6：MediaSession sessionActivity 深链回当前播放页）

## [PL-21] 切集时 resetForItem 调 clearExternalSubtitle 会重建并 prepare 上一条媒体
- 优先级：P2
- 类别：字幕 / 切集竞态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:271-275`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:69-73`、`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:319-357`
- 现状与影响：切集后 `LaunchedEffect(item.id)` 先执行 `subtitleState.resetForItem()`，其同步调用 `engine.clearExternalSubtitle()`；此时 engine 的 `currentMediaItem` 还是上一条，`replaceCurrentMediaItem` 会对旧条目 `setMediaItem + prepare() + playWhenReady` 触发一次真实准备，紧接着下一个 `LaunchedEffect` 才准备新条目。每次带外挂字幕切集都产生一次多余 prepare/缓冲与音频毛刺，且与 PL-24 叠加放大竞态窗口。
- 优化建议：为 `PlaybackEngine` 增加纯内存 `clearExternalSubtitleForNextItem()`（不重建当前媒体），切集流程改用它；移除当前媒体外挂字幕只在用户显式“移除外挂字幕”时重建。
- 技能依据：compose-expert media3-compose（Player 状态所有权与切源过渡）；mobile-app-ux-auditor（无卡顿切换）。
- 状态：已修复（v0.9.6：切集仅清下一条字幕配置）

## [PL-22] 挂载/移除外挂字幕重建 MediaItem 并重新 prepare，引发重缓冲
- 优先级：P2
- 类别：字幕 / 播放连续性
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:342-357`
- 现状与影响：`replaceCurrentMediaItem` 通过 `setMediaItem(updatedItem, positionMs) + prepare()` 插入/移除字幕，等于重建整条播放管线。网络媒体会重新发起请求与缓冲，本地大文件也可能黑帧/卡顿；`positionMs` 与播放状态虽保留，但已缓冲数据丢弃，且进度轮询可能短暂读到重置后的 0 覆盖 UI。
- 优化建议：评估用 `MediaSource` 合并外挂字幕而不重建当期播放器（或至少保留相同 MediaItem 的本地配置缓存）；若必须重建，进入短暂 keepContent 状态并在 `replaceCurrentMediaItem` 前后冻结进度快照，补重缓冲体验测试。
- 技能依据：compose-expert media3-compose（MediaItem 与播放状态过渡）；mobile-app-ux-auditor（媒体连续性）。
- 状态：已修复（v0.9.36 replaceMediaItem + 源修订键避免字幕变更 setMediaItem+prepare 重缓冲）

## [PL-23] 附加外挂字幕未显式选中该字幕轨，可能被内嵌默认字幕抢占
- 优先级：P2
- 类别：字幕 / 轨道选择
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:302-315`、`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:347-352`
- 现状与影响：`attachExternalSubtitle` 只清空文本 override 并启用 TEXT 轨，未设置针对新增 `SubtitleConfiguration` 的 `TrackSelectionOverride`。Media3 默认选择器在同为 DEFAULT 标志的内嵌默认字幕与外挂字幕之间按轨道顺序/语言优先级选择，外挂配置位于末尾可能不显示，用户看到“已添加字幕”提示却仍显示内嵌字幕或无字幕（需真机验证不同容器行为）。
- 优化建议：附加后在 `onTracksChanged` 中找到对应外挂文本组并强制 override 选中；或附加前先禁用其它文本组，再设置 override；补一条带内嵌默认字幕 + 外挂 SRT 的仪器测试。
- 技能依据：compose-expert media3-compose（TrackSelectionParameters 与轨道选择）；mobile-app-ux-auditor（单一字幕呈现）。
- 状态：已修复（v0.9.6：外挂字幕固定 track id 并强制文本轨覆盖）

## [PL-24] 字幕样式未关闭内嵌样式覆盖，用户颜色/字号/背景设置可能无效
- 优先级：P2
- 类别：字幕样式
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:255-278`
- 现状与影响：`SubtitleView` 默认 `applyEmbeddedStyles=true`，对于带内嵌颜色/字号/描边的 ASS/SSA 或带样式的字幕，`setStyle(CaptionStyleCompat)` 与 `setFractionalTextSize` 只作为缺省样式，无法覆盖内嵌样式，用户在设置中调整的字幕颜色/字号/背景对这类字幕不生效。
- 优化建议：按产品策略调用 `subtitleView.setApplyEmbeddedStyles(false)` 与 `setApplyEmbeddedFontSizes(false)`（至少当用户更改样式时），让自定义 `CaptionStyleCompat` 优先级一致；补字幕样式渲染快照测试。
- 技能依据：compose-expert media3-compose（字幕与 UI 同步）；mobile-app-ux-auditor（无障碍可读性）。
- 状态：已修复（v0.9.6：关闭内嵌字幕样式覆盖）

## [PL-25] 字幕字号不跟随应用/系统字体缩放
- 优先级：P2
- 类别：字幕 / 无障碍
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:271-274`、`app/src/main/java/com/liyifan/oneframe/domain/SubtitleStylePolicy.kt:14-23`
- 现状与影响：字幕只使用 `SubtitleSize` 四档的固定 `fractionalTextSize`（0.75–1.5），不乘设置里的 `fontScale`（应用字体倍率）或系统字体缩放。视力受限用户把全局字号调大后，视频字幕仍按原比例显示，违背无障碍放大预期。
- 优化建议：把 `settings.fontScale` 或 `FontScalePolicy.clampedThemeScale` 传入 `SubtitleStylePolicy.resolve`，对 `fractionalTextSize` 做上下限夹取后写入 `setFractionalTextSize`；在 2.0x 字号测试中补断言。
- 技能依据：compose-expert accessibility（动态字体/可读性）；mobile-app-ux-auditor（大字体适配）。
- 状态：已修复（v0.9.6：字幕字号跟随应用字体倍率）

## [PL-26] 字幕位置固定比例，未避让可见的底部控制层与裁切模式
- 优先级：P2
- 类别：字幕 / 布局
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:255-278`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:400-423`、`app/src/main/java/com/liyifan/oneframe/domain/SubtitleStylePolicy.kt:25-33`
- 现状与影响：字幕底部距离只按 `SubtitlePosition` 静态 `bottomPaddingFraction`（0.02/0.08/0.18）设置，控制层显示时底部有进度条与按钮行，低位字幕会被遮挡；选择 ZOOM/FILL 画面比例时视频被裁切，按全屏比例计算的字幕安全区也不再匹配可见画面。
- 优化建议：控制层可见或弹出底部弹层时临时增大 `subtitleView.bottomPaddingFraction`，或在布局中计算控制层高度传入；对 ZOOM/FILL 模式按实际视频矩形计算安全区；加布局/截图验证。
- 技能依据：compose-expert media3-compose（自适应控件与大屏/裁切）；mobile-app-ux-auditor（字幕可读）。
- 状态：已修复（v0.9.8：字幕安全区按可见视频矩形与底部控制层计算）

## [PL-27] 外挂字幕选择只探测可读，不验证解析与编码
- 优先级：P2
- 类别：字幕 / 失败反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:76-124`、`app/src/main/java/com/liyifan/oneframe/domain/SubtitleFilePolicy.kt`
- 现状与影响：选文件后只 `openInputStream(uri)?.use { true }` 判断可打开，不检查内容是否有效字幕、是否为支持编码。用户选了图片/损坏文件/GBK 字幕时仍提示“已添加”，实际播放无字幕或乱码，失败反馈不准确；扩展名/MIME 只来自文件名推断，ContentProvider 显示名异常时误判。
- 优化建议：复用 Media3 的 `SubtitleParser.Factory` 做小样本解析校验（或在附着后监听 `onTracksChanged` 确认外挂轨道存在并给出失败提示），支持常见编码探测（BOM/UTF-8 回退 GB18030）；失败时回滚关联。
- 技能依据：mobile-app-ux-auditor（错误与部分状态反馈）；compose-expert media3-compose（字幕轨道验证）。
- 状态：已修复（v0.9.7：外挂字幕选择前校验编码与结构特征）

## [PL-28] 外挂 LRC 歌词固定按 UTF-8 解码，中文 GBK 歌词会乱码
- 优先级：P2
- 类别：歌词 / 编码
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLyrics.kt:299-307`
- 现状与影响：`readLyricsFile` 一律 `String(bytes, Charsets.UTF_8)`，且未处理 UTF-8 BOM（首行时间标签前的 `\uFEFF` 可能导致第一行解析失败）。大量中文 LRC 使用 GBK/GB18030 或 UTF-16，导入后整屏乱码或解析为空，用户只看到“歌词为空/不支持”的错误提示。
- 优化建议：先按 BOM 识别 UTF-8/UTF-16LE/BE，无 BOM 时先严格 UTF-8 解码失败则回退 GB18030；解析前剥离 BOM；补编码单测。
- 技能依据：mobile-app-ux-auditor（部分/错误状态与本地化内容可靠性）。
- 状态：已修复（v0.9.6：LRC 支持 BOM/UTF-8/GB18030 解码）

## [PL-31] 睡眠定时倒计时每 500ms 写状态并驱动上层重组（含隐藏/后台）
- 合并记录（R2）：已合并 CP-04（R2E：睡眠定时每 500ms 写状态驱动重组同源）
- 优先级：P2
- 类别：Compose 性能 / 耗电
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:314-348`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:510`
- 现状与影响：`SleepTimerCountdownEffect` 每 500ms 更新 `sleepTimer.remainingText`，该状态被 `PlayerScreen` 顶层读取并向下传递；即使控制层隐藏、底部弹层未显示或视频进入 PiP/后台，只要定时开启就持续触发每秒两次的状态写入与上层读取。长时间睡眠定时场景耗电且挤压主线程。
- 优化建议：倒计时按剩余秒数变化再更新（1s 或仅秒变），并在 UI 需要显示（控制层可见或定时弹层打开）时收集；把 `remainingText` 读取限制在时间标签叶子 composable；渐弱阶段独立协程不写文本状态。
- 技能依据：jetpack-compose-performance（effects 与状态读取隔离）；android-profiler（后台耗电）。
- 状态：已修复（v0.9.6：睡眠倒计时按秒对齐并去重）

## [PL-32] 进度轮询 200ms 不随生命周期暂停，后台/暂停仍持续运行
- 优先级：P2
- 类别：生命周期 / 耗电
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:265-296`
- 现状与影响：`PlaybackProgressEffect` 的 `LaunchedEffect(player, itemId, playRequestId)` 无条件每 200ms 轮询，不判断生命周期 STOPPED/PiP 或暂停状态；暂停、息屏（后台播放开启时）、PiP 仍持续分配 `PlaybackSnapshot` 并写 Compose 状态。缓冲/播放状态与首帧反馈最多延迟 200ms，靠轮询而非 Player 回调同步。
- 优化建议：用 `Player.Listener`（onIsPlayingChanged/onPlaybackStateChanged/onEvents/onPositionDiscontinuity）驱动关键状态即时更新，位置进度用生命周期感知的 `repeatOnLifecycle` 或仅播放时 500ms–1s ticker；暂停/PiP 时降频或停止。
- 技能依据：compose-expert media3-compose（避免 LaunchedEffect 轮询 Player，使用状态适配器）；jetpack-compose-performance（生命周期感知收集）。
- 状态：已修复（v0.9.6：进度轮询受 STARTED 生命周期约束）

## [PL-36] 录屏只采集麦克风，无法录到内部播放声音
- 优先级：P2
- 类别：录屏 / 音频
- 证据：`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingDevice.kt:163-186`、`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingPolicy.kt:150-157`
- 现状与影响：开启录音时 MediaRecorder 只配置 `AudioSource.MIC` 单声道 AAC。播放器声音通过耳机输出时录屏文件几乎静音；外放时会录到环境噪声与回声，与用户“录制屏幕声音”的预期不符，也额外要求麦克风权限。
- 优化建议：使用 `MediaProjection` 的 `AudioPlaybackCapture`（`AudioRecord` + `MediaMuxer`）录制内部媒体音频，或提供“内部声音/麦克风/无声音”选项并说明权限差异；更新权限与通知文案。
- 技能依据：mobile-app-ux-auditor（平台原生能力与预期一致）。
- 状态：已修复（v0.9.66：API 29+ 经 AudioPlaybackCapture 采集内部播放声音并以 MediaExtractor→MediaMuxer 合流，API 26–28 仅录画面；按 API 要求请求 RECORD_AUDIO 权限但不采集麦克风，移除麦克风选择与被拒流程；待真机验收音质与音画同步）

## [PL-37] 异常退出后 MediaStore 的 IS_PENDING 条目永久残留，录屏进程被杀直接丢失
- 优先级：P2
- 类别：数据清理 / 录屏
- 证据：`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingService.kt:103`、`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingDevice.kt:188-212`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerCapture.kt:181-210`
- 现状与影响：录屏分段与截图都先插入 `IS_PENDING=1` 的 MediaStore 记录再写文件；若进程被系统杀死（录屏服务 `START_NOT_STICKY`、无 onDestroy），这些记录永远停在 PENDING，第三方图库不可见也占空间，用户看不到残留。录屏服务被系统杀后也没有恢复/提示已保存片段。
- 优化建议：启动时扫描并清理本应用遗留的 PENDING 条目（或记录到 SharedPreferences 待清理列表）；录屏改为可恢复策略（`START_REDELIVER_INTENT` 或定期刷盘分段），并在崩溃/被杀后提示用户检查文件。
- 技能依据：mobile-app-ux-auditor（进程丢失恢复）；android-profiler（存储与泄漏）。
- 状态：已修复（v0.9.6：持久记录待提交 URI 并在服务启动清理遗留 IS_PENDING）

## [PL-38] 从设置弹层启动录屏时弹层未关闭，录制开头会录到弹层 UI
- 优先级：P2
- 类别：录屏 UX
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:206-214`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheetsBinding.kt:166-167`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:549`
- 现状与影响：设置弹层中的“录制屏幕”按钮直接调用 `onToggleScreenRecording`，不会关闭 `settingsSheetVisible`。授权返回后 `ScreenRecordingService` 立即开始录制，此时全屏 `ModalBottomSheet` 仍覆盖在播放画面上，录出的前列视频包含设置面板；若用户未手动关闭弹层，整段录制都可能带弹层。录屏期间打开的其他弹层同理会被录进去。
- 优化建议：点击录屏前关闭全部弹层并等待一帧稳定后再启动服务（或在服务开始录制前延迟 300–500ms 并显示倒计时），录屏中禁用/自动隐藏设置弹层入口。
- 技能依据：mobile-app-ux-auditor（流程反馈与预期一致）。
- 状态：已修复（v0.9.6：启动录屏前关闭设置弹层）

## [PL-39] 睡眠定时依赖组合协程与 elapsedRealtime，重建/重启后丢失或失准
- 优先级：P2
- 类别：睡眠定时 / 生命周期
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:193-199`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:314-348`、`app/src/main/java/com/liyifan/oneframe/domain/SleepTimerPolicy.kt:46-61`
- 现状与影响：睡眠定时截止时间只存在 `rememberSaveable`（Activity 保存态）并把 `elapsedRealtime` 当绝对时间，由播放页 `LaunchedEffect` 协程倒计时。Activity 被销毁（PL-07/09）、用户从挂件/磁贴起播、或设备重启后定时消失；`elapsedRealtime` 跨关机不单调，恢复旧值会立即触发或延后。
- 优化建议：将定时状态持久化到设置/数据库（存 wall-clock 截止时间或两次校准），把倒计时与渐弱执行下沉到前台播放 Service/协程作用域，使后台息屏与恢复后仍准确；补跨配置变更测试。
- 技能依据：mobile-app-ux-auditor（后台与恢复）；compose-expert media3-compose（生命周期外状态所有权）。
- 状态：已修复（v0.9.7：睡眠定时 wall-clock 持久化重建后恢复）

## [PL-42] 录屏旋转分段重启会断流丢帧，失败则整场中止；通知无时长/暂停
- 优先级：P3
- 类别：录屏体验
- 证据：`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingService.kt:244-287`、`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingNotifications.kt:65-106`
- 现状与影响：检测到旋转/尺寸变化后先 stop/commit 当前段再创建新 MediaRecorder、resize VirtualDisplay 并 start，中间存在明显黑屏/断流窗口；任一重建步骤失败会 `abortAfterSegmentFailure` 终止整场录制。通知只有固定文案与停止按钮，没有已录时长或暂停入口，长录屏用户无法判断是否仍在工作。
- 优化建议：尽量在旧段收尾前预先准备新 MediaRecorder，缩短断流窗口；重建失败尝试降级继续当前尺寸而非整场结束；通知使用 `setUsesChronometer`/`setWhen` 显示计时并可增加暂停（MediaRecorder pause/resume API 24+）。
- 技能依据：mobile-app-ux-auditor（长任务状态可见、避免意外终止）。
- 状态：已修复（v0.9.8：录屏通知增加暂停继续并跨旋转保持）

## [PL-43] 磁贴直接操作 player，不启动/同步 PlaybackService、不落盘进度
- 优先级：P3
- 类别：快速设置磁贴
- 证据：`app/src/main/java/com/liyifan/oneframe/system/PlaybackTileService.kt:63-71`
- 现状与影响：磁贴 `PAUSE`/`PLAY` 直接 `enginePlayer()?.pause()/play()`，若播放服务尚未启动/前台（例如离开播放页仍保留播放的场景），`play()` 可能无 FGS 保护；也未触发进度保存（同 PL-11）。状态依赖 `mediaItemCount > 0`，与 ViewModel 队列无关联。
- 优化建议：点击走统一播放会话控制器：播放前 `PlaybackService.sync`，暂停时保存进度；状态刷新基于会话状态而非单一 player 字段。
- 技能依据：compose-expert media3-compose（Player 所有权与服务绑定）；mobile-app-ux-auditor（平台控件一致）。
- 状态：已修复（v0.9.8：磁贴暂停在服务未运行时立即落盘进度）

## [PL-44] 外部 Intent 未持久化 URI 授权，超 200 条静默截断无提示
- 优先级：P3
- 类别：外部 Intent / 权限
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:131-132`、`app/src/main/java/com/liyifan/oneframe/domain/ExternalFilePolicy.kt:10-14`、`app/src/main/java/com/liyifan/oneframe/ui/player/ExternalMediaHandoff.kt:45-56`
- 现状与影响：接收 `ACTION_VIEW/SEND` 的 `content://` URI 后只保存在内存交接与字符串里，未调用 `takePersistableUriPermission`（OpenDocument 类 URI 本可持久化）；一旦 Activity 重建/进程回收，临时读授权失效或队列直接丢失。分享大量文件超过 200 个时静默截断，用户不知道后面的文件被丢弃。
- 优化建议：对可持久化 content URI 尝试 `takePersistableUriPermission`，并把外部队列用 `SavedStateHandle` 保存；超过上限时用 Toast/HUD 告知已截断数量；权限失效时归类为文件不可访问并给明确恢复路径。
- 技能依据：mobile-app-ux-auditor（权限/进程恢复）；compose-expert media3-compose（恢复本地媒体状态）。
- 状态：已修复（已修复（持久 URI 授权与外部批量截断复数提示均已具备））

## [PL-48] 均衡器 AudioEffect 在主线程同步创建/释放
- 优先级：P3
- 类别：均衡器 / 性能
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:135-160`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:386`、`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:292`
- 现状与影响：`Equalizer(0, sessionId)` 控制系统 AudioEffect、设置频段都是 Binder 调用，当前在点击音量按钮、切集准备、恢复均衡器时于主线程同步执行；部分设备音频 HAL 卡顿会直接造成点击音量/进入播放页掉帧。异常虽被 `runCatching` 吞掉但无日志，难以定位设备兼容性问题。
- 优化建议：将均衡器绑定/频段写入移到后台调度器并用主线程只切换状态，或保留主线程但缓存并仅在 preset/开关变化时写频段；失败时记录一次可诊断信息而非完全静默。
- 技能依据：android-profiler（主线程与 Binder 延迟）；anr-audit-and-fix（主线程阻塞审查）。
- 状态：已修复（v0.9.33 复核：PlaybackEngine.kt:244 起均衡器创建/写入/释放统一在专用单线程执行器，PlaybackEqualizerPolicyTest 源码门禁 off-main）

## [PL-49] 应用音量与软件增益分两步写入，跨 100% 边界存在瞬时跳变
- 优先级：P3
- 类别：音频一致性
- 证据：`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:94-97`
- 现状与影响：`applyVolumeLevel` 先改 `player.volume` 再改 `gainProcessor` 的 volatile gain，两步之间音频线程可能读到“旧 player.volume + 新 gain”或反之的中间组合，在 0–100% 与 >100% 边界（尤其 100%/101% 附近）产生可闻的瞬时音量跳变。
- 优化建议：让音量统一通过处理器或使用同步的原子状态快照（一次性更新播放器与处理器参数），或先把增益处理器设为目标值再把 player.volume 调整到 ≤1；补边界自动化听感/波形测试。
- 技能依据：compose-expert media3-compose（AudioSink 处理器）；android-profiler（音频线程行为验证）。
- 状态：已修复（v0.9.7：核验先写软件增益再写播放器音量已实现）

## [PL-50] A-B 循环依赖 200ms 轮询加 500ms 节流，B 点过冲且片尾可能被自动连播打断
- 优先级：P3
- 类别：A-B 循环 / 精度
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:437-454`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerAutoAdvanceController.kt:25-59`、`app/src/main/java/com/liyifan/oneframe/domain/AbRepeatPolicy.kt:75-79`
- 现状与影响：循环判断在 200ms 进度快照回调中执行，并有 500ms seek 节流，B 点附近会出现最多数百毫秒过冲与节流期间错过；当 B 点接近视频结尾时，ExoPlayer 可能先进入 `STATE_ENDED`，`PlayerAutoAdvanceController` 未感知 A-B 激活状态而自动切到下一集/结束弹层，用户设置的 A-B 循环被打断。
- 优化建议：优先在 Player 监听（位置不连续/周期回调）或更细粒度定时器中判断 B 点，缩短节流；在 `onPlaybackEnded` 中检查 `itemUi.abRepeatState` 激活时改回 seek(A) 继续播放；补接近片尾的 A-B 用例。
- 技能依据：compose-expert media3-compose（基于 Player 回调而非轮询）；mobile-app-ux-auditor（状态一致）。
- 状态：已修复（v0.9.8：A-B 循环片尾回到 A 点且节流缩短）

## [PL-51] 睡眠定时渐弱与用户音量手势竞态
- 优先级：P3
- 类别：睡眠定时 / 竞态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:388-399`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:326-342`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:222-234`
- 现状与影响：渐弱阶段直接对 `engine.applyVolumeLevel(base * factor)`，不更新 `ui.volumeLevel`；用户若在渐弱期间拖动音量，手势读写的是未渐弱前的 `ui.volumeLevel`，随后下一次渐弱 tick 又用旧的 `baseVolumeLevel` 覆盖，手势结果被吞或音量突然回升。渐弱结束的 `restoreVolumeLevel` 恢复为最近一次 `ui.volumeLevel`，若用户期间调整过，可能恢复到中间值。
- 优化建议：渐弱期间锁定/接管音量控制或让手势作用于渐弱后的基准；渐弱状态保存独立 `fadeScale` 与用户设定值分离，恢复时用用户设定值；取消/暂停定时时确保恢复。
- 技能依据：mobile-app-ux-auditor（状态一致与中断恢复）；jetpack-compose-performance（rememberUpdatedState 与最新回调）。
- 状态：已修复（v0.9.7：睡眠渐弱与音量手势竞态通过还原音量解耦）

## [PL-52] 关闭“双击快进/快退”后，单击显示/隐藏控制层仍等双击超时
- 优先级：P3
- 类别：手势 / 响应
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:65-69`、`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerGestures.kt:169-197`
- 现状与影响：`PlayerGestureHost` 始终传 `doubleTapEnabled = true`，把 `gestureDoubleTapSeekEnabled` 只在 `onDoubleTap` 内通过 `PlayerGesturePolicy.effectiveDoubleTapAction` 置空。关闭双击快进后手势层依然延迟 `doubleTapTimeout` 才回调 `onTap`，用户点击显隐控制层有约 300ms 迟滞，与“关闭双击”选项的预期不符。
- 优化建议：把 `doubleTapEnabled = gestureDoubleTapSeekEnabled` 传给 `PlayerGestureLayer`（或单独引入“双击切换播放”设置），关闭后单击立即触发；更新相关手势测试。
- 技能依据：compose-expert accessibility（响应性）；mobile-app-ux-auditor（交互预期一致）。
- 状态：已修复（v0.9.8：关闭双击快进后单击立即响应）

## [PL-53] 手势层只跟踪首个指针，多指触摸会被当成单指拖动/纵向调节
- 优先级：P3
- 类别：手势 / 误触
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerGestures.kt:72-147`
- 现状与影响：`awaitEachGesture` 只看 `event.changes.firstOrNull { it.id == down.id }`，第二根手指按下/滑动不会终止或切换模式；用户在播放画面上双指缩放/托持时，第一根手指可能已触发横滑 seek 或纵调亮度/音量，且没有双指缩放功能，造成误触与操作混乱。
- 优化建议：检测 `event.changes.size > 1` 时进入多指忽略模式或实现双指缩放；把单指手势限制为唯一活跃指针，取消/回滚已触发的色条与 seek。
- 技能依据：mobile-app-ux-auditor（手势平台预期与防误触）；compose-expert accessibility（手势可预期）。
- 状态：已修复（v0.9.9：手势层检测第二指针立即取消拖动并进入多指忽略）

## [PL-54] 主线程同步读取系统亮度，进入播放页/恢复跟随系统可能卡顿
- 优先级：P3
- 类别：性能 / 亮度
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:69-90`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt（原引行号越界，已按当前源码移除行号）`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:571-574`
- 现状与影响：`KeepScreenOnAndBrightnessEffect` 在 `DisposableEffect` 组合期调用 `resolveSystemBrightness`，内部同步 `Settings.System.getInt(contentResolver, ...)` 走 Binder IPC；`onFollowSystemBrightness` 同样在点击主线程调用。冷启动/进入播放页时可能增加一帧卡顿，且异常静默回退 0.5 无提示。
- 优化建议：读取系统亮度移到 IO 协程并先显示缓存/窗口当前值；将 `onFollowSystemBrightness` 的读取异步化后回调更新 UI；封装可注入的亮度读取器便于测试。
- 技能依据：jetpack-compose-performance（Main Thread Offloading）；android-profiler（主线程阻塞）。
- 状态：已修复（v0.9.8：亮度读取改 IO 异步带代次防竞态）

## [PL-55] 亮度手势结果不持久，离开播放页即恢复系统亮度
- 优先级：P3
- 类别：亮度 UX
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:69-90`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:159-161`
- 现状与影响：`KeepScreenOnAndBrightnessEffect` 在 `onDispose` 把窗口亮度恢复为进入前的 `originalBrightness`；用户每次进入视频页/切集（若离开页面重进）亮度都会重置，夜间连续观看多集时反复调整，体验不一致。若产品期望“退出播放器恢复系统亮度”，那么应在设置/提示中说明。
- 优化建议：将播放器亮度作为独立会话设置持久化（按应用/按播放器），仅“跟随系统”时恢复 -1；或至少在切集/返回播放页时保留上次窗口亮度；更新设计文档说明。
- 技能依据：mobile-app-ux-auditor（重复价值/减少重复劳动）。
- 状态：已修复（v0.9.8：手动亮度按应用持久化并在跟随系统时清除）

## [PL-58] onUserLeaveHint 自动画中画可能在系统弹窗/分享/授权时误触发，失败静默
- 优先级：P3
- 类别：画中画 / 误触发
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:186-189`、`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:230-252`
- 现状与影响：`maybeEnterAutoPip` 只看设置、视频活跃、正在播放、未处于 PiP/未结束，没有判断是否由 Home/切换应用触发，也没有检查当前是否在启动系统授权（录屏/麦克风/通知权限）或分享选择器。部分 ROM 在启动外部 Activity/选择器时也会调用 `onUserLeaveHint`，会把播放器缩成 PiP 覆盖在授权/分享界面之上；`enterPictureInPictureMode` 失败被 `runCatching` 吞掉且无 HUD 提示。
- 优化建议：记录当前是否在启动外部 Intent/授权流程（设置标志位）或结合 `ActivityManager` 判断任务是否退到后台再允许自动 PiP；失败时通过 Toast/HUD 提示；在真机（手势导航/三键/ROM）验证。
- 技能依据：mobile-app-ux-auditor（平台流程与用户预期）；compose-expert media3-compose（生命周期边界）。
- 状态：已修复（v0.9.33 复核：MainActivity.kt:531-562 自动 PiP 经 AutoPipPolicy 判断应用主动外部跳转（PipModeState.isAppInitiatedActivityLaunchMarked），失败时 Toast 提示）

## [PL-59] PiP 中视频尺寸变化不更新宽高比参数
- 优先级：P3
- 类别：画中画 / 布局
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:77-83`、`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:246-251`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:55-85`
- 现状与影响：进入 PiP 时按 `PipModeState.videoAspectRatio` 设置 `Rational`，之后 `onVideoSizeChanged` 只更新 `PipModeState`，没有调用 `setPictureInPictureParams` 更新正在显示的 PiP 窗口比例；切换到不同比例视频或旋转设备时 PiP 窗口比例与画面内容不匹配（黑边或裁切）。
- 优化建议：在 `PlayerVideoPipEffects` 监听 `VideoSize` 与 `isInPip`，变化时调用 `activity.setPictureInPictureParams` 更新宽高比（Android 12+ 支持），并与 RemoteAction 更新合并。
- 技能依据：compose-expert media3-compose（resizable video UI 与 asp​​ect ratio 假设）；mobile-app-ux-auditor（自适应布局）。
- 状态：已修复（v0.9.7：PiP 中视频尺寸变化更新宽高比参数）

## [PL-63] 音量与倍速滑杆缺少无障碍描述与格式化状态，TalkBack 读原始浮点
- 优先级：P3
- 类别：无障碍 / 语义
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/VolumeSheets.kt:137-151`、`app/src/main/java/com/liyifan/oneframe/ui/player/SpeedSheets.kt:171-185`、`app/src/main/java/com/liyifan/oneframe/ui/player/BrightnessTimerSheets.kt:132-135`
- 现状与影响：亮度滑杆与均衡器频段滑杆都设置了 `contentDescription` 与格式化 `stateDescription`，但音量滑杆与倍速滑杆只加了 `appFocusRing`；TalkBack 聚焦时会读原始 `ProgressBarRangeInfo` 数值（如 1.0 / 0.25..4.0），用户无法知道是 100% 音量还是 1x 倍速，也听不到当前格式化值。
- 优化建议：为音量滑杆设置 `contentDescription` + `stateDescription = VolumeGainPolicy.percentLabel(...)`，倍速滑杆设置 `stateDescription = PlaybackSpeedPolicy.format(...)`；补 Compose 语义断言。
- 技能依据：compose-expert accessibility（State Descriptions/contentDescription 一致性）。
- 状态：已修复（v0.9.7：音量与倍速滑杆补无障碍描述与格式化状态）

## [PL-64] HUD 重复同文案时 liveRegion 不重新播报
- 优先级：P3
- 类别：无障碍 / 播报
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:648-651`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerControls.kt:682-686`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:241-254`
- 现状与影响：HUD 用 `PlayerHudPill` 的 `liveRegion = Polite` 播报，但连续两次产生相同文案的 HUD（例如连续按同一档位、同一错误提示、A-B 提示）时 Text 内容未变，Compose 语义节点不产生变更事件，TalkBack 不会重新朗读；`hudRevision` 只驱动自动隐藏计时，未进入语义。锁定状态下 HUD 被隐藏，用户也听不到操作反馈。
- 优化建议：在 HUD 语义中加入 `hudRevision` 或使用 `LiveRegionMode.Polite` + 短暂切换/重建 semantics 节点；对锁定状态下的操作通过 `announce`（或允许关键反馈）提示；测试 TalkBack 实际播报。
- 技能依据：compose-expert accessibility（Live Regions：动态内容变更播报）。
- 状态：已修复（v0.9.7：HUD 重复文案重新播报）

## [PL-67] 音频页歌词区域在大字体/横屏下可能挤压或裁切
- 优先级：P3
- 类别：歌词 / 自适应布局
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerAudioLayout.kt:62-66`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerAudioLayout.kt:82-89`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLyrics.kt:250-282`
- 现状与影响：横屏 `BoxWithConstraints` 只按固定 72dp 预留歌词、封面最小 72dp，没有按实际字体倍率/两行歌词高度计算；竖屏封面固定尺寸 + 标题两行 + 歌词两行 + 控制区在 2.0x 字体/小屏上容易超出可用高度发生裁切或控件被挤出屏幕。`AudioLyricsView` 自身 `maxLines=2` 省略，长歌词不可读全。
- 优化建议：用 `BoxWithConstraints` 按 `fontScale` 动态计算封面/歌词预留高度并支持歌词区滚动或自适应行数；补充 2.0x 字体与横竖屏的截图/布局测试。
- 技能依据：compose-expert accessibility（大字体/重排）；jetpack-compose-performance（BoxWithConstraints 限制在必要处）。
- 状态：已修复（v0.9.7：音频页大字号收缩封面避免挤压歌词）

## [PL-68] 录屏结果仅存内存单例，离开播放页期间完成的结果不再提示
- 优先级：P3
- 类别：录屏 / 反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt:137-176`、`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingState.kt:22-44`
- 现状与影响：用户在录屏中退出播放页或切到其他界面，通过通知“停止录制”后在后台完成保存，`ScreenRecordingState.result` 发布；重新进入播放页时 `rememberScreenRecordingResultEffect` 把 `lastShownResultId` 初始化为当前 result.id（刻意不重放历史），于是用户永远看不到“已保存/失败”的 HUD。结果也只存在进程内存，进程重启后完全丢失。
- 优化建议：对“离开期间产生的未消费结果”保留一次提示（如用 shared flow/未读标记），在返回播放页或首页/通知中展示保存结果与文件入口；结果持久化到轻量存储以便进程重启后可查询；失败结果需明确可见。
- 技能依据：mobile-app-ux-auditor（长任务完成反馈与恢复）。
- 状态：已修复（v0.9.7：录屏结果持久化离开播放页后仍提示一次）

## [PL-69] 录屏授权链路状态为 remember，Activity 重建即丢失
- 优先级：P3
- 类别：录屏 / 权限
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt:53-99`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt:109-129`
- 现状与影响：`consentPending`、`pendingRecordAudio` 是普通 `remember` 状态；在麦克风权限弹窗或 MediaProjection 授权界面期间发生配置变化/Activity 重建会重置状态，`pendingRecordAudio` 可能变回 false 导致用户同意后丢失录音频选择，或重复点击录制时 `consentPending` 已 false 再次启动授权流程；拒绝麦克风时的 HUD 也可能被随后弹出的系统授权 Activity 覆盖，用户错过提示。
- 优化建议：将 `consentPending`/`pendingRecordAudio` 用 `rememberSaveable` 保存，并在授权返回后校对；把权限说明放到请求前并保留拒绝后的持久提示（例如设置页/通知权限同款引导）；补权限回调重建场景测试。
- 技能依据：mobile-app-ux-auditor（权限拒绝/恢复流程）；compose-expert media3-compose（跨配置状态恢复）。
- 状态：已修复（v0.9.7：录屏授权同意态改用 rememberSaveable）

## [PL-70] 音频页控制层常驻且点击手势不切换，与视频交互不一致
- 优先级：P3
- 类别：交互一致性 / 音频 UX
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:126-130`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:319-330`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:71-76`
- 现状与影响：`controlsShown = !locked && !ended && noError && !isInPip` 不依赖 `controlsVisible`，音频页始终渲染中心控制与底部控制；`onTap` 只对 `isVideo` 生效，因此音频页点击画面没有任何响应，且控制层常驻占位、无法沉浸显示歌词/封面。与视频页的显隐逻辑不一致。
- 优化建议：为音频页定义明确交互（常驻但可收起，或点击切换歌词/封面模式），统一 `controlsShown` 与点击/手势逻辑；更新交互设计与无障碍测试。
- 技能依据：mobile-app-ux-auditor（屏幕层级与交互一致）；compose-expert accessibility（可操作反馈）。
- 状态：已修复（v0.9.8：音视频统一控制层显隐与点击切换）

## [PL-71] 弹层关闭/切集后 TV 焦点落点不明确，可能丢失方向键焦点
- 优先级：P3
- 类别：TV / 焦点 / 无障碍
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:112-116`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSheets.kt:118-137`、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:186-200`
- 现状与影响：`PlayerScreenLayout` 只在控制层隐藏时请求根节点焦点，控制层重新显示时没有明确把焦点放到播放/暂停或上次操作按钮；关闭速度/音量/队列等 `ModalBottomSheet` 后依赖 Compose 默认焦点恢复，若触发按钮已因自动隐藏或切集不可见，D-pad 方向键可能无焦点或需多次按键才能重新得到控制。Android TV 是项目目标平台之一。
- 优化建议：为播放页建立显式焦点恢复策略：控制层刚显示/弹层关闭时把焦点放到播放暂停键（或记住上次焦点按钮），切集后重置到播放键；用 `FocusRequester` + `onFocusChanged` 调试，补 TV D-pad 测试。
- 技能依据：compose-expert accessibility（traversal order/键盘可操作）；jetpack-compose-performance（焦点与语义结构）。
- 状态：已修复（v0.9.7：弹层关闭/切集后延迟归还焦点与重试）

## [PL-72] 关键播放生命周期缺少自动化测试门禁
- 优先级：P2
- 类别：测试 / 质量门禁
- 证据：`app/src/androidTest/java/com/liyifan/oneframe/flow/AppPlayerFlowTest.kt:147-260`、`app/src/test/java/com/liyifan/oneframe/ui/player/PlayerAutoAdvanceControllerTest.kt:1`
- 现状与影响：现有测试集中在纯 domain 策略、Compose 弹层/进度条与一条音频端到端流程；`PlaybackEngine`（字幕附加/移除、均衡器、进度轮询）、`PlaybackService`/MediaSession、`PlayerExternalSubtitle` 异步竞态、`PlayerCapture`、`ScreenRecordingService`、`PiP/配置变化/进程恢复` 均无自动化测试或仪器测试覆盖。PL-01~PL-07 这类问题无法在 CI 阶段被拦截。
- 优化建议：优先为进度竞态、字幕状态机、PlaybackEngine 用 Robolectric/仪器测试建立回归用例；为屏幕录制服务补 MediaProjection 可注入替身测试；将 `assembleDebug/test/lint` 与关键仪器测试纳入 CI 门禁。
- 技能依据：mobile-app-ux-auditor（验证证据与恢复流程）；jetpack-compose-performance（基准/回归验证）。
- 状态：已修复（v0.9.46 补齐后台结束归属、END_OF_CURRENT 标志、自动连播链、会话保留与用户退出生命周期单测）

---

### 检查通过项

- **播放器全局唯一实例**：`AppContainer` 持有唯一 `PlaybackEngine`/ExoPlayer，`PlayerScreen` 通过 `LocalPlaybackEngine` 复用，支持息屏/后台播放；未在组合中重复创建 ExoPlayer（`AppContainer.kt:56`、`PlaybackEngine.kt:48`）。
- **音频焦点与拔耳机**：ExoPlayer 构造时 `setAudioAttributes(USAGE_MEDIA, handleAudioFocus=true)`，并设置 `setHandleAudioBecomingNoisy(true)`，来电/焦点丢失与拔耳机由 Media3 默认处理（`PlaybackEngine.kt:49-59`）。
- **MediaSession 前台服务基础配置**：`PlaybackService` 继承 `MediaSessionService`，声明 `foregroundServiceType="mediaPlayback"`，具备 `FOREGROUND_SERVICE_MEDIA_PLAYBACK` 权限与 `POST_NOTIFICATIONS` 权限；小图标、sessionActivity 已配置（`AndroidManifest.xml:44-50, 175-182`、`PlaybackService.kt:28-45`）。
- **播放/暂停/结束与自动连播策略**：`PlaybackQueuePolicy` 覆盖 OFF/ALL/ONE、用户手动下一首/上一首与自动结束判定，`PlayerAutoAdvanceController` 从实时状态读取设置，后台息屏也走同步准备路径；相关单测存在（`PlaybackQueuePolicyTest.kt`、`PlayerAutoAdvanceControllerTest.kt`）。
- **队列管理**：随机播放保留当前项位置、关闭随机恢复原始顺序、队列移除/撤销/恢复的索引策略均有纯规则与单测（`PlayerViewModel.kt:243-396`、`PlaybackQueuePolicyTest.kt`、`PlaybackShufflePolicyTest.kt`、`QueuePlaybackPolicyTest.kt`）。
- **续播回退与无常驻泄漏**：`PlaybackResumePolicy` 实现片尾 3 秒判定与续播回退，`PlaybackResumePolicyTest.kt` 覆盖；`SeekFramePreviewLoader` 离页取消协程并释放 `MediaMetadataRetriever`（`PlayerSeekPreview.kt:205-212`）。
- **外挂字幕/歌词持久化**：`SubtitleAssociationStore`/`LyricsAssociationStore` 持久化 URI 关联，歌词控制器有 generation 防切集竞态与 IO 读取 512KB 上限（`PlayerLyrics.kt:89-143, 163-191`、`PlayerLyrics.kt:310-328`）；外挂字幕解析失败不崩溃（问题见 PL-04/05/27）。
- **字幕单一呈现与不重复朗读**：视频字幕仅由 Media3 `SubtitleView` 绘制一次，音频页歌词只由 `AudioLyricsView` 文本展示且未设 liveRegion 自动播报，未发现字幕被 Compose 与 PlayerView 双份渲染或 TalkBack 重复朗读的路径（`PlayerScreenLayout.kt:237-297`、`PlayerLyrics.kt:228-284`）。
- **亮度/亮屏管理**：视频页按设置保持屏幕常亮，离开时恢复窗口亮度与系统栏（`PlayerScreenSessionEffects.kt:60-175`）；亮度弹层与手势支持回滚与跟随系统。
- **进度栏无障碍基础**：`PlayerSeekBar` 具备 48dp 触控高度、TalkBack 自定义前后 10 秒/首尾动作、1 秒节流进度语义、RTL 镜像与 D-pad 左右键支持（`PlayerSeekBar.kt:78-246`）。
- **防误触锁定**：锁定态拦截返回键先解锁、DPAD 可唤出解锁浮层、TalkBack 下常显解锁按钮并自动聚焦、进入 PiP 自动解锁（`PlayerLockOverlay.kt:101-236`、`PlayerScreen.kt:186-189`）。
- **触觉与焦点样式统一**：全局 `LocalIndication` 注入 `AppFocusIndication` 提供 TV/键盘焦点描边，播放器按钮遵循 `hapticsEnabled` 开关（`Theme.kt:121`、`PlayerHaptics.kt`）。
- **错误覆盖层基本可用**：`PlaybackErrorPolicy` 按 errorCode 与关键词归类四类错误，原始详情折叠空白并截断 120 码点；`ErrorOverlay`/`EndedOverlay` 均有 `paneTitle`、自动聚焦主按钮、可滚动适配大字体（`PlaybackErrorPolicy.kt:81-110`、`PlayerStateViews.kt:53-226`）。
- **屏幕录制权限与前台服务**：先 `startForeground` 再 `getMediaProjection`，MediaProjection 回调在 createVirtualDisplay 前注册，支持 Android 14 尺寸变化回调、音频配置失败自动降级仅视频、失败统一清理资源（`ScreenRecordingService.kt:123-219, 428-459`；`ScreenRecordingPolicyTest.kt`）。
- **外部 Intent 与深链校验**：外部 URI 仅接受 `content://`/`file://` 并校验长度与控制字符；深链仅接受 `oneframe://player|folder` 规范形式并做路径解码/长度限制；入口 Intent 处理后立即重置为 ACTION_MAIN 防重播（`ExternalFilePolicy.kt:25-58`、`DeepLinkPolicy.kt:33-75`、`MainActivity.kt:92-146`）。
- **通知权限引导文案可访问**：`PlayerNotificationPermissionDialog` 使用 `liveRegion`、`stateDescription`、48dp 按钮高度与焦点环，且 PiP 中不弹说明框（`PlayerNotificationPermission.kt:98-212`）。
- **后台进度节流与无痕跳过**：5 秒节流落盘、无痕播放跳过数据库写入、退出/切后台额外保存，异常读取不写空数据（`PlaybackResumePolicy.kt:15-21`、`PlayerScreen.kt:95-99`、`MainActivity.kt:198-223`）。
- **单测覆盖面（纯规则）**：AbRepeat、AudioEqualizer、AutoPip、DeepLink、Lyrics、PlaybackError、PlaybackQueue、PlaybackResume、PlaybackShare、PlaybackShuffle、PlaybackSpeed、PlaybackTrack、PlayerControlMath、PlayerGesture、PlayerLock、SeekPreview、SleepTimer、SubtitleFile、SubtitleStyle、TileState、VolumeGain、WidgetPlayback 与录屏/外部交接均有对应单测（见 `app/src/test`、`app/src/androidTest` 文件清单）。

---

<a id="domain-10-ft"></a>

# 10 · 功能行为与边界细节审计清单

> 范围：逐功能审查导入、首页、目录、搜索、历史、收藏、标签、隐藏、网络媒体、设置、备份恢复、自动更新、系统入口、播放器高级功能、国际化/RTL 与状态边界。只记录优化点，不修复；未运行任何 Gradle 构建。
> 技能方法：mobile-app-ux-auditor（流程/状态/无障碍/平台习惯）、unhappy-paths（加载/空/错误/慢/权限/重复提交/边界/部分成功）、ux-review（阻塞/应修/文案）、ux-writing（错误/按钮/确认/术语一致）。

## [FT-01] 导入进行中离开页面会取消协程，产生部分落库且无结果反馈
- 优先级：P1
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:171`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:260`；`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:174`；测试缺口：ImportViewModel 无任何单测
- 现状与影响：`importSelected` 在 `viewModelScope` 中逐文件夹写库，顶栏返回与系统返回在导入中仍可用；页面弹出后 ViewModel 销毁、协程取消，已写入的文件夹保留、后续丢弃，首页既没有导入结果 Snackbar 也没有失败提示，用户只看到部分新文件夹。
- 优化建议：导入期间拦截返回并弹出「正在导入，离开将中止」确认，或把导入移到应用级作用域并保证不可取消/回滚；中断时回传「已导入 N 个、中止剩余 M 个」结果。
- 技能依据：unhappy-paths（加载中返回/部分成功）、mobile-app-ux-auditor（长任务生命周期与恢复）
- 验收：对应 domain 单测或仪器测试通过 + 边界场景模拟器回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.4）


## [FT-02] Android 14 部分授权仍强制要求音频权限，只想导入视频的用户被完全挡住
- 优先级：P1
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/MediaPermissions.kt:34`；`app/src/main/java/com/liyifan/oneframe/data/MediaStoreScanner.kt:23`；`app/src/main/java/com/liyifan/oneframe/data/MediaStoreScanner.kt:65`；测试缺口：权限判定无单测
- 现状与影响：`hasPermission` 在 API 34+ 要求 `READ_MEDIA_AUDIO` 且（`READ_MEDIA_VIDEO` 或 `READ_MEDIA_VISUAL_USER_SELECTED`）；用户只允许视频或只允许部分视频时进入导入页仍看到权限拦截页，无法使用已获授权的视频目录。
- 优化建议：按媒体类型分别判定权限，允许「仅有视频权限」进入只展示视频的目录树，并在目录树中解释音频未授权；`scan` 对单个集合 SecurityException 已能容错，应配合 UI 区分。
- 技能依据：mobile-app-ux-auditor（权限拒绝/部分授权状态）、unhappy-paths（Permission denied）
- 验收：对应 domain 单测或仪器测试通过 + 边界场景模拟器回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [FT-03] 扫描过程中可重复点击「重新扫描」，并发覆盖状态
- 优先级：P2
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:85`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:288`；测试缺口：ImportViewModel 无单测
- 现状与影响：`loadCandidates` 只拦 `isImporting` 不拦 `isLoading`，顶栏刷新按钮也只在 `isImporting` 时禁用；扫描中连点会启动多次 MediaStore 全量查询，后完成的旧查询可能覆盖新结果与恢复状态。
- 优化建议：`loadCandidates` 增加 `if (isLoading) return` 或取消旧 Job；刷新按钮在 `isLoading` 时禁用/旋转并给出状态描述。
- 技能依据：unhappy-paths（Double submit）、ux-review（并发状态覆盖）
- 状态：已修复（v0.9.6：扫描中禁用刷新并播报扫描状态）

## [FT-04] 从部分授权升级为完整授权后页面不自动重新扫描
- 优先级：P2
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:101`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:107`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:422`；测试缺口：无 Lifecycle 权限恢复测试
- 现状与影响：`LifecycleResumeEffect` 只刷新 `hasPermission/limitedAccess`，而 `LaunchedEffect(hasPermission)` 以布尔值为 key；从部分授权变为完整授权时 `hasPermission` 仍为 true，不触发重扫，用户返回后仍只看到部分视频，必须手动点重新扫描。
- 优化建议：以「授权级别（无/部分/完整）」作为 LaunchedEffect key，升级为完整权限时自动 `loadCandidates()`，并保留当前路径/勾选。
- 技能依据：unhappy-paths（权限改变后恢复流程）、mobile-app-ux-auditor（部分授权状态）
- 状态：已修复（v0.9.6：权限从部分升级为完整后自动重扫）

## [FT-05] 导入进行中仍可勾选/取消勾选，成功后被统一清空
- 优先级：P2
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:474`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:180`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:185`；测试缺口：无导入中交互测试
- 现状与影响：提交时已快照 `plans`，导入中用户继续改勾选不会进入本次导入，却在成功后因 `selectedPaths = emptySet()` 被全部清掉；用户会误以为新选的文件夹也被导入。
- 优化建议：导入期间禁用勾选/进入目录/搜索（整行 `enabled=false`），或成功时仅移除已导入的路径、保留导入期间新增的选择。
- 技能依据：unhappy-paths（并发修改）、ux-review（输入丢失）
- 状态：已修复（v0.9.6：导入中禁用勾选/进入/搜索并加 ViewModel 守卫）

## [FT-07] 恢复上次浏览目录与勾选时，失效/超限路径被静默丢弃
- 优先级：P2
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportBrowseStateCodec.kt:128`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportBrowseStateCodec.kt:19`；`app/src/test/java/com/liyifan/oneframe/ui/importflow/ImportBrowseRestorePolicyTest.kt:44`；测试缺口：仅验证过滤结果，无用户提示
- 现状与影响：上次勾选的文件夹已删除/无媒体、路径超 500 条或编码超 64KB 时会被静默裁剪；用户重新进入导入页发现勾选少了，无法知道是恢复失败还是被移除。
- 优化建议：恢复结果返回「丢弃数量/原因」，页面用一次性提示条告知「已忽略 N 个失效选择」；超过上限时在 UI 限制勾选并提示。
- 技能依据：unhappy-paths（部分成功/静默失败）、ux-writing（告知发生了什么）
- 状态：已修复（v0.9.6：恢复浏览状态提示失效勾选数量）

## [FT-08] 多文件夹导入无事务、无部分成功汇总
- 优先级：P2
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:174`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:194`；测试缺口：MediaRepository.importFolders 部分失败路径无单测
- 现状与影响：`importFolders` 逐个文件夹循环 insert，后一个文件夹写库失败时前面已落库；`onFailure` 只显示「导入失败：…」，首页无结果消息，用户不知道哪些成功、要不要重试。
- 优化建议：把整批导入放入 Room 事务（或每文件夹事务并收集得失），失败时返回已成功/失败数量并在 Snackbar 说明；重试基于未导入路径。
- 技能依据：unhappy-paths（Partial success）、mobile-app-ux-auditor（数据一致性反馈）
- 状态：已修复（v0.9.33 复核：MediaRepository.kt:289 importFolders 在 folderDao.runImportTransaction 单事务落库并返回 ImportSummary(filesImported/filesSkipped)，ImportTask 状态机反馈结果）

## [FT-09] 大目录/全库扫描无进度计数、无取消入口
- 优先级：P2
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:312`；`app/src/main/java/com/liyifan/oneframe/data/MediaStoreScanner.kt:23`；字符串：`import_scanning`
- 现状与影响：MediaStore 扫描在 IO 线程一次性完成后才返回，界面只有延迟转圈 +「正在扫描本机媒体…」；媒体数量大或存储慢时用户无法判断是否卡死，也无法取消。
- 优化建议：扫描过程中更新已扫描数量（或按视频/音频分段推进进度），提供取消按钮；取消后保留已有树并提示。
- 技能依据：unhappy-paths（Slow >1s/>10s：说明仍在工作并可取消）、mobile-app-ux-auditor（长任务反馈）
- 状态：已修复（v0.9.34 导入扫描阶段/计数进度与取消）

## [FT-11] 切换目录或返回上级会清空搜索框并收起搜索，无法保留搜索上下文
- 优先级：P3
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:121`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:113`；测试缺口：无搜索状态单测
- 现状与影响：`enterDirectory/navigateUp` 每次都清空 `searchQuery`，`currentPath` 变化还会强制 `searchExpanded=false`；用户从搜索结果进入目录核对后再返回，需重新展开并输入关键词。
- 优化建议：进入目录时保留/恢复搜索词与展开状态（或提供「返回搜索结果」），仅在明确点击关闭/清除时清空。
- 技能依据：mobile-app-ux-auditor（导航状态保持）、unhappy-paths（Back mid-flow）
- 状态：已修复（v0.9.8：导入页切换目录保留搜索词并暂停结果展示）

## [FT-12] 部分授权横幅只有「去设置」，缺少系统「选择更多视频」入口
- 优先级：P3
- 类别：导入流程
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportComponents.kt:133`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:84`；字符串：`import_limited_access_message`、`import_go_to_settings`
- 现状与影响：Android 14 部分授权用户只能跳到应用设置重选权限，无法重新拉起系统照片/视频选择器；系统选择器允许用户随选随加，成本更低。
- 优化建议：横幅增加「选择更多视频」按钮，直接再次请求 `READ_MEDIA_VISUAL_USER_SELECTED` 并刷新列表；设置按钮作为次操作。
- 技能依据：mobile-app-ux-auditor（权限恢复路径）、unhappy-paths（Permission denied 的下一步）
- 状态：已修复（v0.9.8：部分授权横幅增加选择更多视频入口）

## [FT-13] 观看状态跨页面口径不一致：自然播完归零后目录显示「未看」、历史显示「已看完」
- 优先级：P1
- 类别：首页 / 目录 / 搜索 / 收藏 / 历史
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/MediaWatchStatusPolicy.kt:18`；`app/src/main/java/com/liyifan/oneframe/domain/HistoryPolicy.kt:86`；`app/src/main/java/com/liyifan/oneframe/domain/MediaBrowsePolicy.kt:48`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:340`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeRails.kt:249`；测试缺口：缺少跨策略一致性测试
- 现状与影响：自然播完时 `persistProgress(duration, duration)` 经 `persistablePositionMs` 归零写入；`HistoryPolicy` 把「0 + 有总时长」判为已看完，`MediaWatchStatusPolicy` 与 `MediaBrowsePolicy` 却把 `positionMs <= 0` 判为未看。结果是看完一集后历史/首页显示已看完，目录卡片徽标为未看，目录筛选「已看完」不含它、「未观看/未看完」反而包含它。
- 优化建议：抽取单一 `WatchStatus` 规则供历史、目录筛选、搜索筛选、卡片徽标复用（用「上次观看时间/已完标记」或统一 0+时长约定），补跨模块一致性单元测试。
- 技能依据：mobile-app-ux-auditor（状态含义一致）、ux-review（跨页语义漂移）
- 合并记录：已合并 PL-12（跨页观看状态口径冲突；原 PL-12 事实描述有误）及 FT-17。
- 验收：对应 domain 单测或仪器测试通过 + 边界场景模拟器回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [FT-14] 首页移除文件夹无撤销，且确认文案与「重新导入可恢复进度」的账本行为不一致
- 优先级：P2
- 类别：首页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:127`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:118`；`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:419`；`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:421`；字符串：`home_delete_folder_dialog_message`
- 现状与影响：目录页批量移除提供可点击「撤销」，首页移除文件夹却立即删除且无撤销；同时 `deleteFolder` 会先写入恢复账本，重新导入同一路径会恢复进度/收藏/隐藏/标签，但对话框却写「移除播放进度」。
- 优化建议：首页移除后给带「撤销」的 Snackbar（快照文件夹和条目），或与目录页共用撤销机制；修正文案说明「条目从媒体库移除，原文件不删除，重新导入同路径可恢复观看记录」。
- 技能依据：unhappy-paths（破坏性操作可恢复）、ux-writing（确认文案需准确描述后果）
- 状态：已修复（v0.9.34 首页文件夹移除可撤销恢复）

## [FT-15] 单文件夹重扫全局互斥，其他入口静默禁用且无取消/进度
- 优先级：P2
- 类别：首页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:429`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:367`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:246`；测试缺口：HomeViewModel 重扫路径无单测
- 现状与影响：任一文件夹重扫期间 `rescanEnabled = scanningFolderId == null`，其他文件夹菜单的「重新扫描更新」变灰但文案不改，用户不解为何不可点；重扫每次全量扫描 MediaStore，无法取消，也不显示进度。
- 优化建议：菜单项禁用时显示「另一个文件夹正在扫描」，扫描中卡片显示可取消按钮；按 sourcePath 过滤 MediaStore（或只扫描目标目录）并报告新增/移除数量。
- 技能依据：unhappy-paths（Disabled 需说明原因、Slow 可取消）、ux-review（并发操作可见性）
- 状态：已修复（v0.9.40 单文件夹重扫接入扫描进度与取消/失效移除统计）

## [FT-16] 文件夹重命名失败时 Snackbar 与弹窗内联错误重复展示
- 合并记录（R2）：已合并 CP-51（R2E：HomeViewModel.renameFolder 双反馈同源）
- 优先级：P2
- 类别：首页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:152`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:164`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:89`；测试缺口：HomeRenameFeedbackTest 只测文案映射
- 现状与影响：`renameFolder` 无论成功失败都写入 `_rescanState.message`，HomeRoute 用 Snackbar 展示；失败时 `onResult(error)` 同时在对话框内显示 `AppStatusMessage`，弹窗遮罩后又出现一条同样错误提示。
- 优化建议：重命名结果由弹窗内联独占展示，仅在成功关闭弹窗后用 Snackbar 报成功；失败时不写全局消息。
- 技能依据：ux-review（重复反馈）、ux-writing（错误就近字段显示）
- 状态：已修复（v0.9.6：文件夹重命名失败仅弹窗内联展示）

## [FT-20] 首页清空最近播放无撤销，也未提示对继续观看与桌面组件的影响
- 优先级：P3
- 类别：首页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:59`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:211`；字符串：`home_clear_recent_dialog_message`
- 现状与影响：确认后立即 `clearRecentlyPlayed`，没有撤销；清空后首页继续观看、动态快捷方式、桌面小组件会一起失去可续播目标，对话框只说清除最近播放列表。
- 优化建议：确认文案补充影响范围；清空后 Snackbar 提供「撤销」，或在清空前保留一批最近记录用于恢复。
- 技能依据：unhappy-paths（批量删除的可恢复性）、ux-writing（确认说明后果）
- 状态：已修复（v0.9.8：首页清空最近播放支持撤销恢复 lastPlayedAt）

## [FT-21] 可见媒体为 0 时隐藏整个播放/播放列表菜单，M3U 导入不可达
- 优先级：P2
- 类别：目录页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:350`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:348`；测试缺口：无 Compose 测试覆盖空筛选态菜单
- 现状与影响：`PlayQueueMenu` 在 `mediaCount <= 0` 时直接 `return`；当筛选/搜索无结果、目录只有子文件夹或目录为空时整个入口消失，用户无法导入 M3U 播放列表，也看不到「导入播放列表」能力。
- 优化建议：菜单入口常驻（或至少在文件夹存在时显示），「播放全部/随机/导出」按媒体数禁用，仍保留「导入 M3U 播放列表」，并说明导入匹配当前文件夹全部媒体而非仅可见项。
- 技能依据：unhappy-paths（Empty 状态需给出创建首个动作）、mobile-app-ux-auditor（入口可发现性）
- 状态：已修复（v0.9.6：播放队列菜单常驻保留 M3U 导入入口）

## [FT-23] 批量标记已看完会静默跳过未知时长条目，无部分成功说明
- 优先级：P2
- 类别：目录页
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:100`；`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:365`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:503`；字符串：`folder_mark_watched_success_format`
- 现状与影响：SQL 条件 `durationMs > 0`，选择 5 项仅有 3 项有总时长时只更新 3 项，提示「已将 3 项标记为已看完」，没有解释剩余 2 项为何未处理；用户以为全部成功。
- 优化建议：统计跳过数量与原因（时长未知），在结果消息中明确「3 项已标记，2 项因时长未知未处理」，或对未知时长禁用该项并说明。
- 技能依据：unhappy-paths（Partial success）、ux-writing（结果说明具体数量与原因）
- 状态：已修复（v0.9.6：批量标记已看完区分部分跳过说明）

## [FT-25] 标签弹层关闭再打开时，在途写入会让点击被静默忽略
- 优先级：P2
- 类别：目录页 / 标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagController.kt:134`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagController.kt:135`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagController.kt:204`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:85`
- 现状与影响：`toggleTag`/`createTag` 在 `mutationJob/createJob` 仍活跃时直接 return；`dismiss()` 重置了 `pendingTagIds/creating`，新弹层 `interactionEnabled=true`，所以按钮可点但点击无效，用户以为应用卡住。
- 优化建议：把 `mutationJob?.isActive`/`createJob?.isActive` 纳入 `FolderTagUiState` 的忙碌态并禁用交互、显示进行中；或在打开新弹层时取消旧任务并重置状态。
- 技能依据：unhappy-paths（Disabled 原因可见）、ux-review（重复提交与状态一致）
- 状态：已修复（v0.9.6：标签弹层关闭取消在途写入）

## [FT-27] 标签筛选被删除/仅子文件夹目录时缺少状态反馈
- 优先级：P2
- 类别：目录页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:107`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:173`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderContent.kt:220`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:518`
- 现状与影响：标签被删除后筛选自动回落 `null` 无提示；当前目录只有子文件夹、没有直属媒体（`mediaInDirectoryCount==0`）时，即使启用了标签/收藏/类型筛选也不进入 `FilterEmptyState` 分支，页面看起来像「筛选没生效」。
- 优化建议：标签失效时提示「该标签已被删除，已清除筛选」；当筛选激活且无直属结果时，无论目录是否有子文件夹都展示「当前筛选下无直属媒体，可进入子文件夹」的说明与清除筛选动作。
- 技能依据：unhappy-paths（Empty 状态解释原因）、ux-writing（筛选无结果可恢复）
- 状态：已修复（v0.9.6：标签筛选被删回落提示与无直属媒体空态）

## [FT-29] 多选态下子文件夹卡片仍可点击/聚焦但无效果
- 优先级：P3
- 类别：目录页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderContent.kt:163`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderContent.kt:288`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:70`
- 现状与影响：子文件夹的 `onClick` 只在内部判断 `if (!selectionMode)`，卡片仍保留点击态、涟漪与按钮语义；多选时点击无任何反应，TalkBack 仍播报可点击。
- 优化建议：把 `enabled = !selectionMode` 传入子文件夹卡片/行，禁用时去除点击语义或展示「多选时不可进入子文件夹」的提示。
- 技能依据：mobile-app-ux-auditor（无障碍语义与禁用态）、unhappy-paths（Disabled 需自解释）
- 状态：已修复（v0.9.7：多选态子文件夹卡片禁用点击与聚焦）

## [FT-31] 导出 M3U 仅导出当前可见筛选结果，界面无显式范围说明
- 优先级：P3
- 类别：目录页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:138`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderControls.kt:365`；字符串：`folder_export_playlist_state_description`
- 现状与影响：只有 TalkBack 的 `stateDescription` 说明「当前可见 N 个」，视觉用户看到菜单项「导出 M3U 播放列表」时会以为导出整个文件夹，筛选后导出会丢失未显示条目。
- 优化建议：菜单项文案或二次确认中显示「导出当前列表 N 条」，并在筛选生效时提示范围；或提供「导出全部/导出当前筛选」二选一。
- 技能依据：ux-writing（按钮需说明作用范围）、unhappy-paths（隐藏前提条件）
- 状态：已修复（v0.9.7：M3U 导出菜单显示当前可见数量范围）

## [FT-32] M3U 导入仅按 URI 精确匹配且限定当前文件夹，失败原因不可见
- 优先级：P3
- 类别：目录页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderPlaylistImporter.kt:61`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderPlaylistImportDialog.kt:63`；`app/src/main/java/com/liyifan/oneframe/domain/M3uPlaylistPolicy.kt`
- 现状与影响：匹配以 `uri` 字符串相等为唯一依据，从其他设备/重扫描后 URI 变化的 M3U 全部不匹配；未匹配与重复条目只显示数量，用户无法核对具体文件或按文件名兜底匹配。
- 优化建议：确认弹窗列出未匹配条目标题/文件名并可展开；增加按文件名/相对路径的二级匹配策略（带开关与提示），无匹配时提示「仅支持本设备导出的 M3U」。
- 技能依据：unhappy-paths（Partial success/Dead end）、ux-writing（解释为何失败）
- 状态：已修复（v0.9.33 复核：FolderPlaylistImporter.kt:53-58 新增 fileNameMatchedCount/unmatchedTitles 预览，支持文件名兜底匹配与未匹配标题展示）

## [FT-33] 列表「添加于」固定 yyyy-MM-dd，与历史页本地化日期格式不一致
- 优先级：P3
- 类别：目录页 / 国际化
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/FolderListMetaPolicy.kt:22`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:521`；`app/src/main/res/values-en/strings_history.xml:57`
- 现状与影响：目录列表按英文 `yyyy-MM-dd` 显示日期，历史页中文为「M月d日」、英文为「M/d」；同一应用内日期格式不统一，且未考虑用户地区习惯。
- 优化建议：用 Android `DateFormat.getDateInstance` 按当前 Locale 格式化，或与历史页共用日期格式化组件与资源模板。
- 技能依据：ux-writing（一致性与本地化）、mobile-app-ux-auditor（平台格式习惯）
- 状态：已修复（v0.9.9：目录添加日期改为本地化日期格式）

## [FT-34] 搜索历史记录每次防抖成功查询，输入中间态污染最近搜索
- 优先级：P2
- 类别：搜索
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:346`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:365`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:379`；测试缺口：SearchViewModel 无任何单测
- 现状与影响：每次停止输入 200ms 后的成功查询都会 `recordHistory`，输入「复仇者联盟」过程中停顿会产生「复」「复仇者」等历史；10 条上限很快被前缀词占满，最近搜索不可用。
- 优化建议：只在用户按 IME 搜索（`submitQuery`）、点击历史/结果或离开有效搜索时写入历史；忽略短于 2 字符查询，并补 SearchViewModel 防抖与历史单测。
- 技能依据：unhappy-paths（输入过程副作用）、ux-review（状态污染）
- 状态：已修复（v0.9.6：搜索历史仅在显式提交/选择/离开时写入）

## [FT-35] 新查询防抖期内仍展示旧结果并按新词高亮
- 优先级：P2
- 类别：搜索
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:151`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:162`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:347`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:253`
- 现状与影响：`onQueryChange` 立即更新 `query` 但 `phase` 仍是上一次的 `Results`，到 200ms 后才变 `Loading`；这段时间列表是旧结果，却按新查询词高亮位置与标题，筛选/数量也与新词不符。
- 优化建议：输入变化时立即进入「防抖/加载中」状态（可保留旧结果但淡化并禁用点击），或让结果与生成它的查询词绑定，不匹配时不显示旧列表。
- 技能依据：ux-review（过期状态展示）、unhappy-paths（Slow/Loading 反馈）
- 状态：已修复（v0.9.6：输入变化立即 Loading 不展示旧结果）

## [FT-37] 离开搜索页后查询、筛选、排序与结果全部丢失
- 优先级：P2
- 类别：搜索
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:194`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:113`；测试缺口：无搜索返回恢复测试
- 现状与影响：SearchViewModel 随搜索路由弹出销毁；用户搜索并筛选后点开一个结果播放，返回首页/再次进入搜索时查询为空，只能靠历史重搜，排序和筛选全部重置。
- 优化建议：把最近一次查询/筛选/排序保存在 SavedStateHandle 或轻量持久化中，重新进入搜索页自动恢复；提供显式清除。
- 技能依据：mobile-app-ux-auditor（流程保持与返回体验）、unhappy-paths（Back mid-flow）
- 状态：已修复（v0.9.6：新增搜索会话持久化恢复查询筛选排序）

## [FT-39] 搜索输入与搜索历史条目没有长度上限
- 优先级：P3
- 类别：搜索
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/MediaSearchPolicy.kt:247`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:426`；测试缺口：MediaSearchPolicyTest 无超长查询用例
- 现状与影响：`normalizeHistoryQuery` 只 trim，输入框无 maxLength；粘贴超长文本会生成超长 LIKE 模式并写入 SharedPreferences 历史（10 条无总长度限制），可能造成查询缓慢/偏好文件膨胀。
- 优化建议：输入框限制合理长度（如 200 字符）并显示截断提示；历史编码设置单条与总长度上限，超限截断或忽略。
- 技能依据：unhappy-paths（Limits 边界输入）、ux-writing（截断提示）
- 状态：已修复（v0.9.7：搜索输入与历史条目增加长度上限）

## [FT-40] 单条删除搜索历史无撤销
- 优先级：P3
- 类别：搜索
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:355`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:382`；测试缺口：无历史删除 UI 测试
- 现状与影响：清空全部历史有确认弹窗，单条删除却点击即删且无撤销；误点 48dp 关闭按钮后需重新输入搜索才能恢复该历史。
- 优化建议：删除后 Snackbar 提供「撤销」，与清空历史的确认策略保持一致。
- 技能依据：unhappy-paths（可恢复性一致性）、ux-review（同类操作一致性）
- 状态：已修复（v0.9.7：单条删除搜索历史支持撤销恢复原顺序）

## [FT-41] 搜索结果只高亮标题与位置；仅文件名命中时用户看不到命中依据
- 优先级：P3
- 类别：搜索
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:180`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:190`；`app/src/main/java/com/liyifan/oneframe/domain/MediaSearchPolicy.kt:105`
- 现状与影响：搜索匹配 `title` 或 `fileName`，但结果行只渲染标题与位置标签；改过显示标题后按原文件名搜索能搜到结果，却没有任何高亮或文件名信息，用户会质疑为何出现该条目，且无法再次定位。
- 优化建议：当命中仅发生在文件名且与标题不同时，在副标题展示并高亮文件名（或提供匹配字段片段）。
- 技能依据：ux-writing（解释结果）、unhappy-paths（可理解性）
- 状态：已修复（v0.9.8：搜索仅文件名命中时展示文件名）

## [FT-43] 历史隐藏媒体无撤销/无去隐藏入口
- 优先级：P2
- 类别：历史
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt:238`；`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryRowMenu.kt:136`；字符串：`history_message_hidden_format`
- 现状与影响：菜单「隐藏此媒体」点击即把 `isHidden=true`，条目从历史、目录、搜索、收藏同时消失，仅提示「已隐藏『标题』」；没有撤销或跳转隐藏列表。
- 优化建议：与目录/搜索隐藏统一：Snackbar 加「撤销/查看隐藏媒体」，或提供「隐藏并移出历史」的明确菜单说明与恢复提示。
- 技能依据：unhappy-paths（恢复路径）、mobile-app-ux-auditor（可发现性）
- 状态：已修复（v0.9.6：历史隐藏提供撤销）

## [FT-45] 历史筛选时统计卡仍显示全量统计且无「全部记录」标识
- 优先级：P3
- 类别：历史
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt:149`；`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryScreen.kt:253`；测试缺口：HistoryViewModel 无单测
- 现状与影响：筛选「视频」后列表只有 3 条，但顶部统计卡仍显示全部 100 条的总数/累计观看；没有说明这是全量口径，用户会以为筛选失效或数字错误。
- 优化建议：统计卡标注「全部历史」口径，或在筛选时同步显示「当前筛选 N 条 / 全部 M 条」。
- 技能依据：ux-writing（数字口径清晰）、ux-review（信息一致性）
- 状态：已修复（v0.9.7：历史统计卡筛选时注明基于全部记录）

## [FT-47] 收藏页取消收藏立即消失，无撤销
- 优先级：P2
- 类别：收藏
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesViewModel.kt:218`；`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesScreen.kt:61`；测试缺口：FavoritesViewModel 无任何单测
- 现状与影响：收藏行尾星标是唯一取消入口，点击即写入 `isFavorite=false` 并由 Flow 移除该行，Snackbar 只显示「已取消收藏」；误点后需回到原目录重新找并收藏。
- 优化建议：取消收藏后 Snackbar 提供「撤销」（保留原分组与排序位置），与目录页移除的撤销模式一致。
- 技能依据：unhappy-paths（可恢复性）、ux-review（一致反馈）
- 状态：已修复（v0.9.6：收藏取消收藏提供撤销）

## [FT-48] 收藏页隐藏无撤销、无恢复入口
- 优先级：P2
- 类别：收藏
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesViewModel.kt:232`；`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:290`；字符串：`favorites_message_hidden_format`
- 现状与影响：隐藏按钮与取消收藏按钮并排 48dp，单击隐藏后条目同时从收藏/目录/搜索/历史消失，仅提示标题，没有撤销或入口说明。
- 优化建议：提供「撤销」与「查看隐藏媒体」快捷动作；按钮说明从「隐藏」改为更明确的「隐藏此媒体」并保持图标与文案语义一致。
- 技能依据：unhappy-paths（恢复路径）、ux-writing（动作命名清晰）
- 状态：已修复（v0.9.6：收藏隐藏提供撤销）

## [FT-49] 收藏页标签筛选后类型计数芯片与实际数量不一致
- 优先级：P3
- 类别：收藏
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:109`；`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesViewModel.kt:313`
- 现状与影响：统计 `favoritesStats(keys)` 基于全部收藏计算，不受已选标签影响；选中标签后「全部 20 / 视频 12」仍显示全量计数，而下方只列出该标签下的 2 条，用户会误判筛选结果数量。
- 优化建议：计数按当前标签/其他筛选动态计算，或在标签激活时改为展示「当前标签 N 条」。
- 技能依据：ux-review（信息一致）、mobile-app-ux-auditor（状态清晰）
- 状态：已修复（v0.9.8：收藏类型计数按当前标签筛选动态统计）

## [FT-50] 收藏页缺少批量操作
- 优先级：P3
- 类别：收藏
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:129`；`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesScreen.kt:94`；测试缺口：无批量收藏 UI 测试
- 现状与影响：收藏条目多时取消收藏、隐藏、添加标签只能逐行操作；无法复用目录页已有的多选/批量打标签能力，整理收藏成本高。
- 优化建议：支持长按进入多选，提供批量取消收藏/隐藏/打标签/导出所选；或提供「清除全部收藏」确认入口。
- 技能依据：mobile-app-ux-auditor（批量效率）、happy-path 成本削减
- 状态：已修复（v0.9.41 收藏页多选批量取消收藏（可撤销）与播放所选）

## [FT-52] 标签新建输入框无 IME 提交、无实时校验
- 优先级：P2
- 类别：标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:158`；`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:179`；`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:196`；测试缺口：无 TagsScreen UI 测试
- 现状与影响：`OutlinedTextField` 没有 `keyboardOptions/keyboardActions`，键盘回车不提交；校验只在点击「新建」后触发，用户输入 25 字或斜杠时直到提交才知道要求，按键还可在忙碌时保持在屏上。
- 优化建议：加 `ImeAction.Done` 提交；输入超过 24 码点/含非法字符时实时提示并禁用按钮，显示字数上限；成功后收起键盘。
- 技能依据：ux-writing（Validation 就近及时）、unhappy-paths（Validation error）
- 状态：已修复（v0.9.6：标签新建输入支持 IME 提交与实时校验）

## [FT-53] 编辑标签弹窗未自动聚焦或全选名称
- 优先级：P3
- 类别：标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:332`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:183`
- 现状与影响：与文件夹重命名弹窗自动聚焦、目录标题编辑自动聚焦不同，标签编辑弹窗打开后用户必须再点输入框并手动删除旧名才能重命名，步骤多一步。
- 优化建议：打开时自动聚焦并选中全部文本（`TextFieldValue` selection），保持 48dp 按钮与错误展示。
- 技能依据：mobile-app-ux-auditor（减少操作成本）、ux-review（同类弹窗一致性）
- 状态：已修复（v0.9.7：编辑标签弹窗自动聚焦并全选名称）

## [FT-54] 合并标签无撤销，目标列表不可搜索
- 优先级：P3
- 类别：标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsScreen.kt:455`；`app/src/main/java/com/liyifan/oneframe/ui/tags/TagsViewModel.kt:143`；测试缺口：TagsViewModel 无合并成功/失败流程测试
- 现状与影响：合并会删除来源标签并迁移全部关联，无法撤销；标签很多时弹窗内只有 176dp 高的可滚动单选列表，无搜索或按最近使用排序，查找目标困难。
- 优化建议：合并成功后 Snackbar 提供「撤销」（保存来源标签与关联快照）；目标列表加搜索框或支持按名称快速筛选。
- 技能依据：unhappy-paths（破坏性操作恢复）、mobile-app-ux-auditor（长列表查找）
- 状态：已修复（v0.9.8：标签合并支持撤销与目标搜索）

## [FT-55] 标签弹层快速新建时关联失败仍回调成功并清空输入
- 优先级：P3
- 类别：标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagController.kt:211`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagController.kt:225`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagController.kt:235`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:212`
- 现状与影响：`createTag` 成功但 `addTagToMedia` 抛异常时，错误写入状态并通过 Snackbar 提示，但 `onResult(null)` 仍执行，弹窗清空输入并关闭焦点，用户需重新输入且不知道新标签尚未关联。
- 优化建议：关联失败时回调对应错误（或保留输入与聚焦），提示「标签已创建但关联失败，请重试」并提供重试；区分创建失败与关联失败。
- 技能依据：unhappy-paths（Partial success）、ux-writing（准确描述失败阶段）
- 状态：已修复（v0.9.7：标签快速新建关联失败保留输入并提示）

## [FT-56] 文件夹标签弹层的四个「预设标签」硬编码，无法配置或隐藏
- 优先级：P3
- 类别：标签
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:131`；`app/src/main/res/values/strings_folder.xml:115`
- 现状与影响：每个媒体标签弹层固定显示「精选/重要/稍后看/待处理」，点选会在不存在时自动创建；不使用这些标签的用户会被迫看到，且与个人标签命名冲突。
- 优化建议：改为展示用户最近使用/常用标签，或允许在标签管理中隐藏预设；首次展示时说明点击会创建标签。
- 技能依据：mobile-app-ux-auditor（减少噪音、尊重用户模型）、ux-writing（行为可预期）
- 状态：已修复（v0.9.7：标签弹层仅无标签时显示快捷预设）

## [FT-58] 隐藏媒体页缺少加载态，首次进入先闪现空态
- 优先级：P2
- 类别：隐藏媒体
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:64`；`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:67`；`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:132`
- 现状与影响：`collectAsStateWithLifecycle(initialValue = emptyList())` 首帧即按空列表渲染「没有隐藏的媒体」，待 Room Flow 返回才切换；已有隐藏项时用户会先看到空态闪烁，仓库缺失/读取异常也伪装成空态。
- 优化建议：引入 Loading/Error/Empty/List 四态（与历史/收藏页一致，使用 DelayedLoadingIndicator），异常时提供重试提示。
- 技能依据：unhappy-paths（Loading/Empty/Error 状态矩阵）
- 状态：已修复（v0.9.7：隐藏媒体页增加加载错误重试态）

## [FT-59] 隐藏后无撤销/引导，入口只藏在设置；空态说明与实际隐藏来源不符
- 合并记录：已合并去重重复条目 FT-59, UX-50
- 优先级：P2
- 类别：隐藏媒体
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:604`；`app/src/main/res/values/strings_hidden.xml:5`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:216`；`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesComponents.kt:290`
- 现状与影响：隐藏可在目录多选、搜索、历史、收藏触发，但恢复入口只在 设置 > 媒体库 > 隐藏的媒体；隐藏后的提示不提入口；空态文案只说「在目录页多选媒体并点击隐藏后会出现」，与搜索/历史/收藏隐藏来源不符。
- 优化建议：统一隐藏反馈带「查看隐藏媒体/撤销」；空态文案列出所有来源；首页或目录筛选栏提供隐藏媒体快捷入口及计数。
- 技能依据：mobile-app-ux-auditor（可发现性/恢复路径）、ux-writing（文案与功能一致）
- 状态：已修复（v0.9.35 隐藏入口均有撤销 + 取消隐藏撤销/空态来源说明）

## [FT-60] 隐藏页单条取消隐藏无忙碌保护；全部恢复部分失败无说明
- 优先级：P3
- 类别：隐藏媒体
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:75`；`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:90`；`app/src/main/java/com/liyifan/oneframe/ui/hidden/HiddenMediaScreen.kt:212`
- 现状与影响：`onUnhide` 连点会发起多次写库与多次 Snackbar 堆叠；`setHiddenBatch` 返回受影响数，`affected > 0` 即当全部成功，实际部分失败时仍报「已恢复显示全部 N 项」。
- 优化建议：记录单条/批量进行中 id 并禁用按钮；批量比较请求数与受影响数，部分失败时提示「恢复 X 项，Y 项失败，请重试」。
- 技能依据：unhappy-paths（重复提交/Partial success）
- 状态：已修复（v0.9.7：隐藏页单条取消隐藏忙碌保护与部分恢复提示）

## [FT-62] 已保存网络地址/收藏无法编辑链接或标题
- 合并记录：已合并去重重复条目 FT-67
- 优先级：P2
- 类别：网络媒体
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:249`；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:345`；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:258`
- 现状与影响：历史/收藏行只有播放、星标、删除；带签名/token 的链接过期或域名变更时只能删除重建，标题由 URL 自动截取且不可改名，收藏多时难以辨认。
- 优化建议：行菜单增加「编辑链接/重命名」；编辑时预填并复用同一校验与去重逻辑，保留收藏标记与最近使用时间。
- 技能依据：mobile-app-ux-auditor（重复任务成本）、unhappy-paths（失败恢复路径）
- 状态：已修复（v0.9.7：网络媒体历史支持编辑链接与标题）

## [FT-63] 网络媒体弹窗自动聚焦并弹键盘，遮挡历史/收藏列表
- 优先级：P2
- 类别：网络媒体
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:129`；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:146`；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:243`
- 现状与影响：每次打开弹窗都 `requestFocus()`，系统键盘自动弹出，把下方最近与收藏列表压到屏幕上方，用户想直接点历史重播必须先手动收键盘。
- 优化建议：仅在输入框被点击时聚焦；或默认让历史/收藏列表优先可见，把输入框放在顶部但不强制弹键盘（可提供「输入新链接」按钮展开）。
- 技能依据：mobile-app-ux-auditor（输入负担）、ux-review（弹窗内容可见性）
- 状态：已修复（v0.9.9：网络媒体弹窗不再抢焦点遮挡列表）

## [FT-64] 外部媒体失效文案误称「网络媒体链接」，且缺少重新输入入口
- 优先级：P2
- 类别：网络媒体 / 外部打开
- 证据：`app/src/main/res/values/strings_player.xml:59`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:128`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:229`
- 现状与影响：`PlayerLoadError.EXTERNAL_MEDIA_MISSING` 同时用于网络直链与系统分享/打开的文件，但文案只写「外部媒体地址已失效，请重新输入」；分享本地文件后被回收时没有「重新输入」按钮，错误页只有返回媒体库。
- 优化建议：区分网络链接与本地分享文件两类文案；网络链接错误页增加「重新输入链接」按钮（回首页并打开弹窗），本地文件增加「重新选择文件」或返回说明。
- 技能依据：ux-writing（错误针对对象与动作）、unhappy-paths（Dead end）
- 状态：已修复（v0.9.9：外部媒体失效文案中性化并新增重新输入链接弹窗）

## [FT-66] 清空网络媒体最近记录无确认无撤销
- 优先级：P3
- 类别：网络媒体
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:226`；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:229`；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaHistory.kt:170`
- 现状与影响：点击「清空最近」立即移除全部非收藏记录，无确认无撤销；虽然收藏保留，但最近记录常含未收藏的临时地址，误点后需重新找链接。
- 优化建议：加轻量确认或 Snackbar「撤销」；至少提示「已清空最近记录，收藏已保留」。
- 技能依据：unhappy-paths（批量删除确认/恢复）、ux-writing（结果说明）
- 状态：已修复（v0.9.7：清空网络媒体最近记录补确认弹窗）

## [FT-70] 媒体库备份跳过项只给数量，不说明原因与前置步骤
- 优先级：P2
- 类别：备份与恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:212`；`app/src/main/res/values/strings_settings.xml:227`；`app/src/main/java/com/liyifan/oneframe/data/MediaBackupRepository.kt:65`
- 现状与影响：备份按 URI 匹配当前媒体库；在空库或重装后先导入备份、后导入文件夹时所有条目被跳过，提示只是「已恢复 0 条，跳过 N 条」，用户会以为备份损坏或恢复失败。
- 优化建议：当跳过数 > 0 时解释「未在当前媒体库找到对应 URI，请先导入原文件夹再恢复」，提供「保留文件稍后重试」；导入前预检匹配数。
- 技能依据：ux-writing（解释失败原因与下一步）、unhappy-paths（跳过原因）
- 状态：已修复（v0.9.6：备份跳过项提示先导入对应文件夹）

## [FT-71] 备份与隐私说明和实际数据范围不一致
- 合并记录：已合并去重重复条目 COPY-03
- 优先级：P2
- 类别：备份与恢复 / 隐私
- 证据：`app/src/main/res/values/strings_settings.xml:201`；`app/src/main/res/values/strings_settings.xml:224`；`app/src/main/res/values/strings.xml:38`；`app/src/main/java/com/liyifan/oneframe/domain/LibraryBackup.kt:27`；测试缺口：LibraryBackupTest 已覆盖 v3 isHidden/tags，但文案无门禁
- 现状与影响：媒体库备份 v3 已包含标签与隐藏状态，但设置副标题、导出成功文案与「关于」隐私说明仍只写进度/收藏；隐藏状态涉及敏感偏好，用户无法从文案获知备份包含它。
- 优化建议：统一更新三处文案为「播放进度、最近播放时间、收藏、隐藏状态与标签」，并在导入说明中列出将恢复的内容。
- 技能依据：ux-writing（透明与一致）、mobile-app-ux-auditor（隐私说明一致性）
- 状态：已修复（v0.9.7：设置页备份范围补齐隐藏状态）

## [FT-72] 恢复默认设置只清 app_settings，其余偏好与引导标记不重置
- 优先级：P2
- 类别：设置
- 证据：`app/src/main/java/com/liyifan/oneframe/data/AppSettingsRepository.kt:89`；`app/src/main/res/values/strings_settings.xml:236`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportBrowseStateStore.kt:30`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:91`；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaHistoryStore.kt`
- 现状与影响：弹窗承诺「重置所有设置项」，但搜索历史、网络媒体最近/收藏、导入页上次目录与勾选、目录排序/视图偏好、通知权限引导标记都不在 `app_settings` 中，重置后仍保留；用户对「恢复默认」范围产生误解。
- 优化建议：确认弹窗逐项列出不受影响范围（媒体库、播放进度、搜索/网络历史、导入选择、目录偏好），或提供单独开关让用户选择是否一并清除本地偏好。
- 技能依据：ux-writing（确认说明准确范围）
- 状态：已修复（v0.9.33 复核：strings_settings.xml:309 恢复默认副标题明确列出不影响范围（媒体库/播放进度/搜索与网络历史/导入浏览记录），确认弹窗一致）

## [FT-73] 媒体库统计排除隐藏媒体，但标签写「媒体总数」
- 优先级：P3
- 类别：设置
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:142`；`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:116`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsLibraryStatsSection.kt:64`；字符串：`settings_stats_total_label`
- 现状与影响：统计基于 `observeAllItems()`（已过滤隐藏项）；隐藏 10 个媒体后「媒体总数」和文件夹计数减少，但设置其它位置显示隐藏计数，两个数字口径不一致且无说明。
- 优化建议：统计说明「不含隐藏媒体」，或单独展示隐藏数量并在总数中包含；保证与首页文件夹计数口径一致。
- 技能依据：ux-writing（口径清晰）、ux-review（数字一致）
- 状态：已修复（v0.9.7：统计标签注明不含隐藏媒体）

## [FT-74] 缓存读取失败后无重试按钮
- 优先级：P3
- 类别：设置
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsCacheSection.kt:61`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsCacheSection.kt:162`
- 现状与影响：`cacheUsage` 异常时显示「无法读取缓存信息」，但只有「清除缓存」按钮；用户只能离开页面再回来或切后台才能重新读取，失败态没有直接恢复操作。
- 优化建议：readFailed 时在文案旁提供「重试」按钮调用 `refresh()`，并禁用清除或说明可继续清除。
- 技能依据：unhappy-paths（Error 状态给出下一步）
- 状态：已修复（v0.9.7：缩略图缓存读取失败提供重试按钮）

## [FT-75] 备份导出/导入没有进行中状态，可重复触发
- 优先级：P3
- 类别：备份与恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:71`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:97`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:251`
- 现状与影响：四个回调直接 `launcher.launch(...)`，没有 `isExporting/isImporting` 标志；在文件选择器返回前连续点击会多次拉起选择器/多次写文件，多次导入还会互相覆盖与连续 Snackbar。
- 优化建议：增加进行中状态并禁用对应按钮；导入/导出期间显示进度文案与状态描述。
- 技能依据：unhappy-paths（Double submit/防重复）
- 状态：已修复（v0.9.7：设置与媒体库备份增加进行中禁用态）

## [FT-76] 备份字段错误直接显示原始 JSON 字段名
- 优先级：P3
- 类别：备份与恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:280`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:306`；字符串：`settings_backup_error_field_type_format`
- 现状与影响：错误提示为「备份字段类型错误：preferredAudioLanguage」之类英文键名，中文用户无法对应到界面上的「首选音轨语言」，也不知道该修改文件还是换备份。
- 优化建议：建立字段键到用户可读名称的映射（含未知键回退「该字段」），错误文案给出「请使用应用导出的备份文件」。
- 技能依据：ux-writing（用户语言而非内部标识）、unhappy-paths（Validation error 可操作）
- 状态：已修复（v0.9.7：备份字段错误文案改为可读导出文件提示）

## [FT-77] 应用内无语言切换入口，只能依赖系统每应用语言
- 优先级：P3
- 类别：国际化
- 证据：`app/src/main/res/xml/locales_config.xml:2`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:343`；测试缺口：无语言切换 UI 测试
- 现状与影响：应用支持中/英但 `localeConfig` 只让 Android 13+ 用户在系统设置里修改；应用内设置没有「语言」入口，Android 12 及以下用户无法切换，也不清楚当前为何显示某语言。
- 优化建议：在设置 → 外观或高级中增加语言入口（跟随系统/简体中文/English），Android 13+ 可跳转系统每应用语言设置并在低版本使用 AppCompatDelegate 或提示。
- 技能依据：mobile-app-ux-auditor（平台习惯与可发现性）
- 状态：已修复（v0.9.40 设置高级页应用语言切换（跟随系统/中文/English）+ 轻量语言存储与多上下文传播）

## [FT-79] 忽略版本后设置页「检查更新」被跳过且误报「已是最新版本」
- 优先级：P1
- 类别：自动更新
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:354`；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:228`；`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:458`；`app/src/main/res/values/strings_update.xml:9`；测试缺口：UpdateManager 手动检查/跳过流程无单测
- 现状与影响：「忽略此版本」文案承诺「可在设置中手动更新」，但 `manualCheck` 传入 `forceDownload=false`，`checkInternal` 遇到 `skippedForLatest != null` 直接 return，不下载也不呈现 `availableVersionName` 的可下载操作；随后 `updateStatusText` 在 `lastCheckedAtMs != null` 时显示「已是最新版本」，用户无法从设置页手动更新被忽略版本。
- 优化建议：`manual=true` 时忽略 skipped 提前返回并允许下载/提供「下载被忽略版本」按钮；状态文案优先判断 `availableVersionName` 显示「发现 vX（已忽略）」，而非「已是最新」。补对应状态机测试。
- 技能依据：unhappy-paths（用户按提示走却无法完成，Dead end）、ux-writing（文案与行为一致）
- 验收：对应 domain 单测或仪器测试通过 + 边界场景模拟器回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [FT-80] 「忽略此版本」无确认且设置页无解除忽略入口
- 优先级：P2
- 类别：自动更新
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:151`；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:555`；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:323`
- 现状与影响：弹窗里「忽略此版本」与「稍后」并排，单击即持久化跳过该版本且无确认；之后在设置中看不到已忽略版本号，也没有取消忽略按钮，只能等新版本发布自动清除。
- 优化建议：忽略前确认或改为菜单项；设置更新卡显示「已忽略 vX」并提供「取消忽略」操作（清除存储键并触发下载）。
- 技能依据：unhappy-paths（错误可逆性）、ux-writing（确认与标签）
- 状态：已修复（v0.9.6：忽略版本增加确认并支持取消忽略重新检查）

## [FT-82] 全局更新提示条 6 秒后永久收起，不可手动关闭或再次唤出
- 合并记录：已合并去重重复条目 SLOP-32, UX-84
- 优先级：P2
- 类别：自动更新
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:184`；`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:192`；`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:340`；测试缺口：无提示条生命周期 UI 测试
- 现状与影响：`activeKind` 仅由 `currentKey` 变化触发，6 秒后置空；同一版本状态不再变化时提示条不会再次出现，用户刚好没看到就永远错过「发现新版本/下载中/下载失败」；提示条也没有关闭按钮，播放页时不可手动收起。
- 优化建议：保留发现/失败态直到用户操作或进入设置；提供关闭按钮；状态有新进展（如下载失败→重试）时重新展示；播放页可改为更轻的进度指示。
- 技能依据：unhappy-paths（反馈可见且可持续）、ux-review（可关闭性）
- 状态：已修复（v0.9.6：全局更新提示条取消自动消失并支持手动关闭）

## [FT-83] 等待 Wi-Fi 下载三处文案不一致，且无取消自动下载入口
- 优先级：P3
- 类别：自动更新
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:410`；`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:459`；`app/src/main/res/values/strings_update.xml:34`；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:450`
- 现状与影响：等待 Wi-Fi 时设置卡、状态文案与提示条分别用不同句子；没有「取消自动下载/稍后再下」按钮，用户不想更新时无法停止队列中的 WorkManager 任务。
- 优化建议：统一文案；在设置卡与提示条提供「取消下载」操作（`UpdateScheduler.cancelDownload` 并清 waitingForWifi）。
- 技能依据：ux-writing（文案一致）、unhappy-paths（可取消的长任务）
- 复核补回（R2A）：来源 UX-84——设置页缺少「自动下载更新」开关/取消下载入口。
- 状态：已修复（v0.9.8：统一等待 Wi-Fi 文案并提供取消自动下载）

## [FT-84] 未映射的更新错误直接回退原始异常 message，可能中英混杂
- 优先级：P3
- 类别：自动更新
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:438`；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:497`；`app/src/main/java/com/liyifan/oneframe/ui/update/UpdateErrorMessages.kt:110`；测试缺口：UpdateVerificationTest 只测校验纯函数
- 现状与影响：`localizedLegacyDetail` 只映射固定中文串，网络异常/IO 异常原文（如 `unexpected end of stream`）会原样拼进「下载更新失败：…」；中文界面出现英文，且用户不知道是否可重试。
- 优化建议：未知异常统一映射为「下载更新失败，请检查网络后重试」等模板，原始 detail 放可展开详情；补充常见 IOException 映射。
- 技能依据：ux-writing（错误可读与行动导向）
- 状态：已修复（v0.9.8：更新未知错误改用统一中文模板保留详情）

## [FT-85] 「稍后」只在当前版本内持久禁用弹窗，没有再次提醒节奏
- 优先级：P3
- 类别：自动更新
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:547`；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:155`；`app/src/main/res/values/strings_update.xml:11`；测试缺口：UpdatePromptPolicyTest 只测当前隐藏规则
- 现状与影响：点「稍后」即写入 `dismissed_version`，此后同版本不再弹窗，除非用户主动进设置，容易让已下载的安全更新长期停留未安装；文案「稍后在设置中更新」虽准确，但缺乏提醒机制。
- 优化建议：引入下次提醒时间/次数（如 24 小时后或下次启动再提示一次），提供设置内「稍后」与「忽略」语义区分；保留永久忽略只给「忽略此版本」。
- 技能依据：mobile-app-ux-auditor（保留与提醒节奏）、ux-writing（动作语义区分）
- 状态：已修复（v0.9.8：稍后提醒到期与换版本清理持久化忽略）

## [FT-86] 桌面小组件整卡点击只打开首页，而非续播展示的媒体
- 优先级：P2
- 类别：Widget
- 证据：`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:339`；`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:301`；测试缺口：Widget 仅策略单测，无 Provider 仪器测试
- 现状与影响：卡片展示「继续观看」标题、进度和剩余时长，但点击卡片只启动 MainActivity 首页，用户还要在首页找同一媒体或再次点继续观看卡片；只有右下角小播放按钮直接续播，热区小且不显眼。
- 优化建议：整卡点击通过 `oneframe://player/{id}` 深链直接进入播放页（与动态快捷方式一致），或至少落到首页并自动定位继续观看；保留播放键作为直接播放。
- 技能依据：mobile-app-ux-auditor（减少步骤/平台习惯）、ux-review（flow cost）
- 状态：已修复（v0.9.6：挂件整卡点击深链直达续播媒体）

## [FT-88] 快速设置磁贴播放/暂停失败被静默吞掉，且未同步前台服务
- 优先级：P3
- 类别：快捷磁贴
- 证据：`app/src/main/java/com/liyifan/oneframe/system/PlaybackTileService.kt:63`；`app/src/main/java/com/liyifan/oneframe/system/PlaybackTileService.kt:66`
- 现状与影响：`onClick` 用 `runCatching` 包裹 `pause/play`，失败无任何反馈；与 Widget 的 `PLAY_CURRENT` 分支不同，这里 `play()` 前未调用 `PlaybackService.sync`，后台播放时通知/前台服务状态可能与实际播放不同步。
- 优化建议：复用同一播放控制入口（同步 PlaybackService、错误提示/打开应用），点击后若状态未变化给无障碍提示或 Toast。
- 技能依据：unhappy-paths（错误处理）、ux-review（同类入口一致）
- 状态：已修复（v0.9.8：磁贴操作失败 Toast 并记录日志）

## [FT-89] 外部分享/打开超过上限或部分失败时静默丢弃
- 优先级：P2
- 类别：外部打开 / 分享
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:131`；`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:446`；`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:451`；`app/src/main/java/com/liyifan/oneframe/ui/player/ExternalMediaHandoff.kt`
- 现状与影响：`supportedIncomingUris(...).take(MAX_EXTERNAL_MEDIA_ITEMS)` 在用户一次分享超过 200 个文件时静默截断；`openIncomingExternalMedia` 的 `mapNotNull { runCatching { ... }.getOrNull() }` 对无法查询的 URI 静默跳过，部分成功时无「已忽略 N 个文件」提示。
- 优化建议：截断或跳过时用 Toast/提示条说明数量与原因；限制场景提示「最多同时打开 200 个文件」；对单个失败项提供跳过原因（格式不支持/无法读取）。
- 技能依据：unhappy-paths（Limits/Partial success）、ux-writing（结果透明）
- 状态：已修复（v0.9.36 外部批量截断 droppedCount 传入并复数 Toast 提示）

## [FT-91] 深链 folder 路径不存在时落成空文件夹页
- 优先级：P3
- 类别：深链 / 目录页
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:426`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:76`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:259`；测试缺口：DeepLinkPolicyTest 只测解析，不测导航
- 现状与影响：`folderId` 有效但 `path` 拼错/目录已被重命名时，`FolderViewModel` 直接使用该路径；`RelativeFolderTree.childDirectories` 返回空，`mediaInDirectoryCount==0`，页面显示「这里没有媒体文件」而非「目录不存在」或回退到根目录。
- 优化建议：初始化时校验 `initialPath` 是否为当前文件夹存在的目录，不存在则回退根目录并提示「未找到指定子目录，已返回根目录」。
- 技能依据：unhappy-paths（Deep link 直接落在错误步骤）、ux-review（错误状态清晰）
- 状态：已修复（v0.9.8：目录初始路径失效回落根目录并提示）

## [FT-95] 未授予通知权限时录屏通知不可见，离开播放器后无法停止录屏
- 优先级：P1
- 类别：录屏 / 权限
- 证据：`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingNotifications.kt:35`；`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingNotifications.kt:101`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt:109`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerNotificationPermission.kt:97`；测试缺口：无录屏权限组合测试
- 现状与影响：录屏服务依赖不可取消的前台通知提供「停止录制」Action 与返回入口；Android 13+ 用户点过「稍后/拒绝」通知权限后，该通知不进入通知栏，用户点返回离开播放器或切到桌面后没有任何可见停止入口，录屏会持续到系统/服务结束，产生隐私与存储风险。
- 优化建议：开始录屏前检查 `POST_NOTIFICATIONS`，未授权时先解释并请求（或明确提示无通知时请在播放器内停止）；同时在应用内全局提供录制状态悬浮条/入口；把通知权限引导与录屏入口联动。
- 技能依据：mobile-app-ux-auditor（权限与隐私、生命周期）、unhappy-paths（Permission denied 的后果）
- 验收：对应 domain 单测或仪器测试通过 + 边界场景模拟器回归记录。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [FT-96] 录屏保存后静默导入媒体库，HUD 未说明且导入失败无提示
- 优先级：P2
- 类别：录屏
- 证据：`app/src/main/java/com/liyifan/oneframe/recording/RecordingLibraryImporter.kt:25`；`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingService.kt:309`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt:158`；测试缺口：RecordingLibraryImportPolicyTest 只测构建计划
- 现状与影响：录制结束 HUD 只说「录屏已保存/已保存 N 段」，未告知文件同时被加入媒体库「录屏」文件夹；`importSavedSegments` 的异常被 `runCatching` 静默吞掉，用户不知道媒体库里为什么没有这段录屏。
- 优化建议：保存成功 HUD 补充「并已加入媒体库·录屏」（或提供「在媒体库查看」动作）；导入失败时提示用户文件位置与可手动重新扫描。
- 技能依据：ux-writing（结果与下一步）、unhappy-paths（Partial success）
- 状态：已修复（v0.9.7：录屏保存文案说明自动入库）

## [FT-97] 外挂字幕/歌词自动恢复失败时静默删除关联
- 优先级：P2
- 类别：字幕 / 歌词
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:187`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:198`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:223`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLyrics.kt:163`；测试缺口：控制器无单测
- 现状与影响：下次打开媒体时若字幕/歌词 URI 不可读（文件删除、SD 卡未挂载、授权失效），控制器直接 `remove(mediaUri)` 删除记忆且不提示；用户只看到字幕消失，之后恢复存储也无法自动找回。
- 优化建议：恢复失败时保留关联并提供一次性提示「外挂字幕不可用，请重新选择文件」，或区分临时不可读（保留）与永久失效（移除并告知）。
- 技能依据：unhappy-paths（失败可见与可恢复）、ux-writing（解释静默状态变化）
- 状态：已修复（v0.9.7：外挂字幕/歌词自动恢复失效保留关联并提示）

## [FT-98] 外挂字幕无编码选择与时间轴偏移，常见 GBK 字幕会乱码
- 优先级：P2
- 类别：字幕
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:75`；`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt`；`app/src/main/java/com/liyifan/oneframe/domain/SubtitleFilePolicy.kt`
- 现状与影响：字幕经 `engine.attachExternalSubtitle(uri...)` 直接交给 Media3 默认解析，无字符编码选择（GBK/Big5/UTF-16 的 SRT 常乱码），也没有字幕延迟/提前（±秒）调节；中文动画字幕常见需求无法满足。
- 优化建议：在字幕弹层提供编码选择（自动/UTF-8/GBK/Big5）与时间偏移（±0.5s/±1s）控件，状态可随媒体记住。
- 技能依据：mobile-app-ux-auditor（核心媒体体验完整性）、unhappy-paths（损坏/不兼容文件）
- 状态：已修复（v0.9.8：外挂字幕编码选择与时间轴偏移持久化并转写）

## [FT-99] 字幕/歌词文件选择器使用 "*/*" 且未列出支持格式
- 优先级：P2
- 类别：字幕 / 歌词
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:257`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLyrics.kt:53`；`app/src/main/res/values/strings_player.xml:110`
- 现状与影响：字幕选择器 MIME 为 `arrayOf("*/*")`，歌词为 `text/plain` + `*/*`；系统文件选择器展示所有文件，用户误选视频/图片后才收到「不支持的字幕格式」；界面也没有说明支持 `.srt/.ass/.vtt` 与 `.lrc` 格式。
- 优化建议：文案列出支持格式；选择器尽量限定对应 MIME/扩展名，无法限定时在选中前用可读提示预检；失败提示例举支持的格式。
- 技能依据：ux-writing（列出约束）、unhappy-paths（Validation error 预防）
- 状态：已修复（v0.9.7：字幕/歌词选择器收窄 MIME 并补充格式文案）

## [FT-100] 无同名字幕/歌词自动匹配，必须逐个手动选择
- 优先级：P2
- 类别：字幕 / 歌词
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerExternalSubtitle.kt:187`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerLyrics.kt:163`；`app/src/main/java/com/liyifan/oneframe/domain/SubtitleFilePolicy.kt`；测试缺口：无同目录匹配策略测试
- 现状与影响：播放本地视频/音乐时不会自动查找同目录同名 `.srt/.ass/.vtt`/`.lrc` 文件；用户每次打开新一集都要手动从系统文件选择器挑字幕，且关联按 URI 记忆，换一集即失效。
- 优化建议：准备媒体时按同目录+同名/语言后缀自动探测字幕与 LRC（SAF URI 需权限时回退手动），在 HUD/弹层提示「已自动加载字幕」并允许替换/关闭。
- 技能依据：mobile-app-ux-auditor（减少重复步骤）、happy-path 成本削减
- 状态：已修复（v0.9.63：API ≤ 29 经 MediaStore 扫描同目录同名文件；Android 11+ 仅在无已关联字幕/歌词、媒体目录可定位且未被已授权树覆盖时展示「授权文件夹以自动匹配」入口并附选择范围说明，经 OpenDocumentTree 持久化目录树 URI 并用 DocumentFile 定位媒体同目录，复用 SubtitleAutoMatchPolicy 与既有 forceSelect=false 自动附加流程；已授权文件夹列表可移除并释放持久权限；授权失败、选错文件夹、选择器缺失与未命中各有独立提示，未命中保留原手动关联、命中后清除旧关联与关闭标记；仅主存储卷目录树参与匹配；已补纯规则单测与接线门禁）

## [FT-101] 音轨切换乐观选中但无失败回滚与提示
- 优先级：P2
- 类别：播放器 / 音轨
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/TrackSelectionSheet.kt:62`；`app/src/main/java/com/liyifan/oneframe/ui/player/TrackSelectionSheet.kt:143`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:544`；测试缺口：无轨道选择交互测试
- 现状与影响：点击音轨/字幕立即更新 `optimisticAudioId/optimisticSubtitleId` 并调用 `selectAudioChoice`，但无失败回退或 HUD；`audioChoices` 列表不变时乐观选中一直保留，若 ExoPlayer 切换失败或该轨道无数据，用户看到的选中状态与实际播放不一致。
- 优化建议：结合 `onTracksChanged` 确认实际选中轨道；失败时回滚并提示「无法切换到该音轨」；保持字幕关闭与字幕禁用语义一致。
- 技能依据：unhappy-paths（失败回滚与反馈）、ux-review（乐观更新一致性）
- 状态：已修复（v0.9.8：音轨/字幕乐观选中超时回滚并提示失败）

## [FT-103] A-B 循环缺少进度条标记与常驻激活指示
- 优先级：P3
- 类别：播放器 / A-B
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:437`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt`；`app/src/main/java/com/liyifan/oneframe/ui/player/QueueAbRepeatSection.kt`；测试缺口：A-B 只测策略单测，无布局测试
- 现状与影响：设置 A/B 点后进度条不显示 A/B 标记或高亮区间，首次触发循环只弹一次 HUD，之后没有常驻提示；用户离开设置弹层后难以确认当前是否开启了循环与范围。
- 优化建议：在进度条上绘制 A/B 竖线或高亮区间，并在控制层显示小徽标「A-B」；点击可打开设置弹层修改/清除。
- 技能依据：mobile-app-ux-auditor（状态可见性）、ux-writing（状态反馈）
- 状态：已修复（v0.9.8：进度条显示 A-B 标记与区间高亮）

## [FT-108] 媒体不存在错误页只有「返回媒体库」，无重试/去目录
- 优先级：P3
- 类别：播放器 / 错误状态
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerStateViews.kt:229`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:33`；测试缺口：无 PlayerRoute 加载错误 UI 测试
- 现状与影响：深链/通知/历史进入后媒体已被移除时显示「媒体加载失败」+ 返回媒体库；没有重试（可能只是数据库刷新）、没有打开所在目录或返回上一页，用户无法判断是否操作错误。
- 优化建议：增加「重试」与「返回上一页」；若来自深链或已移除，说明可能原因是媒体已从媒体库移除并给出重新导入入口。
- 技能依据：unhappy-paths（Error/Dead end 的下一步）、ux-writing（解释原因）
- 状态：已修复（v0.9.8：加载失败页增加重新加载与 TV 焦点）

## [FT-109] 默认资源是中文，系统语言非中/英时回退中文而非英文
- 优先级：P2
- 类别：国际化
- 证据：`app/src/main/res/values/`（默认中文）；`app/src/main/res/values-en/`；`app/src/main/res/xml/locales_config.xml:2`；测试缺口：StringResourceParityTest 只比键与占位符
- 现状与影响：Android 对未匹配资源语言（日语、韩语、西班牙语、阿拉伯语等）回退到默认 `values/`，即中文界面；多数国际用户无法阅读，且与 `values-en` 提供完整英文的意图相反。
- 优化建议：将英文作为默认回退或增加 `values-b+zh+Hans` 与资源限定策略，确认非中英系统语言显示英文；增加伪语言/本地化冒烟检查。
- 技能依据：mobile-app-ux-auditor（国际化与本地化）、unhappy-paths（未知语言边界）
- 状态：已修复（v0.9.36 resolveResourceLocaleOverride 在 Application/MainActivity 将非中英系统语言归一英文资源）

## [FT-111] 英文长文案未做长度回归，等分芯片可能被挤压
- 优先级：P3
- 类别：国际化 / 布局边界
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:496`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:532`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:772`；`app/src/androidTest/java/com/liyifan/oneframe/ui/settings/SettingsScreenTest.kt:154`；测试缺口：大字号仪器测试未切英文/2.0x 组合
- 现状与影响：长按倍速、字幕大小/背景、首选语言等芯片放在 `Row` 内并 `weight(1f)` 等分；英文字幕背景「Semi-transparent」等较长，在 320dp 横屏 + 2.0x 字号下需要强制换行/截断，现有仪器测试只覆盖默认语言且不验证英文长文案。
- 优化建议：这些芯片行改为 `FlowRow`；增加英文 + 2.0x 字号回归截图/仪器测试。
- 技能依据：unhappy-paths（翻译长度 30–40% 增长）、mobile-app-ux-auditor（大字号/小屏）
- 状态：已修复（v0.9.33 复核：设置芯片行改用 FlowRow（SettingsComponents.kt:691,720 及语言区块 712-745），不再等宽挤压）

## [FT-112] 时长未知显示「--:--」，与其它页面「时长未知」文案不一致
- 优先级：P3
- 类别：文案一致性 / 播放器
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/MediaFormat.kt:12`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:552`；`app/src/main/res/values/strings_widget.xml`（`widget_unknown_duration`）；测试缺口：MediaFormat 无单测
- 现状与影响：目录/搜索元信息会显示「视频 · --:--」，播放器时长未知也显示 `--:--`，而首页/小组件/历史使用「时长未知」；`--:--` 对非技术用户像损坏数据，也缺少无障碍朗读意义（读作 dash dash colon dash dash）。
- 优化建议：统一使用本地化「时长未知」文案，或为 `--:--` 增加语义标签；播放器进度条在时长未知时提供独立状态。
- 技能依据：ux-writing（一致术语与可读性）、mobile-app-ux-auditor（无障碍朗读）
- 状态：已修复（v0.9.8：播放页时长未知文案与全应用统一）

## [FT-113] 收藏/历史/目录的单条切换与首页删除清空均缺少防重复提交
- 优先级：P2
- 类别：状态边界 / 重复提交
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/favorites/FavoritesViewModel.kt:218`；`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt:181`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:338`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:127`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:211`；测试缺口：各 ViewModel 均无并发/防抖单测
- 现状与影响：上述操作没有 in-flight 集合或按钮禁用，快速双击可能对同一媒体并发写相反值（收藏 true→false→true）、重复删除同一文件夹或重复清空历史并多次弹 Snackbar；与目录批量操作已有的 `batchJob` 守卫不一致。
- 优化建议：统一为每个媒体/文件夹 id 维护进行中集合，操作期间禁用对应按钮并忽略重复调用；展示「处理中」状态。
- 技能依据：unhappy-paths（Double submit）、ux-review（防重复一致性）
- 状态：已修复（v0.9.7：全页面单条切换与删除清空补防重复提交）

## [FT-114] 进程重建会丢失目录路径、搜索/导入状态与滚动恢复
- 合并记录：已合并去重重复条目 FT-28
- 优先级：P3
- 类别：生命周期 / 状态恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:76`；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchViewModel.kt:113`；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:102`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderScreen.kt:274`
- 现状与影响：Activity 声明了 configChanges（旋转/尺寸）不重建，但进程被系统回收后重建仅靠路由参数初始化：目录内当前子路径丢失、搜索/筛选结果与滚动位置错位；导入页的目录与勾选虽落 SharedPreferences 可恢复，但导入中状态丢失。
- 优化建议：关键屏幕（目录路径/搜索词/筛选/导入中状态）使用 `SavedStateHandle` 持久化并在恢复时校验有效性；补充进程重建仪器测试（ActivityScenario.recreate 仅测配置变化不够）。
- 技能依据：mobile-app-ux-auditor（进程丢失恢复）、unhappy-paths（Refresh/restore mid-flow）
- 复核补回（R2A）：来源 FT-28——目录滚动记忆 key 未包含搜索词。
- 状态：已修复（v0.9.8：目录状态与导入搜索词经 SavedStateHandle 恢复）

## [FT-115] 首页/目录/历史/收藏缺少加载失败态（仅 Loading/Ready）
- 优先级：P3
- 类别：错误处理 / 状态覆盖
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/HomeViewModel.kt:106`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeScreen.kt:237`；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderViewModel.kt:142`；测试缺口：无数据库异常状态测试
- 现状与影响：这些页面由 Room Flow 驱动，若查询抛异常/数据库损坏，组合流会终止或保持初始 `Loading`/空态；页面只处理 Loading/Ready（目录还有 notFound），没有错误态、重试或提示导出备份，用户只能反复进出页面。
- 优化建议：为 Flow 增加 `catch` 映射 Error 状态，展示「无法读取媒体库」+ 重试/清理缓存建议；补异常注入单测。
- 技能依据：unhappy-paths（Server/DB error 与重试）、mobile-app-ux-auditor（状态完备性）
- 状态：已修复（v0.9.8：首页/目录新增加载失败态与重试）

## [FT-117] 硬编码领域回退词不在 i18n 门禁内，易在英文界面泄漏中文
- 合并记录：已合并去重重复条目 DS-53, ENG-16, FT-10, FT-93
- 优先级：P3
- 类别：国际化 / 测试门禁
- 证据：`app/src/test/java/com/liyifan/oneframe/i18n/StringResourceParityTest.kt:1`；`app/src/main/java/com/liyifan/oneframe/domain/MediaFolderTree.kt:37`；`app/src/main/java/com/liyifan/oneframe/domain/NetworkMediaPolicy.kt:25`；`app/src/main/java/com/liyifan/oneframe/domain/ExternalFilePolicy.kt:17`；`app/src/main/java/com/liyifan/oneframe/domain/MediaTitlePolicy.kt:17`
- 现状与影响：`StringResourceParityTest` 只保证资源键/占位符一致，不检查领域层中文常量被直接展示到 UI；本次审计已发现「内部存储/网络媒体/未命名媒体/共享媒体」四处泄漏，后续新增领域文案仍会复发。
- 优化建议：新增源码门禁：禁止 UI 包引用含中文的领域常量/字面量；领域回退值改为可空或枚举，由 UI 统一资源化；补英文界面关键路径截图检查。
- 技能依据：mobile-app-ux-auditor（i18n 自动化验证）、shackles 思想（可执行门禁）
- 状态：已修复（v0.9.44 领域用户可见回退词收敛为字符串资源并新增 DomainI18nGateTest 门禁）

## [FT-118] 设置页无搜索/快速定位，9 个分类需逐页查找
- 优先级：P3
- 类别：设置 / 信息架构
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:343`；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:782`
- 现状与影响：设置项被拆到外观/播放/手势/字幕/屏幕与后台/媒体库/高级/更新/关于 9 个子页，但没有搜索框或索引；用户记得「续播回退」「通知」「离线模式」却不知道在哪个分类，尤其离线/无痕/A-B 等低频项被收进「高级设置」。
- 优化建议：在设置概览增加搜索框（按标题/说明过滤条目直达子页），或在概览分类行下显示包含的关键设置摘要；对隐私相关开关在概览提供快捷状态。
- 技能依据：mobile-app-ux-auditor（信息架构与查找成本）、happy-path 成本削减
- 状态：已修复（v0.9.35 设置概览搜索过滤）

---

### 检查通过项

- 导入选择预览（文件夹数、媒体数、预计占用大小、嵌套选择归一化）在 `ImportSelectionPreviewPolicy` 有单测，空值与进位格式化正确。
- 导入浏览状态编解码（转义、长度上限、版本校验、坏数据回退）有 `ImportBrowseStateCodecTest` 与 `ImportBrowseRestorePolicyTest` 覆盖。
- 导入页部分授权、永久拒绝、无媒体、扫描失败、搜索无结果均提供退出/重试/清除搜索路径，核心空态齐全。
- 首页删除文件夹有二次确认且明确「不删除原始文件」；清空最近播放有二次确认并说明保留进度。
- 首页文件夹网格在展开宽度由 NavigationRail 承接入口，`ScreenLayoutPolicy` 有断点单测；空态提供导入按钮。
- 目录页排序/升降序/观看状态/类型/仅收藏/标签筛选组合、递归搜索、高亮与切换目录清空选择均有策略单测（`MediaBrowsePolicyTest`、`FolderSearchPolicyTest`、`MediaSelectionPolicyTest`）。
- 目录移除媒体有确认、可撤销（`FolderRemovalUndoTest`）与失败提示；单条标题/文件夹别名重命名有实时校验、字符上限与焦点管理。
- 目录偏好（排序/方向/视图）有 SharedPreferences 持久化与编解码容错测试 `FolderPreferencesTest`。
- M3U 导出遇空条目跳过、写失败提示、导出中禁用；M3U 导入有 1MB 上限、重复去重、部分匹配确认弹窗与取消不播放（`FolderPlaylistImportTest`）。
- 搜索防抖取消过期查询、空查询不查库、多词 AND 与 LIKE 通配符转义、搜索历史编解码/去重有单测（`MediaSearchPolicyTest`、`SearchSortPolicyTest`）。
- 搜索无结果区分「筛选无结果」与「无匹配」，提供清除筛选/清除搜索、错误重试与历史清空确认。
- 历史单条移除有撤销（`HistoryRemovalUndoTest`）、清空有确认且保留进度、日期分组与中英标签资源化有测试（`HistoryDateLabelTest`、`HistoryGroupingPolicyTest`）。
- 收藏页类型筛选、标签筛选、排序（5 字段）/播放全部/随机/导出 M3U 有纯逻辑测试（`FavoritesPlayOrderTest`、`FavoritesPlaylistExportTest`）。
- 标签新建/重命名/删除/合并的校验、重名、合并事务与三态切换规则有 `TagPolicyTest`，标签页与目录标签弹层均有空态与确认。
- 隐藏媒体支持单条取消隐藏与全部恢复，写库失败有提示；字体放大仪器测试覆盖 `HiddenMediaFontScaleTest`。
- 网络媒体实时校验（必填/长度/空白/HTTPS/主机/端口）与收藏/历史上限（最近 10、总计 20、32KB 编解码回退）有 `NetworkMediaPolicyTest` 与 `NetworkMediaHistoryTest`。
- 设置主题九套、跟随系统、字体四档、图标样式、方向/字幕/手势/均衡器/无痕/离线等持久化与编解码有 `SettingsCodecTest`、`AppSettingsDefaultsTest`、`AppThemePairingTest`、`PaletteContrastTest`。
- 设置备份 v1/v2 兼容、64KB 上限、字段类型错误与未知字段忽略有 `AppSettingsBackupTest`；媒体库备份 v1–v3、512KB 上限、去重合并与标签恢复统计有 `LibraryBackupTest`。
- 恢复默认设置确认弹窗有明确不可撤销提示与进行中禁用，失败有 Snackbar。
- 失效媒体扫描有权限预检、UNKNOWN 过半中止、确认后仅移除记录；提示文案有 `SettingsMissingMediaFormatTest`。
- 缩略图缓存统计/清除有进行中禁用、失败与结果文案，格式化有 `SettingsCacheFormatTest`。
- 自动更新检查使用 GitHub Releases 重定向（匿名无 token）、APK 下载有 https/域名校验、路径越界校验、包名/版本/签名校验、HTTP Range 断点续传、超时重试、离线模式与 WorkManager 等待 Wi-Fi 逻辑，并有 `UpdateVerificationTest`、`UpdatePromptPolicyTest`、`GitHubReleaseSourceTest`。
- 更新弹窗提供「立即更新/稍后/忽略此版本」并带 liveRegion/stateDescription，安装未知应用权限返回后自动续装，下载失败可重试。
- Widget 与磁贴状态解析（点击动作/图标/空态/播放状态）有 `WidgetPolicyTest`、`WidgetPlaybackPolicyTest`、`TileStatePolicyTest`；Widget 文案中英资源化。
- 深链校验（scheme/host/正整数 id/path 编码与控制字符）、外部文件 URI 校验/MIME 推导有 `DeepLinkPolicyTest`、`ExternalFilePolicyTest`；动态快捷方式过滤/截断/签名有 `DynamicShortcutPolicyTest`、`ContinueWatchingShortcutPolicyTest`。
- 播放器续播起点/回退、片尾 3 秒阈值、5 秒节流、后台连播、多语言音轨匹配、外挂字幕格式/语言推断、LRC 解析、队列移除/撤销/循环/随机、A-B 校验、倍速/音量增益/均衡器、逐帧、睡眠定时、播放错误归类与 PiP 比例均有对应 domain 单测。
- 播放器 6 个弹层与设置弹层、手势、进度条、RTL SeekBar/Breadcrumb、主题/字号截图巡检有 68 个仪器测试；音频横竖屏与 320dp 大字号设置页有覆盖。
- 资源键/占位符/XML 良构由 `StringResourceParityTest` 守护；设计系统颜色/动效门禁由 `DesignSystemGateTest` 与 `PaletteContrastTest` 守护；图标 `contentDescription` 由 `AccessibilityGateTest` 守护。
- 隐私相关：`allowBackup=false` 与关于页声明一致；应用无账号、无广告、无遥测/埋点代码；更新下载仅允许 HTTPS 且校验包签名。

---

<a id="domain-11-eng"></a>

# 工程质量与可维护性审计清单（只读）

> 审计日期：2026-12-17。范围：`app/src/main`、`app/src/test`、`app/src/androidTest`、Gradle 构建、CI、发布与巡检脚本、文档契约。未运行 Gradle、未修改任何源码或配置。

## [ENG-01] 拆分 937 行的 SettingsComponents.kt
- 合并记录：已合并去重重复条目 CP-39, CP-42
- 优先级：P2
- 类别：结构 / 超大文件
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:1-937`（937 行，超过 800 行重构信号线）
- 现状与影响：单个文件同时承载主题网格、迷你预览、开关行、字体/语言/图标选择、标签与隐藏入口、备份区等十余个组件，阅读、复用和并行修改成本高；任何设置 UI 改动都需在这份近千行文件中定位。
- 优化建议：按职责拆为 `ThemeSection.kt`（ThemeGrid/ThemeCard/ThemeMiniPreview）、`SettingsRows.kt`（SettingLabel/SwitchRow/入口行）、`AppIconStyleSection.kt`、`SettingsChoiceSections.kt`（字体/语言/字幕/方向）与 `SettingsLabelMappings.kt`（标签映射函数）；同步更新 `ui/settings/CLAUDE.md`。
- 技能依据：honest-engineering 超大文件规则（>800 行即重构信号）；`simplify-changes` 关注职责单一与删除冗余抽象。
- 状态：已修复（v0.9.8：拆分 SettingsComponents 为 557 行与主题/映射文件）

## [ENG-02] 拆分 845 行 SettingsScreen 与 48 参数巨型 Composable
- 优先级：P2
- 类别：结构 / 巨型函数 / 参数泥团
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:215-795`（私有 `SettingsScreen` 跨 580 行，参数列表 `:215-264` 共 48 个回调/状态参数）
- 现状与影响：新增任一设置项都要同时改 `SettingsRoute`、私有 `SettingsScreen` 参数列表、`AnimatedContent` 内容与二级页面；参数顺序或漏传导致编译错误或行为错位，也几乎无法为单个页面写 Compose 预览与测试。
- 优化建议：引入 `SettingsActions`/`SettingsScreenState` 数据类聚合回调与只读状态；按 `SettingsPage` 拆成独立子 Composable（外观/播放/手势/字幕/屏幕/媒体库/高级/更新/关于），父级只负责路由与顶栏。
- 技能依据：`kotlin-api-design`（按拥有者与调用者收敛接口、最小公开抽象）；honest-engineering 职责边界；`compose-component-design`（小组件与状态提升）。
- 状态：已修复（v0.9.61：SettingsScreen.kt 1602→682 行，按 SettingsPage 拆出 12 个文件，48 个回调/状态参数聚合为 SettingsScreenState 与 SettingsActions，父级只保留路由、顶栏与页面切换）

## [ENG-03] 拆分 781 行的 UpdateManager 单体
- 优先级：P2
- 类别：结构 / 职责边界 / 可测试性
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:1-781`（包含检查节流、网络回调、下载编排、SharedPreferences 持久化、状态流、安装权限与安装器拉起，`:49` 自建作用域、`:54-65` 网络回调、`:776` 单例）
- 现状与影响：更新流程的每个分支都耦合在一个类中，无法在不初始化 Android/SharedPreferences/单例的情况下对状态机做 JVM 单元测试；任何改动都可能误伤「稍后/忽略/离线/自动安装」等相互牵连的条件。
- 优化建议：拆为 `UpdateStateStore`（SharedPreferences 读写与校验）、`UpdateChecker`（前台节流与 GitHub 查询）、`UpdateInstallCoordinator`（权限/FileProvider/安装器）与 `UpdateManager` 门面；通过构造函数注入 Clock/Connectivity/Downloader 以便单测。
- 技能依据：`kotlin-api-design`（服务边界与平台细节下沉）；`kotlin-concurrency-and-flow`（显式协程拥有者与 StateFlow 契约）；`testing-setup`（依赖注入与可替换 fake）。
- 状态：已修复（v0.9.6：UpdateManager 拆出错误/安装/协调组件）

## [ENG-04] AppNavHost 混入深链、外部媒体与文案格式化逻辑
- 优先级：P2
- 类别：结构 / 职责边界
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:404-595`（`openDeepLink`、`openIncomingExternalMedia`、`resolveExternalMediaItem`、`queryDisplayName`、`queryMimeType`、`openContinueWatchingShortcut`、`formatImportResult` 均在同文件）
- 现状与影响：导航宿主同时依赖 ContentResolver、Toast、ExternalMediaHandoff 与字符串拼接，文件达 595 行且逼近 800 行线；外部媒体解析与深链行为难以单元测试。
- 优化建议：将 `openIncomingExternalMedia`/`resolveExternalMediaItem` 抽为 `ExternalMediaResolver`（可注入 ContentResolver fake），`openDeepLink` 抽为 `DeepLinkNavigator`，`formatImportResult` 移至 `ui/importflow/ImportMessages.kt`；`AppNavHost` 只保留路由表与接线。
- 技能依据：`kotlin-api-design`（函数归属与平台服务边界）；honest-engineering 超大文件/职责边界。
- 状态：已修复（v0.9.8：AppNavHost 拆分深链/外部媒体/快捷方式/文案模块）

## [ENG-05] 700 行级 UI 与仓库文件缺乏二级拆分
- 优先级：P2
- 类别：结构 / 超大文件风险
- 证据：`PlayerScreenEffects.kt:1-742`、`PlayerControls.kt:1-719`、`FolderControls.kt:1-715`、`FolderViewModel.kt:1-663`、`HomeComponents.kt:1-655`、`MediaRepository.kt:1-634`
- 现状与影响：这些文件距 800 行仅一步之遥，内部同时混合多个可独立抽离的子功能（例如 FolderControls 的菜单/筛选/选择栏/删除弹窗、MediaRepository 的导入/搜索/进度/隐藏/组织/失效扫描）；继续加功能会直接越过阈值。
- 优化建议：在越过 800 行前按子域预拆（如 `FolderSelectionBar.kt`、`MediaPathResolver.kt`、`PlayerHud.kt`），并给 `MediaRepository` 增加功能委托类（仓库已有 `MediaTagRepository`/`MediaBackupRepository` 先例）。
- 技能依据：honest-engineering 超大文件阈值；`simplify-changes`（识别可收敛的职责边界）。
- 状态：已修复（v0.9.61：PlayerScreenEffects、PlayerControls、FolderControls、FolderViewModel、HomeComponents、MediaRepository 六个文件按子域拆出 15 个新文件，拆分后各文件均低于 800 行）

## [ENG-06] L2 文档膨胀为万字长行，失去局部地图作用
- 优先级：P2
- 类别：文档契约 / 可读性
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/CLAUDE.md` 72 行共 27,771 字节；`app/src/main/java/com/liyifan/oneframe/ui/player/CLAUDE.md` 51 行共 24,108 字节（单行超千字描述字段、方法、实现细节）
- 现状与影响：每个成员一行被写成实现的逐条流水账，与代码和 L3 文件头重复；Agent 每次进入目录都要吞下数十 KB 文本，真正需要的地图信息（模块边界、依赖方向、公开入口）被淹没，且极易随代码变动失真。
- 优化建议：按 GEB L2 规则压缩为「职责 + 关键依赖 + 对外契约」，删除字段级与行为分支细节（留在 L3 或代码类型中）；单文件 L2 建议控制在 3–5KB，超长说明迁到 `docs/architecture.md` 对应小节或删除。
- 技能依据：GEB 宣言 L2「成员完备、一文件一行、架构师视角」与 `simplify-changes`；`to-plan`（决策契约而非实现复述）。
- 状态：已修复（v0.9.7：domain L2 文档压缩为精简成员地图）

## [ENG-07] 删除仅被测试引用的死代码 SettingsMissingMediaFormat.kt
- 优先级：P2
- 类别：死代码 / 文档失真
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsMissingMediaFormat.kt:13-60` 仅在 `app/src/test/java/com/liyifan/oneframe/ui/settings/SettingsMissingMediaFormatTest.kt` 被引用；真实 UI 在 `SettingsMissingMediaSection.kt:272-300` 使用自有资源化函数；该文件 `:4` 的 `[POS]` 仍声称「供 SettingsMissingMediaSection 调用」
- 现状与影响：生产代码保留一份中文硬编码文案与格式化逻辑，测试却在守护永远不会被 UI 使用的文案；文档头与事实不符，后续维护者会误判哪份是真相。
- 优化建议：删除 `SettingsMissingMediaFormat.kt` 与对应测试（或将其纯逻辑替换为资源化实现并让 Section 真正复用），同步清掉 `ui/settings/CLAUDE.md` 对应条目。
- 技能依据：honest-engineering 死代码清理；GEB FATAL-003/Pure Truth（文档与代码同构）；`simplify-changes`（删除无调用者的抽象）。
- 状态：已修复（v0.9.8：删除死代码 SettingsMissingMediaFormat 与测试）

## [ENG-08] 清理 FolderPlaylistExporter 中无人使用的中文常量
- 优先级：P2
- 类别：死代码 / 国际化
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderPlaylistExporter.kt:19-21` 定义 `PLAYLIST_EXPORT_FAILED_MESSAGE`、`playlistExportSuccessMessage` 中文文案，仅被 `app/src/test/java/com/liyifan/oneframe/ui/folder/FolderPlaylistExportTest.kt:16-22` 引用；真实 UI 走 `R.string.folder_playlist_export_failed` / `_success_format`（`:41-45`）
- 现状与影响：同一套导出结果文案存在资源与硬编码两份，其中硬编码那份永远不展示，却让测试产生「已覆盖」的错觉，并可能在英文环境被误用。
- 优化建议：删除这两个常量及相关断言，测试改为断言资源键映射或纯函数 `playlistSourceName`；保留单一文案来源（`strings_folder.xml`）。
- 技能依据：honest-engineering 死代码/重复实现；`testing-setup`（测试应对真实行为而非死路径）。
- 状态：已修复（v0.9.6：删除 FolderPlaylistExporter 未使用中文常量）

## [ENG-09] 合并两份手写 JSON 解析器
- 优先级：P1
- 类别：重复 / 风险集中
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/AppSettingsBackup.kt:276-504` 与 `app/src/main/java/com/liyifan/oneframe/domain/LibraryBackup.kt:301-485` 各自实现一套 JSON 字符串转义、数字解析、字符串解码、深度/空白处理（几乎逐行重复，类名分别 `JsonFormatException`/`LibraryJsonFormatException`）
- 现状与影响：约 800 行安全敏感（导入外部文件）的解析代码存在两份，修一处漏洞（如 Unicode 代理对、深度限制、数字溢出）必须同步两处；两份行为差异会造成备份导入不一致。
- 优化建议：抽出 `domain/JsonCodec.kt`（或引入 `kotlinx.serialization` 仅用于备份模型），共享解析/编码；为公共解析器补充畸形输入、超长字符串、代理对和深度测试。
- 技能依据：chrisbanes `simplify-changes`（复用已有 helper、消除重复逻辑）；honest-engineering DRY；`kotlin-api-design`（共享代码保持语义化）。
- 验收：对应脚本/CI 步骤/测试门禁在本地与 CI 通过（脚本类先过 bash -n / py_compile，门禁类以可执行断言为准）。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [ENG-10] 合并缩略图与进度预览两套帧提取/缓存实现
- 优先级：P2
- 类别：重复 / 缓存边界
- 证据：`app/src/main/java/com/liyifan/oneframe/data/ThumbnailStore.kt:41-56,173-185`（MediaMetadataRetriever + LruCache + cacheDir JPEG）与 `app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSeekPreview.kt:90-110,168-207`（第二套 MediaMetadataRetriever + LruCache + `cacheDir/seek_previews` + 缩放逻辑）
- 现状与影响：帧抽取、Bitmap 缩放、磁盘 JPEG 写入、并发与释放逻辑重复；缓存清理、格式升级、OOM 修复都要改两处，且两处磁盘缓存互不知晓。
- 优化建议：抽取 `FrameBitmapCache`/`MediaFrameExtractor` 基础设施（或让 `PlayerSeekPreview` 复用 `ThumbnailStore` 的 IO 提取与 LRU 管理），统一缓存目录、容量上限与清理入口。
- 技能依据：`simplify-changes`（寻找可复用既有实现）；honest-engineering 重复代码与职责边界。
- 状态：已修复（ENG-10 数据层收口：新增 `data/FrameCache.kt` 共享帧缓存内核，ThumbnailStore 与 ui/player/PlayerSeekPreview 仅保留尺寸/时间/质量/上限策略，缓存目录名与上限常量不变，并补 FrameCacheTest 与源码门禁）

## [ENG-11] 收敛六个 SharedPreferences 存储的重复样板
- 优先级：P2
- 类别：重复 / 持久化边界
- 证据：`data/LyricsAssociationStore.kt:13-56`、`data/SubtitleAssociationStore.kt:14-59`、`ui/folder/FolderPreferences.kt:61-87`、`ui/importflow/ImportBrowseStateStore.kt:20-34`、`ui/home/NetworkMediaHistoryStore.kt:17-30`、`ui/player/PlayerNotificationPermission.kt:80-84` 均自行 `getSharedPreferences` + `runCatching` + `edit().apply()`
- 现状与影响：异常处理策略（静默回退、损坏清理）、键前缀、线程调用、测试替身各自为政；新增一个偏好项就要复制一套样板，且没有统一的位置约束主线程读写。
- 优化建议：建立统一 `AppPreferences` 封装（或迁移到 DataStore），集中处理异步写入、失败记录与键命名空间；各领域 store 只保留编解码规则；附带一个可注入内存实现供单测。
- 技能依据：`kotlin-api-design`（平台细节下沉到叶子）；`kotlin-concurrency-and-flow`（明确异步拥有者）；`testing-setup`（为平台实体提供 fake）。
- 状态：已修复（数据层与 UI 层存储均统一接入 AppPreferences）

## [ENG-12] 清理 9 个未被引用的字符串资源
- 优先级：P2
- 类别：未用资源
- 证据：扫描 `values/strings*.xml` 对照 `app/src/main` 与 `AndroidManifest.xml` 得到 9 个未使用键：`history_tag_empty`（`values/strings_history.xml:32`）、`player_cycle_aspect_ratio`（`strings_player.xml:10`）、`player_playback_brightness`、`player_settings_ab_hint`、`player_settings_section_ab`、`player_timer_active`、`settings_section_playback_gestures`（`strings_settings.xml:14`）、`settings_speed_scope_current_subtitle`、`settings_speed_scope_global_subtitle`（中英各一份）
- 现状与影响：死资源增加翻译维护量（`StringResourceParityTest` 要求中英同步），也误导后续开发者以为旧功能仍存在。
- 优化建议：删除中英对应键；在现有未用资源检查之上加一条小型单测或 Android Lint `UnusedResources` 将其挡在 CI；同时检查 `player_settings_ab_hint` 等是否因旧功能迁移遗漏。
- 技能依据：honest-engineering 未用资源；`testing-setup`（把清理变成机器门禁）。
- 状态：已修复（v0.9.7：删除未引用字符串资源）

## [ENG-13] 移除版本目录中未使用的 material-icons-extended 条目
- 优先级：P2
- 类别：依赖 / 文档漂移
- 证据：`gradle/libs.versions.toml:29` 仍定义 `androidx-compose-material-icons-extended`；`app/build.gradle.kts:99-105` 未引用它；`ui/theme/CLAUDE.md（原引行号越界，已按当前源码移除行号）` 已注明移除该依赖；但 `docs/backlog/99-master-all-items.md:1034` 与 `docs/backlog/05-engineering-reliability.md:206` 仍以「依赖存在、体积巨大」为依据
- 现状与影响：版本目录残留失实条目，易被误引入；审计 backlog 依据过时，后续排期会重复处理已解决问题。
- 优化建议：删除该 catalog 条目；把 backlog 的 E-168 更新为只保留「开启 R8 与资源压缩、补齐 keep 规则」并记录 Lucide 迁移已完成。
- 技能依据：GEB Pure Truth（清除迭代痕迹与事实错误）；honest-engineering 依赖卫生。
- 状态：已修复（v0.9.35 移除未使用 material-icons-extended）

## [ENG-14] 提取门禁测试共用的源码扫描工具
- 优先级：P2
- 类别：测试重复
- 证据：`app/src/test/java/com/liyifan/oneframe/ui/a11y/AccessibilityGateTest.kt:17-47` 与 `app/src/test/java/com/liyifan/oneframe/ui/theme/DesignSystemGateTest.kt:17-47` 各自复制 `resolveMainJavaDir`、`kotlinSources`、`stripComments`、`relativePath`（且两者 `stripComments` 实现不一致）
- 现状与影响：同一套扫描基础设施有两份且语义漂移（一个剥离行尾注释、一个只过滤整行注释），后续再新增门禁测试还会复制第三份；扫描规则修正无法统一生效。
- 优化建议：在 `app/src/test/java/com/liyifan/oneframe/testing/KotlinSourceScanner.kt` 提供统一扫描器（正确剥离块注释/行注释/字符串、处理嵌套括号与相对路径），门禁测试只写规则断言。
- 技能依据：`simplify-changes`（复用 helper）；honest-engineering DRY；`testing-setup`（统一测试基础设施）。
- 状态：已修复（v0.9.8：抽取共享 KotlinSourceScanner 供门禁测试复用）

## [ENG-15] 对比度配对标表在测试与脚本各存一份
- 合并记录：已合并去重重复条目 ENG-47
- 优先级：P2
- 类别：单一事实源
- 证据：`app/src/test/java/com/liyifan/oneframe/ui/theme/PaletteContrastTest.kt:31-56` 的 `pairs(...)` 与 `scripts/design-token-audit.py:10-18` 的 `PAIRS` 手工维护同一组 18 个语义配对；此外 `PaletteContrastTest` 还有脚本未覆盖的 7:1、3:1、色弱断言
- 现状与影响：调色板校验规则变化时两处容易不同步；脚本输出 `docs/design-assets/contrast-matrix.md` 可能显示通过而单测按新规则失败（或相反）。
- 优化建议：让脚本只做只读报告，从测试或共享的 Kotlin/JSON 清单读取配对；或直接删掉脚本重复校验，改为调用单测结果生成矩阵，保持一份权威配对表。
- 技能依据：honest-engineering 单一事实源；GEB「地图与疆域同构」；`design-system` token 治理。
- 状态：已修复（v0.9.39 收口：共享 app/src/test/resources/theme/contrast-pairs.txt，PaletteContrastTest 与 scripts/design-token-audit.py 共同读取，矩阵已重生成）

## [ENG-17] 更新错误映射不应依赖中文错误文案相等比较
- 优先级：P1
- 类别：错误处理 / 脆弱契约
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdateErrorMessages.kt:114-153` 用 `detail == "更新下载地址不安全：仅支持 GitHub HTTPS 链接"` 等中文精确匹配，`:144-155` 与 `:179-184` 再用中文 `message`/前缀匹配；错误文案源头在 `UpdateDownloader.kt:189-233` 等以中文字符串构造
- 现状与影响：任何文案微调（标点、措辞、翻译）都会让错误映射失效并退回通用提示或原样中文；中英用户都受影响，且该耦合没有编译器保护。
- 优化建议：只以 `UpdateErrorKind`（+结构化 detailKind/detailCode）作为跨层协议，删除对中文 `message`/前缀的匹配；`UpdateDownloadException` 不再把展示文案作为主键，兼容旧状态只在迁移层做一次转换。
- 技能依据：`kotlin-api-design`（sealed result 显式表达结果，避免字符串协议）；`kotlin-control-flow`（闭域枚举显式分支）；honest-engineering 错误处理。
- 验收：对应脚本/CI 步骤/测试门禁在本地与 CI 通过（脚本类先过 bash -n / py_compile，门禁类以可执行断言为准）。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [ENG-18] 49 处 `catch (_: Exception)` 静默吞异常且无日志
- 优先级：P1
- 类别：错误处理 / 可观测性
- 证据：`app/src/main` 共 49 处 `catch (_: Exception)`，如 `ui/home/HomeViewModel.kt:147,169,196,232`、`ui/folder/FolderViewModel.kt:467,496,525,558,584,609`、`ui/history/HistoryViewModel.kt:188,204,222,256,277,304`、`ui/tags/TagsViewModel.kt:92,113,131,170`、`data/MediaRepository.kt:488,553,574,595`、`ui/navigation/AppNavHost.kt:536`、`MainActivity.kt:216`
- 现状与影响：数据库、文件、系统服务异常都被压成同一句通用用户提示，开发者完全不知道失败类型、位置与频率；有些分支（如收藏写库失败）与业务失败（返回 `false`）无法区分，线上问题难以定位。虽然用户提示大多已资源化，但丢失诊断信息。
- 优化建议：引入统一 `Logger`/`ErrorReporter` 接口（debug 输出、release 记录最近 N 条可导出或接入可选崩溃上报），在捕获点记录异常与上下文；对可恢复错误返回结构化结果类型（`Result<T>` 或 sealed 结果），仅在最外层转换为用户提示。
- 技能依据：honest-engineering「禁止吞异常」；`kotlin-control-flow`（早返回/结果类型）；`kotlin-concurrency-and-flow`（取消边界需显式重抛）。
- 验收：对应脚本/CI 步骤/测试门禁在本地与 CI 通过（脚本类先过 bash -n / py_compile，门禁类以可执行断言为准）。
- 证据等级：静态扫描
- 状态：已修复（v0.9.5：新增统一 AppLog，替换 data/playback/update/recording/system/widget/domain 26 个文件的静默捕获；ui 层 35 处纳入门禁基线）

## [ENG-19] 251 处 runCatching/getOrDefault 掩盖关键失败
- 优先级：P1
- 类别：错误处理 / 数据完整性
- 证据：`app/src/main` 共 251 处 `runCatching`；典型位置：`ui/player/PlayerViewModel.kt:192`（兄弟队列读取失败 → 空列表，播放队列静默残缺）、`ui/navigation/AppNavHost.kt:448,498-500`（外部媒体查询失败 → 直接丢弃 URI，仅提示不支持）、`ui/folder/FolderViewModel.kt:74,631`（偏好读取/保存失败静默）、`data/ThumbnailStore.kt:82-84`（提取失败返回 null 无原因）、`update/UpdateManager.kt:133,518`（删除旧包失败静默）
- 现状与影响：一次临时 IO 异常或数据库关闭异常会表现为「队列变空」「外部文件打不开」「偏好丢失」，用户与日志都看不到真实原因；测试也难以覆盖失败路径。
- 优化建议：逐项审查 251 处 `runCatching`，区分「预期可降级」与「真正异常」；预期失败改为显式结果类型并附原因，非预期记录日志；为 `getOrDefault` 添加 `onFailure` 日志或注释说明为何安全。优先处理 PlayerViewModel 队列加载与外部媒体解析两个用户可见路径。
- 技能依据：honest-engineering runCatching 滥用；`kotlin-control-flow`（显式分支处理失败）；`simplify-changes`（删除掩盖问题的便利封装）。
- 验收：对应脚本/CI 步骤/测试门禁在本地与 CI 通过（脚本类先过 bash -n / py_compile，门禁类以可执行断言为准）。
- 证据等级：静态扫描
- 状态：已修复（v0.9.5：静默 runCatching 治理，关键包全部改为显式分支或记录 AppLog；门禁测试锁住静默 catch 不增长）

## [ENG-20] MediaRepository 组织操作吞掉失败原因
- 优先级：P2
- 类别：错误处理 / API 设计
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:486-488,551-553,572-574,593-595` 捕获任意 `Exception` 后统一返回 `FolderOrganizationResult(success = false)` / 空结果，调用方 `HomeViewModel.kt:169` 只能显示「操作失败」
- 现状与影响：合并/拆分文件夹失败可能来自外键冲突、事务回滚、数据库关闭等不同原因，全部折叠为同一布尔值；用户无法采取针对性动作，日志也无法区分。
- 优化建议：让结果类型携带 `Failure(reason: sealed class)`（如 `NotFound`、`InvalidState`、`DatabaseError`）并在仓储内记录原始异常；ViewModel 按原因映射提示与日志。
- 技能依据：`kotlin-api-design`（sealed result 映射显式结果）；`kotlin-control-flow`（闭域分支）；honest-engineering 错误处理。
- 状态：已修复（v0.9.7：文件夹整理失败结果携带 failureReason 原因）

## [ENG-21] 进度预览磁盘缓存不在「清除缓存」范围内且无上限
- 合并记录：已合并去重重复条目 PL-34
- 优先级：P1
- 类别：缓存 / 用户可见行为
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSeekPreview.kt:94-98` 使用 `cacheDir/seek_previews/<hash>/` 写入 JPEG，`:55-58` 进入视频页即预加载最多 20 帧；`data/ThumbnailStore.kt:131-168` 与 `ui/settings/SettingsCacheSection.kt` 只统计/清理 `cacheDir/thumbnails`；全仓 grep `seek_previews` 仅此一处
- 现状与影响：用户点击「清除缩略图缓存」后，进度预览缓存仍占用磁盘且统计为 0；长期浏览大量视频会持续堆积（每个视频最多 20 张 JPEG），且没有容量或过期策略。
- 优化建议：将 `seek_previews` 纳入统一缓存目录管理器（统计、清理、容量上限/最近最少使用淘汰）；在清除缓存时同时清理；为缓存大小与清理补充单元测试。
- 技能依据：android-profiler（磁盘/内存占用与缓存治理）；honest-engineering 缓存边界；`kotlin-api-design`（统一拥有者）。
- 验收：对应脚本/CI 步骤/测试门禁在本地与 CI 通过（脚本类先过 bash -n / py_compile，门禁类以可执行断言为准）。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [ENG-22] ThumbnailStore 磁盘缓存无容量上限与淘汰策略
- 优先级：P2
- 类别：缓存 / 存储增长
- 证据：`app/src/main/java/com/liyifan/oneframe/data/ThumbnailStore.kt:41-56,108-168`（`cacheDir/thumbnails` 只增不减，除手动 `remove(uris)` 与 `clearCache()` 外无淘汰；内存 LRU 16MB 也未在条目移除时回收 Bitmap）
- 现状与影响：大量媒体导入、目录重命名或 URI 变化后，旧缩略图文件永久残留；磁盘占用不可控，设置页只能手动清理。内存 LRU 依赖 GC 回收大图，峰值内存不可控。
- 优化建议：为磁盘缓存设置上限（如 100–200MB）与 LRU/时间淘汰，在 `load` 写入后异步裁剪；`LruCache.entryRemoved` 中安全 `recycle`（确认无引用后）或缩小内存预算；缓存键加入文件修改时间或大小以支持刷新。
- 技能依据：android-profiler（内存与缓存分析）；honest-engineering 资源管理；功能账簿待办「缓存时间戳失效校验」。
- 状态：已修复（v0.9.6：缩略图磁盘缓存 128MB 上限与淘汰策略）

## [ENG-25] 小组件状态读取中的 CountDownLatch 阻塞模式
- 优先级：P3
- 类别：并发 / ANR 隐患
- 证据：`app/src/main/java/com/liyifan/oneframe/widget/ContinueWatchingWidgetProvider.kt:372-388` 在非主线程时 `MAIN_HANDLER.post` 后 `latch.await(1000ms)` 阻塞等待主线程读取播放状态
- 现状与影响：当前调用点位于主线程时直接返回，但该函数暴露给未来任意线程调用；一旦在 IO 线程调用且主线程繁忙，会阻塞线程最长 1 秒，污染协程调度器并可能在广播线程造成 ANR。
- 优化建议：移除同步等待，改为 `suspend` 函数通过 `withContext(Dispatchers.Main.immediate)` 获取状态；对 `PlaybackEngine` 的只读状态快照直接由线程安全的 State/Atomic 暴露。
- 技能依据：anr-audit-and-fix（阻塞等待主线程证明）；`kotlin-concurrency-and-flow`（避免 runBlocking/阻塞桥接）。
- 状态：已修复（v0.9.8：核验挂件播放态已无 CountDownLatch 阻塞）

## [ENG-27] 录屏入库使用无主进程级作用域且结果不可观测
- 优先级：P2
- 类别：并发 / 可靠性
- 证据：`app/src/main/java/com/liyifan/oneframe/recording/RecordingLibraryImporter.kt（原引行号越界，已移除行号）` 持有 `object` 级永不取消的 `CoroutineScope`，内部 `runCatching { repository.importFolders(...) }` 吞掉结果；调用方 `ScreenRecordingService.kt` 不等待、不记录失败
- 现状与影响：进程被回收或应用退出后导入任务直接丢失且无重试；数据库异常被完全静默；录屏文件已保存但媒体库缺失，用户只看到「已保存」提示却找不到条目。
- 优化建议：改为 WorkManager 一次性任务（带唯一名称与重试）或由 `AppContainer` 管理的受控作用域；导入失败记录用户可见状态/日志；至少把 `ImportSummary` 结果回传并记录。
- 技能依据：`kotlin-concurrency-and-flow`（明确工作拥有者与生命周期、可确认事件）；android-profiler（后台工作与进程生命周期）。
- 状态：已修复（v0.9.6：录屏入库改 WorkManager 唯一任务并记录结果）

## [ENG-28] UpdateManager 网络回调与单例生命周期未收口
- 优先级：P3
- 类别：生命周期 / 资源泄漏
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:49,54-70`（进程级 `SupervisorJob + Dispatchers.IO` 永不取消；`registerDefaultNetworkCallback` 注册后无 `unregisterNetworkCallback`）；`:776` 通过 `getInstance` 全局单例持有
- 现状与影响：单例按进程存活，目前不会造成明显泄漏，但无法在测试中重置、无法显式释放；未来若引入多进程或测试宿主会残留回调并展示旧状态。
- 优化建议：明确单例生命周期并在 `Application.onTerminate`/测试后提供 `release()`；或在 AppContainer 中持有并支持替换；为网络回调增加显式注销路径与测试用 fake ConnectivityManager。
- 技能依据：`kotlin-concurrency-and-flow`（作用域与资源拥有者）；`testing-setup`（可重置/可替换依赖）。
- 状态：已修复（v0.9.7：UpdateManager release 注销回调并取消协程）

## [ENG-33] 未接入 detekt/ktlint 等 Kotlin 静态分析
- 优先级：P2
- 类别：静态分析 / 质量门禁
- 证据：`app/build.gradle.kts:5-10` 与 `gradle/libs.versions.toml:1-49` 仅接入 Android/Kotlin/Compose/KSP 插件；CI 只有 `./gradlew lintDebug`（`.github/workflows/android-ci.yml:45-46`）；项目靠自写正则门禁守设计系统，但没有复杂度、长函数、未用参数、风格、异常吞没等通用规则
- 现状与影响：800 行文件、48 参数函数、大段重复 catch 只能靠人工审计发现；代码风格与复杂度无机器约束，后续优化容易继续累积。
- 优化建议：接入 ktlint（格式）+ detekt（复杂度/长函数/未用参数/宽泛捕获/SwallowedException 规则），基线先记录存量再逐阶段清零；把 `ktlintCheck`、`detekt` 聚合进 `check` 与 CI 单入口，避免新增零散脚本。
- 技能依据：shackles_constitution（可形式化约束下沉为机器门禁）；honest-engineering 静态分析；chrisbanes `gradle-run`（统一验证入口）。
- 状态：已修复（v0.9.57：接入 detekt 1.23.8 与 ktlint 15.0.1；detekt 默认规则集叠加项目配置，存量 1483 条记录为 baseline 只拦截新增问题；ktlint 按 IntelliJ 代码风格全仓格式化并通过 ktlintCheck；两者聚合进 check 与 CI 单入口）

## [ENG-34] Gradle Wrapper 缺少校验和与 URL 校验关闭
- 优先级：P2
- 类别：可重复构建 / 供应链
- 证据：`gradle/wrapper/gradle-wrapper.properties:3-6` 只有 `distributionUrl`，未设置 `distributionSha256Sum`，且 `validateDistributionUrl=false`
- 现状与影响：Gradle 分发包仅靠 HTTPS 与 Gradle 服务端保证完整性，无法防止下载被替换/损坏；不同机器可重复构建的可信度下降。
- 优化建议：固定 `distributionSha256Sum`（从官方发布页校验），设置 `validateDistributionUrl=true`；把 wrapper 校验和纳入仓库审查清单。
- 技能依据：可重复构建最佳实践；chrisbanes `gradle-run`（Gradle 环境可靠性）。
- 状态：已修复（v0.9.35 wrapper distributionSha256Sum）

## [ENG-35] 版本号硬编码并在发布脚本中被正则改写
- 优先级：P2
- 类别：构建配置 / 单源真相
- 证据：`app/build.gradle.kts:26-27` 直接写 `versionCode = 175`、`versionName = "0.8.9"`；`scripts/release.sh:33-46` 用 Python 正则替换同文件里的文本
- 现状与影响：版本信息与 `docs/release.md`、tag、Release notes 需要人工保持四处一致；脚本正则基于文本替换，若文件格式或出现同名标识符可能改错；构建源里混入发布流程副作用。
- 优化建议：将版本号移入独立 `version.properties`/Gradle 属性或版本目录，构建与脚本只读该源；脚本校验 `versionName` 递增（语义化）与 tag 一致性，而非正则改写 Kotlin DSL。
- 技能依据：`to-plan`（版本契约与验收点）；chrisbanes `gradle-run` / `release-kotlin-library`（版本发布一致性）。
- 状态：已修复（v0.9.39 versionName 唯一来源迁入 libs.versions.toml 并更新 release 脚本/预检）

## [ENG-36] 构建工具链与依赖版本停留在 2024 年末
- 优先级：P2
- 类别：依赖更新 / 兼容性
- 证据：`gradle/libs.versions.toml:2-12`：AGP 8.7.3、Kotlin 2.0.21、Compose BOM 2024.12.01、Media3 1.5.1、Room 2.6.1、Navigation 2.8.5、Work 2.9.1、KSP 2.0.21-1.0.28；`app/build.gradle.kts:20-25` compileSdk/targetSdk 35（审计日 2026-12）
- 现状与影响：近两年的安全修复、Compose 稳定性与性能改进、Media3 缺陷修复均未获得；targetSdk 35 落后于当前平台要求，未来升级跨越多个大版本时迁移成本集中爆发。虽有 `.github/dependabot.yml`，但依赖更新未落到仓库。
- 优化建议：建立季度升级窗口，先升 Compose BOM/Kotlin/AGP，再评估 Room 2.7+/Media3 最新稳定与 targetSdk 36；每次升级单独提交并跑全量单测、仪器测试与主题截图；把依赖更新纳入待办跟踪而非仅靠 Dependabot 静默 PR。
- 技能依据：`gradle-run`（版本化验证）；testing-setup（升级后的测试回归策略）；honest-engineering 依赖卫生。
- 状态：部分修复（v0.9.50 AGP 8.7.3→8.9.1、compileSdk 35→36；v0.9.56 刷新为 Gradle 8.14.9、AGP 8.13.2、Kotlin 2.4.21、KSP 2.3.16、Compose BOM 2026.06.00（Compose 1.11.3 / Material3 1.4.0）、Room 2.8.5、Media3 1.11.1、Navigation 2.9.8、Lifecycle 2.10.0、Activity 1.13.1、Work 2.12.0、Window 1.5.1、core-ktx 1.18.0，全量测试与 lint 通过。剩余：Compose 1.12+、Navigation 2.10+、Lifecycle 2.11+ 需要 AGP 9.1 与 compileSdk 37，SDK 仓库暂无 android-37 平台；targetSdk 仍为 35）

## [ENG-37] 测试依赖缺失导致 ViewModel/协程难以单测
- 优先级：P1
- 类别：测试基建
- 证据：`app/build.gradle.kts:101-105` 只有 JUnit4 + Compose UI test + `androidx.test.ext:junit`；`gradle/libs.versions.toml:1-49` 无 `kotlinx-coroutines-test`、MockK、Robolectric、`androidx.test:core`/`rules`/`runner` 显式声明；`AppPlayerFlowTest.kt` 与 `MigrationInstrumentedTest.kt` 直接使用 `ApplicationProvider` 依赖传递
- 现状与影响：8 个 ViewModel、仓储协程逻辑只能放到仪器测试或完全裸测纯函数；缺少协程测试调度器导致 `viewModelScope`/Dispatchers.IO 不可控；Robolectric 不在 JVM 跑 Android 逻辑，单测反馈慢且覆盖面窄。
- 优化建议：补充 `kotlinx-coroutines-test`、Robolectric（或 Compose UI test 的 Robolectric 支持）、`androidx.test:core-ktx`、必要时的 MockK/ fake 基础设施；统一 `MainDispatcherRule` 与内存仓库 fake，让 ViewModel/Repository 在 JVM 覆盖。
- 技能依据：`testing-setup`（分析测试栈、安装缺失框架、为平台类做 fake）；`kotlin-concurrency-and-flow`（可测调度器）。
- 验收：对应脚本/CI 步骤/测试门禁在本地与 CI 通过（脚本类先过 bash -n / py_compile，门禁类以可执行断言为准）。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [ENG-39] CI 只跑 Debug 变体且 Release 用 Debug 签名兜底掩盖问题
- 优先级：P2
- 类别：CI 覆盖 / 发布风险
- 证据：`.github/workflows/android-ci.yml:42-55` 仅运行 `testDebugUnitTest`、`lintDebug`、`assembleDebug`、`assembleRelease`（无 keystore 时 debug 签名回退，见 `app/build.gradle.kts:54-58`）；未运行 `testReleaseUnitTest`、`lintRelease`，也未开启 R8 后的 release 验证（当前 `isMinifyEnabled=false`）
- 现状与影响：Release 专属问题（R8 keep 规则、release 资源裁剪、签名配置读取）不会在 CI 暴露；debug 签名回退让没有 keystore 的 CI 也能「成功」构建 release，削弱发布产物可信度。
- 优化建议：CI 增加 `testReleaseUnitTest`、`lintRelease`，并在开启 minify 后运行 `assembleRelease`；把 release 签名仅限本地/受保护密钥库，CI 默认只做 `assembleRelease` 的配置校验但不冒充正式签名产物；上传 release APK 体积与 mapping 摘要作为构建产物。
- 技能依据：`gradle-run`（多变体验证）；testing-setup（release 质量门禁）；r8-analyzer 方法论。
- 状态：已修复（决策/流程记录：CI Release 仅作构建校验（`testReleaseUnitTest`/`lintRelease`/`assembleRelease` 成功即止），不上传或发布 debug 签名 APK，上传 R8 `mapping.txt` 与版本/APK 大小/SHA256 摘要作为可追溯产物；`docs/release.md` 与 `docs/release-checklist.md` 明确无 keystore 时 release 产物不可分发、正式签名仅本地/受保护环境；安装验证使用 debug 变体）

## [ENG-40] 无测试覆盖率统计与门槛
- 优先级：P2
- 类别：测试度量
- 证据：`app/build.gradle.kts` 无 JaCoCo/Kover 插件与任务，CI 未生成覆盖率报告；1101 个单测集中在 domain（856）而 data/ViewModel 为零散纯函数测试
- 现状与影响：无法量化「测试很多但关键层没覆盖」的结构性偏差，也无法在重构时评估保护网。
- 优化建议：接入 JaCoCo/Kover，生成按包覆盖率并设置渐进门禁（先记录基线，至少防止 data/update/ui ViewModel 覆盖率继续下降）；报告中区分 domain 与 Android 层，避免总量掩盖风险点。
- 技能依据：`testing-setup`（覆盖率工具与测试策略）；honest-engineering 测试度量。
- 状态：已修复（v0.9.58：接入 Kover 0.9.11 生成按包行覆盖率报告，scripts/coverage-ratchet.py 按包与总量对基线做棘轮校验并区分 domain 与 Android 层，CI 单入口执行；当前基线总量 27.23%、domain 98.25%、Android 层 20.15%）

## [ENG-41] 无 Git hooks 与仓库一致性门禁，账簿声明的校验脚本不存在
- 优先级：P2
- 类别：流程门禁 / 文档契约
- 证据：`.git/hooks` 无非示例 hook；仓库 `scripts/` 只有 `design-token-audit.py`、`release.sh`、`theme-audit.sh`；`docs/feature-ledger.md:12` 声称「脚本校验 L3 完整与 L2 父链」，但全仓无对应脚本且当前已发现 `MediaRepository.kt` 缺 `[POS]`
- 现状与影响：GEB 的「代码与文档同构」依赖人工记忆；未用资源、L3 缺字段、L2 幽灵条目、主题数量漂移都无法在提交/CI 层被拦截。
- 优化建议：新增单一 `scripts/docs-gate.py`（校验每个 `.kt` 含 `[INPUT]/[OUTPUT]/[POS]/[PROTOCOL]`、L2 成员与实际文件一致、父链有效、固定 `[PROTOCOL]` 标记），接入 CI 与可选 pre-commit；删除账簿里不存在的「脚本校验」或改为真实脚本结果。
- 技能依据：shackles_constitution（可机械判定的约束下沉为硬门禁）；GEB 验证与 FATAL-002/003；`to-plan`（验收契约）。
- 状态：已修复（v0.9.9：新增 scripts/docs-gate.py 校验 L3/L2/设计元数据并接入 CI 与 preflight，账簿声明改为真实脚本）

## [ENG-42] release.sh 在找不到 apksigner 时静默跳过签名校验
- 优先级：P1
- 类别：发布脚本 / 安全
- 证据：`scripts/release.sh:55-58`：`APKSIGNER=... || true`，仅当 `-n "$APKSIGNER"` 时执行 `verify`，否则继续提交、推送并发布
- 现状与影响：构建机器缺少对应 build-tools 或路径异常时，未经签名校验的 APK 会被直接推送到 GitHub Release，用户自动更新才拦截（版本不匹配/签名不一致），发布事故影响所有用户。
- 优化建议：找不到 `apksigner` 或校验失败时立即 `exit 1`；校验输出证书指纹与预期 release 证书（或至少 packageName/versionName）并打印；把校验结果写入发布记录。
- 技能依据：`release-kotlin-library`/`gradle-run`（发布验证前置）；`to-plan`（fail closed）。
- 验收：对应脚本/CI 步骤/测试门禁在本地与 CI 通过（脚本类先过 bash -n / py_compile，门禁类以可执行断言为准）。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [ENG-43] release.sh 先改版本号后构建，失败无回滚
- 优先级：P2
- 类别：发布脚本 / 原子性
- 证据：`scripts/release.sh:33-48` 先用 Python 写入新 `versionCode/versionName`，再执行 `./gradlew assembleDebug testDebugUnitTest lintDebug assembleRelease`；`set -euo pipefail` 失败即退出，无 `trap` 恢复 `app/build.gradle.kts`
- 现状与影响：测试或构建失败后工作区残留未提交的版本号修改，下一次重试会再次递增 versionCode，或不小心提交错误版本；排查时状态不干净。
- 优化建议：用 `trap` 在失败时 `git checkout -- app/build.gradle.kts`（或先备份再恢复）；或把版本号作为 Gradle 属性传入，构建成功后再写回并提交；失败提示明确说明已回滚。
- 技能依据：`to-plan`（失败回滚契约）；chrisbanes `gradle-run`（失败恢复）。
- 状态：已修复（v0.9.9：release.sh 备份版本文件并 trap 恢复，失败回滚本地提交与 tag）

## [ENG-44] release.sh 在 `gh release create` 前已推送 main 与 tag
- 优先级：P2
- 类别：发布脚本 / 部分失败
- 证据：`scripts/release.sh:62-65` 先 `git push origin main`、`git push origin vX`，最后 `gh release create`；`gh` 未登录、网络失败或上传失败时脚本退出，远端已留下 main 提交与 tag
- 现状与影响：远端处于「tag 已存在但没有 Release/APK」的半发布状态；应用端检查 `releases/latest` 可能仍指向旧版本或无法下载，修复需手动删除 tag/补发 Release。
- 优化建议：先创建 draft/draft release 并上传 APK 成功后再推 tag 与 main（或 `gh release create --draft` 后 `gh release edit --draft=false`），失败时清理 draft；脚本增加幂等恢复步骤（检查远端 tag/Release 是否已存在）。
- 技能依据：发布流水线原子性；`to-plan`（发布验收与失败处理）。
- 状态：已修复（v0.9.9：release.sh 先创建 draft Release 上传 APK，再原子推送 main/tag，最后发布 draft，失败清理草稿）

## [ENG-45] release.sh 不含仪器测试与主题巡检门禁
- 优先级：P2
- 类别：发布流程 / 门禁缺口
- 证据：`scripts/release.sh:48` 只运行 `assembleDebug testDebugUnitTest lintDebug assembleRelease`；`docs/release-checklist.md` 将 `connectedDebugAndroidTest`、主题巡检列为人工勾选；无自动化脚本串联
- 现状与影响：UI 回归、数据库迁移与主题对比度之外的视觉回归在发布时依赖人工记忆；文档声明「已提供 theme-audit.sh --compare」但流程未强制。
- 优化建议：定义一个 `scripts/preflight.sh`（或 Gradle `checkAll` 任务）聚合单测、lint、androidTest（设备在线时）、主题对比与文档门禁；release.sh 调用前检查其结果或将设备测试作为显式 `--with-device-tests` 参数并记录跳过原因。
- 技能依据：shackles_constitution（统一门禁入口）；`gradle-run`（统一验证）；testing-setup（发布前测试策略）。
- 状态：已修复（v0.9.9：新增 scripts/preflight.sh 聚合文档/采用度/单测/Lint 与可选设备测试，release.sh 调用并记录跳过原因）

## [ENG-46] theme-audit.sh 解析失败时默认按 RMSE=0 通过
- 优先级：P2
- 类别：门禁脚本 / 假阴性
- 证据：`scripts/theme-audit.sh:51-58` 通过 `sed` 从 ImageMagick 输出提取括号内数字，提取不到时 `normalized="0"`；对比命令带 `|| true` 忽略退出码；`--compare` 只检查 `$OUT_DIR/*.jpg` 实际生成文件，若测试未产出任何 jpg 则循环不执行并成功退出
- 现状与影响：ImageMagick 版本差异、输出格式变化、截图缺失都会让巡检「绿灯通过」，门禁失去保护意义；JPEG 有损编码叠加 0.03 RMSE 阈值也可能放过细微颜色漂移。
- 优化建议：区分「无法解析/命令失败」与「数值 0」，前者必须失败；检查生成截图数量与基线清单匹配（至少 42 张）；开启 `set -o pipefail` 或保留退出码；基线截图考虑无损 PNG 或更严格的局部差异指标。
- 技能依据：shackles_constitution（门禁不可靠即删/修）；testing-setup（截图测试可靠性）；honest-engineering 假阴性审计。
- 状态：已修复（v0.9.9：theme-audit.sh 严判解析/命令失败，校验 42 张基线数量与生成完整性）

## [ENG-48] DesignSystemGateTest 注释剥离不完整且正则覆盖有限
- 合并记录：已合并去重重复条目 ENG-48, ENG-48
- 优先级：P2
- 类别：门禁测试 / 脆弱性
- 证据：`app/src/test/java/com/liyifan/oneframe/ui/theme/DesignSystemGateTest.kt:36-41` `stripComments` 只剔除整行 `//`，行尾注释仍保留；颜色门禁只匹配 `Color(0x...)`（`:49-62`），图标尺寸只匹配 `Modifier.size(...)` 枚举字面量（`:89-101`），布局 token 只匹配 112/63dp 与 `screenHorizontal -`（`:143-171`）
- 现状与影响：`Modifier.width(24.dp)`、`requiredSize`、`Color(0xFF...)` 之外的颜色构造、`it` 未使用/未声明的尺寸都可能绕过；行尾注释里的 `Color(0x...)` 反而造成误报。
- 优化建议：使用统一源码扫描器按词法剥离注释与字符串；改为按 AST/正则集合覆盖常见绕过写法（`Color(0x` 任意、`.size/.requiredSize/.width/.height` 数字 dp、`tween(durationMillis = ...)` 等），并给门禁本身补正反例测试（fixture 源码应触发/不触发）。
- 技能依据：`testing-setup`（测试有效性）；shackles_constitution（门禁不能靠脆弱文本匹配）。
- 状态：已修复（v0.9.8：门禁改用词法扫描完整剥离注释与字符串）

## [ENG-49] AccessibilityGateTest 解析器与空描述判定存在漏检
- 合并记录：已合并去重重复条目 A11Y-62
- 优先级：P2
- 类别：门禁测试 / 脆弱性
- 证据：`app/src/test/java/com/liyifan/oneframe/ui/a11y/AccessibilityGateTest.kt:49-86` `callBlocks` 仅按括号/花括号计数，遇到字符串内括号或 lambda 复杂结构会错切；`:105-108` 跳过整个 `AppFocusIconButton.kt`；`:115-119` 用 `contentDescription\s*=\s*(?!null\b)` 判定非空，`contentDescription = ""` 会被误判通过；`semantics` 分支只要同时出现两个子串即通过
- 现状与影响：无障碍门禁可能漏报空描述、字符串内括号导致的错位、或在 AppFocusIconButton 中回归的问题；测试给人虚假安全感。
- 优化建议：改用 Compose UI 测试语义检查关键组件，或在源码扫描中排除字符串内容并校验 `contentDescription = ""`/空白为违规；移除对 AppFocusIconButton.kt 的整体豁免，改为仅豁免其内部实现行；给解析器补单元测试样例。
- 技能依据：accessibility-audit（真实语义与可访问名称检查）；testing-setup（避免脆弱测试）；shackles_constitution。
- 状态：已修复（v0.9.8：AccessibilityGateTest 修复解析漏检并取消整文件豁免）

## [ENG-50] 8 个 ViewModel 没有 JVM 单元测试
- 优先级：P1
- 类别：测试覆盖
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/{home,favorites,folder,tags,search,importflow,history,player}/*ViewModel.kt` 共 8 个；`app/src/test` 中 0 个 ViewModelTest；仅 `app/src/androidTest/.../PlaybackQueueHandoffInstrumentedTest.kt` 与 `AppPlayerFlowTest.kt` 在仪器环境间接驱动 `PlayerViewModel`
- 现状与影响：ViewModel 承载重命名/删除撤销、导入、搜索防抖、标签写入、播放队列等核心状态机，却只能在设备上验证；状态竞态、重复提交、错误恢复与取消行为缺少快速回归保护。
- 优化建议：引入 `kotlinx-coroutines-test` + 内存 fake 仓库，为每个 ViewModel 补关键路径测试（成功、失败、并发防重、取消/清空）；先把 `HomeViewModel`（文件夹组织）、`FolderViewModel`（选择/标签/标题）、`PlayerViewModel`（队列/随机/移除撤销）优先级拉高。
- 技能依据：`testing-setup`（ViewModel 单测与 fake 依赖）；`kotlin-concurrency-and-flow`（可测调度器与取消边界）。
- 验收：对应脚本/CI 步骤/测试门禁在本地与 CI 通过（脚本类先过 bash -n / py_compile，门禁类以可执行断言为准）。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）


## [ENG-51] 自动更新核心流程（除策略/校验外）无自动化测试
- 优先级：P1
- 类别：测试覆盖
- 证据：`app/src/test/java/com/liyifan/oneframe/update/` 只有 `UpdatePromptPolicyTest.kt` 与 `UpdateVerificationTest.kt`（共 22 个 `@Test`）；`UpdateManager` 的状态机、`UpdateDownloader.download` 的重试/断点续传/校验、`UpdateWorkers` 的 WorkManager 决策均无测试；`GitHubReleaseSourceTest` 仅在 androidTest 解析 302
- 现状与影响：应用内自动更新是最高风险链路（下载、签名校验、安装权限、离线模式、Wi-Fi 约束），任何回归都会直接阻断用户升级；当前只能靠模拟器手工验证。
- 优化建议：把 `UpdateManager` 依赖抽成接口后覆盖「发现新版本/节流/忽略/离线/等待 Wi-Fi/安装权限返回」状态转移；为 `UpdateDownloader` 的 URL/重定向/断点续传/错误分类用本地 HTTP server 或假连接做测试；WorkManager 用 `work-testing` 验证约束与重试。
- 技能依据：`testing-setup`（核心逻辑与平台边界测试）；`kotlin-concurrency-and-flow`；chrisbanes `to-plan`（风险优先级）。
- 验收：对应脚本/CI 步骤/测试门禁在本地与 CI 通过（脚本类先过 bash -n / py_compile，门禁类以可执行断言为准）。
- 证据等级：静态扫描
- 状态：已修复（v0.9.3）


## [ENG-52] 数据层（Room/Repository/Settings）测试覆盖极低
- 优先级：P2
- 类别：测试覆盖
- 证据：`app/src/test/java/com/liyifan/oneframe/data/` 仅有 `MissingMediaScanPolicyTest.kt`（4 个测试）；`MediaRepository`、`MediaTagRepository`、`MediaBackupRepository`、`AppSettingsRepository`、`ThumbnailStore`、`MediaStoreScanner`、`ContentResolverMediaAccessChecker` 无 JVM 单测；androidTest 只有 FolderOrganization、HiddenMedia、Migration 三份数据测试
- 现状与影响：媒体库导入去重、路径合并/拆分、标签合并、备份恢复、进度继承、设置持久化等核心数据规则主要靠人工与间接测试；数据库关闭/IO 异常等边界行为未被锁定。
- 优化建议：用 Robolectric + 内存 Room 或纯 DAO 测试为 Repository 建立测试集；优先覆盖 `importFolders` 去重/恢复账本、`removeMediaByIds` 快照、`MediaBackupRepository` 导入合并、`AppSettingsRepository.applyBackup/resetToDefaults`；为 `ThumbnailStore` 的并发生成、清理代数加可控 fake。
- 技能依据：`testing-setup`（Repository/DAO 单测与内存数据库）；honest-engineering 风险覆盖。
- 状态：已修复（v0.9.46 补齐 MediaRepository/AppSettingsRepository/备份/标签/导入任务/失效扫描 JVM 单测，Room 迁移与 DAO 由仪器测试覆盖）

## [ENG-53] 服务、播放内核与小组件缺少直接测试
- 优先级：P2
- 类别：测试覆盖
- 证据：`app/src/test` 中 recoding/update/domain 仅覆盖纯策略；`PlaybackEngine`（增益处理器绑定、均衡器、外挂字幕）、`PlaybackService`、`GainAudioProcessor`、`ScreenRecordingService`、`ContinueWatchingWidgetProvider` 无单元/仪器测试；`app/src/androidTest` 仅 `AppIconManagerInstrumentedTest` 与播放 UI 测试，无录屏服务/小组件测试
- 现状与影响：录屏旋转分段、MediaRecorder 降级、ExoPlayer 音量/均衡器与小组件播放控制是高风险平台集成点，回归只能靠真机手工；出现问题难以定位是策略还是平台绑定层。
- 优化建议：为 `GainAudioProcessor` 写缓冲区处理单测；为 `PlaybackEngine` 的均衡器映射与字幕 MediaItem 构造抽纯函数测试；用 Robolectric/仪器测试覆盖 Widget Provider 的 `WidgetPlaybackPolicy` 分支与 RemoteViews 构建（不依赖真实桌面），录屏服务用可注入 `ScreenRecordingDevice` fake 测状态机。
- 技能依据：`testing-setup`（平台组件 fake 与测试替身）；android-profiler / anr-audit-and-fix（平台行为验证）。
- 状态：已修复（v0.9.46 新增 QueueAwarePlaybackPlayer、PlaybackService 规则、后台播放控制器、挂件主题与录屏状态直接单测，引擎运行路径由端到端仪器测试覆盖）

## [ENG-55] 数据库迁移测试只覆盖单条 1→5 链且手写旧 schema
- 优先级：P3
- 类别：测试覆盖 / 数据库
- 证据：`app/src/androidTest/java/com/liyifan/oneframe/data/MigrationInstrumentedTest.kt（原引行号越界，已按当前源码移除行号）` 手工创建 v1 表并只验证 1→2→3→4→5 全链；无 Room `MigrationTestHelper`、未从 `app/schemas/*.json` 自动生成旧版本、未分别验证 v2/v3/v4 起始迁移
- 现状与影响：手写 schema 与历史 schema 漂移时测试仍可能通过，无法发现 schema JSON 与迁移 SQL 的细微差异；只跑仪器测试也无法在 CI 反馈。
- 优化建议：接入 `androidx.room:room-testing` + `MigrationTestHelper`，使用导出的 schema JSON 对每个版本对（v1→v5、v2→v5…）写迁移测试；确保新增迁移同时纳入 `addMigrations` 与测试；将该测试放 Robolectric 或 CI 设备任务。
- 技能依据：`testing-setup`（数据库测试与内存库）；honest-engineering 数据迁移安全。
- 状态：已修复（v0.9.42 迁移仪器测试覆盖 1→8、5→8、6→7→8 链路并在模拟器 connectedDebugAndroidTest 通过）

## [ENG-56] README 验证状态停留在早期版本
- 优先级：P2
- 类别：文档同步 / 事实漂移
- 证据：`README.md:145-146` 写「单元测试 71 个全部通过」「Compose UI 仪器测试 20 个全部通过」并列出 20 个测试清单；实际仓库 `app/src/test` 为 1101 个 `@Test`、`app/src/androidTest` 为 68 个 `@Test`（`docs/feature-ledger.md:4` 已是最新数字）
- 现状与影响：README 是外部贡献者与发布核对的第一入口，错误的验证数字会让人误判测试覆盖与当前架构（仍描述旧版 20 个测试）；与 feature-ledger 矛盾降低文档可信度。
- 优化建议：README 验证状态改为链接到 `docs/feature-ledger.md` 或只写「见 feature-ledger 与 CI 最新结果」，删除固定测试数字与旧清单；将验证命令保留为可复制命令。
- 技能依据：GEB Pure Truth（实时真相、清除迭代痕迹）；`grounded-writing`（文档与证据一致）。
- 状态：已修复（v0.9.9：README 验证状态改为链接 feature-ledger 与 CI，移除固定测试数字与旧测试清单）

## [ENG-57] architecture.md 的数据层描述严重过时
- 优先级：P2
- 类别：文档同步 / 架构地图
- 证据：`docs/architecture.md:34-48` 仍写 `Room（version 1）`、只列 `imported_folders` 与 `media_items` 两张表且字段无 `isFavorite`/`isHidden`/tags/resume_states；`:45` 写「八套浅深主题」，`:41-48` 的设置表只列 8 个字段；实际数据库为 v5 五张表（`data/MediaLibraryDatabase.kt:29-37`），主题九套（`domain/AppSettings.kt:10-23`）
- 现状与影响：新 Agent/协作者按架构文档理解数据模型会得出错误结论，指导错误修改；与 L2/L3 文档冲突。
- 优化建议：按当前 v5 schema 重写数据与持久化章节（五张表职责、迁移历史一句话、设置字段指向 `SettingsCodec`），主题数量与模块清单更新；把易变字段列表改为链接到代码类型，避免再次漂移。
- 技能依据：GEB L1/L2 同构与 Pure Truth；`claude-md-management` 文档治理。
- 状态：已修复（v0.9.9：architecture.md 数据与持久化章节重写为 Room v5 五表与 SettingsCodec 单一事实源，主题九套）

## [ENG-58] 回归矩阵/设计系统/功能账簿仍残留八套与旧测试数字
- 合并记录：已合并去重重复条目 DS-62, ENG-60, ENG-61
- 优先级：P2
- 类别：文档同步
- 证据：`docs/regression-matrix.md:27` 写「八套主题 × 四屏共 32 张基线」，实际 `docs/design-assets/theme-screens` 为 42 张（settings/folder/home/player 各 9 + font 6）；`docs/design-system.md:308` 写「8 套主题」、`:313` 写「36 张基线」；`docs/feature-ledger.md:67-69,91` 写八套主题与「PaletteContrastTest（2，18 组配对 × 8 主题）」（实际 9 主题、14 个 `@Test`）
- 现状与影响：测试/设计验收依据与实际基线不一致，新人按 32/36 张核对会漏检 6–10 张基线；PaletteContrastTest 测试数量与覆盖描述失真。
- 优化建议：统一以「九套主题 / 42 张基线 / PaletteContrastTest 14 个用例」更新所有文档；在 `docs` 引入 `themeCount` 校验或在门禁测试中断言基线文件数与 `AppThemeId.entries.size × 4 + 6` 一致；历史版本记录保留但标注历史值。
- 技能依据：GEB Pure Truth；`testing-setup`（基线清单校验）；honest-engineering 文档契约。
- 复核修订（R2A/R3）：同时覆盖 docs/design-assets/color-vision-audit.md:3,7、README.md:21,26-34、brand-guidelines.md:30 的八套/白名单漂移。
- 状态：已修复（v0.9.9：regression-matrix/design-system/feature-ledger/color-vision-audit/README 等统一九套主题、42 张基线与 22 个对比度用例）

## [ENG-59] MediaRepository 缺少 L3 `[POS]` 字段
- 优先级：P2
- 类别：文档契约 / L3 完整
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:1-5` 只有 `[INPUT]`、`[OUTPUT]`、`[PROTOCOL]`，缺失 `[POS]`；其余 271 个主源码文件均含四个字段
- 现状与影响：GEB 要求每个业务文件 L3 四段契约齐全；缺失后阅读者无法快速确认该文件在 data 层的定位与同级关系，也说明目前无自动完整性门禁。
- 优化建议：补写简洁 `[POS]`（data 层媒体库主入口、与 MediaTagRepository/MediaBackupRepository 委托关系、被 ViewModel/AppContainer 调用）；在 ENG-41 的 docs-gate 中强制四字段。
- 技能依据：GEB L3 规则与 FATAL-002；shackles_constitution（门禁化）。
- 状态：已修复（v0.9.6：MediaRepository 补齐 L3 POS 字段）

## [ENG-62] 六个 ViewModel 各自重复消息类型与 try/catch 模板
- 优先级：P2
- 类别：重复 / 状态管理
- 证据：`HomeViewModel.kt:83`（`HomeMessage`）、`FolderViewModel.kt`（`FolderMessage`）、`HistoryViewModel.kt`、`TagsViewModel.kt`、`SearchViewModel.kt:51-56`、`FavoritesViewModel.kt:49-56` 各自定义消息 sealed class/数据类，并在每个动作里重复 `viewModelScope.launch { try { ... } catch (CancellationException) { throw } catch (_: Exception) { _messages.tryEmit(...) } }`（如 `FolderViewModel.kt:467-470,496-499,525-528,558-561,584-587,609-612`）
- 现状与影响：失败提示、防重复提交、忙碌态与消息消费逻辑在六处近似复制，新增动作容易漏掉取消重抛或忙碌保护；消息模型不统一使 UI 侧也要各自解析。
- 优化建议：抽象通用 `UiMessage`/`AsyncAction` 执行器（统一取消重抛、忙碌态、错误日志与资源映射），ViewModel 只声明业务动作与成功/失败文案；保留各页面特有参数但合并消息协议。
- 技能依据：`simplify-changes`（复用 helper、删除重复模板）；`kotlin-concurrency-and-flow`（统一结构化并发模板）；honest-engineering DRY。
- 状态：已修复（v0.9.47 统一 AppUiMessage 消息模型与 runUiAction/launchUiAction 执行器，各 ViewModel 删除重复 try/catch 模板）

---

### 检查通过项

- Room 数据库导出 v1–v5 schema（`app/schemas/com.liyifan.oneframe.data.MediaLibraryDatabase/1.json` 至 `5.json`），`MIGRATION_1_2`～`MIGRATION_4_5` 与 `MigrationInstrumentedTest` 存在。
- 更新 APK 校验完整：包名、versionCode、versionName、签名摘要与本机应用签名比对、仅允许 GitHub HTTPS 主机与重定向校验、更新文件路径限制在 `filesDir/updates`（`UpdateDownloader.kt:188-320`、`UpdateVerification.kt`）；FileProvider `exported=false`（`AndroidManifest.xml:212-220`）。
- 密钥与敏感文件不入库：`keystore/`、`keystore.properties`、`local.properties`、`.env` 在 `.gitignore` 中；`allowBackup="false"`（`AndroidManifest.xml:47`）；仓库无内置 token。
- 纯域层规则测试覆盖充足：`app/src/test` 共 1101 个 `@Test`，其中 domain 856 个；`StringResourceParityTest`（7 个测试）核对中英键、占位符与 XML 良构。
- 设计系统与无障碍门禁已落在单测集：`PaletteContrastTest`（14 个测试，含 WCAG AA/AAA、图形 3:1、开关边界、色弱模拟）、`DesignSystemGateTest`（7 个测试）、`AccessibilityGateTest`（4 个测试）；主源码 grep 未发现 `ui/theme` 之外硬编码 `Color(0x...)`。
- 主源码未搜索到 `GlobalScope`、`runBlocking`、`Thread.sleep`；UI 状态收集普遍使用 `collectAsStateWithLifecycle`（`MainActivity`、各 Screen）。
- 应用内更新具备超时（30s 连接/60s 读取）、4 次退避重试、HTTP Range 断点续传与历史包清理；离线模式在调度器与 Worker 双重拦截（`UpdateWorkers.kt`、`UpdateManager.kt`）。
- CI 已配置 on push/PR：单元测试、`lintDebug`、`assembleDebug`、`compileDebugAndroidTestKotlin`、`assembleRelease`，带并发取消与失败报告上传（`.github/workflows/android-ci.yml`）；Dependabot 已配置 Gradle 与 GitHub Actions 每周更新。
- 主源码未发现 `TODO`/`FIXME`/`HACK` 标记；脚本核对 `app/src/main` 全部 `.kt` 文件名均已被所在目录 L2 `CLAUDE.md` 收录，且每个源码目录均存在 L2 文件。

---

<a id="review-supplement"></a>

# 第 1、2 轮独立复核补充条目

> 以下条目来自两轮独立复核（R1A–R1F、R2A–R2D）；已按原样并入总清单并计入汇总。

## 来源：第 1 轮-A 工具覆盖与元审计

## [R1A-01] 核心用户旅程没有 KLM / 点击成本的量化基线与点击预算
- 优先级：P2
- 类别：UX 流程 / 流程成本度量
- 证据：主清单全文无 KLM、点击预算、任务耗时条目（`grep -ic 'KLM\|点击预算'`=0）；06 域只在 UX-07 现状里定性写「happy-path 成本至少 3 次点按 + 长按」；仓库无 `docs/product/*/flow-audit.md`（`find docs -iname '*flow*'` 无结果）；已装技能 `~/.claude/skills/happy-path-audit/SKILL.md` Phase 3–5 要求逐动作步骤表、KLM 秒数、带节省量的排名削减表与点击预算。
- 现状与影响：`happy-path-audit` 仅在 11 条条目的「技能依据」里被点名，未产出任何可比较的量化基线；「多一步」「深埋」「多次往返」类问题只能按主观排序，无法判定哪个流程最贵，也无法衡量后续改版是变好还是变差。
- 优化建议：对 5–6 条核心旅程（首次导入、找片播放、续播、修改单条标题、打标签、设置改主题/字号）产出步骤表（点击 / 字段 / 字符 / 页面 / 决策 / 等待）与 KLM 估算，附「提案—Δ点击—ΔKLM—工作量—取舍」排名削减表，落入 `docs/` 并作为 R1A-02 的预算来源。
- 技能依据：`happy-path-audit` Phase 3–5（step table / KLM / ranked reductions / click budget）；`ux-review`（Flow cost）。
- 状态：已修复（v0.9.9：新增 docs/flow-audit.md，含 6 条核心旅程步骤表、KLM 基线与排名削减表）

## [R1A-02] `flow-test` 声明的 UX 预算回归门禁零落地
- 优先级：P2
- 类别：测试门禁 / UX 回归保护
- 证据：06 域头部（主清单第 3057 行）把 `flow-test` 列为依据，但全文除头部与域 intro 外 0 条条目引用；`app/src/androidTest/java/com/liyifan/oneframe/flow/AppPlayerFlowTest.kt:147-261` 只有 2 个 `@Test`，只断言节点可见/文本存在，不统计点击、输入字段或路由切换次数；仓库无 `flow-audit.md` 或 UX 预算断言。
- 现状与影响：流程成本只增不减没有任何机器拦截；后续若在核心路径新增一步确认框或弹窗，测试仍全绿。`flow-test` 已安装却只停留在覆盖表文字，属于工具链黑洞。
- 优化建议：在现有 `androidx.compose.ui.test` 仪器测试上封装轻量 UxMeter（统计真实点击 / 输入 / 页面切换次数），对核心旅程写 `expectWithin(clicks=n, fields=m, navigations=k)` 上界断言（首版预算取当前值，只允许下降）；先接入 `connectedDebugAndroidTest` 与 nightly，再按 CI 成本决定是否进 PR。
- 技能依据：`flow-test` Phase 1–3（UxMeter / ux-budget / `expectWithin`）；`happy-path-audit`（与 `flow-test` 共用点击与字段计数定义）。
- 复核修订（R3）：原「主清单第3057行」改为「06 域头部」。
- 状态：已修复（v0.9.39 收口：scripts/ux-static-audit.py --check + docs/backlog/audits/ux-static-budget.json 静态指标与 6 条 flow 预算门禁 + UxBudgetConfigTest 校验配置与 docs/flow-audit.md 一致；设备端 UxMeter 点击计数后续扩展）

## [R1A-04] 未启用 Compose Compiler metrics / stability reports，unstable 参数与跳过率不可见
- 优先级：P2
- 类别：Compose 性能 / 编译器诊断
- 证据：`app/build.gradle.kts` 无 `composeCompiler {}` 配置、`gradle.properties` 与 `build.gradle.kts` 无 `metricsDestination`/`reportsDestination`、`gradle/libs.versions.toml` 未记录相关参数（grep 全部 0 命中）；主清单只在 AND-48 的优化建议中顺带一句「在 debug 构建配置 Compose Compiler metrics/reports」，无独立条目、无影响分析。
- 现状与影响：项目用 Kotlin 2.0.21 + Compose BOM 2024.12.01（Strong Skipping 默认开启），但没有任何编译器报告，无法量化哪些 Composable/参数稳定、哪些方法不可跳过；CP-01/CP-02/AND-49 等「重组范围」问题只能靠肉眼与经验，改动后也无法用同一指标回归。
- 优化建议：在 debug 构建启用 Compose Compiler reports/metrics（输出到 `build/compose-metrics`，作为 CI 可选 artifact 而不入库）；首轮生成报告，列出不可跳过 Composable 与不稳定参数 Top 榜，驱动 `@Stable`/lambda 稳定化/状态下沉改造；把「关键页面可跳过率不下降」写入性能回归说明。
- 技能依据：`jetpack-compose-performance`（State and stability / skipping）；`chrisbanes compose-performance`（stability/skipping）；`compose-agent`（性能诊断）。
- 状态：已修复（v0.9.39 启用 Compose Compiler metrics/stability reports 到 app/build/reports/compose）

## [R1A-05] 设计系统采用度只有手工近似快照，缺少可复算的自动化指标与基线
- 优先级：P2
- 类别：设计系统采用度 / 度量
- 证据：主清单 07 域头部（第 4029-4034 行）标明「基础采用度快照（近似值，不含 `ui/theme/` 与测试文件）」，硬编码颜色 80 处、约 240 行 `.dp`、10 处圆角等全部为手工统计，无脚本、无 baseline 文件；`scripts/` 仅 `design-token-audit.py`、`theme-audit.sh`、`release.sh`，其中 `design-token-audit.py` 只输出对比度矩阵、不统计 token 采用度；ENG-48 只建议扩展现有门禁规则，未定义采用度指标口径。
- 现状与影响：采用度数字会随代码漂移且不可复算，无法回答「从多少提到多少」；widget XML、通知/磁贴图标等非 Compose 表面不在快照范围；后续 ratchet 改造缺少统一的「改前/改后」刻度。
- 优化建议：新增只读 adoption 统计脚本（或并入统一门禁入口），按文件/目录输出：主题外 `Color.White/Black` 与裸 hex 数、含数字 `.dp` 行数、`RoundedCornerShape(` 数、内联 `FontWeight` 数、重复组件（AlertDialog/OutlinedTextField/IconButton 裸用）数、token 覆盖率百分比，输出 baseline JSON 并接入 CI 只允许下降。
- 技能依据：`design-system-adoption` Phase 2（measure adoption）与 Phase 5（ratchet with baseline/lint）。
- 复核修订（R3）：原 DSAD-17 已并入 ENG-48；行号引用改为 07 域头部。
- 状态：已修复（v0.9.9：新增 scripts/design-adoption-audit.py 与 docs/design-assets/design-adoption-baseline.json，接入 CI --check 棘轮）

## [R1A-06] 只读 UX 静态扫描脚本未入库、输出未归档、未接入 CI，后续无法复跑
- 优先级：P3
- 类别：审计基础设施 / 复现性
- 证据：05 域只记录一次性命令 `python3 ~/.claude/skills/mobile-app-ux-auditor/scripts/mobile_ux_static_scan.py /Users/liyifan/Projects/oneframe-player`（主清单第 2493 行，460 文件）；仓库 `scripts/` 无该脚本副本，也无扫描输出文件；`.github/workflows/android-ci.yml` 的 5 个 Gradle 步骤不含任何静态 UX 扫描；A11Y-66 与 06 域文末对扫描命中只做了人工口头复核。
- 现状与影响：扫描依赖个人机器上的技能目录，换环境即失效；结果不可审计、不可对比；扫描覆盖的 Android Compose 信号（Icon 描述、clickable role、TextField label/error、Inset handling 等）没有固定基线，后续新增回归无法自动发现。
- 优化建议：把扫描脚本（或等价精简规则）纳入仓库 `scripts/` 并在 CI 运行，输出 JSON/Markdown 归档为 artifact；对确认误报写入白名单/ignore 规则并注明原因；将「新增命中不得增加」设为 ratchet 门槛，与现有 `AccessibilityGateTest` 互补。
- 技能依据：`mobile-app-ux-auditor`（只读静态扫描脚本）；`testing-setup`（CI 门禁落地）；项目 `shackles_constitution`（可机械判定约束下沉为门禁）。
- 复核修订（R3）：原「主清单第2493行」改为「05 域头部扫描命令」。


## 来源：第 1 轮-B UX/功能/文案
- 状态：已修复（v0.9.39 收口：scripts/ux-static-audit.py 入库并归档 docs/backlog/audits/ux-static-audit-report.md/.json，支持 --check 棘轮预算；CI 接入由后续工作流变更完成）

## [R1B-01] 网络媒体直链的「分享文件」「用其他应用打开」把 HTTPS 链接当本地文件流处理
- 优先级：P2
- 类别：分享 / 外部动作 / 网络媒体
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:224-239,553-555`（分享/外部打开回调无条件传给所有条目）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:135-149`（网络直链构造为 `uri = https://…` 的临时 `MediaItemEntity`）；`app/src/main/java/com/liyifan/oneframe/ui/player/QueueMediaInfoSection.kt:113-118`、`PlayerSettingsSheet.kt:222-235`（操作区始终显示「分享文件」「用其他应用打开」）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenMediaCallbacks.kt:105-133`；`app/src/main/java/com/liyifan/oneframe/domain/MediaFileSharePolicy.kt:22-29`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerMediaFileActions.kt:31-84`
- 现状与影响：网络媒体条目没有本地文件，但「分享文件」仍以 `ACTION_SEND` 把 `EXTRA_STREAM=https://…`、`type=video/*`（`contentResolver.getType` 对 https 返回 null 后回退与媒体类型对应通配 MIME）发出并附加无意义的读权限标志；接收方按文件流读取时失败或显示坏附件。「用其他应用打开」以 `ACTION_VIEW` + `setDataAndType(https, video/*)` 发出，容易落到浏览器/错误播放器或无接收方。用户看到的是「分享文件」「用其他应用打开」，实际两者都不是文件操作。
- 优化建议：按 `item.uri` 的 scheme 分支：`http/https` 条目隐藏「分享文件」「用其他应用打开」，替换为「分享链接」（`ACTION_SEND text/plain` 发送 URL，可加「复制链接」）与浏览器打开（`ACTION_VIEW` 仅设 data，不强制媒体 MIME）；仅 `content/file` 条目保留文件分享与外部打开。补单元测试覆盖网络/外部/本地三类条目。
- 技能依据：mobile-app-ux-auditor（平台惯例、失败的明确恢复）；unhappy-paths（动作失败/空选择器）；ux-review（按钮写明实际动作）；ux-writing（Buttons name the action）。
- 状态：已修复（v0.9.9：网络 http/https 直链改为分享链接/浏览器打开，本地文件保留分享与外部打开）

## [R1B-02] 更新等待 Wi-Fi 时「使用移动网络下载」被做成主按钮，等待选项呈禁用次按钮
- 优先级：P2
- 类别：自动更新 / 行动层级 / 流量成本
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:410-425`（禁用态 `AppSecondaryButton`「等待 Wi-Fi 自动下载…」+ 启用态 `AppPrimaryButton`「使用移动网络下载」）；`UpdatePrompt.kt:271-282`（全局提示条 `WAITING_WIFI` 唯一动作也是移动网络下载）；`app/src/main/res/values/strings_update.xml` `update_waiting_for_wifi` / `update_download_on_mobile`
- 现状与影响：等待 Wi-Fi 是零流量、用户原本已选择的默认行为，却显示为禁用按钮（看起来不可用）；唯一强调的主按钮是需要消耗移动数据的操作，且没有任何流量费用提示或二次确认。用限流套餐的用户容易误点产生费用，或误以为等待 Wi-Fi 已取消/被禁用。更新体积较大时成本更高。
- 优化建议：等待态改为非按钮的被动状态行（Wi-Fi 图标 + 「连接 Wi-Fi 后自动下载」）；「使用移动网络下载」降为描边/次按钮，点击前弹确认（说明将使用移动数据、预估大小与可能产生费用）；保留「继续等待」为默认且不暗示禁用。提示条同步改为状态文本 + 可选次操作。
- 技能依据：ux-writing（按钮写清后果、避免黑暗模式）；nudge（8 Order 权重与后果匹配；9 Affordance）；unhappy-paths（用户取消/成本路径）。
- 状态：已修复（v0.9.7：更新等待 Wi-Fi 改次按钮并加移动数据确认）

## [R1B-03] 全应用缺少帮助与功能说明入口，也缺少新手引导
- 优先级：P2
- 类别：可发现性 / 新手引导 / 帮助
- 证据：全仓检索 `strings*.xml` 与源码无 Help/Onboarding/Welcome/教程/使用说明 页面或入口（仅零散 `helper` 字段）；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:642-655`（`EmptyHome` 只有「导入文件夹」一个动作）；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:342-415`（设置概览 9 个分类无帮助）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:284-296` + `app/src/main/java/com/liyifan/oneframe/domain/AppSettings.kt:162`（A-B 循环默认关闭且播放器内完全隐藏、无入口提示）；`PlayerGestureSettingsSection.kt` 仅开关列表
- 现状与影响：首次启动直接落在空首页，只有导入按钮；手势、A-B 循环（默认关闭且藏在高级设置）、M3U 导入导出、外挂字幕/歌词、屏幕录制、网络媒体、快捷方式/小组件/磁贴等进阶能力没有任何集中说明或情境提示。用户只能靠逐页试探或读设置副标题发现，容易认为功能缺失或误用（如找不到 A-B、不知道长按桌面图标有快捷方式），新手流失与重复困惑高。
- 优化建议：新增「帮助与功能说明」入口（设置概览或关于与数据），按功能分区写 1–2 句可执行说明（含入口路径与前提）；在空首页、首次进入播放页设置/手势页提供非侵入式一次性提示（可关闭、不追踪）；A-B 关闭时在播放器设置内展示一行说明/跳转入口而非完全隐藏。为帮助页文案补中英资源与测试。
- 技能依据：mobile-app-ux-auditor（first launch、discoverability、screen flow map）；ux-writing（Instructions、Onboarding）；nudge（6 Clarity、16 Responsibility）。
- 状态：已修复（v0.9.8：新增帮助与功能说明设置页）

## [R1B-04] 下载完成即自动拉起系统安装器，打断非播放页上的当前操作
- 合并记录（R2）：已合并 R1B-04（R2E：下载完成自动拉起安装器同源）
- 优先级：P2
- 类别：自动更新 / 中断 / 状态
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:396-398`（下载成功立即 `postAutoRequestInstall`）；`UpdateManager.kt:652-666`（`maybeAutoRequestInstall` 只检查 `promptSuspended`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:88-91`（只有播放页调用 `setPlaybackScreenActive`）；`UpdateManager.kt:632-643`（`onHostResumed` 同样自动安装）；`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:91-174`（应用内「立即更新/稍后/忽略此版本」弹窗）
- 现状与影响：只要更新在前台下载完成（Wi-Fi 自动下载或点重试/移动网络），而用户当时位于首页、搜索、设置、导入、标签、备份、录制外的任何页面，系统安装器会立即覆盖当前界面；正在输入的对话框、备份确认、导入进度都可能被打断。`UpdatePromptHost` 的确认弹窗被安装器盖过，用户没有机会先看到「稍后/忽略」；这与 R1B-04 的「取消后冷启动循环」同源但影响所有前台页面。
- 优化建议：去掉前台自动 `startInstall()`；下载完成后只更新状态并展示应用内提示/提示条，由用户点击「立即更新」才启动安装器；如需自动安装体验，改成显式开关并在仅在空闲/非输入态触发。与 R1B-04 一起收敛为「仅用户主动触发」。
- 技能依据：unhappy-paths（中断与恢复成本）；mobile-app-ux-auditor（interruptions）；nudge（11 Efficiency、9 Affordance）。
- 复核补回（R2）：R1B-04 autoInstallAttemptedVersion 仅内存、取消安装后冷启动重弹与测试缺口。
- 状态：已修复（v0.9.6：下载完成不再自动拉起安装器）

## [R1B-05] 均衡器频段滑杆每次移动都全量保存设置并触发全应用设置流重组
- 合并记录（R2）：已合并 AND-66（R2E：均衡器每次拖动全量保存同源）
- 优先级：P2
- 类别：性能 / 均衡器 / 持久化
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/VolumeSheets.kt:321-324`（频段 Slider `onValueChange` 每次回调 `onBandChange(index, raw.roundToInt())`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerEqualizerActions.kt:108-128`（每次变化应用引擎后调用 `saveEqualizerState`）；`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:227-238,246-267`（`applyEqualizerBandValues` 每次重设全部频段并 `setEnabled`）；`app/src/main/java/com/liyifan/oneframe/data/AppSettingsRepository.kt:204-215,382-453`（`update` 重写全部 30+ 键并 `_settings.value = next`）；`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:311-315`（根级收集 `settings`）
- 现状与影响：一次拖动会产生数十次回调：每次主线程写全部 SharedPreferences 键（异步落盘但构造/提交与 StateFlow 发射同步）、发射全新 `AppSettings`、驱动 MainActivity/SettingsRoute/PlayerScreen 等所有收集者重组，并对 AudioEffect 重新写入 5 个频段。表现为滑杆拖动掉帧、音量/其他界面无谓重组与磁盘写放大；同时也是「单字段写全部键」问题最频繁的触发路径。
- 优化建议：拖动期间只更新本地草稿与引擎（按帧/节流应用，仅写变化频段），`onValueChangeFinished` 或短防抖后再持久化一次；`AppSettingsRepository` 提供单键/合并写入口或后台串行写；避免每个 tick 触发全应用设置流重组。
- 技能依据：jetpack-compose-performance（状态与 effects、避免过度失效）；mobile-app-ux-auditor（performance is UX）；shackles_constitution（可测量门禁）。
- 状态：已修复（v0.9.7：均衡器频段预览与松手提交分离减少全量写设置）

## [R1B-06] 快速设置磁贴播放/暂停共用同一图标与激活态，收起态无法分辨切换动作
- 优先级：P3
- 类别：快速设置磁贴 / 状态辨识
- 证据：`app/src/main/java/com/liyifan/oneframe/system/PlaybackTileService.kt:73-90`（`tile.icon` 始终 `R.drawable.ic_tile_playback`；`tile.state` 只由 `activeState` 决定）；`app/src/main/java/com/liyifan/oneframe/domain/TileStatePolicy.kt:12-20,37-40`（`PLAY` 与 `PAUSE` 的 `active` 同为 `true`）；仅 `tile.label`/`contentDescription` 文案不同
- 现状与影响：Android 快速设置磁贴在收起/紧凑布局下主要显示图标与激活着色，文字标签可能不显示。播放中与暂停中两种状态图标、着色完全相同，用户无法一眼判断点击会「暂停」还是「继续播放」，容易误触中断播放；读屏之外的用户只能靠记忆。
- 优化建议：为 `PLAY`/`PAUSE` 提供不同矢量图标（播放三角 / 暂停双竖线），按状态映射；播放中可保持 active，暂停时用非 active 或清晰状态；补充 `TileStatePolicy` 图标映射单测与无障碍描述。
- 技能依据：material-3 / android unslop（状态可见、图标传达动作）；mobile-app-ux-auditor（state clarity）；nudge（9 Affordance；15 Accessibility 不靠颜色单独表达）。
- 状态：已修复（v0.9.8：磁贴按播放/暂停/应用使用不同图标与激活态）

## [R1B-07] 手动音轨/字幕选择只保存在会话内存，重进媒体或切集即丢失
- 优先级：P3
- 类别：音轨与字幕 / 状态保持
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:93-99`（`PlayerItemState.manualTrackOverride` 仅 `mutableStateOf`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:544-552`（点选音频/字幕轨道仅置内存标记并写 player override）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:343,374-385`（切集重置 `manualTrackOverride` 并重套语言偏好）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:674-681`（`resetTrackSelection` 清空覆盖）；`data/` 与 `domain/` 无轨道偏好持久化存储
- 现状与影响：用户为某部影片手动选择了音轨或特定字幕轨（如中文特效字幕、导演评论音轨），退出播放页再进入同一媒体、或切到下一集再切回时会被重置为默认/首选语言；外挂字幕与外挂歌词有 URI 关联持久化，内嵌轨道却没有。用户每次都要重选，体验不一致。全局首选语言仅覆盖中/英/日（见 R1B-10），无法替代单条选择。
- 优化建议：为单条媒体持久化手动轨道选择（按 URI 存音轨/字幕稳定指纹，如语言+标签+track 序号，恢复时校验仍存在；移除媒体时清理，复用 SubtitleAssociationStore 模式）；或至少在返回播放页的会话内保留。补充恢复与失效回退测试。
- 技能依据：mobile-app-ux-auditor（saved preferences、resume）；unhappy-paths（back/refresh state）；ux-review（对象命名与一致行为）。
- 状态：已修复（v0.9.8：按媒体 URI 持久化并恢复音轨/字幕偏好）

## [R1B-08] 应用图标样式切换失败被静默吞掉，无错误提示或状态回滚
- 优先级：P3
- 类别：设置 / 系统集成 / 错误处理
- 证据：`app/src/main/java/com/liyifan/oneframe/system/AppIconManager.kt:26-51`（`runCatching { … }` 无返回值无日志）；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:129-131`（`LaunchedEffect(settings.appIconStyle)` 直接调用）；`SettingsComponents.kt:690-696`（点选即切换卡片选中视觉）；`AppSettingsRepository.setAppIconStyle` 立即写入设置
- 现状与影响：`PackageManager.setComponentEnabledSetting` 在部分 OEM/工作资料/桌面限制下可能抛异常或未生效；此时设置页已高亮新图标样式，桌面图标却不变，界面没有任何失败提示或回滚，副标题只提示「可能需要片刻刷新」，用户会反复等待/重试。切换本身还会让桌面图标短暂消失或重排，缺少确认说明。
- 优化建议：`AppIconManager.apply` 返回成功/失败结果（或异常类型）；失败时不提交设置或回退选中并弹 Snackbar「无法切换应用图标，请稍后重试/检查桌面权限」；可在应用后校验 alias 状态；补仪器化失败路径测试。
- 技能依据：unhappy-paths（silent failure、无恢复路径）；ux-writing（error says what happened + what to do）；kotlin-api-design（显式结果类型）。
- 状态：已修复（v0.9.9：图标样式切换失败回滚并 Snackbar 提示）

## [R1B-09] M3U 导入文件选择器允许任意文件，误选后只提示重试或无匹配
- 优先级：P3
- 类别：M3U / 文件选择 / 错误文案
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderPlaylistImporter.kt:33-39`（MIME 数组包含 `text/plain` 与 `*/*`）；`:182-190`（直接启动 OpenDocument）；`:206-221`（任意内容按 UTF-8 读取）；`:164-172`（失败统一映射 `folder_playlist_import_failed` 或 `no_match`）；`app/src/main/res/values/strings_folder.xml` `folder_playlist_import_failed`/`folder_playlist_import_no_match`
- 现状与影响：选择器展示所有文件；用户误选图片/视频/普通文本时，或得到「播放列表中没有找到当前文件夹内的媒体」（实际不是播放列表），或得到「读取播放列表失败，请重试」（同一文件重试不会成功）。界面从未说明导入只接受 `.m3u/.m3u8` 且仅匹配当前文件夹，错误信息没有指向真正原因与下一步。与 FT-99（字幕/歌词选择器）同类但属于独立 M3U 流程。
- 优化建议：读取后校验 `#EXTM3U` 头/文件扩展名，区分「不是有效的 M3U/M3U8 播放列表，请选择 .m3u 或 .m3u8 文件」与「播放列表可读但当前文件夹无匹配媒体」；在导入操作旁标注支持格式与匹配范围；MIME 过滤尽量收敛并用内容校验兜底。
- 技能依据：ux-writing（Error pattern：what failed / why / what to do）；unhappy-paths（Validation error 具体、输入保留）；mobile-app-ux-auditor（clarity）。
- 状态：已修复（v0.9.7：M3U 导入校验文件头并区分无效与无匹配）

## [R1B-10] 首选音轨/字幕语言仅提供跟随默认/中/英/日，与轨道语言识别能力不一致
- 优先级：P3
- 类别：多语言 / 音轨字幕 / 设置
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/AppSettings.kt:154-155`（`PREFERRED_LANGUAGE_CODES = listOf("", "zh", "en", "ja")`）；`AppSettings.kt:322-325`（`parseLanguagePreference` 拒绝其他语言码回落空串）；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:763-784`（固定 `Row` 四等分芯片）；`app/src/main/res/values/strings_settings.xml:75-82`（仅中/英/日文案）；`app/src/main/java/com/liyifan/oneframe/domain/PlaybackTrackPolicy.kt:57-90`（已识别韩/法/德/西/葡/俄/意/阿/泰/越等语言名）；`SubtitleFilePolicy.kt` 语言标签含 `ko`
- 现状与影响：播放器能识别并显示韩语、法语等轨道，但设置页无法把首选音轨/字幕设为这些语言；即使外部写入也会被 `parseLanguagePreference` 清空。多语种媒体用户只能每次手动切换，且四个等宽芯片在窄屏/英文长词（Follow Default/Japanese）下容易挤压。设置来源与轨道能力来源脱节。
- 优化建议：由统一的常见语言表驱动偏好选项（先覆盖 TrackPolicy 已识别的常用语言，按需排序/折叠），用 `FlowRow` 或可滚动单选组承载；同步更新 `SettingsCodec` 白名单、中英文案与测试；或至少明确说明仅支持中/英/日。
- 技能依据：mobile-app-ux-auditor（localization/global readiness）；ux-writing（terminology consistency）；unhappy-paths（translations 30–40% longer）。
- 状态：已修复（v0.9.41 首选音轨/字幕语言扩充至中英日韩法德西俄葡意）

## [R1B-11] 分享/外部打开未过滤通用 MIME `application/octet-stream`，通配回退不生效
- 优先级：P3
- 类别：分享 / MIME / 边界状态
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/MediaFileSharePolicy.kt:22-29`（只要 `detectedMime` 非空就原样返回）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenMediaCallbacks.kt:150-153`；对比 `app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:478,516-525`（接收外部媒体时专门忽略 `application/octet-stream` 与 `*/*`）
- 现状与影响：部分文件提供方/下载器把音视频报告为 `application/octet-stream` 或 `*/*`；分享与外部打开会把它原样作为 MIME 发给 `ACTION_SEND`/`ACTION_VIEW`，系统匹配不到合适应用或只显示泛用应用，用户看到空选择器/「没有应用可打开」。同一项目在接收侧已处理通用 MIME，发出侧未处理，行为不一致。
- 优化建议：`resolveMimeType` 将空白、`*/*`、`application/octet-stream` 视为未识别并回退 `video/*` / `audio/*`；补通用 MIME 单元测试。
- 技能依据：mobile-app-ux-auditor（platform integration）；unhappy-paths（边界输入）。
- 状态：已修复（v0.9.8：分享 MIME 通用类型回退媒体通配 MIME）

## [R1B-12] About 页 GitHub 链接与按钮打开失败完全静默
- 合并记录（R2）：已合并 R1C-08（R2E：About safeUriHandler.openUri 静默失败同源）
- 优先级：P3
- 类别：关于 / 外部链接 / 错误反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:91-103`（`safeUriHandler.openUri` 内 `runCatching { … }` 成功失败都无反馈）；`AboutScreen.kt:211-237`（可选中链接 `LinkAnnotation.Url` 与「在浏览器中打开 GitHub 仓库」按钮共用该 handler）
- 现状与影响：设备无浏览器/无可用 Activity、Intent 被系统或工作资料拦截时，点击链接或按钮毫无反应；用户无法区分是未点中还是失败，也没有替代路径提示（虽然地址可选但需手动长按复制）。
- 优化建议：打开失败时用 Snackbar/Toast 提示「无法打开浏览器」并提供「复制仓库地址」动作（剪贴板）；成功前不做无效静默；保持现有可选中文本。
- 技能依据：unhappy-paths（silent failure / dead end）；ux-writing（Error messages）。
- 状态：已修复（v0.9.8：关于页打开 GitHub 失败提供 Snackbar 与复制）

## [R1B-13] A-B 循环在 B 点早于 A 点时仍提示「距 A 点至少 1 秒」，未说明 B 必须晚于 A
- 优先级：P3
- 类别：A-B 循环 / 校验文案
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/AbRepeatPolicy.kt:52-64`（`if (positionMs - a < MIN_GAP_MS) return AbRepeatError.TOO_CLOSE_TO_A`）；`app/src/main/res/values/strings_player.xml:146`（`player_ab_error_too_close_to_a` = 「B 点需距 A 点至少 1 秒」）；`QueueAbRepeatSection.kt:128-135`（展示该错误）
- 现状与影响：若用户在 A 点之前的位置设 B 点，`positionMs - a` 为负也会落入 `TOO_CLOSE_TO_A`；此时 B 点与 A 点的实际距离可能远大于 1 秒，「需距 A 点至少 1 秒」既不符合事实也不指出应往哪个方向移动，用户容易困惑为何仍失败。
- 优化建议：拆分 `B_BEFORE_A` 与 `B_TOO_CLOSE` 两类校验，文案改为「B 点需晚于 A 点至少 1 秒」（或分别「B 点必须在 A 点之后」/「B 点距 A 点太近，请向后移动至少 1 秒」）；补边界单测（B<A、B==A、0<B-A<1s）。
- 技能依据：ux-writing（Error specific & actionable）；unhappy-paths（Validation error）。
- 状态：已修复（v0.9.7：A-B 循环提示明确 B 必须晚于 A）

## [R1B-14] 设置备份导入文件选择器 MIME 过滤与媒体库备份不一致，部分 `.json` 可能不可选
- 优先级：P3
- 类别：备份恢复 / 文件选择
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:251-263`（设置导入用 `arrayOf("application/json", "text/plain")`，媒体库导入用 `arrayOf("*/*")`）；导出使用 `CreateDocument("application/json")` 并建议文件名 `oneframe-settings.json`
- 现状与影响：本应用导出的设置备份是 `.json`；部分 OEM 文件管理器或第三方文档提供方把 `.json` 标为 `application/octet-stream` 时不满足过滤条件，用户在导入界面看不到自己刚导出的文件，误以为备份丢失。媒体库备份却用 `*/*` 可选，两种导入行为不一致；且选错文件时没有格式说明。
- 优化建议：设置备份导入改为 `*/*`（或至少包含 `application/json`、`text/json`、`text/plain`、`application/octet-stream`）后在解码层校验内容；选中非 JSON 时给出明确「请选择设置备份 JSON 文件」提示；两处导入保持同一策略。
- 技能依据：unhappy-paths（Limits / platform file pickers）；ux-review（consistency）；mobile-app-ux-auditor（recover from mistakes）。


## 来源：第 1 轮-C 代码/平台/工程
- 状态：已修复（v0.9.7：设置备份导入 MIME 过滤与媒体库备份一致）

## [R1C-01] ThumbnailStore.inFlight 按 URI 无限增长且从不清理
- 优先级：P2
- 类别：内存 / 并发
- 证据：`app/src/main/java/com/liyifan/oneframe/data/ThumbnailStore.kt:44-45`（`private val inFlight = mutableMapOf<String, Mutex>()`）、`:62-63`（`inFlight.getOrPut(uri) { Mutex() }`，全文件无任何 `inFlight.remove/clear` 调用）
- 现状与影响：每个加载过的唯一缩略图 URI 都会在进程生命周期内永久保留一个 key 字符串 + `Mutex` 对象；`load()` 完成、失败或协程取消后均不移除。媒体库较大且用户持续浏览首页/目录/搜索时，map 随唯一 URI 数单调增长，属于与磁盘缓存无关的内存对象泄漏；与 ENG-22（磁盘无上限）、AND-64（位图 LRU）是不同问题。
- 优化建议：在 `keyMutex.withLock` 的 `finally` 中按引用计数清理条目，或改用固定分段锁（按 `uri.hashCode()` 映射到 N 个 Mutex）消除 map；补并发/取消单测验证加载结束后 `inFlight` 为空。
- 技能依据：chrisbanes `kotlin-concurrency-and-flow`（结构化并发、取消与共享状态）；`jetpack-compose-performance` Memory/allocation。
- 状态：已修复（v0.9.6：ThumbnailStore inFlight 改固定分段互斥条带）

## [R1C-02] Manifest queries 只声明 video/* 与 audio/*，Android 11+「用其他应用打开」mkv/m3u8 会误报无应用
- 优先级：P2
- 类别：Android 平台 / 包可见性
- 证据：`app/src/main/AndroidManifest.xml:11-28`（`<queries>` 中 VIEW/SEND 仅声明 `video/*`、`audio/*`）；`AndroidManifest.xml:86-90,107-111`（本应用入口明确支持 `application/x-matroska`、`application/x-mpegurl`、`application/vnd.apple.mpegurl`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerMediaFileActions.kt:69-70`（`viewIntent.resolveActivity(context.packageManager) == null` → 返回 `NO_HANDLER`）
- 现状与影响：Android 11+ 包可见性过滤下，带 `application/x-matroska`、`application/x-mpegurl`、`application/vnd.apple.mpegurl`（以及 `application/octet-stream` 等探测值）的 ACTION_VIEW 对 `resolveActivity` 不可见，即使设备已安装 VLC/MPV 也会提示「无可用处理应用」；这是全设备范围的误判，不同于 TV-36 的 TV 死按钮。
- 优化建议：在 `<queries>` 为 VIEW 补充这三个 MIME（并与外部打开入口的 MIME 列表保持单一来源）；或删除 `resolveActivity` 预检，直接 `Intent.createChooser` 并捕获 `ActivityNotFoundException`；增加 manifest queries 与入口 MIME 一致性的单测/脚本门禁。
- 技能依据：Android 11 包可见性（PackageManager `<queries>`）；官方 `adaptive` 能力探测；`compose-expert` platform integration。
- 状态：已修复（v0.9.9：Manifest queries 补 mkv/m3u8 等 MIME 并加一致性测试）

## [R1C-03] 每次回到前台触发两次 onHostResumed，授权返回可能连拉两次安装器
- 优先级：P2
- 类别：生命周期 / 重复副作用
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:191-196`（`onResume` 直接调用 `updateManager.onHostResumed()`）；`MainActivity.kt:347`（组合内 `UpdateLifecycleEffect(container.updateManager)`）+ `app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:83-88`（`LifecycleResumeEffect` 再次调用 `onHostResumed()`）；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:610-645`（`onHostResumed` 每次执行 `canRequestPackageInstalls()` binder IPC；`pendingInstallAfterPermission && canInstall` 分支 `launchInstaller` 后 return，但未写 `autoInstallAttemptedVersion`）
- 现状与影响：同一对象每 RESUME 收到两次调用。常规路径重复执行权限 binder IPC、APK 文件检查与节流检查；从「安装未知应用」设置页返回时，第一次调用在 pending 分支启动安装器并清除 pending，第二次调用立即落入自动安装分支 `maybeAutoRequestInstall → startInstall → launchInstaller`（手动安装路径未设置 `autoInstallAttemptedVersion`），可能连续拉起两次系统安装器。
- 优化建议：只保留 `UpdateLifecycleEffect` 一处入口，删除 `MainActivity.onResume` 中的直接调用；`onHostResumed` 内加同帧/短时重入保护；补「授权返回只启动一次安装器」单测。
- 技能依据：chrisbanes `compose-state-and-effects`（副作用唯一归属与生命周期）；`kotlin-concurrency-and-flow`。
- 状态：已修复（v0.9.6：移除 onResume 重复 onHostResumed 调用）

## [R1C-04] UpdateManager.checkJob 在连通性回调线程与主线程间无同步读写
- 优先级：P2
- 类别：并发 / 竞态
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:50`（普通 `private var checkJob: Job? = null`）、`:56-66`（`registerDefaultNetworkCallback` 回调运行在 ConnectivityThread）、`:72-93`（`onNetworkEnvironmentChanged` 内部 `checkJob?.cancel(); checkJob = scope.launch { ... }`）、`:172-183,209-229`（主线程 `setOfflineMode` / `checkOnForeground` / `manualCheck` 同样 cancel+assign）
- 现状与影响：`checkJob` 是非原子、无可见性保证的可变字段，被主线程与网络回调线程并发改写。两条路径交错时可丢失对最新 Job 的引用：开启仅离线模式时取消不到刚由网络回调发起的检查，或残留孤儿检查任务；`mutex` 只串行化 `checkInternal` 执行体，不能保护字段本身。
- 优化建议：把 `checkJob` 的读改写收口到单一串行上下文（`Dispatchers.Main.immediate` / `mainHandler` 或单消费者 Channel/actor），或使用 `AtomicReference<Job?>` + `getAndSet(null)?.cancel()`；补网络回调与手动检查并发触发的单测。
- 技能依据：chrisbanes `kotlin-concurrency-and-flow`（共享可变状态收口、取消语义）；官方 `anr-audit-and-fix`。
- 状态：已修复（v0.9.6：UpdateManager checkJob 改原子引用消除竞态）

## [R1C-05] 导入页每次勾选都在主线程规范化并编码全部已选路径后写入 SharedPreferences
- 优先级：P3
- 类别：性能 / 主线程 IO
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportViewModel.kt:153-168`（`toggleSelection` 末尾同步 `persistBrowseState()`，`enterDirectory`/`navigateUp`/`clearSearch` 等同样调用）、`:202-211`（同步 `MediaFolderTree.normalizeSelection` 后调用 `browseStateStore.save`）、`:72-73`（构造器同步 `browseStateStore.load()`）、`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportBrowseStateStore.kt:25-31`（`ImportBrowseStateCodec.encode` + `edit().apply()` 在调用线程执行）
- 现状与影响：codec 允许最多 500 条路径、单条 4096 字符、编码上限 64KB；每次点击复选框或切换目录都在主线程做 O(选中数 × 路径长度) 的归一化、转义与整串拼接，再触发 SharedPreferences 写入。全选大量文件夹时连续点按有掉帧风险。CP-96 只覆盖首次组合读取，不覆盖每次交互的同步编码写入。
- 优化建议：改为 `snapshotFlow` + `debounce` + `conflate` 在 IO 协程中落盘，或仅在离开页面/开始导入时保存；构造器 `load()` 移到 IO 并在恢复完成前保持初始状态。
- 技能依据：chrisbanes `kotlin-concurrency-and-flow`（阻塞工作 dispatcher、flow 操作符）；官方 `jetpack-compose-performance`。
- 状态：已修复（v0.9.7：导入浏览状态读写移至 IO 线程合并落盘）

## [R1C-06] CI 第三方 GitHub Actions 仅引用可变 tag，未固定 commit SHA
- 优先级：P3
- 类别：工程 / 供应链安全
- 证据：`.github/workflows/android-ci.yml:26,29,35,40,59,67`（`actions/checkout@v4`、`actions/setup-java@v4`、`android-actions/setup-android@v3`、`gradle/actions/setup-gradle@v4`、`actions/upload-artifact@v4`）、`:21`（`runs-on: ubuntu-latest`）
- 现状与影响：上游可重新指向 tag，工作流在具备仓库读 token 与构建环境的 runner 上执行这些 action；`ubuntu-latest` 与默认 build-tools 的滚动也会引入未锁定变化。与 ENG-34（Gradle Wrapper 校验和）同属可重复构建/供应链缺口。
- 优化建议：将全部 `uses` 固定为完整 40 位 commit SHA 并保留版本注释，启用 Dependabot 的 `github-actions` 生态自动升级；runner 镜像固定到版本化标签。
- 技能依据：供应链安全基线；官方 `testing-setup` CI 配置建议。
- 复核修订（R3）：.github/dependabot.yml（原引行号越界，已按当前源码移除行号） 已配置 github-actions 每周更新；本条保留固定 40 位 SHA + 版本注释 + 版本化 runner，由 Dependabot 提 SHA 升级 PR。
- 状态：已修复（2026-12-18：android-ci.yml 全部第三方 Action 固定 40 位 commit SHA 并保留版本注释，runs-on 固定 ubuntu-24.04；Dependabot github-actions 每周升级）

## [R1C-07] media_items 缺少 lastPlayedAt/isFavorite/isHidden 索引，历史/收藏/隐藏查询全表扫描
- 优先级：P3
- 类别：数据层 / 性能
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaItemEntity.kt:27-30`（仅 `uri` 唯一索引与 `(folderId, parentPath)` 索引）；`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:25-32`（`WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC, id DESC`、`WHERE isFavorite = 1 AND isHidden = 0`、`WHERE isHidden = 1`）；`app/schemas/com.liyifan.oneframe.data.MediaLibraryDatabase/5.json` 无对应索引
- 现状与影响：条目达到数万级后，播放进度每次写库都会使 `observeHistory` / `observeFavorites` / `observeHidden` 三个 Flow 重新执行无索引过滤与临时排序，叠加首页/历史的整表流重组放大 IO 与主线程压力。
- 优化建议：新增迁移 5→6 建立 `lastPlayedAt`、`isHidden`、`(isFavorite, isHidden)` 索引；用 Room schema 与 `EXPLAIN QUERY PLAN` 断言走索引，并同步更新迁移测试。
- 技能依据：Room 查询计划与迁移实践；官方 `testing-setup`。
- 复核修订（R3）：补 (addedAt, id) 与 (folderId, relativePath) 索引建议，并在 EXPLAIN QUERY PLAN 断言覆盖 observeAll/Favorites/Hidden/searchByPattern/ByFolder。
- 状态：已修复（v0.9.35 Room v6 三索引迁移与 schema 6.json）

## [R1C-09] 仪器测试未启用 AndroidX Test Orchestrator，用例间共享进程状态
- 优先级：P3
- 类别：测试基础设施
- 证据：`app/build.gradle.kts:28`（仅声明 `AndroidJUnitRunner`）、`:101-105`（androidTest 依赖无 `androidx.test:orchestrator` / 显式 `runner`、`rules`）；`app/src/androidTest/java/com/liyifan/oneframe/system/AppIconManagerInstrumentedTest.kt`（会修改 activity-alias 组件状态）、`ui/theme/ThemeAuditScreenshotTest.kt` 与 `ui/settings/SettingsScreenTest.kt`（共享应用 SharedPreferences / Room / 播放器单例）
- 现状与影响：全部仪器测试在同一进程顺序执行，前一个用例遗留的组件启用状态、设置、数据库与播放器状态会污染后续用例；开启 Gradle Managed Devices 并行后更易出现顺序依赖与偶发失败。
- 优化建议：加入 `androidTestUtil("androidx.test:orchestrator")` 并配置 `testOptions { execution = ANDROIDX_TEST_ORCHESTRATOR }`（GMD 场景同样开启），每个用例独立进程与清数据；对修改全局状态的用例显式恢复现场。
- 技能依据：官方 `testing-setup`（测试隔离与 runner 配置）。


## 来源：第 1 轮-D 运行时
- 状态：已修复（v0.9.39 启用 AndroidX Test Orchestrator clearPackageData 与 CI 说明）

## [R1D-01] 搜索框聚焦时按硬件键盘 Enter 直接退出搜索返回首页
- 优先级：P2
- 类别：输入 / 返回栈 / 硬件键盘
- 证据：`build/checklist-review/runtime/R1D-search-enter-xyz.png`（输入 `xyz` 后 `adb shell input keyevent 66`，界面变为 Media Library 首页，顶栏 Search Media 获得焦点）、`R1D-search-gboard-enter.png`（Gboard 显示时输入 `movie` 后同样按 Enter 退出搜索）、`R1D-search-after-enter-reopen.png`（重新打开搜索页后输入框清空、最近搜索新增 `abc`/`xyz`/`qwe`）、`R1D-search-gboard-typed.png`（对照：点击 Gboard 搜索键会收起键盘并停留在搜索页）；`adb shell input keyevent 66` 在 Gboard 与 TestInputMethodService 两种 IME 下均复现；`SearchScreen.kt:475-483` 的 `KeyboardActions(onSearch)` 调用 `submitQuery()`、`focusManager.clearFocus()`、`keyboardController?.hide()`。
- 现状与影响：软键盘 IME 搜索动作正常（停留搜索页并收起键盘），但硬件键盘 / 外接键盘按 Enter（KEYCODE_ENTER=66）会先执行搜索动作、紧接着触发返回导航回到首页；搜索词虽写入最近搜索，用户却丢失当前结果与筛选上下文。外接键盘、键盘无障碍用户按回车确认搜索时被强制退出页面。已 grep 主清单：`TV-04` 仅覆盖软键盘自动弹出与 Back/Escape 拦截，无条目覆盖硬件 Enter 退出页面。
- 优化建议：排查 `onSearch` 中 `clearFocus()`/`hide()` 与 Android 预测式返回、焦点链的交互，确保硬件 Enter 在输入框内被消费且不冒泡为返回；为搜索框补硬件键盘 Enter 回归测试（聚焦输入框 → 注入 KEYCODE_ENTER → 断言仍在 Search 且键盘收起）。
- 技能依据：`android-emulator` / `dogfood`（输入与返回栈实测）；参考 `TV-04` 键盘事件消费原则。


## 来源：第 1 轮-F 设计/无障碍
- 状态：已修复（v0.9.8：搜索框硬件 Enter 不再退出搜索）

## [R1F-01] 字幕文字颜色与背景预设组合在亮画面上跌破对比度，且缺少门禁
- 优先级：P1
- 类别：对比度 / 字幕可访问性
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/SubtitleStylePolicy.kt:50-73`（SubtitleTextColor：WHITE #FFFFFFFF / YELLOW #FFFFEB3B / CYAN #FF80DEEA / GREEN #FFA5D6A7；SubtitleBackground：NONE/OUTLINE 透明、SEMI 0x99000000、SOLID 0xFF000000）、`:101-124`（captionStyle 直接组合任意颜色与背景）、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:252-278`（写入 SubtitleView）、`app/src/main/java/com/liyifan/oneframe/ui/settings/SubtitleColorSection.kt:51-64`
- 现状与影响：设置页允许 4 种文字色 × 4 种背景自由组合，无任何对比度约束或提示。按 sRGB alpha 合成计算：默认 SEMI 背景叠纯白视频帧为 #666666，WHITE 5.74:1、YELLOW 4.70:1 通过，但 CYAN 仅 3.71:1、GREEN 仅 3.49:1（均 <4.5:1）；NONE/OUTLINE 无实底，四色叠白帧分别为 1.00 / 1.22 / 1.55 / 1.64:1，叠中灰 #808080 帧时白色也仅 3.95:1（OUTLINE 只有黑色描边，文字填充本身仍无对比保证）；只有 SOLID 黑底全组合通过（12.78–21:1）。此外 CYAN (#80DEEA) 命中设计规范 frontmatter `forbidden_hues: [blue, sky, cyan, teal]`。亮色影视内容下用户选青色/绿色或「无背景」时字幕几乎不可读，`PaletteContrastTest` 也未覆盖字幕组合。
- 优化建议：默认 SEMI 底色加深到 ≥70% 黑，或对非 SOLID 背景限制/自动切换文字色；把 CYAN/GREEN 换成暖色或纯白高对比色；设置页对低对比组合标注风险或禁用；在 `PaletteContrastTest` 增加「4 色 × 4 背景 × 白/中灰/黑帧合成」断言（文本 ≥4.5:1，大字号 ≥3:1）。
- 技能依据：accessibility-audit Pass 1 Contrast and color（含背景合成）；WCAG 2.2 1.4.3；material-3 references/color-system.md（intended pairs）；docs/design-system.md frontmatter forbidden_hues。
- 验收：对应优化建议中的可机检条件通过并记录验证证据。
- 证据等级：静态扫描
- 状态：已修复（v0.9.2）


## [R1F-02] 播放器横向滑动 seek 与双击快进/快退方向未随 RTL 镜像
- 优先级：P2
- 类别：RTL / 播放器手势
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerGestures.kt:127`、`:139`（`onHorizontalDrag(totalDx / width)` 直接传递，未读 `LocalLayoutDirection`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:77-90`（双击按 `position.x` 判定，右半屏=FORWARD）、`:144-163`（`seekTargetMs(startPositionMs, durationMs, dxFraction)` 正值即向后快进）；`app/src/main/java/com/liyifan/oneframe/domain/PlayerControlMath.kt:35-42`（`positionX < width*0.25` 固定判 REWIND / `> width*0.75` 判 FORWARD）；对照 `app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:171-176`、`:233-246`（进度条与键盘左右键已按 `isRtl` 镜像并含 `PlayerSeekBarRtlTest`）
- 现状与影响：RTL 语言下进度条从右向左填充、D-pad 左/右键已镜像，但手指右滑仍然快进、双击屏幕左半仍然快退；同一屏内控件方向与手势方向相反，RTL 用户形成错误肌肉记忆，HUD 的前进/后退图标方向也随之固定。现有 `A11Y-55/56` 只覆盖图标与页面转场，未覆盖播放器手势。
- 优化建议：将 `LocalLayoutDirection` 传入 `PlayerGestureLayer`/`PlayerGestureHost`；RTL 下对 `dxFraction` 取反、交换双击左/右半区语义（或明确产品决定并写入文档）；补充手势方向 RTL 单测/仪器测试，与 `PlayerSeekBarRtlTest` 对齐。
- 技能依据：WCAG 2.2 1.3.4 Orientation；mobile-app-ux-auditor RTL 适配；impeccable reference/android.md 平台一致性。
- 复核修订（R3）：纵向手势左右半屏亮度/音量判定（PlayerGestures.kt:133-136、PlayerGestureHost.kt:224-236）同样未随 RTL 镜像，需纳入修复或明确产品决定。
- 状态：已修复（v0.9.6：播放器手势双击/横滑/纵向半屏按 RTL 镜像）

## [R1F-03] 搜索与异步加载状态缺少 liveRegion 播报（全局搜索/导入搜索/标签弹层）
- 优先级：P2
- 类别：动态播报 / 搜索与加载
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:233-280`（`SearchPhase.Loading/Results/Empty/Error` 切换均无 `liveRegion`）；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:69-90`（结果列表无数量/状态播报）；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportSearchResults.kt:79-100`（`SectionHeader(meta = matchedCount)` 无 `liveRegion`）；`app/src/main/java/com/liyifan/oneframe/ui/components/DelayedLoadingIndicator.kt:51-56`（只有 `contentDescription`，无 `liveRegion`）；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:242-253`（原始 `CircularProgressIndicator` 无名称/播报）；对照正面实现 `app/src/main/java/com/liyifan/oneframe/ui/folder/FolderSearchBar.kt:177`（目录搜索计数已加 polite liveRegion）
- 现状与影响：全局搜索在 200ms 防抖后从加载静默切换到结果/空结果/错误，TalkBack 焦点停在输入框，用户既听不到「正在加载」也听不到结果数或「无结果」；导入页搜索同样只更新可见计数而不播报；标签弹层首次加载只有一个无语义名称的转圈，读屏用户无法判断是否仍在加载。违反 WCAG 4.1.3 状态消息。
- 优化建议：为搜索阶段容器（结果计数、空态、错误）添加 `semantics { liveRegion = LiveRegionMode.Polite }` 或通过 `announce` 播报一次摘要（避免对每个列表项播报）；`DelayedLoadingIndicator` 增加 liveRegion，`FolderTagDialog` 复用该组件或补 `contentDescription`；补 Compose 语义测试断言状态文案进入访问树。
- 技能依据：accessibility-audit Pass 2「Dynamic updates are announced」；aldefy accessibility.md Live Regions；WCAG 2.2 4.1.3。
- 状态：已修复（v0.9.7：搜索/导入/标签/加载补 polite liveRegion）

## [R1F-04] MediaTagChips 标签芯片与「+」入口的可访问名称不表达编辑标签动作
- 优先级：P2
- 类别：可访问名称 / 角色
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaStatusIndicators.kt:129-151`（每个标签 `Surface.clickable(role = Role.Button, onClick = onEditTags)`，唯一文本是 `tag.name`，无 `onClickLabel`/`contentDescription`）、`:163-201`（标签非空时「+」入口的可见文本只有 `text = "+"`）；调用处 `app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:224-229`、`:393-397`
- 现状与影响：TalkBack 聚焦已有标签芯片时只读「{标签名}，按钮」，无法知道点击会打开标签编辑弹层；「+」芯片读作「加号，按钮」而非「添加标签」。空标签态因为有 `media_tags_add`（「添加标签」）文案尚可，但一旦已有标签就退化为无意义名称。`DS-08` 只处理热区，不应将其描述为「无名称符号」（实际名称为「+」，问题是无动作语义），`A11Y-66` 只处理嵌套点击。
- 优化建议：为可点标签芯片设置 `onClickLabel = 编辑标签：{标签名}`（或 `semantics { contentDescription = ... }`），「+」入口改 `contentDescription = 添加标签` 或直接并入标签芯片的单一「编辑标签」动作；补充 Compose 语义断言。
- 技能依据：accessibility-audit Pass 2「Accessible names / link text makes sense out of context」；aldefy accessibility.md contentDescription「Specific, not generic」；WCAG 2.2 2.4.4、4.1.2。
- 复核修订（R3）：本条与 DS-08 分工：DS-08 处理热区，本条处理可访问名称与动作语义。


## 来源：第 2 轮-A 闭环与工具
- 状态：已修复（v0.9.6：标签芯片与添加入口表达编辑/添加动作）

## [R2A-01] 主清单缺少修复批次与依赖/冲突顺序，656 条按域平铺无法直接排期
- 优先级：P2
- 类别：清单治理 / 执行结构
- 证据：主清单全文 `grep -c '批次\|依赖关系\|执行顺序'` = 0；12 个审计域 + 复核补充 + 附录直接拼接 656 条；`build/checklist-review/round1-E-dedupe-quality.md` 结构性建议 #3/#5 未被整合脚本采纳；实际存在互斥与先后依赖：`AND-01`/`PL-09`/`TV-33` 的 `configChanges` 移除 vs 补齐，`DS-01`/`DS-02`/`DS-15` 遮罩 token 与对比度修复顺序，`AND-47`/`AND-48` R8 与 Baseline Profile 需同批验证，`DS-06`/`DS-07`/`A11Y-21~26` 焦点环与输入框语义改完需重跑 `RT-01`/`RT-02` 运行时 audit。
- 现状与影响：按域派工会让同一根因被多处重复修改、互斥方案各自落地、先改实现再补门禁；656 条平铺也没有「先做什么、后做什么」的入口，排期完全依赖人工记忆。
- 优化建议：在附录后新增「修复批次与依赖关系」小节，按依赖而非按域串联：批次 1 阻断/数据/安全（P0 先复现再修）；批次 2 无障碍与触控基线（`DS-06`/`DS-07`/`DS-35`/`A11Y-02`/`DS-08`/`DS-13`、输入框语义 → 重跑 RT audit 回归）；批次 3 一致性重构（`DS-27`/`DS-26`/`DS-29`/`DS-30`、`ENG-01`/`ENG-02` 等）；批次 4 测试与 CI 门禁（`ENG-37/ENG-50`、`ENG-39`、`ENG-40`、`AND-71`、`AND-48`、`ENG-49`）。同时逐条标注互斥/前后依赖 ID。
- 技能依据：shackles_constitution（可执行门禁与执行顺序）；testing-setup（门禁落地顺序）；ux-review（流程成本）。
- 复核修订（R3）：复核修订（R3）：批次 4 引用为现存 ID：ENG-37/ENG-50（原 AND-69）、ENG-40（原 AND-75）、ENG-39（原 AND-76）、AND-71（原 ENG-38）、A11Y-21~26（原 DS-11）、AND-48（原 R1A-03）、ENG-49。
- 状态：已修复（v0.9.9：新增附录 C 修复批次与依赖关系，并标注互斥/依赖 ID）

## [R2A-02] 主清单缺少逐条验收标准与证据等级标签，条目无法被机器判定关闭
- 优先级：P2
- 类别：清单治理 / 验收门槛
- 证据：656 条字段仅含 `优先级 / 类别 / 证据 / 现状与影响 / 优化建议 / 技能依据`，全文 `grep -c '验收标准\|DoD\|证据等级'` = 0；`round1-E` 结构性建议 #4/#6 未落地；现有证据强度混排：`PL-01`/`AND-59`/`AND-60` 为静态推断，`RT-01`/`RT-02` 为 agent-device 运行时 audit，`AND-48` 明确尚无 Perfetto/内存实测，`PL-01` 改 P1 后也未标注「待复现」。
- 现状与影响：无法判断一条何时算完成，「改完即关」会让同类问题回归；静态推断与运行时实锤同列，派工时容易按错优先级；P0/P1 中未复现项缺少统一标签，复核无法追溯。
- 优化建议：在「条目格式」增加 `验收：` 与 `证据等级：静态扫描 / 运行时 audit / 实测 profile` 两个字段并回填 P0/P1 条目；验收写成可机检条件（如 48dp Compose 断言、对比度合成矩阵单测、焦点环门禁扫描、`connectedDebugAndroidTest` 结果链接、Perfetto/benchmark 基线）；明确「无验收标准不得关闭」；对 `PL-01`/`A11Y-25`/`AND-59`/`AND-60` 标「待复测」。
- 技能依据：testing-setup（测试与门禁策略）；shackles_constitution（机器可裁决的约束）；accessibility-audit。
- 复核修订（R3）：验收标准与证据等级字段要求保留。
- 状态：已修复（v0.9.9：条目格式增加验收与证据等级，回填 101 条 P0/P1 条目及待复测标记）

## [R2A-03] 主清单缺少目录/锚点导航与筛选说明，656 条 / 5909 行无法快速定位
- 优先级：P3
- 类别：文档可读性 / 导航
- 证据：主清单 5909 行、656 条、12 个审计域 + 复核补充 + 附录；头部仅有优先级定义 / 条目格式 / 汇总表 / 火力覆盖，全文无目录、无锚点索引、无按优先级跳转说明；跨域去重后新增 119 条合并记录与 182 个被合并 ID 只能全文检索。
- 现状与影响：后续 Agent 与协作者接续主题需要通读 5900 行才能建立全局索引；检索合并去向与复核来源成本高，长上下文易漏读。
- 优化建议：在头部「汇总」后增加按前缀/域的锚点目录（DS/CP/AND/TV/A11Y/UX/COPY/SLOP/DSAD/RT/PL/FT/ENG/R1*）与优先级快速入口；附录 A 合并索引拆为独立小节并可折叠；在条目格式中说明「合并记录」字段含义。
- 技能依据：GEB 宣言（L1/L2 导航性）；shackles_constitution（文档阅读信噪比）。
- 状态：已修复（2026-12-18：主清单头部新增按域/附录/NEW 锚点目录、优先级与状态 grep 筛选示例；条目格式说明合并记录；附录 A 合并索引独立小节）

## [R2A-04] 图标导出脚本 `docs/design-assets/build_icons.py` 不可直接运行且与导出文档脱节
- 优先级：P3
- 类别：设计资产 / 可复现性
- 证据：`docs/design-assets/build_icons.py:6-7,52-64` 固定写入 `icons/svg/` 与 `icons/exports/`，但两目录当前不存在且脚本无 `mkdir`；依赖本机 `~/.claude/skills/logo-generator/.venv/bin/python` 与 `scripts/svg_to_png.py`；只导出 512×512 PNG，而 `docs/design-assets/README.md:33-38` 声称导出 24/48/512/1024 PNG 并同步自适应图标；主清单正文 0 次引用 `build_icons`，`docs/design-assets/icons/` 只有 7 个 `*-export.svg`。
- 现状与影响：换机器或新 Agent 按 README 重导出图标会立刻 `FileNotFoundError`，且依赖个人技能目录；图标母版与导出链不可复现，后续改图标只能手改资源，无法验收一致性。
- 优化建议：脚本开头 `mkdir(parents=True, exist_ok=True)`；把转换逻辑改为仓库内依赖或明确记录外部前提与可重复命令；按 README 输出多尺寸/自适应，或把 README 改成实际流程；把该脚本纳入设计资产文档校验或导出冒烟测试，并在工具覆盖表标注审计状态。
- 技能依据：logo-generator（SVG→PNG 导出 CLI）；design-system-extract（设计资产规范）；GEB 宣言（文档与资产同构）。
- 状态：已修复（v0.9.9：build_icons.py 自动建目录、去除个人技能路径依赖、支持多尺寸导出与 --svg-only，README 导出流程同步）

## [R2A-05] 商店素材命名与 `docs/design-assets/asset-naming.md` 规范不一致
- 优先级：P3
- 类别：设计资产 / 商店素材
- 证据：`docs/design-assets/asset-naming.md（原引行号越界，已按当前源码移除行号）` 规范示例为 `feature-graphic-1024x500.png`、`theme-light-editorial.png`；实际 `docs/design-assets/store/` 仅有 `feature-graphic-ink.png`、`feature-graphic-warm.png`（实测均 1024×500）、`icon-512.png`、`phone-01-home.png`、`phone-02-settings.png`（1080×2400），无 `theme-light-editorial.png`，文件名未按规范写尺寸；`docs/design-assets/README.md` 仍称「正式商店素材待发布前生成」但 store 已存在 5 份素材；主清单正文 0 次引用 `asset-naming`/`brand-guidelines`。
- 现状与影响：发布前按规范找素材会找不到或误用非规范命名文件；商店素材与九套主题、手机/TV 尺寸口径无校验，后续替换易再次漂移。
- 优化建议：统一命名（重命名 `feature-graphic-1024x500[-ink|-warm].png` 或更新规范）；补齐尺寸/平台/主题清单并在 README 同步；把素材命名与尺寸校验纳入发布前检查（脚本或清单）。
- 技能依据：`docs/design-assets/asset-naming.md`；GEB 宣言（文档与资产同构）；`scripts/release.sh` 发布流程。


## 来源：第 2 轮-B UX 再检查
- 状态：已修复（2026-12-18：store 素材重命名含尺寸与变体后缀，asset-naming.md 与 README 同步实际清单，scripts/preflight.sh 与 release-checklist 校验命名与尺寸）

## [R2B-01] 设置备份导入选中文件即覆盖全部设置，无确认、摘要或撤销
- 优先级：P1
- 类别：备份与恢复 / 危险操作
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:97-135`（`importLauncher` 解码成功后第 117 行直接 `repository.applyBackup(decoded.settings)`，随后仅弹「设置已导入并生效」）；`app/src/main/java/com/liyifan/oneframe/data/AppSettingsRepository.kt:42-88`（`applyBackup` 整体覆盖主题、字体、手势、长按倍速、语言偏好、离线/无痕、自动画中画、字幕、均衡器、方向和图标样式等约 30 项）；`app/src/main/res/values/strings_settings.xml:196-207`；设置备份分支原为 UX-04，现独立为本条 R2B-01（不并入 UX-03 媒体库备份）
- 现状与影响：用户误选旧备份或非预期的设置 JSON 时，没有任何确认或预览，主题、字体大小（全局立即缩放）、手势开关、首选语言、离线模式、自动画中画、均衡器、播放器方向和应用桌面图标样式立刻被整体覆盖；应用图标与主题切换还可能带来桌面图标重排与整屏换肤。与「媒体库备份导入需确认（UX-03）」和「恢复默认设置有确认」的行为不一致；导入前也无法知道将影响哪些项。设置备份确认分支独立成条（原 UX-04）。
- 优化建议：设置备份解码成功后先展示确认摘要（如「将覆盖当前画面与播放设置，包括主题、字体、手势、语言、离线模式与图标样式，不可撤销」），确认后再 `applyBackup`；或写入前保存一份当前设置快照支持一次性撤销。与媒体库备份导入复用同一确认弹窗组件。
- 技能依据：unhappy-paths（Destructive action 确认与可逆性）；ux-writing（Cautious 语气与后果说明）；ux-review（一致行为）。
- 复核修订（R3）：设置备份分支独立成条，不再引用旧合并台账（原 UX-04 设置分支）。
- 验收：模拟器流程验收记录 + 相关单测通过。
- 证据等级：静态扫描
- 状态：已修复（v0.9.0）


## [R2B-02] 动态快捷方式只在 onResume 刷新，清空历史、标记看完或改名后仍显示旧条目
- 优先级：P3
- 类别：快捷方式 / 状态同步
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:191-196,199-223,225-228`（仅 `onResume` 调用 `refreshDynamicShortcuts()`，`onStop` 只刷新 Widget）；`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt:195-225,310`（标记看完、重置进度、清空历史只改库，不触发快捷方式刷新）；`app/src/main/java/com/liyifan/oneframe/ui/navigation/DynamicShortcutUpdater.kt:36-75`；`app/src/main/java/com/liyifan/oneframe/domain/DynamicShortcutPolicy.kt:66-79`
- 现状与影响：用户在应用内清空播放历史、把最近条目标记已看完或重置进度、修改媒体显示标题后直接按 Home（只触发 `onStop`），桌面长按菜单仍显示旧的「继续观看」标题与条目；旧条目点开会绕过已清空的历史直接进入播放器。Widget 会在 `onStop` 刷新而动态快捷方式不会，两者状态口径不一致，直到下次应用回到前台才更新。
- 优化建议：把播放历史关键写入（清空、重置进度、标记看完、隐藏/移除、改名、无痕播放开关）统一通过仓库 Flow 变化触发防抖刷新，或至少在 `MainActivity.onStop` 与首页/历史操作成功后调用同一刷新入口；补「清空历史后应移除全部动态快捷方式」单测/仪器测试。
- 技能依据：mobile-app-ux-auditor（系统表面状态一致）；unhappy-paths（Stale state）；ux-review（信息一致）。
- 状态：已修复（v0.9.8：监听历史流与 onStop 增量刷新动态快捷方式）

## [R2B-03] 网络媒体最近/收藏上限静默淘汰旧记录且界面未说明，收藏满 20 条后新播地址不进入列表
- 优先级：P3
- 类别：网络媒体 / 上限 / 状态反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaHistory.kt:25-26`（`MAX_RECENT = 10`、`MAX_ENTRIES = 20`）、`:119-180`（`updateRecent`/`toggleFavorite`/`prune`：收藏按时间取前 20，最近按剩余额度截断）；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:104-124,252`（点击播放仍会播放，但写入列表时静默裁剪）；`app/src/main/res/values/strings_home.xml:67,80`（只说明 HTTPS 与「播放过的网络地址会显示在这里」，未提上限）
- 现状与影响：收藏满 20 条时播放新地址，`prune` 计算的最近额度为 0，新地址播放后直接不进「最近与收藏」；收藏第 21 条时，最早的一条收藏会被静默移除。10 条最近上限也会在无提示下挤掉旧记录，用户会以为刚播放的链接「没记住」或收藏「莫名消失」。
- 优化建议：在弹窗帮助文案或列表标题显示「最近最多 10 条，收藏共 20 条」；达到收藏上限继续收藏时给出提示并阻止或让用户选择移除旧收藏；新地址因上限未保存时在播放前用 Snackbar/提示说明，或改为按用户操作显式淘汰。
- 技能依据：unhappy-paths（Limits 与 Partial success 告知）；ux-writing（结果透明）；mobile-app-ux-auditor（状态反馈）。
- 状态：已修复（v0.9.7：网络媒体上限说明与满额提示）

## [R2B-04] 失效媒体扫描排除隐藏媒体，设置文案却称检查全部媒体条目
- 优先级：P3
- 类别：设置 / 失效媒体 / 文案
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:96-101`（`findMissingMediaIds` 的条目来源为 `mediaItemDao.getAll().filterNot { it.isHidden }`）；`app/src/main/res/values/strings_settings.xml:157-158`（标题「清理失效媒体」、副标题「检查原始文件已被删除或移动的媒体条目」，未提排除隐藏项）；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsMissingMediaSection.kt:70-171`
- 现状与影响：被隐藏的媒体同样可能是原始文件已删除的失效条目，但扫描结果与「媒体文件均可访问」结论不包含它们；用户取消隐藏或恢复显示后才重新看到坏条目，且无法理解为何扫描报告「全部可访问」。文案与扫描范围不一致。
- 优化建议：将隐藏条目纳入扫描（清理时仍走确认弹窗并保留「不会删除原文件」说明），或至少在副标题/扫描结果中注明「不含隐藏媒体」并给出去隐藏管理入口。
- 技能依据：ux-writing（范围准确）；ux-review（承诺与行为一致）；unhappy-paths（边界状态）。
- 状态：已修复（v0.9.7：失效媒体扫描包含隐藏媒体与文案一致）

## [R2B-05] 媒体显示标题与文件夹显示名无法恢复默认名称，只能手工重输原文件名
- 优先级：P3
- 类别：重命名 / 默认值恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/MediaTitlePolicy.kt:42-46,61-68`（`validateTitle` 将空串判为 `EMPTY` 错误，而 `displayTitle` 本就支持空 title 回退 `fileName`）；`app/src/main/java/com/liyifan/oneframe/domain/FolderAliasPolicy.kt:41-45,58-65`（`validateAlias` 同样拒绝空串，而 `displayName` 支持空 storedName 回退路径末段）；`app/src/main/java/com/liyifan/oneframe/ui/folder/RenameMediaDialog.kt:58-82,91-150`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:161-166,187-260`；`app/src/main/res/values/strings_folder.xml:126-128`、`app/src/main/res/values/strings_home.xml:50-57`
- 现状与影响：用户改过显示标题或文件夹显示名后，弹窗只提供输入框与保存/取消；清空输入会提示「标题不能为空」/「显示名称不能为空」，没有「恢复默认（使用文件名/原文件夹名）」动作。想撤销改名只能凭记忆重新输入完整原名，长文件名或原文件夹路径难以记全，修改成为一个难以回退的动作。
- 优化建议：在编辑标题与重命名文件夹弹窗增加「恢复默认名称」文本按钮（或将输入框留空保存解释为恢复默认），调用层把空 title/alias 写入数据库（现有 `displayTitle`/`displayName` 回退逻辑已支持）；按钮旁显示将恢复到的原文件名/文件夹名。
- 技能依据：unhappy-paths（可逆性、用户可恢复）；ux-writing（按钮写明动作）；happy-path-audit（减少重复输入成本）。
- 状态：已修复（v0.9.33 复核：RenameMediaDialog.kt:108/173-178 与 HomeDialogs.kt:291-309 提供「恢复默认名称」按钮并回填原文件名/文件夹名）

## [R2B-06] 导入页永久拒绝后主按钮仍是「允许访问媒体」且点击无系统弹窗，状态不跨进程保存
- 优先级：P2
- 类别：导入 / 权限 / 死按钮
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:81-105`（`permanentlyDenied` 仅 `rememberSaveable`，只在下一次权限回调计算，`LifecycleResumeEffect` 只更新 `hasPermission`/`limitedAccess` 不重算）；`ImportScreen.kt:173-216`（第 197-200 行始终渲染主按钮「允许访问媒体」，`permanentlyDenied` 为真时只是在其下追加错误文案与次按钮「打开系统设置」）；`app/src/main/res/values/strings_import.xml:4-8`
- 现状与影响：权限被永久拒绝后，「允许访问媒体」仍保持主按钮样式；点击会再次调用系统权限请求，系统不再弹出对话框，界面无任何变化，成为死按钮。从系统设置返回但未授权时同样不重新评估状态；进程重启后 `permanentlyDenied` 复位为 `false`，页面先只显示这个无响应的主按钮，用户要再点一次失败才知道去系统设置。
- 优化建议：`permanentlyDenied` 为真时隐藏/降级「允许访问媒体」，把「打开系统设置」提升为主按钮，并在从系统设置返回后（`LifecycleResumeEffect`）重新检查 `shouldShowRequestPermissionRationale` 或持久化永久拒绝标记；若用户返回时仍未授权，显示明确「媒体权限仍未开启」提示。
- 技能依据：unhappy-paths（Permission denied 的恢复路径、死按钮）；ux-writing（按钮命名与失败反馈）；mobile-app-ux-auditor（权限流程）。
- 状态：已修复（v0.9.6：永久拒绝持久化且主按钮切为打开系统设置）

## [R2B-07] 音频播放页仍显示「录制屏幕」入口，录屏只采集麦克风与画面而不含内部音频
- 优先级：P3
- 类别：录屏 / 音频页 / 入口可见性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:549`（`onToggleScreenRecording = screenRecording.onToggleRecording` 不区分 `isVideo`，对照同段 `onCaptureFrame`/`onStepFrame` 均按 `isVideo` 置空）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:172-215`（工具区条件只要 `onToggleScreenRecording != null` 就显示录制芯片）；`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingService.kt:125-141,488-490`（音频来源仅为可选的 `RECORD_AUDIO` 麦克风，无内部播放音频采集）
- 现状与影响：音频播放页（无视频画面）的设置弹层仍提供「录制屏幕」。用户看到该入口会以为可以录制正在播放的音乐或音频页，实际录下的是静态封面页面加麦克风环境声（无麦克风权限时只有无声画面），既无法达成目的又可能意外启动隐私采集；与视频页「逐帧/截图」按 `isVideo` 隐藏的处理不一致。
- 优化建议：在 `PlayerScreen` 按 `isVideo` 决定是否传入 `onToggleScreenRecording`（音频页隐藏入口），或在音频页改名为「录制麦克风」并在开始前说明不含内部音频；后续若支持内部音频录制，再在音频页开放并写明录制来源。
- 技能依据：mobile-app-ux-auditor（功能可见性与能力匹配、隐私）；ux-writing（按钮与说明真实反映动作）；unhappy-paths（用户预期落空）。
- 状态：已修复（v0.9.7：音频播放页隐藏录屏入口）

## [R2B-08] 更新安装权限缺失时按钮仍叫「立即更新」且未授权返回后无反馈
- 优先级：P3
- 类别：自动更新 / 安装权限 / 文案与反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:119-166`（正文区分 `needsInstallPermission`，但确认按钮始终用 `R.string.update_now`「立即更新」，点击走 `startInstall` 打开系统权限设置）；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:584-607,610-629`（`!canRequestInstall()` 时打开 `ACTION_MANAGE_UNKNOWN_APP_SOURCES`；`onHostResumed` 仅同步 `needsInstallPermission` 布尔值，未授权返回不产生任何提示）；`app/src/main/res/values/strings_update.xml:4-8`
- 现状与影响：弹窗可见按钮写的是「立即更新」，实际动作是离开应用去系统设置页开启「允许来自此来源的应用」，按钮名称与动作不符；用户未开启权限直接返回应用时，弹窗文案与状态完全不变，没有任何「安装权限仍未开启」的反馈，容易以为授权已生效或按钮失效；只有读屏 `stateDescription` 说明了真实动作。
- 优化建议：`needsInstallPermission` 为真时按钮文字改为「去开启安装权限」，返回后若 `canRequestInstall()` 仍为 false 展示一行状态说明（并保留「稍后/忽略此版本」）；开启成功自动续装时保持现有流程。
- 技能依据：ux-writing（Buttons name the action、错误/状态反馈）；mobile-app-ux-auditor（权限引导）；nudge（9 Affordance）。


## 来源：第 2 轮-C 代码/设计再检查
- 状态：已修复（v0.9.7：缺安装权限按钮改去开启并返回后提示）

## [R2C-01] 搜索使用前导通配 `LIKE '%…%'` 全表扫描，多词最多 8 次串行扫表，缺少 FTS/索引
- 优先级：P2
- 类别：数据层 / 搜索性能
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:69-74`（`WHERE isHidden = 0 AND (title LIKE :pattern ESCAPE '\' OR fileName LIKE :pattern ESCAPE '\') ORDER BY addedAt DESC, id DESC`）；`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:143-157`（逐词元串行调用 `searchByPattern`，最多 `MAX_QUERY_TOKENS = 8` 次，每次返回整行实体再取 id 交集）；`app/src/main/java/com/liyifan/oneframe/data/MediaItemEntity.kt:27-30`（无标题/文件名索引，LIKE 前导 `%` 也无法走 B-tree 索引）
- 现状与影响：每次输入停顿（200ms 防抖）后，单关键词即全表扫描 + 排序；多词查询最多 8 次串行全表扫描，每次都把完整 `MediaItemEntity` 行读入内存再互相交集。条目达到数万级时搜索延迟随词数与库规模线性放大、耗电与 GC 压力显著，且排序 `addedAt DESC, id DESC` 无索引还要临时排序。FT-39 只覆盖输入长度，CP-62 只覆盖内存重算，均未覆盖 SQL 查询计划。
- 优化建议：引入 Room `@Fts4`/`@Fts5` 虚拟表（或等价倒排表）建立标题+文件名索引，搜索直接走 MATCH 并按 token 交集/排序；过渡方案至少让 DAO 只投影 `id`、用 `LIMIT` 与单次查询（OR/AND 组合 `INSTR(lower(...))`），并给 `(addedAt, id)` 建索引；用 1 万/5 万行数据做 `EXPLAIN QUERY PLAN` 与 Macrobenchmark/单元基准断言不走全表扫描。
- 技能依据：Room 查询与索引最佳实践；`android-profiler`（数据库/CPU 热点）；`jetpack-compose-performance`（搜索响应性能）；`testing-setup`（性能基准门禁）。
- 状态：部分修复（v0.9.42 撤回 FTS4，搜索恢复子串语义并合并为单次多词 LIKE 扫描；v0.9.65 searchIdsByPatterns 只投影 id 后分块批量取实体，并新增 (isHidden, addedAt, id) 复合索引覆盖可见搜索排序，数据库升至 v9；LIKE '%…%' 子串全表扫描仍保留，后续加速需评估 FTS5 trigram）

## [R2C-02] 每次 onResume 刷新动态快捷方式都读取并映射全量播放历史，且无 LIMIT/并发合并
- 优先级：P3
- 类别：数据层 / 性能
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:191-196,198-223`（`onResume` 每次都 `lifecycleScope.launch` 新协程，`repository.observeHistory().first().map { … }` 映射全部历史行）；`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:25-26`（`WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC, id DESC`，无 `LIMIT`）；`app/src/main/java/com/liyifan/oneframe/domain/DynamicShortcutPolicy.kt:40-77`（最终只保留前 3 条）
- 现状与影响：每次回到前台（含从设置/授权页/画中画返回、每次切换应用）都会把整张历史表的全部行反序列化为实体、再映射为 `DynamicShortcutEntry` 列表，最后只取 3 条；叠加 R1C-07 的无索引排序，在历史条目多时产生不必要的主线程后 IO 与分配；连续快速 onResume 还会并发启动多个相同查询（仅靠 `DynamicShortcutUpdater` 的 Mutex 串行写入，查询本身不合并）。
- 优化建议：DAO 增加 `getRecentHistory(limit)`（SQL `LIMIT :limit`，如 12–20 条足够覆盖过滤/去重）供快捷方式与 `AppNavHost.openContinueWatchingShortcut` 共用；在 `MainActivity` 保存单一刷新 Job（新 onResume 取消旧 Job）或合并请求；补大历史量下的查询测试。
- 技能依据：Room 查询裁剪；chrisbanes `kotlin-concurrency-and-flow`（结构化并发与合并）；`android-profiler`（启动/前台过渡开销）。
- 状态：已修复（v0.9.33 复核：MainActivity.kt:485 改用 getRecentHistory(DynamicShortcutPolicy.HISTORY_FETCH_LIMIT) 有界查询并以 shortcutRefreshJob 取消旧任务；MediaItemDao.kt:56-61 SQL LIMIT）

## [R2C-03] 隐藏媒体过滤放在 SQL 之后的内存 `filterNot`，每次发射都搬运并重新分配
- 优先级：P3
- 类别：数据层 / 查询
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:116-128`（`observeAllItems`、`observeHistory`、`observeItemsByFolder`、`observeFavorites` 均 `.map { items -> items.filterNot { it.isHidden } }`）；`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:19-32`（`observeAll`/`observeHistory`/`observeByFolder` 无 `WHERE isHidden = 0`，`observeFavorites` 已在 SQL 过滤却仍被二次过滤）
- 现状与影响：隐藏条目在 SQL 层全部读出并分配实体，再在 Kotlin 层过滤并构造新列表；隐藏数量多时，首页/历史/收藏/目录每次数据库失效（含播放中每 5 秒进度写入触发的重查）都要多搬一倍数据并产生额外分配。`observeFavorites` 的重复过滤还让「SQL 已是唯一过滤源」的意图失真。
- 优化建议：把 `isHidden = 0` 下推到 `observeAll`/`observeHistory`/`observeByFolder` 的 SQL（保留 `observeHidden()` 专门查询隐藏项），删除仓库层重复 `filterNot`；补 DAO 查询测试断言隐藏项不进入常规流。
- 技能依据：Room 查询下推与单一事实源；`jetpack-compose-performance`（减少无谓分配与 Flow 发射体积）。
- 状态：已修复（v0.9.7：隐藏过滤下移到 SQL 查询移除内存 filterNot）

## [R2C-04] PlayerSeekPreview.release 在主线程直接释放 MediaMetadataRetriever，且与在途 IO 抽取存在竞态
- 优先级：P2
- 类别：并发 / 主线程 / 播放器预览
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSeekPreview.kt:56-58`（`DisposableEffect(loader) { onDispose { loader?.release() } }` 在组合线程/主线程执行）；`PlayerSeekPreview.kt:205-213`（`release()` 置 `released=true`、`preloadJob?.cancel()`、`scope.cancel()` 后立即 `runCatching { retriever?.release() }` 与 `memory.evictAll()`，不获取 `mutex` 也不等待在途任务结束）；`PlayerSeekPreview.kt:123-190`（`extractFrame` 在 IO 协程内持 `mutex` 调用 `getFrameAtTime`，阻塞且不响应取消）
- 现状与影响：离开播放页/切换条目时，`scope.cancel()` 只是请求取消，正在 `getFrameAtTime` 的 IO 线程不会中断；主线程随即对同一 `MediaMetadataRetriever` 调用 `release()`，可能产生 native use-after-release 崩溃或长阻塞（释放解码器），并把释放成本压在导航转场主线程上。CP-35 只覆盖 8ms 忙等与吞取消，ENG-21 只覆盖磁盘缓存，均未覆盖释放竞态与主线程释放。
- 优化建议：`release()` 改为在 `Dispatchers.IO` 上先 `cancelAndJoin` 预加载/在途任务（或把释放放进 `mutex.withLock` 并先置 `released=true`），再在 IO 线程释放 `retriever` 并清空 LRU；`onDispose` 只触发异步释放；补「抽取进行中切集/退出」的并发测试并验证无主线程长阻塞。
- 技能依据：chrisbanes `kotlin-concurrency-and-flow`（结构化并发、取消与共享状态）；`anr-audit-and-fix`（主线程阻塞）；`android-profiler`。
- 状态：已修复（v0.9.6：ProgressPreview retriever 异步互斥释放）

## [R2C-05] 播放器屏幕方向在首帧组合后的 LaunchedEffect 才应用，进入播放页先按旧方向渲染再翻转
- 优先级：P3
- 类别：播放器 / 屏幕方向 / 体验
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:28-51`（`DisposableEffect(activity)` 只记录并恢复初始方向；实际 `targetActivity.requestedOrientation = orientation.toRequestedOrientation()` 在 `LaunchedEffect(activity, orientation, isInPip)` 中执行）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:104-108`（在 `PlayerScreen` 主体组合后调用）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenSessionEffects.kt:176-182`（`LANDSCAPE/PORTRAIT` 映射 `SENSOR_LANDSCAPE/SENSOR_PORTRAIT`）
- 现状与影响：当设置 `playerOrientation = LANDSCAPE/PORTRAIT` 且设备当前方向不同（如竖屏打开横屏偏好），`PlayerScreen` 先以竖屏完成首帧布局与视频 Surface 挂载，随后 `LaunchedEffect` 才改变 `requestedOrientation` 触发旋转与重新布局，用户可见一次方向闪跳/黑边重排，还与「进入播放页即播放」的首帧体验叠加。UX-74/AND-07 只覆盖设置互相覆盖与大屏适配，未覆盖首帧方向延迟。
- 优化建议：在进入播放页路由的同一 apply/commit 阶段（`DisposableEffect` 或组合前的 `remember` 非挂起写入）应用 `requestedOrientation`，或把方向选择提前到导航跳转前/统一在 `MainActivity` 根据当前路由设置；离开恢复仍保留在 dispose；补「竖屏设备 + 横屏设置进入播放」首帧方向与截图测试。
- 技能依据：`adaptive`（方向与窗口适配）；chrisbanes `compose-state-and-effects`（副作用时机）；`android-cli`/`dogfood`（转场录屏验证）。
- 状态：已修复（v0.9.8：播放页方向改在组合应用阶段写入）

## [R2C-06] 主题切换动画期间 LocalIndication/AppFocusIndication 每帧重建，当前焦点节点焦点环丢失
- 优先级：P2
- 类别：焦点 / 主题 / 无障碍
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/theme/Theme.kt:96,105-111,117,121`（`colors = animatedColors(targetColors)` 每帧插值出新的 `accent/onAccent`；`remember(colors) { AppFocusIndication(...) }` 与 `remember(colors) { colors.toColorScheme() }` 随动画每帧产生新实例；`LocalIndication provides focusIndication`）；`app/src/main/java/com/liyifan/oneframe/ui/theme/AppFocusIndication.kt:98-139`（`AppFocusIndicationNode` 仅在 `onAttach` 收集 `interactionSource.interactions`，依赖一次性 `FocusInteraction.Focus` 置 `focused=true`）
- 现状与影响：切换主题时 180ms 颜色动画每帧生成新的 `AppFocusIndication`，`Modifier.indication` 节点因 indication 变更被重建并重新订阅无回放的 `InteractionSource.interactions`；切换前已聚焦的控件（TV/键盘在设置主题卡上确认切换、或任意保持焦点的交互节点）收不到旧的 `Focus` 事件，动画结束后焦点仍存在但焦点环消失，直到焦点移走再回来；同时 `LocalColorScheme` 每帧更换导致全树重组（与 AND-49 的根因部分重叠，但焦点环丢失是独立可观察缺陷）。
- 优化建议：`AppFocusIndication` 与 `ColorScheme` 应以动画目标色 `targetColors` 为 remember key（或只依赖非动画的 `targetColors.accent/onAccent`），或改为在绘制阶段对颜色做插值而不是替换 CompositionLocal 实例；给 `AppFocusIndicationNode` 在重建时按 `interactionSource` 当前状态初始化（如结合 `collectIsFocusedAsState`）；补「键盘/TV 聚焦主题卡 → 切换主题 → 焦点环仍在」的仪器测试。
- 技能依据：chrisbanes `compose-state-and-effects`（副作用/remember key 与状态身份）、`compose-focus-navigation`（焦点指示连续性）；`accessibility-audit` Pass 3（visible focus）；material-3 Accessibility。
- 状态：已修复（v0.9.6：主题切换期间焦点环与配色目标记忆不重建）

## [R2C-07] 从播放器返回搜索页时搜索框再次自动聚焦并弹出 IME，遮挡恢复的结果与筛选
- 优先级：P2
- 类别：搜索 / 键盘 / 返回体验
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:132-140`（`LaunchedEffect(Unit) { focusRequester.requestFocus(); keyboardController?.show() }` 每次进入组合都会执行）；`app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:194-199`（搜索路由的 ViewModel 随 `Routes.SEARCH` 返回栈保留，查询/筛选/排序仍存在）；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:171-200`（输入框固定在顶栏下方，结果列表在其下方）
- 现状与影响：用户在搜索页点开一条结果进入播放器，按返回回到搜索页时，`SearchScreen` 重新进入组合，`LaunchedEffect(Unit)` 再次请求焦点并强制 `show()` 软键盘；此时刚恢复的结果列表/筛选行被弹出的键盘遮挡（FT-37 只在离开搜索页销毁 ViewModel 时丢状态，未覆盖返回还停留在搜索页的场景）。用户每次返回都要手动收键盘才能继续浏览结果，TV/外接键盘也会被强制拉键。
- 优化建议：仅在首次进入搜索页且 `uiState.query` 为空（或无恢复结果）时自动聚焦弹键盘；返回时检测已有查询/结果则不主动 `show()`，最多聚焦输入框但不拉起 IME；把「是否首次进入」放进 `ViewModel`/`SavedStateHandle`：补「搜索→播放→返回」仪器测试断言键盘不自动弹出且结果可见。
- 技能依据：mobile-app-ux-auditor（flow preservation / keyboard behavior）；`unhappy-paths`（Back mid-flow）；`accessibility-audit`（焦点与键盘）。


## 来源：第 3 轮-D 工具与闭环终检
- 状态：已修复（v0.9.6：搜索页仅首次进入空闲时自动聚焦）

## [R3D-01] 默认字号（font_scale=1.0）下 Subtitles / Advanced Settings 分段选项标签已被截断
- 优先级：P2
- 类别：视觉 / 文本裁切
- 证据：`build/checklist-runtime/09-Subtitles.png`（`Extra L...`、`Translu...`）、`build/checklist-runtime/09-Advanced_Settings.png`（`Follow ...`、`Japane...`）；`build/checklist-review/runtime/R1D-subtitles-font100.png`、`R1D-Advanced_Settings-font100.png`（font_scale=1.0 复测仍复现）；`R1D-Subtitles-font130.png`（1.3 下 `Stan...`/`Extra...`/`Tran...`，截断阈值早于 1.5）
- 现状与影响：系统 font_scale=1.0 时，Subtitles 的 "Extra Large"/"Translucent" 与 Advanced Settings 的 "Follow Default"/"Japanese" 在固定四等分分段按钮中已显示省略号，用户只能靠猜；1.3× 起进一步恶化为不可读（放大问题见 RT-10）。问题并非只在大字号出现。
- 优化建议：四选项横向分段在手机宽度下改为两行网格 / 流式 Wrap，或缩小水平内边距并允许必要处单行自适应字号；禁止截断选项文案。验收覆盖 font_scale 1.0 / 1.3 / 1.5 / 2.0 四档，与 RT-10（P1）同批修复、共用回归测试。
- 技能依据：`dogfood` / `android-emulator`（运行时截图取证）；`accessibility-audit`（WCAG 1.4.4）；R3D 复核补回（原 RT-09）。


---

<a id="appendix-a"></a>

## 附录 A：复核与去重记录

复核文件（已归档到 docs/backlog/audits/uiux-checklist-reviews/）：round1/（A 工具覆盖 / B UX功能 / C 代码平台 / D 运行时 / E 去重质量 / F 设计无障碍）、round2/（A 闭环工具 / B UX / C 代码设计 / D 运行时 / E 质量终检）与 round3/（A 质量终检 / B UX代码 / C 平台设计 / D 工具闭环 + 确认回执）。

- 原始条目：805 条；复核新增：56 条（其中 R3D-01 为补回原 RT-09）；有效删除/撤销/替换：204 条；最终条目：657 条（805 + 56 - 204 = 657）。
- 现行有效去重合并索引见下节 [现行有效去重合并索引](#appendix-a-merge-index)。

<a id="appendix-a-merge-index"></a>

### 现行有效去重合并索引

- 保留条 ← 已被合并、当前不在正文的条目：
  - `CP-01` ← CP-12, AND-50, PL-29（同一 `PlaybackProgressEffect` 每 200ms 轮询驱动整树重组的重复描述；三份证据几乎相同）
  - `CP-02` ← AND-52, PL-30（均为 `PlayerScreenActions` 每次重组 new 且破坏跳过条件）
  - `DS-17` ← CP-90, A11Y-61, AND-57（同一 `Theme.kt` 在 `remember(context)` 中只读一次 `high_text_contrast_enabled`，运行中不刷新）
  - `CP-10` ← PL-65（同一 `PlayerSystemBarsEffect`：`paletteIsLight` 不在 key 且 15 个 key + 空 `onDispose`）
  - `DS-06` ← CP-47, TV-07, A11Y-06, SLOP-12（均为原生 Material3 `IconButton` 未叠加 `AppFocusIndication`，数量 40+）
  - `DS-34` ← DS-71（SLOP-12 的双机制部分与 DS-34 同题；DS-71 是 DS-34 + DS-24 的综述）
  - `DS-48` ← TV-41（同一 `AppFocusDefaults.CornerRadius = 12.dp` 与组件 shape 错位）
  - `DS-08` ← A11Y-03, SLOP-16（均为标签芯片与「+」按钮热区 18–22dp，证据同为 `MediaStatusIndicators.kt`）
  - `DS-13` ← A11Y-04, TV-37（均为播放器顶栏标题点击区 `heightIn(min = 40.dp)`；TV-37 另提 12sp 路径字号可作为 TV 子项）
  - `DS-35` ← CP-46, A11Y-01, SLOP-18（均为 `ChipMinHeight = 44.dp` 低于 48dp，及页面覆写不一致）
  - `A11Y-02` ← UX-44, SLOP-17, FT-104（均为 `PlayerSettingsSheet.kt:407` 工具芯片/行 `heightIn(min = 44.dp)`）
  - `DS-36` ← AND-02（同一问题：NavigationRail 仅首页 ≥840dp、MEDIUM 与其他顶层页无自适应导航）
  - `SLOP-02` ← UX-05, RT-18（同一问题：手机宽度无主导航，历史/收藏无持久入口（含空库））
  - `DS-37` ← AND-05（同一问题：仅设置/关于限宽，其余宽屏页面无限拉伸；两处具体文件清单略不同）
  - `DS-38` ← TV-42, A11Y-37, SLOP-20（均为首页 `NavigationRailItem(selected = false)` 全选未选中）
  - `DS-39` ← AND-06（同一问题：直接读 `LocalConfiguration.screenWidthDp`，未使用 WindowSizeClass）
  - `DS-67` ← AND-04（同一 `ScreenLayoutPolicy` 手算固定列数问题，DS-67 侧重列宽低于 180dp，AND-04 侧重改 `GridCells.Adaptive`）
  - `SLOP-03` ← DS-43, SLOP-19（均为顶栏堆叠 4 个无文字图标：DS-43 加目录名截断，SLOP-19 加排序状态不可见）
  - `DS-02` ← A11Y-48, A11Y-49（同一播放器亮画面文字对比度不足；A11Y-48 顶栏、A11Y-49 底部均被 DS-02 覆盖）
  - `DS-01` ← A11Y-50（同一 Hero 渐变遮罩过浅/白字对比度不足）
  - `DS-04` ← A11Y-53（同一 `PaletteContrastTest` 只测纯黑/纯色 surface，未覆盖遮罩/Widget/进度条）
  - `DS-05` ← DS-16（DS-05 已含高对比模式 `accent/accentContainer` 不达标；DS-16 是同一问题子集）
  - `DS-15` ← DSAD-01, SLOP-08（同一 `MediaOverlayTokens` 仅 1 个 token、遮罩/黑白 alpha 裸写；SLOP-08 还含 Hero 四段遮罩非单调）
  - `DS-23` ← DSAD-03（同一 `RoundedCornerShape` 字面量（3dp/4dp/8dp）脱离 `AppShapes`）
  - `DS-03` ← DSAD-18（DSAD-18 现状明确包含 v27/v31 缺 AmoledBlack）
  - `DS-41` ← SLOP-30（同一 `FolderControls.kt`/`FavoritesFilterControls.kt` 中文排序文案函数与资源化并存）
  - `A11Y-25` ← RT-03（A11Y-25 的 `FolderSearchInput` 与 RT-03 运行时证据同指一处）
  - `DS-26` ← DSAD-05, DSAD-11（同一 8 处 `OutlinedTextFieldDefaults.colors` 复制；DSAD-11 另含四套搜索框实现）
  - `DS-27` ← CP-88, DSAD-04（同一 16 处 `AlertDialog` 模板复制与参数漂移）
  - `DS-29` ← DSAD-07（DSAD-07 是 DS-29（标签筛选）+DS-30（排序/队列菜单）的聚合 fork 清单）
  - `DS-33` ← CP-25（同一 `PlayerSettingsSheet` 私有 `SettingsCard` 与全局组件分叉；DS-33 还捆绑 PlayerToolChip 44dp）
  - `CP-40` ← DSAD-06（CP-40 的三个入口行是 DSAD-06 四个导航行实现的子集）
  - `ENG-01` ← CP-39, CP-42（CP-39 同时重复 ENG-01/ENG-02 的 800 行拆分；CP-42 重复 ENG-02 的巨型参数签名）
  - `CP-49` ← CP-64, CP-80（三页同一模式：Snackbar `showSnackbar` 挂起返回后才消费消息，旋转重播）
  - `CP-57` ← FT-24（同一 `FolderViewModel.toggleFavorite` 无 try/catch、无失败反馈）
  - `CP-70` ← FT-44（同一 `HistoryScreen.kt:388` `remember(entries)` 导致跨午夜不刷新）
  - `DS-19` ← DSAD-15（同一 `toColorScheme` 折叠 `tertiary/errorContainer/surfaceTint` 等 M3 角色）
  - `AND-18` ← CP-83（AND-18 已覆盖 `MainActivity.kt:328-334` 的 SideEffect 重复写系统栏；CP-83 是其性能表现）
  - `PL-07` ← AND-44（同一 `PlayerPlaybackLifecycleEffect` 离开播放页无条件 `stopAndClear`，进入设置即中断播放）
  - `TV-03` ← AND-25（同一"各页面未声明 TV 初始焦点"；TV-03 覆盖空态主按钮更完整）
  - `TV-04` ← AND-26（同一 TV 文本输入自动弹 IME 且未拦截 Back/Escape）
  - `TV-10` ← AND-27（同一 TV 过扫描安全区/10-foot 间距缺失）
  - `TV-34` ← AND-31（同一 TV banner 单密度矢量且无应用名文字）
  - `TV-14` ← AND-24（同一首页 `LazyRow` 未挂 `Modifier.focusRestorer()`）
  - `TV-02` ← AND-29（AND-29 同时重复 TV-02（控制层无焦点落点）与 TV-24（左右键不 seek））
  - `TV-19` ← A11Y-34（同一设置二级页 `AnimatedContent` 切换无焦点移动/无页面标题播报）
  - `TV-13` ← A11Y-33（同一路由/页面返回后焦点无管理；TV-13 覆盖弹层/记忆更完整）
  - `TV-38` ← CP-86（均为零 D-pad/Key 输入测试与多页面焦点 UI 测试缺口）
  - `AND-59` ← ENG-23（同一 `OneFrameApplication.onCreate`/`AppContainer` 主线程重初始化）
  - `AND-60` ← PL-35, ENG-31（同一 `ScreenRecordingService` 主线程执行 MediaRecorder/MediaStore；ENG-31 另含失败原因丢失）
  - `AND-47` ← PL-33, ENG-32（三处均为 Release 关闭 R8 且无 keep 规则；PL-33 还含 Baseline Profile）
  - `AND-48` ← AND-68（均为缺 Baseline Profile/Macrobenchmark；AND-68 另含 Compose metrics/Trace）
  - `AND-34` ← ENG-26, CP-95, CP-98（均为 Widget 刷新风暴/重复刷新/查库与主线程刷新）
  - `AND-35` ← ENG-24（同一 Widget Provider 每次广播新建无界 CoroutineScope/goAsync 无超时）
  - `AND-36` ← ENG-30, PL-40（同一 `ContinueWatchingWidgetProvider` exported=true 且自定义广播无权限/校验）
  - `AND-43` ← PL-47, ENG-29（同一 `PlaybackService`/MediaSession 对所有 controller 开放、缺少控制者限制）
  - `AND-63` ← PL-66（同一 `PlayerCapture` 主线程按原始 SurfaceView 尺寸分配 ARGB_8888 Bitmap）
  - `AND-70` ← ENG-54（同一没有截图回归基础设施、手动脚本 + 有损 JPEG）
  - `AND-71` ← ENG-38（同一 CI 不跑 connectedDebugAndroidTest/主题像素巡检）
  - `AND-14` ← SLOP-15（同一输入页缺少 IME insets/imePadding；AND-14 覆盖全部含输入框页面）
  - `AND-19` ← TV-40（同一 legacy `BackHandler` 未迁移 NavigationEvent；TV-40 还提 TV 返回冲突）
  - `A11Y-16` ← CP-24, PL-62, UX-82（同一 `PlayerSettingsSheet.kt:243-269` 媒体信息行双入口/重复交互节点）
  - `A11Y-17` ← UX-77, TV-15（同一 `ContinueHeroCard` 整卡可点与内部主按钮/下一个/目录按钮嵌套）
  - `A11Y-40` ← RT-11（同一顶栏标题在大字号下被截断；RT-11 为 font_scale 2.0 运行时证据）
  - `A11Y-43` ← UX-80（同一 `SettingsResetSection`/`HiddenMediaRow` 固定 48dp 高度大字号裁切；A11Y-39 为全局按钮条目保留）
  - `A11Y-55` ← FT-106（同一 `AppIcons` 无 autoMirror，RTL 返回箭头/ChevronRight 未镜像）
  - `A11Y-60` ← PL-45（同一 `MediaMetadata` 只有 title，缺 artist/artworkUri）
  - `ENG-49` ← A11Y-62（同一 `AccessibilityGateTest`：ENG-49 讲解析漏检，A11Y-62 讲覆盖范围窄）
  - `ENG-48` ← DSAD-17, DS-44（同一 `DesignSystemGateTest` 盲区（只拦 `Color(0x` 与 `Modifier.size(N.dp)`））
  - `ENG-21` ← PL-34（同一 `PlayerSeekPreview` 磁盘缓存不清/无上限）
  - `ENG-15` ← ENG-47（同一 `design-token-audit.py` 与 `PaletteContrastTest` 配对表双份维护）
  - `ENG-58` ← DS-62, ENG-61, ENG-60（同一"八套主题/旧测试数字"文档与测试名称漂移）
  - `DSAD-16` ← DS-59, DS-60（DSAD-16 是"6 处以上文档漂移"的元聚合条，具体条目均已单列）
  - `DS-10` ← RT-12（均为主题卡标题/徽标在大字号下重叠或换行错位）
  - `FT-82` ← SLOP-32, UX-84（同一更新提示条 6 秒自动收起、不可手动关闭/再次唤出；UX-84 另含下载不可取消）
  - `FT-71` ← COPY-03（同一备份数据范围说明不一致；COPY-03 版本写错（v2 vs 实际 v3））
  - `COPY-08` ← RT-13, FT-110（同一英文复数未处理（1 folders / 1 media files 等））
  - `COPY-01` ← FT-65, FT-92（同一网络/外部媒体标题回退硬编码中文；COPY-01 覆盖多处且含 M3U）
  - `UX-51` ← FT-06, FT-38, CP-63, CP-77, COPY-29（均为把原始异常 message/detail 拼入用户可见文案：扫描/导入、搜索、备份）
  - `UX-39` ← PL-60（均为播放错误详情直接展示原始异常；PL-60 含错误分类过粗与隐私风险）
  - `UX-02` ← FT-22（同一批量「标记为未观看」无确认、无撤销，清空进度并移出历史）
  - `UX-03` ← UX-04, FT-69（同一备份导入选中文件即覆盖、无确认预览；UX-04 设置分支，FT-69 两者汇总）
  - `UX-06` ← TV-16（同一"多选只能长按、无可见入口提示"；TV-16 为遥控器场景）
  - `UX-10` ← PL-16, FT-61（同一"仅离线模式"只作用于 UpdateManager，网络媒体仍联网）
  - `UX-11` ← FT-78（同一设置概览分类行不显示当前值摘要）
  - `UX-12` ← SLOP-13（同一设置开关说明默认折叠在「i」图标后，削弱可发现性）
  - `UX-16` ← FT-18（同一文件夹合并/展开无二次确认、无撤销）
  - `UX-18` ← PL-41, FT-105（同一通知权限一次性引导后无再次开启入口/设置无状态行）
  - `UX-28` ← FT-36（同一搜索结果隐藏立即消失、无撤销/无恢复入口）
  - `UX-31` ← FT-42, COPY-15（同一「重置观看进度」同时移出历史但菜单未说明；FT-42 另提无撤销）
  - `UX-33` ← FT-116（同一外部分享媒体不保存进度且界面无说明）
  - `UX-42` ← FT-107（同一截图/录屏落盘路径与提示文案不符（Android 8–9 私有目录））
  - `UX-49` ← FT-19（同一首页「播放网络媒体」仅链环图标无文字标签）
  - `UX-56` ← FT-57（同一隐藏媒体页「全部恢复」无确认无撤销/无防抖）
  - `UX-58` ← FT-30（同一横向筛选行无溢出提示、标签筛选入口易藏屏外）
  - `UX-59` ← FT-94（同一小组件空态文案/无操作引导；UX-59 侧重点按落点不符）
  - `UX-61` ← FT-87（同一小组件播放按钮失败无反馈；FT-87 补充通知权限/冷启动）
  - `UX-66` ← FT-68（同一字幕设置页无实时预览）
  - `UX-74` ← PL-56（同一播放页横竖屏切换与方向设置互相覆盖；PL-56 为代码层实现细节）
  - `FT-13` ← PL-12, FT-17（同为 `positionMs=0` 的观看状态口径不一致；PL-12 标题"已看完永远无法出现"与代码不符）
  - `FT-62` ← FT-67（同一网络媒体历史无法编辑/复制/展开完整地址）
  - `FT-114` ← FT-28（同一进程重建后目录路径丢失；FT-28 另含滚动 key 缺搜索词）
  - `PL-10` ← FT-90（PL-10 已明确覆盖外部媒体一次性静态交接进程回收丢失；FT-90 同因）
  - `SLOP-25` ← FT-102, FT-26（同一弹层内嵌 `LazyColumn` 于 `verticalScroll` 的滚动冲突：队列弹层（SLOP-25/FT-102）与标签弹层（FT-26））
  - `FT-59` ← UX-08, UX-50（FT-59 = UX-08（隐藏后无撤销/入口）+ UX-50（隐藏空态来源文案缺失）的合并重述）
  - `FT-117` ← DS-53, ENG-16, FT-10, FT-93（同根问题：领域层携带展示用中文标签/回退值并绕过 i18n 门禁（非同一代码点））
  - `R1B-12` ← R1C-08（R2E：About safeUriHandler.openUri 静默失败同源）
  - `R1B-04` ← FT-81（R2E：下载完成自动拉起安装器同源）
  - `R1B-05` ← AND-66（R2E：均衡器每次拖动全量保存同源）
  - `DSAD-16` ← R1F-05（R2E：设计文档 §9 漂移同段）
  - `AND-48` ← R1A-03（R2E：缺 Macrobenchmark 与运行时性能取证同源）
  - `CP-82` ← FT-51（R2E：TagsViewModel.renameTag 失败双反馈同源）
  - `AND-53` ← CP-44（R2E：设置页订阅全量列表而非 COUNT 同源）
  - `PL-04` ← CP-33（R2E：外挂字幕恢复无 generation 同源）
  - `FT-16` ← CP-51（R2E：HomeViewModel.renameFolder 双反馈同源）
  - `CP-68` ← FT-46（R2E：HistoryViewModel.clearHistory 无异常处理/无反馈同源）
  - `DS-32` ← A11Y-12（R2E：设置页单选组缺 selectableGroup 同源）
  - `PL-31` ← CP-04（R2E：睡眠定时每 500ms 写状态驱动重组同源）
  - `DSAD-19` ← DS-46（R2E：AppTypography 缺样式是角色折叠的子集）
  - `DS-31` ← A11Y-10, UX-78（R2E：筛选芯片行缺 selectableGroup/一致高度同源）
- 撤销/恢复/替换去向（正文已不存在的旧保留项）：
  - `DS-11`：恢复逐字段 A11Y-21/22/23/24/26
  - `AND-37`：恢复 DS-20（并合并 DSAD-13/UX-60）
  - `AND-69`：恢复 ENG-37/ENG-50
  - `AND-75`：恢复 ENG-40
  - `AND-76`：恢复 ENG-39
  - `A11Y-30`：恢复 SLOP-24
  - `A11Y-42`：恢复 DS-09
  - `DS-70`：恢复 SLOP-05
  - `DS-22`：恢复 RT-10 与 R3D-01（原 RT-09）
  - `PL-57`：恢复 AND-42
  - `DS-49`：恢复 DSAD-02
  - `UX-79`：并入 DS-35
  - `A11Y-46`：误报撤销（Compose 自动适配动画缩放）
  - `A11Y-47`：误报撤销（Compose 自动适配动画缩放）
  - `PL-12`：并入 FT-13
  - `PL-61`：并入 DS-35/DS-13/A11Y-02
  - `UX-09`：由 UX-28/FT-43/FT-47/FT-48 承接
  - `AND-38`：R2D 实测可读，关闭
- 已应用修订：统一 `功能域` → `类别`；汇总表增加前缀列；`## 检查通过项` 降为 `###`；优先级复核：DS-01 P0→P1、UX-01 P0→P1、PL-01 P0→P1（补复现后再议）、RT-19 P2→P1；A11Y-46/A11Y-47 误报移除；PL-12 事实冲突并入 FT-13；恢复被误删的逐字段 A11Y-21/22/23/24/26 与 R2A M8 误删保留项（A11Y-21~26、ENG-37/39/40/50、DS-20、AND-42、DS-09、SLOP-24、SLOP-05、RT-10、DSAD-02），删除对应错误保留项（DS-11、AND-69/75/76、AND-37、PL-57、A11Y-42/30、DS-70/22/49、UX-79）；第 2 轮合并 14 簇重复；修正 AND-30 路径、ENG-19/AND-71 计数、ENG-02/ENG-33/CP-42 参数数量、A11Y-38 倍率上限、RT-20 许可内容。复核原文已归档到 docs/backlog/audits/uiux-checklist-reviews/（round1/ 与 round2/）。
- 工具火力审计：R1A/R2A 核验 11 个官方 Android 技能、chrisbanes 相关技能、material-3、compose-expert、unslop（detect.js 18 命中均裁决）、mobile-app-ux-auditor 静态扫描、product-engineer 全部 7 个审计技能与 ux-writing 均有正文依据；`flow-test` 实落地缺口已补 R1A-02；KLM 点击成本基线补 R1A-01；运行时性能证据补 R1A-03/AND-48；Compose 编译器报告补 R1A-04；设计系统采用度自动基线补 R1A-05；静态扫描入库/CI 补 R1A-06；修复批次/验收标准/导航/设计资产脚本补 R2A-01~05。已装但未用于本轮（面向 Web 动效/交互或流程型）：break-ui、emil-design-eng、review-animations、improve-animations、find-animation-opportunities、interrupt-ui、gestures、changelog、delegation、grounded-writing、implement-with-subagents、lead-task、release-kotlin-library、shepherd、using-chrisbanes-skills、jetpack-compose-audit（未产出条目）。

> 注：已自动清理 19 处超出当前文件行数的证据行号（保留文件路径并标注），详见复核记录。

---

<a id="appendix-b"></a>

## 附录 B：多轮独立复核确认记录（2026-12-17）

- **第 1 轮（6 路并行）**：A 工具覆盖与元审计、B UX/功能/文案、C 代码/平台/工程、D 运行时、E 去重质量、F 设计/无障碍；新增 35 条，识别 122 组重复簇并执行去重，产出修订台账（归档于 `docs/backlog/audits/uiux-checklist-reviews/round1/`）。
- **第 2 轮（5 路并行）**：A 闭环与工具、B UX 再检查、C 代码/设计再检查、D 运行时补充验证、E 质量终检；新增 20 条，合并 14 簇重复，恢复被误删的逐字段/高优先级条目，R2D 判定 `NO_ADDITIONS`（归档于 `docs/backlog/audits/uiux-checklist-reviews/round2/`）。
- **第 3 轮（4 路终检 + 回流修订）**：A 质量与去重、B UX/代码、C 平台/设计、D 工具/闭环；修复优先级校准、AND-01/PL-09/TV-33 方案冲突、剩余重复簇、悬空 ID、越界行号、正文事实与合并内容，并补回 R3D-01。经过 2 次回流复核后：
  - R3A：`CONFIRMATION: NO_ADDITIONS`
  - R3B：`CONFIRMATION: NO_ADDITIONS`
  - R3C：`CONFIRMATION: NO_ADDITIONS`
  - R3D：`CONFIRMATION: NO_ADDITIONS`
- 结论：所有独立复核子代理最终均确认**无必须新增的优化点、无会误导执行的实质问题、无需继续优化清单结构**；本清单可作为后续排期与派工的唯一入口。复核原文与确认回执归档于 `docs/backlog/audits/uiux-checklist-reviews/round3/`。
- 状态：已修复（v0.9.7：分段选项允许两行不截断）

---

<a id="appendix-c"></a>

## 附录 C：修复批次与依赖关系（R2A-01）

> 按依赖而非按审计域串联执行。批次内的条目共享同源改动或门禁，批次之间存在前置关系；未完成的批次 1 阻断项不得进入后续批次。

### 批次 1：阻断 / 数据 / 安全（P0 先复现再修）

- 先复现再修复：`AND-59`、`AND-60`（主线程初始化/录屏主线程耗时，需补运行时 audit 记录后关闭）；其余 P0：`TV-01`、`TV-02`、`TV-03`、`UX-02`、`UX-03`。
- 数据安全前置：数据库迁移与备份路径（`ENG-51`、`ENG-52`、`ENG-55`）涉及 schema 或恢复逻辑的改动，必须在任何 `data/` 重构前完成验证；`R1C-07` 索引变更与迁移同批。

### 批次 2：无障碍与触控基线

- 焦点与热区：`DS-06`、`DS-07`、`DS-35`、`A11Y-02`、`DS-08`、`DS-13` 同批修改后，重跑 `RT-01`、`RT-02` 运行时 audit 回归。
- 输入框与弹窗语义：`DS-26` 共享输入框 → `DS-27` 统一弹窗 → 检查 `A11Y-21`~`A11Y-26` 及 `A11Y-25`（待复测）。
- 遮罩与对比度顺序：先 `DS-15` 收敛 `MediaOverlayTokens`，再修 `DS-01`、`DS-02` 并用遮罩合成矩阵复测。

### 批次 3：一致性重构

- 先建共享组件再迁移页面：`DS-26`（输入框）→ `DS-27`（对话框）；`DS-29`（筛选芯片）→ `DS-30`（排序与队列菜单）。
- 大文件与签名治理：`ENG-01`、`ENG-02` 与 `CP-06`、`CP-21`、`CP-23` 的状态容器/弹层签名收敛同批，避免重复改动同一文件。
- 已落地门禁（`ENG-41` docs-gate、`ENG-46` theme-audit）先于本轮文档/脚本收尾，防止重构期漂移。

### 批次 4：测试与 CI 门禁

- 测试基建先于覆盖：`ENG-37` / `ENG-50`（测试依赖与 ViewModel 单测）→ `ENG-40`（覆盖率统计与渐进门槛）。
- 门禁修复顺序：`ENG-49`（AccessibilityGateTest 解析器）→ `AND-71`（设备测试/主题巡检 CI 缺口）与 `ENG-39`（Release 变体与签名策略）。
- 性能证据：`AND-48`（Baseline Profile/Macrobenchmark）与 `AND-47`（R8）同批验证，性能对比基线需先于优化改动记录。

### 互斥与前后依赖标注

| 条目 | 关系 | 说明 |
|---|---|---|
| `AND-01` / `PL-09` / `TV-33` | 互斥 | `configChanges` 移除与逐项补齐只能二选一；先完成本轮系统重建策略裁决再落地，禁止各自实现 |
| `DS-15` → `DS-01` / `DS-02` | 前置 | 先完成遮罩 token 化与合成矩阵，再调 Hero/播放器遮罩颜色与对比度 |
| `DS-06` / `DS-07` / `A11Y-21~26` → `RT-01` / `RT-02` | 前后 | 焦点环与输入框语义全部改完后统一重跑运行时 audit，避免中间态误判 |
| `DS-35` ↔ `A11Y-02` ↔ `DS-13` | 同批 | 触控目标最小尺寸共享同一基线，改一处需同步检查其余两处 |
| `DS-26` → `DS-27`；`DS-29` → `DS-30` | 前置 | 先收敛共享组件/菜单容器，再迁移各页面调用点 |
| `AND-47` ↔ `AND-48` | 同批 | R8 与 Baseline Profile 影响同一构建产物，需同批验证启动与体积 |
| `ENG-37` / `ENG-50` → `ENG-40` | 前置 | 先补协程测试依赖与 ViewModel 单测，再启用覆盖率门槛 |
| `ENG-49` → `AND-71` / `ENG-39` | 前置 | 先修复门禁解析漏检，再扩大 CI 覆盖范围 |
| `ENG-41` / `ENG-46` / `R1A-05` | 前置门禁 | 文档、主题巡检与设计采用度门禁作为后续改动防护先落地 |

<a id="new-requirements-2026-12-18"></a>

## 用户新增需求（2026-12-18 追加）

- **NEW-01** [P1][设计原则] 用够用的最弱方式分隔：留白 → 分割线 → 底色 → 外框按由轻到重顺序尝试，够用即止；外框仅留给可单独操作的对象。[用户追加] · **状态：已落地（v0.9.25 去静态外框/横幅/分组头/状态徽标；设计规范 §0）**
- **NEW-02** [P1][设计原则] 让位置承担含义：同一类信息固定放在同一位置（如卡片四角、行尾操作），让用户形成扫视记忆。[用户追加] · **状态：部分落地（v0.9.25 收藏星标固定槽位、分组操作右对齐；后续逐页核对）**
- **NEW-03** [P1][设计原则] 把零散信息组织成块：短小、同类、常一起看的信息合并成块并分列排布；长内容单独占一行。[用户追加] · **状态：已落地（v0.9.25 媒体信息两列/历史进度块/目录元信息合并；v0.9.27 设置三分组）**
- **NEW-04** [P1][设计原则] 组件匹配信息类型：如一组人用头像组、比例用进度条、可修改状态用选择器；操作按使用频率区分主次。[用户追加] · **状态：部分落地（v0.9.26 外观三段选择/目录筛选折叠；画面比例选择器等余项待做）**
- **NEW-05** [P1][图标] 默认应用图标改为「黑框白芯」样式（BLACK_FRAME），新装与未显式切换过的用户默认使用该图标。[用户追加] · **状态：已修复（v0.9.24）**
- **NEW-06** [P1][通知栏] 增加通知栏功能：更新下载进度通知（进行中/完成/失败/取消，可取消）与后台播放控制通知（播放/暂停、上一首/下一首、进度等，接近主流音乐 App）。[用户追加] · **状态：已修复（v0.9.24，待真机通知权限/下载取消/安装动作复验）**
- **NEW-07** [P1][播放] 应用内音量上限由 200% 提升至 300%，同步滑杆/预设/HUD/手势与测试。[用户追加] · **状态：已修复（v0.9.24）**
- **NEW-08** [P0][整体设计升级] 现有设计观感不够优雅现代：调研并借鉴成熟现代设计系统/组件库（Material 3、shadcn/ui 等），重构为克制、精致、专业、经得起推敲的视觉与组件体系；可精简主题为一深一浅，逐一截图检查每个页面并优化。**美是永远不变的第零原则：优雅、现代、简洁、克制、和谐。** [用户追加·最高优先级] · **状态：进行中（v0.9.24–0.9.29：Zinc 双主题+三段选择、设置分组列表、填充输入框、tonal 芯片、卡片/导航/播放器/关于页升级、ui-research 调研与两轮逐页截图；剩余见阶段进度文档）**
- **NEW-09** [P0][设计原则·补充六条] ①克制与降噪（全页 1 个强调色 + 中性黑白灰，去多余装饰/角标/边框/废话文案）②直觉交互（最少控件、最优默认、按用户心智而非底层技术）③严格对齐（复用设计变量、同级左对齐、同组按钮等宽）④轻量操作（行内次要操作用无边框文字/图标）⑤移动端「一级概览→二级操作」，禁止窄条横向滑动 ⑥友好容错（瞬时异常中性提示并自动静默恢复，不暴露红色技术报错）。[用户追加·最高优先级] · **状态：部分落地（v0.9.28 页面/播放器错误态中性化、收藏/历史筛选改 FlowRow；余项：自动静默恢复、目录多选操作条横向滚动、逐页降噪复核）**
