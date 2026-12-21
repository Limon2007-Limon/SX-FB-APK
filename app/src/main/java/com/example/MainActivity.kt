package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

internal const val URL_FB = "https://m.facebook.com/reg/"
internal const val URL_LTD =
  "https://limited.facebook.com/reg/?cid=103&wtsid=rdr_0P6bOVWb9jKaNlS27&refsrc=deprecated&_rdr"
internal const val URL_DESKTOP_FB = "https://www.facebook.com/reg/"

enum class PageMode(val url: String, val buttonLabel: String) {
  INITIAL_LITE(URL_FB, "Lite"),
  FB(URL_FB, "FB"),
  LTD(URL_LTD, "Ltd"),
  CUSTOM("", "Web")
}

internal fun resolvePageModeForUrl(
  url: String,
  resolvedFbUrl: String,
  resolvedLtdUrl: String
): PageMode {
  return when {
    url.equals(resolvedLtdUrl, ignoreCase = true) -> PageMode.LTD
    url.equals(resolvedFbUrl, ignoreCase = true) -> PageMode.FB
    else -> PageMode.CUSTOM
  }
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme(darkTheme = true) {
        AppContent()
      }
    }
  }
}

@Composable
fun AppContent() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      currentUser = firebaseAuth.currentUser
    }
    auth.addAuthStateListener(listener)
    onDispose {
      auth.removeAuthStateListener(listener)
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = {
        currentUser = Firebase.auth.currentUser
      }
    )
  } else {
    key(user.uid) {
      ControlPanelScreen(
        currentUserId = user.uid,
        userEmail = user.email?.takeIf { it.isNotBlank() } ?: user.phoneNumber ?: ""
      )
    }
  }
}

