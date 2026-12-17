/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库与 java.util.Locale
[OUTPUT]: 导出 PlaybackTransportPolicy（isRemoteUri、网络连接/读取超时常量、网络加载重试次数与起播/最大缓冲阈值常量）
[POS]: domain 层的播放传输纯规则。PlaybackEngine 用它判定网络 URI 以切换 WifiLock 唤醒模式、配置 HTTP 数据源超时/重试与 ExoPlayer 缓冲阈值；不依赖 Android，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.util.Locale

object PlaybackTransportPolicy {
    const val NETWORK_CONNECT_TIMEOUT_MS: Int = 15_000
    const val NETWORK_READ_TIMEOUT_MS: Int = 30_000
    const val NETWORK_LOAD_ERROR_RETRY_COUNT: Int = 3
    const val LOAD_CONTROL_MIN_BUFFER_MS: Int = 15_000
    const val LOAD_CONTROL_MAX_BUFFER_MS: Int = 50_000
    const val LOAD_CONTROL_BUFFER_FOR_PLAYBACK_MS: Int = 2_500
    const val LOAD_CONTROL_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS: Int = 5_000

    private val LOCAL_SCHEMES: Set<String> = setOf("content", "file", "android.resource")

    /** 仅 HTTP/HTTPS 视为网络传输；content、file、应用资源与裸路径均按本地媒体处理。 */
    fun isRemoteUri(uri: String?): Boolean {
        if (uri.isNullOrBlank()) return false
        val scheme = uri.trim().substringBefore(':', missingDelimiterValue = "")
            .lowercase(Locale.ROOT)
        if (scheme.isEmpty() || scheme in LOCAL_SCHEMES) return false
        return scheme == "http" || scheme == "https"
    }
}
