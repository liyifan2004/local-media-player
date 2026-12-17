/*
[INPUT]: 依赖 android.content.Context/Intent、android.net.Uri、android.provider.OpenableColumns、activity-result（OpenDocument）、Compose runtime（Composable、remember、rememberCoroutineScope、rememberUpdatedState、mutableStateOf）与 LocalContext、Material3 图标 Subtitles、Media3 Player；依赖 domain（SubtitleFilePolicy、SubtitleAssociation、PlaybackTrackPolicy 语言中文名）、data.SubtitleAssociationStore、playback.PlaybackEngine、R.string.player_hud_subtitle_* 与 player_external_subtitle_fallback 资源、同包 localizedLanguageDisplayName/localizedSubtitleLabel 与 PlayerHud、kotlinx.coroutines（CoroutineScope、Dispatchers、currentCoroutineContext、isActive、launch、withContext）
[OUTPUT]: 导出 ExternalSubtitleSource、PlayerExternalSubtitleController（label 按当前语言资源实时生成）与 rememberPlayerExternalSubtitle 可组合函数
[POS]: ui/player 的外挂字幕控制器。PlayerScreen 创建它并把选择文件、移除、切集清理与按条目仅一次的自动恢复委托给它；resetForItem(itemId) 在引擎当前媒体不是目标条目时只调用 clearExternalSubtitleForNextItem 清空待附加配置而不重建上一条媒体，当前媒体就是目标条目时调用 clearExternalSubtitle 移除其外挂字幕；控制器经 OpenDocument 选择字幕、按 SubtitleFilePolicy 推断类型与语言、以 locale 无关的文件名经 SubtitleAssociationStore 持久化关联，经 localizedSubtitleLabel 按当前语言资源生成显示标签（中文默认与 SubtitleFilePolicy.displayLabel 一致）供引擎附加、HUD 与弹层展示；恢复时从旧版「语言名 · 文件名」持久化标签剥离语言前缀并重新本地化；takePersistableUriPermission、IO 线程校验可读并附加字幕，失败经 HUD 回调提示（文案经 Context 取自字符串资源）；来源状态持有在控制器内。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.SubtitleAssociationStore
import com.liyifan.oneframe.domain.PlaybackTrackPolicy
import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.domain.SubtitleFilePolicy
import com.liyifan.oneframe.playback.PlaybackEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class ExternalSubtitleSource(
    val fileName: String,
    val language: String?,
)

@Stable
internal class PlayerExternalSubtitleController internal constructor(
    private val context: Context,
    private val engine: PlaybackEngine,
    private val player: Player,
    private val subtitleStore: SubtitleAssociationStore,
    private val coroutineScope: CoroutineScope,
    private val showHud: (PlayerHud) -> Unit,
) {
    var source by mutableStateOf<ExternalSubtitleSource?>(null)
        private set
    val label: String?
        get() = source?.let { localizedSubtitleLabel(context, it.fileName, it.language) }
    private var restoreHandledItemId by mutableStateOf<Long?>(null)
    private var generation = 0
    private var pickerLauncher: (() -> Unit)? = null

    fun pickFile() {
        pickerLauncher?.invoke()
    }

    internal fun setPickerLauncher(launcher: () -> Unit) {
        pickerLauncher = launcher
    }

    suspend fun resetForItem(itemId: Long) {
        generation++
        val currentMediaId = player.currentMediaItem?.mediaId
        runCatching {
            if (currentMediaId == itemId.toString()) {
                engine.clearExternalSubtitle()
            } else {
                engine.clearExternalSubtitleForNextItem()
            }
        }
        source = null
        restoreHandledItemId = null
    }

    internal fun onDocumentPicked(uri: Uri, mediaUri: String) {
        val pickedName = resolveDocumentName(context, uri)
        val mimeType = SubtitleFilePolicy.inferMimeType(pickedName)
        if (mimeType == null) {
            showHud(
                PlayerHud(
                    AppIcons.Subtitles,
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
        val pickedSource = externalSubtitleSource(context, pickedName, language)
        val subtitleLabel = localizedSubtitleLabel(
            context,
            pickedSource.fileName,
            pickedSource.language,
        )
        val requestGeneration = ++generation
        coroutineScope.launch {
            val readable = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { true } ?: false
                }.getOrDefault(false)
            }
            if (requestGeneration != generation) return@launch
            if (!readable) {
                showHud(
                    PlayerHud(
                        AppIcons.Subtitles,
                        context.getString(R.string.player_hud_subtitle_unreadable),
                    ),
                )
                return@launch
            }
            val attached = runCatching {
                check(requestGeneration == generation) { "字幕请求已过期" }
                check(player.currentMediaItem != null) { "没有正在播放的媒体" }
                engine.attachExternalSubtitle(
                    uri = uri.toString(),
                    mimeType = mimeType,
                    language = pickedSource.language,
                    label = subtitleLabel,
                )
            }
            attached.fold(
                onSuccess = {
                    source = pickedSource
                    withContext(Dispatchers.IO) {
                        runCatching {
                            subtitleStore.put(
                                mediaUri = mediaUri,
                                association = SubtitleAssociation(
                                    uri = uri.toString(),
                                    mimeType = mimeType,
                                    language = pickedSource.language,
                                    label = pickedSource.fileName,
                                ),
                            )
                        }
                    }
                    showHud(
                        PlayerHud(
                            AppIcons.Subtitles,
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
                            AppIcons.Subtitles,
                            context.getString(R.string.player_hud_subtitle_add_failed),
                        ),
                    )
                },
            )
        }
    }

    fun remove(mediaUri: String) {
        generation++
        val removed = runCatching { engine.clearExternalSubtitle() }
        if (removed.isSuccess) {
            source = null
            coroutineScope.launch {
                withContext(Dispatchers.IO) {
                    runCatching { subtitleStore.remove(mediaUri) }
                }
            }
            showHud(
                PlayerHud(
                    AppIcons.Subtitles,
                    context.getString(R.string.player_hud_subtitle_removed),
                ),
            )
        } else {
            showHud(
                PlayerHud(
                    AppIcons.Subtitles,
                    context.getString(R.string.player_hud_subtitle_remove_failed),
                ),
            )
        }
    }

    suspend fun restoreForItem(itemId: Long, mediaUri: String) {
        if (restoreHandledItemId == itemId) return
        restoreHandledItemId = itemId
        val requestGeneration = generation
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
        if (restored != null && currentCoroutineContext().isActive && requestGeneration == generation) {
            val restoredSource = restoredSubtitleSource(context, restored)
            val restoredLabel = localizedSubtitleLabel(
                context,
                restoredSource.fileName,
                restoredSource.language,
            )
            val attached = runCatching {
                check(requestGeneration == generation) { "字幕恢复请求已过期" }
                engine.attachExternalSubtitle(
                    uri = restored.uri,
                    mimeType = restored.mimeType,
                    language = restoredSource.language,
                    label = restoredLabel,
                )
            }
            if (attached.isSuccess) {
                source = restoredSource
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

private fun externalSubtitleSource(
    context: Context,
    pickedName: String,
    language: String?,
): ExternalSubtitleSource {
    val baseName = pickedName.trim()
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .ifEmpty { context.getString(R.string.player_external_subtitle_fallback) }
    return ExternalSubtitleSource(fileName = baseName, language = language)
}

private fun restoredSubtitleSource(
    context: Context,
    association: SubtitleAssociation,
): ExternalSubtitleSource {
    val storedLabel = association.label.trim()
    val fileName = stripLegacyLanguagePrefix(context, storedLabel, association.language)
    return ExternalSubtitleSource(fileName = fileName, language = association.language)
}

/** 兼容旧版持久化标签「中文 · 文件名」：剥离与语言一致的显示名前缀，返回纯文件名。 */
private fun stripLegacyLanguagePrefix(
    context: Context,
    label: String,
    language: String?,
): String {
    val separator = " · "
    val separatorIndex = label.indexOf(separator)
    if (separatorIndex <= 0) return label
    val prefix = label.substring(0, separatorIndex)
    val localizedName = localizedLanguageDisplayName(context, language)
    val chineseName = PlaybackTrackPolicy.languageDisplayName(language)
    return if (prefix == localizedName || prefix == chineseName) {
        label.substring(separatorIndex + separator.length)
    } else {
        label
    }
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
