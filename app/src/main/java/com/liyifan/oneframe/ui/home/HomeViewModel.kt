/*
[INPUT]: 依赖 android.content（Context、ContentResolver）、androidx.annotation.StringRes、androidx.lifecycle.ViewModel/ViewModelProvider、kotlinx.coroutines（Dispatchers、flow.flowOn 与其余 flow 操作符）、R.string 的 home_* 与 folder_alias_error_* 字符串资源；依赖 data.MediaRepository、FolderRenameResult、ImportedFolderEntity、MediaItemEntity、MediaStoreScanner；依赖 domain.MediaType、ContinueWatchingPolicy、RelativeFolderTree、NaturalOrder、HomeLibraryPolicy、HomePlayedKey、FolderRescanPolicy、FolderAliasPolicy、FolderAliasError、ImportSummary
[OUTPUT]: 导出 HomeViewModel、HomeUiState、FolderSummary（含封面条目）、ContinueCardState、HomeMessage（资源 ID 与参数）、RescanUiState（scanningFolderId 与 HomeMessage 结果 message）、renamingFolderId 及 consumeRescanMessage；文件内 internal 导出 folderRenameResultMessage、rescanResultMessage、HomeMessage.resolveText 与兼容纯文本映射 folderRenameErrorMessage
[POS]: ui/home 的状态持有者。合并观察导入文件夹、全部媒体条目与收藏条目，并通过 flowOn(Dispatchers.Default) 在后台线程计算文件夹汇总与封面、分组、最近播放列表（HomeLibraryPolicy 排序截断）、收藏列表和首页继续观看卡片，处理移除文件夹、重命名文件夹显示名、清空最近播放记录与单文件夹重新扫描；重新扫描在 IO 协程扫描 MediaStore、按 sourcePath 构建 FolderRescanPolicy 计划并调用 MediaRepository.importFolders 增量落库，经 RescanUiState 反馈进行中 folderId 与资源化结果消息；renameFolder 调用 repository.renameFolder，成功后文件夹 Flow 自动刷新，结果或错误以 HomeMessage 复用 RescanUiState.message 供 Snackbar 展示，页面按当前语言解析文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import android.content.ContentResolver
import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.FolderRenameResult
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.FolderOrganizationResult
import com.liyifan.oneframe.data.MediaStoreScanner
import com.liyifan.oneframe.domain.ContinueCandidate
import com.liyifan.oneframe.domain.ContinueWatchingPolicy
import com.liyifan.oneframe.domain.FolderAliasError
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.FolderRescanPolicy
import com.liyifan.oneframe.domain.HomeLibraryPolicy
import com.liyifan.oneframe.domain.HomePlayedKey
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.NaturalOrder
import com.liyifan.oneframe.domain.ImportedFolderOrganizationPolicy
import com.liyifan.oneframe.domain.RelativeFolderTree
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FolderSummary(
    val folder: ImportedFolderEntity,
    val videoCount: Int,
    val audioCount: Int,
    val subfolderCount: Int,
    val totalSizeBytes: Long,
    val coverItems: List<MediaItemEntity>,
)

data class FolderGroupSummary(
    val parentPath: String,
    val title: String,
    val folders: List<FolderSummary>,
)

data class ContinueCardState(
    val primaryItem: MediaItemEntity,
    val nextItem: MediaItemEntity?,
    val isResume: Boolean,
    val lastPlayedItem: MediaItemEntity,
)

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Ready(
        val folders: List<FolderSummary>,
        val folderGroups: List<FolderGroupSummary> = emptyList(),
        val continueCard: ContinueCardState?,
        val recentlyPlayed: List<MediaItemEntity>,
        val favorites: List<MediaItemEntity>,
        val totalMediaCount: Int,
    ) : HomeUiState
}

/** 首页一次性提示与重命名错误消息；resId 与 args 交由页面按当前语言解析文案。 */
data class HomeMessage(
    @StringRes val resId: Int,
    val args: List<Any> = emptyList(),
)

/** 按当前 Context 语言解析 HomeMessage 文案。 */
internal fun HomeMessage.resolveText(context: Context): String =
    if (args.isEmpty()) {
        context.getString(resId)
    } else {
        context.getString(resId, *args.toTypedArray())
    }

/** 重新扫描状态：scanningFolderId 非空时表示正在扫描该文件夹；message 为待展示一次的结果消息。 */
data class RescanUiState(
    val scanningFolderId: Long? = null,
    val message: HomeMessage? = null,
)

