# 参与贡献

欢迎提交 Issue 与 Pull Request。

## 分支与提交

- 从 `main` 拉出功能分支，提交保持小而可验证。
- 提交信息使用 Conventional Commits：`feat` / `fix` / `refactor` / `docs` / `test` / `chore`，正文可用中文。

## 开发要求

1. 修改前阅读根目录 `CLAUDE.md` 与目标模块 `CLAUDE.md`。
2. 纯业务规则放 `domain/` 并补 JUnit 单测；界面改动补 Compose 仪器测试或在模拟器验证。
3. 提交前运行：`./gradlew testDebugUnitTest lintDebug assembleDebug compileDebugAndroidTestKotlin`。
4. 主题/布局改动同时运行 `./scripts/theme-audit.sh --compare`，更新基线截图需在 PR 说明。
5. 不提交 `keystore.properties`、`keystore/`、`local.properties`、`.env` 或任何密钥。
