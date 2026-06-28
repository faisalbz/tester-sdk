package com.testerplatform.sdk

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID

internal class PlatformApi(
    private val endpoint: String,
    private val appKey: String
) {
    private val client = OkHttpClient()
    private val jsonType = "application/json".toMediaType()

    // POST /v1/bind  (غير موقّع — الجهاز لا يملك مفتاحاً بعد)
    fun bind(bindToken: String, device: JSONObject, integrityToken: String?): JSONObject? {
        val payload = JSONObject().apply {
            put("app_key", appKey)
            put("bind_token", bindToken)
            integrityToken?.let { put("integrity_token", it) }
            put("device", device)
        }

        val req = Request.Builder()
            .url("$endpoint/api/v1/bind")
            .post(payload.toString().toRequestBody(jsonType))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val text = resp.body?.string() ?: return null
            return JSONObject(text)
        }
    }

    // POST /v1/sessions  (موقّع بـ HMAC — نفس صياغة الخادم)
    fun sendSession(installId: String, installToken: String, event: JSONObject): Boolean {
        val body = event.toString()                 // نوقّع ونرسل نفس البايتات
        val timestamp = (System.currentTimeMillis() / 1000L).toString()
        val nonce = "n_" + UUID.randomUUID().toString().replace("-", "").take(16)

        val data = timestamp + "\n" + nonce + "\n" + Signer.sha256Hex(body.toByteArray(Charsets.UTF_8))
        val signature = Signer.hmacBase64(installToken, data)

        val req = Request.Builder()
            .url("$endpoint/api/v1/sessions")
            .post(body.toRequestBody(jsonType))
            .header("X-App-Key", appKey)
            .header("X-Install-Id", installId)
            .header("X-Signature", signature)
            .header("X-Nonce", nonce)
            .header("X-Timestamp", timestamp)
            .build()

        client.newCall(req).execute().use { resp -> return resp.code == 202 }
    }
}
