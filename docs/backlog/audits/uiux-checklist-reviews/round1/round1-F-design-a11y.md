VERDICT: NEEDS_ADDITIONS

## 新增条目

## [R1F-01] 字幕文字颜色与背景预设组合在亮画面上跌破对比度，且缺少门禁
- 优先级：P2
- 类别：对比度 / 字幕可访问性
- 证据：`app/src/main/java/com/liyifan/oneframe/domain/SubtitleStylePolicy.kt:50-73`（SubtitleTextColor：WHITE #FFFFFFFF / YELLOW #FFFFEB3B / CYAN #FF80DEEA / GREEN #FFA5D6A7；SubtitleBackground：NONE/OUTLINE 透明、SEMI 0x99000000、SOLID 0xFF000000）、`:101-124`（captionStyle 直接组合任意颜色与背景）、`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt:252-278`（写入 SubtitleView）、`app/src/main/java/com/liyifan/oneframe/ui/settings/SubtitleColorSection.kt:51-64`
- 现状与影响：设置页允许 4 种文字色 × 4 种背景自由组合，无任何对比度约束或提示。按 sRGB alpha 合成计算：默认 SEMI 背景叠纯白视频帧为 #666666，WHITE 5.74:1、YELLOW 4.70:1 通过，但 CYAN 仅 3.71:1、GREEN 仅 3.49:1（均 <4.5:1）；NONE/OUTLINE 无实底，四色叠白帧分别为 1.00 / 1.22 / 1.55 / 1.64:1，叠中灰 #808080 帧时白色也仅 3.95:1（OUTLINE 只有黑色描边，文字填充本身仍无对比保证）；只有 SOLID 黑底全组合通过（12.78–21:1）。此外 CYAN (#80DEEA) 命中设计规范 frontmatter `forbidden_hues: [blue, sky, cyan, teal]`。亮色影视内容下用户选青色/绿色或「无背景」时字幕几乎不可读，`PaletteContrastTest` 也未覆盖字幕组合。
- 优化建议：默认 SEMI 底色加深到 ≥70% 黑，或对非 SOLID 背景限制/自动切换文字色；把 CYAN/GREEN 换成暖色或纯白高对比色；设置页对低对比组合标注风险或禁用；在 `PaletteContrastTest` 增加「4 色 × 4 背景 × 白/中灰/黑帧合成」断言（文本 ≥4.5:1，大字号 ≥3:1）。
- 技能依据：accessibility-audit Pass 1 Contrast and color（含背景合成）；WCAG 2.2 1.4.3；material-3 references/color-system.md（intended pairs）；docs/design-system.md frontmatter forbidden_hues。

