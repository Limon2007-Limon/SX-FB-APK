package com.example

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FlashOn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsModeSubTab(
  automationMode: AutomationMode,
  selectedDelaySeconds: Int,
  selectedActiveWindows: Int,
  onSelectAutomationMode: (AutomationMode) -> Unit,
  onSelectDelay: (Int) -> Unit,
  onSelectActiveWindows: (Int) -> Unit
) {
  var showModeOptions by remember { mutableStateOf(true) }
  val isFind = automationMode == AutomationMode.FIND_MY_ACCOUNT
  val isCreate = automationMode == AutomationMode.CREATE_ACCOUNT
  val isPcClone = automationMode == AutomationMode.PC_CLONE

  val bannerMessage = when (automationMode) {
    AutomationMode.FIND_MY_ACCOUNT ->
      "Step 1: Checks numbers on Facebook, saves Found & No Account files, then auto-clears website sessions when done."
    AutomationMode.CREATE_ACCOUNT ->
      "Step 1: Fills registration forms across active windows using country-matched names and your configured password."
    AutomationMode.PC_CLONE ->
      "PC CLONE: Finds account by phone number, selects account, clicks Try another way, chooses SMS, and clicks Continue."
    AutomationMode.DEFAULT ->
      "Step 1: Runs smart page automation on whichever website is currently loaded in your active windows."
  }

  LightInfoBanner(text = bannerMessage)

  LightSectionCard(
    title = "1. Automation Mode",
    subtitle = "Choose what active windows run when START is pressed",
    icon = Icons.Default.Tune,
    iconTint = AccentBlue,
    iconBg = Color(0xFFDBEAFE),
    headerAction = {
      Surface(
        color = Color(0xFFEFF6FF),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color(0xFF93C5FD)),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(999.dp))
          .clickable { showModeOptions = !showModeOptions }
          .testTag("select_automation_mode_button")
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            text = when (automationMode) {
              AutomationMode.FIND_MY_ACCOUNT -> "FIND"
              AutomationMode.CREATE_ACCOUNT -> "CREATE"
              AutomationMode.PC_CLONE -> "PC CLONE"
              AutomationMode.DEFAULT -> "DEFAULT"
            },
            color = AccentBlue,
            fontFamily = SettingsDisplayFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  ) {
    AnimatedVisibility(
      visible = showModeOptions,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("select_mode_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          LightCheckModeCard(
            title = "Find Account",
            subtitle = "Checks numbers & exports Found / No Account.",
            isSelected = isFind,
            activeColor = AccentRose,
            icon = Icons.Default.Search,
            testTag = "automation_mode_find_button",
            onClick = { onSelectAutomationMode(AutomationMode.FIND_MY_ACCOUNT) },
            modifier = Modifier.weight(1f)
          )
          LightCheckModeCard(
            title = "Create Account",
            subtitle = "Auto-fills signup forms & configures profile.",
            isSelected = isCreate,
            activeColor = AccentEmerald,
            icon = Icons.Default.PersonAdd,
            testTag = "automation_mode_create_button",
            onClick = { onSelectAutomationMode(AutomationMode.CREATE_ACCOUNT) },
            modifier = Modifier.weight(1f)
          )
        }

        LightCheckModeCard(
          title = "PC CLONE",
          subtitle = "Finds account, selects account, clicks Try another way, chooses SMS, and clicks Continue.",
          isSelected = isPcClone,
          activeColor = AccentBlue,
          icon = Icons.Default.DesktopWindows,
          testTag = "automation_mode_pc_clone_button",
          onClick = { onSelectAutomationMode(AutomationMode.PC_CLONE) },
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }

  LightSectionCard(
    title = "2. Speed & Active Slots",
    subtitle = "Adjust step delay and active browser windows",
    icon = Icons.Default.Speed,
    iconTint = AccentEmerald,
    iconBg = Color(0xFFD1FAE5)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("automation_delay_card"),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Speed / Delay",
          color = LightInkPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold
        )
        Surface(
          color = Color(0xFFEFF6FF),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, Color(0xFF93C5FD))
        ) {
          Text(
            text = "${selectedDelaySeconds}s",
            color = AccentBlue,
            fontFamily = SettingsDisplayFont,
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
              .background(if (isSelected) AccentBlue else Color(0xFFF1F5F9))
              .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) Color(0xFF1D4ED8) else LightCardBorder,
                shape = RoundedCornerShape(10.dp)
              )
              .clickable { onSelectDelay(seconds) }
              .testTag("automation_delay_${seconds}s_button"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "${seconds}s",
              color = if (isSelected) Color.White else LightInkSecondary,
              fontSize = 13.sp,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
          }
        }
      }
    }

    HorizontalDivider(color = LightCardBorder)

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("active_windows_card"),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Default.GridView,
            contentDescription = "Active Windows",
            tint = AccentEmerald,
            modifier = Modifier.size(16.dp)
          )
          Text(
            text = "Active Windows",
            color = LightInkPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
        }
        Surface(
          color = Color(0xFFECFDF5),
          shape = RoundedCornerShape(999.dp),
          border = BorderStroke(1.dp, Color(0xFFA7F3D0))
        ) {
          Text(
            text = "$selectedActiveWindows Slots",
            color = AccentEmerald,
            fontFamily = SettingsDisplayFont,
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
              .background(if (isSelected) AccentEmerald else Color(0xFFF1F5F9))
              .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) Color(0xFF047857) else LightCardBorder,
                shape = RoundedCornerShape(10.dp)
              )
              .clickable { onSelectActiveWindows(count) }
              .testTag("active_windows_${count}_button"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "$count",
              color = if (isSelected) Color.White else LightInkSecondary,
              fontSize = 13.sp,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
          }
        }
      }
      Text(
        text = "Runs automation on Windows #1 to #$selectedActiveWindows smoothly.",
        color = LightInkMuted,
        fontSize = 11.sp
      )
    }
  }
}

