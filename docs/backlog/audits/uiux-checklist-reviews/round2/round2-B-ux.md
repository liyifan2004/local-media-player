# 第 2 轮-B 独立复核：UX / 功能 / 文案 / 无障碍反遗漏审计（2026-12-17）

> 复核对象：`docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md`（656 条，已合并第 1 轮补充）
> 代码基准：`b4a7e61` / v0.8.9；只读源码与资源，未运行 Gradle/模拟器，未修改源码、配置与主清单。
> 方法：逐条读取主清单全部 656 条标题，精读第 1 轮 B/C/D/E/F 报告并与主清单核对；按指定流程域通读源码（导入权限、播放器弹层与手势、音轨字幕歌词、队列/A-B、均衡器、录屏、分享/外部打开、网络媒体、更新、备份/恢复、设置重置/缓存/失效媒体、快捷方式/磁贴/Widget/深链、RTL/英文/日期/进程恢复），逐项回查主清单去重后补充。

VERDICT: NEEDS_ADDITIONS

## 新增条目

## [R2B-01] 设置备份导入选中文件即覆盖全部设置，无确认、摘要或撤销
- 优先级：P1
- 类别：备份与恢复 / 危险操作
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:97-135`（`importLauncher` 解码成功后第 117 行直接 `repository.applyBackup(decoded.settings)`，随后仅弹「设置已导入并生效」）；`app/src/main/java/com/liyifan/oneframe/data/AppSettingsRepository.kt:42-88`（`applyBackup` 整体覆盖主题、字体、手势、长按倍速、语言偏好、离线/无痕、自动画中画、字幕、均衡器、方向和图标样式等约 30 项）；`app/src/main/res/values/strings_settings.xml:196-207`；主清单末尾合并台账「`UX-03 ← UX-04, FT-69`（UX-04 设置分支）」但 `UX-03` 正文只剩媒体库备份
- 现状与影响：用户误选旧备份或非预期的设置 JSON 时，没有任何确认或预览，主题、字体大小（全局立即缩放）、手势开关、首选语言、离线模式、自动画中画、均衡器、播放器方向和应用桌面图标样式立刻被整体覆盖；应用图标与主题切换还可能带来桌面图标重排与整屏换肤。与「媒体库备份导入需确认（UX-03）」和「恢复默认设置有确认」的行为不一致；导入前也无法知道将影响哪些项。原 `UX-04` 设置分支在合并进 `UX-03` 时从正文丢失。
- 优化建议：设置备份解码成功后先展示确认摘要（如「将覆盖当前画面与播放设置，包括主题、字体、手势、语言、离线模式与图标样式，不可撤销」），确认后再 `applyBackup`；或写入前保存一份当前设置快照支持一次性撤销。与媒体库备份导入复用同一确认弹窗组件。
- 技能依据：unhappy-paths（Destructive action 确认与可逆性）；ux-writing（Cautious 语气与后果说明）；ux-review（一致行为）。

## [R2B-02] 动态快捷方式只在 onResume 刷新，清空历史、标记看完或改名后仍显示旧条目
- 优先级：P3
- 类别：快捷方式 / 状态同步
- 证据：`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:191-196,199-223,225-228`（仅 `onResume` 调用 `refreshDynamicShortcuts()`，`onStop` 只刷新 Widget）；`app/src/main/java/com/liyifan/oneframe/ui/history/HistoryViewModel.kt:195-225,310`（标记看完、重置进度、清空历史只改库，不触发快捷方式刷新）；`app/src/main/java/com/liyifan/oneframe/ui/navigation/DynamicShortcutUpdater.kt:36-75`；`app/src/main/java/com/liyifan/oneframe/domain/DynamicShortcutPolicy.kt:66-79`
- 现状与影响：用户在应用内清空播放历史、把最近条目标记已看完或重置进度、修改媒体显示标题后直接按 Home（只触发 `onStop`），桌面长按菜单仍显示旧的「继续观看」标题与条目；旧条目点开会绕过已清空的历史直接进入播放器。Widget 会在 `onStop` 刷新而动态快捷方式不会，两者状态口径不一致，直到下次应用回到前台才更新。
- 优化建议：把播放历史关键写入（清空、重置进度、标记看完、隐藏/移除、改名、无痕播放开关）统一通过仓库 Flow 变化触发防抖刷新，或至少在 `MainActivity.onStop` 与首页/历史操作成功后调用同一刷新入口；补「清空历史后应移除全部动态快捷方式」单测/仪器测试。
- 技能依据：mobile-app-ux-auditor（系统表面状态一致）；unhappy-paths（Stale state）；ux-review（信息一致）。

## [R2B-03] 网络媒体最近/收藏上限静默淘汰旧记录且界面未说明，收藏满 20 条后新播地址不进入列表
- 优先级：P3
- 类别：网络媒体 / 上限 / 状态反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaHistory.kt:25-26`（`MAX_RECENT = 10`、`MAX_ENTRIES = 20`）、`:119-180`（`updateRecent`/`toggleFavorite`/`prune`：收藏按时间取前 20，最近按剩余额度截断）；`app/src/main/java/com/liyifan/oneframe/ui/home/NetworkMediaDialog.kt:104-124,252`（点击播放仍会播放，但写入列表时静默裁剪）；`app/src/main/res/values/strings_home.xml:67,80`（只说明 HTTPS 与「播放过的网络地址会显示在这里」，未提上限）
- 现状与影响：收藏满 20 条时播放新地址，`prune` 计算的最近额度为 0，新地址播放后直接不进「最近与收藏」；收藏第 21 条时，最早的一条收藏会被静默移除。10 条最近上限也会在无提示下挤掉旧记录，用户会以为刚播放的链接「没记住」或收藏「莫名消失」。
- 优化建议：在弹窗帮助文案或列表标题显示「最近最多 10 条，收藏共 20 条」；达到收藏上限继续收藏时给出提示并阻止或让用户选择移除旧收藏；新地址因上限未保存时在播放前用 Snackbar/提示说明，或改为按用户操作显式淘汰。
- 技能依据：unhappy-paths（Limits 与 Partial success 告知）；ux-writing（结果透明）；mobile-app-ux-auditor（状态反馈）。