## [R1F-02] 播放器横向滑动 seek 与双击快进/快退方向未随 RTL 镜像
- 优先级：P2
- 类别：RTL / 播放器手势
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/PlayerGestures.kt:127`、`:139`（`onHorizontalDrag(totalDx / width)` 直接传递，未读 `LocalLayoutDirection`）；`app/src/main/java/com/liyifan/oneframe/ui/player/PlayerGestureHost.kt:77-90`（双击按 `position.x` 判定，右半屏=FORWARD）、`:144-163`（`seekTargetMs(startPositionMs, durationMs, dxFraction)` 正值即向后快进）；`app/src/main/java/com/liyifan/oneframe/domain/PlayerControlMath.kt:35-42`（`positionX < width*0.25` 固定判 REWIND / `> width*0.75` 判 FORWARD）；对照 `app/src/main/java/com/liyifan/oneframe/ui/components/PlayerSeekBar.kt:171-176`、`:233-246`（进度条与键盘左右键已按 `isRtl` 镜像并含 `PlayerSeekBarRtlTest`）
- 现状与影响：RTL 语言下进度条从右向左填充、D-pad 左/右键已镜像，但手指右滑仍然快进、双击屏幕左半仍然快退；同一屏内控件方向与手势方向相反，RTL 用户形成错误肌肉记忆，HUD 的前进/后退图标方向也随之固定。现有 `A11Y-55/56` 只覆盖图标与页面转场，未覆盖播放器手势。
- 优化建议：将 `LocalLayoutDirection` 传入 `PlayerGestureLayer`/`PlayerGestureHost`；RTL 下对 `dxFraction` 取反、交换双击左/右半区语义（或明确产品决定并写入文档）；补充手势方向 RTL 单测/仪器测试，与 `PlayerSeekBarRtlTest` 对齐。
- 技能依据：WCAG 2.2 1.3.4 Orientation；mobile-app-ux-auditor RTL 适配；impeccable reference/android.md 平台一致性。

## [R1F-03] 搜索与异步加载状态缺少 liveRegion 播报（全局搜索/导入搜索/标签弹层）
- 优先级：P2
- 类别：动态播报 / 搜索与加载
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/search/SearchScreen.kt:233-280`（`SearchPhase.Loading/Results/Empty/Error` 切换均无 `liveRegion`）；`app/src/main/java/com/liyifan/oneframe/ui/search/SearchResults.kt:69-90`（结果列表无数量/状态播报）；`app/src/main/java/com/liyifan/oneframe/ui/importflow/ImportSearchResults.kt:79-100`（`SectionHeader(meta = matchedCount)` 无 `liveRegion`）；`app/src/main/java/com/liyifan/oneframe/ui/components/DelayedLoadingIndicator.kt:51-56`（只有 `contentDescription`，无 `liveRegion`）；`app/src/main/java/com/liyifan/oneframe/ui/folder/FolderTagDialog.kt:242-253`（原始 `CircularProgressIndicator` 无名称/播报）；对照正面实现 `app/src/main/java/com/liyifan/oneframe/ui/folder/FolderSearchBar.kt:177`（目录搜索计数已加 polite liveRegion）
- 现状与影响：全局搜索在 200ms 防抖后从加载静默切换到结果/空结果/错误，TalkBack 焦点停在输入框，用户既听不到「正在加载」也听不到结果数或「无结果」；导入页搜索同样只更新可见计数而不播报；标签弹层首次加载只有一个无语义名称的转圈，读屏用户无法判断是否仍在加载。违反 WCAG 4.1.3 状态消息。
- 优化建议：为搜索阶段容器（结果计数、空态、错误）添加 `semantics { liveRegion = LiveRegionMode.Polite }` 或通过 `announce` 播报一次摘要（避免对每个列表项播报）；`DelayedLoadingIndicator` 增加 liveRegion，`FolderTagDialog` 复用该组件或补 `contentDescription`；补 Compose 语义测试断言状态文案进入访问树。
- 技能依据：accessibility-audit Pass 2「Dynamic updates are announced」；aldefy accessibility.md Live Regions；WCAG 2.2 4.1.3。

## [R1F-04] MediaTagChips 标签芯片与「+」入口的可访问名称不表达编辑标签动作
- 优先级：P2
- 类别：可访问名称 / 角色
- 证据：`app/src/main/java/com/liyifan/oneframe/ui/components/MediaStatusIndicators.kt:129-151`（每个标签 `Surface.clickable(role = Role.Button, onClick = onEditTags)`，唯一文本是 `tag.name`，无 `onClickLabel`/`contentDescription`）、`:163-201`（标签非空时「+」入口的可见文本只有 `text = "+"`）；调用处 `app/src/main/java/com/liyifan/oneframe/ui/folder/FolderMediaItems.kt:224-229`、`:393-397`
- 现状与影响：TalkBack 聚焦已有标签芯片时只读「{标签名}，按钮」，无法知道点击会打开标签编辑弹层；「+」芯片读作「加号，按钮」而非「添加标签」。空标签态因为有 `media_tags_add`（「添加标签」）文案尚可，但一旦已有标签就退化为无意义名称。`A11Y-03` 只处理热区，`DS-08` 将其描述为「无名称符号」不准确（实际名称为「+」，问题是无动作语义），`A11Y-66` 只处理嵌套点击。
- 优化建议：为可点标签芯片设置 `onClickLabel = 编辑标签：{标签名}`（或 `semantics { contentDescription = ... }`），「+」入口改 `contentDescription = 添加标签` 或直接并入标签芯片的单一「编辑标签」动作；补充 Compose 语义断言。
- 技能依据：accessibility-audit Pass 2「Accessible names / link text makes sense out of context」；aldefy accessibility.md contentDescription「Specific, not generic」；WCAG 2.2 2.4.4、4.1.2。

