/*
[INPUT]: 依赖 android.app.Activity、android.content.ActivityNotFoundException、android.content.ClipData、android.content.ContentResolver、android.content.ContentUris、android.content.Context、android.content.Intent、android.net.Uri、android.os.Build、android.provider.MediaStore；依赖 kotlinx.coroutines（Dispatchers、withContext）；依赖 R.string.player_share_media_file、player_share_link 与 player_open_externally 选择器标题资源、util.AppLog；依赖同包 markAppInitiatedExternalIntent、launchAppInitiatedExternalActivity 与 PlayerMediaSharePolicy（classifyMediaShareUri、resolveMediaStoreFileLookup）
[OUTPUT]: 导出 internal MediaFileActionOutcome（STARTED/NO_HANDLER/FAILED）、suspend launchShareMediaFile、suspend launchShareMediaFiles（单分段 ACTION_SEND / 多分段 ACTION_SEND_MULTIPLE）、suspend launchOpenMediaExternally、launchShareMediaLink、launchShareText 与 launchOpenUriInBrowser
[POS]: ui/player 的媒体外部动作工具。本地媒体分享（含录屏多分段 launchShareMediaFiles）/外部打开以挂起函数先经 resolveShareableMediaUri 净化：content:// 直接使用，file:// 经 resolveFileUriAsContentUri 以 withContext(Dispatchers.IO) 在 IO 线程查询 MediaStore 转为 content://（Android 10+ 以 DISPLAY_NAME 与 RELATIVE_PATH 定位，旧版本及未命中时回退 DATA 查询），挂起返回后再由调用方主线程构造 Intent 并启动，转换失败或其余 scheme 返回 FAILED，绝不把原始 file:// 写入 Intent 触发 FileUriExposedException；随后构造带读取授权与 ClipData 的选择器 Intent；网络直链以 ACTION_SEND text/plain 分享链接，并以仅带 data 的 ACTION_VIEW 交给浏览器（直接启动并捕获 ActivityNotFoundException，不依赖 resolveActivity 定位处理应用），不强制媒体 MIME；全部外部 Intent 经 markAppInitiatedExternalIntent 叠加 FLAG_ACTIVITY_NO_USER_ACTION，并经 launchAppInitiatedExternalActivity(suppressPause = false) 标记应用内主动启动：仅抑制自动画中画，不抑制后台暂停，避免分享/打开/浏览等单向跳转后关闭后台播放仍继续播放；标题经字符串资源本地化，不暂停播放、不触碰播放引擎状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.liyifan.oneframe.R
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class MediaFileActionOutcome {
    STARTED,
    NO_HANDLER,
    FAILED,
}

/**
 * 以 ACTION_SEND 分享媒体文件：type=mimeType、EXTRA_STREAM=uri、EXTRA_SUBJECT=subject，
 * 在目标 Intent 与选择器上声明 FLAG_GRANT_READ_URI_PERMISSION，并用 ClipData.newRawUri 传播授权。
 * 挂起函数：file:// 的 MediaStore 查询经 withContext(Dispatchers.IO) 执行，切换回调用方线程后构造并启动 Intent。
 */
internal suspend fun launchShareMediaFile(
    context: Context,
    activity: Activity?,
    uri: Uri,
    mimeType: String,
    subject: String,
): MediaFileActionOutcome {
    val shareableUri = resolveShareableMediaUri(context, uri) ?: return MediaFileActionOutcome.FAILED
    return launchShareMediaFileWithUri(context, activity, shareableUri, mimeType, subject)
}

/**
 * 以 ACTION_SEND / ACTION_SEND_MULTIPLE 分享一组媒体文件（如录屏分段）：
 * 单文件走 ACTION_SEND，多文件以 EXTRA_STREAM 列表与多条目 ClipData 传播读取授权；
 * 全部 URI 先经 resolveShareableMediaUri 净化，无可用 URI 返回 FAILED。选择器经应用内主动启动守卫。
 */
internal suspend fun launchShareMediaFiles(
    context: Context,
    activity: Activity?,
    uris: List<Uri>,
    mimeType: String,
    subject: String,
): MediaFileActionOutcome {
    val shareableUris = uris.mapNotNull { uri -> resolveShareableMediaUri(context, uri) }.distinct()
    if (shareableUris.isEmpty()) return MediaFileActionOutcome.FAILED
    if (shareableUris.size == 1) {
        return launchShareMediaFileWithUri(context, activity, shareableUris.single(), mimeType, subject)
    }
    return launchShareMediaFilesWithUris(context, activity, shareableUris, mimeType, subject)
}

