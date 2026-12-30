package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AccessUser(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val fullName: String = "",
    val photoUrl: String? = null,
    val requestedGymName: String? = null,
    val assignedGymName: String? = null,
    val role: String = "gym_owner", // "super_admin", "gym_owner", or "staff"
    val status: String = "pending", // "approved", "pending", "blocked"
    val tenantId: String = "", // e.g. "gym_<uid>"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isSuperAdmin: Boolean get() = role == "super_admin" && status == "approved"
    val isOwner: Boolean get() = (role == "gym_owner" || role == "super_admin" || role == "owner") && status == "approved"
    val isApproved: Boolean get() = status == "approved"
    val isBlocked: Boolean get() = status == "blocked"
    val effectiveTenantId: String get() = tenantId.ifBlank { "gym_${uid.ifBlank { id }}" }
    val displayGymName: String
        get() = assignedGymName?.takeIf { it.isNotBlank() }
            ?: requestedGymName?.takeIf { it.isNotBlank() }
            ?: "New Gym"
}

@Keep
@IgnoreExtraProperties
data class GymSettingsDoc(
    @DocumentId val id: String = "",
    val gymName: String = "My Gym",
    val city: String = "",
    val address: String = "",
    val phone: String = "",
    val logoUri: String? = null,
    val reminderHourIst: Long = 9L,
    val reminderDaysBefore: String = "7, 1",
    val reminderDaysAfter: Long = 3L,
    val remindOnExpiryDay: Boolean = true,
    val autoWelcomeEnabled: Boolean = true,
    val autoReceiptEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlanDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val durationDays: Long = 30L,
    val feeInr: Long = 0L,
    val description: String = "",
    val active: Boolean = true,
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MemberDoc(
    @DocumentId val id: String = "",
    val memberCode: String = "",
    val fullName: String = "",
    val whatsappNumber: String = "",
    val planId: String? = null,
    val joinDate: String = "",
    val expiryDate: String = "",
    val trainer: String = "",
    val notes: String = "",
    val whatsappConsent: Boolean = true,
    val demo: Boolean = false,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentDoc(
    @DocumentId val id: String = "",
    val receiptNo: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val memberCode: String = "",
    val memberPhone: String = "",
    val planId: String? = null,
    val planName: String? = null,
    val amountInr: Long = 0L,
    val method: String = "UPI",
    val referenceNo: String = "",
    val paidOn: String = "",
    val newExpiry: String = "",
    val recordedByName: String = "",
    val recordedByUid: String = "",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceDoc(
    @DocumentId val id: String = "",
    val memberId: String = "",
    val fullName: String = "",
    val planName: String? = null,
    val checkInDate: String = "",
    val checkInTimeMs: Long = 0L,
    val checkedInBy: String = "",
    val checkedInByUid: String = "",
    val method: String = "name",
    val demo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TemplateDoc(
    @DocumentId val id: String = "",
    val eventKey: String = "",
    val title: String = "",
    val templateName: String = "",
    val languageCode: String = "en",
    val body: String = "",
    val enabled: Boolean = true,
    val metaApproved: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MessageLogDoc(
    @DocumentId val id: String = "",
    val memberId: String? = null,
    val memberName: String = "",
    val phone: String = "",
    val eventKey: String = "",
    val messageBody: String = "",
    val status: String = "logged",
    val errorMessage: String? = null,
    val createdAtMs: Long = 0L,
    val demo: Boolean = false,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)
