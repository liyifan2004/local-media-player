module: test/ui/theme/
level: L2
parent: ../CLAUDE.md
members:
  PaletteContrastTest.kt: 遍历 AppThemeId 全部八套调色板，断言 18 组文字/强调/警告/错误语义配对对比度 ≥4.5:1，断言 accent/warning/error 对全部表面层与功能图标与控件边框对表面 ≥3:1、无蓝紫色相门禁、开关轨道/边框 ≥3:1 与媒体遮罩强调色对黑底 ≥4.5:1 对比度，深色主题 borderSubtle 与 outline/surfaceHigh 区分断言，并核对浅色/深色标记
  DesignSystemGateTest.kt: 扫描 app/src/main/java 全部 Kotlin 源码，门禁 ui/theme 之外不得出现 Color(0x…) 字面量、除 Motion.kt 外不得写数字 tween 时长、CubicBezierEasing 曲线或裸 spring
protocol: 变更时更新此头部，然后检查 CLAUDE.md
