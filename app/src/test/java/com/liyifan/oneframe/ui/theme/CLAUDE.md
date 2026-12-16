module: test/ui/theme/
level: L2
parent: ../CLAUDE.md
members:
  PaletteContrastTest.kt: 遍历 AppThemeId 全部八套调色板，断言 18 组文字/强调/警告/错误语义配对对比度 ≥4.5:1，并核对浅色/深色标记
protocol: 变更时更新此头部，然后检查 CLAUDE.md
