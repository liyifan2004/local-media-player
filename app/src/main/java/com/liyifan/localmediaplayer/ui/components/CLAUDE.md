module: ui/components/
level: L2
parent: ../CLAUDE.md
members:
  MediaThumbnail.kt: LocalThumbnailStore 注入与 MediaThumbnail 缩略图组件（内存同步首帧 + 异步加载淡入，失败回退渐变类型占位）
  PlayerSeekBar.kt: Canvas 自绘进度条（缓冲轨道、渐变已播轨道、发光滑块、点击定位与拖动预览）
  PlayerGestures.kt: PlayerGestureHandlers 与 PlayerGestureLayer，识别单击/双击/横向拖动/左右半屏纵向拖动并回调位移比例
protocol: 变更时更新此头部，然后检查 CLAUDE.md
