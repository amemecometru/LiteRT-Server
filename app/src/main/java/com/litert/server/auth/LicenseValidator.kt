package com.litert.server.auth

import android.content.Context
import android.util.Base64
import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@Serializable
data class LicensePayload(
    val customer: String,
    val email: String,
    val features: Int,
    val expiry: Long,
    val nonce: String = ""
)

class LicenseValidator(private val context: Context) {

    companion object {
        private const val TAG = "LicenseValidator"
        private const val PREFS_NAME = "litert_license"
        private const val KEY_LICENSE_DATA = "license_data"

        private const val SECRET = "LogiclemonAI-LiteRT-Server-v1-SecretKey!@#$"

        const val FEATURE_SERVER = 1 shl 0
        const val FEATURE_STREAMING = 1 shl 1
        const val FEATURE_VISION = 1 shl 2
        const val FEATURE_UNLIMITED = 1 shl 3

        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLicenseInfo(): LicenseInfo {
        val raw = prefs.getString(KEY_LICENSE_DATA, null) ?: return LicenseInfo()
        return try {
            val parts = raw.split(".")
            if (parts.size != 2) return LicenseInfo()
            val payloadBytes = Base64.decode(parts[0], Base64.URL_SAFE)
            val payload = payloadBytes.decodeToString()
            val data = json.decodeFromString<LicensePayload>(payload)
            if (!verifySignature(payload, parts[1])) return LicenseInfo()
            if (System.currentTimeMillis() > data.expiry) return LicenseInfo()
            LicenseInfo(
                isActive = true,
                customerName = data.customer,
                customerEmail = data.email,
                expiryTimestamp = data.expiry,
                features = data.features,
                keyHash = hashKey(raw)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode license", e)
            LicenseInfo()
        }
    }

    fun activateLicense(key: String): LicenseActivationResult {
        try {
            val parts = key.split(".")
            if (parts.size != 2) {
                return LicenseActivationResult(false, "Invalid format — expected <payload>.<signature>")
            }
            val payloadBytes = try {
                Base64.decode(parts[0], Base64.URL_SAFE)
            } catch (e: Exception) {
                return LicenseActivationResult(false, "Invalid payload encoding")
            }
            val payload = payloadBytes.decodeToString()
            json.decodeFromString<LicensePayload>(payload)
            if (!verifySignature(payload, parts[1])) {
                return LicenseActivationResult(false, "Signature invalid — key may be tampered")
            }
            val data = json.decodeFromString<LicensePayload>(payload)
            if (System.currentTimeMillis() > data.expiry) {
                return LicenseActivationResult(false, "License expired on ${formatExpiry(data.expiry)}")
            }
            prefs.edit().putString(KEY_LICENSE_DATA, key).apply()
            val info = LicenseInfo(
                isActive = true,
                customerName = data.customer,
                customerEmail = data.email,
                expiryTimestamp = data.expiry,
                features = data.features,
                keyHash = hashKey(key)
            )
            return LicenseActivationResult(true, "Activated for ${data.customer}", info)
        } catch (e: Exception) {
            Log.e(TAG, "Activation failed", e)
            return LicenseActivationResult(false, "Error: ${e.message}")
        }
    }

    fun isLicensed(): Boolean = getLicenseInfo().isActive

    fun hasFeature(featureMask: Int): Boolean {
        val info = getLicenseInfo()
        return info.isActive && (info.features and featureMask) == featureMask
    }

    fun deactivate() {
        prefs.edit().remove(KEY_LICENSE_DATA).apply()
    }

    fun generateLicenseKey(customer: String, email: String, features: Int, expiryDays: Int): String {
        val expiry = System.currentTimeMillis() + expiryDays * 86400000L
        val payload = LicensePayload(
            customer = customer,
            email = email,
            features = features,
            expiry = expiry,
            nonce = (100000..999999).random().toString()
        )
        val payloadJson = json.encodeToString(payload)
        val payloadB64 = Base64.encodeToString(
            payloadJson.toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP
        )
        val sig = sign(payloadJson)
        return "$payloadB64.$sig"
    }

    private fun sign(data: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(SECRET.toByteArray(), "HmacSHA256"))
        return Base64.encodeToString(mac.doFinal(data.toByteArray()), Base64.URL_SAFE or Base64.NO_WRAP)
    }

    private fun verifySignature(payload: String, signature: String): Boolean {
        return try {
            val expected = sign(payload)
            expected == signature
        } catch (e: Exception) {
            false
        }
    }

    private fun hashKey(key: String): String {
        return try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(SECRET.toByteArray(), "HmacSHA256"))
            Base64.encodeToString(mac.doFinal(key.toByteArray()), Base64.NO_WRAP).take(16)
        } catch (e: Exception) {
            key.take(16).hashCode().toString()
        }
    }

    private fun formatExpiry(ts: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = ts }
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
    }
}
