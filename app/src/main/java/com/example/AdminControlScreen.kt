package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private enum class AdminTab(val label: String) {
  USERS("Users"),
  CONFIG("App Config")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminControlScreen(
  currentUserId: String,
  appConfig: AppConfig,
  repository: FirebaseRepository,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var selectedTab by remember { mutableStateOf(AdminTab.USERS) }
  var users by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
  var isLoadingUsers by remember { mutableStateOf(true) }
  var usersError by remember { mutableStateOf<String?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var pendingBanTarget by remember { mutableStateOf<Pair<UserProfile, Boolean>?>(null) }
  var busyUserIds by remember { mutableStateOf<Set<String>>(emptySet()) }

  // Config editor states
  var fbUrlInput by remember(appConfig.defaultFbUrl) { mutableStateOf(appConfig.defaultFbUrl) }
  var ltdUrlInput by remember(appConfig.defaultLtdUrl) { mutableStateOf(appConfig.defaultLtdUrl) }
  var noticeInput by remember(appConfig.noticeMessage) { mutableStateOf(appConfig.noticeMessage) }
  var maintenanceMode by remember(appConfig.maintenanceMode) { mutableStateOf(appConfig.maintenanceMode) }
  var maintenanceMsgInput by remember(appConfig.maintenanceMessage) {
    mutableStateOf(appConfig.maintenanceMessage)
  }
  var proxyEnabled by remember(appConfig.proxyFeatureEnabled) {
    mutableStateOf(appConfig.proxyFeatureEnabled)
  }
  var customUrlEnabled by remember(appConfig.customUrlFeatureEnabled) {
    mutableStateOf(appConfig.customUrlFeatureEnabled)
  }
  var numbersEnabled by remember(appConfig.numbersFeatureEnabled) {
    mutableStateOf(appConfig.numbersFeatureEnabled)
  }
  var downloadUrlInput by remember(appConfig.appDownloadUrl) {
    mutableStateOf(appConfig.appDownloadUrl)
  }
  var latestVersionInput by remember(appConfig.appLatestVersion) {
    mutableStateOf(appConfig.appLatestVersion)
  }
  var isSavingConfig by remember { mutableStateOf(false) }

  LaunchedEffect(currentUserId) {
    isLoadingUsers = true
    usersError = null
    repository.observeAllUsers()
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        usersError = sanitizeAuthError(
          firestoreError?.localizedMessage ?: error.localizedMessage,
          "Failed to load users"
        )
        isLoadingUsers = false
      }
      .collect { list ->
        users = list
        usersError = null
        isLoadingUsers = false
      }
  }

  val filteredUsers = remember(users, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) users
    else users.filter {
      it.displayName.lowercase().contains(q) ||
        it.email.lowercase().contains(q) ||
        it.userId.lowercase().contains(q)
    }
  }

  val bannedCount = remember(users) { users.count { it.blocked } }
  val activeCount = remember(users, bannedCount) { users.size - bannedCount }

  pendingBanTarget?.let { (target, newBlocked) ->
    AlertDialog(
      onDismissRequest = { pendingBanTarget = null },
      containerColor = Color(0xFF0F1E36),
      titleContentColor = Color.White,
      textContentColor = Color(0xFFCBD5E1),
      title = {
        Text(
          text = if (newBlocked) "Ban User" else "Unban User",
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        val label = target.displayName.ifBlank { target.email.ifBlank { target.userId } }
        Text(
          text = if (newBlocked) {
            "Are you sure you want to ban $label? They will immediately lose access to SX FB."
          } else {
            "Restore SX FB access for $label?"
          }
        )
      },
      confirmButton = {
        Button(
          onClick = {
            pendingBanTarget = null
            busyUserIds = busyUserIds + target.userId
            scope.launch {
              val result = repository.setUserBlocked(target.userId, newBlocked)
              busyUserIds = busyUserIds - target.userId
              result.onSuccess {
                snackbarHostState.showSnackbar(
                  if (newBlocked) "User banned successfully" else "User unbanned successfully"
                )
              }.onFailure { err ->
                snackbarHostState.showSnackbar(sanitizeAuthError(err.localizedMessage, "Action failed"))
              }
            }
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = if (newBlocked) KRedDark else Color(0xFF16A34A),
            contentColor = Color.White
          ),
          modifier = Modifier.testTag("confirm_ban_dialog_button")
        ) {
          Text(if (newBlocked) "Ban" else "Unban")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingBanTarget = null },
          colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF94A3B8))
        ) {
          Text("Cancel")
        }
      }
    )
  }

  Scaffold(
    containerColor = Color(0xFF0B1220),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = Color(0xFF0F1E36),
          titleContentColor = Color.White
        ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("admin_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = Color.White
            )
          }
        },
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Image(
              painter = painterResource(id = R.drawable.sx_fb_logo_1797718355855),
              contentDescription = "SX Admin Control Logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
            )
            Column {
              Text(
                text = "SX Admin Control",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "SX FB Management",
                color = Color(0xFFFACC15),
                fontSize = 11.sp,
                maxLines = 1
              )
            }
          }
        }
      )
    },
    modifier = Modifier
      .fillMaxSize()
      .testTag("admin_control_screen")
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Tab Switcher
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        AdminTab.entries.forEach { tab ->
          val selected = selectedTab == tab
          Surface(
            color = if (selected) Color(0xFF2563EB) else Color(0xFF0F1E36),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
              width = 1.dp,
              color = if (selected) Color(0xFF60A5FA) else Color(0xFF1E3A5F)
            ),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("admin_tab_${tab.name.lowercase()}"),
            onClick = { selectedTab = tab }
          ) {
            Row(
              modifier = Modifier.fillMaxSize(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = if (tab == AdminTab.USERS) Icons.Default.Group else Icons.Default.Tune,
                contentDescription = tab.label,
                tint = if (selected) Color.White else Color(0xFF94A3B8),
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = tab.label,
                color = if (selected) Color.White else Color(0xFFCBD5E1),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1
              )
            }
          }
        }
      }

      when (selectedTab) {
        AdminTab.USERS -> {
          // Summary Stats
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            AdminStatCard("Total", users.size.toString(), Color(0xFF38BDF8), Modifier.weight(1f))
            AdminStatCard("Active", activeCount.toString(), Color(0xFF22C55E), Modifier.weight(1f))
            AdminStatCard("Banned", bannedCount.toString(), Color(0xFFEF4444), Modifier.weight(1f))
          }

          // Search Box
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search name or email...", color = Color(0xFF64748B)) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search Users",
                tint = Color(0xFF94A3B8)
              )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = adminFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_user_search_input")
          )

          when {
            isLoadingUsers -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF60A5FA))
              }
            }
            usersError != null -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                  text = usersError ?: "Unable to load users",
                  color = Color(0xFFFCA5A5),
                  fontSize = 14.sp
                )
              }
            }
            filteredUsers.isEmpty() -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "No users",
                    tint = Color(0xFF475569),
                    modifier = Modifier.size(48.dp)
                  )
                  Text(
                    text = if (users.isEmpty()) "No registered users yet." else "No matching users.",
                    color = Color(0xFF94A3B8),
                    fontSize = 14.sp
                  )
                }
              }
            }
            else -> {
              LazyColumn(
                modifier = Modifier
                  .fillMaxSize()
                  .testTag("admin_users_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
              ) {
                items(filteredUsers, key = { it.userId }) { profile ->
                  val isSelf = profile.userId == currentUserId
                  val isBusy = busyUserIds.contains(profile.userId)
                  UserManageCard(
                    profile = profile,
                    isSelf = isSelf,
                    isBusy = isBusy,
                    onToggleBan = {
                      pendingBanTarget = profile to !profile.blocked
                    }
                  )
                }
              }
            }
          }
        }

        AdminTab.CONFIG -> {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Surface(
              color = Color(0xFF0F1E36),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, Color(0xFFFACC15).copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_app_download_card")
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Download App",
                    tint = Color(0xFFFACC15),
                    modifier = Modifier.size(20.dp)
                  )
                  Text(
                    text = "Download SX FB App",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                  )
                }
                Text(
                  text = "Save your external SX FB download link (Google Drive, GitHub, or website). Tap Download App to open safely in browser.",
                  color = Color(0xFF94A3B8),
                  fontSize = 11.sp
                )
                OutlinedTextField(
                  value = downloadUrlInput,
                  onValueChange = { downloadUrlInput = it.take(500) },
                  label = { Text("Download Link (http/https)") },
                  placeholder = {
                    Text("https://example.com/sx-fb.apk", color = Color(0xFF64748B))
                  },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                  colors = adminFieldColors(),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_download_url_input")
                )
                OutlinedTextField(
                  value = latestVersionInput,
                  onValueChange = { latestVersionInput = it.take(40) },
                  label = { Text("Latest Version") },
                  placeholder = { Text("e.g. 1.0.0", color = Color(0xFF64748B)) },
                  singleLine = true,
                  colors = adminFieldColors(),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_latest_version_input")
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Button(
                    onClick = {
                      val normalized = normalizeHttpUrl(downloadUrlInput)
                      if (normalized == null) {
                        scope.launch {
                          snackbarHostState.showSnackbar("Enter a valid http/https download link first")
                        }
                      } else {
                        runCatching {
                          val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
                          context.startActivity(intent)
                        }.onFailure {
                          scope.launch {
                            snackbarHostState.showSnackbar("No browser found to open link")
                          }
                        }
                      }
                    },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = Color(0xFF16A34A),
                      contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("admin_download_app_button")
                  ) {
                    Icon(
                      imageVector = Icons.Default.Download,
                      contentDescription = "Download App",
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Download App",
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 13.sp,
                      maxLines = 1
                    )
                  }
                  OutlinedButton(
                    onClick = {
                      val normalized = normalizeHttpUrl(downloadUrlInput)
                      if (normalized == null) {
                        scope.launch {
                          snackbarHostState.showSnackbar("No valid download link to copy")
                        }
                      } else {
                        val clipboard =
                          context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("SX FB Download", normalized))
                        scope.launch {
                          snackbarHostState.showSnackbar("Download link copied")
                        }
                      }
                    },
                    border = BorderStroke(1.dp, Color(0xFF60A5FA)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF93C5FD)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                      .height(48.dp)
                      .testTag("admin_copy_download_link_button")
                  ) {
                    Icon(
                      imageVector = Icons.Default.ContentCopy,
                      contentDescription = "Copy Link",
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", fontSize = 13.sp, maxLines = 1)
                  }
                }
              }
            }

            Surface(
              color = Color(0xFF0F1E36),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, Color(0xFF1E3A5F)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Text(
                  text = "App Status & Notice",
                  color = Color.White,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 15.sp
                )
                AdminToggleRow(
                  label = "Maintenance Mode",
                  description = "Locks SX FB for users with a maintenance message",
                  checked = maintenanceMode,
                  onCheckedChange = { maintenanceMode = it },
                  tag = "admin_maintenance_switch"
                )
                OutlinedTextField(
                  value = maintenanceMsgInput,
                  onValueChange = { maintenanceMsgInput = it.take(500) },
                  label = { Text("Maintenance Message") },
                  colors = adminFieldColors(),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                  value = noticeInput,
                  onValueChange = { noticeInput = it.take(500) },
                  label = { Text("Global Notice Banner") },
                  placeholder = { Text("Leave empty to hide", color = Color(0xFF64748B)) },
                  colors = adminFieldColors(),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth()
                )
              }
            }

            Surface(
              color = Color(0xFF0F1E36),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, Color(0xFF1E3A5F)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Text(
                  text = "Default URLs",
                  color = Color.White,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 15.sp
                )
                OutlinedTextField(
                  value = fbUrlInput,
                  onValueChange = { fbUrlInput = it },
                  label = { Text("Default FB URL") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                  colors = adminFieldColors(),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                  value = ltdUrlInput,
                  onValueChange = { ltdUrlInput = it },
                  label = { Text("Default Ltd URL") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                  colors = adminFieldColors(),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth()
                )
              }
            }

            Surface(
              color = Color(0xFF0F1E36),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, Color(0xFF1E3A5F)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "Feature Toggles",
                  color = Color.White,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 15.sp
                )
                AdminToggleRow(
                  label = "Proxy Settings",
                  description = "Show or hide Proxy options in Settings",
                  checked = proxyEnabled,
                  onCheckedChange = { proxyEnabled = it },
                  tag = "admin_proxy_feature_switch"
                )
                AdminToggleRow(
                  label = "Custom URL",
                  description = "Show or hide Custom URL loader",
                  checked = customUrlEnabled,
                  onCheckedChange = { customUrlEnabled = it },
                  tag = "admin_custom_url_feature_switch"
                )
                AdminToggleRow(
                  label = "Numbers List",
                  description = "Show or hide Serial Numbers manager",
                  checked = numbersEnabled,
                  onCheckedChange = { numbersEnabled = it },
                  tag = "admin_numbers_feature_switch"
                )
              }
            }

            Button(
              onClick = {
                val validFb = normalizeHttpUrl(fbUrlInput)
                val validLtd = normalizeHttpUrl(ltdUrlInput)
                val trimmedDownload = downloadUrlInput.trim()
                val validDownload = if (trimmedDownload.isEmpty()) {
                  ""
                } else {
                  normalizeHttpUrl(trimmedDownload)
                }
                if (validFb == null || validLtd == null || validDownload == null) {
                  scope.launch {
                    snackbarHostState.showSnackbar("Enter valid http/https URLs before saving")
                  }
                  return@Button
                }
                isSavingConfig = true
                scope.launch {
                  val res = repository.saveAppConfig(
                    AppConfig(
                      defaultFbUrl = validFb,
                      defaultLtdUrl = validLtd,
                      noticeMessage = noticeInput,
                      maintenanceMode = maintenanceMode,
                      maintenanceMessage = maintenanceMsgInput,
                      proxyFeatureEnabled = proxyEnabled,
                      customUrlFeatureEnabled = customUrlEnabled,
                      numbersFeatureEnabled = numbersEnabled,
                      appDownloadUrl = validDownload,
                      appLatestVersion = latestVersionInput
                    )
                  )
                  isSavingConfig = false
                  res.onSuccess {
                    snackbarHostState.showSnackbar("Config saved and synced live!")
                  }.onFailure { err ->
                    snackbarHostState.showSnackbar(sanitizeAuthError(err.localizedMessage, "Save failed"))
                  }
                }
              },
              enabled = !isSavingConfig,
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF2563EB),
                contentColor = Color.White
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_save_config_button")
            ) {
              if (isSavingConfig) {
                CircularProgressIndicator(
                  color = Color.White,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(20.dp)
                )
              } else {
                Icon(
                  imageVector = Icons.Default.Save,
                  contentDescription = "Save Config",
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save & Push Live Config", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminStatCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    color = Color(0xFF0F1E36),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, Color(0xFF1E3A5F)),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = value,
        color = accent,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = label,
        color = Color(0xFF94A3B8),
        fontSize = 11.sp
      )
    }
  }
}

