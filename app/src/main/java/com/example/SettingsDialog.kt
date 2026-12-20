package com.example

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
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
  onDismiss: () -> Unit
) {
  BackHandler(onBack = onDismiss)

  val context = LocalContext.current

  var customUrlInput by remember(currentUrl) { mutableStateOf(currentUrl) }
  var urlError by remember { mutableStateOf<String?>(null) }
  var showProxyPanel by remember { mutableStateOf(false) }
  var showNumbersPanel by remember { mutableStateOf(false) }
  var showFindAccountFilesDialog by remember { mutableStateOf(false) }
  var showModePanel by remember { mutableStateOf(false) }
  var selectedDelaySeconds by remember(automationDelaySeconds) { mutableStateOf(automationDelaySeconds) }
  var selectedActiveWindows by remember(activeWindowCount) { mutableStateOf(activeWindowCount) }
  var languageStatus by remember { mutableStateOf<String?>(null) }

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
        numbersStatus = "Exported $FILE_ACCOUNTS_FOUND (${accountsFound.size} numbers)"
      } else if (type == "no_account") {
        onExportNoAccounts(uri)
        numbersStatus = "Exported $FILE_NO_ACCOUNTS (${noAccounts.size} numbers)"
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
      onClearResults = onClearResults,
      onDismiss = { showFindAccountFilesDialog = false }
    )
  }

  val isDesktopMode = userAgentMode == UserAgentMode.DESKTOP

  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Color(0xFF38BDF8),
    unfocusedBorderColor = Color(0xFF334155),
    cursorColor = Color(0xFF38BDF8),
    focusedContainerColor = Color(0xFF070D19),
    unfocusedContainerColor = Color(0xFF070D19)
  )

  Scaffold(
    containerColor = Color(0xFF070D19),
    modifier = Modifier
      .fillMaxSize()
      .testTag("settings_dialog"),
    topBar = {
      Surface(
        color = Color(0xFF0C172B),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .statusBarsPadding()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFF162744))
                .testTag("settings_close_button")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color(0xFF93C5FD),
                modifier = Modifier.size(22.dp)
              )
            }

            Image(
              painter = painterResource(id = R.drawable.sx_fb_logo_1797718355855),
              contentDescription = "SX FB Logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, Color(0xFFFACC15).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            )

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Settings",
                color = Color.White,
                fontFamily = SettingsDisplayFont,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "SX FB • CONTROL CENTER",
                color = Color(0xFFFACC15),
                fontFamily = SettingsDisplayFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                maxLines = 1
              )
            }

            if (isAdmin) {
              Surface(
                color = Color(0xFF78350F).copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFFFACC15))
              ) {
                Text(
                  text = "ADMIN",
                  color = Color(0xFFFDE047),
                  fontFamily = SettingsDisplayFont,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
              }
            }
          }
          HorizontalDivider(
            color = Color(0xFF1E3A5F).copy(alpha = 0.8f),
            thickness = 1.dp
          )
        }
      }
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              Color(0xFF070D19),
              Color(0xFF0B1426),
              Color(0xFF0E1B34)
            )
          )
        )
        .padding(innerPadding)
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 600.dp)
          .align(Alignment.TopCenter)
          .verticalScroll(rememberScrollState())
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Profile Header Banner
        Surface(
          color = Color(0xFF11223E),
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.horizontalGradient(
                  listOf(Color(0xFF102446), Color(0xFF172554), Color(0xFF1E1B4B))
                )
              )
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    listOf(Color(0xFF2563EB), Color(0xFF06B6D4))
                  )
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Account",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Signed In Account",
                color = Color(0xFF93C5FD),
                fontFamily = SettingsDisplayFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
              )
              Text(
                text = userEmail.ifBlank { "Active Session" },
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Surface(
              color = Color(0xFF064E3B).copy(alpha = 0.75f),
              shape = RoundedCornerShape(20.dp),
              border = BorderStroke(1.dp, Color(0xFF34D399))
            ) {
              Text(
                text = "LIVE",
                color = Color(0xFF6EE7B7),
                fontFamily = SettingsDisplayFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
              )
            }
          }
        }

        // Section 1: Browser & Mode
        SettingsSectionCard(
          title = "Browser & Mode",
          accentColor = Color(0xFF38BDF8)
        ) {
          GradientSettingsButton(
            text = if (isDesktopMode) "Windows Mode" else "Android Mobile",
            subtitle = if (isDesktopMode) {
              "Tap to load sites on Android Mobile"
            } else {
              "Tap to load sites in Windows view"
            },
            icon = if (isDesktopMode) Icons.Default.DesktopWindows else Icons.Default.PhoneAndroid,
            gradientColors = if (isDesktopMode) {
              listOf(Color(0xFF047857), Color(0xFF10B981), Color(0xFF06B6D4))
            } else {
              listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF0284C7))
            },
            borderColor = if (isDesktopMode) Color(0xFF6EE7B7) else Color(0xFF7DD3FC),
            badgeText = if (isDesktopMode) "WIN" else "MOB",
            testTag = "desktop_mode_button",
            onClick = {
              onSelectUserAgent(
                if (isDesktopMode) UserAgentMode.ANDROID else UserAgentMode.DESKTOP
              )
            }
          )

          GradientSettingsButton(
            text = "LANG",
            subtitle = "Active: ${activeLanguage.name} • Tap for random",
            icon = Icons.Default.Translate,
            gradientColors = listOf(Color(0xFF0E7490), Color(0xFF0284C7), Color(0xFF4F46E5)),
            borderColor = Color(0xFF67E8F9),
            badgeText = activeLanguage.shortCode,
            testTag = "language_random_button",
            onClick = {
              val nextLang = onRandomizeLanguage()
              languageStatus = "All 10 windows switched to ${nextLang.name} (${nextLang.shortCode})"
            }
          )

          languageStatus?.let { statusText ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.padding(horizontal = 4.dp)
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF67E8F9),
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = statusText,
                color = Color(0xFF67E8F9),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
              )
            }
          }

          ManualWindowLanguageSection(
            slotLanguages = slotLanguages,
            defaultLanguage = activeLanguage,
            fieldColors = fieldColors,
            onSetWindowLanguage = onSetWindowLanguage,
            onApplyLanguageToAllWindows = onApplyLanguageToAllWindows
          )
        }

        // Section: Automation Mode (Select Mode)
        SettingsSectionCard(
          title = "Automation Mode",
          accentColor = Color(0xFFF43F5E)
        ) {
          val isFind = automationMode == AutomationMode.FIND_MY_ACCOUNT
          val isCreate = automationMode == AutomationMode.CREATE_ACCOUNT
          val isDefault = automationMode == AutomationMode.DEFAULT

          GradientSettingsButton(
            text = "Select Mode",
            subtitle = when (automationMode) {
              AutomationMode.DEFAULT -> "Active: Default • Tap to choose"
              AutomationMode.FIND_MY_ACCOUNT -> "Active: Find My Account • Tap to choose"
              AutomationMode.CREATE_ACCOUNT -> "Active: Create Account • Tap to choose"
            },
            icon = Icons.Default.Tune,
            gradientColors = when (automationMode) {
              AutomationMode.FIND_MY_ACCOUNT -> listOf(Color(0xFFBE123C), Color(0xFFE11D48), Color(0xFFFB7185))
              AutomationMode.CREATE_ACCOUNT -> listOf(Color(0xFF047857), Color(0xFF10B981), Color(0xFF06B6D4))
              AutomationMode.DEFAULT -> listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF38BDF8))
            },
            borderColor = when (automationMode) {
              AutomationMode.FIND_MY_ACCOUNT -> Color(0xFFFDA4AF)
              AutomationMode.CREATE_ACCOUNT -> Color(0xFF6EE7B7)
              AutomationMode.DEFAULT -> Color(0xFF93C5FD)
            },
            badgeText = when (automationMode) {
              AutomationMode.FIND_MY_ACCOUNT -> "FIND"
              AutomationMode.CREATE_ACCOUNT -> "CREATE"
              AutomationMode.DEFAULT -> "DEFAULT"
            },
            trailingIcon = if (showModePanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            testTag = "select_automation_mode_button",
            onClick = { showModePanel = !showModePanel }
          )

          AnimatedVisibility(
            visible = showModePanel,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
          ) {
            Surface(
              color = Color(0xFF0A1020),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, Color(0xFFF43F5E).copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth().testTag("select_mode_panel")
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                // Option 1: Default
                AutomationModeOptionCard(
                  title = "Default",
                  subtitle = "Runs automation on the page selected via top action bar (Lite, FB, Ltd) across all 10 windows.",
                  targetUrl = "Active Page from Top Bar (Lite / FB / Ltd)",
                  isSelected = isDefault,
                  activeColor = Color(0xFF2563EB),
                  borderColor = Color(0xFF60A5FA),
                  icon = Icons.Default.FlashOn,
                  testTag = "automation_mode_default_button",
                  onClick = {
                    onSelectAutomationMode(AutomationMode.DEFAULT)
                  }
                )

                // Option 2: Find My Account
                AutomationModeOptionCard(
                  title = "Find My Account",
                  subtitle = "Searches phone numbers to identify existing accounts and separates them into Found & No Account files.",
                  targetUrl = "Loads: https://m.facebook.com/login/identify/",
                  isSelected = isFind,
                  activeColor = Color(0xFFE11D48),
                  borderColor = Color(0xFFFB7185),
                  icon = Icons.Default.Search,
                  testTag = "automation_mode_find_button",
                  onClick = {
                    onSelectAutomationMode(AutomationMode.FIND_MY_ACCOUNT)
                  }
                )

                // Option 3: Create Account
                AutomationModeOptionCard(
                  title = "Create Account",
                  subtitle = "Automatically creates new accounts with authentic country-specific names, age (30-50), and configured password.",
                  targetUrl = "Loads: https://m.facebook.com/reg/#",
                  isSelected = isCreate,
                  activeColor = Color(0xFF059669),
                  borderColor = Color(0xFF34D399),
                  icon = Icons.Default.PersonAdd,
                  testTag = "automation_mode_create_button",
                  onClick = {
                    onSelectAutomationMode(AutomationMode.CREATE_ACCOUNT)
                  }
                )
              }
            }
          }

          // Feature #1: Automation Speed / Delay Control (1s / 2s / 3s / 5s)
          Surface(
            color = Color(0xFF0A1020),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("automation_delay_card")
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = "Automation Speed",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = "Speed / Delay",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
                Surface(
                  color = Color(0xFF0284C7).copy(alpha = 0.25f),
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f))
                ) {
                  Text(
                    text = "${selectedDelaySeconds}s",
                    color = Color(0xFF7DD3FC),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                AUTOMATION_DELAY_OPTIONS.forEach { seconds ->
                  val isSelected = selectedDelaySeconds == seconds
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(
                        if (isSelected) {
                          Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF06B6D4)))
                        } else {
                          Brush.horizontalGradient(listOf(Color(0xFF111C33), Color(0xFF111C33)))
                        }
                      )
                      .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) Color(0xFF7DD3FC) else Color(0xFF334155),
                        shape = RoundedCornerShape(10.dp)
                      )
                      .clickable {
                        selectedDelaySeconds = seconds
                        onSelectAutomationDelay(seconds)
                      }
                      .testTag("automation_delay_${seconds}s_button"),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = "${seconds}s",
                      color = if (isSelected) Color.White else Color(0xFF94A3B8),
                      fontSize = 13.sp,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                  }
                }
              }

              Text(
                text = "Higher delay helps prevent pages from sticking on slow networks or proxies.",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                lineHeight = 14.sp
              )
            }
          }

          // Feature #2: Active Windows Count Control (2 / 4 / 6 / 10)
          Surface(
            color = Color(0xFF0A1020),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("active_windows_card")
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = "Active Windows",
                    tint = Color(0xFF34D399),
                    modifier = Modifier.size(18.dp)
                  )
                  Text(
                    text = "Active Windows",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
                Surface(
                  color = Color(0xFF059669).copy(alpha = 0.25f),
                  shape = RoundedCornerShape(999.dp),
                  border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.6f))
                ) {
                  Text(
                    text = "$selectedActiveWindows Slots",
                    color = Color(0xFF6EE7B7),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                ACTIVE_WINDOW_OPTIONS.forEach { count ->
                  val isSelected = selectedActiveWindows == count
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(
                        if (isSelected) {
                          Brush.horizontalGradient(listOf(Color(0xFF047857), Color(0xFF10B981)))
                        } else {
                          Brush.horizontalGradient(listOf(Color(0xFF111C33), Color(0xFF111C33)))
                        }
                      )
                      .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) Color(0xFF6EE7B7) else Color(0xFF334155),
                        shape = RoundedCornerShape(10.dp)
                      )
                      .clickable {
                        selectedActiveWindows = count
                        onSelectActiveWindowCount(count)
                      }
                      .testTag("active_windows_${count}_button"),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = "$count",
                      color = if (isSelected) Color.White else Color(0xFF94A3B8),
                      fontSize = 13.sp,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                  }
                }
              }

              Text(
                text = "Runs automation on Windows #1 to #$selectedActiveWindows to keep the app smooth.",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                lineHeight = 14.sp
              )
            }
          }
        }

        // Section: Find Account Results & Export
        SettingsSectionCard(
          title = "Find Account Results & Export",
          accentColor = Color(0xFF2DD4BF)
        ) {
          GradientSettingsButton(
            text = "Download Find Account Results",
            subtitle = "Download $FILE_ACCOUNTS_FOUND & $FILE_NO_ACCOUNTS",
            icon = Icons.Default.FileDownload,
            gradientColors = listOf(Color(0xFF0F766E), Color(0xFF0D9488), Color(0xFF0284C7)),
            borderColor = Color(0xFF2DD4BF),
            badgeText = "${accountsFound.size + noAccounts.size} Saved",
            testTag = "find_account_results_button",
            onClick = { showFindAccountFilesDialog = true }
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = {
                pendingExportType = "found"
                exportLauncher.launch(FILE_ACCOUNTS_FOUND)
              },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, Color(0xFF34D399)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF6EE7B7)),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("download_accounts_found_button")
            ) {
              Text(
                text = "Accounts Found (${accountsFound.size})",
                fontFamily = SettingsButtonFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            OutlinedButton(
              onClick = {
                pendingExportType = "no_account"
                exportLauncher.launch(FILE_NO_ACCOUNTS)
              },
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, Color(0xFF38BDF8)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF7DD3FC)),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("download_no_accounts_button")
            ) {
              Text(
                text = "No Accounts (${noAccounts.size})",
                fontFamily = SettingsButtonFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        // Section 2: Account Security (Set Password)
        SetPasswordSection(
          fieldColors = fieldColors,
          automationPassword = automationPassword,
          onSaveAutomationPassword = onSaveAutomationPassword,
          onSetPasswordOverride = onSetPasswordOverride
        )

        // Section 3: Numbers List & Manager
        if (numbersFeatureEnabled) {
          SettingsSectionCard(
            title = "Numbers Manager",
            accentColor = Color(0xFF34D399)
          ) {
            GradientSettingsButton(
              text = "Numbers List",
              subtitle = "Unlimited serial numbers & country auto-fill",
              icon = Icons.Default.FormatListNumbered,
              gradientColors = if (serialNumbers.isNotEmpty()) {
                listOf(Color(0xFF047857), Color(0xFF0D9488), Color(0xFF06B6D4))
              } else {
                listOf(Color(0xFF0F766E), Color(0xFF0E7490))
              },
              borderColor = Color(0xFF5EEAD4),
              badgeText = if (serialNumbers.isNotEmpty()) "${serialNumbers.size} (Unlimited)" else "0",
              trailingIcon = if (showNumbersPanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
              testTag = "numbers_settings_button",
              onClick = { showNumbersPanel = !showNumbersPanel }
            )

            AnimatedVisibility(
              visible = showNumbersPanel,
              enter = fadeIn() + expandVertically(),
              exit = fadeOut() + shrinkVertically()
            ) {
              Surface(
                color = Color(0xFF0A1020),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF0D9488).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Surface(
                    color = Color(0xFF064E3B).copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF6EE7B7),
                        modifier = Modifier.size(18.dp)
                      )
                      Text(
                        text = "Unlimited phone numbers supported. Paste any list to auto-arrange in serial order (#1, #2, #3...) with country-matched names.",
                        color = Color(0xFFD1FAE5),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                      )
                    }
                  }

                  OutlinedTextField(
                    value = numbersInput,
                    onValueChange = {
                      numbersInput = it
                      if (numbersError != null) numbersError = null
                      if (numbersStatus != null) numbersStatus = null
                    },
                    label = { Text("Serial Numbers (Unlimited)", color = Color(0xFF5EEAD4)) },
                    placeholder = { Text("#1  01700000001\n#2  01700000002\n#3  +14155552671", color = Color(0xFF64748B)) },
                    minLines = 4,
                    maxLines = 8,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("numbers_input")
                  )

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    OutlinedButton(
                      onClick = {
                        val parsed = NumberListManager.parseSerialNumbers(numbersInput)
                        if (parsed.isEmpty()) {
                          numbersError = "No numbers found to format"
                        } else {
                          numbersInput = parsed.mapIndexed { idx, num -> "#${idx + 1}  $num" }.joinToString("\n")
                          numbersError = null
                          numbersStatus = "Successfully arranged ${parsed.size} numbers in serial order"
                        }
                      },
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(1.dp, Color(0xFF2DD4BF)),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF5EEAD4)),
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("auto_format_serial_button")
                    ) {
                      Icon(
                        imageVector = Icons.Default.FormatListNumbered,
                        contentDescription = "Auto Format",
                        modifier = Modifier.size(16.dp)
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = "Auto Serial",
                        fontFamily = SettingsButtonFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                      )
                    }

                    OutlinedButton(
                      onClick = {
                        filePickerLauncher.launch(arrayOf("text/plain", "text/csv", "text/*", "*/*"))
                      },
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF7DD3FC)),
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("import_numbers_file_button")
                    ) {
                      Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = "Import File",
                        modifier = Modifier.size(16.dp)
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = "Import File",
                        fontFamily = SettingsButtonFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }

                  numbersError?.let { errorText ->
                    Text(text = errorText, color = Color(0xFFFCA5A5), fontSize = 12.sp)
                  }
                  numbersStatus?.let { statusText ->
                    Text(text = statusText, color = Color(0xFF86EFAC), fontSize = 12.sp)
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Button(
                      onClick = {
                        val parsed = NumberListManager.parseSerialNumbers(numbersInput)
                        onSaveNumbers(parsed)
                        numbersError = null
                        numbersStatus = "Saved ${parsed.size} numbers in serial order (Unlimited)"
                      },
                      colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF059669),
                        contentColor = Color.White
                      ),
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_numbers_button")
                    ) {
                      Text(
                        text = "Save",
                        fontFamily = SettingsButtonFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                      )
                    }

                    OutlinedButton(
                      onClick = {
                        numbersInput = ""
                        numbersError = null
                        numbersStatus = "Number list cleared"
                        onClearNumbers()
                      },
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(1.dp, Color(0xFFEF4444)),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFCA5A5)),
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("clear_numbers_button")
                    ) {
                      Text(
                        text = "Clear List",
                        fontFamily = SettingsButtonFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                      )
                    }
                  }

                  if (serialNumbers.isNotEmpty()) {
                    HorizontalDivider(color = Color(0xFF1E3A5F))
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Text(
                        text = "Saved Numbers (${serialNumbers.size})",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                      )
                      Surface(
                        color = Color(0xFF0F766E),
                        shape = RoundedCornerShape(12.dp)
                      ) {
                        Text(
                          text = "UNLIMITED READY",
                          color = Color(0xFF6EE7B7),
                          fontSize = 9.sp,
                          fontWeight = FontWeight.Bold,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                      }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      serialNumbers.take(12).forEachIndexed { index, number ->
                        val country = CountryNameEngine.detectCountry(number)
                        val sampleNames = remember(number) {
                          CountryNameEngine.generateNamesForNumber(number)
                        }
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                          modifier = Modifier.fillMaxWidth()
                        ) {
                          Text(
                            text = "#${index + 1}",
                            color = Color(0xFF38BDF8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                          )
                          Text(
                            text = number,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                          )
                          Surface(
                            color = Color(0xFF1E293B),
                            shape = RoundedCornerShape(4.dp)
                          ) {
                            Text(
                              text = "${country.flagEmoji} ${country.countryName}",
                              color = Color(0xFF94A3B8),
                              fontSize = 10.sp,
                              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis
                            )
                          }
                          Text(
                            text = "(${sampleNames.first} ${sampleNames.second})",
                            color = Color(0xFF6EE7B7),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                          )
                        }
                      }
                      if (serialNumbers.size > 12) {
                        Text(
                          text = "...and ${serialNumbers.size - 12} more numbers queued in exact serial order",
                          color = Color(0xFF94A3B8),
                          fontSize = 11.sp
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Section 4: Proxy Server
        if (proxyFeatureEnabled) {
          SettingsSectionCard(
            title = "Network & Proxy",
            accentColor = Color(0xFFFB923C)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(modifier = Modifier.weight(1f)) {
                GradientSettingsButton(
                  text = "Proxy Server",
                  subtitle = proxySettings.displaySummary(),
                  icon = Icons.Default.Security,
                  gradientColors = if (proxySettings.enabled) {
                    listOf(Color(0xFF047857), Color(0xFF10B981))
                  } else {
                    listOf(Color(0xFFC2410C), Color(0xFFEA580C), Color(0xFFF59E0B))
                  },
                  borderColor = if (proxySettings.enabled) Color(0xFF6EE7B7) else Color(0xFFFDBA74),
                  badgeText = if (proxySettings.enabled) "ON" else "OFF",
                  trailingIcon = if (showProxyPanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                  testTag = "proxy_settings_button",
                  onClick = { showProxyPanel = !showProxyPanel }
                )
              }

              OutlinedButton(
                onClick = {
                  val next = !proxyAutoRotate
                  proxyAutoRotate = next
                  onToggleAutoRotate(next)
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                border = BorderStroke(
                  width = if (proxyAutoRotate) 1.5.dp else 1.dp,
                  color = if (proxyAutoRotate) Color(0xFF34D399) else Color(0xFF475569)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = if (proxyAutoRotate) Color(0xFF064E3B) else Color(0xFF1E293B),
                  contentColor = if (proxyAutoRotate) Color(0xFF6EE7B7) else Color(0xFFCBD5E1)
                ),
                modifier = Modifier
                  .height(58.dp)
                  .testTag("auto_rotate_proxy_button")
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Auto Proxy Rotation",
                    modifier = Modifier.size(16.dp)
                  )
                  Text(
                    text = if (proxyAutoRotate) "Rotate ON" else "Rotate",
                    fontFamily = SettingsButtonFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                  )
                }
              }
            }

            AnimatedVisibility(
              visible = showProxyPanel,
              enter = fadeIn() + expandVertically(),
              exit = fadeOut() + shrinkVertically()
            ) {
              Surface(
                color = Color(0xFF0A1020),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFEA580C).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  if (!isProxySupported) {
                    Text(
                      text = "This device WebView does not support proxy override.",
                      color = Color(0xFFFCA5A5),
                      fontSize = 12.sp
                    )
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    ProxyProtocol.entries.forEach { protocol ->
                      val isSelected = protocol == proxyProtocol
                      OutlinedButton(
                        onClick = { proxyProtocol = protocol },
                        modifier = Modifier
                          .weight(1f)
                          .height(48.dp)
                          .testTag("proxy_protocol_${protocol.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                          containerColor = if (isSelected) Color(0xFFEA580C) else Color(0xFF1E293B),
                          contentColor = Color.White
                        ),
                        border = BorderStroke(
                          width = 1.dp,
                          color = if (isSelected) Color(0xFFFDBA74) else Color(0xFF475569)
                        )
                      ) {
                        Text(
                          text = protocol.label,
                          fontFamily = SettingsButtonFont,
                          fontSize = 12.sp,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1
                        )
                      }
                    }
                  }

                  OutlinedTextField(
                    value = proxyHost,
                    onValueChange = { input ->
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
                    label = { Text("Host / IP", color = Color(0xFFFDBA74)) },
                    placeholder = { Text("123.45.67.89:8080", color = Color(0xFF64748B)) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("proxy_host_input")
                  )

                  OutlinedTextField(
                    value = proxyPort,
                    onValueChange = { input ->
                      proxyPort = input.filter { it.isDigit() }.take(5)
                      if (proxyError != null) proxyError = null
                    },
                    label = { Text("Port", color = Color(0xFFFDBA74)) },
                    placeholder = { Text("8080", color = Color(0xFF64748B)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("proxy_port_input")
                  )

                  OutlinedTextField(
                    value = proxyUsername,
                    onValueChange = { proxyUsername = it },
                    label = { Text("Username (optional)", color = Color(0xFF94A3B8)) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("proxy_username_input")
                  )

                  OutlinedTextField(
                    value = proxyPassword,
                    onValueChange = { proxyPassword = it },
                    label = { Text("Password (optional)", color = Color(0xFF94A3B8)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("proxy_password_input")
                  )

                  val parsedPoolCount = remember(proxyPoolRaw, proxyProtocol) {
                    parseProxyPool(proxyPoolRaw, proxyProtocol).size
                  }

                  OutlinedTextField(
                    value = proxyPoolRaw,
                    onValueChange = {
                      proxyPoolRaw = it
                      if (proxyError != null) proxyError = null
                    },
                    label = {
                      Text(
                        text = "Proxy Pool List ($parsedPoolCount valid)",
                        color = Color(0xFF5EEAD4)
                      )
                    },
                    placeholder = {
                      Text(
                        text = "1.2.3.4:8080\n5.6.7.8:3128:user:pass",
                        color = Color(0xFF64748B)
                      )
                    },
                    minLines = 2,
                    maxLines = 5,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("proxy_pool_input")
                  )

                  OutlinedTextField(
                    value = proxyRotateUrl,
                    onValueChange = {
                      proxyRotateUrl = it
                      if (proxyError != null) proxyError = null
                    },
                    label = { Text("Rotate API URL (optional)", color = Color(0xFF5EEAD4)) },
                    placeholder = { Text("https://provider.com/rotate?key=...", color = Color(0xFF64748B)) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("proxy_rotate_url_input")
                  )

                  if (proxyProtocol == ProxyProtocol.SOCKS5 && proxyUsername.isNotBlank()) {
                    Text(
                      text = "Note: WebView does not support SOCKS5 auth. Use HTTP/HTTPS.",
                      color = Color(0xFFFCD34D),
                      fontSize = 11.sp
                    )
                  }

                  proxyError?.let { errorText ->
                    Text(text = errorText, color = Color(0xFFFCA5A5), fontSize = 12.sp)
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Button(
                      onClick = {
                        val trimmedRotateUrl = proxyRotateUrl.trim()
                        if (trimmedRotateUrl.isNotEmpty() && normalizeHttpUrl(trimmedRotateUrl) == null) {
                          proxyError = "Enter a valid Rotate API URL (http:// or https://)"
                          return@Button
                        }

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
                      },
                      enabled = isProxySupported && !isApplyingProxy,
                      colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF059669),
                        contentColor = Color.White
                      ),
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("proxy_apply_button")
                    ) {
                      if (isApplyingProxy) {
                        CircularProgressIndicator(
                          color = Color.White,
                          strokeWidth = 2.dp,
                          modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = "Testing...",
                          fontFamily = SettingsButtonFont,
                          fontWeight = FontWeight.Bold,
                          maxLines = 1
                        )
                      } else {
                        Text(
                          text = "Apply",
                          fontFamily = SettingsButtonFont,
                          fontWeight = FontWeight.Bold,
                          letterSpacing = 0.5.sp,
                          maxLines = 1
                        )
                      }
                    }

                    OutlinedButton(
                      onClick = {
                        isApplyingProxy = false
                        proxyError = null
                        onDisableProxy()
                      },
                      shape = RoundedCornerShape(12.dp),
                      border = BorderStroke(1.dp, Color(0xFFEF4444)),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFCA5A5)),
                      modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("proxy_disable_button")
                    ) {
                      Text(
                        text = "Disable",
                        fontFamily = SettingsButtonFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Section 5: Custom URL
        if (customUrlFeatureEnabled) {
          SettingsSectionCard(
            title = "Custom Destination",
            accentColor = Color(0xFF60A5FA)
          ) {
            OutlinedTextField(
              value = customUrlInput,
              onValueChange = {
                customUrlInput = it
                if (urlError != null) urlError = null
              },
              label = { Text("Target URL", color = Color(0xFF93C5FD)) },
              placeholder = { Text("https://example.com", color = Color(0xFF64748B)) },
              singleLine = true,
              isError = urlError != null,
              supportingText = urlError?.let { errorText ->
                { Text(text = errorText, color = Color(0xFFFCA5A5)) }
              },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
              colors = fieldColors,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_url_input")
            )
            GradientSettingsButton(
              text = "Load Custom URL",
              subtitle = "Open this link across all 10 windows",
              icon = Icons.Default.Language,
              gradientColors = listOf(Color(0xFF0284C7), Color(0xFF2563EB), Color(0xFF4F46E5)),
              borderColor = Color(0xFF93C5FD),
              testTag = "load_custom_url_button",
              onClick = {
                val normalized = normalizeHttpUrl(customUrlInput)
                if (normalized == null) {
                  urlError = "Please enter a valid http/https URL"
                } else {
                  onLoadCustomUrl(normalized)
                }
              }
            )
          }
        }

        // Section 6: Account & Control
        SettingsSectionCard(
          title = "Account & Access",
          accentColor = Color(0xFFFACC15)
        ) {
          if (isAdmin) {
            GradientSettingsButton(
              text = "SX Admin Control",
              subtitle = "Manage users, bans & app settings",
              icon = Icons.Default.AdminPanelSettings,
              gradientColors = listOf(Color(0xFF92400E), Color(0xFFD97706), Color(0xFFF59E0B)),
              borderColor = Color(0xFFFDE047),
              badgeText = "ADMIN",
              testTag = "open_admin_control_button",
              onClick = onOpenAdminControl
            )
          }

          GradientSettingsButton(
            text = "Sign Out",
            subtitle = "Exit current session safely",
            icon = Icons.AutoMirrored.Filled.Logout,
            gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFFDC2626), Color(0xFFE11D48)),
            borderColor = Color(0xFFFDA4AF),
            testTag = "sign_out_button",
            onClick = onSignOut
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

@Composable
fun FindAccountFilesModalDialog(
  accountsFound: List<String>,
  noAccounts: List<String>,
  onDownloadAccountsFound: () -> Unit,
  onDownloadNoAccounts: () -> Unit,
  onClearResults: () -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp)
      .testTag("find_account_files_dialog"),
    containerColor = Color(0xFF0F1E36),
    titleContentColor = Color.White,
    textContentColor = Color(0xFFCBD5E1),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Default.FileDownload,
          contentDescription = null,
          tint = Color(0xFF38BDF8),
          modifier = Modifier.size(24.dp)
        )
        Text(
          text = "Find Account Result Files",
          fontFamily = SettingsDisplayFont,
          fontWeight = FontWeight.Bold,
          fontSize = 17.sp
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Text(
          text = "Checked phone numbers are stored in 2 separate files. File names and descriptions are listed below:",
          color = Color(0xFFCBD5E1),
          fontSize = 12.sp,
          lineHeight = 16.sp
        )

        // File 1 Card: Accounts Found
        Surface(
          color = Color(0xFF064E3B).copy(alpha = 0.45f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color(0xFF34D399)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = "📁 " + FILE_ACCOUNTS_FOUND,
                color = Color(0xFF6EE7B7),
                fontFamily = SettingsDisplayFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
              Surface(
                color = Color(0xFF065F46),
                shape = RoundedCornerShape(10.dp)
              ) {
                Text(
                  text = "${accountsFound.size} numbers",
                  color = Color(0xFFD1FAE5),
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
            Text(
              text = "📌 File Subject: Numbers with Facebook accounts found",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = "This file contains verified phone numbers that have active Facebook accounts.",
              color = Color(0xFF94A3B8),
              fontSize = 11.sp
            )

            if (accountsFound.isNotEmpty()) {
              HorizontalDivider(color = Color(0xFF065F46))
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                accountsFound.take(5).forEachIndexed { idx, num ->
                  Text(
                    text = "#${idx + 1}  $num",
                    color = Color(0xFFA7F3D0),
                    fontSize = 11.sp
                  )
                }
                if (accountsFound.size > 5) {
                  Text(
                    text = "...and ${accountsFound.size - 5} more numbers",
                    color = Color(0xFF6EE7B7),
                    fontSize = 10.sp
                  )
                }
              }
            }

            Button(
              onClick = onDownloadAccountsFound,
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF059669),
                contentColor = Color.White
              ),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("dialog_download_accounts_found_button")
            ) {
              Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Download: $FILE_ACCOUNTS_FOUND", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        // File 2 Card: No Accounts
        Surface(
          color = Color(0xFF0C4A6E).copy(alpha = 0.45f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color(0xFF38BDF8)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = "📁 " + FILE_NO_ACCOUNTS,
                color = Color(0xFF7DD3FC),
                fontFamily = SettingsDisplayFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
              Surface(
                color = Color(0xFF0369A1),
                shape = RoundedCornerShape(10.dp)
              ) {
                Text(
                  text = "${noAccounts.size} numbers",
                  color = Color(0xFFE0F2FE),
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
            Text(
              text = "📌 File Subject: Numbers with no accounts",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = "This file contains phone numbers with no Facebook account found (suitable for creating new Facebook accounts).",
              color = Color(0xFF94A3B8),
              fontSize = 11.sp
            )

            if (noAccounts.isNotEmpty()) {
              HorizontalDivider(color = Color(0xFF0369A1))
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                noAccounts.take(5).forEachIndexed { idx, num ->
                  Text(
                    text = "#${idx + 1}  $num",
                    color = Color(0xFFBAE6FD),
                    fontSize = 11.sp
                  )
                }
                if (noAccounts.size > 5) {
                  Text(
                    text = "...and ${noAccounts.size - 5} more numbers",
                    color = Color(0xFF7DD3FC),
                    fontSize = 10.sp
                  )
                }
              }
            }

            Button(
              onClick = onDownloadNoAccounts,
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF0284C7),
                contentColor = Color.White
              ),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("dialog_download_no_accounts_button")
            ) {
              Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Download: $FILE_NO_ACCOUNTS", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(
          containerColor = Color(0xFF1E293B),
          contentColor = Color.White
        ),
        modifier = Modifier.testTag("dialog_close_files_button")
      ) {
        Text("Close")
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onClearResults,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFCA5A5)),
        border = BorderStroke(1.dp, Color(0xFFEF4444)),
        modifier = Modifier.testTag("dialog_clear_results_button")
      ) {
        Text("Clear Results")
      }
    }
  )
}

@Composable
fun AutomationModeOptionCard(
  title: String,
  subtitle: String,
  targetUrl: String,
  isSelected: Boolean,
  activeColor: Color,
  borderColor: Color,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  testTag: String,
  onClick: () -> Unit
) {
  Surface(
    color = if (isSelected) activeColor.copy(alpha = 0.25f) else Color(0xFF1E293B),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(
      if (isSelected) 2.dp else 1.dp,
      if (isSelected) borderColor else Color(0xFF334155)
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag(testTag)
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(if (isSelected) activeColor else Color(0xFF334155)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(22.dp)
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = title,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
          )
          if (isSelected) {
            Surface(
              color = activeColor,
              shape = RoundedCornerShape(8.dp)
            ) {
              Text(
                text = "ACTIVE",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = subtitle,
          color = Color(0xFFCBD5E1),
          fontSize = 11.sp,
          lineHeight = 15.sp
        )
        Text(
          text = targetUrl,
          color = borderColor,
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}


