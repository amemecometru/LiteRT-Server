package com.litert.server.auth

import kotlinx.serialization.Serializable

data class LicenseInfo(
    val isActive: Boolean = false,
    val customerName: String = "",
    val customerEmail: String = "",
    val expiryTimestamp: Long = 0L,
    val features: Int = 0,
    val keyHash: String = ""
)

@Serializable
data class ApiKey(
    val id: String,
    val keyPrefix: String,
    val keyHash: String,
    val label: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
)

@Serializable
data class UsageRecord(
    val apiKeyId: String,
    val promptTokens: Long = 0,
    val generatedTokens: Long = 0,
    val requestCount: Long = 0,
    val lastRequestAt: Long = 0L
)

data class LicenseActivationResult(
    val success: Boolean,
    val message: String,
    val info: LicenseInfo? = null
)
