package dev.cliffdetech.depthveil.feature.editor

import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cliffdetech.depthveil.core.model.Project
import dev.cliffdetech.depthveil.core.model.SavedDraft
import dev.cliffdetech.depthveil.feature.library.StudioViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Snapshot masks are immutable after publication; strokes edit a separate working copy. */
@Composable
internal fun DraftAutosave(project:Project,editor:EditorSession,vm:StudioViewModel):()->Unit{
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    val tracker=remember(editor){DraftSaveTracker(editor.snapshot(project.assetId))}
    fun flush(){
        val draft=editor.snapshot(project.assetId)
        if(draft==tracker.queued)return
        tracker.queued=draft
        val sequence=++tracker.sequence
        editor.saveStatus="Saving locally…"
        vm.enqueueDraft(project.id,draft){ok->
            if(tracker.sequence==sequence){
                if(!ok)tracker.queued=null
                editor.saveStatus=if(ok){
                    if(editor.snapshot(project.assetId)==draft)"Saved locally" else "Unsaved changes"
                }else "Save failed · use Save now to retry"
            }
        }
    }
    LaunchedEffect(editor){
        snapshotFlow{editor.snapshot(project.assetId)}.collectLatest{
            if(it!=tracker.queued){
                editor.saveStatus="Unsaved changes"
                delay(750)
                flush()
            }
        }
    }
    DisposableEffect(editor,lifecycle){
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)flush()}
        lifecycle.addObserver(observer)
        onDispose{lifecycle.removeObserver(observer);flush()}
    }
    return {flush()}
}
private class DraftSaveTracker(var queued:SavedDraft?,var sequence:Long=0)