@Composable
private fun UserManageCard(
  profile: UserProfile,
  isSelf: Boolean,
  isBusy: Boolean,
  onToggleBan: () -> Unit
) {
  Surface(
    color = Color(0xFF0F1E36),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(
      width = 1.dp,
      color = if (profile.blocked) Color(0xFFEF4444).copy(alpha = 0.6f) else Color(0xFF1E3A5F)
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_user_card_${profile.userId}")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Box(
        modifier = Modifier
          .size(10.dp)
          .clip(CircleShape)
          .background(if (profile.blocked) Color(0xFFEF4444) else Color(0xFF22C55E))
      )
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = profile.displayName.ifBlank { "Unnamed User" },
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
          )
          if (isSelf) {
            Surface(
              color = Color(0xFFFACC15).copy(alpha = 0.18f),
              shape = RoundedCornerShape(6.dp)
            ) {
              Text(
                text = "You",
                color = Color(0xFFFACC15),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
          }
        }
        Text(
          text = profile.email.ifBlank { profile.userId },
          color = Color(0xFF94A3B8),
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = if (profile.blocked) "Status: Banned" else "Status: Active",
          color = if (profile.blocked) Color(0xFFFCA5A5) else Color(0xFF86EFAC),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium
        )
      }

      if (!isSelf) {
        Button(
          onClick = onToggleBan,
          enabled = !isBusy,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (profile.blocked) Color(0xFF16A34A) else KRedDark,
            contentColor = Color.White
          ),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("admin_toggle_ban_${profile.userId}")
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(16.dp)
            )
          } else {
            Icon(
              imageVector = if (profile.blocked) Icons.Default.CheckCircle else Icons.Default.Block,
              contentDescription = if (profile.blocked) "Unban User" else "Ban User",
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (profile.blocked) "Unban" else "Ban",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AdminToggleRow(
  label: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(text = label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
      Text(text = description, color = Color(0xFF94A3B8), fontSize = 11.sp)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(tag)
    )
  }
}

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedTextColor = Color.White,
  unfocusedTextColor = Color.White,
  focusedBorderColor = Color(0xFF60A5FA),
  unfocusedBorderColor = Color(0xFF334155),
  focusedLabelColor = Color(0xFF60A5FA),
  unfocusedLabelColor = Color(0xFF94A3B8),
  cursorColor = Color(0xFF60A5FA)
)
