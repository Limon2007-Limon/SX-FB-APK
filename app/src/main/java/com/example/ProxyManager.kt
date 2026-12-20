package com.example

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature

private const val PREFS_PROXY = "sxfb_proxy_prefs"
private const val KEY_ENABLED = "enabled"
private const val KEY_PROTOCOL = "protocol"
private const val KEY_HOST = "host"
private const val KEY_PORT = "port"
private const val KEY_USERNAME = "username"
private const val KEY_PASSWORD = "password"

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
  val password: String = ""
) {
  fun isValidEndpoint(): Boolean {
    return host.isNotBlank() && port != null && port in 1..65535
  }

  fun formattedRule(): String {
    return "${protocol.scheme}://${host.trim()}:$port"
  }

  fun displaySummary(): String {
    return if (enabled && isValidEndpoint()) {
      "${protocol.label} • ${host.trim()}:$port"
    } else {
      "OFF"
    }
  }
}

object ProxyManager {
  @Volatile
  var activeSettings: ProxySettings = ProxySettings()
    private set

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
      password = prefs.getString(KEY_PASSWORD, "") ?: ""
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
      .apply()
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

    val updated = settings.copy(enabled = true, host = settings.host.trim(), username = settings.username.trim())
    val executor = ContextCompat.getMainExecutor(context)
    val proxyConfig = ProxyConfig.Builder()
      .addProxyRule(updated.formattedRule())
      .build()

    try {
      ProxyController.getInstance().setProxyOverride(proxyConfig, executor) {
        saveSettings(context, updated)
        onResult(true, "Proxy active: ${updated.host}:${updated.port}")
      }
    } catch (e: Throwable) {
      onResult(false, "Failed to apply proxy: ${e.message ?: "Unknown error"}")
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
      onResult(true, "Proxy disabled")
      return
    }

    val executor = ContextCompat.getMainExecutor(context)
    try {
      ProxyController.getInstance().clearProxyOverride(executor) {
        onResult(true, "Proxy disabled")
      }
    } catch (_: Throwable) {
      onResult(true, "Proxy disabled")
    }
  }
}

/**
 * Supports pasting common proxy strings into the host field:
 * - "http://1.2.3.4:8080"
 * - "socks5://1.2.3.4:1080"
 * - "1.2.3.4:8080"
 * - "1.2.3.4:8080:username:password"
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
