# 第 1 轮-B 独立复核：UX 与功能反遗漏审计（2026-12-17）

> 代码基准：`b4a7e61` / v0.8.9（工作区仅含本复核输出，未改动任何源码/配置）。  
> 方法：先独立通读目标域源码与中英资源，再按关键词回查主清单 805 条确认不重复；运行 `mobile-app-ux-auditor/scripts/mobile_ux_static_scan.py`（报告 P1=178/P2=107，人工核实绝大多数为 `IconButton` 内 `Icon` 继承父级描述等误报，未直接采信）。  
> 复核范围重点：更新流程、About/许可、截图/分享/外部打开、录屏、均衡器、字幕/音轨/歌词、A-B 循环、M3U、快捷方式/磁贴/深链/Widget、网络媒体、备份恢复、设置子页、RTL/英文/多语言/日期、横竖屏/窗口/IME、进程恢复、空/错/慢/离线/权限、文案与新手引导。

VERDICT: NEEDS_ADDITIONS

## 新增条目

## [R1B-01] 网络媒体直链的「分享文件」「用其他应用打开」把 HTTPS 链接当本地文件流处理
- 优先级：P2
- 类别：分享 / 外部动作 / 网络媒体
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:224-239,553-555`（分享/外部打开回调无条件传给所有条目）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerViewModel.kt:135-149`（网络直链构造为 `uri = https://…` 的临时 `MediaItemEntity`）；`app/src/main/java/com/liyifan/oneframe/ui/player/QueueMediaInfoSection.kt:113-118`、`PlayerSettingsSheet.kt:222-235`（操作区始终显示「分享文件」「用其他应用打开」）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenMediaCallbacks.kt:105-133`；`app/src/main/java/com/liyifan/oneframe/domain/MediaFileSharePolicy.kt:22-29`；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerMediaFileActions.kt:31-84`
- 现状与影响：网络媒体条目没有本地文件，但「分享文件」仍以 `ACTION_SEND` 把 `EXTRA_STREAM=https://…`、`type=video/*`（`contentResolver.getType` 对 https 返回 null 后回退与媒体类型对应通配 MIME）发出并附加无意义的读权限标志；接收方按文件流读取时失败或显示坏附件。「用其他应用打开」以 `ACTION_VIEW` + `setDataAndType(https, video/*)` 发出，容易落到浏览器/错误播放器或无接收方。用户看到的是「分享文件」「用其他应用打开」，实际两者都不是文件操作。
- 优化建议：按 `item.uri` 的 scheme 分支：`http/https` 条目隐藏「分享文件」「用其他应用打开」，替换为「分享链接」（`ACTION_SEND text/plain` 发送 URL，可加「复制链接」）与浏览器打开（`ACTION_VIEW` 仅设 data，不强制媒体 MIME）；仅 `content/file` 条目保留文件分享与外部打开。补单元测试覆盖网络/外部/本地三类条目。
- 技能依据：mobile-app-ux-auditor（平台惯例、失败的明确恢复）；unhappy-paths（动作失败/空选择器）；ux-review（按钮写明实际动作）；ux-writing（Buttons name the action）。

