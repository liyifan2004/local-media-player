/*
[INPUT]: 依赖 androidx.annotation.StringRes 与 R.string 的 folder_* 字符串资源；依赖 data（ImportedFolderEntity、MediaItemEntity、MediaAssociationSnapshot、MediaRemovalResult）；依赖 domain（FolderDirectoryNode、FolderSearchPolicy、MediaSelectionTarget、MediaSortField、MediaTypeFilter、PlaybackFilter、SortDirection、TagSummary）；依赖 ui.components（AppUiMessage、AppUiUndoAction、appUiResource、appUiText）
[OUTPUT]: 导出 toSelectionTarget、MediaUndo（含标签关联与外挂字幕/歌词关联快照）、FolderUndoAction、FolderMessage（Info / Undoable / LocalizedInfo / LocalizedUndoable，可撤销消息携带撤销动作）、FolderMessage.toUiMessage() 统一消息薄映射、FolderUiState（含显式 selectionMode 标志、loadFailed 加载失败标志与展开宽度双窗格 detailSubfolderPath/detailItems）与内部常量及纯函数 REMOVAL_FAILED_MESSAGE、RESTORE_FAILED_MESSAGE、mediaUndoFor、removalMessage、removalFolderMessage、restoredMessage
[POS]: ui/folder 的页面状态与提示消息模型。FolderMessage 经 toUiMessage 映射到共享 AppUiMessage 并保留撤销动作类型；FolderViewModel 计算并暴露 FolderUiState 与 FolderMessage，Localized 消息携带字符串资源、参数与可选复数 quantity 供 FolderMessages 按当前语言渲染；移除/恢复提示文案含「项媒体」对象说明；FolderScreen 据 FolderUiState 渲染（loadFailed 展示错误重试态，hiddenCount 表示当前目录直属隐藏条目数，支持空目录区分全部媒体被隐藏），FolderMessages 展示 Snackbar，FolderTagController 与 FolderTitleController 回传提示消息。FolderUiState.allItems 保存当前导入文件夹全部媒体供播放列表导入匹配，items 仅保存当前目录或搜索筛选后可见媒体；detailSubfolderPath 保存展开宽度双窗格左栏当前选中的直接子文件夹（空串表示未选中，搜索态回落空串），detailItems 保存右栏详情媒体集合（当前目录直接媒体加选中子文件夹直接媒体，未选中或搜索态等同 items）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.annotation.StringRes
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaAssociationSnapshot
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRemovalResult
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.FolderSearchPolicy
import com.liyifan.oneframe.domain.MediaSelectionTarget
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppUiMessage
import com.liyifan.oneframe.ui.components.AppUiUndoAction
import com.liyifan.oneframe.ui.components.appUiResource
import com.liyifan.oneframe.ui.components.appUiText

internal fun MediaItemEntity.toSelectionTarget(): MediaSelectionTarget = MediaSelectionTarget(
    id = id,
    isMediaItem = true,
    isFavorite = isFavorite,
    durationMs = durationMs,
)

/** 最近一次成功批量移除的完整实体快照，供撤销恢复使用；标签关联按媒体 id、字幕/歌词关联按媒体 URI 一并快照。 */
data class MediaUndo(
    val items: List<MediaItemEntity>,
    val message: String,
    val tagIdsByMedia: Map<Long, Set<Long>> = emptyMap(),
    val associations: MediaAssociationSnapshot = MediaAssociationSnapshot(),
)

/** Snackbar「撤销」操作对应的动作类型。 */
enum class FolderUndoAction {
    REMOVAL,
    HIDE,
}

/** 目录页一次性提示消息；Undoable/LocalizedUndoable 由页面展示带「撤销」操作的 Snackbar。 */
sealed interface FolderMessage {
    /** 纯文本消息内容；Localized 消息由 resolveText 按当前语言资源解析。 */
    val text: String
        get() = ""

    /** 撤销动作类型；仅可撤销消息有意义，默认恢复移除。 */
    val undoAction: FolderUndoAction
        get() = FolderUndoAction.REMOVAL

    data class Info(override val text: String) : FolderMessage

    data class Undoable(override val text: String) : FolderMessage

    data class LocalizedInfo(
        val resId: Int,
        val args: List<Any> = emptyList(),
        val quantity: Int? = null,
    ) : FolderMessage

    data class LocalizedUndoable(
        val resId: Int,
        val args: List<Any> = emptyList(),
        val quantity: Int? = null,
        override val undoAction: FolderUndoAction = FolderUndoAction.REMOVAL,
    ) : FolderMessage
}

/** 目录消息到统一一次性消息模型的薄映射：保留撤销动作类型与复数参数。 */
internal fun FolderMessage.toUiMessage(): AppUiMessage = when (this) {
    is FolderMessage.Info -> appUiText(text)
    is FolderMessage.Undoable -> appUiText(
        text = text,
        undoAction = AppUiUndoAction(kind = undoAction.name),
    )
    is FolderMessage.LocalizedInfo -> appUiResource(
        resId = resId,
        args = args,
        quantity = quantity,
    )
    is FolderMessage.LocalizedUndoable -> appUiResource(
        resId = resId,
        args = args,
        quantity = quantity,
        undoAction = AppUiUndoAction(kind = undoAction.name),
    )
}

