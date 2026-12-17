# 第 3 轮-B 独立复核（最终确认轮）：UX / 代码抽查与整合完整性（2026-12-17）

> 复核对象：`docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md`（665 条）
> 代码基准：`b4a7e61` / v0.8.9；只读源码/资源/测试与主清单，未运行 Gradle/构建/模拟器，未修改源码、配置与主清单。
> 方法：脚本解析全部 665 条核对汇总与优先级；抽查 About/Update/Recording/Equalizer/Subtitles/Lyrics/Queue/A-B/M3U/Shortcuts/Tile/DeepLink/RTL/i18n/进程恢复/无障碍文案/帮助引导相关源码与资源，并逐项 grep 主清单确认唯一性；回查第 2 轮复核报告（`docs/backlog/audits/uiux-checklist-reviews/round2/`）列出的修订项是否真正落地。

VERDICT: NEEDS_ADDITIONS

## 新增条目

无

（抽查未发现需要新增条目的真实 UX 遗漏：上述功能域的新候选点均已由现有条目覆盖，逐项去重结果见「抽查范围」。本次 NEEDS_ADDITIONS 触发依据为判定标准中的「错误到会误导执行」——第 2 轮已确认的实质性修订未落地，且第 2 轮去重后正文残留悬空 ID 与优先级自相矛盾，见「实质修订」。）

## 实质修订

