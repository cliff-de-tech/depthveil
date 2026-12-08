package dev.cliffdetech.depthveil.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import dev.cliffdetech.depthveil.core.model.*
import java.util.UUID
import dev.cliffdetech.depthveil.feature.library.StudioViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt

private val tabs=listOf("Layout","Type","Material","Color","Position","Date","Presets")
private fun Enum<*>.label()=name.lowercase().replace('_',' ').replaceFirstChar { it.uppercase() }
private fun hex(c:Int)="#%06X".format(c and 0xffffff)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClockStudio(editor:EditorSession,vm:StudioViewModel,onBackToMask:()->Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var preview by remember { mutableStateOf(false) }
    var oem by remember { mutableStateOf(false) }
    val s=editor.clock
    val update=editor::updateClock
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal=16.dp)) {
    val previewHeight=maxHeight * (if(preview) .68f else .43f)
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(if(preview)"Full preview" else "Clock Studio",style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f))
        TextButton(onClick={preview=!preview},modifier=Modifier.heightIn(min=48.dp)) { Text(if(preview)"Edit" else "Preview") }
    }
    LayerPreview(editor,true,true,Modifier.fillMaxWidth().height(previewHeight),
        onPan=if(!preview && tab==4) { dx,dy ->
            val c=editor.clock
            editor.updateClock(c.copy(x=(c.x+dx).coerceIn(0f,1f),y=(c.y+dy).coerceIn(0f,1f)))
        } else null,
        guides=!preview && tab==4 && s.guides,oem=preview && oem,
        onPanStart=editor::beginClockGesture,onPanEnd={
            editor.updateClock(editor.clock.moved(editor.clock.x,editor.clock.y));editor.endClockGesture()
        })
    if(preview) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ToggleRow("Simulate OEM clock",oem){oem=it}
            Text("Illustrative native clock placement. Android controls the real lock screen and wallpaper destinations.")
            WallpaperApply(editor)
        }
    } else {
    ScrollableTabRow(selectedTabIndex=tab,edgePadding=0.dp) {
        tabs.forEachIndexed { index,title ->
            Tab(selected=tab==index,onClick={tab=index},text={Text(title)},modifier=Modifier.heightIn(min=48.dp))
        }
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        TextButton(onClick=onBackToMask){Text("Mask")}
        OutlinedButton(onClick=editor::undoClock,enabled=editor.canUndoClock){Text("Undo")}
        OutlinedButton(onClick=editor::redoClock,enabled=editor.canRedoClock){Text("Redo")}
    }
    key(tab) {
        when(tab) {
            0 -> {
                Choices("Layout",ClockLayout.entries,s.layout){update(s.withLayout(it))}
                ToggleRow("Show clock",s.visible){update(s.copy(visible=it))}
                ToggleRow("Lock proportions",s.proportional){update(s.copy(proportional=it))}
                StudioSlider("Size",s.size,.08f.. .38f,100,"%"){update(s.copy(size=it))}
                StudioSlider("Vertical stretch",s.scaleY,.6f..4f,100,"%"){update(s.height(it))}
                StudioSlider("Horizontal stretch",s.scaleX,.4f..1.15f,100,"%"){update(s.width(it))}
            }
            1 -> {
                Choices("Typeface",ClockFont.entries,s.font){update(s.copy(font=it))}
                Text("Android system font families; exact glyphs and weight support vary by device.",style=MaterialTheme.typography.bodySmall)
                StudioSlider("Weight",s.weight.toFloat(),100f..900f,1,""){update(s.copy(weight=it.roundToInt()))}
                StudioSlider("Digit spacing",s.tracking,-.08f.. .2f,100,"%"){update(s.copy(tracking=it))}
                if(s.layout==ClockLayout.STACKED) StudioSlider("Line spacing",s.lineSpacing,0f.. .5f,100,"%"){update(s.copy(lineSpacing=it))}
                Choices("Time format",ClockFormat.entries,s.format){update(s.copy(format=it))}
                Choices("Numerals",Numerals.entries,s.numerals){update(s.copy(numerals=it))}
                ToggleRow("AM / PM in 12-hour mode",s.amPm){update(s.copy(amPm=it))}
                ToggleRow("Leading zero",s.leadingZero){update(s.copy(leadingZero=it))}
            }
            2 -> {
                Choices("Finish",ClockFinish.entries,s.finish){update(s.copy(finish=it))}
                StudioSlider("Opacity",s.opacity,0f..1f,100,"%"){update(s.copy(opacity=it))}
                if(s.finish==ClockFinish.FROSTED) StudioSlider("Frost",s.frost,0f..1f,100,"%"){update(s.copy(frost=it))}
                if(s.finish==ClockFinish.GLASS || s.finish==ClockFinish.FROSTED) {
                    StudioSlider("Edge highlight",s.highlight,0f..1f,100,"%"){update(s.copy(highlight=it))}
                    Text("Lightweight sampled glass — not optical refraction.",style=MaterialTheme.typography.bodySmall)
                }
                StudioSlider("Outline width",s.outline,0f.. .025f,1000,"‰"){update(s.copy(outline=it))}
                HexControl("Outline color",s.outlineColor){update(s.copy(outlineColor=it))}
                StudioSlider("Shadow intensity",s.shadow,0f..1f,100,"%"){update(s.copy(shadow=it))}
                StudioSlider("Shadow offset",s.shadowOffset,0f.. .04f,1000,"‰"){update(s.copy(shadowOffset=it))}
                HexControl("Shadow color",s.shadowColor){update(s.copy(shadowColor=it))}
            }
            3 -> {
                val palette=remember(editor.source) {
                    val b=editor.source
                    listOf(0xfff5f3ff.toInt(),0xffc4b5fd.toInt(),0xff8b5cf6.toInt(),0xff6d28d9.toInt(),
                        b.getPixel(b.width/4,b.height/4) or 0xff000000.toInt(),
                        b.getPixel(b.width*3/4,b.height*3/4) or 0xff000000.toInt()).distinct()
                }
                Text("Palette · includes colors sampled from your photo")
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    palette.forEach { color ->
                        Box(Modifier.size(48.dp).clickable(role=Role.RadioButton){update(s.copy(color=color))}
                            .semantics{contentDescription=hex(color);selected=s.color==color},contentAlignment=Alignment.Center) {
                            Box(Modifier.size(32.dp).border(if(s.color==color)3.dp else 1.dp,MaterialTheme.colorScheme.onSurface,CircleShape)
                                .padding(4.dp).background(Color(color),CircleShape))
                        }
                    }
                }
                HexControl("Tint / gradient start",s.color){update(s.copy(color=it))}
                if(s.finish==ClockFinish.GRADIENT) {
                    HexControl("Gradient end",s.gradientEnd){update(s.copy(gradientEnd=it))}
                    StudioSlider("Gradient angle",s.angle,0f..360f,1,"°"){update(s.copy(angle=it))}
                }
            }
            4 -> {
                Text("Drag the clock on the preview or adjust the sliders.")
                StudioSlider("Clock X",s.x,0f..1f,100,"%"){update(s.moved(it,s.y))}
                StudioSlider("Clock Y",s.y,0f..1f,100,"%"){update(s.moved(s.x,it))}
                ToggleRow("Alignment guides",s.guides){update(s.copy(guides=it))}
                ToggleRow("Snap to anchors",s.snap){update(s.copy(snap=it))}
                ToggleRow("Fit inside safe canvas",s.fit){update(s.copy(fit=it))}
                ToggleRow("Foreground depth",s.depth){update(s.copy(depth=it))}
                ToggleRow("Clock behind subject",s.behind){update(s.copy(behind=it))}
                if(s.depth && s.behind && editor.mask.any { (it.toInt() and 255)>128 })
                    Text("Check clock readability. If the subject hides too much, move the clock or bring it forward.",color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            5 -> {
                val d=s.date
                ToggleRow("Show date",d.visible){update(s.copy(date=d.copy(visible=it)))}
                Choices("Date format",DateFormatStyle.entries,d.format){update(s.copy(date=d.copy(format=it)))}
                Choices("Date typeface",ClockFont.entries,d.font){update(s.copy(date=d.copy(font=it)))}
                StudioSlider("Date weight",d.weight.toFloat(),100f..900f,1,""){update(s.copy(date=d.copy(weight=it.roundToInt())))}
                StudioSlider("Date size",d.size,.025f.. .09f,1000,"‰"){update(s.copy(date=d.copy(size=it)))}
                HexControl("Date color",d.color){update(s.copy(date=d.copy(color=it)))}
                StudioSlider("Date opacity",d.opacity,0f..1f,100,"%"){update(s.copy(date=d.copy(opacity=it)))}
                StudioSlider("Date X",d.x,0f..1f,100,"%"){update(s.copy(date=d.copy(x=it)))}
                StudioSlider("Date Y",d.y,0f..1f,100,"%"){update(s.copy(date=d.copy(y=it)))}
                Choices("Date alignment",TextAlignment.entries,d.alignment){update(s.copy(date=d.copy(alignment=it)))}
                ToggleRow("Date behind subject",d.behind){update(s.copy(date=d.copy(behind=it)))}
            }
            6 -> Presets(editor,vm)
        }
    }
    Text(editor.saveStatus,style=MaterialTheme.typography.bodySmall)
    }
    }
    }
    }
}

