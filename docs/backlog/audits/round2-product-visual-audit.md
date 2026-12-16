# Round 2 产品与视觉清单审核（OneFrame / 一格）

> 审核对象：`.tmp/backlog/round1-product.md`（304 条）与 `.tmp/backlog/round1-visual.md`（187 条）
> 事实基线：`app/build.gradle.kts` versionCode 5 / versionName 0.3.1；当前 HEAD `e978ca5`（v0.3.1）；`db96a27` 已修复播放器浅色主题。
> 核实文件：README.md、docs/design-system.md、docs/interaction-design.md、docs/feature-ledger.md、docs/release.md、ui/ 与 res/ 源码、`.tmp/design-20261216/`、`.gitignore`。

## A 事实修正

| # | 对象 | 原断言 / 状态 | 核实结果 | 修正建议 |
|---|---|---|---|---|
| A1 | 两份清单基线（product L3、visual L3） | 基线写成 **v0.3.0** | 当前已发布 **v0.3.1**（versionCode 5）；`db96a27` 修复浅色主题下视频主播放键、音频页控件、进度条与弹层滑杆；`docs/release.md` 已记录 v0.3.0 与 v0.3.1 | 两份清单基线改为 v0.3.1；所有涉及浅色播放器的状态按 v0.3.1 重判 |
| A2 | README 文档状态 | 任务提示「README 已写 v0.3.0/0.3.1」 | **不成立**：README.md L5 仍为「v0.2.1 新包名版」；仅 `docs/release.md` 记录 v0.3.0/v0.3.1 | 新增文档同步项：README L5 与「验证状态」更新到 v0.3.1，记录浅色主题修复 |
| A3 | docs/feature-ledger.md | 视为已同步 | L92 仍写旧主题名「极光/暖琥珀截图」；L110 写「已有 17 个 Compose UI / 端到端仪器测试」，与文首、README 的 **20 个**冲突；无 v0.3.1 行 | 更新为当前八套主题名与 20 个测试，并补 v0.3.0/v0.3.1 记录 |
| A4 | 视觉 A30 与 DS §2.2 L116 | ① DS 写 `themes.xml` 的 `windowLightNavigationBar` 为 true；② A30 要求「themes.xml 补齐 windowLightNavigationBar」 | `themes.xml` 仅含 `windowLightStatusBar=true`，无 `windowLightNavigationBar`；系统栏明暗在运行时由 `MainActivity.kt` L57–61 的 `isAppearanceLightStatusBars/isAppearanceLightNavigationBars` 设置。`android:windowLightNavigationBar` 为 **API 27+** 属性，项目 minSdk 26，不能直接加进基础 `themes.xml` | A30 改写为「修正 DS §2.2 L116 错误断言」；若需冷启动导航栏一致性，只能放 `values-v27/themes.xml`，不是基础 values |
| A5 | DS §2.2 L114 | 「播放器控件属于覆盖层，不随主题变色」 | 与 v0.3.1 不符：音频页控件已改用 `appColors` 主题色；视频遮罩在浅色主题使用白色 accent；主播放键图标固定深色墨色 `PlayerPlayIconInk`（PlayerControls.kt L70）；`PlayerSeekBar` 新增 `darkBackground` 明暗分支 | 文档拆成「视频遮罩覆盖层（固定中性黑白 + 浅色主题白色 accent）」与「音频页（跟随主题）」两段 |
| A6 | DS §1.1 规则 3 | 「一级文字与背景对比度 ≥ 7:1……由 PaletteContrastTest 自动断言」 | `PaletteContrastTest` 的 18 组配对全部只断言 **≥ 4.5:1**，包含 textPrimary/background 与 textPrimary/surface，并未断言 7:1 | 二选一：新增 textPrimary 7:1 断言并实测 8 套主题，或把规范改为 ≥4.5:1；不可保留「7:1 由测试断言」的失实描述 |
| A7 | 视觉 A11（主题卡选中态） | 状态 🔧、P1（待做） | **已落地**：`SettingsScreen.kt` L248–282 已有 2dp accent 边框、20dp accent 圆形勾选标记（`Icons.Rounded.Check`）、`selectable(role = Role.RadioButton)` 三重编码 | 状态改为 ✅；若需加强，只剩截图文案/对比度验收 |
| A8 | 视觉 A10（ThemeMiniPreview） | 🔧「替代抽象色块，升级为真实组件缩略」 | 现有 `ThemeMiniPreview` 已是 68dp 组件缩略（30×20 surfaceElevated 缩略块、两条文字条、accent/surfaceHigh 胶囊、进度条）；外层预览框 `shapes.extraSmall`=**6dp** 且内层缩略块 `RoundedCornerShape(6.dp)`；主题卡整体 `shapes.medium`=12dp | 改写为「在现有组件缩略上深化（Hero/按钮/进度细节与 6dp 圆角统一为 token）」，删除「替代抽象色块」 |
| A9 | 视觉 E14（HUD 视觉） | 「黑 76% 底、1.1s 淡出、0.92→1 缩放入场」 | 实测：`PlayerHudPill` 底色 **Black 78%**，进入 `fadeIn(130)+scaleIn(150, initialScale=0.9)`，退出 `fadeOut(180)`，自动隐藏 1.1s；`0.92/0.94` 是视频中心控制组的 `scaleIn/scaleOut`（PlayerScreen.kt L697–698）；长按提示条才是 Black 76%、无缩放（PlayerControls.kt L504） | 按三套浮层分别写实数值；DS §7「HUD 从 0.9 起」正确，以此为准 |
| A10 | 视觉 F12（硬编码颜色门禁） | 「当前 grep 为 0」 | **错误**：`ui/theme` 外有 `PlayerControls.kt` L70 `Color(0xFF14120F)`；UI 源码中 `Color.White`/`Color.Black` 共 57 处（遮罩、角标、播放器叠层等） | 门禁须允许「覆盖层中性黑白」白名单，并把 `PlayerPlayIconInk` 等专用色收进 theme token；现状基线记为 1 处 hex + 57 处中性色 |
| A11 | 视觉 F32（DS §2 色值表） | 「§2 仅列 6 列」 | DS §2 主题表共 **7 列**，色值只有 4 列（背景/表面/抬升表面/强调色）；`AppColors` 共 15 个颜色字段（另有 isLight） | 改为「仅列出 15 个颜色字段中的 4 个，缺 surfaceHigh/outline/borderSubtle/onAccent/accentContainer/warning/error/三级文字色」 |
| A12 | 视觉 A32（媒体遮罩 accent 对比） | 仍为 ⬜ P1 待检查 | v0.3.1 已覆盖视频进度条/滑块/激活图标在浅色主题用白色 accent，并固定主播放键墨色；**残留问题**：`PlayerHudPill` 的音量/亮度 level bar 填充仍用 `appColors.accent`（PlayerControls.kt L486），在锌白主题 accent `#18181B` 落在 78% 黑底上近乎不可见 | 改写 A32 为具体条目：修复 HUD 进度条填充在浅色主题的对比度（改用白色或 `PlayerHudPill` 专用 token），并纳入截图验收 |
| A13 | 视觉 A31（播放器系统栏） | 🔧 描述为功能缺口 | 代码已实现：`PlayerScreenEffects.kt` L122–124 视频强制浅色图标（`lightIcons=false`）、音频跟随主题；L144–157 离开恢复 | 状态改为 🧪/待补自动化回归测试，不再当作未实现功能 |
| A14 | 视觉 A13（主题切换联动） | 🔧 P1 | `MainActivity.kt` L57–63 的 `SideEffect` 已在主题变更时同步设置状态栏/导航栏图标明暗与窗口底色 | 状态改为 🧪（待录屏/截图确认无闪烁），不必重复开发 |
| A15 | 视觉 A29（启动窗口底色） | ⬜ P1「固定 #FAFAFA」 | 属实：`themes.xml` 启动窗口底色固定 `@color/app_background=#FAFAFA`，仅冷启动首帧；运行时窗口底色已由 MainActivity SideEffect 更新 | 保留条目，明确范围为「冷启动窗口（深色主题启动闪白）」 |
| A16 | Product L145（长按倍速设置入口） | 「设置页无入口；提示条硬编码常量」 | 半对半错：`SettingsScreen.kt` L170、L418–444 已渲染 `LongPressInfoRow` 显示 `settings.longPressSpeed`，但为**只读说明无调节控件**；`PlayerControls.kt` L519 与 `PlaybackSpeedPolicy.kt` L44 实际用的是常量 `LONG_PRESS_SPEED = 2f`，设置的 `longPressSpeed` 未接入生效逻辑 | 改写为「把设置项 longPressSpeed 接入 PlaybackSpeedPolicy 生效逻辑，并开放可调节入口」，现状写「仅只读展示、未接线」 |
| A17 | 视觉清单总览表 | D 方向条目数写 34，总合计 187 | 实际 D1–D35 共 **35** 条；合计 187 与状态拆分（✅20 / 🔧49 / ⬜111 / 🔀7）均准确；产品清单 304 条计数准确 | 总览表 D 行由 34 改为 35；其余计数保留 |
| A18 | 已核实为真的关键断言 | — | shapes 6/10/12/16/24（Type.kt L113–119）；`.gitignore` 已含 `/.tmp/` 与 `/.smyw/`；旧 `ic_launcher.xml` 仍含 `#FF4CC9F0`；`PlaybackService` L188 `setSmallIcon(R.drawable.ic_launcher)`；B19 的 `Icons.Rounded` 27 个 + `AutoMirrored.Rounded.ArrowBack` 1 个 = 28 个；A16 锌夜 borderSubtle/surfaceHigh/outline 均 `#27272A`；D31 竖屏封面 196dp；D23 目录媒体卡 16:10；E3 AppButtons 文件头写 12dp 而实际 `shapes.small`=10dp；F21 `omitted` 仍为 5 项 | 无需修改，可作为后续回归锚点 |
| A19 | 视觉 B3/B4 与 DS §8 | 图标待拍板 | `.tmp/design-20261216/icons/` 七个方向 SVG、exports、showcase 均在，但位于 gitignore 的 `.tmp/` 下；DS §8 已如实写旧占位 | 保留 B3/B4/B7/F18；F18 资产迁入版本化目录优先级建议提到 P0（与 B3/B4 绑定） |

