package com.example

import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

internal fun sanitizeAuthError(raw: String?, fallback: String = "Authentication failed. Please try again."): String {
  val text = raw?.trim().orEmpty()
  if (text.isEmpty()) return fallback
  val lower = text.lowercase()
  return when {
    lower.contains("supplied auth credential is incorrect") ||
      lower.contains("invalid_login_credentials") ||
      lower.contains("wrong password") ||
      lower.contains("password is invalid") ||
      lower.contains("no user record") ->
      "Incorrect email or password. Please check your details, tap Forgot Password, or use Continue with Google."
    lower.contains("email address is already in use") ->
      "An account with this email already exists. Please Sign In or use Continue with Google."
    lower.contains("too many unsuccessful login") || lower.contains("too many requests") || lower.contains("blocked all requests") ->
      "Too many attempts. Please wait a moment and try again."
    lower.contains("network error") || lower.contains("timed out") ->
      "Network error. Please check your internet connection and try again."
    lower.contains("user has been disabled") ->
      "This account has been disabled."
    else -> text
      .replace(Regex("(?i)firebase\\s*auth|firebase|firestore|identity\\s*platform"), "server")
      .trim()
      .ifEmpty { fallback }
  }
}

internal fun formatAuthException(
  error: Throwable,
  fallback: String = "Authentication failed. Please try again."
): String {
  val firebaseAuthError = generateSequence(error) { it.cause }
    .filterIsInstance<com.google.firebase.auth.FirebaseAuthException>()
    .firstOrNull()
  val mappedByCode = when (firebaseAuthError?.errorCode) {
    "ERROR_INVALID_CREDENTIAL",
    "ERROR_WRONG_PASSWORD",
    "ERROR_USER_NOT_FOUND" ->
      "Incorrect email or password. Please check your details, tap Forgot Password, or use Continue with Google."
    "ERROR_INVALID_EMAIL" ->
      "Please enter a valid email address."
    "ERROR_EMAIL_ALREADY_IN_USE" ->
      "An account with this email already exists. Please Sign In or use Continue with Google."
    "ERROR_WEAK_PASSWORD" ->
      "Password is too weak. Please use at least 6 characters."
    "ERROR_USER_DISABLED" ->
      "This account has been disabled."
    "ERROR_TOO_MANY_REQUESTS" ->
      "Too many attempts. Please wait a moment and try again."
    else -> null
  }
  return mappedByCode ?: sanitizeAuthError(error.localizedMessage ?: error.message, fallback)
}

@Composable
internal fun authFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedTextColor = Color.White,
  unfocusedTextColor = Color.White,
  focusedBorderColor = Color(0xFF60A5FA),
  unfocusedBorderColor = Color(0xFF334155),
  focusedLabelColor = Color(0xFF60A5FA),
  unfocusedLabelColor = Color(0xFF94A3B8),
  focusedLeadingIconColor = Color(0xFF60A5FA),
  unfocusedLeadingIconColor = Color(0xFF94A3B8),
  focusedTrailingIconColor = Color(0xFF94A3B8),
  unfocusedTrailingIconColor = Color(0xFF94A3B8),
  cursorColor = Color(0xFF60A5FA)
)

@Composable
internal fun EmailAuthSection(
  scope: CoroutineScope,
  isBusy: Boolean,
  onBusyChange: (Boolean) -> Unit,
  onSuccess: () -> Unit,
  onError: (String?) -> Unit,
  onInfo: (String?) -> Unit
) {
  var isSignUpMode by remember { mutableStateOf(false) }
  var nameInput by remember { mutableStateOf("") }
  var emailInput by remember { mutableStateOf("") }
  var passwordInput by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    if (isSignUpMode) {
      OutlinedTextField(
        value = nameInput,
        onValueChange = { nameInput = it.take(100) },
        label = { Text("Full Name") },
        leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Full Name") },
        singleLine = true,
        colors = authFieldColors(),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("auth_name_input")
      )
    }

    OutlinedTextField(
      value = emailInput,
      onValueChange = { emailInput = it.trim() },
      label = { Text("Email Address") },
      leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Email") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      colors = authFieldColors(),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("auth_email_input")
    )

    OutlinedTextField(
      value = passwordInput,
      onValueChange = { passwordInput = it },
      label = { Text("Password") },
      leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Password") },
      trailingIcon = {
        IconButton(onClick = { passwordVisible = !passwordVisible }) {
          Icon(
            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
            contentDescription = if (passwordVisible) "Hide Password" else "Show Password"
          )
        }
      },
      singleLine = true,
      visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
      colors = authFieldColors(),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("auth_password_input")
    )

    if (!isSignUpMode) {
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        TextButton(
          onClick = {
            onError(null)
            onInfo(null)
            val email = emailInput.trim()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
              onError("Enter your valid email address first.")
              return@TextButton
            }
            onBusyChange(true)
            scope.launch {
              try {
                Firebase.auth.sendPasswordResetEmail(email).await()
                onInfo("Password reset link sent to $email")
              } catch (e: CancellationException) {
                throw e
              } catch (e: Exception) {
                onError(formatAuthException(e, "Could not send reset email."))
              } finally {
                onBusyChange(false)
              }
            }
          },
          enabled = !isBusy,
          colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF93C5FD)),
          modifier = Modifier.testTag("auth_forgot_password_button")
        ) {
          Text("Forgot Password?", fontSize = 12.sp)
        }
      }
    }

    Button(
      onClick = {
        onError(null)
        onInfo(null)
        val email = emailInput.trim()
        val password = passwordInput
        val name = nameInput.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
          onError("Please enter a valid email address.")
          return@Button
        }
        if (password.length < 6) {
          onError("Password must be at least 6 characters.")
          return@Button
        }
        if (isSignUpMode && name.isEmpty()) {
          onError("Please enter your full name.")
          return@Button
        }
        onBusyChange(true)
        scope.launch {
          try {
            if (isSignUpMode) {
              val result = Firebase.auth.createUserWithEmailAndPassword(email, password).await()
              result.user?.updateProfile(
                userProfileChangeRequest { displayName = name }
              )?.await()
              runCatching {
                result.user?.sendEmailVerification()?.await()
              }
            } else {
              Firebase.auth.signInWithEmailAndPassword(email, password).await()
            }
            onBusyChange(false)
            onSuccess()
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            onBusyChange(false)
            onError(formatAuthException(e))
          }
        }
      },
      enabled = !isBusy,
      colors = ButtonDefaults.buttonColors(
        containerColor = Color(0xFF2563EB),
        contentColor = Color.White
      ),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(50.dp)
        .testTag("auth_email_submit_button")
    ) {
      if (isBusy) {
        CircularProgressIndicator(
          color = Color.White,
          strokeWidth = 2.dp,
          modifier = Modifier.size(20.dp)
        )
      } else {
        Text(
          text = if (isSignUpMode) "Create Account" else "Sign In",
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp
        )
      }
    }

    TextButton(
      onClick = {
        onError(null)
        onInfo(null)
        isSignUpMode = !isSignUpMode
      },
      enabled = !isBusy,
      colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFACC15)),
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("auth_toggle_mode_button")
    ) {
      Text(
        text = if (isSignUpMode) "Already have an account? Sign In" else "New here? Create Account",
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
      )
    }
  }
}
