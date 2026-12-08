package dev.cliffdetech.depthveil.core.model

import kotlin.math.abs

enum class ClockLayout { CLASSIC, STRETCHED, COMPACT, STACKED, WIDE, MINIMAL }
enum class ClockFont(val family:String,val asset:String?=null,val maxWeight:Int=900,val displayName:String=family) {
    SANS("sans-serif"), SERIF("serif"), ROUNDED("sans-serif-rounded"),
    CONDENSED("sans-serif-condensed"), MONO("monospace"), LIGHT("sans-serif-light"),
    OUTFIT("sans-serif","fonts/outfit.ttf",900,"Outfit"),
    INTER("sans-serif","fonts/inter.ttf",900,"Inter"),
    JETBRAINS_MONO("monospace","fonts/jetbrains_mono.ttf",800,"JetBrains Mono")
}
enum class ClockFinish { SOLID, GRADIENT, GLASS, FROSTED }
enum class ClockFormat { SYSTEM, HOURS_12, HOURS_24 }
enum class Numerals { LOCAL, LATIN }
enum class DateFormatStyle { FULL, SHORT, NUMERIC, WEEKDAY }
enum class TextAlignment { START, CENTER, END }
enum class DatePlacement { INDEPENDENT, ABOVE_CLOCK, BELOW_CLOCK, COMPACT_ROW }

data class DateStyle(
    val visible:Boolean=true, val format:DateFormatStyle=DateFormatStyle.FULL,
    val font:ClockFont=ClockFont.SANS, val weight:Int=500, val size:Float=.045f,
    val color:Int=0xfff5f3ff.toInt(), val opacity:Float=1f,
    val x:Float=.5f, val y:Float=.13f,
    val alignment:TextAlignment=TextAlignment.CENTER, val behind:Boolean=true,
    val placement:DatePlacement=DatePlacement.INDEPENDENT
) {
    init {
        require(weight in 100..900 && size in .025f.. .09f)
        require(opacity in 0f..1f && x in 0f..1f && y in 0f..1f)
    }
}
data class ClockStyle(
    val layout:ClockLayout=ClockLayout.STRETCHED, val font:ClockFont=ClockFont.CONDENSED,
    val weight:Int=700, val size:Float=.25f, val scaleX:Float=.9f, val scaleY:Float=1.9f,
    val tracking:Float=0f, val lineSpacing:Float=.12f, val x:Float=.5f, val y:Float=.30f,
    val proportional:Boolean=false, val guides:Boolean=true, val snap:Boolean=true, val fit:Boolean=true,
    val visible:Boolean=true, val behind:Boolean=true, val depth:Boolean=true,
    val format:ClockFormat=ClockFormat.SYSTEM, val numerals:Numerals=Numerals.LOCAL,
    val amPm:Boolean=false, val leadingZero:Boolean=false,
    val finish:ClockFinish=ClockFinish.GLASS, val color:Int=0xfff5f3ff.toInt(),
    val gradientEnd:Int=0xff8b5cf6.toInt(), val angle:Float=45f,
    val opacity:Float=.85f, val frost:Float=.30f, val highlight:Float=.35f,
    val outline:Float=0f, val outlineColor:Int=0xff171321.toInt(),
    val shadow:Float=.15f, val shadowColor:Int=0xff000000.toInt(), val shadowOffset:Float=.008f,
    val date:DateStyle=DateStyle()
) {
    init {
        require(weight in 100..900 && size in .08f.. .38f)
        require(scaleX in .4f..1.15f && scaleY in .6f..4f)
        require(tracking in -.08f.. .2f && lineSpacing in 0f.. .5f)
        require(x in 0f..1f && y in 0f..1f && angle in 0f..360f)
        require(listOf(opacity,frost,highlight,shadow).all { it in 0f..1f })
        require(outline in 0f.. .025f && shadowOffset in 0f.. .04f)
    }
    fun withLayout(value:ClockLayout):ClockStyle=when(value) {
        ClockLayout.CLASSIC->copy(layout=value,size=.25f,scaleX=1f,scaleY=1f)
        ClockLayout.STRETCHED->copy(layout=value,size=.25f,scaleX=.9f,scaleY=1.9f)
        ClockLayout.COMPACT->copy(layout=value,size=.14f,scaleX=1f,scaleY=1f)
        ClockLayout.STACKED->copy(layout=value,size=.27f,scaleX=1f,scaleY=1.1f)
        ClockLayout.WIDE->copy(layout=value,size=.29f,scaleX=1.15f,scaleY=.85f)
        ClockLayout.MINIMAL->copy(layout=value,size=.16f,scaleX=1f,scaleY=.9f)
    }
    fun width(value:Float):ClockStyle {
        val v=value.coerceIn(.4f,1.15f)
        return copy(scaleX=v,scaleY=if(proportional)(scaleY*v/scaleX).coerceIn(.6f,4f) else scaleY)
    }
    fun height(value:Float):ClockStyle {
        val v=value.coerceIn(.6f,4f)
        return copy(scaleY=v,scaleX=if(proportional)(scaleX*v/scaleY).coerceIn(.4f,1.15f) else scaleX)
    }
    fun moved(nx:Float,ny:Float):ClockStyle {
        fun axis(v:Float):Float {
            val p=v.coerceIn(0f,1f)
            return if(snap) listOf(.1f,.5f,.9f).firstOrNull{abs(it-p)<.025f} ?: p else p
        }
        return copy(x=axis(nx),y=axis(ny))
    }
}
data class ClockPreset(val id:String,val name:String,val style:ClockStyle)
fun parseHex(value:String):Int? {
    val clean=value.trim().removePrefix("#")
    if(clean.length!=6 || clean.any{it !in "0123456789abcdefABCDEF"}) return null
    return (0xff000000L or clean.toLong(16)).toInt()
}
