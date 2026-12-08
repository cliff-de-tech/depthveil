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
    private val images: PrivateImages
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
            insertProject(project.name.take(73) + " (copy)", revision.sourceAssetId)
        }
    }

    override suspend fun delete(id: String) = writes.withLock {
        // Only draft projects exist in this milestone. Applied snapshots will add
        // reference protection before imported wallpapers can be applied.
        withContext(Dispatchers.IO + NonCancellable) {
            db.withTransaction { check(dao.deleteProject(id) == 1) }
            for (asset in dao.orphanAssets()) {
                // Commit metadata removal first; a crash leaves only an unreferenced file.
                dao.deleteAsset(asset.id)
                try { images.delete(asset.id) } catch (_: Exception) { /* never delete a referenced source */ }
            }
        }
    }
}
