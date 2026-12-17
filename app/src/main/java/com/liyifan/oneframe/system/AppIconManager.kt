/*
[INPUT]: 依赖 android.content.ComponentName/Context、android.content.pm.PackageManager、domain.AppIconStyle、util.AppLog
[OUTPUT]: 导出 AppIconManager.apply(context, style)（切换三个 activity-alias 的启用状态）
[POS]: system 包的桌面图标切换器。通过启用目标图标别名并停用其余别名实现免重启换图标，切换异常记录 AppLog，持久化值由 AppSettingsRepository 管理。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.liyifan.oneframe.domain.AppIconStyle
import com.liyifan.oneframe.util.AppLog

object AppIconManager {
    private const val DEFAULT_ALIAS = "com.liyifan.oneframe.MainActivityDefault"
    private const val INVERTED_ALIAS = "com.liyifan.oneframe.MainActivityInverted"
    private const val BLACK_FRAME_ALIAS = "com.liyifan.oneframe.MainActivityBlackFrame"

    private val aliasByStyle: Map<AppIconStyle, String> = mapOf(
        AppIconStyle.DEFAULT to DEFAULT_ALIAS,
        AppIconStyle.INVERTED to INVERTED_ALIAS,
        AppIconStyle.BLACK_FRAME to BLACK_FRAME_ALIAS,
    )

    /** 启用选中样式别名并停用其余图标别名；状态一致时不触碰系统组件状态。 */
    fun apply(context: Context, style: AppIconStyle) {
        try {
            val packageManager = context.packageManager
            val selectedAlias = aliasByStyle[style] ?: DEFAULT_ALIAS
            val selectedComponent = ComponentName(context.packageName, selectedAlias)
            if (!isEnabled(packageManager, selectedComponent, selectedAlias)) {
                packageManager.setComponentEnabledSetting(
                    selectedComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
            aliasByStyle.forEach { (_, alias) ->
                if (alias == selectedAlias) return@forEach
                val component = ComponentName(context.packageName, alias)
                if (isEnabled(packageManager, component, alias)) {
                    packageManager.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        } catch (error: Exception) {
            AppLog.e(TAG, "切换应用图标失败 style=$style", error)
        }
    }

    private fun isEnabled(
        packageManager: PackageManager,
        component: ComponentName,
        alias: String,
    ): Boolean = when (packageManager.getComponentEnabledSetting(component)) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
        else -> alias == DEFAULT_ALIAS
    }

    private const val TAG = "AppIconManager"
}
