# 发布前检查清单

发布由 `scripts/release.sh <versionName> "更新说明" [--with-device-tests]` 执行，发布前逐项确认：

- [ ] **统一门禁**：`scripts/preflight.sh` 通过（`scripts/docs-gate.py`、`scripts/design-adoption-audit.py --check`、`testDebugUnitTest`、`lintDebug`）。
- [ ] **仪器测试与主题巡检**：在模拟器/真机上运行 `./scripts/preflight.sh --with-device-tests`（`connectedDebugAndroidTest` + `./scripts/theme-audit.sh --compare` 42 张基线）全部通过；CI 不运行设备测试，若未运行请确认 `build/preflight-skip-reason.txt` 已记录跳过原因。
- [ ] **Lint**：`./gradlew lintDebug` 与 `./gradlew lintRelease` 通过（CI 已同时执行）。
- [ ] **签名校验**：本地存在 `keystore.properties` 与 `keystore/`；脚本会用 `apksigner verify` 校验 `app-release.apk`，失败即中止。
- [ ] **Release notes**：准备本次更新说明，作为 `scripts/release.sh` 的第二个参数传入，并同步更新 `docs/release.md` 的已发布版本记录。
- [ ] **版本四处一致**：`app/build.gradle.kts` 的 `versionCode`（严格递增）与 `versionName`（语义递增）、Git tag `v<versionName>`、GitHub Release 标题/tag、APK 内实际版本一致；脚本发布前检查远端不存在同名 tag/Release。
- [ ] **发布顺序**：先创建 draft Release 并上传 `app-release.apk`，再 `git push --atomic` 推送 `main` 与 tag，最后 `gh release edit --draft=false` 发布；失败时脚本自动恢复版本文件并清理本地提交与草稿。
- [ ] **CHANGELOG 同步**：仓库暂无独立 `CHANGELOG.md`，以 `docs/release.md` 版本记录与 GitHub Release notes 为准，两处内容保持一致。
- [ ] **安装验证**：从 GitHub Releases 下载 `app-release.apk`，在设备上覆盖安装并启动，确认应用内检查更新显示最新版本。
