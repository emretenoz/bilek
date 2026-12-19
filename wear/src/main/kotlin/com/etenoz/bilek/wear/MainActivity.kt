package com.etenoz.bilek.wear

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.graphics.BitmapFactory
import android.os.*
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.material3.*
import com.etenoz.bilek.link.*
import com.etenoz.bilek.protocol.*
import java.util.concurrent.Executors

class MainActivity:ComponentActivity() {
    private val identity by lazy { Identity(this) }
    private val decoder=Executors.newSingleThreadExecutor()
    private var pairing:Pairing?=null
    private var link:WatchLink?=null
    private var session:Session?=null
    private var hello:Hello?=null
    private var picture by mutableStateOf<Picture?>(null)
    private var devices by mutableStateOf(emptyList<Pair<String,String>>())
    private var message by mutableStateOf("Telefonda eşleştirmeyi açın")
    private var question by mutableStateOf<Confirmation?>(null)
    private var paired by mutableStateOf(false)
    private var resumed=false
    private var ambient=false
    private val permission=registerForActivityResult(RequestPermission()) {
        if (it) choose() else message="Yakındaki cihazlara izin verin"
    }
    private fun choose() {
        if (Build.VERSION.SDK_INT>=31 && checkSelfPermission(BLUETOOTH_CONNECT)!=PERMISSION_GRANTED) {
            permission.launch(BLUETOOTH_CONNECT)
            return
        }
        devices=runCatching { pairedDevices(this) }.getOrDefault(emptyList())
        message=if (devices.isEmpty()) "Bluetooth eşleşmesini kontrol edin" else "Telefonu seçin"
    }
    private fun pair(address:String) {
        devices=emptyList()
        pairing?.close()
        pairing=Pairing(this) { text,q ->
            question=q
            message=text
            paired=identity.pin!=null
            if (paired) connect()
        }.also { it.call(address) }
    }
    private fun connect() {
        if (!paired || !resumed || ambient || link!=null) return
        link=WatchLink(this,::receive).also { it.start() }
    }
    private fun disconnect() {
        link?.close()
        link=null
        picture=null
        hello=null
        session=null
    }
    private fun receive(source:Session?,mode:String,p:Packet?) {
        session=source
        when(p) {
            is Hello -> {
                hello=p
                picture=null
                message=mode+" • Görüntü bekleniyor"
            }
            is Frame -> {
                val h=hello
                if (source==null || h==null || p.epoch!=h.epoch) { source?.close(); return }
                decoder.execute {
                    try {
                        val size=BitmapFactory.Options().apply { inJustDecodeBounds=true }
                        BitmapFactory.decodeByteArray(p.jpeg,0,p.jpeg.size,size)
                        require(size.outWidth==p.width && size.outHeight==p.height && size.outMimeType=="image/jpeg")
                        val bitmap=requireNotNull(BitmapFactory.decodeByteArray(p.jpeg,0,p.jpeg.size))
                        runOnUiThread {
                            if (session===source && hello===h) picture=Picture(source,h,p,bitmap,mode)
                            else source.send(Ack(p.id))
                        }
                    } catch (_:Exception) { source.close() }
                }
            }
            else -> {
                hello=null
                picture=null
                message=if(p===PermissionNeeded) "Telefonda izin verin" else mode
            }
        }
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        paired=identity.pin!=null
        lifecycle.addObserver(AmbientLifecycleObserver(this,object:AmbientLifecycleObserver.AmbientLifecycleCallback {
            override fun onEnterAmbient(ambientDetails:AmbientLifecycleObserver.AmbientDetails) {
                ambient=true
                disconnect()
            }
            override fun onExitAmbient() { ambient=false; connect() }
        }))
        setContent {
            MaterialTheme {
                val image=picture
                BackHandler(enabled=image!=null) {
                    if (image?.hello?.control==true) image.session.send(Back(image.hello.epoch)) else finish()
                }
                if (image!=null) {
                    AndroidView(factory={ ScreenView(it).apply { leave={ finish() } } },
                        modifier=Modifier.fillMaxSize(),update={ it.picture=image })
                } else {
                    Column(Modifier.fillMaxSize().background(Color.Black).verticalScroll(rememberScrollState())
                        .padding(horizontal=30.dp,vertical=32.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,
                        verticalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterVertically)) {
                        Text("Bilek",style=MaterialTheme.typography.titleMedium,color=Color(0xFF97E8CB))
                        Text(message,textAlign=TextAlign.Center)
                        val q=question
                        if (q!=null) {
                            Text(q.code,style=MaterialTheme.typography.titleMedium)
                            Action("Kod aynı") { q.decide(true); question=null; message="Onay bekleniyor" }
                            Action("Reddet") { q.decide(false); question=null }
                        } else if (!paired) {
                            devices.forEach { (name,address) -> Action(name) { pair(address) } }
                            Action("Telefon bul",::choose)
                        } else {
                            Action("Eşi unut") {
                                disconnect()
                                identity.forget()
                                paired=false
                                message="Telefonda da saati unutun"
                            }
                        }
                    }
                }
            }
        }
    }
    @Composable private fun Action(text:String,click:()->Unit) {
        Text(text,modifier=Modifier.clickable(onClick=click).padding(10.dp),color=Color(0xFF97E8CB),textAlign=TextAlign.Center)
    }
    override fun onResume() { super.onResume(); resumed=true; connect() }
    override fun onPause() { resumed=false; disconnect(); super.onPause() }
    override fun onDestroy() {
        pairing?.close()
        decoder.shutdownNow()
        super.onDestroy()
    }
}