class HomeViewModel(
    private val repository: MediaRepository,
    private val contentResolver: ContentResolver? = null,
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> =
        combine(
            repository.observeFolders(),
            repository.observeAllItems(),
            repository.observeFavorites(),
        ) { folders, items, favorites ->
            buildReadyState(folders, items, favorites)
        }.flowOn(Dispatchers.Default).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HomeUiState.Loading,
        )

    private val _rescanState = MutableStateFlow(RescanUiState())
    val rescanState: StateFlow<RescanUiState> = _rescanState.asStateFlow()

    private val _renamingFolderId = MutableStateFlow<Long?>(null)
    val renamingFolderId: StateFlow<Long?> = _renamingFolderId.asStateFlow()

    private var folderOperationJob: Job? = null

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
        }
    }

    /**
     * 重命名导入文件夹在媒体库中的显示名称；成功后文件夹 Flow 自动刷新。
     * 同一时间只允许一个重命名任务；结果消息写入 RescanUiState.message 供首页 Snackbar 展示。
     * 回调参数为 null 表示成功，非空为资源化错误消息；异常转换为失败消息不抛出。
     */
    fun renameFolder(folderId: Long, newName: String, onResult: (HomeMessage?) -> Unit = {}) {
        if (_renamingFolderId.value != null) return
        _renamingFolderId.value = folderId
        viewModelScope.launch {
            val normalized = FolderAliasPolicy.normalizeAlias(newName)
            val error = try {
                folderRenameResultMessage(repository.renameFolder(folderId, newName))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                HomeMessage(R.string.home_rename_failed)
            } finally {
                _renamingFolderId.value = null
            }
            val message = error ?: HomeMessage(
                R.string.home_rename_success_format,
                listOf(normalized),
            )
            _rescanState.update { it.copy(message = message) }
            onResult(error)
        }
    }

    /** 把同一父级下的已导入文件夹合并归入父级文件夹。 */
    fun mergeFoldersIntoParent(parentSourcePath: String) {
        if (folderOperationJob?.isActive == true) return
        folderOperationJob = viewModelScope.launch {
            val result = try {
                repository.mergeGroupIntoParent(parentSourcePath)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                FolderOrganizationResult(success = false)
            }
            val message = when {
                !result.success -> HomeMessage(R.string.home_folder_operation_failed)
                result.foldersChanged == 0 -> HomeMessage(R.string.home_folder_operation_empty)
                else -> HomeMessage(
                    R.string.home_merge_success_format,
                    listOf(
                        result.foldersChanged,
                        result.itemsMoved,
                        result.targetName ?: ImportedFolderOrganizationPolicy.mergeTargetName(parentSourcePath),
                    ),
                )
            }
            _rescanState.update { it.copy(message = message) }
        }
    }

    /** 把已导入父文件夹按子目录拆分成多个独立文件夹。 */
    fun expandFolderIntoChildren(folderId: Long) {
        if (folderOperationJob?.isActive == true) return
        folderOperationJob = viewModelScope.launch {
            val result = try {
                repository.expandFolderIntoChildren(folderId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                FolderOrganizationResult(success = false)
            }
            val message = when {
                !result.success -> HomeMessage(R.string.home_folder_operation_failed)
                result.foldersChanged == 0 -> HomeMessage(R.string.home_folder_operation_empty)
                else -> HomeMessage(
                    R.string.home_expand_success_format,
                    listOf(result.foldersChanged),
                )
            }
            _rescanState.update { it.copy(message = message) }
        }
    }

    fun clearRecentlyPlayed() {
        viewModelScope.launch {
            repository.clearRecentlyPlayed()
        }
    }

    /** 重新扫描已导入文件夹对应系统目录，增量补充新媒体文件；同一时间只允许一个扫描任务。 */
    fun rescanFolder(folderId: Long) {
        if (_rescanState.value.scanningFolderId != null) return
        val resolver = contentResolver
        if (resolver == null) {
            _rescanState.update { it.copy(message = HomeMessage(R.string.home_rescan_failed)) }
            return
        }
        _rescanState.update { it.copy(scanningFolderId = folderId, message = null) }
        viewModelScope.launch {
            var message = HomeMessage(R.string.home_rescan_failed)
            try {
                message = performRescan(folderId, resolver)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                message = HomeMessage(R.string.home_rescan_failed)
            } finally {
                _rescanState.update { it.copy(scanningFolderId = null) }
            }
            _rescanState.update { it.copy(message = message) }
        }
    }

    /** 消费已展示的重新扫描结果消息。 */
    fun consumeRescanMessage() {
        _rescanState.update { it.copy(message = null) }
    }

    private suspend fun performRescan(folderId: Long, resolver: ContentResolver): HomeMessage {
        val folder = repository.getFolderById(folderId)
            ?: return HomeMessage(R.string.home_rescan_folder_missing)
        val candidates = MediaStoreScanner.scan(resolver)
        if (repository.getFolderById(folderId) == null) {
            return HomeMessage(R.string.home_rescan_folder_missing)
        }
        val plan = FolderRescanPolicy.buildPlan(
            importedSourcePath = folder.sourcePath,
            importedName = folder.name,
            candidates = candidates,
        ) ?: return HomeMessage(R.string.home_rescan_no_media)
        val summary = repository.importFolders(listOf(plan))
        return rescanResultMessage(summary)
    }

    private fun buildReadyState(
        folders: List<ImportedFolderEntity>,
        items: List<MediaItemEntity>,
        favorites: List<MediaItemEntity>,
    ): HomeUiState.Ready {
        val itemsByFolder = items.groupBy { it.folderId }
        val summaries = folders.map { folder ->
            val folderItems = itemsByFolder[folder.id].orEmpty()
            val videos = folderItems.filter { it.mediaType == MediaType.VIDEO }
            val coverPool = videos.ifEmpty { folderItems }
            FolderSummary(
                folder = folder,
                videoCount = videos.size,
                audioCount = folderItems.count { it.mediaType == MediaType.AUDIO },
                subfolderCount = RelativeFolderTree.allDirectoryPaths(folderItems.map { it.parentPath }).size,
                totalSizeBytes = folderItems.sumOf { it.sizeBytes },
                coverItems = coverPool
                    .sortedWith { first, second -> NaturalOrder.compare(first.relativePath, second.relativePath) }
                    .take(4),
            )
        }
        val itemsById = items.associateBy { it.id }
        val continueCard = ContinueWatchingPolicy
            .suggest(items.map { it.toContinueCandidate() })
            ?.let { suggestion ->
                val primary = itemsById[suggestion.primaryItemId] ?: return@let null
                ContinueCardState(
                    primaryItem = primary,
                    nextItem = suggestion.nextItemId?.let { itemsById[it] },
                    isResume = suggestion.primaryIsResume,
                    lastPlayedItem = itemsById[suggestion.lastPlayedItemId] ?: primary,
                )
            }
        val recentlyPlayed = HomeLibraryPolicy
            .recentlyPlayedIds(items.map { HomePlayedKey(id = it.id, lastPlayedAt = it.lastPlayedAt) })
            .mapNotNull { itemsById[it] }
        val folderGroups = ImportedFolderOrganizationPolicy
            .groupIndices(folders.map { it.sourcePath })
            .map { group ->
                FolderGroupSummary(
                    parentPath = group.parentPath,
                    title = ImportedFolderOrganizationPolicy.mergeTargetName(group.parentPath),
                    folders = group.indices.map { summaries[it] },
                )
            }
        return HomeUiState.Ready(
            folders = summaries,
            folderGroups = folderGroups,
            continueCard = continueCard,
            recentlyPlayed = recentlyPlayed,
            favorites = favorites,
            totalMediaCount = items.size,
        )
    }

    companion object {
        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                HomeViewModel(
                    repository = repository,
                    contentResolver = application?.contentResolver,
                )
            }
        }
    }
}

