module: ui/search/
level: L2
parent: ../CLAUDE.md
members:
  SearchViewModel.kt: 接收查询（SearchError 保留原始 detail 由页面映射友好文案；SearchMessage FavoriteUpdateFailed/Hidden/Restored/HideFailed/UndoFailed/HistoryRemoved）后立即进入 Loading 并按 200ms 防抖调用 MediaRepository.searchItems（空查询不查库），观察文件夹名称与标签摘要/媒体标签关联对并缓存 tagsById/tagsByMedia 索引，按 MediaSearchFilter（含 FAVORITES）与 favoritesOnly/selectedTagId 标签筛选（标签删除自动回落 null）在内存中组合筛选与排序（sortField/sortDirection 默认名称自然升序，内存重排不查库），构建结果阶段使用显式传入的标签与文件夹快照；隔离取消与过期查询回写；定义 SearchHistoryStore 与 SharedPreferencesSearchHistoryStore（键 search_history，转义文本编解码），仅在 submitQuery、选择历史、打开结果/离开搜索的 recordCurrentQueryToHistory 时记录至少 2 个码点的最近搜索，单条删除保留快照供 undoRemoveHistory 按原顺序恢复；定义 SearchSession/SearchSessionStore/SharedPreferencesSearchSessionStore 持久化查询、筛选、标签与排序；乐观切换收藏失败回滚并对同媒体防重复提交；hideResult 写 isHidden 并移除结果、保存快照供 undoHide 恢复显示，单条隐藏防重复提交
  SearchScreen.kt: 搜索页（Compose 文案经 stringResource 引用 strings_search 中英资源）；SearchRoute 在返回与打开结果前记录当前查询并传递删除历史撤销回调；Scaffold 设置页面 paneTitle、以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距并按 ScreenLayoutPolicy 宽屏限宽居中，AppTopBar（标题「搜索」与返回）+ 搜索框（持久可见 label、清除按钮、IME 搜索动作），仅在首次进入且查询为空/空闲时由非 TV 输入自动聚焦并弹键盘；空查询且历史非空时的「最近搜索」列表（标题 heading 语义、主区域与 48dp 删除按钮为兄弟节点、Locale.ROOT 小写 Lazy key、删除单条后 Snackbar 可撤销恢复、底部清空历史与经 AppAlertDialog 包装的确认弹窗）、FilterChips（SearchFilterControls.kt）、结果数量 polite liveRegion 与 SearchResultList 高亮结果、空查询/加载/无结果/筛选无结果/错误 EmptyState（统一友好错误文案并带 liveRegion）与重试；隐藏结果与删除历史经带「撤销」长时 Snackbar 分派恢复；TV/键盘输入下初始焦点落到顶栏返回按钮且不主动弹 IME
  SearchFilterControls.kt: 搜索筛选芯片行（类型单选组 selectableGroup、收藏开关 Role.Switch、标签下拉芯片 48dp 触达与关闭后焦点归还触发芯片）
  SearchSortMenu.kt: 搜索结果排序入口与 DropdownMenu（文案资源化）（名称/添加时间/时长/文件大小/播放进度与升序/降序，Check 高亮当前项，48dp 触达、stateDescription，菜单关闭后焦点归还触发按钮）
  SearchResults.kt: 搜索结果列表渲染层（文案与无障碍描述资源化）；SearchResultList 以挂 focusRestorer 的 LazyColumn 展示结果并回调点击播放、收藏与隐藏，SearchResultRow 用 HighlightedText 高亮标题与位置标签中命中的查询词，保留缩略图、时长角标、续播进度条、类型/时长/续播进度等宽数字、WatchStatusBadge 与 MediaTagChips 标签、48dp 隐藏与收藏按钮
protocol: 变更时更新此头部，然后检查 CLAUDE.md
