/*
[INPUT]: 依赖 Compose Material3（AlertDialog、Surface、Text、TextButton、MaterialTheme）、foundation（BorderStroke、layout）、lifecycle-runtime-compose（LifecycleResumeEffect、collectAsStateWithLifecycle）、ui.components.AppButtons、update.UpdateManager/UpdateUiState 与 ui.theme
[OUTPUT]: 导出 LocalUpdateManager、UpdateLifecycleEffect、UpdatePromptHost 与 UpdateSettingsCard
[POS]: ui/update 的更新提示与设置展示组件。MainActivity 注入 LocalUpdateManager、驱动前台检查并在应用内弹出一键更新提示；设置页通过 UpdateSettingsCard 显示当前版本、检查状态与手动检查/安装入口。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.update

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.update.UpdateManager
import com.liyifan.oneframe.update.UpdateUiState

val LocalUpdateManager = staticCompositionLocalOf<UpdateManager?> { null }

@Composable
fun UpdateLifecycleEffect(updateManager: UpdateManager) {
    LifecycleResumeEffect(updateManager) {
        updateManager.onHostResumed()
        onPauseOrDispose { }
    }
}

@Composable
fun UpdatePromptHost(updateManager: UpdateManager) {
    val state by updateManager.state.collectAsStateWithLifecycle()
    val readyVersion = state.readyVersionName ?: return
    if (state.promptDismissed) return
    AlertDialog(
        onDismissRequest = updateManager::dismissPrompt,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "新版本 $readyVersion 已就绪",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = if (state.needsInstallPermission) {
                    "新版本已在 Wi-Fi 下下载完成。首次更新需要允许本应用安装应用，点击「立即更新」前往开启后会自动继续安装。"
                } else {
                    "新版本已在 Wi-Fi 下下载完成，点击「立即更新」即可安装。"
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = updateManager::startInstall) {
                Text(
                    text = "立即更新",
                    color = appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = updateManager::dismissPrompt) {
                Text(
                    text = "稍后",
                    color = appColors.textSecondary,
                )
            }
        },
    )
}

@Composable
fun UpdateSettingsCard(updateManager: UpdateManager?) {
    if (updateManager == null) return
    val state by updateManager.state.collectAsStateWithLifecycle()
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(AppSpacing.cardPadding)) {
            Text(
                text = "当前版本 v${state.currentVersionName}",
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = updateStatusText(state),
                style = MaterialTheme.typography.bodySmall,
                color = if (state.errorMessage != null && state.readyVersionName == null) {
                    appColors.error
                } else {
                    appColors.textTertiary
                },
            )
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            val readyVersion = state.readyVersionName
            if (readyVersion != null) {
                AppPrimaryButton(
                    text = "立即更新到 v$readyVersion",
                    onClick = updateManager::startInstall,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                val busy = state.checking || state.downloading || state.waitingForWifi
                AppSecondaryButton(
                    text = when {
                        state.checking -> "正在检查更新…"
                        state.downloading -> "正在下载更新…"
                        state.waitingForWifi -> "等待 Wi-Fi 自动下载…"
                        else -> "检查更新"
                    },
                    onClick = updateManager::manualCheck,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun updateStatusText(state: UpdateUiState): String = when {
    state.readyVersionName != null ->
        "新版本 v${state.readyVersionName} 已下载，可立即更新"
    state.checking -> "正在检查更新…"
    state.downloading -> "正在下载新版本 v${state.availableVersionName.orEmpty()}…"
    state.waitingForWifi ->
        "发现新版本 v${state.availableVersionName.orEmpty()}，连接 Wi-Fi 后将自动下载"
    state.errorMessage != null -> state.errorMessage
    state.lastCheckedAtMs != null -> "已是最新版本"
    else -> "将在启动时及联网后自动检查更新"
}
