package dev.cliffdetech.depthveil.feature.settings

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.view.View
import android.graphics.Canvas as AndroidCanvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.cliffdetech.depthveil.core.designsystem.*
import dev.cliffdetech.depthveil.core.model.nextMinuteDelay
import dev.cliffdetech.depthveil.core.render.DepthRenderer
import dev.cliffdetech.depthveil.core.render.sceneTime
import dev.cliffdetech.depthveil.wallpaper.DepthWallpaperService

@Composable
fun CompatibilityScreen() {
    val context = LocalContext.current
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(StudioMargin),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Built-in sample · real clock · three layers", style = MaterialTheme.typography.titleMedium)
        SamplePreview()
        Text("This sample is separate from imported projects. Android manages available wallpaper destinations and the native clock. Opening the picker does not confirm application.")
        PrimaryAction("Open Android wallpaper picker", {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, DepthWallpaperService::class.java))
            message = try {
                context.startActivity(intent)
                "System picker opened. Verify the result on your device."
            } catch (_: android.content.ActivityNotFoundException) {
                "This device has no compatible live wallpaper picker."
            } catch (_: SecurityException) {
                "Android prevented opening the wallpaper picker."
            }
        })
        message?.let { Text(it) }
    }
}

@Composable
fun SamplePreview() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AndroidView(factory = { SampleView(it) }, modifier = Modifier.width(176.dp).height(352.dp)
            .clip(MaterialTheme.shapes.large))
    }
}
private class SampleView(context: android.content.Context) : View(context) {
    private val renderer = DepthRenderer()
    private val redraw = Runnable { invalidate() }
    override fun onDraw(canvas: AndroidCanvas) {
        super.onDraw(canvas)
        val time = sceneTime(context)
        renderer.draw(canvas, width, height, time.time, time.date)
        removeCallbacks(redraw)
        if (isShown && windowVisibility == VISIBLE) postDelayed(redraw, nextMinuteDelay(System.currentTimeMillis()))
    }
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        removeCallbacks(redraw)
        if (visibility == VISIBLE) invalidate()
    }
    override fun onDetachedFromWindow() {
        removeCallbacks(redraw)
        super.onDetachedFromWindow()
    }
}
