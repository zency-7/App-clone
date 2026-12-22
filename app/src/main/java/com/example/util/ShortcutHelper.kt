package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.data.ClonedSpace
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ShortcutHelper {

    const val EXTRA_SHORTCUT_SPACE_ID = "extra_shortcut_space_id"

    fun copyPickedIconToPrivateStorage(context: Context, uri: Uri): String? {
        return runCatching {
            val iconsDir = File(context.filesDir, "icons").apply { mkdirs() }
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
            val square = centerCropSquare(original, 256)
            val targetFile = File(iconsDir, "icon_${UUID.randomUUID()}.png")
            FileOutputStream(targetFile).use { out ->
                square.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            if (square !== original) original.recycle()
            square.recycle()
            targetFile.absolutePath
        }.getOrNull()
    }

    fun pinSpaceShortcut(context: Context, space: ClonedSpace): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return false
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_SHORTCUT_SPACE_ID, space.id)
        }

        val iconBitmap = buildShortcutBitmap(context, space)
        val shortcut = ShortcutInfoCompat.Builder(context, "dualvault_space_${space.id}")
            .setShortLabel(space.name.take(25))
            .setLongLabel(space.name.take(30))
            .setIcon(IconCompat.createWithBitmap(iconBitmap))
            .setIntent(launchIntent)
            .build()

        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    private fun buildShortcutBitmap(context: Context, space: ClonedSpace): Bitmap {
        val size = 192
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val pkg = space.packageName
        if (space.customIconPath.isNullOrEmpty() && space.disguiseIconKey == "app_real" && !pkg.isNullOrBlank()) {
            val drawable = InstalledAppsHelper.loadAppIconDrawable(context, pkg, space.workUserSerial)
            if (drawable != null) {
                val appBmp = InstalledAppsHelper.drawableToBitmap(drawable, size)
                val clipPath = Path().apply {
                    addRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 42f, 42f, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipPath)
                canvas.drawBitmap(appBmp, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
                appBmp.recycle()
                return bitmap
            }
        }

        val customPath = space.customIconPath
        if (!customPath.isNullOrEmpty()) {
            val custom = runCatching { BitmapFactory.decodeFile(customPath) }.getOrNull()
            if (custom != null) {
                val cropped = centerCropSquare(custom, size)
                val clipPath = Path().apply {
                    addRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 42f, 42f, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipPath)
                canvas.drawBitmap(cropped, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
                if (cropped !== custom) custom.recycle()
                custom.recycle()
                return bitmap
            }
        }

        val accentColor = space.accentHex.toInt()
        val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                0xFF141C27.toInt(),
                0xFF0A0E14.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, 44f, 44f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = accentColor
            alpha = 185
        }
        canvas.drawRoundRect(RectF(6f, 6f, size - 6f, size - 6f), 40f, 40f, borderPaint)

        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0A0E14.toInt()
            style = Paint.Style.FILL
        }

        when (space.disguiseIconKey) {
            "calculator" -> {
                canvas.drawRoundRect(RectF(52f, 40f, 140f, 152f), 16f, 16f, glyphPaint)
                canvas.drawRoundRect(RectF(64f, 52f, 128f, 76f), 6f, 6f, linePaint)
                for (row in 0..1) {
                    for (col in 0..2) {
                        val cx = 74f + col * 22f
                        val cy = 98f + row * 26f
                        canvas.drawCircle(cx, cy, 7f, linePaint)
                    }
                }
            }
            "notes" -> {
                canvas.drawRoundRect(RectF(52f, 40f, 140f, 152f), 16f, 16f, glyphPaint)
                canvas.drawRoundRect(RectF(68f, 66f, 124f, 76f), 4f, 4f, linePaint)
                canvas.drawRoundRect(RectF(68f, 90f, 124f, 100f), 4f, 4f, linePaint)
                canvas.drawRoundRect(RectF(68f, 114f, 108f, 124f), 4f, 4f, linePaint)
            }
            "clock" -> {
                canvas.drawCircle(96f, 96f, 50f, glyphPaint)
                canvas.drawCircle(96f, 96f, 38f, linePaint)
                val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    strokeWidth = 9f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(96f, 96f, 96f, 68f, handPaint)
                canvas.drawLine(96f, 96f, 118f, 106f, handPaint)
            }
            "weather" -> {
                canvas.drawCircle(76f, 102f, 24f, glyphPaint)
                canvas.drawCircle(108f, 90f, 28f, glyphPaint)
                canvas.drawRoundRect(RectF(58f, 98f, 136f, 128f), 16f, 16f, glyphPaint)
            }
            "calendar" -> {
                canvas.drawRoundRect(RectF(48f, 52f, 144f, 146f), 16f, 16f, glyphPaint)
                canvas.drawRoundRect(RectF(58f, 82f, 134f, 136f), 8f, 8f, linePaint)
                canvas.drawRoundRect(RectF(66f, 40f, 80f, 62f), 5f, 5f, glyphPaint)
                canvas.drawRoundRect(RectF(112f, 40f, 126f, 62f), 5f, 5f, glyphPaint)
            }
            else -> {
                val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    textSize = 84f
                    isFakeBoldText = true
                    textAlign = Paint.Align.CENTER
                }
                val initial = space.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "D"
                val textY = size / 2f - (letterPaint.descent() + letterPaint.ascent()) / 2f
                canvas.drawText(initial, size / 2f, textY, letterPaint)
            }
        }
        return bitmap
    }

    private fun centerCropSquare(source: Bitmap, targetSize: Int): Bitmap {
        val side = minOf(source.width, source.height)
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (cropped !== source && cropped !== scaled) cropped.recycle()
        return scaled
    }
}
