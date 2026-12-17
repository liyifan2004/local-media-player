/*
[INPUT]: 依赖 Compose Material3、foundation、selection、ui.text（buildAnnotatedString、LinkAnnotation、TextLinkStyles）、LocalContext、UriHandler 与 android.content.Intent/ACTION_VIEW；依赖 ui.res.stringResource 与 R.string 字符串资源；依赖 BuildConfig；依赖 ui.components.AppTopBar、SectionHeader、rememberInitialScreenFocusRequester、initialFocusGroup、ui.theme、ui.update（LocalUpdateManager、UpdateSettingsCard）
[OUTPUT]: 导出 AboutRoute 与 AboutScreen 可组合函数（品牌区、隐私说明卡、开源许可列表与可选中可点击的 GitHub 仓库链接）
[POS]: ui/about 的唯一页面。由 AppNavHost 的 about 路由挂载，设置页「关于与数据」入口进入；只读本地版本号，全部文案取自字符串资源（values 默认中文、values-en 英文），不发起任何网络请求。隐私说明涵盖本地存储、无统计上报、网络用途、系统云备份关闭、主动导出设置以及媒体库备份仅含 URI/进度/收藏且由用户主动导出；TV/键盘输入下聚焦顶栏返回按钮，触屏手机不主动请求。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.BuildConfig
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.update.LocalUpdateManager
import com.liyifan.oneframe.ui.update.UpdateSettingsCard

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
    val safeUriHandler = remember(context) {
        object : UriHandler {
            override fun openUri(uri: String) {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                    context.startActivity(intent)
                }
            }
        }
    }
    CompositionLocalProvider(LocalUriHandler provides safeUriHandler) {
        AboutScreen(onBack = onBack)
    }
}

@Composable
private fun AboutScreen(onBack: () -> Unit) {
    val updateManager = LocalUpdateManager.current
    val initialFocusRequester = rememberInitialScreenFocusRequester(isReady = true)
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.about_title),
                onBack = onBack,
                modifier = Modifier.initialFocusGroup(initialFocusRequester),
            )
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val maxContentWidth = ScreenLayoutPolicy.contentMaxWidthDp(maxWidth.value)
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .then(
                        if (maxContentWidth != null) {
                            Modifier.widthIn(max = maxContentWidth.dp)
                        } else {
                            Modifier.fillMaxSize()
                        },
                    ),
            contentPadding = PaddingValues(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = AppSpacing.screenTop,
                bottom = AppSpacing.screenBottom,
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            item(key = "brand") {
                BrandCard()
            }
            if (updateManager != null) {
                item(key = "update-card") {
                    UpdateSettingsCard(updateManager)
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
                            text = buildAnnotatedString {
                                withLink(
                                    LinkAnnotation.Url(
                                        url = REPOSITORY_URL,
                                        styles = TextLinkStyles(
                                            style = SpanStyle(
                                                color = appColors.accent,
                                                textDecoration = TextDecoration.Underline,
                                            ),
                                        ),
                                    ),
                                ) {
                                    append(REPOSITORY_URL)
                                }
                            },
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

@Composable
private fun BrandCard() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s16, vertical = Spacing.s24),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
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
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s16)) {
            content()
        }
    }
}

@Composable
private fun BulletLine(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = Spacing.s8)
                .size(4.dp)
                .clip(CircleShape)
                .background(appColors.accent),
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
