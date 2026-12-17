package com.example.happlite.vpn

import android.util.Log

object CoreBridge {
    private var isRunning = false

    fun start(fd: Int, configJson: String) {
        if (isRunning) stop()
        try {
            // Положите libbox.aar в app/libs/ и подключите запуск ядра sing-box здесь
            isRunning = true
            Log.d("CoreBridge", "Core started with tun fd=$fd, configLength=${configJson.length}")
        } catch (e: Exception) {
            Log.e("CoreBridge", "Failed to start core", e)
            isRunning = false
        }
    }

    fun stop() {
        if (!isRunning) return
        try {
            isRunning = false
            Log.d("CoreBridge", "Core stopped")
        } catch (e: Exception) {
            Log.e("CoreBridge", "Failed to stop core", e)
        }
    }
}
