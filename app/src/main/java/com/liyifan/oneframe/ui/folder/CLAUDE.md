module: ui/folder/
level: L2
parent: ../CLAUDE.md
members:
  FolderViewModel.kt: 观察单个导入文件夹及其条目，按当前相对路径计算直接子文件夹（名称自然序，降序时反转）与直属媒体；持有排序字段（名称/添加时间/时长/大小/观看进度）、升降序、观看状态、媒体类型与仅收藏筛选状态并即时应用，记录筛选前目录媒体数，维护路径跳转、逐级上移与 toggleFavorite 写库；持有基于 MediaSelectionPolicy 的多选集合与派生 selectionMode（toggleSelection/selectAll/clearSelection/exitSelection，切换目录或筛选时清空、排序保留），批量收藏经 setSelectedFavorite 调用 repository.setFavoriteBatch 并清空选择、发送结果消息（写库失败保留选择）；removeSelectedMedia 经 MediaSelectionPolicy.selectedMediaIds 提取媒体 id 调用 repository.removeMediaByIds，成功清空选择并提示移除/缺失数量，失败保留选择并提示重试
  FolderScreen.kt: 目录浏览页顶层编排；FolderRoute 收集 uiState 与消息 Snackbar、维护 gridMode，系统返回键优先退出多选再逐级上移；FolderScreen 组装 Scaffold 顶栏（文件夹名与媒体总数、排序 DropdownMenu、网格/列表切换；多选态切换为「已选 N 项」+ 总时长与退出按钮）、BreadcrumbBar、FilterChipsRow、加载/不存在/空目录 EmptyState 分支，持有移除所选确认弹窗本地状态并经 selectedMediaIds 计算数量，按「视图+路径+浏览选项」以 FolderScrollMemory 记忆并恢复滚动位置，委托 FolderContent 渲染内容
  FolderContent.kt: 网格（列数由 ScreenLayoutPolicy 按屏宽自适应）与列表双视图渲染 LazyVerticalGrid/LazyColumn，按文件夹段与媒体段组织 SectionHeader 与条目，dispose 时回调写回滚动位置，筛选无结果时显示「没有符合条件的媒体」EmptyState（清除筛选）
  FolderMediaItems.kt: 子文件夹网格卡/列表行与媒体网格卡/列表行的视觉与手势组件，含缩略图、时长角标、续播进度条、元信息、收藏星标（网格右上、列表尾，48dp 热区与动态描述）、长按多选 combinedClickable 与选中视觉（accent 描边 + Check 圆形标记、selected 语义）；子文件夹不参与多选
  FolderControls.kt: 排序菜单项与字段/方向文案标签、横向滚动筛选芯片行（观看/类型/收藏，ChoiceChip）、多选批量操作栏 SelectionActionBar（全选/取消全选、按选中项收藏状态切换的收藏所选/取消收藏所选、48dp 错误色 DeleteOutline 移除按钮、paneTitle 与 stateDescription 语义）、RemoveSelectedMediaDialog 移除确认弹窗（标题「移除所选媒体？」、说明仅从媒体库移除所选 N 项且不删除原始文件、取消/错误色移除按钮、liveRegion 与 stateDescription 语义）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
