/*
[INPUT]: 依赖 android.content.Context、ConnectivityManager/NetworkCapabilities、SystemClock、BuildConfig、domain.AppVersion/SettingsCodec、util.AppLog、同包 GitHubReleaseSource/UpdateDownloader/UpdateVerification/UpdateScheduler/UpdateInstallCoordinator/UpdateErrorPolicy（含 isInstallIncompatibleErrorKind/shouldSilentlyClearDownloadError/shouldAutoClearUpdateError/shouldRetryBackgroundDownload）/shouldKeepPromptDismissed/shouldSkipDownloadForCancelledVersion/UpdateNotificationController/resolveUpdateNotification/withoutSilentDownloadFailure/resolveCancelledDownloadReset、kotlinx.coroutines（CoroutineScope/Dispatchers/SupervisorJob/Mutex/StateFlow/MutableStateFlow/Job/CancellationException/CoroutineStart/CompletableDeferred/cancel/flow.collect）、java.util.concurrent.atomic.AtomicReference
[OUTPUT]: 导出 UpdateManager 单例（state 状态流、isOfflineModeEnabled、setOfflineMode、checkOnForeground、manualCheck、backgroundCheck、backgroundDownload(requireUnmetered) 返回 BackgroundCheckOutcome、downloadOnCurrentNetwork、retryDownload、cancelWaitingDownload、dismissDownloadFailureNotification、refreshLocalization、clearTransientError、dismissPrompt、skipCurrentVersion、setPlaybackScreenActive、startInstall、onHostResumed、onHostPaused、hasNetworkConnection、release、companion releaseInstance）
[POS]: update 包的核心协调者。构造期不读取 SharedPreferences、不扫描更新包也不注册网络回调，改由 IO 协程执行初始状态加载与默认网络回调注册，并把离线模式与「稍后」版本/时间读入进程内缓存供后续主线程判定复用；另在 IO 作用域收集状态流并经 UpdateNotificationController 与 resolveUpdateNotification 同步更新下载进度、等待 Wi-Fi 与就绪安装通知（无通知态清理残留）；前台按节流通过 releases/latest 重定向探测 GitHub Release，检查路径只探测版本并统一经 UpdateScheduler.enqueueDownload 交给 UpdateDownloadWorker 下载，不内联下载；下载仅在 Worker 调用的 backgroundDownloadLocked 内执行并订阅下载进度写入状态流，完成后写入预置并更新状态流弹出应用内提示；等待 Wi-Fi 切到不计费网络时也重新入队唯一 Worker 并进入下载中状态；下载中 checkOnForeground/manualCheck 直接返回，检查任务取消只清 checking 不重置 Worker 下载态；Worker 下载取消（约束丢失或外部取消）在 CancellationException 重抛前经 resolveCancelledDownloadReset 清零下载态并按场景回到 waitingForWifi 或空闲后刷新通知；安装仅由用户主动调用 startInstall 触发，支持持久化「稍后」版本与「忽略此版本」（新版本出现时自动清除；就绪版本被忽略后 UpdateSettingsCard 提供取消忽略入口，手动检查强制清除忽略并继续下载，后台与前台自动检查继续尊重忽略；稍后版本 24 小时后宿主回前台或手动检查时重新提醒并清除过期记录），并支持播放页期间暂缓弹窗；cancelWaitingDownload 可取消等待 Wi-Fi 或下载中的任务并回到仅有新版本状态，同时把被取消版本持久化到 app_update（cancelled_version，经 IO 协程 updateCancelledVersion 用 commit 写盘并返回可等待 Job，IO 初始化恢复到 cancelledVersionName 缓存且不覆盖进程内新记录）使自动检查/网络恢复在进程重启后仍对同一版本跳过入队下载（仍保持可发现更新），手动检查、用户点击重新下载/下载按钮、发现其他新版本、无更新与下载完成时清除持久化记录；通知接收器经 cancelWaitingDownloadFromNotification 在 IO 协程等待初始化完成后传入通知携带的目标版本并 join 等待 commit 写盘 Job 完成后再返回，使接收器 finally finish 前取消记录已落盘，冷进程空状态也能记录取消；检查任务引用经 AtomicReference 原子替换取消避免网络回调线程与主线程竞态，后台检查与后台下载均返回 BackgroundCheckOutcome（成功 SUCCESS、临时失败 RETRY、永久失败 FAILURE），下载失败经 shouldRetryBackgroundDownload 仅将临时网络/超时与可重试 HTTP 状态判为 RETRY，403/404、URL/重定向校验与包校验等永久失败判为 FAILURE 不再被 Worker 重试；下载遇到签名不匹配、包名/版本不匹配或更新包无法解析等安装不兼容错误时，后台自动下载经 shouldSilentlyClearDownloadError 记录 AppLog 后以 withoutSilentDownloadFailure 静默清理下载态与可用版本并返回 SUCCESS（不展示错误、不写状态错误、不重试），仅手动检查或用户主动重试下载（userInitiatedDownload 标记）写入结构化错误供界面展示中性友好提示；临时网络/持续错误可经 clearTransientError 在离开界面时自动清除；backgroundDownload(requireUnmetered) 接收 Worker 输入数据并记录当前下载网络要求、将 backgroundDownloadLocked 的 BackgroundCheckOutcome 原样返回 Worker，dismissDownloadFailureNotification 关闭失败通知且保留最近 spec 避免同一失败状态立即重复弹出，onHostResumed 刷新通知以在授权返回后补发通知；refreshLocalization 在应用语言切换后重置通知控制器去重并重发当前通知渠道与活跃通知；startInstall 等待异步初始化加载就绪状态后交由安装协调器在 IO 协程校验 APK 路径与查询安装权限、构造 FileProvider Intent（支持通知安装动作冷启动进程场景），主线程仅打开权限设置或启动安装器，授权返回后仅在用户曾主动安装时续装一次；仅离线模式在 IO 初始化时读取 app_settings 的 offline_mode 键，所有检查与下载入口不发起网络并取消未完成下载任务；setOfflineMode 在状态与缓存均与目标一致时早返回避免重复触发节流；retryDownload(requireUnmetered = true) 默认在计费网络等待 Wi-Fi，仅在用户确认后以 requireUnmetered = false 立即下载；retryDownload 与 downloadOnCurrentNetwork 在无网络连接时直接写入 NETWORK_UNAVAILABLE 错误并清除下载态；所有用户错误经 withUpdateError 写入结构化字段与兼容 errorMessage，检查异常归类委托 UpdateErrorPolicy，清除错误时经 withoutUpdateError 同步清空；release 注销网络回调并取消协程作用域，OneFrameApplication.onTerminate 调用 releaseInstance 收口单例生命周期；检查、下载、删包与启动安装器失败均记录 AppLog。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.SystemClock
import com.liyifan.oneframe.BuildConfig
import com.liyifan.oneframe.domain.AppVersion
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.atomic.AtomicReference

class UpdateManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val preferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }
    private val settingsPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(SettingsCodec.PREFERENCES_NAME, Context.MODE_PRIVATE)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val checkJobRef = AtomicReference<Job?>(null)
    private val mutex = Mutex()
    private val releaseSource = GitHubReleaseSource()
    private val downloader = UpdateDownloader(appContext)
    private val notificationController = UpdateNotificationController(appContext)
    private val updatesDirectory: File by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        File(appContext.filesDir, UpdateDownloader.UPDATES_DIRECTORY)
    }
    private val installCoordinator = UpdateInstallCoordinator(
        appContext = appContext,
        updatesDirectoryProvider = { updatesDirectory },
        scope = scope,
        onNeedsPermission = {
            pendingInstallAfterPermission = true
            preferences.edit().putBoolean(KEY_PENDING_INSTALL, true).apply()
            _state.update { it.copy(needsInstallPermission = true) }
        },
        onClearReady = { kind, message, detail, detailKind ->
            clearReadyState(kind, message, detail, detailKind)
        },
        onError = { kind, message, detail, detailKind ->
            setError(kind, message, detail, detailKind)
        },
    )
    private val networkCallbackLock = Any()
    private var networkCallbackRegistered: Boolean = false
    private var released: Boolean = false
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            onNetworkEnvironmentChanged()
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) {
                onNetworkEnvironmentChanged()
            }
        }
    }

    private val _state = MutableStateFlow(UpdateUiState(currentVersionName = BuildConfig.VERSION_NAME))
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    @Volatile
    private var pendingInstallAfterPermission: Boolean = false

    @Volatile
    private var lastForegroundCheckElapsedMs: Long = 0L

    @Volatile
    private var hostResumed: Boolean = false

    /** 用户主动点击重试/立即下载后置位，供 WorkManager 下载回调区分手动更新与后台自动下载。 */
    @Volatile
    private var userInitiatedDownload: Boolean = false

    /** 本次进程内已被后台静默放弃的不兼容版本，避免自动检查重复下载同一安装不兼容更新包；手动检查会解除。 */
    @Volatile
    private var suppressedIncompatibleVersion: String? = null

    /** 用户取消自动下载的目标版本：自动检查与网络恢复对该版本跳过下载，手动检查或主动重新下载解除。 */
    @Volatile
    private var cancelledVersionName: String? = null

    /** 当前下载任务是否要求不计费网络，用于取消后决定回到等待 Wi-Fi 还是空闲。 */
    @Volatile
    private var activeDownloadRequiresUnmetered: Boolean = true

    /** 仅离线模式在 IO 初始化时从 app_settings 读取的进程内缓存；主线程判定不再同步读 SharedPreferences。 */
    @Volatile
    private var cachedOfflineMode: Boolean = false

    /** 用户已在本进程显式同步离线模式后置位，避免迟到的 IO 初始读取覆盖最新选择。 */
    @Volatile
    private var offlineModeTouched: Boolean = false

    /** 「稍后」版本与时间在 IO 初始化时读入缓存，前台提醒到期判定不再同步读 app_update。 */
    @Volatile
    private var cachedDismissedVersion: String? = null

    @Volatile
    private var cachedDismissedAtMs: Long = 0L

    private fun consumeUserInitiatedDownload(): Boolean = userInitiatedDownload.also { userInitiatedDownload = false }

    /** 初始状态加载与网络回调注册在 IO 协程完成；检查与宿主恢复等待其完成后再读取持久化状态。 */
    private val initialization = CompletableDeferred<Unit>()

    init {
        scope.launch { initializeOnIo() }
        scope.launch {
            _state.collect { state ->
                syncNotification(state)
            }
        }
    }

    /** 按当前状态刷新更新通知；权限变化或取消复位后也可主动调用。 */
    private fun refreshNotification() {
        syncNotification(_state.value)
    }

    /** 应用语言切换后刷新更新通知渠道与活跃通知文案（由设置页在重建 Activity 前调用）。 */
    fun refreshLocalization() {
        scope.launch {
            runCatching { notificationController.refreshLocalization() }
                .onFailure { AppLog.w(TAG, "刷新更新通知本地化失败", it) }
            refreshNotification()
        }
    }

    private fun syncNotification(state: UpdateUiState) {
        runCatching { notificationController.sync(resolveUpdateNotification(state)) }
            .onFailure { AppLog.w(TAG, "同步更新通知失败", it) }
    }

    /** 取消后按场景重置下载态并刷新通知，防 WorkManager 取消后残留下载中状态与旧进度通知。 */
    private fun resetDownloadStateAfterCancellation() {
        val current = _state.value
        val reset = resolveCancelledDownloadReset(
            wasDownloading = current.downloading,
            isOffline = false,
            requireUnmetered = activeDownloadRequiresUnmetered,
            onUnmeteredNetwork = isOnUnmeteredNetwork(),
        )
        _state.update {
            it.copy(
                downloading = reset.downloading,
                downloadProgress = reset.downloadProgress,
                waitingForWifi = reset.waitingForWifi,
            )
        }
        refreshNotification()
    }

    private fun initializeOnIo() {
        try {
            if (released) return
            val initial = loadInitialState()
            if (!offlineModeTouched) cachedOfflineMode = initial.offlineMode
            if (cancelledVersionName == null) {
                cancelledVersionName = preferences.getString(KEY_CANCELLED_VERSION, null)
            }
            pendingInstallAfterPermission = preferences.getBoolean(KEY_PENDING_INSTALL, false)
            _state.update { current ->
                current.copy(
                    readyVersionName = initial.readyVersionName,
                    readyApkPath = initial.readyApkPath,
                    promptDismissed = initial.promptDismissed,
                    needsInstallPermission = initial.needsInstallPermission,
                    lastCheckedAtMs = initial.lastCheckedAtMs,
                    skippedVersion = initial.skippedVersion,
                    offlineMode = if (offlineModeTouched) current.offlineMode else initial.offlineMode,
                )
            }
            registerNetworkCallback()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w(TAG, "异步加载更新初始状态失败", error)
        } finally {
            initialization.complete(Unit)
        }
    }

    private fun connectivityManager(): ConnectivityManager? = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private fun registerNetworkCallback() {
        val manager = connectivityManager() ?: return
        synchronized(networkCallbackLock) {
            if (released || networkCallbackRegistered) return
            try {
                manager.registerDefaultNetworkCallback(networkCallback)
                networkCallbackRegistered = true
            } catch (error: Exception) {
                AppLog.w(TAG, "注册网络状态回调失败", error)
            }
        }
    }

    /** 注销网络回调并取消全部协程任务；供应用退出或测试宿主显式释放单例资源。 */
    fun release() {
        cancelCheckJob()
        val manager = connectivityManager()
        val shouldUnregister = synchronized(networkCallbackLock) {
            released = true
            val registered = networkCallbackRegistered
            networkCallbackRegistered = false
            registered
        }
        if (shouldUnregister && manager != null) {
            runCatching { manager.unregisterNetworkCallback(networkCallback) }
                .onFailure { AppLog.w(TAG, "注销网络状态回调失败", it) }
        }
        initialization.complete(Unit)
        scope.cancel()
    }

    /** 网络恢复或切换到不计费网络时立即继续等待中的下载，并在尚无下载时自动检查更新。 */
    private fun onNetworkEnvironmentChanged() {
        if (isOfflineActive()) return
        val state = _state.value
        if (isOnUnmeteredNetwork() &&
            state.waitingForWifi &&
            !state.downloading &&
            state.availableVersionName != null &&
            !shouldSkipDownloadForCancelledVersion(
                latestVersion = state.availableVersionName,
                cancelledVersion = cancelledVersionName,
                manual = false,
            )
        ) {
            activeDownloadRequiresUnmetered = true
            UpdateScheduler.enqueueDownload(appContext, requireUnmetered = true)
            _state.update {
                it.copy(downloading = true, downloadProgress = 0f, waitingForWifi = false)
                    .withoutUpdateError()
            }
            return
        }
        if (!state.downloading && state.readyVersionName == null) {
            checkOnForeground()
        }
    }

    /** 原子替换检查任务：新的 Job 先以 LAZY 创建，换入后取消旧任务再启动；下载由 WorkManager Worker 独立执行。 */
    private fun startCheckJob(manual: Boolean) {
        val job = scope.launch(start = CoroutineStart.LAZY) {
            checkInternal(manual = manual)
        }
        checkJobRef.getAndSet(job)?.cancel()
        job.start()
    }

    private fun cancelCheckJob() {
        checkJobRef.getAndSet(null)?.cancel()
    }

    private fun loadInitialState(): UpdateUiState {
        val currentVersion = BuildConfig.VERSION_NAME
        val storedReadyVersion = preferences.getString(KEY_READY_VERSION, null)
        val storedReadyPath = preferences.getString(KEY_READY_PATH, null)
        val storedDismissedVersion = preferences.getString(KEY_DISMISSED_VERSION, null)
        val storedDismissedAtMs = preferences.getLong(KEY_DISMISSED_AT, 0L)
        val storedSkippedVersion = preferences.getString(KEY_SKIPPED_VERSION, null)
        val storedReadyFile = storedReadyPath?.let(::File)
        val validReady = storedReadyVersion != null &&
            storedReadyFile != null &&
            UpdateVerification.isPathInsideUpdatesDir(updatesDirectory, storedReadyFile) &&
            storedReadyFile.exists() &&
            AppVersion.isNewer(storedReadyVersion, currentVersion)
        if (!validReady &&
            (
                storedReadyVersion != null ||
                    storedReadyPath != null ||
                    storedDismissedVersion != null ||
                    storedSkippedVersion != null
                )
        ) {
            if (storedReadyFile != null &&
                UpdateVerification.isPathInsideUpdatesDir(updatesDirectory, storedReadyFile)
            ) {
                try {
                    storedReadyFile.delete()
                } catch (error: Exception) {
                    AppLog.w(
                        TAG,
                        "删除失效更新包失败 file=${storedReadyFile.name} version=$storedReadyVersion",
                        error,
                    )
                }
            }
            preferences.edit()
                .remove(KEY_READY_VERSION)
                .remove(KEY_READY_PATH)
                .remove(KEY_PENDING_INSTALL)
                .remove(KEY_DISMISSED_VERSION)
                .remove(KEY_DISMISSED_AT)
                .remove(KEY_SKIPPED_VERSION)
                .apply()
            pendingInstallAfterPermission = false
        } else if (validReady) {
            if (storedDismissedVersion != null && storedDismissedVersion != storedReadyVersion) {
                preferences.edit()
                    .remove(KEY_DISMISSED_VERSION)
                    .remove(KEY_DISMISSED_AT)
                    .apply()
            }
            if (storedSkippedVersion != null && storedSkippedVersion != storedReadyVersion) {
                preferences.edit().remove(KEY_SKIPPED_VERSION).apply()
            }
        }
        val dismissedStillActive = storedDismissedVersion == storedReadyVersion &&
            shouldKeepPromptDismissed(
                dismissedAtMs = storedDismissedAtMs.takeIf { it > 0L },
                nowMs = System.currentTimeMillis(),
            )
        if (validReady && storedDismissedVersion == storedReadyVersion && !dismissedStillActive) {
            preferences.edit()
                .remove(KEY_DISMISSED_VERSION)
                .remove(KEY_DISMISSED_AT)
                .apply()
        }
        val promptDismissed = validReady && dismissedStillActive
        cachedDismissedVersion = if (promptDismissed) storedDismissedVersion else null
        cachedDismissedAtMs = if (promptDismissed) storedDismissedAtMs else 0L
        return UpdateUiState(
            currentVersionName = currentVersion,
            readyVersionName = if (validReady) storedReadyVersion else null,
            readyApkPath = if (validReady) storedReadyPath else null,
            promptDismissed = promptDismissed,
            needsInstallPermission = !installCoordinator.canRequestInstall(),
            lastCheckedAtMs = preferences.getLong(KEY_LAST_CHECKED_AT, 0L).takeIf { it > 0L },
            skippedVersion = if (validReady && storedSkippedVersion == storedReadyVersion) {
                storedSkippedVersion
            } else {
                null
            },
            offlineMode = readOfflineModePreference(),
        )
    }

    /** 仅离线模式是否开启：返回 IO 初始化时从 app_settings 的 offline_mode 键读取的进程内缓存，不阻塞调用线程。 */
    fun isOfflineModeEnabled(): Boolean = cachedOfflineMode

    /** 设置页切换仅离线模式时立即同步状态；开启时取消进行中的检查与后台下载任务。相同状态早返回避免重置前台检查节流。 */
    fun setOfflineMode(enabled: Boolean) {
        offlineModeTouched = true
        cachedOfflineMode = enabled
        if (!shouldApplyOfflineMode(_state.value.offlineMode, enabled, enabled)) return
        if (enabled) {
            cancelCheckJob()
            UpdateScheduler.cancelDownload(appContext)
            applyOfflineState()
        } else {
            lastForegroundCheckElapsedMs = 0L
            _state.update { it.copy(offlineMode = false) }
            checkOnForeground()
        }
    }

    private fun readOfflineModePreference(): Boolean = runCatching {
        settingsPreferences.getBoolean(SettingsCodec.KEY_OFFLINE_MODE, false)
    }.getOrDefault(false)

    private fun isOfflineActive(): Boolean = _state.value.offlineMode || isOfflineModeEnabled()

    private fun setError(
        kind: UpdateErrorKind,
        message: String,
        detail: String? = null,
        detailKind: UpdateErrorKind? = null,
    ) {
        _state.update { it.withUpdateError(kind, message, detail, detailKind) }
    }

    /** 用户离开更新界面或关闭提示条时清除瞬时网络/下载失败与不兼容提示，保留安装权限引导类错误。 */
    fun clearTransientError() {
        val state = _state.value
        if (!state.hasError) return
        if (!shouldAutoClearUpdateError(state.errorKind)) return
        _state.update { it.withoutUpdateError() }
    }

    private fun applyOfflineState() {
        userInitiatedDownload = false
        activeDownloadRequiresUnmetered = false
        _state.update {
            it.copy(
                offlineMode = true,
                checking = false,
                availableVersionName = null,
                downloading = false,
                downloadProgress = null,
                waitingForWifi = false,
            ).withoutUpdateError()
        }
    }

    fun checkOnForeground() {
        refreshDismissedReminderIfDue()
        if (isOfflineActive()) {
            applyOfflineState()
            return
        }
        // 下载由 Worker 独立执行；检查不替换或取消正在进行的下载任务。
        if (_state.value.downloading) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastForegroundCheckElapsedMs < FOREGROUND_CHECK_THROTTLE_MS) return
        lastForegroundCheckElapsedMs = now
        startCheckJob(manual = false)
    }

    fun manualCheck() {
        refreshDismissedReminderIfDue()
        if (isOfflineActive()) {
            applyOfflineState()
            return
        }
        if (_state.value.downloading) return
        lastForegroundCheckElapsedMs = SystemClock.elapsedRealtime()
        startCheckJob(manual = true)
    }

    suspend fun backgroundCheck(): BackgroundCheckOutcome {
        if (isOfflineActive()) {
            applyOfflineState()
            return BackgroundCheckOutcome.SUCCESS
        }
        return checkInternal(manual = false)
    }

    /** 非 Wi-Fi 下等待自动下载时，用户主动选择使用当前网络（移动数据）立即下载。 */
    fun downloadOnCurrentNetwork() {
        if (isOfflineActive()) {
            applyOfflineState()
            return
        }
        val state = _state.value
        if (state.downloading || state.readyVersionName != null) return
        if (state.availableVersionName == null) {
            manualCheck()
            return
        }
        updateCancelledVersion(null)
        if (!hasNetworkConnection()) {
            reportNetworkUnavailableForRetry()
            return
        }
        userInitiatedDownload = true
        activeDownloadRequiresUnmetered = false
        UpdateScheduler.enqueueDownload(appContext, requireUnmetered = false)
        _state.update {
            it.copy(downloading = true, downloadProgress = 0f, waitingForWifi = false).withoutUpdateError()
        }
    }

    /**
     * 下载失败后重试：默认要求不计费网络（requireUnmetered = true），当前为计费网络时排队等待 Wi-Fi 并进入等待态；
     * 调用方在移动数据场景须经确认后传入 requireUnmetered = false 才使用当前网络立即下载。
     */
    fun retryDownload(requireUnmetered: Boolean = true) {
        if (isOfflineActive()) {
            applyOfflineState()
            return
        }
        val state = _state.value
        if (state.downloading) return
        if (state.availableVersionName == null) {
            manualCheck()
            return
        }
        updateCancelledVersion(null)
        if (!hasNetworkConnection()) {
            reportNetworkUnavailableForRetry()
            return
        }
        val waitForWifi = shouldWaitForWifiOnRetry(
            requireUnmetered = requireUnmetered,
            onUnmeteredNetwork = isOnUnmeteredNetwork(),
        )
        userInitiatedDownload = true
        activeDownloadRequiresUnmetered = requireUnmetered
        UpdateScheduler.enqueueDownload(appContext, requireUnmetered = requireUnmetered)
        _state.update {
            if (waitForWifi) {
                it.copy(
                    downloading = false,
                    downloadProgress = null,
                    waitingForWifi = true,
                ).withoutUpdateError()
            } else {
                it.copy(
                    downloading = true,
                    downloadProgress = 0f,
                    waitingForWifi = false,
                ).withoutUpdateError()
            }
        }
    }

    suspend fun backgroundDownload(requireUnmetered: Boolean = true): BackgroundCheckOutcome {
        initialization.await()
        if (isOfflineActive()) {
            userInitiatedDownload = false
            applyOfflineState()
            return BackgroundCheckOutcome.SUCCESS
        }
        activeDownloadRequiresUnmetered = requireUnmetered
        val manual = consumeUserInitiatedDownload()
        return mutex.withLock {
            backgroundDownloadLocked(manual = manual)
        }
    }

    /** 取消等待 Wi-Fi 或进行中的自动下载：取消排队任务、记录被取消版本并回到仅有可用新版本的状态，不记住忽略。 */
    fun cancelWaitingDownload() {
        cancelWaitingDownload(versionName = null)
    }

    /**
     * 取消自动下载并持久化被取消版本；versionName 供冷进程通知取消传入目标版本，
     * 不依赖异步初始化完成后的状态流，进程重启后自动检查与网络恢复仍跳过该版本。
     */
    internal fun cancelWaitingDownload(versionName: String?): Job? {
        val state = _state.value
        val activeDownload = state.waitingForWifi || state.downloading
        if (!activeDownload && versionName == null) return null
        val targetVersion = state.availableVersionName
            ?: state.readyVersionName
            ?: versionName
            ?: cancelledVersionName
        val persistJob = if (targetVersion != null) updateCancelledVersion(targetVersion) else null
        userInitiatedDownload = false
        activeDownloadRequiresUnmetered = false
        cancelCheckJob()
        UpdateScheduler.cancelDownload(appContext)
        _state.update {
            it.copy(downloading = false, downloadProgress = null, waitingForWifi = false)
        }
        return persistJob
    }

    /**
     * 通知接收器在 IO 协程调用：等待初始化完成后再取消，冷进程也不依赖未加载的状态流；
     * 等待取消版本 commit 写盘任务完成后再返回，确保接收器 finish 前记录已落盘。
     */
    internal suspend fun cancelWaitingDownloadFromNotification(versionName: String?) {
        initialization.await()
        cancelWaitingDownload(versionName)?.join()
    }

    /**
     * 更新被取消版本缓存并投递 IO 写盘任务：null 清除 app_update 中的取消记录。
     * 写盘使用 commit 保证任务完成时记录已落盘，通知接收器可 join 等待后再 finish。
     */
    private fun updateCancelledVersion(version: String?): Job? {
        if (cancelledVersionName == version) return null
        cancelledVersionName = version
        return scope.launch {
            runCatching {
                val editor = preferences.edit()
                if (version == null) {
                    editor.remove(KEY_CANCELLED_VERSION)
                } else {
                    editor.putString(KEY_CANCELLED_VERSION, version)
                }
                if (!editor.commit()) {
                    AppLog.w(TAG, "保存取消下载版本失败 version=$version commit=false")
                }
            }.onFailure { AppLog.w(TAG, "保存取消下载版本失败 version=$version", it) }
        }
    }

    /** 用户关闭失败通知：仅清理通知，不改变更新错误状态，同一失败状态不立即重复弹出。 */
    internal fun dismissDownloadFailureNotification() {
        notificationController.dismiss()
    }

    private suspend fun checkInternal(manual: Boolean): BackgroundCheckOutcome {
        initialization.await()
        return mutex.withLock { checkInternalLocked(manual) }
    }

    private sealed interface ReleaseProbe {
        /** 已完成探测：无新版本、已被忽略、已就绪、已抑制或离线，无需下载或入队。 */
        data object Settled : ReleaseProbe

        /** 发现可下载/可入队的新版本，附带最新忽略版本判定。 */
        data class Downloadable(
            val latest: ReleaseInfo,
            val skippedForLatest: String?,
        ) : ReleaseProbe
    }

    /** 检查与 Worker 下载共用的 Release 探测：更新 lastChecked/可用版本/就绪状态，不发起下载或入队。 */
    private suspend fun probeLatestLocked(manual: Boolean): ReleaseProbe {
        if (isOfflineActive()) {
            applyOfflineState()
            return ReleaseProbe.Settled
        }
        if (_state.value.offlineMode) {
            _state.update { it.copy(offlineMode = false) }
        }
        if (manual) {
            suppressedIncompatibleVersion = null
            updateCancelledVersion(null)
            _state.update { it.copy(checking = true).withoutUpdateError() }
        }
        val latest = releaseSource.fetchLatest()
        if (isOfflineActive()) {
            applyOfflineState()
            return ReleaseProbe.Settled
        }
        val checkedAt = System.currentTimeMillis()
        preferences.edit().putLong(KEY_LAST_CHECKED_AT, checkedAt).apply()
        if (latest == null || !AppVersion.isNewer(latest.versionName, BuildConfig.VERSION_NAME)) {
            updateCancelledVersion(null)
            clearStaleReadyLocked()
            preferences.edit().remove(KEY_SKIPPED_VERSION).apply()
            _state.update {
                it.copy(
                    checking = false,
                    availableVersionName = null,
                    downloading = false,
                    downloadProgress = null,
                    waitingForWifi = false,
                    skippedVersion = null,
                    lastCheckedAtMs = checkedAt,
                ).withoutUpdateError()
            }
            return ReleaseProbe.Settled
        }
        if (cancelledVersionName != null && cancelledVersionName != latest.versionName) {
            updateCancelledVersion(null)
        }
        if (!manual && latest.versionName == suppressedIncompatibleVersion) {
            _state.update {
                it.copy(
                    checking = false,
                    availableVersionName = null,
                    downloading = false,
                    downloadProgress = null,
                    waitingForWifi = false,
                    lastCheckedAtMs = checkedAt,
                ).withoutUpdateError()
            }
            return ReleaseProbe.Settled
        }
        val readyPath = _state.value.readyApkPath ?: preferences.getString(KEY_READY_PATH, null)
        val readyVersion = _state.value.readyVersionName ?: preferences.getString(KEY_READY_VERSION, null)
        val storedSkippedVersion = _state.value.skippedVersion
            ?: preferences.getString(KEY_SKIPPED_VERSION, null)
        val skippedForLatest = resolveSkippedVersionForCheck(
            storedSkippedVersion = storedSkippedVersion,
            latestVersion = latest.versionName,
            manual = manual,
        )
        if (storedSkippedVersion != null && skippedForLatest == null) {
            preferences.edit().remove(KEY_SKIPPED_VERSION).apply()
            if (_state.value.skippedVersion != null) {
                _state.update { it.copy(skippedVersion = null) }
            }
        }
        if (readyVersion == latest.versionName &&
            readyPath != null &&
            UpdateVerification.isPathInsideUpdatesDir(updatesDirectory, File(readyPath)) &&
            File(readyPath).exists()
        ) {
            _state.update {
                it.copy(
                    checking = false,
                    availableVersionName = latest.versionName,
                    downloading = false,
                    downloadProgress = null,
                    waitingForWifi = false,
                    readyVersionName = latest.versionName,
                    readyApkPath = readyPath,
                    skippedVersion = skippedForLatest,
                    lastCheckedAtMs = checkedAt,
                ).withoutUpdateError()
            }
            return ReleaseProbe.Settled
        }
        _state.update {
            it.copy(
                checking = false,
                availableVersionName = latest.versionName,
                skippedVersion = skippedForLatest,
                lastCheckedAtMs = checkedAt,
            ).withoutUpdateError()
        }
        return ReleaseProbe.Downloadable(latest = latest, skippedForLatest = skippedForLatest)
    }

    /** 前台/后台检查只探测最新版本并统一经 UpdateScheduler.enqueueDownload 入队 Worker，不内联下载。 */
    private suspend fun checkInternalLocked(manual: Boolean): BackgroundCheckOutcome {
        if (isOfflineActive()) {
            applyOfflineState()
            return BackgroundCheckOutcome.SUCCESS
        }
        if (_state.value.downloading) {
            return BackgroundCheckOutcome.SUCCESS
        }
        try {
            val probe = probeLatestLocked(manual)
            if (probe !is ReleaseProbe.Downloadable) {
                return BackgroundCheckOutcome.SUCCESS
            }
            if (probe.skippedForLatest != null) {
                return BackgroundCheckOutcome.SUCCESS
            }
            val latest = probe.latest
            if (shouldSkipDownloadForCancelledVersion(
                    latestVersion = latest.versionName,
                    cancelledVersion = cancelledVersionName,
                    manual = manual,
                )
            ) {
                _state.update {
                    it.copy(
                        checking = false,
                        downloading = false,
                        downloadProgress = null,
                        waitingForWifi = false,
                    )
                }
                return BackgroundCheckOutcome.SUCCESS
            }
            val currentState = _state.value
            if ((currentState.downloading || currentState.waitingForWifi) &&
                currentState.availableVersionName == latest.versionName
            ) {
                _state.update { it.copy(checking = false) }
                return BackgroundCheckOutcome.SUCCESS
            }
            if (isOfflineActive()) {
                applyOfflineState()
                return BackgroundCheckOutcome.SUCCESS
            }
            val onUnmetered = isOnUnmeteredNetwork()
            if (manual) userInitiatedDownload = true
            activeDownloadRequiresUnmetered = true
            _state.update {
                it.copy(
                    checking = false,
                    downloading = onUnmetered,
                    downloadProgress = if (onUnmetered) 0f else null,
                    waitingForWifi = !onUnmetered,
                )
            }
            UpdateScheduler.enqueueDownload(appContext, requireUnmetered = true)
            return BackgroundCheckOutcome.SUCCESS
        } catch (error: CancellationException) {
            if (isOfflineActive()) {
                applyOfflineState()
                return BackgroundCheckOutcome.SUCCESS
            }
            _state.update { if (it.checking) it.copy(checking = false) else it }
            throw error
        } catch (error: Exception) {
            AppLog.w(TAG, "检查更新失败 manual=$manual", error)
            val failure = UpdateErrorPolicy.classifyCheckFailure(error)
            _state.update {
                it.copy(
                    checking = false,
                    downloading = false,
                    downloadProgress = null,
                ).withUpdateError(
                    failure.kind,
                    failure.message,
                    failure.detail,
                    failure.detailKind,
                )
            }
            return if (failure.retryable) {
                BackgroundCheckOutcome.RETRY
            } else {
                BackgroundCheckOutcome.FAILURE
            }
        }
    }

    /**
     * 仅在 UpdateDownloadWorker 协程内执行真实下载：共用探测最新 Release 并校验预置与忽略状态，
     * 再调用 UpdateDownloader 下载、保存就绪包并更新状态流与通知。
     */
    private suspend fun backgroundDownloadLocked(manual: Boolean): BackgroundCheckOutcome {
        try {
            val probe = probeLatestLocked(manual)
            if (probe !is ReleaseProbe.Downloadable) {
                _state.update {
                    it.copy(downloading = false, downloadProgress = null, waitingForWifi = false)
                }
                return BackgroundCheckOutcome.SUCCESS
            }
            val latest = probe.latest
            val skippedForLatest = probe.skippedForLatest
            if (shouldSkipDownloadForCancelledVersion(
                    latestVersion = latest.versionName,
                    cancelledVersion = cancelledVersionName,
                    manual = manual,
                )
            ) {
                _state.update {
                    it.copy(
                        checking = false,
                        downloading = false,
                        downloadProgress = null,
                        waitingForWifi = false,
                    )
                }
                return BackgroundCheckOutcome.SUCCESS
            }
            if (isOfflineActive()) {
                applyOfflineState()
                return BackgroundCheckOutcome.SUCCESS
            }
            _state.update {
                it.copy(
                    checking = false,
                    downloading = true,
                    downloadProgress = 0f,
                    waitingForWifi = false,
                ).withoutUpdateError()
            }
            try {
                val apkFile = downloader.download(latest) { downloadedBytes, totalBytes ->
                    if (isOfflineActive()) throw CancellationException("仅离线模式已开启")
                    val progress = if (totalBytes > 0L) {
                        (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else {
                        null
                    }
                    _state.update { current ->
                        if (current.downloading) current.copy(downloadProgress = progress) else current
                    }
                }
                val skippedOnComplete = (_state.value.skippedVersion ?: skippedForLatest)
                    ?.takeIf { it == latest.versionName }
                val preferencesEditor = preferences.edit()
                    .putString(KEY_READY_VERSION, latest.versionName)
                    .putString(KEY_READY_PATH, apkFile.absolutePath)
                    .remove(KEY_PENDING_INSTALL)
                    .remove(KEY_DISMISSED_VERSION)
                    .remove(KEY_DISMISSED_AT)
                if (skippedOnComplete == null) preferencesEditor.remove(KEY_SKIPPED_VERSION)
                preferencesEditor.apply()
                cachedDismissedVersion = null
                cachedDismissedAtMs = 0L
                updateCancelledVersion(null)
                pendingInstallAfterPermission = false
                _state.update {
                    it.copy(
                        checking = false,
                        downloading = false,
                        downloadProgress = null,
                        waitingForWifi = false,
                        readyVersionName = latest.versionName,
                        readyApkPath = apkFile.absolutePath,
                        promptDismissed = false,
                        skippedVersion = skippedOnComplete,
                        needsInstallPermission = !installCoordinator.canRequestInstall(),
                    ).withoutUpdateError()
                }
                return BackgroundCheckOutcome.SUCCESS
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                AppLog.w(TAG, "后台下载处理失败", error)
                return handleDownloadError(latest = latest, manual = manual, error = error)
            }
        } catch (error: CancellationException) {
            if (isOfflineActive()) {
                applyOfflineState()
                return BackgroundCheckOutcome.SUCCESS
            }
            resetDownloadStateAfterCancellation()
            throw error
        } catch (error: Exception) {
            AppLog.w(TAG, "后台下载更新失败 manual=$manual", error)
            val failure = UpdateErrorPolicy.classifyCheckFailure(error)
            _state.update {
                it.copy(
                    checking = false,
                    downloading = false,
                    downloadProgress = null,
                    waitingForWifi = false,
                ).withUpdateError(
                    failure.kind,
                    failure.message,
                    failure.detail,
                    failure.detailKind,
                )
            }
            return if (failure.retryable) {
                BackgroundCheckOutcome.RETRY
            } else {
                BackgroundCheckOutcome.FAILURE
            }
        }
    }

    /** 下载异常归类：后台自动下载遇安装不兼容错误静默清理，用户主动下载展示中性提示；超时返回可重试。 */
    private fun handleDownloadError(
        latest: ReleaseInfo,
        manual: Boolean,
        error: Exception,
    ): BackgroundCheckOutcome {
        AppLog.e(TAG, "下载更新失败 version=${latest.versionName} manual=$manual", error)
        val downloadError = error as? UpdateDownloadException
        val downloadKind = downloadError?.kind
        if (shouldSilentlyClearDownloadError(downloadKind, manual)) {
            AppLog.w(
                TAG,
                "更新包与当前设备不兼容，已静默清理下载状态 version=${latest.versionName} kind=$downloadKind",
            )
            suppressedIncompatibleVersion = latest.versionName
            _state.update { it.withoutSilentDownloadFailure() }
            return BackgroundCheckOutcome.SUCCESS
        }
        val isTimeout = downloadKind == UpdateErrorKind.DOWNLOAD_TIMEOUT ||
            error is java.net.SocketTimeoutException ||
            error.message?.contains("timeout", ignoreCase = true) == true
        if (isTimeout) {
            _state.update {
                it.copy(
                    checking = false,
                    downloading = false,
                    downloadProgress = null,
                    waitingForWifi = false,
                ).withUpdateError(
                    kind = UpdateErrorKind.DOWNLOAD_TIMEOUT,
                    message = "下载更新超时，请检查网络后重试",
                    detail = null,
                )
            }
            return BackgroundCheckOutcome.RETRY
        }
        if (isInstallIncompatibleErrorKind(downloadKind)) {
            _state.update {
                it.copy(
                    checking = false,
                    downloading = false,
                    downloadProgress = null,
                    waitingForWifi = false,
                ).withUpdateError(
                    kind = downloadKind ?: UpdateErrorKind.DOWNLOAD_FAILED,
                    message = "更新包无法在当前设备安装，请前往 GitHub 发布页下载",
                    detail = null,
                    detailKind = null,
                )
            }
            return BackgroundCheckOutcome.SUCCESS
        }
        val detailKind = downloadKind ?: UpdateErrorKind.RETRY_LATER
        val retryable = shouldRetryBackgroundDownload(error)
        _state.update {
            it.copy(
                checking = false,
                downloading = false,
                downloadProgress = null,
                waitingForWifi = false,
            ).withUpdateError(
                kind = UpdateErrorKind.DOWNLOAD_FAILED,
                message = "下载更新失败，请检查网络后重试",
                detail = if (downloadError != null) downloadError.detail else error.message,
                detailKind = detailKind,
            )
        }
        return if (retryable) {
            BackgroundCheckOutcome.RETRY
        } else {
            BackgroundCheckOutcome.FAILURE
        }
    }

    private fun clearStaleReadyLocked() {
        val readyVersion = _state.value.readyVersionName
        if (readyVersion == null || !AppVersion.isNewer(readyVersion, BuildConfig.VERSION_NAME)) {
            val stalePath = _state.value.readyApkPath ?: preferences.getString(KEY_READY_PATH, null)
            if (stalePath != null) {
                val staleFile = File(stalePath)
                if (UpdateVerification.isPathInsideUpdatesDir(updatesDirectory, staleFile)) {
                    try {
                        staleFile.delete()
                    } catch (error: Exception) {
                        AppLog.w(TAG, "删除过期更新包失败 file=${staleFile.name}", error)
                    }
                }
            }
            preferences.edit()
                .remove(KEY_READY_VERSION)
                .remove(KEY_READY_PATH)
                .remove(KEY_PENDING_INSTALL)
                .remove(KEY_DISMISSED_VERSION)
                .remove(KEY_DISMISSED_AT)
                .remove(KEY_SKIPPED_VERSION)
                .apply()
            cachedDismissedVersion = null
            cachedDismissedAtMs = 0L
            pendingInstallAfterPermission = false
            if (_state.value.readyVersionName != null ||
                _state.value.readyApkPath != null ||
                _state.value.promptDismissed ||
                _state.value.skippedVersion != null
            ) {
                _state.update {
                    it.copy(
                        readyVersionName = null,
                        readyApkPath = null,
                        promptDismissed = false,
                        skippedVersion = null,
                        needsInstallPermission = !installCoordinator.canRequestInstall(),
                    )
                }
            }
        }
    }

    fun dismissPrompt() {
        val readyVersion = _state.value.readyVersionName
        if (readyVersion != null) {
            val dismissedAtMs = System.currentTimeMillis()
            cachedDismissedVersion = readyVersion
            cachedDismissedAtMs = dismissedAtMs
            scope.launch {
                runCatching {
                    preferences.edit()
                        .putString(KEY_DISMISSED_VERSION, readyVersion)
                        .putLong(KEY_DISMISSED_AT, dismissedAtMs)
                        .apply()
                }.onFailure { AppLog.w(TAG, "保存稍后提醒失败", it) }
            }
        }
        _state.update { it.copy(promptDismissed = true) }
    }

    /** 稍后提醒到期或已切换为其他就绪版本时重新放行弹窗；使用 IO 初始化缓存判定，不在调用线程读偏好。 */
    private fun refreshDismissedReminderIfDue() {
        val state = _state.value
        val readyVersion = state.readyVersionName ?: return
        if (!state.promptDismissed) return
        val storedVersion = cachedDismissedVersion
        val stillDismissed = storedVersion == readyVersion &&
            shouldKeepPromptDismissed(
                dismissedAtMs = cachedDismissedAtMs.takeIf { it > 0L },
                nowMs = System.currentTimeMillis(),
            )
        if (!stillDismissed) {
            cachedDismissedVersion = null
            cachedDismissedAtMs = 0L
            _state.update { it.copy(promptDismissed = false) }
            scope.launch {
                runCatching {
                    preferences.edit()
                        .remove(KEY_DISMISSED_VERSION)
                        .remove(KEY_DISMISSED_AT)
                        .apply()
                }.onFailure { AppLog.w(TAG, "清理过期稍后提醒失败", it) }
            }
        }
    }

    fun skipCurrentVersion() {
        val version = _state.value.readyVersionName ?: _state.value.availableVersionName ?: return
        _state.update { it.copy(skippedVersion = version) }
        scope.launch {
            runCatching {
                preferences.edit().putString(KEY_SKIPPED_VERSION, version).apply()
            }.onFailure { AppLog.w(TAG, "保存忽略版本失败", it) }
        }
    }

    fun setPlaybackScreenActive(active: Boolean) {
        if (_state.value.promptSuspended != active) {
            _state.update { it.copy(promptSuspended = active) }
        }
    }

    /** 用户主动触发安装：等待异步初始化加载就绪状态后，委托 UpdateInstallCoordinator 在 IO 线程校验并拉起或引导安装权限。 */
    fun startInstall() {
        scope.launch {
            initialization.await()
            installCoordinator.startInstall(_state.value.readyApkPath)
        }
    }

    /** 宿主回到前台时在 IO 线程检查安装权限，仅对用户主动安装请求执行授权续装，不自动拉起安装器。 */
    fun onHostResumed() {
        hostResumed = true
        scope.launch { handleHostResumed() }
    }

    private suspend fun handleHostResumed() {
        initialization.await()
        if (!hostResumed) return
        val canInstall = installCoordinator.canRequestInstall()
        if (_state.value.needsInstallPermission != !canInstall) {
            _state.update { it.copy(needsInstallPermission = !canInstall) }
        }
        if (pendingInstallAfterPermission && canInstall) {
            pendingInstallAfterPermission = false
            preferences.edit().putBoolean(KEY_PENDING_INSTALL, false).apply()
            if (!hostResumed) return
            if (installCoordinator.continuePendingInstall(_state.value.readyApkPath)) return
        }
        refreshNotification()
        checkOnForeground()
    }

    fun onHostPaused() {
        hostResumed = false
        clearTransientError()
    }

    private fun clearReadyState(
        kind: UpdateErrorKind,
        message: String,
        detail: String? = null,
        detailKind: UpdateErrorKind? = null,
    ) {
        val apkPath = _state.value.readyApkPath ?: preferences.getString(KEY_READY_PATH, null)
        if (apkPath != null) {
            val apkFile = File(apkPath)
            if (UpdateVerification.isPathInsideUpdatesDir(updatesDirectory, apkFile)) {
                try {
                    apkFile.delete()
                } catch (error: Exception) {
                    AppLog.w(TAG, "删除不可用更新包失败 file=${apkFile.name}", error)
                }
            }
        }
        preferences.edit()
            .remove(KEY_READY_VERSION)
            .remove(KEY_READY_PATH)
            .remove(KEY_PENDING_INSTALL)
            .remove(KEY_DISMISSED_VERSION)
            .remove(KEY_DISMISSED_AT)
            .remove(KEY_SKIPPED_VERSION)
            .apply()
        cachedDismissedVersion = null
        cachedDismissedAtMs = 0L
        pendingInstallAfterPermission = false
        _state.update {
            it.copy(
                readyVersionName = null,
                readyApkPath = null,
                downloading = false,
                downloadProgress = null,
                waitingForWifi = false,
                promptDismissed = false,
                skippedVersion = null,
            ).withUpdateError(kind, message, detail, detailKind)
        }
    }

    /** 当前默认网络是否具备互联网连接；无活动网络或缺少互联网能力时视为断网。 */
    fun hasNetworkConnection(): Boolean {
        val connectivityManager = connectivityManager() ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** 当前默认网络是否具备互联网且为不计费网络（Wi-Fi 等），供界面决定重试前是否需移动网络确认。 */
    fun isOnUnmeteredNetwork(): Boolean {
        val connectivityManager = connectivityManager() ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    /** 断网重试时直接写入网络不可用错误并清除下载态，避免停在 0% 无提示。 */
    private fun reportNetworkUnavailableForRetry() {
        _state.update {
            it.copy(downloading = false, downloadProgress = null, waitingForWifi = false)
                .withUpdateError(
                    UpdateErrorKind.NETWORK_UNAVAILABLE,
                    "网络不可用，请检查网络后重试",
                    null,
                    null,
                )
        }
    }

    companion object {
        private const val TAG = "UpdateManager"
        private const val PREFERENCES_NAME = "app_update"
        private const val KEY_READY_VERSION = "ready_version"
        private const val KEY_READY_PATH = "ready_apk_path"
        private const val KEY_LAST_CHECKED_AT = "last_checked_at"
        private const val KEY_PENDING_INSTALL = "pending_install"
        private const val KEY_DISMISSED_VERSION = "dismissed_version"
        private const val KEY_DISMISSED_AT = "dismissed_at"
        private const val KEY_SKIPPED_VERSION = "skipped_version"
        private const val KEY_CANCELLED_VERSION = "cancelled_version"
        private const val FOREGROUND_CHECK_THROTTLE_MS = 60_000L

        @Volatile
        private var instance: UpdateManager? = null

        fun getInstance(context: Context): UpdateManager = instance ?: synchronized(this) {
            instance ?: UpdateManager(context.applicationContext).also { instance = it }
        }

        /** 释放并清空进程内单例；供 Application.onTerminate 与测试宿主收口资源。 */
        fun releaseInstance() {
            synchronized(this) {
                instance?.release()
                instance = null
            }
        }
    }
}