## [R1B-02] 更新等待 Wi-Fi 时「使用移动网络下载」被做成主按钮，等待选项呈禁用次按钮
- 优先级：P2
- 类别：自动更新 / 行动层级 / 流量成本
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:410-425`（禁用态 `AppSecondaryButton`「等待 Wi-Fi 自动下载…」+ 启用态 `AppPrimaryButton`「使用移动网络下载」）；`UpdatePrompt.kt:271-282`（全局提示条 `WAITING_WIFI` 唯一动作也是移动网络下载）；`app/src/main/res/values/strings_update.xml` `update_waiting_for_wifi` / `update_download_on_mobile`
- 现状与影响：等待 Wi-Fi 是零流量、用户原本已选择的默认行为，却显示为禁用按钮（看起来不可用）；唯一强调的主按钮是需要消耗移动数据的操作，且没有任何流量费用提示或二次确认。用限流套餐的用户容易误点产生费用，或误以为等待 Wi-Fi 已取消/被禁用。更新体积较大时成本更高。
- 优化建议：等待态改为非按钮的被动状态行（Wi-Fi 图标 + 「连接 Wi-Fi 后自动下载」）；「使用移动网络下载」降为描边/次按钮，点击前弹确认（说明将使用移动数据、预估大小与可能产生费用）；保留「继续等待」为默认且不暗示禁用。提示条同步改为状态文本 + 可选次操作。
- 技能依据：ux-writing（按钮写清后果、避免黑暗模式）；nudge（8 Order 权重与后果匹配；9 Affordance）；unhappy-paths（用户取消/成本路径）。

## [R1B-03] 全应用缺少帮助与功能说明入口，也缺少新手引导
- 优先级：P2
- 类别：可发现性 / 新手引导 / 帮助
- 证据：全仓检索 `strings*.xml` 与源码无 Help/Onboarding/Welcome/教程/使用说明 页面或入口（仅零散 `helper` 字段）；`app/src/main/java/com/liyifan/oneframe/ui/home/HomeComponents.kt:642-655`（`EmptyHome` 只有「导入文件夹」一个动作）；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:342-415`（设置概览 9 个分类无帮助）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerSettingsSheet.kt:284-296` + `app/src/main/java/com/liyifan/oneframe/domain/AppSettings.kt:162`（A-B 循环默认关闭且播放器内完全隐藏、无入口提示）；`PlayerGestureSettingsSection.kt` 仅开关列表
- 现状与影响：首次启动直接落在空首页，只有导入按钮；手势、A-B 循环（默认关闭且藏在高级设置）、M3U 导入导出、外挂字幕/歌词、屏幕录制、网络媒体、快捷方式/小组件/磁贴等进阶能力没有任何集中说明或情境提示。用户只能靠逐页试探或读设置副标题发现，容易认为功能缺失或误用（如找不到 A-B、不知道长按桌面图标有快捷方式），新手流失与重复困惑高。
- 优化建议：新增「帮助与功能说明」入口（设置概览或关于与数据），按功能分区写 1–2 句可执行说明（含入口路径与前提）；在空首页、首次进入播放页设置/手势页提供非侵入式一次性提示（可关闭、不追踪）；A-B 关闭时在播放器设置内展示一行说明/跳转入口而非完全隐藏。为帮助页文案补中英资源与测试。
- 技能依据：mobile-app-ux-auditor（first launch、discoverability、screen flow map）；ux-writing（Instructions、Onboarding）；nudge（6 Clarity、16 Responsibility）。

## [R1B-04] 下载完成即自动拉起系统安装器，打断非播放页上的当前操作
- 优先级：P2
- 类别：自动更新 / 中断 / 状态
- 证据：`app/src/main/java/com/liyifan/oneframe/update/UpdateManager.kt:396-398`（下载成功立即 `postAutoRequestInstall`）；`UpdateManager.kt:652-666`（`maybeAutoRequestInstall` 只检查 `promptSuspended`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:88-91`（只有播放页调用 `setPlaybackScreenActive`）；`UpdateManager.kt:632-643`（`onHostResumed` 同样自动安装）；`app/src/main/java/com/liyifan/oneframe/ui/update/UpdatePrompt.kt:91-174`（应用内「立即更新/稍后/忽略此版本」弹窗）
- 现状与影响：只要更新在前台下载完成（Wi-Fi 自动下载或点重试/移动网络），而用户当时位于首页、搜索、设置、导入、标签、备份、录制外的任何页面，系统安装器会立即覆盖当前界面；正在输入的对话框、备份确认、导入进度都可能被打断。`UpdatePromptHost` 的确认弹窗被安装器盖过，用户没有机会先看到「稍后/忽略」；这与 FT-81 的「取消后冷启动循环」同源但影响所有前台页面。
- 优化建议：去掉前台自动 `startInstall()`；下载完成后只更新状态并展示应用内提示/提示条，由用户点击「立即更新」才启动安装器；如需自动安装体验，改成显式开关并在仅在空闲/非输入态触发。与 FT-81 一起收敛为「仅用户主动触发」。
- 技能依据：unhappy-paths（中断与恢复成本）；mobile-app-ux-auditor（interruptions）；nudge（11 Efficiency、9 Affordance）。

## [R1B-05] 均衡器频段滑杆每次移动都全量保存设置并触发全应用设置流重组
- 优先级：P2
- 类别：性能 / 均衡器 / 持久化
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/VolumeSheets.kt:321-324`（频段 Slider `onValueChange` 每次回调 `onBandChange(index, raw.roundToInt())`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerEqualizerActions.kt:108-128`（每次变化应用引擎后调用 `saveEqualizerState`）；`app/src/main/java/com/liyifan/oneframe/playback/PlaybackEngine.kt:227-238,246-267`（`applyEqualizerBandValues` 每次重设全部频段并 `setEnabled`）；`app/src/main/java/com/liyifan/oneframe/data/AppSettingsRepository.kt:204-215,382-453`（`update` 重写全部 30+ 键并 `_settings.value = next`）；`app/src/main/java/com/liyifan/oneframe/MainActivity.kt:311-315`（根级收集 `settings`）
- 现状与影响：一次拖动会产生数十次回调：每次主线程写全部 SharedPreferences 键（异步落盘但构造/提交与 StateFlow 发射同步）、发射全新 `AppSettings`、驱动 MainActivity/SettingsRoute/PlayerScreen 等所有收集者重组，并对 AudioEffect 重新写入 5 个频段。表现为滑杆拖动掉帧、音量/其他界面无谓重组与磁盘写放大；同时也是「单字段写全部键」问题最频繁的触发路径。
- 优化建议：拖动期间只更新本地草稿与引擎（按帧/节流应用，仅写变化频段），`onValueChangeFinished` 或短防抖后再持久化一次；`AppSettingsRepository` 提供单键/合并写入口或后台串行写；避免每个 tick 触发全应用设置流重组。
- 技能依据：jetpack-compose-performance（状态与 effects、避免过度失效）；mobile-app-ux-auditor（performance is UX）；shackles_constitution（可测量门禁）。

