package com.example.happlite.core

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object SubscriptionFetcher {

    suspend fun loadNodes(input: String): Result<List<ProxyNode>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = input.trim()
            require(trimmed.isNotBlank()) { "Вставьте ссылку на подписку или ключ" }

            val rawText = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                downloadSubscription(trimmed)
            } else {
                trimmed
            }

            val decoded = decodeIfBase64(rawText)
            val lines = decoded.lines().map { it.trim() }.filter { it.isNotBlank() }
            val nodes = lines.mapNotNull { SingBoxConfigGenerator.parseLink(it) }
            require(nodes.isNotEmpty()) { "Не удалось найти рабочие ключи (vless/vmess/trojan/ss)" }
            nodes
        }
    }

    private fun downloadSubscription(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "HappLite/1.1")
        }
        return conn.inputStream.bufferedReader().use { it.readText() }.also { conn.disconnect() }
    }

    private fun decodeIfBase64(raw: String): String {
        val clean = raw.trim()
        if (clean.contains("vless://") || clean.contains("vmess://") ||
            clean.contains("trojan://") || clean.contains("ss://")
        ) {
            return clean
        }
        return runCatching {
            val bytes = Base64.decode(clean.replace("\\s".toRegex(), ""), Base64.DEFAULT)
            String(bytes)
        }.getOrDefault(clean)
    }
}