## [R1F-05] 设计规范 §9 仍写 1.3×/1.5×/2.0× 字体档位与已不存在的 Rounded 图标白名单
- 优先级：P3
- 类别：文档与代码同构（GEB）
- 证据：`docs/design-system.md:324-325`（「FontScalePolicy 将 1.3×/1.5×/2.0× 夹取到 0.8–1.4」）；实际 `app/src/main/java/com/liyifan/oneframe/domain/AppSettings.kt:50-59` 四档为 0.9 / 1.0 / 1.15 / 1.3（`clampedThemeScale` 允许 0.8–1.4 兜底）；`docs/design-system.md:308`（写「PaletteContrastTest（8 套主题…）」与「AccessibilityGateTest（…Rounded 图标白名单）」）；实际 `PaletteContrastTest.kt:54` 遍历 `AppThemeId.entries` 九套，`AccessibilityGateTest.kt:90-138` 已无 Rounded 白名单而是禁止 Material 图标库、强制 `AppIcons`
- 现状与影响：文档给出的应用字体档位与设置页 UI 选项（小/标准/大/超大 = 0.9/1.0/1.15/1.3）完全不一致；验收章节又声称存在已删除的 Rounded 白名单与八套主题，后续 Agent 按文档写测试或排查字号叠加会误判上限（实际最坏 2.0×1.3=2.6×，不是 2.8×）。DS-62/DS-64/DSAD-16 均未列出这两处。
- 优化建议：把 §9.3 改写为「应用四档 0.9/1.0/1.15/1.3 × 系统字体倍率」，把系统 1.3×/1.5×/2.0× 巡检与设置档位分开表述；§9.1 改为九套主题、`AccessibilityGateTest` 为 AppIcons-only 图标门禁；为文档中的主题数/档位增加生成或测试校验。
- 技能依据：GEB 宣言（代码/文档两相同构）；design-system-extract Phase 5 文档一致性。

---

## 核验与修订

### 对比度计算复核（sRGB 相对亮度，与 `PaletteContrastTest.kt:17-29` 同公式）

