module: test/ui/components/
level: L2
parent: ../CLAUDE.md
members:
  M3uPlaylistExportControllerTest.kt: 公共 M3U 导出控制器纯函数测试（条目过滤、空载荷、数量顺序、建议文件名与时区规则）
  AppHapticsTest.kt: AppHaptics 语义触觉映射与禁用过滤测试（2 个用例）
  AppTopBarFontScaleTest.kt: AppTopBar 大字号换行阈值边界测试（FontScaleOption.XLARGE.scale=1.3 触发，1.299/1.25/1.15 不触发，1.31/1.4/2.0 持续触发）
  PlayerSeekBarSemanticsTest.kt: PlayerSeekBar 纯逻辑单测（SemanticProgressThrottle 1 秒差值/拖动实时/松手节流、clampSeekBubbleOffset 两端夹取、ScrubBubbleWidth 最小宽与 ProgressSeparatorWidth token 断言）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
