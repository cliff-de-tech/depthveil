package dev.cliffdetech.depthveil.core.data

import dev.cliffdetech.depthveil.core.model.SnapshotState
import org.json.JSONObject
import org.json.JSONTokener
import java.util.UUID

/** Destructive operations must use a complete, validated pointer record. */
internal object SnapshotPointerCodec {
    const val MAX_BYTES=4096
    fun encode(state:SnapshotState):ByteArray=JSONObject()
        .put("version",1).put("active",state.active ?: "").put("candidate",state.candidate ?: "")
        .toString().toByteArray(Charsets.UTF_8)

    fun decode(bytes:ByteArray):SnapshotState{
        require(bytes.size in 1..MAX_BYTES)
        val parser=JSONTokener(bytes.toString(Charsets.UTF_8))
        val json=parser.nextValue() as? JSONObject ?: error("Invalid snapshot pointers")
        require(parser.nextClean()=='\u0000')
        require(json.keys().asSequence().toSet()==setOf("version","active","candidate"))
        val version=json.get("version")
        require(version is Int && version==1)
        fun id(key:String):String? {
            val value=json.get(key)
            require(value is String)
            return value.ifEmpty{null}
        }
        return SnapshotState(id("active"),id("candidate")).also{
            require(it.active==null || it.active!=it.candidate)
        }
    }

    private fun canonicalUuid(value:String)=runCatching{UUID.fromString(value).toString()==value}.getOrDefault(false)
    private fun knownDirectory(name:String):Boolean=canonicalUuid(name.removeSuffix(".part"))
    fun requireEmptyStore(names:Collection<String>){
        check(names.none{it in setOf("state.json","state.json.bak","state.json.new") || knownDirectory(it)}){
            "Snapshot pointers are missing or unreadable; existing assets retained"
        }
    }

    fun reclaimable(state:SnapshotState,directories:Set<String>):Set<String>{
        val protected=setOfNotNull(state.active,state.candidate)
        check(directories.containsAll(protected)){"Referenced snapshot directory missing; cleanup refused"}
        return directories.filterTo(mutableSetOf()){
            knownDirectory(it) && it.removeSuffix(".part") !in protected
        }
    }
}
