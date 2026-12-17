/*
[INPUT]: 依赖 android.content.Context；依赖 Compose 图标 AppIcons.VolumeUp；依赖 data.AppSettingsRepository、playback.PlaybackEngine；依赖 domain.AudioEqualizerPolicy、domain.EqualizerPreset、R.string.player_hud_eq_* 与 player_equalizer_unsupported 资源；依赖同包 PlayerScreenState、PlayerHud
[OUTPUT]: 导出 internal PlayerEqualizerActions（均衡器开关/预设/频段预览与提交回调）
[POS]: ui/player 的均衡器动作委托。PlayerScreenActions 构造它并把开关、预设、频段预览与提交回调转发给弹层绑定；拖动频段期间 preview 只应用引擎与更新 UI，不写设置仓库，松手时 commit 再保存一次（拖动节流持久化边界），引擎应用失败弹 HUD（文案经 Context 取自字符串资源），并统一点按触控。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.Context
import com.liyifan.oneframe.ui.theme.AppIcons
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
                ui.applyEqualizerEnabled(false)
                settingsRepository.setEqualizerEnabled(false)
            }
        } else {
            val supported = runCatching { engine.ensureEqualizer() }.getOrDefault(false)
            ui.applyEqualizerSupported(supported)
            if (supported) {
                val customBands = if (ui.equalizerPreset == EqualizerPreset.CUSTOM) {
                    clampedBandShorts(ui.equalizerValues)
                } else {
                    null
                }
                val applied = runCatching {
                    engine.applyEqualizerPreset(ui.equalizerPreset, customBands)
                }.getOrDefault(false)
                ui.applyEqualizerEnabled(applied)
                if (applied) {
                    ui.applyEqualizerValues(engine.currentEqualizerBandValues())
                    settingsRepository.saveEqualizerState(
                        enabled = true,
                        preset = ui.equalizerPreset,
                        values = ui.equalizerValues,
                    )
                } else {
                    showHud(
                        PlayerHud(
                            AppIcons.VolumeUp,
                            context.getString(R.string.player_hud_eq_enable_failed),
                        ),
                    )
                }
            } else {
                ui.applyEqualizerEnabled(false)
                showHud(
                    PlayerHud(
                        AppIcons.VolumeUp,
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
        ui.applyEqualizerSupported(applied || engine.isEqualizerAvailable())
        if (applied) {
            ui.applyEqualizerPreset(preset)
            ui.applyEqualizerEnabled(true)
            ui.applyEqualizerValues(
                if (preset == EqualizerPreset.CUSTOM) {
                    engine.currentEqualizerBandValues()
                } else {
                    AudioEqualizerPolicy.valuesFor(preset).map { it.toInt() }
                },
            )
            settingsRepository.saveEqualizerState(
                enabled = true,
                preset = preset,
                values = ui.equalizerValues,
            )
        } else {
            showHud(
                PlayerHud(
                    AppIcons.VolumeUp,
                    context.getString(R.string.player_hud_eq_preset_failed),
                ),
            )
        }
        touchControls()
    }

    /** 拖动频段时应用引擎并更新界面，不持久化设置；松手后由 commit 写盘一次。 */
    val onEqualizerBandPreview: (Int, Int) -> Unit = { index, level ->
        updateBand(index = index, level = level, persist = false)
    }

    val onEqualizerBandChange: (Int, Int) -> Unit = { index, level ->
        updateBand(index = index, level = level, persist = true)
    }

    private fun updateBand(index: Int, level: Int, persist: Boolean) {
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
            ui.applyEqualizerSupported(applied || engine.isEqualizerAvailable())
            if (applied) {
                ui.applyEqualizerPreset(assigned)
                ui.applyEqualizerValues(updated)
                ui.applyEqualizerEnabled(true)
                if (persist) {
                    settingsRepository.saveEqualizerState(
                        enabled = true,
                        preset = assigned,
                        values = updated,
                    )
                }
            } else if (persist) {
                showHud(
                    PlayerHud(
                        AppIcons.VolumeUp,
                        context.getString(R.string.player_hud_eq_adjust_failed),
                    ),
                )
            }
        }
        if (persist) touchControls()
    }

    private fun clampedBandShorts(values: List<Int>): List<Short> =
        values.map { level ->
            level.coerceIn(
                AudioEqualizerPolicy.MIN_GAIN_DB.toInt(),
                AudioEqualizerPolicy.MAX_GAIN_DB.toInt(),
            ).toShort()
        }
}
