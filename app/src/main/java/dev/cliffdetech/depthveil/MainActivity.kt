package dev.cliffdetech.depthveil

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.graphics.Canvas as AndroidCanvas
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.cliffdetech.depthveil.core.designsystem.DepthveilTheme
import dev.cliffdetech.depthveil.core.model.nextMinuteDelay
import dev.cliffdetech.depthveil.core.render.DepthRenderer
import dev.cliffdetech.depthveil.core.render.sceneTime
import dev.cliffdetech.depthveil.wallpaper.DepthWallpaperService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var theme by rememberSaveable { mutableStateOf("System") }
            DepthveilTheme(dark = when (theme) {
                "Midnight" -> true
                "Frost" -> false
                else -> systemDark
            }) {
                FoundationScreen(theme) { theme = it }
            }
        }
    }
}

@Composable
private fun FoundationScreen(theme: String, selectTheme: (String) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val labels = listOf("Home", "Create", "Settings")
    val icons = listOf(Icons.Default.Home, Icons.Default.Add, Icons.Default.Settings)
    Scaffold(
        bottomBar = {
            NavigationBar {
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(selected = selected == index, onClick = { selected = index },
                        icon = { Icon(icons[index], contentDescription = null) }, label = { Text(label) })
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when (selected) {
                0 -> {
                    Text("Depthveil", style = MaterialTheme.typography.headlineLarge)
                    Text("Your wallpaper. Beyond flat.")
                    Text("INTERNAL ENGINEERING BUILD", color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge)
                    Text("This sample validates Android wallpaper rendering and native clock compatibility. It is not the feature-complete alpha.")
                    SamplePreview()
                    Button(onClick = { selected = 1 }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xff6d28d9), contentColor = Color.White)) {
                        Text("Open compatibility experiment")
                    }
                }
                1 -> {
                    Text("Compatibility experiment", style = MaterialTheme.typography.headlineSmall)
                    Text("Built-in sample • real clock • three rendering layers")
                    SamplePreview()
                    Text("Android controls the system clock and available wallpaper destinations. The system clock may overlap the sample.")
                    Button(onClick = {
                        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                            ComponentName(context, DepthWallpaperService::class.java))
                        message = try {
                            context.startActivity(intent)
                            "System picker opened. Confirm the result on your device."
                        } catch (_: android.content.ActivityNotFoundException) {
                            "This device has no compatible live wallpaper picker."
                        } catch (_: SecurityException) {
                            "Android prevented opening the wallpaper picker."
                        }
                    }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xff6d28d9), contentColor = Color.White)) {
                        Text("Open Android wallpaper picker")
                    }
                    message?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                2 -> {
                    Text("Settings", style = MaterialTheme.typography.headlineLarge)
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("System", "Midnight", "Frost").forEach { option ->
                            FilterChip(selected = theme == option, onClick = { selectTheme(option) }, label = { Text(option) })
                        }
                    }
                    Text("Privacy", style = MaterialTheme.typography.titleMedium)
                    Text("This internal build uses a bundled vector scene, requests no network or photo permissions, and has no account or tracking.")
                    Text("Build: 0.0.1-internal • Not an alpha release",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SamplePreview() {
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
