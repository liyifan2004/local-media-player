module: ui/hidden/
level: L2
parent: ../CLAUDE.md
members:
  HiddenMediaViewModel.kt: 隐藏媒体状态持有者；注入 MediaRepository 观察 observeHiddenItems 输出 Loading/Error/List，retryLoad 重订阅；unhide 按 id 去重、unhideAll 批量恢复并比较受影响数提示部分失败；异常记录 AppLog 并转为资源化消息，消息经 Channel 一次性交付
  HiddenMediaScreen.kt: 隐藏媒体页；HiddenMediaRoute 装配 HiddenMediaViewModel 并按复数资源消费消息展示 Snackbar；HiddenMediaScreen 以 WindowInsets.safeDrawing 避让显示开孔并渲染加载/错误重试/空态（含返回设置操作，文案与从设置页进入的返回导航一致；错误态与空态容器可滚动，底部/IME 安全区由 Scaffold safeDrawing 内边距单次提供（不叠加 imePadding））/列表四态，行采用无卡片平铺行（AppList 112×63 缩略图与行内边距，与搜索/历史/收藏一致），窄宽（低于约 308dp）或大字号时操作移至正文下方，宽屏列表按 ScreenLayoutPolicy.contentMaxWidthDp 限宽居中，全部恢复确认弹窗可见性经 rememberSaveable 保留，标题带 heading 语义并归还顶栏入口焦点，消息以 collectLatest 替换当前 Snackbar，操作忙碌时禁用取消隐藏与全部恢复，首次焦点按状态 key 并以 onFocusChanged 实际焦点状态判定、同一 key 只请求一次（首焦 LaunchedEffect 仅以 isReady/key 为键并经 rememberUpdatedState 读取输入模式），loading→错误/空态/列表切换重新聚焦并 moveFocus(Next) 兜底，LifecycleResume 以状态 key 注册并经 rememberUpdatedState 读取输入模式、返回页面无焦点时回落请求且列表挂 focusRestorer 与 contentType；页面容器经 shouldStackHiddenRowActions 计算行紧凑标志传入行，行内不逐行 BoxWithConstraints；时长使用等宽数字，并通过 contentPadding 消费 Scaffold 内边距（含起止横向安全区），AppTopBar 带 paneTitle，全部恢复经 AppAlertDialog 复数确认，附空态预览
protocol: 变更时更新此头部，然后检查 CLAUDE.md
