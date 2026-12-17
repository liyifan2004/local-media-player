# 第 3 轮-D 最终确认：复核闭环与工具榨干覆盖核对

> 复核对象：`docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md`（665 条 / 6030 行）
> 复核日期：2026-12-17 · 方式：只读解析 + 对照 `docs/backlog/audits/uiux-checklist-reviews/round1/`、`round2/` 全部 11 份复核报告 + 核对已装技能/插件/脚本/设计资产/CI；未运行 Gradle，未改源码/配置/主清单。

VERDICT: NEEDS_ADDITIONS

## 新增条目

### [R3D-01] 默认字号（font_scale=1.0）下 Subtitles / Advanced Settings 分段选项标签已被截断
- 复核补回（R3D）：本项即原 `RT-09`。`RT-09` 先被并入 `DS-22`；R2A M8 撤销 `DS-22` 时只恢复了 `RT-10`，`RT-09` 正文随之丢失，全文无其他条目覆盖默认字号截断，附录也未记录去向。现按原文恢复并补入 R1D/R2D 复测证据。
- 优先级：P2
- 类别：视觉 / 文本裁切
- 证据：`build/checklist-runtime/09-Subtitles.png`（`Extra L...`、`Translu...`）、`build/checklist-runtime/09-Advanced_Settings.png`（`Follow ...`、`Japane...`）；`build/checklist-review/runtime/R1D-subtitles-font100.png`、`build/checklist-review/runtime/R1D-Advanced_Settings-font100.png`（R1D 复测 font_scale=1.0 仍复现）；`build/checklist-review/runtime/R1D-Subtitles-font130.png`（1.3 下 `Stan...`/`Extra...`/`Tran...`，截断阈值早于 1.5）
- 现状与影响：系统 font_scale=1.0 时，Subtitles 的 "Extra Large"/"Translucent" 与 Advanced Settings 的 "Follow Default"/"Japanese" 在固定四等分分段按钮中已显示省略号，用户只能靠猜；1.3× 起进一步恶化为不可读（放大问题见 RT-10）。问题并非只在大字号出现，小屏/长英文词用户默认设置即受影响。
- 优化建议：四选项横向分段在手机宽度下改为两行网格 / 流式 Wrap，或缩小水平内边距并允许必要处单行自适应字号；禁止截断选项文案。验收同时覆盖 font_scale 1.0 / 1.3 / 1.5 / 2.0 四个档位，与 RT-10（P1）同批修复、共用回归测试。
- 技能依据：`dogfood` / `android-emulator`（运行时截图取证）；accessibility-audit Pass 1（Text resized to 200% and reflow without loss of content）；WCAG 1.4.4。

## 实质修订

- **S1 附录 A 合并索引与撤销/恢复结果不一致，且合并记录缺失/重复未修**
  - 附录 A「去重合并索引」仍保留 11 条已撤销保留项的合并行，与正文/撤销条目直接矛盾：`DS-11`（← A11Y-21~24,26，实际 A11Y-21~26 已恢复为独立条目且 DS-11 不存在）、`AND-37`（← DS-20…，DS-20 已恢复）、`AND-69`（← ENG-37, ENG-50，两者已恢复）、`AND-75`（← ENG-40，已恢复）、`AND-76`（← ENG-39，已恢复）、`A11Y-30`（← SLOP-24，已恢复）、`A11Y-42`（← DS-09…，DS-09 已恢复）、`DS-70`（← SLOP-05，已恢复）、`DS-22`（← RT-09, RT-10，RT-10 已恢复、RT-09 丢失）、`PL-57`（← AND-42，已恢复）、`DS-49`（← DSAD-02，已恢复）。
  - R2A M10 指出并仍未落地：`CP-07`、`DS-07`、`DS-45`、`SLOP-31` 无 `合并记录`；`DS-34` 合并记录缺 `SLOP-12`；`FT-13` 有两条重复合并记录（一行含 `FT-17, PL-12`，一行又写 `PL-12`）。
  - 修订：删除/改写上述 11 条失效合并行，在撤销条目注明「条目已恢复/内容去向」；补齐 M10 的合并记录并合并 FT-13 重复行；保证「缺号去向见附录 A」与正文完全一致。

