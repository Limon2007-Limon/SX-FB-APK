package com.example

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

private const val PREFS_PROXY = "sxfb_proxy_prefs"
private const val KEY_ENABLED = "enabled"
private const val KEY_PROTOCOL = "protocol"
private const val KEY_HOST = "host"
private const val KEY_PORT = "port"
private const val KEY_USERNAME = "username"
private const val KEY_PASSWORD = "password"
private const val KEY_AUTO_ROTATE = "auto_rotate"
private const val KEY_ROTATE_API_URL = "rotate_api_url"
private const val KEY_PROXY_POOL_RAW = "proxy_pool_raw"
private const val KEY_POOL_INDEX = "pool_index"

enum class ProxyProtocol(val label: String, val scheme: String) {
  HTTP("HTTP", "http"),
  HTTPS("HTTPS", "https"),
  SOCKS5("SOCKS5", "socks5")
}

data class ProxySettings(
  val enabled: Boolean = false,
  val protocol: ProxyProtocol = ProxyProtocol.HTTP,
  val host: String = "",
  val port: Int? = null,
  val username: String = "",
  val password: String = "",
  val autoRotate: Boolean = false,
  val rotateApiUrl: String = "",
  val proxyPoolRaw: String = "",
  val poolIndex: Int = 0
) {
  fun isValidEndpoint(): Boolean {
    return host.isNotBlank() && port != null && port in 1..65535
  }

  fun formattedRule(): String {
    return "${protocol.scheme}://${host.trim()}:$port"
  }

  fun endpointLabel(): String {
    return if (isValidEndpoint()) "${host.trim()}:$port" else "Proxy"
  }

  fun parsedPool(): List<ProxySettings> {
    return parseProxyPool(proxyPoolRaw, protocol)
  }

  fun hasRotateSource(): Boolean {
    return parsedPool().isNotEmpty() || normalizeHttpUrl(rotateApiUrl) != null
  }

  fun displaySummary(): String {
    return if (enabled && isValidEndpoint()) {
      val rot = if (autoRotate) " • Rotate" else ""
      "${protocol.label} • ${host.trim()}:$port$rot"
    } else if (autoRotate && hasRotateSource()) {
      "OFF • Rotate Ready"
    } else {
      "OFF (Phone Network)"
    }
  }
}

object ProxyManager {
  @Volatile
  var activeSettings: ProxySettings = ProxySettings()
    private set

  private val baseClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(6, TimeUnit.SECONDS)
      .readTimeout(6, TimeUnit.SECONDS)
      .writeTimeout(6, TimeUnit.SECONDS)
      .callTimeout(10, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  fun isProxySupported(): Boolean {
    return WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)
  }

  fun loadSavedSettings(context: Context): ProxySettings {
    val prefs = context.getSharedPreferences(PREFS_PROXY, Context.MODE_PRIVATE)
    val protocolName = prefs.getString(KEY_PROTOCOL, ProxyProtocol.HTTP.name)
    val protocol = ProxyProtocol.entries.firstOrNull { it.name == protocolName }
      ?: ProxyProtocol.HTTP
    val rawPort = prefs.getInt(KEY_PORT, -1)
    val settings = ProxySettings(
      enabled = prefs.getBoolean(KEY_ENABLED, false),
      protocol = protocol,
      host = prefs.getString(KEY_HOST, "") ?: "",
      port = rawPort.takeIf { it in 1..65535 },
      username = prefs.getString(KEY_USERNAME, "") ?: "",
      password = prefs.getString(KEY_PASSWORD, "") ?: "",
      autoRotate = prefs.getBoolean(KEY_AUTO_ROTATE, false),
      rotateApiUrl = prefs.getString(KEY_ROTATE_API_URL, "") ?: "",
      proxyPoolRaw = prefs.getString(KEY_PROXY_POOL_RAW, "") ?: "",
      poolIndex = prefs.getInt(KEY_POOL_INDEX, 0).coerceAtLeast(0)
    )
    activeSettings = settings
    return settings
  }

  fun saveSettings(context: Context, settings: ProxySettings) {
    activeSettings = settings
    context.getSharedPreferences(PREFS_PROXY, Context.MODE_PRIVATE).edit()
      .putBoolean(KEY_ENABLED, settings.enabled)
      .putString(KEY_PROTOCOL, settings.protocol.name)
      .putString(KEY_HOST, settings.host.trim())
      .putInt(KEY_PORT, settings.port ?: -1)
      .putString(KEY_USERNAME, settings.username.trim())
      .putString(KEY_PASSWORD, settings.password)
      .putBoolean(KEY_AUTO_ROTATE, settings.autoRotate)
      .putString(KEY_ROTATE_API_URL, settings.rotateApiUrl.trim())
      .putString(KEY_PROXY_POOL_RAW, settings.proxyPoolRaw)
      .putInt(KEY_POOL_INDEX, settings.poolIndex.coerceAtLeast(0))
      .apply()
  }