## [R1B-06] 快速设置磁贴播放/暂停共用同一图标与激活态，收起态无法分辨切换动作
- 优先级：P3
- 类别：快速设置磁贴 / 状态辨识
- 证据：`app/src/main/java/com/liyifan/oneframe/system/PlaybackTileService.kt:73-90`（`tile.icon` 始终 `R.drawable.ic_tile_playback`；`tile.state` 只由 `activeState` 决定）；`app/src/main/java/com/liyifan/oneframe/domain/TileStatePolicy.kt:12-20,37-40`（`PLAY` 与 `PAUSE` 的 `active` 同为 `true`）；仅 `tile.label`/`contentDescription` 文案不同
- 现状与影响：Android 快速设置磁贴在收起/紧凑布局下主要显示图标与激活着色，文字标签可能不显示。播放中与暂停中两种状态图标、着色完全相同，用户无法一眼判断点击会「暂停」还是「继续播放」，容易误触中断播放；读屏之外的用户只能靠记忆。
- 优化建议：为 `PLAY`/`PAUSE` 提供不同矢量图标（播放三角 / 暂停双竖线），按状态映射；播放中可保持 active，暂停时用非 active 或清晰状态；补充 `TileStatePolicy` 图标映射单测与无障碍描述。
- 技能依据：material-3 / android unslop（状态可见、图标传达动作）；mobile-app-ux-auditor（state clarity）；nudge（9 Affordance；15 Accessibility 不靠颜色单独表达）。

## [R1B-07] 手动音轨/字幕选择只保存在会话内存，重进媒体或切集即丢失
- 优先级：P3
- 类别：音轨与字幕 / 状态保持
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenState.kt:93-99`（`PlayerItemState.manualTrackOverride` 仅 `mutableStateOf`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenActions.kt:544-552`（点选音频/字幕轨道仅置内存标记并写 player override）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreen.kt:343,374-385`（切集重置 `manualTrackOverride` 并重套语言偏好）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenEffects.kt:674-681`（`resetTrackSelection` 清空覆盖）；`data/` 与 `domain/` 无轨道偏好持久化存储
- 现状与影响：用户为某部影片手动选择了音轨或特定字幕轨（如中文特效字幕、导演评论音轨），退出播放页再进入同一媒体、或切到下一集再切回时会被重置为默认/首选语言；外挂字幕与外挂歌词有 URI 关联持久化，内嵌轨道却没有。用户每次都要重选，体验不一致。全局首选语言仅覆盖中/英/日（见 R1B-10），无法替代单条选择。
- 优化建议：为单条媒体持久化手动轨道选择（按 URI 存音轨/字幕稳定指纹，如语言+标签+track 序号，恢复时校验仍存在；移除媒体时清理，复用 SubtitleAssociationStore 模式）；或至少在返回播放页的会话内保留。补充恢复与失效回退测试。
- 技能依据：mobile-app-ux-auditor（saved preferences、resume）；unhappy-paths（back/refresh state）；ux-review（对象命名与一致行为）。

