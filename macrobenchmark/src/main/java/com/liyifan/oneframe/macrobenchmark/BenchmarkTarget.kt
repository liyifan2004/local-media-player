/*
[INPUT]: 无外部依赖；仅声明 Macrobenchmark 共享常量
[OUTPUT]: 导出 BenchmarkTarget（PACKAGE_NAME、STARTUP_ITERATIONS、SCROLL_ITERATIONS、SCROLL_SWIPE_COUNT、SWIPE_STEPS、UI_WAIT_TIMEOUT_MILLIS）
[POS]: macrobenchmark 模块的共享配置常量。StartupBenchmark 与 ScrollBenchmark 共用目标包名、迭代次数与固定滑动次数，避免魔法数字散落。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.macrobenchmark

internal object BenchmarkTarget {
    /** 被测应用（:app 的 benchmark 变体）applicationId。 */
    const val PACKAGE_NAME: String = "com.liyifan.oneframe"

    const val STARTUP_ITERATIONS: Int = 5
    const val SCROLL_ITERATIONS: Int = 5
    const val SCROLL_SWIPE_COUNT: Int = 5
    const val SWIPE_STEPS: Int = 30
    const val UI_WAIT_TIMEOUT_MILLIS: Long = 5_000L
}
