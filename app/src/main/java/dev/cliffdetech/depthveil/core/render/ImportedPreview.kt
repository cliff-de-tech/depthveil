package dev.cliffdetech.depthveil.core.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import dev.cliffdetech.depthveil.core.model.ClockStyle
import dev.cliffdetech.depthveil.core.model.ClockText
import dev.cliffdetech.depthveil.core.model.CropConfig
import dev.cliffdetech.depthveil.core.model.cropWindow
import dev.cliffdetech.depthveil.core.model.resolveDatePlacement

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

/** Shared editor and personal wallpaper compositor. */
class ImportedPreviewRenderer(assets:android.content.res.AssetManager) {
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val glyphs=ClockGlyphRenderer(assets)
    fun draw(canvas:Canvas,width:Float,height:Float,source:Bitmap,foreground:Bitmap?,
        crop:CropConfig,clock:ClockText?,showForeground:Boolean=true,style:ClockStyle=ClockStyle()) {
        if(width<=0f || height<=0f)return
        val window=cropWindow(source.width,source.height,width/height,crop)
        val dst=RectF(-window.left*width/window.width,-window.top*height/window.height,
            (source.width-window.left)*width/window.width,(source.height-window.top)*height/window.height)
        val placement=resolveDatePlacement(style,width/height)
        val renderStyle=placement.style
        canvas.save()
        try {
            canvas.clipRect(0f,0f,width,height)
            paint.alpha=255
            canvas.drawColor(Color.BLACK)
            canvas.drawBitmap(source,null,dst,paint)
            if(clock!=null && style.behind)glyphs.drawClock(canvas,width,height,clock,renderStyle,source,dst,placement.clockWidthLimit)
            if(clock!=null && style.date.behind)glyphs.drawDate(canvas,width,height,clock,renderStyle,placement.dateWidthLimit)
            if(showForeground && foreground!=null && (clock==null || style.depth))canvas.drawBitmap(foreground,null,dst,paint)
            if(clock!=null && !style.behind)glyphs.drawClock(canvas,width,height,clock,renderStyle,source,dst,placement.clockWidthLimit)
            if(clock!=null && !style.date.behind)glyphs.drawDate(canvas,width,height,clock,renderStyle,placement.dateWidthLimit)
        }finally{canvas.restore()}
    }
}
