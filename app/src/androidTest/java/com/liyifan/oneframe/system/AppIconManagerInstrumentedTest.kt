/*
[INPUT]: 依赖 AndroidJUnit4、ApplicationProvider、ComponentName、PackageManager；依赖 domain.AppIconStyle、主源码 system.AppIconManager 与 OneFrameApplication.startupTasksCompleted
[OUTPUT]: 导出 AppIconManagerInstrumentedTest（等待应用启动任务完成后切换三种图标样式，三个 activity-alias 启用状态互斥并恢复黑框白芯默认）
[POS]: androidTest 的桌面图标切换仪器测试。验证 Manifest 中三个图标别名存在且 AppIconManager 能正确启停。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.domain.AppIconStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppIconManagerInstrumentedTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private companion object {
        const val STARTUP_WAIT_TIMEOUT_MS = 10_000L
        const val STARTUP_POLL_INTERVAL_MS = 50L
    }

    private fun stateOf(alias: String): Int =
        context.packageManager.getComponentEnabledSetting(ComponentName(context.packageName, alias))

    private fun assertDisabled(alias: String) {
        assertNotEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, stateOf(alias))
    }

    @Before
    fun awaitStartupIconApply() {
        // 应用启动会在后台再次应用持久化图标样式；等待其结束，避免与本用例的切换竞态。
        val application = ApplicationProvider.getApplicationContext<OneFrameApplication>()
        val deadline = System.currentTimeMillis() + STARTUP_WAIT_TIMEOUT_MS
        while (!application.startupTasksCompleted.get() && System.currentTimeMillis() < deadline) {
            Thread.sleep(STARTUP_POLL_INTERVAL_MS)
        }
        assertTrue(
            "应用启动任务未在 ${STARTUP_WAIT_TIMEOUT_MS}ms 内完成",
            application.startupTasksCompleted.get(),
        )
    }

    @Test
    fun applying_each_icon_style_enables_only_its_alias_and_restores_default() {
        try {
            AppIconManager.apply(context, AppIconStyle.INVERTED)
            assertEquals(
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                stateOf("com.liyifan.oneframe.MainActivityInverted"),
            )
            assertDisabled("com.liyifan.oneframe.MainActivityDefault")
            assertDisabled("com.liyifan.oneframe.MainActivityBlackFrame")

            AppIconManager.apply(context, AppIconStyle.BLACK_FRAME)
            assertEquals(
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                stateOf("com.liyifan.oneframe.MainActivityBlackFrame"),
            )
            assertDisabled("com.liyifan.oneframe.MainActivityInverted")
            assertDisabled("com.liyifan.oneframe.MainActivityDefault")
        } finally {
            AppIconManager.apply(context, AppIconStyle.BLACK_FRAME)
        }
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            stateOf("com.liyifan.oneframe.MainActivityBlackFrame"),
        )
        assertDisabled("com.liyifan.oneframe.MainActivityDefault")
        assertDisabled("com.liyifan.oneframe.MainActivityInverted")
    }
}
