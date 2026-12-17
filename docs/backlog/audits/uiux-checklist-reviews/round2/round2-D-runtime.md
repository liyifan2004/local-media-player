# 独立复核 · 第 2 轮-D · 运行时增量验证（2026-12-17）

> 复核对象：`docs/backlog/audits/uiux-optimization-checklist-2026-12-17.md`（656 条整合版）
> 设备：emulator-5554（Android 16，1080×2400，density 420，font_scale 1.0，night=1，竖屏；临时切换过横屏、density 200、font_scale 1.3/1.5/2.0、浅色主题）
> APK：`com.liyifan.oneframe` v0.8.9（versionCode 175），本轮以 `adb install -r app/build/outputs/apk/debug/app-debug.apk` 重装确认（未卸载）
> 证据目录：`build/checklist-review/runtime2/`（截图、snapshot JSON、audit 输出等）
> 说明：未运行 Gradle、未修改源码/配置/主清单；已执行 `agent-device close`。模拟器设置已还原：font_scale=1.0、density=420、size=1080×2400、night=1、user_rotation=0、accelerometer_rotation=1、show_ime_with_hard_keyboard=0、IME=`com.callstack.agentdevice.imehelper/.TestInputMethodService`、App 主题恢复 Zinc Dark（`theme_id=zinc_dark`）。权限弹窗测试后 `POST_NOTIFICATIONS` 仍为 denied，`player_permission_prefs.xml` 恢复为 `notification_permission_prompted=true`。
> 残留状态：模拟器桌面保留了本轮新增的 OneFrame `Continue Watching` 小组件（3×2），`adb input` 长按未触发移除菜单，未能自动移除；应用内搜索历史/网络历史与测试前一致（未新增条目）。

VERDICT: NO_ADDITIONS

## 新增条目

无。本轮未发现主清单尚未覆盖的独立缺陷；全部新发现均落入既有条目修订（RT-22、AND-33、TV-23、AND-38 等）。

## 需修订条目