internal const val REMOVAL_FAILED_MESSAGE = "移除失败，请重试"
internal const val RESTORE_FAILED_MESSAGE = "恢复失败，请重试"

internal fun mediaUndoFor(
    result: MediaRemovalResult,
    message: String,
    tagIdsByMedia: Map<Long, Set<Long>> = emptyMap(),
    associations: MediaAssociationSnapshot = MediaAssociationSnapshot(),
): MediaUndo? =
    if (result.removedItems.isEmpty()) {
        null
    } else {
        MediaUndo(
            items = result.removedItems,
            message = message,
            tagIdsByMedia = tagIdsByMedia.filterKeys { id -> result.removedItems.any { it.id == id } },
            associations = associations.limitedTo(result.removedItems.map { item -> item.uri }),
        )
    }

internal fun removalMessage(result: MediaRemovalResult): String = when {
    result.removedCount == 0 -> "所选媒体已不在媒体库中"
    result.missingCount > 0 ->
        "已移除 ${result.removedCount} 项媒体，另有 ${result.missingCount} 项未找到"
    else -> "已从媒体库移除 ${result.removedCount} 项媒体"
}

internal fun removalFolderMessage(result: MediaRemovalResult, undoable: Boolean): FolderMessage {
    val localized = when {
        result.removedCount == 0 -> FolderMessage.LocalizedInfo(R.string.folder_removal_none_found)
        result.missingCount > 0 -> FolderMessage.LocalizedInfo(
            R.plurals.folder_removal_partial_format,
            listOf(result.removedCount, result.missingCount),
            quantity = result.removedCount,
        )
        else -> FolderMessage.LocalizedInfo(
            R.plurals.folder_removal_success_format,
            listOf(result.removedCount),
            quantity = result.removedCount,
        )
    }
    return if (undoable) {
        FolderMessage.LocalizedUndoable(localized.resId, localized.args, localized.quantity)
    } else {
        localized
    }
}

internal fun restoredMessage(count: Int): String = "已恢复 $count 项媒体"

data class FolderUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    /** 媒体库读取失败时为 true，页面展示错误态与重试入口。 */
    val loadFailed: Boolean = false,
    val folder: ImportedFolderEntity? = null,
    val currentPath: String = "",
    val subfolders: List<FolderDirectoryNode> = emptyList(),
    /** 当前筛选与目录范围下可见的媒体，供列表渲染与播放/导出使用。 */
    val items: List<MediaItemEntity> = emptyList(),
    /** 当前导入文件夹内的全部媒体（含子目录与筛选外条目），供播放列表导入按 URI 匹配。 */
    val allItems: List<MediaItemEntity> = emptyList(),
    val totalMediaCount: Int = 0,
    val sortField: MediaSortField = MediaSortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASC,
    /** 网格视图为 true，列表视图为 false；跨会话持久化。 */
    val gridMode: Boolean = true,
    val playbackFilter: PlaybackFilter = PlaybackFilter.ALL,
    val mediaTypeFilter: MediaTypeFilter = MediaTypeFilter.ALL,
    val onlyFavorites: Boolean = false,
    /** 当前选中的标签筛选 id；null 表示不按标签筛选。 */
    val selectedTagId: Long? = null,
    /** 可供筛选的标签摘要列表，来自 repository.tags.observeSummaries，按名称自然序。 */
    val tags: List<TagSummary> = emptyList(),
    /** 媒体 id 到已关联标签摘要的映射，供媒体卡片显示标签。 */
    val tagsByMediaId: Map<Long, List<TagSummary>> = emptyMap(),
    val searchQuery: String = "",
    val searchRecursive: Boolean = false,
    /** 当前目录筛选前的直属媒体数；用于区分「目录没有媒体」与「筛选后无结果」。 */
    val mediaInDirectoryCount: Int = 0,
    /** 当前可见媒体中被选中的条目 id 集合；只包含当前可见项。 */
    val selectedIds: Set<Long> = emptySet(),
    /** 显式多选模式标志；可由顶栏「选择」入口在零选中时进入，返回键或清空选择退出。 */
    val selectionMode: Boolean = false,
    /** 当前目录子树隐藏条目数（同文件夹且 parentPath 位于当前路径或其子目录），供空目录区分「文件移走」与「全部被隐藏」。 */
    val hiddenCount: Int = 0,
    /** 展开宽度双窗格左栏选中的直接子文件夹相对路径；空串表示未选中子文件夹。 */
    val detailSubfolderPath: String = "",
    /** 展开宽度双窗格右栏媒体：当前目录直接媒体 + 选中子文件夹直接媒体；未选中或搜索态时等同 items。 */
    val detailItems: List<MediaItemEntity> = emptyList(),
) {
    /** 搜索词去除首尾空白后非空即处于搜索态；空白回退正常目录浏览。 */
    val isSearchActive: Boolean
        get() = FolderSearchPolicy.isSearchActive(searchQuery)

    /** 当前是否启用了标签筛选。 */
    val tagFilterActive: Boolean
        get() = selectedTagId != null

    /** 观看状态、媒体类型、仅收藏或标签任一筛选生效。 */
    val hasActiveFilters: Boolean
        get() = playbackFilter != PlaybackFilter.ALL ||
            mediaTypeFilter != MediaTypeFilter.ALL ||
            onlyFavorites ||
            selectedTagId != null
}
