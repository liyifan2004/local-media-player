module: ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportViewModel.kt: 扫描本机媒体构建系统文件夹树，维护当前路径、互不嵌套的已选文件夹集合与 searchQuery/isSearchActive（setSearchQuery/clearSearch，切换目录或进入/返回上级时清空），并收集 repository.observeFolders 生成 importedSourcePaths 供已导入标记；ImportUiState 派生 selectedTotalSizeBytes 经 ImportSelectionPreviewPolicy 计算已选总大小；生成导入计划并调用 MediaRepository.importFolders
  ImportScreen.kt: 导入页主体；ImportRoute 权限申请/请求/永久拒绝/部分授权状态，PermissionContent 权限 EmptyState 与主/次按钮，ImportContent 顶栏 AppTopBar、状态分支（加载/扫描失败/无媒体/正常）与 LazyColumn 索引（LimitedAccessBanner、BreadcrumbBar、CurrentFolderCard、SectionHeader 与 itemsIndexed 子文件夹/直属媒体行），仅在有选中项时装配底部汇总栏；顶栏在有媒体时提供搜索入口，搜索态顶部挂载 ImportSearchInput 并由 ImportSearchResults 展示带缩进与祖先上下文的结果行（隐藏文件夹仍保留勾选），返回键依次清空搜索词/收起搜索/返回上级；有选中项时装配底部汇总栏
  ImportComponents.kt: 导入页行组件与纯函数；ImportBottomBar（已选文件夹/媒体统计与第三行「预计占用 X」总大小预览，tabular 数字）、LimitedAccessBanner、GroupedRowContainer（首/尾圆角 Surface 与分隔线）、选中变色（accentContainer）的整行 toggleable CurrentFolderCard、FolderNodeRow（48dp Checkbox 切换 + 内容区带「进入文件夹」标签进入 + 可选 importedStatus 已导入/已包含在已导入中辅助标记）、CurrentFolderCard 同标记、DirectMediaRow、ImportedFolderMarkerLabel、folderSelectionStateDescription 供单元测试
  ImportSearchBar.kt: 导入页搜索输入框 ImportSearchInput（自动聚焦单行 OutlinedTextField、Search 前置图标、48dp 清除按钮、ImeAction.Search）
  ImportSearchResults.kt: 导入页搜索结果渲染（LazyColumn 限定高度、搜索计数标题、按深度缩进的命中行复用 FolderNodeRow 并传入已导入标记 importedStatus、弱化祖先上下文行、无结果 EmptyState 与清除搜索）
  MediaPermissions.kt: 按系统版本返回所需媒体权限（13+ 音视频、14+ 含 READ_MEDIA_VISUAL_USER_SELECTED）、判断授权与部分授权状态
protocol: 变更时更新此头部，然后检查 CLAUDE.md
