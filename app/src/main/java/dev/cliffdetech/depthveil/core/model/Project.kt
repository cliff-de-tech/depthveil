package dev.cliffdetech.depthveil.core.model

import kotlinx.coroutines.flow.Flow

data class Project(
    val id: String,
    val name: String,
    val assetId: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val updatedAt: Long
)

enum class AppTheme { SYSTEM, MIDNIGHT, FROST }

data class Preferences(val theme: AppTheme = AppTheme.SYSTEM, val onboarded: Boolean = false)

data class StorageSummary(val sourceBytes: Long, val projectCount: Int)

interface ProjectRepository {
    fun observeProjects(): Flow<List<Project>>
    suspend fun rename(id: String, name: String)
    suspend fun duplicate(id: String): String
    suspend fun delete(id: String)
}

fun normalizedProjectName(name: String): String {
    val trimmed = name.trim()
    require(trimmed.isNotEmpty() && trimmed.length <= 80 && trimmed.none { it.isISOControl() })
    return trimmed
}

object ImportLimits {
    const val MAX_BYTES = 32L * 1024 * 1024
    const val MAX_PIXELS = 100_000_000L
    const val MAX_DIMENSION = 24_000
    const val PREVIEW_EDGE = 1024
    const val WALLPAPER_EDGE = 2340
    const val WALLPAPER_PIXELS = 3_000_000L
    fun acceptsWallpaper(width:Int,height:Int):Boolean =
        width in 1..WALLPAPER_EDGE && height in 1..WALLPAPER_EDGE && width.toLong()*height<=WALLPAPER_PIXELS
    fun wallpaperSize(width:Int,height:Int):Pair<Int,Int>{
        require(accepts(width,height))
        val scale=minOf(1.0,WALLPAPER_EDGE.toDouble()/maxOf(width,height),
            kotlin.math.sqrt(WALLPAPER_PIXELS.toDouble()/(width.toLong()*height)))
        return (width*scale).toInt().coerceAtLeast(1) to (height*scale).toInt().coerceAtLeast(1)
    }
    fun accepts(width: Int, height: Int): Boolean =
        width in 1..MAX_DIMENSION && height in 1..MAX_DIMENSION &&
            width.toLong() * height <= MAX_PIXELS
    fun previewSize(width: Int, height: Int, edge: Int = PREVIEW_EDGE): Pair<Int, Int> {
        require(accepts(width, height) && edge > 0)
        val largest = maxOf(width, height)
        if (largest <= edge) return width to height
        return (width.toLong() * edge / largest).toInt().coerceAtLeast(1) to
            (height.toLong() * edge / largest).toInt().coerceAtLeast(1)
    }
}