## [R1B-08] 应用图标样式切换失败被静默吞掉，无错误提示或状态回滚
- 优先级：P3
- 类别：设置 / 系统集成 / 错误处理
- 证据：`app/src/main/java/com/liyifan/oneframe/system/AppIconManager.kt:26-51`（`runCatching { … }` 无返回值无日志）；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsScreen.kt:129-131`（`LaunchedEffect(settings.appIconStyle)` 直接调用）；`SettingsComponents.kt:690-696`（点选即切换卡片选中视觉）；`AppSettingsRepository.setAppIconStyle` 立即写入设置
- 现状与影响：`PackageManager.setComponentEnabledSetting` 在部分 OEM/工作资料/桌面限制下可能抛异常或未生效；此时设置页已高亮新图标样式，桌面图标却不变，界面没有任何失败提示或回滚，副标题只提示「可能需要片刻刷新」，用户会反复等待/重试。切换本身还会让桌面图标短暂消失或重排，缺少确认说明。
- 优化建议：`AppIconManager.apply` 返回成功/失败结果（或异常类型）；失败时不提交设置或回退选中并弹 Snackbar「无法切换应用图标，请稍后重试/检查桌面权限」；可在应用后校验 alias 状态；补仪器化失败路径测试。
- 技能依据：unhappy-paths（silent failure、无恢复路径）；ux-writing（error says what happened + what to do）；kotlin-api-design（显式结果类型）。

## [R1B-09] M3U 导入文件选择器允许任意文件，误选后只提示重试或无匹配
- 优先级：P3
- 类别：M3U / 文件选择 / 错误文案
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderPlaylistImporter.kt:33-39`（MIME 数组包含 `text/plain` 与 `*/*`）；`:182-190`（直接启动 OpenDocument）；`:206-221`（任意内容按 UTF-8 读取）；`:164-172`（失败统一映射 `folder_playlist_import_failed` 或 `no_match`）；`app/src/main/res/values/strings_folder.xml` `folder_playlist_import_failed`/`folder_playlist_import_no_match`
- 现状与影响：选择器展示所有文件；用户误选图片/视频/普通文本时，或得到「播放列表中没有找到当前文件夹内的媒体」（实际不是播放列表），或得到「读取播放列表失败，请重试」（同一文件重试不会成功）。界面从未说明导入只接受 `.m3u/.m3u8` 且仅匹配当前文件夹，错误信息没有指向真正原因与下一步。与 FT-99（字幕/歌词选择器）同类但属于独立 M3U 流程。
- 优化建议：读取后校验 `#EXTM3U` 头/文件扩展名，区分「不是有效的 M3U/M3U8 播放列表，请选择 .m3u 或 .m3u8 文件」与「播放列表可读但当前文件夹无匹配媒体」；在导入操作旁标注支持格式与匹配范围；MIME 过滤尽量收敛并用内容校验兜底。
- 技能依据：ux-writing（Error pattern：what failed / why / what to do）；unhappy-paths（Validation error 具体、输入保留）；mobile-app-ux-auditor（clarity）。

