project: oneframe-player（一格 OneFrame Player） - Android / Android TV 本地音视频播放器，将系统文件夹按原层级导入媒体库并浏览、播放、续播
stack: Kotlin 2.4.21 + Jetpack Compose (Material3, BOM 2026.06.00) + Media3 ExoPlayer 1.11.1（含 HLS/DASH 扩展） + Room 2.8.5 (KSP) + SharedPreferences 设置 + 前台播放服务 + WorkManager 2.12.0 自动更新（GitHub Releases） + Jetpack WindowManager 1.5.1（FoldingFeature 折叠屏姿态） + 九套自建浅深主题（Zinc / 暖纸 / 墨色 / 莓果） + Gradle 8.14.9 + AGP 8.13.2 (compileSdk 36 / targetSdk 36 / minSdk 26)
directory:
  app/: Android 应用模块（build.gradle.kts、schemas/ Room 迁移基线、src/main、src/test、src/androidTest）
  app/src/main/java/com/liyifan/oneframe/: 应用源码根（3 个根文件 + 9 个子包：data/、domain/、playback/、recording/、system/、ui/、update/、util/、widget/）
  docs/: 架构说明、设计系统、功能账簿与发布流程文档
  scripts/: 发布脚本 release.sh（递增 versionCode 与 libs.versions.toml 的 appVersionName、构建签名 APK、推送 tag 与 GitHub Release）与覆盖率棘轮 coverage-ratchet.py（按包比较行覆盖率与基线）
  scripts/dev/: 开发辅助脚本 gen-test-media.sh（用 ffmpeg 生成多文件夹、多视频、多音频、多种比例的重度测试素材）
  macrobenchmark/: Macrobenchmark 测试模块（com.android.test，冷启动与列表滚动基准，目标 :app 的 benchmark 变体）
  gradle/: 版本目录 libs.versions.toml 与 Gradle Wrapper
config:
  .editorconfig: ktlint 规则配置（IntelliJ 代码风格；行宽、属性命名与文件名规则因 L3 单行长注释、设计令牌大驼峰与模块职责命名停用）
  config/detekt/: detekt 规则配置 detekt.yml 与存量问题基线 baseline.xml（门禁只拦截新增问题）
  docs/backlog/audits/coverage-baseline.json: Kover 按包行覆盖率基线（区分 domain 与 Android 层，棘轮门禁只允许上升）
  settings.gradle.kts: 仓库源与模块包含（:app）
  build.gradle.kts: 根插件声明
  gradle/libs.versions.toml: 全部依赖与插件版本唯一来源，并持有应用版本号唯一来源 appVersionName
  app/build.gradle.kts: 应用模块配置、读取 libs.versions.appVersionName 与 versionCode、release 签名（读取 gitignored keystore.properties）、release R8 混淆与资源精简、BuildConfig 与 Room schema 导出目录、AndroidX Test Orchestrator 仪器测试隔离、Compose 编译器报告输出
  app/proguard-rules.pro: Release R8 保留规则（Manifest 组件、WorkManager Worker、Room 实体/DAO/数据库、Parcelable/Serializable）
  app/src/main/baseline-prof.txt: 手工冷启动 Baseline Profile 规则（AGP 与库基线合并，profileinstaller 安装）
  keystore.properties.example: release 签名配置示例（真实 keystore.properties 与 keystore/ 均被 .gitignore 忽略）
  gradle.properties: JVM 内存、并行、AndroidX 开关
build:
  javaHome: /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
  androidSdk: /Users/liyifan/Library/Android/sdk（写入 gitignored 的 local.properties）
  commands:
    assemble: ./gradlew assembleDebug
    test: ./gradlew testDebugUnitTest
    lint: ./gradlew lintDebug
    staticAnalysis: ./gradlew :app:detekt :app:ktlintCheck
    coverage: ./gradlew :app:koverXmlReportDebug && python3 scripts/coverage-ratchet.py --check
    androidTest: ./gradlew connectedDebugAndroidTest
    release: ./gradlew assembleRelease（正式发布用 scripts/release.sh <versionName> "说明"）
docs:
  README.md: 产品定位、功能清单、技术选型、验证状态与构建说明
  docs/architecture.md: 分层边界、数据流、关键决策与后续演进
  docs/design-system.md: 设计唯一事实源（YAML 参数头、九套主题色板、字体、间距圆角、组件、页面、交互动效、设计禁忌与速查卡）
  docs/interaction-design.md: 交互设计概念审计（13 类交互概念落地状态、实现位置与后续补充清单）
  docs/feature-ledger.md: 功能账簿（需求来源、实现状态、测试覆盖、待办）
  docs/release.md: 签名密钥、GitHub Releases 版本契约、发布脚本与自动更新机制说明
  docs/design-checklist.md: 发版前视觉与体验检查清单（自动门禁测试名与人工检查项）
  docs/backlog/00-README.md: 输入资料、原则与全量优化路线图总览（分域清单 01–08 + 扁平总清单 99 + 多轮审核记录）