- **DS-01：成立（补充计算）**。Hero 遮罩在 13% 高度（约 24dp）alpha≈0.36，白底合成 #A3A3A3 → 白字 2.52:1、白 0.88 3.73→2.29:1；顶端 0.52 处白字 4.29:1 仍 <4.5；顶部 36dp 处 alpha≈0.29 → 白字仅约 2.0:1。浅色四套中 Paper/Moon/Rose 的 `accent` 圆点在 0.36 合成底上为 2.50 / 2.49 / 2.84:1（<3:1），ZincLight 的 `#18181B` 为 7.02:1（通过）；「浅色四套均触发」只对白字成立，圆点仅三套暖色主题失败。
- **DS-02：成立（补充）**。顶部 0.46 黑叠白 → 白字 3.45:1（清单 3.47 近似）、白 0.78 2.74:1（清单 2.76 近似）；常驻标题 0.42 → 白字 3.03:1、白 0.78 2.45:1；底部 0.32→0.68 段前段白字 2.24:1。数值与结论成立。
- **DS-04 / A11Y-53：成立**。`PaletteContrastTest.kt:126-141` 只断言 `overlayAccent/overlayWarning` 对 `Color.Black` ≥4.5，不合成叠层，也不覆盖 Widget/进度条。
- **DS-05：成立（数值全部复核一致）**。`warning/surfaceHigh`：ZincLight 3.96、Paper 4.03、Moon 4.33、Rose 4.08；`error/surfaceHigh` Paper 4.44；`textTertiary/surfaceHigh` Paper 4.34、Moon 4.02、Rose 3.87、Pine 4.45；高对比 `accent/surfaceHigh` Paper 4.29、Pine 3.73；补充 `Rose error/surfaceHigh` 4.50 刚好达标，`InkGilt textTertiary/surfaceHigh` 4.58 达标。
- **DS-12：成立（轻微修正）**。`AppPrimaryButton` 实色 accent 上 2dp accent 外环确实与底色同色不可见，但 1dp `onAccent` 内环（`AppFocusIndication.kt:166-193`）仍可见且与 accent 对比足够，属「焦点环退化为 1dp 内线 + 圆角错位」而非完全无焦点。
- **DS-14：成立且比清单更严重（需修正数值）**。按钮位于 Hero 约 73%–100% 高度，对应遮罩 alpha≈0.55–0.90，不是 1.5–2.8 下限。实算 Paper/Moon/Rose 的 accent 对合成底：alpha 0.55 时 1.32–1.51:1，0.65 时 1.02–1.12:1，0.75 时 1.45–1.65:1（底边 0.9 才到 2.45–2.80:1）；ZincLight 的 `#18181B` 在 0.7–0.9 遮罩上更低至 1.01–2.10:1。四套浅色主题全部失败。
- **DS-16：成立**。高对比 `accentContainer = surfaceHigh` 后 `accent/accentContainer` Paper 4.29、Pine 3.73 与清单一致；另可见 `onAccentContainer` 已改为 `textPrimary` 因此该配对本身通过，问题只在 accent 文字/图标压容器。
- **DS-18：成立（数值补正）**。`outline` 对 surface 实算 1.27（ZincDark）–2.01（Amoled），清单「1.2–1.8」上界略低；`controlBorder = textTertiary` 对全部表面对比均 ≥3:1（最低 Rose/surfaceHigh 3.87）。`PaletteContrastTest.control_borders_meet_three_to_one_on_all_surfaces` 只测试 `controlBorder`，未约束 `ColorScheme.outline`，DS-18 的「Material3 默认边框失效」成立。
- **DS-19 / DSAD-15：成立（补充核查）**。检查 material3 1.3.1 `ColorScheme.class`：全部 38 个角色均被 `toColorScheme()` 覆盖，该版本无 `primaryFixed/onPrimaryFixed` 等 fixed 角色，因此不存在未映射角色泄露 M3 基线紫；问题确为 secondary/tertiary 折叠为 accent、`errorContainer=surfaceHigh`、`surfaceTint=surface` 等语义压平。
- **DS-20 / DSAD-13：成立**。`values/widget_colors.xml` 与 `values-night/widget_colors.xml` 固定 Zinc 浅/深，进度色浅色 `#AD3622`、深色 `#FAFAFA`；`ic_widget_play.xml:8`/`ic_widget_pause.xml:8` 填死 `#FFAD3622`，不随主题。
- **DS-21：成立**。`AppSnackbarHost.kt:24-32` 容器 `surfaceElevated`；实算 ZincLight `#F4F4F5`/`#FAFAFA` 1.05:1（清单 1.07 近似）、ZincDark `#18181B`/`#09090B` 1.12:1。
- **DS-46：成立**。`Type.kt` 仅定义 12 个样式，`displayLarge/displayMedium/headlineLarge` 回落 `Typography()` 默认；当前无调用但属未来泄露点。
- **DS-59：成立**。规范 `docs/design-system.md:124` 写「进度条与激活态仍使用当前主题 accent」，代码 `MediaBadges.kt:65` 浅色主题用纯白、深色用 accent；`PlayerSeekBar` 浅色用 `overlayAccent` 白色。
- **DS-60：成立**。规范 `:206` 次按钮 `outline`、`:274` 拖拽条 `outline`，代码 `AppButtons.kt:134`、`PlayerSheets.kt:116`、`FolderTagDialog.kt:100` 已用 `controlBorder`；`ui/components/CLAUDE.md:7` 仍写 outline。
- **DS-61：成立**。规范 `:126` 称未写 `windowLightNavigationBar`；`values-v27/themes.xml:14` 等与 `values-v31/themes.xml:11` 均已写。
- **DS-62：成立**。`docs/design-assets/color-vision-audit.md:3,7` 与 `docs/design-system.md:308` 仍写八套，测试遍历九套。
- **DS-63：需修正（表述）**。规范 `:213` 的「76dp 时间气泡」本身正确（无预览气泡就是 76dp，`PlayerSeekBar.kt:302`）；真正失真的是 `ui/components/CLAUDE.md:14` 的「112dp 帧缩略图」与代码 188dp / 176×99dp 不符，且规范漏写 188dp 含预览态。建议把该条证据改为 L2 文档 112dp。
- **DS-64：成立**。frontmatter `:5` 为 2.1，变更记录 `:355-357` 为 2.0→2.3→2.2→2.1。
- **DS-65：成立（补充范围）**。`HomeNavigationRail.kt:2` 仍写 Icons.Rounded；同类过期 L3 还有 `BreadcrumbBar.kt:2`（称 material3 图标 ChevronRight，实际 AppIcons）、`HomeScreen.kt:2`（「图标（含 Rounded.Link）」）、`PlayerLockOverlay.kt:2`（「Material3 图标（Lock、LockOpen）」）。
- **DS-72：成立（补充）**。`MainActivity.kt:322-333` 立即切系统栏与窗口底色；除系统栏外，根 `Box(...background(palette.background))` 也直接用目标 `palette`，而 `OneFrameTheme` 内页面色仍需 180ms 动画，切换瞬间背景与页面/文字动画不同步。
- **A11Y-46 / A11Y-47：误报（核心论断不成立，需重写或删除）**。Compose 1.7.6 的 `androidx.compose.ui.platform.WindowRecomposer_androidKt` 内置 `getAnimationScaleFlowFor`/`MotionDurationScaleImpl`，由 `WindowRecomposer` 读取系统 `Settings.Global.ANIMATOR_DURATION_SCALE` 并注入 Composer 上下文（已在 Gradle 缓存 ui-release.aar classes.jar 中核实类名）；因此 `tween`、`animate*AsState`、`updateTransition`、`AnimatedVisibility`、`AnimatedContent` 及 `animateScrollTo` 在系统动画缩放为 0 时自动跳到终态，规范 §324 的说明是正确的。所谓「grep 0 命中所以照常播放」忽略了框架层适配。剩余可选改进仅：无应用内单独「减少动效」开关（Android 以系统 animator scale=0 表达，非必需）、`delay()` 自动隐藏计时不属于动画；`A11Y-47` 的门禁需求随之消失，最多改为「scale=0 时 UI 测试验证动画瞬间完成」。
- **A11Y-48：成立**，数值与 DS-02 一致（3.45 / 2.74）。
- **A11Y-49：需修正（关键事实错误 + 证据补充）**。`PlayerScreenLayout.kt:406-420` 视频底部控制层并非「没有底部遮罩」，而是存在 `Transparent → 0.32 → 0.68` 垂直渐变且包住 `bottomControlsContent`。真实缺口是：① 时间行次要文字 `White 64%` 即使叠在底部 0.68 黑上也只有 **4.34:1**（<4.5），前段 0.32 处低至 1.72:1；② `PlayerSeekBar`（`PlayerSeekBar.kt:120-124`）位于渐变上沿（约 15%–26% 高度，alpha≈0.10–0.17），叠纯白帧时白色 thumb/active 仅 **1.47:1**、白 20% 轨道 1.08:1，深色主题 `overlayAccent(darkBackground=true)` 返回 accent（ZincDark/Amoled `#FAFAFA` 1.41:1、InkGilt 1.55:1、NightBerry 1.73:1、Pine 2.13:1，全部 <3:1）。修正建议：把「没有底部遮罩」改为「底部渐变上沿透明、进度条区几乎无遮罩」，并把 PlayerSeekBar 轨道/滑块纳入同一条或单列；修复建议仍成立。
- **A11Y-50：成立（数值近似）**。30% 处 alpha 0.16 白字 1.45:1、白 0.86 1.38:1；58% 处 alpha 0.36 白字 2.52:1、白 0.86 2.25:1；标题/进度行实际落在 40%–60% 区间约 1.9–2.5:1，均低于 4.5/3:1。
- **A11Y-51：需修正（范围扩大）**。不只浅色主题：`PlaybackProgressBar`（`MediaBadges.kt:58-70`）在浅色主题填充纯白（对纯白缩略图 1.00:1）；深色主题填充 `appColors.accent`，在纯白缩略图上 ZincDark/Amoled `#FAFAFA` 1.04:1、InkGilt `#D8A25B` 2.22:1、NightBerry `#E08A9C` 2.45:1、Pine `#DF7444` 2.95:1，**九套主题全部 <3:1**；轨道 `White 24%` 叠白约 1.34:1。建议标题与建议改为「全主题 PlaybackProgressBar 在亮缩略图上不达标」，修复同一方案（暗底轨道 + 高对比填充或描边）。
- **A11Y-52：成立**。实算 widget 进度轨道 `#E4E4E7`/`#FAFAFA` = 1.22:1，`#27272A`/`#111113` = 1.27:1，与清单完全一致。
- **SLOP-01：成立（数值微调）**。音频页 `centerControlsContent` 未传 `transparentBackground`（默认 false），主键为纯白 72dp 圆、边框 `appColors.outline`，铺在 `appColors.background` 上：ZincLight 白/底 1.04:1、Paper 1.17:1、Moon 1.13:1、Rose 1.12:1；`outline` 边 1.28–1.48:1（清单 1.0–1.1 / 1.4 基本准确，Paper 1.17 略高于 1.1）。
- **A11Y-38：需修正（倍率上限）**。代码四档为 0.9/1.0/1.15/1.3，`parseFontScale` 只接受四档，最坏组合是 2.0×1.3 = **2.6×** 而非 2.8×（0.8–1.4 只是 `clampedThemeScale` 兜底范围，正常 UI 不可达 1.4）。核心问题（只缩放 sp、dp 固定、无总上限、固定高度组件裁切）仍成立。
- **A11Y-05：成立（证据可扩充）**。M3 1.3.1 `TextButton` 默认最小高 40dp；全 ui 共 48 处 `TextButton(`，清单列出约 23 处，未列出的如 `HomeRails.kt:69,80,122`、`HomeDialogs.kt:263,278`、`NetworkMediaDialog.kt:227,270,283`、`RenameMediaDialog.kt:160,175`、`FolderTagDialog.kt:292`、`FolderPlaylistImportDialog.kt:102,114`、`TagsScreen.kt:365`、`HistoryExportAction.kt:73`、`PlayerNotificationPermission.kt:176,195`、`QueueSheet.kt:176` 同样为默认 40dp（`HomeComponents.kt:593` 已显式 48dp 例外）。
- **A11Y-06 / DS-06：成立**。精确扫描 `ui/**` 裸 `IconButton(` = 41 处、`AppFocusIconButton(` = 10 处，与 DS-06 的 41 一致；`AppFocusIconButton` 外其余确实无焦点环。
- **DS-08 / A11Y-03：成立（细项修正）**。「+」不是「无名称」，其可见文本 `"+"` 会成为可访问名称（读作「加号」），问题是无动作语义，见 R1F-04；热区约 18–22dp 与嵌套点击结论成立。
- **DS-03 / DSAD-18：需修正细节**。缺失项准确说是：`Theme.OneFrame.AmoledBlack` 仅在 `values/themes.xml:99-103` 定义，`values-v27`/`values-v31` 无覆盖，因此 API 27+ 继承 `values-v27/themes.xml:9` 的 `windowLightNavigationBar=true`，API 31+ 还继承 `values-v31/themes.xml:5` 的 `android:windowSplashScreenBackground=@color/app_background`（#FAFAFA），且 `Theme.OneFrame.Splash.AmoledBlack` 依赖该父主题导致冷启动白屏 + 深色导航栏用浅色图标；但清单所称「缺少 colorEdgeEffect 的限定覆盖」不准确——`colorEdgeEffect` 已在 `values/themes.xml:102` 的 AmoledBlack 默认样式定义，可正常解析。建议同步补齐 `windowLightNavigationBar=false`、`android:windowSplashScreenBackground=@color/startup_amoled_black`（或 v31 Splash 样式），并加 Theme 枚举 ↔ 资源目录一致性测试。
- **A11Y-62：成立（补充）**。`AccessibilityGateTest.kt:89-145` 四个测试只做字符串包含扫描（`contentDescription` 关键字、`IconButton` 块内非空描述/`Text(`、禁 Material 图标 import），完全不检查触摸目标（44/48dp）、`OutlinedTextField` label、`selectableGroup`、role、liveRegion；`hasNonEmptyDescription` 正则本身可被同块内的注释外字符串满足。
- **DSAD-17：成立**。`DesignSystemGateTest.kt:48-62` 仅匹配 `Color(0x...)`，`:88-101` 仅匹配 `Modifier.size(N.dp)`，`:64-85` 只匹配数字 tween/CubicBezierEasing/spring（不拦截缺 easing）；`RoundedCornerShape(`、`Color.Black/White.copy`、`.dp` 字面量均放行。
- **SLOP-16 / A11Y-03：成立**，与 DS-08 重复，实际热区高度按 `labelSmall 11sp`（行高约 15sp）+ vertical 2dp×2 ≈ 19–22dp。

