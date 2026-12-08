package dev.cliffdetech.depthveil.core.model

import org.junit.Assert.*
import org.junit.Test

class ReadabilityTest{
    @Test fun emptyAndOpaqueMasks(){
        val rect=NormalizedRect(.2f,.2f,.8f,.8f)
        assertEquals(0f,estimateOcclusion(ByteArray(100),10,10,CropConfig(),1f,rect),.001f)
        assertEquals(1f,estimateOcclusion(ByteArray(100){-1},10,10,CropConfig(),1f,rect),.001f)
    }
    @Test fun suggestionAvoidsCoveredArea(){
        val mask=ByteArray(100*100){if(it/100<50)(-1).toByte()else 0}
        val style=ClockStyle().withLayout(ClockLayout.COMPACT)
        val suggested=suggestPlacement(mask,100,100,CropConfig(),1f,style)
        assertTrue(suggested.occlusion<.25f)
        assertTrue(suggested.y>.5f)
    }
    @Test fun contrast(){
        assertEquals(21.0,contrastRatio(0xff000000.toInt(),0xffffffff.toInt()),.001)
        assertEquals(0xfff5f3ff.toInt(),recommendedInk(listOf(0xff000000.toInt())))
        assertEquals(0xff171321.toInt(),recommendedInk(listOf(0xffffffff.toInt())))
    }
}
