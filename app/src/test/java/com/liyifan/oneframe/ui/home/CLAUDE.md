module: test/ui/home/
level: L2
parent: ../CLAUDE.md
members:
  HomeRenameFeedbackTest.kt: 首页文件夹重命名结果资源消息映射测试（成功/非法/未找到/失败，3 个用例，断言 HomeMessage 资源 ID 与参数）
  NetworkMediaHistoryTest.kt: 网络媒体最近/书签规则与编解码测试（置顶去重/收藏保留/上限/排序/坏数据回退/updateEntry 编辑保留收藏与拒绝重复/再次播放复用已保存标题与类型/playbackFor 保留标题类型与缺失回退/删除撤销按原索引插回当前列表且保留后续修改/已存在忽略/越界夹取/persistNetworkMediaHistory 成功采用与失败回滚，26 个用例）
  HomeViewModelTest.kt: HomeViewModel JVM 单测（首页聚合统计与继续观看卡片、文件夹重命名成功与失败仅回调不写全局消息、删除文件夹与清空最近播放、重扫分类权限缺失提示，5 个用例）
  FolderTileOverlayStructureTest.kt: 首页文件夹卡与 Hero 结构门禁（更多按钮为整卡同级叠加节点、48dp/可访问名与菜单关闭归还焦点、根文件夹隐藏重命名入口、标题按 titleSmall 两行行高预留最小高度、≥840dp Hero 限宽 bannerMaxWidth 与 16:9 比例、输入模式翻转不重跑首焦/补焦，6 个用例）
  NetworkMediaDialogUxGateTest.kt: 网络媒体弹层与首页入口体验门禁（首次打开聚焦判定纯规则、onPlay 回传完整条目/撤销合并当前列表/LaunchedEffect 不以 entries.isEmpty 为 key、写盘结果检查与失败回滚及 Snackbar/Toast/内联错误提示、统一 errorMessage 错误槽与 FlowRow spacedBy 与共享焦点 helper、编辑弹窗 IME 完成保存收起键盘、失焦与重命名错误 polite liveRegion 播报、首页顶栏 accent 导入入口不重复与移除图标 DeleteOutline、首页首焦仅成功记录 lastRequestedKey、HomeRoute 经 playbackFor 构造 ExternalMediaRequest、清空最近确认使用 error 危险色与行操作堆叠阈值，12 个用例）
  HomeImportResultFocusAnchorTest.kt: 导入结果「打开」目标解析纯规则与首页弹窗焦点持久锚点门禁（保留空字符串内部存储根路径匹配、非空路径与空列表边界、resolveImportedTargetFolder 接线、文件夹弹窗旋转后回退顶栏导入按钮持久锚点，2 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