- **S2 优先级校准与条目实际优先级矛盾（会直接误导排期定级）**
  - 头部新增的「优先级校准」写明「48dp 触控不达标、WCAG AA 对比度/名称不达标统一按 P1；800 行以上拆分类可维护性统一按 P2（除非同时造成功能阻断）」，但存量条目未对齐：`R1F-01`（字幕 WCAG AA 对比度失败，P2）、`A11Y-51`（进度条对比度，P2）、`A11Y-52`（Widget 进度条对比度，P2）、`DS-14`（Hero 主 CTA 非文本对比度，P2）仍为 P2；`PL-61`（48dp 触控，P3）仍为 P3；`ENG-01`/`ENG-02`（937 行 / 845 行拆分）仍为 P1。
  - 修订：二选一并保持自洽——（A）按校准重定级上述条目（`R1F-01`、`A11Y-51`、`A11Y-52`、`DS-14`、`PL-61` → P1，`ENG-01`、`ENG-02` → P2），同步重算汇总表与附录；或（B）在校准中明确存量条目例外/待下一轮对齐，且不得用「统一按」的无例外措辞。R2E 的旧条目定级建议（ENG-01/02/33/46/52、AND-71 等）也仍未按校准口径落定。

- **S3 `AND-01` 与 `PL-09` 直接冲突未裁决**
  - `AND-01`（P1）要求「移除 `MainActivity` 的 `configChanges`」，`PL-09`（P2）要求「补齐 `uiMode|fontScale|locale|layoutDirection|density` 等 configChanges」，两条引用同一行 `AndroidManifest.xml:69`，指令完全相反；R2E 已列为「直接冲突」、R2A-01 也引作必须裁决的示例，但两条正文均无裁决或交叉引用。
  - 修订：按 R2E 建议在两条写入统一结论与依赖（推荐先按 `PL-07` 把播放所有权移出 Activity 组合生命周期 + `AND-09`/`AND-73` 状态恢复，再执行 `AND-01` 删除 `configChanges`；`PL-09` 改写为「主题/字体/语言切换不打断播放」的验收条件而非扩大 `configChanges`），并与 `TV-33` 对齐。

- **S4 正文与通过项仍残留失效引用（指向已删/不存在 ID 或错行）——R2E 20 行清单多数未清理**
  - 条目正文/通过项残留：`CP-32` → `CP-121`（全历史不存在，疑笔误）；`DS-57` → `DS-44`（已并入 `ENG-48`）；`DS-72` 通过项 → `DS-16`（已并入 `DS-05`）；`AND-28` → `AND-50`（已并入 `CP-01`）；`A11Y-56` → `A11Y-46`（已被判定误报撤销的条目，且建议「与 A11Y-46 的减少动效逻辑统一封装」指向不存在逻辑，应删除该句）；`A11Y-66` → `A11Y-61`（已并入 `DS-17`）；`UX-28` → `UX-08/09`（`UX-08` 已并入 `FT-59`，只保留 `UX-09`）；`DSAD-23` → `SLOP-18`（已并入 `DS-35`）；`R1A-04` → `AND-68`（→`AND-48`）、`AND-52`（→`CP-02`）、`PL-29`/`PL-30`（→`CP-01`）；`R1A-05` → `DSAD-17`（→`ENG-48`）且「主清单第 4029-4034 行」已漂移；`R1F-04` → `A11Y-03`（→`DS-08`）；`R1B-04` → `FT-81`（已并入本条）；`R2B-01` → `UX-04`/`FT-69`（已并入 `UX-03`）；`R1A-02`「主清单第 3057 行」、`R1A-06`「主清单第 2493 行」漂移；`R2A-01` 引用 `DS-11`/`AND-69`/`AND-75`/`ENG-38`、`R2A-02` 引用 `R1A-03`（均已删除）。
  - 修订：全部改为现存 ID/当前行号或删除；`R1A-02`/`R1A-06`/`R1A-05` 建议改引「06 域头部」「05 域头部」「07 域头部」而不写易漂移行号。