data class SlotState(
  val id: Int,
  val status: String = "Idle",
  val isRunning: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlPanelScreen(
  currentUserId: String,
  userEmail: String
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val scrollState = rememberScrollState()
  val context = LocalContext.current
  val repository = remember(currentUserId) { FirebaseRepository(context) }
  val credentialManager = remember { CredentialManager.create(context) }

  var appConfig by remember { mutableStateOf(AppConfig()) }
  var userProfile by remember { mutableStateOf<UserProfile?>(null) }
  var workspaceLoaded by remember { mutableStateOf(false) }
  var isAdmin by remember { mutableStateOf(false) }
  var showAdminControl by remember { mutableStateOf(false) }

  val resolvedFbUrl = remember(appConfig.defaultFbUrl) {
    normalizeHttpUrl(appConfig.defaultFbUrl) ?: URL_FB
  }
  val resolvedLtdUrl = remember(appConfig.defaultLtdUrl) {
    normalizeHttpUrl(appConfig.defaultLtdUrl) ?: URL_LTD
  }

  var currentMode by remember { mutableStateOf(PageMode.INITIAL_LITE) }
  var activeUrl by remember { mutableStateOf(URL_FB) }
  var userAgentMode by remember { mutableStateOf(UserAgentMode.ANDROID) }
  val isProxySupported = remember { ProxyManager.isProxySupported() }
  var proxySettings by remember { mutableStateOf(ProxyManager.loadSavedSettings(context)) }
  var proxyReady by remember { mutableStateOf(!proxySettings.enabled || !isProxySupported) }
  var serialNumbers by remember { mutableStateOf(NumberListManager.loadNumbers(context)) }
  var automationMode by remember { mutableStateOf(NumberListManager.loadAutomationMode(context)) }
  var automationDelaySeconds by remember {
    mutableStateOf(NumberListManager.loadAutomationDelaySeconds(context))
  }
  var activeWindowCount by remember {
    mutableStateOf(NumberListManager.loadActiveWindowCount(context))
  }
  var accountsFound by remember { mutableStateOf(NumberListManager.loadAccountsFound(context)) }
  var noAccounts by remember { mutableStateOf(NumberListManager.loadNoAccounts(context)) }
  var automationPassword by remember {
    mutableStateOf(NumberListManager.loadAutomationPassword(context))
  }
  var activeLanguage by remember { mutableStateOf(LanguageManager.loadSavedLanguage(context)) }
  var slotLanguages by remember {
    mutableStateOf(LanguageManager.loadSlotLanguages(context, activeLanguage))
  }
  var showSettingsDialog by remember { mutableStateOf(false) }
  var showSiteDialog by remember { mutableStateOf(false) }
  var showClearConfirmDialog by remember { mutableStateOf(false) }
  var expandedSlotId by remember { mutableStateOf<Int?>(null) }
  var isAutomationRunning by remember { mutableStateOf(false) }
  val latestAutomationRunning by rememberUpdatedState(isAutomationRunning)
  var automationJob by remember { mutableStateOf<Job?>(null) }
  var clearReloadJob by remember { mutableStateOf<Job?>(null) }
  var batchClearJob by remember { mutableStateOf<Job?>(null) }
  val findBatchCoordinator = remember { FindMyAccountBatchCoordinator() }
  var findBatchUiState by remember { mutableStateOf(FindBatchUiState.IDLE) }
  var findBatchStatusText by remember { mutableStateOf("") }
  val slotUserTouchUntilMs = remember { mutableStateMapOf<Int, Long>() }
  val pausedSlotIds = remember { mutableStateMapOf<Int, Boolean>() }
  val slotLoadingSinceMs = remember { mutableStateMapOf<Int, Long>() }

  fun syncFindBatchStatus() {
    findBatchUiState = findBatchCoordinator.uiState
    findBatchStatusText = findBatchCoordinator.statusMessage()
  }

  DisposableEffect(Unit) {
    onDispose {
      automationJob?.cancel()
      automationJob = null
      clearReloadJob?.cancel()
      clearReloadJob = null
      batchClearJob?.cancel()
      batchClearJob = null
      findBatchCoordinator.cancelBatch()
    }
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { /* Graceful whether granted or denied; snackbar alerts always show */ }

  LaunchedEffect(Unit) {
    ProxyNotifier.ensureChannel(context)
    if (proxySettings.enabled && isProxySupported) {
      ProxyManager.applyProxyWithVerification(
        context = context,
        settings = proxySettings,
        isRotation = false,
        sendNotification = true
      ) { success, message ->
        proxyReady = true
        if (success) {
          proxySettings = ProxyManager.activeSettings
        } else {
          ProxyManager.disableProxy(context, keepFields = true) { _, _ ->
            proxySettings = ProxyManager.activeSettings
            ProxyNotifier.notifyFallbackToDevice(context, "Saved proxy failed • Using phone network")
            scope.launch { snackbarHostState.showSnackbar("$message • Using phone network") }
          }
        }
      }
    } else if (!proxySettings.enabled && isProxySupported) {
      ProxyManager.disableProxy(context, keepFields = true) { _, _ ->
        proxySettings = ProxyManager.activeSettings
        proxyReady = true
      }
    }
  }

  LaunchedEffect(currentUserId) {
    repository.ensureUserProfile()
    isAdmin = repository.checkIsAdmin()
  }

  LaunchedEffect(currentUserId) {
    repository.observeAppConfig()
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
      }
      .collect { config ->
        appConfig = config
      }
  }

  LaunchedEffect(currentUserId) {
    repository.observeUserProfile()
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
      }
      .collect { profile ->
        userProfile = profile
      }
  }

  // 10 slots
  val slots = remember {
    mutableStateListOf<SlotState>().apply {
      for (i in 1..10) {
        add(SlotState(id = i, status = "Loading..."))
      }
    }
  }

  // Persistent pool of 10 live WebViews so expanding or scrolling never loses state
  val webViews = remember { mutableStateMapOf<Int, WebView>() }

  LaunchedEffect(currentUserId) {
    repository.observeWorkspaceSettings()
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
      }
      .collect { saved ->
        if (!workspaceLoaded) {
          workspaceLoaded = true
          if (saved != null) {
            val savedUrl = normalizeHttpUrl(saved.activeUrl) ?: URL_FB
            val savedUa = saved.resolveUserAgentMode()
            val changedUrl = savedUrl != activeUrl
            val changedUa = savedUa != userAgentMode
            activeUrl = savedUrl
            userAgentMode = savedUa
            currentMode = resolvePageModeForUrl(savedUrl, resolvedFbUrl, resolvedLtdUrl)
            if (changedUrl || changedUa) {
              for (i in 1..10) {
                webViews[i]?.let { webView ->
                  if (changedUa) {
                    applyUserAgentMode(webView, context, savedUa)
                  }
                  if (changedUrl || changedUa) {
                    loadUrlWithLanguage(webView, savedUrl, slotLanguages[i] ?: activeLanguage)
                  }
                }
              }
            }
          }
        }
      }
  }

  fun getOrCreateWebView(slotId: Int): WebView {
    return webViews.getOrPut(slotId) {
      createInteractiveWebView(
        context = context,
        initialUrl = activeUrl,
        userAgentMode = userAgentMode,
        language = slotLanguages[slotId] ?: activeLanguage,
        shouldAutoHandleDialogs = {
          latestAutomationRunning &&
            pausedSlotIds[slotId] != true &&
            SystemClock.uptimeMillis() >= (slotUserTouchUntilMs[slotId] ?: 0L)
        },
        onUserTouch = {
          slotUserTouchUntilMs[slotId] = SystemClock.uptimeMillis() + 5000L
        },
        onStatusChange = { status, isRunning ->
          val idx = slotId - 1
          if (idx in slots.indices) {
            slots[idx] = slots[idx].copy(status = status, isRunning = isRunning)
          }
        }
      )
    }
  }

  fun applyWebsiteToAllWindows(
    url: String,
    uaMode: UserAgentMode = userAgentMode,
    feedback: String? = null
  ) {
    val uaChanged = uaMode != userAgentMode
    activeUrl = url
    userAgentMode = uaMode
    currentMode = resolvePageModeForUrl(url, resolvedFbUrl, resolvedLtdUrl)
    for (i in 1..10) {
      val idx = i - 1
      slots[idx] = slots[idx].copy(status = "Loading...", isRunning = true)
      webViews[i]?.let { webView ->
        if (uaChanged) {
          applyUserAgentMode(webView, context, uaMode)
        }
        loadUrlWithLanguage(webView, url, slotLanguages[i] ?: activeLanguage)
      }
    }
    scope.launch {
      repository.saveWorkspaceSettings(url, uaMode)
      if (!feedback.isNullOrBlank()) {
        snackbarHostState.showSnackbar(feedback)
      }
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      webViews.values.forEach { webView ->
        webView.stopLoading()
        webView.destroy()
      }
      webViews.clear()
    }
  }

  if (showAdminControl && isAdmin) {
    AdminControlScreen(
      currentUserId = currentUserId,
      appConfig = appConfig,
      repository = repository,
      onBack = { showAdminControl = false }
    )
    return
  }

  if (userProfile?.blocked == true && !isAdmin) {
    StatusOverlayScreen(
      icon = Icons.Default.Block,
      iconTint = Color(0xFFEF4444),
      title = "Account Blocked",
      message = "Your access has been restricted by the administrator. Please contact support or sign in with another account.",
      userEmail = userEmail,
      onSignOut = { signOut(credentialManager, scope) }
    )
    return
  }

  if (appConfig.maintenanceMode && !isAdmin) {
    StatusOverlayScreen(
      icon = Icons.Default.Build,
      iconTint = Color(0xFFFACC15),
      title = "Maintenance Mode",
      message = appConfig.maintenanceMessage.ifBlank {
        "SX FB is currently under maintenance. Please try again later."
      },
      userEmail = userEmail,
      onSignOut = { signOut(credentialManager, scope) }
    )
    return
  }

  if (showSettingsDialog) {
    SettingsDialog(
      userAgentMode = userAgentMode,
      currentUrl = activeUrl,
      proxySettings = proxySettings,
      isProxySupported = isProxySupported,
      serialNumbers = serialNumbers,
      onSelectUserAgent = { selectedMode ->
        userAgentMode = selectedMode
        showSettingsDialog = false
        for (i in 1..10) {
          val idx = i - 1
          slots[idx] = slots[idx].copy(status = "Loading...", isRunning = true)
          webViews[i]?.let { webView ->
            applyUserAgentMode(webView, context, selectedMode)
            loadUrlWithLanguage(webView, activeUrl, slotLanguages[i] ?: activeLanguage)
          }
        }
        scope.launch {
          repository.saveWorkspaceSettings(activeUrl, selectedMode)
          val label = if (selectedMode == UserAgentMode.DESKTOP) "Windows Mode" else "Android Mobile"
          snackbarHostState.showSnackbar("Switched all 10 windows to $label")
        }
      },
      onLoadCustomUrl = { url ->
        showSettingsDialog = false
        applyWebsiteToAllWindows(
          url = url,
          uaMode = userAgentMode,
          feedback = "Loading custom URL in all 10 windows"
        )
      },
      onApplyProxy = { newProxy, onError ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ProxyNotifier.hasNotificationPermission(context)) {
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        scope.launch {
          ProxyManager.applyProxyWithVerification(
            context = context,
            settings = newProxy,
            isRotation = false,
            sendNotification = true
          ) { success, message ->
            if (success) {
              proxySettings = ProxyManager.activeSettings
              proxyReady = true
              showSettingsDialog = false
              for (i in 1..10) {
                val idx = i - 1
                slots[idx] = slots[idx].copy(status = "Loading...", isRunning = true)
                webViews[i]?.let { webView ->
                  loadUrlWithLanguage(webView, activeUrl, slotLanguages[i] ?: activeLanguage)
                }
              }
              scope.launch { snackbarHostState.showSnackbar(message) }
            } else {
              proxySettings = ProxyManager.activeSettings
              onError(message)
              scope.launch { snackbarHostState.showSnackbar(message) }
            }
          }
        }
      },
      onDisableProxy = {
        ProxyManager.disableProxy(context, keepFields = true) { _, message ->
          proxySettings = ProxyManager.activeSettings
          proxyReady = true
          showSettingsDialog = false
          for (i in 1..10) {
            val idx = i - 1
            slots[idx] = slots[idx].copy(status = "Loading...", isRunning = true)
            webViews[i]?.let { webView ->
              loadUrlWithLanguage(webView, activeUrl, slotLanguages[i] ?: activeLanguage)
            }
          }
          ProxyNotifier.notifyFallbackToDevice(context, message)
          scope.launch { snackbarHostState.showSnackbar(message) }
        }
      },
      onToggleAutoRotate = { enabled ->
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ProxyNotifier.hasNotificationPermission(context)) {
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        proxySettings = ProxyManager.setAutoRotate(context, enabled)
        val msg = if (enabled) {
          if (proxySettings.hasRotateSource()) {
            "Auto Proxy Rotation: ON"
          } else {
            "Auto Proxy Rotation: ON • Add Pool List or Rotate API URL"
          }
        } else {
          "Auto Proxy Rotation: OFF"
        }
        scope.launch { snackbarHostState.showSnackbar(msg) }
      },
      onSaveNumbers = { numbers ->
        serialNumbers = numbers
        NumberListManager.saveNumbers(context, numbers)
      },
      onClearNumbers = {
        serialNumbers = emptyList()
        NumberListManager.clearNumbers(context)
      },
      userEmail = userEmail,
      numbersFeatureEnabled = appConfig.numbersFeatureEnabled,
      proxyFeatureEnabled = appConfig.proxyFeatureEnabled,
      customUrlFeatureEnabled = appConfig.customUrlFeatureEnabled,
      isAdmin = isAdmin,
      onOpenAdminControl = {
        showSettingsDialog = false
        showAdminControl = true
      },
      onSignOut = {
        showSettingsDialog = false
        signOut(credentialManager, scope)
      },
      activeLanguage = activeLanguage,
      slotLanguages = slotLanguages,
      automationPassword = automationPassword,
      onSaveAutomationPassword = { pwd ->
        automationPassword = pwd
        NumberListManager.saveAutomationPassword(context, pwd)
      },
      automationMode = automationMode,
      onSelectAutomationMode = { mode ->
        automationMode = mode
        NumberListManager.saveAutomationMode(context, mode)
        if (mode != AutomationMode.FIND_MY_ACCOUNT) {
          batchClearJob?.cancel()
          batchClearJob = null
          findBatchCoordinator.cancelBatch()
          syncFindBatchStatus()
        }
        scope.launch { snackbarHostState.showSnackbar("Automation mode: ${mode.label}") }
      },
      automationDelaySeconds = automationDelaySeconds,
      onSelectAutomationDelay = { seconds ->
        automationDelaySeconds = seconds
        NumberListManager.saveAutomationDelaySeconds(context, seconds)
        scope.launch { snackbarHostState.showSnackbar("Automation speed: ${seconds}s delay") }
      },
      activeWindowCount = activeWindowCount,
      onSelectActiveWindowCount = { count ->
        activeWindowCount = count
        NumberListManager.saveActiveWindowCount(context, count)
        if (isAutomationRunning) {
          for (i in slots.indices) {
            if (i < count) {
              slots[i] = slots[i].copy(status = "Automating...", isRunning = true)
            } else if (slots[i].status == "Automating...") {
              slots[i] = slots[i].copy(status = "Standby", isRunning = false)
            }
          }
        }
        scope.launch { snackbarHostState.showSnackbar("Active windows: $count slots") }
      },
      accountsFound = accountsFound,
      noAccounts = noAccounts,
      onExportAccountsFound = { uri ->
        NumberListManager.writeNumbersToUri(context, uri, accountsFound)
          .onSuccess { scope.launch { snackbarHostState.showSnackbar("Exported $FILE_ACCOUNTS_FOUND successfully") } }
          .onFailure { scope.launch { snackbarHostState.showSnackbar("Export failed: ${it.localizedMessage}") } }
      },
      onExportNoAccounts = { uri ->
        NumberListManager.writeNumbersToUri(context, uri, noAccounts)
          .onSuccess { scope.launch { snackbarHostState.showSnackbar("Exported $FILE_NO_ACCOUNTS successfully") } }
          .onFailure { scope.launch { snackbarHostState.showSnackbar("Export failed: ${it.localizedMessage}") } }
      },
      onClearResults = {
        NumberListManager.clearResults(context)
        accountsFound = emptyList()
        noAccounts = emptyList()
        scope.launch { snackbarHostState.showSnackbar("Result files cleared") }
      },
      onRandomizeLanguage = {
        val nextLang = LanguageManager.pickRandomNext(activeLanguage)
        activeLanguage = nextLang
        slotLanguages = (1..LanguageManager.TOTAL_WINDOWS).associateWith { nextLang }
        LanguageManager.saveAllSlotLanguages(context, nextLang)
        for (i in 1..10) {
          val idx = i - 1
          slots[idx] = slots[idx].copy(status = "Loading...", isRunning = true)
          webViews[i]?.let { webView ->
            loadUrlWithLanguage(webView, activeUrl, nextLang)
          }
        }
        nextLang
      },
      onSetWindowLanguage = { windowId, lang ->
        slotLanguages = slotLanguages.toMutableMap().apply { put(windowId, lang) }
        LanguageManager.saveSlotLanguage(context, windowId, lang)
        val idx = windowId - 1
        if (idx in slots.indices) {
          slots[idx] = slots[idx].copy(status = "Loading...", isRunning = true)
        }
        webViews[windowId]?.let { webView ->
          loadUrlWithLanguage(webView, activeUrl, lang)
        }
      },
      onApplyLanguageToAllWindows = { lang ->
        activeLanguage = lang
        slotLanguages = (1..LanguageManager.TOTAL_WINDOWS).associateWith { lang }
        LanguageManager.saveAllSlotLanguages(context, lang)
        for (i in 1..10) {
          val idx = i - 1
          slots[idx] = slots[idx].copy(status = "Loading...", isRunning = true)
          webViews[i]?.let { webView ->
            loadUrlWithLanguage(webView, activeUrl, lang)
          }
        }
      },
      onDismiss = { showSettingsDialog = false }
    )
    return
  }

  if (showSiteDialog) {
    WebsiteUrlDialog(
      currentUrl = activeUrl,
      resolvedFbUrl = resolvedFbUrl,
      resolvedLtdUrl = resolvedLtdUrl,
      userAgentMode = userAgentMode,
      onApplyUrl = { url, uaMode ->
        showSiteDialog = false
        val modeTag = if (uaMode == UserAgentMode.DESKTOP) "Windows Mode" else "Mobile"
        applyWebsiteToAllWindows(
          url = url,
          uaMode = uaMode,
          feedback = "Loaded across all 10 windows ($modeTag)"
        )
      },
      onDismiss = { showSiteDialog = false }
    )
  }

  if (showClearConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showClearConfirmDialog = false },
      modifier = Modifier.testTag("clear_confirm_dialog"),
      containerColor = Color(0xFF0F1E36),
      titleContentColor = Color.White,
      textContentColor = Color(0xFFCBD5E1),
      title = {
        Text(
          text = "Clear All Data",
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Text(
          text = "Are you sure you want to permanently clear all app data and storage usage (cookies, cache, history, sessions, and saved files)?"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showClearConfirmDialog = false
            clearAllAppData(context) {
              ProxyManager.disableProxy(context, keepFields = false) { _, _ ->
                scope.launch {
                  currentMode = PageMode.INITIAL_LITE
                  activeUrl = resolvedFbUrl
                  userAgentMode = UserAgentMode.ANDROID
                  proxySettings = ProxySettings()
                  serialNumbers = emptyList()
                  activeLanguage = LanguageManager.DEFAULT_LANGUAGE
                  slotLanguages = (1..LanguageManager.TOTAL_WINDOWS).associateWith {
                    LanguageManager.DEFAULT_LANGUAGE
                  }
                  LanguageManager.clearSlotLanguages(context)
                  NumberListManager.clearNumbers(context)
                  for (i in 1..10) {
                    val idx = i - 1
                    slots[idx] = slots[idx].copy(status = "Loading...", isRunning = false)
                    webViews[i]?.let { webView ->
                      applyUserAgentMode(webView, context, UserAgentMode.ANDROID)
                      clearWebViewData(webView, clearDiskCache = (i == 1))
                      loadUrlWithLanguage(webView, resolvedFbUrl, LanguageManager.DEFAULT_LANGUAGE)
                    }
                  }
                  repository.saveWorkspaceSettings(resolvedFbUrl, UserAgentMode.ANDROID)
                  snackbarHostState.showSnackbar("All app data and storage cleared")
                }
              }
            }
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = KRedLight,
            contentColor = Color.White
          ),
          modifier = Modifier.testTag("clear_confirm_button")
        ) {
          Text("Clear")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showClearConfirmDialog = false },
          colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF94A3B8)),
          modifier = Modifier.testTag("clear_cancel_button")
        ) {
          Text("Cancel")
        }
      }
    )
  }

  Scaffold(
    containerColor = Color(0xFF0B1220),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    modifier = Modifier.fillMaxSize()
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 8.dp, vertical = 8.dp)
      ) {
        if (!isAdmin && userEmail.equals(FirebaseRepository.ADMIN_EMAIL, ignoreCase = true)) {
          Surface(
            color = Color(0xFF78350F).copy(alpha = 0.85f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 8.dp)
              .testTag("admin_verify_banner")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "Verify your email to unlock SX Admin Control.",
                color = Color(0xFFFEF08A),
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
              )
              TextButton(
                onClick = {
                  scope.launch {
                    val user = Firebase.auth.currentUser
                    if (user != null) {
                      runCatching { user.sendEmailVerification().await() }
                        .onSuccess {
                          snackbarHostState.showSnackbar("Verification email sent to $userEmail")
                        }
                        .onFailure {
                          snackbarHostState.showSnackbar("Could not send verification email")
                        }
                    }
                  }
                },
                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFACC15)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.heightIn(min = 48.dp)
              ) {
                Text("Send", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
              TextButton(
                onClick = {
                  scope.launch {
                    val user = Firebase.auth.currentUser
                    if (user != null) {
                      runCatching {
                        user.reload().await()
                        user.getIdToken(true).await()
                      }
                      val verifiedAdmin = repository.checkIsAdmin()
                      isAdmin = verifiedAdmin
                      snackbarHostState.showSnackbar(
                        if (verifiedAdmin) "SX Admin Control unlocked!"
                        else "Email not verified yet. Open the link in your inbox."
                      )
                    }
                  }
                },
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.heightIn(min = 48.dp)
              ) {
                Text("Check", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        if (appConfig.noticeMessage.isNotBlank()) {
          Surface(
            color = Color(0xFF1E3A8A).copy(alpha = 0.85f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 8.dp)
              .testTag("admin_notice_banner")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Notice",
                tint = Color(0xFF93C5FD),
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = appConfig.noticeMessage,
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        // Top Action Bar with 4 buttons
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Settings Button
          DashboardButton(
            text = "Settings",
            icon = Icons.Default.Settings,
            gradient = Brush.horizontalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF2563EB))),
            borderColor = Color(0xFF60A5FA),
            modifier = Modifier.weight(1f).padding(end = 4.dp).testTag("settings_button"),
            onClick = {
              showSettingsDialog = true
            }
          )

          // START / STOP Toggle Button (Smart Continuous Loop)
          DashboardButton(
            text = if (isAutomationRunning) "STOP" else "START",
            icon = if (isAutomationRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
            gradient = if (isAutomationRunning) {
              Brush.horizontalGradient(listOf(Color(0xFF9F1239), Color(0xFFE11D48)))
            } else {
              Brush.horizontalGradient(listOf(Color(0xFF047857), Color(0xFF0D9488)))
            },
            borderColor = if (isAutomationRunning) Color(0xFFFDA4AF) else Color(0xFF5EEAD4),
            textColor = Color.White,
            modifier = Modifier
              .weight(1f)
              .padding(horizontal = 4.dp)
              .testTag(if (isAutomationRunning) "stop_button" else "start_button"),
            onClick = {
              if (isAutomationRunning) {
                automationJob?.cancel()
                automationJob = null
                batchClearJob?.cancel()
                batchClearJob = null
                findBatchCoordinator.cancelBatch()
                syncFindBatchStatus()
                isAutomationRunning = false
                pausedSlotIds.clear()
                slotUserTouchUntilMs.clear()
                for (i in slots.indices) {
                  if (slots[i].status == "Automating...") {
                    slots[i] = slots[i].copy(status = "Stopped", isRunning = false)
                  }
                }
                scope.launch {
                  snackbarHostState.showSnackbar("Automation stopped")
                }
                return@DashboardButton
              }

              if (automationMode == AutomationMode.CREATE_ACCOUNT && automationPassword.isBlank()) {
                scope.launch {
                  snackbarHostState.showSnackbar("Warning: Password is empty. Please configure password in Settings > Set Password.")
                }
              } else if (serialNumbers.isEmpty() && automationMode != AutomationMode.DEFAULT) {
                scope.launch {
                  snackbarHostState.showSnackbar("Warning: Number list is empty. Add numbers in Settings > Add Number.")
                }
              }
              batchClearJob?.cancel()
              batchClearJob = null
              if (automationMode == AutomationMode.FIND_MY_ACCOUNT && serialNumbers.isNotEmpty()) {
                findBatchCoordinator.startBatch(automationMode, serialNumbers)
              } else {
                findBatchCoordinator.cancelBatch()
              }
              syncFindBatchStatus()
              slotLoadingSinceMs.clear()
              val initialLimit = activeWindowCount.coerceIn(1, slots.size)
              for (i in slots.indices) {
                if (i < initialLimit) {
                  slots[i] = slots[i].copy(status = "Automating...", isRunning = true)
                } else {
                  slots[i] = slots[i].copy(status = "Standby", isRunning = false)
                }
              }
              isAutomationRunning = true
              automationJob?.cancel()
              automationJob = scope.launch {
                try {
                  snackbarHostState.showSnackbar(
                    "Automation started (${automationMode.label}) • $initialLimit slots • ${automationDelaySeconds}s delay"
                  )
                  var step = 0
                  var isRotatingProxy = false
                  while (isActive && isAutomationRunning && !findBatchCoordinator.isClearInProgress()) {
                    val delayMs = automationDelaySeconds.coerceIn(1, 10) * 1000L
                    kotlinx.coroutines.delay(delayMs)
                    if (!isActive || !isAutomationRunning || findBatchCoordinator.isClearInProgress()) break
                    step++
                    if (proxySettings.autoRotate && proxySettings.hasRotateSource() && step > 1 && step % 4 == 0 && !isRotatingProxy) {
                      isRotatingProxy = true
                      launch {
                        try {
                          ProxyManager.rotateNextProxy(context, proxySettings) { rotatedOk, rotateMsg, updated ->
                            proxySettings = updated
                            scope.launch { snackbarHostState.showSnackbar(rotateMsg) }
                            if (rotatedOk) {
                              for (i in 1..10) {
                                webViews[i]?.reload()
                              }
                            }
                          }
                        } finally {
                          isRotatingProxy = false
                        }
                      }
                    }
                    val currentNumbers = serialNumbers
                    val currentMode = automationMode
                    val currentPassword = automationPassword
                    val currentIsDesktop = userAgentMode == UserAgentMode.DESKTOP
                    val nowUptime = SystemClock.uptimeMillis()
                    val slotLimit = activeWindowCount.coerceIn(1, slots.size)
                    for (i in 0 until slotLimit) {
                      if (!isActive || !isAutomationRunning || findBatchCoordinator.isClearInProgress()) break
                      val slotId = i + 1
                      if (pausedSlotIds[slotId] == true) continue
                      if (nowUptime < (slotUserTouchUntilMs[slotId] ?: 0L)) continue
                      webViews[slotId]?.let { webView ->
                        val progress = webView.progress
                        val isBusyLoading = if (progress in 1..99) {
                          val startedAt = slotLoadingSinceMs.getOrPut(slotId) { nowUptime }
                          (nowUptime - startedAt) < 12000L
                        } else {
                          slotLoadingSinceMs.remove(slotId)
                          false
                        }
                        if (!isBusyLoading) {
                          val currentStartUrl = activeUrl
                          AutomationManager.executeContinuousAutomation(
                            webView = webView,
                            slotId = slotId,
                            serialNumbers = currentNumbers,
                            automationMode = currentMode,
                            configuredPassword = currentPassword,
                            startUrl = currentStartUrl,
                            isDesktopMode = currentIsDesktop,
                            onNumberCategorized = { num, hasAccount ->
                              val saveResult = NumberListManager.saveFindAccountResult(context, num, hasAccount)
                              if (saveResult.isSuccess) {
                                if (hasAccount) {
                                  accountsFound = NumberListManager.loadAccountsFound(context)
                                } else {
                                  noAccounts = NumberListManager.loadNoAccounts(context)
                                }
                              }
                              if (currentMode == AutomationMode.FIND_MY_ACCOUNT) {
                                val outcome = if (hasAccount) {
                                  FindBatchOutcome.ACCOUNT_FOUND
                                } else {
                                  FindBatchOutcome.NO_ACCOUNT
                                }
                                val batchProgress = findBatchCoordinator.recordAutomationOutcome(
                                  mode = currentMode,
                                  number = num,
                                  outcome = outcome,
                                  resultSaved = saveResult.isSuccess
                                )
                                syncFindBatchStatus()
                                if (batchProgress.shouldTriggerAutoClear) {
                                  automationJob?.cancel()
                                  automationJob = null
                                  isAutomationRunning = false
                                  pausedSlotIds.clear()
                                  slotUserTouchUntilMs.clear()
                                  batchClearJob?.cancel()
                                  batchClearJob = scope.launch {
                                    try {
                                      for (slotIdx in slots.indices) {
                                        slots[slotIdx] = slots[slotIdx].copy(
                                          status = "Clearing...",
                                          isRunning = false
                                        )
                                      }
                                      val targetWebViews = (1..10).mapNotNull { webViews[it] }
                                      val targetUrl = activeUrl
                                      val result = runFindBatchClearAndReload(
                                        coordinator = findBatchCoordinator,
                                        clearAction = {
                                          clearWebsiteSessions(
                                            webViews = targetWebViews,
                                            clearCache = false
                                          )
                                        },
                                        activeWindowCount = activeWindowCount,
                                        reloadWindow = { reloadSlotId ->
                                          val reloadIdx = reloadSlotId - 1
                                          if (reloadIdx in slots.indices) {
                                            slots[reloadIdx] = slots[reloadIdx].copy(
                                              status = "Loading...",
                                              isRunning = false
                                            )
                                          }
                                          webViews[reloadSlotId]?.let { wv ->
                                            loadUrlWithLanguage(
                                              wv,
                                              targetUrl,
                                              slotLanguages[reloadSlotId] ?: activeLanguage
                                            )
                                          }
                                        },
                                        onStateChanged = { syncFindBatchStatus() }
                                      )
                                      if (!isActive) return@launch
                                      if (result.isFailure) {
                                        for (slotIdx in slots.indices) {
                                          slots[slotIdx] = slots[slotIdx].copy(
                                            status = "Stopped",
                                            isRunning = false
                                          )
                                        }
                                        snackbarHostState.showSnackbar("Session clear failed")
                                      } else {
                                        snackbarHostState.showSnackbar(
                                          "All numbers checked • Website sessions cleared"
                                        )
                                      }
                                    } catch (e: CancellationException) {
                                      throw e
                                    } catch (_: Throwable) {
                                      findBatchCoordinator.markClearFailed()
                                      syncFindBatchStatus()
                                      snackbarHostState.showSnackbar("Session clear failed")
                                    } finally {
                                      batchClearJob = null
                                    }
                                  }
                                }
                              }
                            },
                            onNumberConsumed = { consumedNum ->
                              val updatedList = serialNumbers.filterNot { it == consumedNum }
                              if (updatedList.size != serialNumbers.size) {
                                serialNumbers = updatedList
                                NumberListManager.saveNumbers(context, updatedList)
                              }
                            }
                          )
                        }
                      }
                    }
                  }
                } finally {
                  isAutomationRunning = false
                  automationJob = null
                }
              }
            }
          )

          // Website URL & Desktop/Mobile Selector Button (right after START)
          DashboardButton(
            text = currentMode.buttonLabel,
            icon = if (userAgentMode == UserAgentMode.DESKTOP) Icons.Default.DesktopWindows else Icons.Default.Language,
            gradient = Brush.horizontalGradient(listOf(KRedDark, KRedLight)),
            borderColor = Color(0xFFFCA5A5),
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp).testTag("lite_button"),
            onClick = {
              showSiteDialog = true
            }
          )

          // Clear Button
          DashboardButton(
            text = "Clear",
            icon = Icons.Default.Delete,
            gradient = Brush.horizontalGradient(listOf(KRedDark, KRedLight)),
            borderColor = Color(0xFFFCA5A5),
            modifier = Modifier.weight(1f).padding(start = 4.dp).testTag("clear_button"),
            onClick = {
              automationJob?.cancel()
              automationJob = null
              batchClearJob?.cancel()
              batchClearJob = null
              findBatchCoordinator.cancelBatch()
              syncFindBatchStatus()
              isAutomationRunning = false
              pausedSlotIds.clear()
              slotUserTouchUntilMs.clear()
              clearReloadJob?.cancel()
              clearReloadJob = null

              for (i in 1..10) {
                val idx = i - 1
                if (idx in slots.indices) {
                  slots[idx] = slots[idx].copy(status = "Clearing...", isRunning = false)
                }
              }

              clearAllWindowsSessions(webViews.values.toList()) {
                clearReloadJob = scope.launch {
                  val target = activeUrl
                  val activeLimit = activeWindowCount.coerceIn(1, 10)
                  val orderedSlots = (1..activeLimit).toList() + ((activeLimit + 1)..10).toList()

                  for ((orderIdx, slotId) in orderedSlots.withIndex()) {
                    if (!isActive) break
                    val idx = slotId - 1
                    if (idx in slots.indices) {
                      slots[idx] = slots[idx].copy(status = "Loading...", isRunning = false)
                    }
                    webViews[slotId]?.let { webView ->
                      loadUrlWithLanguage(webView, target, slotLanguages[slotId] ?: activeLanguage)
                    }
                    // Tiny stagger keeps active windows fast and avoids saturating proxy/DNS/TLS
                    if (orderIdx < orderedSlots.lastIndex) {
                      kotlinx.coroutines.delay(if (slotId <= activeLimit) 60L else 120L)
                    }
                  }
                  snackbarHostState.showSnackbar("All 10 windows sessions cleared • Reloading fast")
                }
              }
            }
          )
        }

        if (automationMode == AutomationMode.FIND_MY_ACCOUNT && findBatchStatusText.isNotBlank()) {
          val (statusBg, statusAccent, statusIcon) = when (findBatchUiState) {
            FindBatchUiState.CLEAR_FAILED -> Triple(
              Color(0xFF7F1D1D).copy(alpha = 0.88f),
              Color(0xFFFCA5A5),
              Icons.Default.ErrorOutline
            )
            FindBatchUiState.CLEARED -> Triple(
              Color(0xFF064E3B).copy(alpha = 0.88f),
              Color(0xFF6EE7B7),
              Icons.Default.CheckCircle
            )
            else -> Triple(
              Color(0xFF1E293B).copy(alpha = 0.92f),
              Color(0xFF93C5FD),
              Icons.Default.Sync
            )
          }
          Surface(
            color = statusBg,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 8.dp)
              .testTag("find_batch_status_bar")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = statusIcon,
                contentDescription = "Find My Account batch status",
                tint = statusAccent,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = findBatchStatusText,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        // 2-column Grid of 10 live WebView slots (kept alive together so all 10 load simultaneously)
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .testTag("slots_grid"),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          val rows = slots.chunked(2)
          rows.forEach { rowSlots ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              rowSlots.forEach { slot ->
                val isExpanded = expandedSlotId == slot.id
                Box(modifier = Modifier.weight(1f)) {
                  SlotCard(
                    slot = slot,
                    isExpanded = isExpanded,
                    proxyReady = proxyReady,
                    provideWebView = { getOrCreateWebView(slot.id) },
                    onRefresh = {
                      val idx = slot.id - 1
                      if (idx in slots.indices) {
                        slots[idx] = slots[idx].copy(status = "Loading...", isRunning = true)
                      }
                      webViews[slot.id]?.reload()
                    },
                    onPlay = {
                      val idx = slot.id - 1
                      if (idx in slots.indices) {
                        val current = slots[idx]
                        val newRunning = !current.isRunning
                        if (isAutomationRunning) {
                          pausedSlotIds[slot.id] = !newRunning
                        }
                        val newStatus = when {
                          isAutomationRunning && !newRunning -> "Paused"
                          isAutomationRunning && newRunning -> "Automating..."
                          newRunning -> "Running"
                          else -> "Idle"
                        }
                        slots[idx] = current.copy(status = newStatus, isRunning = newRunning)
                        scope.launch { snackbarHostState.showSnackbar("Slot #${slot.id} $newStatus") }
                      }
                    },
                    onExpand = {
                      if (proxyReady) {
                        getOrCreateWebView(slot.id)
                        expandedSlotId = slot.id
                      }
                    }
                  )
                }
              }
              if (rowSlots.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      // Full-screen interactive view for any expanded slot WebView
      val activeExpandedId = expandedSlotId
      if (activeExpandedId != null) {
        val activeSlot = slots.firstOrNull { it.id == activeExpandedId }
        val activeWebView = webViews[activeExpandedId]
        if (activeSlot != null && activeWebView != null) {
          val isSlotPaused = pausedSlotIds[activeSlot.id] == true
          ExpandedSlotOverlay(
            slot = activeSlot,
            webView = activeWebView,
            isAutomationRunning = isAutomationRunning,
            isSlotPaused = isSlotPaused,
            onToggleSlotPause = {
              val nextPaused = !isSlotPaused
              pausedSlotIds[activeSlot.id] = nextPaused
              val idx = activeSlot.id - 1
              if (idx in slots.indices && isAutomationRunning) {
                slots[idx] = slots[idx].copy(
                  status = if (nextPaused) "Manual" else "Automating...",
                  isRunning = !nextPaused
                )
              }
            },
            onBack = {
              if (activeWebView.canGoBack()) {
                activeWebView.goBack()
              } else {
                expandedSlotId = null
              }
            },
            onRefresh = {
              val idx = activeSlot.id - 1
              if (idx in slots.indices) {
                slots[idx] = slots[idx].copy(status = "Loading...", isRunning = true)
              }
              activeWebView.reload()
            },
            onClose = {
              expandedSlotId = null
            }
          )
        }
      }
    }
  }
}

@Composable
fun WebsiteUrlDialog(
  currentUrl: String,
  resolvedFbUrl: String,
  resolvedLtdUrl: String,
  userAgentMode: UserAgentMode,
  onApplyUrl: (String, UserAgentMode) -> Unit,
  onDismiss: () -> Unit
) {
  var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }
  var selectedUa by remember(userAgentMode) { mutableStateOf(userAgentMode) }
  var urlError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("website_url_dialog"),
    containerColor = Color(0xFF0F1E36),
    titleContentColor = Color.White,
    textContentColor = Color(0xFFCBD5E1),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Language,
          contentDescription = null,
          tint = Color(0xFF38BDF8),
          modifier = Modifier.size(22.dp)
        )
        Text(
          text = "Website & View",
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "Choose a website URL for all 10 windows and switch between Mobile or Windows Desktop view.",
          color = Color(0xFFCBD5E1),
          fontSize = 12.sp,
          lineHeight = 16.sp
        )

        // View mode switch: Mobile vs Desktop Windows
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          val isMobile = selectedUa != UserAgentMode.DESKTOP
          val isDesktop = selectedUa == UserAgentMode.DESKTOP

          Surface(
            color = if (isMobile) Color(0xFF1D4ED8) else Color(0xFF162744),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (isMobile) Color(0xFF7DD3FC) else Color(0xFF334155)),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { selectedUa = UserAgentMode.ANDROID }
              .testTag("site_dialog_mobile_button")
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
              Icon(
                imageVector = Icons.Default.PhoneAndroid,
                contentDescription = "Mobile View",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Mobile",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }
          }

          Surface(
            color = if (isDesktop) Color(0xFF047857) else Color(0xFF162744),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (isDesktop) Color(0xFF6EE7B7) else Color(0xFF334155)),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { selectedUa = UserAgentMode.DESKTOP }
              .testTag("site_dialog_desktop_button")
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
              Icon(
                imageVector = Icons.Default.DesktopWindows,
                contentDescription = "Desktop Windows View",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Desktop",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }
          }
        }

        // Quick preset buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          OutlinedButton(
            onClick = {
              urlInput = resolvedFbUrl
              urlError = null
              onApplyUrl(resolvedFbUrl, selectedUa)
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF60A5FA)),
            contentPadding = PaddingValues(horizontal = 6.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("site_preset_fb_button")
          ) {
            Text("FB", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF93C5FD), maxLines = 1)
          }

          OutlinedButton(
            onClick = {
              urlInput = resolvedLtdUrl
              urlError = null
              onApplyUrl(resolvedLtdUrl, selectedUa)
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
            contentPadding = PaddingValues(horizontal = 6.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("site_preset_ltd_button")
          ) {
            Text("Ltd", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFCA5A5), maxLines = 1)
          }

          OutlinedButton(
            onClick = {
              urlInput = URL_DESKTOP_FB
              selectedUa = UserAgentMode.DESKTOP
              urlError = null
              onApplyUrl(URL_DESKTOP_FB, UserAgentMode.DESKTOP)
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF34D399)),
            contentPadding = PaddingValues(horizontal = 6.dp),
            modifier = Modifier
              .weight(1.3f)
              .height(48.dp)
              .testTag("site_preset_desktop_fb_button")
          ) {
            Text("www.FB", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6EE7B7), maxLines = 1)
          }
        }

        OutlinedTextField(
          value = urlInput,
          onValueChange = {
            urlInput = it
            if (urlError != null) urlError = null
          },
          label = { Text("Custom Website URL", color = Color(0xFF93C5FD)) },
          placeholder = { Text("https://example.com", color = Color(0xFF64748B)) },
          singleLine = true,
          isError = urlError != null,
          supportingText = urlError?.let { msg ->
            { Text(text = msg, color = Color(0xFFFCA5A5)) }
          },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Color(0xFF38BDF8),
            unfocusedBorderColor = Color(0xFF334155),
            cursorColor = Color(0xFF38BDF8),
            focusedContainerColor = Color(0xFF070D19),
            unfocusedContainerColor = Color(0xFF070D19)
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("site_dialog_url_input")
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val normalized = normalizeHttpUrl(urlInput)
          if (normalized == null) {
            urlError = "Please enter a valid http/https URL"
          } else {
            urlError = null
            onApplyUrl(normalized, selectedUa)
          }
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = Color(0xFF0284C7),
          contentColor = Color.White
        ),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("site_dialog_apply_button")
      ) {
        Text("Load URL", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF94A3B8)),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("site_dialog_cancel_button")
      ) {
        Text("Cancel")
      }
    }
  )
}

