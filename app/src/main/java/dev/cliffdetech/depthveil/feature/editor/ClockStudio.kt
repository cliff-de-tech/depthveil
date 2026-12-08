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
import kotlin.math.roundToInt

private val tabs=listOf("Layout","Type","Material","Color","Position","Date","Presets")
private fun Enum<*>.label()=if(this is ClockFont && asset!=null)displayName else name.lowercase().replace('_',' ').replaceFirstChar { it.uppercase() }
private fun hex(c:Int)="#%06X".format(c and 0xffffff)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClockStudio(editor:EditorSession,vm:StudioViewModel,onBackToMask:()->Unit,saveNow:()->Unit) {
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
        },onZoom=if(!preview && tab==0) { factor ->
            val c=editor.clock
            if(factor.isFinite())editor.updateClock(c.copy(size=(c.size*factor).coerceIn(.08f,.38f)))
        }else null)
    if(preview) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ToggleRow("Simulate OEM clock",oem){oem=it}
            Text("Illustrative native clock placement. Android controls the real lock screen and wallpaper destinations.")
            Text("Apply uses a higher-resolution local image; foreground detail is limited by the working mask.",style=MaterialTheme.typography.bodySmall)
            WallpaperApply(editor,vm)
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
                Text("Pinch preview to resize. Use sliders for precise independent dimensions.",style=MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick={update(s.withLayout(s.layout))}){Text("Reset layout size")}
                ToggleRow("Show clock",s.visible){update(s.copy(visible=it))}
                ToggleRow("Lock proportions",s.proportional){update(s.copy(proportional=it))}
                StudioSlider("Size",s.size,.08f.. .38f,100,"%"){update(s.copy(size=it))}
                StudioSlider("Vertical stretch",s.scaleY,.6f..4f,100,"%"){update(s.height(it))}
                StudioSlider("Horizontal stretch",s.scaleX,.4f..1.15f,100,"%"){update(s.width(it))}
            }
            1 -> {
                Choices("Typeface",ClockFont.entries,s.font){update(s.copy(font=it,weight=s.weight.coerceAtMost(it.maxWeight)))}
                Text(if(s.font.asset!=null)"Bundled variable font · 100–${s.font.maxWeight} weight" else "Android system family · available glyphs and weights depend on the device.",style=MaterialTheme.typography.bodySmall)
                StudioSlider("Weight",s.weight.coerceAtMost(s.font.maxWeight).toFloat(),100f..s.font.maxWeight.toFloat(),1,""){update(s.copy(weight=it.roundToInt()))}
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
                val ink=remember(editor.source,editor.crop,s.x,s.y,s.size,s.scaleX,s.scaleY,s.layout){
                    val image=editor.source
                    val aspect=9f/19.5f
                    val region=clockRegion(s,aspect)
                    val window=cropWindow(image.width,image.height,aspect,editor.crop)
                    val samples=buildList{
                        for(i in 0..4)for(j in 0..4){
                            val x=region.left+(region.right-region.left)*(j+.5f)/5
                            val y=region.top+(region.bottom-region.top)*(i+.5f)/5
                            add(image.getPixel((window.left+x*window.width).toInt().coerceIn(0,image.width-1),
                                (window.top+y*window.height).toInt().coerceIn(0,image.height-1)))
                        }
                    }
                    recommendedInk(samples)
                }
                OutlinedButton(onClick={update(s.copy(color=ink))}){Text("Use suggested contrast color")}
                Text("Suggestion samples the clock area; check transparency and depth visually.",style=MaterialTheme.typography.bodySmall)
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
                if(s.visible && s.depth && s.behind){
                    val estimate=remember(editor.mask,editor.crop,s){
                        estimateOcclusion(editor.mask,editor.source.width,editor.source.height,editor.crop,9f/19.5f,clockRegion(s,9f/19.5f))
                    }
                    Text("Estimated covered clock region · ${(estimate*100).roundToInt()}%")
                    if(estimate>.35f)Text("Foreground may hide too much of your clock.",color=MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick={
                        val next=suggestPlacement(editor.mask,editor.source.width,editor.source.height,editor.crop,9f/19.5f,s)
                        update(s.copy(x=next.x,y=next.y))
                    }){Text("Suggest clearer position")}
                    Text("Placement is optional and undoable; it does not detect actual system notifications.",style=MaterialTheme.typography.bodySmall)
                }
            }
            5 -> {
                val d=s.date
                ToggleRow("Show date",d.visible){update(s.copy(date=d.copy(visible=it)))}
                Choices("Date format",DateFormatStyle.entries,d.format){update(s.copy(date=d.copy(format=it)))}
                Choices("Date typeface",ClockFont.entries,d.font){update(s.copy(date=d.copy(font=it,weight=d.weight.coerceAtMost(it.maxWeight))))}
                StudioSlider("Date weight",d.weight.coerceAtMost(d.font.maxWeight).toFloat(),100f..d.font.maxWeight.toFloat(),1,""){update(s.copy(date=d.copy(weight=it.roundToInt())))}
                StudioSlider("Date size",d.size,.025f.. .09f,1000,"‰"){update(s.copy(date=d.copy(size=it)))}
                HexControl("Date color",d.color){update(s.copy(date=d.copy(color=it)))}
                StudioSlider("Date opacity",d.opacity,0f..1f,100,"%"){update(s.copy(date=d.copy(opacity=it)))}
                Choices("Date placement",DatePlacement.entries,d.placement){placement->
                    val next=if(placement==DatePlacement.COMPACT_ROW && s.layout!=ClockLayout.COMPACT)s.withLayout(ClockLayout.COMPACT)else s
                    update(next.copy(date=d.copy(placement=placement)))
                }
                if(d.placement==DatePlacement.INDEPENDENT || !s.visible){
                    StudioSlider("Date X",d.x,0f..1f,100,"%"){update(s.copy(date=d.copy(x=it)))}
                    StudioSlider("Date Y",d.y,0f..1f,100,"%"){update(s.copy(date=d.copy(y=it)))}
                    Choices("Date alignment",TextAlignment.entries,d.alignment){update(s.copy(date=d.copy(alignment=it)))}
                }else Text(if(d.placement==DatePlacement.COMPACT_ROW && s.layout!=ClockLayout.COMPACT)
                    "Compact row is used in Compact layout; other layouts place the date above the clock."
                    else "Date follows the clock position; independent font, color and depth remain editable.",style=MaterialTheme.typography.bodySmall)
                ToggleRow("Date behind subject",d.behind){update(s.copy(date=d.copy(behind=it)))}
            }
            6 -> Presets(editor,vm)
        }
    }
    Row(verticalAlignment=Alignment.CenterVertically){
        Text(editor.saveStatus,Modifier.weight(1f),style=MaterialTheme.typography.bodySmall)
        TextButton(onClick=saveNow){Text("Save now")}
    }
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
        Text(label,Modifier.weight(1f));Switch(value,change,modifier=Modifier.semantics{contentDescription=label})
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
    val saving=editor.presetSaving
    val error=editor.presetError
    fun persist(rows:List<ClockPreset>){
        if(saving || !editor.presetsAvailable)return
        editor.presetSaving=true;editor.presetError=null
        vm.enqueuePresets(rows){ok->
            if(ok){editor.presets=rows;name="";renameId=null}
            else editor.presetError="Preset save failed. Existing presets retained."
            editor.presetSaving=false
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
