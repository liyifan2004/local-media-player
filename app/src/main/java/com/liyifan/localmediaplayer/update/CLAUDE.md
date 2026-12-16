module: update/
level: L2
parent: ../CLAUDE.md
members:
  UpdateModels.kt: ReleaseInfo（versionName/tagName/apkUrl/releaseNotes/releaseUrl）与 UpdateUiState（检查/下载/等待 Wi-Fi/就绪/权限/错误/最近检查时间）
  GitHubReleaseSource.kt: 匿名拉取公开仓库 releases/latest 并解析 JSON 中的 APK 资产（parseLatestReleaseJson 为纯解析函数）
  UpdateDownloader.kt: HTTPS 下载 APK 到 filesDir/updates，校验包名、versionCode 高于当前 BuildConfig.VERSION_CODE、versionName 与标签一致，并清理旧包
  UpdateManager.kt: 单例协调器：前台节流检查、手动检查、后台检查/下载、StateFlow 状态、Wi-Fi 判定、下载就绪持久化、FileProvider 安装器启动、「允许安装未知应用」权限引导与返回续装
  UpdateWorkers.kt: UpdateScheduler（15 分钟周期检查 + UNMETERED 单次下载任务）与 UpdateCheckWorker/UpdateDownloadWorker
protocol: 变更时更新此头部，然后检查 CLAUDE.md
