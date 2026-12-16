module: ui/settings/
level: L2
parent: ../CLAUDE.md
members:
  SettingsLocal.kt: LocalAppSettingsRepository CompositionLocal，由 MainActivity 注入
  SettingsScreen.kt: 设置页；AppTopBar、外观/播放与手势/屏幕与后台/软件更新分组、2 列 × 4 行八套主题卡（selectable RadioButton，68dp 真实配色迷你预览、浅色/深色标注、borderSubtle 未选描边与 accent 2dp 选中描边）、ChoiceChip 分段选项（倍速范围、双击步长）、长按倍速信息行、整行 toggleable 的亮屏/后台播放开关卡片；无开发者文案页脚
protocol: 变更时更新此头部，然后检查 CLAUDE.md
