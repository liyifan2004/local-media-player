/*
[INPUT]: 依赖 Compose Material3、foundation、selection、ui.text（buildAnnotatedString、LinkAnnotation、TextLinkStyles）、LocalContext、UriHandler 与 android.content.Intent/ACTION_VIEW；依赖 BuildConfig；依赖 ui.components.AppTopBar、SectionHeader 与 ui.theme
[OUTPUT]: 导出 AboutRoute 与 AboutScreen 可组合函数（品牌区、隐私说明卡、开源许可列表与可选中可点击的 GitHub 仓库链接）
[POS]: ui/about 的唯一页面。由 AppNavHost 的 about 路由挂载，设置页「关于与数据」入口进入；只读本地版本号与常量文案，不发起任何网络请求。隐私说明涵盖本地存储、无统计上报、网络用途、系统云备份关闭、主动导出设置以及媒体库备份仅含 URI/进度/收藏且由用户主动导出。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.about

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.BuildConfig
import com.liyifan.oneframe.ui.components.AppTopBar
import com.liyifan.oneframe.ui.components.SectionHeader
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

private const val REPOSITORY_URL = "https://github.com/liyifan2004/oneframe-player"

private val privacyStatements = listOf(
    "媒体库元数据与播放进度仅保存在本机 Room 数据库。",
    "应用设置与更新状态仅保存在本机 SharedPreferences。",
    "无账号、无广告、无统计上报、无内嵌追踪。",
    "网络仅用于检查更新、从 GitHub 下载安装包，以及未来用户主动发起的在线能力。",
    "已关闭系统云备份（allowBackup=false），数据不会随系统备份离开本机。",
    "导出设置只在用户主动选择文件后写入本地，不会自动上传任何内容。",
    "媒体库备份包含媒体 URI、播放进度与收藏，仅由用户主动导出到本地文件，不包含文件名与路径。",
)

private val openSourceComponents = listOf(
    "Kotlin / Coroutines" to "Apache-2.0",
    "Jetpack Compose / Material3" to "Apache-2.0",
    "Media3 ExoPlayer" to "Apache-2.0",
    "Room" to "Apache-2.0",
    "WorkManager" to "Apache-2.0",
    "Navigation Compose" to "Apache-2.0",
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
    Scaffold(
        containerColor = appColors.background,
        topBar = {
            AppTopBar(title = "关于一格", onBack = onBack)
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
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
            item(key = "privacy-header") {
                SectionHeader(
                    title = "隐私说明",
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "privacy-card") {
                AboutCard {
                    privacyStatements.forEachIndexed { index, statement ->
                        if (index > 0) Spacer(Modifier.height(Spacing.s12))
                        BulletLine(text = statement)
                    }
                }
            }
            item(key = "license-header") {
                SectionHeader(
                    title = "开源许可",
                    modifier = Modifier.padding(top = Spacing.s12),
                )
            }
            item(key = "license-card") {
                AboutCard {
                    Text(
                        text = "本应用基于以下开源组件构建：",
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                    )
                    Spacer(Modifier.height(Spacing.s12))
                    openSourceComponents.forEachIndexed { index, (component, license) ->
                        if (index > 0) Spacer(Modifier.height(Spacing.s8))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = component,
                                style = MaterialTheme.typography.bodyMedium,
                                color = appColors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(Spacing.s8))
                            Text(
                                text = license,
                                style = MaterialTheme.typography.labelMedium,
                                color = appColors.textTertiary,
                            )
                        }
                    }
                    Spacer(Modifier.height(Spacing.s12))
                    Text(
                        text = "完整许可证文本可在仓库中查看。",
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                    Spacer(Modifier.height(Spacing.s12))
                    HorizontalDivider(color = appColors.borderSubtle)
                    Spacer(Modifier.height(Spacing.s12))
                    Text(
                        text = "GitHub 仓库",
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
            Text(
                text = "一格 OneFrame",
                style = MaterialTheme.typography.headlineSmall,
                color = appColors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textSecondary,
            )
            Spacer(Modifier.height(Spacing.s12))
            Text(
                text = "本地音视频播放器 · 按系统文件夹层级导入、浏览与续播 · 离线本地优先",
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
