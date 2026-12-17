# 第 3 轮-C 独立复核（平台 / 设计 / 代码 / 无障碍 · 最终确认）

VERDICT: NEEDS_ADDITIONS

> 复核日期：2026-12-17 · 基线：`b4a7e61` / v0.8.9 · 只读复核，未改动源码/配置/主清单。
> 范围：主清单 `docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md`（665 条）、`app/src/main/java`、`app/src/main/res`、`AndroidManifest.xml`、`app/build.gradle.kts`、`.github/workflows/android-ci.yml`、`.github/dependabot.yml`、`scripts/release.sh`、`build/checklist-runtime/`。
> 方法：按 chrisbanes（compose-state-and-effects / compose-focus-navigation / compose-performance / kotlin-concurrency-and-flow / simplify-changes）、官方 Android（adaptive / edge-to-edge / glance-appwidget-updates-and-memory / navigation-event / jetpack-compose-performance / anr-audit-and-fix / testing-setup）、material-3、accessibility-audit、design-system-adoption、compose-expert 对照源码逐项核验；独立扫描前先按关键词 grep 主清单确认是否重复。

## 新增条目

无。

- 本轮独立扫描未发现达到「必须补充」门槛的新优化点。
- 唯一新候选（P3 可选增强）自适应图标缺 Android 13+ `<monochrome>` 层，已按判定标准列入「非阻塞备注」N3，不计入新增条目。

## 实质修订

### R3C-M1（阻塞执行）`PL-09`、`TV-33` 与 `AND-01` 对同一行 Manifest 给出互斥方案，终稿未裁决

- 证据：`app/src/main/AndroidManifest.xml:69`。`AND-01`（P1）要求「删除 `configChanges`」；`PL-09`（P2，第 3910 行）要求「补齐 `uiMode|fontScale|locale|layoutDirection|density|keyboard|navigation` 等 configChanges」；`TV-33`（P2，第 2009 行）要求「补充 `keyboard|navigation|uiMode` 到 configChanges」。第 2 轮-E 已明确标为「直接冲突而非普通重复」，终稿仅在 `R2A-01` 证据里写了「互斥」，三条正文仍未改写。
- 建议：以 `adaptive` 技能和 `AND-01` 为准统一裁决——
  - `PL-09`：删除「补齐 configChanges」；改写为「播放与 UI 状态不得依赖 Activity 组合生命周期」的验收条件（依赖 `PL-07` 把播放所有权移出 Activity + `AND-09` 状态 `rememberSaveable`/ViewModel），并注明「`configChanges` 裁决见 AND-01」。
  - `TV-33`：删除「补充 `keyboard|navigation|uiMode` 到 configChanges」；改写为「外接键盘/遥控器导致标准重建后，按 `AND-01` + `AND-09` 恢复播放器 UI 状态」。
  - 在 `AND-01` 现状或建议句末补「`PL-09`/`TV-33` 的 configChanges 诉求以本条裁决为准」。

### R3C-M2 `DS-08` 与 `R1F-04` 相互矛盾，且 `R1F-04` 引用已合并删除的 `A11Y-03`

- 证据：`DS-08`（第 145 行起）现状写「TalkBack 也把极小的「+」读作无名称符号」；`R1F-04`（第 5709 行起）现状写「「+」芯片读作「加号，按钮」…`A11Y-03` 只处理热区，`DS-08` 将其描述为「无名称符号」不准确」；`A11Y-03` 已并入 `DS-08`（附录 A 合并记录）。第 2 轮-C 已提修订但未落地。
- 建议：`DS-08` 现状删去「TalkBack 也把极小的「+」读作无名称符号」，改为「「+」被读作「加号」但不表达添加标签动作（见 R1F-04）」；`R1F-04` 把「`A11Y-03` 只处理热区」改引「`DS-08` 只处理热区」，并删除对 `DS-08` 的错误指控。

### R3C-M3 `R1C-06` 优化建议包含已落地事项（Dependabot）

- 证据：`R1C-06`（第 5652 行）建议「启用 Dependabot 的 `github-actions` 生态自动升级」；`.github/dependabot.yml:20-31` 已配置 `package-ecosystem: "github-actions"` 每周更新；清单第 5435 行自己也写明「Dependabot 已配置 Gradle 与 GitHub Actions 每周更新」。第 2 轮-C 已提修订但未落地。
- 建议：删除该句，仅保留「全部 `uses` 固定为 40 位 commit SHA 并保留版本注释 + runner 固定版本化标签」，可注明「由已有 Dependabot github-actions 配置持续提交 SHA 升级 PR」。

### R3C-M4 `R1C-07` 索引迁移清单遗漏两个实际排序索引

- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaItemDao.kt:19-32,69-74`：`observeAll`/`observeFavorites`/`observeHidden`/`searchByPattern` 均 `ORDER BY addedAt DESC, id DESC`；`observeByFolder` `ORDER BY relativePath`；`MediaItemEntity.kt:27-30` 仅有 `uri` 唯一索引与 `(folderId, parentPath)`（不能服务 `ORDER BY relativePath`）。`R1C-07` 建议只列 `lastPlayedAt`、`isHidden`、`(isFavorite, isHidden)`。第 2 轮-C 已提修订但未落地。
- 建议：在 `R1C-07` 优化建议与迁移 5→6 中补 `(addedAt, id)` 与 `(folderId, relativePath)` 两个索引；`(addedAt, id)` 与 `R2C-01` 互相注明同一索引避免重复建；`EXPLAIN QUERY PLAN` 断言覆盖上述 5 条查询。

### R3C-M5 `R1F-02` RTL 手势范围只含横滑与双击，遗漏纵向左右半屏

- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt` 纵向手势按 `downPosition.x < width/2` 固定左半屏亮度、右半屏音量，不读 `LocalLayoutDirection`；`R1F-02` 现状仅提横向滑动 seek、双击快进/快退与 HUD 图标。第 2 轮-C 已提修订但未落地。
- 建议：在 `R1F-02` 现状与建议补「纵向手势左右半屏判定同样固定未镜像，需随 RTL 翻转或在条目内明确产品决定保持左亮右音」；补测试断言。

## 非阻塞备注

- N1 行号与旧 ID 漂移：`R1A-02` 引用的「主清单第 3057 行」实为 2564；`R1A-05`「4029-4034 行」实为 3444 起；`R1A-06`「2493 行」实为 2159；`R1A-05` 仍引已并入 `ENG-48` 的 `DSAD-17`；若干条目「复核补回/来源」保留已合并 ID（如 `A11Y-49`、`AND-68`、`PL-29`、`FT-22`、`DSAD-17`）。属可追溯性与行号漂移，不影响执行方向，可顺手批量替换。
- N2 部分重叠簇未合并（第 2 轮-E 建议为「部分重叠/建议改写」而非精确重复，终稿保留计分）：`AND-51`（全仓 contentType 汇总）↔ `CP-53`/`CP-74`/`CP-78`/`CP-55`（各自含 contentType 子项）；`UX-09`（撤销不统一汇总）↔ `UX-28`/`FT-43`/`FT-47`/`FT-48`；`AND-45` ↔ `FT-95`（录屏通知权限）；`AND-41` ↔ `PL-46`（`EXTRA_TITLE`）；`DS-33` ↔ `A11Y-02`（44dp 工具芯片）。派工时以汇总条为锚点，子条只保留各自独立子项即可，避免重复计分。
- N3 新候选（P3，可选增强，未达新增门槛）：`app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`（6 个 adaptive-icon：默认/反色/黑框及 round）均无 Android 13+ `<monochrome>` 层，Material You 启动器无法随壁纸取色；主清单 `grep -i "monochrome|主题图标|单色图标"` = 0。建议为三套图标补 `<monochrome>` 引用单色前景层，并随 `AppIconManager` 别名切换验证；如需立项按 P3 记。
- N4 独立扫描已确认无需新增的验证项：`NetworkMediaPolicy.kt:114` 明确拒绝 `http://`（仅 HTTPS），清单无需 `cleartext`/`networkSecurityConfig` 条目；`allowBackup="false"` 与内置备份一致；`locales_config.xml`（zh-CN/en）与 `values`/`values-en` 一致；Widget `previewLayout/previewImage` 与裸 dp 已被 `AND-33` 覆盖；静态快捷方式图标已由 `AND-46` 覆盖；`PlaybackService`（`foregroundServiceType="mediaPlayback"`）与 `ScreenRecordingService`（`mediaProjection|microphone`）权限与类型齐备；九套 `Theme.OneFrame.Splash.*` 与 `MainActivity.startupThemeStyle()` 一一对应；`values-v27`/`values-v31` 除 `AmoledBlack` 外均有正确覆盖（与 `DS-03` 一致）；`ic_notification_oneframe.xml` 为纯白 alpha 矢量，作小图标合规；`gradle-wrapper.properties` 8.11.1 与 CI SHA 问题由 `ENG-34`/`R1C-06` 覆盖。
- N5 结构与计数脚本核验通过：正文 665 条、`grep '^## \['` 计数 665、无重复 ID、P0=7 / P1=99 / P2=350 / P3=209 与汇总表一致；抽查 30 条证据路径全部存在（含 `build/checklist-runtime/17-search-empty.audit.json` 的 `text-field missing-name @e27`）。

## 抽查范围

共抽查 **30 条**（P0 全部 7 条、P1 15 条、P2/P3 8 条），覆盖 UI/无障碍/平台/工程/TV/播放器/Widget/数据层；另全量结构脚本核验 665 条。

