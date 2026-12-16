module: ui/folder/
level: L2
parent: ../CLAUDE.md
members:
  FolderViewModel.kt: 观察单个导入文件夹及其条目，按当前相对路径计算直接子文件夹（名称自然序，降序时反转）与直属媒体；持有排序字段（名称/添加时间/时长/大小/观看进度）、升降序、观看状态、媒体类型与仅收藏筛选状态并即时应用，记录筛选前目录媒体数，维护路径跳转、逐级上移与 toggleFavorite 写库
  FolderScreen.kt: 目录浏览页；AppTopBar（文件夹名、媒体总数、排序方式 DropdownMenu：字段与升/降序勾选、网格/列表切换）、子目录时显示的 BreadcrumbBar、当前目录有媒体时显示的横向滚动筛选芯片行（观看/类型/收藏，ChoiceChip）、SectionHeader、子文件夹卡/行（卡片带 borderSubtle 描边）、无外框媒体卡（缩略图 + 时长角标 + 进度条 + 元信息 + 收藏星标：网格缩略图右上、列表行尾部，48dp 热区与动态描述）、筛选无结果时的「没有符合条件的媒体」EmptyState（清除筛选）、网格列数按屏宽自适应、按「视图+路径+浏览选项」记忆并恢复滚动位置的 FolderScrollMemory、空/不存在状态 EmptyState、返回键逐级上移
protocol: 变更时更新此头部，然后检查 CLAUDE.md
