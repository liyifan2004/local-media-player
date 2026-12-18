/*
[INPUT]: 依赖 android.content.Context/Intent、android.os（Handler、Looper）、java.io.File、java.util.concurrent.atomic.AtomicBoolean、util.AppLog、ui.player（markAppInitiatedExternalIntent、launchAppInitiatedExternalActivity）、kotlinx.coroutines（CoroutineScope、launch）与同包 UpdateInstallPolicy/UpdateInstaller/UpdateErrorKind
[OUTPUT]: 导出 UpdateInstallCoordinator（canRequestInstall、startInstall、continuePendingInstall、launchInstaller）
[POS]: update 包的安装流程执行器。UpdateManager 在用户主动安装与授权返回续装时委托它：构造期不解析 filesDir 更新目录，经 updatesDirectoryProvider 在 IO 协程校验 APK 与安装权限、构造 FileProvider Intent，主线程打开权限设置或启动安装器前统一经 ui.player.markAppInitiatedExternalIntent 叠加 FLAG_ACTIVITY_NO_USER_ACTION 并经 launchAppInitiatedExternalActivity(suppressPause = false) 标记应用内主动启动，仅抑制 API 26-30 自动画中画而不抑制后台播放暂停（系统设置与安装器均为单向跳转），启动失败立即清除抑制标记；通过回调把权限需求、需清空就绪状态与错误写回 UpdateManager 状态流，避免自动拉起安装器打断当前界面。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.liyifan.oneframe.ui.player.launchAppInitiatedExternalActivity
import com.liyifan.oneframe.ui.player.markAppInitiatedExternalIntent
import com.liyifan.oneframe.util.AppLog
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class UpdateInstallCoordinator(
    private val appContext: Context,
    private val updatesDirectoryProvider: () -> File,
    private val scope: CoroutineScope,
    private val onNeedsPermission: () -> Unit,
    private val onClearReady: (
        kind: UpdateErrorKind,
        message: String,
        detail: String?,
        detailKind: UpdateErrorKind?,
    ) -> Unit,
    private val onError: (
        kind: UpdateErrorKind,
        message: String,
        detail: String?,
        detailKind: UpdateErrorKind?,
    ) -> Unit,
) {
    private val installer = UpdateInstaller(appContext)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val installInFlight = AtomicBoolean(false)

    private fun updatesDirectory(): File = updatesDirectoryProvider()

    fun canRequestInstall(): Boolean = installer.canRequestInstall()

    fun startInstall(apkPath: String?) {
        if (!installInFlight.compareAndSet(false, true)) return
        scope.launch {
            try {
                when (val validation = UpdateInstallPolicy.validateApk(updatesDirectory(), apkPath)) {
                    ApkValidation.MissingPackage -> onClearReady(
                        UpdateErrorKind.PACKAGE_MISSING,
                        "更新包已不存在，请重新检查更新",
                        null,
                        null,
                    )
                    ApkValidation.InvalidPath -> onClearReady(
                        UpdateErrorKind.INVALID_PACKAGE_PATH,
                        "更新包路径不合法，请重新检查更新",
                        null,
                        null,
                    )
                    is ApkValidation.Ready -> {
                        if (!installer.canRequestInstall()) {
                            onNeedsPermission()
                            mainHandler.post { openPermissionSettings() }
                        } else {
                            launchInstallerOnIo(validation.apkFile)
                        }
                    }
                }
            } finally {
                installInFlight.set(false)
            }
        }
    }

    /** 授权返回后继续用户尚未完成的安装：仍在则启动并返回 true，更新包缺失返回 false 交回常规检查。 */
    fun continuePendingInstall(apkPath: String?): Boolean =
        when (val validation = UpdateInstallPolicy.validateApk(updatesDirectory(), apkPath)) {
            ApkValidation.MissingPackage -> false
            ApkValidation.InvalidPath -> {
                onClearReady(
                    UpdateErrorKind.INVALID_PACKAGE_PATH,
                    "更新包路径不合法，请重新检查更新",
                    null,
                    null,
                )
                true
            }
            is ApkValidation.Ready -> {
                launchInstaller(validation.apkFile)
                true
            }
        }

    fun launchInstaller(apkFile: File) {
        scope.launch { launchInstallerOnIo(apkFile) }
    }

    private fun openPermissionSettings() {
        val intent = installer.buildPermissionSettingsIntent()
        launchExternalActivity(intent) { error ->
            AppLog.w(TAG, "打开安装权限设置失败", error)
            val detail = error?.message
            onError(
                UpdateErrorKind.OPEN_PERMISSION_SETTINGS_FAILED,
                "无法打开安装权限设置：${detail ?: "请手动前往系统设置授权"}",
                detail,
                if (detail.isNullOrBlank()) UpdateErrorKind.GRANT_PERMISSION_MANUALLY else null,
            )
        }
    }

    private fun launchInstallerOnIo(apkFile: File) {
        val intent = installer.buildInstallIntent(apkFile).getOrElse { error ->
            AppLog.e(TAG, "准备安装文件失败 file=${apkFile.name}", error)
            val detail = error.message
            onClearReady(
                UpdateErrorKind.PREPARE_INSTALL_FILE_FAILED,
                "无法准备安装文件：${detail ?: "请稍后重试"}",
                detail,
                if (detail.isNullOrBlank()) UpdateErrorKind.RETRY_LATER else null,
            )
            return
        }
        mainHandler.post {
            launchExternalActivity(intent) { error ->
                AppLog.w(TAG, "启动安装器失败", error)
                val detail = error?.message
                onError(
                    UpdateErrorKind.LAUNCH_INSTALLER_FAILED,
                    "无法启动安装器：${detail ?: "请稍后重试"}",
                    detail,
                    if (detail.isNullOrBlank()) UpdateErrorKind.RETRY_LATER else null,
                )
            }
        }
    }

    /** 经应用内主动启动守卫拉起系统授权/安装 Activity：单向跳转传 suppressPause = false，仅抑制自动画中画不抑制后台暂停。 */
    private fun launchExternalActivity(intent: Intent, onFailure: (Throwable?) -> Unit) {
        val preparedIntent = markAppInitiatedExternalIntent(intent)
        var launchError: Throwable? = null
        val launched = launchAppInitiatedExternalActivity(suppressPause = false) {
            try {
                appContext.startActivity(preparedIntent)
            } catch (error: Exception) {
                launchError = error
                throw error
            }
        }
        if (!launched) {
            onFailure(launchError)
        }
    }

    private companion object {
        const val TAG = "UpdateInstallCoordinator"
    }
}
