/*
[INPUT]: 依赖 android.content.Context、android.content.pm.PackageManager、android.net.Uri、android.os.Build、java.io.File/FileNotFoundException/Locale、util.AppLog；依赖 kotlinx.coroutines（Dispatchers.IO、withContext）；依赖同包 MediaAccessPermissionPolicy、MediaItemEntity、MediaAccessState 与 domain.MediaType
[OUTPUT]: 导出 MediaAccessChecker 接口（check 逐条判定可访问性，hasRequiredAccess 权限预检）与默认实现 ContentResolverMediaAccessChecker
[POS]: data 层的媒体可访问性探测边界。check 先按条目 mediaType 经 MediaAccessPermissionPolicy.hasMediaTypeReadAccess 判断用户是否已授权该媒体类型，未授权类型直接返回 ACCESSIBLE 跳过检查（不误判失效，也不计入 UNKNOWN 比例）；已授权类型的 file:// 条目用 File.exists 判定，content:// 条目用 contentResolver.openAssetFileDescriptor(uri, "r") 打开后立即关闭，不读取内容；未知 scheme 与异常保守返回 UNKNOWN（异常记录 AppLog），FileNotFoundException 才是 MISSING；SecurityException 记录 AppLog 后返回 UNKNOWN；扫描前经 MediaAccessPermissionPolicy.hasRequiredMediaReadAccess 预检至少一类媒体可读，Android 14+ 部分视频授权 READ_MEDIA_VISUAL_USER_SELECTED 计入视频可读避免失效扫描被永久拒绝。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.util.AppLog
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

    /** 扫描前的权限预检；无任何媒体读取权限时返回 false，调用方应中止扫描并提示检查媒体权限。 */
    fun hasRequiredAccess(): Boolean = true
}

class ContentResolverMediaAccessChecker(context: Context) : MediaAccessChecker {
    private val appContext = context.applicationContext
    private val contentResolver = appContext.contentResolver

    override fun hasRequiredAccess(): Boolean =
        MediaAccessPermissionPolicy.hasRequiredMediaReadAccess(Build.VERSION.SDK_INT) { permission ->
            isGranted(appContext, permission)
        }

    override suspend fun check(item: MediaItemEntity): MediaAccessState {
        if (!hasReadAccessFor(item.mediaType)) return MediaAccessState.ACCESSIBLE
        return withContext(Dispatchers.IO) {
            val uri = try {
                Uri.parse(item.uri)
            } catch (error: Exception) {
                AppLog.w(TAG, "解析媒体 URI 失败 mediaId=${item.id} uri=${item.uri}", error)
                return@withContext MediaAccessState.UNKNOWN
            }
            when (uri.scheme?.lowercase(Locale.ROOT)) {
                "file" -> checkFileUri(uri)
                "content" -> checkContentUri(uri)
                // 未知或缺失 scheme 保守视为可访问，避免误删。
                else -> MediaAccessState.ACCESSIBLE
            }
        }
    }

    private fun hasReadAccessFor(mediaType: MediaType): Boolean =
        MediaAccessPermissionPolicy.hasMediaTypeReadAccess(
            sdkInt = Build.VERSION.SDK_INT,
            mediaType = mediaType,
            isGranted = { permission -> isGranted(appContext, permission) },
        )

    private fun checkFileUri(uri: Uri): MediaAccessState {
        val path = uri.path ?: return MediaAccessState.UNKNOWN
        return try {
            if (File(path).exists()) MediaAccessState.ACCESSIBLE else MediaAccessState.MISSING
        } catch (error: SecurityException) {
            AppLog.w(TAG, "检查本地媒体文件权限失败 path=$path", error)
            MediaAccessState.UNKNOWN
        } catch (error: Exception) {
            AppLog.w(TAG, "检查本地媒体文件失败 path=$path", error)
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
        } catch (error: SecurityException) {
            // 权限被撤销或条目受保护：无法判断，不计入失效。
            AppLog.w(TAG, "检查 content URI 权限失败 uri=$uri", error)
            MediaAccessState.UNKNOWN
        } catch (error: Exception) {
            // IllegalArgumentException、IllegalStateException、IOException 等保守跳过。
            AppLog.w(TAG, "检查 content URI 失败 uri=$uri", error)
            MediaAccessState.UNKNOWN
        }
    }

    private companion object {
        const val TAG = "MediaAccessChecker"

        fun isGranted(context: Context, permission: String): Boolean =
            context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }
}