- **S5 事实与修复范围错误（R1F/R2C/M12 中尚未落地的部分）**
  - `DS-08` 仍写「TalkBack 也把极小的『+』读作无名称符号」，与 `R1F-04`「实际名称为『+』，问题是无动作语义」自相矛盾；`R1F-04` 仍引用已删 `A11Y-03`。需两处同步改为「『+』读作『加号』但不表达添加标签动作（见 R1F-04）」，并删改 `A11Y-03` 引用。
  - `DS-03` 仍写「API 27+ 缺少 `windowLightNavigationBar=false` 与 `colorEdgeEffect` 的限定覆盖」；R1F 已核实 `colorEdgeEffect` 在 `values/themes.xml:102` 的 AmoledBlack 中有定义可正常解析，真实缺口只是 `windowLightNavigationBar=false` 与 `windowSplashScreenBackground`（冷启动白屏）。删除 `colorEdgeEffect` 指控。
  - `DS-14` 仍写按钮与暗底对比「约 1.5–2.8:1」；R1F 实算 alpha 0.55 时仅约 1.32–1.51:1（0.9 底边才到 2.45–2.80:1），需按实算值修正。
  - `DS-18` 仍写 `outline` 对 surface「1.2–1.8:1」；R1F 实算范围 1.27–2.01:1（Amoled 上界），需修正上界。
  - `A11Y-51` 标题、现状与建议仍只写「浅色主题」；R1F 核实 `PlaybackProgressBar` 九套主题在纯白缩略图上全部 <3:1（深色主题 accent 填充同样失败），修复范围须扩到全部主题。
  - `R1C-06` 仍建议「启用 Dependabot 的 `github-actions` 生态自动升级」；`.github/dependabot.yml:20-31` 已配置该生态每周更新（R2C 已核实），应删去该句并保留「固定 40 位 SHA + 版本注释」。
  - `R1C-07` 索引清单只列 `lastPlayedAt`、`isHidden`、`(isFavorite, isHidden)`；R2C 指出 `observeAll/observeFavorites/observeHidden/searchByPattern` 均 `ORDER BY addedAt DESC, id DESC`，还缺 `(addedAt, id)` 索引（以及 `(folderId, relativePath)` 排序取舍说明），需补入建议与迁移。
  - `R1F-02` 未纳入 R2C 指出的纵向手势左右半屏亮度/音量判定（`PlayerGestures.kt:133-136`、`PlayerGestureHost.kt:224-236` 的 `downPosition.x < width/2`）同样未随 RTL 镜像。

- **S6 合并记录声称已合并、但被合并内容未真正转移**
  - `DSAD-16` 合并记录（R2）写已合并 `R1F-05`，但 `R1F-05` 的两处 §9 漂移未写入证据/现状：`docs/design-system.md:324-325` 字体档位写 1.3/1.5/2.0 而真实 UI 四档为 0.9/1.0/1.15/1.3；`:308` 仍写已删除的 Rounded 图标白名单（`AccessibilityGateTest` 现为 AppIcons-only）。
  - `AND-48` 合并记录（R2）写已合并 `R1A-03`，但 `R1A-03` 的 Perfetto / trace_processor 运行时性能取证归档（启动/jank/内存采样，R2E 要求并入验收步骤）未写入现状或优化建议，正文只剩 Macrobenchmark。
  - `ENG-58` 未按 R2A M13 纳入 `docs/design-assets/color-vision-audit.md:3,7`、`docs/design-assets/README.md:21,26-34`、`brand-guidelines.md:30` 的「八套/白名单」漂移；全清单 `color-vision-audit` 0 次引用。

- **S7 证据行号越界仍未修复（R2E 14 条 + 新扫描 1 条）**
  - 仍超文件实际行数：`CP-100`（FolderMessages.kt:60，52 行）、`AND-46`（DynamicShortcutUpdater.kt:97/108，91 行）、`AND-48`（settings.gradle.kts:27-28，24 行）、`AND-71`（android-ci.yml:76，75 行）、`TV-10`（AppWindowInsets.kt:34，32 行）、`TV-20`（MainActivity.kt:380，365 行）、`TV-30`（ScreenLayoutPolicy.kt:56，54 行）、`TV-34`（tv_banner.xml:40，27 行）、`TV-36`（PlayerMediaFileActions.kt:120，97 行）、`UX-43`（PlayerScreenRecording.kt:182/225，177 行）、`COPY-08`（values-en/strings_import.xml:172，62 行；strings_folder.xml:214，173 行）、`RT-20`（app/build.gradle.kts:120，106 行）、`PL-54`（PlayerScreenSessionEffects.kt:739/742，187 行）、`ENG-27`（RecordingLibraryImporter.kt:38-40，36 行）、`ENG-55`（MigrationInstrumentedTest.kt:120，109 行）、`R2A-05`（asset-naming.md:33，25 行）。
  - 修订：按当前 HEAD 重新核对行号或改为文件级/符号级证据。

