module: ui/about/
level: L2
parent: ../CLAUDE.md
members:
  AboutScreen.kt: 关于页；全部中文文案经 stringResource 引用 res/values/strings.xml 的 about_* 资源（res/values-en 提供完整英文翻译，res/xml/locales_config.xml 与 Manifest localeConfig 声明 zh-CN/en）；AppTopBar「关于一格」、品牌卡（72dp accentContainer 圆底 + 44dp 主题着色 ic_launcher_monochrome 品牌标记、应用名、BuildConfig.VERSION_NAME、离线本地优先定位）、软件更新卡片（注入 LocalUpdateManager 时显示 UpdateSettingsCard 检查更新与当前版本）、隐私说明卡、开源许可列表与 LazyColumn 挂 focusRestorer、可选中复制 GitHub 仓库 URL 文本与单一可聚焦「在浏览器中打开 GitHub 仓库」次按钮（LocalUriHandler 打开，失败静默不影响页面；TV/键盘输入下聚焦顶栏返回按钮）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
