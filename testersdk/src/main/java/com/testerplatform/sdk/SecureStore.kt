package com.testerplatform.sdk

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

// تخزين install_id و install_token مشفّرين (Keystore-backed).
internal class SecureStore(context: Context) {

    private val prefs by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "tester_sdk_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    var installId: String?
        get() = prefs.getString("install_id", null)
        set(v) { prefs.edit().putString("install_id", v).apply() }

    var installToken: String?
        get() = prefs.getString("install_token", null)
        set(v) { prefs.edit().putString("install_token", v).apply() }

    fun isBound(): Boolean = installId != null && installToken != null
}
