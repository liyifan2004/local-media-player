module: test/ui/favorites/
level: L2
parent: ../CLAUDE.md
members:
  FavoritesPlayOrderTest.kt: 收藏页播放顺序测试（分组展平保序、空列表、过滤非正 id、顺序去重与注入随机源洗牌，5 个用例）
  FavoritesPlaylistExportTest.kt: 收藏 M3U 导出纯函数测试（分组展平顺序、标题回退、URI 过滤、MIME 与 M3U 输出集成，5 个用例）
  FavoritesViewModelTest.kt: FavoritesViewModel JVM 单测（收藏聚合统计、类型/标签筛选与标签删除回落、排序切换、SavedStateHandle 筛选标签与排序持久化恢复、收藏数据流失败转 Error 与 retryLoad 重订阅、retryLoad 重启标签摘要与标签关联流、取消收藏/隐藏成功与失败消息、注入 computationDispatcher 并断言派生链经其调度、多条目按媒体 id 定向撤销收藏与隐藏、空命中标签保留未筛选收藏总数与结构化根目录判定，10 个用例）
  FavoritesRowLayoutPolicyTest.kt: 收藏行迁移共享 MediaListRow/MediaRowStackPolicy 与筛选标签去除硬编码中文的源码门禁（2 个用例）
  FavoritesUxRegressionTest.kt: 清除全部弹窗 heading 与共享顶栏队列菜单触发按钮焦点归还、清除全部含隐藏收藏文案、全部收藏被隐藏空态提示与隐藏媒体入口导航、未就绪重置 lastRequestedKey 并经共享 requestFocusVerified 重试补焦、错误态采用 EmptyState 默认中性样式、空态唯一救援按钮统一 AppPrimaryButton 与筛选行 FlowRow 换行、收藏复用共享排序/队列菜单与 AppUndoSnackbarMessage 映射源码门禁（7 个用例）
||||||| parent of 10f05d8 (fix(folder,search,tags,favorites,history): 第二十轮验收修复)
  FavoritesUxRegressionTest.kt: 清除全部弹窗 heading 与顶栏菜单焦点归还、清除全部含隐藏收藏文案、全部收藏被隐藏空态提示与隐藏媒体入口导航、未就绪重置 lastRequestedKey 并经共享 requestFocusVerified 重试补焦、错误态采用 EmptyState 默认中性样式、空态唯一救援按钮统一 AppPrimaryButton 与筛选行 FlowRow 换行源码门禁（6 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
