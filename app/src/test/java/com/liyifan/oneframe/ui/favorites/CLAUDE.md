module: test/ui/favorites/
level: L2
parent: ../CLAUDE.md
members:
  FavoritesPlayOrderTest.kt: 收藏页播放顺序测试（分组展平保序、空列表、过滤非正 id、顺序去重与注入随机源洗牌，5 个用例）
  FavoritesPlaylistExportTest.kt: 收藏 M3U 导出纯函数测试（分组展平顺序、标题回退、URI 过滤、MIME 与 M3U 输出集成，5 个用例）
  FavoritesViewModelTest.kt: FavoritesViewModel JVM 单测（收藏聚合统计、类型/标签筛选与标签删除回落、排序切换、SavedStateHandle 筛选标签与排序持久化恢复、收藏数据流失败转 Error 与 retryLoad 重订阅、retryLoad 重启标签摘要与标签关联流、取消收藏/隐藏成功与失败消息、注入 computationDispatcher 并断言派生链经其调度、多条目按媒体 id 定向撤销收藏与隐藏、空命中标签保留未筛选收藏总数与结构化根目录判定、批量取消收藏保存快照与批量撤销恢复、批量操作失败提示与状态保留，12 个用例）
  FavoritesRowLayoutPolicyTest.kt: 收藏行迁移共享 MediaListRow/MediaRowStackPolicy 与筛选标签去除硬编码中文的源码门禁（2 个用例）
  FavoritesUxRegressionTest.kt: 清除全部弹窗 heading 与共享顶栏队列菜单触发按钮焦点归还、清除全部含隐藏收藏文案、全部收藏被隐藏空态提示与隐藏媒体入口导航、未就绪重置 lastRequestedKey 并经共享 requestFocusVerified 重试补焦、错误态采用 EmptyState 默认中性样式、空态唯一救援按钮统一 AppPrimaryButton 与筛选行 FlowRow 换行、收藏复用共享排序/队列菜单与 AppUndoSnackbarMessage 映射、清除全部确认文本按钮移除显式 labelLarge 覆盖源码门禁（8 个用例）
  FavoritesBatchSelectionTest.kt: 收藏批量操作纯规则与源码门禁（toggleFavoriteSelection 保持顺序、buildSelectedFavoritePlayOrder 按可见顺序并忽略不可见选中、RemovedBatch 映射为可撤销 Snackbar、收藏多选 UI/FlowRow 不横向滚动/48dp/读屏语义/选中态视觉与目录一致/中英资源键存在、退出多选焦点归还与操作栏遮挡高度上报、非危险主操作与选择/取消选择标签切换，6 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
