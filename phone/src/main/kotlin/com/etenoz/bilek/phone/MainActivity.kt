package com.etenoz.bilek.phone

import android.app.Activity
import android.Manifest.permission.*
import android.content.pm.PackageManager.PERMISSION_GRANTED
import com.etenoz.bilek.link.*
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.media.projection.MediaProjectionConfig
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val identity by lazy { Identity(this) }
    private var pairing:Pairing?=null
    private var question by mutableStateOf<Confirmation?>(null)
    private var message by mutableStateOf("")
    private var paired by mutableStateOf(false)
    private val permissions=registerForActivityResult(RequestMultiplePermissions()) {
        if (Build.VERSION.SDK_INT<31 || checkSelfPermission(BLUETOOTH_CONNECT)==PERMISSION_GRANTED) {
            if (!paired) pair()
        } else message="Bluetooth için Yakındaki cihazlar izni gerekli"
    }
    private fun pair() {
        pairing?.close()
        question=null
        pairing=Pairing(this) { text,q ->
            message=text
            question=q
            paired=identity.pin!=null
        }.also { it.listen() }
    }
    override fun onDestroy() { pairing?.close(); super.onDestroy() }
    private val consent = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            startForegroundService(Intent(this,CaptureService::class.java).putExtra("grant",result.data))
        }
    }
    private fun share() {
        val manager = getSystemService(MediaProjectionManager::class.java)
        consent.launch(if (Build.VERSION.SDK_INT >= 34)
            manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        else manager.createScreenCaptureIntent())
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        paired=identity.pin!=null
        setContent {
            MaterialTheme {
                Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
                    .padding(24.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Text("Bilek",style=MaterialTheme.typography.headlineLarge)
                    Text(CaptureService.status,style=MaterialTheme.typography.titleMedium)
                    Text(if (paired) "Saat eşleşti" else "Önce saati Bluetooth ile eşleyin.")
                    if (message.isNotEmpty()) Text(message)
                    if (!paired) {
                        Button({
                            if (Build.VERSION.SDK_INT>=33) permissions.launch(arrayOf(BLUETOOTH_CONNECT,POST_NOTIFICATIONS))
                            else if (Build.VERSION.SDK_INT>=31) permissions.launch(arrayOf(BLUETOOTH_CONNECT))
                            else pair()
                        }) { Text("Saat eşleştir") }
                        question?.let { q ->
                            Text(q.code,style=MaterialTheme.typography.headlineMedium)
                            Row {
                                Button({ q.decide(true); question=null }) { Text("Kod aynı") }
                                TextButton({ q.decide(false); question=null }) { Text("Reddet") }
                            }
                        }
                    } else {
                        TextButton({
                            stopService(Intent(this@MainActivity,CaptureService::class.java))
                            pairing?.close()
                            identity.forget()
                            paired=false
                            message=""
                        }) { Text("Saati unut") }
                    }
                    Text("Saate tüm ekranınız aktarılır. Erişilebilirliği açarsanız eşlediğiniz saat dokunabilir, kaydırabilir ve geri gidebilir.")
                    OutlinedButton({ startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                        Text("Erişilebilirlik ayarları")
                    }
                    Text("Paylaşım sırasında telefonun kilidi açık kalmalı. Kilitlenirse yeniden izin verin.")
                    Button({ share() },enabled=paired && !CaptureService.running) { Text("Tüm ekranı paylaş") }
                    OutlinedButton({ stopService(Intent(this@MainActivity,CaptureService::class.java)) }) {
                        Text("Paylaşımı durdur")
                    }
                }
            }
        }
    }
}
