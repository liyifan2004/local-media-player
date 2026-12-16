module: localmediaplayer/（应用源码根）
level: L2
parent: ../../../../../../../CLAUDE.md
members:
  AppContainer.kt: 手动依赖注入容器，装配 Room 数据库、两个 DAO、MediaRepository 与进度写入用的应用级协程作用域
  LocalMediaPlayerApplication.kt: Application 子类，进程启动时创建唯一 AppContainer
  MainActivity.kt: 唯一 Activity，启用 edge-to-edge，装配主题与 AppNavHost
  data/CLAUDE.md: 数据层子包（Room 实体/DAO/数据库、MediaStore 扫描、仓库）
  domain/CLAUDE.md: 纯业务规则子包（模型、导入目录树、相对目录索引、续播与继续观看策略、自然排序）
  ui/CLAUDE.md: 界面层子包（导航、首页、导入、目录浏览、播放器、主题）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
