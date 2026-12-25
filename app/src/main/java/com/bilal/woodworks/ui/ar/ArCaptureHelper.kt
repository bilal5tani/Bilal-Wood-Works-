package com.bilal.woodworks.ui.ar

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

/**
 * Helper for AR photo capture (PixelCopy), optional 15s MP4 recording (MediaRecorder Surface),
 * branded warm-wood watermarking, scoped-storage Gallery export (no legacy permissions),
 * and FileProvider share sheets (WhatsApp-friendly with optional Quotation PDF attachment).
 */
object ArCaptureHelper {
    const val MAX_VIDEO_SECONDS = 15

    /** Finds the largest valid attached [SurfaceView] (used by ARSceneView). */
    fun findArSurfaceView(rootView: View): SurfaceView? {
        var best: SurfaceView? = null
        var bestArea = 0L
        fun walk(v: View) {
            if (v is SurfaceView) {
                val valid = v.isAttachedToWindow && v.isShown && v.width > 16 && v.height > 16 &&
                    v.holder.surface?.isValid == true
                val area = v.width.toLong() * v.height.toLong()
                if (valid && area > bestArea) {
                    best = v
                    bestArea = area
                }
            }
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) {
                    walk(v.getChildAt(i))
                }
            }
        }
        walk(rootView)
        return best
    }

    /** Captures a single AR frame from the active [SurfaceView] using PixelCopy. */
    suspend fun captureSurfaceBitmap(rootView: View): Bitmap? {
        val sv = findArSurfaceView(rootView) ?: return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
        val bmp = runCatching {
            Bitmap.createBitmap(sv.width, sv.height, Bitmap.Config.ARGB_8888)
        }.getOrNull() ?: return null

        return suspendCancellableCoroutine { cont ->
            try {
                PixelCopy.request(
                    sv,
                    bmp,
                    { result ->
                        if (cont.isActive) {
                            if (result == PixelCopy.SUCCESS) {
                                cont.resume(bmp)
                            } else {
                                bmp.recycle()
                                cont.resume(null)
                            }
                        } else {
                            bmp.recycle()
                        }
                    },
                    Handler(Looper.getMainLooper())
                )
            } catch (_: Throwable) {
                bmp.recycle()
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    /**
     * Draws a crisp branded warm-espresso watermark banner at the bottom of the AR photo
     * containing shop name, design title, total cost, and optional dimensions line.
     */
    fun applyBrandWatermark(
        rawBitmap: Bitmap,
        shopName: String,
        designTitle: String,
        totalLabel: String,
        dimensionsLabel: String,
        showDimensions: Boolean
    ): Bitmap {
        val result = rawBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val w = result.width.toFloat()
        val h = result.height.toFloat()
        val pad = (w * 0.036f).coerceAtLeast(18f)
        val barHeight = (h * (if (showDimensions) 0.145f else 0.115f)).coerceIn(96f, 260f)
        val top = h - barHeight - pad * 0.7f
        val rect = RectF(pad, top, w - pad, h - pad * 0.7f)
        val radius = (barHeight * 0.18f).coerceIn(18f, 36f)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(228, 28, 20, 14) // warm espresso
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.004f).coerceIn(2f, 5f)
            color = android.graphics.Color.argb(200, 232, 163, 61) // warm amber #E8A33D
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        val textPadX = rect.left + barHeight * 0.22f
        val maxTextW = rect.width() * 0.62f

        val shopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(232, 163, 61)
            textSize = (barHeight * 0.21f).coerceIn(18f, 44f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = (barHeight * 0.25f).coerceIn(20f, 52f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dimsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(215, 241, 233, 223)
            textSize = (barHeight * 0.17f).coerceIn(14f, 34f)
        }
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(232, 163, 61)
            textSize = (barHeight * 0.28f).coerceIn(22f, 56f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(210, 241, 233, 223)
            textSize = (barHeight * 0.15f).coerceIn(12f, 28f)
            textAlign = Paint.Align.RIGHT
        }

        val cleanShop = shopName.ifBlank { "WoodCraft 3D" }
        val line1Y = rect.top + barHeight * 0.30f
        val line2Y = rect.top + barHeight * 0.60f
        canvas.drawText(ellipsize(cleanShop, shopPaint, maxTextW), textPadX, line1Y, shopPaint)
        canvas.drawText(ellipsize(designTitle, titlePaint, maxTextW), textPadX, line2Y, titlePaint)
        if (showDimensions) {
            val line3Y = rect.top + barHeight * 0.85f
            canvas.drawText(ellipsize(dimensionsLabel, dimsPaint, rect.width() - barHeight * 0.44f), textPadX, line3Y, dimsPaint)
        }

        val rightX = rect.right - barHeight * 0.22f
        canvas.drawText("1:1 AR", rightX, line1Y, badgePaint)
        canvas.drawText(totalLabel, rightX, line2Y, pricePaint)

        return result
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    /** Writes the bitmap to `cacheDir/snapshots/` so it can be shared via the existing FileProvider. */
    suspend fun writeCacheSnapshot(context: Context, bitmap: Bitmap, prefix: String = "ar_capture"): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "snapshots").apply { mkdirs() }
            val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            file
        }

    /** Saves a JPEG image into Gallery using MediaStore + scoped storage (no legacy storage permission). */
    suspend fun savePhotoToGallery(context: Context, bitmap: Bitmap, title: String): Uri? =
        withContext(Dispatchers.IO) {
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "design" }
            val fileName = "WoodCraft_AR_${safeName}_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/WoodCraft 3D")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            val ok = runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
                } ?: false
            }.getOrDefault(false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                runCatching { resolver.update(uri, values, null, null) }
            }
            if (ok) uri else {
                runCatching { resolver.delete(uri, null, null) }
                null
            }
        }

    /** Saves an MP4 video into Gallery using MediaStore + scoped storage (no legacy storage permission). */
    suspend fun saveVideoToGallery(context: Context, videoFile: File, title: String): Uri? =
        withContext(Dispatchers.IO) {
            if (!videoFile.exists() || videoFile.length() == 0L) return@withContext null
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "design" }
            val fileName = "WoodCraft_AR_${safeName}_${System.currentTimeMillis()}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/WoodCraft 3D")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            val ok = runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    videoFile.inputStream().use { input -> input.copyTo(out) }
                }
                true
            }.getOrDefault(false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                runCatching { resolver.update(uri, values, null, null) }
            }
            if (ok) uri else {
                runCatching { resolver.delete(uri, null, null) }
                null
            }
        }

    /** Shares the AR photo/video (and optional Quotation PDF) via Android share sheet (WhatsApp friendly). */
    fun shareArBundle(
        context: Context,
        mediaFile: File,
        mediaMimeType: String,
        pdfFile: File?,
        shareText: String
    ) {
        val authority = "${context.packageName}.fileprovider"
        val mediaUri = FileProvider.getUriForFile(context, authority, mediaFile)
        val intent = if (pdfFile != null && pdfFile.exists()) {
            val pdfUri = FileProvider.getUriForFile(context, authority, pdfFile)
            val list = arrayListOf(mediaUri, pdfUri)
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, list)
                putExtra(Intent.EXTRA_TEXT, shareText)
                clipData = ClipData.newRawUri("AR Preview", mediaUri).apply {
                    addItem(ClipData.Item(pdfUri))
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = mediaMimeType
                putExtra(Intent.EXTRA_STREAM, mediaUri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                clipData = ClipData.newRawUri("AR Preview", mediaUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val chooser = Intent.createChooser(intent, "Share AR Design")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
    }

    /**
     * Records up to [MAX_VIDEO_SECONDS] seconds of AR preview into an MP4 file using
     * `MediaRecorder` Surface input fed by `PixelCopy` frames (no RECORD_AUDIO or MediaProjection needed).
     */
    suspend fun recordArVideo(
        context: Context,
        rootView: View,
        shouldContinue: () -> Boolean,
        onTickSecond: (Int) -> Unit
    ): File? = withContext(Dispatchers.Default) {
        val dir = File(context.cacheDir, "snapshots").apply { mkdirs() }
        val outFile = File(dir, "ar_video_${System.currentTimeMillis()}.mp4")
        val videoW = 720
        val videoH = 1280

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        val started = runCatching {
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            recorder.setVideoSize(videoW, videoH)
            recorder.setVideoFrameRate(10)
            recorder.setVideoEncodingBitRate(2_500_000)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()
            true
        }.getOrDefault(false)

        if (!started) {
            runCatching { recorder.release() }
            return@withContext null
        }

        val inputSurface = runCatching { recorder.surface }.getOrNull()
        val startMs = System.currentTimeMillis()
        var lastSecond = -1
        var capturedAny = false
        try {
            while (isActive && shouldContinue()) {
                val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                if (elapsedSec != lastSecond) {
                    lastSecond = elapsedSec
                    withContext(Dispatchers.Main) { onTickSecond(elapsedSec) }
                }
                if (elapsedSec >= MAX_VIDEO_SECONDS) break

                val frame = captureSurfaceBitmap(rootView)
                if (frame != null && inputSurface != null && inputSurface.isValid) {
                    runCatching {
                        val canvas = inputSurface.lockCanvas(null)
                        val scale = maxOf(
                            videoW.toFloat() / frame.width.toFloat(),
                            videoH.toFloat() / frame.height.toFloat()
                        )
                        val dw = frame.width * scale
                        val dh = frame.height * scale
                        val dst = RectF(
                            (videoW - dw) / 2f,
                            (videoH - dh) / 2f,
                            (videoW + dw) / 2f,
                            (videoH + dh) / 2f
                        )
                        canvas.drawBitmap(frame, null, dst, null)
                        inputSurface.unlockCanvasAndPost(canvas)
                        capturedAny = true
                    }
                    frame.recycle()
                }
                delay(100L)
            }
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
        }

        if (capturedAny && outFile.exists() && outFile.length() > 1024L) {
            outFile
        } else {
            runCatching { outFile.delete() }
            null
        }
    }
}
