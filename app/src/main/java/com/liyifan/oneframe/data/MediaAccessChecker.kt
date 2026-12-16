/*
[INPUT]: 依赖 android.content.Context、android.content.pm.PackageManager、android.net.Uri、android.os.Build、java.io.File/FileNotFoundException/Locale；依赖 kotlinx.coroutines（Dispatchers.IO、withContext）；依赖同包 MediaItemEntity、MediaAccessState
[OUTPUT]: 导出 MediaAccessChecker 接口（check 逐条判定可访问性，hasRequiredAccess 权限预检）与默认实现 ContentResolverMediaAccessChecker
[POS]: data 层的媒体可访问性探测边界。file:// 条目用 File.exists 判定；content:// 条目用 contentResolver.openAssetFileDescriptor(uri, "r") 打开后立即关闭，不读取内容；未知 scheme 与异常保守返回 UNKNOWN，FileNotFoundException 才是 MISSING；SecurityException 返回 UNKNOWN；扫描前要求完整媒体读取权限（Android 14+ 部分授权视为不足），避免权限问题导致批量误判。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileNotFoundException
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface MediaAccessChecker {
    /**
     * 判定单条媒体条目的可访问性：
     * ACCESSIBLE 表示原始文件仍可打开；MISSING 表示原始文件确定不存在；
     * UNKNOWN 表示无法安全判断，调用方不得将其视作失效删除。
     */
    suspend fun check(item: MediaItemEntity): MediaAccessState

    /** 扫描前的权限预检；返回 false 时调用方应中止扫描并提示检查媒体权限。 */
    fun hasRequiredAccess(): Boolean = true
}

class ContentResolverMediaAccessChecker(context: Context) : MediaAccessChecker {
    private val appContext = context.applicationContext
    private val contentResolver = appContext.contentResolver

    override fun hasRequiredAccess(): Boolean = hasFullMediaReadPermission(appContext)

    override suspend fun check(item: MediaItemEntity): MediaAccessState =
        withContext(Dispatchers.IO) {
            val uri = try {
                Uri.parse(item.uri)
            } catch (_: Exception) {
                return@withContext MediaAccessState.UNKNOWN
            }
            when (uri.scheme?.lowercase(Locale.ROOT)) {
                "file" -> checkFileUri(uri)
                "content" -> checkContentUri(uri)
                // 未知或缺失 scheme 保守视为可访问，避免误删。
                else -> MediaAccessState.ACCESSIBLE
            }
        }

    private fun checkFileUri(uri: Uri): MediaAccessState {
        val path = uri.path ?: return MediaAccessState.UNKNOWN
        return try {
            if (File(path).exists()) MediaAccessState.ACCESSIBLE else MediaAccessState.MISSING
        } catch (_: SecurityException) {
            MediaAccessState.UNKNOWN
        } catch (_: Exception) {
            MediaAccessState.UNKNOWN
        }
    }

    private fun checkContentUri(uri: Uri): MediaAccessState {
        return try {
            val descriptor = contentResolver.openAssetFileDescriptor(uri, "r")
            if (descriptor == null) {
                MediaAccessState.UNKNOWN
            } else {
                descriptor.use { MediaAccessState.ACCESSIBLE }
            }
        } catch (_: FileNotFoundException) {
            MediaAccessState.MISSING
        } catch (_: SecurityException) {
            // 权限被撤销或条目受保护：无法判断，不计入失效。
            MediaAccessState.UNKNOWN
        } catch (_: Exception) {
            // IllegalArgumentException、IllegalStateException、IOException 等保守跳过。
            MediaAccessState.UNKNOWN
        }
    }

    private companion object {
        fun hasFullMediaReadPermission(context: Context): Boolean = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                isGranted(context, android.Manifest.permission.READ_MEDIA_VIDEO) &&
                    isGranted(context, android.Manifest.permission.READ_MEDIA_AUDIO)

            else -> isGranted(context, android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        fun isGranted(context: Context, permission: String): Boolean =
            context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }
}
