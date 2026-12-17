/*
[INPUT]: 依赖 Compose Material3 Surface、MaterialTheme、foundation BorderStroke、layout ColumnScope/Column/padding、runtime Composable、ui.Modifier、ui.unit.Dp/dp；依赖 ui.theme（AppCard、AppComponentTokens、appColors）
[OUTPUT]: 导出 AppCardContainer 卡片容器可组合函数（默认 surface 底色，elevated 变体 surfaceElevated；统一 shapes.medium 圆角、CardBorderWidth borderSubtle 描边、0 投影与 AppCard 内边距）
[POS]: ui/components 的卡片容器统一组件。设置信息卡、关于信息卡、更新摘要卡与播放器设置分区共用，替代各页面重复手写的 Surface + shapes.medium + 1dp borderSubtle 容器；页面只负责内容排版与可选 elevated 变体选择。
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
import androidx.compose.ui.unit.dp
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
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content,
        )
    }
}
