package com.example.happlite

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.happlite.ui.MainScreen
import com.example.happlite.vpn.ProxyVpnService

class MainActivity : ComponentActivity() {

    private var pendingConfigJson: String? = null
    private var isConnected by mutableStateOf(false)

    private val prepareLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            pendingConfigJson?.let { startProxyVpn(it) }
        }
        pendingConfigJson = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MainScreen(
                isConnected = isConnected,
                onConnectClick = { configJson ->
                    val intent = VpnService.prepare(this)
                    if (intent != null) {
                        pendingConfigJson = configJson
                        prepareLauncher.launch(intent)
                    } else {
                        startProxyVpn(configJson)
                    }
                },
                onDisconnectClick = {
                    val stopIntent = Intent(this, ProxyVpnService::class.java).apply {
                        action = ProxyVpnService.ACTION_STOP
                    }
                    startService(stopIntent)
                    isConnected = false
                }
            )
        }
    }

    private fun startProxyVpn(configJson: String) {
        val serviceIntent = Intent(this, ProxyVpnService::class.java).apply {
            action = ProxyVpnService.ACTION_START
            putExtra(ProxyVpnService.EXTRA_CONFIG_JSON, configJson)
        }
        ContextCompat.startForegroundService(this, serviceIntent)
        isConnected = true
    }
}
