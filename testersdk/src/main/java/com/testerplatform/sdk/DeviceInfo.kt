package com.testerplatform.sdk

import android.os.Build
import org.json.JSONObject
import java.util.Locale
import java.util.TimeZone

// إشارات جهاز محدودة لكشف الاحتيال — بلا أي بيانات شخصية.
internal object DeviceInfo {

    fun isEmulator(): Boolean {
        val fp = Build.FINGERPRINT ?: ""
        return fp.startsWith("generic") ||
            fp.contains("vbox") ||
            fp.contains("test-keys") ||
            (Build.MODEL ?: "").contains("Emulator") ||
            (Build.MODEL ?: "").contains("Android SDK built for") ||
            (Build.MANUFACTURER ?: "").contains("Genymotion") ||
            (Build.HARDWARE ?: "").let { it == "goldfish" || it == "ranchu" } ||
            (Build.PRODUCT ?: "").let { it == "sdk" || it.contains("sdk_") || it.contains("emulator") }
    }

    // هاش بصمة العتاد — تجمّع الأجهزة يُكشف بدون كشف بصمة خام.
    private fun hardwareHash(): String {
        val raw = listOf(Build.BOARD, Build.HARDWARE, Build.MANUFACTURER, Build.DEVICE)
            .joinToString("|") { it ?: "" }
        return Signer.sha256Hex(raw.toByteArray(Charsets.UTF_8))
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("model", Build.MODEL ?: "")
        put("os_version", Build.VERSION.RELEASE ?: "")
        put("is_emulator", isEmulator())
        put("hardware_hash", hardwareHash())
        put("locale", Locale.getDefault().toString())
        put("timezone", TimeZone.getDefault().id)
    }
}
