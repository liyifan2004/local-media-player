module: ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportViewModel.kt: 扫描本机媒体、按 folderKey 分组、维护勾选集合与导入状态，调用 MediaRepository 导入
  ImportScreen.kt: 导入页；权限说明与申请（含跳系统设置）、加载/错误/空态、按文件夹折叠列表（整夹勾选/单文件勾选/全选）、底部确认导入按钮
  MediaPermissions.kt: 按系统版本返回所需媒体权限、判断授权状态，提供 Context.findActivity 扩展
protocol: 变更时更新此头部，然后检查 CLAUDE.md
