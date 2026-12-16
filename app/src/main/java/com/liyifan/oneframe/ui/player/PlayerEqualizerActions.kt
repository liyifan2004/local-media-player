/*
[INPUT]: 依赖 android.content.Context；依赖 Compose 图标 Icons.AutoMirrored.Rounded.VolumeUp；依赖 data.AppSettingsRepository、playback.PlaybackEngine；依赖 domain.AudioEqualizerPolicy、domain.EqualizerPreset、R.string.player_hud_eq_* 与 player_equalizer_unsupported 资源；依赖同包 PlayerScreenState、PlayerHud
[OUTPUT]: 导出 internal PlayerEqualizerActions（均衡器开关/预设/频段调节三个回调）
[POS]: ui/player 的均衡器动作委托。PlayerScreenActions 构造它并把 onEqualizerEnabledChange、onEqualizerPresetSelect、onEqualizerBandChange 原样转发给弹层绑定；引擎应用成功后才写 ui 与设置，失败弹 HUD（文案经 Context 取自字符串资源），并统一点按触控。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.domain.AudioEqualizerPolicy
import com.liyifan.oneframe.domain.EqualizerPreset
import com.liyifan.oneframe.playback.PlaybackEngine

internal class PlayerEqualizerActions(
    private val context: Context,
    private val engine: PlaybackEngine,
    private val settingsRepository: AppSettingsRepository,
    private val ui: PlayerScreenState,
    private val showHud: (PlayerHud) -> Unit,
    private val touchControls: () -> Unit,
) {
    val onEqualizerEnabledChange: (Boolean) -> Unit = { enabledValue ->
        if (!enabledValue) {
            val disabled = runCatching { engine.setEqualizerEnabled(false) }.getOrDefault(false)
            if (disabled) {
                ui.equalizerEnabled = false
                settingsRepository.setEqualizerEnabled(false)
            }
        } else {
            val supported = runCatching { engine.ensureEqualizer() }.getOrDefault(false)
            ui.equalizerSupported = supported
            if (supported) {
                val customBands = if (ui.equalizerPreset == EqualizerPreset.CUSTOM) {
                    clampedBandShorts(ui.equalizerValues)
                } else {
                    null
                }
                val applied = runCatching {
                    engine.applyEqualizerPreset(ui.equalizerPreset, customBands)
                }.getOrDefault(false)
                ui.equalizerEnabled = applied
                if (applied) {
                    ui.equalizerValues = engine.currentEqualizerBandValues()
                    settingsRepository.saveEqualizerState(
                        enabled = true,
                        preset = ui.equalizerPreset,
                        values = ui.equalizerValues,
                    )
                } else {
                    showHud(
                        PlayerHud(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            context.getString(R.string.player_hud_eq_enable_failed),
                        ),
                    )
                }
            } else {
                ui.equalizerEnabled = false
                showHud(
                    PlayerHud(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        context.getString(R.string.player_equalizer_unsupported),
                    ),
                )
            }
        }
        touchControls()
    }

    val onEqualizerPresetSelect: (EqualizerPreset) -> Unit = { preset ->
        val customBands = if (preset == EqualizerPreset.CUSTOM) {
            clampedBandShorts(ui.equalizerValues)
        } else {
            null
        }
        val applied = runCatching {
            engine.applyEqualizerPreset(preset, customBands)
        }.getOrDefault(false)
        ui.equalizerSupported = applied || engine.isEqualizerAvailable()
        if (applied) {
            ui.equalizerPreset = preset
            ui.equalizerEnabled = true
            ui.equalizerValues = if (preset == EqualizerPreset.CUSTOM) {
                engine.currentEqualizerBandValues()
            } else {
                AudioEqualizerPolicy.valuesFor(preset).map { it.toInt() }
            }
            settingsRepository.saveEqualizerState(
                enabled = true,
                preset = preset,
                values = ui.equalizerValues,
            )
        } else {
            showHud(
                PlayerHud(
                    Icons.AutoMirrored.Rounded.VolumeUp,
                    context.getString(R.string.player_hud_eq_preset_failed),
                ),
            )
        }
        touchControls()
    }

    val onEqualizerBandChange: (Int, Int) -> Unit = { index, level ->
        val updated = AudioEqualizerPolicy.updateBand(ui.equalizerValues, index, level)
        if (updated != ui.equalizerValues) {
            val assigned = AudioEqualizerPolicy.assignedPresetAfterManualEdit(updated)
            val applied = runCatching {
                if (assigned == EqualizerPreset.CUSTOM) {
                    engine.applyEqualizerBandValues(updated)
                } else {
                    engine.applyEqualizerPreset(assigned)
                }
            }.getOrDefault(false)
            ui.equalizerSupported = applied || engine.isEqualizerAvailable()
            if (applied) {
                ui.equalizerPreset = assigned
                ui.equalizerValues = updated
                ui.equalizerEnabled = true
                settingsRepository.saveEqualizerState(
                    enabled = true,
                    preset = assigned,
                    values = updated,
                )
            } else {
                showHud(
                    PlayerHud(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        context.getString(R.string.player_hud_eq_adjust_failed),
                    ),
                )
            }
        }
        touchControls()
    }

    private fun clampedBandShorts(values: List<Int>): List<Short> =
        values.map { level ->
            level.coerceIn(
                AudioEqualizerPolicy.MIN_GAIN_DB.toInt(),
                AudioEqualizerPolicy.MAX_GAIN_DB.toInt(),
            ).toShort()
        }
}
