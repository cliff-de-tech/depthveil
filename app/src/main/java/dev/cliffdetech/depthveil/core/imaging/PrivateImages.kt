package dev.cliffdetech.depthveil.core.imaging

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.cliffdetech.depthveil.core.model.ImportLimits
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class InvalidImage(message: String) : IOException(message)

data class ImportedImage(val id: String, val file: File, val width: Int, val height: Int, val bytes: Long, val sha256: String)

@Singleton
class PrivateImages @Inject constructor(@ApplicationContext private val context: Context) {
    private val directory get() = File(context.filesDir, "source-assets").apply {
        if (!isDirectory && !mkdirs()) throw IOException("Storage unavailable")
    }

    private fun fileFor(id: String): File {
        require(UUID.fromString(id).toString() == id)
        return File(directory, "$id.img")
    }

    suspend fun import(uri: Uri): ImportedImage = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val target = fileFor(id)
        val temporary = File(directory, "$id.part")
        val digest = MessageDigest.getInstance("SHA-256")
        var count = 0L
        var committed = false
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw InvalidImage("Cannot open selected image.")
            input.use { source ->
                temporary.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        ensureActive()
                        val size = source.read(buffer)
                        if (size < 0) break
                        count += size
                        if (count > ImportLimits.MAX_BYTES) throw InvalidImage("Choose an image smaller than 32 MiB.")
                        output.write(buffer, 0, size)
                        digest.update(buffer, 0, size)
                    }
                    output.fd.sync()
                }
            }
            if (count == 0L) throw InvalidImage("The selected image is empty.")
            var width = 0
            var height = 0
            val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(temporary)) { decoder, info, _ ->
                if (info.mimeType !in setOf("image/jpeg", "image/png", "image/webp") || info.isAnimated) {
                    throw InvalidImage("Choose a static JPEG, PNG or WebP image.")
                }
                width = info.size.width
                height = info.size.height
                if (!ImportLimits.accepts(width, height)) throw InvalidImage("Image dimensions exceed the safe import limit.")
                val (w, h) = ImportLimits.previewSize(width, height)
                decoder.setTargetSize(w, h)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setOnPartialImageListener { false }
            }
            bitmap.recycle()
            ensureActive()
            if (!temporary.renameTo(target)) throw IOException("Could not save private image.")
            val checksum = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            committed = true
            ImportedImage(id, target, width, height, count, checksum)
        } finally {
            temporary.delete()
            if (!committed) target.delete()
        }
    }

    suspend fun preview(id: String, edge: Int = 384): Bitmap = withContext(Dispatchers.IO) {
        require(edge in 1..ImportLimits.PREVIEW_EDGE)
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(fileFor(id))) { decoder, info, _ ->
            val (w, h) = ImportLimits.previewSize(info.size.width, info.size.height, edge)
            decoder.setTargetSize(w, h)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setOnPartialImageListener { false }
        }
    }

    suspend fun renderSource(id:String):Bitmap=withContext(Dispatchers.IO){
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(fileFor(id))){decoder,info,_->
            val (w,h)=ImportLimits.wallpaperSize(info.size.width,info.size.height)
            decoder.setTargetSize(w,h)
            decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setOnPartialImageListener{false}
        }
    }

    fun delete(id: String) {
        val file = fileFor(id)
        if (file.exists() && !file.delete()) throw IOException("Private source cleanup failed.")
    }

    fun cleanup(referenced:Set<String>){
        directory.listFiles()?.forEach{f->
            val id=f.name.substringBeforeLast('.')
            val valid=runCatching{UUID.fromString(id).toString()==id}.getOrDefault(false)
            if(valid && (f.name=="$id.part" || (f.name=="$id.img" && id !in referenced))){
                if(f.isFile && !f.delete())throw IOException("Unreferenced image cleanup failed")
            }
        }
    }

    suspend fun storedBytes(): Long = withContext(Dispatchers.IO) {
        directory.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    }
}
