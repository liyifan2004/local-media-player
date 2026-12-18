module: ui/about/
level: L2
parent: ../CLAUDE.md
members:
  AboutScreen.kt: 关于页；全部中文文案经 stringResource 引用 res/values/strings.xml 的 about_* 资源与 strings_settings 的打开失败提示资源（res/values-en 提供完整英文翻译，res/xml/locales_config.xml 与 Manifest localeConfig 声明 zh-CN/en）；Scaffold 设置页面 paneTitle、onFocusChanged 记录页面实际焦点状态、显式 contentWindowInsets = WindowInsets.safeDrawing 与 AppSnackbarHost；AppTopBar「关于一格」、无容器品牌区（居中留白、Canvas 绘制 accent 圆角方形底上的 onAccent 圆角描边框与播放三角品牌标记、品牌名与标语，版本信息由更新卡承载不再重复展示）、软件更新卡片、隐私说明（SectionHeader 下分「本机数据」与「网络与追踪」两组，PrivacyGroup 组标题 titleSmall 且带 heading 语义，条目 typographic bullet bodyMedium）、开源许可列表与 GitHub 仓库段（borderSubtle 发丝分隔线、可选中复制 URL 与单一打开按钮，LocalUriHandler 打开失败时 Snackbar 提示并可复制仓库地址）及挂 focusRestorer 的 LazyColumn（每项声明稳定 contentType，AppSpacing.blockGap 区块间距、widthIn 限宽替代 BoxWithConstraints）；TV/键盘输入下首屏初始焦点与 LifecycleResume 无焦点补焦目标恒为首屏始终可见的更新卡（显式传 statusFocusableWhenDisabled = true 保留状态行焦点入口并挂 initialFocusGroup，以 onFocusChanged 实际更新卡焦点状态判定成功、失败重试一次并 moveFocus(Next) 兜底，lastRequestedKey 记忆请求，不再回退未组合的 GitHub 按钮）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
