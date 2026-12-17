# 第 4 轮 UI/UX 工具链与体验审计（2026-12-17）

> 方法：主 Agent 汇总工具与修复；5 路并行子代理分别做 Compose 技术审计、设计系统九主题审计、操作流程/文案审计、TV 焦点/无障碍/Widget 审计、模拟器运行时取证；随后主 Agent 复核并落地第一批低风险修复。证据截图位于 `build/ui-audit-evidence/`。

## 一、本轮安装/接入的工具

| 工具 | 来源与许可 | 用途 |
|---|---|---|
| 官方 Android 技能 11 项 | google/android/skills（Apache-2.0） | android-cli、adaptive、edge-to-edge、Glance×2、Compose TV、Compose 性能、profiler、ANR、navigation-event、testing-setup |
| chrisbanes/skills（23 技能） | chrisbanes/skills（Apache-2.0） | Compose 焦点/TV、组件 API、动效、状态副作用、性能、UI 测试、Kotlin 规则 |
| material-3 | hamen/material-3-skill（MIT） | Material 3 十维合规审计 |
| compose-agent + jetpack-compose-audit | hamen/compose_skill（MIT） | Compose 实测审计与编写代理 |
| compose-expert | aldefy/compose-skill（MIT） | 40+ Compose 参考（含无障碍、TV、Media3） |
| unslop-anything | erkamyaman/unslop-anything（MIT） | 反 Web 化/AI 味 Android UI 规则 |
| mobile-app-ux-auditor | AjnasNB/mobile-app-ux-auditor-skill（MIT） | 移动端流程/状态/媒体生命周期审查 + 只读静态扫描 |
| ux-review / happy-path-audit / unhappy-paths / accessibility-audit / design-system-adoption / design-system-extract / flow-test | Trystan-SA/product-engineer-skills（MIT） | 流程成本、不快乐路径、无障碍、设计系统采用度、UX 回归 |
| ux-writing | content-designer/ux-writing-skill（MIT） | UI 微文案审查 |
| agent-device 0.22.5 + dogfood/android-emulator/agent-device 技能 | callstack/agent-device（MIT） | 真机/模拟器探索、无障碍快照、TV 平台支持 |
| kotlin-lsp | 官方市场插件 + brew JetBrains/utils/kotlin-lsp（Apache-2.0） | Kotlin 语义诊断（下载中） |

## 二、本轮已落地修复