| 条目 | 优先级 | 源码/证据复核 | 结论 |
|---|---|---|---|
| AND-59 | P0 | `OneFrameApplication.kt:18-23`、`AppContainer.kt:31-59` 同步构造数据库/PlaybackEngine/UpdateManager | 成立（静态推断，待实测） |
| AND-60 | P0 | `ScreenRecordingService.kt:52,69-79,375` mainHandler 主线程 stop/prepare | 成立（静态推断，待实测） |
| TV-01 | P0 | `PlayerScreenEffects.kt:199-237` 自动隐藏 key 不含焦点/`interactionTick` | 成立 |
| TV-02 | P0 | `PlayerScreenLayout.kt:107-114,222-235` 仅根 `FocusRequester`，控制层无初始焦点 | 成立 |
| TV-03 | P0 | `ui/home`、`ui/history` 无 `requestFocus`（仅弹窗内） | 成立 |
| UX-02 | P0 | `FolderScreen.kt:187,324` → `FolderViewModel.resetSelectedWatched` 直接写库无确认/撤销 | 成立 |
| UX-03 | P0 | `SettingsBackupSection.kt:185-231` 解码后直接 `importLibraryBackup` | 成立 |
| AND-01 | P1 | `AndroidManifest.xml:69` `configChanges=...` | 成立（与 PL-09/TV-33 冲突见 M1） |
| AND-13 | P1 | Manifest 无 `windowSoftInputMode` | 成立 |
| AND-41 | P1 | `PlaybackService.kt:61-67` `startService` 包 `runCatching`；Widget 调用 | 成立 |
| AND-54 | P1 | `HomeViewModel.kt:113`、`FolderViewModel.kt:248` `stateIn` 无 `flowOn(Default)` | 成立 |
| DS-03 | P1 | `values-v27/themes.xml`、`values-v31/themes.xml` 均无 `AmoledBlack` | 成立 |
| DS-07 | P1 | `Theme.kt:105-121` 仅 `LocalIndication`；M3 Surface/TextButton 不消费 | 成立 |
| SLOP-01 | P1 | `PlayerControls.kt:395,424` `primaryBackground = Color.White`，浅色仅 outline 描边 | 成立 |
| CP-01 | P1 | `PlayerScreen.kt:424-457` 进度快照直写 `ui.currentPositionMs` 等组合状态 | 成立 |
| CP-09 | P1 | `PlayerRoute.kt:47-91` `AnimatedContent` 内容读外层 `state/loadErrorMessage` | 成立 |
| A11Y-07 | P1 | `FolderTagDialog.kt:142-158` 多选 `ChoiceChip` 未改角色（默认 RadioButton） | 成立 |
| A11Y-38 | P1 | `Theme.kt:97-102` 系统×应用倍率直接相乘，clamp 0.8–1.4 | 成立 |
| DSAD-02 | P1 | 脚本复算：主题外含数字 `.dp` **240** 行、`48.dp` **87** 处，与条目一致 | 成立 |
| PL-01 | P1 | `PipModeState.kt:27-29` 仅 `onPictureInPictureModeChanged` 写入 | 成立 |
| PL-02 | P1 | `PlayerViewModel.kt:230-237` `recordPosition` 用 `_uiState.value.item` | 成立 |
| PL-05 | P1 | `PlaybackEngine.kt:302-330,359-365` 追加 `existing + subtitleConfig`，移除只删最新 | 成立 |
| PL-08 | P1 | `ContinueWatchingWidgetProvider.kt:148-175` 直接 `engine.prepareAndPlay` | 成立 |
| FT-01 | P1 | `ImportViewModel.kt:171-180` `viewModelScope.launch { importFolders }` | 成立 |
| ENG-42 | P1 | `scripts/release.sh:55-58` 找不到 apksigner 继续发布 | 成立 |
| RT-01 | P1 | `build/checklist-runtime/17-search-empty.audit.json` 存在 `missing-name @e27` | 成立 |
| AND-33 | P2 | `xml/widget_continue_watching_info.xml` 裸 dp 且无 previewLayout/previewImage | 成立 |
| R2C-04 | P2 | `PlayerSeekPreview.kt:56-58,205-213` onDispose 主线程 `retriever.release()` 无锁 | 成立 |
| R2C-07 | P2 | `SearchScreen.kt:132-140` `LaunchedEffect(Unit)` 无条件 requestFocus + show | 成立 |
| R1C-06 | P3 | `.github/workflows/android-ci.yml:26-67` 均 `@v4/@v3`；`.github/dependabot.yml:20-31` 已配 github-actions | 成立，建议已过期（见 M3） |

### 重复/矛盾核查摘要

- ID 唯一性：`grep '^## \[' | sort | uniq -d` 无重复；汇总表 665 与正文一致。
- 实质冲突 1 处：`AND-01` ↔ `PL-09`/`TV-33`（`configChanges` 删除 vs 补齐，见 M1）。
- 描述矛盾 1 处：`DS-08` ↔ `R1F-04`（见 M2）。
- 过期建议 1 处：`R1C-06`（见 M3）。
- 索引/范围不完整 2 处：`R1C-07`（见 M4）、`R1F-02`（见 M5）。
- 其余为部分重叠（N2）与行号/旧 ID 漂移（N1），不构成实质误导。
- 结论：主清单整体准确、证据扎实、计数一致；但第 2 轮-C/2 轮-E 的 5 项实质修订未落地，其中 `configChanges` 三条互斥方案会直接误导执行，需先修订后再进入修复排期。
