/*
[INPUT]: 依赖 android.content.Context；依赖 Compose 图标 Icons.Rounded.Repeat；依赖 domain.AbRepeatPolicy、domain.AbRepeatState（经 PlayerItemState）；依赖 ui.formatPlaybackTime、R.string.player_hud_ab_* 资源；依赖同包 PlayerScreenState、PlayerItemState、PlayerHud、abRepeatErrorMessage
[OUTPUT]: 导出 internal PlayerAbLoopActions（setAbPointA、setAbPointB、clearAbRepeat 三个回调）
[POS]: ui/player 的 A-B 循环动作委托。PlayerScreenActions 构造它并把三个回调原样转发给队列弹层 A-B 区与调用点；校验失败经 abRepeatErrorMessage(context, error) 弹 HUD（文案取自字符串资源），成功写 itemUi 并重置节流标记。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AbRepeatPolicy
import com.liyifan.oneframe.ui.formatPlaybackTime

internal class PlayerAbLoopActions(
    private val context: Context,
    private val ui: PlayerScreenState,
    private val itemUi: PlayerItemState,
    private val showHud: (PlayerHud) -> Unit,
    private val touchControls: () -> Unit,
) {
    private fun displayedPositionMs(): Long =
        if (ui.isDraggingSeek) ui.dragSeekPositionMs else ui.currentPositionMs

    private fun knownDurationForAb(): Long? = ui.durationMs.takeIf { it > 0L }

    val setAbPointA: () -> Unit = {
        val target = displayedPositionMs().coerceAtLeast(0L)
        val knownDuration = knownDurationForAb()
        val error = AbRepeatPolicy.validateA(target, knownDuration)
        val updated = AbRepeatPolicy.setA(itemUi.abRepeatState, target, knownDuration)
        if (error == null && updated != null) {
            itemUi.abRepeatState = updated
            itemUi.lastAbLoopSeekAtMs = 0L
            itemUi.abLoopHintShown = false
            showHud(
                PlayerHud(
                    Icons.Rounded.Repeat,
                    context.getString(
                        R.string.player_hud_ab_set_a,
                        formatPlaybackTime(target),
                    ),
                ),
            )
        } else {
            showHud(
                PlayerHud(Icons.Rounded.Repeat, abRepeatErrorMessage(context, error)),
            )
        }
        touchControls()
    }

    val setAbPointB: () -> Unit = {
        val target = displayedPositionMs().coerceAtLeast(0L)
        val knownDuration = knownDurationForAb()
        val error = AbRepeatPolicy.validateB(itemUi.abRepeatState, target, knownDuration)
        val updated = AbRepeatPolicy.setB(itemUi.abRepeatState, target, knownDuration)
        if (error == null && updated != null) {
            itemUi.abRepeatState = updated
            itemUi.lastAbLoopSeekAtMs = 0L
            itemUi.abLoopHintShown = false
            showHud(
                PlayerHud(
                    Icons.Rounded.Repeat,
                    context.getString(
                        R.string.player_hud_ab_set_b,
                        formatPlaybackTime(target),
                    ),
                ),
            )
        } else {
            showHud(
                PlayerHud(Icons.Rounded.Repeat, abRepeatErrorMessage(context, error)),
            )
        }
        touchControls()
    }

    val clearAbRepeat: () -> Unit = {
        itemUi.abRepeatState = AbRepeatPolicy.clear()
        itemUi.lastAbLoopSeekAtMs = 0L
        itemUi.abLoopHintShown = false
        showHud(
            PlayerHud(
                Icons.Rounded.Repeat,
                context.getString(R.string.player_hud_ab_cleared),
            ),
        )
        touchControls()
    }
}
