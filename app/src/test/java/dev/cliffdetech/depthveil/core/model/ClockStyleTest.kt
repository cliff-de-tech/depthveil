package dev.cliffdetech.depthveil.core.model

import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime
import java.util.Locale

class ClockStyleTest {
    @Test fun layoutsRetainColor(){
        val style=ClockStyle(color=0xff112233.toInt())
        for(layout in ClockLayout.entries){
            val result=style.withLayout(layout)
            assertEquals(layout,result.layout);assertEquals(style.color,result.color)
        }
    }
    @Test fun proportionalWidthAndIndependentDate(){
        val s=ClockStyle(proportional=true);val n=s.width(.6f)
        assertEquals(.6f,n.scaleX,.001f);assertEquals(s.scaleY*.6f/s.scaleX,n.scaleY,.001f);assertEquals(s.date,n.date)
    }
    @Test fun snapAndClamp(){
        val s=ClockStyle().moved(.49f,1.2f)
        assertEquals(.5f,s.x,.001f);assertEquals(1f,s.y,.001f)
    }
    @Test fun midnightNoonAndLeadingZero(){
        val midnight=ZonedDateTime.parse("2026-12-08T00:05:00Z")
        val s=ClockStyle(format=ClockFormat.HOURS_12,amPm=true)
        assertEquals("12:05",formatClock(midnight,Locale.US,true,s).time)
        assertEquals("AM",formatClock(midnight,Locale.US,true,s).marker)
        assertEquals("PM",formatClock(midnight.plusHours(12),Locale.US,true,s).marker)
        assertEquals("00:05",formatClock(midnight,Locale.US,false,s.copy(format=ClockFormat.HOURS_24,leadingZero=true)).time)
    }
    @Test fun timezoneChangesDate(){
        val now=ZonedDateTime.parse("2026-12-08T23:30:00Z")
        val local=now.withZoneSameInstant(java.time.ZoneId.of("Asia/Tokyo"))
        val s=ClockStyle(format=ClockFormat.HOURS_24)
        assertEquals("8:30",formatClock(local,Locale.US,true,s).time)
        assertNotEquals(formatClock(now,Locale.US,true,s).date,formatClock(local,Locale.US,true,s).date)
    }
    @Test fun colorValidation(){assertEquals(0xffc4b5fd.toInt(),parseHex("#C4B5FD"));assertNull(parseHex("abc"));assertNull(parseHex("GG0000"))}
}
