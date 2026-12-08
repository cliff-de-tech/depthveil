package dev.cliffdetech.depthveil.core.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import dev.cliffdetech.depthveil.core.model.ClockGeometry

/** Shared sample scene; no AI or mutable editor state in this compatibility experiment. */
class DepthRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ridge = Path()
    private val geometry = ClockGeometry()

    fun draw(canvas: Canvas, width: Int, height: Int, time: String, date: String) {
        if (width <= 0 || height <= 0) return
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.save()
        try {
            canvas.clipRect(0f, 0f, w, h)
            paint.shader = LinearGradient(0f, 0f, w * .35f, h,
                intArrayOf(0xff26213d.toInt(), 0xff8d739f.toInt(), 0xffe9b5a7.toInt()),
                floatArrayOf(0f, .62f, 1f), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null
            paint.color = 0xfff4d3c4.toInt()
            canvas.drawCircle(w * .20f, h * .34f, w * .13f, paint)
            paint.color = Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            paint.textSize = w * .045f
            canvas.drawText(date, w * .5f, h * .15f, paint)
            paint.typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            paint.textSize = w * .27f
            val baseWidth = paint.measureText(time).coerceAtLeast(1f)
            val sx = minOf(geometry.scaleX, w * .92f / baseWidth)
            paint.alpha = 230
            canvas.save()
            canvas.translate(w * geometry.anchorX, h * geometry.anchorY)
            canvas.scale(sx, geometry.scaleY)
            canvas.drawText(time, 0f, -(paint.ascent() + paint.descent()) / 2f, paint)
            canvas.restore()
            paint.alpha = 255
            // Foreground deliberately crosses the clock; serves as an explicit sample mask.
            polygon(canvas, w, h, 0xff3d354c.toInt(),
                floatArrayOf(0f,.74f,.21f,.54f,.36f,.61f,.68f,.36f,1f,.65f,1f,1f,0f,1f))
            polygon(canvas, w, h, 0xffdbccd8.toInt(),
                floatArrayOf(.68f,.36f,.81f,.46f,.72f,.45f,.68f,.49f,.63f,.44f,.57f,.47f))
            polygon(canvas, w, h, 0xff292638.toInt(),
                floatArrayOf(0f,.84f,.2f,.72f,.44f,.81f,.68f,.69f,1f,.80f,1f,1f,0f,1f))
        } finally { canvas.restore() }
    }

    private fun polygon(canvas: Canvas, w: Float, h: Float, color: Int, points: FloatArray) {
        ridge.reset()
        ridge.moveTo(points[0]*w, points[1]*h)
        for (i in 2 until points.size step 2) ridge.lineTo(points[i]*w, points[i+1]*h)
        ridge.close()
        paint.color = color
        canvas.drawPath(ridge, paint)
    }
}
