package com.example.util

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AppUpdateInfo(
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val updateNotes: String = "",
    val updateUrl: String = ""
) {
    fun isUpdateAvailable(currentVersionCode: Int): Boolean =
        latestVersionCode > currentVersionCode && latestVersionName.isNotBlank()
}

data class AppLockState(
    val isLocked: Boolean = false,
    val lockMessage: String = AppLockManager.DEFAULT_LOCK_MESSAGE,
    val hasServerSync: Boolean = false,
    val updateInfo: AppUpdateInfo = AppUpdateInfo()
)

object AppLockManager {
    const val DEVELOPER_EMAIL = "lee.utusansehari@gmail.com"
    const val DEFAULT_LOCK_MESSAGE =
        "This application is currently locked by the developer. Please contact the developer to restore access."

    private const val PREFS_NAME = "battops_app_lock_cache"
    private const val KEY_IS_LOCKED = "cached_is_locked"
    private const val KEY_LOCK_MESSAGE = "cached_lock_message"
    private const val KEY_LATEST_VERSION_CODE = "cached_latest_version_code"
    private const val KEY_LATEST_VERSION_NAME = "cached_latest_version_name"
    private const val KEY_UPDATE_NOTES = "cached_update_notes"
    private const val KEY_UPDATE_URL = "cached_update_url"
    private const val CONFIG_COLLECTION = "appConfig"
    private const val CONFIG_DOC_ID = "global"

    fun isDeveloperUser(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.isEmailVerified && user.email.equals(DEVELOPER_EMAIL, ignoreCase = true)
    }

