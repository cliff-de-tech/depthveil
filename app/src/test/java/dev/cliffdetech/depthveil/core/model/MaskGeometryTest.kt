package dev.cliffdetech.depthveil.core.model

import org.junit.Assert.*
import org.junit.Test

class MaskGeometryTest {
    @Test fun cropKeepsAspectAndBounds() {
        val window=cropWindow(1000,800,.5f,CropConfig(2f,1f,1f))
        assertEquals(.5f,window.width/window.height,.001f)
        assertEquals(1000f,window.left+window.width,.001f)
        assertEquals(800f,window.top+window.height,.001f)
    }
    @Test fun patchesClipAndUseMaximumConfidence() {
        val a=SubjectPatch(-1,0,2,1,byteArrayOf(100,120))
        val b=SubjectPatch(0,0,2,1,byteArrayOf(90,(-1).toByte()))
        assertArrayEquals(byteArrayOf(120,(-1).toByte(),0,0),unionMask(2,2,listOf(a,b)))
    }
    @Test fun brushInterpolatesAndErases() {
        val mask=ByteArray(20*20)
        paintSegment(mask,20,20,2f,10f,17f,10f,2f,true,0f)
        for(x in 2..17) assertEquals(255,mask[10*20+x].toInt() and 255)
        paintSegment(mask,20,20,8f,10f,12f,10f,2f,false,0f)
        assertEquals(0,mask[10*20+10].toInt())
    }
    @Test fun historyBoundsAndRedoInvalidation() {
        val h=MaskHistory(2)
        h.record(byteArrayOf(1));h.record(byteArrayOf(2));h.record(byteArrayOf(3))
        assertArrayEquals(byteArrayOf(3),h.undo(byteArrayOf(4)))
        assertArrayEquals(byteArrayOf(2),h.undo(byteArrayOf(3)))
        assertNull(h.undo(byteArrayOf(2)))
        assertArrayEquals(byteArrayOf(3),h.redo(byteArrayOf(2)))
        h.record(byteArrayOf(3));assertFalse(h.canRedo)
    }
    @Test fun confidenceClamped() {
        assertEquals(255,confidenceByte(2f).toInt() and 255)
        assertEquals(0,confidenceByte(Float.NaN).toInt())
    }
}
