module: ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportViewModel.kt: 扫描本机媒体构建目录树，维护路径/搜索/互不嵌套选择与已导入标记；首次扫描经 restoreWithReport 恢复并提示失效选择数量（ImportNotice.DroppedSelections）；loadCandidates 显式重抛 CancellationException，扫描/导入中忽略进入目录、选择与搜索；导入经应用级作用域执行、终态消费后仅移除已导入路径并回调或写 pendingNotice
  ImportScreen.kt: 导入页主体；ImportRoute 处理权限（任一授权进入、限制横幅、权限级别变化触发重扫、永久拒绝持久化、拒绝后软/永久说明与「暂不授权，返回媒体库」、永久拒绝主按钮变打开系统设置），pendingNotice 先消费再展示；ImportContent 顶栏返回仅层级返回、paneTitle、关闭搜索焦点归还、扫描中禁用刷新并播报，底栏传递已选文件夹名与清单弹窗（可逐项移除），导入中禁用勾选/进入/搜索，扫描失败空态错误图标 + 主按钮重试
  ImportComponents.kt: 导入页行组件：ImportBottomBar（已选文件夹/媒体/大小与已选名称预览、查看或移除入口）、LimitedAccessBanner、GroupedRowContainer、CurrentFolderCard/FolderNodeRow（enabled 控制、FolderNodeRow 复选框带文件夹名 contentDescription 与 stateDescription）、DirectMediaRow、ImportedFolderMarkerLabel、folderSelectionStateDescription
  ImportBrowseStateCodec.kt: 纯 Kotlin 浏览状态模型、单行转义编解码（上限 500 条/单路径 4096/64KB，坏数据回退）与 ImportBrowseRestorePolicy.restore/restoreWithReport（过滤失效路径、归一化选择并返回失效选择数量）
  ImportBrowseStateStore.kt: ImportBrowseStateStore 接口与 SharedPreferencesImportBrowseStateStore（文件 import_browse_state 键 browse_state，异常 runCatching 回退不影响主流程）
  ImportSearchBar.kt: 导入页搜索输入框 ImportSearchInput（enabled 禁用态、占位/描述资源化、触屏自动聚焦并弹软键盘、TV/键盘不自动聚焦且 Back/Escape 释放焦点、持久 label、Search 前置图标、48dp 清除按钮带「清除搜索词」描述、ImeAction.Search）
  ImportSearchResults.kt: 导入页搜索结果渲染：限定高度 LazyColumn、搜索计数与无结果空态挂 polite liveRegion、命中行复用 FolderNodeRow 并传 enabled、祖先上下文行、无结果 EmptyState 主按钮清除搜索
  MediaPermissions.kt: 按系统版本返回所需媒体权限（13+ 音视频、14+ 含 READ_MEDIA_VISUAL_USER_SELECTED）；分别判断视频授权（14+ 全量或部分视频）与音频授权，任一授权即可进入扫描（hasPermission），同时导出完整授权/限制访问判断与部分视频授权判断
protocol: 变更时更新此头部，然后检查 CLAUDE.md