## [R1B-10] 首选音轨/字幕语言仅提供跟随默认/中/英/日，与轨道语言识别能力不一致
- 优先级：P3
- 类别：多语言 / 音轨字幕 / 设置
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/AppSettings.kt:154-155`（`PREFERRED_LANGUAGE_CODES = listOf("", "zh", "en", "ja")`）；`AppSettings.kt:322-325`（`parseLanguagePreference` 拒绝其他语言码回落空串）；`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsComponents.kt:763-784`（固定 `Row` 四等分芯片）；`app/src/main/res/values/strings_settings.xml:75-82`（仅中/英/日文案）；`app/src/main/java/com/liyifan/oneframe/domain/PlaybackTrackPolicy.kt:57-90`（已识别韩/法/德/西/葡/俄/意/阿/泰/越等语言名）；`SubtitleFilePolicy.kt` 语言标签含 `ko`
- 现状与影响：播放器能识别并显示韩语、法语等轨道，但设置页无法把首选音轨/字幕设为这些语言；即使外部写入也会被 `parseLanguagePreference` 清空。多语种媒体用户只能每次手动切换，且四个等宽芯片在窄屏/英文长词（Follow Default/Japanese）下容易挤压。设置来源与轨道能力来源脱节。
- 优化建议：由统一的常见语言表驱动偏好选项（先覆盖 TrackPolicy 已识别的常用语言，按需排序/折叠），用 `FlowRow` 或可滚动单选组承载；同步更新 `SettingsCodec` 白名单、中英文案与测试；或至少明确说明仅支持中/英/日。
- 技能依据：mobile-app-ux-auditor（localization/global readiness）；ux-writing（terminology consistency）；unhappy-paths（translations 30–40% longer）。

## [R1B-11] 分享/外部打开未过滤通用 MIME `application/octet-stream`，通配回退不生效
- 优先级：P3
- 类别：分享 / MIME / 边界状态
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/MediaFileSharePolicy.kt:22-29`（只要 `detectedMime` 非空就原样返回）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenMediaCallbacks.kt:150-153`；对比 `app/src/main/java/com/liyifan/oneframe/ui/navigation/AppNavHost.kt:478,516-525`（接收外部媒体时专门忽略 `application/octet-stream` 与 `*/*`）
- 现状与影响：部分文件提供方/下载器把音视频报告为 `application/octet-stream` 或 `*/*`；分享与外部打开会把它原样作为 MIME 发给 `ACTION_SEND`/`ACTION_VIEW`，系统匹配不到合适应用或只显示泛用应用，用户看到空选择器/「没有应用可打开」。同一项目在接收侧已处理通用 MIME，发出侧未处理，行为不一致。
- 优化建议：`resolveMimeType` 将空白、`*/*`、`application/octet-stream` 视为未识别并回退 `video/*` / `audio/*`；补通用 MIME 单元测试。
- 技能依据：mobile-app-ux-auditor（platform integration）；unhappy-paths（边界输入）。

## [R1B-12] About 页 GitHub 链接与按钮打开失败完全静默
- 优先级：P3
- 类别：关于 / 外部链接 / 错误反馈
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:91-103`（`safeUriHandler.openUri` 内 `runCatching { … }` 成功失败都无反馈）；`AboutScreen.kt:211-237`（可选中链接 `LinkAnnotation.Url` 与「在浏览器中打开 GitHub 仓库」按钮共用该 handler）
- 现状与影响：设备无浏览器/无可用 Activity、Intent 被系统或工作资料拦截时，点击链接或按钮毫无反应；用户无法区分是未点中还是失败，也没有替代路径提示（虽然地址可选但需手动长按复制）。
- 优化建议：打开失败时用 Snackbar/Toast 提示「无法打开浏览器」并提供「复制仓库地址」动作（剪贴板）；成功前不做无效静默；保持现有可选中文本。
- 技能依据：unhappy-paths（silent failure / dead end）；ux-writing（Error messages）。

## [R1B-13] A-B 循环在 B 点早于 A 点时仍提示「距 A 点至少 1 秒」，未说明 B 必须晚于 A
- 优先级：P3
- 类别：A-B 循环 / 校验文案
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/AbRepeatPolicy.kt:52-64`（`if (positionMs - a < MIN_GAP_MS) return AbRepeatError.TOO_CLOSE_TO_A`）；`app/src/main/res/values/strings_player.xml:146`（`player_ab_error_too_close_to_a` = 「B 点需距 A 点至少 1 秒」）；`QueueAbRepeatSection.kt:128-135`（展示该错误）
- 现状与影响：若用户在 A 点之前的位置设 B 点，`positionMs - a` 为负也会落入 `TOO_CLOSE_TO_A`；此时 B 点与 A 点的实际距离可能远大于 1 秒，「需距 A 点至少 1 秒」既不符合事实也不指出应往哪个方向移动，用户容易困惑为何仍失败。
- 优化建议：拆分 `B_BEFORE_A` 与 `B_TOO_CLOSE` 两类校验，文案改为「B 点需晚于 A 点至少 1 秒」（或分别「B 点必须在 A 点之后」/「B 点距 A 点太近，请向后移动至少 1 秒」）；补边界单测（B<A、B==A、0<B-A<1s）。
- 技能依据：ux-writing（Error specific & actionable）；unhappy-paths（Validation error）。

## [R1B-14] 设置备份导入文件选择器 MIME 过滤与媒体库备份不一致，部分 `.json` 可能不可选
- 优先级：P3
- 类别：备份恢复 / 文件选择
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/settings/SettingsBackupSection.kt:251-263`（设置导入用 `arrayOf("application/json", "text/plain")`，媒体库导入用 `arrayOf("*/*")`）；导出使用 `CreateDocument("application/json")` 并建议文件名 `oneframe-settings.json`
- 现状与影响：本应用导出的设置备份是 `.json`；部分 OEM 文件管理器或第三方文档提供方把 `.json` 标为 `application/octet-stream` 时不满足过滤条件，用户在导入界面看不到自己刚导出的文件，误以为备份丢失。媒体库备份却用 `*/*` 可选，两种导入行为不一致；且选错文件时没有格式说明。
- 优化建议：设置备份导入改为 `*/*`（或至少包含 `application/json`、`text/json`、`text/plain`、`application/octet-stream`）后在解码层校验内容；选中非 JSON 时给出明确「请选择设置备份 JSON 文件」提示；两处导入保持同一策略。
- 技能依据：unhappy-paths（Limits / platform file pickers）；ux-review（consistency）；mobile-app-ux-auditor（recover from mistakes）。

## 需修订条目

