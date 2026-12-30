package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessUser
import com.example.data.AttendanceDoc
import com.example.data.FirestoreGymRepository
import com.example.data.GymSettingsDoc
import com.example.data.MemberDoc
import com.example.data.MessageLogDoc
import com.example.data.PaymentDoc
import com.example.data.PlanDoc
import com.example.data.TemplateDoc
import com.example.util.FormatUtils
import com.example.util.MemberStatusKind
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppRoute(val label: String) {
    DASHBOARD("Home"),
    MEMBERS("Members"),
    CHECK_IN("Check-in"),
    PAYMENTS("Payments"),
    PLANS("Plans"),
    MESSAGES("WhatsApp"),
    ACCESS("Clients"),
    SETTINGS("Settings"),
}

data class MonthlyRevenuePoint(
    val key: String,
    val monthLabel: String,
    val upi: Int,
    val cash: Int,
    val other: Int,
) {
    val total: Int get() = upi + cash + other
}

data class DashboardMetrics(
    val thisMonthCollection: Int = 0,
    val activeMembers: Int = 0,
    val totalMembers: Int = 0,
    val pendingRenewalsCount: Int = 0,
    val pendingRenewalsAmount: Int = 0,
    val todayAttendance: Int = 0,
    val expiredMembers: Int = 0,
)

data class ToastEvent(
    val message: String,
    val isError: Boolean = false,
)

sealed interface AccessState {
    data object Loading : AccessState
    data class Pending(val user: AccessUser) : AccessState
    data class Blocked(val user: AccessUser) : AccessState
    data class Approved(val user: AccessUser) : AccessState
    data class Error(val message: String) : AccessState
}

