package dev.cliffdetech.depthveil.core.model

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.DecimalStyle
import java.util.Locale

data class ClockText(val hours:String,val minutes:String,val marker:String,val date:String) {
    val time get()="$hours:$minutes"
}
fun formatClock(now:ZonedDateTime,locale:Locale,system24:Boolean,style:ClockStyle):ClockText {
    val twentyFour=when(style.format){
        ClockFormat.SYSTEM->system24
        ClockFormat.HOURS_12->false
        ClockFormat.HOURS_24->true
    }
    val hour=if(twentyFour) now.hour else (now.hour%12).let{if(it==0)12 else it}
    val zero=if(style.numerals==Numerals.LATIN)'0' else DecimalStyle.of(locale).zeroDigit
    fun digits(s:String)=s.map{if(it in '0'..'9')(zero.code+it.code-'0'.code).toChar() else it}.joinToString("")
    val h=digits(if(style.leadingZero)hour.toString().padStart(2,'0') else hour.toString())
    val m=digits(now.minute.toString().padStart(2,'0'))
    val marker=if(!twentyFour && style.amPm)DateTimeFormatter.ofPattern("a",locale).format(now) else ""
    val fmt=when(style.date.format){
        DateFormatStyle.FULL->DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
        DateFormatStyle.SHORT->DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        DateFormatStyle.NUMERIC->DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
        DateFormatStyle.WEEKDAY->DateTimeFormatter.ofPattern("EEEE",locale)
    }.withLocale(locale).withDecimalStyle(if(style.numerals==Numerals.LATIN)DecimalStyle.STANDARD else DecimalStyle.of(locale))
    return ClockText(h,m,marker,fmt.format(now))
}