    fun isSafeHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("https://", ignoreCase = false)) return false
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        return uri.scheme == "https" && !uri.host.isNullOrBlank()
    }

    private fun parseUpdateInfo(snap: DocumentSnapshot): AppUpdateInfo {
        val versionCode = (snap.getLong("latestVersionCode") ?: 0L).toInt().coerceIn(0, 1_000_000)
        val versionName = snap.getString("latestVersionName").orEmpty().trim().take(40)
        val notes = snap.getString("updateNotes").orEmpty().trim().take(500)
        val url = snap.getString("updateUrl").orEmpty().trim().take(400)
        return AppUpdateInfo(
            latestVersionCode = versionCode,
            latestVersionName = versionName,
            updateNotes = notes,
            updateUrl = if (isSafeHttpsUrl(url)) url else ""
        )
    }

    fun loadCached(context: Context): AppLockState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val locked = prefs.getBoolean(KEY_IS_LOCKED, false)
        val message = prefs.getString(KEY_LOCK_MESSAGE, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_LOCK_MESSAGE
        val cachedUrl = prefs.getString(KEY_UPDATE_URL, "").orEmpty()
        val updateInfo = AppUpdateInfo(
            latestVersionCode = prefs.getInt(KEY_LATEST_VERSION_CODE, 0),
            latestVersionName = prefs.getString(KEY_LATEST_VERSION_NAME, "").orEmpty(),
            updateNotes = prefs.getString(KEY_UPDATE_NOTES, "").orEmpty(),
            updateUrl = if (isSafeHttpsUrl(cachedUrl)) cachedUrl else ""
        )
        return AppLockState(
            isLocked = locked,
            lockMessage = message,
            hasServerSync = false,
            updateInfo = updateInfo
        )
    }

    private fun saveCache(
        context: Context,
        isLocked: Boolean,
        lockMessage: String,
        updateInfo: AppUpdateInfo? = null
    ) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_LOCKED, isLocked)
            .putString(KEY_LOCK_MESSAGE, lockMessage.ifBlank { DEFAULT_LOCK_MESSAGE })
        if (updateInfo != null) {
            editor
                .putInt(KEY_LATEST_VERSION_CODE, updateInfo.latestVersionCode)
                .putString(KEY_LATEST_VERSION_NAME, updateInfo.latestVersionName)
                .putString(KEY_UPDATE_NOTES, updateInfo.updateNotes)
                .putString(KEY_UPDATE_URL, updateInfo.updateUrl)
        }
        editor.apply()
    }

    fun observeLockState(
        context: Context,
        db: FirebaseFirestore
    ): Flow<AppLockState> = callbackFlow {
        val appContext = context.applicationContext
        trySend(loadCached(appContext))

        val reg = db.collection(CONFIG_COLLECTION)
            .document(CONFIG_DOC_ID)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    Log.w("AppLockManager", "Lock listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snap != null && snap.exists()) {
                    val locked = snap.getBoolean("isLocked") ?: false
                    val msg = snap.getString("lockMessage")
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: DEFAULT_LOCK_MESSAGE
                    val updateInfo = parseUpdateInfo(snap)
                    saveCache(appContext, locked, msg, updateInfo)
                    trySend(
                        AppLockState(
                            isLocked = locked,
                            lockMessage = msg,
                            hasServerSync = true,
                            updateInfo = updateInfo
                        )
                    )
                } else if (snap != null) {
                    val emptyUpdate = AppUpdateInfo()
                    saveCache(appContext, false, DEFAULT_LOCK_MESSAGE, emptyUpdate)
                    trySend(
                        AppLockState(
                            isLocked = false,
                            lockMessage = DEFAULT_LOCK_MESSAGE,
                            hasServerSync = true,
                            updateInfo = emptyUpdate
                        )
                    )
                }
            }

        awaitClose { reg.remove() }
    }

    suspend fun fetchUpdateInfo(
        context: Context,
        db: FirebaseFirestore
    ): Result<AppUpdateInfo> {
        return try {
            val snap = db.collection(CONFIG_COLLECTION)
                .document(CONFIG_DOC_ID)
                .get(Source.SERVER)
                .await()
            val updateInfo = if (snap.exists()) parseUpdateInfo(snap) else AppUpdateInfo()
            val locked = if (snap.exists()) (snap.getBoolean("isLocked") ?: false) else false
            val msg = if (snap.exists()) {
                snap.getString("lockMessage")?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_LOCK_MESSAGE
            } else {
                DEFAULT_LOCK_MESSAGE
            }
            saveCache(context.applicationContext, locked, msg, updateInfo)
            Result.success(updateInfo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AppLockManager", "Update check failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun setAppLocked(
        context: Context,
        db: FirebaseFirestore,
        isLocked: Boolean,
        lockMessage: String
    ): Result<Unit> {
        return try {
            val user = Firebase.auth.currentUser
            require(isDeveloperUser(user)) {
                "Only the verified Developer Google account can lock or unlock all devices."
            }
            val cleanMessage = lockMessage.trim().take(240).ifEmpty { DEFAULT_LOCK_MESSAGE }
            val payload = mapOf(
                "isLocked" to isLocked,
                "lockMessage" to cleanMessage,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(CONFIG_COLLECTION)
                .document(CONFIG_DOC_ID)
                .set(payload, SetOptions.merge())
                .await()
            saveCache(context.applicationContext, isLocked, cleanMessage)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AppLockManager", "Failed to update app lock state", e)
            Result.failure(e)
        }
    }

    suspend fun publishUpdateInfo(
        context: Context,
        db: FirebaseFirestore,
        currentLockState: AppLockState,
        latestVersionCode: Int,
        latestVersionName: String,
        updateNotes: String,
        updateUrl: String
    ): Result<AppUpdateInfo> {
        return try {
            val user = Firebase.auth.currentUser
            require(isDeveloperUser(user)) {
                "Only the verified Developer Google account can publish update notices."
            }
            val cleanCode = latestVersionCode.coerceIn(1, 1_000_000)
            val cleanName = latestVersionName.trim().take(40)
            require(cleanName.isNotEmpty()) {
                "Version name is required (e.g. 1.1)."
            }
            val cleanNotes = updateNotes.trim().take(500)
            val cleanUrl = updateUrl.trim().take(400)
            if (cleanUrl.isNotEmpty()) {
                require(isSafeHttpsUrl(cleanUrl)) {
                    "Download link must start with https://"
                }
            }
            val payload = mapOf(
                "isLocked" to currentLockState.isLocked,
                "lockMessage" to currentLockState.lockMessage.trim().take(240).ifEmpty { DEFAULT_LOCK_MESSAGE },
                "latestVersionCode" to cleanCode,
                "latestVersionName" to cleanName,
                "updateNotes" to cleanNotes,
                "updateUrl" to cleanUrl,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(CONFIG_COLLECTION)
                .document(CONFIG_DOC_ID)
                .set(payload, SetOptions.merge())
                .await()
            val saved = AppUpdateInfo(
                latestVersionCode = cleanCode,
                latestVersionName = cleanName,
                updateNotes = cleanNotes,
                updateUrl = cleanUrl
            )
            saveCache(
                context.applicationContext,
                currentLockState.isLocked,
                currentLockState.lockMessage,
                saved
            )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AppLockManager", "Failed to publish update info", e)
            Result.failure(e)
        }
    }
}
