/*
[INPUT]: 依赖 Compose UI Test（createComposeRule、isSelectable、hasText、断言）、SharedPreferences、AppSettingsRepository、LocalAppSettingsRepository、SettingsRoute、LocalMediaPlayerTheme、appColors、AmberDuskPalette 与 domain.AppThemeId
[OUTPUT]: 导出 SettingsScreenTest（点击暖琥珀主题卡后选中态、全局强调色与持久化同步更新 1 个仪器测试，并备份/恢复本机设置）
[POS]: androidTest 的设置页主题切换测试。挂载真实 SettingsRoute 与 LocalMediaPlayerTheme，验证卡片单选语义、主题令牌生效与 SharedPreferences 持久化。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.liyifan.localmediaplayer.data.AppSettingsRepository
import com.liyifan.localmediaplayer.domain.AppThemeId
import com.liyifan.localmediaplayer.ui.theme.AmberDuskPalette
import com.liyifan.localmediaplayer.ui.theme.LocalMediaPlayerTheme
import com.liyifan.localmediaplayer.ui.theme.appColors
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
    fun selecting_amber_theme_updates_selection_palette_and_persistence() {
        val repository = AppSettingsRepository(context)
        composeRule.setContent {
            val settings by repository.settings.collectAsState()
            CompositionLocalProvider(LocalAppSettingsRepository provides repository) {
                LocalMediaPlayerTheme(themeId = settings.themeId) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SettingsRoute(onBack = {})
                        Text(
                            text = if (appColors.accent == AmberDuskPalette.accent) {
                                "AMBER_ACTIVE"
                            } else {
                                "OTHER_THEME"
                            },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
        composeRule.onNode(hasText("极光夜色") and isSelectable()).assertIsSelected()
        composeRule.onNodeWithText("OTHER_THEME").assertIsDisplayed()

        composeRule.onNode(hasText("暖琥珀") and isSelectable()).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasText("暖琥珀") and isSelectable()).assertIsSelected()
        composeRule.onNode(hasText("极光夜色") and isSelectable()).assertIsNotSelected()
        composeRule.onNodeWithText("AMBER_ACTIVE").assertIsDisplayed()
        assertEquals(AppThemeId.AMBER_DUSK, repository.settings.value.themeId)
        assertEquals(AppThemeId.AMBER_DUSK, AppSettingsRepository(context).settings.value.themeId)
    }
}
