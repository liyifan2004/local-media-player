module: ui/search/
level: L2
parent: ../CLAUDE.md
members:
  SearchViewModel.kt: 接收查询（SearchError/SearchMessage 资源化错误、收藏失败与隐藏结果提示，异常 detail 原样保留）并按 200ms 防抖调用 MediaRepository.searchItems（空查询不查库），观察文件夹名称生成位置标签，按 MediaSearchFilter（含 FAVORITES）与 favoritesOnly/selectedTagId 标签筛选（观察 observeTagSummaries 与 observeMediaTagPairs，标签删除自动回落 null）在内存中组合筛选并按标题自然序排序，维护 Idle/Loading/Results/Error 阶段并隔离取消与过期查询回写；sortField/sortDirection 默认名称自然升序，提供 setSortField/setSortDirection/toggleSortDirection 在内存中对筛选后结果重排；定义 SearchHistoryStore 与 SharedPreferencesSearchHistoryStore（键 search_history，转义文本编解码），搜索成功后经 MediaSearchPolicy 记录最近搜索（置顶、大小写不敏感去重、最多 10 条），支持选择历史立即搜索、删除单条、清空历史；乐观切换结果收藏并调用 repository.setFavorite，写库失败回滚并输出消息；hideResult 写 isHidden 并即时移除结果
  SearchScreen.kt: 搜索页（Compose 文案经 stringResource 引用 strings_search 中英资源）；Scaffold 以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距（内容 Column 应用并 consume innerPadding，空查询/无结果/错误 StateMessage 可纵向滚动，键盘弹出时列表与空态收缩到键盘上方可滚动到全部内容）；AppTopBar（标题「搜索」与返回）+ 自动聚焦 OutlinedTextField 搜索框（清除按钮、IME 搜索动作）、空查询且历史非空时的「最近搜索」列表（每行点击立即搜索、48dp 删除按钮、底部清空历史与确认 AlertDialog）、FilterChips（SearchFilterControls.kt）横向筛选分段（全部/视频/音频/未看完/仅收藏 与标签下拉：全部标签/名称+媒体数/Check 高亮，无标签隐藏）、结果列表委托 SearchResultList 并传入当前规范化查询词、空查询提示、DelayedLoadingIndicator 加载、无结果与筛选无结果救援 EmptyState（清除搜索/查看全部）、错误 EmptyState 与重试、收藏失败 Snackbar；TV/键盘输入下初始焦点落到顶栏返回按钮且不主动弹 IME（输入框自动聚焦与键盘仅非 TV）
  SearchSortMenu.kt: 搜索结果排序入口与 DropdownMenu（文案资源化）（名称/添加时间/时长/文件大小/观看进度与升序/降序，Check 高亮当前项，48dp 触达与 stateDescription）
  SearchResults.kt: 搜索结果列表渲染层（文案与无障碍描述资源化）；SearchResultList 以 LazyColumn 展示结果并回调点击播放、收藏与隐藏，SearchResultRow 用 HighlightedText 高亮标题与位置标签中命中的查询词，保留缩略图、时长角标、续播进度条、类型/时长/续播进度等宽数字、WatchStatusBadge（传入 lastPlayedAt 统一自然播完归零状态） 观看状态与 MediaTagChips 标签、48dp VisibilityOff 隐藏按钮与 48dp Star/StarBorder 收藏按钮
protocol: 变更时更新此头部，然后检查 CLAUDE.md