@Composable
internal fun SettingsWindowsSubTab(
  isDesktopMode: Boolean,
  activeLanguage: AppLanguage,
  slotLanguages: Map<Int, AppLanguage>,
  languageStatus: String?,
  selectedWindow: Int,
  onSelectWindow: (Int) -> Unit,
  fieldColors: TextFieldColors,
  onSelectUserAgent: (UserAgentMode) -> Unit,
  onRandomizeLanguage: () -> Unit,
  onSetWindowLanguage: (Int, AppLanguage) -> Unit,
  onApplyLanguageToAllWindows: (AppLanguage) -> Unit
) {
  LightSectionCard(
    title = "Browser View & Language",
    subtitle = "Switch Mobile / Windows view and configure per-window locales",
    icon = Icons.Default.Translate,
    iconTint = AccentBlue,
    iconBg = Color(0xFFDBEAFE)
  ) {
    GradientSettingsButton(
      text = if (isDesktopMode) "Windows Mode" else "Android Mobile",
      subtitle = if (isDesktopMode) "Tap to switch to Android Mobile" else "Tap to switch to Windows Desktop",
      icon = if (isDesktopMode) Icons.Default.DesktopWindows else Icons.Default.PhoneAndroid,
      gradientColors = if (isDesktopMode) {
        listOf(Color(0xFF047857), Color(0xFF0D9488))
      } else {
        listOf(Color(0xFF1D4ED8), Color(0xFF0284C7))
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
      text = "LANG • Random Switch",
      subtitle = "Active: ${activeLanguage.name} • Tap for random",
      icon = Icons.Default.Translate,
      gradientColors = listOf(Color(0xFF0E7490), Color(0xFF4F46E5)),
      borderColor = Color(0xFF67E8F9),
      badgeText = activeLanguage.shortCode,
      testTag = "language_random_button",
      onClick = onRandomizeLanguage
    )

    languageStatus?.let { statusText ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = null,
          tint = AccentEmerald,
          modifier = Modifier.size(16.dp)
        )
        Text(
          text = statusText,
          color = AccentEmerald,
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
      onApplyLanguageToAllWindows = onApplyLanguageToAllWindows,
      selectedWindow = selectedWindow,
      onSelectWindow = onSelectWindow
    )
  }
}

@Composable
internal fun SettingsProxySubTab(
  proxySettings: ProxySettings,
  isProxySupported: Boolean,
  proxyProtocol: ProxyProtocol,
  proxyHost: String,
  proxyPort: String,
  proxyUsername: String,
  proxyPassword: String,
  proxyAutoRotate: Boolean,
  proxyRotateUrl: String,
  proxyPoolRaw: String,
  isApplyingProxy: Boolean,
  proxyError: String?,
  fieldColors: TextFieldColors,
  onProtocolChange: (ProxyProtocol) -> Unit,
  onHostChange: (String) -> Unit,
  onPortChange: (String) -> Unit,
  onUsernameChange: (String) -> Unit,
  onPasswordChange: (String) -> Unit,
  onPoolChange: (String) -> Unit,
  onRotateUrlChange: (String) -> Unit,
  onToggleAutoRotate: () -> Unit,
  onApplyProxy: () -> Unit,
  onDisableProxy: () -> Unit
) {
  var showProxyPanel by remember { mutableStateOf(true) }

  LightSectionCard(
    title = "Network & Proxy",
    subtitle = proxySettings.displaySummary(),
    icon = Icons.Default.Security,
    iconTint = Color(0xFFEA580C),
    iconBg = Color(0xFFFFEDD5)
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
            listOf(Color(0xFFC2410C), Color(0xFFEA580C))
          },
          borderColor = if (proxySettings.enabled) Color(0xFF6EE7B7) else Color(0xFFFDBA74),
          badgeText = if (proxySettings.enabled) "ON" else "OFF",
          trailingIcon = if (showProxyPanel) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          testTag = "proxy_settings_button",
          onClick = { showProxyPanel = !showProxyPanel }
        )
      }

      OutlinedButton(
        onClick = onToggleAutoRotate,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        border = BorderStroke(
          width = if (proxyAutoRotate) 1.5.dp else 1.dp,
          color = if (proxyAutoRotate) AccentEmerald else LightCardBorder
        ),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = if (proxyAutoRotate) Color(0xFFECFDF5) else Color(0xFFF1F5F9),
          contentColor = if (proxyAutoRotate) AccentEmerald else LightInkSecondary
        ),
        modifier = Modifier
          .height(54.dp)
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
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (!isProxySupported) {
          Text(
            text = "This device WebView does not support proxy override.",
            color = AccentRose,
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
              onClick = { onProtocolChange(protocol) },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("proxy_protocol_${protocol.name.lowercase()}"),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 4.dp),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (isSelected) Color(0xFFEA580C) else Color(0xFFF8FAFC),
                contentColor = if (isSelected) Color.White else LightInkPrimary
              ),
              border = BorderStroke(
                width = 1.dp,
                color = if (isSelected) Color(0xFFC2410C) else LightCardBorder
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
          onValueChange = onHostChange,
          label = { Text("Host / IP", color = Color(0xFFC2410C)) },
          placeholder = { Text("123.45.67.89:8080", color = LightInkMuted) },
          singleLine = true,
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("proxy_host_input")
        )

        OutlinedTextField(
          value = proxyPort,
          onValueChange = onPortChange,
          label = { Text("Port", color = Color(0xFFC2410C)) },
          placeholder = { Text("8080", color = LightInkMuted) },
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
          onValueChange = onUsernameChange,
          label = { Text("Username (optional)", color = LightInkSecondary) },
          singleLine = true,
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("proxy_username_input")
        )

        OutlinedTextField(
          value = proxyPassword,
          onValueChange = onPasswordChange,
          label = { Text("Password (optional)", color = LightInkSecondary) },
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
          onValueChange = onPoolChange,
          label = {
            Text(
              text = "Proxy Pool List ($parsedPoolCount valid)",
              color = AccentEmerald
            )
          },
          placeholder = {
            Text(
              text = "1.2.3.4:8080\n5.6.7.8:3128:user:pass",
              color = LightInkMuted
            )
          },
          minLines = 2,
          maxLines = 4,
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("proxy_pool_input")
        )

        OutlinedTextField(
          value = proxyRotateUrl,
          onValueChange = onRotateUrlChange,
          label = { Text("Rotate API URL (optional)", color = AccentEmerald) },
          placeholder = { Text("https://provider.com/rotate?key=...", color = LightInkMuted) },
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
            color = Color(0xFFB45309),
            fontSize = 11.sp
          )
        }

        proxyError?.let { errorText ->
          Text(text = errorText, color = AccentRose, fontSize = 12.sp)
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onApplyProxy,
            enabled = isProxySupported && !isApplyingProxy,
            colors = ButtonDefaults.buttonColors(
              containerColor = AccentEmerald,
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
              Text(text = "Testing...", fontFamily = SettingsButtonFont, fontWeight = FontWeight.Bold, maxLines = 1)
            } else {
              Text(text = "Apply", fontFamily = SettingsButtonFont, fontWeight = FontWeight.Bold, maxLines = 1)
            }
          }

          OutlinedButton(
            onClick = onDisableProxy,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AccentRose),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRose),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("proxy_disable_button")
          ) {
            Text(text = "Disable", fontFamily = SettingsButtonFont, fontWeight = FontWeight.Bold, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
internal fun SettingsNumbersTab(
  serialNumbers: List<String>,
  numbersInput: String,
  numbersStatus: String?,
  numbersError: String?,
  fieldColors: TextFieldColors,
  onNumbersInputChange: (String) -> Unit,
  onAutoFormatSerial: () -> Unit,
  onImportFile: () -> Unit,
  onSaveNumbers: () -> Unit,
  onClearNumbers: () -> Unit
) {
  LightSectionCard(
    title = "Serial Numbers Queue",
    subtitle = "${serialNumbers.size} saved • Auto-detects country & name",
    icon = Icons.Default.FormatListNumbered,
    iconTint = AccentEmerald,
    iconBg = Color(0xFFD1FAE5),
    headerAction = {
      Surface(
        color = Color(0xFFECFDF5),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(999.dp))
          .clickable { onAutoFormatSerial() }
          .testTag("numbers_settings_button")
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            text = "${serialNumbers.size} SAVED",
            color = AccentEmerald,
            fontFamily = SettingsDisplayFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  ) {
    Surface(
      color = Color(0xFFECFDF5),
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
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
          tint = AccentEmerald,
          modifier = Modifier.size(18.dp)
        )
        Text(
          text = "Unlimited phone numbers supported. Paste or import a file to queue in serial order (#1, #2, #3...).",
          color = Color(0xFF065F46),
          fontSize = 11.sp,
          lineHeight = 15.sp
        )
      }
    }

    OutlinedTextField(
      value = numbersInput,
      onValueChange = onNumbersInputChange,
      label = { Text("Serial Numbers (Unlimited)", color = AccentEmerald) },
      placeholder = { Text("#1  01700000001\n#2  01700000002\n#3  +14155552671", color = LightInkMuted) },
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
        onClick = onAutoFormatSerial,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AccentEmerald),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentEmerald),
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
        onClick = onImportFile,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AccentBlue),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentBlue),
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
      Text(text = errorText, color = AccentRose, fontSize = 12.sp)
    }
    numbersStatus?.let { statusText ->
      Text(text = statusText, color = AccentEmerald, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Button(
        onClick = onSaveNumbers,
        colors = ButtonDefaults.buttonColors(
          containerColor = AccentEmerald,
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
          maxLines = 1
        )
      }

      OutlinedButton(
        onClick = onClearNumbers,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AccentRose),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRose),
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("clear_numbers_button")
      ) {
        Text(
          text = "Clear List",
          fontFamily = SettingsButtonFont,
          fontWeight = FontWeight.Bold,
          maxLines = 1
        )
      }
    }

    if (serialNumbers.isNotEmpty()) {
      HorizontalDivider(color = LightCardBorder)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Queued Numbers (${serialNumbers.size})",
          color = LightInkPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold
        )
        Surface(
          color = Color(0xFFECFDF5),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, Color(0xFFA7F3D0))
        ) {
          Text(
            text = "UNLIMITED READY",
            color = AccentEmerald,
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
              color = AccentBlue,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = number,
              color = LightInkPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Surface(
              color = Color(0xFFF1F5F9),
              shape = RoundedCornerShape(4.dp)
            ) {
              Text(
                text = "${country.flagEmoji} ${country.countryName}",
                color = LightInkSecondary,
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Text(
              text = "(${sampleNames.first} ${sampleNames.second})",
              color = AccentEmerald,
              fontSize = 10.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        if (serialNumbers.size > 12) {
          Text(
            text = "...and ${serialNumbers.size - 12} more numbers queued in serial order",
            color = LightInkMuted,
            fontSize = 11.sp
          )
        }
      }
    }
  }
}

@Composable
internal fun SettingsResultsTab(
  accountsFound: List<String>,
  noAccounts: List<String>,
  resultsStatus: String? = null,
  onOpenFilesModal: () -> Unit,
  onExportAccountsFound: () -> Unit,
  onExportNoAccounts: () -> Unit,
  onClearResults: () -> Unit
) {
  LightSectionCard(
    title = "Find Account Results",
    subtitle = "Export $FILE_ACCOUNTS_FOUND & $FILE_NO_ACCOUNTS",
    icon = Icons.Default.FileDownload,
    iconTint = Color(0xFF0D9488),
    iconBg = Color(0xFFCCFBF1)
  ) {
    GradientSettingsButton(
      text = "Download Find Account Results",
      subtitle = "View details & export .txt result files",
      icon = Icons.Default.FileDownload,
      gradientColors = listOf(Color(0xFF0F766E), Color(0xFF0284C7)),
      borderColor = Color(0xFF2DD4BF),
      badgeText = "${accountsFound.size + noAccounts.size} Saved",
      testTag = "find_account_results_button",
      onClick = onOpenFilesModal
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedButton(
        onClick = onExportAccountsFound,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AccentEmerald),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = Color(0xFFECFDF5),
          contentColor = AccentEmerald
        ),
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
        onClick = onExportNoAccounts,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AccentBlue),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = Color(0xFFEFF6FF),
          contentColor = AccentBlue
        ),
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

    resultsStatus?.let { statusText ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = null,
          tint = AccentEmerald,
          modifier = Modifier.size(16.dp)
        )
        Text(
          text = statusText,
          color = AccentEmerald,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium
        )
      }
    }

    if (accountsFound.isNotEmpty() || noAccounts.isNotEmpty()) {
      OutlinedButton(
        onClick = onClearResults,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AccentRose),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRose),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("clear_saved_results_button")
      ) {
        Text(
          text = "Clear Saved Results",
          fontFamily = SettingsButtonFont,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp
        )
      }
    }
  }
}

