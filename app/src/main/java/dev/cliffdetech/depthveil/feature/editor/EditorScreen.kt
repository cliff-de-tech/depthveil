package dev.cliffdetech.depthveil.feature.editor

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.collectLatest
import dev.cliffdetech.depthveil.core.model.SavedDraft
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import dev.cliffdetech.depthveil.core.designsystem.*
import dev.cliffdetech.depthveil.core.imaging.MlKitSubjectEngine
import dev.cliffdetech.depthveil.core.model.CropConfig
import dev.cliffdetech.depthveil.core.model.formatClock
import java.time.ZonedDateTime
import java.util.Locale
import android.text.format.DateFormat
import androidx.compose.foundation.horizontalScroll
import dev.cliffdetech.depthveil.core.model.Project
import dev.cliffdetech.depthveil.core.render.*
import dev.cliffdetech.depthveil.core.model.nextMinuteDelay
import dev.cliffdetech.depthveil.feature.library.StudioViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun EditorScreen(project: Project, vm: StudioViewModel) {
    val context = LocalContext.current
    val engine = remember { MlKitSubjectEngine(context.applicationContext) }
    var loadFailed by remember(project.id) { mutableStateOf(false) }
    var attempt by remember(project.id){mutableIntStateOf(0)}
    val session by produceState<EditorSession?>(null, project.id, attempt) {
        value=null;loadFailed=false
        try {
            val loaded=EditorSession(vm.preview(project.assetId,1024),project.assetId)
            vm.loadDraft(project.id,project.assetId)?.let{loaded.restore(it)}
            try{loaded.presets=vm.loadPresets()}
            catch(e:CancellationException){throw e}
            catch(_:Exception){loaded.presetsAvailable=false}
            value=loaded
        }
        catch(e: CancellationException) { throw e }
        catch(_: Exception) { loadFailed=true }
    }
    val editor=session
    if(editor == null) {
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
            if(loadFailed) Column(horizontalAlignment=Alignment.CenterHorizontally){
                Text("Source or saved draft could not be read. Existing data has not been overwritten.")
                TextButton(onClick={attempt++}){Text("Retry")}
            }
            else CircularProgressIndicator()
        }
        return
    }
    val saveNow=DraftAutosave(project,editor,vm)
    EditorTools(editor,engine,vm,saveNow)
}

@Composable
private fun EditorTools(editor: EditorSession, engine: MlKitSubjectEngine, vm:StudioViewModel,saveNow:()->Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var ready by remember { mutableStateOf<Boolean?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var operation by remember { mutableStateOf<Job?>(null) }
    val scope=rememberCoroutineScope()
    LaunchedEffect(engine) {
        try { ready=engine.ready() }
        catch(e:CancellationException){throw e}
        catch(_:Exception){ready=false}
    }
    fun run(action: suspend () -> Unit) {
        if(busy) return
        busy=true; message=null
        operation=scope.launch {
            try { action() }
            catch(e:CancellationException){ throw e }
            catch(_:Exception){ message="AI unavailable or processing failed. Retry or use manual masking." }
            finally { busy=false }
        }
    }
    if(tab==3) {
        ClockStudio(editor,vm,onBackToMask={tab=2},saveNow=saveNow)
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(StudioMargin),
        verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically){
            Text(editor.saveStatus,Modifier.weight(1f),color=MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick=saveNow){Text("Save now")}
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            listOf("Crop","Subject","Mask","Clock Studio").forEachIndexed { index,label ->
                FilterChip(selected=tab==index,onClick={tab=index},enabled=!busy,label={Text(label)},
                    modifier=Modifier.heightIn(min=48.dp))
            }
        }
        when(tab) {
            0 -> {
                LayerPreview(editor,false,false,Modifier.fillMaxWidth().height(328.dp),onPan={dx,dy ->
                    editor.crop=editor.crop.copy(x=(editor.crop.x-dx).coerceIn(0f,1f),y=(editor.crop.y-dy).coerceIn(0f,1f))
                })
                Text("Zoom · ${(editor.crop.zoom*100).roundToInt()}%")
                Slider(value=editor.crop.zoom,onValueChange={editor.crop=editor.crop.copy(zoom=it)},valueRange=1f..4f)
                Text("Horizontal position")
                Slider(editor.crop.x,{editor.crop=editor.crop.copy(x=it)})
                Text("Vertical position")
                Slider(editor.crop.y,{editor.crop=editor.crop.copy(y=it)})
                OutlinedButton(onClick={editor.crop=CropConfig()}){Text("Reset crop")}
                PrimaryAction("Select subject",{tab=1})
            }
            1 -> {
                LayerPreview(editor,false,true,Modifier.fillMaxWidth().height(328.dp))
                Text(when(ready){true->"Model ready";false->"Model not ready or unavailable";null->"Checking model…"})
                if(busy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    TextButton(onClick={operation?.cancel()}){Text("Cancel")}
                } else if(ready!=true) {
                    Text("The initial Google Play services model download may require internet. Photos are processed locally.")
                    PrimaryAction("Prepare AI model",{
                        run { ready=engine.prepare(); if(ready!=true) message="Download requested. Check readiness again when connected." }
                    })
                } else PrimaryAction("Detect subjects",{
                    run {
                        val patches=engine.detect(editor.source)
                        if(patches.isEmpty()) message="No subjects detected. Refine manually or use a flat preview."
                        else editor.detected(patches)
                    }
                })
                if(editor.subjects.isNotEmpty()) {
                    Text("Changing selection replaces the current mask; Undo restores the previous pixels.")
                    editor.subjects.indices.forEach { index ->
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Checkbox(index in editor.selected,onCheckedChange={editor.select(index)},enabled=!busy)
                            Text("Subject ${index+1}")
                        }
                    }
                }
                OutlinedButton(onClick={tab=2},enabled=!busy){Text("Manual mask")}
            }
            2 -> {
                MaskTools(editor)
                PrimaryAction("Open Clock Studio",{tab=3})
            }
        }
        message?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    }
}

