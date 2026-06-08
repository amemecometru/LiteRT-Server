package com.litert.server.auth

import android.content.Context
import android.util.Base64
import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class CreatedKey(
    val apiKey: ApiKey,
    val fullKey: String
)

class ApiKeyManager(private val context: Context) {

    companion object {
        private const val TAG = "ApiKeyManager"
        private const val PREFS_NAME = "litert_apikeys"
        private const val KEY_KEYS = "api_keys"
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        private const val KEY_PREFIX = "sk-lrt-"
        private const val KEY_BYTES = 24
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun createKey(label: String): CreatedKey {
        val random = SecureRandom()
        val rawBytes = ByteArray(KEY_BYTES)
        random.nextBytes(rawBytes)
        val rawKey = Base64.encodeToString(rawBytes, Base64.NO_WRAP or Base64.URL_SAFE)
        val fullKey = "$KEY_PREFIX$rawKey"
        val keyHash = hashKey(fullKey)
        val id = "key_${System.currentTimeMillis()}_${(1000..9999).random()}"

        val apiKey = ApiKey(
            id = id,
            keyPrefix = fullKey.take(12) + "...",
            keyHash = keyHash,
            label = label
        )
        val keys = loadKeys().toMutableList()
        keys.add(apiKey)
        saveKeys(keys)

        return CreatedKey(apiKey = apiKey, fullKey = fullKey)
    }

    fun validateKey(rawKey: String): ApiKey? {
        val hash = hashKey(rawKey)
        return loadKeys().firstOrNull { it.keyHash == hash && it.isActive }
    }

    fun getKeys(): List<ApiKey> = loadKeys()

    fun revokeKey(id: String) {
        val keys = loadKeys().toMutableList()
        val idx = keys.indexOfFirst { it.id == id }
        if (idx >= 0) {
            keys[idx] = keys[idx].copy(isActive = false)
            saveKeys(keys)
        }
    }

    fun deleteKey(id: String) {
        val keys = loadKeys().toMutableList()
        keys.removeAll { it.id == id }
        saveKeys(keys)
    }

    private fun loadKeys(): List<ApiKey> {
        val raw = prefs.getString(KEY_KEYS, null) ?: return emptyList()
        return try {
            json.decodeFromString<ApiKeyList>(raw).keys
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load keys", e)
            emptyList()
        }
    }

    private fun saveKeys(keys: List<ApiKey>) {
        prefs.edit().putString(KEY_KEYS, json.encodeToString(ApiKeyList(keys))).apply()
    }

    fun hashKey(key: String): String {
        return try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec("LogiclemonAI-ApiKey-Hash".toByteArray(), "HmacSHA256"))
            Base64.encodeToString(mac.doFinal(key.toByteArray()), Base64.NO_WRAP)
        } catch (e: Exception) {
            key.hashCode().toString()
        }
    }

    @Serializable
    data class ApiKeyList(val keys: List<ApiKey>)
}
