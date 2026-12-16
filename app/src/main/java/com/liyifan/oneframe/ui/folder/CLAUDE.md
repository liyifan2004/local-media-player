module: ui/folder/
level: L2
parent: ../CLAUDE.md
members:
  FolderViewModel.kt: 观察单个导入文件夹及其条目，按当前相对路径计算直接子文件夹（名称自然序，降序时反转）与直属媒体；持有排序字段（名称/添加时间/时长/大小/观看进度）、升降序、观看状态、媒体类型与仅收藏筛选状态并即时应用，记录筛选前目录媒体数，维护路径跳转、逐级上移与 toggleFavorite 写库；持有基于 MediaSelectionPolicy 的多选集合与派生 selectionMode（toggleSelection/selectAll/clearSelection/exitSelection，切换目录或筛选时清空、排序保留），批量收藏经 setSelectedFavorite 调用 repository.setFavoriteBatch 并清空选择、发送结果消息（写库失败保留选择）
  FolderScreen.kt: 目录浏览页；AppTopBar（文件夹名、媒体总数、排序方式 DropdownMenu：字段与升/降序勾选、网格/列表切换）、子目录时显示的 BreadcrumbBar、当前目录有媒体时显示的横向滚动筛选芯片行（观看/类型/收藏，ChoiceChip）、SectionHeader、子文件夹卡/行（卡片带 borderSubtle 描边）、无外框媒体卡（缩略图 + 时长角标 + 进度条 + 元信息 + 收藏星标：网格缩略图右上、列表行尾部，48dp 热区与动态描述）、媒体卡/列表行长按多选（combinedClickable，子文件夹不参与，星标不触发选择）与选中视觉（accent 描边 + 左上/左侧 Check 圆形标记，selected 语义）、多选顶栏（「已选 N 项」+ 总时长、关闭退出按钮）与 SelectionActionBar（全选/取消全选、按选中项收藏状态切换的收藏所选/取消收藏所选、paneTitle 语义）、批量结果 Snackbar、筛选无结果时的「没有符合条件的媒体」EmptyState（清除筛选）、网格列数按屏宽自适应、按「视图+路径+浏览选项」记忆并恢复滚动位置的 FolderScrollMemory、空/不存在状态 EmptyState、系统返回键优先退出多选再逐级上移
protocol: 变更时更新此头部，然后检查 CLAUDE.md
