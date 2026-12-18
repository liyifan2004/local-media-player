/*
[INPUT]: 不依赖 Android 或 Compose，仅使用 Kotlin 标准库
[OUTPUT]: 导出 SettingsOperationEvent（带递增 id 的一次性 Snackbar 结果事件）与 shouldClearSettingsEventsOnDispose 纯规则
[POS]: ui/settings 的操作结果事件模型。SettingsBackupViewModel 与 SettingsMissingMediaViewModel 在后台任务完成后发出，由页面 LaunchedEffect 展示 Snackbar 后按 id 消费，旋转期间未消费事件保留在 ViewModel 状态中。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

internal data class SettingsOperationEvent(
    val id: Long,
    val message: String,
)

/** 页面离开组合时仅在非配置变更（真正离页）清空一次性事件；旋转保留未消费事件以便新界面继续展示。 */
internal fun shouldClearSettingsEventsOnDispose(activityChangingConfigurations: Boolean?): Boolean =
    activityChangingConfigurations != true
