module: androidTest/data/
level: L2
parent: ../CLAUDE.md
members:
  FolderOrganizationInstrumentedTest.kt: 文件夹合并到父级、按子文件夹展开、删除后重新导入恢复进度/收藏/标签仪器测试
  MigrationInstrumentedTest.kt: Room 迁移测试（手工构造 v1 数据库验证经 1→7 全链迁移保留数据、isFavorite/isHidden 默认 false、回填移除恢复账本并建立 media_items_fts 与触发器；手工构造 v5 数据库验证 5→7 迁移保留行、创建三项索引与 FTS 虚拟表及四条同步触发器，并以 ASCII 词元验证 FTS 前缀查询及插入/改标题/删除经触发器同步索引，中文词元按 MediaSearchPolicy 由仓库层 LIKE 回退负责）
  HiddenMediaInstrumentedTest.kt: 隐藏媒体数据链路测试（内存 Room 验证隐藏条目从目录/收藏/历史/搜索/全库流排除、observeHiddenItems 单独返回、批量取消隐藏恢复可见）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
