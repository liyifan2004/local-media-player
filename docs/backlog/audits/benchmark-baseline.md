# Macrobenchmark 实测基线（AND-48）

> 本文件记录 `:macrobenchmark` 模块的可复跑实测基线。**当前仅提供模板与记录流程，尚未在真机或模拟器上产出实测数据**；首次实测由主流程或真机补填，禁止填写未经运行验证的数字。

## 模块与用例

- 模块：`macrobenchmark/`（`com.android.test` 插件，`targetProjectPath = ":app"`，`namespace = com.liyifan.oneframe.macrobenchmark`，`minSdk = 26`，`compileSdk = 35`）。
- 被测变体：`:app` 的 `benchmark` buildType（`initWith(release)`、debug 签名、`isDebuggable = false`、`isProfileable = true`、`matchingFallbacks = ["release"]`）。
- 依赖：`androidx.benchmark:benchmark-macro-junit4:1.2.4`（版本唯一来源 `gradle/libs.versions.toml`），`androidx.test.uiautomator:2.3.0`，`androidx.test.ext:junit:1.2.1`。
- `StartupBenchmark`：
  - `coldStartupBaselineProfile`：`CompilationMode.DEFAULT`，`StartupMode.COLD`，`StartupTimingMetric`；
  - `coldStartupNoCompilation`：`CompilationMode.None()`，`StartupMode.COLD`，`StartupTimingMetric`。
- `ScrollBenchmark`：
  - `homeScroll`：`CompilationMode.DEFAULT`，`StartupMode.WARM`，`FrameTimingMetric`；启动首页后经 UiAutomator 在屏幕中部固定上滑 5 次（每次 30 步）。
- 数据前提：空媒体库即可运行；不依赖真实媒体文件、网络与运行时权限。

## 指标

| 指标 | 来源 | 含义 |
|---|---|---|
| 启动耗时（StartupTimingMetric，历史上也称 startupTimeMs） | JSON 键 `timeToInitialDisplayMs`、`timeToFullDisplayMs` | 冷启动至首帧与完整首帧的毫秒耗时 |
| 帧耗时（FrameTimingMetric，frameTiming） | JSON 键 `frameDurationCpuMs`、`frameOverrunMs`（不同版本可能输出百分位与中位数） | 滚动期间每帧 CPU 耗时与相对截止时间的超时毫秒数 |

## 运行命令

```bash
# 运行全部基准用例（需已连接真机或已启动模拟器）
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest

# 仅运行冷启动基准
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.liyifan.oneframe.macrobenchmark.StartupBenchmark

# 仅运行滚动基准
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.liyifan.oneframe.macrobenchmark.ScrollBenchmark

# 可选：重置被测应用数据，确保首页为空库状态
adb shell pm clear com.liyifan.oneframe
```

- 结果 JSON 输出：`macrobenchmark/build/outputs/connected_android_test_additional_output/`（`benchmarkData-*.json`）。
- 测试报告：`macrobenchmark/build/reports/androidTests/connected/` 与 `macrobenchmark/build/outputs/androidTest-results/connected/`。
- CI：`.github/workflows/android-ci.yml` 的 `macrobenchmark` job 在 nightly `schedule` 与 `workflow_dispatch` 时于 API 34 模拟器运行并上传 `macrobenchmark-reports` artifact。模拟器结果用于验证基准可运行与相对回归；正式基线请在真机记录。

## 记录流程

1. 使用未 Root 的真实设备（记录型号、SoC、系统版本、刷新率），关闭省电模式，连接 USB 并确保 `adb devices` 可见。
2. 执行 `adb shell pm clear com.liyifan.oneframe` 清空被测应用数据。
3. 运行 `./gradlew :macrobenchmark:connectedBenchmarkAndroidTest`，至少完整执行 3 次或取一次运行内各用例的中位数。
4. 从 `macrobenchmark/build/outputs/connected_android_test_additional_output/benchmarkData-*.json` 提取 `metrics` 中各指标的 `median` 与 `mean`，填入下表。
5. 每次提交改变启动路径、主题、首页布局、依赖或 R8 配置时，追加一行并对比上一基线。

## 基线记录表

| 日期 | 提交 / 版本 | 设备或模拟器 | 系统 API | 用例 | 指标 | 中位数 (ms) | 均值 (ms) | 备注 |
|---|---|---|---|---|---|---|---|---|
| 待首次实测填写 | — | — | — | `coldStartupBaselineProfile` | `timeToInitialDisplayMs` / `timeToFullDisplayMs` | 待实测 | 待实测 | 真机优先 |
| 待首次实测填写 | — | — | — | `coldStartupNoCompilation` | `timeToInitialDisplayMs` / `timeToFullDisplayMs` | 待实测 | 待实测 | 无 AOT 对照 |
| 待首次实测填写 | — | — | — | `homeScroll` | `frameDurationCpuMs` / `frameOverrunMs` | 待实测 | 待实测 | 空库与有数据分别记录 |
