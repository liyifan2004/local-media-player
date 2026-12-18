module: test/ui/folder/
level: L2
parent: ../CLAUDE.md
members:
  FolderSelectionModeTest.kt: 多选模式显式标志与空选中状态测试（2 个用例）
  FolderRemovalUndoTest.kt: 目录页批量移除撤销纯逻辑测试（移除/缺失/恢复提示文案、可撤销快照转换、标签关联与外挂字幕/歌词关联快照按被移除条目过滤、结果默认快照、FolderMessage 文本与共享 AppUndoSnackbarMessage 映射，9 个用例）
  FolderRenameFocusReturnTest.kt: 单条重命名弹窗关闭归还实际挂载行菜单触发 requester 与旋转后按选择模式回退搜索按钮持久锚点的源码门禁（FocusRequester 透传、单条/多选触发区分与搜索按钮锚点注入，2 个用例）
  FolderTagFocusReturnTest.kt: 单条标签菜单触发 requester 透传、FolderScreen 弹层关闭经 rememberFocusReturnOnDismiss 归还焦点且无无条件移焦 effect、FolderTagDialog 可选 returnFocusRequester 与弹窗窗口 LocalFocusManager 下沉的源码门禁（2 个用例）
  FolderClickTargetFocusRingTest.kt: 子文件夹列表行、目录媒体列表行（复用共享 MediaListRow 并传递长按/点击标签，共享行接入共享焦点环）、网格媒体卡与标签行点击目标经 MutableInteractionSource + rememberAppFocusIndicationForShape 接入共享焦点环并保留 Role/onClickLabel 语义的源码门禁（1 个用例）
  FolderPreferencesTest.kt: 目录偏好编解码/默认回退测试（默认值、所有枚举往返、大小写空白、空/未知/异常值、网格解析与单键损坏保留其余键、经 AppPreferences 惰性读写与构造期不读盘源码门禁，11 个用例）
  FolderTitleRenameFeedbackTest.kt: 媒体标题重命名结果文案映射测试与 RenameMediaDialog 错误态 polite liveRegion、弹窗窗口 LocalFocusManager 下沉源码门禁（5 个用例）
  FolderPlaylistExportTest.kt: 目录播放列表导出纯函数测试（MIME 常量与来源文件夹名回退、条目过多/文件过大拒绝文案映射与不引导重试、控制器 onRejected 与目录适配层接线源码门禁，4 个用例）
  FolderPlaylistImportTest.kt: M3U 导入纯函数与流程测试（MIME/文案/解析集成/顺序映射/确认条件/摘要与 #EXTM3U 头校验、无匹配提示去 URI 术语中英文案、AppInitiatedOpenDocumentContract 与 launchAppInitiatedExternalActivity 启动守卫，11 个用例）
  FolderViewModelTest.kt: 目录 ViewModel 与展示纯规则单测（含 hiddenCount 按当前目录直属隐藏条目统计）：偏好异步调度加载源码门禁与偏好恢复持久化、当前路径写入 SavedStateHandle 供导航复用、目录浏览与子文件夹导航（openDirectory/navigateUp 与 items 仅当前目录直属媒体）、筛选排序与标签删除回落、搜索递归、多选批量收藏/隐藏/标记观看（含时长未知文案）、单条隐藏与移除复用撤销快照、隐藏/移除当前目录唯一直接媒体后停留当前目录且标题/计数/空态规则一致、移除撤销与外挂字幕/歌词关联恢复、失败保留、标题编辑与标签弹层、信息消息、hiddenCount 按当前目录直属隐藏条目统计且不误报其他目录隐藏条目（16 个用例）
  FolderDualPaneLayoutTest.kt: 展开宽度子文件夹导航双窗格纯规则与源码门禁（仅 EXPANDED ≥840dp 启用、839dp 保持单栏、FolderScreen 按展开宽度 + 当前目录有子文件夹 + 非搜索态收起双窗格并保留紧凑/中等宽度原路径、uiState.items 单一媒体数据源驱动多选队列导出与播放交接、FolderDualPane 左栏 280dp（大字号 ≥1.3× 加宽 56dp）复用面包屑/返回上级/SubfolderListRow 导航语义并调用 openDirectory、1dp borderSubtle 分隔、无选中态/Role.Tab/selectableGroup/accentContainer、currentPath 变化重置左栏滚动、多选隐藏面包屑与返回上级、右栏复用网格列表与筛选 header（右栏列表 840dp 起始对齐）且不重复叠加起始安全区、scrollKey 区分双窗格与单栏、锚点媒体 id 透传、SubfolderListRow 元信息大字号两行、分隔线两侧间距对称、有子文件夹无直属媒体展示中英文引导空态、SubfolderListRow 仅 clickable Role.Button、FolderUiState/ViewModel 无详情选中模型与 activeItems，6 个用例）
  FolderMediaItemMenuStructureTest.kt: 单条媒体菜单直出隐藏/移除（48dp 触达、移除透传触发 requester 归还焦点、隐藏复用撤销）、撤销项与进入多选顺序、危险项移除置菜单末尾带 borderSubtle 分隔线、编辑标签透传触发 requester、SelectionMarker 取 surfaceHigh、列表/网格/内容回调接线、单条移除确认弹窗单条文案与焦点归还、FolderScreen 仅聚焦成功才记录 lastRequestedKey 源码门禁（6 个用例）
  FolderPendingPlaylistImportCodecTest.kt: 待确认播放列表导入 rememberSaveable 编解码测试（空值、含分隔符与中文标题往返、损坏文本回退 null，3 个用例）
  FolderPlaylistFallbackTest.kt: M3U 导入文件名兜底匹配单测（文件名/标题二级匹配、精确 URI 不计兜底、关闭兜底、重复条目去重、未匹配标题摘要与待确认字段传递，5 个用例）
  FolderPathFallbackTest.kt: 深链初始相对路径校验单测（有效嵌套路径保留、缺失/空路径/空目录集合回落根目录，2 个用例）
  FolderAddedDateTest.kt: 列表添加日期本地化纯函数测试（时区分解、中文年月日与英文 M/D/YYYY 格式、非正时间戳回退未知，3 个用例）
  FolderScrollPolicyTest.kt: 目录滚动恢复纯规则与源码门禁（状态以 scrollKey 为输入与保存键重建并首帧落在锚点行或记忆位置、同键配置重建由 LazyState Saver 恢复、snapshotFlow 持续写回、同布局按索引与跨布局按首个可见媒体 id 锚点恢复、媒体惰性索引映射、滚动记忆往返，4 个用例）
  FolderRowLayoutPolicyTest.kt: 目录媒体列表行紧凑阈值委托共享 MediaRowStackPolicy 的纯规则与源码门禁（2 个用例）
  FolderTagDialogStructureTest.kt: 标签弹层单一 LazyColumn、无嵌套滚动/限高与保留 IME/焦点恢复、所有 Lazy item/items 声明稳定 contentType、预设芯片复用 ChoiceChip enabled 与已选媒体计数等宽数字、单条媒体独立副标题与多选三态说明中英文案门禁、新建输入行顶对齐与默认按钮高度、FolderScreen/PlayerScreen 调用点参数完整（7 个用例）
  FolderControlsStructureTest.kt: 目录筛选折叠入口与展开 Column 分组标题独占一行、FlowRow 换行 8dp 间距与收藏独立成行、多选操作栏在权重 FlowRow 内自动换行且禁止横向滚动并保留 48dp/焦点/语义、AppTextButton 内联文字按钮不覆盖 label 字号字重继承共享 labelLarge、activeFolderFilterCount 纯规则、顶栏布局结构门禁、根路径返回描述与空态通用返回上一页文案门禁、目录复用共享排序/播放队列/撤销提示组件且无私有副本、播放队列菜单仅在有目录且非加载中/失败/不存在时展示（正常空目录保留导入入口）与标记已播完/未播放常态进度确认（默认聚焦取消、liveRegion、accent 确认色、移除保留 error）门禁（默认折叠单行筛选入口与 rememberSaveable 展开状态、展开后 PlaybackFilter/MediaTypeFilter selectableGroup 带分组标题 contentDescription、面包屑/筛选摘要/筛选芯片移入 Lazy 列表 header 首项而非 topBar、MarkWatchedConfirmDialog 确认/默认聚焦取消/liveRegion 与 FolderScreen 二次确认接线、多选总时长 48dp 居中容器、空目录全隐藏态隐藏说明与前往隐藏媒体入口及 AppNavHost 接线，12 个用例）
  FolderVisualModernizationTest.kt: 目录页视觉现代化门禁（子文件夹网格卡与媒体网格卡常态无描边、shapes.large 16dp 圆角与 titleMedium 标题、图标 surfaceElevated 圆角瓦片、仅选中态 accent 边框、多按钮空态动作容器与按钮全宽等宽且单按钮紧凑居中、单按钮空态唯一救援动作在目录/搜索/收藏/历史五页统一 AppPrimaryButton、顶栏复数计数副标题传入统一 AppTopBar、目录顶栏下方 surfaceElevated extraLarge 胶囊工具栏成组容纳排序与视图切换并保持 AppSpacing.controlGap 间距、目录动态顶栏实测高度写入 AppTopBarObstruction 并重置，6 个用例）
  FolderGridTileHeightTest.kt: 子文件夹网格卡标题按 titleMedium 两行行高预留最小高度使同行卡片等高、禁用态无手写透明度、大字号计数两行预留高度、folderGridColumns 按字体倍率降列纯规则与 FolderGridContent 字体倍率接线门禁（5 个用例）
  FolderSearchStatePolicyTest.kt: 仅目录路径实际变化时收起搜索的纯规则、searchExpanded/上次路径 rememberSaveable、搜索选项行字体倍率 ≥1.3× 计数下移独占整行并允许两行省略的纯规则与源码门禁、输入模式翻转不重跑首焦/补焦、仅聚焦成功才记录 lastRequestedKey 与 PredictiveBackHandler 返回优先级源码门禁（6 个用例）
  FolderSortStateDescriptionTest.kt: 共享 AppSortMenu 排序按钮当前排序字段与方向 stateDescription 的 components_sort_* 中英资源与源码门禁（2 个用例）
  FolderPlaylistImportDialogStructureTest.kt: 超大字号折叠未匹配标题纯规则与确认弹窗限高可滚动、未匹配标题两行换行、摘要逐行资源渲染无硬编码换行且在合并语义单一 polite liveRegion 内播报的源码门禁（2 个用例）
  FullScreenImePaddingGateTest.kt: 六页全屏空态/错误态不重复叠加 safeDrawing padding 与 imePadding 的源码门禁（1 个用例）
  FolderSearchAutoFocusTest.kt: 目录搜索自动聚焦纯规则与 FolderSearchInput/FolderRoute 源码门禁（仅点击展开、未处理、空搜索词且触屏时经 requestFocusBestEffort 聚焦弹键盘、失败 moveFocusOrClear，旋转恢复与返回不弹键盘，3 个用例）
  FolderPendingPlaylistImportResetTest.kt: 待确认 M3U 导入 resetKey 变化纯规则与 rememberSaveable lastResetKey 首帧/配置重建不清空源码门禁（2 个用例）
  FolderMetaAndActionGateTest.kt: 目录媒体列表行复用共享 MediaListRow 且元信息经 FolderMediaMetaBlock 单个 FlowRow 与 MediaMetaText 合并为单行等宽文本（禁止 MetaSeparator 拆行，合并格式中英资源一致）、网格卡复用 AppMediaCard 且短信息块保留、收藏星标与更多按钮经 FolderRowActions 在堆叠/非堆叠布局固定显示且顺序/间距 AppSpacing.controlGap 8dp 不变、行尾图标色统一 textTertiary 与共享 MediaListRow shapes.small 圆角对齐的源码门禁（4 个用例）
  ScaffoldEdgeToEdgeGateTest.kt: 隐藏/收藏/目录/导入/历史五页滚动空态与错误态把 Scaffold 内边距放进滚动内容内边距、仅加载态保留居中 padding(padding)、列表经 contentPadding/bottomInset 承接底部安全区且不重复叠加 imePadding 的源码门禁（2 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
