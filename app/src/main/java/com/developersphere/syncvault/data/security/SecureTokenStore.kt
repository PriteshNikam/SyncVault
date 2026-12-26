package com.developersphere.syncvault.data.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.GeneralSecurityException
import javax.inject.Inject
import javax.inject.Singleton

// Called from okhttp / worker threads only, never from the main thread.
@Singleton
class SecureTokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cipher: TextCipher
) : TokenStore {

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    @Volatile
    private var cachedToken: String? = null

    override fun getToken(): String? {
        cachedToken?.let { return it }
        val stored = prefs.getString(KEY_TOKEN, null) ?: return null
        return try {
            cipher.decrypt(stored).also { cachedToken = it }
        } catch (e: GeneralSecurityException) {
            // key was invalidated, the device will simply register again
            Log.w(TAG, "Stored token could not be decrypted", e)
            clear()
            null
        }
    }

    override fun saveToken(token: String) {
        prefs.edit { putString(KEY_TOKEN, cipher.encrypt(token)) }
        cachedToken = token
    }

    override fun clear() {
        cachedToken = null
        prefs.edit { remove(KEY_TOKEN) }
    }

    private companion object {
        const val TAG = "SecureTokenStore"
        const val PREFS_NAME = "secure_prefs"
        const val KEY_TOKEN = "auth_token"
    }
}