| 项 | 位置 | 说明 |
|---|---|---|
| 设计系统预览 | `ui/theme/DesignSystemPreviews.kt` | 九套主题 + 1.4× 大字号共 10 个 `@Preview`；`android preview list :app` 已可发现 |
| 九套主题文档同步 | `docs/design-system.md`、`CLAUDE.md`、`README.md`、相关 L2/脚本/测试注释 | 补齐 AMOLED 行、controlBorder 语义、Hero 184/168dp、主题网格 48dp、Lucide 图标与 36 张基线口径 |
| 设置信息按钮 48dp | `SettingsComponents.kt`、`PlayerSettingsSheet.kt` | 36dp → `AppComponentTokens.IconButtonSize`；焦点环 24dp |
| SwitchRow 单一语义 | `SettingsComponents.kt` | 整行 `toggleable(role=Switch)`，`Switch(onCheckedChange = null)`，消除双焦点节点 |
| 焦点请求防崩溃 | HomeDialogs、NetworkMediaDialog、FolderSearchBar、RenameMediaDialog、SearchScreen、ImportSearchBar、PlayerStateViews | 全部 `requestFocus()` 包 `runCatching`；PlayerScreenLayout 删除重复 LaunchedEffect |
| 遮罩层可访问性 | `PlayerStateViews.kt` | 背景拦截层从 `clickable` 改为 `pointerInput`，移除无名可聚焦节点 |
| 拖动帧预览副作用 | `PlayerSeekPreview.kt` | 改为 `LaunchedEffect(loader, active)` + `snapshotFlow` + `collectLatest`，非拖动不再每 200ms 重启 |
| 缩略图淡入性能 | `MediaThumbnail.kt` | alpha 移入 `graphicsLayer` 绘制相位，避免逐帧重组 |
| M3 ColorScheme 角色 | `ui/theme/Color.kt` | 修正 inverseSurface/inverseOnSurface/inversePrimary；补齐 surfaceDim/surfaceBright/errorContainer/onErrorContainer |
| 低对比 outline 清理 | `PlayerSheets.kt`、`FolderTagDialog.kt`、`PlayerSeekBar.kt` | 拖拽条与进度条缓冲轨改用 `controlBorder`（≥3:1） |
| 关于页遥控可达 | `AboutScreen.kt` + 中英字符串 | 新增可聚焦「在浏览器中打开 GitHub 仓库」次按钮 |
| 宽屏空库导航入口 | `HomeScreen.kt` | 空库时也挂载 `HomeNavigationRail`，修复 ≥840dp 下设置/搜索/历史/收藏不可达 |
| 输入框无障碍名称 | `SearchScreen.kt`、`NetworkMediaDialog.kt` + 中英字符串 | 搜索框与网络地址输入框补 `contentDescription` |
| 说明按钮唯一名称 | `SettingsComponents.kt` + 中英字符串 | 「查看说明/收起说明」带标题格式串，消除多个同名「Show details」 |
| 桌面 Widget | `widget_continue_watching.xml`、`values/widget_colors.xml`、`values-night/widget_colors.xml`、`ContinueWatchingWidgetProvider.kt` | 播放键 48dp、最小字号 12sp、动态 contentDescription、深色配色资源 |
| 验证 | — | `testDebugUnitTest` ✅、`compileDebugAndroidTestKotlin` ✅、`lintDebug` ✅、`android preview list :app` ✅ |

## 三、后续待办（按优先级）

### P1
- 播放进度 200ms 轮询驱动整个播放页与弹层绑定层重组：`PlayerScreen.kt:424-457`、`PlayerScreenLayout.kt:143`、`PlayerSheetsBinding.kt:126,147` → 进度读下沉到绘制相位/窄作用域。
- TV 首屏与列表页无默认焦点：`AppNavHost.kt:145`、`HomeScreen.kt:188-236`、`FolderScreen.kt:291`、`SettingsScreen.kt:283,323`。
- Material3 内置控件（IconButton/NavigationRailItem/Switch/TextButton）未统一叠加焦点环。
- 播放器唤出控制层后焦点未迁移到播放键，3.5 秒自动隐藏会吞焦点：`PlayerScreenLayout.kt:107-119,226-239`、`PlayerScreenEffects.kt:178-236`。
- 继续观看 Hero 固定 184/168dp，2× 字号溢出：`HomeComponents.kt:118-123`。
- 媒体标签芯片与「+」热区约 18–24dp 且嵌套在整卡点击内：`MediaStatusIndicators.kt:125-201`。
- `ChoiceChip` 最小高 44dp 低于 48dp：`ComponentTokens.kt:18`、`ChoiceChip.kt:55`。

