module: test/ui/settings/
level: L2
parent: ../CLAUDE.md
members:
  SettingsCacheFormatTest.kt: 缩略图缓存大小格式化测试（B/KB/MB/GB 边界与无效值）
  PlayerOrientationVisibilityTest.kt: 播放器屏幕方向设置显示判定测试（紧凑手机/横屏紧凑显示，平板/宽屏/多窗口/TV 隐藏，最短边 600dp 边界，6 个用例）
  SettingsPendingImportCodecTest.kt: 待确认备份导入 rememberSaveable 编解码测试（空值、设置导入往返、媒体库导入往返、损坏文本回退 null，4 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
