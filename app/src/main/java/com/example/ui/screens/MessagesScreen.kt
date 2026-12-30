package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.data.TemplateDoc
import com.example.ui.GymUiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyState
import com.example.ui.components.GhostButton
import com.example.ui.components.PageHeader
import com.example.ui.components.PrimeCard
import com.example.ui.components.PrimeModalDialog
import com.example.ui.components.PrimeTextField
import com.example.ui.components.StatusBadge
import com.example.ui.components.ToggleRow
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusAmberText
import com.example.util.FormatUtils

@Composable
fun MessagesScreen(
    state: GymUiState,
    onRunDailyReminders: () -> Unit,
    onUpdateTemplate: (TemplateDoc, () -> Unit) -> Unit,
) {
    var editingTemplate by remember { mutableStateOf<TemplateDoc?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader(
                title = "WhatsApp",
                action = if (state.isOwner) {
                    {
                        Button(
                            onClick = onRunDailyReminders,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            modifier = Modifier.testTag("run_reminders_button"),
                        ) {
                            Text("Run reminders", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    null
                },
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StatusAmberSoft,
                border = BorderStroke(1.dp, StatusAmberText.copy(alpha = 0.25f)),
            ) {
                Text(
                    text = "Cloud log active: reminder history syncs across your team. Tap any member's WhatsApp icon to launch WhatsApp directly with their pre-filled message.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusAmberText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                )
            }
        }

        items(state.templates, key = { it.id }) { template ->
            PrimeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(
                        label = if (template.enabled) "On" else "Off",
                        tone = if (template.enabled) BadgeTone.GREEN else BadgeTone.GREY,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = template.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.isOwner) {
                    Spacer(modifier = Modifier.height(10.dp))
                    GhostButton(onClick = { editingTemplate = template }) {
                        Text("Edit")
                    }
                }
            }
        }

        item {
            PrimeCard {
                Text(
                    text = "Recent messages",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (state.messageLogs.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        message = "No messages yet.",
                    )
                } else {
                    state.messageLogs.forEachIndexed { idx, log ->
                        val tone = when (log.status) {
                            "sent" -> BadgeTone.GREEN
                            "failed" -> BadgeTone.RED
                            "skipped_no_consent" -> BadgeTone.AMBER
                            else -> BadgeTone.GREY
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = log.memberName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusBadge(
                                    label = log.status.replace('_', ' '),
                                    tone = tone,
                                )
                            }
                            Text(
                                text = "${FormatUtils.formatPhoneDisplay(log.phone)} · ${FormatUtils.formatDateTimeIst(log.createdAtMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = log.messageBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (idx < state.messageLogs.lastIndex) {
                            HorizontalDivider(color = LineSubtle)
                        }
                    }
                }
            }
        }
    }

    editingTemplate?.let { current ->
        TemplateEditorDialog(
            template = current,
            onDismiss = { editingTemplate = null },
            onSave = { updated ->
                onUpdateTemplate(updated) { editingTemplate = null }
            },
        )
    }
}

@Composable
private fun TemplateEditorDialog(
    template: TemplateDoc,
    onDismiss: () -> Unit,
    onSave: (TemplateDoc) -> Unit,
) {
    var templateName by remember(template.id) { mutableStateOf(template.templateName) }
    var languageCode by remember(template.id) { mutableStateOf(template.languageCode) }
    var body by remember(template.id) { mutableStateOf(template.body) }
    var enabled by remember(template.id) { mutableStateOf(template.enabled) }
    var metaApproved by remember(template.id) { mutableStateOf(template.metaApproved) }
    var errorMsg by remember { mutableStateOf("") }

    PrimeModalDialog(title = template.title, onDismiss = onDismiss) {
        PrimeTextField(
            value = templateName,
            onValueChange = { templateName = it; errorMsg = "" },
            label = "Meta template name",
        )
        PrimeTextField(
            value = languageCode,
            onValueChange = { languageCode = it; errorMsg = "" },
            label = "Language code",
            supportingText = "e.g. en, en_US or en_GB",
        )
        PrimeTextField(
            value = body,
            onValueChange = { body = it.take(1024); errorMsg = "" },
            label = "Message",
            singleLine = false,
            maxLines = 6,
            supportingText = "Use {{name}}, {{plan}}, {{gym}}, {{expiry}}, {{amount}}, {{receipt}}.",
        )
        ToggleRow(label = "Enabled", checked = enabled, onCheckedChange = { enabled = it })
        ToggleRow(label = "Approved by Meta", checked = metaApproved, onCheckedChange = { metaApproved = it })
        if (errorMsg.isNotBlank()) {
            Text(text = errorMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Button(
            onClick = {
                when {
                    templateName.trim().length < 2 -> errorMsg = "Enter a valid template name (at least 2 chars)."
                    body.trim().length < 5 -> errorMsg = "Message body must be at least 5 characters."
                    else -> onSave(
                        template.copy(
                            templateName = templateName.trim(),
                            languageCode = languageCode.trim().ifBlank { "en" },
                            body = body.trim(),
                            enabled = enabled,
                            metaApproved = metaApproved,
                        ),
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Save template", fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
