module: ui/hidden/
level: L2
parent: ../CLAUDE.md
members:
  HiddenMediaScreen.kt: 隐藏管理页（AppTopBar「隐藏的媒体」与有隐藏项时的「全部恢复」动作；观察 LocalMediaRepository.observeHiddenItems 列表展示缩略图/标题/时长或路径与 48dp「取消隐藏」按钮，点击写回 isHidden=false 并 Snackbar 中英提示；onUnhideAll 经 setHiddenBatch 批量恢复全部并 Snackbar 提示数量；空态 EmptyState；仓库缺失显示空态（列表 LazyColumn 挂 focusRestorer；TV/键盘输入下空态聚焦顶栏返回按钮、列表聚焦首个取消隐藏按钮））
protocol: 变更时更新此头部，然后检查 CLAUDE.md
