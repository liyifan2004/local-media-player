/*
[INPUT]: 依赖 java.io.File 与同包 UpdateVerification
[OUTPUT]: 导出 ApkValidation（MissingPackage / InvalidPath / Ready）与 UpdateInstallPolicy.validateApk
[POS]: update 包的待安装 APK 校验纯规则。UpdateManager 在用户触发安装与授权返回续装前统一经它判定更新包存在且位于 filesDir/updates 内；不依赖 Android 运行时，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import java.io.File

sealed interface ApkValidation {
    data object MissingPackage : ApkValidation
    data object InvalidPath : ApkValidation
    data class Ready(val apkFile: File) : ApkValidation
}

object UpdateInstallPolicy {
    /** 校验待安装 APK：缺失或不存在的路径视为更新包丢失，存在但越出更新目录视为路径不合法。 */
    fun validateApk(updatesDirectory: File, apkPath: String?): ApkValidation {
        if (apkPath == null) return ApkValidation.MissingPackage
        val apkFile = File(apkPath)
        if (!apkFile.exists()) return ApkValidation.MissingPackage
        if (!UpdateVerification.isPathInsideUpdatesDir(updatesDirectory, apkFile)) {
            return ApkValidation.InvalidPath
        }
        return ApkValidation.Ready(apkFile)
    }
}
