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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ReceiptLong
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
import com.example.data.PaymentDoc
import com.example.ui.GymUiState
import com.example.ui.components.EmptyState
import com.example.ui.components.PageHeader
import com.example.ui.components.PrimeCard
import com.example.ui.components.PrimeTextField
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LineSubtle
import com.example.util.FormatUtils

@Composable
fun PaymentsScreen(
    state: GymUiState,
    onRecordPayment: () -> Unit,
    onViewReceipt: (PaymentDoc) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var methodFilter by remember { mutableStateOf("all") }

    val filtered = remember(search, methodFilter, state.payments) {
        val q = search.trim().lowercase()
        val digits = q.filter { it.isDigit() }
        state.payments.filter { p ->
            val methodMatches = methodFilter == "all" || p.method == methodFilter
            val queryMatches = q.isEmpty() ||
                p.memberName.lowercase().contains(q) ||
                p.receiptNo.lowercase().contains(q) ||
                p.referenceNo.lowercase().contains(q) ||
                (digits.isNotEmpty() && p.memberPhone.contains(digits))
            methodMatches && queryMatches
        }
    }
    val total = remember(filtered) { filtered.sumOf { it.amountInr.toInt() } }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader(
                title = "Payments",
                subtitle = "${filtered.size} receipts · ${FormatUtils.formatInr(total)}",
                action = {
                    Button(
                        onClick = onRecordPayment,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        modifier = Modifier.testTag("record_payment_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Record", fontWeight = FontWeight.SemiBold)
                    }
                },
            )
        }

        item {
            PrimeTextField(
                value = search,
                onValueChange = { search = it },
                label = "Search",
                placeholder = "Receipt, UTR, name or phone",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier.testTag("payments_search_input"),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("all" to "All", "UPI" to "UPI", "Cash" to "Cash", "Card" to "Card", "Bank Transfer" to "Bank Transfer")
                    .forEach { (key, label) ->
                        val selected = methodFilter == key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) AccentGreen else MaterialTheme.colorScheme.surface,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { methodFilter = key },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
            }
        }

        item {
            PrimeCard {
                if (filtered.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.ReceiptLong,
                        message = "No payments found.",
                    )
                } else {
                    filtered.forEachIndexed { idx, p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.memberName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${FormatUtils.formatDateIst(p.paidOn)} · ${p.method}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = p.receiptNo,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = FormatUtils.formatInr(p.amountInr.toInt()),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentMint,
                            )
                            IconButton(
                                onClick = { onViewReceipt(p) },
                                modifier = Modifier.testTag("view_receipt_${p.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = "View receipt ${p.receiptNo}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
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
}