- **[RT-20] → 事实修订（当前源码已有许可区块，但列表不全且仓库无许可证文本）**：原文「页面无许可证内容」与当前源码不符——`app/src/main/java/com/liyifan/oneframe/ui/about/AboutScreen.kt:165-238` 已渲染「开源许可」卡（6 个组件 + Apache-2.0 + footer）。真实缺陷：① `openSourceComponentResources` 仅 6 项（`AboutScreen.kt:82-89`），遗漏 `app/build.gradle.kts:94-120` 的 core-ktx、core-splashscreen、lifecycle-*、activity-compose、compose ui/graphics/foundation、media3-ui/session、work-runtime 等；② `strings.xml:48` footer 称「完整许可证文本可在仓库中查看」，但仓库根目录无 `LICENSE`/`THIRD_PARTY_NOTICES` 等文件（`ls -la` 已核实）。建议改写该条标题/现状/证据为「许可列表不完整且仓库无可查看的完整许可证文本」，优先级 P3 维持或升 P2。
- **[FT-81] → 补充证据并建议与 R1B-04 合并**：补充 `UpdateManager.kt:396-398,632-643,652-666` 与 `PlayerScreen.kt:88-91`（`promptSuspended` 仅播放页设置），说明自动拉起安装器不仅造成取消后的冷启动循环，还会在任意非播放页前台下载完成时直接打断用户、绕过 `UpdatePromptHost` 确认弹窗。建议标题扩为「下载完成/回前台自动拉起系统安装器，打断前台操作并形成启动循环」，统一收敛为仅用户点击「立即更新」触发。
- **[UX-40] → 补充证据**：补充 `PlayerScreenRecording.kt:88-99`（`hasRecordAudioPermission` 为真时直接 `launchProjectionConsent(true)`）与通知文案仅在启动后说明含麦克风；一旦用户此前授予麦克风权限，之后每次录屏都会静默录麦克风，没有「仅画面」选项或每次开关。建议在优化建议中明确「每次录制提供麦克风开关并记住上次选择」。
- **[PL-48] → 补充证据并交叉引用 R1B-05**：补充 `VolumeSheets.kt:321-324 → PlayerEqualizerActions.kt:124-128 → AppSettingsRepository.kt:204-215,382-453` 的每 tick 全量持久化与 StateFlow 发射路径；除主线程 Binder 卡顿外，还存在连续拖动写放大与全应用重组。建议与 R1B-05 合并处理。
- **[AND-66] → 补充高频调用方证据**：均衡器频段 Slider 每个 `onValueChange` 都调用 `saveEqualizerState`（`VolumeSheets.kt:323`、`PlayerEqualizerActions.kt:124`），使「单字段变更重写全部键」从偶发操作变为连续拖动高频路径；建议补充到该条现状并指明以 R1B-05 方案消除。
- **[COPY-03] → 过时/重复，建议合并进 FT-71**：原文写 v2 且仅漏「标签」；当前 `LibraryBackup.VERSION = 3` 且包含 `isHidden`（`domain/LibraryBackup.kt:10-17,27,46-68`），FT-71 已覆盖「标签与隐藏状态」，请合并或标记 COPY-03 为 FT-71 子项，避免两处重复。
- **[FT-71] → 补充证据**：补充设置页备份标题/副标题/导出/导入按钮 `strings_settings.xml:200-203` 也只写「播放进度与收藏」，未提标签与隐藏状态；`strings.xml:38` 隐私说明同样遗漏隐藏状态。建议统一文案并增加「备份字段 ↔ 文案」一致性测试。
- **[A11Y-55] → 补充未镜像图标清单**：除返回箭头/ChevronRight 外，`QueueMediaInfoSection.kt:310-315`（逐帧 `ArrowBack/ArrowForward`）、`PlayerSettingsSheet.kt:196,201`（工具芯片前进/后退图标）也使用非自动镜像 `AppIcons.ArrowBack/ArrowForward`；`AppIcons.kt` 无 `autoMirror`（grep 确认）。RTL 下这些方向图标均不翻转。
- **[FT-106] → 与 A11Y-55 合并/补充**：新增证据 `PlayerSettingsSheet.kt:383` 行条目 `ChevronRight` 未镜像（对比 `SettingsComponents`、`FolderMediaItems`、`ImportComponents`、`BreadcrumbBar`、`SettingsScreen` 已手动 `scaleX` 镜像）。建议改为 `AutoMirrored` 图标或统一包装组件，避免逐处手写。
- **[A11Y-56] → 补充设置二级页转场**：`SettingsScreen.kt:295-313` 的 `AnimatedContent` 用 `targetState.ordinal` 计算 `direction * width / 10`，RTL 下仍向左/向右固定，不随布局方向镜像；与导航转场同因，建议按 `LocalLayoutDirection` 取反或使用自动镜像 slide。
- **[COPY-04] → 补充本地存储范围证据**：`about_privacy_local_preferences`（`strings.xml:33`）仅写「应用设置与更新状态」，实际 SharedPreferences 还保存网络媒体历史 URL（`NetworkMediaHistoryStore.kt:21-23` `network_media_history`）、外挂字幕关联（`SubtitleAssociationStore`）、外挂歌词关联（`LyricsAssociationStore`）、目录浏览偏好（`FolderPreferences.kt`）、通知引导标记、更新状态（`app_update`）。建议补全范围或明确「以上数据均仅存本机，不随备份/云同步」。
- **[ENG-16] → 补充 M3U 中文兜底**：`domain/M3uPlaylistPolicy.kt:29-30,139-140,192-207` 的 `FALLBACK_TITLE="未命名媒体"`、`FALLBACK_FILE_NAME_STEM="播放列表"` 会写入英文界面导出的 `.m3u8` 内容与建议文件名；建议导出层传入当前语言 fallback 或由 UI 提供，并纳入 i18n 扫描。
- **[FT-99] → 扩展/交叉引用**：M3U 导入选择器同样使用 `*/*`+`text/plain`（`FolderPlaylistImporter.kt:33-39`），选错无格式说明（见 R1B-09）；建议将「文件选择器 MIME 过宽 + 未列支持格式」统一负责或互相引用。
- **[PL-10] → 补充会话状态**：手动音轨/字幕选择（`PlayerItemState.manualTrackOverride`，`PlayerScreenState.kt:96`、`PlayerScreen.kt:343`）也不在进程恢复后保留，且重进同一媒体即丢失（见 R1B-07）；建议把该点纳入「会话状态不恢复」清单或与 R1B-07 合并。
- **[FT-83] → 补充行动层级**：等待 Wi-Fi 状态下 `UpdatePrompt.kt:410-425` 的按钮权重/禁用外观与 `:271-282` 提示条唯一移动网络动作，属于流量成本与行动层级问题（见 R1B-02），建议与 R1B-02 一并修改并统一三处文案。

