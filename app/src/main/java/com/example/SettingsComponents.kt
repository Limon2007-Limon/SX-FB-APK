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
import androidx.compose.material.icons.filled.Info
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

// Palette tokens matching the floating Control Settings window + bright white inner surface
internal val DarkOuterSurface = Color(0xFF0A1120)
internal val DarkOuterCard = Color(0xFF10192D)
internal val DarkOuterBorder = Color(0xFF1E293B)
internal val LightCanvasBg = Color(0xFFF8FAFC)
internal val LightCardBorder = Color(0xFFE2E8F0)
internal val LightInkPrimary = Color(0xFF0F172A)
internal val LightInkSecondary = Color(0xFF475569)
internal val LightInkMuted = Color(0xFF64748B)
internal val AccentBlue = Color(0xFF2563EB)
internal val AccentEmerald = Color(0xFF059669)
internal val AccentRose = Color(0xFFE11D48)

internal enum class ControlMainTab(val tag: String) {
  SETTINGS("settings"),
  NUMBERS("numbers"),
  RESULTS("results"),
  ACCOUNT("account")
}

internal enum class SettingsSubTab(val label: String, val tag: String) {
  MODE("Mode", "mode"),
  WINDOWS("Windows", "windows"),
  PROXY("Proxy", "proxy"),
  PASSWORD("Password", "password")
}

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
internal fun ControlMainTabPill(
  label: String,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = if (selected) Color(0xFF132544) else Color(0xFF0E1729),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) Color(0xFF38BDF8) else Color(0xFF23324D)
    ),
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .testTag(testTag)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
      Text(
        text = label,
        color = if (selected) Color.White else Color(0xFF94A3B8),
        fontFamily = SettingsButtonFont,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
internal fun DarkQuickBadge(
  text: String,
  textColor: Color,
  containerColor: Color,
  borderColor: Color,
  testTag: String? = null,
  onClick: (() -> Unit)? = null
) {
  val baseModifier = Modifier
    .heightIn(min = if (onClick != null) 48.dp else 30.dp)
    .clip(RoundedCornerShape(10.dp))
    .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
    .let { m -> if (testTag != null) m.testTag(testTag) else m }

  Surface(
    color = containerColor,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, borderColor),
    modifier = baseModifier
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
      Text(
        text = text,
        color = textColor,
        fontFamily = SettingsDisplayFont,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
internal fun LightSummaryChip(
  text: String,
  textColor: Color,
  containerColor: Color,
  borderColor: Color
) {
  Surface(
    color = containerColor,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, borderColor)
  ) {
    Text(
      text = text,
      color = textColor,
      fontFamily = SettingsButtonFont,
      fontSize = 12.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
    )
  }
}

@Composable
internal fun LightInfoBanner(
  text: String,
  modifier: Modifier = Modifier
) {
  Surface(
    color = Color(0xFFEFF6FF),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
    modifier = modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = Icons.Default.Info,
        contentDescription = null,
        tint = AccentBlue,
        modifier = Modifier.size(20.dp)
      )
      Text(
        text = text,
        color = Color(0xFF1E3A8A),
        fontSize = 12.sp,
        lineHeight = 17.sp,
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
internal fun LightSectionCard(
  title: String,
  subtitle: String? = null,
  icon: ImageVector? = null,
  iconTint: Color = AccentBlue,
  iconBg: Color = Color(0xFFDBEAFE),
  modifier: Modifier = Modifier,
  headerAction: (@Composable () -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit
) {
  Surface(
    color = Color.White,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, LightCardBorder),
    shadowElevation = 2.dp,
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (icon != null) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(iconBg),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = iconTint,
              modifier = Modifier.size(20.dp)
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            color = LightInkPrimary,
            fontFamily = SettingsDisplayFont,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              color = LightInkMuted,
              fontSize = 12.sp,
              lineHeight = 16.sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        if (headerAction != null) {
          headerAction()
        }
      }
      content()
    }
  }
}

@Composable
internal fun LightCheckModeCard(
  title: String,
  subtitle: String,
  isSelected: Boolean,
  activeColor: Color,
  icon: ImageVector,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val bg = if (isSelected) activeColor.copy(alpha = 0.08f) else Color(0xFFF8FAFC)
  val border = if (isSelected) activeColor else LightCardBorder
  Surface(
    color = bg,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(if (isSelected) 1.75.dp else 1.dp, border),
    modifier = modifier
      .heightIn(min = 96.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag(testTag)
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (isSelected) activeColor else LightInkSecondary,
          modifier = Modifier.size(18.dp)
        )
        Text(
          text = title,
          color = if (isSelected) activeColor else LightInkPrimary,
          fontFamily = SettingsDisplayFont,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        if (isSelected) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Active",
            tint = activeColor,
            modifier = Modifier.size(18.dp)
          )
        }
      }
      Text(
        text = subtitle,
        color = LightInkMuted,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
      )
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
      .heightIn(min = 54.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(
        brush = Brush.horizontalGradient(gradientColors.map { it.copy(alpha = alpha) })
      )
      .border(
        width = 1.dp,
        color = borderColor.copy(alpha = if (enabled) 0.85f else 0.35f),
        shape = RoundedCornerShape(14.dp)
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
          .size(34.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = text,
          tint = contentColor,
          modifier = Modifier.size(19.dp)
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = text,
          color = contentColor,
          fontFamily = SettingsButtonFont,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.3.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            color = contentColor.copy(alpha = 0.86f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      if (!badgeText.isNullOrBlank()) {
        Surface(
          color = Color.Black.copy(alpha = 0.24f),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
        ) {
          Text(
            text = badgeText,
            color = contentColor,
            fontFamily = SettingsDisplayFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
          )
        }
      }

      if (trailingIcon != null) {
        Icon(
          imageVector = trailingIcon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(20.dp)
        )
      }
    }
  }
}

@Composable
internal fun SetPasswordSection(
  fieldColors: TextFieldColors,
  automationPassword: String = "",
  newPassword: String = "",
  onNewPasswordChange: ((String) -> Unit)? = null,
  confirmPassword: String = "",
  onConfirmPasswordChange: ((String) -> Unit)? = null,
  statusMessage: String? = null,
  onStatusMessageChange: ((String?) -> Unit)? = null,
  errorMessage: String? = null,
  onErrorMessageChange: ((String?) -> Unit)? = null,
  onSaveAutomationPassword: (String) -> Unit = {},
  onSetPasswordOverride: (suspend (String) -> Result<String>)? = null
) {
  val scope = rememberCoroutineScope()
  var localNewPassword by remember { mutableStateOf(newPassword) }
  var localConfirmPassword by remember { mutableStateOf(confirmPassword) }
  var localStatusMessage by remember { mutableStateOf(statusMessage) }
  var localErrorMessage by remember { mutableStateOf(errorMessage) }

  val effectiveNewPassword = if (onNewPasswordChange != null) newPassword else localNewPassword
  val effectiveConfirmPassword = if (onConfirmPasswordChange != null) confirmPassword else localConfirmPassword
  val effectiveStatusMessage = if (onStatusMessageChange != null) statusMessage else localStatusMessage
  val effectiveErrorMessage = if (onErrorMessageChange != null) errorMessage else localErrorMessage

  fun setNewPwd(v: String) {
    if (onNewPasswordChange != null) onNewPasswordChange(v) else localNewPassword = v
  }
  fun setConfirmPwd(v: String) {
    if (onConfirmPasswordChange != null) onConfirmPasswordChange(v) else localConfirmPassword = v
  }
  fun setStatus(v: String?) {
    if (onStatusMessageChange != null) onStatusMessageChange(v) else localStatusMessage = v
  }
  fun setError(v: String?) {
    if (onErrorMessageChange != null) onErrorMessageChange(v) else localErrorMessage = v
  }

  var showPasswordForm by remember { mutableStateOf(true) }
  var showNewPassword by remember { mutableStateOf(false) }
  var showConfirmPassword by remember { mutableStateOf(false) }
  var showCurrentPassword by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }

  val hasPassword = automationPassword.isNotBlank()

  LightSectionCard(
    title = "Automation Password",
    subtitle = if (hasPassword) "Used automatically across Create Account windows" else "Configure a default password (minimum 6 chars)",
    icon = Icons.Default.Key,
    iconTint = Color(0xFF7C3AED),
    iconBg = Color(0xFFF3E8FF),
    headerAction = {
      Surface(
        color = if (hasPassword) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (hasPassword) Color(0xFFA7F3D0) else Color(0xFFFECACA)),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(999.dp))
          .clickable {
            showPasswordForm = !showPasswordForm
            setError(null)
          }
          .testTag("set_password_settings_button")
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            text = if (hasPassword) "SAVED" else "EMPTY",
            color = if (hasPassword) AccentEmerald else AccentRose,
            fontFamily = SettingsDisplayFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  ) {
    Surface(
      color = Color(0xFFF5F3FF),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, Color(0xFFDDD6FE)),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("current_password_card")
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
            text = "Active Password",
            color = Color(0xFF6D28D9),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = if (hasPassword) {
              if (showCurrentPassword) automationPassword else "•".repeat(automationPassword.length.coerceAtLeast(6))
            } else {
              "No password set by default (Empty)"
            },
            color = if (hasPassword) LightInkPrimary else AccentRose,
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
              tint = Color(0xFF7C3AED),
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }
    }

    AnimatedVisibility(
      visible = showPasswordForm,
      enter = fadeIn() + expandVertically(),
      exit = fadeOut() + shrinkVertically()
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        OutlinedTextField(
          value = effectiveNewPassword,
          onValueChange = {
            setNewPwd(it)
            if (effectiveErrorMessage != null) setError(null)
            if (effectiveStatusMessage != null) setStatus(null)
          },
          label = { Text("New Password", color = Color(0xFF5B21B6)) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = "New Password",
              tint = Color(0xFF7C3AED)
            )
          },
          trailingIcon = {
            IconButton(onClick = { showNewPassword = !showNewPassword }) {
              Icon(
                imageVector = if (showNewPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = if (showNewPassword) "Hide Password" else "Show Password",
                tint = LightInkMuted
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
          value = effectiveConfirmPassword,
          onValueChange = {
            setConfirmPwd(it)
            if (effectiveErrorMessage != null) setError(null)
            if (effectiveStatusMessage != null) setStatus(null)
          },
          label = { Text("Confirm Password", color = Color(0xFF5B21B6)) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = "Confirm Password",
              tint = Color(0xFF7C3AED)
            )
          },
          trailingIcon = {
            IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
              Icon(
                imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = if (showConfirmPassword) "Hide Password" else "Show Password",
                tint = LightInkMuted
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

        effectiveStatusMessage?.let { successText ->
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
            Text(text = successText, color = AccentEmerald, fontSize = 12.sp, fontWeight = FontWeight.Medium)
          }
        }

        effectiveErrorMessage?.let { errorText ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Default.ErrorOutline,
              contentDescription = null,
              tint = AccentRose,
              modifier = Modifier.size(16.dp)
            )
            Text(text = errorText, color = AccentRose, fontSize = 12.sp)
          }
        }

        Button(
          onClick = {
            val validationError = validateNewPassword(effectiveNewPassword, effectiveConfirmPassword)
            if (validationError != null) {
              setError(validationError)
              setStatus(null)
              return@Button
            }
            val pwdToSave = effectiveNewPassword
            isSaving = true
            setError(null)
            setStatus(null)
            scope.launch {
              onSaveAutomationPassword(pwdToSave)
              val result = onSetPasswordOverride?.invoke(pwdToSave)
                ?: updateAccountPassword(pwdToSave)
              isSaving = false
              result.onSuccess {
                setStatus("Password successfully set: $pwdToSave")
                setError(null)
                setNewPwd("")
                setConfirmPwd("")
              }.onFailure { err ->
                setStatus("Automation password saved: $pwdToSave")
                val reason = err.message?.takeIf { it.isNotBlank() }
                setError(
                  if (reason != null) "Account login password unchanged: $reason"
                  else "Account login password could not be updated."
                )
                setNewPwd("")
                setConfirmPwd("")
              }
            }
          },
          enabled = !isSaving,
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF7C3AED),
            contentColor = Color.White
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("save_password_button")
        ) {
          if (isSaving) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp)
            )
          } else {
            Text(
              text = "SAVE PASSWORD",
              fontFamily = SettingsButtonFont,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp
            )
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
  onApplyLanguageToAllWindows: (AppLanguage) -> Unit,
  selectedWindow: Int = 1,
  onSelectWindow: ((Int) -> Unit)? = null
) {
  var expanded by remember { mutableStateOf(true) }
  var localSelectedWindow by remember { mutableStateOf(selectedWindow) }
  val activeSelectedWindow = if (onSelectWindow != null) selectedWindow else localSelectedWindow
  fun updateSelectedWindow(id: Int) {
    if (onSelectWindow != null) onSelectWindow(id) else localSelectedWindow = id
  }
  val currentSlotLang = slotLanguages[activeSelectedWindow] ?: defaultLanguage

  var languageInput by remember(activeSelectedWindow, currentSlotLang.shortCode) {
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
            containerColor = AccentEmerald,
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
    text = "Window Language (#1–#10)",
    subtitle = "Window #$activeSelectedWindow: ${currentSlotLang.name} (${currentSlotLang.shortCode})",
    icon = Icons.Default.Tune,
    gradientColors = listOf(Color(0xFF0369A1), Color(0xFF0284C7)),
    borderColor = Color(0xFF38BDF8),
    badgeText = "#$activeSelectedWindow ${currentSlotLang.shortCode}",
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
      color = Color(0xFFF8FAFC),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, LightCardBorder),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "SELECT WINDOW (#1 – #10)",
          color = AccentBlue,
          fontFamily = SettingsDisplayFont,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.8.sp
        )

        val windowRows = (1..LanguageManager.TOTAL_WINDOWS).toList().chunked(5)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          windowRows.forEach { rowIds ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              rowIds.forEach { windowId ->
                val isSelected = windowId == activeSelectedWindow
                val winLang = slotLanguages[windowId] ?: defaultLanguage
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) AccentBlue else Color.White)
                    .border(
                      width = if (isSelected) 1.5.dp else 1.dp,
                      color = if (isSelected) Color(0xFF1D4ED8) else LightCardBorder,
                      shape = RoundedCornerShape(10.dp)
                    )
                    .clickable {
                      updateSelectedWindow(windowId)
                      errorMessage = null
                      statusMessage = null
                    }
                    .testTag("manual_window_select_$windowId"),
                  contentAlignment = Alignment.Center
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      text = "#$windowId",
                      color = if (isSelected) Color.White else LightInkPrimary,
                      fontFamily = SettingsButtonFont,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1
                    )
                    Text(
                      text = winLang.shortCode,
                      color = if (isSelected) Color(0xFFDBEAFE) else LightInkMuted,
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
          text = "Window #$activeSelectedWindow • Active: ${currentSlotLang.name} (${currentSlotLang.shortCode})",
          color = LightInkSecondary,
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
          label = { Text("Language Name or Code", color = AccentBlue) },
          placeholder = { Text("EN, BN, Bengali, Arabic, fr", color = LightInkMuted) },
          singleLine = true,
          colors = fieldColors,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("manual_lang_input")
        )

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("manual_lang_chips_row")
        ) {
          items(LanguageManager.SUPPORTED_LANGUAGES) { lang ->
            val isChosen = lang.shortCode.equals(languageInput.trim(), ignoreCase = true) ||
              lang.name.equals(languageInput.trim(), ignoreCase = true)
            Surface(
              color = if (isChosen) AccentBlue else Color.White,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, if (isChosen) AccentBlue else LightCardBorder),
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
                  color = if (isChosen) Color.White else LightInkPrimary,
                  fontFamily = SettingsButtonFont,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = lang.name,
                  color = if (isChosen) Color(0xFFDBEAFE) else LightInkMuted,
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
              tint = AccentRose,
              modifier = Modifier.size(16.dp)
            )
            Text(text = errorText, color = AccentRose, fontSize = 12.sp)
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
              tint = AccentEmerald,
              modifier = Modifier.size(16.dp)
            )
            Text(text = successText, color = AccentEmerald, fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
                onSetWindowLanguage(activeSelectedWindow, resolved)
                errorMessage = null
                statusMessage = "Window #$activeSelectedWindow set to ${resolved.name} (${resolved.shortCode})"
              }
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = AccentBlue,
              contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("manual_lang_apply_window_button")
          ) {
            Text(
              text = "Set Window #$activeSelectedWindow",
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
            border = BorderStroke(1.dp, AccentEmerald),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = Color(0xFFECFDF5),
              contentColor = AccentEmerald
            ),
            contentPadding = PaddingValues(horizontal = 12.dp),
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
