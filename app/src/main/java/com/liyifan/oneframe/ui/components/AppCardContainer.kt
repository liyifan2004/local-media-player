/*
[INPUT]: 依赖 Compose Material3 Surface、MaterialTheme、foundation BorderStroke、layout ColumnScope/Column/fillMaxWidth/padding、runtime Composable、ui.Modifier、ui.unit.Dp；依赖 ui.theme（AppCard、AppComponentTokens、appColors）与同包 AppClickableSurface
[OUTPUT]: 导出 AppCardContainer 静态卡片容器与 AppCardClickableContainer 可点击卡片容器（默认 surface 底色，elevated 变体 surfaceElevated；统一 shapes.medium 12dp 圆角、NoElevation 零抬升、AppCard 内边距与 CardBorderWidth borderSubtle 发丝外框；可点击变体复用 AppClickableSurface，保留 borderSubtle 外框与自动按 shapes.medium 推导的 12dp 焦点环圆角，透传可选 onClickLabel）
[POS]: ui/components 的卡片容器统一组件。设置信息卡、关于信息卡、更新摘要卡与播放器设置分区共用 AppCardContainer，以 surface/surfaceElevated 底色、留白与 borderSubtle 发丝外框分组；需要整卡可点击/可键盘聚焦时使用 AppCardClickableContainer，经 AppClickableSurface 声明 Role.Button 与 12dp 圆角焦点环并可选提供 TalkBack 动作标签；页面只负责内容排版与可选 elevated 变体选择。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.ui.theme.AppCard
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun AppCardContainer(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    padding: Dp = AppCard.padding,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (elevated) appColors.surfaceElevated else appColors.surface,
        contentColor = appColors.textPrimary,
        border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.borderSubtle),
        tonalElevation = AppComponentTokens.NoElevation,
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content,
        )
    }
}

/** 可点击/可聚焦卡片：与 AppCardContainer 同底色与圆角，保留 borderSubtle 外框并自动对齐焦点环圆角。 */
@Composable
fun AppCardClickableContainer(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    elevated: Boolean = false,
    padding: Dp = AppCard.padding,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppClickableSurface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = if (elevated) appColors.surfaceElevated else appColors.surface,
        contentColor = appColors.textPrimary,
        border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.borderSubtle),
        onClickLabel = onClickLabel,
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content,
        )
    }
}
