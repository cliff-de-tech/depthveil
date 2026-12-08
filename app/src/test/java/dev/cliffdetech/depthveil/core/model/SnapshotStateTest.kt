package dev.cliffdetech.depthveil.core.model

import org.junit.Assert.*
import org.junit.Test

class SnapshotStateTest{
    private val a="00000000-0000-0000-0000-000000000001"
    private val b="00000000-0000-0000-0000-000000000002"
    @Test fun stageIsolated(){val s=SnapshotState(a).stage(b);assertEquals(a,s.forEngine(false));assertEquals(b,s.forEngine(true))}
    @Test fun cancelRetainsActive(){val s=SnapshotState(a,b).discard(b);assertEquals(a,s.active);assertNull(s.candidate)}
    @Test fun explicitConfirmPromotes(){val s=SnapshotState(a,b).confirm(b,true);assertEquals(b,s.active);assertNull(s.candidate)}
    @Test(expected=IllegalArgumentException::class)fun noUnconfirmedPromotion(){SnapshotState(a,b).confirm(b,false)}
    @Test(expected=IllegalArgumentException::class)fun rejectsStaleCandidate(){SnapshotState(a,b).confirm(a,true)}
    @Test(expected=IllegalArgumentException::class)fun rejectsUnsafePath(){SnapshotState(candidate="../other")}
    @Test fun emptyFallback(){assertNull(SnapshotState().forEngine(false))}
}
