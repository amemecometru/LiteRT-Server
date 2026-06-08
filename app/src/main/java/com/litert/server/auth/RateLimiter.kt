package com.litert.server.auth

import android.util.Log

class RateLimiter(
    private val maxRequests: Int = 60,
    private val windowMs: Long = 60_000L
) {

    companion object {
        private const val TAG = "RateLimiter"
    }

    private data class Bucket(
        val timestamps: MutableList<Long> = mutableListOf()
    )

    private val buckets = mutableMapOf<String, Bucket>()

    fun isAllowed(key: String): Boolean {
        val now = System.currentTimeMillis()
        val bucket = buckets.getOrPut(key) { Bucket() }

        synchronized(bucket) {
            bucket.timestamps.removeAll { now - it > windowMs }
            if (bucket.timestamps.size >= maxRequests) {
                Log.w(TAG, "Rate limit exceeded for $key (${bucket.timestamps.size}/$maxRequests)")
                return false
            }
            bucket.timestamps.add(now)
            return true
        }
    }

    fun getRemainingTokens(key: String): Int {
        val now = System.currentTimeMillis()
        val bucket = buckets[key] ?: return maxRequests
        synchronized(bucket) {
            bucket.timestamps.removeAll { now - it > windowMs }
            return (maxRequests - bucket.timestamps.size).coerceAtLeast(0)
        }
    }

    fun getResetMs(key: String): Long {
        val bucket = buckets[key] ?: return 0L
        val now = System.currentTimeMillis()
        synchronized(bucket) {
            if (bucket.timestamps.isEmpty()) return 0L
            val oldest = bucket.timestamps.first()
            return (oldest + windowMs) - now
        }
    }

    fun reset(key: String) {
        buckets.remove(key)
    }

    fun resetAll() {
        buckets.clear()
    }
}
