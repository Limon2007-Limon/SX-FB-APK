package com.example

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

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
  clearWebViewSessionsOnly(webViews, clearCache = false)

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

/**
 * Coroutine-friendly website-session-only clearer used after a Find My Account batch completes.
 * Awaits CookieManager.removeAllCookies callback + flush before returning Result.success(Unit).
 * Never touches Firebase Auth, Firestore, preferences, number lists, result files, or proxy config.
 */
suspend fun clearWebsiteSessions(
  webViews: Collection<WebView>,
  clearCache: Boolean = false
): Result<Unit> = clearWebsiteSessionsInternal(
  webViews = webViews,
  clearCache = clearCache,
  clearWebStorage = { WebStorage.getInstance().deleteAllData() },
  clearCookiesAsync = { onFinished ->
    val cookieManager = CookieManager.getInstance()
    cookieManager.removeAllCookies {
      cookieManager.flush()
      onFinished()
    }
  }
)

internal suspend fun clearWebsiteSessionsInternal(
  webViews: Collection<WebView>,
  clearCache: Boolean = false,
  clearWebStorage: () -> Unit,
  clearCookiesAsync: (onFinished: () -> Unit) -> Unit
): Result<Unit> = withContext(Dispatchers.Main.immediate) {
  try {
    clearWebViewSessionsOnly(webViews, clearCache = clearCache)
    clearWebStorage()
    suspendCancellableCoroutine<Unit> { continuation ->
      try {
        clearCookiesAsync {
          if (continuation.isActive) {
            continuation.resume(Unit)
          }
        }
      } catch (t: Throwable) {
        if (continuation.isActive) {
          continuation.resumeWith(Result.failure(t))
        }
      }
    }
    Result.success(Unit)
  } catch (t: Throwable) {
    if (t is kotlinx.coroutines.CancellationException) throw t
    Result.failure(t)
  }
}

internal suspend fun runFindBatchClearAndReload(
  coordinator: FindMyAccountBatchCoordinator,
  clearAction: suspend () -> Result<Unit>,
  activeWindowCount: Int,
  reloadWindow: (slotId: Int) -> Unit,
  delayFn: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) },
  onStateChanged: () -> Unit = {}
): Result<Unit> {
  coordinator.markClearingSessions()
  onStateChanged()

  val clearResult = clearAction()
  if (clearResult.isFailure) {
    coordinator.markClearFailed()
    onStateChanged()
    return clearResult
  }

  coordinator.markReloadingWindows()
  onStateChanged()

  val activeLimit = activeWindowCount.coerceIn(1, 10)
  val orderedSlots = (1..activeLimit).toList() + ((activeLimit + 1)..10).toList()
  for ((orderIdx, slotId) in orderedSlots.withIndex()) {
    reloadWindow(slotId)
    if (orderIdx < orderedSlots.lastIndex) {
      delayFn(if (slotId <= activeLimit) 60L else 120L)
    }
  }

  coordinator.markClearSucceeded()
  onStateChanged()
  return Result.success(Unit)
}

private fun clearWebViewSessionsOnly(
  webViews: Collection<WebView>,
  clearCache: Boolean
) {
  webViews.forEach { webView ->
    try {
      webView.stopLoading()
      webView.evaluateJavascript(
        "try{localStorage.clear();sessionStorage.clear();}catch(e){}",
        null
      )
      if (clearCache) {
        webView.clearCache(true)
      }
      webView.clearHistory()
      webView.clearFormData()
      webView.clearSslPreferences()
    } catch (_: Throwable) {
    }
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
