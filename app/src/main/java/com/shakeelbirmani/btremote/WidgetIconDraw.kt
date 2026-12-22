package com.shakeelbirmani.btremote

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

object WidgetIconDraw {

    fun createIconBitmap(iconKey: String, color: Int, sizePx: Int = 96): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = sizePx / 24f
        val strokeW = 2.15f * s

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }

        fun m(p: Path, x: Float, y: Float) = p.moveTo(x * s, y * s)
        fun l(p: Path, x: Float, y: Float) = p.lineTo(x * s, y * s)
        fun ln(x1: Float, y1: Float, x2: Float, y2: Float) =
            canvas.drawLine(x1 * s, y1 * s, x2 * s, y2 * s, paint)

        fun spk() {
            val p = Path().apply {
                moveTo(4f * s, 10f * s)
                lineTo(8f * s, 10f * s)
                lineTo(13f * s, 6f * s)
                lineTo(13f * s, 18f * s)
                lineTo(8f * s, 14f * s)
                lineTo(4f * s, 14f * s)
                close()
            }
            canvas.drawPath(p, fillPaint)
        }

        fun wave(r: Float) {
            val rect = RectF((13f - r) * s, (12f - r) * s, (13f + r) * s, (12f + r) * s)
            canvas.drawArc(rect, -50f, 100f, false, paint)
        }

        when (iconKey) {
            "up" -> canvas.drawPath(Path().apply { m(this, 6f, 15f); l(this, 12f, 9f); l(this, 18f, 15f) }, paint)
            "down" -> canvas.drawPath(Path().apply { m(this, 6f, 9f); l(this, 12f, 15f); l(this, 18f, 9f) }, paint)
            "left" -> canvas.drawPath(Path().apply { m(this, 15f, 6f); l(this, 9f, 12f); l(this, 15f, 18f) }, paint)
            "right" -> canvas.drawPath(Path().apply { m(this, 9f, 6f); l(this, 15f, 12f); l(this, 9f, 18f) }, paint)
            "back" -> canvas.drawPath(Path().apply { m(this, 19f, 12f); l(this, 5f, 12f); m(this, 11f, 6f); l(this, 5f, 12f); l(this, 11f, 18f) }, paint)
            "home" -> canvas.drawPath(Path().apply { m(this, 4f, 11f); l(this, 12f, 4f); l(this, 20f, 11f); m(this, 6f, 10f); l(this, 6f, 20f); l(this, 18f, 20f); l(this, 18f, 10f) }, paint)
            "menu" -> { ln(5f, 7f, 19f, 7f); ln(5f, 12f, 19f, 12f); ln(5f, 17f, 19f, 17f) }
            "pp" -> {
                canvas.drawPath(Path().apply { m(this, 3f, 6f); l(this, 11f, 12f); l(this, 3f, 18f); close() }, fillPaint)
                ln(15f, 6f, 15f, 18f); ln(20f, 6f, 20f, 18f)
            }
            "play" -> canvas.drawPath(Path().apply { m(this, 8f, 5f); l(this, 19f, 12f); l(this, 8f, 19f); close() }, fillPaint)
            "prev" -> {
                canvas.drawPath(Path().apply { m(this, 18f, 5f); l(this, 8f, 12f); l(this, 18f, 19f); close() }, fillPaint)
                ln(5f, 5f, 5f, 19f)
            }
            "next" -> {
                canvas.drawPath(Path().apply { m(this, 6f, 5f); l(this, 16f, 12f); l(this, 6f, 19f); close() }, fillPaint)
                ln(19f, 5f, 19f, 19f)
            }
            "rw" -> {
                canvas.drawPath(Path().apply { m(this, 21f, 6f); l(this, 13f, 12f); l(this, 21f, 18f); close() }, fillPaint)
                canvas.drawPath(Path().apply { m(this, 12f, 6f); l(this, 4f, 12f); l(this, 12f, 18f); close() }, fillPaint)
            }
            "ff" -> {
                canvas.drawPath(Path().apply { m(this, 3f, 6f); l(this, 11f, 12f); l(this, 3f, 18f); close() }, fillPaint)
                canvas.drawPath(Path().apply { m(this, 12f, 6f); l(this, 20f, 12f); l(this, 12f, 18f); close() }, fillPaint)
            }
            "stop" -> canvas.drawPath(Path().apply { m(this, 7f, 7f); l(this, 17f, 7f); l(this, 17f, 17f); l(this, 7f, 17f); close() }, fillPaint)
            "volup" -> { spk(); wave(5f); wave(8f) }
            "voldown" -> { spk(); wave(5f) }
            "mute" -> { spk(); ln(16f, 9f, 21f, 15f); ln(21f, 9f, 16f, 15f) }
            "chup" -> canvas.drawPath(Path().apply { m(this, 6f, 16f); l(this, 12f, 8f); l(this, 18f, 16f) }, paint)
            "chdown" -> canvas.drawPath(Path().apply { m(this, 6f, 8f); l(this, 12f, 16f); l(this, 18f, 8f) }, paint)
            "power" -> {
                val rect = RectF(5f * s, 5f * s, 19f * s, 19f * s)
                canvas.drawArc(rect, -60f, 300f, false, paint)
                ln(12f, 3f, 12f, 11f)
            }
            "search" -> {
                val rect = RectF(4.5f * s, 4.5f * s, 16.5f * s, 16.5f * s)
                canvas.drawArc(rect, 0f, 360f, false, paint)
                ln(15f, 15f, 20f, 20f)
            }
            "delete" -> {
                canvas.drawPath(Path().apply { m(this, 9f, 6f); l(this, 20f, 6f); l(this, 20f, 18f); l(this, 9f, 18f); l(this, 3f, 12f); close() }, paint)
                ln(12f, 9f, 17f, 15f); ln(17f, 9f, 12f, 15f)
            }
            "enter" -> canvas.drawPath(Path().apply { m(this, 19f, 5f); l(this, 19f, 13f); l(this, 6f, 13f); m(this, 10f, 9f); l(this, 6f, 13f); l(this, 10f, 17f) }, paint)
            else -> {
                val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    textSize = 10f * s
                    isFakeBoldText = true
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("OK", 12f * s, 15.5f * s, txtPaint)
            }
        }
        return bitmap
    }
}