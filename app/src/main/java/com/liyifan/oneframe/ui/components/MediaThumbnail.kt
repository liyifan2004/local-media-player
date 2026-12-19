/*
[INPUT]: 依赖 Compose Foundation（Image/background/border/clip）、Animation、Material3（MaterialTheme）、android.graphics.Bitmap；依赖 data.ThumbnailStore、domain.MediaType、ui.theme 的 AppIconSize/AppComponentTokens/AppIcons/MotionDuration/MotionEasing/appColors 与同包 MediaPlaceholderCover
[OUTPUT]: 导出 LocalThumbnailStore（CompositionLocal）与 MediaThumbnail 可组合函数（shape 为 null 时取 MaterialTheme.shapes.medium，iconSize 默认 AppIconSize.s28，showBorder 控制 1dp borderSubtle 描边，showPlaceholderIcon 控制生成占位封面是否显示类型图标）
[POS]: ui/components 的缩略图展示组件。首页封面拼图、最近播放卡片、目录媒体卡片与播放器音频封面共用它；加载前以 MediaPlaceholderCover 按 uri 派生的生成封面为底并叠加类型图标（可经 showPlaceholderIcon 隐藏），加载完成按 Emphasized 曲线淡入真实画面，外圈默认带 AppComponentTokens.CardBorderWidth 发丝描边并可按需关闭。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.liyifan.oneframe.data.ThumbnailStore
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.appColors

val LocalThumbnailStore = staticCompositionLocalOf<ThumbnailStore> {
    error("LocalThumbnailStore 未提供：请在 MainActivity 注入 AppContainer.thumbnailStore")
}

@Composable
fun MediaThumbnail(
    uri: String,
    mediaType: MediaType,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    contentScale: ContentScale = ContentScale.Crop,
    iconSize: Dp = AppIconSize.s28,
    showBorder: Boolean = true,
    showPlaceholderIcon: Boolean = true,
) {
    val resolvedShape = shape ?: MaterialTheme.shapes.medium
    val thumbnailStore = LocalThumbnailStore.current
    var bitmap by remember(uri, mediaType) {
        mutableStateOf(thumbnailStore.peek(uri))
    }
    LaunchedEffect(uri, mediaType) {
        if (bitmap == null) {
            bitmap = thumbnailStore.load(uri, mediaType)
        }
    }

    Box(
        modifier = modifier
            .clip(resolvedShape)
            .background(appColors.surfaceElevated)
            .then(
                if (showBorder) {
                    Modifier.border(AppComponentTokens.CardBorderWidth, appColors.borderSubtle, resolvedShape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        MediaPlaceholderCover(
            seed = uri,
            icon = if (mediaType == MediaType.VIDEO) AppIcons.Movie else AppIcons.MusicNote,
            modifier = Modifier.matchParentSize(),
            iconSize = iconSize,
            showIcon = showPlaceholderIcon,
        )
        val imageBitmap = bitmap?.asImageBitmap()
        val imageAlpha = animateFloatAsState(
            targetValue = if (imageBitmap != null) 1f else 0f,
            animationSpec = tween(durationMillis = MotionDuration.Slow, easing = MotionEasing.Emphasized),
            label = "media-thumbnail-alpha",
        )
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = imageAlpha.value },
            )
        }
    }
}
