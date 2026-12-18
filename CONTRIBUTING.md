# Contributing / 贡献指南

感谢你愿意改进一格 OneFrame。开始前请先阅读 [CLAUDE.md](CLAUDE.md) 与 [docs/architecture.md](docs/architecture.md)。

## 开发环境前置

- **JDK 17**（例如 `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`）
- **Android SDK**：`compileSdk`/`targetSdk` 35，安装 `platform-tools`、`platforms;android-35`、`build-tools;35.0.1`（默认路径 `/Users/liyifan/Library/Android/sdk`）
- 仓库根目录创建本地 `local.properties`（已被 `.gitignore` 忽略）：
  ```properties
  sdk.dir=/Users/liyifan/Library/Android/sdk
  ```
- 构建工具：Gradle Wrapper 8.11.1，无需单独安装 Gradle。
- 模拟器或真机：仅运行仪器测试时需要（Android 8.0+ / API 26+）。

## 常用命令

| 用途 | 命令 |
|---|---|
| 构建 Debug APK | `./gradlew assembleDebug` |
| 单元测试 | `./gradlew testDebugUnitTest` |
| Android Lint | `./gradlew lintDebug` |
| 仪器测试（需连接设备/模拟器） | `./gradlew connectedDebugAndroidTest` |
| Release 构建（无 keystore 时回退 debug 签名） | `./gradlew assembleRelease` |

CI（`.github/workflows/android-ci.yml`）会在推送 `main` 与 PR 时运行单元测试、Lint、Debug 与 Release 构建；仪器测试需在本地模拟器/真机运行。

## TDD 约定

- 业务规则与纯逻辑放在 `domain/` 或可测试纯函数中，先写失败测试，再写最小实现使其通过。
- 修复缺陷时同步补回归测试；涉及主题色板/对比度的改动须通过现有对比度单元测试门禁。
- Compose 界面交互改动尽量补充 `app/src/androidTest/` 仪器测试，并在本地模拟器验证。
- 提交前确保 `testDebugUnitTest`、`lintDebug`、`assembleDebug` 通过。

## 文档同步（L1 / L2 / L3）

- **L1**：仓库根 `CLAUDE.md`（顶层拓扑与技术栈），架构或顶级目录变更时更新。
- **L2**：各模块目录下的 `CLAUDE.md`（成员清单），文件增删改名或接口变更时同步。
- **L3**：每个业务源码文件头的 `[INPUT]/[OUTPUT]/[POS]/[PROTOCOL]` 注释，依赖/导出/职责变更时更新。
- 禁止孤立改代码：代码变更必须同步检查对应 L1/L2/L3 文档，并保持固定 `[PROTOCOL]` 标记。

## 提交规范

使用 [Conventional Commits](https://www.conventionalcommits.org/)，正文可用中文：

- `feat:` 新功能
- `fix:` 缺陷修复
- `refactor:` 重构
- `docs:` 文档
- `test:` 测试
- `chore:` 杂项（依赖、CI、发布等，如 `chore(release): v0.4.5`）

一次提交聚焦一个可验证的小改动；不要在未说明的情况下混入大规模重构。

## 发布流程

- 正式发布统一由维护者执行 `scripts/release.sh <versionName> "更新说明"`：递增 `app/build.gradle.kts` 的 `versionCode`、更新 `gradle/libs.versions.toml` 的 `appVersionName`（版本号唯一来源）、运行构建与测试、校验签名、提交并推送 tag 与 GitHub Release。
- 发布前请对照 [docs/release-checklist.md](docs/release-checklist.md) 检查。
- 不要手动创建 Release 或绕过脚本修改发布版本。

## 不要提交敏感文件

- **不要提交** `keystore.properties`、`keystore/`、任何 `.jks` / `.keystore` 文件（已在 `.gitignore` 中忽略）。
- **不要提交** `.env`、本地 `local.properties`、任何密钥、token、密码或个人信息。
- 需要签名配置时参考 `keystore.properties.example` 在本地创建。

## 设计系统与视觉回归

- PR 请按 `.github/pull_request_template.md` 的设计评审清单自查对比度、48dp、描边、等宽数字与字号缩放。
- 主题或布局改动请运行 `./scripts/theme-audit.sh --compare`，核对九套主题四屏与字号巡检基线；更新基线截图需在 PR 说明。
- 业务规则优先沉淀为 `domain/` 纯函数与 JUnit 单测；图标、颜色、动效 token 门禁见 `DesignSystemGateTest` 与 `AccessibilityGateTest`。
