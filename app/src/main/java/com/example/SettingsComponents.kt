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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

internal val SettingsDisplayFont = FontFamily(
  Font(R.font.space_grotesk, FontWeight.Bold)
)

internal val SettingsButtonFont = FontFamily(
  Font(R.font.outfit, FontWeight.Bold)
)

internal fun validateNewPassword(newPassword: String, confirmPassword: String): String? {
  if (newPassword.length < 6) {
    return "Password must be at least 6 characters."
  }
  if (newPassword != confirmPassword) {
    return "Passwords do not match."
  }
  return null
}

private suspend fun updateAccountPassword(newPassword: String): Result<String> {
  return try {
    val user = Firebase.auth.currentUser
      ?: return Result.failure(IllegalStateException("Please sign in first to set a password."))

    val hasPasswordProvider = user.providerData.any {
      it.providerId == EmailAuthProvider.PROVIDER_ID
    }
    if (hasPasswordProvider) {
      user.updatePassword(newPassword).await()
      Result.success("Password updated successfully.")
    } else {
      val email = user.email?.takeIf { it.isNotBlank() }
        ?: return Result.failure(IllegalStateException("No email address is linked to this account."))
      val credential = EmailAuthProvider.getCredential(email, newPassword)
      user.linkWithCredential(credential).await()
      Result.success("Password set! You can now sign in with email and password too.")
    }
  } catch (e: CancellationException) {
    throw e
  } catch (_: FirebaseAuthRecentLoginRequiredException) {
    Result.failure(
      IllegalStateException("For security, please sign out and sign in again before changing your password.")
    )
  } catch (e: Exception) {
    Result.failure(
      IllegalStateException(sanitizeAuthError(e.localizedMessage, "Could not update password. Please try again."))
    )
  }
}

@Composable
internal fun SettingsSectionCard(
  title: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit
) {
  Surface(
    color = Color(0xFF0F1E36).copy(alpha = 0.94f),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    shadowElevation = 6.dp,
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .width(4.dp)
            .height(16.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(accentColor)
        )
        Text(
          text = title.uppercase(),
          color = accentColor,
          fontFamily = SettingsDisplayFont,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.4.sp
        )
      }
      content()
    }
  }
}

@Composable
internal fun GradientSettingsButton(
  text: String,
  icon: ImageVector,
  gradientColors: List<Color>,
  borderColor: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  enabled: Boolean = true,
  contentColor: Color = Color.White,
  trailingIcon: ImageVector? = null,
  badgeText: String? = null
) {
  val alpha = if (enabled) 1f else 0.5f
  Box(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 56.dp)
      .shadow(
        elevation = if (enabled) 8.dp else 0.dp,
        shape = RoundedCornerShape(15.dp),
        ambientColor = borderColor.copy(alpha = 0.35f),
        spotColor = borderColor.copy(alpha = 0.35f)
      )
      .clip(RoundedCornerShape(15.dp))
      .background(
        brush = Brush.horizontalGradient(gradientColors.map { it.copy(alpha = alpha) })
      )
      .border(
        width = 1.25.dp,
        color = borderColor.copy(alpha = if (enabled) 0.85f else 0.35f),
        shape = RoundedCornerShape(15.dp)
      )
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 10.dp)
      .testTag(testTag),
    contentAlignment = Alignment.CenterStart
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = text,
          tint = contentColor,
          modifier = Modifier.size(20.dp)
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = text,
          color = contentColor,
          fontFamily = SettingsButtonFont,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.6.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            color = contentColor.copy(alpha = 0.82f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      if (!badgeText.isNullOrBlank()) {
        Surface(
          color = Color.Black.copy(alpha = 0.28f),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
        ) {
          Text(
            text = badgeText,
            color = contentColor,
            fontFamily = SettingsDisplayFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
          )
        }
      }

      if (trailingIcon != null) {
        Icon(
          imageVector = trailingIcon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(22.dp)
        )
      }
    }
  }
}

