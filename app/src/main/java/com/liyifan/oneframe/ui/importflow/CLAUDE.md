module: ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportViewModel.kt: 扫描本机媒体构建系统文件夹树，维护当前路径与互不嵌套的已选文件夹集合，生成导入计划并调用 MediaRepository.importFolders
  ImportScreen.kt: 导入页；权限 EmptyState 与主/次按钮、顶栏 AppTopBar、子目录 BreadcrumbBar、选中变色（accentContainer）的整行 toggleable 当前文件夹卡、外层 LazyColumn itemsIndexed 虚拟化的分组子文件夹行（首/尾圆角 Surface + 48dp Checkbox 切换 + 内容区带「进入文件夹」标签进入）与直属媒体行、仅在有选中项时出现的底部汇总栏与主按钮
  MediaPermissions.kt: 按系统版本返回所需媒体权限（13+ 音视频、14+ 含 READ_MEDIA_VISUAL_USER_SELECTED）、判断授权与部分授权状态
protocol: 变更时更新此头部，然后检查 CLAUDE.md
