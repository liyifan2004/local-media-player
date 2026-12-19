/*
[INPUT]: 依赖 android.content.Context/Intent、android.net.Uri、android.provider.OpenableColumns、同包 AppInitiatedOpenDocumentContract、AutoMatchDirectoryTarget、AuthorizedTreePicker 与 launchAppInitiatedExternalActivity、Compose runtime（Composable、LaunchedEffect、Stable、derivedStateOf、remember、rememberCoroutineScope、rememberUpdatedState、mutableStateOf、saveable.rememberSaveable）、LocalContext、ui.res.stringResource、ui.semantics（LiveRegionMode、contentDescription、heading、liveRegion、semantics）与 Material3 Text/图标 MusicNote；依赖 domain（LrcLine、LyricsPolicy、SubtitleAutoMatchPolicy）、data（LyricsAssociationStore、SubtitleCandidateScanner、AuthorizedSubtitleTreeAccess、AuthorizedSubtitleTreeStore）、util.AppLog、R.string.player_lyrics_*、player_lyrics、player_authorize_lyrics_directory 与 player_hud_lyrics_* 资源、同包 PlayerHud、PlayerAudioLayout、MediaAssociationRestoreTracker 与 isMediaAssociationPickStillCurrent；kotlinx.coroutines 与 java.nio.charset
[OUTPUT]: 导出 PlayerLyricsController（label、lines、pickFile、authorizeDirectoryForAutoMatch、remove）、rememberPlayerLyrics 可组合函数与 AudioLyricsView 歌词展示可组合函数（可选手动 maxLines 限制歌词行数）；另导出 autoMatchDirectoryState 与 removeAuthorizedTree，授权失败/选错文件夹/选择器缺失给出专用 HUD，强制自动匹配未命中保留原关联、命中后清除旧关联与关闭标记；先校验所选目录覆盖媒体目录再持久化，移除仅在存储移除成功后释放权限并播报结果，目录授权回调以实时 currentMediaId 校验当前媒体
[POS]: ui/player 的外挂 LRC 歌词控制器与展示组件。PlayerScreen 创建控制器并由弹层选择/移除 .lrc 文件（OpenDocument 经 AppInitiatedOpenDocumentContract 启动并叠加 FLAG_ACTIVITY_NO_USER_ACTION，启动前标记抑制自动画中画，使用 text/plain、application/octet-stream、text/x-lrc，LaunchedEffect 注入 pickerLauncher；选择发起时快照媒体 itemId+URI 与请求代际（跨配置重建经 rememberSaveable 保留媒体 URI），返回后经 isMediaAssociationPickStillCurrent 校验仍为当前媒体，且每次 IO 后再次校验当前媒体 URI 与请求代际才关联并写库）；显示名查询与持久授权下沉 IO，IO 读上限 512KB，BOM/严格 UTF-8 回退 GB18030，LyricsPolicy.parseLrc；resetForItem 与 restoreForItem 以 itemId+uri 真实媒体键为守卫（网络媒体修改链接同 id 换 URI 时重置并按新链接恢复关联），恢复守卫经 MediaAssociationRestoreTracker 仅在流程完成后置位，取消或失败可重试；无已保存关联且未被用户手动移除关闭时，restoreForItem 在 IO 线程调用 SubtitleCandidateScanner 按存储根相对目录扫描同目录候选（API ≤ 29 走 MediaStore、API ≥ 30 走已持久化 SAF 授权目录树，未授权树覆盖时返回空不提示）并交 SubtitleAutoMatchPolicy 选取同名 lrc，解析成功后展示，仅在首次为当前媒体附加该自动匹配歌词时弹既有已添加歌词 HUD（展示键经 rememberSaveable 保留，旋转或重建后只恢复歌词与标签、不重复播报），不写入手动关联，失败静默记录日志；Android 11+ 用户在弹层点击授权目录后经 rememberAuthorizedTreePicker 启动 OpenDocumentTree，takePersistableUriPermission 并用 AuthorizedSubtitleTreeStore 持久化目录树 URI，随后以 forceAutoMatch=true 复用同一 restoreForItem 自动匹配流程（跳过关闭标记重新查找，未匹配时弹回退手动选择提示）；自动恢复失败时保留关联并弹一次「外挂歌词不可用」提示；手动移除经 removeByUser 删除关联并记录自动匹配关闭标记；AudioLyricsView 用 derivedStateOf 仅在当前行索引变化时重组（位置经 rememberUpdatedState lambda 读取），当前行 polite liveRegion，下一行弱化展示，默认不限制行数允许大字号完整换行，竖屏布局按剩余高度传入 maxLines 约束行数。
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AuthorizedSubtitleTreeAccess
import com.liyifan.oneframe.data.AuthorizedSubtitleTreeStore
import com.liyifan.oneframe.data.LyricsAssociationStore
import com.liyifan.oneframe.data.SubtitleCandidateScanner
import com.liyifan.oneframe.domain.LrcLine
import com.liyifan.oneframe.domain.LyricsPolicy
import com.liyifan.oneframe.domain.SubtitleAutoMatchPolicy
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

private const val TAG = "PlayerLyrics"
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
    private val currentMediaUri: () -> String = { "" },
    private val currentMediaId: () -> Long = { Long.MIN_VALUE },
    private val claimAutoMatchHud: (String) -> Boolean = { true },
    private val authorizedTreeStore: AuthorizedSubtitleTreeAccess = AuthorizedSubtitleTreeStore.shared(context),
) {
    private data class LyricsPickSnapshot(
        val itemId: Long,
        val mediaUri: String,
        val generation: Int,
    )

    var lines by mutableStateOf<List<LrcLine>>(emptyList())
        private set
    var label by mutableStateOf<String?>(null)
        private set
    private val restoreTracker = MediaAssociationRestoreTracker()
    private var activeItemId: Long? = null
    private var activeMediaUri: String? = null
    private var pendingPick: LyricsPickSnapshot? = null
    private var generation: Int = 0
    private var pickerLauncher: (() -> Unit)? = null
    private var directoryPickerLauncher: ((AutoMatchDirectoryTarget) -> Boolean)? = null
    private var activeFileName: String = ""
    private var activeRelativePath: String = ""

    private val autoMatchDirectoryStateFlow = MutableStateFlow(AutoMatchDirectoryState())
    val autoMatchDirectoryState: StateFlow<AutoMatchDirectoryState> = autoMatchDirectoryStateFlow.asStateFlow()
    private var autoMatchDirectoryRefreshJob: Job? = null

    init {
        coroutineScope.launch {
            authorizedTreeStore.trees.collect { refreshAutoMatchDirectoryState() }
        }
    }

    private fun refreshAutoMatchDirectoryState() {
        autoMatchDirectoryRefreshJob?.cancel()
        autoMatchDirectoryRefreshJob = coroutineScope.launch {
            val relativePath = activeRelativePath
            val snapshot = withContext(Dispatchers.IO) {
                SubtitleCandidateScanner.isMediaDirectoryCovered(context, relativePath, authorizedTreeStore) to
                    authorizedTreeStore.listTrees()
            }
            if (relativePath != activeRelativePath) return@launch
            autoMatchDirectoryStateFlow.value = AutoMatchDirectoryState(
                eligible = relativePath.isNotBlank(),
                covered = snapshot.first,
                trees = snapshot.second,
            )
        }
    }

    /** 移除一个已授权目录树：存储移除成功后才释放持久读权限，并播报结果。 */
    fun removeAuthorizedTree(treeUri: String) {
        coroutineScope.launch {
            val removed = withContext(Dispatchers.IO) {
                val stored = authorizedTreeStore.removeTree(treeUri)
                if (stored) {
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(
                            Uri.parse(treeUri),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    }.onFailure { error -> AppLog.w(TAG, "释放自动匹配目录树授权失败", error) }
                }
                stored
            }
            showHud(
                PlayerHud(
                    AppIcons.MusicNote,
                    context.getString(
                        if (removed) {
                            R.string.player_hud_authorized_folder_removed
                        } else {
                            R.string.player_hud_authorized_folder_remove_failed
                        },
                    ),
                ),
            )
        }
    }

    fun pickFile() {
        val launcher = pickerLauncher ?: return
        pendingPick = LyricsPickSnapshot(
            itemId = activeItemId ?: Long.MIN_VALUE,
            mediaUri = currentMediaUri().ifBlank { activeMediaUri.orEmpty() },
            generation = generation,
        )
        launcher()
    }

    internal fun setPickerLauncher(launcher: () -> Unit) {
        pickerLauncher = launcher
    }

    internal fun setDirectoryPickerLauncher(launcher: (AutoMatchDirectoryTarget) -> Boolean) {
        directoryPickerLauncher = launcher
    }

    /** Android 11+ 外挂歌词自动匹配目录授权入口：携带当前媒体快照启动 OpenDocumentTree。 */
    fun authorizeDirectoryForAutoMatch() {
        val launcher = directoryPickerLauncher ?: return
        val launched = launcher(
            AutoMatchDirectoryTarget(
                itemId = currentMediaId(),
                mediaUri = currentMediaUri().ifBlank { activeMediaUri.orEmpty() },
                mediaFileName = activeFileName,
                mediaRelativePath = activeRelativePath,
            ),
        )
        if (!launched) {
            showHud(
                PlayerHud(
                    AppIcons.MusicNote,
                    context.getString(R.string.player_hud_lyrics_auto_match_picker_unavailable),
                ),
            )
        }
    }

    internal fun onDirectoryPicked(treeUri: Uri, target: AutoMatchDirectoryTarget) {
        if (!isMediaAssociationPickStillCurrent(
                snapshotItemId = target.itemId,
                snapshotMediaUri = target.mediaUri,
                currentItemId = currentMediaId(),
                currentMediaUri = currentMediaUri().ifBlank { activeMediaUri.orEmpty() },
                snapshotGeneration = 0,
                currentGeneration = 0,
            )
        ) {
            return
        }
        val currentGeneration = ++generation
        coroutineScope.launch {
            if (!currentCoroutineContext().isActive ||
                currentGeneration != generation ||
                !isTargetStillCurrent(target.mediaUri)
            ) {
                return@launch
            }
            // 先校验所选目录覆盖媒体所在目录，再持久化，避免错误目录占用持久授权名额。
            val coversMediaDirectory = withContext(Dispatchers.IO) {
                SubtitleCandidateScanner.isTreeCoveringMediaDirectory(treeUri.toString(), target.mediaRelativePath)
            }
            if (!coversMediaDirectory) {
                showHud(
                    PlayerHud(
                        AppIcons.MusicNote,
                        context.getString(R.string.player_hud_lyrics_auto_match_wrong_folder),
                    ),
                )
                return@launch
            }
            if (!currentCoroutineContext().isActive ||
                currentGeneration != generation ||
                !isTargetStillCurrent(target.mediaUri)
            ) {
                return@launch
            }
            val persisted = withContext(Dispatchers.IO) {
                val granted = runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }.onFailure { error ->
                    AppLog.w(TAG, "持久授权KIND目录树失败 uriLength=${treeUri.toString().length}", error)
                }.isSuccess
                if (!granted) return@withContext false
                val stored = authorizedTreeStore.addTree(treeUri.toString())
                if (!stored) {
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(
                            treeUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    }
                }
                stored
            }
            if (!persisted) {
                showHud(
                    PlayerHud(
                        AppIcons.MusicNote,
                        context.getString(R.string.player_hud_lyrics_auto_match_authorize_failed),
                    ),
                )
                return@launch
            }
            if (!currentCoroutineContext().isActive ||
                currentGeneration != generation ||
                !isTargetStillCurrent(target.mediaUri)
            ) {
                return@launch
            }
            restoreForItem(
                itemId = target.itemId,
                mediaUri = target.mediaUri,
                mediaFileName = target.mediaFileName,
                mediaRelativePath = target.mediaRelativePath,
                forceAutoMatch = true,
            )
        }
    }

    fun resetForItem(itemId: Long, mediaUri: String) {
        generation++
        activeItemId = itemId
        activeMediaUri = mediaUri
        activeFileName = ""
        activeRelativePath = ""
        pendingPick = null
        lines = emptyList()
        label = null
        restoreTracker.clear()
    }

    private fun isTargetStillCurrent(mediaUri: String): Boolean {
        val currentUiUri = currentMediaUri()
        if (currentUiUri.isNotBlank() && currentUiUri != mediaUri) return false
        val activeUri = activeMediaUri
        return activeUri == null || activeUri == mediaUri
    }

    internal fun onDocumentPicked(uri: Uri, mediaUri: String) {
        val snapshot = pendingPick
        pendingPick = null
        if (snapshot != null) {
            if (!isMediaAssociationPickStillCurrent(
                    snapshotItemId = snapshot.itemId,
                    snapshotMediaUri = snapshot.mediaUri,
                    currentItemId = activeItemId ?: Long.MIN_VALUE,
                    currentMediaUri = currentMediaUri().ifBlank { activeMediaUri.orEmpty() },
                    snapshotGeneration = snapshot.generation,
                    currentGeneration = generation,
                )
            ) {
                return
            }
            if (snapshot.mediaUri != mediaUri) return
        }
        if (!isTargetStillCurrent(mediaUri)) return
        val currentGeneration = ++generation
        coroutineScope.launch {
            if (!currentCoroutineContext().isActive ||
                currentGeneration != generation ||
                !isTargetStillCurrent(mediaUri)
            ) {
                return@launch
            }
            val pickedName = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                resolveLyricsDocumentName(context, uri)
            }
            if (!currentCoroutineContext().isActive ||
                currentGeneration != generation ||
                !isTargetStillCurrent(mediaUri)
            ) {
                return@launch
            }
            val result = withContext(Dispatchers.IO) { readLyricsFile(context, uri) }
            if (!currentCoroutineContext().isActive ||
                currentGeneration != generation ||
                !isTargetStillCurrent(mediaUri)
            ) {
                return@launch
            }
            when (result) {
                is LyricsReadResult.Success -> {
                    val displayName = pickedName.ifEmpty {
                        context.getString(R.string.player_lyrics_fallback)
                    }
                    withContext(Dispatchers.IO) {
                        runCatching { store.put(mediaUri, uri.toString()) }
                    }
                    if (!currentCoroutineContext().isActive ||
                        currentGeneration != generation ||
                        !isTargetStillCurrent(mediaUri)
                    ) {
                        return@launch
                    }
                    lines = result.lines
                    label = displayName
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
        pendingPick = null
        lines = emptyList()
        label = null
        restoreTracker.clear()
        coroutineScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { store.removeByUser(mediaUri) }
            }
        }
        showHud(
            PlayerHud(
                AppIcons.MusicNote,
                context.getString(R.string.player_hud_lyrics_removed),
            ),
        )
    }

    suspend fun restoreForItem(
        itemId: Long,
        mediaUri: String,
        mediaFileName: String = "",
        mediaRelativePath: String = "",
        forceAutoMatch: Boolean = false,
    ) {
        activeFileName = mediaFileName
        activeRelativePath = mediaRelativePath
        refreshAutoMatchDirectoryState()
        if (!forceAutoMatch && !restoreTracker.shouldAttempt(itemId, mediaUri)) return
        val currentGeneration = ++generation
        val previousLyricsUri = if (forceAutoMatch) {
            withContext(Dispatchers.IO) { runCatching { store.get(mediaUri) }.getOrNull() }
        } else {
            null
        }
        val outcome = withContext(Dispatchers.IO) {
            val storedUri = if (forceAutoMatch) null else runCatching { store.get(mediaUri) }.getOrNull()
            if (storedUri == null) {
                resolveAutoMatchedLyrics(mediaUri, mediaFileName, mediaRelativePath, forceAutoMatch)
            } else {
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
                    LyricsReadResult.Unreadable,
                    -> LyricsRestoreOutcome.Unavailable
                }
            }
        }
        if (currentGeneration != generation) return
        if (!currentCoroutineContext().isActive) return
        when (outcome) {
            LyricsRestoreOutcome.Missing -> {
                restoreTracker.markCompleted(itemId, mediaUri)
                if (forceAutoMatch) {
                    previousLyricsUri?.let { lyricsUri ->
                        withContext(Dispatchers.IO) {
                            runCatching { store.put(mediaUri, lyricsUri) }
                        }
                    }
                    showHud(
                        PlayerHud(
                            AppIcons.MusicNote,
                            context.getString(R.string.player_hud_lyrics_auto_match_missing),
                        ),
                    )
                }
            }
            LyricsRestoreOutcome.Unavailable -> {
                // 保留关联与未完成守卫：存储恢复可读或用户重新挂载后重试播放可再次自动恢复。
                showHud(
                    PlayerHud(
                        AppIcons.MusicNote,
                        context.getString(R.string.player_hud_lyrics_unavailable),
                    ),
                )
            }

            is LyricsRestoreOutcome.AutoMatched -> {
                lines = outcome.lyrics.lines
                label = outcome.lyrics.fileName
                if (forceAutoMatch) {
                    withContext(Dispatchers.IO) {
                        runCatching { store.remove(mediaUri) }
                        runCatching { store.clearAutoMatchDismissed(mediaUri) }
                    }
                }
                restoreTracker.markCompleted(itemId, mediaUri)
                if (claimAutoMatchHud(autoMatchedLyricsHudKey(mediaUri, outcome.lyrics.fileName)) || forceAutoMatch) {
                    showHud(
                        PlayerHud(
                            AppIcons.MusicNote,
                            context.getString(
                                R.string.player_hud_lyrics_added,
                                outcome.lyrics.fileName,
                            ),
                        ),
                    )
                }
            }

            is LyricsRestoreOutcome.Available -> {
                lines = outcome.lyrics.lines
                label = outcome.lyrics.fileName
                restoreTracker.markCompleted(itemId, mediaUri)
            }
        }
    }

    /** 在 IO 线程查找同目录同名 LRC 歌词；用户手动移除关闭时返回 Missing。 */
    private suspend fun resolveAutoMatchedLyrics(
        mediaUri: String,
        mediaFileName: String,
        mediaRelativePath: String,
        forceAutoMatch: Boolean,
    ): LyricsRestoreOutcome {
        if (mediaFileName.isBlank()) {
            return LyricsRestoreOutcome.Missing
        }
        if (!forceAutoMatch && store.isAutoMatchDismissed(mediaUri)) {
            return LyricsRestoreOutcome.Missing
        }
        val candidates = SubtitleCandidateScanner.scan(
            context = context,
            mediaFileName = mediaFileName,
            mediaRelativePath = mediaRelativePath,
            authorizedTrees = authorizedTreeStore,
        )
        val selection = SubtitleAutoMatchPolicy.select(
            mediaFileName = mediaFileName,
            mediaRelativePath = mediaRelativePath,
            candidates = candidates,
        )
        val candidate = selection.lyrics ?: return LyricsRestoreOutcome.Missing
        val parsedUri = runCatching { Uri.parse(candidate.uri) }.getOrNull()
            ?: return LyricsRestoreOutcome.Missing
        return when (val result = readLyricsFile(context, parsedUri)) {
            is LyricsReadResult.Success -> LyricsRestoreOutcome.AutoMatched(
                RestoredLyrics(
                    lines = result.lines,
                    fileName = candidate.fileName.trim()
                        .substringAfterLast('/')
                        .substringAfterLast('\\')
                        .ifEmpty { context.getString(R.string.player_lyrics_fallback) },
                ),
            )

            LyricsReadResult.TooLarge,
            LyricsReadResult.EmptyOrUnsupported,
            LyricsReadResult.Unreadable,
            -> {
                AppLog.w(TAG, "自动匹配歌词不可读或内容无效 uri=${candidate.uri}")
                LyricsRestoreOutcome.Missing
            }
        }
    }
}

