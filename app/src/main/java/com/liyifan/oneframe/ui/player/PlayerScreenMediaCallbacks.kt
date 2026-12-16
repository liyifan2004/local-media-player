/*
[INPUT]: 依赖 android.app.Activity、android.content.Context、android.content.Intent、android.net.Uri、Compose 图标（OpenInNew、PhotoCamera、Share）、Media3 PlayerView/UnstableApi、kotlinx.coroutines CoroutineScope、data.MediaItemEntity、domain（MediaFileSharePolicy、MediaType）、R.string.player_capture_*、player_hud_* 与 player_share_position 资源与同包 PlayerCapture/CaptureResult、PlayerHud、PlayerScreenState、PlayerShareText、MediaFileActionOutcome、launchShareMediaFile、launchOpenMediaExternally
[OUTPUT]: 导出 internal capturePlayerFrame、sharePlaybackPosition、shareMediaFile、openMediaExternally 动作函数（失败经 showHud 弹对应 HUD）
[POS]: ui/player 的播放页媒体动作回调集合。PlayerScreen 在组合内把上下文、当前条目、PlayerView 与 showHud 绑定为「保存当前画面」「分享播放时间点」「分享文件」「用其他应用打开」四个回调，函数体从播放页抽出、行为不变；分享正文/主题、失败 HUD 与选择器标题均经 PlayerShareText 与字符串资源按当前语言生成；不持有状态、不触碰播放引擎。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Share
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.MediaFileSharePolicy
import com.liyifan.oneframe.domain.MediaType
import kotlinx.coroutines.CoroutineScope

@androidx.annotation.OptIn(UnstableApi::class)
internal fun capturePlayerFrame(
    context: Context,
    playerView: PlayerView?,
    title: String,
    ui: PlayerScreenState,
    scope: CoroutineScope,
    showHud: (PlayerHud) -> Unit,
) {
    if (ui.isCapturing) return
    if (playerView == null) {
        showHud(
            PlayerHud(
                Icons.Rounded.PhotoCamera,
                context.getString(R.string.player_capture_unavailable),
            ),
        )
        return
    }
    ui.isCapturing = true
    PlayerCapture.captureFrame(
        context = context,
        playerView = playerView,
        title = title,
        scope = scope,
        onResult = { result ->
            ui.isCapturing = false
            val message = when (result) {
                is CaptureResult.Success -> result.message
                is CaptureResult.Failure -> result.message
            }
            showHud(PlayerHud(Icons.Rounded.PhotoCamera, message))
        },
    )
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
                Icons.Rounded.Share,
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
) {
    val uri = Uri.parse(item.uri)
    val mimeType = resolveMediaMimeType(context, uri, item.mediaType)
    val subject = PlayerShareText.buildShareFileSubject(context, item.title, item.fileName)
    val outcome = launchShareMediaFile(context, activity, uri, mimeType, subject)
    if (outcome == MediaFileActionOutcome.FAILED) {
        showHud(
            PlayerHud(
                Icons.Rounded.Share,
                context.getString(R.string.player_hud_share_file_failed),
            ),
        )
    }
}

internal fun openMediaExternally(
    context: Context,
    activity: Activity?,
    item: MediaItemEntity,
    showHud: (PlayerHud) -> Unit,
) {
    val uri = Uri.parse(item.uri)
    val mimeType = resolveMediaMimeType(context, uri, item.mediaType)
    when (val outcome = launchOpenMediaExternally(context, activity, uri, mimeType)) {
        MediaFileActionOutcome.STARTED -> Unit
        MediaFileActionOutcome.NO_HANDLER -> showHud(
            PlayerHud(
                Icons.AutoMirrored.Rounded.OpenInNew,
                context.getString(R.string.player_hud_no_app_open),
            ),
        )
        MediaFileActionOutcome.FAILED -> showHud(
            PlayerHud(
                Icons.AutoMirrored.Rounded.OpenInNew,
                context.getString(R.string.player_hud_open_failed),
            ),
        )
    }
}

private fun resolveMediaMimeType(context: Context, uri: Uri, mediaType: MediaType): String {
    val detectedMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    return MediaFileSharePolicy.resolveMimeType(detectedMime, mediaType)
}
