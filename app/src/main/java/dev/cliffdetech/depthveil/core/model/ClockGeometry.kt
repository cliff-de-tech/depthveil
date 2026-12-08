package dev.cliffdetech.depthveil.core.model

/** Pure geometry used by the renderer; independent axes, normalized anchor. */
data class ClockGeometry(
    val scaleX: Float = 0.9f,
    val scaleY: Float = 1.9f,
    val anchorX: Float = 0.5f,
    val anchorY: Float = 0.34f
) {
    init {
        require(scaleX.isFinite() && scaleX in 0.4f..1.15f)
        require(scaleY.isFinite() && scaleY in 0.6f..4f)
        require(anchorX.isFinite() && anchorX in 0f..1f)
        require(anchorY.isFinite() && anchorY in 0f..1f)
    }
}
fun nextMinuteDelay(epochMillis: Long): Long =
    60_000L - Math.floorMod(epochMillis, 60_000L)
