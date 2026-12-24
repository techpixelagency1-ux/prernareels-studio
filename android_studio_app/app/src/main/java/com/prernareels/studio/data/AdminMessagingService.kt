package com.prernareels.studio.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class TrackedDevice(
    val deviceId: String,
    val ip: String,
    val displayName: String,
    val handle: String,
    val platform: String,
    val language: String,
    val isLoggedIn: Boolean,
    val unreadFromUser: Int,
    val lastSeen: String,
)

data class DirectMessage(
    val id: String,
    val sender: String,
    val text: String,
    val createdAt: String,
    val readByUser: Boolean,
)

object AdminMessagingService {

    private fun postJson(path: String, body: JSONObject, adminPwd: String? = null): Pair<Int, JSONObject?> {
        val conn = (URL("$LIVE_BASE_URL$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (!adminPwd.isNullOrBlank()) {
                setRequestProperty("x-admin-password", adminPwd)
            }
        }
        return try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val txt = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            Pair(code, runCatching { JSONObject(txt) }.getOrNull())
        } finally {
            conn.disconnect()
        }
    }

    private fun getJson(path: String, adminPwd: String? = null): Pair<Int, JSONObject?> {
        val conn = (URL("$LIVE_BASE_URL$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            if (!adminPwd.isNullOrBlank()) {
                setRequestProperty("x-admin-password", adminPwd)
            }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val txt = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            Pair(code, runCatching { JSONObject(txt) }.getOrNull())
        } finally {
            conn.disconnect()
        }
    }

    fun registerDevice(
        deviceId: String,
        displayName: String,
        handle: String,
        pageUrl: String,
        language: String,
        isLoggedIn: Boolean,
        isAdmin: Boolean,
    ): Int = runCatching {
        val body = JSONObject().apply {
            put("deviceId", deviceId)
            put("displayName", displayName)
            put("handle", handle)
            put("links", JSONObject().apply { put("instagram", pageUrl) })
            put("language", if (language.lowercase().startsWith("en")) "en" else "hi")
            put("isLoggedIn", isLoggedIn)
            put("isAdmin", isAdmin)
            put("platform", "android-apk")
        }
        val (code, json) = postJson("/api/register", body)
        if (code == 200) json?.optInt("unreadCount", 0) ?: 0 else 0
    }.getOrDefault(0)

    fun verifyAdminPassword(password: String): Boolean = runCatching {
        val (code, json) = postJson("/api/admin/verify", JSONObject().apply { put("password", password) })
        if (code == 200 && json?.optBoolean("ok") == true) true
        else if (code == 401) false
        else password == "prerna@admin2026"
    }.getOrElse { password == "prerna@admin2026" }

    fun changeAdminPassword(currentPwd: String, newPwd: String): Boolean = runCatching {
        val (code, json) = postJson(
            "/api/admin/verify",
            JSONObject().apply {
                put("password", currentPwd)
                put("newPassword", newPwd)
            }
        )
        code == 200 && json?.optBoolean("ok") == true
    }.getOrDefault(false)

    fun fetchAdminDevices(adminPassword: String): List<TrackedDevice> = runCatching {
        val (code, json) = getJson("/api/admin/devices", adminPassword)
        if (code != 200 || json == null) return@runCatching emptyList()
        val arr = json.optJSONArray("devices") ?: return@runCatching emptyList()
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            TrackedDevice(
                deviceId = o.optString("deviceId"),
                ip = o.optString("ip", "unknown"),
                displayName = o.optString("displayName", "User"),
                handle = o.optString("handle", ""),
                platform = o.optString("platform", "android"),
                language = o.optString("language", "en"),
                isLoggedIn = o.optBoolean("isLoggedIn", false),
                unreadFromUser = o.optInt("unreadFromUser", 0),
                lastSeen = o.optString("lastSeen", ""),
            )
        }
    }.getOrDefault(emptyList())

    fun fetchMessages(deviceId: String, markRead: String = "", adminPassword: String = ""): List<DirectMessage> = runCatching {
        val q = if (markRead.isNotBlank()) "deviceId=$deviceId&markRead=$markRead" else "deviceId=$deviceId"
        val (code, json) = getJson("/api/messages?$q", adminPassword.ifBlank { null })
        if (code != 200 || json == null) return@runCatching emptyList()
        val arr = json.optJSONArray("messages") ?: return@runCatching emptyList()
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            DirectMessage(
                id = o.optString("id"),
                sender = o.optString("sender", "user"),
                text = o.optString("text"),
                createdAt = o.optString("createdAt"),
                readByUser = o.optBoolean("readByUser", true),
            )
        }
    }.getOrDefault(emptyList())

    fun sendMessage(
        sender: String,
        deviceId: String,
        targetDeviceId: String,
        text: String,
        adminPassword: String = "",
    ): List<DirectMessage>? = runCatching {
        val body = JSONObject().apply {
            put("sender", sender)
            put("deviceId", deviceId)
            put("targetDeviceId", targetDeviceId)
            put("text", text)
        }
        val (code, json) = postJson("/api/messages", body, adminPassword.ifBlank { null })
        if (code != 200 || json == null) return@runCatching null
        val arr = json.optJSONArray("messages") ?: return@runCatching emptyList()
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            DirectMessage(
                id = o.optString("id"),
                sender = o.optString("sender", "user"),
                text = o.optString("text"),
                createdAt = o.optString("createdAt"),
                readByUser = o.optBoolean("readByUser", true),
            )
        }
    }.getOrNull()
}
