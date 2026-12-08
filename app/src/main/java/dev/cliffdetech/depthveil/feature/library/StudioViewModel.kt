package dev.cliffdetech.depthveil.feature.library

import android.graphics.Bitmap
import android.app.Application
import dev.cliffdetech.depthveil.core.data.WallpaperSnapshots
import dev.cliffdetech.depthveil.core.model.SavedDraft
import dev.cliffdetech.depthveil.core.model.ClockPreset
import dev.cliffdetech.depthveil.core.model.StorageBreakdown
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.cliffdetech.depthveil.core.data.LocalProjects
import dev.cliffdetech.depthveil.core.data.PreferenceStore
import dev.cliffdetech.depthveil.core.imaging.InvalidImage
import dev.cliffdetech.depthveil.core.imaging.PrivateImages
import dev.cliffdetech.depthveil.core.model.AppTheme
import dev.cliffdetech.depthveil.core.model.Project
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class Operation(val busy: Boolean = false, val message: String? = null, val openedProject: String? = null)

@HiltViewModel
class StudioViewModel @Inject constructor(
    private val repository: LocalProjects,
    private val prefs: PreferenceStore,
    private val images: PrivateImages,
    application: Application
) : ViewModel() {
    private val _operation = MutableStateFlow(Operation())
    val operation = _operation.asStateFlow()
    val preferences = prefs.preferences.map<dev.cliffdetech.depthveil.core.model.Preferences, dev.cliffdetech.depthveil.core.model.Preferences?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val projects = repository.observeProjects().map<List<Project>, List<Project>?> { it }
        .catch { _operation.value = Operation(message = "Could not read the local library."); emit(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val snapshots=WallpaperSnapshots.get(application)
    val storedBytes = MutableStateFlow<StorageBreakdown?>(null)
    private val draftQueue=Mutex()
    suspend fun loadDraft(id:String,assetId:String)=draftQueue.withLock{repository.loadDraft(id,assetId)}
    fun enqueueDraft(id:String,draft:SavedDraft,finished:(Boolean)->Unit){
        // Activity ViewModel survives editor navigation; enqueue synchronously in call order.
        viewModelScope.launch(start=CoroutineStart.UNDISPATCHED){
            try{draftQueue.withLock{repository.saveDraft(id,draft)};finished(true)}
            catch(e:CancellationException){throw e}
            catch(_:Exception){finished(false)}
        }
    }
    suspend fun loadPresets()=draftQueue.withLock{repository.loadPresets()}
    fun enqueuePresets(rows:List<ClockPreset>,finished:(Boolean)->Unit){
        viewModelScope.launch(start=CoroutineStart.UNDISPATCHED){
            try{draftQueue.withLock{repository.savePresets(rows)};finished(true)}
            catch(e:CancellationException){throw e}
            catch(_:Exception){finished(false)}
        }
    }
    fun cleanupStorage()=perform { repository.cleanup(); snapshots.cleanup(); refreshStorage(); null }

    private fun perform(action: suspend () -> String?) {
        if (_operation.value.busy) return
        _operation.value = Operation(busy = true)
        viewModelScope.launch {
            try {
                val opened = action()
                _operation.value = Operation(openedProject = opened)
            } catch (e: CancellationException) {
                _operation.value = Operation()
                throw e
            } catch (e: InvalidImage) {
                _operation.value = Operation(message = e.message ?: "Image not supported.")
            } catch (_: Exception) {
                _operation.value = Operation(message = "Could not complete the operation. Check your storage or choose another image.")
            }
        }
    }
    fun import(uri: Uri) = perform { repository.import(uri) }
    fun rename(id: String, name: String) = perform { repository.rename(id, name); null }
    fun duplicate(id: String) = perform { repository.duplicate(id) }
    fun delete(id: String) = perform { repository.delete(id); null }
    fun setTheme(theme: AppTheme) = perform { prefs.setTheme(theme); null }
    fun finishOnboarding() = perform { prefs.finishOnboarding(); null }
    fun dismissMessage() { _operation.update { it.copy(message = null) } }
    fun consumeOpened() { _operation.update { it.copy(openedProject = null) } }
    suspend fun renderSource(assetId:String):Bitmap=images.renderSource(assetId)
    suspend fun preview(assetId: String, edge: Int): Bitmap = images.preview(assetId, edge)
    fun refreshStorage() {
        viewModelScope.launch {
            storedBytes.value = null
            try { storedBytes.value = repository.storage(snapshots.storedBytes()) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { _operation.update { it.copy(message = "Could not measure private image storage.") } }
        }
    }
}