## B 新增产品与视觉条目

> 说明：每条只描述一件事。优先级 P0 阻断/明显缺陷，P1 近期高价值，P2 中期打磨，P3 远期。依据中的 NUDGE=Shift Nudge 16 原则，QIAOMU=qiaomu 风格/词典，IMP=impeccable（android/craft-floor），DSYS=design-system 技能，STYLE=ui-styling/shadcn 规范，LOGO=logo-generator 技能。

### B1 播放器控件与浮层视觉（12 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-001 | 定义 320dp 窄屏下视频五键控制组（48+52+72+52+48 + 4×8dp=304dp，加两侧 16dp 栅格=336dp）的溢出收缩规则：缩间距或步长键改 48dp | 播放器视觉 | P1 | PlayerControls.kt PlayerCenterControls；NUDGE 16；IMP craft-floor |
| R2PV-002 | 修复 `PlayerHudPill` 音量/亮度进度条填充在浅色主题的近黑不可见问题：改用白色或专用 HUD 填充 token | 播放器视觉 | P0 | PlayerControls.kt L486 `appColors.accent`；NUDGE 15 对比度；IMP android |
| R2PV-003 | 建立三套浮层的视觉角色 token 表：瞬时 HUD（78% 黑底、0.9 缩放入场）、长按倍速条（76% 黑底、无缩放）、进度拖动气泡（surfaceElevated、8dp 圆角），禁止互相混用 | 播放器视觉 | P2 | PlayerScreen.kt L733、PlayerControls.kt L459/L504、PlayerSeekBar.kt；NUDGE 13 视觉；DSYS component tokens |
| R2PV-004 | 音量超过 100% 时 HUD 与音量弹层统一用 `warning` 色并显示「软件增益 ×N.NN」标识，区分普通音量与增益音量 | 播放器视觉 | P1 | VolumeGainPolicy、PlayerControls HUD；DS §2 warning 用途；NUDGE 4 沟通 |
| R2PV-005 | 为左右半屏纵向手势加入首次使用引导浮层（左侧亮度/右侧音量图标 + 文案，可永久关闭），并让调节中 HUD 带左/右位置提示 | 播放器视觉 | P2 | PlayerGestureHandlers；NUDGE 9 可供性；IMP craft-floor |
| R2PV-006 | 把 HUD 垂直定位偏移 `-112dp`（PlayerScreen.kt L732）改为相对底栏高度的锚点规则，覆盖横屏/矮屏与字幕安全区，避免遮挡中心控制组 | 播放器视觉 | P2 | PlayerScreen.kt；IMP layout adaptation；QIAOMU 词典「光学居中」 |
| R2PV-007 | 设计控制层锁定状态的视觉：锁定按钮激活色、锁定后隐藏其他控制、长按解锁进度提示；解锁前后主播放键可见性规则 | 播放器视觉 | P2 | 产品清单 L160；NUDGE 9；DS §1.3 非颜色唯一编码 |
| R2PV-008 | 定义字幕默认样式 token：字号 16sp/20sp 两档、行高 1.35、白字 + 70% 黑底或黑描边、底部安全距离 48dp、最多 2 行；写入 DS §6.5 | 播放器视觉 | P1 | 产品清单字幕 115–125；NUDGE 1 排版/15 对比度；IMP craft-floor |
| R2PV-009 | 字幕样式设置页提供实时预览小窗：至少在白底、深色底、复杂画面三种背景上即时展示字号/颜色/描边/位置效果 | 播放器视觉 | P2 | 产品清单 L122；NUDGE 13 视觉；QIAOMU 词典 |
| R2PV-010 | 定义音轨/字幕轨道选择弹层视觉：轨道名 + 语言/声道标签 + 选中勾选 + 「关闭字幕」行 + 默认轨道标记 | 播放器视觉 | P2 | 产品清单 L114–115；UI-styling/shadcn 选择列表规范；NUDGE 2 网格 |
| R2PV-011 | 规范控制层与顶栏/底栏/中心组显隐的分层时间（中心先 160→180ms，栏 180/160ms）并与系统栏显隐节奏一致，避免同帧齐跳 | 播放器视觉 | P2 | PlayerScreen.kt L491–725；NUDGE 10 动效；IMP motion |
| R2PV-012 | 规定视频顶栏最多 3 个操作图标，超出功能（如投屏、音轨、字幕、更多）统一收进「更多」菜单，并定义菜单图标与排序 | 播放器视觉 | P2 | PlayerControls.kt TopBarOverlay；产品 L175；NUDGE 11 希克定律 |