@Composable
private fun <T:Enum<T>> Choices(title:String,options:List<T>,current:T,choose:(T)->Unit) {
    Text(title,style=MaterialTheme.typography.titleSmall)
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected=current==option,onClick={choose(option)},label={Text(option.label())},modifier=Modifier.heightIn(min=48.dp))
        }
    }
}
@Composable
private fun ToggleRow(label:String,value:Boolean,change:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(label,Modifier.weight(1f));Switch(value,change)
    }
}
@Composable
private fun StudioSlider(label:String,value:Float,range:ClosedFloatingPointRange<Float>,factor:Int,suffix:String,change:(Float)->Unit) {
    Text("$label · ${(value*factor).roundToInt()}$suffix")
    Slider(value=value,onValueChange=change,valueRange=range,modifier=Modifier.fillMaxWidth().semantics{contentDescription=label})
}
@Composable
private fun HexControl(label:String,value:Int,change:(Int)->Unit) {
    var raw by remember(value){mutableStateOf(hex(value))}
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(20.dp).background(Color(value),CircleShape))
        OutlinedTextField(value=raw,onValueChange={raw=it},label={Text(label)},singleLine=true,
            isError=parseHex(raw)==null,modifier=Modifier.weight(1f))
        TextButton(enabled=parseHex(raw)!=null,onClick={parseHex(raw)?.let(change)}){Text("Set")}
    }
}
@Composable
private fun Presets(editor:EditorSession,vm:StudioViewModel) {
    var name by remember { mutableStateOf("") }
    var renameId by remember { mutableStateOf<String?>(null) }
    val scope=rememberCoroutineScope()
    var saving by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf<String?>(null)}
    fun persist(rows:List<ClockPreset>){
        if(saving || !editor.presetsAvailable)return
        saving=true;error=null
        scope.launch{
            try{vm.savePresets(rows);editor.presets=rows;name="";renameId=null}
            catch(e:CancellationException){throw e}
            catch(_:Exception){error="Preset save failed. Existing presets retained."}
            finally{saving=false}
        }
    }
    Text("Reusable presets",style=MaterialTheme.typography.titleMedium)
    if(!editor.presetsAvailable){
        Text("Preset storage could not be read. Existing data is protected; reopen the editor to retry.")
        return
    }
    error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    if(saving)LinearProgressIndicator(Modifier.fillMaxWidth())
    OutlinedTextField(name,{name=it},label={Text(if(renameId==null)"Preset name" else "Rename preset")},singleLine=true)
    Button(enabled=!saving && name.trim().length in 1..60 && name.none{it.isISOControl()} && (renameId!=null || editor.presets.size<100),onClick={
        val id=renameId
        val rows=if(id==null) editor.presets+ClockPreset(UUID.randomUUID().toString(),name.trim(),editor.clock)
        else editor.presets.map { if(it.id==id)it.copy(name=name.trim()) else it }
        persist(rows)
    }){Text(if(renameId==null)"Save current style" else "Rename")}
    editor.presets.forEach { preset ->
        Text(preset.name,style=MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            TextButton(onClick={editor.updateClock(preset.style)}){Text("Use")}
            TextButton(onClick={renameId=preset.id;name=preset.name}){Text("Rename")}
            TextButton(enabled=!saving,onClick={persist(editor.presets.filterNot{it.id==preset.id})}){Text("Delete")}
        }
    }
    OutlinedButton(onClick={editor.updateClock(ClockStyle())}){Text("Reset clock and date")}
}
