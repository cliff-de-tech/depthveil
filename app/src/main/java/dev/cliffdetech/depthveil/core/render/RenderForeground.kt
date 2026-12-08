package dev.cliffdetech.depthveil.core.render

import android.graphics.Bitmap
import android.graphics.Color
import dev.cliffdetech.depthveil.core.model.AlphaSampler
import dev.cliffdetech.depthveil.core.model.ImportLimits

/** Scale only alpha coverage, preserving original high-resolution source RGB.
 * One row buffer avoids a full-size temporary IntArray. */
fun renderForeground(source:Bitmap,mask:ByteArray,maskWidth:Int,maskHeight:Int):Bitmap{
    val w=source.width;val h=source.height
    require(ImportLimits.acceptsWallpaper(w,h))
    val sampler=AlphaSampler(mask,maskWidth,maskHeight)
    val result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
    try{
        val row=IntArray(w)
        for(y in 0 until h){
            source.getPixels(row,0,w,0,y,w,1)
            val v=(y+.5f)/h
            for(x in 0 until w){
                val alpha=Color.alpha(row[x])*sampler.sample((x+.5f)/w,v)/255
                row[x]=(row[x] and 0xffffff) or (alpha shl 24)
            }
            result.setPixels(row,0,w,0,y,w,1)
        }
        return result
    }catch(e:Exception){result.recycle();throw e}
}