### B2 媒体库 / 聚合 / 历史 / 检索视觉（15 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-013 | 设计剧集/系列聚合卡片：封面、集数徽标「12 集」、整季进度条、继续观看主按钮，与普通文件夹卡视觉区分 | 媒体库视觉 | P1 | 产品 L27；NUDGE 2 网格/5 比例；QIAOMU 卡片词典 |
| R2PV-014 | 设计剧集详情/分季页：季切换芯片、每集行（S01E01 + 标题 + 时长 + 进度）、当前集 accent 高亮、批量/连续播放入口 | 媒体库视觉 | P1 | 产品 L27；NUDGE 2/7；DS §4.2 形状 |
| R2PV-015 | 设计完整「播放历史」页：按日期分组标题（今天/昨天/本周）、条目行信息层级、进度条、空态与加载骨架 | 媒体库视觉 | P1 | 产品 L31；QIAOMU 49/58 空态；NUDGE 16 |
| R2PV-016 | 历史页清除操作视觉：单条滑动/长按删除、顶部「清空全部」用次要文字按钮 + 危险确认弹层，成功后 Snackbar 提供撤销 | 媒体库视觉 | P2 | 产品 L31/L264；NUDGE 9/15；IMP craft-floor |
| R2PV-017 | 定义收藏星标视觉：缩略图/列表行角标与时长角标避让、未选/已选图标切换与触觉反馈、收藏页空态 | 媒体库视觉 | P1 | 产品 L23–24；DS §1.3 非颜色唯一编码；NUDGE 15 |
| R2PV-018 | 设计批量多选模式视觉：顶栏计数/全选/取消、缩略图选中遮罩 + 勾选圈、未选/禁用态对比度 | 媒体库视觉 | P1 | 产品 L39；DS §6.4；NUDGE 15 |
| R2PV-019 | 设计批量底部操作栏：最多 4 个主操作 + 「更多」溢出、危险项 error 色、避开导航栏安全区 | 媒体库视觉 | P1 | 产品 L40；IMP android.md safe-area；DS §4.3 |
| R2PV-020 | 设计批量/移除操作影响确认弹层视觉：条目数量突出、说明「仅移除库记录，不删除原文件」、主次按钮层级 | 媒体库视觉 | P2 | 产品 L41；NUDGE 4 沟通/9；QIAOMU 46 底部面板 |
| R2PV-021 | 设计播放队列弹层视觉：当前播放项 accent 高亮、拖拽把手、40dp 缩略图、单条移除按钮、循环/随机切换入口 | 媒体库视觉 | P1 | 产品 L103–106；QIAOMU 46 底部面板；NUDGE 2 |
| R2PV-022 | 设计播放列表/合集封面视觉：自动取前 4 项拼图（复用 FolderCoverMosaic 规则）、空列表插画与新建入口 | 媒体库视觉 | P2 | 产品 L29；HomeScreen FolderCoverMosaic；QIAOMU 58 |
| R2PV-023 | 规定搜索界面视觉：顶栏搜索框激活/清除按钮、结果高亮用 accentContainer 底不改排版、长路径中间省略、高亮片段上下文省略规则 | 媒体库视觉 | P1 | 产品 L8–9；QIAOMU 14 文本截断；NUDGE 16 |
| R2PV-024 | 规定筛选/排序芯片栏视觉：横向滚动边缘渐隐、已选筛选计数徽标、芯片 44dp 高、与排序按钮同一行时的换行规则 | 媒体库视觉 | P1 | 产品 L12/16；DS §4.3；QIAOMU 61 切换组 |
| R2PV-025 | 规范排序下拉菜单视觉：当前排序项勾选、升降序切换用图标按钮 + 文案、菜单项 48dp 高与按压态主题化 | 媒体库视觉 | P2 | 产品 L15–16；QIAOMU 30 下拉菜单；NUDGE 9 |
| R2PV-026 | 设计媒体详情底部弹层视觉：元数据键值两列对齐、路径小字可复制、观看进度条与「标记为已看完/重置」按钮区 | 媒体库视觉 | P2 | 产品 L33/L38；DS §4.2；IMP craft-floor |
| R2PV-027 | 统一媒体长按快捷菜单视觉：图标 + 文字、分组分隔线、危险项 error 色、长按预览缩略图（可选） | 媒体库视觉 | P2 | 产品 L228；QIAOMU 30；NUDGE 15 |

