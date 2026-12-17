module: update/
level: L2
parent: ../CLAUDE.md
members:
  UpdateModels.kt: ReleaseInfo 与 UpdateUiState（新增 UpdateErrorKind 27 类，含 DOWNLOAD_TIMEOUT与 errorKind/errorDetail/errorDetailKind/hasError 及 withUpdateError/withoutUpdateError，保留 errorMessage 兼容）；UpdateDownloadException 携带结构化错误类型与详情
  UpdatePromptPolicy.kt: 更新提示纯规则：shouldShowPrompt（就绪版本、稍后版本、忽略版本、播放页暂缓判定弹窗可见性）、shouldNotifyAvailable、resolveSkippedVersionForCheck（手动检查返回 null 清除忽略，自动检查仅保留与最新版本相同的忽略版本）与 resolveGlobalUpdateBanner/UpdateGlobalBannerKind（全局提示条展示发现新版本/下载中/等待 Wi-Fi/错误/播放页就绪安装）
  GitHubReleaseSource.kt: 访问公开仓库 releases/latest，由 302 Location 解析最新 tag（parseLatestReleaseLocation 为纯解析函数），并按固定资产名 app-release.apk 拼装下载地址
  UpdateVerification.kt: 安全校验纯函数：isAllowedDownloadUrl（仅 https 且 github.com 或 *.githubusercontent.com，URISyntaxException 返回 false）、sha256Hex、isPathInsideUpdatesDir（canonicalPath 边界，IOException 或 SecurityException 返回 false）
  UpdateDownloader.kt: HTTPS 下载 APK 到 filesDir/updates，连接超时 30s / 读取超时 60s，最多 4 次指数退避自动重试并保留临时文件通过 HTTP Range 断点续传（206 追加、200 重下、416 重置），校验完整字节数与包名/versionCode/versionName/签名，超时归一为 DOWNLOAD_TIMEOUT；按 32KB 分块与 100ms/64KB 节流回调进度，重试/最终失败/重定向解析异常记录 AppLog
  UpdateManager.kt: 单例协调器（手动检查清除持久化忽略版本并继续下载/展示，后台与前台自动检查尊重忽略；ready 分支同样遵守）（MainActivity.onResume 冷启动触发 onHostResumed；hostResumed 生命周期跟踪；不计费网络检查后直接内联下载并更新进度；网络恢复自动续下/检查；skipped 版本不自动下载；下载完成/回到前台自动发起一次 startInstall 安装请求；setOfflineMode 关闭后立即检查；backgroundCheck 返回是否成功）（所有错误写入/清除经 withUpdateError/withoutUpdateError，下载异常透传结构化 kind/detail；registerDefaultNetworkCallback 实时监测网络，切成不计费网络或网络恢复后立即排队等待中的下载；downloadOnCurrentNetwork 用 CONNECTED 约束后台下载；retryDownload 在下载失败后按当前网络重新排队）：前台节流检查、手动检查、后台检查/下载、StateFlow 状态（含 downloadProgress、skippedVersion 与 offlineMode）、Wi-Fi 判定、默认经 WorkManager 下载以支持后台与进程重启续传、下载就绪与「稍后」版本及「忽略此版本」持久化（新版本出现自动清除忽略）、播放页暂缓弹窗、APK 路径校验、FileProvider 安装器启动、「允许安装未知应用」权限引导与返回续装；isOfflineModeEnabled 直接读取 app_settings 的 offline_mode 键，setOfflineMode 立即同步状态并取消进行中检查与下载 worker，离线时所有检查/下载入口不联网并返回成功语义避免重试，检查/下载/删包/启动安装器异常记录 AppLog
  UpdateWorkers.kt: UpdateScheduler（15 分钟周期检查 + enqueueDownload(requireUnmetered) 单次下载任务（REPLACE，后台/进程重启可继续）+ cancelDownload 取消，离线时 enqueueDownload 直接返回）与 UpdateCheckWorker（检查失败记录 AppLog 并返回 Result.retry）/UpdateDownloadWorker（仅离线模式开启时直接 Result.success，不发起网络也不重试，失败与重试记录 AppLog）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
