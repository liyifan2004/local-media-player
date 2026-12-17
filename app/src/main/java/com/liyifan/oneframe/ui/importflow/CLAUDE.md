module: ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportViewModel.kt: 扫描本机媒体（ImportError 资源化扫描/导入失败消息；AppNavHost 导入结果 Snackbar 经 import_result_* 资源格式化）构建系统文件夹树，维护当前路径、互不嵌套的已选文件夹集合与 searchQuery/isSearchActive（setSearchQuery/clearSearch，切换目录或进入/返回上级时清空），并收集 repository.observeFolders 生成 importedSourcePaths 供已导入标记；ImportUiState 派生 selectedTotalSizeBytes 经 ImportSelectionPreviewPolicy 计算已选总大小；browseStateStore 在首次 loadCandidates 成功后经 ImportBrowseRestorePolicy 恢复上次浏览路径与有效勾选（仅恢复一次，不覆盖重试扫描），并在 enterDirectory/navigateUp/toggleSelection/导入清空选择后 persistBrowseState 持久化；生成导入计划并调用 MediaRepository.importFolders
  ImportScreen.kt: 导入页主体（Compose 文案经 stringResource 引用 strings_import 中英资源）；ImportRoute 权限申请/请求/永久拒绝/限制访问状态（hasPermission 视频或音频任一授权即可进入，limitedAccess 为未获视频+音频完整授权并触发限制横幅），PermissionContent 权限 EmptyState 与主/次按钮，ImportContent Scaffold 以 WindowInsets.safeDrawing 消费系统栏与 IME 内边距（内容 Column 应用并 consume innerPadding，底部汇总栏外层 imePadding 随软键盘上移且内容同步收缩），顶栏 AppTopBar、状态分支（加载/扫描失败/无媒体/正常）与 LazyColumn 索引（LimitedAccessBanner、BreadcrumbBar、CurrentFolderCard、SectionHeader 与 itemsIndexed 子文件夹/直属媒体行），仅在有选中项时装配底部汇总栏；TV/键盘输入下权限/错误/空态聚焦主按钮、浏览态聚焦内容首项，搜索展开时不抢焦点；顶栏在有媒体时提供搜索入口，搜索态顶部挂载 ImportSearchInput 并由 ImportSearchResults 展示带缩进与祖先上下文的结果行（隐藏文件夹仍保留勾选），返回键依次清空搜索词/收起搜索/返回上级；有选中项时装配底部汇总栏
  ImportComponents.kt: 导入页行组件与纯函数（已导入标记/底栏等文案资源化，folderSelectionStateDescription 保留兼容默认参数）；ImportBottomBar（已选文件夹/媒体统计与第三行「预计占用 X」总大小预览，tabular 数字）、LimitedAccessBanner、GroupedRowContainer（首/尾圆角 Surface 与分隔线）、选中变色（accentContainer）的整行 toggleable CurrentFolderCard、FolderNodeRow（48dp Checkbox 切换 + 内容区带「进入文件夹」标签进入 + 可选 importedStatus 已导入/已包含在已导入中辅助标记）、CurrentFolderCard 同标记、DirectMediaRow、ImportedFolderMarkerLabel、folderSelectionStateDescription 供单元测试
  ImportBrowseStateCodec.kt: 纯 Kotlin 浏览状态模型 ImportBrowseState 与单行转义编解码（v1|路径|数量|路径...，转义反斜杠/竖线/换行/回车，上限 500 条/单路径 4096 字符/64KB，坏数据回退空状态）及 ImportBrowseRestorePolicy.restore 按新树过滤存在路径与归一化选择
  ImportBrowseStateStore.kt: ImportBrowseStateStore 接口与 SharedPreferencesImportBrowseStateStore（文件 import_browse_state 键 browse_state，异常 runCatching 回退不影响主流程）
  ImportSearchBar.kt: 导入页搜索输入框 ImportSearchInput（占位/描述资源化）（自动聚焦单行 OutlinedTextField、持久 label「搜索要导入的文件夹」、Search 前置图标、48dp 清除按钮、ImeAction.Search）
  ImportSearchResults.kt: 导入页搜索结果渲染（标题/空态文案资源化）（LazyColumn 限定高度、搜索计数标题、按深度缩进的命中行复用 FolderNodeRow 并传入已导入标记 importedStatus、弱化祖先上下文行、无结果 EmptyState 与清除搜索）
  MediaPermissions.kt: 按系统版本返回所需媒体权限（13+ 音视频、14+ 含 READ_MEDIA_VISUAL_USER_SELECTED）；分别判断视频授权（14+ 全量或部分视频）与音频授权，任一授权即可进入扫描（hasPermission），同时导出完整授权/限制访问判断与部分视频授权判断
protocol: 变更时更新此头部，然后检查 CLAUDE.md
