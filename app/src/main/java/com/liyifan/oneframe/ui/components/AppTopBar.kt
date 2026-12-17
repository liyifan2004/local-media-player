/*
[INPUT]: 依赖 Compose Material3 TopAppBar、TopAppBarDefaults、HorizontalDivider、IconButton、Icon、MaterialTheme、AppIcons.ArrowBack、foundation（indication、interaction.MutableInteractionSource）、runtime（Composable、remember）、ui.unit.dp、ui.res.stringResource 与 R.string.components_back；依赖 ui.theme（appColors、rememberAppFocusIndication）
[OUTPUT]: 导出 AppTopBar 统一顶栏可组合函数（可选返回按钮、标题与副标题、右侧操作区，底部 1dp 发丝分隔线；返回按钮默认内容描述取字符串资源）
[POS]: ui/components 的顶部导航统一组件。首页、设置、导入、目录页共用它，经 appTopSafeInsets 始终避让状态栏、横向系统栏与屏幕开孔（即使系统栏显隐切换或转场期间）；保证标题字号、返回热区、操作区排布与底部分隔线一致；返回 IconButton 保留 Material3 ripple，并通过共享 MutableInteractionSource 叠加 drawPressOverlay = false 的 AppFocusIndication 圆形焦点描边（圆角 24dp）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndication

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
            windowInsets = appTopSafeInsets(),
            title = {
                Column {
                    AnimatedContent(
                        targetState = title,
                        transitionSpec = {
                            fadeIn(tween(MotionDuration.Standard, easing = MotionEasing.Emphasized))
                                .togetherWith(
                                    fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)),
                                )
                        },
                        label = "app-top-bar-title",
                    ) { animatedTitle ->
                        Text(
                            text = animatedTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = appColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
                    val interactionSource = remember { MutableInteractionSource() }
                    val focusIndication = rememberAppFocusIndication(
                        cornerRadius = 24.dp,
                        drawPressOverlay = false,
                    )
                    IconButton(
                        onClick = onBack,
                        interactionSource = interactionSource,
                        modifier = Modifier.indication(interactionSource, focusIndication),
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowBack,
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