@Composable
internal fun LayerPreview(editor:EditorSession,clock:Boolean,foreground:Boolean,modifier:Modifier,
    onPan:((Float,Float)->Unit)?=null, guides:Boolean=false, oem:Boolean=false,
    onPanStart:(()->Unit)?=null,onPanEnd:(()->Unit)?=null,onZoom:((Float)->Unit)?=null) {
    val context=LocalContext.current
    val renderer=remember { ImportedPreviewRenderer(context.assets) }
    val mask=editor.mask
    val layer by produceState<Bitmap?>(null,mask,clock,foreground) {
        value=null
        if(foreground) value=editor.overlay(if(clock)null else AndroidColor.rgb(139,92,246))
    }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    val style=editor.clock
    val time=formatClock(now,Locale.getDefault(),DateFormat.is24HourFormat(context),style)
    LaunchedEffect(clock) {
        if(clock) while(true) { now=ZonedDateTime.now();delay(nextMinuteDelay(System.currentTimeMillis())) }
    }
    Box(modifier,contentAlignment=Alignment.Center) {
        val currentPan by rememberUpdatedState(onPan)
        val currentStart by rememberUpdatedState(onPanStart)
        val currentEnd by rememberUpdatedState(onPanEnd)
        val currentZoom by rememberUpdatedState(onZoom)
        val panModifier=if(onZoom!=null) Modifier.pointerInput(Unit){
            // Pinch changes the overall clock size; pan remains an alternative in Position.
            detectTransformGestures{_,pan,zoom,_->
                currentZoom?.invoke(zoom)
                currentPan?.invoke(pan.x/size.width,pan.y/size.height)
            }
        }else if(onPan==null) Modifier else Modifier.pointerInput(Unit) {
            detectDragGestures(onDragStart={currentStart?.invoke()},onDragEnd={currentEnd?.invoke()},onDragCancel={currentEnd?.invoke()}) { change,amount ->
                change.consume()
                currentPan?.invoke(amount.x/size.width,amount.y/size.height)
            }
        }
        Canvas(Modifier.fillMaxHeight().aspectRatio(9f/19.5f).then(panModifier)) {
            renderer.draw(drawContext.canvas.nativeCanvas,size.width,size.height,editor.source,layer,editor.crop,if(clock)time else null,foreground,style)
            if(guides) {
                drawLine(Color.White.copy(alpha=.45f),Offset(size.width/2,0f),Offset(size.width/2,size.height),strokeWidth=1f)
                drawLine(Color.White.copy(alpha=.45f),Offset(0f,size.height/2),Offset(size.width,size.height/2),strokeWidth=1f)
            }
            if(oem) {
                val p=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color=AndroidColor.WHITE;textSize=size.width*.18f;textAlign=android.graphics.Paint.Align.CENTER
                }
                drawContext.canvas.nativeCanvas.drawText(time.time,size.width*.5f,size.height*.28f,p)
            }
        }
    }
}

