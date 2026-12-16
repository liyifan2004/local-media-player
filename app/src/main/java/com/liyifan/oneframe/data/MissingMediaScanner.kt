/*
[INPUT]: 依赖 kotlinx.coroutines（CancellationException、async、awaitAll、coroutineScope）；依赖同包 MediaItemEntity、MediaAccessChecker、MediaAccessState、MissingMediaScanResult、MissingMediaAbortReason、shouldAbortForUnknownRatio
[OUTPUT]: 导出内部纯协程函数 scanMissingMediaItems（固定并发 4 逐条检查并在无法判断比例过半时安全中止）
[POS]: data 层的失效媒体扫描执行器，由 MediaRepository.findMissingMediaIds 在权限预检与读取全库条目后调用；只读条目与检查器，不写库。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** 失效媒体扫描的并发上限，避免大量 ContentResolver 打开请求同时占用文件描述符。 */
private const val MAX_ACCESS_CHECK_CONCURRENCY = 4

internal suspend fun scanMissingMediaItems(
    items: List<MediaItemEntity>,
    checker: MediaAccessChecker,
): MissingMediaScanResult {
    val missingIds = ArrayList<Long>()
    var unknownCount = 0
    var checkedCount = 0
    for (chunk in items.chunked(MAX_ACCESS_CHECK_CONCURRENCY)) {
        val states = coroutineScope {
            chunk.map { item ->
                async {
                    try {
                        checker.check(item)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        MediaAccessState.UNKNOWN
                    }
                }
            }.awaitAll()
        }
        for (index in states.indices) {
            checkedCount++
            when (states[index]) {
                MediaAccessState.ACCESSIBLE -> Unit
                MediaAccessState.MISSING -> missingIds += chunk[index].id
                MediaAccessState.UNKNOWN -> unknownCount++
            }
        }
    }
    if (shouldAbortForUnknownRatio(items.size, unknownCount)) {
        val reason = if (checker.hasRequiredAccess()) {
            MissingMediaAbortReason.UNKNOWN_RATIO_TOO_HIGH
        } else {
            MissingMediaAbortReason.PERMISSION_DENIED
        }
        return MissingMediaScanResult(
            totalCount = items.size,
            checkedCount = checkedCount,
            unknownCount = unknownCount,
            abortReason = reason,
        )
    }
    return MissingMediaScanResult(
        totalCount = items.size,
        checkedCount = checkedCount,
        missingIds = missingIds,
        unknownCount = unknownCount,
    )
}
