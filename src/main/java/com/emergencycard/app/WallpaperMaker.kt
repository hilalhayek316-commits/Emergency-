package com.emergencycard.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils

object WallpaperMaker {

    fun make(c: Context, w: Int, h: Int): Bitmap {
        val p = CardNotifier.prefs(c)
        val s = w / 1080f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        cv.drawColor(Color.parseColor("#111111"))

        val red = Color.parseColor("#E53935")
        val margin = 60 * s
        val pad = 50 * s
        val cardW = w - 2 * margin
        val textW = (cardW - 2 * pad).toInt()

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9A9A9A"); textSize = 30 * s; typeface = Typeface.DEFAULT_BOLD
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 46 * s
        }

        val items = CardNotifier.FIELDS.mapNotNull { (key, label) ->
            val v = p.getString(key, "")?.trim().orEmpty()
            if (v.isEmpty()) null else label.uppercase() to
                StaticLayout.Builder.obtain(v, 0, v.length, valuePaint, textW)
                    .setMaxLines(3).setEllipsize(TextUtils.TruncateAt.END).build()
        }

        val headerH = 130 * s
        var contentH = 40 * s
        items.forEach { (_, lay) -> contentH += 46 * s + lay.height + 30 * s }
        val cardH = headerH + contentH + 20 * s
        val left = margin
        val top = h * 0.36f
        val rect = RectF(left, top, left + cardW, top + cardH)
        val radius = 40 * s

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1C1C1C") }
        cv.drawRoundRect(rect, radius, radius, fill)

        cv.save()
        val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        cv.clipPath(clip)
        cv.drawRect(left, top, left + cardW, top + headerH, Paint().apply { color = red })
        cv.restore()

        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = red; style = Paint.Style.STROKE; strokeWidth = 6 * s
        }
        cv.drawRoundRect(rect, radius, radius, stroke)

        // white cross
        val white = Paint().apply { color = Color.WHITE }
        val cx = left + 40 * s
        val cy = top + 25 * s
        val sz = 80 * s
        cv.drawRect(cx + sz / 3, cy, cx + 2 * sz / 3, cy + sz, white)
        cv.drawRect(cx, cy + sz / 3, cx + sz, cy + 2 * sz / 3, white)

        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 56 * s; typeface = Typeface.DEFAULT_BOLD
        }
        cv.drawText("EMERGENCY INFO", left + 150 * s, top + 88 * s, title)

        var y = top + headerH + 40 * s
        items.forEach { (label, lay) ->
            cv.drawText(label, left + pad, y + 30 * s, labelPaint)
            y += 46 * s
            cv.save()
            cv.translate(left + pad, y)
            lay.draw(cv)
            cv.restore()
            y += lay.height + 30 * s
        }
        return bmp
    }
}
