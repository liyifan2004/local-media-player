module: ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportViewModel.kt: 扫描本机媒体构建系统文件夹树，维护当前路径与互不嵌套的已选文件夹集合，生成导入计划并调用 MediaRepository.importFolders
  ImportScreen.kt: 导入页；权限说明与渐变按钮、面包屑、当前文件夹整夹选择卡（颜色过渡）、子文件夹行（勾选整夹 + 点击进入）、直属媒体预览、底部已选汇总与渐变确认按钮
  MediaPermissions.kt: 按系统版本返回所需媒体权限（13+ 音视频、14+ 含 READ_MEDIA_VISUAL_USER_SELECTED）、判断授权与部分授权状态
protocol: 变更时更新此头部，然后检查 CLAUDE.md
