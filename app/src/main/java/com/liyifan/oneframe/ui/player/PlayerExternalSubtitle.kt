/*
[INPUT]: 依赖 android.content.Context/Intent、android.net.Uri、android.provider.OpenableColumns、同包 AppInitiatedOpenDocumentContract、AutoMatchDirectoryTarget、AuthorizedTreePicker 与 launchAppInitiatedExternalActivity、Compose runtime（Composable、LaunchedEffect、remember、rememberCoroutineScope、rememberUpdatedState、mutableStateOf、saveable.rememberSaveable）与 LocalContext、Material3 图标 Subtitles、Media3 Player；依赖 domain（SubtitleFilePolicy、SubtitleAssociation、PlaybackTrackPolicy 语言中文名、SubtitleAutoMatchPolicy、SubtitleAutoMatchCandidate）、data（SubtitleAssociationStore、SubtitleCandidateScanner、AuthorizedSubtitleTreeAccess、AuthorizedSubtitleTreeStore）、playback（PlaybackEngine、ExternalSubtitleAttachOutcome、ExternalSubtitleAttachTarget、isExternalSubtitleAttachTargetCurrent）、util.AppLog、R.string.player_hud_subtitle_*、player_authorize_subtitle_directory 与 player_external_subtitle_fallback 资源、同包 ExternalSubtitleValidation、ExternalSubtitleTransform、SubtitleTransformPreference、SubtitleEncodingOption、SubtitleTransformStore、resolveSubtitleTransformForPick、PlayerHud、PlayerTrackPreferenceStorage、MediaAssociationRestoreTracker、playerMediaAssociationKey、shouldResetExternalSubtitleForItem、isMediaAssociationPickStillCurrent 与 kotlinx.coroutines（CoroutineScope、Dispatchers、currentCoroutineContext、isActive、launch、withContext）
[OUTPUT]: 导出 ExternalSubtitleSource、PlayerExternalSubtitleController（label、encodingOption、offsetMs、setEncoding、setOffsetMs、pickFile、authorizeDirectoryForAutoMatch）与 rememberPlayerExternalSubtitle 可组合函数；另导出 autoMatchDirectoryState 与 removeAuthorizedTree，授权失败/选错文件夹/选择器缺失给出专用 HUD，强制自动匹配未命中保留原关联、命中后清除旧关联与关闭标记；先校验所选目录覆盖媒体目录再持久化，移除仅在存储移除成功后释放权限并播报结果
[POS]: ui/player 的外挂字幕控制器。选择发起时经 rememberSaveable 快照界面媒体 itemId+URI，选择器返回后经 isMediaAssociationPickStillCurrent 校验仍为当前媒体才继续；随后在 Dispatchers.IO 读取显示名、持久授权并推断 MIME 与语言，再经 IO 读取前 64KB 样本交 ExternalSubtitleValidation 校验；通过后经 resolveSubtitleTransformForPick 按已关联字幕 URI 判定本次选择偏好：仅同一字幕沿用已存编码与时间偏移（AUTO/UTF-8/GBK/Big5，±秒），换新字幕回到 AUTO/0 并在附加成功后清除旧偏好；经 ExternalSubtitleTransform 转写为 UTF-8 缓存副本再附加（同时传原始字幕 URI 供引擎记录），变换失败回滚并提示；takePersistableUriPermission、attachExternalSubtitle 并持久化关联；每次挂起 IO 返回后及附加引擎前均以期望 itemId+URI+请求代际对照当前界面媒体目标与当前代际（经 ExternalSubtitleAttachPolicy 校验），切集或换链接导致不匹配时删除临时文件并静默中止，附加调用把期望 mediaId/URI 与代际回调传入引擎二次校验播放器当前项，防止旧字幕覆盖当前播放；主动选择/变换以 forceSelect=true 强制选中外挂轨，自动恢复以 forceSelect=false 保留用户关闭字幕或其他文本轨选择；自动恢复时沿用已保存变换并校验关联仍可读，同条目重建且引擎已附加同源字幕时跳过重复 attach，恢复守卫经 MediaAssociationRestoreTracker 仅在流程完成后置位，取消或失败可重试；无已保存关联且未被用户手动移除关闭、轨道偏好未关闭字幕或选择内嵌字幕时，restoreForItem 在 IO 线程调用 SubtitleCandidateScanner 按存储根相对目录扫描同目录候选（API ≤ 29 走 MediaStore、API ≥ 30 走已持久化的 SAF 授权目录树，未授权树覆盖时返回空不提示），交 SubtitleAutoMatchPolicy 选取最优同名字幕，校验可读与内容后以 forceSelect=false 复用同一目标校验、变换与 attachExternalSubtitle 流程自动附加并弹既有已添加字幕 HUD，不写入手动关联，失败静默记录日志；Android 11+ 用户在弹层点击授权目录后经 rememberAuthorizedTreePicker 启动 OpenDocumentTree，takePersistableUriPermission 并用 AuthorizedSubtitleTreeStore 持久化目录树 URI，随后以 forceAutoMatch=true 复用同一 restoreForItem 自动匹配流程（跳过关闭标记重新查找，forceSelect=false、目标校验与 HUD 不变，未匹配时弹回退手动选择提示）；自动匹配分支在引擎已附加同一原始字幕 URI 与 MIME 时仅恢复 source/transform/active 状态并标记恢复完成，不再预备或弹 HUD，避免旋转或重建重复播报；resetForItem 与 restoreForItem 以 itemId+uri 真实媒体键为守卫（网络媒体修改链接同 id 换 URI 时视为新条目），实际切集、换链接或引擎未持有该 itemId+uri 时清理待附加字幕与引擎配置，同条目旋转/返回设置保留引擎已附加字幕；手动移除经 removeByUser 删除关联并记录自动匹配关闭标记；OpenDocument 与 OpenDocumentTree 契约均叠加 FLAG_ACTIVITY_NO_USER_ACTION 并经 launchAppInitiatedExternalActivity 标记抑制自动画中画，使用具体字幕 MIME 列表并在 LaunchedEffect 注入 pickerLauncher 与目录授权启动器。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.Player
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AuthorizedSubtitleTreeAccess
import com.liyifan.oneframe.data.AuthorizedSubtitleTreeStore
import com.liyifan.oneframe.data.SubtitleAssociationStore
import com.liyifan.oneframe.data.SubtitleCandidateScanner
import com.liyifan.oneframe.domain.PlaybackTrackPolicy
import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.domain.SubtitleAutoMatchCandidate
import com.liyifan.oneframe.domain.SubtitleAutoMatchPolicy
import com.liyifan.oneframe.domain.SubtitleFilePolicy
import com.liyifan.oneframe.playback.ExternalSubtitleAttachOutcome
import com.liyifan.oneframe.playback.ExternalSubtitleAttachTarget
import com.liyifan.oneframe.playback.PlaybackEngine
import com.liyifan.oneframe.playback.isExternalSubtitleAttachTargetCurrent
import com.liyifan.oneframe.ui.theme.AppIcons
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
import java.io.File

private const val TAG = "PlayerExternalSubtitle"

internal data class ExternalSubtitleSource(
    val fileName: String,
    val language: String?,
)

/** 当前界面期望的媒体目标：用于校验字幕附加协程捕获的旧媒体是否已切换。 */
internal data class ExternalSubtitleMediaTarget(
    val itemId: Long,
    val mediaUri: String,
)

