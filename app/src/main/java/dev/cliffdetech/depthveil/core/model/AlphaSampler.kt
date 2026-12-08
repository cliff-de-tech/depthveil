package dev.cliffdetech.depthveil.core.model

import kotlin.math.floor
import kotlin.math.roundToInt

/** Bilinear coverage sampling, using pixel centers in a shared normalized source space. */
class AlphaSampler(private val mask:ByteArray,private val width:Int,private val height:Int){
    init { require(width in 1..1024 && height in 1..1024 && mask.size==width*height) }
    fun sample(u:Float,v:Float):Int{
        val x=(u*width-.5f).coerceIn(0f,width-1f)
        val y=(v*height-.5f).coerceIn(0f,height-1f)
        val x0=floor(x).toInt();val y0=floor(y).toInt()
        val x1=(x0+1).coerceAtMost(width-1);val y1=(y0+1).coerceAtMost(height-1)
        val fx=x-x0;val fy=y-y0
        fun at(a:Int,b:Int)=mask[b*width+a].toInt() and 255
        return ((at(x0,y0)*(1-fx)+at(x1,y0)*fx)*(1-fy)+
            (at(x0,y1)*(1-fx)+at(x1,y1)*fx)*fy).roundToInt().coerceIn(0,255)
    }
}
