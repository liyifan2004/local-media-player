module: ui/settings/
level: L2
parent: ../CLAUDE.md
members:
  SettingsLocal.kt: LocalAppSettingsRepository CompositionLocal，由 MainActivity 注入
  SettingsScreen.kt: 设置页；AppTopBar、外观/播放与手势/屏幕与后台三组 SectionHeader、2×2 迷你预览主题卡（selectable RadioButton）、ChoiceChip 分段选项（倍速范围、双击步长）、长按倍速信息行、整行 toggleable 的亮屏/后台播放开关卡片；无开发者文案页脚
protocol: 变更时更新此头部，然后检查 CLAUDE.md
