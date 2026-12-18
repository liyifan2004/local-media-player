/*
[INPUT]: 依赖 Compose Material3（SnackbarHostState、MaterialTheme、Text）、foundation/layout、runtime（Composable、DisposableEffect、LaunchedEffect、getValue、remember）、ui.platform.LocalContext、ui.res.stringResource/pluralStringResource 与 R.string/plurals 的 settings_* 资源、semantics（LiveRegionMode、liveRegion、semantics、stateDescription）、lifecycle-runtime-compose（LifecycleResumeEffect、collectAsStateWithLifecycle）、lifecycle-viewmodel-compose（viewModel、viewModelFactory、initializer）；依赖 data.ThumbnailStore、ui.findActivity、ui.components.AppSecondaryButton、ui.theme（AppSpacing、appColors）与同包 SettingsCacheViewModel、SettingsCacheState、ThumbnailCacheUiState、SettingsOperationEvent、shouldClearSettingsEventsOnDispose、SettingLabel、formatCacheSize
[OUTPUT]: 导出 ThumbnailCacheControls（含 onClear 与 onRetry）、rememberThumbnailCacheControls 与 ThumbnailCacheSection 可组合函数（复用 SettingsCacheViewModel 导出的 ThumbnailCacheUiState）
[POS]: ui/settings 的缩略图与进度预览缓存管理区块。rememberThumbnailCacheControls 将缓存占用读取、清除与清除后重读委托给 SettingsCacheViewModel（viewModelScope + IO 执行，旋转不取消在途任务并保留 usage/loading/clearing/readFailed 与一次性结果事件），在进入页面与屏幕恢复时触发 refresh，页面经 LaunchedEffect 展示 Snackbar 后按事件 id 消费结果并在离开页面非配置变更时清空事件；ThumbnailCacheSection 经 stringResource 渲染合并后的缓存占用与文件数、读取失败重试按钮及 48dp 清除按钮，清除中禁用按钮防止重复提交。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ThumbnailStore
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.findActivity
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular

internal class ThumbnailCacheControls(
    val state: ThumbnailCacheUiState,
    val onClear: () -> Unit,
    val onRetry: () -> Unit = {},
)

@Composable
internal fun rememberThumbnailCacheControls(
    thumbnailStore: ThumbnailStore,
    snackbarHostState: SnackbarHostState,
): ThumbnailCacheControls {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val cacheViewModel: SettingsCacheViewModel = viewModel(
        key = "settings-cache",
        factory = remember(thumbnailStore, appContext) {
            viewModelFactory {
                initializer {
                    SettingsCacheViewModel(
                        context = appContext,
                        thumbnailStore = thumbnailStore,
                    )
                }
            }
        },
    )
    val snapshot by cacheViewModel.state.collectAsStateWithLifecycle()
    val activity = context.findActivity()
    DisposableEffect(cacheViewModel, activity) {
        onDispose {
            if (shouldClearSettingsEventsOnDispose(activity?.isChangingConfigurations)) {
                cacheViewModel.clearEvents()
            }
        }
    }
    val nextResultEvent = snapshot.events.firstOrNull()
    LaunchedEffect(nextResultEvent?.id) {
        val event = cacheViewModel.state.value.events.firstOrNull() ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(event.message)
        cacheViewModel.consumeEvent(event.id)
    }
    LifecycleResumeEffect(cacheViewModel) {
        cacheViewModel.refresh()
        onPauseOrDispose { }
    }
    return ThumbnailCacheControls(
        state = snapshot.cache,
        onClear = cacheViewModel::clearCache,
        onRetry = cacheViewModel::retry,
    )
}

@Composable
internal fun ThumbnailCacheSection(
    state: ThumbnailCacheUiState,
    onClear: () -> Unit,
    onRetry: () -> Unit = {},
) {
    Column {
        SettingLabel(
            title = stringResource(R.string.settings_cache_title),
            subtitle = stringResource(R.string.settings_cache_subtitle),
        )
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        Text(
            text = cacheUsageSummary(state),
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = if (state.readFailed) appColors.textTertiary else appColors.textSecondary,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (state.readFailed) {
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            AppSecondaryButton(
                text = stringResource(R.string.settings_cache_retry),
                onClick = onRetry,
                enabled = !state.clearing,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        val clearingDescription = stringResource(R.string.settings_cache_clearing_description)
        AppSecondaryButton(
            text = if (state.clearing) {
                stringResource(R.string.settings_cache_clearing)
            } else {
                stringResource(R.string.settings_cache_clear)
            },
            onClick = onClear,
            enabled = !state.clearing,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    if (state.clearing) stateDescription = clearingDescription
                },
        )
    }
}

@Composable
private fun cacheUsageSummary(state: ThumbnailCacheUiState): String {
    val usage = state.usage
    return when {
        state.loading && usage == null -> stringResource(R.string.settings_cache_loading)
        state.readFailed -> stringResource(R.string.settings_cache_read_failed)
        usage == null -> stringResource(R.string.settings_cache_empty)
        usage.fileCount == 0 && usage.bytes == 0L -> stringResource(R.string.settings_cache_empty)
        else -> pluralStringResource(
            R.plurals.settings_cache_usage_format,
            usage.fileCount,
            formatCacheSize(usage.bytes),
            usage.fileCount,
        )
    }
}