private fun launchShareMediaFilesWithUris(
    context: Context,
    activity: Activity?,
    shareableUris: List<Uri>,
    mimeType: String,
    subject: String,
): MediaFileActionOutcome = runCatching {
    val clipData = ClipData.newRawUri(MEDIA_CLIP_LABEL, shareableUris.first()).apply {
        shareableUris.drop(1).forEach { uri -> addItem(ClipData.Item(uri)) }
    }
    val sendIntent = markAppInitiatedExternalIntent(
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(shareableUris))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            setClipData(clipData)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        },
    )
    val chooser = markAppInitiatedExternalIntent(
        Intent.createChooser(
            sendIntent,
            context.getString(R.string.player_share_media_file),
        ).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        },
    )
    if (startChooser(context, activity, chooser)) {
        MediaFileActionOutcome.STARTED
    } else {
        MediaFileActionOutcome.FAILED
    }
}.getOrElse { MediaFileActionOutcome.FAILED }

/**
 * 以 ACTION_VIEW 用其他应用打开媒体：setDataAndType(uri, mimeType) 并声明读取授权。
 * 挂起函数：file:// 的 MediaStore 查询经 withContext(Dispatchers.IO) 执行，切换回调用方线程后构造并启动 Intent。
 * 无可用处理应用返回 NO_HANDLER；启动失败返回 FAILED。
 */
internal suspend fun launchOpenMediaExternally(
    context: Context,
    activity: Activity?,
    uri: Uri,
    mimeType: String,
): MediaFileActionOutcome {
    val shareableUri = resolveShareableMediaUri(context, uri) ?: return MediaFileActionOutcome.FAILED
    return launchOpenMediaExternallyWithUri(context, activity, shareableUri, mimeType)
}

private fun launchShareMediaFileWithUri(
    context: Context,
    activity: Activity?,
    shareableUri: Uri,
    mimeType: String,
    subject: String,
): MediaFileActionOutcome = runCatching {
    val sendIntent = markAppInitiatedExternalIntent(
        Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, shareableUri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            clipData = ClipData.newRawUri(MEDIA_CLIP_LABEL, shareableUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        },
    )
    val chooser = markAppInitiatedExternalIntent(
        Intent.createChooser(
            sendIntent,
            context.getString(R.string.player_share_media_file),
        ).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        },
    )
    if (startChooser(context, activity, chooser)) {
        MediaFileActionOutcome.STARTED
    } else {
        MediaFileActionOutcome.FAILED
    }
}.getOrElse { MediaFileActionOutcome.FAILED }

private fun launchOpenMediaExternallyWithUri(
    context: Context,
    activity: Activity?,
    shareableUri: Uri,
    mimeType: String,
): MediaFileActionOutcome = runCatching {
    val viewIntent = markAppInitiatedExternalIntent(
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(shareableUri, mimeType)
            clipData = ClipData.newRawUri(MEDIA_CLIP_LABEL, shareableUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        },
    )
    if (viewIntent.resolveActivity(context.packageManager) == null) {
        MediaFileActionOutcome.NO_HANDLER
    } else {
        val chooser = markAppInitiatedExternalIntent(
            Intent.createChooser(
                viewIntent,
                context.getString(R.string.player_open_externally),
            ).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
        )
        if (startChooser(context, activity, chooser)) {
            MediaFileActionOutcome.STARTED
        } else {
            MediaFileActionOutcome.FAILED
        }
    }
}.getOrElse { error ->
    if (error is ActivityNotFoundException) {
        MediaFileActionOutcome.NO_HANDLER
    } else {
        MediaFileActionOutcome.FAILED
    }
}

/**
 * 将待分享 URI 净化为可安全授予读取权限的 content:// URI：
 * content:// 直接返回；file:// 经 ContentResolver 查询 MediaStore 映射为 content://；
 * 查询不到或不受支持 scheme 返回 null，调用方以 FAILED 结束而非向 Intent 写入 file://。
 */
private suspend fun resolveShareableMediaUri(context: Context, uri: Uri): Uri? {
    val raw = uri.toString().trim()
    return when (PlayerMediaSharePolicy.classifyMediaShareUri(raw)) {
        MediaShareUriKind.CONTENT -> uri.takeIf { !it.authority.isNullOrBlank() }
        MediaShareUriKind.FILE -> resolveFileUriAsContentUri(context, uri)
        MediaShareUriKind.UNSUPPORTED -> null
    }
}

private suspend fun resolveFileUriAsContentUri(context: Context, uri: Uri): Uri? =
    withContext(Dispatchers.IO) { resolveFileUriAsContentUriOnIo(context, uri) }

private fun resolveFileUriAsContentUriOnIo(context: Context, uri: Uri): Uri? {
    val path = uri.path?.takeIf { it.isNotBlank() } ?: return null
    return runCatching { queryFileMediaStoreContentUri(context, path) }
        .onFailure { error ->
            AppLog.w(TAG, "解析本地文件分享 URI 失败 path=$path", error)
        }
        .getOrNull()
}

