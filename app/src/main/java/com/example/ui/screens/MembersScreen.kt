package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MemberDoc
import com.example.ui.GymUiState
import com.example.ui.components.DangerConfirmDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.MemberAvatar
import com.example.ui.components.PageHeader
import com.example.ui.components.PrimeCard
import com.example.ui.components.PrimeTextField
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusKindToTone
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.StatusRedText
import com.example.util.FormatUtils
import com.example.util.MemberStatusKind

@Composable
fun MembersScreen(
    state: GymUiState,
    onAddMember: () -> Unit,
    onEditMember: (MemberDoc) -> Unit,
    onPayMember: (MemberDoc) -> Unit,
    onMessageMember: (MemberDoc) -> Unit,
    onDeleteMember: (MemberDoc) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var deleteTarget by remember { mutableStateOf<MemberDoc?>(null) }

    val filtered = remember(search, statusFilter, state.members, state.todayIst) {
        val q = search.trim().lowercase()
        val digits = q.filter { it.isDigit() }
        state.members.filter { m ->
            val st = FormatUtils.getMemberStatus(m.expiryDate, state.todayIst)
            val statusMatches = when (statusFilter) {
                "active" -> st.kind == MemberStatusKind.ACTIVE
                "expiring" -> st.kind == MemberStatusKind.EXPIRING
                "expired" -> st.kind == MemberStatusKind.EXPIRED
                else -> true
            }
            val queryMatches = q.isEmpty() ||
                m.fullName.lowercase().contains(q) ||
                m.memberCode.lowercase().contains(q) ||
                m.trainer.lowercase().contains(q) ||
                (digits.length >= 3 && m.whatsappNumber.contains(digits))
            statusMatches && queryMatches
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader(
                title = "Members",
                subtitle = "${filtered.size} shown",
                action = {
                    Button(
                        onClick = onAddMember,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        modifier = Modifier.testTag("add_member_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontWeight = FontWeight.SemiBold)
                    }
                },
            )
        }

        item {
            PrimeTextField(
                value = search,
                onValueChange = { search = it },
                label = "Search",
                placeholder = "Name, phone, code or trainer",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier.testTag("members_search_input"),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("all" to "All", "active" to "Active", "expiring" to "Expiring", "expired" to "Expired").forEach { (key, label) ->
                    val selected = statusFilter == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) AccentGreen else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clickable { statusFilter = key }
                            .testTag("filter_chip_$key"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        item {
            PrimeCard {
                if (filtered.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Group,
                        message = "No members found.",
                        hint = "Try clearing the filter or add a new member.",
                    )
                } else {
                    filtered.forEachIndexed { idx, member ->
                        val status = FormatUtils.getMemberStatus(member.expiryDate, state.todayIst)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MemberAvatar(name = member.fullName, size = 42.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${member.memberCode} · ${FormatUtils.formatPhoneDisplay(member.whatsappNumber)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${state.planNameFor(member.planId) ?: "No plan"} · till ${FormatUtils.formatDateIst(member.expiryDate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusBadge(
                                    label = status.label,
                                    tone = statusKindToTone(status.kind),
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { onPayMember(member) },
                                    modifier = Modifier.testTag("member_pay_${member.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CurrencyRupee,
                                        contentDescription = "Record payment for ${member.fullName}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onMessageMember(member) },
                                    modifier = Modifier.testTag("member_msg_${member.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = "WhatsApp ${member.fullName}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onEditMember(member) },
                                    modifier = Modifier.testTag("member_edit_${member.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit ${member.fullName}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                if (state.isOwner) {
                                    IconButton(
                                        onClick = { deleteTarget = member },
                                        modifier = Modifier.testTag("member_delete_${member.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete ${member.fullName}",
                                            tint = StatusRedText,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (idx < filtered.lastIndex) {
                            HorizontalDivider(color = LineSubtle)
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        DangerConfirmDialog(
            message = "Delete ${target.fullName}? Past payment receipts will remain in Payments history.",
            confirmLabel = "Delete member",
            onConfirm = { onDeleteMember(target) },
            onDismiss = { deleteTarget = null },
        )
    }
}
