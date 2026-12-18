module: androidTest/ui/a11y/
level: L2
parent: ../CLAUDE.md
members:
  ComponentAccessibilityTest.kt: 通用组件无障碍语义断言（按钮角色与 48dp 高度、ChoiceChip 单选角色与选中态/48dp 宽高及 role=Button 变体、FilterToggleChip Switch 角色与 48dp 宽高及切换、TagFilterChip Button 角色与 48dp 宽高、AppTopBar heading/paneTitle 与返回按钮 48dp（返回描述取资源）、AppOutlinedTextField 错误语义、PlaybackProgressBar 进度语义、AppAlertDialog 按钮可达、EmptyState 标题说明合并 polite liveRegion 且操作按钮独立、调用方额外设置 liveRegion 时仅单一含文本播报节点）
  ComponentFontScaleTest.kt: 组件大字号回归（系统 2.0× 叠加应用 1.4× 下顶栏长标题、按钮、芯片与错误输入说明可见，按钮/芯片高度不低于 48dp）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
