/*
[INPUT]: 依赖 Compose Material3（Scaffold、SnackbarHostState/SnackbarDuration/SnackbarResult）、foundation、selection、ui.text（SelectionContainer/AnnotatedString）、LocalContext、LocalClipboardManager、UriHandler、FocusDirection、FocusManager、LocalFocusManager、onFocusChanged、rememberUpdatedState、withFrameNanos 与 lifecycle-runtime-compose（LifecycleResumeEffect）、android.content.Intent/ACTION_VIEW；依赖 ui.res.stringResource 与 R.string 字符串资源；依赖 BuildConfig；依赖 ui.components（AppCardContainer、AppTopBar、AppSnackbarHost、AppSecondaryButton、SectionHeader、initialFocusGroup、rememberTelevisionOrKeyboardInput）、ui.theme、ui.update（LocalUpdateManager、UpdateSettingsCard）
[OUTPUT]: 导出 AboutRoute 与 AboutScreen 可组合函数（品牌区、隐私说明卡、开源许可列表与可选中复制的 GitHub 仓库 URL 文本与单一打开按钮；更新卡保持可聚焦状态行，首屏初始焦点与页面无焦点补焦目标恒为更新卡）
[POS]: ui/about 的唯一页面。由 AppNavHost 的 about 路由挂载，设置页「关于与数据」入口进入；只读本地版本号，全部文案取自字符串资源（values 默认中文、values-en 英文），不发起任何网络请求。隐私说明涵盖本地存储、无统计上报、网络用途、系统云备份关闭、主动导出设置以及媒体库备份仅含 URI/进度/收藏且由用户主动导出；仓库区只保留可选中复制的 URL 文本与单一打开按钮，打开失败时 Snackbar 提示并可一键复制仓库地址；隐私条目使用 typographic bullet 文本而非装饰圆点；Scaffold 设置页面 paneTitle、onFocusChanged 记录页面实际焦点状态与 AppSnackbarHost，品牌卡与信息卡经 AppCardContainer 统一表面/描边/圆角，内容以 widthIn(max = 840dp) 居中替代 BoxWithConstraints，Scaffold 内边距保留顶部与横向、底部经 LazyColumn contentPadding 叠加使列表可滚到系统栏后，LazyColumn 挂 focusRestorer。软件更新卡保留默认 statusFocusableWhenDisabled = true 状态行焦点入口，TV/键盘输入下首屏初始焦点与回退目标恒为更新卡（挂 initialFocusGroup），以 onFocusChanged 实际焦点状态判定成功并失败 moveFocus(Next) 兜底；LifecycleResume 页面无焦点时补焦更新卡；触屏手机不主动请求。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.about

import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput

import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.LifecycleResumeEffect

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.BuildConfig
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.AppCardContainer
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppSnackbarHost
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.update.LocalUpdateManager
import com.liyifan.oneframe.ui.update.UpdateSettingsCard
import kotlinx.coroutines.launch
import com.liyifan.oneframe.ui.theme.AppComponentTokens

private const val REPOSITORY_URL = "https://github.com/liyifan2004/oneframe-player"

private val privacyStatementResources = listOf(
    R.string.about_privacy_local_database,
    R.string.about_privacy_local_preferences,
    R.string.about_privacy_no_account_or_tracking,
    R.string.about_privacy_network_usage,
    R.string.about_privacy_cloud_backup_disabled,
    R.string.about_privacy_settings_export,
    R.string.about_privacy_library_backup,
)

private val openSourceComponentResources = listOf(
    R.string.about_license_component_kotlin_coroutines to R.string.about_license_apache_2_0,
    R.string.about_license_component_jetpack_compose to R.string.about_license_apache_2_0,
    R.string.about_license_component_media3_exoplayer to R.string.about_license_apache_2_0,
    R.string.about_license_component_room to R.string.about_license_apache_2_0,
    R.string.about_license_component_workmanager to R.string.about_license_apache_2_0,
    R.string.about_license_component_navigation_compose to R.string.about_license_apache_2_0,
)

@Composable
fun AboutRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val openFailedMessage = stringResource(R.string.about_open_github_failed)
    val copyRepoLabel = stringResource(R.string.about_copy_github_repo)
    val copiedMessage = stringResource(R.string.about_github_repo_copied)
    val safeUriHandler = remember(
        context,
        snackbarHostState,
        scope,
        clipboardManager,
        openFailedMessage,
        copyRepoLabel,
        copiedMessage,
    ) {
        object : UriHandler {
            override fun openUri(uri: String) {
                val opened = runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                    context.startActivity(intent)
                }.isSuccess
                if (!opened) {
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val result = snackbarHostState.showSnackbar(
                            message = openFailedMessage,
                            actionLabel = copyRepoLabel,
                            duration = SnackbarDuration.Long,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            clipboardManager.setText(AnnotatedString(REPOSITORY_URL))
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(copiedMessage)
                        }
                    }
                }
            }
        }
    }
    CompositionLocalProvider(LocalUriHandler provides safeUriHandler) {
        AboutScreen(onBack = onBack, snackbarHostState = snackbarHostState)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AboutScreen(
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val updateManager = LocalUpdateManager.current
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val focusManager = LocalFocusManager.current
    var rootHasFocus by remember { mutableStateOf(false) }
    var updateCardHasFocus by remember { mutableStateOf(false) }
    val initialFocusRequester = rememberFirstEntryFocusRequester(
        isReady = updateManager != null,
        key = "update-card",
        hasFocus = { updateCardHasFocus },
    )
    val currentRootHasFocus by rememberUpdatedState(rootHasFocus)
    val currentUpdateCardHasFocus by rememberUpdatedState(updateCardHasFocus)
    val currentFocusRequester by rememberUpdatedState(initialFocusRequester)
    val resumeScope = rememberCoroutineScope()
    val currentTvInput by rememberUpdatedState(televisionOrKeyboardInput)
    LifecycleResumeEffect(Unit) {
        if (currentTvInput && updateManager != null && !currentRootHasFocus) {
            resumeScope.launch {
                withFrameNanos { }
                if (!currentRootHasFocus) {
                    currentFocusRequester.requestFocusVerified(focusManager) {
                        currentUpdateCardHasFocus
                    }
                }
            }
        }
        onPauseOrDispose { }
    }
    val screenTitle = stringResource(R.string.about_title)
    Scaffold(
        modifier = Modifier
            .semantics { paneTitle = screenTitle }
            .onFocusChanged { rootHasFocus = it.hasFocus },
        containerColor = appColors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            AppTopBar(
                title = screenTitle,
                onBack = onBack,
            )
        },
        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = padding.calculateStartPadding(layoutDirection),
                    end = padding.calculateEndPadding(layoutDirection),
                    top = padding.calculateTopPadding(),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = ScreenLayoutPolicy.WIDE_CONTENT_MAX_WIDTH_DP.dp)
                    .fillMaxWidth()
                    .focusRestorer(),
            contentPadding = PaddingValues(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = AppSpacing.screenTop,
                bottom = AppSpacing.screenBottom + padding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            item(key = "brand") {
                BrandCard()
            }
            if (updateManager != null) {
                item(key = "update-card") {
                    Box(
                        modifier = Modifier
                            .onFocusChanged { updateCardHasFocus = it.hasFocus }
                            .initialFocusGroup(initialFocusRequester),
                    ) {
                        UpdateSettingsCard(
                            updateManager = updateManager,
                            statusFocusableWhenDisabled = true,
                        )
                    }
                }
            }
            item(key = "privacy-header") {
                SectionHeader(
                    title = stringResource(R.string.about_privacy_section_title),
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "privacy-card") {
                AboutCard {
                    privacyStatementResources.forEachIndexed { index, statementRes ->
                        if (index > 0) Spacer(Modifier.height(Spacing.s12))
                        BulletLine(text = stringResource(statementRes))
                    }
                }
            }
            item(key = "license-header") {
                SectionHeader(
                    title = stringResource(R.string.about_license_section_title),
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "license-card") {
                AboutCard {
                    Text(
                        text = stringResource(R.string.about_license_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                    )
                    Spacer(Modifier.height(Spacing.s12))
                    openSourceComponentResources.forEachIndexed { index, (component, license) ->
                        if (index > 0) Spacer(Modifier.height(Spacing.s8))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(component),
                                style = MaterialTheme.typography.bodyMedium,
                                color = appColors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(Spacing.s8))
                            Text(
                                text = stringResource(license),
                                style = MaterialTheme.typography.labelMedium,
                                color = appColors.textTertiary,
                            )
                        }
                    }
                    Spacer(Modifier.height(Spacing.s12))
                    Text(
                        text = stringResource(R.string.about_license_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                    Spacer(Modifier.height(Spacing.s12))
                    HorizontalDivider(color = appColors.borderSubtle)
                    Spacer(Modifier.height(Spacing.s12))
                    Text(
                        text = stringResource(R.string.about_github_repo_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = appColors.textPrimary,
                    )
                    Spacer(Modifier.height(AppSpacing.tightGap))
                    SelectionContainer {
                        Text(
                            text = REPOSITORY_URL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(Spacing.s12))
                    val uriHandler = LocalUriHandler.current
                    AppSecondaryButton(
                        text = stringResource(R.string.about_open_github_repo),
                        onClick = { uriHandler.openUri(REPOSITORY_URL) },
                    )
                }
            }
        }
        }
    }
}


/** 请求焦点后以 onFocusChanged 实际状态判定成功；失败重试一次，再失败 moveFocus(Next) 兜底。 */
private suspend fun FocusRequester.requestFocusVerified(
    focusManager: FocusManager,
    hasFocus: () -> Boolean,
): Boolean {
    withFrameNanos { }
    runCatching { requestFocus() }
    withFrameNanos { }
    if (hasFocus()) return true
    withFrameNanos { }
    runCatching { requestFocus() }
    withFrameNanos { }
    if (hasFocus()) return true
    return runCatching { focusManager.moveFocus(FocusDirection.Next) }.getOrDefault(false)
}

