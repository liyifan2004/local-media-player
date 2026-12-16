# 发布前检查清单

发布由 `scripts/release.sh <versionName> "更新说明"` 执行，发布前逐项确认：

- [ ] **单元测试**：`./gradlew testDebugUnitTest` 全部通过。
- [ ] **仪器测试**：在模拟器/真机上运行 `./gradlew connectedDebugAndroidTest` 全部通过（CI 不运行仪器测试）。
- [ ] **Lint**：`./gradlew lintDebug` 通过（0 error）。
- [ ] **签名校验**：本地存在 `keystore.properties` 与 `keystore/`；脚本会用 `apksigner verify` 校验 `app-release.apk`。
- [ ] **Release notes**：准备本次更新说明，作为 `scripts/release.sh` 的第二个参数传入，并同步更新 `docs/release.md` 的已发布版本记录。
- [ ] **版本四处一致**：`app/build.gradle.kts` 的 `versionCode`（严格递增）与 `versionName`、Git tag `v<versionName>`、GitHub Release 标题/tag、APK 内实际版本一致。
- [ ] **CHANGELOG 同步**：仓库暂无独立 `CHANGELOG.md`，以 `docs/release.md` 版本记录与 GitHub Release notes 为准，两处内容保持一致。
- [ ] **安装验证**：从 GitHub Releases 下载 `app-release.apk`，在设备上覆盖安装并启动，确认应用内检查更新显示最新版本。