## 非阻塞备注

- **N1 R2E 部分重叠/拆分建议未执行（计分重复与多点条目仍在，不影响单条正确性）**：`UX-09` 汇总条与 `UX-28`/`FT-43`/`FT-47`/`FT-48` 逐页条并存；`TV-22` 仍含与 `SLOP-25` 重复的队列嵌套滚动；`FT-95` 与 `AND-45` 仍重复录屏通知权限场景；`AND-41` 与 `PL-46` 仍重复 `EXTRA_TITLE` 未使用；`TV-26` 与 `CP-91` 重叠行内嵌套 `IconButton`；`DS-33` 仍含 `PlayerToolChip` 44dp（与 `A11Y-02` 重复）；`CP-74`/`CP-78`/`CP-55` 仍把 `contentType` 与 `AND-51` 汇总条重复计数；未拆分多点条目：`DS-38`、`DS-33`、`TV-24`、`TV-22`、`FT-14`、`DSAD-19`、`AND-45`。
- **N2 R2D 运行时增量修订多数未回填到条目**：`RT-06` 仍写「两条/×2」（R2D 实测 3 条，建议按 `MAX_RECENT` 动态描述）；`AND-38` R2D 运行时验证 contentDescription 完整可读，建议注明「实测可读」或降级/关闭；`RT-15`/`RT-16`/`RT-17`/`RT-22` 的 R2D 补充证据（横屏展开、3 条记录 0.4dp、2.0 拥挤与 `42.7dp` 裁切）未写入；`TV-23` 的 Appearance 焦点边界实测（AMOLED→Follow System Theme 开关→Night Berry）与 `AND-33` 的 widget picker 空白预览实锤未写入。
- **N3 工具/技能火力覆盖与豁免脚注核对结论（无「已装且适用但既无产出也无豁免」的实质遗漏）**
  - `kotlin-lsp` 现已安装完成（`/opt/homebrew/bin/kotlin-lsp`，Homebrew `kotlin-lsp 271.3588.0`），但清单第 70 行仍写「本轮期间仍未完成安装…未纳入本次审计」——事实过时，应改为「已安装；本次只读审计未使用（不产出清单条目），可在后续修复阶段用于 Kotlin 语义诊断」。属说明性缺口，不补条目。
  - 覆盖表仍将 `compose-agent` 与 `jetpack-compose-audit` 列为「规则参考」；附录已注明 `jetpack-compose-audit`「未产出条目」，建议表内同步标注。覆盖表未新增「项目脚本与设计资产」行：`scripts/design-token-audit.py`/`theme-audit.sh`/`release.sh`、`.github/workflows/android-ci.yml`、`docs/design-assets/build_icons.py`、`asset-naming.md` 已被条目或 R2A-04/05 覆盖；`color-vision-audit.md` 零引用见 S6；`docs/design-assets/proposals/` 无引用（目录为设计提案素材，非可执行工具，可接受）。
  - 未使用技能脚注（附录末）已列 16 项并给出「面向 Web 动效/交互或流程型」概括原因；`~/.claude/skills` 66 项中另有 27 项未逐一点名（`alma-*`、`humanizer-zh`、`lieflat-less-ai-tone`、`lixiaolai-writing-dna`、`smyw`、`prototype`、`ui-styling`、`pick-ui-library`、`learn-taste`、`taste-skill`、`ask-emil`、`slides`、`banner-design`、`brand`/`design` 类、`mobile-native`、`obsidian`、`rn-renhua`、`write-swift`、`animate-expo`、`choreograph`、`apple-design`、`ask-sonner` 等），均为 Web/写作/原型预览/其他平台/多代理编排类，不属 Android UI/UX 只读审计适用技能；`product-engineer-skills` 8 个非审计流程技能（`launch-review`、`usability-test-plan`、`user-interviews` 等）与 chrisbanes `sharpen`/`orchestrate`/`model-guidance-watch` 亦为流程型。`break-ui` 等已由脚注豁免。结论：无适用技能缺产出/豁免，仅脚注覆盖范围可补全为逐类说明。
