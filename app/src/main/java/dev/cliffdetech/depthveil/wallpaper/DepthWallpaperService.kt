package dev.cliffdetech.depthveil.wallpaper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat
import dev.cliffdetech.depthveil.core.model.nextMinuteDelay
import dev.cliffdetech.depthveil.core.render.DepthRenderer
import dev.cliffdetech.depthveil.core.render.sceneTime

class DepthWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = SceneEngine()

    private inner class SceneEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val renderer = DepthRenderer()
        private var shown = false
        private var ready = false
        private var registered = false
        private val tick = Runnable { drawIfVisible() }
        private val timeEvents = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { drawIfVisible() }
        }
        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_LOCALE_CHANGED)
            }
            ContextCompat.registerReceiver(this@DepthWallpaperService, timeEvents, filter,
                ContextCompat.RECEIVER_NOT_EXPORTED)
            registered = true
        }
        override fun onVisibilityChanged(visible: Boolean) {
            shown = visible
            if (visible) drawIfVisible() else handler.removeCallbacks(tick)
        }
        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            ready = true
            drawIfVisible()
        }
        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            ready = true
            drawIfVisible()
        }
        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            ready = false
            handler.removeCallbacks(tick)
            super.onSurfaceDestroyed(holder)
        }
        override fun onDestroy() {
            shown = false
            ready = false
            handler.removeCallbacks(tick)
            if (registered) unregisterReceiver(timeEvents)
            registered = false
            super.onDestroy()
        }
        private fun drawIfVisible() {
            handler.removeCallbacks(tick)
            if (!shown || !ready || !surfaceHolder.surface.isValid) return
            val canvas = try { surfaceHolder.lockCanvas() } catch (_: IllegalStateException) { null }
            if (canvas != null) {
                try {
                    val time = sceneTime(this@DepthWallpaperService)
                    renderer.draw(canvas, canvas.width, canvas.height, time.time, time.date)
                } finally { surfaceHolder.unlockCanvasAndPost(canvas) }
            }
            if (shown && ready) handler.postDelayed(tick, nextMinuteDelay(System.currentTimeMillis()))
        }
    }
}