/** 自动匹配歌词 HUD 去重键：媒体 URI 与匹配到的歌词显示名共同确定一次自动附加。 */
internal fun autoMatchedLyricsHudKey(mediaUri: String, lyricsFileName: String): String = "$mediaUri\u0000$lyricsFileName"

private data class RestoredLyrics(
    val lines: List<LrcLine>,
    val fileName: String,
)

private sealed interface LyricsRestoreOutcome {
    data object Missing : LyricsRestoreOutcome
    data object Unavailable : LyricsRestoreOutcome
    data class Available(val lyrics: RestoredLyrics) : LyricsRestoreOutcome
    data class AutoMatched(val lyrics: RestoredLyrics) : LyricsRestoreOutcome
}

@Composable
internal fun rememberPlayerLyrics(
    store: LyricsAssociationStore,
    mediaUri: String,
    mediaId: Long,
    showHud: (PlayerHud) -> Unit,
): PlayerLyricsController {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val latestShowHud by rememberUpdatedState(showHud)
    val latestMediaUri by rememberUpdatedState(mediaUri)
    val latestMediaId by rememberUpdatedState(mediaId)
    var pendingPickMediaUri by rememberSaveable { mutableStateOf("") }
    val presentedAutoMatchHudKey = rememberSaveable { mutableStateOf("") }
    val authorizedTreeStore = remember { AuthorizedSubtitleTreeStore.shared(context) }
    val controller = remember(context, store, coroutineScope, authorizedTreeStore) {
        PlayerLyricsController(
            context = context,
            store = store,
            coroutineScope = coroutineScope,
            showHud = { hud -> latestShowHud(hud) },
            currentMediaUri = { latestMediaUri },
            currentMediaId = { latestMediaId },
            claimAutoMatchHud = { key ->
                if (presentedAutoMatchHudKey.value == key) {
                    false
                } else {
                    presentedAutoMatchHudKey.value = key
                    true
                }
            },
            authorizedTreeStore = authorizedTreeStore,
        )
    }
    val treePicker = rememberAuthorizedTreePicker { treeUri, target ->
        controller.onDirectoryPicked(treeUri, target)
    }
    val launcher = rememberLauncherForActivityResult(
        AppInitiatedOpenDocumentContract,
    ) { uri ->
        val targetMediaUri = pendingPickMediaUri
        pendingPickMediaUri = ""
        if (uri != null && targetMediaUri.isNotBlank()) {
            controller.onDocumentPicked(uri, targetMediaUri)
        }
    }
    LaunchedEffect(controller, launcher) {
        controller.setPickerLauncher {
            pendingPickMediaUri = latestMediaUri
            val launched = launchAppInitiatedExternalActivity {
                launcher.launch(LYRICS_PICKER_MIME_TYPES)
            }
            if (!launched) {
                pendingPickMediaUri = ""
            }
        }
    }
    LaunchedEffect(controller, treePicker) {
        controller.setDirectoryPickerLauncher { target -> treePicker.launch(target) }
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
