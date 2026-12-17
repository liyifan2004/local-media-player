/*
[INPUT]: 依赖 Compose UI Test（createComposeRule、isSelectable、hasText、断言）、SharedPreferences、AppSettingsRepository、LocalAppSettingsRepository、ThumbnailStore、LocalThumbnailStore、SettingsRoute、OneFrameTheme、appColors、InkGiltPalette、domain.AppThemeId 与 R.string 的 settings_theme_*_title 字符串资源
[OUTPUT]: 导出 SettingsScreenTest（点击墨夜鎏金主题卡后选中态、全局强调色与持久化同步更新，以及 1.5×/2.0× 大字号下设置主题分组仍可见 2 个仪器测试，并备份/恢复本机设置）
[POS]: androidTest 的设置页主题切换测试。挂载真实 SettingsRoute 与 OneFrameTheme，验证默认锌白石墨、卡片单选语义、主题令牌生效与 SharedPreferences 持久化；主题卡文案从 targetContext 字符串资源动态读取以兼容中英文环境。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.ThumbnailStore
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.ui.components.LocalThumbnailStore
import com.liyifan.oneframe.ui.theme.InkGiltPalette
import com.liyifan.oneframe.ui.theme.OneFrameTheme
import com.liyifan.oneframe.ui.theme.appColors
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private lateinit var preferences: SharedPreferences
    private var backup: Map<String, Any?> = emptyMap()

    @Before
    fun clearSettingsWithBackup() {
        preferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        backup = preferences.all.toMap()
        preferences.edit().clear().commit()
    }

    @After
    fun restoreSettings() {
        val editor = preferences.edit().clear()
        backup.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Float -> editor.putFloat(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Long -> editor.putLong(key, value)
                is Int -> editor.putInt(key, value)
            }
        }
        editor.commit()
    }

    @Test
    fun selecting_ink_gilt_theme_updates_selection_palette_and_persistence() {
        val repository = AppSettingsRepository(context)
        val thumbnailStore = ThumbnailStore(context)
        composeRule.setContent {
            val settings by repository.settings.collectAsState()
            CompositionLocalProvider(
                LocalAppSettingsRepository provides repository,
                LocalThumbnailStore provides thumbnailStore,
            ) {
                OneFrameTheme(themeId = settings.themeId) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SettingsRoute(onBack = {})
                        Text(
                            text = if (appColors.accent == InkGiltPalette.accent) {
                                "GILT_ACTIVE"
                            } else {
                                "OTHER_THEME"
                            },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
        val zincLightTitle = context.getString(R.string.settings_theme_zinc_light_title)
        val inkGiltTitle = context.getString(R.string.settings_theme_ink_gilt_title)
        val appearanceTitle = context.getString(R.string.settings_section_appearance)
        composeRule.onNodeWithText(appearanceTitle).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText(zincLightTitle) and isSelectable()).assertIsSelected()
        composeRule.onNodeWithText("OTHER_THEME").assertIsDisplayed()

        composeRule.onNode(hasText(inkGiltTitle) and isSelectable()).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasText(inkGiltTitle) and isSelectable()).assertIsSelected()
        composeRule.onNode(hasText(zincLightTitle) and isSelectable()).assertIsNotSelected()
        composeRule.onNodeWithText("GILT_ACTIVE").assertIsDisplayed()
        assertEquals(AppThemeId.INK_GILT, repository.settings.value.themeId)
        assertEquals(AppThemeId.INK_GILT, AppSettingsRepository(context).settings.value.themeId)
    }
    @Test
    fun large_font_scale_keeps_settings_theme_groups_visible() {
        val repository = AppSettingsRepository(context)
        val thumbnailStore = ThumbnailStore(context)
        val scale = mutableStateOf(1.5f)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppSettingsRepository provides repository,
                LocalThumbnailStore provides thumbnailStore,
            ) {
                OneFrameTheme(themeId = AppThemeId.PAPER_CINNABAR, fontScale = scale.value) {
                    SettingsRoute(onBack = {})
                }
            }
        }
        val appearanceTitle = context.getString(R.string.settings_section_appearance)
        val lightGroup = context.getString(R.string.settings_theme_group_light)
        composeRule.onNodeWithText(appearanceTitle).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(lightGroup).assertIsDisplayed()
        composeRule.onAllNodesWithText(appearanceTitle).onFirst().assertIsDisplayed()

        composeRule.runOnUiThread { scale.value = 2.0f }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(lightGroup).assertIsDisplayed()
        composeRule.onAllNodesWithText(appearanceTitle).onFirst().assertIsDisplayed()
    }

    @Test
    fun compact_landscape_and_max_font_keep_settings_header_and_theme_group_visible() {
        val repository = AppSettingsRepository(context)
        val thumbnailStore = ThumbnailStore(context)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppSettingsRepository provides repository,
                LocalThumbnailStore provides thumbnailStore,
            ) {
                Box(modifier = Modifier.width(320.dp).height(320.dp)) {
                    OneFrameTheme(themeId = AppThemeId.PINE_PERSIMMON, fontScale = 2.0f) {
                        SettingsRoute(onBack = {})
                    }
                }
            }
        }
        val appearanceTitle = context.getString(R.string.settings_section_appearance)
        val lightGroup = context.getString(R.string.settings_theme_group_light)
        composeRule.onNodeWithText(appearanceTitle).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(appearanceTitle).onFirst().assertIsDisplayed()
        composeRule.onNodeWithText(lightGroup).assertIsDisplayed()
    }

    @Test
    fun setting_descriptions_collapse_until_info_icon_is_tapped() {
        val repository = AppSettingsRepository(context)
        val thumbnailStore = ThumbnailStore(context)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalAppSettingsRepository provides repository,
                LocalThumbnailStore provides thumbnailStore,
            ) {
                OneFrameTheme(themeId = AppThemeId.ZINC_LIGHT) {
                    SettingsRoute(onBack = {})
                }
            }
        }
        val appearanceTitle = context.getString(R.string.settings_section_appearance)
        val subtitle = context.getString(R.string.settings_follow_system_subtitle)
        val showDetails = context.getString(R.string.components_show_details)
        composeRule.onNodeWithText(appearanceTitle).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(subtitle).assertDoesNotExist()
        composeRule.onAllNodesWithContentDescription(showDetails).onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(subtitle).onFirst().assertIsDisplayed()
    }

    @Test
    fun selecting_theme_card_while_following_system_turns_follow_off_and_selects_clicked_theme() {
        val repository = AppSettingsRepository(context)
        val thumbnailStore = ThumbnailStore(context)
        composeRule.setContent {
            val settings by repository.settings.collectAsState()
            CompositionLocalProvider(
                LocalAppSettingsRepository provides repository,
                LocalThumbnailStore provides thumbnailStore,
            ) {
                OneFrameTheme(
                    themeId = settings.themeId,
                    followSystemTheme = settings.followSystemTheme,
                ) {
                    SettingsRoute(onBack = {})
                }
            }
        }
        val appearanceTitle = context.getString(R.string.settings_section_appearance)
        val followTitle = context.getString(R.string.settings_follow_system_title)
        val inkGiltTitle = context.getString(R.string.settings_theme_ink_gilt_title)
        composeRule.onNodeWithText(appearanceTitle).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(followTitle).onFirst().performClick()
        composeRule.waitForIdle()
        assertEquals(true, repository.settings.value.followSystemTheme)

        composeRule.onNode(hasText(inkGiltTitle) and isSelectable()).performClick()
        composeRule.waitForIdle()
        assertEquals(false, repository.settings.value.followSystemTheme)
        assertEquals(AppThemeId.INK_GILT, repository.settings.value.themeId)
        composeRule.onNode(hasText(inkGiltTitle) and isSelectable()).assertIsSelected()
    }

}
