package dev.cliffdetech.depthveil.core.render

import android.graphics.*
import dev.cliffdetech.depthveil.core.model.*
import kotlin.math.*

/** Source-aligned Canvas glyph renderer; no frame loop or proprietary effects. */
class ClockGlyphRenderer(private val assets:android.content.res.AssetManager) {
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path=Path()
    private val line=Path()
    private val glyph=Path()
    private val bounds=RectF()
    private val reference=RectF()
    private val cachedClock=Path()
    private var clockKey:List<Any>?=null
    private val cachedDate=Path()
    private var dateKey:List<Any>?=null
    private val matrix=Matrix()
    private var blurredSource:Bitmap?=null
    private var blurKey:Bitmap?=null
    private var blurLevel=-1
    private val fonts=mutableMapOf<Pair<ClockFont,Int>,Typeface>()
    private fun font(f:ClockFont,w:Int):Typeface {
        if(fonts.size>96)fonts.clear()
        return fonts.getOrPut(f to w){
            val weight=w.coerceIn(100,f.maxWeight)
            if(f.asset==null)Typeface.create(Typeface.create(f.family,Typeface.NORMAL),weight,false)
            else checkNotNull(Typeface.Builder(assets,f.asset).setFontVariationSettings("'wght' $weight").setWeight(weight).build())
        }
    }
    private fun reset(){paint.reset();paint.isAntiAlias=true;paint.isFilterBitmap=true}
    private fun centered(text:String,y:Float,tracking:Float) {
        line.reset()
        if(tracking==0f)paint.getTextPath(text,0,text.length,0f,0f,line)
        else {
            var x=0f
            for(ch in text){
                val s=ch.toString()
                glyph.reset();paint.getTextPath(s,0,s.length,x,0f,glyph);line.addPath(glyph)
                x+=paint.measureText(s)+paint.textSize*tracking
            }
        }
        line.computeBounds(bounds,true)
        path.addPath(line,-bounds.centerX(),y)
    }
    private fun place(w:Float,h:Float,x:Float,y:Float,sx:Float,sy:Float,fit:Boolean,alignment:TextAlignment,stable:RectF?=null,maxWidthFraction:Float=.92f){
        if(stable==null)path.computeBounds(bounds,true) else bounds.set(stable)
        if(bounds.isEmpty)return
        val factor=if(fit)minOf(1f,w*maxWidthFraction/(bounds.width()*sx).coerceAtLeast(1f),
            h*.90f/(bounds.height()*sy).coerceAtLeast(1f)) else 1f
        val scaleX=sx*factor;val scaleY=sy*factor
        val bw=bounds.width()*scaleX;val bh=bounds.height()*scaleY
        val anchor=when(alignment){TextAlignment.START->bounds.left;TextAlignment.END->bounds.right;TextAlignment.CENTER->bounds.centerX()}
        var left=w*x+(bounds.left-anchor)*scaleX;var top=h*y-bh/2
        if(fit){left=left.coerceIn(w*.04f,(w*.96f-bw).coerceAtLeast(w*.04f));top=top.coerceIn(h*.05f,(h*.95f-bh).coerceAtLeast(h*.05f))}
        matrix.reset();matrix.setTranslate(-bounds.left,-bounds.top);matrix.postScale(scaleX,scaleY);matrix.postTranslate(left,top)
        path.transform(matrix);path.computeBounds(bounds,true)
    }
    private fun alpha(color:Int,opacity:Float)=((Color.alpha(color)*opacity).roundToInt().coerceIn(0,255) shl 24) or (color and 0xffffff)
    fun drawClock(canvas:Canvas,w:Float,h:Float,text:ClockText,s:ClockStyle,source:Bitmap,dst:RectF,maxWidthFraction:Float=.92f){
        if(!s.visible || s.opacity<=0f)return
        val key=listOf(w,h,text.time,text.hours,text.minutes,text.marker,s.layout,s.font,s.weight,s.size,s.scaleX,s.scaleY,s.tracking,s.lineSpacing,s.x,s.y,s.fit,maxWidthFraction)
        if(clockKey==key){path.set(cachedClock);path.computeBounds(bounds,true)}else{
        reset();paint.typeface=font(s.font,s.weight);paint.textSize=w*s.size;path.reset()
        if(s.layout==ClockLayout.STACKED){
            centered(text.hours,0f,s.tracking);centered(text.minutes,paint.textSize*(1f+s.lineSpacing),s.tracking)
        }else centered(text.time,0f,s.tracking)
        if(text.marker.isNotEmpty()){
            path.computeBounds(bounds,true);val baseline=bounds.bottom+w*.055f
            paint.textSize=w*.045f;centered(text.marker,baseline,0f)
        }
        // Reserve stable space across one-/two-digit hours, using font metrics rather
        // than changing the scale and vertical anchor every minute.
        paint.textSize=w*s.size
        val zero=(text.minutes.firstOrNull()?.let{Character.digit(it,10).takeIf{d->d>=0}?.let{d->(it.code-d).toChar()}} ?: '0')
        val widest=(0..9).maxOf{paint.measureText((zero.code+it).toChar().toString())}
        val spacing=paint.textSize*s.tracking
        val stableWidth=if(s.layout==ClockLayout.STACKED)2*widest+spacing else 4*widest+paint.measureText(":")+4*spacing
        val fm=paint.fontMetrics
        path.computeBounds(bounds,true)
        reference.set(minOf(-stableWidth/2,bounds.left),minOf(fm.ascent,bounds.top),
            maxOf(stableWidth/2,bounds.right),maxOf(bounds.bottom,fm.descent+if(s.layout==ClockLayout.STACKED)paint.textSize*(1+s.lineSpacing)else 0f))
        place(w,h,s.x,s.y,s.scaleX,s.scaleY,s.fit,TextAlignment.CENTER,reference,maxWidthFraction)
        cachedClock.set(path);clockKey=key
        }
        if(path.isEmpty)return
        reset()
        if(s.shadow>0f){
            paint.color=alpha(s.shadowColor,s.shadow*s.opacity)
            canvas.save();canvas.translate(w*s.shadowOffset,w*s.shadowOffset);canvas.drawPath(path,paint);canvas.restore()
        }
        when(s.finish){
            ClockFinish.SOLID->paint.color=alpha(s.color,s.opacity)
            ClockFinish.GRADIENT->{
                val angle=Math.toRadians(s.angle.toDouble())
                val dx=cos(angle).toFloat()*bounds.width()/2;val dy=sin(angle).toFloat()*bounds.height()/2
                paint.shader=LinearGradient(bounds.centerX()-dx,bounds.centerY()-dy,bounds.centerX()+dx,bounds.centerY()+dy,
                    alpha(s.color,s.opacity),alpha(s.gradientEnd,s.opacity),Shader.TileMode.CLAMP)
            }
            ClockFinish.GLASS,ClockFinish.FROSTED->{
                val sample=if(s.finish==ClockFinish.FROSTED)sampleBlur(source,s.frost)else source
                val m=Matrix().apply{setScale(dst.width()/sample.width,dst.height()/sample.height);postTranslate(dst.left,dst.top)}
                paint.shader=BitmapShader(sample,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP).apply{setLocalMatrix(m)}
                paint.alpha=(s.opacity*255).roundToInt();canvas.drawPath(path,paint);paint.shader=null
                val tint=if(s.finish==ClockFinish.FROSTED).30f+s.frost*.45f else .24f
                paint.color=alpha(s.color,tint*s.opacity)
            }
        }
        canvas.drawPath(path,paint);paint.shader=null
        if(s.outline>0f){paint.style=Paint.Style.STROKE;paint.strokeWidth=w*s.outline;paint.strokeJoin=Paint.Join.ROUND
            paint.color=alpha(s.outlineColor,s.opacity);canvas.drawPath(path,paint)}
        if((s.finish==ClockFinish.GLASS || s.finish==ClockFinish.FROSTED)&&s.highlight>0f){
            paint.style=Paint.Style.STROKE;paint.strokeWidth=(w*.003f).coerceAtLeast(.5f)
            paint.color=alpha(Color.WHITE,s.highlight*s.opacity);canvas.drawPath(path,paint)
        }
        reset()
    }
    private fun sampleBlur(source:Bitmap,frost:Float):Bitmap {
        val level=(frost*12).roundToInt()
        if(blurKey!==source || blurLevel!=level || blurredSource==null){
            val edge=max(12,128-level*9)
            val ratio=minOf(1f,edge.toFloat()/max(source.width,source.height))
            blurredSource=Bitmap.createScaledBitmap(source,max(1,(source.width*ratio).roundToInt()),max(1,(source.height*ratio).roundToInt()),true)
            blurKey=source;blurLevel=level
        }
        return blurredSource ?: source
    }
    fun drawDate(canvas:Canvas,w:Float,h:Float,text:ClockText,s:ClockStyle,maxWidthFraction:Float=.92f){
        val d=s.date
        if(!d.visible || d.opacity<=0f)return
        val key=listOf(w,h,text.date,d.font,d.weight,d.size,d.x,d.y,d.alignment,s.fit,maxWidthFraction)
        if(dateKey==key)path.set(cachedDate)else{
            reset();paint.typeface=font(d.font,d.weight);paint.textSize=w*d.size
            path.reset();paint.getTextPath(text.date,0,text.date.length,0f,0f,path)
            place(w,h,d.x,d.y,1f,1f,s.fit,d.alignment,maxWidthFraction=maxWidthFraction)
            cachedDate.set(path);dateKey=key
        }
        reset()
        paint.color=alpha(d.color,d.opacity);canvas.drawPath(path,paint)
    }
}
