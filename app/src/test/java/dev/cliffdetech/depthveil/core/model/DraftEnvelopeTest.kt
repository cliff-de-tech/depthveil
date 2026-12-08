package dev.cliffdetech.depthveil.core.model

import org.junit.Assert.*
import org.junit.Test

class DraftEnvelopeTest{
    @Test fun roundTrip(){
        val header="versioned-config".toByteArray();val mask=byteArrayOf(0,127,-1)
        val result=DraftEnvelope.decode(DraftEnvelope.encode(header,mask))
        assertArrayEquals(header,result.header);assertArrayEquals(mask,result.mask)
    }
    @Test(expected=IllegalArgumentException::class)fun corruptMaskRejected(){
        val bytes=DraftEnvelope.encode(byteArrayOf(1),byteArrayOf(2))
        bytes[5]=3;DraftEnvelope.decode(bytes)
    }
    @Test(expected=IllegalArgumentException::class)fun corruptHeaderRejected(){
        val bytes=DraftEnvelope.encode(byteArrayOf(1),byteArrayOf(2))
        bytes[4]=3;DraftEnvelope.decode(bytes)
    }
    @Test(expected=IllegalArgumentException::class)fun truncatedRejected(){
        DraftEnvelope.decode(DraftEnvelope.encode(byteArrayOf(1),byteArrayOf(2)).dropLast(1).toByteArray())
    }
    @Test(expected=IllegalArgumentException::class)fun oversizedMaskRejected(){
        DraftEnvelope.encode(byteArrayOf(1),ByteArray(DraftEnvelope.MAX_MASK+1))
    }
    @Test(expected=IllegalArgumentException::class)fun invalidDimensionsRejected(){
        SavedDraft("asset",2,2,CropConfig(),ClockStyle(),ByteArray(3))
    }
}
