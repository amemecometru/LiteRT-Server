package com.litert.server.auth

import android.content.Context
import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class UsageTracker(private val context: Context) {

    companion object {
        private const val TAG = "UsageTracker"
        private const val PREFS_NAME = "litert_usage"
        private const val KEY_USAGE = "usage_records"
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun trackTokens(apiKeyId: String, promptTokens: Int, generatedTokens: Int) {
        val records = loadRecords().toMutableList()
        val idx = records.indexOfFirst { it.apiKeyId == apiKeyId }
        val record = if (idx >= 0) {
            val r = records[idx]
            r.copy(
                promptTokens = r.promptTokens + promptTokens,
                generatedTokens = r.generatedTokens + generatedTokens,
                requestCount = r.requestCount + 1,
                lastRequestAt = System.currentTimeMillis()
            )
        } else {
            UsageRecord(
                apiKeyId = apiKeyId,
                promptTokens = promptTokens.toLong(),
                generatedTokens = generatedTokens.toLong(),
                requestCount = 1,
                lastRequestAt = System.currentTimeMillis()
            )
        }
        if (idx >= 0) records[idx] = record else records.add(record)
        saveRecords(records)
    }

    fun getUsage(apiKeyId: String): UsageRecord {
        return loadRecords().firstOrNull { it.apiKeyId == apiKeyId } ?: UsageRecord(apiKeyId = apiKeyId)
    }

    fun getAllUsage(): List<UsageRecord> = loadRecords()

    fun resetUsage(apiKeyId: String) {
        val records = loadRecords().toMutableList()
        records.removeAll { it.apiKeyId == apiKeyId }
        saveRecords(records)
    }

    fun resetAllUsage() {
        prefs.edit().remove(KEY_USAGE).apply()
    }

    fun estimateTokenCount(text: String): Int {
        return text.length / 4 + 1
    }

    private fun loadRecords(): MutableList<UsageRecord> {
        val raw = prefs.getString(KEY_USAGE, null) ?: return mutableListOf()
        return try {
            json.decodeFromString<UsageList>(raw).records.toMutableList()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load usage", e)
            mutableListOf()
        }
    }

    private fun saveRecords(records: List<UsageRecord>) {
        prefs.edit().putString(KEY_USAGE, json.encodeToString(UsageList(records))).apply()
    }

    @Serializable
    data class UsageList(val records: List<UsageRecord>)
}