@Composable
internal fun SettingsAccountTab(
  userEmail: String,
  isAdmin: Boolean,
  customUrlFeatureEnabled: Boolean,
  customUrlInput: String,
  urlError: String?,
  fieldColors: TextFieldColors,
  onCustomUrlChange: (String) -> Unit,
  onLoadCustomUrl: () -> Unit,
  onOpenAdminControl: () -> Unit,
  onSignOut: () -> Unit
) {
  LightSectionCard(
    title = "Signed In Account",
    subtitle = userEmail.ifBlank { "Active Session" },
    icon = Icons.Default.Person,
    iconTint = AccentBlue,
    iconBg = Color(0xFFDBEAFE),
    headerAction = {
      Surface(
        color = Color(0xFFECFDF5),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
      ) {
        Text(
          text = if (isAdmin) "ADMIN" else "LIVE",
          color = AccentEmerald,
          fontFamily = SettingsDisplayFont,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
      }
    }
  ) {
    if (isAdmin) {
      GradientSettingsButton(
        text = "SX Admin Control",
        subtitle = "Manage users, bans & app settings",
        icon = Icons.Default.AdminPanelSettings,
        gradientColors = listOf(Color(0xFFB45309), Color(0xFFF59E0B)),
        borderColor = Color(0xFFFCD34D),
        badgeText = "ADMIN",
        testTag = "open_admin_control_button",
        onClick = onOpenAdminControl
      )
    }

    GradientSettingsButton(
      text = "Sign Out",
      subtitle = "Exit current session safely",
      icon = Icons.AutoMirrored.Filled.Logout,
      gradientColors = listOf(Color(0xFFB91C1C), Color(0xFFE11D48)),
      borderColor = Color(0xFFFDA4AF),
      testTag = "sign_out_button",
      onClick = onSignOut
    )
  }

  if (customUrlFeatureEnabled) {
    LightSectionCard(
      title = "Custom Destination",
      subtitle = "Open any http/https link across all 10 windows",
      icon = Icons.Default.Language,
      iconTint = AccentBlue,
      iconBg = Color(0xFFDBEAFE)
    ) {
      OutlinedTextField(
        value = customUrlInput,
        onValueChange = onCustomUrlChange,
        label = { Text("Target URL", color = AccentBlue) },
        placeholder = { Text("https://example.com", color = LightInkMuted) },
        singleLine = true,
        isError = urlError != null,
        supportingText = urlError?.let { errorText ->
          { Text(text = errorText, color = AccentRose) }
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
        gradientColors = listOf(Color(0xFF0284C7), Color(0xFF2563EB)),
        borderColor = Color(0xFF93C5FD),
        testTag = "load_custom_url_button",
        onClick = onLoadCustomUrl
      )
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
                text = "📁 $FILE_ACCOUNTS_FOUND",
                color = Color(0xFF6EE7B7),
                fontFamily = SettingsDisplayFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
              Surface(color = Color(0xFF065F46), shape = RoundedCornerShape(10.dp)) {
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
                  Text(text = "#${idx + 1}  $num", color = Color(0xFFA7F3D0), fontSize = 11.sp)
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
                containerColor = AccentEmerald,
                contentColor = Color.White
              ),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("dialog_download_accounts_found_button")
            ) {
              Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Download: $FILE_ACCOUNTS_FOUND", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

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
                text = "📁 $FILE_NO_ACCOUNTS",
                color = Color(0xFF7DD3FC),
                fontFamily = SettingsDisplayFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
              Surface(color = Color(0xFF0369A1), shape = RoundedCornerShape(10.dp)) {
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
                  Text(text = "#${idx + 1}  $num", color = Color(0xFFBAE6FD), fontSize = 11.sp)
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
                .height(48.dp)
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
