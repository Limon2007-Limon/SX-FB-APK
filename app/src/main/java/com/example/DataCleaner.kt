package com.example

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import java.io.File

/**
 * Clears all accessible app data and storage usage (WebView cache, cookies, WebStorage,
 * history, form data, databases, shared preferences, and internal/external app files and caches)
 * while keeping the app open.
 */
fun clearAllAppData(context: Context, onComplete: () -> Unit = {}) {
  try {
    WebStorage.getInstance().deleteAllData()
  } catch (_: Throwable) {
  }

  try {
    context.databaseList()?.forEach { dbName ->
      val lower = dbName.lowercase()
      if (lower.contains("webview") && !lower.contains("firestore")) {
        context.deleteDatabase(dbName)
      }
    }
  } catch (_: Throwable) {
  }

  try {
    val dataDir = context.applicationInfo?.dataDir?.let { File(it) }
    val sharedPrefsDir = dataDir?.let { File(it, "shared_prefs") }
    sharedPrefsDir?.listFiles()?.forEach { file ->
      val name = file.name.removeSuffix(".xml")
      if (name.startsWith("sxfb_")) {
        context.deleteSharedPreferences(name)
        file.delete()
      }
    }
    deleteDirectoryContents(dataDir?.let { File(it, "app_webview") })
    deleteDirectoryContents(dataDir?.let { File(it, "app_textures") })
    deleteAppFilesSafely(context.filesDir)
    deleteAppFilesSafely(context.noBackupFilesDir)
    deleteDirectoryContents(context.cacheDir)
    deleteDirectoryContents(context.externalCacheDir)
    deleteDirectoryContents(context.getExternalFilesDir(null))
  } catch (_: Throwable) {
  }

  try {
    val cookieManager = CookieManager.getInstance()
    cookieManager.removeAllCookies {
      try {
        cookieManager.flush()
      } catch (_: Throwable) {
      }
      onComplete()
    }
  } catch (_: Throwable) {
    onComplete()
  }
}

/**
 * Fast session-only clear for all 10 WebView windows:
 * Clears cookies, WebStorage (localStorage/sessionStorage/IndexedDB), history, form data,
 * and SSL state WITHOUT deleting Chromium's live internal directories (`app_webview`/`app_textures`)
 * or wiping the shared static JS/CSS disk cache. Preserves app settings (numbers, proxy, mode).
 */
fun clearAllWindowsSessions(
  webViews: Collection<WebView>,
  onComplete: () -> Unit = {}
) {
  webViews.forEach { webView ->
    try {
      webView.stopLoading()
      webView.evaluateJavascript(
        "try{localStorage.clear();sessionStorage.clear();}catch(e){}",
        null
      )
      webView.clearHistory()
      webView.clearFormData()
      webView.clearSslPreferences()
    } catch (_: Throwable) {
    }
  }

  try {
    WebStorage.getInstance().deleteAllData()
  } catch (_: Throwable) {
  }

  try {
    val cookieManager = CookieManager.getInstance()
    cookieManager.removeAllCookies {
      try {
        cookieManager.flush()
      } catch (_: Throwable) {
      }
      onComplete()
    }
  } catch (_: Throwable) {
    onComplete()
  }
}

fun clearWebViewData(webView: WebView, clearDiskCache: Boolean = false) {
  webView.stopLoading()
  if (clearDiskCache) {
    webView.clearCache(true)
  }
  webView.clearHistory()
  webView.clearFormData()
  webView.clearSslPreferences()
}

private fun deleteDirectoryContents(dir: File?) {
  if (dir == null || !dir.exists()) return
  dir.listFiles()?.forEach { child ->
    if (child.isDirectory) {
      child.deleteRecursively()
    } else {
      child.delete()
    }
  }
}

private fun deleteAppFilesSafely(dir: File?) {
  if (dir == null || !dir.exists()) return
  dir.listFiles()?.forEach { child ->
    val lower = child.name.lowercase()
    val isProtected = lower.contains("firebase") ||
      lower.contains("firestore") ||
      lower.contains("google") ||
      lower.contains("persistedinstallation") ||
      lower.contains("generatefid") ||
      lower.contains("frc_")
    if (!isProtected) {
      if (child.isDirectory) child.deleteRecursively() else child.delete()
    }
  }
}
