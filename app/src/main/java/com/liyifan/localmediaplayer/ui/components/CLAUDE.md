module: ui/components/
level: L2
parent: ../CLAUDE.md
members:
  MediaThumbnail.kt: LocalThumbnailStore 注入与 MediaThumbnail 缩略图组件（内存同步首帧 + 异步加载淡入，纯色底与类型图标占位）
  PlayerSeekBar.kt: Canvas 自绘进度条（缓冲轨道、实色强调色已播轨道、发光滑块、点击定位与拖动预览）
  PlayerGestures.kt: PlayerGestureHandlers 与 PlayerGestureLayer，识别单击/双击/长按（计时协程）/横向拖动/左右半屏纵向拖动并回调事件与位移比例
protocol: 变更时更新此头部，然后检查 CLAUDE.md
