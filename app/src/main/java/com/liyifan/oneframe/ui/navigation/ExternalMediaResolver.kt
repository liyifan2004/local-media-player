/*
[INPUT]: 依赖 android.content.Context、android.net.Uri、android.provider.OpenableColumns、android.widget.Toast、kotlinx.coroutines（Dispatchers、withContext）、androidx.navigation.NavHostController、R.string/R.plurals 的 external_media_unsupported/external_media_no_progress/external_media_ignored_format/external_media_dropped_over_limit_format/media_fallback_* 资源；依赖 domain.ExternalFilePolicy、ui.player（EXTERNAL_MEDIA_ID、ExternalMediaHandoff、ExternalMediaItem、ExternalMediaRequest）、同包 PendingExternalMedia/Routes
[OUTPUT]: 导出 internal suspend openIncomingExternalMedia、internal ExternalMediaResolution/resolveExternalMediaItemsWithFailures、internal ExternalMediaLimitNotice/resolveExternalMediaLimitNotice、internal resolveExternalMediaItems 与 internal isGenericMimeType
[POS]: ui/navigation 的外部媒体意图解析适配层。AppNavHost 消费 PendingExternalMedia 时调用；按 ExternalFilePolicy 过滤受支持 URI，在 IO 线程查询 displayName 与 MIME 并解析为 ExternalMediaItem 列表，过滤 application/octet-stream 与通配 MIME 等通用 MIME 后回退到意图 MIME 或由扩展名推断；resolveExternalMediaLimitNotice 汇总格式忽略数与超出单次上限截断数，部分成功时经中英复数资源合并为单个 Toast 告知用户避免重复弹两次；解析完成后以 Dispatchers.Main.immediate 切回主线程写入一次性交接并展示 Toast，若当前在播放页先 popBackStack，再经同包 navigateToPlayerPreservingFolder 重建播放页（返回栈含 FOLDER 时 popUpTo(FOLDER) 保留目录下层栈，否则 popUpTo(HOME)），避免外部媒体替换播放页清空目录返回栈并确保 NavController 在主线程调用。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.navigation.NavHostController
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.ExternalFilePolicy
import com.liyifan.oneframe.ui.player.EXTERNAL_MEDIA_ID
import com.liyifan.oneframe.ui.player.ExternalMediaHandoff
import com.liyifan.oneframe.ui.player.ExternalMediaItem
import com.liyifan.oneframe.ui.player.ExternalMediaRequest
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 解析外部媒体意图：后台按顺序查询每个 URI 的 displayName 与 MIME，整队列写入一次性交接后重建播放页消费。 */
internal suspend fun openIncomingExternalMedia(
    pending: PendingExternalMedia,
    context: Context,
    navController: NavHostController,
) {
    val supportedUris = ExternalFilePolicy.supportedIncomingUris(pending.uris)
    if (supportedUris.isEmpty()) {
        withContext(Dispatchers.Main.immediate) {
            Toast.makeText(context, R.string.external_media_unsupported, Toast.LENGTH_SHORT).show()
        }
        return
    }
    val resolution = withContext(Dispatchers.IO) {
        resolveExternalMediaItemsWithFailures(
            context = context,
            pendingMimeType = pending.mimeType,
            uriStrings = supportedUris,
        )
    }
    val items = resolution.items
    withContext(Dispatchers.Main.immediate) {
        if (items.isEmpty()) {
            Toast.makeText(context, R.string.external_media_unsupported, Toast.LENGTH_SHORT).show()
            return@withContext
        }
        val limitNotice = resolveExternalMediaLimitNotice(
            pending = pending,
            supportedCount = supportedUris.size,
            failedCount = resolution.failedCount,
        )
        val limitMessages = buildList {
            if (limitNotice.ignoredCount > 0) {
                add(
                    context.resources.getQuantityString(
                        R.plurals.external_media_ignored_format,
                        limitNotice.ignoredCount,
                        limitNotice.ignoredCount,
                    ),
                )
            }
            if (limitNotice.droppedCount > 0) {
                add(
                    context.resources.getQuantityString(
                        R.plurals.external_media_dropped_over_limit_format,
                        limitNotice.droppedCount,
                        limitNotice.droppedCount,
                    ),
                )
            }
        }
        if (limitMessages.isNotEmpty()) {
            Toast.makeText(context, limitMessages.joinToString("\n"), Toast.LENGTH_LONG).show()
        }
        ExternalMediaHandoff.set(
            ExternalMediaRequest(
                items = items,
                startIndex = 0,
            ),
        )
        // 当前已在播放页时先出栈，再经保留目录的导航助手重建播放页，确保新建 ViewModel 消费本次交接。
        if (navController.currentDestination?.route == Routes.PLAYER) {
            navController.popBackStack()
        }
        navigateToPlayerPreservingFolder(navController, EXTERNAL_MEDIA_ID)
        Toast.makeText(context, R.string.external_media_no_progress, Toast.LENGTH_LONG).show()
    }
}

