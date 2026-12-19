/*
[INPUT]: 依赖 Material3 MaterialTheme（别名 M3MaterialTheme）、runtime Composable、ui（Modifier、layout.BoxScope/Column/Spacer/fillMaxWidth/height）、domain.MediaType、同包 ui.components.AppMediaCard（作为共享媒体卡内容）、ui.theme（AppComponentTokens、appColors）与同包 TvCard
[OUTPUT]: 导出内部组合函数 TvMediaCard(title, uri, mediaType, onClick, modifier, cardModifier, onLongClick, onClickLabel, onLongClickLabel, selected, durationMs, progressFraction, highlightQuery, thumbnailOverlay, subtitle, meta)
[POS]: ui/components/tv 的 TV 媒体网格卡组件，外层经 TvCard 映射 tv-material Card 并承担 Role.Button、点击/长按标签、选中语义与 TV 焦点缩放/3dp accent 焦点描边；内容复用共享 AppMediaCard 渲染 16:10 缩略图、时长角标、续播进度条、两行高亮标题与副标题/元信息槽，底部预留 48dp 操作行高度，供目录媒体网格卡在电视设备上替换手机卡。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components.tv

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.components.AppMediaCard
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.appColors
import androidx.compose.material3.MaterialTheme as M3MaterialTheme

@Composable
internal fun TvMediaCard(
    title: String,
    uri: String,
    mediaType: MediaType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardModifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    selected: Boolean? = null,
    durationMs: Long = 0L,
    progressFraction: Float = 0f,
    highlightQuery: String = "",
    thumbnailOverlay: (@Composable BoxScope.() -> Unit)? = null,
    subtitle: (@Composable () -> Unit)? = null,
    meta: (@Composable () -> Unit)? = null,
) {
    val shape = M3MaterialTheme.shapes.medium
    TvCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        cardModifier = cardModifier,
        onLongClick = onLongClick,
        onClickLabel = onClickLabel,
        onLongClickLabel = onLongClickLabel,
        selected = selected,
        shape = shape,
        containerColor = appColors.surface,
        contentColor = appColors.textPrimary,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AppMediaCard(
                title = title,
                uri = uri,
                mediaType = mediaType,
                durationMs = durationMs,
                progressFraction = progressFraction,
                highlightQuery = highlightQuery,
                thumbnailAspectRatio = 16f / 10f,
                shape = shape,
                thumbnailShape = shape,
                titleStyle = M3MaterialTheme.typography.titleMedium,
                thumbnailOverlay = thumbnailOverlay,
                subtitle = subtitle,
                meta = meta,
            )
            Spacer(Modifier.height(AppComponentTokens.TouchTarget))
        }
    }
}
