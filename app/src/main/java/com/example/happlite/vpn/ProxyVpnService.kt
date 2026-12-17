package com.example.happlite.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat

class ProxyVpnService : VpnService() {

    private var tunInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val configJson = intent.getStringExtra(EXTRA_CONFIG_JSON).orEmpty()
                startForeground(NOTIFICATION_ID, buildNotification("Подключено"))
                startTunnel(configJson)
            }
            ACTION_STOP -> {
                stopTunnel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startTunnel(configJson: String) {
        if (tunInterface != null) return

        val builder = Builder()
            .setSession("HappLite VPN")
            .setMtu(1400)
            .addAddress("172.19.0.1", 30)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("1.1.1.1")

        runCatching { builder.addDisallowedApplication(packageName) }

        tunInterface = builder.establish()
        val fd = tunInterface?.fd ?: return

        CoreBridge.start(fd = fd, configJson = configJson)
    }

    private fun stopTunnel() {
        CoreBridge.stop()
        tunInterface?.close()
        tunInterface = null
    }

    override fun onDestroy() {
        stopTunnel()
        super.onDestroy()
    }

    private fun buildNotification(statusText: String): Notification {
        val channelId = "proxy_vpn_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Состояние VPN",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("HappLite")
            .setContentText(statusText)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_START = "com.example.happlite.action.START"
        const val ACTION_STOP = "com.example.happlite.action.STOP"
        const val EXTRA_CONFIG_JSON = "extra_config_json"
        private const val NOTIFICATION_ID = 1001
    }
}