private data class PreparedSubtitleUri(
    val uri: String,
    val tempFile: File?,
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
    private val transformStore: ExternalSubtitleTransformStore,
    private val coroutineScope: CoroutineScope,
    private val showHud: (PlayerHud) -> Unit,
    private val currentMediaTarget: () -> ExternalSubtitleMediaTarget,
    private val trackPreferenceStore: PlayerTrackPreferenceStorage? = null,
    private val authorizedTreeStore: AuthorizedSubtitleTreeAccess = AuthorizedSubtitleTreeStore.shared(context),
) {
    var source by mutableStateOf<ExternalSubtitleSource?>(null)
        private set
    var transform by mutableStateOf(SubtitleTransformPreference())
        private set
    val encodingOption: SubtitleEncodingOption
        get() = transform.encoding
    val offsetMs: Long
        get() = transform.offsetMs
    val label: String?
        get() = source?.let { localizedSubtitleLabel(context, it.fileName, it.language) }
    private var committedTransform = SubtitleTransformPreference()
    private val restoreTracker = MediaAssociationRestoreTracker()
    private var generation = 0
    private var transformRequestId = 0
    private var pickerLauncher: (() -> Unit)? = null
    private var directoryPickerLauncher: ((AutoMatchDirectoryTarget) -> Boolean)? = null
    private var pendingPickTarget: ExternalSubtitleMediaTarget? = null
    private var pendingPickGeneration = 0
    private var activeOriginalUri: String? = null
    private var activeMimeType: String? = null
    private var activeMediaUri: String? = null
    private var activeMediaId: Long? = null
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
                    AppIcons.Subtitles,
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
    private var transformTempFile: File? = null
    private var activeItemKey: String? = null

    private fun isRequestCurrent(
        mediaId: Long,
        mediaUri: String,
        requestGeneration: Int,
    ): Boolean {
        val target = currentMediaTarget()
        return isExternalSubtitleAttachTargetCurrent(
            expected = ExternalSubtitleAttachTarget(
                mediaId = mediaId.toString(),
                mediaUri = mediaUri,
                generation = requestGeneration,
            ),
            current = ExternalSubtitleAttachTarget(
                mediaId = target.itemId.toString(),
                mediaUri = target.mediaUri,
                generation = generation,
            ),
        )
    }

    fun pickFile() {
        val launcher = pickerLauncher ?: return
        pendingPickTarget = currentMediaTarget()
        pendingPickGeneration = generation
        launcher()
    }

    internal fun setPickerLauncher(launcher: () -> Unit) {
        pickerLauncher = launcher
    }

    internal fun setDirectoryPickerLauncher(launcher: (AutoMatchDirectoryTarget) -> Boolean) {
        directoryPickerLauncher = launcher
    }

    /** Android 11+ 外挂字幕自动匹配目录授权入口：携带当前媒体快照启动 OpenDocumentTree。 */
    fun authorizeDirectoryForAutoMatch() {
        val launcher = directoryPickerLauncher ?: return
        val target = currentMediaTarget()
        val launched = launcher(
            AutoMatchDirectoryTarget(
                itemId = target.itemId,
                mediaUri = target.mediaUri,
                mediaFileName = activeFileName,
                mediaRelativePath = activeRelativePath,
            ),
        )
        if (!launched) {
            showHud(
                PlayerHud(
                    AppIcons.Subtitles,
                    context.getString(R.string.player_hud_subtitle_auto_match_picker_unavailable),
                ),
            )
        }
    }

    internal fun onDirectoryPicked(treeUri: Uri, target: AutoMatchDirectoryTarget) {
        val currentTarget = currentMediaTarget()
        if (!isMediaAssociationPickStillCurrent(
                snapshotItemId = target.itemId,
                snapshotMediaUri = target.mediaUri,
                currentItemId = currentTarget.itemId,
                currentMediaUri = currentTarget.mediaUri,
                snapshotGeneration = 0,
                currentGeneration = 0,
            )
        ) {
            return
        }
        val requestGeneration = ++generation
        coroutineScope.launch {
            if (!currentCoroutineContext().isActive ||
                !isRequestCurrent(target.itemId, target.mediaUri, requestGeneration)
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
                        AppIcons.Subtitles,
                        context.getString(R.string.player_hud_subtitle_auto_match_wrong_folder),
                    ),
                )
                return@launch
            }
            if (!currentCoroutineContext().isActive ||
                !isRequestCurrent(target.itemId, target.mediaUri, requestGeneration)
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
                        AppIcons.Subtitles,
                        context.getString(R.string.player_hud_subtitle_auto_match_authorize_failed),
                    ),
                )
                return@launch
            }
            if (!currentCoroutineContext().isActive ||
                !isRequestCurrent(target.itemId, target.mediaUri, requestGeneration)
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

    fun setEncoding(option: SubtitleEncodingOption) {
        requestTransform(transform.copy(encoding = option))
    }

    fun setOffsetMs(offsetMs: Long) {
        requestTransform(
            transform.copy(offsetMs = ExternalSubtitleTransform.coerceOffset(offsetMs)),
        )
    }

    suspend fun resetForItem(itemId: Long, mediaUri: String) {
        val previousKey = activeItemKey
        activeItemKey = playerMediaAssociationKey(itemId, mediaUri)
        val currentMedia = player.currentMediaItem
        val shouldClearEngineSubtitle = shouldResetExternalSubtitleForItem(
            itemId = itemId,
            mediaUri = mediaUri,
            previousKey = previousKey,
            engineMediaId = currentMedia?.mediaId,
            engineMediaUri = currentMedia?.localConfiguration?.uri?.toString(),
        )
        generation++
        transformRequestId++
        activeOriginalUri = null
        activeMimeType = null
        activeMediaUri = null
        activeMediaId = null
        activeFileName = ""
        activeRelativePath = ""
        pendingPickTarget = null
        clearTransformTempFile()
        transform = SubtitleTransformPreference()
        committedTransform = SubtitleTransformPreference()
        source = null
        restoreTracker.clear()
        if (shouldClearEngineSubtitle) {
            runCatching { engine.clearExternalSubtitleForNextItem() }
        }
    }

    internal fun onDocumentPicked(uri: Uri, mediaId: Long, mediaUri: String) {
        val currentTarget = currentMediaTarget()
        val pendingTarget = pendingPickTarget
        val pendingGeneration = pendingPickGeneration
        pendingPickTarget = null
        if (pendingTarget != null) {
            if (!isMediaAssociationPickStillCurrent(
                    snapshotItemId = pendingTarget.itemId,
                    snapshotMediaUri = pendingTarget.mediaUri,
                    currentItemId = currentTarget.itemId,
                    currentMediaUri = currentTarget.mediaUri,
                    snapshotGeneration = pendingGeneration,
                    currentGeneration = generation,
                )
            ) {
                return
            }
            if (pendingTarget.itemId != mediaId || pendingTarget.mediaUri != mediaUri) return
        }
        if (!isMediaAssociationPickStillCurrent(
                snapshotItemId = mediaId,
                snapshotMediaUri = mediaUri,
                currentItemId = currentTarget.itemId,
                currentMediaUri = currentTarget.mediaUri,
                snapshotGeneration = 0,
                currentGeneration = 0,
            )
        ) {
            return
        }
        val requestGeneration = ++generation
        coroutineScope.launch {
            if (!currentCoroutineContext().isActive ||
                !isRequestCurrent(mediaId, mediaUri, requestGeneration)
            ) {
                return@launch
            }
            val (pickedName, mimeType, language) = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                val name = resolveDocumentName(context, uri)
                Triple(
                    name,
                    SubtitleFilePolicy.inferMimeType(name),
                    SubtitleFilePolicy.inferLanguage(name),
                )
            }
            if (!currentCoroutineContext().isActive ||
                !isRequestCurrent(mediaId, mediaUri, requestGeneration)
            ) {
                return@launch
            }
            if (mimeType == null) {
                showHud(
                    PlayerHud(
                        AppIcons.Subtitles,
                        context.getString(R.string.player_hud_subtitle_unsupported),
                    ),
                )
                return@launch
            }
            val pickedSource = externalSubtitleSource(context, pickedName, language)
            val subtitleLabel = localizedSubtitleLabel(
                context,
                pickedSource.fileName,
                pickedSource.language,
            )
            val inspection = withContext(Dispatchers.IO) {
                inspectSubtitleFile(context, uri, mimeType)
            }
            if (!isRequestCurrent(mediaId, mediaUri, requestGeneration)) return@launch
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
            val pickedUri = uri.toString()
            val transformResolution = withContext(Dispatchers.IO) {
                val existingAssociation = runCatching { subtitleStore.get(mediaUri) }.getOrNull()
                val storedPreference = runCatching { transformStore.load(mediaUri) }.getOrNull()
                resolveSubtitleTransformForPick(
                    pickedUri = pickedUri,
                    existingAssociationUri = existingAssociation?.uri,
                    storedPreference = storedPreference,
                )
            }
            if (!isRequestCurrent(mediaId, mediaUri, requestGeneration)) return@launch
            val preference = transformResolution.preference
            val preparedResult = prepareSubtitleUri(pickedUri, mimeType, preference)
            val prepared = preparedResult.getOrNull()
            if (prepared == null) {
                if (isRequestCurrent(mediaId, mediaUri, requestGeneration)) {
                    showHud(
                        PlayerHud(
                            AppIcons.Subtitles,
                            context.getString(R.string.player_hud_subtitle_transform_failed),
                        ),
                    )
                }
                return@launch
            }
            if (!isRequestCurrent(mediaId, mediaUri, requestGeneration)) {
                prepared.tempFile?.delete()
                return@launch
            }
            val attached = runCatching {
                engine.attachExternalSubtitle(
                    uri = prepared.uri,
                    mimeType = mimeType,
                    language = pickedSource.language,
                    label = subtitleLabel,
                    originalUri = uri.toString(),
                    expectedMediaId = mediaId.toString(),
                    expectedMediaUri = mediaUri,
                    isTargetStillCurrent = {
                        isRequestCurrent(mediaId, mediaUri, requestGeneration)
                    },
                )
            }
            val outcome = attached.getOrNull()
            if (outcome != ExternalSubtitleAttachOutcome.ATTACHED ||
                !isRequestCurrent(mediaId, mediaUri, requestGeneration)
            ) {
                prepared.tempFile?.delete()
                if (attached.isFailure && isRequestCurrent(mediaId, mediaUri, requestGeneration)) {
                    showHud(
                        PlayerHud(
                            AppIcons.Subtitles,
                            context.getString(R.string.player_hud_subtitle_add_failed),
                        ),
                    )
                }
                return@launch
            }
            source = pickedSource
            transform = preference
            committedTransform = preference
            activeOriginalUri = uri.toString()
            activeMimeType = mimeType
            activeMediaUri = mediaUri
            activeMediaId = mediaId
            replaceTransformTempFile(prepared.tempFile)
            withContext(Dispatchers.IO) {
                if (transformResolution.clearStoredPreference) {
                    runCatching { transformStore.clear(mediaUri) }
                }
                runCatching {
                    subtitleStore.put(
                        mediaUri = mediaUri,
                        association = SubtitleAssociation(
                            uri = pickedUri,
                            mimeType = mimeType,
                            language = pickedSource.language,
                            label = pickedSource.fileName,
                        ),
                    )
                }
            }
            if (!isRequestCurrent(mediaId, mediaUri, requestGeneration)) return@launch
            showHud(
                PlayerHud(
                    AppIcons.Subtitles,
                    context.getString(
                        R.string.player_hud_subtitle_added,
                        subtitleLabel,
                    ),
                ),
            )
        }
    }

    fun remove(mediaUri: String) {
        generation++
        transformRequestId++
        pendingPickTarget = null
        activeOriginalUri = null
        activeMimeType = null
        activeMediaUri = null
        activeMediaId = null
        clearTransformTempFile()
        val removed = runCatching { engine.clearExternalSubtitle() }
        if (removed.isSuccess) {
            source = null
            transform = SubtitleTransformPreference()
            committedTransform = SubtitleTransformPreference()
            coroutineScope.launch {
                withContext(Dispatchers.IO) {
                    runCatching { subtitleStore.removeByUser(mediaUri) }
                    runCatching { transformStore.clear(mediaUri) }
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
        val requestGeneration = generation
        var previousAssociation: SubtitleAssociation? = null
        val restoreOutcome = withContext(Dispatchers.IO) {
            val storedAssociation = runCatching { subtitleStore.get(mediaUri) }.getOrNull()
            previousAssociation = storedAssociation
            val association = if (forceAutoMatch) null else storedAssociation
            if (association == null) {
                resolveAutoMatchedSubtitle(mediaUri, mediaFileName, mediaRelativePath, forceAutoMatch)
            } else {
                val parsedUri = runCatching { Uri.parse(association.uri) }.getOrNull()
                    ?: return@withContext SubtitleRestoreOutcome.Unavailable
                if (inspectSubtitleFile(context, parsedUri, association.mimeType) ==
                    SubtitleInspection.VALID
                ) {
                    val preference = runCatching { transformStore.load(mediaUri) }.getOrNull()
                        ?: SubtitleTransformPreference()
                    SubtitleRestoreOutcome.Available(association, preference)
                } else {
                    SubtitleRestoreOutcome.Unavailable
                }
            }
        }
        if (!currentCoroutineContext().isActive ||
            !isRequestCurrent(itemId, mediaUri, requestGeneration)
        ) {
            return
        }
        when (restoreOutcome) {
            SubtitleRestoreOutcome.Missing -> {
                restoreTracker.markCompleted(itemId, mediaUri)
                if (forceAutoMatch) {
                    previousAssociation?.let { association ->
                        withContext(Dispatchers.IO) {
                            runCatching { subtitleStore.put(mediaUri, association) }
                        }
                    }
                    showHud(
                        PlayerHud(
                            AppIcons.Subtitles,
                            context.getString(R.string.player_hud_subtitle_auto_match_missing),
                        ),
                    )
                }
            }
            SubtitleRestoreOutcome.Unavailable -> {
                // 保留关联与未完成守卫，文件恢复可读后重试播放可再次尝试恢复。
                showHud(
                    PlayerHud(
                        AppIcons.Subtitles,
                        context.getString(R.string.player_hud_subtitle_unavailable),
                    ),
                )
            }

            is SubtitleRestoreOutcome.AutoMatched -> {
                val matched = restoreOutcome
                val autoSource = ExternalSubtitleSource(
                    fileName = matched.candidate.fileName.trim()
                        .substringAfterLast('/')
                        .substringAfterLast('\\')
                        .ifEmpty { context.getString(R.string.player_external_subtitle_fallback) },
                    language = matched.language,
                )
                val autoLabel = localizedSubtitleLabel(
                    context,
                    autoSource.fileName,
                    autoSource.language,
                )
                if (engine.isExternalSubtitleAttached(matched.candidate.uri, matched.mimeType)) {
                    if (!isRequestCurrent(itemId, mediaUri, requestGeneration)) return
                    source = autoSource
                    transform = matched.preference
                    committedTransform = matched.preference
                    activeOriginalUri = matched.candidate.uri
                    activeMimeType = matched.mimeType
                    activeMediaUri = mediaUri
                    activeMediaId = itemId
                    if (forceAutoMatch) {
                        withContext(Dispatchers.IO) {
                            runCatching { subtitleStore.remove(mediaUri) }
                            runCatching { subtitleStore.clearAutoMatchDismissed(mediaUri) }
                        }
                    }
                    restoreTracker.markCompleted(itemId, mediaUri)
                    return
                }
                val preparedResult = prepareSubtitleUri(
                    originalUri = matched.candidate.uri,
                    mimeType = matched.mimeType,
                    preference = matched.preference,
                )
                val prepared = preparedResult.getOrNull()
                if (prepared == null) {
                    if (isRequestCurrent(itemId, mediaUri, requestGeneration)) {
                        AppLog.w(TAG, "准备自动匹配合名字幕失败 uri=${matched.candidate.uri}")
                    }
                    return
                }
                if (!isRequestCurrent(itemId, mediaUri, requestGeneration)) {
                    prepared.tempFile?.delete()
                    return
                }
                val attached = runCatching {
                    engine.attachExternalSubtitle(
                        uri = prepared.uri,
                        mimeType = matched.mimeType,
                        language = autoSource.language,
                        label = autoLabel,
                        originalUri = matched.candidate.uri,
                        expectedMediaId = itemId.toString(),
                        expectedMediaUri = mediaUri,
                        isTargetStillCurrent = {
                            isRequestCurrent(itemId, mediaUri, requestGeneration)
                        },
                        forceSelect = false,
                    )
                }
                val outcome = attached.getOrNull()
                if (outcome == ExternalSubtitleAttachOutcome.ATTACHED &&
                    isRequestCurrent(itemId, mediaUri, requestGeneration)
                ) {
                    source = autoSource
                    transform = matched.preference
                    committedTransform = matched.preference
                    activeOriginalUri = matched.candidate.uri
                    activeMimeType = matched.mimeType
                    activeMediaUri = mediaUri
                    activeMediaId = itemId
                    replaceTransformTempFile(prepared.tempFile)
                    if (forceAutoMatch) {
                        withContext(Dispatchers.IO) {
                            runCatching { subtitleStore.remove(mediaUri) }
                            runCatching { subtitleStore.clearAutoMatchDismissed(mediaUri) }
                        }
                    }
                    restoreTracker.markCompleted(itemId, mediaUri)
                    showHud(
                        PlayerHud(
                            AppIcons.Subtitles,
                            context.getString(R.string.player_hud_subtitle_added, autoLabel),
                        ),
                    )
                } else {
                    prepared.tempFile?.delete()
                    if (!isRequestCurrent(itemId, mediaUri, requestGeneration)) return
                    if (outcome == ExternalSubtitleAttachOutcome.TARGET_CHANGED) return
                    AppLog.w(
                        TAG,
                        "自动附加同名字幕失败 uri=${matched.candidate.uri} outcome=$outcome",
                    )
                }
            }

            is SubtitleRestoreOutcome.Available -> {
                val restored = restoreOutcome.association
                val preference = restoreOutcome.preference
                val restoredSource = restoredSubtitleSource(context, restored)
                val restoredLabel = localizedSubtitleLabel(
                    context,
                    restoredSource.fileName,
                    restoredSource.language,
                )
                if (engine.isExternalSubtitleAttached(restored.uri, restored.mimeType)) {
                    if (!isRequestCurrent(itemId, mediaUri, requestGeneration)) return
                    source = restoredSource
                    transform = preference
                    committedTransform = preference
                    activeOriginalUri = restored.uri
                    activeMimeType = restored.mimeType
                    activeMediaUri = mediaUri
                    activeMediaId = itemId
                    restoreTracker.markCompleted(itemId, mediaUri)
                    return
                }
                val preparedResult = prepareSubtitleUri(
                    originalUri = restored.uri,
                    mimeType = restored.mimeType,
                    preference = preference,
                )
                val prepared = preparedResult.getOrNull()
                if (prepared == null) {
                    if (isRequestCurrent(itemId, mediaUri, requestGeneration)) {
                        showHud(
                            PlayerHud(
                                AppIcons.Subtitles,
                                context.getString(R.string.player_hud_subtitle_unavailable),
                            ),
                        )
                    }
                    return
                }
                if (!isRequestCurrent(itemId, mediaUri, requestGeneration)) {
                    prepared.tempFile?.delete()
                    return
                }
                val attached = runCatching {
                    engine.attachExternalSubtitle(
                        uri = prepared.uri,
                        mimeType = restored.mimeType,
                        language = restoredSource.language,
                        label = restoredLabel,
                        originalUri = restored.uri,
                        expectedMediaId = itemId.toString(),
                        expectedMediaUri = mediaUri,
                        isTargetStillCurrent = {
                            isRequestCurrent(itemId, mediaUri, requestGeneration)
                        },
                        forceSelect = false,
                    )
                }
                val outcome = attached.getOrNull()
                if (outcome == ExternalSubtitleAttachOutcome.ATTACHED &&
                    isRequestCurrent(itemId, mediaUri, requestGeneration)
                ) {
                    source = restoredSource
                    transform = preference
                    committedTransform = preference
                    activeOriginalUri = restored.uri
                    activeMimeType = restored.mimeType
                    activeMediaUri = mediaUri
                    activeMediaId = itemId
                    replaceTransformTempFile(prepared.tempFile)
                    restoreTracker.markCompleted(itemId, mediaUri)
                } else {
                    prepared.tempFile?.delete()
                    if (!isRequestCurrent(itemId, mediaUri, requestGeneration)) return
                    if (outcome == ExternalSubtitleAttachOutcome.TARGET_CHANGED) return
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

    /** 在 IO 线程查找同目录同名外挂字幕；用户手动移除关闭或已关闭/改选内嵌字幕轨道时返回 Missing。 */
    private suspend fun resolveAutoMatchedSubtitle(
        mediaUri: String,
        mediaFileName: String,
        mediaRelativePath: String,
        forceAutoMatch: Boolean,
    ): SubtitleRestoreOutcome {
        if (mediaFileName.isBlank()) {
            return SubtitleRestoreOutcome.Missing
        }
        if (!forceAutoMatch) {
            if (subtitleStore.isAutoMatchDismissed(mediaUri)) {
                return SubtitleRestoreOutcome.Missing
            }
            val trackPreference = trackPreferenceStore?.load(mediaUri)
            if (trackPreference != null &&
                (trackPreference.subtitlesOff || trackPreference.subtitle != null)
            ) {
                return SubtitleRestoreOutcome.Missing
            }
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
        val candidate = selection.subtitle ?: return SubtitleRestoreOutcome.Missing
        val mimeType = SubtitleFilePolicy.inferMimeType(candidate.fileName)
            ?: return SubtitleRestoreOutcome.Missing
        val parsedUri = runCatching { Uri.parse(candidate.uri) }.getOrNull()
            ?: return SubtitleRestoreOutcome.Missing
        if (inspectSubtitleFile(context, parsedUri, mimeType) != SubtitleInspection.VALID) {
            AppLog.w(TAG, "自动匹配字幕不可读或内容无效 uri=${candidate.uri}")
            return SubtitleRestoreOutcome.Missing
        }
        val preference = runCatching { transformStore.load(mediaUri) }.getOrNull()
            ?: SubtitleTransformPreference()
        return SubtitleRestoreOutcome.AutoMatched(
            candidate = candidate,
            mimeType = mimeType,
            language = SubtitleFilePolicy.inferLanguage(candidate.fileName),
            preference = preference,
        )
    }

    private fun requestTransform(next: SubtitleTransformPreference) {
        val clamped = next.copy(
            offsetMs = ExternalSubtitleTransform.coerceOffset(next.offsetMs),
        )
        if (clamped == transform) return
        val mediaUri = activeMediaUri
        val mediaId = activeMediaId
        val originalUri = activeOriginalUri
        val mimeType = activeMimeType
        val currentSource = source
        if (mediaId == null ||
            mediaUri == null ||
            originalUri == null ||
            mimeType == null ||
            currentSource == null
        ) {
            transform = clamped
            committedTransform = clamped
            return
        }
        val requestId = ++transformRequestId
        val requestGeneration = generation
        transform = clamped
        coroutineScope.launch {
            val prepared = prepareSubtitleUri(originalUri, mimeType, clamped).getOrNull()
            if (requestId != transformRequestId ||
                !isRequestCurrent(mediaId, mediaUri, requestGeneration)
            ) {
                prepared?.tempFile?.delete()
                return@launch
            }
            if (prepared == null) {
                transform = committedTransform
                showHud(
                    PlayerHud(
                        AppIcons.Subtitles,
                        context.getString(R.string.player_hud_subtitle_invalid_format),
                    ),
                )
                return@launch
            }
            val subtitleLabel = localizedSubtitleLabel(
                context,
                currentSource.fileName,
                currentSource.language,
            )
            val attached = runCatching {
                engine.attachExternalSubtitle(
                    uri = prepared.uri,
                    mimeType = mimeType,
                    language = currentSource.language,
                    label = subtitleLabel,
                    originalUri = originalUri,
                    expectedMediaId = mediaId.toString(),
                    expectedMediaUri = mediaUri,
                    isTargetStillCurrent = {
                        requestId == transformRequestId &&
                            isRequestCurrent(mediaId, mediaUri, requestGeneration)
                    },
                )
            }
            val outcome = attached.getOrNull()
            val stillCurrent = requestId == transformRequestId &&
                isRequestCurrent(mediaId, mediaUri, requestGeneration)
            if (outcome == ExternalSubtitleAttachOutcome.ATTACHED && stillCurrent) {
                replaceTransformTempFile(prepared.tempFile)
                transform = clamped
                committedTransform = clamped
                withContext(Dispatchers.IO) {
                    runCatching { transformStore.save(mediaUri, clamped) }
                }
                showHud(
                    PlayerHud(
                        AppIcons.Subtitles,
                        context.getString(R.string.player_hud_subtitle_transform_applied),
                    ),
                )
            } else {
                prepared.tempFile?.delete()
                if (outcome == ExternalSubtitleAttachOutcome.TARGET_CHANGED || !stillCurrent) {
                    return@launch
                }
                transform = committedTransform
                showHud(
                    PlayerHud(
                        AppIcons.Subtitles,
                        context.getString(R.string.player_hud_subtitle_transform_failed),
                    ),
                )
            }
        }
    }

    private suspend fun prepareSubtitleUri(
        originalUri: String,
        mimeType: String,
        preference: SubtitleTransformPreference,
    ): Result<PreparedSubtitleUri> {
        if (preference.isDefault) {
            return Result.success(PreparedSubtitleUri(uri = originalUri, tempFile = null))
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val bytes = readFullSubtitleBytes(originalUri)
                val decoded = ExternalSubtitleTransform.decode(bytes, preference.encoding)
                    ?: error("字幕编码无法解码")
                if (!SubtitleFilePolicy.isValidContent(mimeType, decoded)) {
                    error("字幕内容无效")
                }
                val shifted = ExternalSubtitleTransform.applyTimeOffset(
                    decoded,
                    mimeType,
                    preference.offsetMs,
                )
                val directory = File(context.cacheDir, TRANSFORM_CACHE_DIR).apply { mkdirs() }
                val file = File(directory, "subtitle-${System.nanoTime()}.txt")
                file.writeText(shifted, Charsets.UTF_8)
                PreparedSubtitleUri(uri = Uri.fromFile(file).toString(), tempFile = file)
            }.onFailure { error ->
                AppLog.w(TAG, "准备变换外挂字幕失败 uri=$originalUri", error)
            }
        }
    }

    private fun readFullSubtitleBytes(uri: String): ByteArray {
        val input = context.contentResolver.openInputStream(Uri.parse(uri))
            ?: error("无法读取外挂字幕")
        return input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(SUBTITLE_READ_BUFFER_BYTES)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > SubtitleFilePolicy.MAX_SUBTITLE_BYTES) {
                    error("字幕文件过大")
                }
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        }
    }

    private fun replaceTransformTempFile(newFile: File?) {
        val previous = transformTempFile
        transformTempFile = newFile
        if (previous != null && previous != newFile) {
            runCatching { previous.delete() }
        }
    }

    private fun clearTransformTempFile() {
        transformTempFile?.let { file -> runCatching { file.delete() } }
        transformTempFile = null
    }

    private companion object {
        const val TRANSFORM_CACHE_DIR = "external_subtitles_player"
        const val SUBTITLE_READ_BUFFER_BYTES = 16 * 1024
    }
}

private sealed interface SubtitleRestoreOutcome {
    data object Missing : SubtitleRestoreOutcome
    data object Unavailable : SubtitleRestoreOutcome
    data class Available(
        val association: SubtitleAssociation,
        val preference: SubtitleTransformPreference,
    ) : SubtitleRestoreOutcome
    data class AutoMatched(
        val candidate: SubtitleAutoMatchCandidate,
        val mimeType: String,
        val language: String?,
        val preference: SubtitleTransformPreference,
    ) : SubtitleRestoreOutcome
}

@Composable
internal fun rememberPlayerExternalSubtitle(
    engine: PlaybackEngine,
    player: Player,
    subtitleStore: SubtitleAssociationStore,
    mediaId: Long,
    mediaUri: String,
    showHud: (PlayerHud) -> Unit,
    trackPreferenceStore: PlayerTrackPreferenceStorage? = null,
): PlayerExternalSubtitleController {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val latestShowHud by rememberUpdatedState(showHud)
    val latestMediaTarget by rememberUpdatedState(ExternalSubtitleMediaTarget(mediaId, mediaUri))
    var pendingPickItemId by rememberSaveable { mutableStateOf(Long.MIN_VALUE) }
    var pendingPickMediaUri by rememberSaveable { mutableStateOf("") }
    val transformStore = remember(context) {
        SharedPreferencesExternalSubtitleTransformStore(context.applicationContext)
    }
    val authorizedTreeStore = remember { AuthorizedSubtitleTreeStore.shared(context) }
    val controller = remember(
        context,
        engine,
        player,
        subtitleStore,
        transformStore,
        authorizedTreeStore,
        coroutineScope,
        trackPreferenceStore,
    ) {
        PlayerExternalSubtitleController(
            context = context,
            engine = engine,
            player = player,
            subtitleStore = subtitleStore,
            transformStore = transformStore,
            coroutineScope = coroutineScope,
            showHud = { hud -> latestShowHud(hud) },
            currentMediaTarget = { latestMediaTarget },
            trackPreferenceStore = trackPreferenceStore,
            authorizedTreeStore = authorizedTreeStore,
        )
    }
    val treePicker = rememberAuthorizedTreePicker { treeUri, target ->
        controller.onDirectoryPicked(treeUri, target)
    }
    val launcher = rememberLauncherForActivityResult(
        AppInitiatedOpenDocumentContract,
    ) { uri ->
        val targetItemId = pendingPickItemId
        val targetMediaUri = pendingPickMediaUri
        pendingPickItemId = Long.MIN_VALUE
        pendingPickMediaUri = ""
        if (uri != null && targetItemId != Long.MIN_VALUE) {
            controller.onDocumentPicked(uri, targetItemId, targetMediaUri)
        }
    }
    LaunchedEffect(controller, launcher) {
        controller.setPickerLauncher {
            pendingPickItemId = latestMediaTarget.itemId
            pendingPickMediaUri = latestMediaTarget.mediaUri
            val launched = launchAppInitiatedExternalActivity {
                launcher.launch(SUBTITLE_PICKER_MIME_TYPES)
            }
            if (!launched) {
                pendingPickItemId = Long.MIN_VALUE
                pendingPickMediaUri = ""
            }
        }
    }
    LaunchedEffect(controller, treePicker) {
        controller.setDirectoryPickerLauncher { target -> treePicker.launch(target) }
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
    val legacyName = PlaybackTrackPolicy.legacyLanguageDisplayName(language)
    return if (prefix == localizedName || prefix == legacyName) {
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
