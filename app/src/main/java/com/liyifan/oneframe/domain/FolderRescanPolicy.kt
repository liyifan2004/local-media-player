/*
[INPUT]: 依赖同包的 MediaCandidate、MediaFolderTree、PlannedImportFolder、ImportSummary；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 ExistingMediaIdentity、FolderRescanPolicy（buildPlan 单文件夹重新扫描计划、staleMediaIds 失效条目筛选、resultMessage 结果文案与经 UserFacingText 读取资源的提示属性）
[POS]: domain 层的单文件夹重新扫描纯规则。HomeViewModel 用 buildPlan 按已导入文件夹的 sourcePath 过滤扫描候选并生成与首次导入一致的 PlannedImportFolder，用 staleMediaIds 识别扫描后失效条目；路径匹配、相对路径计算与排序全部委托 MediaFolderTree，无 Android 依赖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

data class ExistingMediaIdentity(
    val id: Long,
    val relativePath: String,
)

object FolderRescanPolicy {
    val MESSAGE_UP_TO_DATE: String get() = UserFacingText.string(DomainStringKey.RESCAN_UP_TO_DATE)
    val MESSAGE_NO_MEDIA: String get() = UserFacingText.string(DomainStringKey.RESCAN_NO_MEDIA)
    val MESSAGE_FOLDER_MISSING: String
        get() = UserFacingText.string(DomainStringKey.RESCAN_FOLDER_MISSING)
    val MESSAGE_FAILED: String get() = UserFacingText.string(DomainStringKey.RESCAN_FAILED)

    /**
     * 按已导入文件夹的 sourcePath 从扫描候选中构建重新扫描计划。
     * 目录匹配与相对路径规则与首次导入共用 MediaFolderTree.planImport（大小写敏感、忽略首尾斜杠，
     * 避免 Movies 误匹配 Movies2）；无候选或目录下已无媒体时返回 null。
     */
    fun buildPlan(
        importedSourcePath: String,
        importedName: String,
        candidates: List<MediaCandidate>,
    ): PlannedImportFolder? {
        if (candidates.isEmpty()) return null
        val root = MediaFolderTree.build(candidates)
        val plan = MediaFolderTree.planImport(root, setOf(importedSourcePath)).singleOrNull()
            ?: return null
        val name = importedName.ifBlank { plan.name }
        return if (name == plan.name) plan else plan.copy(name = name)
    }

    /**
     * 计算重新扫描后需移除的失效条目 id：相对路径不在本次扫描结果中的已有条目视为失效；
     * 扫描结果为空（目录下已无媒体或目录消失）时全部已有条目均为失效。
     */
    fun staleMediaIds(
        existingItems: List<ExistingMediaIdentity>,
        scannedRelativePaths: Set<String>,
    ): List<Long> = existingItems
        .filter { item -> item.relativePath !in scannedRelativePaths }
        .map { item -> item.id }

    /** 根据导入汇总生成结果提示；没有新增文件时提示已是最新。 */
    fun resultMessage(summary: ImportSummary): String =
        if (summary.filesImported > 0) {
            UserFacingText.plural(
                DomainPluralKey.HOME_RESCAN_RESULT,
                summary.filesImported,
                summary.filesImported,
            )
        } else {
            MESSAGE_UP_TO_DATE
        }
}
