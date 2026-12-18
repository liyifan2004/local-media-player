module: androidTest/ui/adaptive/
level: L2
parent: ../CLAUDE.md
members:
  WindowSizeTest.kt: 窗口尺寸与配置覆盖仪器测试（DeviceConfigurationOverride ForcedSize 320×568dp + 2.0× 字号顶栏与主次按钮可见且触控高度达标、891×411dp 横屏 AudioPlayerLayout 控制组位于标题右侧、1280×800dp 展屏 1.3× 字号顶栏与操作可见、DarkMode 覆盖使跟随系统主题解析为深色）
  FolderScrollAnchorTest.kt: 目录跨布局滚动恢复接线仪器测试（跨布局锚点存在时列表首帧直接落在锚点媒体且不组合顶部条目、滚动键与锚点变化时状态重建到新锚点，2 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
