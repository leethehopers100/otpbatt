package com.example.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object EmployerSecurityManager {

    const val DEFAULT_PASSWORD = "admin01"

    private const val PREFS_NAME = "battops_employer_security"
    private const val KEY_PASSWORD_HASH = "password_hash"
    private const val KEY_PASSWORD_SALT = "password_salt"
    private const val KEY_IS_DEFAULT_PASSWORD = "is_default_password"
    private const val KEY_WHATSAPP_NUMBER = "whatsapp_number"
    private const val KEY_RECOVERY_HASH = "recovery_hash"
    private const val KEY_RECOVERY_SALT = "recovery_salt"
    private const val KEY_RECOVERY_EXPIRES_MS = "recovery_expires_ms"
    private const val RECOVERY_TTL_MS = 15L * 60L * 1000L // 15 minutes

    private val random = SecureRandom()

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasPassword(context: Context): Boolean {
        val p = prefs(context)
        return !p.getString(KEY_PASSWORD_HASH, null).isNullOrBlank() &&
            !p.getString(KEY_PASSWORD_SALT, null).isNullOrBlank()
    }

    fun isUsingDefaultPassword(context: Context): Boolean {
        ensureDefaultPassword(context)
        return prefs(context).getBoolean(KEY_IS_DEFAULT_PASSWORD, false)
    }

    fun ensureDefaultPassword(context: Context) {
        if (!hasPassword(context)) {
            setPasswordInternal(context, DEFAULT_PASSWORD, isDefault = true)
        }
    }

    private fun setPasswordInternal(context: Context, clean: String, isDefault: Boolean) {
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val hash = hashWithSalt(clean, salt)
        prefs(context).edit()
            .putString(KEY_PASSWORD_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_PASSWORD_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putBoolean(KEY_IS_DEFAULT_PASSWORD, isDefault)
            .apply()
    }

    fun setPassword(context: Context, rawPassword: String): Result<Unit> = runCatching {
        val clean = rawPassword.trim()
        require(clean.length >= 4) { "Password must be at least 4 characters." }
        setPasswordInternal(context, clean, isDefault = false)
    }

    fun verifyPassword(context: Context, rawPassword: String): Boolean {
        ensureDefaultPassword(context)
        val p = prefs(context)
        val saltB64 = p.getString(KEY_PASSWORD_SALT, null) ?: return false
        val expectedB64 = p.getString(KEY_PASSWORD_HASH, null) ?: return false
        val salt = runCatching { Base64.decode(saltB64, Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(expectedB64, Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = hashWithSalt(rawPassword.trim(), salt)
        return MessageDigest.isEqual(expected, actual)
    }

    fun getWhatsAppNumber(context: Context): String =
        prefs(context).getString(KEY_WHATSAPP_NUMBER, "").orEmpty()

    fun setWhatsAppNumber(context: Context, rawNumber: String): Result<String> = runCatching {
        val trimmed = rawNumber.trim()
        if (trimmed.isEmpty()) {
            prefs(context).edit().remove(KEY_WHATSAPP_NUMBER).apply()
            return@runCatching ""
        }
        val normalized = normalizeWhatsAppDigits(trimmed)
        require(normalized.length in 8..15) {
            "Enter a valid WhatsApp number (8–15 digits, e.g. 0123456789)."
        }
        prefs(context).edit().putString(KEY_WHATSAPP_NUMBER, trimmed).apply()
        trimmed
    }

    fun normalizeWhatsAppDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") && digits.length in 9..11 -> "6$digits" // Malaysia 01x -> 601x
            else -> digits
        }
    }

    fun maskPhoneNumber(raw: String): String {
        val digits = normalizeWhatsAppDigits(raw)
        if (digits.length < 6) return raw
        val head = digits.take(4)
        val tail = digits.takeLast(3)
        return "+$head •••• $tail"
    }

    fun createRecoveryCode(context: Context): String {
        val codeInt = 100000 + random.nextInt(900000)
        val code = codeInt.toString()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val hash = hashWithSalt(code, salt)
        val expiresAt = System.currentTimeMillis() + RECOVERY_TTL_MS
        prefs(context).edit()
            .putString(KEY_RECOVERY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_RECOVERY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putLong(KEY_RECOVERY_EXPIRES_MS, expiresAt)
            .apply()
        return code
    }

    fun hasPendingRecoveryCode(context: Context): Boolean {
        val p = prefs(context)
        val expires = p.getLong(KEY_RECOVERY_EXPIRES_MS, 0L)
        return expires > System.currentTimeMillis() &&
            !p.getString(KEY_RECOVERY_HASH, null).isNullOrBlank()
    }

    fun verifyAndResetWithRecoveryCode(
        context: Context,
        code: String,
        newPassword: String
    ): Result<Unit> = runCatching {
        val p = prefs(context)
        val expires = p.getLong(KEY_RECOVERY_EXPIRES_MS, 0L)
        require(expires > System.currentTimeMillis()) {
            "Recovery code expired. Request a new code via WhatsApp."
        }
        val saltB64 = p.getString(KEY_RECOVERY_SALT, null)
            ?: throw IllegalStateException("No recovery code found.")
        val expectedB64 = p.getString(KEY_RECOVERY_HASH, null)
            ?: throw IllegalStateException("No recovery code found.")
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expected = Base64.decode(expectedB64, Base64.NO_WRAP)
        val actual = hashWithSalt(code.trim(), salt)
        require(MessageDigest.isEqual(expected, actual)) {
            "Invalid recovery code. Please check your WhatsApp message."
        }
        setPassword(context, newPassword).getOrThrow()
        // Consume recovery code immediately after successful reset
        p.edit()
            .remove(KEY_RECOVERY_HASH)
            .remove(KEY_RECOVERY_SALT)
            .remove(KEY_RECOVERY_EXPIRES_MS)
            .apply()
    }

    fun openWhatsAppRecovery(
        context: Context,
        phoneNumber: String,
        branchName: String,
        recoveryCode: String? = null
    ): Result<Unit> = runCatching {
        val digits = normalizeWhatsAppDigits(phoneNumber)
        require(digits.length in 8..15) { "No valid employer WhatsApp number configured." }
        val message = if (recoveryCode != null) {
            "PB Employer Password Reset ($branchName)\n" +
                "Recovery Code: $recoveryCode\n" +
                "Valid for 15 minutes. Enter this code in the app to set a new employer password."
        } else {
            "PB Employer Settings — WhatsApp recovery test ($branchName)."
        }
        val url = "https://wa.me/$digits?text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            throw ActivityNotFoundException("WhatsApp or a browser is not available on this device.").apply {
                initCause(e)
            }
        }
    }

    fun generatePassword(
        length: Int = 8,
        includeUppercase: Boolean = true,
        includeLowercase: Boolean = true,
        includeNumbers: Boolean = true,
        includeSymbols: Boolean = false
    ): String {
        val safeLen = length.coerceIn(4, 24)
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val lower = "abcdefghjkmnpqrstuvwxyz"
        val digits = "23456789"
        val symbols = "@#$%&*!?-"

        val pools = mutableListOf<String>()
        if (includeUppercase) pools.add(upper)
        if (includeLowercase) pools.add(lower)
        if (includeNumbers) pools.add(digits)
        if (includeSymbols) pools.add(symbols)
        if (pools.isEmpty()) pools.add("0123456789")

        val allChars = pools.joinToString("")
        val chars = mutableListOf<Char>()
        // Ensure at least one character from each enabled pool
        pools.forEach { pool ->
            if (chars.size < safeLen) {
                chars.add(pool[random.nextInt(pool.length)])
            }
        }
        while (chars.size < safeLen) {
            chars.add(allChars[random.nextInt(allChars.length)])
        }
        // Shuffle securely with Fisher-Yates
        for (i in chars.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return chars.joinToString("")
    }

    private fun hashWithSalt(value: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        return digest.digest(value.toByteArray(Charsets.UTF_8))
    }
}