### B3 空态 / 文案 / 插画（6 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-028 | 建立空态文案矩阵：为空库、空目录、搜索无结果、收藏空、历史空、已隐藏空、导入无媒体、加载失败 8 个场景各定义标题（≤12 字）/说明（≤30 字）/唯一主按钮 | 文案与空态 | P1 | 产品 L13/261；NUDGE 4 沟通；QIAOMU 58 空状态；ASD-STE100 |
| R2PV-029 | 建立产品术语表并单测：导入/媒体库/目录/文件夹/继续观看/续播/历史等固定用词，界面与文档禁止同义词混用 | 文案与空态 | P1 | DS 写作规则；NUDGE 4；QIAOMU 词典 |
| R2PV-030 | 设计音频大尺寸封面占位（196dp 竖屏/160dp 横屏）：用几何唱片/声波品牌图形替代居中放大的 48dp MusicNote 图标 | 文案与空态 | P2 | PlayerAudioLayout.kt、MediaThumbnail.kt；QIAOMU 58；IMP craft-floor |
| R2PV-031 | 设计视频无缩略图占位：在 16:10/16:9 横幅内保持图形比例与占位文字条，不与音频方形占位共用同一构图 | 文案与空态 | P2 | MediaThumbnail.kt；NUDGE 5 比例；F26 |
| R2PV-032 | 设计媒体权限预说明页视觉：逐条说明视频/音频权限用途、拒绝后的降级入口、与系统权限弹窗时机衔接说明 | 文案与空态 | P2 | 产品 L64/223/252；NUDGE 9 可供性；EMPTY 空态体系 |
| R2PV-033 | 规范错误态视觉分级：可重试错误（网络/播放失败）用主按钮重试；不可恢复错误（文件失效）用「重新定位/移除」次按钮，错误色只用于图标/边框 | 文案与空态 | P2 | 产品 L42/169；NUDGE 9；DS §1.3 |

