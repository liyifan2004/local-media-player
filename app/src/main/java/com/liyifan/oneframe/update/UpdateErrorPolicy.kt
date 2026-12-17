/*
[INPUT]: 依赖 java.io.IOException、java.net（ConnectException、SocketTimeoutException、UnknownHostException）与同包 UpdateErrorKind
[OUTPUT]: 导出 UpdateCheckFailure 与 UpdateErrorPolicy（classifyCheckFailure 将检查异常归类为错误类型/中文模板文案/原始详情与是否可重试；未映射异常不再把原始异常 message 拼入主文案）
[POS]: update 包的更新检查错误归类纯规则。UpdateManager 用它将网络/超时/连接与其他检查异常映射为结构化 UpdateUiState 错误，并按 retryable 决定后台检查返回 RETRY 或 FAILURE；不依赖 Android。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class UpdateCheckFailure(
    val kind: UpdateErrorKind,
    val message: String,
    val detail: String?,
    val detailKind: UpdateErrorKind?,
    val retryable: Boolean,
)

object UpdateErrorPolicy {
    fun classifyCheckFailure(error: Exception): UpdateCheckFailure = when (error) {
        is UnknownHostException -> UpdateCheckFailure(
            kind = UpdateErrorKind.NETWORK_UNAVAILABLE,
            message = "网络不可用，请检查网络后重试",
            detail = null,
            detailKind = null,
            retryable = true,
        )
        is SocketTimeoutException -> UpdateCheckFailure(
            kind = UpdateErrorKind.CHECK_TIMEOUT,
            message = "检查更新超时，请稍后重试",
            detail = null,
            detailKind = null,
            retryable = true,
        )
        is ConnectException -> UpdateCheckFailure(
            kind = UpdateErrorKind.CONNECT_SERVER_FAILED,
            message = "无法连接更新服务器",
            detail = null,
            detailKind = null,
            retryable = true,
        )
        is IOException -> UpdateCheckFailure(
            kind = UpdateErrorKind.CHECK_FAILED,
            message = "检查更新失败，请检查网络后重试",
            detail = error.message,
            detailKind = UpdateErrorKind.RETRY_LATER,
            retryable = false,
        )
        else -> UpdateCheckFailure(
            kind = UpdateErrorKind.CHECK_FAILED,
            message = "检查更新失败，请稍后重试",
            detail = error.message,
            detailKind = UpdateErrorKind.RETRY_LATER,
            retryable = false,
        )
    }
}
