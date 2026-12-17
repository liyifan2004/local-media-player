module: ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportViewModel.kt: 扫描本机媒体构建目录树，维护路径/搜索/互不嵌套选择与已导入标记；首次扫描经 restoreWithReport 恢复并提示失效选择；浏览状态加载与合并写盘在 IO 线程、扫描在 IO 线程；导入经应用级作用域执行、终态消费后移除已导入路径并回调或写 pendingNotice
  ImportScreen.kt: 导入页主体；ImportRoute 处理权限、限制横幅、永久拒绝持久化与主按钮切换、pendingNotice 先消费再展示、导入来源路径随汇总回传；PermissionContent/ImportContent 经 snackbarHost 槽位；paneTitle、搜索关闭焦点归还、已导入标记 O(段数) 判定、底栏导入按钮焦点接入、列表 contentType、扫描失败主按钮重试；导出 formatImportSummary 供首页复用
  ImportComponents.kt: 导入页行组件：ImportBottomBar（已选摘要、清单入口、导入按钮焦点修饰符）、LimitedAccessBanner、GroupedRowContainer、CurrentFolderCard、FolderNodeRow（enabled、复选框语义、内联图标）、DirectMediaRow、ImportedFolderMarkerLabel、folderSelectionStateDescription、importedFolderStatus/normalizeImportedFolderPaths 纯规则
  ImportBrowseStateCodec.kt: 纯 Kotlin 浏览状态模型、单行转义编解码（上限 500 条/单路径 4096/64KB，坏数据回退）与 ImportBrowseRestorePolicy.restore/restoreWithReport
  ImportBrowseStateStore.kt: ImportBrowseStateStore 接口与 SharedPreferencesImportBrowseStateStore（文件 import_browse_state 键 browse_state）
  ImportSearchBar.kt: 导入页搜索输入框（enabled、触屏下一帧重试聚焦、TV/键盘不自动聚焦且 Back/Escape 释放焦点、AppFocusIconButton 清除按钮、持久 label、ImeAction.Search）
  ImportSearchResults.kt: 导入页搜索结果：每个命中文件夹独立卡片并展示从存储根到该文件夹的完整路径，祖先上下文行保留导出；已导入判定 O(段数)；计数与无结果空态 liveRegion；无结果主按钮清除搜索
  MediaPermissions.kt: 按系统版本返回所需媒体权限；区分视频/音频授权与限制访问判断
protocol: 变更时更新此头部，然后检查 CLAUDE.md
