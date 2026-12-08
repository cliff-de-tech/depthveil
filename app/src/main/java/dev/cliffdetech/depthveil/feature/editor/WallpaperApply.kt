package dev.cliffdetech.depthveil.feature.editor

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.cliffdetech.depthveil.core.data.WallpaperSnapshots
import dev.cliffdetech.depthveil.core.model.SnapshotState
import dev.cliffdetech.depthveil.core.designsystem.PrimaryAction
import dev.cliffdetech.depthveil.wallpaper.PersonalWallpaperService
import dev.cliffdetech.depthveil.feature.library.StudioViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Explicit confirmation only; an activity result is not proof of revision identity. */
@Composable
internal fun WallpaperApply(editor:EditorSession?,vm:StudioViewModel?=null){
    val context=LocalContext.current
    val store=remember{WallpaperSnapshots.get(context)}
    val scope=rememberCoroutineScope()
    val changes by store.changes.collectAsState()
    var state by remember{mutableStateOf<SnapshotState?>(null)}
    var busy by remember{mutableStateOf(false)}
    var message by rememberSaveable{mutableStateOf<String?>(null)}
    var returnedId by rememberSaveable{mutableStateOf<String?>(null)}
    var launchedId by rememberSaveable{mutableStateOf<String?>(null)}
    var confirmDialog by remember{mutableStateOf(false)}
    val component=remember{ComponentName(context,PersonalWallpaperService::class.java)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){ result->
        returnedId=launchedId
        launchedId=null
        message=if(result.resultCode==Activity.RESULT_OK)
            "Picker returned OK. Confirm only if you selected Depthveil."
        else "Picker returned without a confirmed result. If you cancelled, discard the candidate. Otherwise verify your selection before confirming."
    }
    LaunchedEffect(changes){
        try{state=store.current()}
        catch(e:CancellationException){throw e}
        catch(_:Exception){message="Snapshot storage could not be read. Existing wallpaper was not changed."}
    }
    fun run(action:suspend ()->Unit){
        if(busy)return
        busy=true
        scope.launch{
            try{action();state=store.current()}
            catch(e:CancellationException){throw e}
            catch(_:Exception){message="Could not complete the wallpaper operation. Previous active configuration was retained."}
            finally{busy=false}
        }
    }
    fun open(id:String){
        val manager=WallpaperManager.getInstance(context)
        if(!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed){
            message="This device or administrator does not allow wallpaper changes.";return
        }
        try{
            returnedId=null;launchedId=id
            launcher.launch(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,component))
        }catch(_:Exception){launchedId=null;message="No compatible system wallpaper picker is available. You can discard or retry the candidate."}
    }
    val current=state
    val candidate=current?.candidate
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    when{
        current==null->Text("Reading wallpaper state…")
        candidate!=null->{
            Text("A staged wallpaper is awaiting confirmation. It may be from an earlier editing session. The active design has not been replaced.")
            PrimaryAction("Open system wallpaper picker",{open(candidate)},!busy && launchedId==null)
            if(returnedId==candidate){
                OutlinedButton(enabled=!busy,onClick={confirmDialog=true}){Text("I selected Depthveil — confirm design")}
            }
            TextButton(enabled=!busy && launchedId==null,onClick={run{
                store.discard(candidate);returnedId=null;message="Candidate discarded. Previous active design retained."
            }}){Text("Discard candidate")}
        }
        editor!=null->PrimaryAction("Apply live wallpaper",{
            val mask=editor.mask.copyOf()
            val maskWidth=editor.source.width
            val maskHeight=editor.source.height
            val assetId=editor.assetId
            val crop=editor.crop
            val style=editor.clock
            run{
                message="Preparing detailed wallpaper assets…"
                val source=checkNotNull(vm).renderSource(assetId)
                val id=try{store.stage(source,mask,maskWidth,maskHeight,crop,style)}finally{source.recycle()}
                state=store.current()
                message="Wallpaper prepared. Confirm your selection after the system picker."
                open(id)
            }
        },!busy)
        else->Text(if(current.active==null)"No committed personal wallpaper yet." else "A personal wallpaper configuration is saved. Its current system destination is not guaranteed.")
    }
    message?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
    if(confirmDialog && candidate!=null){
        AlertDialog(onDismissRequest={confirmDialog=false},title={Text("Confirm staged design?")},
            text={Text("Only continue if you selected Depthveil in Android’s wallpaper picker. If you cancelled, choose Keep previous. Confirming replaces the design used by all active personal Depthveil wallpaper instances; Android controls the destinations.")},
            confirmButton={TextButton(onClick={
                confirmDialog=false
                run{
                    if(Build.VERSION.SDK_INT>=34){
                        val manager=WallpaperManager.getInstance(context)
                        val match=listOf(WallpaperManager.FLAG_SYSTEM,WallpaperManager.FLAG_LOCK).any{flag->
                            try{manager.getWallpaperInfo(flag)?.component==component}catch(_:Exception){false}
                        }
                        if(!match){message="Android does not currently report Depthveil as a live wallpaper. Reopen the picker or discard.";return@run}
                    }
                    store.confirm(candidate,true);returnedId=null
                    message="Design committed locally. Check your selected home or lock screen; destination and visual compatibility still need verification."
                }
            }){Text("Confirm design")}},
            dismissButton={TextButton(onClick={confirmDialog=false}){Text("Keep previous")}})
    }
}