@Composable
private fun MaskTools(editor:EditorSession) {
    var restore by remember { mutableStateOf(true) }
    var before by remember { mutableStateOf(false) }
    var brush by remember { mutableFloatStateOf(24f) }
    var softness by remember { mutableFloatStateOf(.35f) }
    val colors=listOf(0xff8b5cf6,0xfffca5a5,0xff34d399)
    var tint by remember { mutableIntStateOf(colors[0].toInt()) }
    val mask=editor.mask
    val overlay by produceState<Bitmap?>(null,mask,tint) { value=editor.overlay(tint) }
    var points by remember { mutableStateOf<List<Offset>>(emptyList()) }
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick={editor.undo()},enabled=editor.canUndo){Text("Undo")}
        OutlinedButton(onClick={editor.redo()},enabled=editor.canRedo){Text("Redo")}
        TextButton(onClick={editor.clear()}){Text("Clear")}
    }
    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
        val ratio=editor.source.width.toFloat()/editor.source.height
        Box(Modifier.widthIn(max=328.dp).heightIn(max=360.dp).aspectRatio(ratio)
            .pointerInput(restore,brush,softness,before) {
                if(!before) detectTapGestures { p ->
                    val x=p.x/size.width*editor.source.width; val y=p.y/size.height*editor.source.height
                    editor.beginStroke();editor.stroke(x,y,x,y,brush,restore,softness);editor.endStroke()
                }
            }.pointerInput(restore,brush,softness,before) {
                if(!before) detectDragGestures(
                    onDragStart={p -> editor.beginStroke();points=listOf(p)},
                    onDragEnd={editor.endStroke();points=emptyList()},
                    onDragCancel={editor.cancelStroke();points=emptyList()}
                ){change,amount ->
                    change.consume()
                    val p=change.position;val q=p-amount
                    editor.stroke(q.x/size.width*editor.source.width,q.y/size.height*editor.source.height,
                        p.x/size.width*editor.source.width,p.y/size.height*editor.source.height,brush,restore,softness)
                    points=(points+p).takeLast(96)
                }
            }) {
            Image(editor.source.asImageBitmap(),"Source image",Modifier.matchParentSize(),contentScale=ContentScale.FillBounds)
            if(!before) overlay?.let { Image(it.asImageBitmap(),"Current mask overlay",Modifier.matchParentSize(),contentScale=ContentScale.FillBounds) }
            if(!before) Canvas(Modifier.matchParentSize()) {
                points.zipWithNext().forEach { (a,b) -> drawLine(if(restore)Color(tint).copy(alpha=.6f) else Color.White.copy(alpha=.65f),
                    a,b,strokeWidth=brush*size.width/editor.source.width) }
            }
        }
    }
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        FilterChip(restore,{restore=true},label={Text("Restore")},modifier=Modifier.heightIn(min=48.dp))
        FilterChip(!restore,{restore=false},label={Text("Erase")},modifier=Modifier.heightIn(min=48.dp))
        FilterChip(before,{before=!before},label={Text(if(before)"Before" else "After")},modifier=Modifier.heightIn(min=48.dp))
    }
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text("Overlay")
        colors.forEachIndexed { index,c ->
            val active=tint==c.toInt()
            Box(Modifier.size(48.dp).clickable(role=Role.RadioButton){tint=c.toInt()}
                .semantics { contentDescription=listOf("Violet","Rose","Green")[index];selected=active },
                contentAlignment=Alignment.Center) {
                Box(Modifier.size(32.dp).border(if(active)3.dp else 1.dp,if(active)MaterialTheme.colorScheme.primary else Color.Transparent,CircleShape)
                    .padding(4.dp).background(Color(c.toInt()),CircleShape))
            }
        }
    }
    Text("Brush diameter · ${brush.roundToInt()} px (working image)")
    Slider(brush,{brush=it},valueRange=2f..100f)
    Text("Edge softness · ${(softness*100).roundToInt()}%")
    Slider(softness,{softness=it})
}
