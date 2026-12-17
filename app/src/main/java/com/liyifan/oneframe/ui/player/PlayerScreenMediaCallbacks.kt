/*
[INPUT]: 依赖 android.app.Activity、android.content.Context、android.content.Intent、android.net.Uri、Compose 图标（OpenInNew、PhotoCamera、Share）、Media3 PlayerView/UnstableApi、kotlinx.coroutines CoroutineScope、data.MediaItemEntity、domain（MediaFileSharePolicy、MediaType）、R.string.player_capture_*、player_hud_*、player_share_position 资源与同包 PlayerCapture/CaptureResult、PlayerHud、PlayerScreenState、PlayerShareText、PlayerMediaSharePolicy、MediaFileActionOutcome、launchShareMediaFile、launchOpenMediaExternally、launchShareMediaLink、launchOpenUriInBrowser
[OUTPUT]: 导出 internal capturePlayerFrame（成功可回调 onSuccess，失败 HUD）、shareCapturedImage、sharePlaybackPosition、shareMediaFile、openMediaExternally 动作函数
[POS]: ui/player 的播放页媒体动作回调集合。PlayerScreen 绑定上下文、当前条目、PlayerView 与 showHud 为截图、截图分享、分享时间点、分享文件与外部打开回调；经历 PlayerMediaSharePolicy 将网络直链分流为「分享链接」与「浏览器打开」，本地媒体的 ContentResolver.getType 查询下沉 Dispatchers.IO 后再回主线程启动分享/打开与 HUD 提示；截图占用经 PlayerScreenState.setCapturing 更新；成功结果交由播放页 Snackbar 呈现分享下一步；不持有长期状态、不触碰播放引擎。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.MediaFileSharePolicy
import com.liyifan.oneframe.domain.MediaType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@androidx.annotation.OptIn(UnstableApi::class)
internal fun capturePlayerFrame(
    context: Context,
    playerView: PlayerView?,
    title: String,
    ui: PlayerScreenState,
    scope: CoroutineScope,
    showHud: (PlayerHud) -> Unit,
    onSuccess: ((CaptureResult.Success) -> Unit)? = null,
) {
    if (ui.isCapturing) return
    if (playerView == null) {
        showHud(
            PlayerHud(
                AppIcons.PhotoCamera,
                context.getString(R.string.player_capture_unavailable),
            ),
        )
        return
    }
    ui.applyCapturing(true)
    PlayerCapture.captureFrame(
        context = context,
        playerView = playerView,
        title = title,
        scope = scope,
        onResult = { result ->
            ui.applyCapturing(false)
            when (result) {
                is CaptureResult.Success -> {
                    if (onSuccess != null) {
                        onSuccess(result)
                    } else {
                        showHud(PlayerHud(AppIcons.PhotoCamera, result.message))
                    }
                }
                is CaptureResult.Failure -> {
                    showHud(PlayerHud(AppIcons.PhotoCamera, result.message))
                }
            }
        },
    )
}

internal fun shareCapturedImage(
    context: Context,
    activity: Activity?,
    uri: Uri,
    showHud: (PlayerHud) -> Unit,
) {
    val subject = context.getString(R.string.player_capture_share_subject)
    val outcome = launchShareMediaFile(
        context = context,
        activity = activity,
        uri = uri,
        mimeType = "image/png",
        subject = subject,
    )
    if (outcome == MediaFileActionOutcome.FAILED) {
        showHud(
            PlayerHud(
                AppIcons.Share,
                context.getString(R.string.player_hud_share_failed_open),
            ),
        )
    }
}

internal fun sharePlaybackPosition(
    context: Context,
    activity: Activity?,
    item: MediaItemEntity,
    positionMs: Long,
    durationMs: Long,
    showHud: (PlayerHud) -> Unit,
) {
    val shareTitle = item.title
    val shareFileName = item.fileName
    val shareDurationMs = durationMs.takeIf { it > 0L } ?: item.durationMs
    val shareText = PlayerShareText.buildSharePositionBody(
        context = context,
        title = shareTitle,
        fileName = shareFileName,
        relativePath = item.relativePath,
        positionMs = positionMs,
        durationMs = shareDurationMs,
    )
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
        putExtra(
            Intent.EXTRA_SUBJECT,
            PlayerShareText.buildSharePositionSubject(context, shareTitle, shareFileName),
        )
    }
    val chooser = Intent.createChooser(
        sendIntent,
        context.getString(R.string.player_share_position),
    )
    val shareContext: Context = activity ?: context
    if (activity == null) {
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val result = runCatching { shareContext.startActivity(chooser) }
    if (result.isFailure) {
        showHud(
            PlayerHud(
                AppIcons.Share,
                context.getString(R.string.player_hud_share_failed_open),
            ),
        )
    }
}

internal fun shareMediaFile(
    context: Context,
    activity: Activity?,
    item: MediaItemEntity,
    showHud: (PlayerHud) -> Unit,
    scope: CoroutineScope,
) {
    val uri = Uri.parse(item.uri)
    if (PlayerMediaSharePolicy.isNetworkMediaUri(item.uri)) {
        val subject = PlayerShareText.buildShareFileSubject(context, item.title, item.fileName)
        val outcome = launchShareMediaLink(context, activity, uri, subject)
        if (outcome == MediaFileActionOutcome.FAILED) {
            showHud(
                PlayerHud(
                    AppIcons.Share,
                    context.getString(R.string.player_hud_share_link_failed),
                ),
            )
        }
        return
    }
    scope.launch {
        val mimeType = withContext(Dispatchers.IO) {
            resolveMediaMimeType(context, uri, item.mediaType)
        }
        val subject = PlayerShareText.buildShareFileSubject(context, item.title, item.fileName)
        val outcome = launchShareMediaFile(context, activity, uri, mimeType, subject)
        if (outcome == MediaFileActionOutcome.FAILED) {
            showHud(
                PlayerHud(
                    AppIcons.Share,
                    context.getString(R.string.player_hud_share_file_failed),
                ),
            )
        }
    }
}

internal fun openMediaExternally(
    context: Context,
    activity: Activity?,
    item: MediaItemEntity,
    showHud: (PlayerHud) -> Unit,
    scope: CoroutineScope,
) {
    val uri = Uri.parse(item.uri)
    if (PlayerMediaSharePolicy.isNetworkMediaUri(item.uri)) {
        when (launchOpenUriInBrowser(context, activity, uri)) {
            MediaFileActionOutcome.STARTED -> Unit
            MediaFileActionOutcome.NO_HANDLER -> showHud(
                PlayerHud(
                    AppIcons.OpenInNew,
                    context.getString(R.string.player_hud_no_browser),
                ),
            )
            MediaFileActionOutcome.FAILED -> showHud(
                PlayerHud(
                    AppIcons.OpenInNew,
                    context.getString(R.string.player_hud_open_browser_failed),
                ),
            )
        }
        return
    }
    scope.launch {
        val mimeType = withContext(Dispatchers.IO) {
            resolveMediaMimeType(context, uri, item.mediaType)
        }
        when (val outcome = launchOpenMediaExternally(context, activity, uri, mimeType)) {
            MediaFileActionOutcome.STARTED -> Unit
            MediaFileActionOutcome.NO_HANDLER -> showHud(
                PlayerHud(
                    AppIcons.OpenInNew,
                    context.getString(R.string.player_hud_no_app_open),
                ),
            )
            MediaFileActionOutcome.FAILED -> showHud(
                PlayerHud(
                    AppIcons.OpenInNew,
                    context.getString(R.string.player_hud_open_failed),
                ),
            )
        }
    }
}

private fun resolveMediaMimeType(context: Context, uri: Uri, mediaType: MediaType): String {
    val detectedMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    return MediaFileSharePolicy.resolveMimeType(detectedMime, mediaType)
}
