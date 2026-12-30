package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AccessUser
import com.example.ui.GymUiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.DangerConfirmDialog
import com.example.ui.components.DangerOutlineButton
import com.example.ui.components.EmptyState
import com.example.ui.components.GhostButton
import com.example.ui.components.MemberAvatar
import com.example.ui.components.PageHeader
import com.example.ui.components.PrimeCard
import com.example.ui.components.PrimeModalDialog
import com.example.ui.components.PrimeTextField
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusAmberText
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.StatusRedText

@Composable
fun AccessPanelScreen(
    state: GymUiState,
    onApproveGymOwner: (user: AccessUser, gymNameOverride: String?) -> Unit,
    onAssignStaff: (user: AccessUser, gymOwner: AccessUser) -> Unit,
    onBlockUser: (AccessUser) -> Unit,
    onRestoreUser: (AccessUser) -> Unit,
    onRemoveUser: (AccessUser) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val databaseId = stringResource(R.string.firestore_database_id)

    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var removeTarget by remember { mutableStateOf<AccessUser?>(null) }
    var assignStaffTarget by remember { mutableStateOf<AccessUser?>(null) }

    val pendingCount = remember(state.allUsers) { state.allUsers.count { it.status == "pending" } }
    val activeGymsCount = remember(state.allUsers) {
        state.allUsers.count { (it.role == "gym_owner" || it.role == "super_admin") && it.status == "approved" }
    }
    val staffCount = remember(state.allUsers) {
        state.allUsers.count { it.role == "staff" && it.status == "approved" }
    }
    val blockedCount = remember(state.allUsers) { state.allUsers.count { it.status == "blocked" } }

    val availableGyms = remember(state.allUsers) {
        state.allUsers.filter { (it.role == "gym_owner" || it.role == "super_admin") && it.status == "approved" }
    }

    val filteredUsers = remember(state.allUsers, search, filter) {
        val q = search.trim().lowercase()
        state.allUsers.filter { u ->
            val statusMatch = when (filter) {
                "pending" -> u.status == "pending"
                "active" -> u.status == "approved"
                "blocked" -> u.status == "blocked"
                else -> true
            }
            val queryMatch = q.isEmpty() ||
                u.fullName.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.displayGymName.lowercase().contains(q)
            statusMatch && queryMatch
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader(
                title = "Client Gyms",
                subtitle = "Super Admin · license & workspace manager",
                action = {
                    StatusBadge(
                        label = if (pendingCount > 0) "$pendingCount pending" else "All clear",
                        tone = if (pendingCount > 0) BadgeTone.AMBER else BadgeTone.GREEN,
                    )
                },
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

        // Info explanation banner
        item {
            PrimeCard(contentPadding = 12.dp) {
                Text(
                    text = "Har gym buyer ko alag private workspace milta hai — wo apna Gym Name, Logo, Plans, Members aur Payments apne hisaab se use karta hai. Ek gym ka data dusre gym ko kabhi nahi dikhta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 2x2 Summary KPI Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AccessStatCard(
                        label = "Pending",
                        count = pendingCount,
                        icon = Icons.Rounded.HourglassTop,
                        highlightColor = if (pendingCount > 0) StatusAmberText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { filter = "pending" },
                    )
                    AccessStatCard(
                        label = "Active Gyms",
                        count = activeGymsCount,
                        icon = Icons.Rounded.Storefront,
                        highlightColor = AccentMint,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { filter = "active" },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AccessStatCard(
                        label = "Staff",
                        count = staffCount,
                        icon = Icons.Rounded.Group,
                        highlightColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { filter = "active" },
                    )
                    AccessStatCard(
                        label = "Suspended",
                        count = blockedCount,
                        icon = Icons.Rounded.Block,
                        highlightColor = if (blockedCount > 0) StatusRedText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { filter = "blocked" },
                    )
                }
            }
        }

        // Search
        item {
            PrimeTextField(
                value = search,
                onValueChange = { search = it },
                label = "Search clients",
                placeholder = "Gym name, owner name, or Gmail",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier.testTag("access_search_input"),
            )
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "all" to "All (${state.allUsers.size})",
                    "pending" to "Pending ($pendingCount)",
                    "active" to "Active (${activeGymsCount + staffCount})",
                    "blocked" to "Suspended ($blockedCount)",
                ).forEach { (key, label) ->
                    val selected = filter == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) AccentGreen else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clickable { filter = key }
                            .testTag("access_filter_$key"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        // User cards
        if (filteredUsers.isEmpty()) {
            item {
                PrimeCard {
                    EmptyState(
                        icon = Icons.Rounded.FitnessCenter,
                        message = if (filter == "pending") "No pending gym approvals." else "No client accounts found.",
                        hint = "Whenever a gym owner signs in with Google, they appear here automatically.",
                    )
                }
            }
        } else {
            items(filteredUsers, key = { it.uid.ifBlank { it.id } }) { user ->
                val isSelf = user.uid == state.accessUser?.uid
                ClientUserCard(
                    user = user,
                    isSelf = isSelf,
                    canAssignStaff = availableGyms.isNotEmpty(),
                    onApproveNewGym = { onApproveGymOwner(user, null) },
                    onAssignStaffClick = { assignStaffTarget = user },
                    onBlock = { onBlockUser(user) },
                    onRestore = { onRestoreUser(user) },
                    onRemove = { removeTarget = user },
                )
            }
        }

        // Cloud Backend Reference Card
        item {
            PrimeCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = AccentMint,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cloud Backend Info",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Each approved buyer gets an isolated database path gyms/{tenantId}/... enforced by server-side Cloud Firestore rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, LineSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Database ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                            Text(
                                text = databaseId,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Firestore Database ID", databaseId))
                                onNotify("Database ID copied.")
                            },
                            modifier = Modifier.testTag("copy_db_id_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Database ID",
                                tint = AccentMint,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                GhostButton(
                    onClick = {
                        val projectId = "gen-lang-client-0929190459"
                        val url = "https://console.firebase.google.com/project/$projectId/firestore/databases/$databaseId/data/~2Faccess_users"
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                            .onFailure { onNotify("Could not open browser.") }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_firebase_console_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Firebase Console", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Assign Staff to an existing Gym dialog
    assignStaffTarget?.let { target ->
        PrimeModalDialog(
            title = "Assign ${target.fullName} to gym",
            onDismiss = { assignStaffTarget = null },
        ) {
            Text(
                text = "Pick which active gym this staff member should access:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            availableGyms.forEachIndexed { idx, gymOwner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onAssignStaff(target, gymOwner)
                            assignStaffTarget = null
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = AccentMint,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = gymOwner.displayGymName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = gymOwner.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (idx < availableGyms.lastIndex) {
                    HorizontalDivider(color = LineSubtle)
                }
            }
        }
    }

    removeTarget?.let { target ->
        DangerConfirmDialog(
            title = "Remove client login",
            message = "Remove ${target.fullName} (${target.email}) from access list? Their gym data stays safe in Firestore if they re-register.",
            confirmLabel = "Remove",
            onConfirm = { onRemoveUser(target) },
            onDismiss = { removeTarget = null },
        )
    }
}

@Composable
private fun AccessStatCard(
    label: String,
    count: Int,
    icon: ImageVector,
    highlightColor: Color,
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
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = highlightColor,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = highlightColor,
        )
    }
}

@Composable
private fun ClientUserCard(
    user: AccessUser,
    isSelf: Boolean,
    canAssignStaff: Boolean,
    onApproveNewGym: () -> Unit,
    onAssignStaffClick: () -> Unit,
    onBlock: () -> Unit,
    onRestore: () -> Unit,
    onRemove: () -> Unit,
) {
    val isPending = user.status == "pending"
    val isBlocked = user.status == "blocked"
    val borderColor = when {
        isPending -> StatusAmberText.copy(alpha = 0.45f)
        isBlocked -> StatusRedText.copy(alpha = 0.35f)
        else -> LineSubtle
    }
    val containerColor = if (isPending) StatusAmberSoft else MaterialTheme.colorScheme.surface

    val badgeLabel = when {
        isPending -> "Pending"
        isBlocked -> "Suspended"
        user.role == "super_admin" -> "Super Admin"
        user.role == "gym_owner" -> "Gym Owner"
        else -> "Staff"
    }
    val badgeTone = when {
        isPending -> BadgeTone.AMBER
        isBlocked -> BadgeTone.RED
        user.role == "super_admin" || user.role == "gym_owner" -> BadgeTone.GREEN
        else -> BadgeTone.GREY
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!user.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = user.photoUrl,
                        contentDescription = "${user.fullName} profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                } else {
                    MemberAvatar(name = user.displayGymName, size = 42.dp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSelf) "${user.displayGymName} (You)" else user.displayGymName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${user.fullName} · ${user.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(label = badgeLabel, tone = badgeTone)
            }

            if (!isSelf) {
                when (user.status) {
                    "pending" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onApproveNewGym,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("approve_gym_${user.uid}"),
                            ) {
                                Text("Approve Own Gym", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            if (canAssignStaff) {
                                GhostButton(
                                    onClick = onAssignStaffClick,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("As Staff", maxLines = 1)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DangerOutlineButton(
                                onClick = onBlock,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("Suspend")
                            }
                            DangerOutlineButton(
                                onClick = onRemove,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("Remove")
                            }
                        }
                    }
                    "blocked" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onRestore,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("Restore Access", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            DangerOutlineButton(
                                onClick = onRemove,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("Remove")
                            }
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (user.role == "staff") {
                                GhostButton(
                                    onClick = onApproveNewGym,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Text("Give Own Gym", maxLines = 1)
                                }
                            } else if (canAssignStaff) {
                                GhostButton(
                                    onClick = onAssignStaffClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Text("Assign Staff", maxLines = 1)
                                }
                            }
                            DangerOutlineButton(
                                onClick = onBlock,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("Suspend")
                            }
                        }
                    }
                }
            }
        }
    }
}
