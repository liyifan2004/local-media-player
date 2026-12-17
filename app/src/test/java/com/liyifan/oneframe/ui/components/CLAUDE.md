module: test/ui/components/
level: L2
parent: ../CLAUDE.md
members:
  M3uPlaylistExportControllerTest.kt: 公共 M3U 导出控制器纯函数测试（条目过滤、空载荷、数量顺序、建议文件名与时区规则）
  AppHapticsTest.kt: AppHaptics 语义触觉映射与禁用过滤测试（2 个用例）
  AppTopBarFontScaleTest.kt: AppTopBar 大字号换行阈值边界测试（FontScaleOption.XLARGE.scale=1.3 触发，1.299/1.25/1.15 不触发，1.31/1.4/2.0 持续触发）
  PlayerSeekBarSemanticsTest.kt: PlayerSeekBar 纯逻辑单测（SemanticProgressThrottle 1 秒差值/拖动实时/松手节流、clampSeekBubbleOffset 两端夹取、ScrubBubbleWidth 最小宽与 ProgressSeparatorWidth token 断言）
  WatchStatusBadgeVisibilityTest.kt: WatchStatusBadge 可见性纯规则测试（未看返回 null 隐藏、观看中与片尾阈值已看完返回状态、零进度有播放时间按已看完判定）
  MediaBadgesTest.kt: 续播进度条叠加轨纯规则测试（透明与同色 ProgressTrack 叠加轨不绘制避免双重轨道、异色叠加轨绘制）
  AppDropdownMenuFocusGateTest.kt: 菜单与导航焦点环源码门禁（页面子包禁止裸 Material3 DropdownMenuItem/DropdownMenu、AppDropdownMenuItem 必须有 AppFocusIndication 与 Role.Button、首页 NavigationRail/NavigationBar 导航项必须使用 appFocusRing 与共享 interactionSource）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
