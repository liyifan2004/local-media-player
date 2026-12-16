module: ui/theme/
level: L2
parent: ../CLAUDE.md
members:
  Color.kt: 基于 Tailwind CSS v3 官方色板的四套深色主题 AppColors（background/surface/surfaceElevated/surfaceHigh/outline/accent/onAccent/accentContainer/onAccentContainer/warning/error/textPrimary/textSecondary/textTertiary）、LocalAppColors、appColors 与 AppColors.toColorScheme
  Spacing.kt: 4dp 基础间距阶梯 Spacing 与按格式塔关系定义的语义间距 AppSpacing（页面/区块/卡片/行内/弹层）
  Type.kt: AppTypography 字体层级（标题 SemiBold、正文 14–15sp）、TabularNumberFeature 与 TextStyle.tabular() 等宽数字扩展、AppShapes 圆角形状体系（8/12/16/20/28dp）
  Theme.kt: LocalMediaPlayerTheme(themeId) 主题入口，按 AppThemeId 注入调色板与 Material3 ColorScheme、字体与形状
protocol: 变更时更新此头部，然后检查 CLAUDE.md
