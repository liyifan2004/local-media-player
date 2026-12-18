/*
[INPUT]: 依赖 Compose runtime、androidx.annotation.StringRes、ui.res.stringResource、R.string.update_error_* 与 update.UpdateErrorKind/UpdateUiState
[OUTPUT]: 导出可组合函数 localizedUpdateError(state)、localizedUpdateError(kind, detail, detailKind)、localizedUpdateErrorMessage(message，兼容旧调用原样返回) 与纯函数 updateErrorResourceId(kind)、resolveUpdateErrorDetail(detail, detailKind)
[POS]: ui/update 的更新错误本地化映射层。UpdatePrompt 只按 UpdateErrorKind 结构化枚举与 detailKind 选择 update_error_* 中英资源，空白与未知原始详情在界面统一回退为「请稍后重试」而不展示技术原文；不再按中文错误文案或固定前缀匹配。安装不兼容类错误资源使用中性友好文案，不含 untrusted 等技术细节。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liyifan.oneframe.R
import com.liyifan.oneframe.update.UpdateErrorKind
import com.liyifan.oneframe.update.UpdateUiState

/** 错误详情的结构化解析结果：按类型本地化、原样展示或回退「请稍后重试」。 */
internal sealed interface UpdateErrorDetail {
    data class Typed(val kind: UpdateErrorKind, val value: String?) : UpdateErrorDetail

    data class Raw(val text: String) : UpdateErrorDetail

    data object RetryLater : UpdateErrorDetail
}

/** 仅按结构化 detailKind 与空白判定选择详情映射，不解析中文文案。 */
internal fun resolveUpdateErrorDetail(
    detail: String?,
    detailKind: UpdateErrorKind?,
): UpdateErrorDetail = when {
    detailKind != null -> UpdateErrorDetail.Typed(detailKind, detail)
    detail.isNullOrBlank() -> UpdateErrorDetail.RetryLater
    else -> UpdateErrorDetail.Raw(detail)
}

@Composable
internal fun localizedUpdateError(state: UpdateUiState): String? {
    val kind = state.errorKind
    if (kind != null) {
        return localizedUpdateError(kind, state.errorDetail, state.errorDetailKind)
    }
    return state.errorMessage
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
): String = when (val resolved = resolveUpdateErrorDetail(detail, detailKind)) {
    is UpdateErrorDetail.Typed -> localizedUpdateError(
        kind = resolved.kind,
        detail = resolved.value,
        detailKind = null,
    )
    is UpdateErrorDetail.Raw -> stringResource(R.string.update_error_retry_later)
    UpdateErrorDetail.RetryLater -> stringResource(R.string.update_error_retry_later)
}

/** 兼容旧调用：不再按中文文案或前缀反推错误类型，原样返回消息。 */
@Composable
internal fun localizedUpdateErrorMessage(message: String): String = message
