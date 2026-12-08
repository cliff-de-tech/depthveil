package dev.cliffdetech.depthveil.wallpaper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.text.format.DateFormat
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat
import dev.cliffdetech.depthveil.core.data.RenderSnapshot
import dev.cliffdetech.depthveil.core.data.WallpaperSnapshots
import dev.cliffdetech.depthveil.core.model.formatClock
import dev.cliffdetech.depthveil.core.model.nextMinuteDelay
import dev.cliffdetech.depthveil.core.render.ImportedPreviewRenderer
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect

/** Separate from the built-in physical compatibility experiment. */
class PersonalWallpaperService:WallpaperService(){
    override fun onCreateEngine():Engine=PersonalEngine()
    private inner class PersonalEngine:Engine(){
        private val store=WallpaperSnapshots.get(this@PersonalWallpaperService)
        private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
        private val handler=Handler(Looper.getMainLooper())
        private var renderer=ImportedPreviewRenderer(this@PersonalWallpaperService.assets)
        private var snapshot:RenderSnapshot?=null
        private var loading:Job?=null
        private var observation:Job?=null
        private var shown=false
        private var ready=false
        private var registered=false
        private val tick=Runnable{draw()}
        private val timeEvents=object:BroadcastReceiver(){
            override fun onReceive(context:Context?,intent:Intent?){draw()}
        }
        override fun onCreate(holder:SurfaceHolder){
            super.onCreate(holder)
            ContextCompat.registerReceiver(this@PersonalWallpaperService,timeEvents,IntentFilter().apply{
                addAction(Intent.ACTION_TIME_CHANGED);addAction(Intent.ACTION_TIMEZONE_CHANGED);addAction(Intent.ACTION_LOCALE_CHANGED)
            },ContextCompat.RECEIVER_NOT_EXPORTED)
            registered=true
            observation=scope.launch{store.changes.collect{if(shown && ready)reload()}}
        }
        override fun onVisibilityChanged(visible:Boolean){
            shown=visible
            if(visible && ready)reload()else release()
        }
        override fun onSurfaceCreated(holder:SurfaceHolder){super.onSurfaceCreated(holder);ready=true;if(shown)reload()}
        override fun onSurfaceChanged(holder:SurfaceHolder,format:Int,width:Int,height:Int){
            super.onSurfaceChanged(holder,format,width,height);ready=true;if(shown){if(snapshot==null)reload()else draw()}
        }
        override fun onSurfaceDestroyed(holder:SurfaceHolder){ready=false;release();super.onSurfaceDestroyed(holder)}
        private fun release(){
            handler.removeCallbacks(tick);loading?.cancel();loading=null
            snapshot=null;renderer=ImportedPreviewRenderer(this@PersonalWallpaperService.assets)
        }
        private fun reload(){
            loading?.cancel()
            loading=scope.launch{
                try{
                    val next=store.load(isPreview)
                    if(shown && ready){snapshot=next;renderer=ImportedPreviewRenderer(this@PersonalWallpaperService.assets);draw()}
                }catch(e:CancellationException){throw e}
                catch(_:Exception){snapshot=null;renderer=ImportedPreviewRenderer(this@PersonalWallpaperService.assets);draw()}
            }
        }
        private fun draw(){
            handler.removeCallbacks(tick)
            if(!shown || !ready || !surfaceHolder.surface.isValid)return
            val canvas=try{surfaceHolder.lockCanvas()}catch(_:IllegalStateException){null}
            if(canvas!=null){
                try{
                    val s=snapshot
                    if(s==null)canvas.drawColor(0xff171321.toInt())
                    else{
                        val time=formatClock(ZonedDateTime.now(),Locale.getDefault(),DateFormat.is24HourFormat(this@PersonalWallpaperService),s.style)
                        renderer.draw(canvas,canvas.width.toFloat(),canvas.height.toFloat(),s.source,s.foreground,s.crop,time,true,s.style)
                    }
                }catch(_:Exception){canvas.drawColor(Color.BLACK)}
                finally{surfaceHolder.unlockCanvasAndPost(canvas)}
            }
            if(shown && ready && snapshot?.style?.let{it.visible || it.date.visible}==true)
                handler.postDelayed(tick,nextMinuteDelay(System.currentTimeMillis()))
        }
        override fun onDestroy(){
            shown=false;ready=false;release();observation?.cancel();scope.cancel()
            if(registered)unregisterReceiver(timeEvents)
            registered=false;super.onDestroy()
        }
    }
}
