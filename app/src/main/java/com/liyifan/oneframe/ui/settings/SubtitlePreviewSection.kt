/*
[INPUT]: 依赖 Compose foundation（background、layout、clip）、Material3（MaterialTheme、Text）、ui.geometry（Offset）、ui.graphics（Brush、Color、Shadow）、ui.text（style、TextAlign）、semantics（LiveRegionMode、contentDescription、heading、liveRegion、semantics）、ui.res.stringResource 与 R.string 的 settings_* 字符串资源；依赖 domain（SubtitleBackground、SubtitlePosition、SubtitleSize、SubtitleStylePolicy、SubtitleTextColor）与 ui.theme（AppSpacing、Spacing、appColors、MediaOverlayTokens）
[OUTPUT]: 导出 SubtitlePreviewSection 字幕样式实时预览卡
[POS]: ui/settings 的字幕页预览区。SettingsScreen 在字幕选项上方调用；按当前字幕大小、位置、背景、文字颜色经 SubtitleStylePolicy 解析成样张预览，样张底色取 MediaOverlayTokens.SubtitlePreviewBackground 至 SubtitlePreviewBackdropDim 的亮暖中性线性渐变使黑色描边模糊阴影与透明底预设均可辨识，heightIn 最小高度自适应并同步字号与 lineHeight，实时更新底部距离与背景/描边，标题采用与 SettingLabel/SectionHeader 一致的 titleMedium 并带 heading 语义，预览画面带 polite liveRegion，不持有状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.SubtitleBackground
import com.liyifan.oneframe.domain.SubtitleEdgeType
import com.liyifan.oneframe.domain.SubtitlePosition
import com.liyifan.oneframe.domain.SubtitleSize
import com.liyifan.oneframe.domain.SubtitleStylePolicy
import com.liyifan.oneframe.domain.SubtitleTextColor
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

private const val PREVIEW_HEIGHT_DP = 140f
private const val PREVIEW_BASE_FONT_SIZE_SP = 16f

/** 样张亮画面渐变：亮暖灰到暖灰暗部，衬托黑色描边阴影与透明底预设。 */
private val PreviewBackdropBrush = Brush.linearGradient(
    colors = listOf(
        MediaOverlayTokens.SubtitlePreviewBackground,
        MediaOverlayTokens.SubtitlePreviewBackdropDim,
    ),
    start = Offset.Zero,
    end = Offset(1200f, 600f),
)

@Composable
internal fun SubtitlePreviewSection(
    size: SubtitleSize,
    position: SubtitlePosition,
    background: SubtitleBackground,
    textColor: SubtitleTextColor,
    modifier: Modifier = Modifier,
) {
    val resolved = SubtitleStylePolicy.resolve(
        size = size,
        background = background,
        textColor = textColor,
        position = position,
    )
    val captionStyle = resolved.captionStyle
    val foreground = Color(captionStyle.foregroundColor)
    val backgroundColor = Color(captionStyle.backgroundColor)
    val outlineShadow = if (captionStyle.edgeType == SubtitleEdgeType.OUTLINE) {
        Shadow(color = Color(captionStyle.edgeColor), offset = Offset(0f, 0f), blurRadius = 6f)
    } else {
        null
    }
    val fontSize = (PREVIEW_BASE_FONT_SIZE_SP * resolved.fractionalTextSize).sp
    val lineHeight = fontSize * 1.3f
    val bottomPadding = (PREVIEW_HEIGHT_DP * SubtitleStylePolicy.bottomPaddingFraction(position)).dp
    val previewDescription = stringResource(R.string.settings_subtitle_preview_description)
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.settings_subtitle_preview_title),
            style = MaterialTheme.typography.titleMedium,
            color = appColors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PREVIEW_HEIGHT_DP.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(PreviewBackdropBrush)
                .semantics {
                    contentDescription = previewDescription
                    liveRegion = LiveRegionMode.Polite
                },
        ) {
            Text(
                text = stringResource(R.string.settings_subtitle_preview_sample),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    color = foreground,
                    shadow = outlineShadow,
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = Spacing.s12,
                        end = Spacing.s12,
                        bottom = bottomPadding,
                    )
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(backgroundColor)
                    .padding(horizontal = Spacing.s4, vertical = AppSpacing.tightGap),
            )
        }
    }
}
