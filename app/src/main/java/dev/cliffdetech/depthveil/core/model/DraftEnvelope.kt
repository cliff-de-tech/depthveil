package dev.cliffdetech.depthveil.core.model

import java.io.*
import java.security.MessageDigest

/** Length-bounded and checksummed binary envelope; versioning belongs to the JSON header. */
data class DraftEnvelope(val header:ByteArray,val mask:ByteArray){
    companion object{
        const val MAX_HEADER=32768
        const val MAX_MASK=1024*1024
        const val MAX_BYTES=4+MAX_HEADER+MAX_MASK+32
        private fun checksum(header:ByteArray,mask:ByteArray):ByteArray {
            val digest=MessageDigest.getInstance("SHA-256")
            digest.update(header);return digest.digest(mask)
        }
        fun encode(header:ByteArray,mask:ByteArray):ByteArray{
            require(header.size in 1..MAX_HEADER && mask.size in 1..MAX_MASK)
            val output=ByteArrayOutputStream(4+header.size+mask.size+32)
            DataOutputStream(output).use{
                it.writeInt(header.size);it.write(header);it.write(mask);it.write(checksum(header,mask))
            }
            return output.toByteArray()
        }
        fun decode(bytes:ByteArray):DraftEnvelope{
            require(bytes.size in 38..MAX_BYTES)
            return DataInputStream(ByteArrayInputStream(bytes)).use{
                val count=it.readInt()
                require(count in 1..MAX_HEADER)
                val maskSize=bytes.size-4-count-32
                require(maskSize in 1..MAX_MASK)
                val header=ByteArray(count);it.readFully(header)
                val mask=ByteArray(maskSize);it.readFully(mask)
                val expected=ByteArray(32);it.readFully(expected)
                require(MessageDigest.isEqual(expected,checksum(header,mask)))
                DraftEnvelope(header,mask)
            }
        }
    }
}
