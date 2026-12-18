# 发布前检查清单

发布由 `scripts/release.sh <versionName> "更新说明" [--with-device-tests]` 执行，发布前逐项确认：

- [ ] **统一门禁**：`scripts/preflight.sh` 通过（`scripts/docs-gate.py`、`scripts/design-adoption-audit.py --check`、`testDebugUnitTest`、`lintDebug`）。
- [ ] **UX 静态扫描与预算**：`python3 scripts/ux-static-audit.py --check` 通过（指标棘轮与 `docs/flow-audit.md` 6 条核心旅程预算一致；报告归档在 `docs/backlog/audits/ux-static-audit-report.md` / `.json`）。
- [ ] **仪器测试与主题巡检**：在模拟器/真机上运行 `./scripts/preflight.sh --with-device-tests`（`connectedDebugAndroidTest` + `./scripts/theme-audit.sh --compare` 42 张基线）全部通过；CI `instrumented` job 在 PR/main/nightly/workflow_dispatch 运行 API 34 模拟器 `connectedDebugAndroidTest` 并上传 `android-instrumented-test-reports`，本地若未运行请确认 `build/preflight-skip-reason.txt` 已记录跳过原因。
- [ ] **Lint**：`./gradlew lintDebug` 与 `./gradlew lintRelease` 通过（CI 已同时执行）。
- [ ] **CI Release 构建校验边界**：CI 的 `testReleaseUnitTest`、`lintRelease`、`assembleRelease` 仅作构建校验；CI 无 `keystore.properties` 时回退 debug 签名，产物不可分发，不下载/不上传为发布资产；可追溯产物为 `release-build-metadata`（`release-build-summary.txt` 的版本/APK 大小/SHA256 与 R8 `mapping.txt`）。安装验证改用 debug 变体。
- [ ] **签名校验**：正式签名只在本地或受保护环境进行，且本地必须存在 `keystore.properties` 与 `keystore/`；脚本会用 `apksigner verify` 校验 `app-release.apk`，失败即中止。无 keystore 时的 release 构建仅用于校验、产物不可分发。
- [ ] **商店素材命名与尺寸**：`docs/design-assets/store/` 文件名与像素尺寸符合 `docs/design-assets/asset-naming.md`（`scripts/preflight.sh` 已内置只读校验：5 个 PNG 的命名与尺寸一致）。
- [ ] **android-cli 巡检（可选）**：按 `docs/release.md`「android-cli 发布巡检」执行关键 `@Preview` 渲染、布局树/带标注截图与 APK 分析（`android preview render`、`android layout`、`android screen capture --annotate`、`android analyze`），证据输出到 `build/android-cli/`；当前 CLI 无 `journey` 子命令，冒烟旅程用 `android input` + 截图或 `AppPlayerFlowTest`。
- [ ] **Release notes**：准备本次更新说明，作为 `scripts/release.sh` 的第二个参数传入，并同步更新 `docs/release.md` 的已发布版本记录。
- [ ] **版本四处一致**：`gradle/libs.versions.toml` 的 `appVersionName`（语义递增、版本号唯一来源）与 `app/build.gradle.kts` 的 `versionCode`（严格递增）、Git tag `v<versionName>`、GitHub Release 标题/tag、APK 内实际版本一致；脚本发布前检查远端不存在同名 tag/Release，`scripts/preflight.sh` 校验版本唯一来源。
- [ ] **发布顺序**：先创建 draft Release 并上传 `app-release.apk`，再 `git push --atomic` 推送 `main` 与 tag，最后 `gh release edit --draft=false` 发布；失败时脚本自动恢复版本文件并清理本地提交与草稿。
- [ ] **CHANGELOG 同步**：仓库暂无独立 `CHANGELOG.md`，以 `docs/release.md` 版本记录与 GitHub Release notes 为准，两处内容保持一致。
- [ ] **安装验证**：从 GitHub Releases 下载 `app-release.apk`，在设备上覆盖安装并启动，确认应用内检查更新显示最新版本。
