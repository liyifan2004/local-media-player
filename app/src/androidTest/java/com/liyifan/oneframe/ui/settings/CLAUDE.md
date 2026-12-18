module: androidTest/ui/settings/
level: L2
parent: ../CLAUDE.md
members:
  SettingsScreenTest.kt: ComponentActivity 宿主设置页主题切换与大字号回归仪器测试（外观模式三段选择器按选项内容描述与英文应用图标 Light 卡片消歧、三段明暗模式为唯一选中来源、Zinc 浅深预览卡为 Role.Button 快捷入口且不暴露独立选中态、点击锌夜石墨预览卡后深色模式 Chip 选中并同步 Zinc Dark 强调色与 SharedPreferences 持久化、跟随系统下点击预览卡关闭跟随并选中对应模式、主题模式三段切换跟随系统/浅色/深色与 followSystemTheme 同步、说明文案常显；1.5×/2.0× 字号与 320dp 小屏横屏最大字号下主题模式与滚动可达的「主题」区标题可见；测试前后备份/恢复 app_settings）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
