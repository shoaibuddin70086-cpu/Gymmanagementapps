package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GymSettingsDoc
import com.example.ui.GymUiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.DangerConfirmDialog
import com.example.ui.components.DangerOutlineButton
import com.example.ui.components.GhostButton
import com.example.ui.components.GymLogoImage
import com.example.ui.components.PageHeader
import com.example.ui.components.PrimeCard
import com.example.ui.components.PrimeTextField
import com.example.ui.components.StatusBadge
import com.example.ui.components.ToggleRow
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentMint

@Composable
fun SettingsScreen(
    state: GymUiState,
    onSaveSettings: (GymSettingsDoc) -> Unit,
    onOpenAccessPanel: () -> Unit,
    onSignOut: () -> Unit,
    onClearDemoData: () -> Unit,
) {
    val context = LocalContext.current
    val initial = state.settings

    var gymName by remember(initial.gymName) { mutableStateOf(initial.gymName) }
    var city by remember(initial.city) { mutableStateOf(initial.city) }
    var address by remember(initial.address) { mutableStateOf(initial.address) }
    var phone by remember(initial.phone) { mutableStateOf(initial.phone) }
    var logoUri by remember(initial.logoUri) { mutableStateOf(initial.logoUri) }
    var reminderHour by remember(initial.reminderHourIst) { mutableStateOf(initial.reminderHourIst.toString()) }
    var daysBefore by remember(initial.reminderDaysBefore) { mutableStateOf(initial.reminderDaysBefore) }
    var daysAfter by remember(initial.reminderDaysAfter) { mutableStateOf(initial.reminderDaysAfter.toString()) }
    var remindExpiryDay by remember(initial.remindOnExpiryDay) { mutableStateOf(initial.remindOnExpiryDay) }
    var autoWelcome by remember(initial.autoWelcomeEnabled) { mutableStateOf(initial.autoWelcomeEnabled) }
    var autoReceipt by remember(initial.autoReceiptEnabled) { mutableStateOf(initial.autoReceiptEnabled) }
    var settingsError by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val pendingCount = remember(state.allUsers) { state.allUsers.count { it.status == "pending" } }
    val approvedCount = remember(state.allUsers) { state.allUsers.count { it.status == "approved" } }
    val blockedCount = remember(state.allUsers) { state.allUsers.count { it.status == "blocked" } }

    // Zero-permission Android Photo Picker for custom gym logo
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            logoUri = uri.toString()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Settings",
                subtitle = stringResource(R.string.cloud_mode_badge),
                action = {
                    GhostButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign out")
                    }
                },
            )
        }

        // Super Admin only: Client Gyms & Licenses Manager
        if (state.isSuperAdmin) {
            item {
                PrimeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = AccentMint,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Client Gyms & Licenses",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        StatusBadge(
                            label = if (pendingCount > 0) "$pendingCount pending" else "$approvedCount active",
                            tone = if (pendingCount > 0) BadgeTone.AMBER else BadgeTone.GREEN,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Approve new gym buyers (each gets their own isolated workspace), assign staff, or suspend gyms. Summary: $pendingCount pending · $approvedCount active · $blockedCount suspended.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenAccessPanel,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_access_panel_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Manage Client Gyms", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Gym Details
        item {
            PrimeCard {
                Text(
                    text = "Gym details",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GymLogoImage(logoUri = logoUri, size = 56.dp, cornerRadius = 14.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    GhostButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pick_logo_button"),
                    ) {
                        Text("Change logo")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimeTextField(value = gymName, onValueChange = { gymName = it; settingsError = "" }, label = "Gym name")
                    PrimeTextField(value = city, onValueChange = { city = it; settingsError = "" }, label = "City")
                    PrimeTextField(value = address, onValueChange = { address = it }, label = "Address")
                    PrimeTextField(value = phone, onValueChange = { phone = it }, label = "Phone")
                }
            }
        }

        // Automatic Reminders
        item {
            PrimeCard {
                Text(
                    text = "Automatic reminders",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reminderHour,
                        onValueChange = { reminderHour = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Hour (IST)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGreen,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    PrimeTextField(
                        value = daysBefore,
                        onValueChange = { daysBefore = it },
                        label = "Days before",
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = daysAfter,
                        onValueChange = { daysAfter = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Days after") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGreen,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(label = "Remind on expiry day", checked = remindExpiryDay, onCheckedChange = { remindExpiryDay = it })
                ToggleRow(label = "Welcome new members", checked = autoWelcome, onCheckedChange = { autoWelcome = it })
                ToggleRow(label = "Log payment receipts", checked = autoReceipt, onCheckedChange = { autoReceipt = it })
                if (settingsError.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = settingsError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val cleanName = gymName.trim()
                        val cleanCity = city.trim()
                        if (cleanName.isEmpty()) {
                            settingsError = "Gym name cannot be empty."
                        } else if (cleanCity.isEmpty()) {
                            settingsError = "City cannot be empty."
                        } else {
                            settingsError = ""
                            onSaveSettings(
                                initial.copy(
                                    gymName = cleanName,
                                    city = cleanCity,
                                    address = address.trim(),
                                    phone = phone.trim(),
                                    logoUri = logoUri,
                                    reminderHourIst = (reminderHour.toLongOrNull() ?: 9L).coerceIn(0L, 23L),
                                    reminderDaysBefore = daysBefore.trim().ifBlank { "7, 1" },
                                    reminderDaysAfter = (daysAfter.toLongOrNull() ?: 3L).coerceIn(0L, 60L),
                                    remindOnExpiryDay = remindExpiryDay,
                                    autoWelcomeEnabled = autoWelcome,
                                    autoReceiptEnabled = autoReceipt,
                                ),
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_settings_button"),
                ) {
                    Text("Save settings", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Demo Data
        item {
            PrimeCard {
                Text(
                    text = "Demo data",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Remove all records marked as demo data (members, plans, payments, attendance and messages).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                DangerOutlineButton(
                    onClick = { showClearConfirm = true },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("clear_demo_button"),
                ) {
                    Text("Clear demo data")
                }
            }
        }
    }

    if (showClearConfirm) {
        DangerConfirmDialog(
            message = "Delete all demo members, plans, payments, attendance and messages?",
            confirmLabel = "Clear demo data",
            onConfirm = onClearDemoData,
            onDismiss = { showClearConfirm = false },
        )
    }
}