@Suppress("DEPRECATION")
private fun queryFileMediaStoreContentUri(context: Context, path: String): Uri? {
    val collection = MediaStore.Files.getContentUri(MEDIA_STORE_EXTERNAL_VOLUME)
    val lookup = resolveMediaStoreFileLookup(path)
    val idOnAndroidQOrNewer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && lookup != null) {
        queryMediaStoreId(
            context = context,
            collection = collection,
            selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND " +
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ?",
            selectionArgs = arrayOf(lookup.displayName, lookup.relativePath),
        )
    } else {
        null
    }
    val id = idOnAndroidQOrNewer ?: runCatching {
        queryMediaStoreId(
            context = context,
            collection = collection,
            selection = "${MediaStore.MediaColumns.DATA} = ?",
            selectionArgs = arrayOf(path),
        )
    }.getOrNull()
    return id?.let { ContentUris.withAppendedId(collection, it) }
}

private fun queryMediaStoreId(
    context: Context,
    collection: Uri,
    selection: String,
    selectionArgs: Array<String>,
): Long? = context.contentResolver.query(
    collection,
    arrayOf(MediaStore.MediaColumns._ID),
    selection,
    selectionArgs,
    null,
)?.use { cursor ->
    if (cursor.moveToFirst()) cursor.getLong(0) else null
}

/**
 * 以 ACTION_SEND text/plain 分享网络媒体直链本身：EXTRA_TEXT=uri、EXTRA_SUBJECT=subject，不附带
 * 文件流与读取授权标志，避免接收方把 HTTPS 地址当作本地文件读取。
 */
internal fun launchShareMediaLink(
    context: Context,
    activity: Activity?,
    uri: Uri,
    subject: String,
): MediaFileActionOutcome = runCatching {
    val sendIntent = markAppInitiatedExternalIntent(
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, uri.toString())
            putExtra(Intent.EXTRA_SUBJECT, subject)
        },
    )
    val chooser = markAppInitiatedExternalIntent(
        Intent.createChooser(
            sendIntent,
            context.getString(R.string.player_share_link),
        ),
    )
    if (startChooser(context, activity, chooser)) {
        MediaFileActionOutcome.STARTED
    } else {
        MediaFileActionOutcome.FAILED
    }
}.getOrElse { MediaFileActionOutcome.FAILED }

/** 以 ACTION_SEND text/plain 分享本地生成的纯文本（如分享时间点），经选择器交给目标应用。 */
internal fun launchShareText(
    context: Context,
    activity: Activity?,
    text: String,
    subject: String,
    chooserTitle: String,
): MediaFileActionOutcome = runCatching {
    val sendIntent = markAppInitiatedExternalIntent(
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, subject)
        },
    )
    val chooser = markAppInitiatedExternalIntent(Intent.createChooser(sendIntent, chooserTitle))
    if (startChooser(context, activity, chooser)) {
        MediaFileActionOutcome.STARTED
    } else {
        MediaFileActionOutcome.FAILED
    }
}.getOrElse { MediaFileActionOutcome.FAILED }

/**
 * 以 ACTION_VIEW 仅携带 data URI 打开网络直链（交给系统浏览器），不设置媒体 MIME 与读取授权。
 * 无可用处理应用返回 NO_HANDLER；启动失败返回 FAILED。
 */
internal fun launchOpenUriInBrowser(
    context: Context,
    activity: Activity?,
    uri: Uri,
): MediaFileActionOutcome {
    val viewIntent = markAppInitiatedExternalIntent(Intent(Intent.ACTION_VIEW, uri))
    val launchContext: Context = activity ?: context
    if (activity == null) {
        viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val hasHandler = runCatching {
        viewIntent.resolveActivity(context.packageManager) != null
    }.getOrDefault(false)
    if (!hasHandler) return MediaFileActionOutcome.NO_HANDLER
    val started = launchAppInitiatedExternalActivity(suppressPause = false) {
        launchContext.startActivity(viewIntent)
    }
    return if (started) {
        MediaFileActionOutcome.STARTED
    } else {
        MediaFileActionOutcome.FAILED
    }
}

private const val MEDIA_CLIP_LABEL = "media"
private const val TAG = "PlayerMediaFileActions"
private const val MEDIA_STORE_EXTERNAL_VOLUME = "external"

private fun startChooser(context: Context, activity: Activity?, chooser: Intent): Boolean {
    val launchContext: Context = activity ?: context
    val prepared = markAppInitiatedExternalIntent(chooser)
    if (activity == null) {
        prepared.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return launchAppInitiatedExternalActivity(suppressPause = false) {
        launchContext.startActivity(prepared)
    }
}
