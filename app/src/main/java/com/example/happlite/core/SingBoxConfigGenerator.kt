package com.example.happlite.core

import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

data class ProxyNode(
    val name: String,
    val protocol: String,
    val rawLink: String,
    val outboundJson: JSONObject
)

object SingBoxConfigGenerator {

    fun parseLink(raw: String): ProxyNode? {
        val link = raw.trim()
        return when {
            link.startsWith("vless://") -> parseVless(link)
            link.startsWith("trojan://") -> parseTrojan(link)
            link.startsWith("vmess://") -> parseVmess(link)
            link.startsWith("ss://") -> parseShadowsocks(link)
            else -> null
        }
    }

    private fun parseVless(link: String): ProxyNode? {
        val uri = Uri.parse(link)
        val uuid = uri.userInfo ?: return null
        val host = uri.host ?: return null
        val port = if (uri.port > 0) uri.port else 443
        val name = Uri.decode(uri.fragment ?: "$host:$port")

        val security = uri.getQueryParameter("security") ?: "none"
        val sni = uri.getQueryParameter("sni") ?: host
        val fp = uri.getQueryParameter("fp") ?: "chrome"
        val pbk = uri.getQueryParameter("pbk")
        val sid = uri.getQueryParameter("sid")
        val flow = uri.getQueryParameter("flow")
        val type = uri.getQueryParameter("type") ?: "tcp"

        val outbound = JSONObject().apply {
            put("type", "vless")
            put("tag", "proxy")
            put("server", host)
            put("server_port", port)
            put("uuid", uuid)
            if (!flow.isNullOrBlank()) put("flow", flow)

            if (security == "tls" || security == "reality") {
                put("tls", JSONObject().apply {
                    put("enabled", true)
                    put("server_name", sni)
                    put("utls", JSONObject().apply {
                        put("enabled", true)
                        put("fingerprint", fp)
                    })
                    if (security == "reality" && !pbk.isNullOrBlank()) {
                        put("reality", JSONObject().apply {
                            put("enabled", true)
                            put("public_key", pbk)
                            if (!sid.isNullOrBlank()) put("short_id", sid)
                        })
                    }
                })
            }

            if (type == "ws") {
                put("transport", JSONObject().apply {
                    put("type", "ws")
                    put("path", uri.getQueryParameter("path") ?: "/")
                    uri.getQueryParameter("host")?.let { wsHost ->
                        put("headers", JSONObject().put("Host", wsHost))
                    }
                })
            } else if (type == "grpc") {
                put("transport", JSONObject().apply {
                    put("type", "grpc")
                    put("service_name", uri.getQueryParameter("serviceName") ?: "")
                })
            }
        }
        return ProxyNode(name, "VLESS", link, outbound)
    }

    private fun parseTrojan(link: String): ProxyNode? {
        val uri = Uri.parse(link)
        val password = uri.userInfo ?: return null
        val host = uri.host ?: return null
        val port = if (uri.port > 0) uri.port else 443
        val name = Uri.decode(uri.fragment ?: "$host:$port")
        val sni = uri.getQueryParameter("sni") ?: host

        val outbound = JSONObject().apply {
            put("type", "trojan")
            put("tag", "proxy")
            put("server", host)
            put("server_port", port)
            put("password", password)
            put("tls", JSONObject().apply {
                put("enabled", true)
                put("server_name", sni)
            })
        }
        return ProxyNode(name, "TROJAN", link, outbound)
    }

    private fun parseVmess(link: String): ProxyNode? {
        val encoded = link.removePrefix("vmess://")
        val decoded = runCatching {
            String(Base64.decode(encoded, Base64.DEFAULT))
        }.getOrNull() ?: return null
        val json = runCatching { JSONObject(decoded) }.getOrNull() ?: return null

        val host = json.optString("add")
        val port = json.optInt("port", 443)
        val uuid = json.optString("id")
        val name = json.optString("ps", "$host:$port")
        if (host.isBlank() || uuid.isBlank()) return null

        val outbound = JSONObject().apply {
            put("type", "vmess")
            put("tag", "proxy")
            put("server", host)
            put("server_port", port)
            put("uuid", uuid)
            put("security", json.optString("scy", "auto"))
            put("alter_id", json.optInt("aid", 0))
            if (json.optString("tls") == "tls") {
                put("tls", JSONObject().apply {
                    put("enabled", true)
                    put("server_name", json.optString("sni", host))
                })
            }
            if (json.optString("net") == "ws") {
                put("transport", JSONObject().apply {
                    put("type", "ws")
                    put("path", json.optString("path", "/"))
                    val wsHost = json.optString("host")
                    if (wsHost.isNotBlank()) {
                        put("headers", JSONObject().put("Host", wsHost))
                    }
                })
            }
        }
        return ProxyNode(name, "VMESS", link, outbound)
    }

    private fun parseShadowsocks(link: String): ProxyNode? {
        val uri = Uri.parse(link)
        val host = uri.host ?: return null
        val port = if (uri.port > 0) uri.port else 8388
        val name = Uri.decode(uri.fragment ?: "$host:$port")
        val userInfo = uri.userInfo ?: return null
        val decoded = runCatching {
            String(Base64.decode(userInfo, Base64.URL_SAFE or Base64.NO_PADDING))
        }.getOrDefault(userInfo)
        val parts = decoded.split(":", limit = 2)
        if (parts.size != 2) return null

        val outbound = JSONObject().apply {
            put("type", "shadowsocks")
            put("tag", "proxy")
            put("server", host)
            put("server_port", port)
            put("method", parts[0])
            put("password", parts[1])
        }
        return ProxyNode(name, "SS", link, outbound)
    }

    fun buildFullConfig(node: ProxyNode): String {
        val config = JSONObject().apply {
            put("log", JSONObject().put("level", "info"))
            put("dns", JSONObject().apply {
                put("servers", JSONArray().apply {
                    put(JSONObject().apply {
                        put("tag", "remote")
                        put("address", "https://1.1.1.1/dns-query")
                        put("detour", "proxy")
                    })
                })
            })
            put("inbounds", JSONArray().apply {
                put(JSONObject().apply {
                    put("type", "tun")
                    put("tag", "tun-in")
                    put("interface_name", "tun0")
                    put("inet4_address", "172.19.0.1/30")
                    put("mtu", 1400)
                    put("auto_route", true)
                    put("strict_route", true)
                    put("sniff", true)
                })
            })
            put("outbounds", JSONArray().apply {
                put(node.outboundJson)
                put(JSONObject().put("type", "direct").put("tag", "direct"))
                put(JSONObject().put("type", "dns").put("tag", "dns-out"))
            })
            put("route", JSONObject().apply {
                put("rules", JSONArray().apply {
                    put(JSONObject().put("protocol", "dns").put("outbound", "dns-out"))
                })
                put("final", "proxy")
            })
        }
        return config.toString(2)
    }
}
