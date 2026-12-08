package dev.cliffdetech.depthveil.feature.editor

import android.graphics.Bitmap
import androidx.compose.runtime.*
import dev.cliffdetech.depthveil.core.model.*
import dev.cliffdetech.depthveil.core.render.maskedBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Mutable editing state; saved copies remain independent of applied snapshots. */
class EditorSession(val source: Bitmap,val assetId:String) {
    var crop by mutableStateOf(CropConfig())
    var clock by mutableStateOf(ClockStyle()); private set
    var presets by mutableStateOf(emptyList<ClockPreset>())
    var presetsAvailable by mutableStateOf(true)
    var presetSaving by mutableStateOf(false)
    var presetError by mutableStateOf<String?>(null)
    var saveStatus by mutableStateOf("Saved locally")
    fun snapshot(assetId:String)=SavedDraft(assetId,source.width,source.height,crop,clock,mask)
    fun restore(draft:SavedDraft){
        require(draft.width==source.width && draft.height==source.height)
        crop=draft.crop;clock=draft.clock;mask=draft.mask.copyOf()
    }
    private val clockUndo=ArrayDeque<ClockStyle>()
    private val clockRedo=ArrayDeque<ClockStyle>()
    var clockHistoryVersion by mutableIntStateOf(0); private set
    val canUndoClock get()=clockHistoryVersion.let { clockUndo.isNotEmpty() }
    val canRedoClock get()=clockHistoryVersion.let { clockRedo.isNotEmpty() }
    private var gestureStart:ClockStyle?=null
    fun beginClockGesture(){if(gestureStart==null)gestureStart=clock}
    fun endClockGesture(){
        val previous=gestureStart ?: return
        gestureStart=null
        if(previous!=clock)recordClock(previous)
    }
    private fun recordClock(previous:ClockStyle){
        clockUndo.addLast(previous)
        while(clockUndo.size>32)clockUndo.removeFirst()
        clockRedo.clear();clockHistoryVersion++
    }
    fun updateClock(next:ClockStyle) {
        if(next==clock)return
        if(gestureStart==null)recordClock(clock)
        clock=next
    }
    fun undoClock() {
        val previous=clockUndo.removeLastOrNull() ?: return
        clockRedo.addLast(clock);clock=previous;clockHistoryVersion++
    }
    fun redoClock() {
        val next=clockRedo.removeLastOrNull() ?: return
        clockUndo.addLast(clock);clock=next;clockHistoryVersion++
    }
    var mask by mutableStateOf(ByteArray(source.width*source.height)); private set
    var subjects by mutableStateOf(emptyList<SubjectPatch>()); private set
    var selected by mutableStateOf(emptySet<Int>()); private set
    var historyVersion by mutableIntStateOf(0); private set
    private val history = MaskHistory()
    private var stroke: ByteArray? = null
    val canUndo get() = historyVersion.let { history.canUndo }
    val canRedo get() = historyVersion.let { history.canRedo }

    fun detected(patches: List<SubjectPatch>) {
        subjects = patches
        selected = patches.indices.toSet()
        replace(unionMask(source.width,source.height,patches))
    }
    fun select(index: Int) {
        selected = if(index in selected) selected-index else selected+index
        replace(unionMask(source.width,source.height,subjects.filterIndexed { i,_ -> i in selected }))
    }
    fun clear() { selected = emptySet(); replace(ByteArray(mask.size)) }
    private fun replace(next: ByteArray) {
        history.record(mask); mask=next; historyVersion++
    }
    fun beginStroke() { stroke=mask.copyOf() }
    fun stroke(x0: Float,y0: Float,x1: Float,y1: Float,brush: Float,restore: Boolean,softness: Float) {
        val working = stroke ?: return
        paintSegment(working,source.width,source.height,x0,y0,x1,y1,brush/2f,restore,softness)
    }
    fun endStroke() {
        val working=stroke ?: return
        stroke=null
        replace(working)
    }
    fun cancelStroke() { stroke=null }
    fun undo() { history.undo(mask)?.let { mask=it; historyVersion++ } }
    fun redo() { history.redo(mask)?.let { mask=it; historyVersion++ } }
    suspend fun overlay(tint: Int?) = withContext(Dispatchers.Default) { maskedBitmap(source,mask,tint) }
}
