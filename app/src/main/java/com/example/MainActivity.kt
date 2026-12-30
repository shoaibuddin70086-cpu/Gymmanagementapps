package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.FirestoreGymRepository
import com.example.data.MemberDoc
import com.example.data.PaymentDoc
import com.example.ui.AccessState
import com.example.ui.AppRoute
import com.example.ui.GymViewModel
import com.example.ui.ToastEvent
import com.example.ui.components.BadgeTone
import com.example.ui.components.GhostButton
import com.example.ui.components.GymLogoImage
import com.example.ui.components.MemberDialog
import com.example.ui.components.PaymentDialog
import com.example.ui.components.ReceiptDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.WhatsAppDialog
import com.example.ui.screens.AccessGateScreen
import com.example.ui.screens.AccessPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentGreenSoft
import com.example.ui.theme.AccentMint
import com.example.ui.theme.CanvasDark
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.PrimeFitnessTheme
import com.example.ui.theme.StatusAmberText
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.StatusRedText
import com.example.ui.theme.SurfaceDark
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            PrimeFitnessTheme {
                GymManagementRoot()
            }
        }
    }
}

private fun routeIcon(route: AppRoute): ImageVector = when (route) {
    AppRoute.DASHBOARD -> Icons.Rounded.Dashboard
    AppRoute.MEMBERS -> Icons.Rounded.Group
    AppRoute.CHECK_IN -> Icons.Rounded.QrCodeScanner
    AppRoute.PAYMENTS -> Icons.Rounded.CreditCard
    AppRoute.PLANS -> Icons.Rounded.FitnessCenter
    AppRoute.MESSAGES -> Icons.Rounded.ChatBubbleOutline
    AppRoute.ACCESS -> Icons.Rounded.AdminPanelSettings
    AppRoute.SETTINGS -> Icons.Rounded.Settings
}