- **RT-01 → 仍存在，维持 P1；根因确认。** 当前 APK 搜索页空态与已输入态 audit 均报 `text-field missing-name`（`R2D-search-empty.audit.json`、`R2D-search-typed.audit.json`）；`R2D-search-empty.snapshot.json` 显示 `EditText` e43（无 label/contentDescription）子节点 e44 `View "Search media"`，已输入时 EditText 仅以值 `movie` 作为名称（`R2D-search-typed.snapshot.json`）。源码 `SearchScreen.kt:438` 在 `OutlinedTextField` 外层 modifier 上写 `.semantics { contentDescription = fieldDescription }`，运行时被拆到 EditText 子节点，未合并进可编辑节点；与 R1D 结论一致。
- **RT-02 → 仍存在，维持 P1；根因同 RT-01。** `R2D-network-dialog.audit.json` 报 `@e19 text-field missing-name`；`R2D-network-dialog.snapshot.json` 显示 EditText e19（无 label）子节点 e20 `View "Network media URL"` 与占位 `https://example.com/video.mp4`；源码 `NetworkMediaDialog.kt:154` 同为 modifier `.semantics { contentDescription = fieldDescription }`。
- **RT-06 → 仍存在，维持 P2；数量更新。** 当前最近记录为 3 条（a.mp4 / trailer.mp4 / ForBiggerBlazes.mp4），audit 报 `Favorite` ×3、`Remove this entry` ×3 全部 ambiguous-name（`R2D-network-dialog.audit.json`、`R2D-font200-network-dialog.audit.json`），旧条目写「两条/×2」，建议改为按 `MAX_RECENT` 动态描述（最多 10 条时重名数量随之增长）。
- **RT-07 → 仍存在，维持 P2。** 1.3 字号下 Subtitles audit 仍报 `Standard` ×2 ambiguous-name（`R2D-font130-subtitles.audit.json`），1.0 快照同样可见（`R2D-theme-moon-subtitles.png`）。
- **RT-08 → 仍存在，维持 P2。** 1.5 字号 Advanced Settings audit 报 8 条 ambiguous-name（Follow Default/Chinese/English/Japanese ×2，`R2D-font150-advanced.audit.json`）。
- **RT-09 / RT-10（已合并至 DS-22）→ 仍存在，维持；1.3 即截断。** 1.3 下 Subtitles 的 `Standard`→`Stan...`、`Extra Large`→`Extra...`、`Translucent`→`Tran...`（`R2D-font130-subtitles.png`）；1.5 下 Advanced Settings 的 `Follow Default/Chinese/English/Japanese` 全部截成 `Foll.../Chin.../Engl.../Jap...`（`R2D-font150-advanced.png`）；2.0 下 Subtitle 分组标题/选项与 Preferred Subtitle Language 换行或截断（`R2D-font200-advanced.png`）。
- **RT-12（已合并至 DS-10）→ 仍存在，维持 P3。** 2.0 下 Appearance 主题卡标题拆行（`Zinc / Light`、`Moon / Bamboo`）、`Light/Dark` 徽标挤压、描述截成 2 行省略（`R2D-font200-appearance.png`）；1.0 浅色下卡片描述本身即 2 行截断，不是新问题。
- **RT-15 → 仍存在，维持 P3；新增横屏展开组合证据。** 横屏 + 展开宽度（density 200，逻辑 1920×864dp）Rail 五项全部可见、audit 干净，但 `Playback History` 标签仍 `x=0`、`Import Folder` `x=12`（`R2D-landscape-expanded-home.snapshot.json`、`R2D-landscape-expanded-home.png`）；竖屏展开沿用 R1D 证据。
- **RT-16 → 仍存在，维持 P1。** 横屏 2400×1080 首页：`Settings` 标签高 2px、`Import Folder` 标签高 3px 被裁切，audit 报 `clickable 80×37dp small-target`，顶栏 expanded 仅剩 Play Network Media（`R2D-landscape-home.png`、`.snapshot.json`、`.audit.json`）；`Playback History` 亦贴边 x=0。
- **RT-17 → 仍存在，维持 P2；证据加重。** 横屏 Network Media 弹窗（现 3 条历史）audit 7 条告警：输入框 `missing-name` + 3 条 `small-target 0.4dp`（clickable 176×0.4dp、2 个 button 48×0.4dp）与对应 `missing-name`（`R2D-landscape-network-dialog.audit.json`、`.snapshot.json`、`.png`）。
- **RT-20 → 已撤回，维持关闭（本轮未复测）。** About 页许可证区块由上轮 R1D 证据确认存在；本轮未重复验证。
- **RT-21 → 仍存在，维持 P3。** 1.0 下输入 `xyz` 后筛选芯片行最右 `Favorites Only` 被屏幕右缘硬裁为 `Favorites On...`，无渐隐/滚动提示（`R2D-search-typed.png`）；快照中芯片文本存在（`R2D-search-typed.snapshot.json`）。
- **RT-22 → 仍存在，维持 P3；补充 2.0 两条实证。** 2.0 搜索页占位 `Search titles or file names` 折两行且光标停在首行中段（`R2D-font200-search.png`）；2.0 Network 弹窗标题两行、`Recent & Favorites` 两行与 `Clear recent` 并排、文件名截断为 `a.mp4`/`trailer....`/`ForBig...`，且历史滚动区（`heightIn(max=176dp)`）第三条 `ForBiggerBlazes.mp4` 行被纵向裁切，audit 报 `clickable 176×42.7dp`、`button 48×33.1dp` small-target ×2（`R2D-font200-network-dialog.png/.audit.json`）；同一 2.0 拥挤根因，建议并入 RT-22/SLOP-14 一并改造。
- **RT-23 → 仍存在，维持 P3（部分复测）。** 空库首页 `Import Folder` CTA 仍为 `[group]`（`R2D-00-home.snapshot` 对应的 `agent-device snapshot -i`：`@e9 [group] "Import Folder"`/`@e1 [group] "Import Folder"`）；网络播放失败态与完成态本轮未复测，沿用 R1D 证据。
- **R1D-01 → 仍存在，维持 P2。** 最新 APK 搜索页输入 `xyz` 后 `adb shell input keyevent 66`（硬件 Enter）直接退出搜索回到首页，焦点落在顶栏 `Search Media`（`R2D-search-typed.png` → `R2D-search-after-hardware-enter.png` 及对应 snapshot -i：首页 5 节点）。当前 IME 为 TestInputMethodService；Gboard 路径沿用 R1D 证据未重复切换。
- **AND-33 → 仍存在，维持 P2；补运行时实锤。** 启动器小组件选择器搜索 OneFrame，展开后条目仅显示说明文案（`Continue Watching / 3 × 2 / Shows recently unfinished media and playback progress. Tap to open OneFrame.`）与一块空白白色圆角占位框 + 通用斜纹占位图标，无真实 Widget 预览（`R2D-widget-picker-search.png`、`R2D-widget-picker-expanded.png`）；拖入桌面后 3×2 小组件可正常显示空态并可点开 App（`R2D-widget-drag3.png`、`R2D-widget-home.snapshot.json`、`R2D-widget-tap-opened.png`）。
- **AND-38 → 运行时验证通过，建议降级/关闭或改为「已实测可读」。** 桌面上小组件节点 `contentDescription` 为完整动态描述 `Continue Watching: No watch history yet, Tap to open OneFrame and import media`，子文本节点仍可读（`R2D-widget-home.snapshot.json`），TalkBack 可获取语义；真机手势朗读仍未做。
- **TV-23 → 补充运行时失败边证据（维持 P2）。** Appearance 页 D-pad：左列末卡 AMOLED Black（无右邻）按 Right 跳到下方 `Follow System Theme` 开关行（e56 y=2151..2277），再按 Right 跳到**上方** Night Berry 卡（e47 y=1435..1750）而非同行 `Show details: Follow System Theme` 信息按钮（`R2D-dpad-appearance-right-1/2/3.snapshot.json`、`R2D-dpad-appearance-follow-focused.png`）；属默认 2D 焦点搜索边界，宜纳入 TV-23 的 `focusProperties` 具体边清单。Import Folder 页子文件夹行按 Down 跳过复选框（Back→Current Folder→Movies→Music），需按 Left 才进入行内 checkbox（焦点环可见，`R2D-dpad-import-left-*.snapshot.json`、`R2D-dpad-import-focus-checkbox.png`），可作为 TV-26/TV-23 行内多焦点目标的补充证据。
- **UX-59 → 运行时验证一致，维持 P2。** 桌面小组件空态显示 `No watch history yet / Tap to open OneFrame and import media`，点按打开首页 Media Library（空库），未进入导入页（`R2D-widget-drag3.png`、`R2D-widget-tap-opened.png`），与条目描述一致。