## [R2B-04] 失效媒体扫描排除隐藏媒体，设置文案却称检查全部媒体条目
- 优先级：P3
- 类别：设置 / 失效媒体 / 文案
- 证据：`app/src/main/java/com/liyifan/oneframe/data/MediaRepository.kt:96-101`（`findMissingMediaIds` 的条目来源为 `mediaItemDao.getAll().filterNot { it.isHidden }`）；`app/src/main/res/values/strings_settings.xml:157-158`（标题「清理失效媒体」、副标题「检查原始文件已被删除或移动的媒体条目」，未提排除隐藏项）；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsMissingMediaSection.kt:70-171`
- 现状与影响：被隐藏的媒体同样可能是原始文件已删除的失效条目，但扫描结果与「媒体文件均可访问」结论不包含它们；用户取消隐藏或恢复显示后才重新看到坏条目，且无法理解为何扫描报告「全部可访问」。文案与扫描范围不一致。
- 优化建议：将隐藏条目纳入扫描（清理时仍走确认弹窗并保留「不会删除原文件」说明），或至少在副标题/扫描结果中注明「不含隐藏媒体」并给出去隐藏管理入口。
- 技能依据：ux-writing（范围准确）；ux-review（承诺与行为一致）；unhappy-paths（边界状态）。

## [R2B-05] 媒体显示标题与文件夹显示名无法恢复默认名称，只能手工重输原文件名
- 优先级：P3
- 类别：重命名 / 默认值恢复
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/MediaTitlePolicy.kt:42-46,61-68`（`validateTitle` 将空串判为 `EMPTY` 错误，而 `displayTitle` 本就支持空 title 回退 `fileName`）；`app/src/main/java/com/liyifan/oneframe/domain/FolderAliasPolicy.kt:41-45,58-65`（`validateAlias` 同样拒绝空串，而 `displayName` 支持空 storedName 回退路径末段）；`app/src/main/java/com/liyifan/oneframe/ui/folder/RenameMediaDialog.kt:58-82,91-150`；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeDialogs.kt:161-166,187-260`；`app/src/main/res/values/strings_folder.xml:126-128`、`app/src/main/res/values/strings_home.xml:50-57`
- 现状与影响：用户改过显示标题或文件夹显示名后，弹窗只提供输入框与保存/取消；清空输入会提示「标题不能为空」/「显示名称不能为空」，没有「恢复默认（使用文件名/原文件夹名）」动作。想撤销改名只能凭记忆重新输入完整原名，长文件名或原文件夹路径难以记全，修改成为一个难以回退的动作。
- 优化建议：在编辑标题与重命名文件夹弹窗增加「恢复默认名称」文本按钮（或将输入框留空保存解释为恢复默认），调用层把空 title/alias 写入数据库（现有 `displayTitle`/`displayName` 回退逻辑已支持）；按钮旁显示将恢复到的原文件名/文件夹名。
- 技能依据：unhappy-paths（可逆性、用户可恢复）；ux-writing（按钮写明动作）；happy-path-audit（减少重复输入成本）。

## [R2B-06] 导入页永久拒绝后主按钮仍是「允许访问媒体」且点击无系统弹窗，状态不跨进程保存
- 优先级：P2
- 类别：导入 / 权限 / 死按钮
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportScreen.kt:81-105`（`permanentlyDenied` 仅 `rememberSaveable`，只在下一次权限回调计算，`LifecycleResumeEffect` 只更新 `hasPermission`/`limitedAccess` 不重算）；`ImportScreen.kt:173-216`（第 197-200 行始终渲染主按钮「允许访问媒体」，`permanentlyDenied` 为真时只是在其下追加错误文案与次按钮「打开系统设置」）；`app/src/main/res/values/strings_import.xml:4-8`
- 现状与影响：权限被永久拒绝后，「允许访问媒体」仍保持主按钮样式；点击会再次调用系统权限请求，系统不再弹出对话框，界面无任何变化，成为死按钮。从系统设置返回但未授权时同样不重新评估状态；进程重启后 `permanentlyDenied` 复位为 `false`，页面先只显示这个无响应的主按钮，用户要再点一次失败才知道去系统设置。
- 优化建议：`permanentlyDenied` 为真时隐藏/降级「允许访问媒体」，把「打开系统设置」提升为主按钮，并在从系统设置返回后（`LifecycleResumeEffect`）重新检查 `shouldShowRequestPermissionRationale` 或持久化永久拒绝标记；若用户返回时仍未授权，显示明确「媒体权限仍未开启」提示。
- 技能依据：unhappy-paths（Permission denied 的恢复路径、死按钮）；ux-writing（按钮命名与失败反馈）；mobile-app-ux-auditor（权限流程）。

