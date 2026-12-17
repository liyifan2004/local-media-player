module: ui/hidden/
level: L2
parent: ../CLAUDE.md
members:
  HiddenMediaViewModel.kt: 隐藏媒体状态持有者；注入 MediaRepository 观察 observeHiddenItems 输出 Loading/Error/List，retryLoad 重订阅；unhide 按 id 去重、unhideAll 批量恢复并比较受影响数提示部分失败；异常记录 AppLog 并转为资源化消息，消息经 Channel 一次性交付
  HiddenMediaScreen.kt: 隐藏媒体页；HiddenMediaRoute 装配 HiddenMediaViewModel 并按复数资源消费消息展示 Snackbar；HiddenMediaScreen 以 WindowInsets.safeDrawing 避让显示开孔并渲染加载/错误重试/空态（含返回设置操作，文案与从设置页进入的返回导航一致；错误态与空态容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding））/列表四态，列表容器经共享 MediaRowStackPolicy 计算紧凑标志传入 HiddenMediaRow，行经共享 MediaListRow 渲染无描边缩略图、时长角标、续播进度条、两行标题与相对路径副标题，尾部挂取消隐藏按钮（操作中禁用，紧凑时按钮移至正文下方），宽屏列表按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，全部恢复确认弹窗可见性经 rememberSaveable 保留，标题带 heading 语义并归还顶栏入口焦点，消息以 collectLatest 替换当前 Snackbar，首次焦点按状态 key 并以 onFocusChanged 实际焦点状态判定、同一 key 只请求一次（首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式），loading→错误/空态/列表切换重新聚焦并 moveFocus(Next) 兜底，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式、返回页面无焦点时回落请求且列表挂 focusRestorer 与 contentType，并通过 contentPadding 消费 Scaffold 内边距（含起止横向安全区），AppTopBar 带 paneTitle，全部恢复经 AppAlertDialog 复数确认，附空态预览
protocol: 变更时更新此头部，然后检查 CLAUDE.md
