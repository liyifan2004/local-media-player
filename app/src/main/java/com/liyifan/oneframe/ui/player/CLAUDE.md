module: ui/player/
level: L2
parent: ../CLAUDE.md
members:
  PlayerViewModel.kt: 按 mediaId 加载条目与同目录同类型兄弟队列（自然排序），管理上一个/下一个/重播切换、各自续播起点与会话内最新位置，上报并后台保存进度
  PlayerRoute.kt: 播放页路由入口，按 PlayerUiState 分发延迟加载指示器、媒体加载失败 PlayerErrorContent 与 PlayerScreen
  PlayerScreen.kt: 播放页编排；持有播放与界面状态、构建手势（取消回滚、TalkBack 时禁用手势层、HUD 方向图标与计时重置）、播放/暂停乐观更新与轻触觉反馈、播放页期间暂缓更新弹窗（LocalUpdateManager）、对齐弹层开关与自动隐藏，监听当前媒体内嵌音轨/字幕并装配轨道弹层，装配视频控制层、音频布局、弹层宿主与终态视图
  PlayerScreenEffects.kt: 播放副作用集合（通知权限、亮屏与亮度恢复、系统栏显隐与图标明暗、控制层自动隐藏与轨道弹层联动、HUD 定时隐藏（revision 重置计时）、进度轮询与 5 秒节流落盘、定时停止倒计时、播放监听与 ON_STOP/离开清理）及 PlayerResizeModes/applyWindowBrightness、PlayerTrackUiState、rememberPlayerTrackUiState（Tracks 监听与选项转换）、selectAudioChoice/selectSubtitleChoice/resetTrackSelection（TrackSelectionOverride 与字幕禁用）
  PlayerAudioLayout.kt: 音频页竖屏将封面/标题/控制组/进度时间组整体居中，横屏左封面信息、右控制组并按可用高度收缩封面，AudioArtwork 封面占位
  PlayerControls.kt: 顶栏遮罩与图标（无底色，有音轨/字幕选项时显示「音轨与字幕」入口）、居中控制组（72dp 白色主键、52dp 步长键带 N 秒标签、48dp 上一个/下一个）、底部控制栏（48dp 进度条透传取消/无障碍 seek、定时状态行、等宽时间、48dp 音量/倍速工具键）、HUD 与长按倍速提示条（polite liveRegion）、PlayerHud、displayDirectory 路径辅助
  PlayerSheets.kt: 倍速弹层（范围标签、±0.05x、预设磁吸滑杆、预设 ChoiceChip、恢复 1x/完成）、音量弹层（软件增益标签、大号百分比与增益倍数、关键档位磁吸滑杆与预设）、定时停止弹层（左对齐可选中行、强调色选中态与关闭定时）、音轨与字幕弹层（音轨/字幕两节、关闭字幕项、RadioButton 单选行、乐观选中态与无轨道说明）与统一装配四个 ModalBottomSheet 的 PlayerSheetsHost（surface 底、24dp 圆角）
  PlayerStateViews.kt: 播完弹层 EndedOverlay（纵向全宽主/次按钮）、播放错误遮罩 ErrorOverlay、媒体加载失败 PlayerErrorContent（EmptyState）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
