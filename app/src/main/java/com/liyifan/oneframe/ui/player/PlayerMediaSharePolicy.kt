/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库
[OUTPUT]: 导出 PlayerMediaSharePolicy（按 URI scheme 区分网络直链与本地媒体的外部动作规则：isNetworkMediaUri、actionsForUri 与 PlayerMediaShareActions）
[POS]: ui/player 的媒体外部动作纯规则。PlayerScreenMediaCallbacks 与弹层操作区据此为网络直链提供「分享链接 / 在浏览器中打开」，为本地与 content URI 保留「分享文件 / 用其他应用打开」；不依赖 Android Intent，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

internal data class PlayerMediaShareActions(
    val isNetwork: Boolean,
    val shareFile: Boolean,
    val openExternally: Boolean,
    val shareLink: Boolean,
    val openInBrowser: Boolean,
)

internal object PlayerMediaSharePolicy {
    private const val HTTPS_SCHEME = "https://"
    private const val HTTP_SCHEME = "http://"

    /** 仅 http/https 直链视为网络媒体；content/file 与其余 scheme 均按本地媒体处理。 */
    fun isNetworkMediaUri(uri: String): Boolean {
        val trimmed = uri.trim()
        return trimmed.startsWith(HTTPS_SCHEME, ignoreCase = true) ||
            trimmed.startsWith(HTTP_SCHEME, ignoreCase = true)
    }

    fun actionsForUri(uri: String): PlayerMediaShareActions {
        val isNetwork = isNetworkMediaUri(uri)
        return PlayerMediaShareActions(
            isNetwork = isNetwork,
            shareFile = !isNetwork,
            openExternally = !isNetwork,
            shareLink = isNetwork,
            openInBrowser = isNetwork,
        )
    }
}
