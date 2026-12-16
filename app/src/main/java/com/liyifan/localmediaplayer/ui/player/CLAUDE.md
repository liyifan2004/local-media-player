module: ui/player/
level: L2
parent: ../CLAUDE.md
members:
  PlayerViewModel.kt: 按 mediaId 加载条目与同目录同类型兄弟队列（自然排序），管理上一个/下一个/重播切换、各自续播起点与会话内最新位置，上报并后台保存进度
  PlayerScreen.kt: 播放页；ExoPlayer 与仅渲染的 PlayerView（FIT/ZOOM/FILL 画面比例切换）、沉浸式系统栏、玻璃质感顶栏/中心控制/底部自制进度条与倍速底部弹层、亮度/音量/横向进度/双击手势与 HUD、音频封面布局、播完与错误弹层，每秒/ON_STOP/切换/离开时落盘进度
protocol: 变更时更新此头部，然后检查 CLAUDE.md
