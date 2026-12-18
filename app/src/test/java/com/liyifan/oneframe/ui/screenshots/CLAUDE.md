module: test/ui/screenshots/
level: L2
parent: ../CLAUDE.md
members:
  GoldenScreenshotTest.kt: Roborazzi + Robolectric golden 截图回归测试（@GraphicsMode(NATIVE) 与 robolectric.graphicsMode=NATIVE，固定 AndroidJUnit4 与 sdk 34，RuleChain 前置假设使普通 testDebugUnitTest 跳过；浅色 Zinc 主题下宽度 400/600/840dp × 字体倍率 1.0/1.5 覆盖首页、目录网格、设置概览与音频播放页，输出 24 张 PNG 到 app/src/test/screenshots）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