### B4 系统集成视觉（10 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-034 | 设计通知栏媒体样式视觉（MediaStyle）：64dp 封面、标题/副标题单行、进度条、上一集/播放暂停/下一集图标、通知 accent 着色 | 系统集成视觉 | P1 | 产品 L132–133；PlaybackService.kt；IMP android |
| R2PV-035 | 设计锁屏/系统媒体中心控制样式：封面、进度条与控件排布适配主题 accent，并与应用内 72dp 主键比例逻辑一致 | 系统集成视觉 | P2 | 产品 L132/L177；IMP craft-floor |
| R2PV-036 | 设计通知权限预说明卡片/弹层视觉（解释用途 + 继续/暂不），与系统首次请求时机分离，避免进入播放器即弹系统框 | 系统集成视觉 | P2 | 产品 L199；PlayerScreenEffects.kt NotificationPermissionEffect；NUDGE 9 |
| R2PV-037 | 设计分享/接收落地页视觉：多文件列表预览、数量/大小汇总、「直接播放」主按钮与「导入媒体库」次按钮 | 系统集成视觉 | P1 | 产品 L186；NUDGE 9；QIAOMU 46 |
| R2PV-038 | 设计 ACTION_VIEW 外部打开单文件的进入过渡与失败态视觉，标题缺省值/返回行为与内部播放页一致 | 系统集成视觉 | P2 | 产品 L185；IMP motion；NUDGE 4 |
| R2PV-039 | 设计桌面小部件 4×2「继续观看」视觉：跟随系统动态圆角、封面 + 黑遮罩、进度条、播放按钮、浅/深/纯黑背景适配 | 系统集成视觉 | P1 | 产品 L196；Widget 需独立资源不可直接读 Compose token；QIAOMU；IMP android |
| R2PV-040 | 设计桌面小部件 2×2 快捷入口（继续播放/最近导入）与多尺寸缩放规则，规定最小尺寸下隐藏文字只留图标与进度 | 系统集成视觉 | P2 | 产品 L197；NUDGE 5 比例；IMP craft-floor |
| R2PV-041 | 规定动态 App Shortcuts 图标与标题规范：每项 ≤10 个中文字符、单色矢量图标、最多 4 项 | 系统集成视觉 | P3 | 产品 L195；NUDGE 11；DS §1.3 |
| R2PV-042 | 设计 PiP 画中画小窗视觉：进入/退出动效、小窗内播放/暂停/关闭控件与圆角裁切 | 系统集成视觉 | P2 | 产品 L126；IMP android |
| R2PV-043 | 规范预测性返回手势预览的视觉转场：上一屏缩放 0.9 + 16dp 圆角，与当前 220/140ms 转场曲线统一 | 系统集成视觉 | P2 | 产品 L253；interaction-design §14 第 1 条；IMP motion |

### B5 本地化与多设备布局（9 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-044 | 英文界面排版审计：设置分段芯片（如「仅当前音视频」）、按钮与顶栏英文长标签的换行/缩字/等宽分配规则 | 本地化与多设备 | P1 | 产品 L249/310；DS §3；C11；NUDGE 16 真实内容 |
| R2PV-045 | RTL 镜像视觉回归：返回箭头使用 AutoMirrored、进度条方向、播放器左右手势分区映射翻转与截图验证 | 本地化与多设备 | P2 | interaction-design §10 镜像布局（🧪）；产品 L310 |
| R2PV-046 | 时间/日期本地化宽度规则：12 小时制 AM/PM 与长月份名称下时间轴、卡片角标、历史分组的等宽占位与截断策略 | 本地化与多设备 | P2 | 产品 L311；DS §1.1 等宽数字；C16 |
| R2PV-047 | 中英混排规范落地：中文标题 letterSpacing 归零、英文/数字用负字距、中英间空格与混排基线在 Type.kt 和文案模板统一 | 本地化与多设备 | P2 | 视觉 C4/C7/C18；IMP typeset；DS §3 |
| R2PV-048 | 折叠屏展开/合拢时布局切换的视觉连续性：保留列表位置与选中态，双栏之间用 1dp borderSubtle 分隔，不做整屏重建闪跳 | 本地化与多设备 | P2 | 产品 L210；视觉 D5；IMP android layout |
| R2PV-049 | 折叠屏书本模式/铰链避让规则：双栏内容不跨铰链，播放器视频在单侧居中且控制栏不跨折痕 | 本地化与多设备 | P3 | 产品 L260；IMP layout adaptation |
| R2PV-050 | 建立 Android TV 遥控器焦点态 token：2dp accent 外框 + 1.04 缩放、无触摸 ripple 依赖、默认焦点落在第一个可操作卡片 | 本地化与多设备 | P2 | 产品 L204；G11；IMP android；DS §1.3 焦点态 |
| R2PV-051 | 定义 TV 10-foot 排版与安全区：标题 ≥24sp、卡片最小宽 160dp、5% 过扫描边距、横屏目录网格列数规则 | 本地化与多设备 | P3 | 产品 L204；NUDGE 1 排版/5 比例 |
| R2PV-052 | 规范分屏/自由窗口下（可用高度 <400dp）播放器控制组与底部弹层的密度降级：按钮 48dp 行、隐藏次要说明、弹层允许全高 | 本地化与多设备 | P2 | 产品 L210；D34；IMP android |

