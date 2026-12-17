module: test/ui/navigation/
level: L2
parent: ../CLAUDE.md
members:
  PlayerNavigationPolicyTest.kt: 导航栈策略与 AppNavHost 结构门禁（播放页打开目录按 folderId 与路径双匹配才回退复用，路径不同或不同文件夹连同旧目录与播放页替换、否则以目录替换播放页；读取上一目录 savedStateHandle 的 folder_current_path；目录进入播放页保留目录条目，防止旧播放页复活与目录重复入栈 3 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
