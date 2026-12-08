package dev.cliffdetech.depthveil.core.data

import android.net.Uri
import androidx.room.withTransaction
import dev.cliffdetech.depthveil.core.imaging.PrivateImages
import dev.cliffdetech.depthveil.core.model.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class LocalProjects @Inject constructor(
    private val db: DepthveilDatabase,
    private val images: PrivateImages,
    private val drafts: DraftFiles
) : ProjectRepository {
    private val dao = db.projects()
    private val writes = Mutex()
    override fun observeProjects() = dao.observe().map { rows ->
        rows.map { Project(it.id, it.name, it.assetId, it.width, it.height, it.sizeBytes, it.updatedAt) }
    }

    suspend fun import(uri: Uri): String = writes.withLock {
        // Keep file publication and DB commit together across coroutine cancellation.
        // No project is created when decoding/validation fails.
        withContext(Dispatchers.IO + NonCancellable) {
            val imported = images.import(uri)
            try {
                db.withTransaction {
                    dao.insertAsset(AssetEntity(imported.id, imported.file.name, imported.width, imported.height, imported.bytes, imported.sha256))
                    insertProject("Untitled wallpaper", imported.id)
                }
            } catch (failure: Exception) {
                try { images.delete(imported.id) } catch (_: Exception) { /* orphan is retained safely */ }
                throw failure
            }
        }
    }

    suspend fun loadDraft(id:String,assetId:String):SavedDraft?=writes.withLock{
        withContext(Dispatchers.IO){
            val project=checkNotNull(dao.project(id))
            check(dao.revision(project.currentRevisionId)?.sourceAssetId==assetId)
            drafts.load(id)?.also{check(it.assetId==assetId)}
        }
    }
    suspend fun saveDraft(id:String,draft:SavedDraft)=writes.withLock{
        withContext(Dispatchers.IO+NonCancellable){
            val project=checkNotNull(dao.project(id))
            check(dao.revision(project.currentRevisionId)?.sourceAssetId==draft.assetId)
            drafts.save(id,draft)
        }
    }
    suspend fun loadPresets():List<ClockPreset> = writes.withLock{withContext(Dispatchers.IO){drafts.loadPresets()}}
    suspend fun savePresets(rows:List<ClockPreset>)=writes.withLock{withContext(Dispatchers.IO+NonCancellable){drafts.savePresets(rows)}}
    suspend fun storage(snapshotBytes:Long):StorageBreakdown=writes.withLock{
        withContext(Dispatchers.IO){StorageBreakdown(images.storedBytes(),drafts.draftBytes(),drafts.presetBytes(),snapshotBytes)}
    }
    suspend fun cleanup()=writes.withLock{
        withContext(Dispatchers.IO+NonCancellable){
            for(asset in dao.orphanAssets()){dao.deleteAsset(asset.id);images.delete(asset.id)}
            drafts.cleanup(dao.projectIds().toSet())
            images.cleanup(dao.assetIds().toSet())
        }
    }

    private suspend fun insertProject(name: String, assetId: String): String {
        val id = UUID.randomUUID().toString()
        val revisionId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.insertProject(ProjectEntity(id, name, now, now, revisionId))
        dao.insertRevision(RevisionEntity(revisionId, id, assetId, now))
        return id
    }

    override suspend fun rename(id: String, name: String) = writes.withLock {
        check(dao.rename(id, normalizedProjectName(name), System.currentTimeMillis()) == 1) { "Project not found" }
    }

    override suspend fun duplicate(id: String): String = writes.withLock {
        db.withTransaction {
            val project = checkNotNull(dao.project(id))
            val revision = checkNotNull(dao.revision(project.currentRevisionId))
            val copyId=insertProject(project.name.take(73) + " (copy)", revision.sourceAssetId)
            withContext(Dispatchers.IO){drafts.load(id)?.let{drafts.save(copyId,it)}}
            copyId
        }
    }

    override suspend fun delete(id: String) = writes.withLock {
        // Applied snapshots are self-contained and are never deleted here.
        withContext(Dispatchers.IO + NonCancellable) {
            db.withTransaction { check(dao.deleteProject(id) == 1) }
            drafts.delete(id)
            for (asset in dao.orphanAssets()) {
                // Commit metadata removal first; a crash leaves only an unreferenced file.
                dao.deleteAsset(asset.id)
                try { images.delete(asset.id) } catch (_: Exception) { /* never delete a referenced source */ }
            }
        }
    }
}
