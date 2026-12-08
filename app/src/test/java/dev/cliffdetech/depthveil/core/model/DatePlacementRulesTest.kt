package dev.cliffdetech.depthveil.core.model

import org.junit.Assert.*
import org.junit.Test

class DatePlacementRulesTest{
    @Test fun independentUnchanged(){
        val style=ClockStyle()
        assertEquals(style,resolveDatePlacement(style,.46f).style)
    }
    @Test fun linkedDatePreservesTypographyAndOriginal(){
        val d=DateStyle(font=ClockFont.OUTFIT,placement=DatePlacement.BELOW_CLOCK)
        val s=ClockStyle(date=d)
        val result=resolveDatePlacement(s,.46f).style
        assertTrue(result.date.y>s.y);assertEquals(d.font,result.date.font);assertEquals(d,s.date)
    }
    @Test fun compactRowSeparatesCenters(){
        val s=ClockStyle().withLayout(ClockLayout.COMPACT).copy(date=DateStyle(placement=DatePlacement.COMPACT_ROW))
        val r=resolveDatePlacement(s,.46f)
        assertTrue(r.style.date.x>r.style.x);assertEquals(r.style.y,r.style.date.y,.001f)
        assertEquals(.34f,r.clockWidthLimit,.001f);assertEquals(.34f,r.dateWidthLimit,.001f)
    }
    @Test fun bundledFontWeights(){
        assertEquals(900,ClockFont.OUTFIT.maxWeight);assertEquals(900,ClockFont.INTER.maxWeight)
        assertEquals(800,ClockFont.JETBRAINS_MONO.maxWeight)
    }
}