/** 外部媒体打开时的忽略统计：格式不支持/读取失败数与被单次上限截断的数量。 */
internal data class ExternalMediaLimitNotice(
    val ignoredCount: Int,
    val droppedCount: Int,
)

/** 汇总外部媒体限制提示数量：格式忽略数含不支持的 URI 与查询失败条目，截断数取非负值。 */
internal fun resolveExternalMediaLimitNotice(
    pending: PendingExternalMedia,
    supportedCount: Int,
    failedCount: Int,
): ExternalMediaLimitNotice = ExternalMediaLimitNotice(
    ignoredCount = (pending.uris.size - supportedCount).coerceAtLeast(0) +
        failedCount.coerceAtLeast(0),
    droppedCount = pending.droppedCount.coerceAtLeast(0),
)

/** 外部 URI 批量解析结果：成功条目与因查询/解析失败被忽略的条目数。 */
internal data class ExternalMediaResolution(
    val items: List<ExternalMediaItem>,
    val failedCount: Int,
)

/** 批量解析外部 URI；单条查询失败时跳过该条并计数，不阻塞其余条目。 */
internal fun resolveExternalMediaItemsWithFailures(
    context: Context,
    pendingMimeType: String?,
    uriStrings: List<String>,
): ExternalMediaResolution {
    val items = mutableListOf<ExternalMediaItem>()
    var failedCount = 0
    uriStrings.forEach { uriString ->
        val resolved = runCatching {
            resolveExternalMediaItem(context, pendingMimeType, uriString)
        }.getOrNull()
        if (resolved != null) {
            items += resolved
        } else {
            failedCount++
        }
    }
    return ExternalMediaResolution(items = items, failedCount = failedCount)
}

/** 批量解析外部 URI 的兼容入口，只返回成功条目。 */
internal fun resolveExternalMediaItems(
    context: Context,
    pendingMimeType: String?,
    uriStrings: List<String>,
): List<ExternalMediaItem> = resolveExternalMediaItemsWithFailures(
    context = context,
    pendingMimeType = pendingMimeType,
    uriStrings = uriStrings,
).items

internal fun resolveExternalMediaItem(
    context: Context,
    pendingMimeType: String?,
    uriString: String,
): ExternalMediaItem {
    val uri = Uri.parse(uriString)
    val displayName = queryDisplayName(context, uri)
    val resolverMime = queryMimeType(context, uri)
    val mimeType = resolverMime?.takeIf { it.isNotBlank() && !isGenericMimeType(it) }
        ?: pendingMimeType?.takeIf { it.isNotBlank() && !isGenericMimeType(it) }
        ?: resolverMime
    val mediaType = ExternalFilePolicy.mediaTypeFromMime(
        mimeType = mimeType,
        fallbackTitle = displayName,
        uri = uriString,
    )
    val title = ExternalFilePolicy.displayTitleFromUri(
        uriString = uriString,
        displayName = displayName,
        fallbackType = mediaType,
        fallbackTitle = context.getString(R.string.media_fallback_untitled),
        sharedFallbackTitle = context.getString(R.string.media_fallback_shared),
    )
    return ExternalMediaItem(
        uri = uriString,
        title = title,
        mediaType = mediaType,
    )
}

private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null,
    )?.use { cursor ->
        if (!cursor.moveToFirst()) return@use null
        val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (columnIndex >= 0) cursor.getString(columnIndex) else null
    }
}.getOrNull()

private fun queryMimeType(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.getType(uri)
}.getOrNull()

internal fun isGenericMimeType(mimeType: String): Boolean {
    val normalized = mimeType
        .substringBefore(';')
        .trim()
        .lowercase(Locale.ROOT)
    return normalized.isEmpty() ||
        normalized == "application/octet-stream" ||
        normalized == "*/*"
}