- **N4 R2A-01~03 条目本身存在且足够详细**（含批次清单、冲突/依赖 ID、验收字段与机检示例、锚点目录与优先级速查设计），只是证据仍写「656 条 / 5909 行」并引用已删 ID；执行时以当前 665 条 / 6030 行与现存 ID 为准。
- **N5 清单无独立「非阻塞说明」章节**；复核遗留的说明性问题（含本文件非阻塞备注）建议在最终整合时归档于附录或单独小节。
- **N6 其他小项**：`DS-01` 末句「浅色四套主题均触发」与圆点仅 Paper/Moon/Rose 三套失败的表述略宽；`DS-65` 未纳入 R1F 指出的 `BreadcrumbBar.kt`/`HomeScreen.kt`/`PlayerLockOverlay.kt` 同类过期 L3；`COPY-04` 未补字幕/歌词关联存储与目录浏览偏好；`UX-40` 未明确「每次录制提供麦克风开关并记住」；`R1B-09` 未与 `FT-32` 交叉引用；`PL-48` 未与 `R1B-05` 交叉引用。

## 核对记录

### 1. 条目规模与汇总表机器核对

| 检查项 | 结果 |
|---|---|
| 唯一条目数 | 665（`^## \[ID\]` 解析 665，重复 ID 0） |
| 六字段完整性 | 665/665 均含 `优先级/类别/证据/现状与影响/优化建议/技能依据`，无空值 |
| 前缀实际计数 | A11Y 46、AND 57、COPY 27、CP 78、DS 59、DSAD 12、ENG 49、FT 82、PL 55、R1A 5、R1B 14、R1C 8、R1D 1、R1F 4、R2A 5、R2B 8、R2C 7、RT 17、SLOP 21、TV 35、UX 75 |
| 汇总表逐行一致性 | 20 行来源的条目数与 P0–P3 分布全部与正文一致；合计 665 = P0 7 + P1 99 + P2 350 + P3 209 |
| 检查通过项级别 | 9 处 `### 检查通过项`；`## 已确认通过项` 仅 1 处（DS 域内，不含 `## [` 条目，不干扰解析） |
| 缺号说明 | 头部第 7 行有「缺号即已被合并或撤销，去向见附录 A」；但附录 A 存在 11 条失效合并行与 5 处合并记录缺口（见 S1） |

### 2. 前两轮复核逐份处置对照

| 复核 | 新增条目处置 | 修订/结构处置 | 仍未处理（归类） |
|---|---|---|---|
| R1A 工具覆盖 | 6 条中 R1A-03 并入 AND-48，余 5 条在正文 | 格式统一、前缀列、AND-30 路径、ENG-19/AND-71/ENG-02/A11Y-38 数字、RT-20、DS-11/A11Y-25 与 RT-01/02 矛盾均已处理 | R1A-03 转移缺 Perfetto 细节（S6）；工具表虚标/项目资产行部分（N3）；R1A-04/05 引删 ID 与漂移行号（S4） |
| R1B UX/功能 | 14 条全部在正文（R1B-12 合并 R1C-08） | RT-20、FT-81→R1B-04、AND-66→R1B-05、COPY-03→FT-71、FT-106→A11Y-55 等已合并/修订 | COPY-04 范围、UX-40、PL-10 交叉引用等细节部分（N6）；R1B-09 交叉 FT-32 缺（N6） |
| R1C 代码平台 | 9 条中 R1C-08 并入 R1B-12，余 8 条在正文 | ENG-19 251、AND-71 68、CP-42→ENG-02 48 参数、重复合并已落地 | R1C-06 Dependabot 句过期、R1C-07 缺 addedAt 索引（S5）；行号越界（S7） |
| R1D 运行时 | R1D-01 在正文 | RT-01/02/10/16/17/20/21/23、AND-14 复核修订已写入 | RT-09 丢失 → R3D-01；RT-15/RT-22 等未回填（N2）；RT-06 数量（N2） |
| R1E 去重质量 | 无新增 | 122 簇合并大体执行；结构性建议由 R2A-01~03 承接 | 部分重叠/拆分未执行（N1）；合并记录缺口（S1）；R1F/DS-08 冲突（S5） |
| R1F 设计无障碍 | 5 条中 R1F-05 并入 DSAD-16，余 4 条在正文 | A11Y-46/47 撤销、A11Y-38 修正、DS-12/DS-63/DS-65/DS-72 部分修订 | R1F-05 细节未转移（S6）；DS-03/DS-14/DS-18/A11Y-51 事实未修正、DS-08/R1F-04 矛盾（S5）；R1F-02 缺纵向手势（S5） |
| R2A 闭环工具 | 5 条全部在正文（R2A-01~05） | M1–M9、M11、M15 已处理；M17 优先级校准已新增文本 | M10 合并记录缺口（S1）；M12 部分证据未改（S5）；M13 未做（S6）；M14 清理不彻底（S4）；M16 部分（N3）；M17 校准与条目冲突（S2） |
| R2B UX 再检 | 8 条全部在正文 | R1B-12/R1C-08 合并、R1B-04/FT-81 合并；UX-03 设置分支由 R2B-01 覆盖 | R1F-01 升 P1 未执行（S2）；UX-03 合并记录未指向 R2B-01（N6） |
| R2C 代码设计 | 7 条全部在正文 | R1C-08/R1B-12 合并等重复处理 | DS-08 措辞、R1F-04 引删 ID、R1F-05 细节、R1A-05 引用、R1C-06、R1C-07、R1F-02 均未处理（S4/S5/S6） |
| R2D 运行时增量 | 无新增 | RT-01/02 根因与 R1D 结论一致（可沿用） | RT-06/AND-38/RT-15/16/17/22/23/AND-33 补充未回填（N2） |
| R2E 质量终检 | 无新增（其 14 簇合并均执行） | 14 条明确重复合并已全部落地（R1B-12/04/05、DSAD-16、AND-48、CP-82、AND-53、PL-04、FT-16、CP-68、DS-32、PL-31、DSAD-19、DS-31 均有「合并记录（R2）」）；ENG-02 48、A11Y-38 倍率、来源标题已修 | 20 行失效引用多数仍在（S4）；15 条目行号越界（S7）；优先级建议未执行且校准冲突（S2）；拆分/部分重叠未执行（N1）；R1F-05 转移缺（S6） |

