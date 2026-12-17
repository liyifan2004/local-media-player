module: update/
level: L2
parent: ../CLAUDE.md
members:
  UpdateModels.kt: ReleaseInfo 与 UpdateUiState（UpdateErrorKind 27 类含 DOWNLOAD_TIMEOUT 与 errorKind/errorDetail/errorDetailKind/hasError 及 withUpdateError/withoutUpdateError，保留 errorMessage 兼容）；BackgroundCheckOutcome SUCCESS/RETRY/FAILURE；UpdateDownloadException 携带结构化错误类型与详情
  UpdatePromptPolicy.kt: 更新提示纯规则：shouldShowPrompt、shouldKeepPromptDismissed 与 DISMISS_REMIND_INTERVAL_MS（「稍后」24 小时后重新提醒）、shouldNotifyAvailable、resolveSkippedVersionForCheck、shouldApplyOfflineMode（状态/偏好均与目标一致时早返回）、shouldWaitForWifiOnRetry（重试下载在计费网络等待 Wi-Fi）与 resolveGlobalUpdateBanner/UpdateGlobalBannerKind（就绪+hasError 优先返回 ERROR）、shouldAnnounceUpdateStatusInCard（横幅不可见时设置卡状态才启用 liveRegion）
  GitHubReleaseSource.kt: 访问公开仓库 releases/latest，由 302 Location 解析最新 tag（parseLatestReleaseLocation 为纯解析函数），并按固定资产名 app-release.apk 拼装下载地址
  UpdateVerification.kt: 安全校验纯函数：isAllowedDownloadUrl（仅 https 且 github.com 或 *.githubusercontent.com，URISyntaxException 返回 false）、sha256Hex、isPathInsideUpdatesDir（canonicalPath 边界，IOException 或 SecurityException 返回 false）
  UpdateDownloader.kt: HTTPS 下载 APK 到 filesDir/updates，连接超时 30s / 读取超时 60s，最多 4 次指数退避自动重试并保留临时文件通过 HTTP Range 断点续传（206 追加、200 重下、416 重置），校验完整字节数与包名/versionCode/versionName/签名，超时归一为 DOWNLOAD_TIMEOUT；按 32KB 分块与 100ms/64KB 节流回调进度，重试/最终失败/重定向解析异常记录 AppLog
  UpdateManager.kt: 单例协调器（构造期仅创建轻量对象与 StateFlow，SharedPreferences 与 updatesDirectory 均 by lazy，初始状态加载与默认网络回调注册在 IO 初始化协程完成并入状态流；检查与宿主恢复等待初始化完成；前台节流/手动检查、后台后台检查返回 BackgroundCheckOutcome、Wi-Fi 即时下载与 WorkManager 等待、retryDownload(requireUnmetered = true) 默认计费网络等待 Wi-Fi（仅确认后 requireUnmetered=false 立即下载）、isOnUnmeteredNetwork 公开供界面确认前判断、setOfflineMode 同状态/偏好早返回、cancelWaitingDownload 取消等待/下载、下载校验与就绪状态、忽略版本与稍后版本持久化及 24 小时提醒到期清理、播放页暂缓、离线模式、结构化错误、startInstall/onHostResumed 续装；release 同步标记已释放、注销网络回调并取消协程，companion releaseInstance 供 Application.onTerminate 收口；state 为 UpdateUiState StateFlow，异常记录 AppLog）
  UpdateWorkers.kt: UpdateScheduler（6 小时周期检查，首次延迟 15 分钟，ExistingPeriodicWorkPolicy.UPDATE；enqueueDownload(requireUnmetered) 单次下载任务 REPLACE，后台/进程重启可继续；cancelDownload 取消；离线时 enqueueDownload 直接返回）与 UpdateCheckWorker（按 BackgroundCheckOutcome 成功/临时失败 Result.retry/永久失败 Result.failure 并记录 AppLog）/UpdateDownloadWorker（仅离线模式开启时直接 Result.success，失败最多重试 3 次并记录 AppLog）
  UpdateErrorPolicy.kt: 更新检查错误归类纯规则（UpdateCheckFailure 与 classifyCheckFailure 将 UnknownHost/SocketTimeout/ConnectException 映射为可重试的网络/超时/连接错误；IOException 与其他未知异常映射为中文模板 CHECK_FAILED，原始异常 message 仅存 detail，detailKind 统一 RETRY_LATER）
  UpdateInstallPolicy.kt: 待安装 APK 校验纯规则（ApkValidation MissingPackage/InvalidPath/Ready 与 validateApk 检查路径非空、文件存在且位于 filesDir/updates 内）
  UpdateInstaller.kt: 安装权限与 Intent 构造器（canRequestInstall、buildPermissionSettingsIntent、buildInstallIntent 经 FileProvider 授予读权限并附 ClipData，供 IO 线程调用）
  UpdateInstallCoordinator.kt: 安装流程执行器（经 updatesDirectoryProvider 在使用时延迟解析 filesDir/updates，避免构造期访问 filesDir；startInstall 在 IO 协程校验 APK 与权限并防重入，缺失/非法路径回调清空就绪状态，缺权限回调请求权限并在主线程打开设置，就绪则构造安装 Intent 并在主线程启动；continuePendingInstall 处理授权返回续装；错误均记录 AppLog 并回调状态写入）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
