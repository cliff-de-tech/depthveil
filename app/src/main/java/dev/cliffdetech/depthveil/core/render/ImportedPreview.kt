package dev.cliffdetech.depthveil.core.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import dev.cliffdetech.depthveil.core.model.CropConfig
import dev.cliffdetech.depthveil.core.model.cropWindow

/** Builds only a bounded foreground bitmap; source stays immutable. */
fun maskedBitmap(source: Bitmap, alpha: ByteArray, tint: Int? = null): Bitmap {
    require(alpha.size == source.width*source.height)
    val pixels = IntArray(alpha.size)
    source.getPixels(pixels,0,source.width,0,0,source.width,source.height)
    for (i in pixels.indices) {
        val a = ((alpha[i].toInt() and 255)*Color.alpha(pixels[i]))/255
        pixels[i] = if (tint == null) (pixels[i] and 0x00ffffff) or (a shl 24)
            else (tint and 0x00ffffff) or ((a*120/255) shl 24)
    }
    return Bitmap.createBitmap(pixels,source.width,source.height,Bitmap.Config.ARGB_8888)
}

/** Preview compositor; full typography/material configuration comes in Phase 5.4. */
class ImportedPreviewRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    fun draw(canvas: Canvas, width: Float, height: Float, source: Bitmap, foreground: Bitmap?,
        crop: CropConfig, clock: SceneTime?, showForeground: Boolean = true) {
        if(width <= 0f || height <= 0f) return
        val window = cropWindow(source.width, source.height, width/height,crop)
        val dst = RectF(-window.left*width/window.width, -window.top*height/window.height,
            (source.width-window.left)*width/window.width, (source.height-window.top)*height/window.height)
        canvas.save()
        try {
            canvas.clipRect(0f,0f,width,height)
            paint.alpha=255
            canvas.drawColor(Color.BLACK)
            canvas.drawBitmap(source,null,dst,paint)
            if(clock != null) {
                paint.color=Color.WHITE
                paint.textAlign=Paint.Align.CENTER
                paint.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
                paint.textSize=width*.045f
                canvas.drawText(clock.date,width*.5f,height*.13f,paint)
                paint.typeface=Typeface.create("sans-serif-condensed",Typeface.BOLD)
                paint.textSize=width*.25f
                canvas.save()
                canvas.translate(width*.5f,height*.30f)
                canvas.scale(minOf(.9f,width*.9f/paint.measureText(clock.time).coerceAtLeast(1f)),1.9f)
                canvas.drawText(clock.time,0f,-(paint.ascent()+paint.descent())/2f,paint)
                canvas.restore()
            }
            if(showForeground && foreground != null) canvas.drawBitmap(foreground,null,dst,paint)
        } finally { canvas.restore() }
    }
}
