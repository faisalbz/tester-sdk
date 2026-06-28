package com.testerplatform.sdk

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.lifecycle.ProcessLifecycleOwner
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.coroutines.resume

// الواجهة العامة الوحيدة. تهيئة بسطر واحد في Application.onCreate.
object TesterSDK {

    private lateinit var appContext: Context
    private lateinit var api: PlatformApi
    private lateinit var store: SecureStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val tracker = SessionTracker { duration, screens -> handleSession(duration, screens) }

    fun init(context: Context, appKey: String, endpoint: String) {
        appContext = context.applicationContext
        store = SecureStore(appContext)
        api = PlatformApi(endpoint.trimEnd('/'), appKey)

        // عدّ الشاشات أثناء الجلسة (إشارة تفاعل خفيفة).
        (appContext as? Application)?.registerActivityLifecycleCallbacks(object : EmptyActivityCallbacks() {
            override fun onActivityStarted(activity: Activity) { tracker.incScreen() }
        })

        // رصد دورة حياة العملية = بداية/نهاية الجلسة.
        ProcessLifecycleOwner.get().lifecycle.addObserver(tracker)

        // الربط مرة واحدة (يقرأ الـ referrer أول تشغيل).
        scope.launch { ensureBound() }
    }

    // مسار احتياطي: لو فشلت قراءة الـ referrer، يمرّر المضيف الرمز يدوياً.
    fun bindWithToken(bindToken: String) {
        scope.launch { doBind(bindToken) }
    }

    private suspend fun ensureBound() {
        if (store.isBound()) return
        val bindToken = readReferrerBindToken() ?: return  // المسار الاحتياطي: شاشة رمز (لاحقاً)
        doBind(bindToken)
    }

    private fun doBind(bindToken: String) {
        val resp = runCatching {
            api.bind(bindToken, DeviceInfo.toJson(), integrityToken = null)
        }.getOrNull() ?: return

        val id = resp.optString("install_id", "")
        val token = resp.optString("install_token", "")
        if (id.isNotEmpty() && token.isNotEmpty()) {
            store.installId = id
            store.installToken = token
        }
    }

    private fun handleSession(durationMs: Long, screens: Int) {
        val id = store.installId ?: return
        val token = store.installToken ?: return

        scope.launch {
            val event = JSONObject().apply {
                put("event_id", "evt_" + UUID.randomUUID().toString().replace("-", "").take(12))
                put("started_at", isoNowUtc())
                put("duration_ms", durationMs)
                put("foreground_screens", screens)
                put("app_version", appVersion())
            }
            // TODO: عند الفشل، ضعه في طابور دائم (Room) وأعد المحاولة عبر WorkManager.
            runCatching { api.sendSession(id, token, event) }
        }
    }

    private suspend fun readReferrerBindToken(): String? =
        suspendCancellableCoroutine { cont ->
            val client = InstallReferrerClient.newBuilder(appContext).build()
            client.startConnection(object : InstallReferrerStateListener {
                override fun onInstallReferrerSetupFinished(responseCode: Int) {
                    val token = try {
                        if (responseCode == InstallReferrerClient.InstallReferrerResponse.OK) {
                            parseBindToken(client.installReferrer.installReferrer)
                        } else null
                    } catch (e: Exception) {
                        null
                    } finally {
                        client.endConnection()
                    }
                    if (cont.isActive) cont.resume(token)
                }

                override fun onInstallReferrerServiceDisconnected() {
                    if (cont.isActive) cont.resume(null)
                }
            })
        }

    // referrer مثل: "bind_token=abc123&utm_source=platform"
    private fun parseBindToken(referrer: String?): String? {
        if (referrer.isNullOrEmpty()) return null
        return referrer.split("&")
            .map { it.split("=", limit = 2) }
            .firstOrNull { it.size == 2 && it[0] == "bind_token" }
            ?.get(1)
    }

    private fun isoNowUtc(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    private fun appVersion(): String = try {
        val pm = appContext.packageManager
        pm.getPackageInfo(appContext.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }
}
