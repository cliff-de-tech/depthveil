package dev.cliffdetech.depthveil.core.render

import android.content.Context
import android.text.format.DateFormat
import java.util.Date

data class SceneTime(val time: String, val date: String)

fun sceneTime(context: Context, now: Long = System.currentTimeMillis()): SceneTime {
    val instant = Date(now)
    return SceneTime(
        DateFormat.getTimeFormat(context).format(instant),
        DateFormat.getLongDateFormat(context).format(instant)
    )
}