/** 仅在页面首次就绪或焦点目标 key 变化时请求初始焦点；以实际焦点状态判定成功并失败回退。 */
@Composable
private fun rememberFirstEntryFocusRequester(
    isReady: Boolean,
    key: Any? = Unit,
    hasFocus: () -> Boolean,
): FocusRequester {
    val enabled = rememberTelevisionOrKeyboardInput()
    val focusManager = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    var lastRequestedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val currentEnabled by rememberUpdatedState(enabled)
    LaunchedEffect(isReady, key) {
        val targetKey = key?.toString() ?: return@LaunchedEffect
        if (!currentEnabled || !isReady || targetKey == lastRequestedKey) return@LaunchedEffect
        val focused = requester.requestFocusVerified(focusManager, hasFocus)
        if (focused) lastRequestedKey = targetKey
    }
    return requester
}

@Composable
private fun BrandCard() {
    AppCardContainer(padding = Spacing.none) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s16, vertical = Spacing.s24),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(AppComponentTokens.BrandMarkSize)
                    .clip(CircleShape)
                    .background(appColors.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_monochrome),
                    contentDescription = null,
                    tint = appColors.onAccentContainer,
                    modifier = Modifier.size(AppIconSize.s44),
                )
            }
            Spacer(Modifier.height(Spacing.s12))
            Text(
                text = stringResource(R.string.about_brand_name),
                style = MaterialTheme.typography.headlineSmall,
                color = appColors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = stringResource(R.string.about_version_format, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textSecondary,
            )
            Spacer(Modifier.height(Spacing.s12))
            Text(
                text = stringResource(R.string.about_brand_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AboutCard(content: @Composable () -> Unit) {
    AppCardContainer(padding = Spacing.s16) {
        content()
    }
}

@Composable
private fun BulletLine(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
        Spacer(Modifier.width(Spacing.s8))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}
