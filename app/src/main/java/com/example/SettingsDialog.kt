package com.example

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsDialog(
  userAgentMode: UserAgentMode,
  currentUrl: String,
  proxySettings: ProxySettings,
  isProxySupported: Boolean,
  serialNumbers: List<String>,
  onSelectUserAgent: (UserAgentMode) -> Unit,
  onLoadCustomUrl: (String) -> Unit,
  onApplyProxy: (ProxySettings, (String?) -> Unit) -> Unit,
  onDisableProxy: () -> Unit,
  onToggleAutoRotate: (Boolean) -> Unit = {},
  onSaveNumbers: (List<String>) -> Unit,
  onClearNumbers: () -> Unit,
  userEmail: String = "",
  numbersFeatureEnabled: Boolean = true,
  proxyFeatureEnabled: Boolean = true,
  customUrlFeatureEnabled: Boolean = true,
  isAdmin: Boolean = false,
  onOpenAdminControl: () -> Unit = {},
  onSignOut: () -> Unit = {},
  activeLanguage: AppLanguage = LanguageManager.DEFAULT_LANGUAGE,
  slotLanguages: Map<Int, AppLanguage> = emptyMap(),
  onRandomizeLanguage: () -> AppLanguage = { activeLanguage },
  onSetWindowLanguage: (Int, AppLanguage) -> Unit = { _, _ -> },
  onApplyLanguageToAllWindows: (AppLanguage) -> Unit = {},
  onSetPasswordOverride: (suspend (String) -> Result<String>)? = null,
  automationPassword: String = "",
  onSaveAutomationPassword: (String) -> Unit = {},
  automationMode: AutomationMode = AutomationMode.FIND_MY_ACCOUNT,
  onSelectAutomationMode: (AutomationMode) -> Unit = {},
  automationDelaySeconds: Int = DEFAULT_AUTOMATION_DELAY_SECONDS,
  onSelectAutomationDelay: (Int) -> Unit = {},
  activeWindowCount: Int = DEFAULT_ACTIVE_WINDOW_COUNT,
  onSelectActiveWindowCount: (Int) -> Unit = {},
  accountsFound: List<String> = emptyList(),
  noAccounts: List<String> = emptyList(),
  onExportAccountsFound: (Uri) -> Unit = {},
  onExportNoAccounts: (Uri) -> Unit = {},
  onClearResults: () -> Unit = {},
  isAutomationRunning: Boolean = false,
  pageModeLabel: String = "FB (m.fb)",
  onToggleStartStop: (() -> Unit)? = null,
  onOpenSiteDialog: (() -> Unit)? = null,
  onQuickClear: (() -> Unit)? = null,
  onDismiss: () -> Unit
) {
  BackHandler(onBack = onDismiss)

  val context = LocalContext.current

  var activeMainTab by remember { mutableStateOf(ControlMainTab.SETTINGS) }
  var activeSubTab by remember { mutableStateOf(SettingsSubTab.MODE) }

  LaunchedEffect(numbersFeatureEnabled, proxyFeatureEnabled) {
    if (!numbersFeatureEnabled && activeMainTab == ControlMainTab.NUMBERS) {
      activeMainTab = ControlMainTab.SETTINGS
    }
    if (!proxyFeatureEnabled && activeSubTab == SettingsSubTab.PROXY) {
      activeSubTab = SettingsSubTab.MODE
    }
  }

  var customUrlInput by remember(currentUrl) { mutableStateOf(currentUrl) }
  var urlError by remember { mutableStateOf<String?>(null) }
  var showFindAccountFilesDialog by remember { mutableStateOf(false) }
  var selectedDelaySeconds by remember(automationDelaySeconds) { mutableStateOf(automationDelaySeconds) }
  var selectedActiveWindows by remember(activeWindowCount) { mutableStateOf(activeWindowCount) }
  var selectedLanguageWindow by remember { mutableStateOf(1) }
  var languageStatus by remember { mutableStateOf<String?>(null) }
  var passwordNewInput by remember { mutableStateOf("") }
  var passwordConfirmInput by remember { mutableStateOf("") }
  var passwordStatus by remember { mutableStateOf<String?>(null) }
  var passwordError by remember { mutableStateOf<String?>(null) }
  var resultsStatus by remember { mutableStateOf<String?>(null) }

  var proxyProtocol by remember(proxySettings) { mutableStateOf(proxySettings.protocol) }
  var proxyHost by remember(proxySettings) { mutableStateOf(proxySettings.host) }
  var proxyPort by remember(proxySettings) { mutableStateOf(proxySettings.port?.toString() ?: "") }
  var proxyUsername by remember(proxySettings) { mutableStateOf(proxySettings.username) }
  var proxyPassword by remember(proxySettings) { mutableStateOf(proxySettings.password) }
  var proxyAutoRotate by remember(proxySettings) { mutableStateOf(proxySettings.autoRotate) }
  var proxyRotateUrl by remember(proxySettings) { mutableStateOf(proxySettings.rotateApiUrl) }
  var proxyPoolRaw by remember(proxySettings) { mutableStateOf(proxySettings.proxyPoolRaw) }
  var isApplyingProxy by remember { mutableStateOf(false) }
  var proxyError by remember { mutableStateOf<String?>(null) }

  var numbersInput by remember(serialNumbers) {
    mutableStateOf(serialNumbers.joinToString("\n"))
  }
  var numbersStatus by remember { mutableStateOf<String?>(null) }
  var numbersError by remember { mutableStateOf<String?>(null) }

  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      val result = NumberListManager.readNumbersFromUri(context, uri)
      result.onSuccess { imported ->
        if (imported.isEmpty()) {
          numbersError = "No numbers found in the selected file"
          numbersStatus = null
        } else {
          val existing = NumberListManager.parseSerialNumbers(numbersInput)
          val merged = existing + imported
          numbersInput = merged.joinToString("\n")
          numbersError = null
          numbersStatus = "Imported ${imported.size} numbers (Total: ${merged.size})"
          onSaveNumbers(merged)
        }
      }.onFailure { error ->
        numbersError = error.message ?: "Failed to read file"
        numbersStatus = null
      }
    }
  }

  var pendingExportType by remember { mutableStateOf<String?>(null) }
  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain")
  ) { uri ->
    if (uri != null) {
      val type = pendingExportType
      if (type == "found") {
        onExportAccountsFound(uri)
        resultsStatus = "Exported $FILE_ACCOUNTS_FOUND (${accountsFound.size} numbers)"
      } else if (type == "no_account") {
        onExportNoAccounts(uri)
        resultsStatus = "Exported $FILE_NO_ACCOUNTS (${noAccounts.size} numbers)"
      }
    }
    pendingExportType = null
  }

  if (showFindAccountFilesDialog) {
    FindAccountFilesModalDialog(
      accountsFound = accountsFound,
      noAccounts = noAccounts,
      onDownloadAccountsFound = {
        pendingExportType = "found"
        exportLauncher.launch(FILE_ACCOUNTS_FOUND)
      },
      onDownloadNoAccounts = {
        pendingExportType = "no_account"
        exportLauncher.launch(FILE_NO_ACCOUNTS)
      },
      onClearResults = {
        resultsStatus = "Result files cleared"
        onClearResults()
      },
      onDismiss = { showFindAccountFilesDialog = false }
    )
  }

  val isDesktopMode = userAgentMode == UserAgentMode.DESKTOP
  val lightFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = LightInkPrimary,
    unfocusedTextColor = LightInkPrimary,
    focusedBorderColor = AccentBlue,
    unfocusedBorderColor = Color(0xFFCBD5E1),
    cursorColor = AccentBlue,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color(0xFFF8FAFC)
  )

  val availableSubTabs = remember(proxyFeatureEnabled) {
    buildList {
      add(SettingsSubTab.MODE)
      add(SettingsSubTab.WINDOWS)
      if (proxyFeatureEnabled) add(SettingsSubTab.PROXY)
      add(SettingsSubTab.PASSWORD)
    }
  }

  // Dimmed backdrop over the 10-slot WebView grid + floating Control Settings window
  Box(
    modifier = Modifier
      .fillMaxSize()
      .testTag("settings_dialog"),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.68f))
        .pointerInput(Unit) {}
    )
    Surface(
      color = DarkOuterSurface,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, DarkOuterBorder),
      shadowElevation = 18.dp,
      modifier = Modifier
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 10.dp, vertical = 10.dp)
        .fillMaxSize()
        .widthIn(max = 600.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // 1. Header Bar: "Control Settings" + START/STOP + Close
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Control Settings",
              color = Color(0xFF38BDF8),
              fontFamily = SettingsDisplayFont,
              fontSize = 19.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (isAdmin) {
              Text(
                text = "ADMIN SESSION",
                color = Color(0xFFFACC15),
                fontFamily = SettingsDisplayFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
              )
            }
          }

          if (onToggleStartStop != null) {
            Button(
              onClick = onToggleStartStop,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isAutomationRunning) AccentRose else Color(0xFF10B981),
                contentColor = Color.White
              ),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("settings_quick_start_stop_button")
            ) {
              Icon(
                imageVector = if (isAutomationRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = if (isAutomationRunning) "Stop Automation" else "Start Automation",
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (isAutomationRunning) "STOP" else "START ${selectedActiveWindows}X",
                fontFamily = SettingsButtonFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(Color(0xFF132038))
              .testTag("settings_close_button")
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close Settings",
              tint = Color(0xFFCBD5E1),
              modifier = Modifier.size(22.dp)
            )
          }
        }

        // 2. Primary Tab Row: Settings | Numbers | Results | Account
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          ControlMainTabPill(
            label = "Settings",
            selected = activeMainTab == ControlMainTab.SETTINGS,
            testTag = "settings_tab_settings",
            onClick = { activeMainTab = ControlMainTab.SETTINGS },
            modifier = Modifier.weight(1f)
          )
          if (numbersFeatureEnabled) {
            ControlMainTabPill(
              label = "Numbers (${serialNumbers.size})",
              selected = activeMainTab == ControlMainTab.NUMBERS,
              testTag = "settings_tab_numbers",
              onClick = { activeMainTab = ControlMainTab.NUMBERS },
              modifier = Modifier.weight(1.1f)
            )
          }
          ControlMainTabPill(
            label = "Results (${accountsFound.size + noAccounts.size})",
            selected = activeMainTab == ControlMainTab.RESULTS,
            testTag = "settings_tab_results",
            onClick = { activeMainTab = ControlMainTab.RESULTS },
            modifier = Modifier.weight(1.05f)
          )
          ControlMainTabPill(
            label = "Account",
            selected = activeMainTab == ControlMainTab.ACCOUNT,
            testTag = "settings_tab_account",
            onClick = { activeMainTab = ControlMainTab.ACCOUNT },
            modifier = Modifier.weight(0.95f)
          )
        }

        // 3. Quick Status Badges Row
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          item {
            DarkQuickBadge(
              text = if (isAutomationRunning) "RUNNING" else "STANDBY",
              textColor = if (isAutomationRunning) Color(0xFF6EE7B7) else Color(0xFFFBBF24),
              containerColor = if (isAutomationRunning) Color(0xFF064E3B).copy(alpha = 0.65f) else Color(0xFF451A03).copy(alpha = 0.55f),
              borderColor = if (isAutomationRunning) Color(0xFF10B981) else Color(0xFFB45309)
            )
          }
          item {
            DarkQuickBadge(
              text = pageModeLabel,
              textColor = Color(0xFFFDA4AF),
              containerColor = Color(0xFF4C0519).copy(alpha = 0.55f),
              borderColor = Color(0xFFBE123C),
              testTag = "settings_quick_site_badge",
              onClick = onOpenSiteDialog
            )
          }
          item {
            DarkQuickBadge(
              text = "${if (isDesktopMode) "Win" else "Mob"} • ${if (proxySettings.enabled) "Proxy" else "Direct"}",
              textColor = Color(0xFF6EE7B7),
              containerColor = Color(0xFF064E3B).copy(alpha = 0.45f),
              borderColor = Color(0xFF047857),
              testTag = "settings_quick_view_proxy_badge",
              onClick = {
                activeMainTab = ControlMainTab.SETTINGS
                activeSubTab = if (activeSubTab == SettingsSubTab.WINDOWS && proxyFeatureEnabled) {
                  SettingsSubTab.PROXY
                } else {
                  SettingsSubTab.WINDOWS
                }
              }
            )
          }
          if (onQuickClear != null) {
            item {
              DarkQuickBadge(
                text = "Clear All",
                textColor = Color(0xFFFCA5A5),
                containerColor = Color(0xFF450A0A).copy(alpha = 0.65f),
                borderColor = Color(0xFFDC2626),
                testTag = "settings_quick_clear_button",
                onClick = onQuickClear
              )
            }
          }
        }

        // 4. Clean Light/White Inner Content Panel
        Surface(
          color = LightCanvasBg,
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            // Summary chip strip
            LazyRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              item {
                LightSummaryChip(
                  text = automationMode.label,
                  textColor = AccentEmerald,
                  containerColor = Color(0xFFECFDF5),
                  borderColor = Color(0xFFA7F3D0)
                )
              }
              item {
                LightSummaryChip(
                  text = if (isDesktopMode) "Windows View" else "Mobile View",
                  textColor = AccentRose,
                  containerColor = Color(0xFFFFF1F2),
                  borderColor = Color(0xFFFECDD3)
                )
              }
              item {
                LightSummaryChip(
                  text = "${selectedActiveWindows}x Windows • ${selectedDelaySeconds}s",
                  textColor = LightInkPrimary,
                  containerColor = Color.White,
                  borderColor = LightCardBorder
                )
              }
              item {
                LightSummaryChip(
                  text = "Proxy: ${if (proxySettings.enabled) "ON" else "Direct"}",
                  textColor = LightInkPrimary,
                  containerColor = Color.White,
                  borderColor = LightCardBorder
                )
              }
            }

            // Sub-tab switcher when inside Settings tab
            if (activeMainTab == ControlMainTab.SETTINGS) {
              Surface(
                color = Color(0xFFE2E8F0).copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  availableSubTabs.forEach { subTab ->
                    val isSelected = activeSubTab == subTab
                    val subIcon = when (subTab) {
                      SettingsSubTab.MODE -> Icons.Default.AutoAwesome
                      SettingsSubTab.WINDOWS -> Icons.Default.Tune
                      SettingsSubTab.PROXY -> Icons.Default.Security
                      SettingsSubTab.PASSWORD -> Icons.Default.Key
                    }
                    Surface(
                      color = if (isSelected) Color.White else Color.Transparent,
                      shape = RoundedCornerShape(10.dp),
                      shadowElevation = if (isSelected) 2.dp else 0.dp,
                      modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { activeSubTab = subTab }
                        .testTag("settings_subtab_${subTab.tag}")
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                      ) {
                        Icon(
                          imageVector = subIcon,
                          contentDescription = null,
                          tint = if (isSelected) AccentBlue else LightInkMuted,
                          modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                          text = subTab.label,
                          color = if (isSelected) LightInkPrimary else LightInkSecondary,
                          fontFamily = SettingsButtonFont,
                          fontSize = 11.sp,
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }
                  }
                }
              }
            }

            // Scrollable Inner Tab Content
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              when (activeMainTab) {
                ControlMainTab.SETTINGS -> {
                  when (activeSubTab) {
                    SettingsSubTab.MODE -> {
                      SettingsModeSubTab(
                        automationMode = automationMode,
                        selectedDelaySeconds = selectedDelaySeconds,
                        selectedActiveWindows = selectedActiveWindows,
                        onSelectAutomationMode = onSelectAutomationMode,
                        onSelectDelay = { seconds ->
                          selectedDelaySeconds = seconds
                          onSelectAutomationDelay(seconds)
                        },
                        onSelectActiveWindows = { count ->
                          selectedActiveWindows = count
                          onSelectActiveWindowCount(count)
                        }
                      )
                    }
                    SettingsSubTab.WINDOWS -> {
                      SettingsWindowsSubTab(
                        isDesktopMode = isDesktopMode,
                        activeLanguage = activeLanguage,
                        slotLanguages = slotLanguages,
                        languageStatus = languageStatus,
                        selectedWindow = selectedLanguageWindow,
                        onSelectWindow = { selectedLanguageWindow = it },
                        fieldColors = lightFieldColors,
                        onSelectUserAgent = onSelectUserAgent,
                        onRandomizeLanguage = {
                          val nextLang = onRandomizeLanguage()
                          languageStatus = "All 10 windows switched to ${nextLang.name} (${nextLang.shortCode})"
                        },
                        onSetWindowLanguage = onSetWindowLanguage,
                        onApplyLanguageToAllWindows = onApplyLanguageToAllWindows
                      )
                    }
                    SettingsSubTab.PROXY -> {
                      if (proxyFeatureEnabled) {
                        SettingsProxySubTab(
                          proxySettings = proxySettings,
                          isProxySupported = isProxySupported,
                          proxyProtocol = proxyProtocol,
                          proxyHost = proxyHost,
                          proxyPort = proxyPort,
                          proxyUsername = proxyUsername,
                          proxyPassword = proxyPassword,
                          proxyAutoRotate = proxyAutoRotate,
                          proxyRotateUrl = proxyRotateUrl,
                          proxyPoolRaw = proxyPoolRaw,
                          isApplyingProxy = isApplyingProxy,
                          proxyError = proxyError,
                          fieldColors = lightFieldColors,
                          onProtocolChange = { proxyProtocol = it },
                          onHostChange = { input ->
                            val parsed = tryParseProxyString(input, proxyProtocol)
                            if (parsed != null) {
                              proxyProtocol = parsed.protocol
                              proxyHost = parsed.host
                              proxyPort = parsed.port?.toString() ?: ""
                              if (parsed.username.isNotEmpty()) proxyUsername = parsed.username
                              if (parsed.password.isNotEmpty()) proxyPassword = parsed.password
                            } else {
                              proxyHost = input
                            }
                            if (proxyError != null) proxyError = null
                          },
                          onPortChange = { input ->
                            proxyPort = input.filter { it.isDigit() }.take(5)
                            if (proxyError != null) proxyError = null
                          },
                          onUsernameChange = { proxyUsername = it },
                          onPasswordChange = { proxyPassword = it },
                          onPoolChange = {
                            proxyPoolRaw = it
                            if (proxyError != null) proxyError = null
                          },
                          onRotateUrlChange = {
                            proxyRotateUrl = it
                            if (proxyError != null) proxyError = null
                          },
                          onToggleAutoRotate = {
                            val next = !proxyAutoRotate
                            proxyAutoRotate = next
                            onToggleAutoRotate(next)
                          },
                          onApplyProxy = {
                            val trimmedRotateUrl = proxyRotateUrl.trim()
                            if (trimmedRotateUrl.isNotEmpty() && normalizeHttpUrl(trimmedRotateUrl) == null) {
                              proxyError = "Enter a valid Rotate API URL (http:// or https://)"
                            } else {
                              val pool = parseProxyPool(proxyPoolRaw, proxyProtocol)
                              val portNumber = proxyPort.toIntOrNull()
                              val rawCandidate = ProxySettings(
                                enabled = true,
                                protocol = proxyProtocol,
                                host = proxyHost.trim(),
                                port = portNumber,
                                username = proxyUsername.trim(),
                                password = proxyPassword,
                                autoRotate = proxyAutoRotate,
                                rotateApiUrl = trimmedRotateUrl,
                                proxyPoolRaw = proxyPoolRaw,
                                poolIndex = 0
                              )
                              val candidate = if (!rawCandidate.isValidEndpoint() && pool.isNotEmpty()) {
                                val first = pool.first()
                                proxyProtocol = first.protocol
                                proxyHost = first.host
                                proxyPort = first.port?.toString() ?: ""
                                proxyUsername = first.username
                                proxyPassword = first.password
                                first.copy(
                                  enabled = true,
                                  autoRotate = proxyAutoRotate,
                                  rotateApiUrl = trimmedRotateUrl,
                                  proxyPoolRaw = proxyPoolRaw,
                                  poolIndex = 0
                                )
                              } else {
                                rawCandidate
                              }
                              if (!candidate.isValidEndpoint()) {
                                proxyError = "Enter a valid host & port (1–65535) or Proxy Pool List"
                              } else {
                                proxyError = null
                                isApplyingProxy = true
                                onApplyProxy(candidate) { error ->
                                  isApplyingProxy = false
                                  proxyError = error
                                }
                              }
                            }
                          },
                          onDisableProxy = {
                            isApplyingProxy = false
                            proxyError = null
                            onDisableProxy()
                          }
                        )
                      }
                    }
                    SettingsSubTab.PASSWORD -> {
                      SetPasswordSection(
                        fieldColors = lightFieldColors,
                        automationPassword = automationPassword,
                        newPassword = passwordNewInput,
                        onNewPasswordChange = { passwordNewInput = it },
                        confirmPassword = passwordConfirmInput,
                        onConfirmPasswordChange = { passwordConfirmInput = it },
                        statusMessage = passwordStatus,
                        onStatusMessageChange = { passwordStatus = it },
                        errorMessage = passwordError,
                        onErrorMessageChange = { passwordError = it },
                        onSaveAutomationPassword = onSaveAutomationPassword,
                        onSetPasswordOverride = onSetPasswordOverride
                      )
                    }
                  }
                }
                ControlMainTab.NUMBERS -> {
                  if (numbersFeatureEnabled) {
                    SettingsNumbersTab(
                      serialNumbers = serialNumbers,
                      numbersInput = numbersInput,
                      numbersStatus = numbersStatus,
                      numbersError = numbersError,
                      fieldColors = lightFieldColors,
                      onNumbersInputChange = {
                        numbersInput = it
                        if (numbersError != null) numbersError = null
                        if (numbersStatus != null) numbersStatus = null
                      },
                      onAutoFormatSerial = {
                        val parsed = NumberListManager.parseSerialNumbers(numbersInput)
                        if (parsed.isEmpty()) {
                          numbersError = "No numbers found to format"
                        } else {
                          numbersInput = parsed.mapIndexed { idx, num -> "#${idx + 1}  $num" }.joinToString("\n")
                          numbersError = null
                          numbersStatus = "Successfully arranged ${parsed.size} numbers in serial order"
                        }
                      },
                      onImportFile = {
                        filePickerLauncher.launch(arrayOf("text/plain", "text/csv", "text/*", "*/*"))
                      },
                      onSaveNumbers = {
                        val parsed = NumberListManager.parseSerialNumbers(numbersInput)
                        onSaveNumbers(parsed)
                        numbersError = null
                        numbersStatus = "Saved ${parsed.size} numbers in serial order (Unlimited)"
                      },
                      onClearNumbers = {
                        numbersInput = ""
                        numbersError = null
                        numbersStatus = "Number list cleared"
                        onClearNumbers()
                      }
                    )
                  }
                }
                ControlMainTab.RESULTS -> {
                  SettingsResultsTab(
                    accountsFound = accountsFound,
                    noAccounts = noAccounts,
                    resultsStatus = resultsStatus,
                    onOpenFilesModal = { showFindAccountFilesDialog = true },
                    onExportAccountsFound = {
                      pendingExportType = "found"
                      exportLauncher.launch(FILE_ACCOUNTS_FOUND)
                    },
                    onExportNoAccounts = {
                      pendingExportType = "no_account"
                      exportLauncher.launch(FILE_NO_ACCOUNTS)
                    },
                    onClearResults = {
                      resultsStatus = "Result files cleared"
                      onClearResults()
                    }
                  )
                }
                ControlMainTab.ACCOUNT -> {
                  SettingsAccountTab(
                    userEmail = userEmail,
                    isAdmin = isAdmin,
                    customUrlFeatureEnabled = customUrlFeatureEnabled,
                    customUrlInput = customUrlInput,
                    urlError = urlError,
                    fieldColors = lightFieldColors,
                    onCustomUrlChange = {
                      customUrlInput = it
                      if (urlError != null) urlError = null
                    },
                    onLoadCustomUrl = {
                      val normalized = normalizeHttpUrl(customUrlInput)
                      if (normalized == null) {
                        urlError = "Please enter a valid http/https URL"
                      } else {
                        onLoadCustomUrl(normalized)
                      }
                    },
                    onOpenAdminControl = onOpenAdminControl,
                    onSignOut = onSignOut
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
