/*
[INPUT]: 依赖 domain 的 FolderCover
[OUTPUT]: 导出 FolderCoverLayout 枚举与 folderCoverLayoutFor 纯函数
[POS]: ui/components 的文件夹封面排布纯规则。没有视频用生成封面；视频不足三个用首张；三个及以上拼 2x2。FolderCoverMosaic 据此渲染
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
*/

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.domain.FolderCover

/** 文件夹封面排布。 */
enum class FolderCoverLayout {
    GENERATED,
    SINGLE_VIDEO,
    MOSAIC,
}

private const val MOSAIC_MIN_VIDEO_COUNT: Int = 3

/** 封面排布纯规则：没有视频用生成封面；视频不足三个用首张；三个及以上拼 2x2。 */
fun folderCoverLayoutFor(covers: List<FolderCover>): FolderCoverLayout {
    val videoCount = covers.count { it.isVideo }
    return when {
        videoCount == 0 -> FolderCoverLayout.GENERATED
        videoCount >= MOSAIC_MIN_VIDEO_COUNT -> FolderCoverLayout.MOSAIC
        else -> FolderCoverLayout.SINGLE_VIDEO
    }
}
