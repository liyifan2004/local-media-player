/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines（runBlocking、yield、CancellationException）、java.util.concurrent.atomic.AtomicInteger、util.AppLog/AppLogWriter、testing（FakeImportedFolderDao、FakeMediaItemDao、makeMediaItem）、主源码 data（scanMissingMediaItems、MediaRepository、MediaAccessChecker、MediaAccessState、MissingMediaScanResult、MissingMediaAbortReason）
[OUTPUT]: 导出 MissingMediaScannerTest（三态分类与缺失顺序、单条异常计 UNKNOWN 且日志、UNKNOWN 过半中止与权限受限原因、恰好半数不中止、固定 4 并发上限、取消异常重抛、findMissingMediaIds 未注入/空库/无权限/正常含隐藏条目，11 个用例）
[POS]: test/data 的失效媒体扫描执行器与仓库入口单测。用确定性假检查器驱动并发扫描与安全中止规则，锁定只读不误删、异常降级与权限预检边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.makeMediaItem
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.AppLogWriter
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MissingMediaScannerTest {
    private class FakeChecker(
        private val states: Map<Long, MediaAccessState> = emptyMap(),
        var requiredAccess: Boolean = true,
    ) : MediaAccessChecker {
        val checkedIds = mutableListOf<Long>()

        override suspend fun check(item: MediaItemEntity): MediaAccessState {
            checkedIds += item.id
            return states[item.id] ?: MediaAccessState.ACCESSIBLE
        }

        override fun hasRequiredAccess(): Boolean = requiredAccess
    }

    private fun items(count: Int): List<MediaItemEntity> = (1..count).map { id -> makeMediaItem(id = id.toLong()) }

    private fun repository(
        mediaDao: FakeMediaItemDao,
        checker: MediaAccessChecker?,
    ): MediaRepository = MediaRepository(
        folderDao = FakeImportedFolderDao(),
        mediaItemDao = mediaDao,
        externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
        mediaAccessChecker = checker,
    )

    @Test
    fun scan_classifies_states_and_preserves_missing_order() = runBlocking {
        val checker = FakeChecker(
            states = mapOf(
                1L to MediaAccessState.ACCESSIBLE,
                2L to MediaAccessState.MISSING,
                3L to MediaAccessState.UNKNOWN,
                4L to MediaAccessState.MISSING,
                5L to MediaAccessState.ACCESSIBLE,
            ),
        )

        val result = scanMissingMediaItems(items(5), checker)

        assertEquals(MissingMediaScanResult(totalCount = 5, checkedCount = 5, missingIds = listOf(2L, 4L), unknownCount = 1), result)
        assertFalse(result.aborted)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), checker.checkedIds)
    }

    @Test
    fun scan_counts_checker_exception_as_unknown_and_logs() = runBlocking {
        val logged = mutableListOf<String>()
        AppLog.installWriterForTest(AppLogWriter { _, _, message, _ -> logged += message })
        try {
            val checker = object : MediaAccessChecker {
                override suspend fun check(item: MediaItemEntity): MediaAccessState {
                    if (item.id == 1L) throw IllegalStateException("check boom")
                    return MediaAccessState.MISSING
                }
            }
            val result = scanMissingMediaItems(items(2), checker)

            assertEquals(listOf(2L), result.missingIds)
            assertEquals(1, result.unknownCount)
            assertEquals(2, result.checkedCount)
            assertNull(result.abortReason)
            assertTrue(logged.any { it.contains("失效媒体扫描检查失败 mediaId=1") })
        } finally {
            AppLog.installWriterForTest(null)
        }
    }

    @Test
    fun scan_aborts_when_unknown_exceeds_half_and_clears_missing_candidates() = runBlocking {
        val checker = FakeChecker(
            states = mapOf(
                1L to MediaAccessState.UNKNOWN,
                2L to MediaAccessState.UNKNOWN,
                3L to MediaAccessState.MISSING,
            ),
        )

        val result = scanMissingMediaItems(items(3), checker)

        assertEquals(
            MissingMediaScanResult(
                totalCount = 3,
                checkedCount = 3,
                missingIds = emptyList(),
                unknownCount = 2,
                abortReason = MissingMediaAbortReason.UNKNOWN_RATIO_TOO_HIGH,
            ),
            result,
        )
        assertTrue(result.aborted)
    }

    @Test
    fun scan_aborts_with_permission_denied_reason_when_checker_lacks_access() = runBlocking {
        val checker = FakeChecker(
            states = mapOf(1L to MediaAccessState.UNKNOWN, 2L to MediaAccessState.UNKNOWN),
            requiredAccess = false,
        )

        val result = scanMissingMediaItems(items(2), checker)

        assertEquals(MissingMediaAbortReason.PERMISSION_DENIED, result.abortReason)
        assertTrue(result.missingIds.isEmpty())
        assertEquals(2, result.checkedCount)
        assertEquals(2, result.unknownCount)
    }

    @Test
    fun scan_does_not_abort_when_unknown_is_exactly_half() = runBlocking {
        val checker = FakeChecker(
            states = mapOf(
                1L to MediaAccessState.UNKNOWN,
                2L to MediaAccessState.UNKNOWN,
                3L to MediaAccessState.ACCESSIBLE,
                4L to MediaAccessState.MISSING,
            ),
        )

        val result = scanMissingMediaItems(items(4), checker)

        assertNull(result.abortReason)
        assertEquals(listOf(4L), result.missingIds)
        assertEquals(2, result.unknownCount)
        assertEquals(4, result.checkedCount)
    }

    @Test
    fun scan_checks_at_most_four_items_concurrently() = runBlocking {
        val inFlight = AtomicInteger(0)
        val maxInFlight = AtomicInteger(0)
        val checker = object : MediaAccessChecker {
            override suspend fun check(item: MediaItemEntity): MediaAccessState {
                val current = inFlight.incrementAndGet()
                maxInFlight.updateAndGet { previous -> maxOf(previous, current) }
                yield()
                inFlight.decrementAndGet()
                return MediaAccessState.ACCESSIBLE
            }
        }

        val result = scanMissingMediaItems(items(10), checker)

        assertTrue(result.missingIds.isEmpty())
        assertEquals(10, result.checkedCount)
        assertTrue("最大并发应不超过 4，实际 ${maxInFlight.get()}", maxInFlight.get() <= 4)
        assertEquals(4, maxInFlight.get())
    }

    @Test
    fun scan_rethrows_cancellation_from_checker() = runBlocking {
        val checker = object : MediaAccessChecker {
            override suspend fun check(item: MediaItemEntity): MediaAccessState {
                throw CancellationException("cancelled")
            }
        }
        var thrown: Throwable? = null
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val job = scope.launch {
            try {
                scanMissingMediaItems(items(1), checker)
            } catch (error: Throwable) {
                thrown = error
            }
        }
        job.join()
        scope.cancel()
        assertTrue("取消异常必须向调用方重抛", thrown is CancellationException)
    }

    @Test
    fun findMissingMediaIds_returns_unsupported_without_checker() = runBlocking {
        val result = repository(FakeMediaItemDao(items(2)), checker = null).findMissingMediaIds()

        assertEquals(MissingMediaAbortReason.UNSUPPORTED, result.abortReason)
        assertEquals(0, result.totalCount)
        assertTrue(result.missingIds.isEmpty())
    }

    @Test
    fun findMissingMediaIds_returns_empty_result_for_empty_library() = runBlocking {
        val checker = FakeChecker(requiredAccess = false)

        val result = repository(FakeMediaItemDao(), checker).findMissingMediaIds()

        assertEquals(MissingMediaScanResult(), result)
        assertTrue(checker.checkedIds.isEmpty())
    }

    @Test
    fun findMissingMediaIds_stops_before_checking_when_permission_denied() = runBlocking {
        val checker = FakeChecker(requiredAccess = false)
        val repository = repository(FakeMediaItemDao(items(3)), checker)

        val result = repository.findMissingMediaIds()

        assertEquals(
            MissingMediaScanResult(
                totalCount = 3,
                abortReason = MissingMediaAbortReason.PERMISSION_DENIED,
            ),
            result,
        )
        assertTrue(checker.checkedIds.isEmpty())
    }

    @Test
    fun findMissingMediaIds_scans_hidden_items_and_returns_missing_ids() = runBlocking {
        val mediaDao = FakeMediaItemDao(
            listOf(
                makeMediaItem(id = 1L, folderId = 1L),
                makeMediaItem(id = 2L, folderId = 1L, isHidden = true),
                makeMediaItem(id = 3L, folderId = 1L),
            ),
        )
        val checker = FakeChecker(
            states = mapOf(
                1L to MediaAccessState.ACCESSIBLE,
                2L to MediaAccessState.MISSING,
                3L to MediaAccessState.MISSING,
            ),
        )
        val repository = repository(mediaDao, checker)

        val result = repository.findMissingMediaIds()

        assertEquals(MissingMediaScanResult(totalCount = 3, checkedCount = 3, missingIds = listOf(2L, 3L)), result)
        assertEquals(listOf(1L, 2L, 3L), checker.checkedIds.sorted())
    }
}