  fun setAutoRotate(context: Context, enabled: Boolean): ProxySettings {
    val updated = activeSettings.copy(autoRotate = enabled)
    saveSettings(context, updated)
    return updated
  }

  fun applyProxy(
    context: Context,
    settings: ProxySettings,
    onResult: (success: Boolean, message: String) -> Unit
  ) {
    if (!settings.isValidEndpoint()) {
      onResult(false, "Enter a valid proxy host and port (1–65535)")
      return
    }
    if (!isProxySupported()) {
      onResult(false, "Proxy override is not supported on this WebView version")
      return
    }

    val updated = settings.copy(
      enabled = true,
      host = settings.host.trim(),
      username = settings.username.trim(),
      rotateApiUrl = settings.rotateApiUrl.trim()
    )
    val executor = ContextCompat.getMainExecutor(context)
    val proxyConfig = ProxyConfig.Builder()
      .addProxyRule(updated.formattedRule())
      .build()

    try {
      ProxyController.getInstance().setProxyOverride(proxyConfig, executor) {
        saveSettings(context, updated)
        onResult(true, "Proxy active: ${updated.endpointLabel()}")
      }
    } catch (e: Throwable) {
      onResult(false, "Failed to apply proxy: ${e.message ?: "Unknown error"}")
    }
  }

  suspend fun testProxyConnectivity(settings: ProxySettings): Pair<Boolean, String> =
    withContext(Dispatchers.IO) {
      if (!settings.isValidEndpoint()) {
        return@withContext false to "Invalid host or port"
      }
      if (settings.protocol == ProxyProtocol.SOCKS5 && settings.username.isNotBlank()) {
        return@withContext false to "WebView does not support SOCKS5 username/password auth. Use HTTP/HTTPS."
      }

      val javaProxyType = when (settings.protocol) {
        ProxyProtocol.SOCKS5 -> Proxy.Type.SOCKS
        ProxyProtocol.HTTP, ProxyProtocol.HTTPS -> Proxy.Type.HTTP
      }
      val javaProxy = Proxy(javaProxyType, InetSocketAddress(settings.host.trim(), settings.port!!))

      val clientBuilder = baseClient.newBuilder()
        .proxy(javaProxy)

      if (settings.username.isNotBlank() && settings.protocol != ProxyProtocol.SOCKS5) {
        val credential = Credentials.basic(settings.username.trim(), settings.password)
        clientBuilder.proxyAuthenticator { _, response ->
          if (response.request.header("Proxy-Authorization") != null) {
            null
          } else {
            response.request.newBuilder()
              .header("Proxy-Authorization", credential)
              .build()
          }
        }
      }

      val client = clientBuilder.build()
      val testUrls = listOf(
        "https://www.google.com/generate_204",
        "http://clients3.google.com/generate_204"
      )

      var lastError = "Unreachable"
      for (testUrl in testUrls) {
        try {
          val request = Request.Builder()
            .url(testUrl)
            .header("Connection", "close")
            .build()
          client.newCall(request).execute().use { response ->
            if (response.isSuccessful || response.code in 200..399) {
              return@withContext true to "Connected"
            }
            if (response.code == 407) {
              return@withContext false to "Proxy authentication failed (407)"
            }
            lastError = "HTTP ${response.code}"
          }
        } catch (e: Throwable) {
          val msg = e.message?.take(80)?.trim().orEmpty()
          lastError = when {
            msg.contains("timed out", ignoreCase = true) -> "Connection timed out"
            msg.contains("refused", ignoreCase = true) -> "Connection refused"
            msg.contains("UnknownHost", ignoreCase = true) ||
              e is java.net.UnknownHostException -> "Host not found"
            else -> msg.ifBlank { e.javaClass.simpleName }
          }
        }
      }
      false to lastError
    }

