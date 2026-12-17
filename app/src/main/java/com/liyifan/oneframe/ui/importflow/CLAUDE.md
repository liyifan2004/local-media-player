module: ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportViewModel.kt: 扫描本机媒体以本地化根目录名构建目录树（MediaStore 扫描在 ioDispatcher，MediaFolderTree.build、ImportBrowseRestorePolicy.restoreWithReport 与 MediaFolderTree.planImport 在注入 computationDispatcher 执行），维护路径/搜索/互不嵌套选择与已导入标记；loadCandidates(force) 在已有目录树时跳过重复扫描、手动刷新强制重扫，扫描中 force 取消当前扫描重启并以代际防止过期回写；搜索词写入 SavedStateHandle 支持进程重建，进入/返回目录保留搜索词并暂时隐藏结果（searchResultsVisible），输入变更或提交搜索后恢复；取消扫描（cancelScan）保留已有目录树并写 ScanCancelled 提示与 scanCancelled 标记；首次扫描经 restoreWithReport 恢复并提示失效选择；浏览状态加载与合并写盘在 IO 线程、扫描在 IO 线程；导入经应用级作用域执行、终态消费后移除已导入路径，同一会话写入可观察 completedImportResult 供当前 ImportRoute（配置重建后）消费并返回首页，离开场景写 pendingNotice；withImportSucceeded/withImportFailed/decideScanStart 为可测纯规则
  ImportScreen.kt: 导入页主体（正文错误行/搜索输入/搜索结果/列表 contentPadding 与底栏均叠加 Scaffold 起止横向安全区）；ImportRoute 处理权限与「选择更多视频」重申请（主浏览与搜索横幅均传入）、权限选择器返回或恢复时权限变化强制 loadCandidates(force=true) 重扫、限制横幅、永久拒绝持久化与主按钮切换、pendingNotice 先消费再展示、completedImportResult 由当前组合消费后携带来源路径回传首页；首次取消扫描显示中性取消态与重新扫描主按钮，已有目录树扫描失败在内容区常驻错误与重试，顶栏刷新强制扫描，面包屑/搜索根名本地化，搜索关闭焦点归还仅 TV/键盘触发，业务 key（currentPath）变化时重新请求首项焦点并滚到列表首项，返回页面无焦点时回落请求；PermissionContent/ImportContent 经 snackbarHost 槽位；paneTitle、搜索关闭焦点归还、切换目录保留搜索展开、已导入标记 O(段数) 判定、底栏导入按钮焦点接入、列表 contentType、扫描态取消按钮与扫描失败主按钮重试、顶部内边距与列表底部 innerPadding 消费 Scaffold 内边距；结果文案委托 ImportMessages
  ImportComponents.kt: 导入页行组件（GroupedRowContainer 以 drawWithContent 整组仅绘制一条外框与单一缩进分隔线，FolderNodeRow 复选框与进入区域间插入 8dp 间距，DirectMediaRow 作为非交互行位于统一外框内不再产生独立描边双线）：ImportBottomBar（已选摘要与复数预览、清单入口、导入按钮焦点修饰符）、LimitedAccessBanner（可选择更多视频与去设置）、GroupedRowContainer、CurrentFolderCard（当前文件夹名称与状态允许两行）、FolderNodeRow（名称与元信息允许两行、enabled、复选框语义且统一 appCheckboxColors、不重复 stateDescription、选中描边取 SelectionBorderWidth、内联图标）、DirectMediaRow、ImportedFolderMarkerLabel、folderSelectionStateDescription、importedFolderStatus/normalizeImportedFolderPaths 纯规则
  ImportBrowseStateCodec.kt: 纯 Kotlin 浏览状态模型、单行转义编解码（上限 500 条/单路径 4096/64KB，坏数据回退）与 ImportBrowseRestorePolicy.restore/restoreWithReport
  ImportBrowseStateStore.kt: ImportBrowseStateStore 接口与 SharedPreferencesImportBrowseStateStore（文件 import_browse_state 键 browse_state）
  ImportSearchBar.kt: 导入页搜索输入框（AppOutlinedTextField、enabled、触屏下一帧重试聚焦、TV/键盘不自动聚焦且 Back/Escape 释放焦点、AppFocusIconButton 清除按钮、持久 label、ImeAction.Search）
  ImportSearchResults.kt: 导入页搜索结果：每个命中文件夹独立卡片并按传入的本地化根名展示从存储根到该文件夹的完整路径，祖先上下文行保留导出；已导入判定 O(段数)；限制访问横幅转发选择更多视频；计数与无结果空态 liveRegion、底部 innerPadding 支持滚到系统栏后；无结果主按钮清除搜索
  ImportMessages.kt: 导入汇总与一次性通知文案格式化（formatImportSummary/formatImportNotice）：按复数资源本地化数量并处理全已导入、失效选择与取消扫描提示，供 AppNavHost 与 ImportRoute 共用
  MediaPermissions.kt: 按系统版本返回所需媒体权限；区分视频/音频授权、hasAccessForMediaType 按媒体类型判断与限制访问判断
protocol: 变更时更新此头部，然后检查 CLAUDE.md
