package com.example.data

import android.content.Context
import com.example.R
import com.example.util.FormatUtils
import com.example.util.MemberStatusKind
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

const val SUPER_ADMIN_EMAIL = "heyyshoaib@gmail.com"

data class CheckInOutcome(
    val alreadyCheckedIn: Boolean,
    val isExpired: Boolean,
    val memberName: String,
)

data class ReminderSummary(
    val matched: Int,
    val logged: Int,
    val skippedNoConsent: Int,
)

class FirestoreGymRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")

    private fun isBootstrappedSuperAdmin(user: FirebaseUser): Boolean =
        user.isEmailVerified && user.email?.lowercase() == SUPER_ADMIN_EMAIL

    private fun gymDoc(tenantId: String): DocumentReference =
        db.collection("gyms").document(tenantId)

    suspend fun ensureAccessUser(user: FirebaseUser): Result<AccessUser> = try {
        val docRef = db.collection("access_users").document(user.uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val isAdmin = isBootstrappedSuperAdmin(user)
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
                ?: "Gym User"
            val email = user.email?.lowercase() ?: "${user.uid}@local.invalid"
            val defaultTenant = "gym_${user.uid}"
            val payload = mapOf(
                "uid" to user.uid,
                "email" to email,
                "fullName" to displayName.take(120),
                "photoUrl" to user.photoUrl?.toString()?.take(500),
                "role" to if (isAdmin) "super_admin" else "gym_owner",
                "status" to if (isAdmin) "approved" else "pending",
                "tenantId" to defaultTenant,
                "assignedGymName" to if (isAdmin) "Platform Admin Gym" else null,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            val created = docRef.get().await()
                .toObject(AccessUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: AccessUser(
                    id = user.uid,
                    uid = user.uid,
                    email = email,
                    fullName = displayName,
                    photoUrl = user.photoUrl?.toString(),
                    role = if (isAdmin) "super_admin" else "gym_owner",
                    status = if (isAdmin) "approved" else "pending",
                    tenantId = defaultTenant,
                )
            Result.success(created)
        } else {
            val current = snap.toObject(AccessUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: AccessUser(
                    id = user.uid,
                    uid = user.uid,
                    email = user.email ?: "",
                    fullName = user.displayName ?: "User",
                    tenantId = "gym_${user.uid}",
                )
            val isAdmin = isBootstrappedSuperAdmin(user)
            val needsAdminUpgrade = isAdmin && (
                current.role != "super_admin" ||
                    current.status != "approved" ||
                    current.tenantId.isBlank()
                )
            val newName = user.displayName?.takeIf { it.isNotBlank() }?.take(120)
            val newPhoto = user.photoUrl?.toString()?.take(500)
            if (needsAdminUpgrade) {
                val upgradeTenant = current.tenantId.ifBlank { "gym_${user.uid}" }
                val upgradeUpdates = mapOf(
                    "role" to "super_admin",
                    "status" to "approved",
                    "tenantId" to upgradeTenant,
                    "assignedGymName" to (current.assignedGymName?.takeIf { it.isNotBlank() } ?: "Platform Admin Gym"),
                    "fullName" to (newName ?: current.fullName),
                    "photoUrl" to (newPhoto ?: current.photoUrl),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(upgradeUpdates).await()
                val upgraded = docRef.get().await()
                    .toObject(AccessUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: current.copy(
                        role = "super_admin",
                        status = "approved",
                        tenantId = upgradeTenant,
                        assignedGymName = current.assignedGymName?.takeIf { it.isNotBlank() } ?: "Platform Admin Gym",
                    )
                Result.success(upgraded)
            } else {
                if ((newName != null && newName != current.fullName) || (newPhoto != null && newPhoto != current.photoUrl)) {
                    val updates = mapOf(
                        "fullName" to (newName ?: current.fullName),
                        "photoUrl" to newPhoto,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    runCatching { docRef.update(updates).await() }
                }
                Result.success(current)
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "access_users/${user.uid}")
        Result.failure(e)
    }

    suspend fun updateRequestedGymName(uid: String, gymName: String): Result<Unit> = try {
        val clean = gymName.trim().take(100)
        require(clean.length >= 2) { "Enter your gym name (at least 2 characters)." }
        db.collection("access_users").document(uid).update(
            mapOf(
                "requestedGymName" to clean,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "access_users/$uid")
        Result.failure(e)
    }

    fun observeAccessUser(uid: String): Flow<AccessUser?> =
        db.collection("access_users").document(uid)
            .snapshots()
            .map { it.toObject(AccessUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, "access_users/$uid")
                }
                throw error
            }

    fun observeAllAccessUsers(): Flow<List<AccessUser>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("access_users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AccessUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<AccessUser> { statusOrder(it.status) }.thenBy { it.displayGymName.lowercase() }.thenBy { it.fullName.lowercase() })
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "access_users")
                    }
                    throw error
                },
        )
    }

    private fun statusOrder(status: String): Int = when (status) {
        "pending" -> 0
        "approved" -> 1
        else -> 2
    }

    fun observeSettings(tenantId: String): Flow<GymSettingsDoc> = flow {
        val uid = requireUserId()
        emitAll(
            gymDoc(tenantId).collection("settings").document("main")
                .snapshots()
                .map { snap ->
                    snap.toObject(GymSettingsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: GymSettingsDoc()
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, "gyms/$tenantId/settings/main")
                    }
                    throw error
                },
        )
    }

    fun observePlans(tenantId: String): Flow<List<PlanDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            gymDoc(tenantId).collection("plans")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlanDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<PlanDoc> { it.active }.thenBy { it.durationDays })
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "gyms/$tenantId/plans")
                    }
                    throw error
                },
        )
    }

    fun observeMembers(tenantId: String): Flow<List<MemberDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            gymDoc(tenantId).collection("members")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MemberDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName.lowercase() }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "gyms/$tenantId/members")
                    }
                    throw error
                },
        )
    }

    fun observePayments(tenantId: String): Flow<List<PaymentDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            gymDoc(tenantId).collection("payments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<PaymentDoc> { it.paidOn }.thenByDescending { it.receiptNo })
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "gyms/$tenantId/payments")
                    }
                    throw error
                },
        )
    }

    fun observeAttendanceToday(tenantId: String, todayIst: String): Flow<List<AttendanceDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            gymDoc(tenantId).collection("attendance")
                .whereEqualTo("checkInDate", todayIst)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.checkInTimeMs }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "gyms/$tenantId/attendance")
                    }
                    throw error
                },
        )
    }

    fun observeTemplates(tenantId: String): Flow<List<TemplateDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            gymDoc(tenantId).collection("templates")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TemplateDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.eventKey }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "gyms/$tenantId/templates")
                    }
                    throw error
                },
        )
    }

    fun observeMessageLogs(tenantId: String): Flow<List<MessageLogDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            gymDoc(tenantId).collection("message_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MessageLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAtMs }
                        .take(100)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "gyms/$tenantId/message_logs")
                    }
                    throw error
                },
        )
    }

    /**
     * Initializes a newly approved gym's private isolated workspace with its own gym name,
     * editable WhatsApp templates, and 3 starter membership plans. Zero cross-gym data sharing!
     */
    suspend fun seedDefaultsForTenant(tenantId: String, initialGymName: String): Result<Unit> = try {
        requireUserId()
        val gRef = gymDoc(tenantId)
        val settingsRef = gRef.collection("settings").document("main")
        val cleanName = initialGymName.trim().take(100).ifBlank { "My Gym" }
        if (!settingsRef.get().await().exists()) {
            settingsRef.set(
                mapOf(
                    "gymName" to cleanName,
                    "city" to "India",
                    "address" to "",
                    "phone" to "",
                    "reminderHourIst" to 9L,
                    "reminderDaysBefore" to "7, 1",
                    "reminderDaysAfter" to 3L,
                    "remindOnExpiryDay" to true,
                    "autoWelcomeEnabled" to true,
                    "autoReceiptEnabled" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }

        val templatesCol = gRef.collection("templates")
        if (templatesCol.get().await().isEmpty) {
            val defaults = listOf(
                Triple("expiry_7d", "Expiring in 7 days", "Hi {{name}}, your {{plan}} membership at {{gym}} expires on {{expiry}}. Renew early to keep your streak going!"),
                Triple("expiry_1d", "Expires tomorrow", "Reminder: Hi {{name}}, your {{plan}} plan at {{gym}} ends tomorrow ({{expiry}}). Reply or visit the desk to renew."),
                Triple("expiry_0d", "Expires today", "Hi {{name}}, your {{gym}} membership ends today ({{expiry}}). See you at the front desk to renew your {{plan}}!"),
                Triple("expiry_plus_3d", "Expired, come back", "We miss you at {{gym}}, {{name}}! Your {{plan}} plan expired on {{expiry}}. Come back this week and get right back on track."),
                Triple("welcome", "Welcome", "Welcome to {{gym}}, {{name}}! Your {{plan}} plan is active until {{expiry}}. Train hard and let us know anytime you need help."),
                Triple("receipt", "Payment receipt", "Thanks {{name}}! We received {{amount}} at {{gym}} (Receipt {{receipt}}). Your {{plan}} membership is valid till {{expiry}}."),
            )
            defaults.forEach { (key, title, body) ->
                templatesCol.document(key).set(
                    mapOf(
                        "eventKey" to key,
                        "title" to title,
                        "templateName" to "gym_$key",
                        "languageCode" to "en",
                        "body" to body,
                        "enabled" to true,
                        "metaApproved" to (key in setOf("expiry_7d", "expiry_1d", "welcome", "receipt")),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
        }

        val plansCol = gRef.collection("plans")
        if (plansCol.get().await().isEmpty) {
            plansCol.document("plan_monthly").set(
                mapOf(
                    "name" to "Monthly Plan",
                    "durationDays" to 30L,
                    "feeInr" to 1500L,
                    "description" to "Full gym & cardio access",
                    "active" to true,
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            plansCol.document("plan_quarterly").set(
                mapOf(
                    "name" to "Quarterly Plan",
                    "durationDays" to 90L,
                    "feeInr" to 4000L,
                    "description" to "3 months membership package",
                    "active" to true,
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            plansCol.document("plan_annual").set(
                mapOf(
                    "name" to "Annual Plan",
                    "durationDays" to 365L,
                    "feeInr" to 12000L,
                    "description" to "Best value 12 months access",
                    "active" to true,
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "gyms/$tenantId/seed")
        Result.failure(e)
    }

    suspend fun updateUserLicense(
        targetUid: String,
        role: String,
        status: String,
        tenantId: String,
        assignedGymName: String?,
    ): Result<Unit> = try {
        requireUserId()
        require(role in setOf("super_admin", "gym_owner", "staff")) { "Invalid role" }
        require(status in setOf("approved", "pending", "blocked")) { "Invalid status" }
        require(tenantId.matches(Regex("^[a-zA-Z0-9_\\-]{3,128}$"))) { "Invalid gym workspace ID" }
        val updates = mutableMapOf<String, Any>(
            "role" to role,
            "status" to status,
            "tenantId" to tenantId,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!assignedGymName.isNullOrBlank()) {
            updates["assignedGymName"] = assignedGymName.trim().take(100)
        }
        db.collection("access_users").document(targetUid).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "access_users/$targetUid")
        Result.failure(e)
    }

    suspend fun deleteAccessUser(targetUid: String): Result<Unit> = try {
        requireUserId()
        db.collection("access_users").document(targetUid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "access_users/$targetUid")
        Result.failure(e)
    }

    suspend fun saveSettings(
        tenantId: String,
        currentUserUid: String,
        settings: GymSettingsDoc,
    ): Result<Unit> = try {
        requireUserId()
        val cleanGymName = settings.gymName.trim().take(100).ifBlank { "My Gym" }
        val payload = mapOf(
            "gymName" to cleanGymName,
            "city" to settings.city.trim().take(80).ifBlank { "India" },
            "address" to settings.address.trim().take(240),
            "phone" to settings.phone.trim().take(30),
            "logoUri" to settings.logoUri?.take(500),
            "reminderHourIst" to settings.reminderHourIst.coerceIn(0L, 23L),
            "reminderDaysBefore" to settings.reminderDaysBefore.trim().take(40).ifBlank { "7, 1" },
            "reminderDaysAfter" to settings.reminderDaysAfter.coerceIn(0L, 60L),
            "remindOnExpiryDay" to settings.remindOnExpiryDay,
            "autoWelcomeEnabled" to settings.autoWelcomeEnabled,
            "autoReceiptEnabled" to settings.autoReceiptEnabled,
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        gymDoc(tenantId).collection("settings").document("main").set(payload).await()
        // Sync display label on own access_users doc so Super Admin sees the gym's updated name
        runCatching {
            db.collection("access_users").document(currentUserUid).update(
                mapOf(
                    "assignedGymName" to cleanGymName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "gyms/$tenantId/settings/main")
        Result.failure(e)
    }

    suspend fun savePlan(
        tenantId: String,
        existing: PlanDoc?,
        name: String,
        durationDays: Int,
        feeInr: Int,
        description: String,
        active: Boolean,
    ): Result<Unit> = try {
        requireUserId()
        val cleanName = name.trim()
        require(cleanName.length in 2..80) { "Plan name must be 2–80 characters." }
        require(durationDays in 1..1825) { "Duration must be 1–1825 days." }
        require(feeInr in 0..5_000_000) { "Invalid fee amount." }
        val plansCol = gymDoc(tenantId).collection("plans")
        if (existing == null || existing.id.isBlank()) {
            plansCol.document().set(
                mapOf(
                    "name" to cleanName,
                    "durationDays" to durationDays.toLong(),
                    "feeInr" to feeInr.toLong(),
                    "description" to description.trim().take(400),
                    "active" to active,
                    "demo" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        } else {
            plansCol.document(existing.id).update(
                mapOf(
                    "name" to cleanName,
                    "durationDays" to durationDays.toLong(),
                    "feeInr" to feeInr.toLong(),
                    "description" to description.trim().take(400),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "gyms/$tenantId/plans")
        Result.failure(e)
    }

    suspend fun deletePlan(
        tenantId: String,
        planId: String,
        membersOnPlan: List<MemberDoc>,
    ): Result<Unit> = try {
        requireUserId()
        val gRef = gymDoc(tenantId)
        membersOnPlan.forEach { m ->
            if (m.id.isNotBlank()) {
                gRef.collection("members").document(m.id).update(
                    mapOf("planId" to FieldValue.delete(), "updatedAt" to FieldValue.serverTimestamp()),
                ).await()
            }
        }
        gRef.collection("plans").document(planId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "gyms/$tenantId/plans/$planId")
        Result.failure(e)
    }

    suspend fun saveMember(
        tenantId: String,
        existing: MemberDoc?,
        allMembers: List<MemberDoc>,
        plans: List<PlanDoc>,
        settings: GymSettingsDoc,
        templates: List<TemplateDoc>,
        fullName: String,
        rawPhone: String,
        planId: String?,
        joinDate: String,
        manualExpiryDate: String,
        trainer: String,
        notes: String,
        whatsappConsent: Boolean,
        sendWelcome: Boolean,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanName = fullName.trim()
        val phone = FormatUtils.normalizePhoneDigits(rawPhone)
        require(cleanName.length in 2..120) { "Full name must be 2–120 characters." }
        require(phone.length in 10..20) { "Enter a valid WhatsApp phone number." }
        val plan = plans.firstOrNull { it.id == planId }
        val effectiveJoin = if (FormatUtils.isValidYmd(joinDate)) joinDate else FormatUtils.todayIst()
        val expiry = if (FormatUtils.isValidYmd(manualExpiryDate)) {
            manualExpiryDate
        } else {
            FormatUtils.addDaysYmd(effectiveJoin, plan?.durationDays?.toInt() ?: 30)
        }
        val membersCol = gymDoc(tenantId).collection("members")

        if (existing == null || existing.id.isBlank()) {
            val maxCode = allMembers.mapNotNull { m ->
                m.memberCode.substringAfterLast("-").toIntOrNull()
            }.maxOrNull() ?: 1000
            val code = "GM-${maxCode + 1}"
            val ref = membersCol.document()
            val payload = mapOf(
                "memberCode" to code,
                "fullName" to cleanName,
                "whatsappNumber" to phone,
                "planId" to plan?.id,
                "joinDate" to effectiveJoin,
                "expiryDate" to expiry,
                "trainer" to trainer.trim().take(100),
                "notes" to notes.trim().take(600),
                "whatsappConsent" to whatsappConsent,
                "demo" to false,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()

            if (sendWelcome && settings.autoWelcomeEnabled) {
                val tmpl = templates.firstOrNull { it.eventKey == "welcome" }
                val body = FormatUtils.renderTemplate(
                    templateBody = tmpl?.body ?: "Welcome to {{gym}}, {{name}}! Your {{plan}} plan is active until {{expiry}}.",
                    memberName = cleanName,
                    gymName = settings.gymName,
                    planName = plan?.name ?: "Gym",
                    expiryDate = expiry,
                )
                logMessage(
                    tenantId = tenantId,
                    memberId = ref.id,
                    memberName = cleanName,
                    phone = phone,
                    eventKey = "welcome",
                    messageBody = body,
                    status = if (whatsappConsent) "logged" else "skipped_no_consent",
                )
            }
        } else {
            val updates = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "whatsappNumber" to phone,
                "joinDate" to effectiveJoin,
                "expiryDate" to expiry,
                "trainer" to trainer.trim().take(100),
                "notes" to notes.trim().take(600),
                "whatsappConsent" to whatsappConsent,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            updates["planId"] = plan?.id ?: FieldValue.delete()
            membersCol.document(existing.id).update(updates).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "gyms/$tenantId/members")
        Result.failure(e)
    }

    suspend fun deleteMember(tenantId: String, memberId: String): Result<Unit> = try {
        requireUserId()
        gymDoc(tenantId).collection("members").document(memberId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "gyms/$tenantId/members/$memberId")
        Result.failure(e)
    }

    suspend fun checkInMember(
        tenantId: String,
        member: MemberDoc,
        planName: String?,
        checkedInByName: String,
        todayAttendance: List<AttendanceDoc>,
        method: String,
    ): Result<CheckInOutcome> = try {
        val uid = requireUserId()
        val today = FormatUtils.todayIst()
        val isExpired = FormatUtils.getMemberStatus(member.expiryDate, today).kind == MemberStatusKind.EXPIRED
        if (todayAttendance.any { it.memberId == member.id && it.checkInDate == today }) {
            Result.success(CheckInOutcome(alreadyCheckedIn = true, isExpired = isExpired, memberName = member.fullName))
        } else {
            val payload = mapOf(
                "memberId" to member.id,
                "fullName" to member.fullName,
                "planName" to planName,
                "checkInDate" to today,
                "checkInTimeMs" to System.currentTimeMillis(),
                "checkedInBy" to checkedInByName.take(120).ifBlank { "Desk" },
                "checkedInByUid" to uid,
                "method" to if (method == "phone") "phone" else "name",
                "demo" to false,
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            gymDoc(tenantId).collection("attendance").document().set(payload).await()
            Result.success(CheckInOutcome(alreadyCheckedIn = false, isExpired = isExpired, memberName = member.fullName))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "gyms/$tenantId/attendance")
        Result.failure(e)
    }

    suspend fun undoCheckIn(tenantId: String, attendanceId: String): Result<Unit> = try {
        requireUserId()
        gymDoc(tenantId).collection("attendance").document(attendanceId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "gyms/$tenantId/attendance/$attendanceId")
        Result.failure(e)
    }

    suspend fun recordPayment(
        tenantId: String,
        member: MemberDoc,
        plan: PlanDoc?,
        allPayments: List<PaymentDoc>,
        settings: GymSettingsDoc,
        templates: List<TemplateDoc>,
        amountInr: Int,
        method: String,
        referenceNo: String,
        paidOn: String,
        sendReceipt: Boolean,
        recordedByName: String,
    ): Result<PaymentDoc> = try {
        val uid = requireUserId()
        require(amountInr in 1..5_000_000) { "Amount must be between ₹1 and ₹50,00,000." }
        val effectivePaidOn = if (FormatUtils.isValidYmd(paidOn)) paidOn else FormatUtils.todayIst()
        val duration = plan?.durationDays?.toInt() ?: 30
        val baseDate = if (member.expiryDate >= effectivePaidOn) member.expiryDate else effectivePaidOn
        val newExpiry = FormatUtils.addDaysYmd(baseDate, duration)

        val maxSeq = allPayments.mapNotNull { it.receiptNo.substringAfterLast("-").toIntOrNull() }.maxOrNull() ?: 0
        val receiptNo = "GM-${FormatUtils.currentYearIst()}-${(maxSeq + 1).toString().padStart(4, '0')}"

        val gRef = gymDoc(tenantId)
        val docRef = gRef.collection("payments").document()
        val safeRecorder = recordedByName.trim().take(120).ifBlank { "Owner" }
        val payload = mapOf(
            "receiptNo" to receiptNo,
            "memberId" to member.id,
            "memberName" to member.fullName,
            "memberCode" to member.memberCode,
            "memberPhone" to member.whatsappNumber,
            "planId" to plan?.id,
            "planName" to plan?.name,
            "amountInr" to amountInr.toLong(),
            "method" to method,
            "referenceNo" to referenceNo.trim().take(80),
            "paidOn" to effectivePaidOn,
            "newExpiry" to newExpiry,
            "recordedByName" to safeRecorder,
            "recordedByUid" to uid,
            "demo" to false,
            "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        docRef.set(payload).await()

        val memberUpdates = mutableMapOf<String, Any>(
            "expiryDate" to newExpiry,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (plan != null) memberUpdates["planId"] = plan.id
        gRef.collection("members").document(member.id).update(memberUpdates).await()

        if (sendReceipt && settings.autoReceiptEnabled) {
            val tmpl = templates.firstOrNull { it.eventKey == "receipt" }
            val body = FormatUtils.renderTemplate(
                templateBody = tmpl?.body ?: "Thanks {{name}}! We received {{amount}} at {{gym}} (Receipt {{receipt}}). Valid till {{expiry}}.",
                memberName = member.fullName,
                gymName = settings.gymName,
                planName = plan?.name ?: "Membership",
                expiryDate = newExpiry,
                amountInr = amountInr,
                receiptNo = receiptNo,
            )
            logMessage(
                tenantId = tenantId,
                memberId = member.id,
                memberName = member.fullName,
                phone = member.whatsappNumber,
                eventKey = "receipt",
                messageBody = body,
                status = if (member.whatsappConsent) "logged" else "skipped_no_consent",
            )
        }

        Result.success(
            PaymentDoc(
                id = docRef.id,
                receiptNo = receiptNo,
                memberId = member.id,
                memberName = member.fullName,
                memberCode = member.memberCode,
                memberPhone = member.whatsappNumber,
                planId = plan?.id,
                planName = plan?.name,
                amountInr = amountInr.toLong(),
                method = method,
                referenceNo = referenceNo.trim(),
                paidOn = effectivePaidOn,
                newExpiry = newExpiry,
                recordedByName = safeRecorder,
                recordedByUid = uid,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "gyms/$tenantId/payments")
        Result.failure(e)
    }

    suspend fun updateTemplate(tenantId: String, template: TemplateDoc): Result<Unit> = try {
        requireUserId()
        val key = template.id.ifBlank { template.eventKey }
        gymDoc(tenantId).collection("templates").document(key).set(
            mapOf(
                "eventKey" to template.eventKey,
                "title" to template.title.trim().take(80),
                "templateName" to template.templateName.trim().take(80),
                "languageCode" to template.languageCode.trim().ifBlank { "en" }.take(16),
                "body" to template.body.trim().take(1024),
                "enabled" to template.enabled,
                "metaApproved" to template.metaApproved,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "gyms/$tenantId/templates")
        Result.failure(e)
    }

    suspend fun logMessage(
        tenantId: String,
        memberId: String?,
        memberName: String,
        phone: String,
        eventKey: String,
        messageBody: String,
        status: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val payload = mapOf(
            "memberId" to memberId,
            "memberName" to memberName.take(120),
            "phone" to FormatUtils.normalizePhoneDigits(phone).take(20),
            "eventKey" to eventKey.take(40),
            "messageBody" to messageBody.take(1500),
            "status" to status,
            "createdAtMs" to System.currentTimeMillis(),
            "demo" to false,
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        gymDoc(tenantId).collection("message_logs").document().set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "gyms/$tenantId/message_logs")
        Result.failure(e)
    }

    suspend fun runDailyReminderJob(
        tenantId: String,
        members: List<MemberDoc>,
        plans: List<PlanDoc>,
        settings: GymSettingsDoc,
        templates: List<TemplateDoc>,
    ): Result<ReminderSummary> = try {
        requireUserId()
        val today = FormatUtils.todayIst()
        val planMap = plans.associateBy { it.id }
        val beforeDays = settings.reminderDaysBefore.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        var matched = 0
        var logged = 0
        var skipped = 0

        members.forEach { member ->
            val daysLeft = FormatUtils.daysBetween(today, member.expiryDate)
            val eventKey = when {
                daysLeft == 0 && settings.remindOnExpiryDay -> "expiry_0d"
                daysLeft in beforeDays && daysLeft >= 7 -> "expiry_7d"
                daysLeft in beforeDays && daysLeft in 1..6 -> "expiry_1d"
                settings.reminderDaysAfter > 0 && daysLeft == -settings.reminderDaysAfter.toInt() -> "expiry_plus_3d"
                else -> null
            } ?: return@forEach

            matched++
            val status = if (member.whatsappConsent) "logged" else "skipped_no_consent"
            if (member.whatsappConsent) logged++ else skipped++
            val tmpl = templates.firstOrNull { it.eventKey == eventKey }
            val body = FormatUtils.renderTemplate(
                templateBody = tmpl?.body ?: "Hi {{name}}, your {{plan}} plan at {{gym}} expires on {{expiry}}.",
                memberName = member.fullName,
                gymName = settings.gymName,
                planName = member.planId?.let { planMap[it]?.name } ?: "Membership",
                expiryDate = member.expiryDate,
            )
            logMessage(tenantId, member.id, member.fullName, member.whatsappNumber, eventKey, body, status)
        }
        Result.success(ReminderSummary(matched, logged, skipped))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "gyms/$tenantId/reminders")
        Result.failure(e)
    }

    suspend fun clearDemoData(tenantId: String): Result<Unit> = try {
        requireUserId()
        val gRef = gymDoc(tenantId)
        val cols = listOf("attendance", "payments", "message_logs", "members", "plans")
        cols.forEach { col ->
            val snap = gRef.collection(col).whereEqualTo("demo", true).get().await()
            snap.documents.forEach { doc ->
                doc.reference.delete().await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "gyms/$tenantId/clearDemoData")
        Result.failure(e)
    }
}
