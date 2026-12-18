module: macrobenchmark/src/main/java/com/liyifan/oneframe/macrobenchmark/
level: L2
parent: ../../../../../../../../CLAUDE.md
members:
  BenchmarkTarget.kt: macrobenchmark 共享常量，目标包名 com.liyifan.oneframe 与启动/滚动迭代次数、固定滑动参数
  StartupBenchmark.kt: 冷启动基准用例，StartupTimingMetric 对比 CompilationMode.DEFAULT 与 None 的 timeToInitialDisplayMs/timeToFullDisplayMs
  ScrollBenchmark.kt: 首页滚动基准用例，FrameTimingMetric 经 UiAutomator 固定次数上滑，空库可运行
protocol: 变更时更新此头部，然后检查 CLAUDE.md
