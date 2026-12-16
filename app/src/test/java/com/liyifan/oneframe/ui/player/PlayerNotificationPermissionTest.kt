/*
[INPUT]: 依赖 JUnit 4；依赖主源码同包 POST_NOTIFICATIONS_MIN_SDK、shouldShowRationale、shouldAutoRequest、shouldRequestPermissionOnAllow
[OUTPUT]: 导出 PlayerNotificationPermissionTest（Android 12 及以下跳过、已授权跳过、未授权未提示展示引导、已拒绝/已暂不不再自动展示、点允许时权限请求门槛）
[POS]: ui/player 通知权限纯规则单元测试。穷举 sdkInt、hasPermission、alreadyExplained/alreadyPrompted 组合，锁定单次应用内引导与不反复打扰的行为边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerNotificationPermissionTest {

    @Test
    fun shouldShowRationale_isFalseBelowAndroid13() {
        assertFalse(shouldShowRationale(hasPermission = false, sdkInt = 26, alreadyExplained = false))
        assertFalse(shouldShowRationale(hasPermission = false, sdkInt = 32, alreadyExplained = false))
        assertFalse(shouldShowRationale(hasPermission = false, sdkInt = 32, alreadyExplained = true))
    }

    @Test
    fun shouldShowRationale_isFalseWhenPermissionGranted() {
        assertFalse(shouldShowRationale(hasPermission = true, sdkInt = 33, alreadyExplained = false))
        assertFalse(shouldShowRationale(hasPermission = true, sdkInt = 35, alreadyExplained = true))
    }

    @Test
    fun shouldShowRationale_showsOnlyWhenAndroid13PlusMissingPermissionAndNeverExplained() {
        assertTrue(shouldShowRationale(hasPermission = false, sdkInt = 33, alreadyExplained = false))
        assertTrue(shouldShowRationale(hasPermission = false, sdkInt = 35, alreadyExplained = false))
        assertFalse(shouldShowRationale(hasPermission = false, sdkInt = 33, alreadyExplained = true))
        assertFalse(shouldShowRationale(hasPermission = false, sdkInt = 35, alreadyExplained = true))
    }

    @Test
    fun shouldAutoRequest_matchesRationaleDecisionForAllStateCombinations() {
        val sdkLevels = listOf(26, 32, POST_NOTIFICATIONS_MIN_SDK, 34, 35)
        val permissionStates = listOf(false, true)
        val promptedStates = listOf(false, true)
        for (sdkInt in sdkLevels) {
            for (hasPermission in permissionStates) {
                for (prompted in promptedStates) {
                    val expected = sdkInt >= POST_NOTIFICATIONS_MIN_SDK && !hasPermission && !prompted
                    assertTrue(
                        "shouldShowRationale($hasPermission, $sdkInt, $prompted)",
                        shouldShowRationale(hasPermission, sdkInt, prompted) == expected,
                    )
                    assertTrue(
                        "shouldAutoRequest($hasPermission, $sdkInt, $prompted)",
                        shouldAutoRequest(hasPermission, sdkInt, prompted) == expected,
                    )
                }
            }
        }
    }

    @Test
    fun shouldAutoRequest_isFalseAfterUserDismissedOrSystemDenied() {
        assertFalse(shouldAutoRequest(hasPermission = false, sdkInt = 33, alreadyPrompted = true))
        assertFalse(shouldAutoRequest(hasPermission = false, sdkInt = 35, alreadyPrompted = true))
    }

    @Test
    fun shouldRequestPermissionOnAllow_requiresAndroid13PlusAndMissingPermission() {
        assertTrue(shouldRequestPermissionOnAllow(sdkInt = 33, hasPermission = false))
        assertTrue(shouldRequestPermissionOnAllow(sdkInt = 35, hasPermission = false))
        assertFalse(shouldRequestPermissionOnAllow(sdkInt = 32, hasPermission = false))
        assertFalse(shouldRequestPermissionOnAllow(sdkInt = 33, hasPermission = true))
        assertFalse(shouldRequestPermissionOnAllow(sdkInt = 35, hasPermission = true))
    }
}