@Composable
private fun GymManagementRoot() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        key(user.uid) {
            val appContext = LocalContext.current.applicationContext
            val databaseId = remember(appContext) {
                appContext.getString(R.string.firestore_database_id)
            }
            val vm: GymViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val db = FirebaseFirestore.getInstance(databaseId)
                        GymViewModel(FirestoreGymRepository(db), user.uid)
                    }
                },
            )
            AuthenticatedGymApp(vm = vm)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedGymApp(vm: GymViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val accessState by vm.accessState.collectAsStateWithLifecycle()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val currentRoute by vm.currentRoute.collectAsStateWithLifecycle()

    var activeToast by remember { mutableStateOf<ToastEvent?>(null) }
    var showMoreSheet by remember { mutableStateOf(false) }

    var showMemberDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<MemberDoc?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var paymentMember by remember { mutableStateOf<MemberDoc?>(null) }
    var messageMember by remember { mutableStateOf<MemberDoc?>(null) }
    var receiptPayment by remember { mutableStateOf<PaymentDoc?>(null) }

    val performSignOut: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    LaunchedEffect(Unit) {
        vm.toastEvents.collect { event ->
            activeToast = event
            delay(3600)
            if (activeToast == event) activeToast = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasDark),
    ) {
        when (val access = accessState) {
            is AccessState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AccentGreen)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Verifying account access...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            is AccessState.Pending -> {
                AccessGateScreen(
                    accessUser = access.user,
                    isBlocked = false,
                    onSubmitGymName = { vm.submitRequestedGymName(it) },
                    onRetry = { vm.refreshAccessAndListen() },
                    onSignOut = performSignOut,
                )
            }
            is AccessState.Blocked -> {
                AccessGateScreen(
                    accessUser = access.user,
                    isBlocked = true,
                    onRetry = { vm.refreshAccessAndListen() },
                    onSignOut = performSignOut,
                )
            }
            is AccessState.Error -> {
                AccessErrorScreen(
                    message = access.message,
                    onRetry = { vm.refreshAccessAndListen() },
                    onSignOut = performSignOut,
                )
            }
            is AccessState.Approved -> {
                val allowedRoutes = remember(state.isSuperAdmin, state.isOwner) {
                    AppRoute.entries.filter { route ->
                        when (route) {
                            AppRoute.ACCESS -> state.isSuperAdmin
                            AppRoute.SETTINGS -> state.isOwner
                            else -> true
                        }
                    }
                }
                val safeRoute = if (currentRoute in allowedRoutes) currentRoute else AppRoute.DASHBOARD
                val pendingCount = if (state.isSuperAdmin) state.pendingRequestsCount else 0

                if (safeRoute != AppRoute.DASHBOARD) {
                    BackHandler { vm.navigate(AppRoute.DASHBOARD) }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 700.dp

                    val contentBody: @Composable (Modifier) -> Unit = { bodyMod ->
                        Box(
                            modifier = bodyMod.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 960.dp),
                            ) {
                                when (safeRoute) {
                                    AppRoute.DASHBOARD -> DashboardScreen(
                                        state = state,
                                        onRenewMember = { member ->
                                            paymentMember = member
                                            showPaymentDialog = true
                                        },
                                        onRemindMember = { member ->
                                            messageMember = member
                                        },
                                        onOpenAccessPanel = { vm.navigate(AppRoute.ACCESS) },
                                    )
                                    AppRoute.MEMBERS -> MembersScreen(
                                        state = state,
                                        onAddMember = {
                                            editingMember = null
                                            showMemberDialog = true
                                        },
                                        onEditMember = { member ->
                                            editingMember = member
                                            showMemberDialog = true
                                        },
                                        onPayMember = { member ->
                                            paymentMember = member
                                            showPaymentDialog = true
                                        },
                                        onMessageMember = { member ->
                                            messageMember = member
                                        },
                                        onDeleteMember = { member ->
                                            vm.deleteMember(member)
                                        },
                                    )
                                    AppRoute.CHECK_IN -> CheckInScreen(
                                        state = state,
                                        onCheckIn = { member, method, onDone ->
                                            vm.checkIn(member, method, onDone)
                                        },
                                        onUndo = { vm.undoCheckIn(it) },
                                    )
                                    AppRoute.PAYMENTS -> PaymentsScreen(
                                        state = state,
                                        onRecordPayment = {
                                            paymentMember = null
                                            showPaymentDialog = true
                                        },
                                        onViewReceipt = { receiptPayment = it },
                                    )
                                    AppRoute.PLANS -> PlansScreen(
                                        state = state,
                                        onSavePlan = { existing, name, days, fee, desc, active, onDone ->
                                            vm.savePlan(existing, name, days, fee, desc, active, onDone)
                                        },
                                        onDeletePlan = { vm.deletePlan(it) },
                                    )
                                    AppRoute.MESSAGES -> MessagesScreen(
                                        state = state,
                                        onRunDailyReminders = { vm.runDailyReminders() },
                                        onUpdateTemplate = { template, onDone ->
                                            vm.updateTemplate(template, onDone)
                                        },
                                    )
                                    AppRoute.ACCESS -> AccessPanelScreen(
                                        state = state,
                                        onApproveGymOwner = { user, gymName -> vm.approveAsGymOwner(user, gymName) },
                                        onAssignStaff = { user, gymOwner -> vm.assignAsStaff(user, gymOwner) },
                                        onBlockUser = { vm.blockUser(it) },
                                        onRestoreUser = { vm.restoreUser(it) },
                                        onRemoveUser = { vm.removeUser(it) },
                                        onNotify = { vm.emitToast(it) },
                                    )
                                    AppRoute.SETTINGS -> SettingsScreen(
                                        state = state,
                                        onSaveSettings = { vm.saveSettings(it) },
                                        onOpenAccessPanel = { vm.navigate(AppRoute.ACCESS) },
                                        onSignOut = performSignOut,
                                        onClearDemoData = { vm.clearDemoData() },
                                    )
                                }
                            }
                        }
                    }

                    if (isWideScreen) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                        ) {
                            NavigationRail(
                                containerColor = SurfaceDark,
                                header = {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 12.dp),
                                    ) {
                                        GymLogoImage(logoUri = state.settings.logoUri, size = 40.dp)
                                    }
                                },
                                modifier = Modifier.fillMaxHeight(),
                            ) {
                                Spacer(modifier = Modifier.height(4.dp))
                                allowedRoutes.forEach { route ->
                                    NavigationRailItem(
                                        selected = safeRoute == route,
                                        onClick = { vm.navigate(route) },
                                        icon = {
                                            if (route == AppRoute.ACCESS && pendingCount > 0) {
                                                BadgedBox(badge = { Badge { Text(pendingCount.toString()) } }) {
                                                    Icon(routeIcon(route), contentDescription = route.label)
                                                }
                                            } else {
                                                Icon(routeIcon(route), contentDescription = route.label)
                                            }
                                        },
                                        label = { Text(route.label, maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = AccentMint,
                                            selectedTextColor = AccentMint,
                                            indicatorColor = AccentGreenSoft,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                NavigationRailItem(
                                    selected = false,
                                    onClick = performSignOut,
                                    icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out") },
                                    label = { Text("Sign out") },
                                    colors = NavigationRailItemDefaults.colors(
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(LineSubtle),
                            )
                            contentBody(Modifier.weight(1f))
                        }
                    } else {
                        Scaffold(
                            containerColor = CanvasDark,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            topBar = {
                                Surface(color = SurfaceDark) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            GymLogoImage(logoUri = state.settings.logoUri, size = 34.dp, cornerRadius = 10.dp)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = state.settings.gymName.ifBlank { "Gym Management" },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = state.accessUser?.fullName ?: "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (state.isSuperAdmin) {
                                                IconButton(
                                                    onClick = { vm.navigate(AppRoute.ACCESS) },
                                                    modifier = Modifier.testTag("topbar_access_button"),
                                                ) {
                                                    if (pendingCount > 0) {
                                                        BadgedBox(badge = { Badge { Text(pendingCount.toString()) } }) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.AdminPanelSettings,
                                                                contentDescription = "Open Client Gyms ($pendingCount pending)",
                                                                tint = StatusAmberText,
                                                            )
                                                        }
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                                            contentDescription = "Open Client Gyms",
                                                            tint = AccentMint,
                                                        )
                                                    }
                                                }
                                            }
                                            StatusBadge(
                                                label = when {
                                                    state.isSuperAdmin -> "Admin"
                                                    state.isOwner -> "Owner"
                                                    else -> "Staff"
                                                },
                                                tone = if (state.isOwner) BadgeTone.GREEN else BadgeTone.GREY,
                                            )
                                        }
                                        HorizontalDivider(color = LineSubtle)
                                    }
                                }
                            },
                            bottomBar = {
                                Surface(color = SurfaceDark) {
                                    Column {
                                        HorizontalDivider(color = LineSubtle)
                                        NavigationBar(
                                            containerColor = SurfaceDark,
                                            tonalElevation = 0.dp,
                                        ) {
                                            val primaryTabs = allowedRoutes.take(4)
                                            val moreSelected = safeRoute !in primaryTabs
                                            primaryTabs.forEach { route ->
                                                NavigationBarItem(
                                                    selected = safeRoute == route,
                                                    onClick = { vm.navigate(route) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = routeIcon(route),
                                                            contentDescription = route.label,
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = route.label,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = AccentMint,
                                                        selectedTextColor = AccentMint,
                                                        indicatorColor = AccentGreenSoft,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    ),
                                                    modifier = Modifier.testTag("nav_${route.name.lowercase()}"),
                                                )
                                            }
                                            NavigationBarItem(
                                                selected = moreSelected,
                                                onClick = { showMoreSheet = true },
                                                icon = {
                                                    if (pendingCount > 0) {
                                                        BadgedBox(badge = { Badge { Text(pendingCount.toString()) } }) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Menu,
                                                                contentDescription = "More options",
                                                            )
                                                        }
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Menu,
                                                            contentDescription = "More options",
                                                        )
                                                    }
                                                },
                                                label = { Text("More", maxLines = 1) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = AccentMint,
                                                    selectedTextColor = AccentMint,
                                                    indicatorColor = AccentGreenSoft,
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                                modifier = Modifier.testTag("nav_more"),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            contentBody(Modifier.padding(innerPadding))
                        }
                    }
                }

                if (showMoreSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showMoreSheet = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                        containerColor = SurfaceDark,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "More",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                            allowedRoutes.drop(4).forEach { route ->
                                val selected = safeRoute == route
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) AccentGreenSoft else Color.Transparent)
                                        .clickable {
                                            vm.navigate(route)
                                            showMoreSheet = false
                                        }
                                        .padding(horizontal = 14.dp, vertical = 14.dp)
                                        .testTag("more_${route.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = routeIcon(route),
                                        contentDescription = null,
                                        tint = if (selected) AccentMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = route.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) AccentMint else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (route == AppRoute.ACCESS && pendingCount > 0) {
                                        Text(
                                            text = "$pendingCount pending",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = StatusAmberText,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = LineSubtle, modifier = Modifier.padding(vertical = 6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        showMoreSheet = false
                                        performSignOut()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                                    .testTag("more_sign_out"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = "Sign out",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        // Floating toast notification at top
        AnimatedVisibility(
            visible = activeToast != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            activeToast?.let { toast ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (toast.isError) StatusRedSoft else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (toast.isError) StatusRedText.copy(alpha = 0.45f) else AccentGreen.copy(alpha = 0.45f),
                    ),
                    shadowElevation = 8.dp,
                ) {
                    Text(
                        text = toast.message,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (toast.isError) StatusRedText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }

    if (accessState is AccessState.Approved) {
        if (showMemberDialog) {
            val current = editingMember
            MemberDialog(
                member = current,
                plans = state.plans,
                onDismiss = { showMemberDialog = false },
                onSave = { name, phone, planId, joinDate, expiry, trainer, notes, consent, sendWelcome ->
                    vm.saveMember(
                        existing = current,
                        fullName = name,
                        rawPhone = phone,
                        planId = planId,
                        joinDate = joinDate,
                        manualExpiryDate = expiry,
                        trainer = trainer,
                        notes = notes,
                        whatsappConsent = consent,
                        sendWelcome = sendWelcome,
                    ) {
                        showMemberDialog = false
                    }
                },
            )
        }

        if (showPaymentDialog) {
            PaymentDialog(
                initialMember = paymentMember,
                members = state.members,
                plans = state.plans,
                onDismiss = { showPaymentDialog = false },
                onSave = { member, planId, amount, method, refNo, paidOn, sendReceipt ->
                    vm.recordPayment(
                        member = member,
                        planId = planId,
                        amountInr = amount,
                        method = method,
                        referenceNo = refNo,
                        paidOn = paidOn,
                        sendReceipt = sendReceipt,
                    ) { savedPayment ->
                        showPaymentDialog = false
                        receiptPayment = savedPayment
                    }
                },
            )
        }

        messageMember?.let { member ->
            WhatsAppDialog(
                member = member,
                planName = state.planNameFor(member.planId) ?: "Membership",
                gymName = state.settings.gymName,
                templates = state.templates,
                onDismiss = { messageMember = null },
                onLog = { eventKey, body, status ->
                    vm.logWhatsAppMessage(member, eventKey, body, status)
                    vm.emitToast(
                        if (status == "sent") "Opening WhatsApp..." else "Reminder logged.",
                    )
                },
            )
        }

        receiptPayment?.let { payment ->
            ReceiptDialog(
                payment = payment,
                gym = state.settings,
                onDismiss = { receiptPayment = null },
            )
        }
    }
}

@Composable
private fun AccessErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasDark)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LineSubtle),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = StatusRedText,
                    modifier = Modifier.size(40.dp),
                )
                Text(
                    text = "Unable to verify access",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("access_error_retry"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retry", fontWeight = FontWeight.SemiBold)
                }
                GhostButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("access_error_sign_out"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign out")
                }
            }
        }
    }
}
