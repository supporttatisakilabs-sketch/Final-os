package com.example.system

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

object ScreenshotCaptureHelper {

    suspend fun captureAndSave(
        activity: Activity?,
        targetView: View?,
        outputDir: File
    ): Result<File> {
        val view = targetView ?: activity?.window?.decorView
            ?: return Result.failure(IllegalStateException("No desktop surface available to capture"))
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)

        val bitmap = withContext(Dispatchers.Main) {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val window = activity?.window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && window != null) {
                val pixelCopyOk = suspendCancellableCoroutine<Boolean> { cont ->
                    runCatching {
                        PixelCopy.request(
                            window,
                            bmp,
                            { result ->
                                if (cont.isActive) cont.resume(result == PixelCopy.SUCCESS)
                            },
                            Handler(Looper.getMainLooper())
                        )
                    }.onFailure {
                        if (cont.isActive) cont.resume(false)
                    }
                }
                if (!pixelCopyOk) {
                    val canvas = Canvas(bmp)
                    view.draw(canvas)
                }
            } else {
                val canvas = Canvas(bmp)
                view.draw(canvas)
            }
            bmp
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                if (!outputDir.exists()) outputDir.mkdirs()
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val outFile = File(outputDir, "Screenshot_$stamp.png")
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 96, fos)
                }
                bitmap.recycle()
                outFile
            }
        }
    }
}
