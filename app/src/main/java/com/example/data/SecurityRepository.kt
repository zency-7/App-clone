package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.vaultPrefs: DataStore<Preferences> by preferencesDataStore(name = "dualvault_security")

enum class AutoLockOption(val label: String, val timeoutMs: Long) {
    IMMEDIATELY("Immediately", 0L),
    ONE_MINUTE("After 1 min", 60_000L),
    FIVE_MINUTES("After 5 min", 300_000L),
    ON_EXIT("On app exit only", Long.MAX_VALUE)
}

data class SecuritySettings(
    val pinEnabled: Boolean = false,
    val pinLength: Int = 4,
    val autoLockTimeoutMs: Long = 0L,
    val flagSecureEnabled: Boolean = true,
    val failedAttempts: Int = 0,
    val lockoutUntilMs: Long = 0L,
    val lastBackgroundedAtMs: Long = 0L,
    val gridLayout: Boolean = true
)

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class Wrong(val remainingBeforeLockout: Int) : PinVerifyResult
    data class LockedOut(val unlockAtMs: Long) : PinVerifyResult
}

class SecurityRepository(private val context: Context) {

    private object Keys {
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_LENGTH = intPreferencesKey("pin_length")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val AUTO_LOCK_MS = longPreferencesKey("auto_lock_ms")
        val FLAG_SECURE = booleanPreferencesKey("flag_secure")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val LOCKOUT_UNTIL = longPreferencesKey("lockout_until")
        val LAST_BACKGROUNDED = longPreferencesKey("last_backgrounded")
        val GRID_LAYOUT = booleanPreferencesKey("grid_layout")
    }

    val settingsFlow: Flow<SecuritySettings> = context.vaultPrefs.data.map { prefs ->
        SecuritySettings(
            pinEnabled = prefs[Keys.PIN_ENABLED] == true &&
                !prefs[Keys.PIN_HASH].isNullOrEmpty() &&
                !prefs[Keys.PIN_SALT].isNullOrEmpty(),
            pinLength = (prefs[Keys.PIN_LENGTH] ?: 4).let { if (it == 6) 6 else 4 },
            autoLockTimeoutMs = prefs[Keys.AUTO_LOCK_MS] ?: 0L,
            flagSecureEnabled = prefs[Keys.FLAG_SECURE] ?: true,
            failedAttempts = prefs[Keys.FAILED_ATTEMPTS] ?: 0,
            lockoutUntilMs = prefs[Keys.LOCKOUT_UNTIL] ?: 0L,
            lastBackgroundedAtMs = prefs[Keys.LAST_BACKGROUNDED] ?: 0L,
            gridLayout = prefs[Keys.GRID_LAYOUT] ?: true
        )
    }

    suspend fun getSettings(): SecuritySettings = settingsFlow.first()

    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        context.vaultPrefs.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = true
            prefs[Keys.PIN_LENGTH] = if (pin.length == 6) 6 else 4
            prefs[Keys.PIN_SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[Keys.PIN_HASH] = Base64.encodeToString(hash, Base64.NO_WRAP)
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun removePin() {
        context.vaultPrefs.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun verifyPin(pin: String): PinVerifyResult {
        val prefs = context.vaultPrefs.data.first()
        val now = System.currentTimeMillis()
        val lockoutUntil = prefs[Keys.LOCKOUT_UNTIL] ?: 0L
        if (now < lockoutUntil) {
            return PinVerifyResult.LockedOut(lockoutUntil)
        }

        val saltB64 = prefs[Keys.PIN_SALT].orEmpty()
        val hashB64 = prefs[Keys.PIN_HASH].orEmpty()
        if (saltB64.isEmpty() || hashB64.isEmpty()) {
            return PinVerifyResult.Success
        }

        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expected = Base64.decode(hashB64, Base64.NO_WRAP)
        val actual = pbkdf2(pin, salt)

        return if (MessageDigest.isEqual(expected, actual)) {
            context.vaultPrefs.edit { edit ->
                edit[Keys.FAILED_ATTEMPTS] = 0
                edit[Keys.LOCKOUT_UNTIL] = 0L
            }
            PinVerifyResult.Success
        } else {
            val attempts = (prefs[Keys.FAILED_ATTEMPTS] ?: 0) + 1
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                val until = now + LOCKOUT_DURATION_MS
                context.vaultPrefs.edit { edit ->
                    edit[Keys.FAILED_ATTEMPTS] = 0
                    edit[Keys.LOCKOUT_UNTIL] = until
                }
                PinVerifyResult.LockedOut(until)
            } else {
                context.vaultPrefs.edit { edit ->
                    edit[Keys.FAILED_ATTEMPTS] = attempts
                }
                PinVerifyResult.Wrong(MAX_FAILED_ATTEMPTS - attempts)
            }
        }
    }

    suspend fun setAutoLockTimeout(timeoutMs: Long) {
        context.vaultPrefs.edit { it[Keys.AUTO_LOCK_MS] = timeoutMs }
    }

    suspend fun setFlagSecure(enabled: Boolean) {
        context.vaultPrefs.edit { it[Keys.FLAG_SECURE] = enabled }
    }

    suspend fun setGridLayout(isGrid: Boolean) {
        context.vaultPrefs.edit { it[Keys.GRID_LAYOUT] = isGrid }
    }

    suspend fun recordBackgroundedAt(timestampMs: Long) {
        context.vaultPrefs.edit { it[Keys.LAST_BACKGROUNDED] = timestampMs }
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    companion object {
        private const val PBKDF2_ITERATIONS = 12_000
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
    }
}