  suspend fun triggerRotateApiUrl(rawUrl: String): Pair<Boolean, String> =
    withContext(Dispatchers.IO) {
      val validUrl = normalizeHttpUrl(rawUrl)
        ?: return@withContext false to "Invalid Rotate API URL"
      try {
        val request = Request.Builder()
          .url(validUrl)
          .header("Connection", "close")
          .build()
        baseClient.newCall(request).execute().use { response ->
          if (response.isSuccessful) {
            true to "IP rotation triggered"
          } else {
            false to "Rotate URL returned HTTP ${response.code}"
          }
        }
      } catch (e: Throwable) {
        false to (e.message?.take(80)?.ifBlank { "Rotate URL failed" } ?: "Rotate URL failed")
      }
    }

  suspend fun applyProxyWithVerification(
    context: Context,
    settings: ProxySettings,
    isRotation: Boolean = false,
    sendNotification: Boolean = true,
    onResult: (success: Boolean, message: String) -> Unit
  ) {
    if (!settings.isValidEndpoint()) {
      val msg = "Enter a valid proxy host and port (1–65535)"
      if (sendNotification) ProxyNotifier.notifyFailed(context, settings.endpointLabel(), msg)
      withContext(Dispatchers.Main) { onResult(false, msg) }
      return
    }
    if (!isProxySupported()) {
      val msg = "Proxy override is not supported on this WebView version"
      if (sendNotification) ProxyNotifier.notifyFailed(context, settings.endpointLabel(), msg)
      withContext(Dispatchers.Main) { onResult(false, msg) }
      return
    }

    val (reachable, reason) = testProxyConnectivity(settings)
    if (!reachable) {
      val failMsg = "Proxy failed: ${settings.endpointLabel()} • $reason"
      // Save non-enabled settings so user keeps their fields & rotation config without breaking network
      val safeSettings = settings.copy(
        enabled = activeSettings.enabled,
        rotateApiUrl = settings.rotateApiUrl.trim()
      )
      saveSettings(context, if (activeSettings.isValidEndpoint() && activeSettings.enabled) activeSettings else safeSettings.copy(enabled = false))
      if (sendNotification) ProxyNotifier.notifyFailed(context, settings.endpointLabel(), reason)
      withContext(Dispatchers.Main) { onResult(false, failMsg) }
      return
    }

    withContext(Dispatchers.Main) {
      applyProxy(context, settings) { success, message ->
        if (success) {
          val label = if (isRotation) "Proxy rotated: ${settings.endpointLabel()}" else "Proxy connected: ${settings.endpointLabel()}"
          if (sendNotification) ProxyNotifier.notifyConnected(context, settings.endpointLabel(), rotated = isRotation)
          onResult(true, label)
        } else {
          if (sendNotification) ProxyNotifier.notifyFailed(context, settings.endpointLabel(), message)
          onResult(false, message)
        }
      }
    }
  }

  /**
   * Automatically rotates to the next working proxy from the Proxy Pool and/or triggers the Rotate API URL.
   * Skips dead proxies cleanly; falls back to the Android phone's own network if all configured proxies fail.
   */
  suspend fun rotateNextProxy(
    context: Context,
    currentSettings: ProxySettings,
    onResult: (success: Boolean, message: String, updatedSettings: ProxySettings) -> Unit
  ) {
    val pool = currentSettings.parsedPool()
    val hasRotateUrl = normalizeHttpUrl(currentSettings.rotateApiUrl) != null

    if (hasRotateUrl) {
      val (apiOk, apiMsg) = triggerRotateApiUrl(currentSettings.rotateApiUrl)
      if (!apiOk) {
        ProxyNotifier.notifyFailed(context, "Rotate API", apiMsg)
      }
      if (pool.isEmpty()) {
        // Re-verify active single proxy after hitting Rotate API URL
        if (currentSettings.isValidEndpoint()) {
          val updated = currentSettings.copy(enabled = true)
          applyProxyWithVerification(context, updated, isRotation = true) { ok, msg ->
            if (ok) {
              onResult(true, msg, activeSettings)
            } else {
              disableProxy(context, keepFields = true) { _, _ ->
                ProxyNotifier.notifyFallbackToDevice(context, "Proxy failed after rotation • Using phone network")
                onResult(false, "$msg • Using phone network", activeSettings)
              }
            }
          }
        } else {
          withContext(Dispatchers.Main) {
            onResult(apiOk, apiMsg, activeSettings)
          }
        }
        return
      }
    }

    if (pool.isEmpty()) {
      withContext(Dispatchers.Main) {
        onResult(false, "Add a Proxy Pool List or Rotate API URL to rotate", activeSettings)
      }
      return
    }

    val startIndex = currentSettings.poolIndex % pool.size
    for (offset in 1..pool.size) {
      val candidateIndex = (startIndex + offset) % pool.size
      val candidateBase = pool[candidateIndex]
      val candidate = candidateBase.copy(
        enabled = true,
        autoRotate = currentSettings.autoRotate,
        rotateApiUrl = currentSettings.rotateApiUrl.trim(),
        proxyPoolRaw = currentSettings.proxyPoolRaw,
        poolIndex = candidateIndex
      )

      val (reachable, reason) = testProxyConnectivity(candidate)
      if (reachable) {
        var applied = false
        var appliedMsg = ""
        withContext(Dispatchers.Main) {
          applyProxy(context, candidate) { ok, msg ->
            applied = ok
            appliedMsg = if (ok) "Rotated to ${candidate.endpointLabel()}" else msg
            if (ok) {
              ProxyNotifier.notifyConnected(context, candidate.endpointLabel(), rotated = true)
            } else {
              ProxyNotifier.notifyFailed(context, candidate.endpointLabel(), msg)
            }
            onResult(applied, appliedMsg, activeSettings)
          }
        }
        return
      } else {
        ProxyNotifier.notifyFailed(context, candidate.endpointLabel(), "Skipped: $reason")
      }
    }

    // All proxies in pool failed — fall back to Android phone's default network
    withContext(Dispatchers.Main) {
      disableProxy(context, keepFields = true) { _, _ ->
        ProxyNotifier.notifyFallbackToDevice(context, "All pool proxies failed • Using phone network")
        onResult(false, "All pool proxies failed • Using phone network", activeSettings)
      }
    }
  }