| # | 条目 / 位置 | 问题（会误导执行） | 建议修法 |
|---|---|---|---|
| 1 | `A11Y-51`（L2364） | 标题/现状仍写「浅色主题 PlaybackProgressBar 白色填充」，但 `MediaBadges.kt:58-65` 深色主题用 `appColors.accent`；R1F 实测九套主题全部 <3:1（ZincDark/Amoled 1.04、InkGilt 2.22、NightBerry 2.45、Pine 2.95；轨道 White 24% 叠白 1.34:1）。只改浅色会留下深色不达标 | 标题与现状改为「全九套主题」不达标并补深色数值；建议同时覆盖 `appColors.accent` 填充分支；同步标题「浅色主题」→「全主题」 |
| 2 | `DS-03`（L99-106） | 现状称「API 27+ 缺少 `windowLightNavigationBar=false` 与 `colorEdgeEffect` 的限定覆盖」；实际 `values/themes.xml:99-103` 的 `Theme.OneFrame.AmoledBlack` 已定义 `colorEdgeEffect`，缺的是 v27 继承 `Theme.OneFrame` 的 `windowLightNavigationBar=true` 与 v31 `windowSplashScreenBackground`（`values-v27/themes.xml:2-10`、`values-v31/themes.xml:2-10` 已设置亮色值） | 现状/证据改为「缺 v27 `windowLightNavigationBar=false` 与 v31 `windowSplashScreenBackground=@color/startup_amoled_black`（v31 父主题默认 `@color/app_background` 亮白）」；删除「缺 colorEdgeEffect 限定覆盖」 |
| 3 | `DS-14`（L188）、`DS-18`（L214） | 数值与 R1F 实算不符：DS-14 写「1.5–2.8:1」，实际约 1.32:1；DS-18 写「1.2–1.8:1」，实际 1.27–2.01:1 | 按 R1F 实测回填数字（DS-14 约 1.32:1；DS-18 1.27–2.01:1），避免评审按错误范围判断严重度 |
| 4 | `A11Y-56`（L2397-2402） | 优化建议仍写「与 A11Y-46 的减少动效逻辑统一封装」，`A11Y-46` 已被 R1F 判为误报并撤销（Compose 自动适配系统动画缩放），照做会引入不必要/错误的减少动效封装 | 删除 A11Y-46 引用；改为「转场时长/方向读取 `LocalLayoutDirection`，动画缩放交给系统 `animator_duration_scale` 自动适配」；全量 grep 清理 A11Y-46/47 残留引用 |
| 5 | `CP-32`（L831-839） | 优化建议引用不存在的 `CP-121`（「见 CP-121 槽位」），主清单 665 条无此 ID | 删除该括号或改为具体实现说明（如「焦点请求 key 设为主按钮/状态变化值」） |
| 6 | `R2A-01`（L5720-5725） | 证据与优化建议批次 4 引用已删除/已合并 ID：`AND-69`、`AND-75`、`DS-11`、`ENG-38`（现分别由 `ENG-37/ENG-50`、`ENG-40`、`A11Y-21~24/26`、`AND-71` 承接，见附录 A 撤销列表）；会让人找不到对应条目而漏排测试门禁 | 证据中 `DS-11` 改 `A11Y-21~24/26`（输入框语义）；批次 4 改为 `ENG-37`/`ENG-39`/`ENG-40`/`ENG-50`/`AND-71`/`ENG-48`/`ENG-49`；批次 2「输入框语义」补 `A11Y-21~24/26` |
| 7 | 正文残留悬空 ID 引用（去重/撤销后未回写） | A11Y 域「检查通过项」（L2487）→`A11Y-61`（已并入 `DS-17`）；DS 域「已确认通过项」（L586）→`DS-16`（已并入 `DS-05`）；DSAD 域「检查通过项」（L3662）→`SLOP-18`（已并入 `DS-35`）；`DS-57`（L499）→`DS-44`（已并入 `ENG-48`）；`AND-28`（L1426）→`AND-50`（已并入 `CP-01`）；`AND-14`（L1346）→`SLOP-15`（已并入自身）；`UX-28`（L2709）→`UX-08`（已并入 `FT-59`，`UX-09` 仍存在）；`R1B-04`（L5518-5519）→`FT-81`（已并入自身）；`R1A-04`（L5465-5466）→`AND-68`/`AND-52`/`PL-29`/`PL-30`（现 `AND-48`/`CP-01`/`CP-02`）；`R1A-05`（L5473）→`DSAD-17`（现 `ENG-48`）；`R1F-04`（L5713）→`A11Y-03`（现 `DS-08`）；`DS-45`（L428 合并补回）→`DSAD-18`（现 `DS-03`） | 按括号内替代 ID 批量更新，或删除已撤销引用；保留合并记录与「复核补回（来源 X）」中的来源 ID 作为历史指针可加「已并入」标注避免误检索 |
| 8 | 优先级校准自相矛盾：`R1F-01`（P2）、`A11Y-51/52`（P2）、`DS-14/DS-18`（P2）、`PL-61`（P3，且为 `DS-35`/`DS-13`/`A11Y-02` 的重复汇总条） | 头部「优先级校准」（L16-20）写「48dp 触控不达标、WCAG AA 对比度/名称不达标统一按 P1」；但 `R1F-01` 为 WCAG 1.4.3 文本对比不达标仍 P2，`PL-61` 明确写「低于 48dp 最小目标」仍 P3 且与三个 P1 条目重复计数；执行者按校准规则会质疑口径或重复排期 | 二选一并全表一致：①`R1F-01` 升 P1、`PL-61` 删除或并入 `DS-35`/`DS-13`/`A11Y-02` 并标注「聚合索引不单独计分」；②或把校准文案限定为「WCAG 1.4.3 文本对比与 48dp 触控的统一/聚合条不重复计分，非文本 3:1（1.4.11）按 P2」并说明聚合条例外 |
| 9 | `UX-03`（L2520-2528） | 合并记录写「已合并去重重复条目 FT-69, UX-04」，但正文与证据只覆盖媒体库备份（`SettingsBackupSection.kt:185-231`）；设置备份覆盖分支已单列为 `R2B-01`。现状会让派工误以为 `UX-03` 同时包含设置备份，导致重复实现或漏看 `R2B-01` | 合并记录改为「已合并 FT-69（媒体库分支）；设置备份覆盖无确认分支见 R2B-01」，或在正文补一行交叉引用；同步 `R2B-01` 证据里对「原 UX-04 丢失」的措辞 |

## 非阻塞备注

