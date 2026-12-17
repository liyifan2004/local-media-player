/*
[INPUT]: 依赖 Compose Foundation/Animation/Material 图标、android.graphics.Bitmap；依赖 data.ThumbnailStore、domain.MediaType、ui.theme 的 AppIconSize/AppComponentTokens/MotionDuration/MotionEasing/appColors（thumbnailPlaceholderIcon）
[OUTPUT]: 导出 LocalThumbnailStore（CompositionLocal）与 MediaThumbnail 可组合函数（shape 为 null 时取 MaterialTheme.shapes.medium，iconSize 默认 AppIconSize.s28，showBorder 控制 1dp borderSubtle 描边）
[POS]: ui/components 的缩略图展示组件。首页封面拼图、最近播放卡片、目录媒体卡片与播放器音频封面共用它；加载中显示 surfaceElevated 纯色占位与类型图标，加载完成按 Emphasized 曲线淡入真实画面，外圈默认带 AppComponentTokens.CardBorderWidth 发丝描边并可按需关闭，占位图标取 appColors.thumbnailPlaceholderIcon。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.thumbnailPlaceholderIcon

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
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
        Icon(
            imageVector = if (mediaType == MediaType.VIDEO) {
                AppIcons.Movie
            } else {
                AppIcons.MusicNote
            },
            contentDescription = null,
            tint = appColors.thumbnailPlaceholderIcon,
            modifier = Modifier.size(iconSize),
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
