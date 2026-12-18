/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库
[OUTPUT]: 导出 PlayerMediaSharePolicy（按 URI scheme 区分网络直链与本地媒体的外部动作规则：isNetworkMediaUri、actionsForUri、PlayerMediaShareActions、MediaShareUriKind 与 classifyMediaShareUri 判定文件分享 URI 是否需经 MediaStore 转换或拒绝）与 MediaStoreFileLookup、resolveMediaStoreFileLookup（把本地文件路径解析为 MediaStore 查询所需的 DISPLAY_NAME 与 RELATIVE_PATH）
[POS]: ui/player 的媒体外部动作纯规则。PlayerScreenMediaCallbacks 与弹层操作区据此为网络直链提供「分享链接 / 在浏览器中打开」，为本地与 content URI 保留「分享文件 / 用其他应用打开」；classifyMediaShareUri 判定 content:// 可直接分享、file:// 必须先经 MediaStore 转为 content://、其余 scheme 拒绝，供 PlayerMediaFileActions 避免向外暴露 file:// 触发 FileUriExposedException；resolveMediaStoreFileLookup 从 /storage、/sdcard 等存储根提取相对目录与文件名，供 Android 11+ 以 RELATIVE_PATH/DISPLAY_NAME 定位媒体条目。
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

internal enum class MediaShareUriKind {
    CONTENT,
    FILE,
    UNSUPPORTED,
}

internal object PlayerMediaSharePolicy {
    private const val HTTPS_SCHEME = "https://"
    private const val HTTP_SCHEME = "http://"
    private const val CONTENT_SCHEME = "content://"
    private const val FILE_SCHEME = "file://"

    /** 外部动作可携带的 URI 类型：仅 content:// 可直接放入 Intent，file:// 需转换为 content://。 */
    fun classifyMediaShareUri(uri: String): MediaShareUriKind {
        val trimmed = uri.trim()
        return when {
            trimmed.startsWith(CONTENT_SCHEME, ignoreCase = true) -> MediaShareUriKind.CONTENT
            trimmed.startsWith(FILE_SCHEME, ignoreCase = true) -> MediaShareUriKind.FILE
            else -> MediaShareUriKind.UNSUPPORTED
        }
    }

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


/** 本地文件在 MediaStore.Files 中用于定位的 DISPLAY_NAME 与 RELATIVE_PATH（目录以 / 结尾，根目录为空串）。 */
internal data class MediaStoreFileLookup(
    val displayName: String,
    val relativePath: String,
)

private val STORAGE_ROOT_PREFIXES = listOf(
    "/storage/emulated/0/",
    "/storage/self/primary/",
    "/sdcard/",
    "/mnt/sdcard/",
)
private val EXTERNAL_VOLUME_ROOT_REGEX = Regex("""^/storage/(?:emulated/\d+|[^/]+)/""")

/**
 * 将本地文件绝对路径解析为 MediaStore 查询键：
 * 支持 /storage/emulated/0/、/storage/<卷>/、/sdcard/、/mnt/sdcard/ 与 /storage/self/primary/ 根；
 * 非存储路径、空白路径、目录路径、含空段或 .. 段的路径返回 null。
 */
internal fun resolveMediaStoreFileLookup(path: String): MediaStoreFileLookup? {
    val trimmed = path.trim()
    if (trimmed.isEmpty()) return null
    val rootLength = STORAGE_ROOT_PREFIXES.firstOrNull { trimmed.startsWith(it) }?.length
        ?: EXTERNAL_VOLUME_ROOT_REGEX.find(trimmed)?.value?.length
        ?: return null
    val relative = trimmed.substring(rootLength)
    if (relative.isEmpty() || relative.endsWith("/")) return null
    val segments = relative.split('/')
    if (segments.any { it.isEmpty() || it == "." || it == ".." }) return null
    val displayName = segments.last()
    val directory = segments.dropLast(1).joinToString("/")
    val relativePath = if (directory.isEmpty()) "" else "$directory/"
    return MediaStoreFileLookup(displayName = displayName, relativePath = relativePath)
}
