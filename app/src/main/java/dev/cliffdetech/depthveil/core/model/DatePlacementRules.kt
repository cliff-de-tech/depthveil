package dev.cliffdetech.depthveil.core.model

data class ResolvedDatePlacement(val style:ClockStyle,val clockWidthLimit:Float=.92f,val dateWidthLimit:Float=.92f)

/** Derive display coordinates without replacing manually stored clock or date settings. */
fun resolveDatePlacement(style:ClockStyle,aspect:Float):ResolvedDatePlacement{
    require(aspect.isFinite()&&aspect>0)
    val d=style.date
    if(!d.visible || !style.visible || d.placement==DatePlacement.INDEPENDENT)return ResolvedDatePlacement(style)
    if(d.placement==DatePlacement.COMPACT_ROW && style.layout==ClockLayout.COMPACT){
        val center=style.x.coerceIn(.40f,.60f)
        val time=style.copy(x=center-.19f,fit=true)
        return ResolvedDatePlacement(time.copy(date=d.copy(x=center+.19f,y=style.y,alignment=TextAlignment.CENTER)),.34f,.34f)
    }
    val region=clockRegion(style,aspect)
    val gap=.025f+d.size*aspect*.5f
    val y=if(d.placement==DatePlacement.BELOW_CLOCK)region.bottom+gap else region.top-gap
    return ResolvedDatePlacement(style.copy(date=d.copy(x=(region.left+region.right)/2,
        y=y.coerceIn(.06f,.94f),alignment=TextAlignment.CENTER)))
}
