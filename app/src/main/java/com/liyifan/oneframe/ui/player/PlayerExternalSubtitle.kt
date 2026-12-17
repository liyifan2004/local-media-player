/*
[INPUT]: 依赖 android.content.Context/Intent、android.net.Uri、android.provider.OpenableColumns、activity-result（OpenDocument）、Compose runtime（Composable、LaunchedEffect、remember、rememberCoroutineScope、rememberUpdatedState、mutableStateOf）与 LocalContext、Material3 图标 Subtitles、Media3 Player；依赖 domain（SubtitleFilePolicy、SubtitleAssociation、PlaybackTrackPolicy 语言中文名）、data.SubtitleAssociationStore、playback.PlaybackEngine、R.string.player_hud_subtitle_* 与 player_external_subtitle_fallback 资源、同包 ExternalSubtitleValidation（前 64KB 样本编码与格式特征校验）、PlayerHud 与 kotlinx.coroutines
[OUTPUT]: 导出 ExternalSubtitleSource、PlayerExternalSubtitleController（label 按当前语言资源实时生成）与 rememberPlayerExternalSubtitle 可组合函数
[POS]: ui/player 的外挂字幕控制器。选择文件后按扩展名推断 MIME 与语言，经 IO 读取前 64KB 样本交 ExternalSubtitleValidation 校验（BOM/UTF-8 回退 GB18030；SRT/WebVTT/ASS/TTML 结构特征），不可读或内容无效分别弹 HUD 且不附加不持久化；通过后 takePersistableUriPermission、attachExternalSubtitle 并持久化关联；OpenDocument 使用具体字幕 MIME 列表而非通配 MIME，并在 LaunchedEffect 注入 pickerLauncher；自动恢复时若关联文件不可读或内容失效则保留关联（便于存储恢复后找回）并弹一次不可用提示，附加失败同样保留关联与提示；resetForItem 清理当前/待附加字幕；来源状态持有在控制器内。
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
import androidx.compose.runtime.LaunchedEffect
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

private val SUBTITLE_PICKER_MIME_TYPES = arrayOf(
    "application/x-subrip",
    "text/vtt",
    "text/x-ssa",
    "application/ttml+xml",
    "text/plain",
    "application/xml",
    "application/octet-stream",
)

private enum class SubtitleInspection { VALID, UNREADABLE, INVALID_CONTENT }

private fun inspectSubtitleFile(context: Context, uri: Uri, mimeType: String): SubtitleInspection {
    val stream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
        ?: return SubtitleInspection.UNREADABLE
    return runCatching {
        stream.use { input ->
            val buffer = ByteArray(ExternalSubtitleValidation.MAX_SAMPLE_BYTES)
            var total = 0
            while (total < buffer.size) {
                val count = input.read(buffer, total, buffer.size - total)
                if (count < 0) break
                total += count
            }
            if (total <= 0) {
                SubtitleInspection.INVALID_CONTENT
            } else if (ExternalSubtitleValidation.validate(buffer, mimeType, total)) {
                SubtitleInspection.VALID
            } else {
                SubtitleInspection.INVALID_CONTENT
            }
        }
    }.getOrElse { SubtitleInspection.UNREADABLE }
}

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
            val inspection = withContext(Dispatchers.IO) {
                inspectSubtitleFile(context, uri, mimeType)
            }
            if (requestGeneration != generation) return@launch
            if (inspection != SubtitleInspection.VALID) {
                showHud(
                    PlayerHud(
                        AppIcons.Subtitles,
                        context.getString(
                            if (inspection == SubtitleInspection.UNREADABLE) {
                                R.string.player_hud_subtitle_unreadable
                            } else {
                                R.string.player_hud_subtitle_invalid_format
                            },
                        ),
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
        val restoreOutcome = withContext(Dispatchers.IO) {
            val association = runCatching { subtitleStore.get(mediaUri) }.getOrNull()
                ?: return@withContext SubtitleRestoreOutcome.Missing
            val parsedUri = runCatching { Uri.parse(association.uri) }.getOrNull()
                ?: return@withContext SubtitleRestoreOutcome.Unavailable
            if (inspectSubtitleFile(context, parsedUri, association.mimeType) == SubtitleInspection.VALID) {
                SubtitleRestoreOutcome.Available(association)
            } else {
                SubtitleRestoreOutcome.Unavailable
            }
        }
        if (!currentCoroutineContext().isActive || requestGeneration != generation) return
        when (restoreOutcome) {
            SubtitleRestoreOutcome.Missing -> Unit
            SubtitleRestoreOutcome.Unavailable -> {
                // 保留关联以便文件恢复可读后自动找回，仅提示一次不可用原因。
                showHud(
                    PlayerHud(
                        AppIcons.Subtitles,
                        context.getString(R.string.player_hud_subtitle_unavailable),
                    ),
                )
            }

            is SubtitleRestoreOutcome.Available -> {
                val restored = restoreOutcome.association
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
                    showHud(
                        PlayerHud(
                            AppIcons.Subtitles,
                            context.getString(R.string.player_hud_subtitle_unavailable),
                        ),
                    )
                }
            }
        }
    }
}

private sealed interface SubtitleRestoreOutcome {
    data object Missing : SubtitleRestoreOutcome
    data object Unavailable : SubtitleRestoreOutcome
    data class Available(val association: SubtitleAssociation) : SubtitleRestoreOutcome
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
    LaunchedEffect(controller, launcher) {
        controller.setPickerLauncher { launcher.launch(SUBTITLE_PICKER_MIME_TYPES) }
    }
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
