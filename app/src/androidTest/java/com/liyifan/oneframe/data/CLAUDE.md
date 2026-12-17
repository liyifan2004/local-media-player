module: androidTest/data/
level: L2
parent: ../CLAUDE.md
members:
  FolderOrganizationInstrumentedTest.kt: 文件夹合并到父级、按子文件夹展开、删除后重新导入恢复进度/收藏/标签仪器测试
  MigrationInstrumentedTest.kt: Room v1→v4 全链迁移测试（手工构造 v1 数据库验证数据保留与 isFavorite/isHidden 默认 false）
  HiddenMediaInstrumentedTest.kt: 隐藏媒体数据链路测试（内存 Room 验证隐藏条目从目录/收藏/历史/搜索/全库流排除、observeHiddenItems 单独返回、批量取消隐藏恢复可见）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
