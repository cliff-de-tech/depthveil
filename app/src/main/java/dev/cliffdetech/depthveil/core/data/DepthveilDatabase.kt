package dev.cliffdetech.depthveil.core.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey val id: String,
    val relativePath: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val sha256: String
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val currentRevisionId: String
)

@Entity(
    tableName = "revisions",
    foreignKeys = [
        ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = AssetEntity::class, parentColumns = ["id"], childColumns = ["sourceAssetId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("projectId"), Index("sourceAssetId")]
)
data class RevisionEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val sourceAssetId: String,
    val createdAt: Long,
    val schemaVersion: Int = 1
)

data class ProjectRecord(
    val id: String, val name: String, val assetId: String,
    val width: Int, val height: Int, val sizeBytes: Long, val updatedAt: Long
)

@Dao
interface ProjectDao {
    @Query("SELECT p.id, p.name, a.id AS assetId, a.width, a.height, a.sizeBytes, p.updatedAt FROM projects p JOIN revisions r ON r.id = p.currentRevisionId AND r.projectId = p.id JOIN assets a ON a.id = r.sourceAssetId ORDER BY p.updatedAt DESC, p.id")
    fun observe(): Flow<List<ProjectRecord>>
    @Query("SELECT id FROM projects") suspend fun projectIds(): List<String>
    @Query("SELECT id FROM assets") suspend fun assetIds(): List<String>
    @Query("SELECT * FROM projects WHERE id = :id") suspend fun project(id: String): ProjectEntity?
    @Query("SELECT * FROM revisions WHERE id = :id") suspend fun revision(id: String): RevisionEntity?
    @Query("SELECT * FROM assets WHERE id = :id") suspend fun asset(id: String): AssetEntity?
    @Insert suspend fun insertAsset(asset: AssetEntity)
    @Insert suspend fun insertProject(project: ProjectEntity)
    @Insert suspend fun insertRevision(revision: RevisionEntity)
    @Query("UPDATE projects SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: String, name: String, now: Long): Int
    @Query("DELETE FROM projects WHERE id = :id") suspend fun deleteProject(id: String): Int
    @Query("SELECT * FROM assets WHERE NOT EXISTS (SELECT 1 FROM revisions WHERE sourceAssetId = assets.id)")
    suspend fun orphanAssets(): List<AssetEntity>
    @Query("DELETE FROM assets WHERE id = :id") suspend fun deleteAsset(id: String)
}

@Database(entities = [AssetEntity::class, ProjectEntity::class, RevisionEntity::class], version = 1, exportSchema = true)
abstract class DepthveilDatabase : RoomDatabase() {
    abstract fun projects(): ProjectDao
}
