/*
[INPUT]: 依赖 Compose foundation 布局/背景、MaterialTheme、runtime Composable、semantics（contentDescription、polite liveRegion、semantics）、ui.res.stringResource 与 R.string.components_loading、ui.Modifier、ui.theme（appColors、AppSpacing、Spacing）
[OUTPUT]: 导出 SkeletonPlaceholder 与 HomeSkeletonPlaceholder 可组合函数
[POS]: ui/components 的骨架屏占位组件。首页数据加载时展示静态卡片占位，不使用无限 shimmer（天然遵循减弱动态效果）；HomeSkeletonPlaceholder 根节点携带「加载中」contentDescription 与 polite liveRegion，加载完成后由真实内容替换。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
fun SkeletonPlaceholder(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
) {
    Spacer(
        modifier = modifier
            .clip(shape)
            .background(appColors.surfaceElevated),
    )
}

/** 首页加载骨架：继续观看 Hero + 两个文件夹卡片占位，静态无动画。 */
@Composable
fun HomeSkeletonPlaceholder(modifier: Modifier = Modifier) {
    val loadingDescription = stringResource(R.string.components_loading)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = AppSpacing.screenHorizontal,
                vertical = AppSpacing.screenTop,
            )
            .semantics {
                contentDescription = loadingDescription
                liveRegion = LiveRegionMode.Polite
            },
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sectionGap),
    ) {
        SkeletonPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            repeat(2) {
                SkeletonPlaceholder(
                    modifier = Modifier
                        .weight(1f)
                        .height(140.dp),
                )
            }
        }
        Spacer(Modifier.height(Spacing.s8))
    }
}
