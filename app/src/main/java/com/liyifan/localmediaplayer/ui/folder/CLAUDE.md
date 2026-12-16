module: ui/folder/
level: L2
parent: ../CLAUDE.md
members:
  FolderViewModel.kt: 观察单个导入文件夹及其条目，按当前相对路径计算直接子文件夹与直属媒体（自然排序），维护路径跳转与逐级上移
  FolderScreen.kt: 目录浏览页；面包屑（相对导入文件夹的路径可点任意层级）、子文件夹卡片、带缩略图与续播进度的媒体卡片，网格列数按屏宽自适应、支持列表视图切换、空目录与不存在状态、返回键逐级上移
protocol: 变更时更新此头部，然后检查 CLAUDE.md
