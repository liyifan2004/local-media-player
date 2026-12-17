module: test/ui/a11y/
level: L2
parent: ../CLAUDE.md
members:
  AccessibilityGateTest.kt: 经 KotlinSourceScanner 词法解析的无障碍源码门禁（每个 Icon 声明 contentDescription、IconButton/AppFocusIconButton 必须有非空描述/非空 semantics/contentDescription/可见文本（空串、空白、null 均拦截；AppFocusIconButton 仅豁免 wrapper 内部带 appFocusRing 的 IconButton，不再整文件跳过），禁止 Material 图标库导入（统一 AppIcons/Lucide），页面禁止裸 IconButton/TextButton/Surface(onClick) 绕过焦点环（player/importflow 暂缓白名单），对话框必须使用 AppAlertDialog，ui/components 的 polite/assertive liveRegion 语义块必须合并子节点或自带文本/描述/状态，EmptyState 标题说明合并为单一 polite liveRegion）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