### B6 设计系统 / Token / 工具治理（8 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-053 | 建立 Token 单一源导出管道：用 `tokens.json` 或 Kotlin 源生成/校验 Color.kt、Type.kt、Spacing.kt 与 DS 表格，CI 阻断 docs↔代码漂移 | 设计系统治理 | P1 | DSYS 三层 Token；视觉 F3/F12/F25；GEB 同构 |
| R2PV-054 | 编写 shadcn/ui ↔ Material3 组件映射表：AlertDialog、ModalBottomSheet、Switch、Slider、Chip、DropdownMenu 的 shape/color/ripple/focus 覆盖规则，杜绝默认 Material 紫与默认形状泄漏 | 设计系统治理 | P1 | STYLE/ui-styling；IMP craft-floor；DS §1 表面语言 |
| R2PV-055 | 将浮层/控制组入场缩放起始值（中心 0.92、HUD 0.9、退场 0.94）收进 Motion token，禁止组件内联写死 | 设计系统治理 | P2 | PlayerScreen.kt；视觉 F5；IMP motion |
| R2PV-056 | 建立 `@ThemePreviews` 多主题 Compose 预览样本集：8 主题 × 12 个通用组件（按钮/芯片/卡片/空态/顶栏/角标/弹层等）入版本库 | 设计系统治理 | P2 | 视觉 F17；IMP craft-floor；DSYS |
| R2PV-057 | 设计 QA 截图回归接入 CI：失败基线自动产出并排 diff 图与 HTML 报告，PR 模板要求附 8 主题关键屏截图链接 | 设计系统治理 | P2 | 视觉 F17/F29；IMP craft-floor；产品 L255 |
| R2PV-058 | 编写通用组件 12 状态矩阵文档：default/hover/focus/pressed/selected/disabled/loading/error/light/dark/RTL/200% 字体逐项标注期望视觉与测试覆盖 | 设计系统治理 | P2 | STYLE；IMP craft-floor；DS §9.1 |
| R2PV-059 | 建立 shadcn CSS 变量 ↔ AppColors 语义映射表（--background/--foreground/--card/--muted/--border/--ring），便于未来 Web/桌面端复用同一语义体系 | 设计系统治理 | P3 | STYLE；DSYS；视觉 F3 |
| R2PV-060 | 修复文档漂移：DS §2.2 删除 themes.xml windowLightNavigationBar 断言与实际不符处、拆分视频/音频播放器主题规则、对齐 7:1 对比度断言；同步 README 状态与 feature-ledger 主题名/测试数 | 设计系统治理 | P0 | A2–A6；GEB 同构；DS 作为唯一事实源 |

### B7 品牌 / 商店 / 帮助（9 条）

| 编号 | 条目 | 类别 | 优先级 | 依据 |
|---|---|---|---|---|
| R2PV-061 | 设计首次启动 3 页引导视觉：品牌图形/插画、标题、正文、分页点、跳过与主按钮；风格与无封面占位插画统一 | 品牌与帮助 | P2 | 产品 L252；LOGO；QIAOMU 极简/线稿 |
| R2PV-062 | 设计启动页品牌过渡：系统 SplashScreen 图标/底色到首页的衔接，遵守减弱动态效果，退出前不出现空白帧 | 品牌与帮助 | P2 | 视觉 B10/B11；IMP motion/android |
| R2PV-063 | 编写应用商店截图叙事脚本：8 张截图内容（首页 Hero/目录层级/播放器手势/主题/设置/自动更新/本地隐私/横屏）+ 每张 ≤8 字卖点字幕 + 设备框模板 | 品牌与帮助 | P2 | 视觉 B28；LOGO；QIAOMU 版式 |
| R2PV-064 | 准备商店列表文案：标题 ≤30 字、简短说明 ≤80 字、完整描述分段、ASO 关键词与中英文版本 | 品牌与帮助 | P2 | 视觉 F28；品牌规范；LOGO |
| R2PV-065 | 设计应用内帮助中心排版模板：可折叠 FAQ 分组、步骤编号、内嵌截图 12dp 圆角 + 1dp borderSubtle、离线可用 | 品牌与帮助 | P2 | 产品 L314；IMP craft-floor；DS §4.2 |
| R2PV-066 | 设计「支持格式与权限」说明表视觉：格式/容器/编解码支持级别、权限用途表、窄屏宽表自动转卡片 | 品牌与帮助 | P2 | 产品 L94/314；NUDGE 16；IMP android |
| R2PV-067 | 规范隐私政策与开源许可页排版：长文行宽 ≤72ch、标题 h2/h3 层级、链接用 accent + 下划线、更新日期置顶 | 品牌与帮助 | P2 | 产品 L312–313；视觉 C23；IMP typeset |
| R2PV-068 | 产出 README/GitHub Release 头图与预览截图规范：用 logo-generator 暖纸/深墨两套背景导出 1280×640 头图，截图按主题配对 | 品牌与帮助 | P3 | 视觉 B26/B27；LOGO 展示背景；B29 |
| R2PV-069 | 规范更新日志呈现排版：版本号 + 日期 + 分组条目 + Markdown 链接；更新弹窗限 4 行摘要并附「查看完整日志」 | 品牌与帮助 | P2 | 产品 L286–288；DS §3；NUDGE 4 |

## C 条目改写建议

