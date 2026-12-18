/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner；依赖主源码 com.liyifan.oneframe（SAVED_PAYLOAD_* 上限、boundPendingExternalMediaForState、restorePendingExternalMediaFromState、boundPendingDeepLinkForState、restorePendingDeepLinkFromState、intentFingerprintForState）与 ui.navigation（PendingExternalMedia、PendingDeepLink）；读取 MainActivity.kt
[OUTPUT]: 导出 MainActivitySavedPayloadPolicyTest（外部媒体载荷数量/单条/总字符上限与 MIME 收敛及 droppedCount 默认 0/保存恢复、深链 raw 上限、SHA-256 指纹收敛边界、SavedState 恢复过滤非法与超限载荷、MainActivity 保存/恢复入口与 droppedCount 透传使用纯策略，4 个用例）
[POS]: test/ui/navigation 的 MainActivity SavedState 载荷限额纯 JVM 测试。防止 200×4096 URI 或超长深链写入 Bundle 导致旋转时 Binder 事务超限崩溃，并验证恢复时安全处理以及外部分享截断计数 droppedCount 的默认兼容与保存恢复。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.navigation

import com.liyifan.oneframe.SAVED_PAYLOAD_MAX_DEEP_LINK_CHARS
import com.liyifan.oneframe.SAVED_PAYLOAD_MAX_FINGERPRINT_CHARS
import com.liyifan.oneframe.SAVED_PAYLOAD_MAX_MIME_CHARS
import com.liyifan.oneframe.SAVED_PAYLOAD_MAX_TOTAL_CHARS
import com.liyifan.oneframe.SAVED_PAYLOAD_MAX_URI_CHARS
import com.liyifan.oneframe.SAVED_PAYLOAD_MAX_URI_COUNT
import com.liyifan.oneframe.boundPendingDeepLinkForState
import com.liyifan.oneframe.boundPendingExternalMediaForState
import com.liyifan.oneframe.intentFingerprintForState
import com.liyifan.oneframe.restorePendingDeepLinkFromState
import com.liyifan.oneframe.restorePendingExternalMediaFromState
import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MainActivitySavedPayloadPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }
    private val mainActivitySource: String by lazy {
        val file = File(mainJavaDir, "com/liyifan/oneframe/MainActivity.kt")
        assertTrue("找不到 MainActivity.kt", file.isFile)
        KotlinSourceScanner.maskNonCode(file.readText(Charsets.UTF_8))
    }

    @Test
    fun externalMediaPayloadRespectsCountLengthAndTotalBudget() {
        val valid = PendingExternalMedia(
            uris = listOf("content://media/1", "content://media/2"),
            mimeType = "video/mp4",
            requestId = 7L,
        )
        assertEquals(valid, boundPendingExternalMediaForState(valid))
        assertNull(boundPendingExternalMediaForState(null))
        assertNull(boundPendingExternalMediaForState(valid.copy(uris = emptyList())))
        assertNull(boundPendingExternalMediaForState(valid.copy(uris = listOf(" "))))

        val uriAtMax = "c".repeat(SAVED_PAYLOAD_MAX_URI_CHARS)
        assertNotNull(
            boundPendingExternalMediaForState(
                PendingExternalMedia(listOf(uriAtMax), null, 1L),
            ),
        )
        assertNull(
            boundPendingExternalMediaForState(
                PendingExternalMedia(listOf("c".repeat(SAVED_PAYLOAD_MAX_URI_CHARS + 1)), null, 1L),
            ),
        )

        val urisAtCountLimit = List(SAVED_PAYLOAD_MAX_URI_COUNT) { "u$it" }
        assertNotNull(boundPendingExternalMediaForState(PendingExternalMedia(urisAtCountLimit, null, 1L)))
        assertNull(
            boundPendingExternalMediaForState(
                PendingExternalMedia(urisAtCountLimit + "extra", null, 1L),
            ),
        )

        val exactBudget = List(12) { "u".repeat(SAVED_PAYLOAD_MAX_TOTAL_CHARS / 12) }
        assertEquals(SAVED_PAYLOAD_MAX_TOTAL_CHARS, exactBudget.sumOf { it.length })
        assertNotNull(boundPendingExternalMediaForState(PendingExternalMedia(exactBudget, null, 1L)))
        val overBudget = exactBudget.dropLast(1) + "u".repeat(SAVED_PAYLOAD_MAX_TOTAL_CHARS / 12 + 1)
        assertNull(boundPendingExternalMediaForState(PendingExternalMedia(overBudget, null, 1L)))

        val longMime = valid.copy(mimeType = "m".repeat(SAVED_PAYLOAD_MAX_MIME_CHARS + 1))
        assertEquals(valid.copy(mimeType = null), boundPendingExternalMediaForState(longMime))

        val dropped = valid.copy(droppedCount = 12)
        assertEquals(dropped, boundPendingExternalMediaForState(dropped))
        assertEquals(0, boundPendingExternalMediaForState(dropped.copy(droppedCount = -3))?.droppedCount)
        assertEquals(0, PendingExternalMedia(listOf("content://media/1"), null, 1L).droppedCount)
    }

    @Test
    fun deepLinkPayloadAndFingerprintAreBounded() {
        val deepLink = PendingDeepLink(raw = "oneframe://player/12", requestId = 3L)
        assertEquals(deepLink, boundPendingDeepLinkForState(deepLink))
        assertNull(boundPendingDeepLinkForState(null))
        assertNull(boundPendingDeepLinkForState(deepLink.copy(raw = " ")))
        val rawAtLimit = "r".repeat(SAVED_PAYLOAD_MAX_DEEP_LINK_CHARS)
        assertEquals(rawAtLimit, boundPendingDeepLinkForState(deepLink.copy(raw = rawAtLimit))?.raw)
        assertNull(boundPendingDeepLinkForState(deepLink.copy(raw = rawAtLimit + "r")))

        assertNull(intentFingerprintForState(null))
        assertNull(intentFingerprintForState("   "))
        assertEquals("short", intentFingerprintForState("short"))
        val shortAtLimit = "f".repeat(SAVED_PAYLOAD_MAX_FINGERPRINT_CHARS)
        assertEquals(shortAtLimit, intentFingerprintForState(shortAtLimit))

        val long = "f".repeat(SAVED_PAYLOAD_MAX_FINGERPRINT_CHARS + 1)
        val hashed = intentFingerprintForState(long)
        assertNotNull(hashed)
        assertTrue(hashed!!.startsWith("sha256:"))
        assertEquals("sha256:".length + 64, hashed.length)
        assertEquals(hashed, intentFingerprintForState(long))
        assertNotEquals(hashed, intentFingerprintForState(long + "g"))
    }

    @Test
    fun restoreSanitizesInvalidOrOversizedSavedPayloads() {
        assertEquals(
            PendingExternalMedia(listOf("content://a", "content://b"), "video/mp4", 3L),
            restorePendingExternalMediaFromState(
                uris = listOf(" ", "content://a", "", "content://b"),
                mimeType = "video/mp4",
                requestId = 3L,
            ),
        )
        assertNull(restorePendingExternalMediaFromState(null, null, 1L))
        assertNull(restorePendingExternalMediaFromState(emptyList(), null, 1L))
        assertNull(restorePendingExternalMediaFromState(listOf("  "), null, 1L))
        assertNull(
            restorePendingExternalMediaFromState(
                uris = listOf("c".repeat(SAVED_PAYLOAD_MAX_URI_CHARS + 1)),
                mimeType = null,
                requestId = 1L,
            ),
        )
        assertNull(
            restorePendingExternalMediaFromState(
                uris = List(SAVED_PAYLOAD_MAX_URI_COUNT + 1) { "content://$it" },
                mimeType = null,
                requestId = 1L,
            ),
        )
        assertEquals(
            PendingExternalMedia(listOf("content://a"), null, 4L),
            restorePendingExternalMediaFromState(
                uris = listOf("content://a"),
                mimeType = "m".repeat(SAVED_PAYLOAD_MAX_MIME_CHARS + 1),
                requestId = 4L,
            ),
        )
        assertEquals(
            PendingExternalMedia(listOf("content://a"), null, 5L, droppedCount = 8),
            restorePendingExternalMediaFromState(
                uris = listOf("content://a"),
                mimeType = null,
                requestId = 5L,
                droppedCount = 8,
            ),
        )
        assertEquals(
            0,
            restorePendingExternalMediaFromState(
                uris = listOf("content://a"),
                mimeType = null,
                requestId = 6L,
            )?.droppedCount,
        )
        assertEquals(
            0,
            restorePendingExternalMediaFromState(
                uris = listOf("content://a"),
                mimeType = null,
                requestId = 7L,
                droppedCount = -2,
            )?.droppedCount,
        )

        assertNull(restorePendingDeepLinkFromState(null, 1L))
        assertNull(restorePendingDeepLinkFromState("   ", 1L))
        assertEquals(
            PendingDeepLink("oneframe://folder/2", 5L),
            restorePendingDeepLinkFromState("oneframe://folder/2", 5L),
        )
        assertNull(
            restorePendingDeepLinkFromState("r".repeat(SAVED_PAYLOAD_MAX_DEEP_LINK_CHARS + 1), 5L),
        )
    }

    @Test
    fun mainActivityUsesBoundedPolicyForSaveAndRestore() {
        val saveStart = mainActivitySource.indexOf("override fun onSaveInstanceState")
        val saveEnd = mainActivitySource.indexOf("private fun restorePendingPayloads")
        assertTrue("应找到 onSaveInstanceState", saveStart >= 0 && saveEnd > saveStart)
        val saveBody = mainActivitySource.substring(saveStart, saveEnd)
        assertTrue(
            "保存前必须校验外部媒体与深链载荷上限",
            saveBody.contains("boundPendingExternalMediaForState(pendingExternalMedia.value)") &&
                saveBody.contains("boundPendingDeepLinkForState(pendingDeepLink.value)"),
        )
        assertTrue(
            "保存指纹必须经有界收敛",
            saveBody.contains("intentFingerprintForState(lastHandledIntentFingerprint)"),
        )
        assertTrue(
            "恢复必须经安全恢复策略",
            mainActivitySource.contains("restorePendingExternalMediaFromState(") &&
                mainActivitySource.contains("restorePendingDeepLinkFromState(") &&
                mainActivitySource.contains("intentFingerprintForState(incomingIntentFingerprint(intent))"),
        )
        assertTrue(
            "外部分享截断计数必须传入 PendingExternalMedia 并随 SavedState 保存恢复",
            mainActivitySource.contains("droppedCount = selection.droppedCount") &&
                saveBody.contains("outState.putInt(STATE_PENDING_EXTERNAL_DROPPED, pending.droppedCount)") &&
                mainActivitySource.contains("savedInstanceState.getInt(STATE_PENDING_EXTERNAL_DROPPED, 0)"),
        )
    }
}
