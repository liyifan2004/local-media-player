module: ui/about/
level: L2
parent: ../CLAUDE.md
members:
  AboutScreen.kt: 关于页；全部中文文案经 stringResource 引用 res/values/strings.xml 的 about_* 资源（res/values-en 提供完整英文翻译，res/xml/locales_config.xml 与 Manifest localeConfig 声明 zh-CN/en）；Scaffold 设置页面 paneTitle；AppTopBar「关于一格」、品牌卡、软件更新卡片、隐私说明卡、开源许可列表与挂 focusRestorer 的 LazyColumn、可选中复制 GitHub 仓库 URL 与单一打开按钮（LocalUriHandler 打开，失败静默不影响页面；TV/键盘输入下聚焦顶栏返回按钮）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