## 核对过的覆盖范围

- **About / 帮助 / 隐私**：`ui/about/AboutScreen.kt`、`strings.xml`/`values-en/strings.xml`、`SettingsScreen.kt` 关于与数据入口、`docs` 无帮助页；核对版本/许可/隐私/外链（发现 R1B-03/R1B-12、RT-20 修订、COPY-04 补充）。
- **更新流程**：`update/UpdateManager.kt`、`UpdateDownloader.kt`、`UpdateWorkers.kt`、`UpdatePromptPolicy.kt`、`UpdateModels.kt`、`UpdateErrorMessages.kt`、`ui/update/UpdatePrompt.kt`、`strings_update.xml`（中英键集与占位符完全一致）；核对设置页卡片、全局提示条、就绪弹窗、等待 Wi-Fi、离线、忽略/稍后、权限返回续装、下载续传与错误态（R1B-02/R1B-04、FT-81/FT-83 修订）。
- **截图 / 分享 / 外部打开**：`ui/player/PlayerCapture.kt`、`PlayerScreenMediaCallbacks.kt`、`PlayerShareText.kt`、`PlayerMediaFileActions.kt`、`domain/MediaCapturePolicy.kt`、`PlaybackSharePolicy.kt`、`MediaFileSharePolicy.kt`、`ExternalFilePolicy.kt`、`AppNavHost.kt`（外部/深链/快捷方式）、`AndroidManifest.xml`（VIEW/SEND/SEND_MULTIPLE/queries）（R1B-01/R1B-11）。
- **录屏**：`ui/player/PlayerScreenRecording.kt`、`recording/ScreenRecordingService.kt`、`ScreenRecordingPolicy.kt`、`ScreenRecordingState.kt`、`ScreenRecordingNotifications.kt`、`RecordingLibraryImportPolicy.kt`（UX-40 修订、PL-36/42 等已覆盖）。
- **均衡器 / 音量 / 倍速 / 亮度 / 定时**：`ui/player/VolumeSheets.kt`、`SpeedSheets.kt`、`BrightnessTimerSheets.kt`、`PlayerEqualizerActions.kt`、`domain/AudioEqualizerPolicy.kt`、`VolumeGainPolicy.kt`、`PlaybackSpeedPolicy.kt`、`SleepTimerPolicy.kt`、`PlaybackEngine.kt` 均衡器部分、`AppSettingsRepository.kt` 写入路径（R1B-05、PL-48/AND-66 修订）。
- **字幕 / 音轨 / 歌词**：`ui/player/TrackSelectionSheet.kt`、`PlayerExternalSubtitle.kt`、`PlayerLyrics.kt`、`domain/SubtitleFilePolicy.kt`、`SubtitleStylePolicy.kt`、`PlaybackTrackPolicy.kt`、`LyricsPolicy.kt`、`ui/player/PlayerScreenEffects.kt` 轨道函数、`PlayerScreenState.kt`、`PlayerScreenActions.kt`、`strings_settings.xml` 首选语言（R1B-07/R1B-10、PL-10 修订）。
- **播放队列 / A-B 循环**：`ui/player/QueueSheet.kt`、`QueueItemRow.kt`、`QueueAbRepeatSection.kt`、`PlayerAbLoopActions.kt`、`domain/AbRepeatPolicy.kt`、`PlaybackQueuePolicy.kt`、`QueuePlaybackPolicy.kt`、`PlaybackShufflePolicy.kt`、`PlayerSettingsSheet.kt`、`strings_player.xml`（R1B-13；其余 PL-50/FT-103/UX-32 等已覆盖）。
- **M3U 导入导出**：`domain/M3uPlaylistPolicy.kt`、`ui/folder/FolderPlaylistImporter.kt`、`FolderPlaylistImportDialog.kt`、`FolderPlaylistExporter.kt`、`ui/components/M3uPlaylistExportController.kt`、`HistoryPlaylistExporter.kt`、`FavoritesPlaylistExporter.kt`、`strings_folder.xml`、`strings_history.xml`、`strings_favorites.xml`（R1B-09、ENG-16/FT-99 修订）。
- **快捷方式 / 磁贴 / 深链 / Widget**：`system/PlaybackTileService.kt`、`domain/TileStatePolicy.kt`、`ui/navigation/DynamicShortcutUpdater.kt`、`domain/DynamicShortcutPolicy.kt`、`domain/DeepLinkPolicy.kt`、`res/xml/shortcuts.xml`、`widget/ContinueWatchingWidgetProvider.kt`、`domain/WidgetPolicy.kt`、`strings_widget.xml`、`MainActivity.kt`、`AppNavHost.kt`（R1B-06；AND-34/45/46、PL-43/44、FT-86..94、UX-59/60/64 已覆盖）。
- **网络媒体**：`ui/home/NetworkMediaDialog.kt`、`NetworkMediaHistory.kt`、`NetworkMediaHistoryStore.kt`、`domain/NetworkMediaPolicy.kt`、`strings_home.xml`、`HomeScreen.kt`、`PlayerViewModel.kt` 外部媒体构造（R1B-01；FT-61..67、PL-14..16、COPY-01/02 已覆盖）。
- **备份恢复 / 缓存 / 失效媒体 / 恢复默认 / 应用图标**：`ui/settings/SettingsBackupSection.kt`、`domain/AppSettingsBackup.kt`、`LibraryBackup.kt`、`SettingsCacheSection.kt`、`SettingsMissingMediaSection.kt`、`SettingsResetSection.kt`、`SettingsComponents.kt`（AppIconStyleSection）、`system/AppIconManager.kt`、`res/values*/strings_settings.xml`（R1B-08/R1B-14；COPY-03/FT-71 修订）。
- **设置各子页与语言**：`SettingsScreen.kt` 全部 10 个页面与分类、`PlayerGestureSettingsSection.kt`、`PlayerOrientationSection.kt`、`SubtitlePositionSection.kt`、`SubtitleColorSection.kt`、`SettingsLibraryStatsSection.kt`、`SettingsLocal.kt`；核对中英字符串键集（无缺键、无占位符不匹配、仅品牌/格式串相同）（R1B-10、A11Y-56 修订）。
- **RTL / 英文 / 日期数字 / 多语言**：检索 `scaleX`/`left`/`right`/`Absolute`/`SimpleDateFormat`/`String.format`/`uppercase`/`toLowerCase`/硬编码中文字符串；核对 `AppIcons` 无 autoMirror、历史日期资源格式、Widget/记录文件名 Locale、`locales_config.xml`（A11Y-55/56、FT-106、FT-117、ENG-16 修订）。
- **横竖屏 / 窗口 / 折叠屏 / IME / 进程恢复**：核对 `AndroidManifest.xml` configChanges、`MainActivity.kt` 生命周期与 `savedInstanceState`、`AppNavHost.kt` 路由、各 ViewModel 初始化与 `rememberSaveable`、弹层/键盘代码（主要已被 AND-01..22、PL-09/10、FT-114、TV-33 覆盖，未发现新的独立项；手动轨道状态补充见 R1B-07）。
- **空 / 错 / 慢 / 离线 / 权限 / 部分授权**：核对首页骨架/空态、导入权限与部分授权、搜索/收藏/历史/隐藏/标签空态、M3U/字幕/歌词/备份错误映射、离线模式对更新与网络媒体的路径、录屏通知权限（除上述新增/修订外，其余与 UX-10/28/48/51/53、FT-02/12/58/61/71/74/115 等现有条目一致，未重复新增）。
- **文案一致性与音频措辞**：各域 `values/strings*.xml` 与 `values-en` 全量键集比对；核对分享、Widget、备份、恢复默认、A-B、首选语言、M3U 文案（见 R1B-13、R1B-14、ENG-16、COPY-03/FT-71 修订；COPY-07/08/09/20 等现有条目已覆盖音频措辞与复数问题）。
