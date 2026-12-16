project: local-media-player - Android 本地音视频播放器，将系统文件夹按原层级导入媒体库并浏览、播放、续播
stack: Kotlin 2.0.21 + Jetpack Compose (Material3, BOM 2024.12.01) + Media3 ExoPlayer 1.5.1 + Room 2.6.1 (KSP) + SharedPreferences 设置 + 前台播放服务 + Tailwind v3 官方色板主题 + Gradle 8.11.1 + AGP 8.7.3 (compileSdk 35 / minSdk 26)
directory:
  app/: Android 应用模块（build.gradle.kts、schemas/ Room 迁移基线、src/main、src/test、src/androidTest）
  app/src/main/java/com/liyifan/localmediaplayer/: 应用源码根（3 个根文件 + 4 个子包：data/、domain/、playback/、ui/）
  docs/: 架构说明与设计文档
  gradle/: 版本目录 libs.versions.toml 与 Gradle Wrapper
config:
  settings.gradle.kts: 仓库源与模块包含（:app）
  build.gradle.kts: 根插件声明
  gradle/libs.versions.toml: 全部依赖与插件版本唯一来源
  app/build.gradle.kts: 应用模块配置、签名、Room schema 导出目录
  gradle.properties: JVM 内存、并行、AndroidX 开关
build:
  javaHome: /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
  androidSdk: /Users/liyifan/Library/Android/sdk（写入 gitignored 的 local.properties）
  commands:
    assemble: ./gradlew assembleDebug
    test: ./gradlew testDebugUnitTest
    lint: ./gradlew lintDebug
docs:
  README.md: 产品定位、功能清单、技术选型、验证状态与构建说明
  docs/architecture.md: 分层边界、数据流、关键决策与后续演进
  docs/design-system.md: 统一设计系统（Tailwind 色板 Token、字体、布局横竖屏、控件、手势、反馈、动效）
  docs/feature-ledger.md: 功能账簿（需求来源、实现状态、测试覆盖、待办）
