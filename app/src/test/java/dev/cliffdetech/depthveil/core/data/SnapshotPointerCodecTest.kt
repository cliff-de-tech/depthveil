package dev.cliffdetech.depthveil.core.data

import dev.cliffdetech.depthveil.core.model.SnapshotState
import org.junit.Assert.*
import org.junit.Test

class SnapshotPointerCodecTest {
    private val a="00000000-0000-0000-0000-000000000001"
    private val b="00000000-0000-0000-0000-000000000002"
    private val c="00000000-0000-0000-0000-000000000003"
    private fun reject(raw:String){
        assertTrue("Must reject: $raw",runCatching{SnapshotPointerCodec.decode(raw.toByteArray())}.isFailure)
    }
    @Test fun v1RoundTrip(){
        for(state in listOf(SnapshotState(),SnapshotState(a),SnapshotState(candidate=b),SnapshotState(a,b))){
            assertEquals(state,SnapshotPointerCodec.decode(SnapshotPointerCodec.encode(state)))
        }
    }
    @Test fun missingFieldsRejected(){
        reject("""{"version":1}""")
        reject("""{"version":1,"active":"$a"}""")
        reject("""{"version":1,"candidate":"$b"}""")
    }
    @Test fun wrongTypesRejected(){
        reject("""{"version":"1","active":"","candidate":""}""")
        reject("""{"version":1,"active":null,"candidate":""}""")
        reject("""{"version":1,"active":7,"candidate":""}""")
        reject("""{"version":1,"active":"","candidate":{}}""")
    }
    @Test fun malformedOrUnsupportedRejected(){
        reject("""{"version":2,"active":"","candidate":""}""")
        reject("""{"version":1,"active":"../escape","candidate":""}""")
        reject("""{"version":1,"active":"$a","candidate":"$a"}""")
        reject("""{"version":1,"active":"","candidate":""} trailing""")
        reject("""{"version":1,"active":""")
        assertTrue(runCatching{SnapshotPointerCodec.decode(ByteArray(4097))}.isFailure)
    }
    @Test fun missingPointerNeverMeansEmptyWhenAssetsRemain(){
        SnapshotPointerCodec.requireEmptyStore(emptyList())
        for(name in listOf(a,"$b.part","state.json","state.json.bak","state.json.new")){
            assertTrue(runCatching{SnapshotPointerCodec.requireEmptyStore(listOf(name))}.isFailure)
        }
    }
    @Test fun cleanupProtectsActiveCandidateAndUnknownFiles(){
        assertEquals(setOf(c,"$c.part"),
            SnapshotPointerCodec.reclaimable(SnapshotState(a,b),setOf(a,b,c,"$a.part","$b.part","$c.part","other")))
    }
    @Test fun missingReferencedDirectoryBlocksAllCleanup(){
        assertTrue(runCatching{SnapshotPointerCodec.reclaimable(SnapshotState(a,b),setOf(a,c))}.isFailure)
    }
}
