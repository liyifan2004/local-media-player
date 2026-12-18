module: test/ui/search/
level: L2
parent: ../CLAUDE.md
members:
  SearchViewModelTest.kt: SearchViewModel JVM 单测（离开搜索清理查询/筛选/排序/会话使再次进入空闲态、清理忽略晚到旧会话恢复、200ms 防抖进入 Loading 且不旁路记历史、显式提交/打开记录历史与短查询过滤、筛选排序标签内存重排、搜索失败、乐观收藏回滚与成功反馈、持久化读盘经 ioDispatcher 异步调度与 Store SharedPreferences 懒加载源码门禁、隐藏撤销成功/失败、多隐藏按媒体 id 定向撤销、订阅感知库观察同步播放进度并保留筛选排序、历史选择/删除/按原位置重插撤销与新增/清空/再删除使旧撤销失效、会话恢复与空查询清空、可见结果播放队列顺序、隐藏撤销上下文校验与查询变化不注入旧结果，21 个用例）
  SearchRowLayoutPolicyTest.kt: 搜索结果迁移共享 MediaListRow/MediaRowStackPolicy/HighlightedText、顶栏复用共享 AppSortMenu 并删除私有 SearchSortMenu、最近搜索行共享焦点环与语义、顶栏横向安全区与结果计数等宽数字、筛选芯片 8dp 间距、空库主按钮文案「导入文件夹」与 onImportClick 直达导入路由及 AppNavHost 接线、收藏星标/成功失败 Snackbar 与错误态中性 EmptyState 样式门禁（7 个用例）
||||||| parent of 10f05d8 (fix(folder,search,tags,favorites,history): 第二十轮验收修复)
  SearchRowLayoutPolicyTest.kt: 搜索结果迁移共享 MediaListRow/MediaRowStackPolicy/HighlightedText、最近搜索行共享焦点环与语义、顶栏横向安全区与结果计数等宽数字、筛选芯片 8dp 间距、空库主按钮文案「导入文件夹」与 onImportClick 直达导入路由及 AppNavHost 接线、收藏星标/成功失败 Snackbar 与错误态中性 EmptyState 样式门禁（6 个用例）
  SearchFocusGateTest.kt: 搜索页焦点门禁（lastRequestedKey、onFocusChanged 实际输入焦点状态、requestFocusVerified 重试与 moveFocus 兜底、LifecycleResume 无焦点补焦与 clearQueryAndFocusInput 统一入口、首次组合消费 autoFocusHandled 且 LaunchedEffect(Unit) 不因输入模式切回触摸重弹键盘、输入模式翻转不重跑首焦/补焦、返回清会话恢复自动聚焦、Snackbar Job 非快照持有与空库导入直达接线、多按钮空态全宽等宽按钮与 PredictiveBackHandler 返回门禁，8 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
