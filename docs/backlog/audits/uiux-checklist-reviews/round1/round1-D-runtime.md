# 独立复核 · 第 1 轮-D · 运行时取证（2026-12-17）

> 复核对象：`docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md` 运行时相关条目（08-runtime 等）
> 设备：emulator-5554（Android 16，1080x2400，density 420，font_scale 1.0，night mode 1，竖屏）
> APK：`com.liyifan.oneframe` v0.8.9（versionCode 175，含 `b4a7e61` 修复的测试构建，安装于 22:44）
> 证据目录：`build/checklist-review/runtime/`（本轮新建截图、snapshot JSON、audit JSON、raw UI 树）
> 说明：未运行 Gradle、未修改源码/配置/主清单；模拟器系统设置已还原并执行 `agent-device close`。
> 已还原：font_scale=1.0、density=420、size=1080x2400、night=1、user_rotation=0、accelerometer_rotation=1、show_ime_with_hard_keyboard=0、默认输入法恢复为 `com.callstack.agentdevice.imehelper/.TestInputMethodService`、App 主题恢复 Zinc Dark。
> 应用数据副作用：搜索历史新增测试词 `qwe`/`xyz`/`abc`，网络媒体最近记录新增 `https://example.com/a.mp4`（未清除原有 `movie`/`test`）。

VERDICT: NEEDS_ADDITIONS

## 新增条目

## [R1D-01] 搜索框聚焦时按硬件键盘 Enter 直接退出搜索返回首页
- 优先级：P2
- 类别：输入 / 返回栈 / 硬件键盘
- 证据：`build/checklist-review/runtime/R1D-search-enter-xyz.png`（输入 `xyz` 后 `adb shell input keyevent 66`，界面变为 Media Library 首页，顶栏 Search Media 获得焦点）、`R1D-search-gboard-enter.png`（Gboard 显示时输入 `movie` 后同样按 Enter 退出搜索）、`R1D-search-after-enter-reopen.png`（重新打开搜索页后输入框清空、最近搜索新增 `abc`/`xyz`/`qwe`）、`R1D-search-gboard-typed.png`（对照：点击 Gboard 搜索键会收起键盘并停留在搜索页）；`adb shell input keyevent 66` 在 Gboard 与 TestInputMethodService 两种 IME 下均复现；`SearchScreen.kt:475-483` 的 `KeyboardActions(onSearch)` 调用 `submitQuery()`、`focusManager.clearFocus()`、`keyboardController?.hide()`。
- 现状与影响：软键盘 IME 搜索动作正常（停留搜索页并收起键盘），但硬件键盘 / 外接键盘按 Enter（KEYCODE_ENTER=66）会先执行搜索动作、紧接着触发返回导航回到首页；搜索词虽写入最近搜索，用户却丢失当前结果与筛选上下文。外接键盘、键盘无障碍用户按回车确认搜索时被强制退出页面。已 grep 主清单：`TV-04` 仅覆盖软键盘自动弹出与 Back/Escape 拦截，无条目覆盖硬件 Enter 退出页面。
- 优化建议：排查 `onSearch` 中 `clearFocus()`/`hide()` 与 Android 预测式返回、焦点链的交互，确保硬件 Enter 在输入框内被消费且不冒泡为返回；为搜索框补硬件键盘 Enter 回归测试（聚焦输入框 → 注入 KEYCODE_ENTER → 断言仍在 Search 且键盘收起）。
- 技能依据：`android-emulator` / `dogfood`（输入与返回栈实测）；参考 `TV-04` 键盘事件消费原则。

## 需修订条目