/** 将文件夹重命名结果映射为资源消息；成功返回 null。 */
internal fun folderRenameResultMessage(result: FolderRenameResult): HomeMessage? = when (result) {
    FolderRenameResult.Success -> null
    is FolderRenameResult.Invalid -> HomeMessage(
        resId = when (result.error) {
            FolderAliasError.EMPTY -> R.string.folder_alias_error_empty
            FolderAliasError.TOO_LONG -> R.string.folder_alias_error_too_long
            FolderAliasError.INVALID_CHARACTER -> R.string.folder_alias_error_invalid
        },
        args = when (result.error) {
            FolderAliasError.TOO_LONG -> listOf(FolderAliasPolicy.MAX_ALIAS_CODE_POINTS)
            FolderAliasError.EMPTY,
            FolderAliasError.INVALID_CHARACTER -> emptyList()
        },
    )
    FolderRenameResult.NotFound -> HomeMessage(R.string.home_rename_folder_missing)
    FolderRenameResult.Failure -> HomeMessage(R.string.home_rename_failed)
}

/** 根据导入汇总生成资源化重新扫描结果；没有新增文件时提示已是最新。 */
internal fun rescanResultMessage(summary: ImportSummary): HomeMessage =
    if (summary.filesImported > 0) {
        HomeMessage(
            R.string.home_rescan_result_format,
            listOf(summary.filesImported),
        )
    } else {
        HomeMessage(R.string.home_rescan_up_to_date)
    }

/** 旧纯文本映射，供既有纯逻辑测试与兼容保留；运行时展示改用 folderRenameResultMessage。 */
internal fun folderRenameErrorMessage(result: FolderRenameResult): String? = when (result) {
    FolderRenameResult.Success -> null
    is FolderRenameResult.Invalid -> FolderAliasPolicy.aliasErrorMessage(result.error)
    FolderRenameResult.NotFound -> FolderAliasPolicy.MESSAGE_FOLDER_MISSING
    FolderRenameResult.Failure -> FolderAliasPolicy.MESSAGE_RENAME_FAILED
}

private fun MediaItemEntity.toContinueCandidate(): ContinueCandidate = ContinueCandidate(
    id = id,
    folderId = folderId,
    parentPath = parentPath,
    fileName = fileName,
    mediaType = mediaType.name,
    positionMs = positionMs,
    durationMs = durationMs,
    lastPlayedAtMs = lastPlayedAt,
)
