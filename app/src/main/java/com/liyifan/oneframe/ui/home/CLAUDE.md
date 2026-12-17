module: ui/home/
level: L2
parent: ../CLAUDE.md
members:
  HomeViewModel.kt: 合并观察文件夹（新增 FolderGroupSummary 按父路径分组；mergeFoldersIntoParent/expandFolderIntoChildren 调用仓库整理并回发结果 Snackbar 消息）（HomeMessage @StringRes+args 资源化重命名/重扫结果消息，HomeScreen 解析展示）、全部条目与收藏条目，计算 FolderSummary（含最多 4 个封面条目）、HomeLibraryPolicy 排序截断的最近播放列表、收藏列表、ContinueCardState 与 totalMediaCount，处理移除文件夹、清空最近播放记录、rescanFolder 重新扫描单个导入文件夹与 renameFolder 重命名文件夹（renamingFolderId 状态、结果映射 RescanUiState.message 与 folderRenameErrorMessage）（IO 调用 MediaStoreScanner.scan + FolderRescanPolicy.buildPlan + repository.importFolders，RescanUiState 保存 scanningFolderId 与结果消息，messages 经 consumeRescanMessage 消费）
  HomeScreen.kt: 首页入口与骨架（onFolderClick 支持目录相对路径，继续观看卡可跳转媒体所在目录）（Compose 文案经 stringResource 引用 strings_home 中英资源；顶栏 48dp Link「播放网络媒体」入口打开 NetworkMediaDialog 并经 ExternalMediaHandoff 导航 player/-1）；HomeRoute 接收 onFavoritesClick 并连接清空最近播放与移除文件夹确认弹窗、重命名与重新扫描结果 Snackbar、导入结果 Snackbar；HomeScreen 文件夹区块按 HomeViewModel.folderGroups 分组渲染（多文件夹组显示 FolderGroupHeader 合并入口），网格垂直间距收紧至 8dp、文件夹标题不再追加顶部留白；组装 AppTopBar（手机宽度显示搜索/设置/导入入口，expanded 宽度仅保留网络媒体入口、主导航交给 NavigationRail，带发丝分隔线）、静态首页骨架屏加载态、HomeLibraryPolicy.visibleSections 驱动的 LazyVerticalGrid 区块顺序与空态（expanded 宽度左侧显示 HomeNavigationRail 快捷导航），并把收藏轨道「查看全部」回调传入 FavoritesRail
  HomeNavigationRail.kt: 展开宽度 NavigationRail 快捷导航（搜索/播放历史/收藏/设置/导入；NavigationRailItem 资源化标签与主题色），HomeScreen 在 expanded 宽度挂载于网格左侧
  HomeComponents.kt: 首页独立展示卡片（FolderTile 菜单新增按子文件夹展开与归入父级文件夹；FolderGroupHeader 展示分组标题与合并到父级按钮）；继续观看 Hero（高度收紧至 184dp/横屏 168dp，缩略图 + 四段黑遮罩 + 进度 + 已看/还剩 + 主按钮与下一个按钮 + 进入所在目录 FolderOpen 按钮）、自适应文件夹卡（封面比例收紧至 1.9f/宽卡 2.8f、紧凑内边距与 titleSmall，封面拼图或 FolderOpen 占位、borderSubtle 描边、更多菜单 DropdownMenu「重命名」、48dp「重新扫描更新」与移除，扫描中禁用并显示进度；文件夹标题经 FolderAliasPolicy.displayName）、FolderRescan 扫描状态、FolderCoverMosaic 四格拼图、空态 EmptyHome
  HomeRails.kt: 横向轨道与卡片；最近播放轨道（SectionHeader trailing「查看全部」与清空文本按钮、48dp 触控高度、贴屏幕边缘 horizontalBleed 滚动、168dp RecentCard）、我的收藏轨道（SectionHeader 标题计数与「查看全部」48dp 入口、目录与类型元信息、FavoriteCard 时长角标与进度条）
  HomeDialogs.kt: 二次确认与输入弹窗；清空最近播放记录 AlertDialog、移除导入文件夹 AlertDialog（显示文件夹名与媒体条目数）与 RenameFolderDialog（预填名称、自动聚焦、校验错误经 ui.folder.folderAliasErrorMessage 资源化内联展示/liveRegion、IME 提交、保存中禁用、48dp 按钮），标题与按钮文案及错误色遵循主题
  NetworkMediaDialog.kt: 网络媒体地址输入弹窗（含最近/收藏列表区：点击直接播放、48dp 星标收藏/删除、清空最近保留收藏；（必填单行 URI、自动聚焦/IME Done/实时 NetworkMediaPolicy 校验内联错误 liveRegion、取消/播放 48dp，合法后写入 ExternalMediaHandoff 回调导航）
  NetworkMediaHistory.kt: 网络媒体最近与书签纯规则/编解码（NetworkMediaEntry、NetworkMediaHistoryPolicy 置顶去重/收藏不占 10 条最近/总计 20 条/清空最近保留收藏、NetworkMediaHistoryCodec 单行转义编解码 v1|… 上限 32KB 与坏数据回退）
  NetworkMediaHistoryStore.kt: SharedPreferencesNetworkMediaHistoryStore（network_media_history/entries，runCatching 安全读写）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
