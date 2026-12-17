/*
[INPUT]: 依赖同包 DynamicShortcutPolicy（deepLinkFor）与 ExternalFilePolicy（isSupportedIncomingUri）；仅使用 Kotlin 标准库
[OUTPUT]: 导出 PlayerLaunchRoute（LibraryMedia / ExternalMedia / AppHome 密封路由）与 PlayerLaunchRoutePolicy（resolve、sessionActivityDeepLink、deepLinkForLibraryMedia、mediaIdFromPlayerString）
[POS]: domain 层的挂件/磁贴回退打开页面路由纯规则。优先把库内正 mediaId 解析为 oneframe://player/{mediaId} 深链以保留续播与库内队列；mediaId 为 null 或外部媒体（≤0）时才回退携带受支持外部 URI，均无则打开首页。sessionActivityDeepLink 为 MediaSession 通知提供可路由目标：正 id 走库内深链，外部媒体或空 id 走会话播放页深链，通知点击总能回到播放页。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

sealed interface PlayerLaunchRoute {
    /** 库内媒体深链：oneframe://player/{mediaId}。 */
    data class LibraryMedia(val mediaId: Long) : PlayerLaunchRoute

    /** 外部媒体 URI：交给 MainActivity 外部媒体入口。 */
    data class ExternalMedia(val uri: String) : PlayerLaunchRoute

    /** 无目标媒体：打开应用首页。 */
    data object AppHome : PlayerLaunchRoute
}

object PlayerLaunchRoutePolicy {
    /**
     * 解析回退打开页面的路由：正 mediaId 优先深链；否则取受支持的外部 URI；均无则首页。
     * 外部媒体使用负值媒体 id（或缺失），因此不会误走库内深链而丢失外部媒体交接。
     */
    fun resolve(mediaId: Long?, mediaUri: String?): PlayerLaunchRoute {
        if (mediaId != null && mediaId > 0L) {
            return PlayerLaunchRoute.LibraryMedia(mediaId)
        }
        val supportedUri = mediaUri?.takeIf { ExternalFilePolicy.isSupportedIncomingUri(it) }
        return if (supportedUri != null) {
            PlayerLaunchRoute.ExternalMedia(supportedUri)
        } else {
            PlayerLaunchRoute.AppHome
        }
    }

    /** 库内媒体深链字符串；非法 id 返回 null。 */
    fun deepLinkForLibraryMedia(mediaId: Long): String? =
        DynamicShortcutPolicy.deepLinkFor(mediaId)

    /**
     * MediaSession 通知点击目标：正库内 id 使用 oneframe://player/{id} 保留续播；
     * null、零或外部媒体（负值 id / 网络媒体）使用 oneframe://player/external 回到栈顶播放页。
     */
    fun sessionActivityDeepLink(mediaId: Long?): String =
        if (mediaId != null && mediaId > 0L) {
            deepLinkForLibraryMedia(mediaId) ?: DeepLinkPolicy.playerSessionDeepLink()
        } else {
            DeepLinkPolicy.playerSessionDeepLink()
        }

    /** 从播放器 MediaItem.mediaId 字符串解析库内正 id；负值外部媒体 id、空串与非法值返回 null。 */
    fun mediaIdFromPlayerString(raw: String?): Long? =
        raw?.toLongOrNull()?.takeIf { it > 0L }
}
