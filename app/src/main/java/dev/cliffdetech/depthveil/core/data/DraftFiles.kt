package dev.cliffdetech.depthveil.core.data

import android.content.Context
import android.util.AtomicFile
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.cliffdetech.depthveil.core.model.*
import java.io.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import org.json.JSONObject
import org.json.JSONArray

/** Called under LocalProjects' write mutex. No database or active wallpaper mutations here. */
@Singleton
class DraftFiles @Inject constructor(@ApplicationContext context:Context) {
    private val root=File(context.filesDir,"editor-drafts")
    private val presets=AtomicFile(File(context.filesDir,"clock-presets.json"))
    private fun valid(id:String)=UUID.fromString(id).toString()==id
    private fun file(id:String):AtomicFile {
        require(valid(id))
        return AtomicFile(File(root,"$id.draft"))
    }
    private fun write(file:AtomicFile,bytes:ByteArray){
        val out=file.startWrite()
        try{out.write(bytes);file.finishWrite(out)}
        catch(e:Exception){file.failWrite(out);throw e}
        check(read(file,bytes.size)?.contentEquals(bytes)==true){"Atomic save could not be verified"}
    }
    private fun read(file:AtomicFile,max:Int):ByteArray? {
        val input=try{file.openRead()}catch(e:FileNotFoundException){
            val base=file.baseFile
            if(base.exists() || File(base.path+".bak").exists() || File(base.path+".new").exists())throw e
            return null
        }
        return input.use{
            require(it.channel.size() in 1L..max.toLong())
            val bytes=it.readBytes()
            require(bytes.size<=max)
            bytes
        }
    }
    fun save(id:String,draft:SavedDraft){
        require(valid(draft.assetId))
        if(!root.isDirectory && !root.mkdirs())throw IOException("Draft storage unavailable")
        val header=JSONObject().put("version",1).put("asset",draft.assetId)
            .put("w",draft.width).put("h",draft.height)
            .put("zoom",draft.crop.zoom.toDouble()).put("x",draft.crop.x.toDouble()).put("y",draft.crop.y.toDouble())
            .put("clock",ClockStyleCodec.encode(draft.clock)).toString().toByteArray(Charsets.UTF_8)
        require(header.size in 1..32768)
        write(file(id),DraftEnvelope.encode(header,draft.mask))
    }
    fun load(id:String):SavedDraft? {
        val bytes=read(file(id),DraftEnvelope.MAX_BYTES) ?: return null
        val envelope=DraftEnvelope.decode(bytes)
        val j=JSONObject(envelope.header.toString(Charsets.UTF_8));require(j.getInt("version")==1)
        val asset=j.getString("asset");require(valid(asset))
        val w=j.getInt("w");val h=j.getInt("h");require(w in 1..1024 && h in 1..1024)
        return SavedDraft(asset,w,h,CropConfig(j.getDouble("zoom").toFloat(),j.getDouble("x").toFloat(),j.getDouble("y").toFloat()),
            ClockStyleCodec.decode(j.getJSONObject("clock")),envelope.mask)
    }
    fun delete(id:String){file(id).delete()}
    fun loadPresets():List<ClockPreset>{
        val bytes=read(presets,512*1024) ?: return emptyList()
        val j=JSONObject(bytes.toString(Charsets.UTF_8));require(j.getInt("version")==1)
        val rows=j.getJSONArray("presets");require(rows.length()<=100)
        return List(rows.length()){i->
            val row=rows.getJSONObject(i)
            val id=row.getString("id");val name=row.getString("name")
            require(valid(id)&&name.length in 1..60 && name.none{it.isISOControl()})
            ClockPreset(id,name,ClockStyleCodec.decode(row.getJSONObject("style")))
        }.also{require(it.map{p->p.id}.distinct().size==it.size)}
    }
    fun savePresets(rows:List<ClockPreset>){
        require(rows.size<=100 && rows.map{it.id}.distinct().size==rows.size)
        val array=JSONArray()
        rows.forEach{
            require(valid(it.id)&&it.name.length in 1..60 && it.name.none{c->c.isISOControl()})
            array.put(JSONObject().put("id",it.id).put("name",it.name).put("style",ClockStyleCodec.encode(it.style)))
        }
        val bytes=JSONObject().put("version",1).put("presets",array).toString().toByteArray(Charsets.UTF_8)
        require(bytes.size<=512*1024)
        write(presets,bytes)
    }
    fun draftBytes()=root.listFiles()?.filter{it.isFile}?.sumOf{it.length()} ?: 0L
    fun presetBytes()=presets.baseFile.length()
    fun cleanup(projectIds:Set<String>){
        root.listFiles()?.forEach{f->
            val id=f.name.substringBefore(".draft")
            if(f.name in setOf("$id.draft","$id.draft.new","$id.draft.bak") &&
                runCatching{valid(id)}.getOrDefault(false) && id !in projectIds)file(id).delete()
        }
    }
}
