/*
[INPUT]: 依赖 android.content.Context/Intent/Uri/Settings、ConnectivityManager/NetworkCapabilities、PackageManager、FileProvider、SystemClock、BuildConfig、androidx.core.content.FileProvider、domain.AppVersion/SettingsCodec、util.AppLog、同包 GitHubReleaseSource/UpdateDownloader/UpdateVerification/UpdateScheduler、kotlinx.coroutines（CoroutineScope/Dispatchers/SupervisorJob/Mutex/StateFlow/MutableStateFlow/Job/CancellationException）
[OUTPUT]: 导出 UpdateManager 单例（state 状态流、isOfflineModeEnabled、setOfflineMode、checkOnForeground、manualCheck、backgroundCheck、backgroundDownload、downloadOnCurrentNetwork、retryDownload、dismissPrompt、skipCurrentVersion、setPlaybackScreenActive、startInstall、onHostResumed）
[POS]: update 包的核心协调者。前台按节流通过 releases/latest 重定向检查 GitHub Release，Wi-Fi/不计费网络立即静默下载并订阅下载进度写入状态流，非 Wi-Fi 时交给 WorkManager 等待 Wi-Fi 下载；下载完成后写入预置并通知 UI 弹窗，支持持久化「稍后」版本与「忽略此版本」（新版本出现时自动清除；手动检查强制清除忽略并继续下载，后台与前台自动检查继续尊重忽略），并支持播放页期间暂缓弹窗；安装前校验 APK 路径位于 filesDir/updates 并用 FileProvider 拉起安装器，首次安装引导用户授予「安装未知应用」权限并在授权返回后自动续装；仅离线模式开启时直接读取 app_settings 的 offline_mode 键，所有检查与下载入口不发起网络并取消未完成下载任务；所有用户错误经 withUpdateError 同时写入结构化 errorKind/errorDetail/errorDetailKind 与兼容 errorMessage，清除错误时经 withoutUpdateError 同步清空；检查、下载、删包与启动安装器失败均记录 AppLog。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import com.liyifan.oneframe.BuildConfig
import com.liyifan.oneframe.domain.AppVersion
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.util.AppLog
import java.io.File
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class UpdateManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val settingsPreferences = appContext.getSharedPreferences(
        SettingsCodec.PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var checkJob: Job? = null
    private val mutex = Mutex()
    private val releaseSource = GitHubReleaseSource()
    private val downloader = UpdateDownloader(appContext)
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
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

    init {
        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (error: Exception) {
            AppLog.w(TAG, "注册网络状态回调失败", error)
        }
    }

    /** 网络恢复或切换到不计费网络时立即继续等待中的下载，并在尚无下载时自动检查更新。 */
    private fun onNetworkEnvironmentChanged() {
        if (isOfflineActive()) return
        val state = _state.value
        if (isOnUnmeteredNetwork() &&
            state.waitingForWifi &&
            !state.downloading &&
            state.availableVersionName != null
        ) {
            UpdateScheduler.cancelDownload(appContext)
            _state.update {
                it.copy(downloading = true, downloadProgress = 0f, waitingForWifi = false)
                    .withoutUpdateError()
            }
            checkJob?.cancel()
            checkJob = scope.launch { checkInternal(manual = false, forceDownload = true) }
            return
        }
        if (!state.downloading && state.readyVersionName == null) {
            checkOnForeground()
        }
    }

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    @Volatile
    private var pendingInstallAfterPermission: Boolean =
        preferences.getBoolean(KEY_PENDING_INSTALL, false)

    @Volatile
    private var lastForegroundCheckElapsedMs: Long = 0L

    @Volatile
    private var hostResumed: Boolean = false

    @Volatile
    private var autoInstallAttemptedVersion: String? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun updatesDirectory(): File = File(appContext.filesDir, UpdateDownloader.UPDATES_DIRECTORY)

    private fun loadInitialState(): UpdateUiState {
        val currentVersion = BuildConfig.VERSION_NAME
        val storedReadyVersion = preferences.getString(KEY_READY_VERSION, null)
        val storedReadyPath = preferences.getString(KEY_READY_PATH, null)
        val storedDismissedVersion = preferences.getString(KEY_DISMISSED_VERSION, null)
        val storedSkippedVersion = preferences.getString(KEY_SKIPPED_VERSION, null)
        val storedReadyFile = storedReadyPath?.let(::File)
        val validReady = storedReadyVersion != null &&
            storedReadyFile != null &&
            UpdateVerification.isPathInsideUpdatesDir(updatesDirectory(), storedReadyFile) &&
            storedReadyFile.exists() &&
            AppVersion.isNewer(storedReadyVersion, currentVersion)
        if (!validReady && (storedReadyVersion != null || storedReadyPath != null ||
                storedDismissedVersion != null || storedSkippedVersion != null)
        ) {
            if (storedReadyFile != null &&
                UpdateVerification.isPathInsideUpdatesDir(updatesDirectory(), storedReadyFile)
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
                .remove(KEY_SKIPPED_VERSION)
                .apply()
            pendingInstallAfterPermission = false
        } else if (validReady) {
            if (storedDismissedVersion != null && storedDismissedVersion != storedReadyVersion) {
                preferences.edit().remove(KEY_DISMISSED_VERSION).apply()
            }
            if (storedSkippedVersion != null && storedSkippedVersion != storedReadyVersion) {
                preferences.edit().remove(KEY_SKIPPED_VERSION).apply()
            }
        }
        return UpdateUiState(
            currentVersionName = currentVersion,
            readyVersionName = if (validReady) storedReadyVersion else null,
            readyApkPath = if (validReady) storedReadyPath else null,
            promptDismissed = validReady && storedDismissedVersion == storedReadyVersion,
            needsInstallPermission = !canRequestInstall(),
            lastCheckedAtMs = preferences.getLong(KEY_LAST_CHECKED_AT, 0L).takeIf { it > 0L },
            skippedVersion = if (validReady && storedSkippedVersion == storedReadyVersion) {
                storedSkippedVersion
            } else {
                null
            },
            offlineMode = isOfflineModeEnabled(),
        )
    }

    /** 仅离线模式是否开启：直接读取 app_settings 的 offline_mode 键，启动后无需进入设置页即生效。 */
    fun isOfflineModeEnabled(): Boolean =
        settingsPreferences.getBoolean(SettingsCodec.KEY_OFFLINE_MODE, false)

    /** 设置页切换仅离线模式时立即同步状态；开启时取消进行中的检查与后台下载任务。 */
    fun setOfflineMode(enabled: Boolean) {
        if (enabled) {
            checkJob?.cancel()
            checkJob = null
            UpdateScheduler.cancelDownload(appContext)
            applyOfflineState()
        } else {
            lastForegroundCheckElapsedMs = 0L
            _state.update { it.copy(offlineMode = false) }
            checkOnForeground()
        }
    }

    private fun isOfflineActive(): Boolean = _state.value.offlineMode || isOfflineModeEnabled()

    private fun setError(
        kind: UpdateErrorKind,
        message: String,
        detail: String? = null,
        detailKind: UpdateErrorKind? = null,
    ) {
        _state.update { it.withUpdateError(kind, message, detail, detailKind) }
    }

    private fun applyOfflineState() {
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
        if (isOfflineActive()) {
            applyOfflineState()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastForegroundCheckElapsedMs < FOREGROUND_CHECK_THROTTLE_MS) return
        lastForegroundCheckElapsedMs = now
        checkJob?.cancel()
        checkJob = scope.launch { checkInternal(manual = false, forceDownload = false) }
    }

    fun manualCheck() {
        if (isOfflineActive()) {
            applyOfflineState()
            return
        }
        lastForegroundCheckElapsedMs = SystemClock.elapsedRealtime()
        checkJob?.cancel()
        checkJob = scope.launch { checkInternal(manual = true, forceDownload = false) }
    }

    suspend fun backgroundCheck(): Boolean {
        if (isOfflineActive()) {
            applyOfflineState()
            return true
        }
        return checkInternal(manual = false, forceDownload = false)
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
        UpdateScheduler.enqueueDownload(appContext, requireUnmetered = false)
        _state.update {
            it.copy(downloading = true, downloadProgress = 0f, waitingForWifi = false).withoutUpdateError()
        }
    }

    /** 下载失败后重试：按当前网络立即重新排队下载（WorkManager 后台继续）。 */
    fun retryDownload() {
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
        UpdateScheduler.enqueueDownload(appContext, requireUnmetered = false)
        _state.update {
            it.copy(downloading = true, downloadProgress = 0f, waitingForWifi = false).withoutUpdateError()
        }
    }

    suspend fun backgroundDownload(): Boolean {
        if (isOfflineActive()) {
            applyOfflineState()
            return true
        }
        return checkInternal(manual = false, forceDownload = true)
    }

    private suspend fun checkInternal(manual: Boolean, forceDownload: Boolean): Boolean = mutex.withLock {
        if (isOfflineActive()) {
            applyOfflineState()
            return true
        }
        if (_state.value.offlineMode) {
            _state.update { it.copy(offlineMode = false) }
        }
        if (manual) {
            _state.update { it.copy(checking = true).withoutUpdateError() }
        }
        try {
            val latest = releaseSource.fetchLatest()
            if (isOfflineActive()) {
                applyOfflineState()
                return true
            }
            val checkedAt = System.currentTimeMillis()
            preferences.edit().putLong(KEY_LAST_CHECKED_AT, checkedAt).apply()
            if (latest == null || !AppVersion.isNewer(latest.versionName, BuildConfig.VERSION_NAME)) {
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
                return true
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
                UpdateVerification.isPathInsideUpdatesDir(updatesDirectory(), File(readyPath)) &&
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
                return true
            }
            _state.update {
                it.copy(
                    checking = false,
                    availableVersionName = latest.versionName,
                    skippedVersion = skippedForLatest,
                    lastCheckedAtMs = checkedAt,
                ).withoutUpdateError()
            }
            if (skippedForLatest != null && !forceDownload) {
                return true
            }
            val autoUnmeteredDownload = !forceDownload && isOnUnmeteredNetwork()
            if (forceDownload || autoUnmeteredDownload) {
                _state.update {
                    it.copy(downloading = true, downloadProgress = 0f, waitingForWifi = false)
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
                    if (skippedOnComplete == null) preferencesEditor.remove(KEY_SKIPPED_VERSION)
                    preferencesEditor.apply()
                    pendingInstallAfterPermission = false
                    _state.update {
                        it.copy(
                            downloading = false,
                            downloadProgress = null,
                            waitingForWifi = false,
                            readyVersionName = latest.versionName,
                            readyApkPath = apkFile.absolutePath,
                            promptDismissed = false,
                            skippedVersion = skippedOnComplete,
                            needsInstallPermission = !canRequestInstall(),
                        ).withoutUpdateError()
                    }
                    if (skippedOnComplete == null) {
                        postAutoRequestInstall(latest.versionName)
                    }
                    return true
                } catch (error: CancellationException) {
                    if (isOfflineActive()) {
                        applyOfflineState()
                        return true
                    }
                    throw error
                } catch (error: Exception) {
                    AppLog.e(TAG, "下载更新失败 version=${latest.versionName}", error)
                    val downloadError = error as? UpdateDownloadException
                    val isTimeout = downloadError?.kind == UpdateErrorKind.DOWNLOAD_TIMEOUT ||
                        error is java.net.SocketTimeoutException ||
                        error.message?.contains("timeout", ignoreCase = true) == true
                    if (isTimeout) {
                        _state.update {
                            it.copy(
                                downloading = false,
                                downloadProgress = null,
                                waitingForWifi = false,
                            ).withUpdateError(
                                kind = UpdateErrorKind.DOWNLOAD_TIMEOUT,
                                message = "下载更新超时，请检查网络后重试",
                                detail = null,
                            )
                        }
                        return false
                    }
                    val detailKind = downloadError?.kind
                        ?: if (error.message.isNullOrBlank()) {
                            UpdateErrorKind.RETRY_LATER
                        } else {
                            null
                        }
                    _state.update {
                        it.copy(
                            downloading = false,
                            downloadProgress = null,
                            waitingForWifi = false,
                        ).withUpdateError(
                            kind = UpdateErrorKind.DOWNLOAD_FAILED,
                            message = "下载更新失败：${error.message ?: "请稍后重试"}",
                            detail = if (downloadError != null) downloadError.detail else error.message,
                            detailKind = detailKind,
                        )
                    }
                    return false
                }
            }
            if (isOfflineActive()) {
                applyOfflineState()
                return true
            }
            val onUnmetered = isOnUnmeteredNetwork()
            UpdateScheduler.enqueueDownload(appContext, requireUnmetered = true)
            _state.update {
                it.copy(
                    downloading = onUnmetered,
                    downloadProgress = if (onUnmetered) 0f else null,
                    waitingForWifi = !onUnmetered,
                )
            }
            return true
        } catch (error: CancellationException) {
            if (isOfflineActive()) {
                applyOfflineState()
                return true
            }
            throw error
        } catch (error: Exception) {
            AppLog.w(TAG, "检查更新失败 manual=$manual forceDownload=$forceDownload", error)
            val kind: UpdateErrorKind
            val detail: String?
            val detailKind: UpdateErrorKind?
            val message = when (error) {
                is UnknownHostException -> {
                    kind = UpdateErrorKind.NETWORK_UNAVAILABLE
                    detail = null
                    detailKind = null
                    "网络不可用，无法检查更新"
                }
                is SocketTimeoutException -> {
                    kind = UpdateErrorKind.CHECK_TIMEOUT
                    detail = null
                    detailKind = null
                    "检查更新超时，请稍后重试"
                }
                is ConnectException -> {
                    kind = UpdateErrorKind.CONNECT_SERVER_FAILED
                    detail = null
                    detailKind = null
                    "无法连接更新服务器"
                }
                else -> {
                    kind = UpdateErrorKind.CHECK_FAILED
                    detail = error.message
                    detailKind = if (error.message.isNullOrBlank()) {
                        UpdateErrorKind.RETRY_LATER
                    } else {
                        null
                    }
                    "检查更新失败：${error.message ?: "请稍后重试"}"
                }
            }
            _state.update {
                it.copy(
                    checking = false,
                    downloading = false,
                    downloadProgress = null,
                ).withUpdateError(kind, message, detail, detailKind)
            }
            return false
        }
    }

    private fun clearStaleReadyLocked() {
        val readyVersion = _state.value.readyVersionName
        if (readyVersion == null || !AppVersion.isNewer(readyVersion, BuildConfig.VERSION_NAME)) {
            val stalePath = _state.value.readyApkPath ?: preferences.getString(KEY_READY_PATH, null)
            if (stalePath != null) {
                val staleFile = File(stalePath)
                if (UpdateVerification.isPathInsideUpdatesDir(updatesDirectory(), staleFile)) {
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
                .remove(KEY_SKIPPED_VERSION)
                .apply()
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
                        needsInstallPermission = !canRequestInstall(),
                    )
                }
            }
        }
    }

    fun dismissPrompt() {
        val readyVersion = _state.value.readyVersionName
        if (readyVersion != null) {
            preferences.edit().putString(KEY_DISMISSED_VERSION, readyVersion).apply()
        }
        _state.update { it.copy(promptDismissed = true) }
    }

    fun skipCurrentVersion() {
        val version = _state.value.readyVersionName ?: _state.value.availableVersionName ?: return
        preferences.edit().putString(KEY_SKIPPED_VERSION, version).apply()
        _state.update { it.copy(skippedVersion = version) }
    }

    fun setPlaybackScreenActive(active: Boolean) {
        if (_state.value.promptSuspended != active) {
            _state.update { it.copy(promptSuspended = active) }
        }
    }

    fun startInstall() {
        val apkPath = _state.value.readyApkPath ?: return
        val apkFile = File(apkPath)
        if (!apkFile.exists()) {
            clearReadyState(
                kind = UpdateErrorKind.PACKAGE_MISSING,
                message = "更新包已不存在，请重新检查更新",
            )
            return
        }
        if (!UpdateVerification.isPathInsideUpdatesDir(updatesDirectory(), apkFile)) {
            clearReadyState(
                kind = UpdateErrorKind.INVALID_PACKAGE_PATH,
                message = "更新包路径不合法，请重新检查更新",
            )
            return
        }
        if (!canRequestInstall()) {
            pendingInstallAfterPermission = true
            preferences.edit().putBoolean(KEY_PENDING_INSTALL, true).apply()
            _state.update { it.copy(needsInstallPermission = true) }
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { appContext.startActivity(intent) }.onFailure { error ->
                AppLog.w(TAG, "打开安装权限设置失败", error)
                val detail = error.message
                setError(
                    kind = UpdateErrorKind.OPEN_PERMISSION_SETTINGS_FAILED,
                    message = "无法打开安装权限设置：${detail ?: "请手动前往系统设置授权"}",
                    detail = detail,
                    detailKind = if (detail.isNullOrBlank()) {
                        UpdateErrorKind.GRANT_PERMISSION_MANUALLY
                    } else {
                        null
                    },
                )
            }
            return
        }
        launchInstaller(apkFile)
    }

    fun onHostResumed() {
        hostResumed = true
        val canInstall = canRequestInstall()
        if (_state.value.needsInstallPermission != !canInstall) {
            _state.update { it.copy(needsInstallPermission = !canInstall) }
        }
        if (pendingInstallAfterPermission && canInstall) {
            pendingInstallAfterPermission = false
            preferences.edit().putBoolean(KEY_PENDING_INSTALL, false).apply()
            val apkFile = _state.value.readyApkPath?.let(::File)
            if (apkFile != null && apkFile.exists()) {
                if (!UpdateVerification.isPathInsideUpdatesDir(updatesDirectory(), apkFile)) {
                    clearReadyState(
                        kind = UpdateErrorKind.INVALID_PACKAGE_PATH,
                        message = "更新包路径不合法，请重新检查更新",
                    )
                    return
                }
                launchInstaller(apkFile)
                return
            }
        }
        val state = _state.value
        val readyVersion = state.readyVersionName
        if (readyVersion != null &&
            state.readyApkPath != null &&
            !state.promptSuspended &&
            !state.promptDismissed &&
            state.skippedVersion != readyVersion &&
            autoInstallAttemptedVersion != readyVersion
        ) {
            maybeAutoRequestInstall(readyVersion)
            return
        }
        checkOnForeground()
    }

    /** 宿主进入后台时停止自动拉起安装器，改为回到前台后继续。 */
    fun onHostPaused() {
        hostResumed = false
    }

    /** 下载完成后若应用在前台且未暂缓/忽略，自动发起一次安装请求（系统仍会要求用户确认）。 */
    private fun postAutoRequestInstall(versionName: String) {
        mainHandler.post { maybeAutoRequestInstall(versionName) }
    }

    private fun maybeAutoRequestInstall(versionName: String) {
        if (!hostResumed) return
        val state = _state.value
        if (state.promptSuspended) return
        if (state.readyVersionName != versionName || state.readyApkPath == null) return
        if (state.skippedVersion == versionName) return
        if (autoInstallAttemptedVersion == versionName) return
        autoInstallAttemptedVersion = versionName
        startInstall()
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
            if (UpdateVerification.isPathInsideUpdatesDir(updatesDirectory(), apkFile)) {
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
            .remove(KEY_SKIPPED_VERSION)
            .apply()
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

    private fun launchInstaller(apkFile: File) {
        if (!UpdateVerification.isPathInsideUpdatesDir(updatesDirectory(), apkFile)) {
            clearReadyState(
                kind = UpdateErrorKind.INVALID_PACKAGE_PATH,
                message = "更新包路径不合法，请重新检查更新",
            )
            return
        }
        val uri = runCatching {
            FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile,
            )
        }.getOrElse { error ->
            AppLog.e(TAG, "准备安装文件失败 file=${apkFile.name}", error)
            val detail = error.message
            clearReadyState(
                kind = UpdateErrorKind.PREPARE_INSTALL_FILE_FAILED,
                message = "无法准备安装文件：${detail ?: "请稍后重试"}",
                detail = detail,
                detailKind = if (detail.isNullOrBlank()) {
                    UpdateErrorKind.RETRY_LATER
                } else {
                    null
                },
            )
            return
        }
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME_TYPE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            .apply { clipData = ClipData.newRawUri("update", uri) }
        runCatching { appContext.startActivity(intent) }.onFailure { error ->
            AppLog.w(TAG, "启动安装器失败", error)
            val detail = error.message
            setError(
                kind = UpdateErrorKind.LAUNCH_INSTALLER_FAILED,
                message = "无法启动安装器：${detail ?: "请稍后重试"}",
                detail = detail,
                detailKind = if (detail.isNullOrBlank()) {
                    UpdateErrorKind.RETRY_LATER
                } else {
                    null
                },
            )
        }
    }

    private fun canRequestInstall(): Boolean =
        appContext.packageManager.canRequestPackageInstalls()

    private fun isOnUnmeteredNetwork(): Boolean {
        val connectivityManager =
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    companion object {
        private const val TAG = "UpdateManager"
        private const val PREFERENCES_NAME = "app_update"
        private const val KEY_READY_VERSION = "ready_version"
        private const val KEY_READY_PATH = "ready_apk_path"
        private const val KEY_LAST_CHECKED_AT = "last_checked_at"
        private const val KEY_PENDING_INSTALL = "pending_install"
        private const val KEY_DISMISSED_VERSION = "dismissed_version"
        private const val KEY_SKIPPED_VERSION = "skipped_version"
        private const val FOREGROUND_CHECK_THROTTLE_MS = 60_000L
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

        @Volatile
        private var instance: UpdateManager? = null

        fun getInstance(context: Context): UpdateManager =
            instance ?: synchronized(this) {
                instance ?: UpdateManager(context.applicationContext).also { instance = it }
            }
    }
}