val KRedDark = Color(0xFFB91C1C)
val KRedLight = Color(0xFFEF4444)

@Composable
fun DashboardButton(
  text: String,
  icon: ImageVector,
  gradient: Brush,
  borderColor: Color,
  textColor: Color = Color.White,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Surface(
    modifier = modifier
      .height(48.dp)
      .shadow(6.dp, RoundedCornerShape(24.dp))
      .clip(RoundedCornerShape(24.dp))
      .border(1.5.dp, borderColor, RoundedCornerShape(24.dp))
      .clickable(onClick = onClick),
    color = Color.Transparent
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(gradient),
      contentAlignment = Alignment.Center
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 6.dp)
      ) {
        Icon(
          imageVector = icon,
          contentDescription = text,
          tint = textColor,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = text,
          color = textColor,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
fun SlotCard(
  slot: SlotState,
  isExpanded: Boolean,
  proxyReady: Boolean,
  provideWebView: () -> WebView,
  onRefresh: () -> Unit,
  onPlay: () -> Unit,
  onExpand: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .height(190.dp)
      .testTag("slot_card_${slot.id}"),
    shape = RoundedCornerShape(8.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxSize()
    ) {
      // Dark Header Bar (also acts as a drag handle to scroll the 10-window grid)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFF0F1E36))
          .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Left: Indicator + #X Status
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(if (slot.isRunning) Color(0xFF22C55E) else Color(0xFF94A3B8))
          )
          Text(
            text = "#${slot.id} ${slot.status}",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        // Right: 3 Action Icons
        Row(
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Refresh Icon Button
          Box(
            modifier = Modifier
              .size(32.dp)
              .clickable(onClick = onRefresh)
              .testTag("slot_${slot.id}_refresh"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = "Refresh",
              tint = Color(0xFF38BDF8),
              modifier = Modifier.size(16.dp)
            )
          }

          // Play Icon Button
          Box(
            modifier = Modifier
              .size(32.dp)
              .clickable(onClick = onPlay)
              .testTag("slot_${slot.id}_play"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.PlayArrow,
              contentDescription = "Play",
              tint = Color(0xFFFBBE24),
              modifier = Modifier.size(18.dp)
            )
          }

          // Expand / Zoom Icon Button
          Box(
            modifier = Modifier
              .size(32.dp)
              .clickable(onClick = onExpand)
              .testTag("slot_${slot.id}_search"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.ZoomIn,
              contentDescription = "Expand Window",
              tint = Color(0xFF94A3B8),
              modifier = Modifier.size(17.dp)
            )
          }
        }
      }

      // Live WebView window
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .background(Color.White),
        contentAlignment = Alignment.Center
      ) {
        if (!proxyReady) {
          Text(
            text = "Applying proxy...",
            color = Color(0xFF64748B),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
        } else if (isExpanded) {
          Text(
            text = "Open in full view",
            color = Color(0xFF64748B),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
        } else {
          key(slot.id) {
            AndroidView(
              modifier = Modifier
                .fillMaxSize()
                .testTag("slot_${slot.id}_webview"),
              factory = {
                detachFromParent(provideWebView())
              },
              update = { view ->
                view.isEnabled = true
                view.isVerticalScrollBarEnabled = true
                view.isHorizontalScrollBarEnabled = true
              }
            )
          }
        }
      }
    }
  }
}

@Composable
fun ExpandedSlotOverlay(
  slot: SlotState,
  webView: WebView,
  isAutomationRunning: Boolean = false,
  isSlotPaused: Boolean = false,
  onToggleSlotPause: () -> Unit = {},
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onClose: () -> Unit
) {
  BackHandler(onBack = onClose)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0B1220))
      .imePadding()
      .testTag("expanded_slot_overlay")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(Color(0xFF0F1E36))
        .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("expanded_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White
          )
        }
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (isSlotPaused) Color(0xFFFACC15) else if (slot.isRunning) Color(0xFF22C55E) else Color(0xFF94A3B8))
        )
        Text(
          text = "#${slot.id} ${slot.status}",
          color = Color.White,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        if (isAutomationRunning) {
          IconButton(
            onClick = onToggleSlotPause,
            modifier = Modifier.testTag("expanded_pause_auto_button")
          ) {
            Icon(
              imageVector = if (isSlotPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
              contentDescription = if (isSlotPaused) "Resume Automation" else "Pause for Manual Control",
              tint = if (isSlotPaused) Color(0xFF22C55E) else Color(0xFFFACC15)
            )
          }
        }
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.testTag("expanded_refresh_button")
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Refresh",
            tint = Color(0xFF38BDF8)
          )
        }
        IconButton(
          onClick = onClose,
          modifier = Modifier.testTag("expanded_close_button")
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close",
            tint = Color.White
          )
        }
      }
    }

    key(slot.id) {
      AndroidView(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .background(Color.White)
          .testTag("expanded_slot_webview"),
        factory = {
          detachFromParent(webView)
        },
        update = { view ->
          view.isEnabled = true
          view.isVerticalScrollBarEnabled = true
          view.isHorizontalScrollBarEnabled = true
        }
      )
    }
  }
}

@Composable
private fun StatusOverlayScreen(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  message: String,
  userEmail: String,
  onSignOut: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0B1220))
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      color = Color(0xFF0F1E36),
      shape = RoundedCornerShape(20.dp),
      shadowElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = iconTint,
          modifier = Modifier.size(56.dp)
        )
        Text(
          text = title,
          color = Color.White,
          fontSize = 24.sp,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center
        )
        Text(
          text = message,
          color = Color(0xFFCBD5E1),
          fontSize = 14.sp,
          textAlign = TextAlign.Center
        )
        if (userEmail.isNotBlank()) {
          Text(
            text = userEmail,
            color = Color(0xFF94A3B8),
            fontSize = 12.sp,
            textAlign = TextAlign.Center
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Button(
          onClick = onSignOut,
          colors = ButtonDefaults.buttonColors(
            containerColor = KRedDark,
            contentColor = Color.White
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("status_sign_out_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = "Sign Out",
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Sign Out", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}
