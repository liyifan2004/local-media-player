/*
[INPUT]: 依赖 Compose Material3 TopAppBar、TopAppBarDefaults、HorizontalDivider、IconButton、Icon、MaterialTheme、Icons.AutoMirrored.Rounded.ArrowBack、ui.res.stringResource 与 R.string.components_back；依赖 ui.theme.appColors
[OUTPUT]: 导出 AppTopBar 统一顶栏可组合函数（可选返回按钮、标题与副标题、右侧操作区，底部 1dp 发丝分隔线；返回按钮默认内容描述取字符串资源）
[POS]: ui/components 的顶部导航统一组件。首页、设置、导入、目录页共用它，保证标题字号、返回热区、操作区排布与底部分隔线一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.appColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backContentDescription: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val backDescription = backContentDescription ?: stringResource(R.string.components_back)
    Column(modifier = modifier) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = appColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = appColors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = backDescription,
                            tint = appColors.textPrimary,
                        )
                    }
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = appColors.background,
                titleContentColor = appColors.textPrimary,
                actionIconContentColor = appColors.textSecondary,
                navigationIconContentColor = appColors.textPrimary,
            ),
        )
        HorizontalDivider(color = appColors.borderSubtle)
    }
}