## [R2B-07] 音频播放页仍显示「录制屏幕」入口，录屏只采集麦克风与画面而不含内部音频
- 优先级：P3
- 类别：录屏 / 音频页 / 入口可见性
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:549`（`onToggleScreenRecording = screenRecording.onToggleRecording` 不区分 `isVideo`，对照同段 `onCaptureFrame`/`onStepFrame` 均按 `isVideo` 置空）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:172-215`（工具区条件只要 `onToggleScreenRecording != null` 就显示录制芯片）；`app/src/main/java/com/liyifan/oneframe/recording/ScreenRecordingService.kt:125-141,488-490`（音频来源仅为可选的 `RECORD_AUDIO` 麦克风，无内部播放音频采集）
- 现状与影响：音频播放页（无视频画面）的设置弹层仍提供「录制屏幕」。用户看到该入口会以为可以录制正在播放的音乐或音频页，实际录下的是静态封面页面加麦克风环境声（无麦克风权限时只有无声画面），既无法达成目的又可能意外启动隐私采集；与视频页「逐帧/截图」按 `isVideo` 隐藏的处理不一致。
- 优化建议：在 `PlayerScreen` 按 `isVideo` 决定是否传入 `onToggleScreenRecording`（音频页隐藏入口），或在音频页改名为「录制麦克风」并在开始前说明不含内部音频；后续若支持内部音频录制，再在音频页开放并写明录制来源。
- 技能依据：mobile-app-ux-auditor（功能可见性与能力匹配、隐私）；ux-writing（按钮与说明真实反映动作）；unhappy-paths（用户预期落空）。

