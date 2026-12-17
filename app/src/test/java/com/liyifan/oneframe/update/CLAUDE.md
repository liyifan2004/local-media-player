module: test/update/
level: L2
parent: ../../../../../../../../CLAUDE.md
members:
  UpdateVerificationTest.kt: 下载地址白名单（HTTPS、github.com、githubusercontent 子域、伪造域名与非法协议）、SHA-256 已知向量与更新目录路径边界测试（7 个用例）
  UpdateManualSkipPolicyTest.kt: 手动检查清除忽略版本、自动检查尊重同版本忽略与新版本清除忽略规则测试（3 个用例）
  UpdatePromptPolicyTest.kt: 更新弹窗可见性（空就绪版本、暂缓、稍后版本、忽略版本、新版本覆盖忽略）与发现新版本提示规则（7 个用例），以及下载进度回调节流阈值（2 个用例）
UpdatePromptPolicyTest 新增 UpdateErrorKindTest（27 种错误类型独立资源映射与错误字段写入清除，2 个用例）、UpdateGlobalBannerPolicyTest（全局提示条状态解析，3 个用例）与 UpdateContentRangeParseTest（Content-Range 总长解析，1 个用例）。
  GitHubReleaseSourceTest.kt: GitHub Release 302 Location 纯解析测试（绝对/相对地址、URL 编码标签、查询片段裁剪、无/空 tag 返回 null、资产与发布页地址、tag 规范化，5 个用例）
  UpdatePromptDecisionMatrixTest.kt: 更新提示决策矩阵测试：弹窗可见性全组合、手动检查清除忽略与自动检查保留/清除、发现提示矩阵、全局提示条优先级（离线/就绪挂起/权限缺失/错误/下载/等待 Wi-Fi/检查中/忽略）、新版本覆盖忽略（8 个用例）
  UpdateDownloaderRulesTest.kt: 下载器纯规则边界测试：进度回调节流时间/字节阈值与累计差值、Content-Range 总长解析合法与异常头（2 个用例）
  UpdateInstallPolicyTest.kt: 待安装 APK 校验与检查错误归类测试：缺失/越界/合法 APK 判定、网络类检查异常可重试与未知异常不重试、空消息 detailKind 回落（6 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
