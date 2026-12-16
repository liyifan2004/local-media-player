module: localmediaplayer/（应用源码根）
level: L2
parent: ../../../../../CLAUDE.md
members:
  AppContainer.kt: 手动依赖注入容器，装配 Room 数据库、MediaRepository 与进度写入用的应用级协程作用域
  LocalMediaPlayerApplication.kt: Application 子类，进程启动时创建唯一 AppContainer
  MainActivity.kt: 唯一 Activity，启用 edge-to-edge，装配主题与 AppNavHost
  data/CLAUDE.md: 数据层子包（Room、MediaStore 扫描、仓库）
  domain/CLAUDE.md: 纯业务规则子包（续播策略）
  ui/CLAUDE.md: 界面层子包（导航、媒体库、导入、播放器、主题）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