### 3. 工具/技能与项目资产覆盖核对

- 已安装：`~/.claude/skills` 66 项；`~/.claude/plugins/cache` 含 chrisbanes-skills、material-3-skill、compose-expert、compose_skill（compose-agent/jetpack-compose-audit）、product-engineer-skills（15 技能，7 个审计技能已用）、unslop-anything、claude-plugins-official（superpowers/chrome-devtools/frontend-design 等，不适用 Android 只读审计）。
- 项目资产：`scripts/design-token-audit.py`、`scripts/theme-audit.sh`、`scripts/release.sh`、`.github/workflows/android-ci.yml`、`docs/design-assets/contrast-matrix.md`、`build_icons.py`、`asset-naming.md` 均有条目或条目证据覆盖；`docs/design-assets/color-vision-audit.md` 0 引用（S6）；`brand-guidelines.md` 仅 1 次（R2A-05 证据），未纳入 ENG-58（S6）。
- 豁免脚注：`break-ui`、`emil-design-eng`、`review-animations`、`improve-animations`、`find-animation-opportunities`、`interrupt-ui`、`gestures`、chrisbanes 流程型 8 项、`jetpack-compose-audit` 已在附录点名；`android-benchmark-comparison` 在表内注明不适用；`kotlin-lsp` 安装状态说明过时（N3）。未发现已安装且适用、但既无条目产出也无豁免说明的 Android 审计技能/工具。

### 4. 可执行结构核对与最终结论

| 结构项 | 状态 |
|---|---|
| 优先级校准 | 有独立小节，但与多条存量优先级矛盾（S2），且未给出存量例外口径 |
| 批次 / 验收 / 导航 | 未落为独立章节；R2A-01、R2A-02、R2A-03 三条治理条目均在正文且内容足够详细可执行（N4：其中数字/引用略陈旧） |
| 缺号说明 | 头部有说明；附录 A 的合并去向表存在 11 条失效行与合并记录缺口（S1） |
| 汇总计数 | 665 条与 21 前缀、P0–P3 分布逐行一致，六字段齐全，无重号（通过） |
| 非阻塞说明 | 无独立章节（N5） |

**结论：当前不能直接作为后续派工的唯一入口。** 需先补入 `R3D-01`，并完成 S1–S7 实质修订（至少 S1 附录一致性、S2 优先级自洽、S3 冲突裁决、S4 失效引用、S5 事实/范围错误）；其余 N1–N6 为可随批次处理的质量项。完成上述修订后，清单具备批次/验收/导航治理条目 + 缺号与汇总机制，可作为唯一派工入口。
