module: androidTest/data/
level: L2
parent: ../CLAUDE.md
members:
  FolderOrganizationInstrumentedTest.kt: 文件夹合并到父级、按子文件夹展开、删除后重新导入恢复进度/收藏/标签仪器测试
  MigrationInstrumentedTest.kt: Room 迁移测试（手工构造 v1 数据库验证经 1→6 全链迁移保留数据、isFavorite/isHidden 默认 false 与回填移除恢复账本；手工构造 v5 数据库验证 5→6 迁移保留行并创建 index_last_played_at、index_is_favorite、index_is_hidden 及对应列）
  HiddenMediaInstrumentedTest.kt: 隐藏媒体数据链路测试（内存 Room 验证隐藏条目从目录/收藏/历史/搜索/全库流排除、observeHiddenItems 单独返回、批量取消隐藏恢复可见）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