## 已验证项与未覆盖

### 已验证（当前 APK 一致，无新增缺陷）

- **D-pad 可见焦点与遍历（手机）**：首页顶栏 4 图标 Right 依次移动并有圆形高亮（`R2D-dpad-home-topbar-focus.png`），Down 到空态 Import CTA（`R2D-dpad-home-down-*.snapshot.json`，e17 focused），Down/Up 停留无陷阱；Settings 概览 Back→9 行顺序遍历、末行停止（`R2D-dpad-settings-down-*.snapshot.json`、`R2D-dpad-settings-bottom.png`）；Appearance 主题卡、信息按钮、开关行、字体芯片焦点环可见（`R2D-dpad-appearance-*.png/.snapshot.json`）；Import Folder 行按钮/复选框/返回均有白描边焦点环（`R2D-dpad-import-focus-movies.png`、`R2D-dpad-import-focus-checkbox.png`）；通知权限说明弹窗 Later/Allow 支持 D-pad 并有 24dp 圆角焦点环（`R2D-permission-rationale-dpad1.png`、`dpad2.png`）。
- **横竖屏 × 展开布局**：横屏 + density 200（1920×864dp）下 Home/Settings/Search 均正常，Rail 五项完整显示、无 RT-16 纵向溢出，Home/Settings audit 无发现（`R2D-landscape-expanded-home.png/.audit.json`、`R2D-landscape-expanded-settings.png/.audit.json`、`R2D-landscape-expanded-search.png/.audit.json`，Search 仅 RT-01）；竖屏展开沿用 R1D 证据（RT-15）。
- **权限弹窗**：删除提示标记后进入网络播放，应用内说明弹窗完整显示（标题/说明/Later/Allow，audit 无发现）；点 Allow 拉起系统权限弹窗 `Allow OneFrame to send you notifications?`（`R2D-permission-rationale.png/.snapshot.json/.audit.json`、`R2D-permission-system-dialog.png`）；选择 Don't allow 后 `POST_NOTIFICATIONS` 保持 denied、标记重新写入 `prompted=true`、播放继续（`R2D-after-permission-denied.png`，MediaSession PLAYING）。
- **浅色主题 Paper Cinnabar / Moon Bamboo**：切换正常，Home/Appearance/Settings/Subtitles 排版正常，状态栏与导航栏图标为深色、对比正常，audit 无发现（`R2D-theme-paper-*.png/.audit.json`、`R2D-theme-moon-*.png/.audit.json`）。
- **字号 1.3 / 1.5 / 2.0**：除上述既有条目外未见新问题。1.3 Subtitles（`R2D-font130-subtitles.png`）、1.5 Advanced（`R2D-font150-advanced.png`）、2.0 Advanced/Appearance/Home/Search/Network（`R2D-font200-*.png/.audit.json`）；2.0 首页顶栏标题截为 `Media Libr...`（关联 A11Y-40 既有条目）。
- **返回栈与键盘**：Settings→Appearance→Settings→Home 逐级返回正常；Import Folder→Home 正常；Network 弹窗 Back 关闭；播放页控制层可见时第一次 Back 先收起控制层（视频继续播放），第二次 Back 回到媒体库并停止播放（MediaSession 无 PLAYING，`R2D-player-controls-dpad.png`、`R2D-player-back-1s.png`、`R2D-player-back2.png`）；RT-19 黑屏偶现本轮未复现。D-pad 唤出播放器控制层正常，控件与进度条可访问（`R2D-player-controls-dpad.png`）。
- **Widget 实机添加**：通过启动器长按→Widgets→搜索 OneFrame→拖入桌面成功添加 3×2 小组件；空态文案、无障碍描述、点击打开 App 均正常（`R2D-widget-drag3.png`、`R2D-widget-home.snapshot.json`、`R2D-widget-tap-opened.png`）。

### 未覆盖 / 限制

- **展开 Rail 的 D-pad 遍历**：本轮只做了展开布局的视觉/audit 验证，未在展开 Rail 上独立做 D-pad 焦点遍历。
- **有历史数据的桌面小组件**：模拟器为空库态，仅验证小组件空态；未验证有续播条目时的小组件排版、播放按钮与深色 `values-night` 资源；小组件缩放/调整尺寸未测。
- **Gboard 软键盘路径**：本轮未切换默认 IME（保持 TestInputMethodService），Gboard 下 Enter/IME insets 沿用 R1D 证据；`show_ime_with_hard_keyboard` 未改。
- **About 页许可、文件夹搜索、导入页复选框、网络错误态、RT-19 偶现黑屏**：沿用上轮 R1D/第 1 轮证据，本轮未重复覆盖。
- **TalkBack 真机手势朗读**：仅使用 `agent-device audit` 与快照语义推断，未做真人/手势朗读。
- **系统深色模式与 Follow System Theme**：未切换 `ui_night_mode` 验证深浅跟随；本轮浅色主题通过 App 内主题切换验证。
- **残留**：模拟器桌面保留了新增的 `Continue Watching` 小组件（3×2），应用数据中的搜索历史/网络历史无新增。
