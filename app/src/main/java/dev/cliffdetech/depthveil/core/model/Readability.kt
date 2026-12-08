package dev.cliffdetech.depthveil.core.model

import kotlin.math.pow

data class NormalizedRect(val left:Float,val top:Float,val right:Float,val bottom:Float){
    init { require(listOf(left,top,right,bottom).all{it.isFinite()} && left<=right && top<=bottom) }
}
data class PlacementSuggestion(val x:Float,val y:Float,val occlusion:Float)

/** Sample a conservative clock bounding region, not exact glyph coverage. */
fun estimateOcclusion(mask:ByteArray,w:Int,h:Int,crop:CropConfig,aspect:Float,rect:NormalizedRect):Float{
    require(w in 1..1024 && h in 1..1024 && mask.size==w*h && aspect.isFinite() && aspect>0)
    val window=cropWindow(w,h,aspect,crop)
    var sum=0f;var count=0
    for(i in 0 until 16)for(j in 0 until 24){
        val x=rect.left+(rect.right-rect.left)*(j+.5f)/24
        val y=rect.top+(rect.bottom-rect.top)*(i+.5f)/16
        if(x !in 0f..1f || y !in 0f..1f){sum+=1f;count++;continue}
        val px=(window.left+x*window.width).toInt().coerceIn(0,w-1)
        val py=(window.top+y*window.height).toInt().coerceIn(0,h-1)
        sum+=(mask[py*w+px].toInt() and 255)/255f;count++
    }
    return sum/count
}
fun clockRegion(style:ClockStyle,aspect:Float,x:Float=style.x,y:Float=style.y):NormalizedRect{
    val width=(style.size*style.scaleX*(if(style.layout==ClockLayout.STACKED)1.3f else 3.25f)).coerceAtMost(.92f)
    val height=(style.size*style.scaleY*aspect*(if(style.layout==ClockLayout.STACKED)2f+style.lineSpacing else .95f)).coerceAtMost(.9f)
    val cx=x.coerceIn(width/2,1-width/2);val cy=y.coerceIn(height/2,1-height/2)
    return NormalizedRect(cx-width/2,cy-height/2,cx+width/2,cy+height/2)
}
fun suggestPlacement(mask:ByteArray,w:Int,h:Int,crop:CropConfig,aspect:Float,style:ClockStyle):PlacementSuggestion{
    val current=estimateOcclusion(mask,w,h,crop,aspect,clockRegion(style,aspect))
    var best=PlacementSuggestion(style.x,style.y,current)
    var score=current
    for(y in listOf(.16f,.24f,.32f,.42f,.52f,.64f,.76f))
        for(x in listOf(.24f,.5f,.76f)){
            val region=clockRegion(style,aspect,x,y)
            // Reserve top/bottom strips for system chrome; no native notification knowledge.
            if(region.top<.07f || region.bottom>.88f)continue
            val cx=(region.left+region.right)/2;val cy=(region.top+region.bottom)/2
            val o=estimateOcclusion(mask,w,h,crop,aspect,region)
            val cost=o+.08f*(kotlin.math.abs(cx-style.x)+kotlin.math.abs(cy-style.y))
            if(cost<score){score=cost;best=PlacementSuggestion(cx,cy,o)}
        }
    return best
}
fun contrastRatio(a:Int,b:Int):Double{
    fun luminance(c:Int):Double{
        fun linear(n:Int):Double{val v=n/255.0;return if(v<=.04045)v/12.92 else ((v+.055)/1.055).pow(2.4)}
        return .2126*linear(c shr 16 and 255)+.7152*linear(c shr 8 and 255)+.0722*linear(c and 255)
    }
    val l=luminance(a);val r=luminance(b)
    return (maxOf(l,r)+.05)/(minOf(l,r)+.05)
}
fun recommendedInk(samples:List<Int>):Int{
    require(samples.isNotEmpty())
    val white=0xfff5f3ff.toInt();val dark=0xff171321.toInt()
    return if(samples.minOf{contrastRatio(white,it)}>=samples.minOf{contrastRatio(dark,it)})white else dark
}
