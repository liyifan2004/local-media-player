module: test/ui/importflow/
level: L2
parent: ../CLAUDE.md
members:
  ImportScreenSemanticsTest.kt: 导入页文件夹行无障碍状态描述映射测试（未选中/已选中/已包含在上级文件夹中 3 个用例）
  ImportBrowseStateCodecTest.kt: 导入浏览状态编解码测试：round-trip、根路径与勾选、特殊字符转义、坏数据回退、500 条/64KB 截断与去重（10 个用例）
  ImportBrowseRestorePolicyTest.kt: 导入浏览状态恢复纯规则测试：路径缺失回落根、部分失效丢弃、父子归一化与根目录选择（7 个用例）
protocol: 变更时更新此头部，然后检查 CLAUDE.md
