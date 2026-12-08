package dev.cliffdetech.depthveil.core.imaging

import android.content.Context
import android.graphics.Bitmap
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.cliffdetech.depthveil.core.model.SubjectPatch
import dev.cliffdetech.depthveil.core.model.confidenceByte
import java.nio.FloatBuffer
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

interface SubjectEngine {
    suspend fun ready(): Boolean
    suspend fun prepare(): Boolean
    suspend fun detect(bitmap: Bitmap): List<SubjectPatch>
}

/** The model is provided by Play services; no photo is sent to a Depthveil server. */
class MlKitSubjectEngine @Inject constructor(@ApplicationContext private val context: Context): SubjectEngine {
    private fun client() = SubjectSegmentation.getClient(
        SubjectSegmenterOptions.Builder()
            .enableForegroundConfidenceMask()
            .enableMultipleSubjects(SubjectSegmenterOptions.SubjectResultOptions.Builder().enableConfidenceMask().build())
            .build()
    )
    override suspend fun ready(): Boolean {
        val segmenter = client()
        return try { ModuleInstall.getClient(context).areModulesAvailable(segmenter).await().areModulesAvailable() }
        finally { segmenter.close() }
    }
    override suspend fun prepare(): Boolean {
        val segmenter = client()
        return try {
            val install = ModuleInstall.getClient(context)
            install.installModules(ModuleInstallRequest.newBuilder().addApi(segmenter).build()).await()
            install.areModulesAvailable(segmenter).await().areModulesAvailable()
        } finally { segmenter.close() }
    }
    override suspend fun detect(bitmap: Bitmap): List<SubjectPatch> = withContext(Dispatchers.Default) {
        require(bitmap.width in 1..1024 && bitmap.height in 1..1024)
        val segmenter = client()
        try {
            // Complete the ML task before closing its client; cancelled UI discards the result.
            val result = withContext(NonCancellable) {
                segmenter.process(InputImage.fromBitmap(bitmap, 0)).await()
            }
            val patches = result.subjects.take(16).mapNotNull { subject ->
                val mask = subject.confidenceMask ?: return@mapNotNull null
                val w = subject.width; val h = subject.height
                if (w !in 1..bitmap.width || h !in 1..bitmap.height) return@mapNotNull null
                SubjectPatch(subject.startX, subject.startY, w, h, readMask(mask,w*h))
            }
            if (patches.isNotEmpty()) patches
            else {
                val mask = result.foregroundConfidenceMask
                if (mask == null) emptyList()
                else {
                    val alpha = readMask(mask, bitmap.width*bitmap.height)
                    if (alpha.none { (it.toInt() and 255) >= 128 }) emptyList()
                    else listOf(SubjectPatch(0,0,bitmap.width,bitmap.height,alpha))
                }
            }
        } finally { segmenter.close() }
    }
    private fun readMask(mask: FloatBuffer, count: Int): ByteArray {
        require(mask.limit() >= count)
        return ByteArray(count) { confidenceByte(mask.get(it)) }
    }
}
