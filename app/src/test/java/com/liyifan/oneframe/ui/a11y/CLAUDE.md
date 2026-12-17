module: test/ui/a11y/
level: L2
parent: ../CLAUDE.md
members:
  AccessibilityGateTest.kt: 无障碍源码门禁（每个 Icon 声明 contentDescription、IconButton/AppFocusIconButton 必须有非空描述/语义名称/可见文本，禁止 Material 图标库导入（统一 AppIcons/Lucide），页面禁止裸 IconButton/TextButton/Surface(onClick) 绕过焦点环（player/importflow 暂缓白名单），对话框必须使用 AppAlertDialog）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
