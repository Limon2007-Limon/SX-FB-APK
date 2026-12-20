package com.example

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AppConfig(
  val defaultFbUrl: String = URL_FB,
  val defaultLtdUrl: String = URL_LTD,
  val noticeMessage: String = "",
  val maintenanceMode: Boolean = false,
  val maintenanceMessage: String = "",
  val proxyFeatureEnabled: Boolean = true,
  val customUrlFeatureEnabled: Boolean = true,
  val numbersFeatureEnabled: Boolean = true,
  val appDownloadUrl: String = "",
  val appLatestVersion: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val blocked: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceSettings(
  val userId: String = "",
  val activeUrl: String = URL_FB,
  val userAgentMode: String = UserAgentMode.ANDROID.name,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun resolveUserAgentMode(): UserAgentMode {
    return UserAgentMode.entries.firstOrNull { it.name == userAgentMode }
      ?: UserAgentMode.ANDROID
  }
}