- `TrackSelectionSheet.kt:195-199` 外挂字幕已附加时按钮仍写「选择字幕文件」（`player_pick_subtitle_file`），而歌词已切换为「更换歌词文件」（`player_change_lyrics_file`）；建议统一为已附加时显示「更换字幕文件」（P3 文案一致性，可由现有 COPY 类条目顺带处理）。
- 主清单 A11Y 域「检查通过项」（L2485）称「UI 代码未发现硬编码中文文案」，略过度：`HistoryEntryActions.kt:17-20,48-56`、`FolderPlaylistImporter.kt:41-44,94-102`、`FolderUiState.kt:52-53,62-88`、`ImportComponents.kt:176-178`、`HistoryMessages.kt:54,62`、`FolderMessages.kt:15` 仍有仅测试/兼容使用的中文常量与默认参数；运行时已走资源（`HistoryMessage.Localized*`/`FolderMessage.Localized*`）。现有 `ENG-08`/`CP-52`/`CP-69` 只覆盖 3 处，后续可合并清理并补「UI 包禁止中文字面量」门禁（与 `DS-41` 同根）。
- `COPY-04` 建议补全本地存储清单：外挂字幕关联 `subtitle_associations` 与外挂歌词关联 `lyrics_associations` 两个 SharedPreferences 文件（`SubtitleAssociationStore.kt`、`LyricsAssociationStore.kt`）也保存了文件 URI 与语言元数据，属隐私说明范围。
- `UX-40` 建议可补 R1F 提到的「每次录制提供麦克风开关并记住选择」，与「拒绝后记住偏好」合并成完整交互。
- `FT-32` 标题写「限定当前文件夹」，实现按 `uiState.allItems`（当前导入文件夹全部媒体，含子目录，`FolderPlaylistImporter.kt:138`、`FolderUiState.kt`）匹配；建议措辞改为「当前导入文件夹（含子目录）」并在确认弹窗文案同步。
- `A11Y-11` 证据只列 `SpeedSheets.kt:204/208`（倍速预设），同文件速度作用域芯片行（`:121-139`，Row 内两个 ChoiceChip）同样缺 `selectableGroup`，可一并纳入修复范围。
- `R2B-01` 证据/现状仍以已删除的 `UX-04`/`FT-69` 作历史叙述（「原 UX-04 设置分支在合并进 UX-03 时从正文丢失」），在 `UX-03` 修订后可简化为指向 `UX-03` 的交叉引用，避免误导搜索旧 ID。
- 已核对无问题项（供追溯）：665 条总数与汇总表逐前缀一致（DS 59、CP 78、AND 57、TV 35、A11Y 46、COPY 27、UX 75、DSAD 12、SLOP 21、RT 17、PL 55、FT 82、ENG 49、R1A 5、R1B 14、R1C 8、R1D 1、R1F 4、R2A 5、R2B 8、R2C 7）；优先级合计 P0 7 / P1 99 / P2 350 / P3 209 与表一致；中英 string key 各 1232 完全对齐且 `values-en` 无中文残留；`IconButton(` 41 处、`PaletteContrastTest` 只对 `Color.Black` 校验、`PlayerControls.kt:215` 40dp、`values-v27/v31` 无 `AmoledBlack`、`PlayerScreen.kt:549` 录屏入口不区分 `isVideo` 等抽查证据均成立。

## 抽查范围

