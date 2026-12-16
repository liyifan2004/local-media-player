module: ui/player/
level: L2
parent: ../CLAUDE.md
members:
  PlayerViewModel.kt: 按 mediaId 加载条目与同目录同类型兄弟队列（自然排序），管理上一个/下一个/重播切换、各自续播起点与会话内最新位置，上报并后台保存进度
  PlayerScreen.kt: 播放页；复用 PlaybackEngine 的 ExoPlayer 与前台服务，沉浸式系统栏、中性黑色遮罩玻璃控制层、自定义进度条、自由倍速弹层（预设/滑杆/±0.05x/恢复1x/作用域标签）、应用内音量 0–200% 手势与弹层、亮度手势、横向进度预览、双击步长、长按 2x 倍速、定时停止弹层与倒计时、亮度/音量/定时 HUD、横竖屏自适应（横屏音频左置封面）、播完与错误弹层；每秒/ON_STOP/切换/离开时落盘进度
protocol: 变更时更新此头部，然后检查 CLAUDE.md
