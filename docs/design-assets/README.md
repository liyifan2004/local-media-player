# 设计资产归档

本目录保存 OneFrame（一格）视觉设计阶段产出的提案、图标母版与导出脚本，取代未纳入版本控制的 `.tmp/design-20261216/`。

## 内容清单

- `asset-naming.md`：占位/空态、缩略图与商店素材命名规范。
- `contrast-matrix.md`：九套主题对比度矩阵与 OKLCH 色阶报告（`python3 scripts/design-token-audit.py` 只读生成）。
- `color-vision-audit.md`：色觉缺陷模拟审计（protan/deutan/tritan 三色区分度测试结论）。
- `brand-guidelines.md`：品牌专项规范（字标字重/字距/最小尺寸、品牌色映射、图标禁止项与安全区）。

- `icons/*.svg`：7 套图标候选 SVG 母版（01 单格、02 叠格、03 悬格、04 胶片、05 取景框、06 折格、07 一口）。
- `proposals/ui-proposal.html`：整体 UI 改版提案（配色、组件与页面方向）。
- `proposals/icons-showcase.html`：图标候选展示对比页。
- `build_icons.py`：从 SVG 母版导出 PNG 尺寸与自适应图标的生成脚本。

## 已落地到应用

- 自适应图标：`res/mipmap-anydpi-v26/ic_launcher.xml`、`res/mipmap-anydpi-v26/ic_launcher_round.xml`（前景 `drawable/ic_launcher_foreground.xml` + 背景 `color/ic_launcher_background`）。
- Android 13+ 单色主题图标：`res/mipmap-anydpi-v33/ic_launcher*.xml`（`drawable/ic_launcher_monochrome.xml`）。
- 启动画面图标：`values/themes.xml` 中八套 `Theme.OneFrame.Splash.*` 引用 `@drawable/ic_launcher_foreground`。
- 关于页品牌标记：`AboutScreen.kt` 使用 `ic_launcher_monochrome` 主题着色显示。

## 主题巡检截图

- `theme-screens/settings/*.jpg`：八套主题设置页基线截图（由 `ThemeAuditScreenshotTest` 生成）。
- `theme-screens/folder/*.jpg`：八套主题目录网格页基线截图（含示例文件夹媒体卡）。
- `theme-screens/home/*.jpg`：八套主题首页基线截图（含示例文件夹卡与空白占位）。
- `theme-screens/player/*.jpg`：八套主题音频播放器布局基线截图（AudioPlayerLayout + TopBarOverlay + 播放/进度控件）。
- `theme-screens/font/*.jpg`：字号巡检基线（设置页 1.3×/1.5×/2.0× 与目录网格/首页/播放器 2.0×，Zinc 浅色）。
- 重新生成：`./scripts/theme-audit.sh`（自动安装 debug/androidTest APK，运行截图测试并拉取到 `build/theme-audit/`）。
- 像素对比：`./scripts/theme-audit.sh --compare`（使用 ImageMagick RMSE 与 32 张基线对比，默认阈值 0.03，可用 `THEME_AUDIT_RMSE_THRESHOLD` 覆盖）。
- 四屏 × 八主题 32 张 + 字号巡检 6 张基线截图齐全；`--compare` 模式提供自动像素差异对比。

## 导出流程

1. 修改 `icons/*.svg` 母版。
2. 运行 `python3 docs/design-assets/build_icons.py` 生成 24/48/512/1024 PNG 预览。
3. 将最终图形同步到 `drawable-nodpi/ic_launcher_foreground.png`（临时手绘文件夹+播放图标） / `drawable-nodpi/ic_launcher_monochrome.png` / `ic_launcher.xml`。
4. 运行 `./gradlew assembleDebug lintDebug` 并核对启动画面与关于页品牌标记。