## [R2B-08] 更新安装权限缺失时按钮仍叫「立即更新」且未授权返回后无反馈
- 优先级：P3
- 类别：自动更新 / 安装权限 / 文案与反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:119-166`（正文区分 `needsInstallPermission`，但确认按钮始终用 `R.string.update_now`「立即更新」，点击走 `startInstall` 打开系统权限设置）；`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:584-607,610-629`（`!canRequestInstall()` 时打开 `ACTION_MANAGE_UNKNOWN_APP_SOURCES`；`onHostResumed` 仅同步 `needsInstallPermission` 布尔值，未授权返回不产生任何提示）；`app/src/main/res/values/strings_update.xml:4-8`
- 现状与影响：弹窗可见按钮写的是「立即更新」，实际动作是离开应用去系统设置页开启「允许来自此来源的应用」，按钮名称与动作不符；用户未开启权限直接返回应用时，弹窗文案与状态完全不变，没有任何「安装权限仍未开启」的反馈，容易以为授权已生效或按钮失效；只有读屏 `stateDescription` 说明了真实动作。
- 优化建议：`needsInstallPermission` 为真时按钮文字改为「去开启安装权限」，返回后若 `canRequestInstall()` 仍为 false 展示一行状态说明（并保留「稍后/忽略此版本」）；开启成功自动续装时保持现有流程。
- 技能依据：ux-writing（Buttons name the action、错误/状态反馈）；mobile-app-ux-auditor（权限引导）；nudge（9 Affordance）。

## 需修订条目

- **R1B-12 与 R1C-08 → 明显重复，合并为一条。** 两条均指向 `AboutScreen.kt:91-107` 的 `safeUriHandler.openUri` 失败静默，标题、证据与优化建议（失败时提示并给可复制地址）基本一致；`R1C-08` 多提无浏览器/TV 设备场景。建议保留一条（如 `R1B-12` 或 `R1C-08`），合并证据与 TV 场景后删除另一条，并更新汇总表 R1B/R1C 计数。
- **R1B-04 与 FT-81 → 同根重叠，建议合并或明确归属。** 两条均源自 `UpdateManager` 下载完成后/回前台自动 `startInstall()`，优化建议同为「只保留用户点击即时更新才拉起安装器」；`FT-81` 侧重取消安装后冷启动循环，`R1B-04` 侧重任意前台页面被打断。当前清单两条独立计分且未标注合并记录，建议将 `R1B-04` 并入 `FT-81`（标题扩为「自动拉起安装器打断前台操作并在取消后冷启动循环」）或互相加「合并记录」与交叉引用，避免派工时重复实现。
- **UX-03 → 合并记录与正文不一致（设置备份覆盖分支丢失）。** 主清单末尾台账写「`UX-03 ← UX-04, FT-69`（同一备份导入选中文件即覆盖、无确认预览；UX-04 设置分支）」，但 `UX-03` 标题、证据（`SettingsBackupSection.kt:185-231`）与正文只描述媒体库备份（进度/收藏/标签），设置备份导入覆盖分支已在合并时丢失。建议二选一：把新增 `R2B-01` 作为 `UX-03` 的第二个分支补回正文（并注明媒体库分支 P0、设置分支 P1），或在 `UX-03` 的合并记录中改为指向 `R2B-01` 并保持 `UX-03` 仅覆盖媒体库。
- **R1F-01 → 优先级与头部定义不符。** 该条为字幕颜色与背景组合在亮画面上跌破 WCAG AA 4.5:1/3:1，但标为 P2；主清单头部 P1 定义明确包含「WCAG AA/48dp 不达标」，第 1 轮 E 已按同一标准将 DS-01 由 P0 调整为 P1。建议 R1F-01 升为 P1，或在头部优先级定义中明确「可选项组合导致的对比度不达标统一按 P2」，避免同一清单两种口径。

## 核对范围

- **已读清单与复核报告**：主清单全部 656 条标题与汇总/修订台账，以及 `build/checklist-review/round1-{A,B,C,D,E,F}*.md`；重点核对第 1 轮新增 R1A/R1B/R1C/R1D/R1F 与原有条目是否重复。
- **首次启动 / 空库 / 导入权限**：`MainActivity.kt`、`ImportScreen.kt`、`ImportViewModel.kt`、`ImportComponents.kt`、`ImportSearchBar.kt`、`MediaPermissions.kt`、`strings_import.xml`；覆盖首启空态、权限请求/拒绝/永久拒绝/部分授权、无媒体与扫描失败、已导入标记（未发现除 R2B-06 外的新缺失）。
- **播放器弹层与手势**：`PlayerScreen.kt`、`PlayerScreenActions.kt`、`PlayerGestureHost.kt`、`PlayerLockOverlay.kt`、`PlayerAudioLayout.kt`、`PlayerSettingsSheet.kt`、`SpeedSheets.kt`、`VolumeSheets.kt`、`BrightnessTimerSheets.kt`、`TrackSelectionSheet.kt`、`QueueSheet.kt`、`PlayerSeekBar.kt`、`PlayerScreenMediaCallbacks.kt`、`PlayerMediaFileActions.kt`；发现 R2B-07，其余手势/锁定/弹层/队列/A-B 已覆盖。
- **字幕 / 音轨 / 歌词 / 均衡器**：`PlayerExternalSubtitle.kt`、`PlayerLyrics.kt`、`PlayerTechInfo.kt`、`QueueMediaInfoSection.kt`、`PlayerEqualizerActions.kt`、`AudioEqualizerPolicy.kt`、`PlayerSleepTimerActions.kt`、`SleepTimerPolicy.kt`；未发现除 R1 已列外的新独立项。
- **录屏 / 截图 / 分享 / 外部打开**：`PlayerScreenRecording.kt`、`ScreenRecordingService.kt`、`ScreenRecordingNotifications.kt`、`PlayerCapture.kt`、`PlayerShareText.kt`、`AppNavHost.kt`（外部分享/深链）、`AndroidManifest.xml`；发现 R2B-07。
- **网络媒体**：`NetworkMediaDialog.kt`、`NetworkMediaHistory.kt`、`NetworkMediaPolicy.kt`、`strings_home.xml`；发现 R2B-03。
- **更新流程**：`UpdateManager.kt`、`UpdatePrompt.kt`、`UpdateErrorMessages.kt`、`strings_update.xml`；发现 R2B-08。
- **备份 / 恢复 / 重置 / 缓存 / 失效媒体**：`SettingsBackupSection.kt`、`SettingsResetSection.kt`、`SettingsCacheSection.kt`、`SettingsMissingMediaSection.kt`、`AppSettingsBackup.kt`、`LibraryBackup.kt`、`AppSettingsRepository.kt`、`MediaRepository.kt`、`strings_settings.xml`；发现 R2B-01、R2B-04。
- **设置全子页 / 改名对话框**：`SettingsScreen.kt`、`SettingsComponents.kt`、`RenameMediaDialog.kt`、`HomeDialogs.kt`、`MediaTitlePolicy.kt`、`FolderAliasPolicy.kt`；发现 R2B-05。
- **快捷方式 / 磁贴 / Widget / 深链**：`MainActivity.kt`、`DynamicShortcutUpdater.kt`、`DynamicShortcutPolicy.kt`、`DeepLinkPolicy.kt`、`PlaybackTileService.kt`、`ContinueWatchingWidgetProvider.kt`；发现 R2B-02。
- **RTL / 英文 / 日期 / 数字 / 进程恢复 / 无障碍**：全量比对 `values/strings*.xml` 与 `values-en/strings*.xml` 键集与占位符（一致、无英文资源残留中文）；扫描 Kotlin 硬编码中文与 `Locale`/`SimpleDateFormat`/`String.format` 用法；核对 `rememberSaveable` 覆盖。除 R2B-06 外未发现新的独立缺口。
- **未执行**：不运行 Gradle/测试/模拟器；不修改源码、配置与主清单；`Widget` 实际桌面渲染与 TV D-pad 运行时未实测，相关结论沿用既有条目。