- **RT-01 → 仍存在，维持 P1；补充根因证据。** 当前 APK 源码已含 `SearchScreen.kt:438` 的 `.semantics { contentDescription = fieldDescription }`，但 `R1D-search-empty.audit.json` / `R1D-search-typed.audit.json` 仍报 `missing-name text-field`。`R1D-search-empty.snapshot.json` 显示 `android.widget.EditText` 节点（`label=None`、`value=""`）与同 rect 子级 `View "Search media"`（parentIndex 指向 EditText）分离；输入 `movie` 后 EditText 的 label 只有值 `movie`，名称仍落子节点。即 contentDescription 未绑定到可编辑节点，TalkBack/audit 读 EditText 节点时仍无名称。建议修订优化建议为「不要把描述拆成 TextField 内部的另一个语义节点，需合并到 EditText 节点本身并用 agent-device audit 回归」。
- **RT-02 → 仍存在，维持 P1；原因同 RT-01。** `R1D-network-dialog.audit.json` 仍报 `@e19 missing-name text-field`；`R1D-network-dialog.snapshot.json` 显示 EditText（`label=None`）子节点 `View "Network media URL"` 同 rect；`R1D-network-dialog-gboard-typed.audit.json` 在软键盘弹出时同样复现。RT-06 的 `Favorite`×2、`Remove this entry`×2 仍存在。
- **RT-09 → 仍存在，维持 P2。** 默认 1.0 复现 `Extra L...`/`Translu...`、`Follow ...`/`Japane...`（`R1D-subtitles-font100.png`、`R1D-Advanced_Settings-font100.png`）；补充：font_scale 1.3 时 `Standard`、`Extra Large`、`Translucent` 已截断为 `Stan...`/`Extra...`/`Tran...`（`R1D-Subtitles-font130.png`），可在建议中注明阈值早于 1.5。
- **RT-10 → 仍存在，维持 P1；补充 1.3 即开始截断。** 1.5：`Sta...`/`Extr...`/`Outl...`/`Tran...`（`R1D-subtitles-font150.png`）；2.0：`S...`/`St...`/`La...`/`Ex...`/`No...`/`Ou...`/`Tr...`/`So...` 与 `Fo...`/`Ch...`/`En...`/`Ja...`（`R1D-subtitles-font200.png`、`R1D-advanced-font200.png`）；1.3 已开始（`R1D-Subtitles-font130.png`）。2.0 下 Subtitle Color 行已能换行排列（`White/Yellow/Cyan/Green`），问题集中在固定四等分/三等分行。
- **RT-12 → 仍存在，维持 P3。** 1.3 与 2.0 主题卡片标题换行、`Light/Dark` 徽标挤压、描述仍截断（`R1D-Appearance-font130.png`、`R1D-Appearance-font200.png`）；横向 2400x1080 时两列卡片描述可完整展示（`R1D-landscape-appearance.png`）。
- **RT-15 → 仍存在，维持 P3。** `wm density 200` 展开宽度下，`Playback History` 标签 rect `x=0 width=119`、`Import Folder` `x=12`；rail 宽 120px=96dp（`R1D-expanded-home.snapshot.json`、`R1D-expanded-home.png`）。
- **RT-16 → 仍存在，维持 P1。** 横屏 2400x1080：`Settings` 标签高 2px、`Import Folder` 标签高 3px 被裁切，audit `small-target 80×37dp`，顶栏 expanded 仅剩 Play Network Media（`R1D-landscape-home.png`、`R1D-landscape-home.snapshot.json`、`R1D-landscape-home.audit.json`）；Rail 中 Import Folder 不可见。
- **RT-17 → 仍存在，维持 P2；证据加重。** 横屏网络弹窗现含 3 条记录，仅首条可见，其余条目/按钮被压成 `0.4dp` 高；audit 共 7 条警告：URL 输入 `missing-name` + 1 个 `small-target clickable` + 2 个 `small-target button`（`R1D-landscape-network-dialog.png`、`.snapshot.json`、`.audit.json`）。
- **RT-20 → 误报，建议撤回/关闭（优先级 N/A）。** About OneFrame 页实际包含完整开源许可区块：`Open-Source Licenses` 标题、6 个组件（Kotlin / Coroutines、Jetpack Compose / Material3、Media3 ExoPlayer、Room、WorkManager、Navigation Compose）均标 `Apache-2.0`、说明文字、GitHub 仓库链接与 `Open GitHub Repository in Browser` 按钮；该位置 audit 干净（`R1D-about-license.png`、`R1D-about-bottom.png`、`R1D-about-bottom.snapshot.json`、`R1D-about-bottom.audit.json`）。上轮 `10b-about-oneframe-bottom.snapshot.json` 与 `10-about-oneframe.snapshot.json` 节点完全相同，说明当时滚动未生效（LazyColumn 懒加载项未被 `scroll bottom` 触发）。入口副标题 `Version info, privacy, and open-source licenses` 与实际一致，无需修改文案。
- **RT-21 → 仍存在，维持 P3。** 软键盘输入 `movie` 后最右 `Favorites Only` 芯片被屏幕右缘硬裁为 `Favorites On...`，无渐隐/滚动提示（`R1D-search-gboard-typed.png`）。
- **RT-23 → 仍存在，维持 P3。** 空库首页 `Import Folder` CTA 仍为 `[group]`；网络播放失败态 `Retry Playback` 仍为 `[group]`，`Back to Library` 为 `[button]`（`R1D-player-network-error.raw.txt`、`R1D-player-network-error.png`、`R1D-player-network-error.audit.json`）。
- **AND-14 / SLOP-15 → 补充软键盘实证（优先级维持）。** 模拟器默认 IME 为 agent-device `TestInputMethodService`（无可见软键盘），之前证据无法观察 IME 遮挡；切换 Gboard 并设置 `show_ime_with_hard_keyboard=1` 后，搜索无结果空态说明文字 rect 为 `y=1420..1569`，Gboard 顶部约 `y=1517`，最后一行 `your media library.` 被键盘遮住；上滑内容区（540,1100→540,500）不滚动（`R1D-search-gboard-typed.png`、`R1D-search-gboard-typed-swipe.png`、`R1D-search-gboard-typed.raw.txt`）。属 AND-14/SLOP-15 同一缺陷的运行时实锤，不另立条目。

## 已验证项

