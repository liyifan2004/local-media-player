/*
[INPUT]: 依赖 androidx.benchmark.macro（CompilationMode、StartupMode、StartupTimingMetric、MacrobenchmarkRule）、androidx.test.ext.junit.runners.AndroidJUnit4、JUnit4 与同包 BenchmarkTarget
[OUTPUT]: 导出 StartupBenchmark 测试类，含 coldStartupBaselineProfile 与 coldStartupNoCompilation 两个冷启动基准用例
[POS]: macrobenchmark 模块的启动基准，产出 StartupTimingMetric（timeToInitialDisplayMs / timeToFullDisplayMs）；冷启动到首页空库即可运行，不依赖真实媒体数据与运行时权限。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.macrobenchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun coldStartupBaselineProfile() = measureColdStartup(CompilationMode.DEFAULT)

    @Test
    fun coldStartupNoCompilation() = measureColdStartup(CompilationMode.None())

    private fun measureColdStartup(compilationMode: CompilationMode) =
        benchmarkRule.measureRepeated(
            packageName = BenchmarkTarget.PACKAGE_NAME,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = compilationMode,
            iterations = BenchmarkTarget.STARTUP_ITERATIONS,
            startupMode = StartupMode.COLD,
            setupBlock = {
                pressHome()
            },
        ) {
            startActivityAndWait()
        }
}
