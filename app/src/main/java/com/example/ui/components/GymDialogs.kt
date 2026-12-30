package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.GymSettingsDoc
import com.example.data.MemberDoc
import com.example.data.PaymentDoc
import com.example.data.PlanDoc
import com.example.data.TemplateDoc
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentGreenSoft
import com.example.ui.theme.AccentMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LineStrong
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.StatusAmberText
import com.example.util.FormatUtils

@Composable
fun PrimeModalDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LineStrong),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close dialog",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun DropdownField(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentGreen,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.background,
                unfocusedContainerColor = MaterialTheme.colorScheme.background,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            options.forEach { (key, text) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    onClick = {
                        onSelect(key)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(
    label: String,
    value: String,
    placeholder: String? = null,
    supportingText: String? = null,
    allowClear: Boolean = false,
    onValueSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }
    val displayValue = if (value.isNotBlank()) value else ""

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = displayValue,
            onValueChange = { onValueSelected(it.trim()) },
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            supportingText = supportingText?.let { { Text(it) } },
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Pick $label",
                        tint = AccentMint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentGreen,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.background,
                unfocusedContainerColor = MaterialTheme.colorScheme.background,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showPicker) {
        val initialMs = FormatUtils.ymdToUtcMillis(value.ifBlank { placeholder ?: FormatUtils.todayIst() })
            ?: FormatUtils.ymdToUtcMillis(FormatUtils.todayIst())
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMs)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            onValueSelected(FormatUtils.utcMillisToYmd(ms))
                        }
                        showPicker = false
                    },
                ) {
                    Text("Select", color = AccentMint)
                }
            },
            dismissButton = {
                Row {
                    if (allowClear && value.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onValueSelected("")
                                showPicker = false
                            },
                        ) {
                            Text("Auto", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { showPicker = false }) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun MemberDialog(
    member: MemberDoc?,
    plans: List<PlanDoc>,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        phone: String,
        planId: String?,
        joinDate: String,
        manualExpiryDate: String,
        trainer: String,
        notes: String,
        whatsappConsent: Boolean,
        sendWelcome: Boolean,
    ) -> Unit,
) {
    var fullName by remember(member?.id) { mutableStateOf(member?.fullName ?: "") }
    var phone by remember(member?.id) { mutableStateOf(member?.whatsappNumber ?: "") }
    var selectedPlanId by remember(member?.id) { mutableStateOf(member?.planId ?: "") }
    var joinDate by remember(member?.id) { mutableStateOf(member?.joinDate ?: FormatUtils.todayIst()) }
    var expiryDate by remember(member?.id) { mutableStateOf(member?.expiryDate ?: "") }
    var trainer by remember(member?.id) { mutableStateOf(member?.trainer ?: "") }
    var notes by remember(member?.id) { mutableStateOf(member?.notes ?: "") }
    var consent by remember(member?.id) { mutableStateOf(member?.whatsappConsent ?: true) }
    var sendWelcome by remember(member?.id) { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf("") }

    val availablePlans = plans.filter { it.active || it.id == member?.planId }
    val selectedPlan = availablePlans.firstOrNull { it.id == selectedPlanId }
    val safeJoin = if (FormatUtils.isValidYmd(joinDate)) joinDate else FormatUtils.todayIst()
    val autoExpiry = FormatUtils.addDaysYmd(safeJoin, selectedPlan?.durationDays?.toInt() ?: 30)

    val planOptions = buildList {
        add("" to "No plan")
        availablePlans.forEach { p ->
            add(p.id to "${p.name} · ${FormatUtils.formatInr(p.feeInr.toInt())} · ${p.durationDays}d")
        }
    }

    PrimeModalDialog(
        title = if (member == null) "Add member" else "Edit member",
        onDismiss = onDismiss,
    ) {
        PrimeTextField(
            value = fullName,
            onValueChange = { fullName = it; errorMsg = "" },
            label = "Full name",
            placeholder = "e.g. Aarav Sharma",
        )
        PrimeTextField(
            value = phone,
            onValueChange = { phone = it; errorMsg = "" },
            label = "WhatsApp number",
            placeholder = "98765 43210",
        )
        DropdownField(
            label = "Plan",
            selectedText = selectedPlan?.let { "${it.name} · ${FormatUtils.formatInr(it.feeInr.toInt())}" } ?: "No plan",
            options = planOptions,
            onSelect = { selectedPlanId = it },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DatePickerField(
                label = "Join date",
                value = joinDate,
                onValueSelected = { joinDate = it; errorMsg = "" },
                modifier = Modifier.weight(1f),
            )
            DatePickerField(
                label = "Expiry",
                value = expiryDate,
                placeholder = autoExpiry,
                allowClear = true,
                supportingText = if (expiryDate.isBlank()) "Auto: ${FormatUtils.formatDateIst(autoExpiry)}" else null,
                onValueSelected = { expiryDate = it; errorMsg = "" },
                modifier = Modifier.weight(1f),
            )
        }
        PrimeTextField(
            value = trainer,
            onValueChange = { trainer = it },
            label = "Trainer",
            placeholder = "e.g. Coach Arjun",
        )
        PrimeTextField(
            value = notes,
            onValueChange = { notes = it.take(500) },
            label = "Notes",
            singleLine = false,
            maxLines = 3,
        )
        ToggleRow(
            label = "Member agreed to WhatsApp messages",
            checked = consent,
            onCheckedChange = { consent = it },
        )
        if (member == null) {
            ToggleRow(
                label = "Log welcome message",
                checked = sendWelcome,
                onCheckedChange = { sendWelcome = it },
            )
        }
        if (errorMsg.isNotBlank()) {
            Text(
                text = errorMsg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onClick = {
                val digits = phone.filter { it.isDigit() }
                when {
                    fullName.trim().length < 2 -> errorMsg = "Enter member full name."
                    digits.length < 10 -> errorMsg = "Enter a valid 10-digit WhatsApp number."
                    !FormatUtils.isValidYmd(joinDate) -> errorMsg = "Use YYYY-MM-DD format for join date."
                    expiryDate.isNotBlank() && !FormatUtils.isValidYmd(expiryDate) ->
                        errorMsg = "Use YYYY-MM-DD format for expiry date (or leave blank for auto)."
                    else -> onSave(
                        fullName.trim(),
                        phone,
                        selectedPlanId.takeIf { it.isNotBlank() },
                        joinDate,
                        expiryDate,
                        trainer,
                        notes,
                        consent,
                        sendWelcome,
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_member_button"),
        ) {
            Text("Save member", fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
fun PaymentDialog(
    initialMember: MemberDoc?,
    members: List<MemberDoc>,
    plans: List<PlanDoc>,
    onDismiss: () -> Unit,
    onSave: (
        member: MemberDoc,
        planId: String?,
        amountInr: Int,
        method: String,
        referenceNo: String,
        paidOn: String,
        sendReceipt: Boolean,
    ) -> Unit,
) {
    var selectedMemberId by remember(initialMember?.id) { mutableStateOf(initialMember?.id ?: "") }
    val selectedMember = members.firstOrNull { it.id == selectedMemberId } ?: initialMember

    var planOverride by remember { mutableStateOf<String?>(null) }
    var amountOverride by remember { mutableStateOf<String?>(null) }

    // Reset manual overrides whenever switching to another member
    LaunchedEffect(selectedMemberId) {
        planOverride = null
        amountOverride = null
    }

    val effectivePlanId = planOverride ?: (selectedMember?.planId ?: "")
    val selectedPlan = plans.firstOrNull { it.id == effectivePlanId }
    val amountText = amountOverride ?: (selectedPlan?.feeInr?.toInt()?.toString() ?: "")

    var method by remember { mutableStateOf("UPI") }
    var referenceNo by remember { mutableStateOf("") }
    var paidOn by remember { mutableStateOf(FormatUtils.todayIst()) }
    var sendReceipt by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf("") }

    val safePaidOn = if (FormatUtils.isValidYmd(paidOn)) paidOn else FormatUtils.todayIst()
    val baseDate = if (selectedMember != null && selectedMember.expiryDate >= safePaidOn) {
        selectedMember.expiryDate
    } else {
        safePaidOn
    }
    val nextExpiry = FormatUtils.addDaysYmd(baseDate, selectedPlan?.durationDays?.toInt() ?: 30)

    PrimeModalDialog(title = "Record payment", onDismiss = onDismiss) {
        DropdownField(
            label = "Member",
            selectedText = selectedMember?.let { "${it.fullName} · ${it.memberCode}" } ?: "Select member",
            options = members.map { it.id to "${it.fullName} · ${it.memberCode}" },
            onSelect = { selectedMemberId = it; errorMsg = "" },
        )
        DropdownField(
            label = "Plan",
            selectedText = selectedPlan?.let { "${it.name} · ${it.durationDays} days" } ?: "No plan (extends 30 days)",
            options = buildList {
                add("" to "No plan (extends 30 days)")
                plans.forEach { add(it.id to "${it.name} · ${it.durationDays} days") }
            },
            onSelect = {
                planOverride = it
                amountOverride = null
                errorMsg = ""
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountOverride = it.filter { ch -> ch.isDigit() }; errorMsg = "" },
                label = { Text("Amount (₹)") },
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
            DatePickerField(
                label = "Paid on",
                value = paidOn,
                onValueSelected = { paidOn = it; errorMsg = "" },
                modifier = Modifier.weight(1f),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Method",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("UPI", "Cash", "Card", "Bank Transfer").forEach { item ->
                    val selected = method == item
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) AccentGreen else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable { method = item },
                    ) {
                        Text(
                            text = item,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
        PrimeTextField(
            value = referenceNo,
            onValueChange = { referenceNo = it },
            label = "Reference / UTR (optional)",
            placeholder = "e.g. UTR410922",
        )
        ToggleRow(
            label = "Log WhatsApp receipt",
            checked = sendReceipt,
            onCheckedChange = { sendReceipt = it },
        )
        if (selectedMember != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AccentGreenSoft)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "New expiry: ${FormatUtils.formatDateIst(nextExpiry)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AccentMint,
                )
            }
        }
        if (errorMsg.isNotBlank()) {
            Text(
                text = errorMsg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onClick = {
                val amount = amountText.toIntOrNull() ?: 0
                when {
                    selectedMember == null -> errorMsg = "Select a member."
                    amount <= 0 -> errorMsg = "Enter a valid payment amount."
                    !FormatUtils.isValidYmd(paidOn) -> errorMsg = "Use YYYY-MM-DD format for payment date."
                    else -> onSave(selectedMember, selectedPlan?.id, amount, method, referenceNo, paidOn, sendReceipt)
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_payment_button"),
        ) {
            Text("Save payment", fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
fun WhatsAppDialog(
    member: MemberDoc,
    planName: String,
    gymName: String,
    templates: List<TemplateDoc>,
    onDismiss: () -> Unit,
    onLog: (eventKey: String, messageBody: String, status: String) -> Unit,
) {
    val context = LocalContext.current
    val effectiveGymName = gymName.ifBlank { "Gym Management" }
    val daysLeft = FormatUtils.getMemberStatus(member.expiryDate).daysLeft
    val defaultKey = when {
        daysLeft < 0 -> "expiry_plus_3d"
        daysLeft == 0 -> "expiry_0d"
        daysLeft == 1 -> "expiry_1d"
        daysLeft <= 7 -> "expiry_7d"
        else -> "welcome"
    }
    var selectedEventKey by remember(member.id) { mutableStateOf(defaultKey) }
    val selectable = listOf(
        "expiry_7d" to "Expiring in 7 days",
        "expiry_1d" to "Expires tomorrow",
        "expiry_0d" to "Expires today",
        "expiry_plus_3d" to "Expired, come back",
        "welcome" to "Welcome",
    )
    val template = templates.firstOrNull { it.eventKey == selectedEventKey }
    val preview = FormatUtils.renderTemplate(
        templateBody = template?.body
            ?: "Hi {{name}}, your {{plan}} plan at {{gym}} expires on {{expiry}}.",
        memberName = member.fullName,
        gymName = effectiveGymName,
        planName = planName,
        expiryDate = member.expiryDate,
    )

    PrimeModalDialog(title = "Message ${member.fullName}", onDismiss = onDismiss) {
        Text(
            text = FormatUtils.formatPhoneDisplay(member.whatsappNumber),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DropdownField(
            label = "Template",
            selectedText = selectable.firstOrNull { it.first == selectedEventKey }?.second ?: "Reminder",
            options = selectable,
            onSelect = { selectedEventKey = it },
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, LineSubtle),
        ) {
            Text(
                text = preview,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            )
        }
        if (!member.whatsappConsent) {
            Text(
                text = "This member has not agreed to WhatsApp messages.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusAmberText,
            )
        }
        Button(
            onClick = {
                val opened = openWhatsAppChat(context, member.whatsappNumber, preview)
                onLog(selectedEventKey, preview, if (opened) "sent" else "logged")
                onDismiss()
            },
            enabled = member.whatsappConsent,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_whatsapp_button"),
        ) {
            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open in WhatsApp", fontWeight = FontWeight.SemiBold)
        }
        GhostButton(
            onClick = {
                onLog(selectedEventKey, preview, "logged")
                onDismiss()
            },
            enabled = member.whatsappConsent,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Log reminder only")
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
fun ReceiptDialog(
    payment: PaymentDoc,
    gym: GymSettingsDoc,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val effectiveGymName = gym.gymName.ifBlank { "Gym Management" }
    val amountInt = payment.amountInr.toInt()
    val rows = listOf(
        "Receipt no." to payment.receiptNo,
        "Date" to FormatUtils.formatDateIst(payment.paidOn),
        "Member" to "${payment.memberName} (${payment.memberCode})",
        "Phone" to FormatUtils.formatPhoneDisplay(payment.memberPhone),
        "Plan" to (payment.planName ?: "—"),
        "Method" to payment.method,
        "Reference" to payment.referenceNo.ifBlank { "—" },
        "Valid till" to FormatUtils.formatDateIst(payment.newExpiry),
        "Received by" to payment.recordedByName.ifBlank { "—" },
    )

    PrimeModalDialog(title = "Receipt", onDismiss = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, LineStrong),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = effectiveGymName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = listOf(gym.address.ifBlank { gym.city }, gym.phone)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                rows.forEachIndexed { idx, (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (idx < rows.lastIndex) {
                        HorizontalDivider(color = LineSubtle)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = LineStrong)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Amount paid",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = FormatUtils.formatInr(amountInt),
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = AccentMint,
                    )
                }
            }
        }
        Button(
            onClick = {
                val shareBody = buildString {
                    appendLine("$effectiveGymName — Payment Receipt")
                    appendLine("Receipt: ${payment.receiptNo}")
                    appendLine("Date: ${FormatUtils.formatDateIst(payment.paidOn)}")
                    appendLine("Member: ${payment.memberName} (${payment.memberCode})")
                    appendLine("Plan: ${payment.planName ?: "Membership"}")
                    appendLine("Method: ${payment.method}")
                    if (payment.referenceNo.isNotBlank()) appendLine("Ref: ${payment.referenceNo}")
                    appendLine("Valid till: ${FormatUtils.formatDateIst(payment.newExpiry)}")
                    appendLine("Amount paid: ${FormatUtils.formatInr(amountInt)}")
                }
                shareReceiptText(context, shareBody)
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("share_receipt_button"),
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share receipt", fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
