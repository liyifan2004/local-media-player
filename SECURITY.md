# Security Policy / 安全策略

## 支持的版本

| 版本 | 是否支持安全更新 |
|---|---|
| 0.4.x（当前 v0.4.5） | 是 |
| < 0.4.0 | 否 |

安全修复只发往最新的 `0.4.x` 版本。旧版本请先升级到最新 Release 再验证问题。

## 报告漏洞

请**不要**在公开 Issue、讨论区或 PR 中披露漏洞细节。

请通过 GitHub Security Advisories 私下报告：

1. 打开仓库的 **Security → Report a vulnerability** 页面：
   <https://github.com/liyifan2004/oneframe-player/security/advisories/new>
2. 说明受影响的版本、复现步骤、影响范围，以及（如有）修复建议或概念验证。
3. 报告中请勿附带真实个人媒体文件、设备隐私数据或签名密钥。

## 响应时间目标

| 阶段 | 目标 |
|---|---|
| 确认收到报告 | 3 个工作日内 |
| 初步评估与定级 | 7 个工作日内 |
| 修复并发布安全版本 | 确认问题后 30 天内（高风险问题优先） |

上述为个人维护项目的最佳努力目标；修复发布后会在 GitHub Security Advisory 中公开致谢（如报告者同意）与说明。

## 更新包安全机制

应用内自动更新（详见 [docs/release.md](docs/release.md)）采取以下校验：

- **HTTPS 与域名白名单**：更新检查与 APK 下载仅允许 `https://github.com` 与 `*.githubusercontent.com`，逐跳重定向都会重新校验白名单。
- **包名与版本校验**：校验 APK 的包名、`versionName` 与 GitHub Release 标签一致，且 `versionCode` 严格大于当前安装版本。
- **签名证书 SHA-256 校验**：校验待安装 APK 的签名证书 SHA-256 摘要集合与当前已安装应用的签名证书一致，否则拒绝安装。
- **路径边界**：更新 APK 只能写入 `filesDir/updates/` 目录内，并清理旧安装包。
- **无内置密钥**：应用不内置 GitHub token 或任何私钥；发布签名密钥仅保存在维护者本地，永不提交到仓库。

## 数据收集说明

一格 OneFrame 是本地音视频播放器，**不收集、不上传、不分享任何用户数据**：

- 无账号、无登录、无统计埋点、无广告 SDK、无崩溃上报 SDK。
- 媒体库、播放进度、收藏、设置仅保存在本机应用私有存储（Room 与 SharedPreferences）。
- 应用仅访问用户主动导入的媒体目录与系统媒体库；网络访问仅用于检查 GitHub Releases 更新与下载更新 APK。
