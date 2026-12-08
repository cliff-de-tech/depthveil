package dev.cliffdetech.depthveil.core.model

import kotlin.math.*

/** Crop window normalized against an oriented source. */
data class CropConfig(val zoom: Float = 1f, val x: Float = .5f, val y: Float = .5f) {
    init {
        require(zoom.isFinite() && zoom in 1f..4f)
        require(x.isFinite() && x in 0f..1f && y.isFinite() && y in 0f..1f)
    }
}
data class SourceWindow(val left: Float, val top: Float, val width: Float, val height: Float)
fun cropWindow(w: Int, h: Int, targetAspect: Float, crop: CropConfig): SourceWindow {
    require(w > 0 && h > 0 && targetAspect.isFinite() && targetAspect > 0)
    val width = min(w.toFloat(), h * targetAspect) / crop.zoom
    val height = width / targetAspect
    return SourceWindow((w - width).coerceAtLeast(0f) * crop.x,
        (h - height).coerceAtLeast(0f) * crop.y, width, height)
}

/** A confidence patch is source-aligned, with a byte per pixel (0..255). */
data class SubjectPatch(val left: Int, val top: Int, val width: Int, val height: Int, val alpha: ByteArray) {
    init { require(width > 0 && height > 0 && width.toLong() * height == alpha.size.toLong()) }
}
fun unionMask(w: Int, h: Int, subjects: List<SubjectPatch>): ByteArray {
    require(w in 1..1024 && h in 1..1024)
    val out = ByteArray(w * h)
    for (s in subjects) {
        for (y in 0 until s.height) {
            val dy = s.top + y
            if (dy !in 0 until h) continue
            for (x in 0 until s.width) {
                val dx = s.left + x
                if (dx !in 0 until w) continue
                val i = dy * w + dx
                val v = s.alpha[y * s.width + x].toInt() and 255
                if (v > (out[i].toInt() and 255)) out[i] = v.toByte()
            }
        }
    }
    return out
}
fun confidenceByte(value: Float): Byte =
    (if (value.isFinite()) (value.coerceIn(0f,1f)*255).roundToInt() else 0).toByte()

/** Bounded, pixel-space brush. Interpolated stamps prevent gaps between motion events. */
fun paintSegment(mask: ByteArray, w: Int, h: Int, x0: Float, y0: Float, x1: Float, y1: Float,
    radius: Float, restore: Boolean, softness: Float) {
    require(w > 0 && h > 0 && mask.size == w * h && radius.isFinite() && radius in 1f..100f)
    require(listOf(x0,y0,x1,y1,softness).all { it.isFinite() })
    val ax = x0.coerceIn(0f,w-1f); val ay = y0.coerceIn(0f,h-1f)
    val bx = x1.coerceIn(0f,w-1f); val by = y1.coerceIn(0f,h-1f)
    val steps = ceil(hypot(bx-ax,by-ay)/max(1f,radius*.45f)).toInt().coerceAtLeast(1)
    val core = radius * (1f-softness.coerceIn(0f,1f))
    for (step in 0..steps) {
        val t = step.toFloat()/steps
        val cx = ax+(bx-ax)*t; val cy = ay+(by-ay)*t
        for (y in floor(cy-radius).toInt().coerceAtLeast(0)..ceil(cy+radius).toInt().coerceAtMost(h-1)) {
            for (x in floor(cx-radius).toInt().coerceAtLeast(0)..ceil(cx+radius).toInt().coerceAtMost(w-1)) {
                val distance = hypot(x-cx,y-cy)
                if (distance > radius) continue
                val strength = if (distance <= core || radius == core) 1f else (radius-distance)/(radius-core)
                val idx = y*w+x
                val old = mask[idx].toInt() and 255
                val next = if (restore) max(old,(strength*255).roundToInt()) else min(old,((1-strength)*255).roundToInt())
                mask[idx] = next.toByte()
            }
        }
    }
}
class MaskHistory(private val limit: Int = 8) {
    init { require(limit in 1..12) }
    private val undo = ArrayDeque<ByteArray>()
    private val redo = ArrayDeque<ByteArray>()
    val canUndo get() = undo.isNotEmpty()
    val canRedo get() = redo.isNotEmpty()
    fun record(previous: ByteArray) {
        undo.addLast(previous.copyOf())
        while (undo.size > limit) undo.removeFirst()
        redo.clear()
    }
    fun undo(current: ByteArray): ByteArray? {
        val previous = undo.removeLastOrNull() ?: return null
        redo.addLast(current.copyOf())
        return previous
    }
    fun redo(current: ByteArray): ByteArray? {
        val next = redo.removeLastOrNull() ?: return null
        undo.addLast(current.copyOf())
        return next
    }
}
