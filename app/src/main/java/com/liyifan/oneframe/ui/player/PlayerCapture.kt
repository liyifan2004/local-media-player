/*
[INPUT]: 依赖 android.content.ContentValues/Context、android.graphics.Bitmap、android.os（Build、Environment、Handler、Looper）、android.provider.MediaStore、android.view（PixelCopy、SurfaceView）、androidx.annotation.RequiresApi、androidx.media3（UnstableApi、PlayerView）、R.string.player_capture_* 资源、kotlinx.coroutines（CancellationException、CoroutineScope、CoroutineStart、Dispatchers、isActive、launch、withContext）、java.io（ByteArrayOutputStream、File、IOException）、domain（CaptureImageFormat、MediaCapturePolicy）
[OUTPUT]: 导出 CaptureResult（Success/Failure）与 PlayerCapture.captureFrame
[POS]: ui/player 的视频截图抓帧与落盘器。PlayerScreen 在用户点击「保存当前画面」时调用；主线程经 PixelCopy 从 PlayerView 的 SurfaceView 抓取当前帧，IO 线程压缩为 PNG 并保存到 MediaStore（API 29+）或应用专属目录 Pictures/OneFrame（API 26–28），结果回调主线程，成功/失败提示经 Context 取自字符串资源；不全局持有 PlayerView。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.annotation.RequiresApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.CaptureImageFormat
import com.liyifan.oneframe.domain.MediaCapturePolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

internal sealed interface CaptureResult {
    data class Success(val message: String) : CaptureResult
    data class Failure(val message: String) : CaptureResult
}

@androidx.annotation.OptIn(UnstableApi::class)
internal object PlayerCapture {
    private const val PNG_QUALITY: Int = 100

    @androidx.annotation.OptIn(UnstableApi::class)
    fun captureFrame(
        context: Context,
        playerView: PlayerView?,
        title: String,
        scope: CoroutineScope,
        onResult: (CaptureResult) -> Unit,
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            Handler(Looper.getMainLooper()).post {
                captureFrame(context, playerView, title, scope, onResult)
            }
            return
        }
        val surfaceView = runCatching {
            playerView?.videoSurfaceView as? SurfaceView
        }.getOrNull()
        if (surfaceView == null) {
            onResult(CaptureResult.Failure(context.getString(R.string.player_capture_unavailable)))
            return
        }
        val width = surfaceView.width
        val height = surfaceView.height
        if (MediaCapturePolicy.fitDimensions(width, height) == null) {
            onResult(CaptureResult.Failure(context.getString(R.string.player_capture_unavailable)))
            return
        }
        val bitmap = runCatching {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        }.getOrNull()
        if (bitmap == null) {
            onResult(CaptureResult.Failure(context.getString(R.string.player_capture_failed)))
            return
        }
        val appContext = context.applicationContext ?: context
        val mainHandler = Handler(Looper.getMainLooper())
        val request = runCatching {
            PixelCopy.request(
                surfaceView,
                bitmap,
                { copyResult ->
                    if (copyResult != PixelCopy.SUCCESS) {
                        if (!bitmap.isRecycled) bitmap.recycle()
                        onResult(CaptureResult.Failure(context.getString(R.string.player_capture_failed)))
                    } else {
                        persistCapturedBitmap(
                            appContext = appContext,
                            bitmap = bitmap,
                            title = title,
                            scope = scope,
                            onResult = onResult,
                        )
                    }
                },
                mainHandler,
            )
        }
        if (request.isFailure) {
            if (!bitmap.isRecycled) bitmap.recycle()
            onResult(CaptureResult.Failure(context.getString(R.string.player_capture_failed)))
        }
    }

    private fun persistCapturedBitmap(
        appContext: Context,
        bitmap: Bitmap,
        title: String,
        scope: CoroutineScope,
        onResult: (CaptureResult) -> Unit,
    ) {
        if (!scope.isActive) {
            if (!bitmap.isRecycled) bitmap.recycle()
            return
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                val result = withContext(Dispatchers.IO) {
                    saveCapturedBitmap(appContext, bitmap, title)
                }
                onResult(result)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                onResult(CaptureResult.Failure(appContext.getString(R.string.player_capture_failed)))
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    private fun saveCapturedBitmap(
        context: Context,
        sourceBitmap: Bitmap,
        title: String,
    ): CaptureResult {
        val fit = MediaCapturePolicy.fitDimensions(sourceBitmap.width, sourceBitmap.height)
            ?: return CaptureResult.Failure(
                context.getString(R.string.player_capture_unavailable),
            )
        val scaledBitmap = if (fit.width == sourceBitmap.width && fit.height == sourceBitmap.height) {
            sourceBitmap
        } else {
            Bitmap.createScaledBitmap(sourceBitmap, fit.width, fit.height, true)
        }
        return try {
            val format = CaptureImageFormat.PNG
            val bytes = ByteArrayOutputStream()
            val compressed = scaledBitmap.compress(
                Bitmap.CompressFormat.PNG,
                PNG_QUALITY,
                bytes,
            )
            if (!compressed) {
                return CaptureResult.Failure(context.getString(R.string.player_capture_failed))
            }
            val fileName = MediaCapturePolicy.buildFileName(
                title = title,
                timestampMs = System.currentTimeMillis(),
                format = format,
            )
            val payload = bytes.toByteArray()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStore(context, fileName, payload, format)
            } else {
                saveToAppStorage(context, fileName, payload)
            }
        } catch (error: Throwable) {
            CaptureResult.Failure(context.getString(R.string.player_capture_failed))
        } finally {
            if (scaledBitmap !== sourceBitmap && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToMediaStore(
        context: Context,
        fileName: String,
        payload: ByteArray,
        format: CaptureImageFormat,
    ): CaptureResult {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
            put(MediaStore.Images.Media.RELATIVE_PATH, MediaCapturePolicy.RELATIVE_PATH)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return CaptureResult.Failure(context.getString(R.string.player_capture_failed))
        return try {
            val outputStream = resolver.openOutputStream(uri)
                ?: throw IOException("无法打开截图输出流")
            outputStream.use { stream -> stream.write(payload) }
            val completed = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, completed, null, null)
            CaptureResult.Success(context.getString(R.string.player_capture_saved))
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            CaptureResult.Failure(context.getString(R.string.player_capture_failed))
        }
    }

    private fun saveToAppStorage(
        context: Context,
        fileName: String,
        payload: ByteArray,
    ): CaptureResult {
        val picturesDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            ?: return CaptureResult.Failure(context.getString(R.string.player_capture_failed))
        val targetDir = File(picturesDir, MediaCapturePolicy.DIRECTORY_NAME)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            return CaptureResult.Failure(context.getString(R.string.player_capture_failed))
        }
        val targetFile = File(targetDir, fileName)
        return try {
            targetFile.outputStream().use { stream -> stream.write(payload) }
            CaptureResult.Success(context.getString(R.string.player_capture_saved_app_storage))
        } catch (error: Exception) {
            CaptureResult.Failure(context.getString(R.string.player_capture_failed))
        }
    }
}
