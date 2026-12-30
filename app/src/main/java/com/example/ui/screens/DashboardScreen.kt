package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import com.example.data.MemberDoc
import com.example.ui.GymUiState
import com.example.ui.MonthlyRevenuePoint
import com.example.ui.components.EmptyState
import com.example.ui.components.GhostButton
import com.example.ui.components.PageHeader
import com.example.ui.components.PrimeCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusKindToTone
import com.example.ui.theme.AccentCash
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentMint
import com.example.ui.theme.InkSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusAmberText
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.StatusRedText
import com.example.util.FormatUtils

@Composable
fun DashboardScreen(
    state: GymUiState,
    onRenewMember: (MemberDoc) -> Unit,
    onRemindMember: (MemberDoc) -> Unit,
    onOpenAccessPanel: () -> Unit = {},
) {
    val m = state.metrics
    var selectedMonth by remember(state.revenueSeries) {
        mutableStateOf(state.revenueSeries.lastOrNull())
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Dashboard",
                subtitle = FormatUtils.formatDateIst(state.todayIst),
            )
        }

        if (!state.dataError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusRedSoft,
                    border = BorderStroke(1.dp, StatusRedText.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = state.dataError,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusRedText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    )
                }
            }
        }

        if (state.isSuperAdmin) {
            item {
                val pending = state.pendingRequestsCount
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (pending > 0) StatusAmberSoft else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (pending > 0) StatusAmberText.copy(alpha = 0.45f) else LineSubtle,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenAccessPanel() },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = if (pending > 0) StatusAmberText else AccentMint,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (pending > 0) "$pending gym request${if (pending == 1) "" else "s"} pending" else "Client Gyms & Licenses",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (pending > 0) "Tap to approve private gym workspaces" else "Approve, suspend, or manage gyms using your app",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Client Gyms Panel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 2x2 KPI grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricCard(
                        label = "This month",
                        value = FormatUtils.formatInr(m.thisMonthCollection),
                        note = "collected",
                        icon = Icons.Rounded.CurrencyRupee,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = "Active members",
                        value = m.activeMembers.toString(),
                        note = "of ${m.totalMembers} total",
                        icon = Icons.Rounded.Group,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricCard(
                        label = "Pending renewals",
                        value = m.pendingRenewalsCount.toString(),
                        note = "${FormatUtils.formatInr(m.pendingRenewalsAmount)} to collect",
                        icon = Icons.Rounded.Alarm,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = "Check-ins today",
                        value = m.todayAttendance.toString(),
                        note = "${m.expiredMembers} expired",
                        icon = Icons.Rounded.QrCodeScanner,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Revenue stacked bar chart
        item {
            PrimeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Revenue, last 6 months",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    selectedMonth?.let { sel ->
                        Text(
                            text = "${sel.monthLabel}: ${FormatUtils.formatInr(sel.total)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = AccentMint,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                RevenueBarChart(
                    series = state.revenueSeries,
                    selectedKey = selectedMonth?.key,
                    onSelect = { selectedMonth = it },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    LegendDot(color = AccentGreen, label = "UPI")
                    LegendDot(color = AccentCash, label = "Cash")
                    LegendDot(color = InkSubtle, label = "Card / Bank")
                }
                selectedMonth?.let { sel ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "UPI ${FormatUtils.formatInr(sel.upi)} · Cash ${FormatUtils.formatInr(sel.cash)} · Other ${FormatUtils.formatInr(sel.other)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Expiring soon
        item {
            PrimeCard {
                Text(
                    text = "Expiring in 7 days",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (state.expiringSoon.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Alarm,
                        message = "No renewals due this week.",
                    )
                } else {
                    state.expiringSoon.forEachIndexed { idx, member ->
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = state.planNameFor(member.planId) ?: "No plan",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusBadge(
                                    label = status.label,
                                    tone = statusKindToTone(status.kind),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            ) {
                                GhostButton(onClick = { onRemindMember(member) }) {
                                    Text("Remind")
                                }
                                Button(
                                    onClick = { onRenewMember(member) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                                ) {
                                    Text("Renew", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        if (idx < state.expiringSoon.lastIndex) {
                            HorizontalDivider(color = LineSubtle)
                        }
                    }
                }
            }
        }

        // Today's check-ins
        item {
            PrimeCard {
                Text(
                    text = "Today's check-ins",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (state.todayAttendance.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Schedule,
                        message = "No one has checked in yet today.",
                    )
                } else {
                    state.todayAttendance.take(8).forEachIndexed { idx, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = entry.fullName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = FormatUtils.formatTimeIst(entry.checkInTimeMs),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (idx < state.todayAttendance.take(8).lastIndex) {
                            HorizontalDivider(color = LineSubtle)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    note: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    PrimeCard(modifier = modifier, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AccentGreen,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = note,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RevenueBarChart(
    series: List<MonthlyRevenuePoint>,
    selectedKey: String?,
    onSelect: (MonthlyRevenuePoint) -> Unit,
) {
    val maxTotal = (series.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        series.forEach { point ->
            val isSelected = point.key == selectedKey
            val upiFrac = point.upi.toFloat() / maxTotal.toFloat()
            val cashFrac = point.cash.toFloat() / maxTotal.toFloat()
            val otherFrac = point.other.toFloat() / maxTotal.toFloat()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(point) }
                    .padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (point.total > 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            if (otherFrac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(otherFrac)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(InkSubtle),
                                )
                            }
                            if (cashFrac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(cashFrac)
                                        .background(AccentCash),
                                )
                            }
                            if (upiFrac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(upiFrac)
                                        .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                        .background(if (isSelected) AccentMint else AccentGreen),
                                )
                            }
                            val remaining = (1f - (upiFrac + cashFrac + otherFrac)).coerceAtLeast(0f)
                            if (remaining > 0f) {
                                Spacer(modifier = Modifier.weight(remaining))
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(LineSubtle),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = point.monthLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) AccentMint else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
