package dev.cliffdetech.depthveil.core.data

import dev.cliffdetech.depthveil.core.model.*
import org.json.JSONObject

/** Explicit schema; invalid or unknown configurations fail closed. */
object ClockStyleCodec {
    fun encode(s:ClockStyle):JSONObject=JSONObject().apply {
        put("version",1);put("layout",s.layout.name);put("font",s.font.name);put("weight",s.weight)
        put("size",s.size.toDouble());put("scaleX",s.scaleX.toDouble());put("scaleY",s.scaleY.toDouble())
        put("tracking",s.tracking.toDouble());put("lineSpacing",s.lineSpacing.toDouble())
        put("x",s.x.toDouble());put("y",s.y.toDouble());put("proportional",s.proportional)
        put("guides",s.guides);put("snap",s.snap);put("fit",s.fit);put("visible",s.visible)
        put("behind",s.behind);put("depth",s.depth);put("format",s.format.name)
        put("numerals",s.numerals.name);put("amPm",s.amPm);put("leadingZero",s.leadingZero)
        put("finish",s.finish.name);put("color",s.color);put("gradientEnd",s.gradientEnd)
        put("angle",s.angle.toDouble());put("opacity",s.opacity.toDouble());put("frost",s.frost.toDouble())
        put("highlight",s.highlight.toDouble());put("outline",s.outline.toDouble());put("outlineColor",s.outlineColor)
        put("shadow",s.shadow.toDouble());put("shadowColor",s.shadowColor);put("shadowOffset",s.shadowOffset.toDouble())
        val d=s.date
        put("date",JSONObject().apply{
            put("visible",d.visible);put("format",d.format.name);put("font",d.font.name);put("weight",d.weight)
            put("size",d.size.toDouble());put("color",d.color);put("opacity",d.opacity.toDouble())
            put("x",d.x.toDouble());put("y",d.y.toDouble());put("alignment",d.alignment.name);put("behind",d.behind);put("placement",d.placement.name)
        })
    }
    private fun JSONObject.f(key:String)=getDouble(key).toFloat().also{require(it.isFinite())}
    fun decode(j:JSONObject):ClockStyle {
        require(j.getInt("version")==1)
        val d=j.getJSONObject("date")
        return ClockStyle(layout=ClockLayout.valueOf(j.getString("layout")),font=ClockFont.valueOf(j.getString("font")),
            weight=j.getInt("weight"),size=j.f("size"),scaleX=j.f("scaleX"),scaleY=j.f("scaleY"),
            tracking=j.f("tracking"),lineSpacing=j.f("lineSpacing"),x=j.f("x"),y=j.f("y"),
            proportional=j.getBoolean("proportional"),guides=j.getBoolean("guides"),snap=j.getBoolean("snap"),
            fit=j.getBoolean("fit"),visible=j.getBoolean("visible"),behind=j.getBoolean("behind"),
            depth=j.getBoolean("depth"),format=ClockFormat.valueOf(j.getString("format")),
            numerals=Numerals.valueOf(j.getString("numerals")),amPm=j.getBoolean("amPm"),leadingZero=j.getBoolean("leadingZero"),
            finish=ClockFinish.valueOf(j.getString("finish")),color=j.getInt("color"),gradientEnd=j.getInt("gradientEnd"),
            angle=j.f("angle"),opacity=j.f("opacity"),frost=j.f("frost"),highlight=j.f("highlight"),
            outline=j.f("outline"),outlineColor=j.getInt("outlineColor"),shadow=j.f("shadow"),shadowColor=j.getInt("shadowColor"),
            shadowOffset=j.f("shadowOffset"),
            date=DateStyle(visible=d.getBoolean("visible"),format=DateFormatStyle.valueOf(d.getString("format")),
                font=ClockFont.valueOf(d.getString("font")),weight=d.getInt("weight"),size=d.f("size"),
                color=d.getInt("color"),opacity=d.f("opacity"),x=d.f("x"),y=d.f("y"),
                alignment=TextAlignment.valueOf(d.getString("alignment")),behind=d.getBoolean("behind"),
                placement=DatePlacement.valueOf(d.optString("placement",DatePlacement.INDEPENDENT.name))))
    }
}