---

## 已核对覆盖点

- 技能参考已阅读并对照：`~/.claude/plugins/cache/material-3-skill/.../SKILL.md`、`references/color-system.md`、`references/theming-and-dynamic-color.md`；`~/.claude/skills/accessibility-audit/SKILL.md`；`~/.claude/skills/impeccable/reference/android.md`、`audit.native.md`；`design-system-adoption/SKILL.md`、`design-system-extract/SKILL.md`；`unslop-anything/reference/android.md`。
- 项目文档已核对：`docs/design-system.md`（frontmatter、§2.2、§3 字体表、§5 组件、§6 页面、§9 验收/辅助功能/评估/变更记录）、`docs/design-assets/contrast-matrix.md`、`docs/design-assets/color-vision-audit.md`。
- 源码已逐段核对：`ui/theme/Color.kt`、`Theme.kt`、`Type.kt`、`Motion.kt`、`Spacing.kt`、`ComponentTokens.kt`、`ControlColors.kt`、`AppFocusIndication.kt`、`AppIcons.kt`；`ui/components/AppButtons.kt`、`AppTopBar.kt`、`BreadcrumbBar.kt`、`MediaBadges.kt`、`MediaStatusIndicators.kt`、`MediaThumbnail.kt`、`PlayerSeekBar.kt`、`PlayerGestures.kt`、`AppFocusIconButton.kt`、`DelayedLoadingIndicator.kt`、`SkeletonPlaceholder.kt`、`AppSnackbarHost.kt`；`ui/home/HomeComponents.kt`、`HomeNavigationRail.kt`、`HomeRails.kt`；`ui/player/PlayerScreenLayout.kt`、`PlayerControls.kt`、`PlayerOverlays.kt`、`PlayerAudioLayout.kt`、`PlayerSettingsSheet.kt`、`PlayerLockOverlay.kt`、`PlayerPressRepeat.kt`、`PlayerLyrics.kt`、`PlayerStateViews.kt`、`SpeedSheets.kt`、`VolumeSheets.kt`、`BrightnessTimerSheets.kt`、`QueueItemRow.kt`、`PlayerGestureHost.kt`；`ui/settings/SettingsComponents.kt`、`SubtitleColorSection.kt`、`SettingsScreen.kt`（关键段）；`ui/folder/FolderMediaItems.kt`、`FolderSearchBar.kt`、`FolderTagDialog.kt`；`ui/search/SearchScreen.kt`、`SearchResults.kt`；`ui/importflow/ImportSearchBar.kt`、`ImportSearchResults.kt`；`ui/about/AboutScreen.kt`；`widget/ContinueWatchingWidgetProvider.kt`、`playback/PlaybackService.kt`、`domain/SubtitleStylePolicy.kt`、`domain/AppSettings.kt`、`domain/StartupThemePolicy.kt`；`MainActivity.kt`；`res/values*/themes.xml`、`colors.xml`、`widget_colors.xml`、`widget_continue_watching.xml`、`widget_background.xml`、`ic_widget_play.xml`。
- 测试门禁已核对：`PaletteContrastTest.kt`（18 组配对遍历九套、图形色/控件边框/开关/色弱 Machado 矩阵/表面 ΔL/高对比容器断言）、`DesignSystemGateTest.kt`、`AccessibilityGateTest.kt`，并核验 Compose `ui 1.7.6` 的 `MotionDurationScale`/`WindowRecomposer` 类与 material3 1.3.1 `ColorScheme` 字段。
- 重点复核并判定的对比度：Hero 四段遮罩合成（DS-01/A11Y-50）、播放器顶栏与常驻标题遮罩（DS-02/A11Y-48）、播放器底部渐变与 seekbar（A11Y-49）、Hero 主 CTA（DS-14）、高对比 accentContainer（DS-16）、`outline` 与 `controlBorder`（DS-18）、`surfaceElevated/surfaceHigh` 缺口（DS-05）、Snackbar 容器（DS-21）、音频页白主键（SLOP-01）、Widget 进度轨与描边（A11Y-52，描边 1.22/1.32 未单列）、PlaybackProgressBar 全主题（A11Y-51）、字幕 4×4 组合（R1F-01）。
- 已确认通过/无新缺陷的方向：Material3 `toColorScheme` 角色完整无紫色泄露；九套主题基础配对全部 ≥4.5:1，主文字 ≥7:1，controlBorder/功能图标 ≥3:1；无蓝紫强调色与色弱距离门禁；Widget 根节点动态描述包含标题/进度、播放键 48dp；播放器手势在 TalkBack 触摸探索时禁用；`PlayerSeekBar` 语义/自定义动作/RTL/键盘完整；`PlayerSeekBarRtlTest`、`BreadcrumbBarRtlTest`；`AppTopBar` 返回键焦点环；`AppFocusIndication` 双色环与按压覆盖；高对比文字 `withHighContrast` 边框 ≥4.5；系统字体的 Compose MotionDurationScale 自动适配；动态取色不启用为文档化决定（DSAD-23）；骨架屏无无限动画；`AppStatusMessage`/`AppButtons`/主题卡/选择态均有图标+文字双编码。
- 未做运行时验证（任务禁止跑 Gradle/构建），所有比值均为按源码色值与 sRGB alpha 合成的静态计算；Compose 行为结论来自 Gradle 缓存中实际依赖 AAR 的类清单。
