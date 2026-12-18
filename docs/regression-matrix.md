# 回归测试矩阵

本矩阵定义 OneFrame 发布前需覆盖的屏幕尺寸、字号、主题、语言与交互维度，并与自动化门禁对应。

## 1. 尺寸与方向

| 场景 | 代表尺寸 | 覆盖方式 |
|---|---|---|
| 小屏竖屏 | 320×568dp | 断点策略单测（compact）；320dp 横屏大字号设置页仪器测试 |
| 常规竖屏 | 411×891dp | 仪器测试默认模拟器；主题/字号巡检截图 |
| 紧凑横屏 | 320dp 高 | 320×320dp + 2.0× 字号设置页压力测试 |
| 横屏 | 891×411dp | 播放器横屏音频布局测试；断点单测 |
| 中等宽度 | 600–839dp | `ScreenLayoutPolicy.widthClass` 单测（MEDIUM，主题网格 2 列） |
| 宽屏/平板 | ≥840dp | 断点单测（EXPANDED，主题网格 4 列，内容限宽 840dp） |

## 2. 字号

| 倍率 | 覆盖 |
|---|---|
| 1.0× | 默认全部仪器测试 |
| 1.3× | 设置页截图基线 `font_1.3_settings.jpg` |
| 1.5× | 设置页截图基线与 SettingsScreenTest 仪器测试 |
| 2.0× | 设置/目录/首页/播放器截图基线、HiddenMediaFontScaleTest、AppPlayerFlowTest 端到端冒烟、设置页 320dp 压力测试 |

## 3. 主题

- 九套主题 × 四屏（设置/目录/首页/播放器）36 张 + 字号巡检 6 张共 42 张基线截图（`docs/design-assets/theme-screens/`），`./scripts/theme-audit.sh --compare` 做 RMSE 像素对比（阈值 0.03；截图缺失、数量不符或解析失败即失败）；`scripts/docs-gate.py` 断言基线数量等于 `AppThemeId.entries.size × 4 + 6`。
- `PaletteContrastTest`（22 个用例）：文字/语义色 ≥4.5:1、一级文字 ≥7:1、图形/控件边框/开关 ≥3:1、媒体遮罩真实半透明合成 ≥4.5:1、无蓝紫相位、色弱模拟距离 ≥0.04、表面层级 ΔL、高对比度增强与 Snackbar 反色配对。
- 高对比度文字模式由 `OneFrameTheme` 读取 `high_text_contrast_enabled` 自动增强。

## 4. 语言与 RTL

- `StringResourceParityTest` 校验 `values` 与 `values-en` 键、占位符与 XML 良构。
- RTL 仪器测试：`PlayerSeekBarRtlTest`、`BreadcrumbBarRtlTest`；ChevronRight 在 RTL 下水平镜像。
- 系统语言切换后由 localeConfig 支持 zh-CN/en；界面文案使用字符串资源。

## 5. 常规验证命令

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug assembleDebug compileDebugAndroidTestKotlin
./gradlew connectedDebugAndroidTest
./scripts/theme-audit.sh --compare
```

- 仪器测试经 `testOptions.execution = "ANDROIDX_TEST_ORCHESTRATOR"` 使用 AndroidX Test Orchestrator（`androidx.test:orchestrator:1.6.1`），每个用例独立进程且 `clearPackageData=true`；Gradle 自动安装 Orchestrator APK，CI 不运行设备测试。
- Compose 编译器指标与稳定性报告输出在 `app/build/reports/compose/`（被 gitignore），查看方式见 `docs/release.md`「构建诊断与仪器测试隔离」。