data class GymUiState(
    val todayIst: String = FormatUtils.todayIst(),
    val accessUser: AccessUser? = null,
    val allUsers: List<AccessUser> = emptyList(),
    val settings: GymSettingsDoc = GymSettingsDoc(),
    val plans: List<PlanDoc> = emptyList(),
    val members: List<MemberDoc> = emptyList(),
    val payments: List<PaymentDoc> = emptyList(),
    val todayAttendance: List<AttendanceDoc> = emptyList(),
    val templates: List<TemplateDoc> = emptyList(),
    val messageLogs: List<MessageLogDoc> = emptyList(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val revenueSeries: List<MonthlyRevenuePoint> = emptyList(),
    val expiringSoon: List<MemberDoc> = emptyList(),
    val dataError: String? = null,
) {
    val isSuperAdmin: Boolean get() = accessUser?.isSuperAdmin == true
    val isOwner: Boolean get() = accessUser?.isOwner == true
    val tenantId: String get() = accessUser?.effectiveTenantId ?: ""
    val pendingRequestsCount: Int get() = allUsers.count { it.status == "pending" }
    val planMap: Map<String, PlanDoc> get() = plans.associateBy { it.id }
    fun planNameFor(planId: String?): String? = planId?.let { planMap[it]?.name }
}

private data class GymCoreData(
    val settings: GymSettingsDoc,
    val plans: List<PlanDoc>,
    val members: List<MemberDoc>,
    val payments: List<PaymentDoc>,
)

private data class GymSecondaryData(
    val attendance: List<AttendanceDoc>,
    val templates: List<TemplateDoc>,
    val logs: List<MessageLogDoc>,
    val allUsers: List<AccessUser>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class GymViewModel(
    private val repository: FirestoreGymRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val todayIst = FormatUtils.todayIst()
    private val _toastEvents = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<ToastEvent> = _toastEvents.asSharedFlow()

    private val _currentRoute = MutableStateFlow(AppRoute.DASHBOARD)
    val currentRoute: StateFlow<AppRoute> = _currentRoute.asStateFlow()

    private val _accessState = MutableStateFlow<AccessState>(AccessState.Loading)
    val accessState: StateFlow<AccessState> = _accessState.asStateFlow()

    private val _dataError = MutableStateFlow<String?>(null)

    private var seededTenantId: String? = null

    val uiState: StateFlow<GymUiState> = _accessState.flatMapLatest { access ->
        if (access !is AccessState.Approved) {
            flowOf(GymUiState(todayIst = todayIst))
        } else {
            val tid = access.user.effectiveTenantId
            val coreFlow = combine(
                repository.observeSettings(tid),
                repository.observePlans(tid),
                repository.observeMembers(tid),
                repository.observePayments(tid),
            ) { settings, plans, members, payments ->
                GymCoreData(settings, plans, members, payments)
            }
            val usersFlow = if (access.user.isSuperAdmin) {
                repository.observeAllAccessUsers()
            } else {
                flowOf(emptyList())
            }
            val secFlow = combine(
                repository.observeAttendanceToday(tid, todayIst),
                repository.observeTemplates(tid),
                repository.observeMessageLogs(tid),
                usersFlow,
            ) { attendance, templates, logs, allUsers ->
                GymSecondaryData(attendance, templates, logs, allUsers)
            }
            combine(coreFlow, secFlow, _dataError) { core, sec, err ->
                buildUiState(access.user, core, sec, err)
            }.catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val msg = (fsErr ?: error).message ?: "Could not sync gym data."
                emit(GymUiState(todayIst = todayIst, accessUser = access.user, dataError = msg))
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = GymUiState(todayIst = todayIst),
    )

    init {
        refreshAccessAndListen()
    }

    fun refreshAccessAndListen() {
        val firebaseUser = Firebase.auth.currentUser
        if (firebaseUser == null || firebaseUser.uid != currentUserId) {
            _accessState.value = AccessState.Error("Authentication session missing.")
            return
        }
        viewModelScope.launch {
            _accessState.value = AccessState.Loading
            repository.ensureAccessUser(firebaseUser).onFailure { err ->
                _accessState.value = AccessState.Error(err.message ?: "Could not verify access.")
                return@launch
            }
            repository.observeAccessUser(currentUserId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _accessState.value = AccessState.Error((fsErr ?: error).message ?: "Failed to check access.")
                }
                .collect { userDoc ->
                    when {
                        userDoc == null -> _accessState.value = AccessState.Error("Account record not found.")
                        userDoc.isBlocked -> _accessState.value = AccessState.Blocked(userDoc)
                        !userDoc.isApproved -> _accessState.value = AccessState.Pending(userDoc)
                        else -> {
                            _accessState.value = AccessState.Approved(userDoc)
                            val tid = userDoc.effectiveTenantId
                            if (userDoc.isOwner && seededTenantId != tid) {
                                seededTenantId = tid
                                repository.seedDefaultsForTenant(tid, userDoc.displayGymName)
                            }
                        }
                    }
                }
        }
    }

    fun submitRequestedGymName(gymName: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateRequestedGymName(currentUserId, gymName)
                .onSuccess {
                    emitToast("Gym name saved for approval.")
                    onDone()
                }
                .onFailure { emitToast(it.message ?: "Could not save gym name.", true) }
        }
    }

    private fun buildUiState(
        accessUser: AccessUser,
        core: GymCoreData,
        sec: GymSecondaryData,
        err: String?,
    ): GymUiState {
        val planMap = core.plans.associateBy { it.id }
        val currentMonthKey = FormatUtils.monthKeyFromYmd(todayIst)
        val thisMonthCollection = core.payments
            .filter { FormatUtils.monthKeyFromYmd(it.paidOn) == currentMonthKey }
            .sumOf { it.amountInr.toInt() }

        var activeCount = 0
        var expiredCount = 0
        var pendingRenewalsCount = 0
        var pendingRenewalsAmount = 0
        val expiringSoonList = mutableListOf<MemberDoc>()

        core.members.forEach { member ->
            when (FormatUtils.getMemberStatus(member.expiryDate, todayIst).kind) {
                MemberStatusKind.ACTIVE -> activeCount++
                MemberStatusKind.EXPIRING -> {
                    activeCount++
                    pendingRenewalsCount++
                    pendingRenewalsAmount += member.planId?.let { planMap[it]?.feeInr?.toInt() } ?: 0
                    expiringSoonList.add(member)
                }
                MemberStatusKind.EXPIRED -> {
                    expiredCount++
                    pendingRenewalsCount++
                    pendingRenewalsAmount += member.planId?.let { planMap[it]?.feeInr?.toInt() } ?: 0
                }
            }
        }

        val revenue = FormatUtils.lastNMonthKeys(6).map { (key, label) ->
            val monthPayments = core.payments.filter { FormatUtils.monthKeyFromYmd(it.paidOn) == key }
            val upi = monthPayments.filter { it.method == "UPI" }.sumOf { it.amountInr.toInt() }
            val cash = monthPayments.filter { it.method == "Cash" }.sumOf { it.amountInr.toInt() }
            val other = monthPayments.filter { it.method != "UPI" && it.method != "Cash" }.sumOf { it.amountInr.toInt() }
            MonthlyRevenuePoint(key, label, upi, cash, other)
        }

        return GymUiState(
            todayIst = todayIst,
            accessUser = accessUser,
            allUsers = sec.allUsers,
            settings = core.settings,
            plans = core.plans,
            members = core.members,
            payments = core.payments,
            todayAttendance = sec.attendance,
            templates = sec.templates,
            messageLogs = sec.logs,
            metrics = DashboardMetrics(
                thisMonthCollection = thisMonthCollection,
                activeMembers = activeCount,
                totalMembers = core.members.size,
                pendingRenewalsCount = pendingRenewalsCount,
                pendingRenewalsAmount = pendingRenewalsAmount,
                todayAttendance = sec.attendance.size,
                expiredMembers = expiredCount,
            ),
            revenueSeries = revenue,
            expiringSoon = expiringSoonList.sortedBy { it.expiryDate },
            dataError = err,
        )
    }

    fun navigate(route: AppRoute) {
        _currentRoute.value = route
    }

    fun emitToast(message: String, isError: Boolean = false) {
        _toastEvents.tryEmit(ToastEvent(message, isError))
    }

    // Super Admin client license management
    fun approveAsGymOwner(target: AccessUser, gymNameOverride: String? = null) {
        val ownTenant = "gym_${target.uid}"
        val label = gymNameOverride?.trim()?.takeIf { it.isNotBlank() } ?: target.displayGymName
        viewModelScope.launch {
            repository.updateUserLicense(target.uid, "gym_owner", "approved", ownTenant, label)
                .onSuccess { emitToast("Approved ${target.fullName} — private gym \"$label\" unlocked.") }
                .onFailure { emitToast(it.message ?: "Failed to approve gym owner.", true) }
        }
    }

    fun assignAsStaff(target: AccessUser, targetGymOwner: AccessUser) {
        val gymTenant = targetGymOwner.effectiveTenantId
        val label = targetGymOwner.displayGymName
        viewModelScope.launch {
            repository.updateUserLicense(target.uid, "staff", "approved", gymTenant, label)
                .onSuccess { emitToast("Assigned ${target.fullName} as staff for \"$label\".") }
                .onFailure { emitToast(it.message ?: "Failed to assign staff.", true) }
        }
    }

    fun blockUser(target: AccessUser) {
        viewModelScope.launch {
            repository.updateUserLicense(target.uid, target.role, "blocked", target.effectiveTenantId, target.assignedGymName)
                .onSuccess { emitToast("Suspended ${target.displayGymName} (${target.fullName}).") }
                .onFailure { emitToast(it.message ?: "Failed to suspend account.", true) }
        }
    }

    fun restoreUser(target: AccessUser) {
        viewModelScope.launch {
            repository.updateUserLicense(target.uid, target.role, "approved", target.effectiveTenantId, target.assignedGymName)
                .onSuccess { emitToast("Restored access for ${target.fullName}.") }
                .onFailure { emitToast(it.message ?: "Failed to restore access.", true) }
        }
    }

    fun removeUser(target: AccessUser) {
        viewModelScope.launch {
            repository.deleteAccessUser(target.uid)
                .onSuccess { emitToast("Removed ${target.fullName}.") }
                .onFailure { emitToast(it.message ?: "Failed to remove user.", true) }
        }
    }

    private fun activeTenant(): String? =
        uiState.value.tenantId.takeIf { it.isNotBlank() }

    fun saveMember(
        existing: MemberDoc?,
        fullName: String,
        rawPhone: String,
        planId: String?,
        joinDate: String,
        manualExpiryDate: String,
        trainer: String,
        notes: String,
        whatsappConsent: Boolean,
        sendWelcome: Boolean,
        onDone: () -> Unit = {},
    ) {
        val tid = activeTenant() ?: return
        val state = uiState.value
        viewModelScope.launch {
            repository.saveMember(
                tenantId = tid,
                existing = existing,
                allMembers = state.members,
                plans = state.plans,
                settings = state.settings,
                templates = state.templates,
                fullName = fullName,
                rawPhone = rawPhone,
                planId = planId,
                joinDate = joinDate,
                manualExpiryDate = manualExpiryDate,
                trainer = trainer,
                notes = notes,
                whatsappConsent = whatsappConsent,
                sendWelcome = sendWelcome,
            ).onSuccess {
                emitToast(if (existing == null) "Member added." else "Member updated.")
                onDone()
            }.onFailure {
                emitToast(it.message ?: "Could not save member.", true)
            }
        }
    }

    fun deleteMember(member: MemberDoc) {
        val tid = activeTenant() ?: return
        viewModelScope.launch {
            repository.deleteMember(tid, member.id)
                .onSuccess { emitToast("Member deleted.") }
                .onFailure { emitToast(it.message ?: "Could not delete member.", true) }
        }
    }

    fun checkIn(member: MemberDoc, method: String, onDone: () -> Unit = {}) {
        val tid = activeTenant() ?: return
        val state = uiState.value
        val byName = state.accessUser?.fullName ?: "Desk"
        val planName = state.planNameFor(member.planId)
        viewModelScope.launch {
            repository.checkInMember(tid, member, planName, byName, state.todayAttendance, method)
                .onSuccess { res ->
                    val base = if (res.alreadyCheckedIn) {
                        "${res.memberName} is already checked in today."
                    } else {
                        "${res.memberName} checked in."
                    }
                    emitToast(
                        if (res.isExpired) "$base Membership expired, please collect renewal." else base,
                        isError = res.isExpired,
                    )
                    onDone()
                }
                .onFailure { emitToast(it.message ?: "Check-in failed.", true) }
        }
    }

    fun undoCheckIn(attendance: AttendanceDoc) {
        val tid = activeTenant() ?: return
        viewModelScope.launch {
            repository.undoCheckIn(tid, attendance.id)
                .onSuccess { emitToast("Check-in undone for ${attendance.fullName}.") }
                .onFailure { emitToast("Could not undo check-in.", true) }
        }
    }

    fun recordPayment(
        member: MemberDoc,
        planId: String?,
        amountInr: Int,
        method: String,
        referenceNo: String,
        paidOn: String,
        sendReceipt: Boolean,
        onDone: (PaymentDoc) -> Unit = {},
    ) {
        val tid = activeTenant() ?: return
        val state = uiState.value
        val plan = state.plans.firstOrNull { it.id == planId }
        val byName = state.accessUser?.fullName?.ifBlank { "Owner" } ?: "Owner"
        viewModelScope.launch {
            repository.recordPayment(
                tenantId = tid,
                member = member,
                plan = plan,
                allPayments = state.payments,
                settings = state.settings,
                templates = state.templates,
                amountInr = amountInr,
                method = method,
                referenceNo = referenceNo,
                paidOn = paidOn,
                sendReceipt = sendReceipt,
                recordedByName = byName,
            ).onSuccess { saved ->
                emitToast("Payment recorded and membership extended.")
                onDone(saved)
            }.onFailure { emitToast(it.message ?: "Could not save payment.", true) }
        }
    }

    fun savePlan(
        existing: PlanDoc?,
        name: String,
        durationDays: Int,
        feeInr: Int,
        description: String,
        active: Boolean,
        onDone: () -> Unit = {},
    ) {
        val tid = activeTenant() ?: return
        viewModelScope.launch {
            repository.savePlan(tid, existing, name, durationDays, feeInr, description, active)
                .onSuccess {
                    emitToast("Plan saved.")
                    onDone()
                }
                .onFailure { emitToast(it.message ?: "Could not save plan.", true) }
        }
    }

    fun deletePlan(plan: PlanDoc) {
        val tid = activeTenant() ?: return
        val membersOnPlan = uiState.value.members.filter { it.planId == plan.id }
        viewModelScope.launch {
            repository.deletePlan(tid, plan.id, membersOnPlan)
                .onSuccess { emitToast("Plan deleted.") }
                .onFailure { emitToast(it.message ?: "Could not delete plan.", true) }
        }
    }

    fun updateTemplate(template: TemplateDoc, onDone: () -> Unit = {}) {
        val tid = activeTenant() ?: return
        viewModelScope.launch {
            repository.updateTemplate(tid, template)
                .onSuccess {
                    emitToast("Template saved.")
                    onDone()
                }
                .onFailure { emitToast(it.message ?: "Could not save template.", true) }
        }
    }

    fun logWhatsAppMessage(member: MemberDoc, eventKey: String, body: String, status: String) {
        val tid = activeTenant() ?: return
        viewModelScope.launch {
            repository.logMessage(tid, member.id, member.fullName, member.whatsappNumber, eventKey, body, status)
        }
    }

    fun runDailyReminders() {
        val tid = activeTenant() ?: return
        val state = uiState.value
        viewModelScope.launch {
            repository.runDailyReminderJob(tid, state.members, state.plans, state.settings, state.templates)
                .onSuccess { s ->
                    emitToast("Matched ${s.matched}: logged ${s.logged}, skipped ${s.skippedNoConsent}.")
                }
                .onFailure { emitToast("Reminder job failed.", true) }
        }
    }

    fun saveSettings(settings: GymSettingsDoc) {
        val tid = activeTenant() ?: return
        viewModelScope.launch {
            repository.saveSettings(tid, currentUserId, settings)
                .onSuccess { emitToast("Gym settings saved.") }
                .onFailure { emitToast(it.message ?: "Could not save settings.", true) }
        }
    }

    fun clearDemoData() {
        val tid = activeTenant() ?: return
        viewModelScope.launch {
            repository.clearDemoData(tid)
                .onSuccess { emitToast("Demo data cleared.") }
                .onFailure { emitToast(it.message ?: "Could not clear demo data.", true) }
        }
    }
}
