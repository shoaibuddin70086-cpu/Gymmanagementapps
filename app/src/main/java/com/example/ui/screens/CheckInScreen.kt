package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceDoc
import com.example.data.MemberDoc
import com.example.ui.GymUiState
import com.example.ui.components.EmptyState
import com.example.ui.components.PageHeader
import com.example.ui.components.PrimeCard
import com.example.ui.components.PrimeTextField
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusKindToTone
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LineSubtle
import com.example.util.FormatUtils

@Composable
fun CheckInScreen(
    state: GymUiState,
    onCheckIn: (member: MemberDoc, method: String, onDone: () -> Unit) -> Unit,
    onUndo: (AttendanceDoc) -> Unit,
) {
    var term by remember { mutableStateOf("") }
    val clean = term.trim().lowercase()
    val digits = clean.filter { it.isDigit() }
    val isPhoneSearch = clean.isNotEmpty() && clean.all { it.isDigit() || it == '+' || it == ' ' }

    val matches = remember(clean, digits, state.members) {
        if (clean.length < 2) {
            emptyList()
        } else {
            state.members.filter { m ->
                m.fullName.lowercase().contains(clean) ||
                    m.memberCode.lowercase().contains(clean) ||
                    (digits.length >= 3 && m.whatsappNumber.contains(digits))
            }.take(6)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Check-in",
                subtitle = "${state.todayAttendance.size} today",
            )
        }

        item {
            PrimeTextField(
                value = term,
                onValueChange = { term = it },
                label = "Search member",
                placeholder = "Type name, phone number or code",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier.testTag("checkin_search_input"),
            )
        }

        if (clean.length >= 2) {
            item {
                PrimeCard {
                    if (matches.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.Search,
                            message = "No matching member.",
                        )
                    } else {
                        matches.forEachIndexed { idx, member ->
                            val status = FormatUtils.getMemberStatus(member.expiryDate, state.todayIst)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = member.memberCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        StatusBadge(
                                            label = status.label,
                                            tone = statusKindToTone(status.kind),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        onCheckIn(member, if (isPhoneSearch) "phone" else "name") {
                                            term = ""
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                                    modifier = Modifier.testTag("checkin_member_button_${member.id}"),
                                ) {
                                    Text("Check in", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (idx < matches.lastIndex) {
                                HorizontalDivider(color = LineSubtle)
                            }
                        }
                    }
                }
            }
        }

        item {
            PrimeCard {
                Text(
                    text = "Present today",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (state.todayAttendance.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.HowToReg,
                        message = "No check-ins yet.",
                        hint = "Type at least 2 characters above to check a member in.",
                    )
                } else {
                    state.todayAttendance.forEachIndexed { idx, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${entry.planName ?: "No plan"} · by ${entry.checkedInBy}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = FormatUtils.formatTimeIst(entry.checkInTimeMs),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            IconButton(
                                onClick = { onUndo(entry) },
                                modifier = Modifier.testTag("undo_checkin_${entry.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = "Undo check-in for ${entry.fullName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (idx < state.todayAttendance.lastIndex) {
                            HorizontalDivider(color = LineSubtle)
                        }
                    }
                }
            }
        }
    }
}
