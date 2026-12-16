module: ui/
level: L2
parent: ../CLAUDE.md
members:
  ContextExt.kt: Context.findActivity 扩展，供导入页权限判断与播放器沉浸式系统栏控制使用
  MediaFormat.kt: 展示格式化工具 formatDuration、formatPlaybackTime、formatFileSize、formatPlaybackSpeed
  components/CLAUDE.md: 可复用组件子包（缩略图、自制进度条、播放器手势层含长按）
  navigation/CLAUDE.md: 导航子包（五屏路由、转场与装配）
  theme/CLAUDE.md: 主题子包（Tailwind 官方色板四主题、字体层级、圆角形状与主题切换入口）
  home/CLAUDE.md: 首页子包（继续观看卡片、最近播放轨道、文件夹封面拼图网格与设置入口）
  settings/CLAUDE.md: 设置子包（主题、倍速作用域、双击步长与省电开关）
  importflow/CLAUDE.md: 导入子包（权限、系统文件夹树浏览与勾选、导入计划提交）
  folder/CLAUDE.md: 目录浏览子包（面包屑、子文件夹与媒体缩略图网格/列表双视图）
  player/CLAUDE.md: 播放器子包（沉浸式自绘控制层、手势与长按倍速、音量增益、定时停止、倍速弹层与后台播放）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
