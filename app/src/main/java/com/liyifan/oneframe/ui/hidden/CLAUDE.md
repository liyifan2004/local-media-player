module: ui/hidden/
level: L2
parent: ../CLAUDE.md
members:
  HiddenMediaScreen.kt: 隐藏管理页（AppTopBar「隐藏的媒体」与有隐藏项时的「全部恢复」动作；加载中展示 DelayedLoadingIndicator；empty/list 观察 LocalMediaRepository.observeHiddenItems；单条取消隐藏与批量恢复共享忙碌保护，全部恢复经 AppAlertDialog 确认后执行并在部分失败时提示数量；单条按钮 heightIn 最小 48dp；空态说明覆盖多选/搜索/历史/收藏隐藏来源；paneTitle；列表挂 focusRestorer；TV/键盘输入下空态聚焦顶栏返回按钮、列表聚焦首个取消隐藏按钮）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
