/*
[INPUT]: 依赖 android.Manifest/Build/PackageManager/Context、ContextCompat、Compose foundation.layout.heightIn、foundation.interaction.MutableInteractionSource、Material3（AlertDialog、MaterialTheme、Text、TextButton）与 runtime（Composable、LaunchedEffect、getValue、mutableStateOf、remember、setValue）、activity.compose.rememberLauncherForActivityResult 与 ActivityResultContracts.RequestPermission、semantics（LiveRegionMode、liveRegion、semantics、stateDescription）、ui.res.stringResource 与 R.string.player_notification_* 资源、ui.text.font.FontWeight、ui.theme.appColors、ui.components.appFocusRing、ui.unit.dp、lifecycle-runtime-compose.LifecycleResumeEffect
[OUTPUT]: 导出 POST_NOTIFICATIONS_MIN_SDK、shouldShowRationale、shouldAutoRequest、shouldRequestPermissionOnAllow、NotificationPermissionStore、SharedPreferencesNotificationPermissionStore、PlayerNotificationPermissionEffect 与内部 PlayerNotificationPermissionDialog
[POS]: ui/player 的通知权限单次引导边界。纯规则只判断 Android 13+ 未授权且从未说明/询问时展示引导；SharedPreferences（player_permission_prefs，键 notification_permission_prompted）安全持久化已提示标记；PlayerNotificationPermissionEffect 在非 PiP 组合中展示说明弹窗，点「允许」才启动系统权限请求，暂不/关闭/系统回调均写入 prompted 标记且不阻塞播放。弹窗两个 TextButton 共享 InteractionSource 经 appFocusRing 叠加 24dp 圆角焦点环并保留 M3 ripple。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.appFocusRing
import com.liyifan.oneframe.ui.theme.appColors

const val POST_NOTIFICATIONS_MIN_SDK: Int = 33

fun shouldShowRationale(
    hasPermission: Boolean,
    sdkInt: Int,
    alreadyExplained: Boolean,
): Boolean = sdkInt >= POST_NOTIFICATIONS_MIN_SDK && !hasPermission && !alreadyExplained

fun shouldAutoRequest(
    hasPermission: Boolean,
    sdkInt: Int,
    alreadyPrompted: Boolean,
): Boolean = shouldShowRationale(
    hasPermission = hasPermission,
    sdkInt = sdkInt,
    alreadyExplained = alreadyPrompted,
)

fun shouldRequestPermissionOnAllow(
    sdkInt: Int,
    hasPermission: Boolean,
): Boolean = sdkInt >= POST_NOTIFICATIONS_MIN_SDK && !hasPermission

interface NotificationPermissionStore {
    fun isPrompted(): Boolean
    fun markPrompted()
}

class SharedPreferencesNotificationPermissionStore(context: Context) : NotificationPermissionStore {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun isPrompted(): Boolean = runCatching {
        preferences.getBoolean(KEY_NOTIFICATION_PERMISSION_PROMPTED, false)
    }.getOrDefault(false)

    override fun markPrompted() {
        runCatching {
            preferences.edit()
                .putBoolean(KEY_NOTIFICATION_PERMISSION_PROMPTED, true)
                .apply()
        }
    }

    companion object {
        const val PREFERENCES_NAME = "player_permission_prefs"
        const val KEY_NOTIFICATION_PERMISSION_PROMPTED = "notification_permission_prompted"
    }
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

@Composable
fun PlayerNotificationPermissionEffect(
    context: Context,
    isInPip: Boolean = false,
) {
    val store = remember(context) { SharedPreferencesNotificationPermissionStore(context) }
    var hasPermission by remember(context) { mutableStateOf(hasNotificationPermission(context)) }
    var prompted by remember(store) { mutableStateOf(store.isPrompted()) }
    var rationaleVisible by remember { mutableStateOf(false) }
    val markPrompted: () -> Unit = {
        prompted = true
        store.markPrompted()
    }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        hasPermission = hasNotificationPermission(context)
        markPrompted()
        rationaleVisible = false
    }
    LifecycleResumeEffect(context) {
        hasPermission = hasNotificationPermission(context)
        onPauseOrDispose { }
    }
    LaunchedEffect(isInPip, hasPermission, prompted) {
        rationaleVisible = !isInPip && shouldShowRationale(
            hasPermission = hasPermission,
            sdkInt = Build.VERSION.SDK_INT,
            alreadyExplained = prompted,
        )
    }
    if (rationaleVisible && !isInPip) {
        val requestPermission = {
            rationaleVisible = false
            markPrompted()
            if (shouldRequestPermissionOnAllow(Build.VERSION.SDK_INT, hasPermission)) {
                runCatching { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        PlayerNotificationPermissionDialog(
            onAllow = requestPermission,
            onLater = {
                rationaleVisible = false
                markPrompted()
            },
        )
    }
}

@Composable
internal fun PlayerNotificationPermissionDialog(
    onAllow: () -> Unit,
    onLater: () -> Unit,
) {
    val allowStateDescription = stringResource(R.string.player_notification_allow_state)
    val laterStateDescription = stringResource(R.string.player_notification_later_state)
    val allowInteractionSource = remember { MutableInteractionSource() }
    val laterInteractionSource = remember { MutableInteractionSource() }
    AlertDialog(
        onDismissRequest = onLater,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.player_notification_rationale_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Text(
                text = stringResource(R.string.player_notification_rationale_message),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            TextButton(
                onClick = onAllow,
                interactionSource = allowInteractionSource,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .appFocusRing(
                        interactionSource = allowInteractionSource,
                        cornerRadius = 24.dp,
                    )
                    .semantics { stateDescription = allowStateDescription },
            ) {
                Text(
                    text = stringResource(R.string.player_notification_allow),
                    color = appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onLater,
                interactionSource = laterInteractionSource,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .appFocusRing(
                        interactionSource = laterInteractionSource,
                        cornerRadius = 24.dp,
                    )
                    .semantics { stateDescription = laterStateDescription },
            ) {
                Text(
                    text = stringResource(R.string.player_notification_later),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}
