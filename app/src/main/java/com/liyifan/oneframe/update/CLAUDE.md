module: update/
level: L2
parent: ../CLAUDE.md
members:
  UpdateModels.kt: ReleaseInfo 与 UpdateUiState（UpdateErrorKind 27 类含 DOWNLOAD_TIMEOUT 与 errorKind/errorDetail/errorDetailKind/hasError 及 withUpdateError/withoutUpdateError，保留 errorMessage 兼容）；BackgroundCheckOutcome SUCCESS/RETRY/FAILURE；UpdateDownloadException 携带结构化错误类型与详情
  UpdatePromptPolicy.kt: 更新提示纯规则：shouldShowPrompt（就绪版本、稍后版本、忽略版本、播放页暂缓判定弹窗可见性）、shouldNotifyAvailable、resolveSkippedVersionForCheck（手动检查返回 null 清除忽略，自动检查仅保留与最新版本相同的忽略版本）与 resolveGlobalUpdateBanner/UpdateGlobalBannerKind（全局提示条展示发现新版本/下载中/等待 Wi-Fi/错误/播放页就绪安装）
  GitHubReleaseSource.kt: 访问公开仓库 releases/latest，由 302 Location 解析最新 tag（parseLatestReleaseLocation 为纯解析函数），并按固定资产名 app-release.apk 拼装下载地址
  UpdateVerification.kt: 安全校验纯函数：isAllowedDownloadUrl（仅 https 且 github.com 或 *.githubusercontent.com，URISyntaxException 返回 false）、sha256Hex、isPathInsideUpdatesDir（canonicalPath 边界，IOException 或 SecurityException 返回 false）
  UpdateDownloader.kt: HTTPS 下载 APK 到 filesDir/updates，连接超时 30s / 读取超时 60s，最多 4 次指数退避自动重试并保留临时文件通过 HTTP Range 断点续传（206 追加、200 重下、416 重置），校验完整字节数与包名/versionCode/versionName/签名，超时归一为 DOWNLOAD_TIMEOUT；按 32KB 分块与 100ms/64KB 节流回调进度，重试/最终失败/重定向解析异常记录 AppLog
  UpdateManager.kt: 单例协调器（前台节流检查与手动检查经 AtomicReference 原子替换取消 checkJob；后台检查返回 BackgroundCheckOutcome，临时网络失败重试、永久失败不重试；手动检查清除持久化忽略版本并继续下载/展示，自动检查尊重忽略；不计费网络检查后内联下载并更新进度，网络恢复自动续下/检查，skipped 版本不自动下载；下载完成仅写入就绪状态并等待用户主动安装；setOfflineMode 关闭后立即检查；所有错误经 withUpdateError/withoutUpdateError 写入结构化字段，检查异常归类委托 UpdateErrorPolicy；registerDefaultNetworkCallback 实时监测网络；startInstall/onHostResumed 委托 UpdateInstallCoordinator 在 IO 线程校验 APK 与权限并在主线程启动安装器或权限设置，授权返回仅对用户主动安装请求续装一次）：StateFlow 状态（含 downloadProgress/skippedVersion/offlineMode）、Wi-Fi 判定、WorkManager 下载排队、下载就绪与「稍后」/「忽略此版本」持久化、播放页暂缓弹窗、isOfflineModeEnabled 直接读取 app_settings 的 offline_mode 键，离线时不发起网络并取消下载 worker，异常均记录 AppLog
  UpdateWorkers.kt: UpdateScheduler（6 小时周期检查，首次延迟 15 分钟，ExistingPeriodicWorkPolicy.UPDATE；enqueueDownload(requireUnmetered) 单次下载任务 REPLACE，后台/进程重启可继续；cancelDownload 取消；离线时 enqueueDownload 直接返回）与 UpdateCheckWorker（按 BackgroundCheckOutcome 成功/临时失败 Result.retry/永久失败 Result.failure 并记录 AppLog）/UpdateDownloadWorker（仅离线模式开启时直接 Result.success，失败最多重试 3 次并记录 AppLog）
  UpdateErrorPolicy.kt: 更新检查错误归类纯规则（UpdateCheckFailure 与 classifyCheckFailure 将 UnknownHost/SocketTimeout/ConnectException 映射为可重试的网络/超时/连接错误，其余映射为 CHECK_FAILED 并保留原始详情，空消息 detailKind 回落 RETRY_LATER）
  UpdateInstallPolicy.kt: 待安装 APK 校验纯规则（ApkValidation MissingPackage/InvalidPath/Ready 与 validateApk 检查路径非空、文件存在且位于 filesDir/updates 内）
  UpdateInstaller.kt: 安装权限与 Intent 构造器（canRequestInstall、buildPermissionSettingsIntent、buildInstallIntent 经 FileProvider 授予读权限并附 ClipData，供 IO 线程调用）
  UpdateInstallCoordinator.kt: 安装流程执行器（startInstall 在 IO 协程校验 APK 与权限并防重入，缺失/非法路径回调清空就绪状态，缺权限回调请求权限并在主线程打开设置，就绪则构造安装 Intent 并在主线程启动；continuePendingInstall 处理授权返回续装；错误均记录 AppLog 并回调状态写入）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
