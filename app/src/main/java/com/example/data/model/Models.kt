package com.example.data.model

import androidx.annotation.Keep
import com.example.core.AppConstants
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val photoURL: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val role: String = AppConstants.ROLE_MEMBER,
    val permissions: List<String> = emptyList(),
    val status: String = AppConstants.STATUS_ACTIVE,
    val position: String = "",
    val bloodGroup: String = "",
    val dateOfBirth: String = "",
    val address: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isSuperAdmin: Boolean
        get() = uid == AppConstants.SUPER_ADMIN_UID && role == AppConstants.ROLE_SUPER_ADMIN

    val isAdminOrAbove: Boolean
        get() = isSuperAdmin || (role == AppConstants.ROLE_ADMIN && status == AppConstants.STATUS_ACTIVE)

    val officialPosition: String
        get() = position.trim().takeIf {
            it.isNotBlank() && (isAdminOrAbove || it != "সাধারণ সদস্য")
        }.orEmpty()

    fun canAccessOfficialIdCard(myJoinApps: List<JoinApplication> = emptyList()): Boolean =
        isAdminOrAbove || officialPosition.isNotBlank() || myJoinApps.any { it.status == "approved" }

    fun isOrganizationUser(
        myJoinApps: List<JoinApplication> = emptyList(),
        hasMemberRecord: Boolean = false,
        hasVolunteerRecord: Boolean = false
    ): Boolean = canAccessOfficialIdCard(myJoinApps) || hasMemberRecord || hasVolunteerRecord

    fun hasPermission(perm: String): Boolean =
        isSuperAdmin || (isAdminOrAbove && permissions.contains(perm))
}

@Keep
@IgnoreExtraProperties
data class MemberDirectoryEntry(
    @DocumentId val id: String = "",
    val uid: String = "",
    val name: String = "",
    val photoURL: String = "",
    val position: String = "",
    val role: String = AppConstants.ROLE_MEMBER,
    val status: String = AppConstants.STATUS_ACTIVE,
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrgMember(
    @DocumentId val id: String = "",
    val name: String = "",
    val photoURL: String = "",
    val phone: String = "",
    val email: String = "",
    val bloodGroup: String = "",
    val position: String = "",
    val joiningDate: String = "",
    val dateOfBirth: String = "",
    val address: String = "",
    val status: String = AppConstants.STATUS_ACTIVE,
    val linkedUid: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Volunteer(
    @DocumentId val id: String = "",
    val name: String = "",
    val photoURL: String = "",
    val phone: String = "",
    val skills: String = "",
    val availability: String = "",
    val bloodGroup: String = "",
    val joiningDate: String = "",
    val dateOfBirth: String = "",
    val address: String = "",
    val status: String = AppConstants.STATUS_ACTIVE,
    val linkedUid: String = "",
    val eventsParticipated: Long = 0L,
    val totalHours: Long = 0L,
    val badgeLevel: String = "সক্রিয় স্বেচ্ছাসেবক",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceCategory(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleEn: String = "",
    val description: String = "",
    val iconKey: String = "other",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceRequest(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val serviceCategoryId: String = "",
    val serviceTitle: String = "",
    val details: String = "",
    val location: String = "",
    val contactPhone: String = "",
    val status: String = "pending",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloodDonor(
    @DocumentId val id: String = "",
    val donorName: String = "",
    val photoURL: String = "",
    val bloodGroup: String = "",
    val phone: String = "",
    val donationCount: Long = 0L,
    val lastDonation: String = "",
    val availability: String = "available",
    val userId: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloodRequest(
    @DocumentId val id: String = "",
    val patientName: String = "",
    val bloodGroup: String = "",
    val hospital: String = "",
    val location: String = "",
    val requiredDate: String = "",
    val units: Long = 1L,
    val contact: String = "",
    val urgency: String = "urgent",
    val status: String = "open",
    val requesterUid: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HumanitarianActivity(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val imageUrl: String = "",
    val galleryUrls: List<String> = emptyList(),
    val date: String = "",
    val location: String = "",
    val participants: Long = 0L,
    val beneficiaries: Long = 0L,
    val budget: Double = 0.0,
    val status: String = "ongoing",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemberContribution(
    @DocumentId val id: String = "",
    val memberUid: String = "",
    val memberName: String = "",
    val expectedAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val month: String = "",
    val paymentDate: String = "",
    val paymentMethod: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DonationRecord(
    @DocumentId val id: String = "",
    val donorName: String = "",
    val amount: Double = 0.0,
    val purpose: String = "",
    val donationDate: String = "",
    val paymentMethod: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    val expenseDate: String = "",
    val paidTo: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoticeItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "notice",
    val eventDate: String = "",
    val location: String = "",
    val imageUrl: String = "",
    val pinned: Boolean = false,
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantPhotos: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val imageUrl: String = "",
    val seen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val senderUid: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "notice",
    val referenceId: String = "",
    val read: Boolean = false,
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrganizationConfig(
    @DocumentId val id: String = "",
    val name: String = AppConstants.ORGANIZATION_NAME,
    val tagline: String = AppConstants.TAGLINE,
    val positions: List<String> = AppConstants.DEFAULT_POSITIONS,
    val imageUploadMode: String = "none", // "none" | "cloudinary_unsigned" | "custom_webhook"
    val cloudinaryCloudName: String = "",
    val cloudinaryUploadPreset: String = "",
    val customUploadUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class FinancialSummary(
    val totalContributions: Double = 0.0,
    val totalDonations: Double = 0.0,
    val totalExpenses: Double = 0.0
) {
    val currentBalance: Double
        get() = totalContributions + totalDonations - totalExpenses
}

@Keep
@IgnoreExtraProperties
data class EmergencyHelpline(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "org_lead",
    val phone: String = "",
    val area: String = "",
    val availableHours: String = "২৪ ঘণ্টা",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VolunteerLog(
    @DocumentId val id: String = "",
    val volunteerId: String = "",
    val volunteerName: String = "",
    val activityTitle: String = "",
    val date: String = "",
    val hours: Long = 0L,
    val remarks: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JoinApplication(
    @DocumentId val id: String = "",
    val applicantUid: String = "",
    val applicantName: String = "",
    val phone: String = "",
    val email: String = "",
    val bloodGroup: String = "",
    val dateOfBirth: String = "",
    val address: String = "",
    val applyType: String = "volunteer",
    val skills: String = "",
    val availability: String = "",
    val reason: String = "",
    val status: String = "pending",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Beneficiary(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val nidOrId: String = "",
    val area: String = "",
    val familyMembers: Long = 1L,
    val aidType: String = "",
    val lastAidDate: String = "",
    val aidCount: Long = 1L,
    val notes: String = "",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HelpPost(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val title: String = "",
    val problemDescription: String = "",
    val contactPhone: String = "",
    val location: String = "",
    val category: String = "general",
    val urgency: String = "urgent",
    val imageUrl: String = "",
    val status: String = "open",
    val organizationId: String = AppConstants.ORGANIZATION_ID,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun filterNonNullMap(vararg pairs: Pair<String, Any?>): Map<String, Any> {
    val result = LinkedHashMap<String, Any>()
    for ((k, v) in pairs) {
        if (v != null) result[k] = v
    }
    return result
}

fun serverTs() = FieldValue.serverTimestamp()