  fun disableProxy(
    context: Context,
    keepFields: Boolean = true,
    onResult: (success: Boolean, message: String) -> Unit
  ) {
    val updated =
      if (keepFields) activeSettings.copy(enabled = false)
      else ProxySettings()
    saveSettings(context, updated)

    if (!isProxySupported()) {
      onResult(true, "Proxy off • Using phone network")
      return
    }

    val executor = ContextCompat.getMainExecutor(context)
    try {
      ProxyController.getInstance().clearProxyOverride(executor) {
        onResult(true, "Proxy off • Using phone network")
      }
    } catch (_: Throwable) {
      onResult(true, "Proxy off • Using phone network")
    }
  }
}

/**
 * Parses a multi-line, comma-separated, or semicolon-separated proxy pool list.
 * Invalid lines are skipped safely.
 */
fun parseProxyPool(raw: String, fallbackProtocol: ProxyProtocol = ProxyProtocol.HTTP): List<ProxySettings> {
  if (raw.isBlank()) return emptyList()
  return raw
    .split('\n', '\r', ',', ';')
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .mapNotNull { tryParseProxyString(it, fallbackProtocol) }
    .distinctBy { "${it.protocol.name}|${it.host.lowercase()}|${it.port}|${it.username}" }
}

/**
 * Supports pasting common proxy strings into the host field or pool list:
 * - "http://1.2.3.4:8080"
 * - "socks5://1.2.3.4:1080"
 * - "1.2.3.4:8080"
 * - "1.2.3.4:8080:username:password"
 * - "https://user:pass@1.2.3.4:8443"
 */
fun tryParseProxyString(raw: String, fallbackProtocol: ProxyProtocol): ProxySettings? {
  val trimmed = raw.trim()
  if (!trimmed.contains(":")) return null

  var protocol = fallbackProtocol
  var remainder = trimmed
  if (remainder.contains("://")) {
    val schemePart = remainder.substringBefore("://").lowercase()
    protocol = when (schemePart) {
      "https" -> ProxyProtocol.HTTPS
      "socks", "socks5" -> ProxyProtocol.SOCKS5
      else -> ProxyProtocol.HTTP
    }
    remainder = remainder.substringAfter("://")
  }

  // Strip optional path suffix
  remainder = remainder.substringBefore("/")

  // Support optional user:pass@host:port syntax
  var username = ""
  var password = ""
  if (remainder.contains("@")) {
    val creds = remainder.substringBefore("@")
    remainder = remainder.substringAfter("@")
    username = creds.substringBefore(":")
    if (creds.contains(":")) {
      password = creds.substringAfter(":")
    }
  }

  val parts = remainder.split(":")
  if (parts.size < 2) return null

  val host = parts[0].trim()
  val port = parts[1].trim().toIntOrNull()
  if (host.isBlank() || port == null || port !in 1..65535) return null

  if (parts.size >= 4 && username.isEmpty()) {
    username = parts[2].trim()
    password = parts.drop(3).joinToString(":")
  }

  return ProxySettings(
    enabled = true,
    protocol = protocol,
    host = host,
    port = port,
    username = username,
    password = password
  )
}
