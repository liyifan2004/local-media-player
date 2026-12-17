module: ui/about/
level: L2
parent: ../CLAUDE.md
members:
  AboutScreen.kt: 关于页；全部中文文案经 stringResource 引用 res/values/strings.xml 的 about_* 资源与 strings_settings 的打开失败提示资源（res/values-en 提供完整英文翻译，res/xml/locales_config.xml 与 Manifest localeConfig 声明 zh-CN/en）；Scaffold 设置页面 paneTitle、显式 contentWindowInsets = WindowInsets.safeDrawing 与 AppSnackbarHost；AppTopBar「关于一格」、品牌卡、软件更新卡片、隐私说明卡（typographic bullet 文本符号）、开源许可列表与挂 focusRestorer 的 LazyColumn（widthIn 限宽替代 BoxWithConstraints）、可选中复制 GitHub 仓库 URL 与单一打开按钮（LocalUriHandler 打开，失败时 Snackbar 提示并可复制仓库地址；TV/键盘输入下首次进入按 updateSettingsCardHasFocusableAction 选择初始焦点：更新卡有可聚焦操作时聚焦更新卡，否则回落聚焦 GitHub 打开按钮；更新卡传 statusFocusableWhenDisabled = false，状态恢复可聚焦时按 key 变化重新请求，以 onFocusChanged 实际焦点状态判定成功并失败 moveFocus(Next) 兜底）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
