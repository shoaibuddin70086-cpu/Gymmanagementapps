package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitnessCenter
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PlanDoc
import com.example.ui.GymUiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.DangerConfirmDialog
import com.example.ui.components.DangerOutlineButton
import com.example.ui.components.EmptyState
import com.example.ui.components.GhostButton
import com.example.ui.components.PageHeader
import com.example.ui.components.PrimeCard
import com.example.ui.components.PrimeModalDialog
import com.example.ui.components.PrimeTextField
import com.example.ui.components.StatusBadge
import com.example.ui.components.ToggleRow
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.FormatUtils

@Composable
fun PlansScreen(
    state: GymUiState,
    onSavePlan: (
        existing: PlanDoc?,
        name: String,
        durationDays: Int,
        feeInr: Int,
        description: String,
        active: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onDeletePlan: (PlanDoc) -> Unit,
) {
    var editingPlan by remember { mutableStateOf<PlanDoc?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<PlanDoc?>(null) }

    val memberCountByPlan = remember(state.members) {
        state.members.groupingBy { it.planId }.eachCount()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader(
                title = "Plans",
                subtitle = if (state.isOwner) null else "Only the owner can change plans.",
                action = if (state.isOwner) {
                    {
                        Button(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            modifier = Modifier.testTag("new_plan_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New plan", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    null
                },
            )
        }

        if (state.plans.isEmpty()) {
            item {
                PrimeCard {
                    EmptyState(
                        icon = Icons.Rounded.FitnessCenter,
                        message = "No plans yet.",
                        hint = if (state.isOwner) "Add your first plan to get started." else null,
                    )
                }
            }
        } else {
            items(state.plans, key = { it.id }) { plan ->
                val count = memberCountByPlan[plan.id] ?: 0
                PrimeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = plan.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(
                            label = if (plan.active) "Active" else "Hidden",
                            tone = if (plan.active) BadgeTone.GREEN else BadgeTone.GREY,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = FormatUtils.formatInr(plan.feeInr.toInt()),
                        style = MaterialTheme.typography.headlineLarge,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${plan.durationDays} days · $count members",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (plan.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = plan.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    if (state.isOwner) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GhostButton(onClick = { editingPlan = plan }) {
                                Text("Edit")
                            }
                            DangerOutlineButton(onClick = { deleteTarget = plan }) {
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingPlan != null) {
        val current = editingPlan
        PlanEditorDialog(
            plan = current,
            onDismiss = {
                showCreateDialog = false
                editingPlan = null
            },
            onSave = { name, days, fee, desc, active ->
                onSavePlan(current, name, days, fee, desc, active) {
                    showCreateDialog = false
                    editingPlan = null
                }
            },
        )
    }

    deleteTarget?.let { target ->
        DangerConfirmDialog(
            message = "Delete \"${target.name}\"? Members on this plan will show as \"No plan\".",
            confirmLabel = "Delete plan",
            onConfirm = { onDeletePlan(target) },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun PlanEditorDialog(
    plan: PlanDoc?,
    onDismiss: () -> Unit,
    onSave: (name: String, days: Int, fee: Int, description: String, active: Boolean) -> Unit,
) {
    var name by remember(plan?.id) { mutableStateOf(plan?.name ?: "") }
    var days by remember(plan?.id) { mutableStateOf((plan?.durationDays ?: 30L).toString()) }
    var fee by remember(plan?.id) { mutableStateOf(plan?.feeInr?.toInt()?.toString() ?: "") }
    var description by remember(plan?.id) { mutableStateOf(plan?.description ?: "") }
    var active by remember(plan?.id) { mutableStateOf(plan?.active ?: true) }
    var errorMsg by remember { mutableStateOf("") }

    PrimeModalDialog(title = if (plan == null) "New plan" else "Edit plan", onDismiss = onDismiss) {
        PrimeTextField(
            value = name,
            onValueChange = { name = it; errorMsg = "" },
            label = "Plan name",
            placeholder = "e.g. Monthly Strength",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = days,
                onValueChange = { days = it.filter { ch -> ch.isDigit() } },
                label = { Text("Duration (days)") },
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
            OutlinedTextField(
                value = fee,
                onValueChange = { fee = it.filter { ch -> ch.isDigit() } },
                label = { Text("Fee (₹)") },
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
        PrimeTextField(
            value = description,
            onValueChange = { description = it.take(300) },
            label = "Description",
            singleLine = false,
            maxLines = 3,
        )
        ToggleRow(
            label = "Available for new members",
            checked = active,
            onCheckedChange = { active = it },
        )
        if (errorMsg.isNotBlank()) {
            Text(text = errorMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = {
                val parsedDays = days.toIntOrNull() ?: 0
                val parsedFee = fee.toIntOrNull() ?: -1
                when {
                    name.trim().length < 2 -> errorMsg = "Enter a plan name."
                    parsedDays < 1 || parsedDays > 1825 -> errorMsg = "Duration must be 1 to 1825 days."
                    parsedFee < 0 -> errorMsg = "Enter a valid fee."
                    else -> onSave(name.trim(), parsedDays, parsedFee, description.trim(), active)
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_plan_button"),
        ) {
            Text("Save plan", fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
