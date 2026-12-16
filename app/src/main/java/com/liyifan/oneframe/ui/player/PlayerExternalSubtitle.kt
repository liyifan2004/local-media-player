/*
[INPUT]: 依赖 android.content.Context/Intent、android.net.Uri、android.provider.OpenableColumns、activity-result（OpenDocument）、Compose runtime（Composable、remember、rememberCoroutineScope、rememberUpdatedState、mutableStateOf）与 LocalContext、Material3 图标 Subtitles、Media3 Player；依赖 domain（SubtitleFilePolicy、SubtitleAssociation）、data.SubtitleAssociationStore、playback.PlaybackEngine、R.string.player_hud_subtitle_* 资源、kotlinx.coroutines（CoroutineScope、Dispatchers、currentCoroutineContext、isActive、launch、withContext）；依赖同包 PlayerHud
[OUTPUT]: 导出 PlayerExternalSubtitleController 与 rememberPlayerExternalSubtitle 可组合函数
[POS]: ui/player 的外挂字幕控制器。PlayerScreen 创建它并把选择文件、移除、切集清理与按条目仅一次的自动恢复委托给它；控制器经 OpenDocument 选择字幕、按 SubtitleFilePolicy 推断类型与标签、takePersistableUriPermission、IO 线程校验可读并附加字幕、经 SubtitleAssociationStore 持久化关联，失败经 HUD 回调提示（文案经 Context 取自字符串资源）；标签状态持有在控制器内。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.Player
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.SubtitleAssociationStore
import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.domain.SubtitleFilePolicy
import com.liyifan.oneframe.playback.PlaybackEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
internal class PlayerExternalSubtitleController internal constructor(
    private val context: Context,
    private val engine: PlaybackEngine,
    private val player: Player,
    private val subtitleStore: SubtitleAssociationStore,
    private val coroutineScope: CoroutineScope,
    private val showHud: (PlayerHud) -> Unit,
) {
    var label by mutableStateOf<String?>(null)
        private set
    private var restoreHandledItemId by mutableStateOf<Long?>(null)
    private var pickerLauncher: (() -> Unit)? = null

    fun pickFile() {
        pickerLauncher?.invoke()
    }

    internal fun setPickerLauncher(launcher: () -> Unit) {
        pickerLauncher = launcher
    }

    suspend fun resetForItem() {
        runCatching { engine.clearExternalSubtitle() }
        label = null
        restoreHandledItemId = null
    }

    internal fun onDocumentPicked(uri: Uri, mediaUri: String) {
        val pickedName = resolveDocumentName(context, uri)
        val mimeType = SubtitleFilePolicy.inferMimeType(pickedName)
        if (mimeType == null) {
            showHud(
                PlayerHud(
                    Icons.Rounded.Subtitles,
                    context.getString(R.string.player_hud_subtitle_unsupported),
                ),
            )
            return
        }
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val language = SubtitleFilePolicy.inferLanguage(pickedName)
        val subtitleLabel = SubtitleFilePolicy.displayLabel(pickedName, language)
        coroutineScope.launch {
            val readable = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { true } ?: false
                }.getOrDefault(false)
            }
            if (!readable) {
                showHud(
                    PlayerHud(
                        Icons.Rounded.Subtitles,
                        context.getString(R.string.player_hud_subtitle_unreadable),
                    ),
                )
                return@launch
            }
            val attached = runCatching {
                check(player.currentMediaItem != null) { "没有正在播放的媒体" }
                engine.attachExternalSubtitle(
                    uri = uri.toString(),
                    mimeType = mimeType,
                    language = language,
                    label = subtitleLabel,
                )
            }
            attached.fold(
                onSuccess = {
                    label = subtitleLabel
                    withContext(Dispatchers.IO) {
                        runCatching {
                            subtitleStore.put(
                                mediaUri = mediaUri,
                                association = SubtitleAssociation(
                                    uri = uri.toString(),
                                    mimeType = mimeType,
                                    language = language,
                                    label = subtitleLabel,
                                ),
                            )
                        }
                    }
                    showHud(
                        PlayerHud(
                            Icons.Rounded.Subtitles,
                            context.getString(
                                R.string.player_hud_subtitle_added,
                                subtitleLabel,
                            ),
                        ),
                    )
                },
                onFailure = {
                    showHud(
                        PlayerHud(
                            Icons.Rounded.Subtitles,
                            context.getString(R.string.player_hud_subtitle_add_failed),
                        ),
                    )
                },
            )
        }
    }

    fun remove(mediaUri: String) {
        val removed = runCatching { engine.clearExternalSubtitle() }
        if (removed.isSuccess) {
            label = null
            coroutineScope.launch {
                withContext(Dispatchers.IO) {
                    runCatching { subtitleStore.remove(mediaUri) }
                }
            }
            showHud(
                PlayerHud(
                    Icons.Rounded.Subtitles,
                    context.getString(R.string.player_hud_subtitle_removed),
                ),
            )
        } else {
            showHud(
                PlayerHud(
                    Icons.Rounded.Subtitles,
                    context.getString(R.string.player_hud_subtitle_remove_failed),
                ),
            )
        }
    }

    suspend fun restoreForItem(itemId: Long, mediaUri: String) {
        if (restoreHandledItemId == itemId) return
        restoreHandledItemId = itemId
        val restored = withContext(Dispatchers.IO) {
            val association = runCatching { subtitleStore.get(mediaUri) }.getOrNull()
                ?: return@withContext null
            val readable = runCatching {
                context.contentResolver.openInputStream(Uri.parse(association.uri))
                    ?.use { true } ?: false
            }.getOrDefault(false)
            if (!readable) {
                runCatching { subtitleStore.remove(mediaUri) }
                null
            } else {
                association
            }
        }
        if (restored != null && currentCoroutineContext().isActive) {
            val attached = runCatching {
                engine.attachExternalSubtitle(
                    uri = restored.uri,
                    mimeType = restored.mimeType,
                    language = restored.language,
                    label = restored.label,
                )
            }
            if (attached.isSuccess) {
                label = restored.label
            } else {
                withContext(Dispatchers.IO) {
                    runCatching { subtitleStore.remove(mediaUri) }
                }
            }
        }
    }
}

@Composable
internal fun rememberPlayerExternalSubtitle(
    engine: PlaybackEngine,
    player: Player,
    subtitleStore: SubtitleAssociationStore,
    mediaUri: String,
    showHud: (PlayerHud) -> Unit,
): PlayerExternalSubtitleController {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val latestShowHud by rememberUpdatedState(showHud)
    val latestMediaUri by rememberUpdatedState(mediaUri)
    val controller = remember(context, engine, player, subtitleStore, coroutineScope) {
        PlayerExternalSubtitleController(
            context = context,
            engine = engine,
            player = player,
            subtitleStore = subtitleStore,
            coroutineScope = coroutineScope,
            showHud = { hud -> latestShowHud(hud) },
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) controller.onDocumentPicked(uri, latestMediaUri)
    }
    controller.setPickerLauncher { launcher.launch(arrayOf("*/*")) }
    return controller
}

private fun resolveDocumentName(context: Context, uri: Uri): String {
    val queriedName = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0) cursor.getString(nameIndex) else null
        }
    }.getOrNull()
    return queriedName?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: ""
}
