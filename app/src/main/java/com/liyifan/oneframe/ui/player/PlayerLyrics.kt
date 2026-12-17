/*
[INPUT]: 依赖 android.content.Context/Intent、android.net.Uri、android.provider.OpenableColumns、同包 AppInitiatedOpenDocumentContract 与 launchAppInitiatedExternalActivity、Compose runtime（Composable、LaunchedEffect、Stable、derivedStateOf、remember、rememberCoroutineScope、rememberUpdatedState、mutableStateOf）、LocalContext、ui.res.stringResource、ui.semantics（LiveRegionMode、contentDescription、heading、liveRegion、semantics）与 Material3 Text/图标 MusicNote；依赖 domain（LrcLine、LyricsPolicy）、data.LyricsAssociationStore、R.string.player_lyrics_*、player_lyrics 与 player_hud_lyrics_* 资源、同包 PlayerHud 与 PlayerAudioLayout；kotlinx.coroutines 与 java.nio.charset
[OUTPUT]: 导出 PlayerLyricsController、rememberPlayerLyrics 可组合函数与 AudioLyricsView 歌词展示可组合函数（可选手动 maxLines 限制歌词行数）
[POS]: ui/player 的外挂 LRC 歌词控制器与展示组件。PlayerScreen 创建控制器并由弹层选择/移除 .lrc 文件（OpenDocument 经 AppInitiatedOpenDocumentContract 启动并叠加 FLAG_ACTIVITY_NO_USER_ACTION，启动前标记抑制自动画中画，使用 text/plain、application/octet-stream、text/x-lrc，LaunchedEffect 注入 pickerLauncher；显示名查询与持久授权下沉 IO，IO 读上限 512KB，BOM/严格 UTF-8 回退 GB18030，LyricsPolicy.parseLrc）；resetForItem 与 restoreForItem 以 itemId+uri 真实媒体键为守卫（网络媒体修改链接同 id 换 URI 时重置并按新链接恢复关联）；自动恢复失败时保留关联并弹一次「外挂歌词不可用」提示；AudioLyricsView 用 derivedStateOf 仅在当前行索引变化时重组（位置经 rememberUpdatedState lambda 读取），当前行 polite liveRegion，下一行弱化展示，默认不限制行数允许大字号完整换行，竖屏布局按剩余高度传入 maxLines 约束行数。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.LyricsAssociationStore
import com.liyifan.oneframe.domain.LrcLine
import com.liyifan.oneframe.domain.LyricsPolicy
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

private const val MAX_LYRICS_FILE_BYTES = 512 * 1024
private const val READ_BUFFER_BYTES = 8 * 1024
private val LYRICS_PICKER_MIME_TYPES = arrayOf(
    "text/plain",
    "application/octet-stream",
    "text/x-lrc",
)

@Stable
internal class PlayerLyricsController internal constructor(
    private val context: Context,
    private val store: LyricsAssociationStore,
    private val coroutineScope: CoroutineScope,
    private val showHud: (PlayerHud) -> Unit,
) {
    var lines by mutableStateOf<List<LrcLine>>(emptyList())
        private set
    var label by mutableStateOf<String?>(null)
        private set
    private var restoreHandledItemKey: String? = null
    private var generation: Int = 0
    private var pickerLauncher: (() -> Unit)? = null

    fun pickFile() {
        pickerLauncher?.invoke()
    }

    internal fun setPickerLauncher(launcher: () -> Unit) {
        pickerLauncher = launcher
    }

    fun resetForItem(itemId: Long, mediaUri: String) {
        generation++
        lines = emptyList()
        label = null
        restoreHandledItemKey = null
    }

    internal fun onDocumentPicked(uri: Uri, mediaUri: String) {
        val currentGeneration = ++generation
        coroutineScope.launch {
            val pickedName = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                resolveLyricsDocumentName(context, uri)
            }
            if (!currentCoroutineContext().isActive || currentGeneration != generation) {
                return@launch
            }
            val result = withContext(Dispatchers.IO) { readLyricsFile(context, uri) }
            if (!currentCoroutineContext().isActive || currentGeneration != generation) {
                return@launch
            }
            when (result) {
                is LyricsReadResult.Success -> {
                    val displayName = pickedName.ifEmpty {
                        context.getString(R.string.player_lyrics_fallback)
                    }
                    lines = result.lines
                    label = displayName
                    withContext(Dispatchers.IO) {
                        runCatching { store.put(mediaUri, uri.toString()) }
                    }
                    if (currentGeneration != generation) return@launch
                    showHud(
                        PlayerHud(
                            AppIcons.MusicNote,
                            context.getString(R.string.player_hud_lyrics_added, displayName),
                        ),
                    )
                }

                LyricsReadResult.TooLarge -> showHud(
                    PlayerHud(
                        AppIcons.MusicNote,
                        context.getString(R.string.player_hud_lyrics_too_large),
                    ),
                )

                LyricsReadResult.EmptyOrUnsupported -> showHud(
                    PlayerHud(
                        AppIcons.MusicNote,
                        context.getString(R.string.player_hud_lyrics_empty),
                    ),
                )

                LyricsReadResult.Unreadable -> showHud(
                    PlayerHud(
                        AppIcons.MusicNote,
                        context.getString(R.string.player_hud_lyrics_unreadable),
                    ),
                )
            }
        }
    }

    fun remove(mediaUri: String) {
        generation++
        lines = emptyList()
        label = null
        coroutineScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { store.remove(mediaUri) }
            }
        }
        showHud(
            PlayerHud(
                AppIcons.MusicNote,
                context.getString(R.string.player_hud_lyrics_removed),
            ),
        )
    }

    suspend fun restoreForItem(itemId: Long, mediaUri: String) {
        if (!shouldRestoreMediaAssociation(restoreHandledItemKey, itemId, mediaUri)) return
        restoreHandledItemKey = playerMediaAssociationKey(itemId, mediaUri)
        val currentGeneration = ++generation
        val outcome = withContext(Dispatchers.IO) {
            val storedUri = runCatching { store.get(mediaUri) }.getOrNull()
                ?: return@withContext LyricsRestoreOutcome.Missing
            val parsedUri = runCatching { Uri.parse(storedUri) }.getOrNull()
            if (parsedUri == null) {
                runCatching { store.remove(mediaUri) }
                return@withContext LyricsRestoreOutcome.Missing
            }
            when (val result = readLyricsFile(context, parsedUri)) {
                is LyricsReadResult.Success -> LyricsRestoreOutcome.Available(
                    RestoredLyrics(
                        lines = result.lines,
                        fileName = resolveLyricsDocumentName(context, parsedUri)
                            .ifEmpty { context.getString(R.string.player_lyrics_fallback) },
                    ),
                )

                LyricsReadResult.TooLarge,
                LyricsReadResult.EmptyOrUnsupported,
                LyricsReadResult.Unreadable -> LyricsRestoreOutcome.Unavailable
            }
        }
        if (currentGeneration != generation) return
        if (!currentCoroutineContext().isActive) return
        when (outcome) {
            LyricsRestoreOutcome.Missing -> Unit
            LyricsRestoreOutcome.Unavailable -> {
                // 保留关联：存储恢复可读或用户重新挂载后可再次自动恢复，仅提示一次。
                showHud(
                    PlayerHud(
                        AppIcons.MusicNote,
                        context.getString(R.string.player_hud_lyrics_unavailable),
                    ),
                )
            }

            is LyricsRestoreOutcome.Available -> {
                lines = outcome.lyrics.lines
                label = outcome.lyrics.fileName
            }
        }
    }

}

private data class RestoredLyrics(
    val lines: List<LrcLine>,
    val fileName: String,
)

private sealed interface LyricsRestoreOutcome {
    data object Missing : LyricsRestoreOutcome
    data object Unavailable : LyricsRestoreOutcome
    data class Available(val lyrics: RestoredLyrics) : LyricsRestoreOutcome
}

@Composable
internal fun rememberPlayerLyrics(
    store: LyricsAssociationStore,
    mediaUri: String,
    showHud: (PlayerHud) -> Unit,
): PlayerLyricsController {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val latestShowHud by rememberUpdatedState(showHud)
    val latestMediaUri by rememberUpdatedState(mediaUri)
    val controller = remember(context, store, coroutineScope) {
        PlayerLyricsController(
            context = context,
            store = store,
            coroutineScope = coroutineScope,
            showHud = { hud -> latestShowHud(hud) },
        )
    }
    val launcher = rememberLauncherForActivityResult(
        AppInitiatedOpenDocumentContract,
    ) { uri ->
        if (uri != null) controller.onDocumentPicked(uri, latestMediaUri)
    }
    LaunchedEffect(controller, launcher) {
        controller.setPickerLauncher {
            launchAppInitiatedExternalActivity { launcher.launch(LYRICS_PICKER_MIME_TYPES) }
        }
    }
    return controller
}

@Composable
internal fun AudioLyricsView(
    lines: List<LrcLine>,
    positionMs: () -> Long,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    if (lines.isEmpty()) return
    val currentPositionProvider by rememberUpdatedState(positionMs)
    val currentIndex by remember(lines) {
        derivedStateOf { LyricsPolicy.currentLineIndex(lines, currentPositionProvider()) }
    }
    val lyricsLabel = stringResource(R.string.player_lyrics)
    val currentLine = if (currentIndex >= 0) lines[currentIndex] else null
    val upcomingLine = remember(lines, currentIndex) {
        if (currentIndex < 0) {
            lines.firstOrNull { it.text.isNotBlank() }
        } else {
            lines.subList(currentIndex + 1, lines.size).firstOrNull { it.text.isNotBlank() }
        }
    }
    Column(
        modifier = modifier.semantics {
            heading()
            contentDescription = lyricsLabel
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (currentLine != null) {
            Text(
                text = currentLine.text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = appColors.accent,
                textAlign = TextAlign.Center,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (upcomingLine != null) {
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = upcomingLine.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appColors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else if (upcomingLine != null) {
            Text(
                text = upcomingLine.text,
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private sealed interface BoundedReadResult {
    data class Bytes(val content: ByteArray) : BoundedReadResult
    data object TooLarge : BoundedReadResult
    data object Unreadable : BoundedReadResult
}

private sealed interface LyricsReadResult {
    data class Success(val lines: List<LrcLine>) : LyricsReadResult
    data object TooLarge : LyricsReadResult
    data object EmptyOrUnsupported : LyricsReadResult
    data object Unreadable : LyricsReadResult
}

private fun readLyricsFile(context: Context, uri: Uri): LyricsReadResult {
    val bytes = when (val read = readBytesBounded(context, uri)) {
        is BoundedReadResult.Bytes -> read.content
        BoundedReadResult.TooLarge -> return LyricsReadResult.TooLarge
        BoundedReadResult.Unreadable -> return LyricsReadResult.Unreadable
    }
    val text = decodeLyricsText(bytes)
    val lines = LyricsPolicy.parseLrc(text)
    return if (lines.isEmpty()) LyricsReadResult.EmptyOrUnsupported else LyricsReadResult.Success(lines)
}

private fun readBytesBounded(context: Context, uri: Uri): BoundedReadResult {
    val stream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
        ?: return BoundedReadResult.Unreadable
    return runCatching {
        stream.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(READ_BUFFER_BYTES)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > MAX_LYRICS_FILE_BYTES) return BoundedReadResult.TooLarge
                output.write(buffer, 0, count)
            }
            BoundedReadResult.Bytes(output.toByteArray())
        }
    }.getOrElse { BoundedReadResult.Unreadable }
}

/** 解码歌词字节：优先识别 BOM 与严格 UTF-8，非法 UTF-8 回退 GB18030（兼容 GBK 歌词）。 */
private fun decodeLyricsText(bytes: ByteArray): String {
    if (bytes.size >= 3 &&
        bytes[0] == 0xEF.toByte() &&
        bytes[1] == 0xBB.toByte() &&
        bytes[2] == 0xBF.toByte()
    ) {
        return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
    }
    if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
        return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
    }
    if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
        return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
    }
    val strictUtf8 = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
    return runCatching { strictUtf8.decode(ByteBuffer.wrap(bytes)).toString() }
        .getOrElse { runCatching { String(bytes, Charset.forName("GB18030")) }.getOrDefault(String(bytes, Charsets.UTF_8)) }
}

private fun resolveLyricsDocumentName(context: Context, uri: Uri): String {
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
