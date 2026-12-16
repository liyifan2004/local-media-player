module: ui/hidden/
level: L2
parent: ../CLAUDE.md
members:
  HiddenMediaScreen.kt: 隐藏管理页（AppTopBar「隐藏的媒体」；观察 LocalMediaRepository.observeHiddenItems 列表展示缩略图/标题/时长或路径与 48dp「取消隐藏」按钮，点击写回 isHidden=false 并 Snackbar 中英提示；空态 EmptyState；仓库缺失显示空态）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