@Composable
internal fun SetPasswordSection(
  fieldColors: TextFieldColors,
  automationPassword: String = "",
  onSaveAutomationPassword: (String) -> Unit = {},
  onSetPasswordOverride: (suspend (String) -> Result<String>)? = null
) {
  val scope = rememberCoroutineScope()
  var expanded by remember { mutableStateOf(false) }
  var newPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var showNewPassword by remember { mutableStateOf(false) }
  var showConfirmPassword by remember { mutableStateOf(false) }
  var showCurrentPassword by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val hasPassword = automationPassword.isNotBlank()

  SettingsSectionCard(
    title = "Account Security",
    accentColor = Color(0xFFC084FC)
  ) {
    GradientSettingsButton(
      text = "Set Password",
      subtitle = if (hasPassword) {
        "Password: $automationPassword • Tap to view/change"
      } else {
        "No password configured (Empty) • Tap to set"
      },
      icon = Icons.Default.Key,
      gradientColors = listOf(Color(0xFF5B21B6), Color(0xFF9333EA), Color(0xFFC026D3)),
      borderColor = Color(0xFFE879F9),
      badgeText = if (hasPassword) "SAVED" else "EMPTY",
      trailingIcon = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
      testTag = "set_password_settings_button",
      onClick = {
        expanded = !expanded
        errorMessage = null
        statusMessage = null
      }
    )

    AnimatedVisibility(
      visible = expanded,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically()
    ) {
      Surface(
        color = Color(0xFF0A1020),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFF7E22CE).copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Current Password Preview Card
          Surface(
            color = Color(0xFF1E1B4B),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("current_password_card")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Active Password:",
                  color = Color(0xFFDDD6FE),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium
                )
                Text(
                  text = if (hasPassword) {
                    if (showCurrentPassword) automationPassword else "•".repeat(automationPassword.length.coerceAtLeast(6))
                  } else {
                    "No password set by default (Empty)"
                  },
                  color = if (hasPassword) Color.White else Color(0xFFFCA5A5),
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              if (hasPassword) {
                IconButton(
                  onClick = { showCurrentPassword = !showCurrentPassword },
                  modifier = Modifier.testTag("toggle_view_current_password")
                ) {
                  Icon(
                    imageVector = if (showCurrentPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (showCurrentPassword) "Hide Password" else "View Password",
                    tint = Color(0xFFC084FC)
                  )
                }
              }
            }
          }

          Text(
            text = "Enter a password (minimum 6 characters). This password will be used automatically across all 10 windows until changed.",
            color = Color(0xFFCBD5E1),
            fontSize = 12.sp,
            lineHeight = 16.sp
          )

          OutlinedTextField(
            value = newPassword,
            onValueChange = {
              newPassword = it
              if (errorMessage != null) errorMessage = null
              if (statusMessage != null) statusMessage = null
            },
            label = { Text("New Password", color = Color(0xFFC4B5FD)) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "New Password",
                tint = Color(0xFFC084FC)
              )
            },
            trailingIcon = {
              IconButton(onClick = { showNewPassword = !showNewPassword }) {
                Icon(
                  imageVector = if (showNewPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (showNewPassword) "Hide Password" else "Show Password",
                  tint = Color(0xFF94A3B8)
                )
              }
            },
            singleLine = true,
            visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("new_password_input")
          )

          OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
              confirmPassword = it
              if (errorMessage != null) errorMessage = null
              if (statusMessage != null) statusMessage = null
            },
            label = { Text("Confirm Password", color = Color(0xFFC4B5FD)) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Confirm Password",
                tint = Color(0xFFC084FC)
              )
            },
            trailingIcon = {
              IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                Icon(
                  imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (showConfirmPassword) "Hide Password" else "Show Password",
                  tint = Color(0xFF94A3B8)
                )
              }
            },
            singleLine = true,
            visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("confirm_password_input")
          )

          errorMessage?.let { errorText ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = errorText,
                color = Color(0xFFFCA5A5),
                fontSize = 12.sp
              )
            }
          }

          statusMessage?.let { successText ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF86EFAC),
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = successText,
                color = Color(0xFF86EFAC),
                fontSize = 12.sp
              )
            }
          }

          Button(
            onClick = {
              val validationError = validateNewPassword(newPassword, confirmPassword)
              if (validationError != null) {
                errorMessage = validationError
                statusMessage = null
                return@Button
              }
              isSaving = true
              errorMessage = null
              statusMessage = null
              scope.launch {
                onSaveAutomationPassword(newPassword)
                val result = onSetPasswordOverride?.invoke(newPassword)
                  ?: updateAccountPassword(newPassword)
                isSaving = false
                result.onSuccess { msg ->
                  statusMessage = "Password successfully set: $newPassword"
                  newPassword = ""
                  confirmPassword = ""
                }.onFailure { err ->
                  statusMessage = "Automation password set: $newPassword"
                  newPassword = ""
                  confirmPassword = ""
                }
              }
            },
            enabled = !isSaving,
            colors = ButtonDefaults.buttonColors(
              containerColor = Color.Transparent,
              contentColor = Color.White,
              disabledContainerColor = Color.Transparent
            ),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("save_password_button")
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(
                  Brush.horizontalGradient(
                    listOf(Color(0xFF7C3AED), Color(0xFFDB2777))
                  )
                ),
              contentAlignment = Alignment.Center
            ) {
              if (isSaving) {
                CircularProgressIndicator(
                  color = Color.White,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(20.dp)
                )
              } else {
                Text(
                  text = "SAVE PASSWORD",
                  color = Color.White,
                  fontFamily = SettingsButtonFont,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun ManualWindowLanguageSection(
  slotLanguages: Map<Int, AppLanguage>,
  defaultLanguage: AppLanguage,
  fieldColors: TextFieldColors,
  onSetWindowLanguage: (Int, AppLanguage) -> Unit,
  onApplyLanguageToAllWindows: (AppLanguage) -> Unit
) {
  var expanded by remember { mutableStateOf(false) }
  var selectedWindow by remember { mutableStateOf(1) }
  val currentSlotLang = slotLanguages[selectedWindow] ?: defaultLanguage

  var languageInput by remember(selectedWindow, currentSlotLang.shortCode) {
    mutableStateOf(currentSlotLang.shortCode)
  }
  var statusMessage by remember { mutableStateOf<String?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var pendingConfirmLanguage by remember { mutableStateOf<AppLanguage?>(null) }

  pendingConfirmLanguage?.let { confirmLang ->
    AlertDialog(
      onDismissRequest = { pendingConfirmLanguage = null },
      modifier = Modifier.testTag("manual_lang_confirm_dialog"),
      containerColor = Color(0xFF0F1E36),
      titleContentColor = Color.White,
      textContentColor = Color(0xFFCBD5E1),
      title = {
        Text(
          text = "Apply Language to All Windows",
          fontFamily = SettingsDisplayFont,
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Text(
          text = "Are you sure you want to use ${confirmLang.name} (${confirmLang.shortCode}) across all 10 windows (#1–#10)?"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            pendingConfirmLanguage = null
            onApplyLanguageToAllWindows(confirmLang)
            errorMessage = null
            statusMessage = "All 10 windows (#1–#10) set to ${confirmLang.name} (${confirmLang.shortCode})"
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF059669),
            contentColor = Color.White
          ),
          modifier = Modifier.testTag("manual_lang_confirm_yes_button")
        ) {
          Text("Confirm", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingConfirmLanguage = null },
          colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF94A3B8)),
          modifier = Modifier.testTag("manual_lang_confirm_cancel_button")
        ) {
          Text("Cancel")
        }
      }
    )
  }

  GradientSettingsButton(
    text = "Window Language",
    subtitle = "Manual per-window (#1–#10) • Window #$selectedWindow: ${currentSlotLang.shortCode}",
    icon = Icons.Default.Tune,
    gradientColors = listOf(Color(0xFF155E75), Color(0xFF0E7490), Color(0xFF0284C7)),
    borderColor = Color(0xFF38BDF8),
    badgeText = "#$selectedWindow ${currentSlotLang.shortCode}",
    trailingIcon = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
    testTag = "manual_window_lang_button",
    onClick = {
      expanded = !expanded
      errorMessage = null
    }
  )

  AnimatedVisibility(
    visible = expanded,
    enter = fadeIn() + expandVertically(),
    exit = fadeOut() + shrinkVertically()
  ) {
    Surface(
      color = Color(0xFF0A1020),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.55f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "SELECT WINDOW NUMBER (#1 – #10)",
          color = Color(0xFF7DD3FC),
          fontFamily = SettingsDisplayFont,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.sp
        )

        val windowRows = (1..LanguageManager.TOTAL_WINDOWS).toList().chunked(5)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          windowRows.forEach { rowIds ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              rowIds.forEach { windowId ->
                val isSelected = windowId == selectedWindow
                val winLang = slotLanguages[windowId] ?: defaultLanguage
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      if (isSelected) {
                        Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF2563EB)))
                      } else {
                        Brush.horizontalGradient(listOf(Color(0xFF142138), Color(0xFF1B2B47)))
                      }
                    )
                    .border(
                      width = if (isSelected) 1.5.dp else 1.dp,
                      color = if (isSelected) Color(0xFF7DD3FC) else Color(0xFF334155),
                      shape = RoundedCornerShape(10.dp)
                    )
                    .clickable {
                      selectedWindow = windowId
                      errorMessage = null
                      statusMessage = null
                    }
                    .testTag("manual_window_select_$windowId"),
                  contentAlignment = Alignment.Center
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      text = "#$windowId",
                      color = Color.White,
                      fontFamily = SettingsButtonFont,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1
                    )
                    Text(
                      text = winLang.shortCode,
                      color = if (isSelected) Color(0xFFE0F2FE) else Color(0xFF94A3B8),
                      fontSize = 10.sp,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1
                    )
                  }
                }
              }
            }
          }
        }

        Text(
          text = "Window #$selectedWindow • Active: ${currentSlotLang.name} (${currentSlotLang.shortCode})",
          color = Color(0xFFCBD5E1),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium
        )

        OutlinedTextField(
          value = languageInput,
          onValueChange = {
            languageInput = it
            if (errorMessage != null) errorMessage = null
            if (statusMessage != null) statusMessage = null
          },
          label = { Text("Language Name or Code", color = Color(0xFF7DD3FC)) },
          placeholder = { Text("EN, BN, Bengali, Arabic, fr", color = Color(0xFF64748B)) },
          singleLine = true,
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("manual_lang_input")
        )

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          items(LanguageManager.SUPPORTED_LANGUAGES) { lang ->
            val isChosen = lang.shortCode.equals(languageInput.trim(), ignoreCase = true) ||
              lang.name.equals(languageInput.trim(), ignoreCase = true)
            Surface(
              color = if (isChosen) Color(0xFF0284C7) else Color(0xFF162744),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(
                width = 1.dp,
                color = if (isChosen) Color(0xFF7DD3FC) else Color(0xFF334155)
              ),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  languageInput = lang.shortCode
                  errorMessage = null
                }
                .testTag("manual_lang_chip_${lang.shortCode.lowercase()}")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
              ) {
                Text(
                  text = lang.shortCode,
                  color = Color.White,
                  fontFamily = SettingsButtonFont,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = lang.name,
                  color = Color(0xFFCBD5E1),
                  fontSize = 11.sp,
                  maxLines = 1
                )
              }
            }
          }
        }

        errorMessage?.let { errorText ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Default.ErrorOutline,
              contentDescription = null,
              tint = Color(0xFFFCA5A5),
              modifier = Modifier.size(16.dp)
            )
            Text(text = errorText, color = Color(0xFFFCA5A5), fontSize = 12.sp)
          }
        }

        statusMessage?.let { successText ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = Color(0xFF86EFAC),
              modifier = Modifier.size(16.dp)
            )
            Text(text = successText, color = Color(0xFF86EFAC), fontSize = 12.sp)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Button(
            onClick = {
              val resolved = LanguageManager.resolveUserInputLanguage(languageInput)
              if (resolved == null) {
                errorMessage = "Enter a valid language name or code (e.g. EN, BN, Arabic, fr)."
                statusMessage = null
              } else {
                onSetWindowLanguage(selectedWindow, resolved)
                errorMessage = null
                statusMessage = "Window #$selectedWindow set to ${resolved.name} (${resolved.shortCode})"
              }
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFF0284C7),
              contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("manual_lang_apply_window_button")
          ) {
            Text(
              text = "Set Window #$selectedWindow",
              fontFamily = SettingsButtonFont,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          OutlinedButton(
            onClick = {
              val resolved = LanguageManager.resolveUserInputLanguage(languageInput)
              if (resolved == null) {
                errorMessage = "Enter a valid language name or code (e.g. EN, BN, Arabic, fr)."
                statusMessage = null
              } else {
                errorMessage = null
                pendingConfirmLanguage = resolved
              }
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFF34D399)),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = Color(0xFF064E3B).copy(alpha = 0.5f),
              contentColor = Color(0xFF6EE7B7)
            ),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("manual_lang_apply_all_button")
          ) {
            Icon(
              imageVector = Icons.Default.DoneAll,
              contentDescription = "Apply Same to All Windows",
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "All",
              fontFamily = SettingsButtonFont,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

