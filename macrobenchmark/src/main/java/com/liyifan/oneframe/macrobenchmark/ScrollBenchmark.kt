/*
[INPUT]: 依赖 androidx.benchmark.macro（CompilationMode、FrameTimingMetric、StartupMode）与 androidx.benchmark.macro.junit4.MacrobenchmarkRule、androidx.test.ext.junit.runners.AndroidJUnit4、androidx.test.platform.app.InstrumentationRegistry、androidx.test.uiautomator（By、UiDevice、Until）、JUnit4 与同包 BenchmarkTarget
[OUTPUT]: 导出 ScrollBenchmark 测试类，含 homeScroll 首页/目录内容列表滚动基准用例
[POS]: macrobenchmark 模块的滚动基准。启动首页后经 UiAutomator 固定次数上滑，产出 FrameTimingMetric（frameDurationCpuMs / frameOverrunMs）；空库空态同样可运行，无需媒体数据、网络与权限。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.macrobenchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.benchmark.macro.StartupMode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun homeScroll() = benchmarkRule.measureRepeated(
        packageName = BenchmarkTarget.PACKAGE_NAME,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.DEFAULT,
        iterations = BenchmarkTarget.SCROLL_ITERATIONS,
        startupMode = StartupMode.WARM,
        setupBlock = {
            startActivityAndWait()
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            device.wait(
                Until.hasObject(By.pkg(BenchmarkTarget.PACKAGE_NAME).depth(0)),
                BenchmarkTarget.UI_WAIT_TIMEOUT_MILLIS,
            )
        },
    ) {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val centerX = device.displayWidth / 2
        val startY = (device.displayHeight * 0.72).toInt()
        val endY = (device.displayHeight * 0.30).toInt()
        repeat(BenchmarkTarget.SCROLL_SWIPE_COUNT) {
            device.swipe(centerX, startY, centerX, endY, BenchmarkTarget.SWIPE_STEPS)
        }
    }
}
