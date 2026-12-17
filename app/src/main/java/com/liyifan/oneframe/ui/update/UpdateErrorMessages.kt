/*
[INPUT]: 依赖 Compose runtime、androidx.annotation.StringRes、ui.res.stringResource、R.string.update_error_* 与 update.UpdateErrorKind/UpdateUiState
[OUTPUT]: 导出可组合函数 localizedUpdateError(state)、localizedUpdateError(kind, detail, detailKind)、localizedUpdateErrorMessage(message，兼容旧中文错误串) 与纯函数 updateErrorResourceId(kind)
[POS]: ui/update 的更新错误本地化映射层。UpdatePrompt 的设置卡状态文案优先按 UpdateUiState.errorKind/errorDetail/errorDetailKind 映射 update_error_* 中英资源，嵌套错误经 detailKind 映射后再套入外层模板；无结构化字段时回退按旧中文 errorMessage 与固定前缀匹配，未知详情原样保留。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.update.UpdateErrorKind
import com.liyifan.oneframe.update.UpdateUiState

@Composable
internal fun localizedUpdateError(state: UpdateUiState): String? {
    val kind = state.errorKind
    if (kind != null) {
        return localizedUpdateError(kind, state.errorDetail, state.errorDetailKind)
    }
    return state.errorMessage?.let { localizedUpdateErrorMessage(it) }
}

@Composable
internal fun localizedUpdateError(
    kind: UpdateErrorKind,
    detail: String? = null,
    detailKind: UpdateErrorKind? = null,
): String = when (kind) {
    UpdateErrorKind.DOWNLOAD_FAILED -> stringResource(
        R.string.update_error_download_failed,
        localizedUpdateErrorDetail(detail, detailKind),
    )
    UpdateErrorKind.DOWNLOAD_TIMEOUT -> stringResource(R.string.update_error_download_timeout)
    UpdateErrorKind.CHECK_FAILED -> stringResource(
        R.string.update_error_check_failed,
        localizedUpdateErrorDetail(detail, detailKind),
    )
    UpdateErrorKind.OPEN_PERMISSION_SETTINGS_FAILED -> stringResource(
        R.string.update_error_open_permission_settings_failed,
        localizedUpdateErrorDetail(detail, detailKind),
    )
    UpdateErrorKind.PREPARE_INSTALL_FILE_FAILED -> stringResource(
        R.string.update_error_prepare_install_file_failed,
        localizedUpdateErrorDetail(detail, detailKind),
    )
    UpdateErrorKind.LAUNCH_INSTALLER_FAILED -> stringResource(
        R.string.update_error_launch_installer_failed,
        localizedUpdateErrorDetail(detail, detailKind),
    )
    UpdateErrorKind.DOWNLOAD_HTTP_STATUS -> stringResource(
        R.string.update_error_download_http_status,
        detail.orEmpty(),
    )
    else -> stringResource(updateErrorResourceId(kind))
}

@StringRes
internal fun updateErrorResourceId(kind: UpdateErrorKind): Int = when (kind) {
    UpdateErrorKind.NETWORK_UNAVAILABLE -> R.string.update_error_network_unavailable
    UpdateErrorKind.CHECK_TIMEOUT -> R.string.update_error_check_timeout
    UpdateErrorKind.CONNECT_SERVER_FAILED -> R.string.update_error_connect_server
    UpdateErrorKind.PACKAGE_MISSING -> R.string.update_error_package_missing
    UpdateErrorKind.INVALID_PACKAGE_PATH -> R.string.update_error_invalid_package_path
    UpdateErrorKind.DOWNLOAD_FAILED -> R.string.update_error_download_failed
    UpdateErrorKind.DOWNLOAD_TIMEOUT -> R.string.update_error_download_timeout
    UpdateErrorKind.CHECK_FAILED -> R.string.update_error_check_failed
    UpdateErrorKind.OPEN_PERMISSION_SETTINGS_FAILED ->
        R.string.update_error_open_permission_settings_failed
    UpdateErrorKind.PREPARE_INSTALL_FILE_FAILED ->
        R.string.update_error_prepare_install_file_failed
    UpdateErrorKind.LAUNCH_INSTALLER_FAILED -> R.string.update_error_launch_installer_failed
    UpdateErrorKind.RETRY_LATER -> R.string.update_error_retry_later
    UpdateErrorKind.GRANT_PERMISSION_MANUALLY -> R.string.update_error_grant_permission_manually
    UpdateErrorKind.DOWNLOAD_URL_INSECURE -> R.string.update_error_download_url_insecure
    UpdateErrorKind.DOWNLOAD_REDIRECT_INSECURE -> R.string.update_error_download_redirect_insecure
    UpdateErrorKind.DOWNLOAD_REDIRECT_MISSING -> R.string.update_error_download_redirect_missing
    UpdateErrorKind.DOWNLOAD_TOO_MANY_REDIRECTS ->
        R.string.update_error_download_too_many_redirects
    UpdateErrorKind.DOWNLOAD_REDIRECT_INVALID -> R.string.update_error_download_redirect_invalid
    UpdateErrorKind.DOWNLOAD_HTTP_STATUS -> R.string.update_error_download_http_status
    UpdateErrorKind.DOWNLOAD_APK_EMPTY -> R.string.update_error_download_apk_empty
    UpdateErrorKind.DOWNLOAD_APK_UNPARSEABLE -> R.string.update_error_download_apk_unparseable
    UpdateErrorKind.PACKAGE_NAME_MISMATCH -> R.string.update_error_package_name_mismatch
    UpdateErrorKind.VERSION_CODE_NOT_NEWER -> R.string.update_error_version_code_not_newer
    UpdateErrorKind.VERSION_NAME_MISMATCH -> R.string.update_error_version_name_mismatch
    UpdateErrorKind.READ_PACKAGE_SIGNATURE_FAILED ->
        R.string.update_error_read_package_signature_failed
    UpdateErrorKind.READ_INSTALLED_SIGNATURE_FAILED ->
        R.string.update_error_read_installed_signature_failed
    UpdateErrorKind.SIGNATURE_MISMATCH -> R.string.update_error_signature_mismatch
}

@Composable
private fun localizedUpdateErrorDetail(
    detail: String?,
    detailKind: UpdateErrorKind?,
): String = when {
    detailKind != null -> localizedUpdateError(
        kind = detailKind,
        detail = detail,
        detailKind = null,
    )
    else -> localizedLegacyDetail(detail.orEmpty())
}

@Composable
private fun localizedLegacyDetail(detail: String): String = when {
    detail.isBlank() || detail == RETRY_LATER_DETAIL -> stringResource(R.string.update_error_retry_later)
    detail == GRANT_PERMISSION_MANUALLY_DETAIL ->
        stringResource(R.string.update_error_grant_permission_manually)
    detail == "更新下载地址不安全：仅支持 GitHub HTTPS 链接" ->
        stringResource(R.string.update_error_download_url_insecure)
    detail == "更新下载被重定向到不安全地址" ->
        stringResource(R.string.update_error_download_redirect_insecure)
    detail == "下载服务器未返回跳转地址" ->
        stringResource(R.string.update_error_download_redirect_missing)
    detail == "更新下载重定向次数过多" ->
        stringResource(R.string.update_error_download_too_many_redirects)
    detail == "更新下载跳转地址无效" ->
        stringResource(R.string.update_error_download_redirect_invalid)
    detail.startsWith(HTTP_STATUS_PREFIX) -> stringResource(
        R.string.update_error_download_http_status,
        detail.removePrefix(HTTP_STATUS_PREFIX),
    )
    detail == "下载的更新包为空" -> stringResource(R.string.update_error_download_apk_empty)
    detail == "下载的更新包无法解析" -> stringResource(R.string.update_error_download_apk_unparseable)
    detail == "更新包与应用包名不匹配" -> stringResource(R.string.update_error_package_name_mismatch)
    detail == "更新包 versionCode 不高于当前版本" ->
        stringResource(R.string.update_error_version_code_not_newer)
    detail == "更新包版本名与发布标签不一致" ->
        stringResource(R.string.update_error_version_name_mismatch)
    detail == "无法读取更新包签名" ->
        stringResource(R.string.update_error_read_package_signature_failed)
    detail == "无法读取当前应用签名" ->
        stringResource(R.string.update_error_read_installed_signature_failed)
    detail == "更新包签名与应用不一致" -> stringResource(R.string.update_error_signature_mismatch)
    else -> detail
}

@Composable
internal fun localizedUpdateErrorMessage(message: String): String = when {
    message == "网络不可用，无法检查更新" ->
        stringResource(R.string.update_error_network_unavailable)
    message == "检查更新超时，请稍后重试" ->
        stringResource(R.string.update_error_check_timeout)
    message == "无法连接更新服务器" ->
        stringResource(R.string.update_error_connect_server)
    message == "更新包已不存在，请重新检查更新" ->
        stringResource(R.string.update_error_package_missing)
    message == "更新包路径不合法，请重新检查更新" ->
        stringResource(R.string.update_error_invalid_package_path)
    message.startsWith(DOWNLOAD_TIMEOUT_PREFIX) -> stringResource(R.string.update_error_download_timeout)
    message.startsWith(DOWNLOAD_FAILED_PREFIX) -> {
        val detail = localizedLegacyDetail(message.removePrefix(DOWNLOAD_FAILED_PREFIX))
        stringResource(R.string.update_error_download_failed, detail)
    }
    message.startsWith(CHECK_FAILED_PREFIX) -> {
        val detail = localizedLegacyDetail(message.removePrefix(CHECK_FAILED_PREFIX))
        stringResource(R.string.update_error_check_failed, detail)
    }
    message.startsWith(OPEN_PERMISSION_SETTINGS_FAILED_PREFIX) -> {
        val detail = localizedLegacyDetail(message.removePrefix(OPEN_PERMISSION_SETTINGS_FAILED_PREFIX))
        stringResource(R.string.update_error_open_permission_settings_failed, detail)
    }
    message.startsWith(PREPARE_INSTALL_FILE_FAILED_PREFIX) -> {
        val detail = localizedLegacyDetail(message.removePrefix(PREPARE_INSTALL_FILE_FAILED_PREFIX))
        stringResource(R.string.update_error_prepare_install_file_failed, detail)
    }
    message.startsWith(LAUNCH_INSTALLER_FAILED_PREFIX) -> {
        val detail = localizedLegacyDetail(message.removePrefix(LAUNCH_INSTALLER_FAILED_PREFIX))
        stringResource(R.string.update_error_launch_installer_failed, detail)
    }
    else -> message
}

private const val DOWNLOAD_TIMEOUT_PREFIX = "下载更新超时："
private const val DOWNLOAD_FAILED_PREFIX = "下载更新失败："
private const val CHECK_FAILED_PREFIX = "检查更新失败："
private const val OPEN_PERMISSION_SETTINGS_FAILED_PREFIX = "无法打开安装权限设置："
private const val PREPARE_INSTALL_FILE_FAILED_PREFIX = "无法准备安装文件："
private const val LAUNCH_INSTALLER_FAILED_PREFIX = "无法启动安装器："
private const val RETRY_LATER_DETAIL = "请稍后重试"
private const val GRANT_PERMISSION_MANUALLY_DETAIL = "请手动前往系统设置授权"
private const val HTTP_STATUS_PREFIX = "下载服务器返回 HTTP "
