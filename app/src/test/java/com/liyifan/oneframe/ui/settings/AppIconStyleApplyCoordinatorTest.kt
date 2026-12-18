/*
[INPUT]: 依赖 JUnit 4、kotlinx-coroutines-test（runTest、runCurrent、advanceUntilIdle、backgroundScope、CompletableDeferred）、test/testing.KotlinSourceScanner；依赖主源码 ui.settings（AppIconStyleApplyCoordinator、AppIconStyleApplyStorage、AppIconStyleApplyState）、domain.AppIconStyle 与 system.AppIconApplyResult
[OUTPUT]: 导出 AppIconStyleApplyCoordinatorTest（成功后持久化已应用样式与幂等跳过、按持久化已应用样式核对补做、失败记录回滚与回调、并发提交合并到最新样式、设置页经进程级协调器提交源码门禁、SharedPreferences 存储经 lazy(SYNCHRONIZED) 构造期不触碰磁盘并由 IO 协程首次读取，6 个用例）
[POS]: test/ui/settings 的应用图标切换协调器单测。锁定离开页面或旋转不取消切换且系统图标与设置不一致时可恢复/重试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.domain.AppIconStyle
import com.liyifan.oneframe.system.AppIconApplyResult
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconStyleApplyCoordinatorTest {
    private class FakeStorage(var applied: AppIconStyle? = null) : AppIconStyleApplyStorage {
        override fun loadApplied(): AppIconStyle? = applied

        override fun saveApplied(style: AppIconStyle) {
            applied = style
        }
    }

    @Test
    fun successful_apply_persists_applied_style_and_skips_duplicate_request() = runTest {
        val calls = mutableListOf<AppIconStyle>()
        val storage = FakeStorage()
        val coordinator = AppIconStyleApplyCoordinator(
            storage = storage,
            applyStyle = { style ->
                calls += style
                AppIconApplyResult.Success
            },
            scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)),
        )
        coordinator.requestApply(AppIconStyle.INVERTED)
        advanceUntilIdle()
        assertEquals(listOf(AppIconStyle.INVERTED), calls)
        assertEquals(AppIconStyle.INVERTED, storage.applied)
        assertEquals(AppIconStyle.INVERTED, coordinator.state.value.appliedStyle)
        assertFalse(coordinator.state.value.applying)

        coordinator.requestApply(AppIconStyle.INVERTED)
        advanceUntilIdle()
        assertEquals("已应用样式不得重复切换", listOf(AppIconStyle.INVERTED), calls)
    }

    @Test
    fun recovery_compares_persisted_applied_style_and_reapplies_only_when_needed() = runTest {
        val storage = FakeStorage(applied = AppIconStyle.DEFAULT)
        val calls = mutableListOf<AppIconStyle>()
        val coordinator = AppIconStyleApplyCoordinator(
            storage = storage,
            applyStyle = { style ->
                calls += style
                AppIconApplyResult.Success
            },
            scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)),
        )
        coordinator.requestApply(AppIconStyle.BLACK_FRAME)
        advanceUntilIdle()
        assertEquals("持久化目标与已应用样式不一致时必须补做切换", listOf(AppIconStyle.BLACK_FRAME), calls)
        assertEquals(AppIconStyle.BLACK_FRAME, storage.applied)

        val reopenedCalls = mutableListOf<AppIconStyle>()
        val reopened = AppIconStyleApplyCoordinator(
            storage = storage,
            applyStyle = { style ->
                reopenedCalls += style
                AppIconApplyResult.Success
            },
            scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)),
        )
        reopened.requestApply(AppIconStyle.BLACK_FRAME)
        advanceUntilIdle()
        assertTrue("重新进入页面且已应用样式一致时无需重复切换", reopenedCalls.isEmpty())
        assertEquals(AppIconStyle.BLACK_FRAME, reopened.state.value.appliedStyle)
    }

    @Test
    fun failure_records_rollback_target_and_does_not_persist_failed_style() = runTest {
        val storage = FakeStorage(applied = AppIconStyle.DEFAULT)
        val rollbacks = mutableListOf<AppIconStyle>()
        val coordinator = AppIconStyleApplyCoordinator(
            storage = storage,
            applyStyle = { AppIconApplyResult.Failure(IllegalStateException("pm failed")) },
            scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)),
            onRollback = { style -> rollbacks += style },
        )
        coordinator.requestApply(AppIconStyle.INVERTED)
        advanceUntilIdle()
        val state = coordinator.state.value
        assertFalse(state.applying)
        assertEquals(AppIconStyle.INVERTED, state.failedStyle)
        assertEquals(AppIconStyle.DEFAULT, state.rollbackStyle)
        assertEquals(1L, state.failureRevision)
        assertEquals(AppIconStyle.DEFAULT, state.appliedStyle)
        assertEquals("失败样式不得写入已应用持久化值", AppIconStyle.DEFAULT, storage.applied)
        assertEquals(listOf(AppIconStyle.DEFAULT), rollbacks)
    }

    @Test
    fun rapid_requests_coalesce_to_latest_style_without_cancelling_in_flight() = runTest {
        val gate = CompletableDeferred<Unit>()
        val calls = mutableListOf<AppIconStyle>()
        val storage = FakeStorage()
        val coordinator = AppIconStyleApplyCoordinator(
            storage = storage,
            applyStyle = { style ->
                calls += style
                if (style == AppIconStyle.DEFAULT) gate.await()
                AppIconApplyResult.Success
            },
            scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)),
        )
        coordinator.requestApply(AppIconStyle.DEFAULT)
        runCurrent()
        assertEquals(listOf(AppIconStyle.DEFAULT), calls)
        assertTrue(coordinator.state.value.applying)

        coordinator.requestApply(AppIconStyle.BLACK_FRAME)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(AppIconStyle.DEFAULT, AppIconStyle.BLACK_FRAME), calls)
        assertEquals(AppIconStyle.BLACK_FRAME, coordinator.state.value.appliedStyle)
        assertEquals(AppIconStyle.BLACK_FRAME, storage.applied)
        assertFalse(coordinator.state.value.applying)
    }

    @Test
    fun settings_route_submits_apply_through_process_scoped_coordinator() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val screen = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/settings/SettingsScreen.kt" }
            .readText(Charsets.UTF_8)
        val coordinator = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first {
                KotlinSourceScanner.relativePath(it, mainJavaDir) ==
                    "ui/settings/AppIconStyleApplyCoordinator.kt"
            }
            .readText(Charsets.UTF_8)
        assertTrue(
            "设置页必须经进程级协调器提交图标切换而非在组合 LaunchedEffect 中直接应用",
            screen.contains("AppIconStyleApply.get(") &&
                screen.contains("appIconCoordinator.requestApply(settings.appIconStyle)"),
        )
        assertTrue(
            "协调器必须持有独立应用作用域并持久化已应用样式",
            coordinator.contains("CoroutineScope(SupervisorJob() + Dispatchers.IO)") &&
                coordinator.contains("saveApplied") &&
                coordinator.contains("loadApplied"),
        )
    }

    @Test
    fun shared_preferences_storage_defers_disk_load_until_coordinator_io_read() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val coordinator = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first {
                KotlinSourceScanner.relativePath(it, mainJavaDir) ==
                    "ui/settings/AppIconStyleApplyCoordinator.kt"
            }
            .readText(Charsets.UTF_8)
        val storageStart = coordinator.indexOf("internal class SharedPreferencesAppIconStyleApplyStorage(")
        val storageEnd = coordinator.indexOf("internal data class AppIconStyleApplyState", storageStart)
        assertTrue("应找到 SharedPreferences 存储实现", storageStart >= 0 && storageEnd > storageStart)
        val storageBlock = coordinator.substring(storageStart, storageEnd)
        assertTrue(
            "SharedPreferences 句柄必须经 lazy(SYNCHRONIZED) 在首次读写时才获取",
            storageBlock.contains("private val preferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED)"),
        )
        assertTrue(
            "懒获取声明必须位于 getSharedPreferences 调用之前",
            storageBlock.indexOf("by lazy(LazyThreadSafetyMode.SYNCHRONIZED)") in
                0 until storageBlock.indexOf("getSharedPreferences("),
        )
        assertFalse(
            "构造期不得急切同步调用 getSharedPreferences 解析磁盘 XML",
            Regex("""private val \w+ = [^\n]*getSharedPreferences\(""").containsMatchIn(storageBlock),
        )
        val requestStart = coordinator.indexOf("fun requestApply(")
        val drainStart = coordinator.indexOf("private suspend fun drainLocked()")
        val drainEnd = coordinator.indexOf("private fun finishApplying()", drainStart)
        assertTrue("应找到请求提交与 IO 消费路径", requestStart >= 0 && drainStart > requestStart && drainEnd > drainStart)
        val requestBlock = coordinator.substring(requestStart, drainStart)
        val drainBlock = coordinator.substring(drainStart, drainEnd)
        assertTrue(
            "协调器必须在 IO 作用域协程内经 drainLocked 首次读取已应用样式",
            coordinator.contains("CoroutineScope(SupervisorJob() + Dispatchers.IO)") &&
                requestBlock.contains("scope.launch { drainMutex.withLock { drainLocked() } }") &&
                drainBlock.contains("val stored = storage.loadApplied()"),
        )
    }
}
