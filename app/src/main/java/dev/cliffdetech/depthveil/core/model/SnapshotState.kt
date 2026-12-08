package dev.cliffdetech.depthveil.core.model

import java.util.UUID

data class SnapshotState(val active:String?=null,val candidate:String?=null) {
    init { listOfNotNull(active,candidate).forEach { require(UUID.fromString(it).toString()==it) } }
    fun stage(id:String)=copy(candidate=id)
    fun discard(id:String)=if(candidate==id)copy(candidate=null)else this
    fun confirm(id:String,accepted:Boolean):SnapshotState {
        require(accepted && candidate==id)
        return SnapshotState(active=id)
    }
    fun forEngine(preview:Boolean)=if(preview)candidate ?: active else active
}