- **清单与复核报告**：主清单全文（结构、汇总表、优先级校准、全部 665 条标题与字段、复核补充、附录 A）；`docs/backlog/audits/uiux-checklist-reviews/round1/round1-F-design-a11y.md`、`round2/round2-A-closure-tools.md`、`round2/round2-B-ux.md`；主清单与代码/资源交叉核验脚本（条目解析、悬空 ID 扫描、中英 key 对齐、CJK 泄漏扫描）。
- **About / Update**：`ui/about/AboutScreen.kt`、`ui/update/UpdatePrompt.kt`、`ui/update/UpdateErrorMessages.kt`、`update/UpdateManager.kt`（`startInstall`/`onHostResumed`）、`values*/strings_update.xml`、`values/strings.xml` 隐私文案；覆盖核对 UX-47、COPY-02/04/05/06、FT-71/79/80/82/83/84、R1B-02/03/04/12、R2B-01/08、UX-03 等；未发现新条目。
- **Recording**：`ui/player/PlayerScreenRecording.kt`、`recording/ScreenRecordingService.kt`、`ScreenRecordingNotifications.kt`、`ScreenRecordingState.kt`、`RecordingLibraryImporter.kt`、`RecordingLibraryImportPolicy.kt`、`PlayerScreen.kt:535-560`；覆盖核对 UX-40/41/42/43、PL-36/37/38/42/68/69、FT-96、AND-60、R2B-07 等；未发现新条目。
- **Equalizer / Volume / Speed / Brightness / SleepTimer**：`PlayerEqualizerActions.kt`、`VolumeSheets.kt`、`SpeedSheets.kt`、`BrightnessTimerSheets.kt`、`PlayerSettingsSheet.kt`、`domain/AudioEqualizerPolicy.kt`；覆盖核对 PL-17/48、R1B-05、A11Y-11/13/02、CP-97、DS-33、UX-74 等；未发现新条目。
- **Subtitles / Lyrics / Queue / A-B**：`PlayerExternalSubtitle.kt`、`PlayerLyrics.kt`、`TrackSelectionSheet.kt`、`QueueSheet.kt`、`QueueItemRow.kt`、`QueueAbRepeatSection.kt`、`PlayerAbLoopActions.kt`、`PlayerAudioLayout.kt`、`domain/AbRepeatPolicy.kt`、`domain/SubtitleFilePolicy.kt`、`LyricsPolicy.kt`；覆盖核对 UX-66/67、PL-04/05/13/22/23/27/28/50/67、A11Y-57/58、FT-97/98/99/100/103、R1B-13 等；仅记录字幕按钮文案与 `selectableGroup` 备注，未单列新条目。
- **M3U**：`domain/M3uPlaylistPolicy.kt`、`ui/folder/FolderPlaylistImporter.kt`、`FolderPlaylistImportDialog.kt`、`FolderPlaylistExporter.kt`、`HistoryExportAction.kt`、`values-en/strings_folder.xml` 与 `strings_history.xml`；覆盖核对 FT-31/32/33、COPY-20、R1B-09、ENG-08、UX-28 等；未发现新条目。
- **Shortcuts / Tile / DeepLink / 外部打开 / 进程恢复**：`system/PlaybackTileService.kt`、`domain/TileStatePolicy.kt`、`domain/DeepLinkPolicy.kt`、`domain/DynamicShortcutPolicy.kt`、`ui/navigation/DynamicShortcutUpdater.kt`、`ui/navigation/AppNavHost.kt`（深链/外部队列/继续观看快捷方式/导入结果）、`MainActivity.kt`（onNewIntent/onResume/onStop/启动主题）；覆盖核对 UX-63/64、FT-43/88/91、PL-43、R1B-06、R2B-02/03、R2C-02、AND-22/46、ENG-04 等；未发现新条目。
- **RTL / i18n / 无障碍文案 / 帮助引导**：`values/strings*.xml` 与 `values-en/strings*.xml` 全量键集与 CJK 扫描（14 文件、1232 key 完全一致）；`ui/components/HighlightedText.kt`、`PlayerShareText.kt`、`ImportComponents.kt`（`folderSelectionStateDescription`）、`HistoryMessages.kt`、`FolderUiState.kt`、`FolderTitleController.kt`、`TagsFeedback.kt`、`SettingsCacheSection.kt`、`SettingsLibraryStatsSection.kt`；覆盖核对 A11Y-55/56、R1F-02、COPY-01/05-10、FT-117、R1B-03、CP-52/69、ENG-08 等；未发现新条目。
- **未执行**：未运行 Gradle / 单元测试 / 仪器测试 / 模拟器；Widget、TV D-pad 与真实设备录屏行为未实测；未修改源码、配置与主清单，仅写入本报告。
