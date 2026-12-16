module: ui/components/
level: L2
parent: ../CLAUDE.md
members:
  AppTopBar.kt: AppTopBar 统一顶栏（可选返回、标题/副标题、右侧 48dp 图标操作区，无圆形描边）
  AppButtons.kt: AppPrimaryButton（实色 accent、加载态、前置图标）与 AppSecondaryButton（surfaceElevated + outline 1dp），统一 48dp 高与 12dp 圆角
  SectionHeader.kt: SectionHeader 区块标题（titleMedium 标题 + 可选 bodySmall 计数，无装饰色条）
  BreadcrumbBar.kt: BreadcrumbBar 横向滚动路径（domain.Breadcrumb、当前层级 textPrimary、父级可点并自动滚到末尾）
  EmptyState.kt: EmptyState 空/错误状态组件（图标容器 + 标题 + 说明 + 可选操作）
  ChoiceChip.kt: ChoiceChip 单选芯片/分段选项（accent 实色选中态、surfaceElevated 未选态、Role.RadioButton 语义、最小高度 44dp）
  MediaThumbnail.kt: LocalThumbnailStore 注入与 MediaThumbnail 缩略图组件（内存首帧 + 异步加载淡入、surfaceElevated 占位与类型图标、默认 12dp 圆角）
  MediaBadges.kt: DurationBadge 时长角标（黑底 64% 白字等宽）与 PlaybackProgressBar 续播进度条（4dp，可配轨道色）
  PlayerSeekBar.kt: PlayerSeekBar 进度条（48dp 热区、已播/缓冲/底轨、拖动加粗轨道与放大滑块、76dp 时间气泡、「播放进度」内容描述与 progressBarRangeInfo 语义）
  PlayerGestures.kt: PlayerGestureHandlers 与 PlayerGestureLayer，识别单击/双击/长按（计时协程）/横向拖动/左右半屏纵向拖动并回调事件与位移比例
protocol: 变更时更新此头部，然后检查 CLAUDE.md
