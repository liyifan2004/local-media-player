/*
[INPUT]: 依赖 android.content.Context/Intent/Uri/Settings、ConnectivityManager/NetworkCapabilities、PackageManager、FileProvider、SystemClock、BuildConfig、androidx.core.content.FileProvider、domain.AppVersion、同包 GitHubReleaseSource/UpdateDownloader/UpdateScheduler、kotlinx.coroutines（CoroutineScope/Dispatchers/SupervisorJob/Mutex/StateFlow/MutableStateFlow）
[OUTPUT]: 导出 UpdateManager 单例（state 状态流、checkOnForeground、manualCheck、backgroundCheck、backgroundDownload、dismissPrompt、startInstall、onHostResumed）
[POS]: update 包的核心协调者。前台按节流通过 releases/latest 重定向检查 GitHub Release，Wi-Fi/不计费网络立即静默下载，非 Wi-Fi 时交给 WorkManager 等待 Wi-Fi 下载；下载完成后写入预置并通知 UI 弹窗；首次安装需引导用户授予「安装未知应用」权限，授权返回后自动继续安装。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import com.liyifan.localmediaplayer.BuildConfig
import com.liyifan.localmediaplayer.domain.AppVersion
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val releaseSource = GitHubReleaseSource()
    private val downloader = UpdateDownloader(appContext)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    @Volatile
    private var pendingInstallAfterPermission: Boolean =
        preferences.getBoolean(KEY_PENDING_INSTALL, false)

    @Volatile
    private var lastForegroundCheckElapsedMs: Long = 0L

    private fun loadInitialState(): UpdateUiState {
        val currentVersion = BuildConfig.VERSION_NAME
        val storedReadyVersion = preferences.getString(KEY_READY_VERSION, null)
        val storedReadyPath = preferences.getString(KEY_READY_PATH, null)
        val validReady = storedReadyVersion != null &&
            storedReadyPath != null &&
            File(storedReadyPath).exists() &&
            AppVersion.isNewer(storedReadyVersion, currentVersion)
        if (!validReady && (storedReadyVersion != null || storedReadyPath != null)) {
            storedReadyPath?.let { path -> runCatching { File(path).delete() } }
            preferences.edit()
                .remove(KEY_READY_VERSION)
                .remove(KEY_READY_PATH)
                .remove(KEY_PENDING_INSTALL)
                .apply()
            pendingInstallAfterPermission = false
        }
        return UpdateUiState(
            currentVersionName = currentVersion,
            readyVersionName = if (validReady) storedReadyVersion else null,
            readyApkPath = if (validReady) storedReadyPath else null,
            needsInstallPermission = !canRequestInstall(),
            lastCheckedAtMs = preferences.getLong(KEY_LAST_CHECKED_AT, 0L).takeIf { it > 0L },
        )
    }

    fun checkOnForeground() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastForegroundCheckElapsedMs < FOREGROUND_CHECK_THROTTLE_MS) return
        lastForegroundCheckElapsedMs = now
        scope.launch { checkInternal(manual = false, forceDownload = false) }
    }

    fun manualCheck() {
        lastForegroundCheckElapsedMs = SystemClock.elapsedRealtime()
        scope.launch { checkInternal(manual = true, forceDownload = false) }
    }

    suspend fun backgroundCheck() {
        checkInternal(manual = false, forceDownload = false)
    }

    suspend fun backgroundDownload(): Boolean =
        checkInternal(manual = false, forceDownload = true)

    private suspend fun checkInternal(manual: Boolean, forceDownload: Boolean): Boolean = mutex.withLock {
        if (manual) {
            _state.update { it.copy(checking = true, errorMessage = null) }
        }
        try {
            val latest = releaseSource.fetchLatest()
            val checkedAt = System.currentTimeMillis()
            preferences.edit().putLong(KEY_LAST_CHECKED_AT, checkedAt).apply()
            if (latest == null || !AppVersion.isNewer(latest.versionName, BuildConfig.VERSION_NAME)) {
                clearStaleReadyLocked()
                _state.update {
                    it.copy(
                        checking = false,
                        availableVersionName = null,
                        downloading = false,
                        waitingForWifi = false,
                        errorMessage = null,
                        lastCheckedAtMs = checkedAt,
                    )
                }
                return true
            }
            val readyPath = _state.value.readyApkPath ?: preferences.getString(KEY_READY_PATH, null)
            val readyVersion = _state.value.readyVersionName ?: preferences.getString(KEY_READY_VERSION, null)
            if (readyVersion == latest.versionName && readyPath != null && File(readyPath).exists()) {
                _state.update {
                    it.copy(
                        checking = false,
                        availableVersionName = latest.versionName,
                        downloading = false,
                        waitingForWifi = false,
                        readyVersionName = latest.versionName,
                        readyApkPath = readyPath,
                        errorMessage = null,
                        lastCheckedAtMs = checkedAt,
                    )
                }
                return true
            }
            _state.update {
                it.copy(
                    checking = false,
                    availableVersionName = latest.versionName,
                    errorMessage = null,
                    lastCheckedAtMs = checkedAt,
                )
            }
            if (forceDownload || isOnUnmeteredNetwork()) {
                _state.update { it.copy(downloading = true, waitingForWifi = false) }
                try {
                    val apkFile = downloader.download(latest)
                    preferences.edit()
                        .putString(KEY_READY_VERSION, latest.versionName)
                        .putString(KEY_READY_PATH, apkFile.absolutePath)
                        .remove(KEY_PENDING_INSTALL)
                        .apply()
                    pendingInstallAfterPermission = false
                    _state.update {
                        it.copy(
                            downloading = false,
                            waitingForWifi = false,
                            readyVersionName = latest.versionName,
                            readyApkPath = apkFile.absolutePath,
                            promptDismissed = false,
                            needsInstallPermission = !canRequestInstall(),
                            errorMessage = null,
                        )
                    }
                    return true
                } catch (error: Exception) {
                    _state.update {
                        it.copy(
                            downloading = false,
                            waitingForWifi = false,
                            errorMessage = "下载更新失败：${error.message ?: "请稍后重试"}",
                        )
                    }
                    return false
                }
            }
            UpdateScheduler.enqueueDownload(appContext)
            _state.update { it.copy(downloading = false, waitingForWifi = true) }
            return true
        } catch (error: Exception) {
            val message = when (error) {
                is UnknownHostException -> "网络不可用，无法检查更新"
                is SocketTimeoutException -> "检查更新超时，请稍后重试"
                is ConnectException -> "无法连接更新服务器"
                else -> "检查更新失败：${error.message ?: "请稍后重试"}"
            }
            _state.update { it.copy(checking = false, downloading = false, errorMessage = message) }
            return false
        }
    }

    private fun clearStaleReadyLocked() {
        val readyVersion = _state.value.readyVersionName
        if (readyVersion == null || !AppVersion.isNewer(readyVersion, BuildConfig.VERSION_NAME)) {
            preferences.edit()
                .remove(KEY_READY_VERSION)
                .remove(KEY_READY_PATH)
                .remove(KEY_PENDING_INSTALL)
                .apply()
            pendingInstallAfterPermission = false
            if (_state.value.readyVersionName != null || _state.value.readyApkPath != null) {
                _state.update {
                    it.copy(
                        readyVersionName = null,
                        readyApkPath = null,
                        needsInstallPermission = !canRequestInstall(),
                    )
                }
            }
        }
    }

    fun dismissPrompt() {
        _state.update { it.copy(promptDismissed = true) }
    }

    fun startInstall() {
        val apkPath = _state.value.readyApkPath ?: return
        val apkFile = File(apkPath)
        if (!apkFile.exists()) {
            clearReadyAfterMissingFile()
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
                _state.update {
                    it.copy(errorMessage = "无法打开安装权限设置：${error.message ?: "请手动前往系统设置授权"}")
                }
            }
            return
        }
        launchInstaller(apkFile)
    }

    fun onHostResumed() {
        val canInstall = canRequestInstall()
        if (_state.value.needsInstallPermission != !canInstall) {
            _state.update { it.copy(needsInstallPermission = !canInstall) }
        }
        if (pendingInstallAfterPermission && canInstall) {
            pendingInstallAfterPermission = false
            preferences.edit().putBoolean(KEY_PENDING_INSTALL, false).apply()
            val apkFile = _state.value.readyApkPath?.let(::File)
            if (apkFile != null && apkFile.exists()) {
                launchInstaller(apkFile)
                return
            }
        }
        checkOnForeground()
    }

    private fun clearReadyAfterMissingFile() {
        preferences.edit()
            .remove(KEY_READY_VERSION)
            .remove(KEY_READY_PATH)
            .remove(KEY_PENDING_INSTALL)
            .apply()
        pendingInstallAfterPermission = false
        _state.update {
            it.copy(
                readyVersionName = null,
                readyApkPath = null,
                downloading = false,
                waitingForWifi = false,
                errorMessage = "更新包已不存在，请重新检查更新",
            )
        }
    }

    private fun launchInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME_TYPE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            .apply { clipData = ClipData.newRawUri("update", uri) }
        runCatching { appContext.startActivity(intent) }.onFailure { error ->
            _state.update {
                it.copy(errorMessage = "无法启动安装器：${error.message ?: "请稍后重试"}")
            }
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
        private const val PREFERENCES_NAME = "app_update"
        private const val KEY_READY_VERSION = "ready_version"
        private const val KEY_READY_PATH = "ready_apk_path"
        private const val KEY_LAST_CHECKED_AT = "last_checked_at"
        private const val KEY_PENDING_INSTALL = "pending_install"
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