| # | 原条目（出处） | 问题 | 改写建议 |
|---|---|---|---|
| C1 | 视觉 A32「媒体遮罩上的 accent 元素（进度、定时激活）对比度检查与必要提亮」 | 空泛且已被 v0.3.1 部分解决，未点出残留对象 | 「修复 PlayerHudPill 音量/亮度进度条填充（appColors.accent）在浅色主题 78% 黑底上不可见：改用白色或 HUD 专用填充 token，并加入锌白主题截图验收」 |
| C2 | 视觉 A14「主题名称与描述文案统一风格与长度（现描述 11–16 字，含"·"分隔）」 | 无可验收标准 | 「为 8 套主题 description 固定两段式『底色/强调 · 特征』，每段 ≤8 字、总长 ≤16 字，新增单测校验长度与分隔符」 |
| C3 | 视觉 A18「新增非文本对比度测试：控件边框、图标、开关轨道 ≥ 3:1」 | 对象不完整、未指定文件 | 「在 PaletteContrastTest 增加 3:1 断言：outline/背景、outline/surface、图标 tint/所在表面、Switch 未选轨道/surface、accent/所在表面（禁用态除外）」 |
| C4 | 视觉 C6「核对字阶实际使用面：headlineMedium 26sp、displaySmall 32sp 是否每屏不超过三档字号」 | 「核对」无法判定完成 | 「逐屏统计实际使用的 TextStyle 档位（不含角标/按钮），每屏主内容 ≤3 档字号；列出 Home/Folder/Player/Settings/Import 审计结果并改超限处」 |
| C5 | 视觉 E6「按钮按压 ripple 在浅色 zinc 与深色主题的可见性调校」 | 无量化标准 | 「为 AppPrimaryButton/AppSecondaryButton 定义按压 state layer 不透明度（如 12%）并验证与底色 ΔL ≥ 10；8 主题截图留存」 |
| C6 | 视觉 E7「卡片按压/选中态统一：主题卡、导入文件夹卡、目录卡片」 | 未定义统一成什么 | 「三类卡片统一：未选 1dp borderSubtle + surface，按压 surfaceElevated，选中 2dp accent + accentContainer 或勾选圈；给出三卡组件实现引用」 |
| C7 | 视觉 D13「网格项间距 12dp、区块 24dp、组内 4/8dp 的节奏复核」 | 复核标准缺失 | 「输出间距映射表（组内 4/8、同组项 12、区块 16、大区块 24）并用脚本扫描 UI 层 Spacing 引用，偏离项列清单修复」 |
| C8 | 视觉 F13「硬编码间距门禁：检查 UI 层 .dp 直接使用，推动引用 Spacing/AppSpacing」 | 未定义允许例外与阈值 | 「新增静态检查：ui/ 下除尺寸组件（图标/缩略图/播放器热区）外禁止 `N.dp` 间距；白名单集中尺寸 token 文件，超标即失败」 |
| C9 | 视觉 F31「颜色单一职责审计：结构色 vs 交互色不混用」 | 表述抽象 | 「列出结构色（background/surface/borderSubtle）与交互色（accent/onAccent/warning/error）允许使用场景表，并检查 accent 是否被用作装饰边框/普通文字」 |
| C10 | 视觉 F33「沉淀『禁用渐变/玻璃后的替代手法库』」 | 交付物不明确 | 「在 DS 新增『无渐变替代手法』小节：发丝描边分层、四级色阶、4dp 留白节奏、单一强调色 4 种手法，各配 1 个现有页面实例」 |
| C11 | 产品 L262「系统手势导航条/刘海/挖孔安全区统一适配回归」 | 不可执行 | 「补验收矩阵：顶栏/底栏/播放器顶栏/播放器底栏/底部弹层/导入底栏 × 横竖屏 × 手势/三键导航，逐屏截图并修复遮挡」 |
| C12 | 产品 L265「长按手势与滚动/点击冲突处理规则统一（播放器与列表）」 | 规则未写出 | 「写死手势优先级表：列表长按菜单 > 滚动；播放器长按倍速优先于横向 seek；拖动超过 touchSlop 后锁定轴；为 3 个冲突场景补仪器测试」 |
| C13 | 产品 L261「空态、错误态、零结果态统一组件与行动按钮规范」 | 组件已存在（EmptyState），措辞像从零新建 | 「在现有 EmptyState 上补充 variant（empty/error/no-result）与唯一主按钮约束，列出 8 个调用点迁移清单及文案矩阵引用 R2PV-028」 |
| C14 | 产品 L257「动效 Token 统一（Motion.kt，时长/曲线集中管理）与减少动态效果遵循」 | 与视觉 F5/F6/F30 重复且无验收 | 合并为一条：「新增 ui/theme/Motion.kt 定义 8 组时长/缓动/缩放 token，替换全部 ui/ 内联 tween 魔法数，并用 grep 门禁断言内联 tween 数为 0」 |
| C15 | 产品 L222「首页加载态改为骨架屏/占位卡片，减少居中转圈跳动」 | 触发条件与形态不明确 | 「首页加载超过 180ms 时显示骨架（Hero 矩形 + 3 张最近卡 + 4 张文件夹卡），不做 shimmer 或遵循减弱动态效果；保留 DelayedLoadingIndicator 作为次级页加载」 |

## D 去重合并建议

