module: data/
level: L2
parent: ../CLAUDE.md
members:
  MediaType.kt: 媒体类型枚举 VIDEO / AUDIO，由 MediaTypeConverter 以字符串存库
  MediaCandidate.kt: 扫描结果值对象 MediaCandidate 与导入计数 ImportResult
  MediaItemEntity.kt: media_items 表实体（uri 唯一索引），保存元数据、positionMs 续播进度与 lastPlayedAt
  MediaItemDao.kt: Room DAO，提供媒体库 Flow 查询、IGNORE 策略批量插入、进度更新、按 id 删除
  MediaLibraryDatabase.kt: Room 单例数据库 local_media_library.db（version 1，schema 导出到 app/schemas）与 MediaTypeConverter
  MediaStoreScanner.kt: 在 IO 线程查询系统 MediaStore 的 Video/Audio 集合，兼容 API 26-28 与 29+ 的列差异，按修改时间倒序返回
  MediaRepository.kt: data 层唯一对外入口；去重导入、立即/后台保存进度（应用级作用域）、删除
protocol: 变更时更新此头部，然后检查 CLAUDE.md
