module: ui/folder/
level: L2
parent: ../CLAUDE.md
members:
  FolderViewModel.kt: 观察单个导入文件夹及其条目，按当前相对路径计算直接子文件夹与直属媒体（自然排序），维护路径跳转与逐级上移
  FolderScreen.kt: 目录浏览页；AppTopBar（文件夹名、媒体总数、网格/列表切换）、子目录时显示的 BreadcrumbBar、SectionHeader、子文件夹卡/行（卡片带 borderSubtle 描边）、无外框媒体卡（缩略图 + 时长角标 + 进度条 + 元信息）、网格列数按屏宽自适应、按「视图+路径」记忆并恢复滚动位置的 FolderScrollMemory、空/不存在状态 EmptyState、返回键逐级上移
protocol: 变更时更新此头部，然后检查 CLAUDE.md