| # | 重叠 / 重复条目 | 建议 |
|---|---|---|
| D1 | 产品 L240「主题跟随系统明暗模式」 ↔ 视觉 A6「新增 SYSTEM 模式」、A7「明暗配对映射」、A9「主题网格分段」 | 合并为一条产品功能（A6+A7+产品 240），A9 保留为视觉子项；主题选择器新增「跟随系统」卡的视觉归入 A9，不另立条目 |
| D2 | 视觉 A20「高对比度模式」 ↔ G4「系统高对比度适配」；A21「色弱验证」 ↔ G3「色觉缺陷模拟」；A26「OKLCH 派生」 ↔ F22「OKLCH 脚本」；A22「warning/error 形状差异」 ↔ G9「状态非纯色编码」 | 两两合并到 G 组或 F 组：对比度/无障碍验收统一归 G，配色生成统一归 F；保留的条目互相引用编号即可 |
| D3 | 视觉 C12「系统字体 1.3×/1.5×/2.0× 回归」、C13「小屏+最大字体+横屏」、G7「200% 字体缩放验收」、产品 L254「大字号回归」 | 合并为一条 G 组验收门禁：「320dp 小屏 × 字体 1.3×/1.5×/2.0× × 横竖屏 × 五屏截图回归」，其余条目改为引用或删除 |
| D4 | 产品 L255 TalkBack、L256 高对比度 ↔ 视觉 G6、G4 | 产品组只保留「功能语义/动作补全」，视觉验收归 G6/G4，删除重复描述 |
| D5 | 视觉 F5「新建 Motion.kt」、F6「收敛动画魔法数」、F30「全局动画枚举检查」、产品 L257「动效 Token 统一」、R2PV-055 | 合并为一条主条目（Motion.kt 创建 + 魔法数清零门禁），R2PV-055 仅保留「缩放起始值纳入 token」数值清单；其余删除 |
| D6 | 视觉 D14「骨架屏组件」、D15「shimmer 降级」、E18「延迟加载与骨架屏决策」、产品 L222「首页骨架屏」 | 合并为 E18 决策条目 + 一条实现条目，明确「>180ms 出骨架，无无限 shimmer 或降级静态」，删除重复项 |
| D7 | 视觉 D16「空态插画体系」 ↔ F26「品牌插画/占位图规范」 ↔ R2PV-030/031 | 合并 D16+F26 为「占位与插画视觉规范」，其下拆 R2PV-030（音频大封面）、R2PV-031（视频横向占位）两个具体场景，原 D16/F26 删除 |
| D8 | 视觉 D5「平板/折叠屏双栏」 ↔ D6「统一断点」 ↔ D7「宽屏限宽」 ↔ D8「主题网格 4 列」 ↔ 产品 L260「平板/折叠屏双栏」 ↔ R2PV-048/049 | 合并 D5+D6+产品 L260 为「断点与双栏布局规范」；D7/D8 作为子规则保留；R2PV-048/049 聚焦折叠屏状态与铰链，保留但与 D5 引用同一断点表 |
| D9 | 视觉 F17「截图回归测试」 ↔ F29「每套主题标准巡检截图」 ↔ R2PV-057「CI 截图与 diff 报告」 | 合并为一条「截图回归体系」：本地基线（F17/F29/R2PV-056 预览）与 CI 产出（R2PV-057）分步骤写清，保留 F17 为主编号，删除 F29 |
| D10 | 视觉 B26「4 种展示背景展示图」 ↔ B27「评估其余 8 种背景」 ↔ B28「商店资产」 ↔ F28「商店素材目录」 ↔ R2PV-063/064/068 | 删除 B27（对个人工具收益低）；合并 B26+B28+F28+R2PV-063/064/068 为一个「品牌与商店资产包」工作流条目组（图标 512 / Feature Graphic / 8 张截图脚本 / 文案 / README 头图 / 命名规范） |
| D11 | 视觉 E13「Snackbar 容器色/圆角/主题一致化」 ↔ 产品 L263「全局 Snackbar/Toast 统一」 | 合并为一条：定义 `AppSnackbarHost` 组件规格（surfaceElevated、10dp 圆角、textPrimary、支持 action 撤销），页面统一接入 |
| D12 | 视觉 D27「新增关于页视觉」 ↔ 产品 L250「设置页『关于』子页」 | 合并为一条功能（关于页内容：版本/作者/仓库/许可/隐私/帮助/反馈），视觉规格引用 DS §3/§4；删除 D27 |
| D13 | 视觉 D28「更新卡状态视觉」 ↔ E17「更新弹窗按钮层级」 ↔ 产品 L287/L293（下载进度） ↔ R2PV-069「更新日志排版」 | 归为「更新体验视觉」组：功能状态机产品组保留，视觉统一在 D28/E17，更新日志排版独立 R2PV-069，互相引用不合并 |
| D14 | 视觉 A24「主题导出分享」、A25「自定义主题编辑器」 ↔ 产品 L241「自定义主题/强调色」 | 合并为一条「自定义主题与导入导出」产品条目，A24/A25 作为其子步骤或删除 |
| D15 | 视觉 A11（已实现）、A13（已部分实现）、A31（代码已实现待测试） | 关闭 A11（✅）；A13/A31 合并为一条「播放器/主题系统栏明暗回归测试」保留在 G 组，不再占用视觉待办 |
| D16 | 产品 L31、L219「最近播放/查看全部」 ↔ R2PV-015/016；产品 L23–24 收藏 ↔ R2PV-017；产品 L27 剧集 ↔ R2PV-013/014；产品 L39–41 批量 ↔ R2PV-018–020；产品 L103–106 队列 ↔ R2PV-021；产品 L8–9 搜索 ↔ R2PV-023；产品 L12/16 筛选排序 ↔ R2PV-024/025；产品 L33 详情 ↔ R2PV-026；产品 L228 长按菜单 ↔ R2PV-027；产品 L114–115 音轨字幕 ↔ R2PV-008–010 | 这些是「产品能力 + 视觉落地」的跨表配对：不删除产品条目，但产品条目只保留功能/数据/测试要求，视觉细节统一引用对应 R2PV 编号，避免两表各写一份 UI 规格 |
| D17 | 产品 L132–133 MediaSession/通知 ↔ R2PV-034/035；产品 L185–186 ACTION_VIEW/SEND ↔ R2PV-037/038；产品 L196–197 Widget ↔ R2PV-039/040；产品 L195 动态 Shortcuts ↔ R2PV-041；产品 L126 PiP ↔ R2PV-042；产品 L204 TV ↔ R2PV-050/051；产品 L253 预测性返回 ↔ R2PV-043 | 同 D16：产品条目保留能力实现，视觉条目负责外观与布局规格；在两边编号互链，不做内容重复 |
| D18 | 产品 L286–288 更新日志 ↔ R2PV-069；产品 L314 帮助 FAQ ↔ R2PV-065/066；产品 L312–313 隐私/许可 ↔ R2PV-067；产品 L252 首启引导 ↔ R2PV-061；产品 L319 图标/启动页 ↔ 视觉 B5–B11 ↔ R2PV-062 | 同上：产品组只保留页面内容与数据来源，视觉组承担版式/组件/品牌规范；产品 L319 直接改为「按视觉 B3–B11 落地」避免重复立项 |
