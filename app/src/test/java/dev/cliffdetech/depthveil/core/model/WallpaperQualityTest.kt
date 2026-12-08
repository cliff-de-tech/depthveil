package dev.cliffdetech.depthveil.core.model

import org.junit.Assert.*
import org.junit.Test

class WallpaperQualityTest {
    @Test fun portraitFitsReferenceDisplay(){
        assertEquals(1080 to 2340,ImportLimits.wallpaperSize(1080,2340))
        assertEquals(1080 to 2340,ImportLimits.wallpaperSize(2160,4680))
    }
    @Test fun squareBoundedAndSmallImagesNotUpscaled(){
        val (w,h)=ImportLimits.wallpaperSize(8000,8000)
        assertTrue(ImportLimits.acceptsWallpaper(w,h));assertEquals(w,h)
        assertEquals(640 to 480,ImportLimits.wallpaperSize(640,480))
    }
    @Test fun alignedPixelCenters(){
        val sampler=AlphaSampler(byteArrayOf(0,-1),2,1)
        assertEquals(0,sampler.sample(.25f,.5f))
        assertEquals(255,sampler.sample(.75f,.5f))
        assertEquals(128,sampler.sample(.5f,.5f))
    }
    @Test fun preservesOpaqueAndTransparentEdges(){
        assertEquals(0,AlphaSampler(byteArrayOf(0),1,1).sample(.9f,.2f))
        assertEquals(255,AlphaSampler(byteArrayOf(-1),1,1).sample(.1f,.9f))
    }
}
