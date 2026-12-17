module: test/update/
level: L2
parent: ../../../../../../../../CLAUDE.md
members:
  UpdateVerificationTest.kt: 下载地址白名单（HTTPS、github.com、githubusercontent 子域、伪造域名与非法协议）、SHA-256 已知向量与更新目录路径边界测试（7 个用例）
  UpdatePromptPolicyTest.kt: 更新弹窗可见性（空就绪版本、暂缓、稍后版本、忽略版本、新版本覆盖忽略）与发现新版本提示规则（7 个用例），以及下载进度回调节流阈值（2 个用例）
UpdatePromptPolicyTest 新增 UpdateErrorKindTest（27 种错误类型独立资源映射与错误字段写入清除，2 个用例）、UpdateGlobalBannerPolicyTest（全局提示条状态解析，3 个用例）与 UpdateContentRangeParseTest（Content-Range 总长解析，1 个用例）。
protocol: 变更时更新此头部，然后检查 CLAUDE.md
