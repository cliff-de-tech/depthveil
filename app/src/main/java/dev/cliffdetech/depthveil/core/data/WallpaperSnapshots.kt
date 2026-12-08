package dev.cliffdetech.depthveil.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import dev.cliffdetech.depthveil.core.model.*
import dev.cliffdetech.depthveil.core.render.renderForeground
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.UUID
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class RenderSnapshot(val id:String,val source:Bitmap,val foreground:Bitmap,
    val crop:CropConfig,val style:ClockStyle)

/** Single-process store. Publish immutable directories before atomically updating pointers. */
class WallpaperSnapshots private constructor(context:Context) {
    private val root=File(context.filesDir,"wallpaper-snapshots")
    private val pointers=AtomicFile(File(root,"state.json"))
    private val lock=Mutex()
    private val _changes=MutableStateFlow(0L)
    val changes=_changes.asStateFlow()
    companion object {
        private const val MAX_PNG_BYTES=24L*1024*1024
        @Volatile private var instance:WallpaperSnapshots?=null
        fun get(context:Context):WallpaperSnapshots=instance ?: synchronized(this){
            instance ?: WallpaperSnapshots(context.applicationContext).also{instance=it}
        }
    }
    private fun ensureRoot(){if(!root.isDirectory && !root.mkdirs())throw IOException("Snapshot storage unavailable")}
    private fun dir(id:String):File {
        require(UUID.fromString(id).toString()==id)
        return File(root,id)
    }
    private fun state():SnapshotState {
        val raw=try{pointers.readFully()}catch(_:FileNotFoundException){return SnapshotState()}
        require(raw.size<=4096)
        val j=JSONObject(raw.toString(Charsets.UTF_8));require(j.getInt("version")==1)
        return SnapshotState(j.optString("active").ifEmpty{null},j.optString("candidate").ifEmpty{null})
    }
    private fun publish(s:SnapshotState){
        ensureRoot()
        val j=JSONObject().put("version",1).put("active",s.active ?: "").put("candidate",s.candidate ?: "")
        val stream=pointers.startWrite()
        try{stream.write(j.toString().toByteArray(Charsets.UTF_8));pointers.finishWrite(stream)}
        catch(e:Exception){pointers.failWrite(stream);throw e}
        _changes.value++
    }
    suspend fun current():SnapshotState=withContext(Dispatchers.IO){lock.withLock{state()}}
    private fun writePng(bitmap:Bitmap,file:File){
        file.outputStream().use{out->if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw IOException("PNG write failed");out.fd.sync()}
    }
    suspend fun stage(source:Bitmap,mask:ByteArray,maskWidth:Int,maskHeight:Int,crop:CropConfig,style:ClockStyle):String=
        withContext(Dispatchers.IO+NonCancellable){lock.withLock{
            ensureRoot()
            val old=state()
            check(old.candidate==null){"Resolve the previous wallpaper candidate first"}
            require(ImportLimits.acceptsWallpaper(source.width,source.height))
            require(maskWidth in 1..1024 && maskHeight in 1..1024 && mask.size==maskWidth*maskHeight)
            val id=UUID.randomUUID().toString()
            val temp=File(root,"$id.part");val target=dir(id)
            var published=false
            try{
                check(temp.mkdir())
                writePng(source,File(temp,"background.png"))
                val foreground=renderForeground(source,mask,maskWidth,maskHeight)
                try{writePng(foreground,File(temp,"foreground.png"))}finally{foreground.recycle()}
                val config=JSONObject().put("version",1).put("id",id)
                    .put("width",source.width).put("height",source.height)
                    .put("zoom",crop.zoom.toDouble()).put("x",crop.x.toDouble()).put("y",crop.y.toDouble())
                    .put("style",ClockStyleCodec.encode(style))
                File(temp,"scene.json").outputStream().use{it.write(config.toString().toByteArray(Charsets.UTF_8));it.fd.sync()}
                require(listOf("background.png","foreground.png").all{File(temp,it).length() in 1..MAX_PNG_BYTES})
                check(temp.renameTo(target))
                publish(old.stage(id));published=true
                id
            }finally{
                temp.deleteRecursively()
                if(!published)target.deleteRecursively()
            }
        }}
    suspend fun confirm(id:String,accepted:Boolean)=withContext(Dispatchers.IO+NonCancellable){lock.withLock{
        val old=state();val next=old.confirm(id,accepted)
        val verified=read(id)
        verified.source.recycle();verified.foreground.recycle()
        publish(next)
        old.active?.takeIf{it!=id}?.let{dir(it).deleteRecursively()}
        Unit
    }}
    suspend fun discard(id:String)=withContext(Dispatchers.IO+NonCancellable){lock.withLock{
        val old=state()
        if(old.candidate==id){publish(old.discard(id));if(old.active!=id)dir(id).deleteRecursively()}
        Unit
    }}
    suspend fun load(preview:Boolean):RenderSnapshot?=withContext(Dispatchers.IO){lock.withLock{
        state().forEngine(preview)?.let{read(it)}
    }}
    suspend fun storedBytes():Long=withContext(Dispatchers.IO){lock.withLock{
        root.walkTopDown().filter{it.isFile}.sumOf{it.length()}
    }}
    suspend fun cleanup()=withContext(Dispatchers.IO+NonCancellable){lock.withLock{
        // Fail closed on damaged pointers; never assume missing means unreferenced
        // if snapshot directories exist without a readable pointer.
        val current=state()
        val protected=setOfNotNull(current.active,current.candidate)
        if(protected.isEmpty() && !pointers.baseFile.exists()){
            return@withLock
        }
        root.listFiles()?.forEach{f->
            val id=f.name.removeSuffix(".part")
            val valid=runCatching{UUID.fromString(id).toString()==id}.getOrDefault(false)
            if(valid && f.isDirectory && id !in protected && (f.name==id || f.name=="$id.part")){
                check(f.deleteRecursively()){"Snapshot cleanup failed"}
            }
        }
    }}
    private fun read(id:String):RenderSnapshot {
        val d=dir(id);val config=File(d,"scene.json")
        require(config.length() in 1..32768)
        val j=JSONObject(config.readText());require(j.getInt("version")==1 && j.getString("id")==id)
        val w=j.getInt("width");val h=j.getInt("height")
        require(ImportLimits.acceptsWallpaper(w,h))
        val crop=CropConfig(j.getDouble("zoom").toFloat(),j.getDouble("x").toFloat(),j.getDouble("y").toFloat())
        val style=ClockStyleCodec.decode(j.getJSONObject("style"))
        fun decode(name:String):Bitmap {
            val f=File(d,name);require(f.length() in 1..MAX_PNG_BYTES)
            val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            BitmapFactory.decodeFile(f.path,bounds)
            require(bounds.outWidth==w && bounds.outHeight==h)
            return checkNotNull(BitmapFactory.decodeFile(f.path,BitmapFactory.Options().apply{inPreferredConfig=Bitmap.Config.ARGB_8888}))
        }
        val source=decode("background.png")
        try{return RenderSnapshot(id,source,decode("foreground.png"),crop,style)}
        catch(e:Exception){source.recycle();throw e}
    }
}
