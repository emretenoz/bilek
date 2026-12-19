package com.etenoz.bilek.phone

import android.app.Activity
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
        setContent {
            MaterialTheme {
                Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
                    .padding(24.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Text("Bilek",style=MaterialTheme.typography.headlineLarge)
                    Text(CaptureService.status,style=MaterialTheme.typography.titleMedium)
                    Text("Saate tüm ekranınız aktarılır. Erişilebilirliği açarsanız eşlediğiniz saat dokunabilir, kaydırabilir ve geri gidebilir.")
                    OutlinedButton({ startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                        Text("Erişilebilirlik ayarları")
                    }
                    Text("Paylaşım sırasında telefonun kilidi açık kalmalı. Kilitlenirse yeniden izin verin.")
                    Button({ share() },enabled=!CaptureService.running) { Text("Tüm ekranı paylaş") }
                    OutlinedButton({ stopService(Intent(this@MainActivity,CaptureService::class.java)) }) {
                        Text("Paylaşımı durdur")
                    }
                }
            }
        }
    }
}
