package com.example

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseRepository(private val db: FirebaseFirestore) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun observeAppConfig(): Flow<AppConfig> = flow {
    val uid = requireUserId()
    val path = "appConfig/global"
    emitAll(
      db.collection("appConfig").document("global")
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: AppConfig()
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeUserProfile(): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun ensureUserProfile(): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val user = auth.currentUser
        ?: return Result.failure(IllegalStateException("Not authenticated"))
      val uid = user.uid
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path

      val snapshot = docRef.get().await()
      val displayName = (
        user.displayName?.takeIf { it.isNotBlank() }
          ?: user.phoneNumber?.takeIf { it.isNotBlank() }
          ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
          ?: "User"
      ).take(100)
      val email = (
        user.email?.takeIf { it.isNotBlank() }
          ?: user.phoneNumber?.takeIf { it.isNotBlank() }
          ?: ""
      ).take(200)

      if (!snapshot.exists()) {
        val payload = mapOf(
          "userId" to uid,
          "displayName" to displayName,
          "email" to email,
          "blocked" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
      } else {
        docRef.update(
          mapOf(
            "displayName" to displayName,
            "email" to email,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun observeWorkspaceSettings(): Flow<WorkspaceSettings?> = flow {
    val uid = requireUserId()
    val path = "users/$uid/workspace/settings"
    emitAll(
      db.collection("users").document(uid).collection("workspace").document("settings")
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(WorkspaceSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun saveWorkspaceSettings(
    activeUrl: String,
    userAgentMode: UserAgentMode
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workspace/settings"
    return try {
      val uid = requireUserId()
      val validUrl = normalizeHttpUrl(activeUrl) ?: URL_FB
      val docRef = db.collection("users").document(uid).collection("workspace").document("settings")
      docPath = docRef.path
      val snapshot = docRef.get().await()
      if (!snapshot.exists()) {
        docRef.set(
          mapOf(
            "userId" to uid,
            "activeUrl" to validUrl.take(500),
            "userAgentMode" to userAgentMode.name,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "activeUrl" to validUrl.take(500),
            "userAgentMode" to userAgentMode.name,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun checkIsAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    if (user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
      return true
    }
    if (user.phoneNumber == ADMIN_PHONE) {
      return true
    }
    return try {
      val adminDoc = db.collection("admins").document(user.uid).get().await()
      adminDoc.exists()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      false
    }
  }

  fun observeAllUsers(): Flow<List<UserProfile>> = flow {
    val uid = requireUserId()
    val path = "users"
    emitAll(
      db.collection("users")
        .snapshots()
        .map { querySnapshot ->
          querySnapshot.documents.mapNotNull { doc ->
            doc.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          }.sortedWith(
            compareByDescending<UserProfile> { it.blocked }
              .thenBy { it.displayName.lowercase() }
          )
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun setUserBlocked(targetUserId: String, blocked: Boolean): Result<Unit> {
    val docPath = "users/$targetUserId"
    return try {
      requireUserId()
      db.collection("users").document(targetUserId)
        .update(
          mapOf(
            "blocked" to blocked,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
    val docPath = "appConfig/global"
    return try {
      requireUserId()
      val validFbUrl = normalizeHttpUrl(config.defaultFbUrl) ?: URL_FB
      val validLtdUrl = normalizeHttpUrl(config.defaultLtdUrl) ?: URL_LTD
      val rawDownloadUrl = config.appDownloadUrl.trim()
      val validDownloadUrl = if (rawDownloadUrl.isEmpty()) {
        ""
      } else {
        normalizeHttpUrl(rawDownloadUrl)?.take(500)
          ?: return Result.failure(IllegalArgumentException("Enter a valid http/https download link"))
      }
      val payload = mapOf(
        "defaultFbUrl" to validFbUrl.take(500),
        "defaultLtdUrl" to validLtdUrl.take(500),
        "noticeMessage" to config.noticeMessage.trim().take(500),
        "maintenanceMode" to config.maintenanceMode,
        "maintenanceMessage" to config.maintenanceMessage.trim().take(500),
        "proxyFeatureEnabled" to config.proxyFeatureEnabled,
        "customUrlFeatureEnabled" to config.customUrlFeatureEnabled,
        "numbersFeatureEnabled" to config.numbersFeatureEnabled,
        "appDownloadUrl" to validDownloadUrl,
        "appLatestVersion" to config.appLatestVersion.trim().take(40),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      val docRef = db.collection("appConfig").document("global")
      val snapshot = docRef.get().await()
      if (!snapshot.exists()) {
        docRef.set(payload).await()
      } else {
        docRef.update(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  companion object {
    const val ADMIN_EMAIL = "limonff908070@gmail.com"
    const val ADMIN_PHONE = "+8801735136559"
  }
}