- **RT-01 / RT-02**：仍存在（见需修订）；补充：空查询与已输入状态均报 `missing-name`，Gboard 弹出时同样报。
- **RT-07**：仍存在；Subtitles 在 1.0/1.3/1.5/2.0 均报 `radio ambiguous-name "Standard" ×2`（`R1D-subtitles-*.audit.json`）。
- **RT-08**：仍存在；Advanced Settings 在 1.0/1.3/2.0 均报 8 条 `ambiguous-name`（`R1D-Advanced_Settings-font100.audit.json`、`R1D-advanced-font200.audit.json`）。
- **RT-09 / RT-10**：仍存在（见需修订）。
- **RT-12**：仍存在（见需修订）。
- **RT-15**：仍存在（见需修订）。
- **RT-16**：仍存在（见需修订）。
- **RT-17**：仍存在（见需修订）。
- **RT-18**：仍存在；手机竖屏空库顶栏只有 Search/Network/Settings/Import 四个按钮，无 History/Favorites（`R1D-home-phone.snapshot.json`）；展开宽度 rail 提供全部五项（`R1D-expanded-home.snapshot.json`）。
- **RT-20**：误报，已撤回（见需修订）。
- **RT-21**：仍存在（见需修订）。
- **RT-23**：仍存在（见需修订）。

### 本轮新覆盖且未见新缺陷的运行时检查

- **设置全部子页（1.0）**：Appearance、Playback、Gestures & touch、Screen & Background、Media Library、Software Update、About & Data 的 `agent-device audit` 均无发现（`R1D-*-font100.audit.json`），仅 Subtitles/Advanced Settings 命中已知 RT-07/RT-08。
- **设置子页（2.0）**：Appearance、Playback、Gestures & touch、Screen & Background、Software Update、About & Data、Settings 主页面 audit 无发现；Media Library 2.0 的 `small-target/missing-name` 经复测为视口底部行被裁切导致的审计伪报（1.0 与滚入视口后无告警），不计缺陷；Advanced Settings 2.0 的 `48×40dp` 同为底部边缘裁切伪报。
- **横屏其余页面**：Settings、Appearance、Subtitles、Search、About 的 2400x1080 截图排版正常；audit 的底部条目 `small-target/missing-name` 均为滚动视口边缘裁切（条目下缘未完全进入视口），非真实缺陷。
- **展开宽度（wm density 200）**：Home、Settings、Search audit 干净；rail 五项齐全；仅 RT-15 贴边与已有 DS-37 全宽拉伸问题。
- **搜索清空历史弹窗**：标题/说明/取消/清除四节点完整，audit 无发现，取消正常关闭（`R1D-search-clear-history-dialog.png/.audit.json`）。
- **软键盘/IME（Gboard）**：搜索页打开自动聚焦并显示 Gboard；系统 Back 先收起键盘并停留搜索页；点击 Gboard 搜索键提交后停留搜索页（正常）；网络弹窗在软键盘上方完整显示 URL、说明、最近列表、取消/Play 按钮（`R1D-network-dialog-gboard-typed.png`）；IME Done 可提交 URL 进入播放器。唯一异常为硬件 Enter（R1D-01）。
- **网络媒体错误态**：`https://example.com/a.mp4` 提交后进入播放器，数秒后显示 `Playback Problem / There was a problem reading the media. Please try again. / Details: Source error` + Retry Playback + Back to Library，audit 无发现（`R1D-player-network-error.png/.audit.json`）；返回媒体库正常。
- **浅/深多主题**：从 Zinc Dark 切换 Moon Bamboo（浅色）后 Home/Appearance audit 干净、状态栏与导航栏图标对比正常（`R1D-theme-moonbamboo-home.png`、`R1D-theme-moonbamboo-appearance.png`）；已还原 Zinc Dark。Paper Cinnabar / AMOLED Black 沿用上轮证据未重复覆盖。
- **字体 1.3**：Home audit 干净；Subtitles/Advanced/Appearance 截断已出现（并入 RT-09/RT-10/RT-12 证据）。
- **返回栈**：Subtitles → Settings 概览 → Home 逐级返回正常；横屏 Rail → Settings → 子页 → Back 正常；网络弹窗 Back 关闭；搜索页 Back 返回首页。

### 未覆盖 / 限制

- **D-pad 焦点**：本轮因协调者要求停止探索，未独立做 App 内 D-pad 焦点遍历复测；仅沿用上轮 `41/42-*` 证据，不新增结论。
- **Widget 预览**：未实测桌面小组件添加/预览。
- **TalkBack 真机朗读**：仅用 `agent-device audit` 估算，未做真机手势朗读。
- **有数据媒体库、本地播放、续播、History/Favorites 有数据列表**：模拟器为空库态，未导入本地媒体；仅网络媒体播放失败态与历史页/收藏页入口覆盖。
- **RT-11 / RT-13 / RT-14 / RT-19 / RT-22**：本轮未复测，沿用上轮证据，不改变原结论。
- **其他主题（Paper Cinnabar / AMOLED Black / Ink Gilt / Pine Persimmon / Night Berry / Rose Plum / Zinc Light）**：本轮仅实测 Zinc Dark 与 Moon Bamboo，其余未逐一运行时切换。
