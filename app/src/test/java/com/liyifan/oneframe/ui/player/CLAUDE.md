module: test/ui/player/
level: L2
parent: ../CLAUDE.md
members:
  PlayerAutoAdvanceControllerTest.kt: 后台自动连播实时状态链式推进、自动连播关闭/定时停止显示结束态、单曲循环重播准备、末项停止 5 个用例
  PlayerBackgroundPlaybackControllerTest.kt: 后台播放结束事件归属纯规则测试（前台处理器/活跃播放页优先、其他活跃页存在时静默旧实例、后台连播要求 mediaId 匹配、ActivePlaybackScreenRegistry 仅保留最新激活所有者与注销回退，4 个用例）
  PlayerSleepTimerCoordinatorTest.kt: 睡眠定时协调器单测（虚拟时间到期渐弱暂停清理与完成事件、END_OF_CURRENT 消费清除、wall-clock 快照恢复与过期清理，3 个用例）
  PlayerHapticsTest.kt: 播放页触觉统一闸门测试（开关过滤与 gatedPlayerHapticFeedback 实时读取最新状态，3 个用例）
  ExternalMediaHandoffTest.kt: 外部媒体交接纯规则测试（负值 id 唯一、isExternalMediaId、单条目兼容构造、消费清空、截断与 startIndex 夹取、空列表处理）
  PlayerNotificationPermissionTest.kt: 通知权限引导纯规则测试（SDK<33/已授权/未询问/已提示/拒绝后不弹/允许条件，6 个用例）
  SeekPreviewDiskCacheTest.kt: seek_previews 磁盘缓存策略测试（目录统计、字节/文件数上限最旧淘汰、空子目录清理、clear 结果与写入裁剪节流，8 个用例）
  PlayerOverlayContrastTest.kt: 播放器顶栏/底栏/常驻标题遮罩 token 对比度门禁（白/中灰/黑帧合成白字 ≥4.5:1、顶栏与常驻标题 ≥0.65、底部工具区 ≥0.75）与视频中心次级控制按钮 BadgeScrim 圆底白图标 ≥3:1/步长文字 ≥4.5:1，3 个用例
  PlayerLifecyclePolicyTest.kt: 播放生命周期与 TV 锁屏纯规则测试（退出清理仅在退出/Activity 结束触发与配置重建豁免、服务端进度落盘准入要求正 mediaId/已知时长/无前台观察者/非无痕、解锁浮层仅触屏非 TalkBack 自动隐藏，3 个用例）
  PlaybackSessionHolderTest.kt: 共享睡眠定时持有器单测（多 owner 共享同一协调器与 StateFlow、最后一个释放清理持久化、PlaybackSessionLifecycle 会话结束广播清理定时、新会话不恢复旧记录，2 个用例）
  PlayerProgressContrastTest.kt: 播放进度条对比度门禁（九套主题音频进度底轨/缓冲/已播/滑块 ≥3:1 与缓冲/已播 ≥1.5:1、视频最坏白帧+底栏遮罩 ScrubTrack/ScrubBufferedTrack/白填充对比、HUD 24% 白底轨与白填充 ≥3:1，3 个用例）
  PlayerDeepLinkTargetTest.kt: 播放页同目标深链忽略规则测试（同路由参数或引擎当前媒体忽略、不同目标或其他页面不忽略，1 个用例）
  PlayerMediaSharePolicyTest.kt: 媒体外部动作纯规则单测（http/https 网络直链分流分享链接/浏览器打开、content/file/自定义 scheme 保持文件分享/外部打开、动作一致性 3 个用例）
  PlayerSessionSnapshotTest.kt: 会话快照与进程恢复单测（内部/外部快照含特殊字符编解码往返、坏数据与越界拒绝、SavedStateHandle 恢复内部队列索引位置重复随机状态、外部队列无交接恢复且 resumePaused 暂停、会话方向覆盖经 SavedStateHandle 跨重建保持与清除，5 个用例）
  PlayerViewModelTest.kt: 播放 ViewModel 单测：兄弟队列自然序与循环切集、队列交接消费与回退、外部队列与缺失错误、媒体不存在错误与 retryLoad 恢复、进度记录与重播/重试起点、随机播放切换、队列移除下标调整与撤销恢复、MediaSession 队列命令桥触发 ViewModel 切集、修改链接递增请求号并更换媒体键、内部媒体移除与外部媒体拒绝移除（14 个用例）
  ExternalSubtitleValidationTest.kt: 外挂字幕预检纯规则单测（SRT UTF-8/GB18030/UTF-16 BOM、WebVTT、ASS、TTML、二进制与空样本拒绝、截断尾字节容错 9 个用例）
  ExternalSubtitleTransformTest.kt: 外挂字幕编码与时间偏移纯规则单测（GBK/Big5/UTF-8 BOM 解码、SRT/VTT/ASS/TTML 时间轴偏移与负偏移夹取、偏好编解码与偏移标签 6 个用例）
  PlayerBrightnessPersistenceTest.kt: 播放亮度持久化纯规则单测（夹取/跟随系统、编解码损坏回退、系统亮度换算 3 个用例）
  PlayerTrackPreferencesTest.kt: 单媒体手动轨道选择纯规则单测（指纹匹配、编解码转义往返、轨道存在校验与关闭字幕互斥 4 个用例）
  PlayerPlaybackPoliciesTest.kt: 播放页纯规则单测（字幕安全区适应屏幕留边/铺满裁剪/控制层高度、隐藏控制层方向键 RTL 镜像、A-B 片尾回环判定、配置重建复用已准备引擎含负值外部 id 判定、ENDED 配置重建复用与用户重播重新准备判定、min(宽,高) 紧凑设备宽度与 TV 排除判定、方向生效统一判定、后台队列命令直接准备引擎判定、切集前进度落盘准入、字幕 fraction 换算、错误重试准入与不可重试主操作/移除准入、未知时长中英分隔符、itemId+uri 媒体键、换链接引擎复用拒绝与字幕引擎清理守卫、主播放键焦点首次进入/遮罩关闭/切集/控制层唤出/页面恢复/弹层阻塞与触屏跳过矩阵、MEDIA_NOT_FOUND 主操作返回媒体库与无痕徽标布局归属 23 个用例）
  QueueItemRowSemanticsTest.kt: 队列条目语义结构门禁（经 KotlinSourceScanner 遮蔽后花括号配对验证移除按钮位于整行 clickable lambda 之外为独立语义兄弟节点、可点击主体保留 weight(1f) 与最小行高、移除按钮保持 48dp IconButtonSize 与 contentDescription/stateDescription 2 个用例）
  SleepTimerPersistenceTest.kt: 睡眠定时持久化纯规则单测（elapsed/wall 截止时间往返换算、过期返回 null、过去截止时间剩余夹取 3 个用例）
  PlayerSessionDeepLinkTest.kt: MediaSession 会话通知深链纯规则测试（正 id 库内深链、外部/空 id 走 oneframe://player/external 会话深链、PlayerSession 解析与非法路径拒绝，3 个用例）
  PlayerTimeLabelResourceTest.kt: 播放器文案资源断言（中英未知时长分隔符与非重试错误恢复文案键存在且一致，2 个用例）
  PlayerOverlayInteractionPolicyTest.kt: 播放页模态焦点、手势提示与 Snackbar 分流纯规则测试（终态/错误遮罩关闭目录行/录制指示条/根节点焦点入口矩阵、真触屏且至少一项手势开启才首次展示并写已读偏好矩阵、截图优先与队列撤销单次展示矩阵，4 个用例）
  PlayerScreenLayoutStructureTest.kt: 播放页结构门禁（根 focusable 与 AudioPlayerLayout 目录回调/录制指示条终态关闭接线、手势提示门控与 clearAndSetSemantics 的关闭手势提示 onClickLabel 与 liveRegion 及中英资源、截图与队列撤销 Snackbar 拆分与抢占消费接线，3 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
