package com.litert.server.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litert.server.auth.ApiKey
import com.litert.server.auth.LicenseInfo
import com.litert.server.service.LLMForegroundService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    modelPath: String,
    isGpu: Boolean,
    licenseInfo: LicenseInfo = LicenseInfo(),
    apiKeyCount: Int = 0,
    onClearCache: () -> Unit,
    onLicenseActivated: () -> Unit
) {
    var temperature by remember { mutableFloatStateOf(0.7f) }
    var maxTokens by remember { mutableFloatStateOf(1024f) }
    var useGpu by remember { mutableStateOf(isGpu) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var showApiKeys by remember { mutableStateOf(false) }
    var apiKeys by remember { mutableStateOf<List<ApiKey>>(emptyList()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Settings", color = Color.White, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(24.dp))

        // ── License Section ──────────────────────────────────────────────
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (licenseInfo.isActive) Icons.Default.LockOpen else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (licenseInfo.isActive) GreenPrimary else Color(0xFFF59E0B)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (licenseInfo.isActive) "License Active" else "License Required",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (licenseInfo.isActive) {
                        Text(
                            "${licenseInfo.customerName} · ${licenseInfo.customerEmail}",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        Text(
                            "Expires: ${fmt.format(Date(licenseInfo.expiryTimestamp))}",
                            color = if (licenseInfo.expiryTimestamp > System.currentTimeMillis()) Color.Gray else Color(0xFFEF4444),
                            fontSize = 11.sp
                        )
                    } else {
                        Text(
                            "API access requires a LogiclemonAI license",
                            color = Color(0xFFA67C00),
                            fontSize = 12.sp
                        )
                    }
                }
                if (!licenseInfo.isActive) {
                    Button(
                        onClick = { showLicenseDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Activate", fontSize = 12.sp, color = Color.Black)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ── API Keys Section ─────────────────────────────────────────────
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Key, contentDescription = null, tint = GreenPrimary)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("API Keys", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(
                        "$apiKeyCount active key${if (apiKeyCount != 1) "s" else ""}",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = {
                        apiKeys = LLMForegroundService.apiKeyManager?.getKeys() ?: emptyList()
                        showApiKeys = !showApiKeys
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceColor),
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(if (showApiKeys) "Hide" else "Manage", fontSize = 12.sp)
                }
            }

            if (showApiKeys) {
                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = Color(0xFF333333))
                Spacer(modifier = Modifier.height(12.dp))

                apiKeys.forEach { key ->
                    ApiKeyRow(key = key, onRevoke = {
                        LLMForegroundService.apiKeyManager?.revokeKey(key.id)
                        apiKeys = LLMForegroundService.apiKeyManager?.getKeys() ?: emptyList()
                    })
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Button(
                    onClick = { showApiKeyDialog = true },
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create API Key", color = Color.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ── Model Path ───────────────────────────────────────────────────
        SettingsCard {
            Text("Model Path", color = Color.Gray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(modelPath, color = Color.White, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ── GPU ──────────────────────────────────────────────────────────
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("GPU Acceleration", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Adreno 630 / OpenCL 2.0", color = Color.Gray, fontSize = 12.sp)
                }
                Switch(
                    checked = useGpu,
                    onCheckedChange = { useGpu = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = GreenPrimary, checkedTrackColor = Color(0xFF1A3A1A))
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ── Temperature ─────────────────────────────────────────────────
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Temperature", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("${"%.2f".format(temperature)}", color = GreenPrimary)
            }
            Slider(
                value = temperature,
                onValueChange = { temperature = it },
                valueRange = 0.1f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = GreenPrimary,
                    activeTrackColor = GreenPrimary,
                    inactiveTrackColor = Color(0xFF333333)
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0.1", color = Color.Gray, fontSize = 11.sp)
                Text("1.0", color = Color.Gray, fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ── Max Tokens ──────────────────────────────────────────────────
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Max Tokens", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("${maxTokens.toInt()}", color = GreenPrimary)
            }
            Slider(
                value = maxTokens,
                onValueChange = { maxTokens = it },
                valueRange = 128f..2048f,
                steps = 14,
                colors = SliderDefaults.colors(
                    thumbColor = GreenPrimary,
                    activeTrackColor = GreenPrimary,
                    inactiveTrackColor = Color(0xFF333333)
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("128", color = Color.Gray, fontSize = 11.sp)
                Text("2048", color = Color.Gray, fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ── Delete Model ────────────────────────────────────────────────
        OutlinedButton(
            onClick = { showDeleteDialog = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            border = ButtonDefaults.outlinedButtonBorder.copy(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF4444))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Delete Model & Cache")
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("LiteRT Server v1.0", color = Color.Gray, fontSize = 12.sp)
        Text("Gemma 4 E2B · LiteRT-LM SDK 0.10.0", color = Color.Gray, fontSize = 12.sp)
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Model?") },
            text = { Text("This will delete the downloaded model (2.58 GB) and require a re-download.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearCache()
                    showDeleteDialog = false
                }) { Text("Delete", color = Color(0xFFEF4444)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showLicenseDialog) {
        LicenseActivationDialog(
            onDismiss = { showLicenseDialog = false },
            onActivated = {
                showLicenseDialog = false
                onLicenseActivated()
            }
        )
    }

    if (showApiKeyDialog) {
        CreateApiKeyDialog(
            onDismiss = { showApiKeyDialog = false },
            onCreated = {
                showApiKeyDialog = false
                apiKeys = LLMForegroundService.apiKeyManager?.getKeys() ?: emptyList()
            }
        )
    }
}

@Composable
fun ApiKeyRow(key: ApiKey, onRevoke: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A1A1A), RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(key.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (key.isActive) key.keyPrefix else "REVOKED",
                color = if (key.isActive) Color(0xFF9CCC65) else Color(0xFFEF4444),
                fontSize = 12.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }
        if (key.isActive) {
            TextButton(onClick = onRevoke) {
                Text("Revoke", color = Color(0xFFEF4444), fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun LicenseActivationDialog(
    onDismiss: () -> Unit,
    onActivated: () -> Unit
) {
    var keyInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Activate License") },
        text = {
            Column {
                Text(
                    "Enter your LogiclemonAI license key to enable the HTTP API server.",
                    color = Color.Gray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it; statusMessage = "" },
                    label = { Text("License Key") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GreenPrimary,
                        cursorColor = GreenPrimary
                    )
                )
                if (statusMessage.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        statusMessage,
                        color = if (isError) Color(0xFFEF4444) else GreenPrimary,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result = LLMForegroundService.licenseValidator?.activateLicense(keyInput.trim())
                    if (result != null) {
                        if (result.success) {
                            statusMessage = result.message
                            isError = false
                            onActivated()
                        } else {
                            statusMessage = result.message
                            isError = true
                        }
                    } else {
                        statusMessage = "License service not available"
                        isError = true
                    }
                },
                enabled = keyInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B))
            ) {
                Text("Activate", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        }
    )
}

@Composable
fun CreateApiKeyDialog(
    onDismiss: () -> Unit,
    onCreated: () -> Unit
) {
    var labelInput by remember { mutableStateOf("") }
    var createdKey by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (createdKey == null) "Create API Key" else "API Key Created") },
        text = {
            Column {
                if (createdKey == null) {
                    Text(
                        "Give this key a label so you can identify it later.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        label = { Text("Label (e.g. Client-Production)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenPrimary,
                            cursorColor = GreenPrimary
                        )
                    )
                } else {
                    Text(
                        "Copy this key now — you won't be able to see it again.",
                        color = Color(0xFFF59E0B),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                createdKey!!,
                                color = Color(0xFF9CCC65),
                                fontSize = 12.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                modifier = Modifier.weight(1f)
                            )
                            val context = LocalContext.current
                            IconButton(onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                        as android.content.ClipboardManager
                                clipboard.setPrimaryClip(
                                    android.content.ClipData.newPlainText("api_key", createdKey)
                                )
                                android.widget.Toast.makeText(context, "Copied!", android.widget.Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = GreenPrimary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (createdKey == null) {
                Button(
                    onClick = {
                        val result = LLMForegroundService.apiKeyManager
                            ?.createKey(labelInput.trim().ifEmpty { "Unnamed Key" })
                        if (result != null) {
                            createdKey = result.fullKey
                        }
                    },
                    enabled = labelInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) {
                    Text("Create Key", color = Color.Black)
                }
            } else {
                Button(
                    onClick = onCreated,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                ) {
                    Text("Done", color = Color.Black)
                }
            }
        },
        dismissButton = {
            if (createdKey == null) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        }
    )
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}
