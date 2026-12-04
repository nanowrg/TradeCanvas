package com.example.ui.chart

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.SymbolMeta
import com.example.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SnapshotSaveResult(
    val shareUri: Uri?,
    val savedToGallery: Boolean
)

object ChartSnapshotHelper {

    fun prepareSnapshotBitmap(
        rawBitmap: Bitmap,
        symbolMeta: SymbolMeta,
        timeframe: Timeframe,
        headerBgColorInt: Int,
        accentColorInt: Int,
        textColorInt: Int
    ): Bitmap {
        val softSrc = if (rawBitmap.config == Bitmap.Config.ARGB_8888) {
            rawBitmap
        } else {
            rawBitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val headerH = (softSrc.height * 0.06f).toInt().coerceIn(56, 84)
        val out = Bitmap.createBitmap(softSrc.width, softSrc.height + headerH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Header bar background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerBgColorInt }
        canvas.drawRect(0f, 0f, out.width.toFloat(), headerH.toFloat(), bgPaint)

        // Subtle divider below header
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 255, 255, 255)
            strokeWidth = 2f
        }
        canvas.drawLine(0f, headerH - 1f, out.width.toFloat(), headerH - 1f, borderPaint)

        val textSize = (headerH * 0.38f).coerceIn(20f, 34f)
        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorInt
            this.textSize = textSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val leftText = "${symbolMeta.displayName} • ${timeframe.label} • ${symbolMeta.providerShortName}"
        val baseline = headerH * 0.64f
        canvas.drawText(leftText, 24f, baseline, leftPaint)

        val dateStr = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
        val rightText = "TradeCanvas  $dateStr"
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColorInt
            this.textSize = textSize * 0.88f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val rightW = rightPaint.measureText(rightText)
        canvas.drawText(rightText, (out.width - rightW - 24f).coerceAtLeast(24f), baseline, rightPaint)

        // Captured chart image directly below header
        canvas.drawBitmap(softSrc, 0f, headerH.toFloat(), null)
        return out
    }

    suspend fun saveAndPrepareShareUri(
        context: Context,
        bitmap: Bitmap,
        symbol: String,
        timeframe: Timeframe
    ): SnapshotSaveResult = withContext(Dispatchers.IO) {
        val safeSym = symbol.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val fileName = "tradecanvas_${safeSym}_${timeframe.code}_${System.currentTimeMillis()}.png"

        val shareUri = runCatching {
            val dir = File(context.cacheDir, "snapshots").apply { mkdirs() }
            // Prune older temp snapshots (> 8) so cache remains lean
            dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(8)?.forEach { it.delete() }
            val cacheFile = File(dir, fileName)
            FileOutputStream(cacheFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
        }.getOrNull()

        var savedToGallery = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            savedToGallery = runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TradeCanvas")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val mediaUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                resolver.openOutputStream(mediaUri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return@runCatching false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(mediaUri, values, null, null)
                true
            }.getOrDefault(false)
        }

        SnapshotSaveResult(shareUri = shareUri, savedToGallery = savedToGallery)
    }

    fun launchShareIntent(context: Context, uri: Uri, chooserTitle: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            // No share target available on device
        }
    }
}