### P2
- 播放页 `PlayerScreenActions` 每次重组重建、睡眠定时 2Hz 推动大作用域：`PlayerScreen.kt:163-184,394,510`。
- 弹层显式关闭绕过 `sheetState.hide()`，底部弹层瞬间消失：`PlayerScreenActions.kt:432-473`。
- 单条管理（重命名/标签/隐藏/移除）只能长按进入：`FolderMediaItems.kt:160-163,357-360`、`FolderScreen.kt:295-330`。
- 网络媒体失败无法「修改链接」，错误未区分网络原因：`PlaybackErrorPolicy.kt:30-31,119-120,149`、`NetworkMediaDialog.kt:300-363`。
- 「仅离线模式」文案承诺与网络播放行为不一致：`strings_settings.xml:133`、`HomeScreen.kt:207-216`。
- 导入设置备份无确认直接覆盖：`SettingsBackupSection.kt:97-119`。
- 更新「稍后」永久静默该版本、下载完自动拉起安装器：`UpdateManager.kt:397,547-553,653-666`、`UpdatePromptPolicy.kt:22`。
- 首页重新扫描吞权限异常误报无媒体：`MediaStoreScanner.kt:65-68`、`HomeViewModel.kt:246-259`。
- 搜索/收藏隐藏无撤销；首页移除文件夹/清空最近播放无撤销与异常处理。
- 原始异常文本直出用户界面：`ImportScreen.kt:522-531`、`SearchViewModel.kt:368-375` 等。
- 术语混用（观看/已看/继续观看/续播）且对音频不适用。
- 播放器顶部与路径在亮画面白字对比不足：`PlayerScreenLayout.kt:413-421,451-457,461-467`。
- 主按钮焦点环同色几乎不可见：`AppButtons.kt:61-74`、`AppFocusIndication.kt:166-193`。
- 16 处 AlertDialog 重复模板且按钮形状与全局不一致；5 份 OutlinedTextField 配置漂移。
- `NavigationRail` 五项永远 selected=false 且混入动作项：`HomeNavigationRail.kt:29-83`。
- 页面返回/列表滚动后焦点不恢复；无 `focusRestorer`。
- Widget 进度与相对时间更新滞后（30 分钟周期）。
- 播放器竞态/文案：无效文件重试必然失败无清理入口；错误遮罩 `AnimatedContent` 捕获外部状态。
- 测试与预览缺口：页面级无状态 composable/预览有限；缺整屏 Compose UI 测试与 D-pad 回归。

### P3
- 异构 Lazy 列表缺 `contentType`；`PlayerScreenState` Long/Int 状态未用 `mutableLongStateOf` 等；`PlayerSeekBar` `onSizeChanged` 跨相位回写；`PlayerSystemBarsEffect` 空 `onDispose`；若干硬编码圆角/间距；`AppTypography` 缺 3 个样式；`PlayerSheetsHost`/`TopBarOverlay` 死参数与超大签名。

## 四、模拟器运行时取证摘要（旧版 debug APK，40 个证据文件）

- 无 App 崩溃/ANR；`android layout` 因 CLI 插桩服务异常改由 `agent-device snapshot` 取证。
- **已修复**：宽屏空库设置/搜索不可达；搜索与网络地址输入框缺少无障碍名称；设置说明按钮 36.2dp 与同名；开关缺少名称。
- **待处理**：系统字体 2.0 时 Appearance 主题卡文字断词并与 Dark 标签重叠；单选组重名（Subtitles 两个 Standard、Advanced 语言偏好两组同名）；导入浏览文件夹复选框缺少名称；搜索页筛选芯片右侧「Favorites Only」被裁切；网络播放失败错误偏技术化且约 20 秒才报错；Settings D-pad 焦点填充较不显眼。
- 已覆盖：首页空态、设置 9 个子页、搜索、网络媒体弹窗、播放器控制层/错误态、主题切换、font_scale 1.5/2.0、展开宽度、导入权限与浏览、设置 D-pad。未覆盖：真实本地媒体播放、历史/收藏页（空库手机宽度无入口）、目录/标签/隐藏页、播放器手势/横屏/PiP、TalkBack 真机实跑、系统夜间模式。
- 模拟器已还原：`font_scale=1.0`、`night=no`、`density=420`、`size=1080x2400`，App 进程已退出；App 保持安装且停留在 Zinc Dark，保留 1 条网络最近记录 `ForBiggerBlazes.mp4`。

## 五、保留的辅助证据与脚本

- 模拟器证据：`build/ui-audit-evidence/`（40 个截图/布局快照）。
- 既有门禁：`./gradlew testDebugUnitTest`、`./gradlew lintDebug`、`./gradlew compileDebugAndroidTestKotlin`、`./scripts/theme-audit.sh --compare`。
- 已有预览：`android preview list :app`。
