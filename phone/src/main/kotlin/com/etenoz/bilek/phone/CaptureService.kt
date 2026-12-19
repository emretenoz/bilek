package com.etenoz.bilek.phone

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import android.view.WindowManager
import androidx.compose.runtime.*
import com.etenoz.bilek.protocol.*
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

class CaptureService:Service() {
    companion object {
        var running by mutableStateOf(false)
        var status by mutableStateOf("Paylaşım kapalı")

    }
    private var host:PhoneHost?=null
    private val main = Handler(Looper.getMainLooper())
    private val worker = HandlerThread("Bilek JPEG")
    private var projection:MediaProjection? = null
    private var display:VirtualDisplay? = null
    @Volatile private var reader:ImageReader? = null
    private var geometry:Hello? = null
    private var epoch = 0
    private var session:Viewer? = null

    interface Viewer {
        val edge:Int
        val quality:Int
        fun offer(p:Packet)
        fun ready():Boolean
        fun waitMillis():Long
    }

    private val screen = object:BroadcastReceiver() {
        override fun onReceive(context:Context,intent:Intent) { revoke() }
    }
    override fun onCreate() {
        super.onCreate()
        worker.start()
        registerReceiver(screen,IntentFilter(Intent.ACTION_SCREEN_OFF))
    }
    override fun onBind(intent:Intent?) = null

    @Suppress("DEPRECATION")
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if (intent?.action=="stop") {
            revoke()
            return START_NOT_STICKY
        }
        if (projection!=null) return START_NOT_STICKY
        val grant = intent?.getParcelableExtra<Intent>("grant") ?: run { stopSelf(); return START_NOT_STICKY }
        val notifications = getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(NotificationChannel("screen","Ekran paylaşımı",NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this,1,Intent(this,CaptureService::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)
        val note = Notification.Builder(this,"screen").setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Bilek • Ekran paylaşımı açık").setOngoing(true)
            .addAction(Notification.Action.Builder(null,"Durdur",stop).build()).build()
        try {
            startForeground(12,note,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            projection = requireNotNull(getSystemService(MediaProjectionManager::class.java)
                .getMediaProjection(Activity.RESULT_OK,grant))
            projection!!.registerCallback(object:MediaProjection.Callback() {
                override fun onStop() { revoke() }
                override fun onCapturedContentResize(width:Int,height:Int) {
                    if (width<=0 || height<=0) return
                    val bounds = bounds()
                    if (width!=bounds.width() || height!=bounds.height()) {
                        revoke()
                    } else if (geometry?.width!=width || geometry?.height!=height) {
                        session?.let { attach(it) }
                    }
                }
            },main)
            running=true
            host=PhoneHost(this).also { it.start() }
            status="Paylaşım hazır • Saat bekleniyor"
        } catch (_:Exception) { revoke() }
        return START_NOT_STICKY
    }

    private val displayContext by lazy {
        val screen=requireNotNull(getSystemService(DisplayManager::class.java).getDisplay(android.view.Display.DEFAULT_DISPLAY))
        createDisplayContext(screen).createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION,null)
    }
    private fun bounds() = displayContext.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
    private fun unlocked() = !getSystemService(KeyguardManager::class.java).isKeyguardLocked &&
        getSystemService(PowerManager::class.java).isInteractive

    override fun onConfigurationChanged(newConfig:Configuration) {
        super.onConfigurationChanged(newConfig)
        session?.let { attach(it) }
    }

    fun attach(viewer:Viewer) {
        if (revoked || projection==null || !unlocked()) { revoke(); return }
        pause()
        session=viewer
        val b = bounds()
        val h = Hello(++epoch,b.width(),b.height(),ControlService.connected!=null)
        geometry=h
        val scale=viewer.edge.toFloat()/maxOf(h.width,h.height)
        val width=(scale*h.width).roundToInt().coerceAtLeast(1)
        val height=(scale*h.height).roundToInt().coerceAtLeast(1)
        val dpi=(resources.displayMetrics.densityDpi*scale).roundToInt().coerceAtLeast(1)
        try {
            val source=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,3)
            reader=source
            viewer.offer(h)
            val encoder=Handler(worker.looper)
            val bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
            val output=ByteArrayOutputStream(65536)
            var padded:Bitmap?=null
            val canvas=android.graphics.Canvas(bitmap)
            val area=android.graphics.Rect(0,0,width,height)
            val copy=android.graphics.Paint().apply { isFilterBitmap=false }
            var scheduled=false
            fun consume(r:ImageReader) {
                if (reader!==r || scheduled) return
                if (!viewer.ready()) {
                    scheduled=true
                    encoder.postDelayed({ scheduled=false; consume(r) },viewer.waitMillis())
                    return
                }
                try {
                    r.acquireLatestImage()?.use { image ->
                        if (reader!==r || !viewer.ready()) return@use
                        val plane=image.planes[0]
                        val stride=plane.rowStride/plane.pixelStride
                        if (stride==width) bitmap.copyPixelsFromBuffer(plane.buffer)
                        else {
                            val temp=padded?.takeIf { it.width==stride }
                                ?: Bitmap.createBitmap(stride,height,Bitmap.Config.ARGB_8888).also { padded=it }
                            temp.copyPixelsFromBuffer(plane.buffer)
                            canvas.drawBitmap(temp,area,area,copy)
                        }
                        output.reset()
                        check(bitmap.compress(Bitmap.CompressFormat.JPEG,viewer.quality,output))
                        if (reader===r) viewer.offer(Frame(h.epoch,++sequence,width,height,output.toByteArray()))
                    }
                } catch (_:Exception) { main.post { if (reader===r) revoke() } }
            }
            source.setOnImageAvailableListener({ consume(it) },encoder)
            if (display==null) {
                display=requireNotNull(projection!!.createVirtualDisplay("Bilek",width,height,dpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,source.surface,null,main))
            } else {
                display!!.resize(width,height,dpi)
                display!!.surface=source.surface
            }
            status=if(h.control) "Canlı • Kontrol açık" else "Canlı • Yalnızca görüntü"
        } catch (_:Exception) { revoke() }
    }
    private var sequence=0

    fun command(viewer:Viewer,c:Command) {
        val h=geometry ?: return
        if (viewer!==session || !accepts(h,c,unlocked())) return
        val b=bounds()
        if (h.width==b.width() && h.height==b.height()) ControlService.connected?.applyCommand(c,h)
    }
    fun detach(viewer:Viewer) {
        if (viewer===session) pause()
    }
    private fun pause() {
        session=null
        geometry=null
        runCatching { display?.surface=null }
        val old=reader
        reader=null
        if (old!=null) Handler(worker.looper).post { old.close() }
        status="Paylaşım hazır • Saat bekleniyor"
    }
    private var revoked=false
    private fun revoke() {
        if (revoked) return
        revoked=true
        session?.offer(PermissionNeeded)
        pause()
        stopSelf()
    }
    override fun onDestroy() {
        revoked=true
        host?.close()
        pause()
        display?.release()
        projection?.stop()
        projection=null
        worker.quitSafely()
        unregisterReceiver(screen)
        running=false
        status="Paylaşım kapalı"
        super.onDestroy()
    }
}
