package com.example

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
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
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
  onDismiss: () -> Unit
) {
  BackHandler(onBack = onDismiss)

  val context = LocalContext.current

  var customUrlInput by remember(currentUrl) { mutableStateOf(currentUrl) }
  var urlError by remember { mutableStateOf<String?>(null) }
  var showProxyPanel by remember { mutableStateOf(false) }
  var showNumbersPanel by remember { mutableStateOf(false) }
  var languageStatus by remember { mutableStateOf<String?>(null) }

  var proxyProtocol by remember(proxySettings) { mutableStateOf(proxySettings.protocol) }
  var proxyHost by remember(proxySettings) { mutableStateOf(proxySettings.host) }
  var proxyPort by remember(proxySettings) { mutableStateOf(proxySettings.port?.toString() ?: "") }
  var proxyUsername by remember(proxySettings) { mutableStateOf(proxySettings.username) }
  var proxyPassword by remember(proxySettings) { mutableStateOf(proxySettings.password) }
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

        // Section 2: Account Security (Set Password)
        SetPasswordSection(
          fieldColors = fieldColors,
          onSetPasswordOverride = onSetPasswordOverride
        )

        // Section 3: Numbers List
        if (numbersFeatureEnabled) {
          SettingsSectionCard(
            title = "Numbers Manager",
            accentColor = Color(0xFF34D399)
          ) {
            GradientSettingsButton(
              text = "Numbers List",
              subtitle = "Manage & import serial phone numbers",
              icon = Icons.Default.FormatListNumbered,
              gradientColors = if (serialNumbers.isNotEmpty()) {
                listOf(Color(0xFF047857), Color(0xFF0D9488), Color(0xFF06B6D4))
              } else {
                listOf(Color(0xFF0F766E), Color(0xFF0E7490))
              },
              borderColor = Color(0xFF5EEAD4),
              badgeText = "${serialNumbers.size}",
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
                  Text(
                    text = "Enter one number per line (serial order) or import a .txt / .csv file.",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                  )

                  OutlinedTextField(
                    value = numbersInput,
                    onValueChange = {
                      numbersInput = it
                      if (numbersError != null) numbersError = null
                      if (numbersStatus != null) numbersStatus = null
                    },
                    label = { Text("Serial Numbers", color = Color(0xFF5EEAD4)) },
                    placeholder = { Text("01700000001\n01700000002", color = Color(0xFF64748B)) },
                    minLines = 3,
                    maxLines = 6,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("numbers_input")
                  )

                  OutlinedButton(
                    onClick = {
                      filePickerLauncher.launch(arrayOf("text/plain", "text/csv", "text/*", "*/*"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF7DD3FC)),
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(48.dp)
                      .testTag("import_numbers_file_button")
                  ) {
                    Icon(
                      imageVector = Icons.Default.UploadFile,
                      contentDescription = "Import File",
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Import from File (.txt / .csv)",
                      fontFamily = SettingsButtonFont,
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 0.4.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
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
                        numbersStatus = "Saved ${parsed.size} numbers in serial order"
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
                    Text(
                      text = "Saved Preview (${serialNumbers.size})",
                      color = Color.White,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      serialNumbers.take(10).forEachIndexed { index, number ->
                        Text(
                          text = "#${index + 1}  $number",
                          color = Color(0xFFCBD5E1),
                          fontSize = 12.sp,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                      if (serialNumbers.size > 10) {
                        Text(
                          text = "...and ${serialNumbers.size - 10} more",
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

                  proxyError?.let { errorText ->
                    Text(text = errorText, color = Color(0xFFFCA5A5), fontSize = 12.sp)
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Button(
                      onClick = {
                        val portNumber = proxyPort.toIntOrNull()
                        val candidate = ProxySettings(
                          enabled = true,
                          protocol = proxyProtocol,
                          host = proxyHost.trim(),
                          port = portNumber,
                          username = proxyUsername.trim(),
                          password = proxyPassword
                        )
                        if (!candidate.isValidEndpoint()) {
                          proxyError = "Enter a valid host and port (1–65535)"
                        } else {
                          onApplyProxy(candidate) { error ->
                            proxyError = error
                          }
                        }
                      },
                      enabled = isProxySupported,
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
                      Text(
                        text = "Apply",
                        fontFamily = SettingsButtonFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                      )
                    }

                    OutlinedButton(
                      onClick = onDisableProxy,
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
