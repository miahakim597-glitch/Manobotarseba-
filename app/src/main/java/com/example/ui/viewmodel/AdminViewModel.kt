package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.toBengaliErrorMessage
import com.example.data.model.Beneficiary
import com.example.data.model.DonationRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.FinancialSummary
import com.example.data.model.JoinApplication
import com.example.data.model.MemberContribution
import com.example.data.model.OrgMember
import com.example.data.model.OrganizationConfig
import com.example.data.model.ServiceRequest
import com.example.data.model.UserProfile
import com.example.data.model.Volunteer
import com.example.data.model.VolunteerLog
import com.example.data.repository.AdminAndFinanceRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.OrganizationRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val currentUserId: String,
    private val authRepo: AuthRepository = AuthRepository(),
    private val orgRepo: OrganizationRepository = OrganizationRepository(),
    private val adminRepo: AdminAndFinanceRepository = AdminAndFinanceRepository()
) : ViewModel() {

    private val profileFlow: Flow<UserProfile?> = authRepo.observeUserProfile(currentUserId)
        .catch { error ->
            val fsError = generateSequence<Throwable>(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(null)
        }

    private fun <T> Flow<T>.toSafeListState(defaultVal: T): StateFlow<T> =
        catch { error ->
            val fsError = generateSequence<Throwable>(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(defaultVal)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), defaultVal)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> permissionStream(
        permCheck: (UserProfile) -> Boolean,
        stream: () -> Flow<List<T>>
    ): StateFlow<List<T>> = profileFlow.flatMapLatest { profile ->
        if (profile != null && permCheck(profile)) stream() else flowOf(emptyList())
    }.toSafeListState(emptyList())

    val allUsers: StateFlow<List<UserProfile>> =
        permissionStream({ it.isAdminOrAbove }, { adminRepo.observeAllUsers() })

    val members: StateFlow<List<OrgMember>> =
        permissionStream({ it.hasPermission("manage_members") }, { adminRepo.observeMembers() })

    val volunteers: StateFlow<List<Volunteer>> =
        permissionStream({ it.hasPermission("manage_members") }, { adminRepo.observeVolunteers() })

    val allServiceRequests: StateFlow<List<ServiceRequest>> =
        permissionStream({ it.hasPermission("manage_services") }, { orgRepo.observeAllServiceRequests() })

    val allContributions: StateFlow<List<MemberContribution>> =
        permissionStream({ it.hasPermission("manage_finance") }, { adminRepo.observeAllContributions() })

    val donations: StateFlow<List<DonationRecord>> =
        permissionStream({ it.hasPermission("manage_finance") }, { adminRepo.observeDonations() })

    val expenses: StateFlow<List<ExpenseRecord>> =
        permissionStream({ it.hasPermission("manage_finance") }, { adminRepo.observeExpenses() })

    val volunteerLogs: StateFlow<List<VolunteerLog>> =
        permissionStream({ it.hasPermission("manage_members") || it.hasPermission("manage_activities") }, { adminRepo.observeVolunteerLogs() })

    val joinApplications: StateFlow<List<JoinApplication>> =
        permissionStream({ it.hasPermission("manage_members") }, { adminRepo.observeAllJoinApplications() })

    val beneficiaries: StateFlow<List<Beneficiary>> =
        permissionStream(
            { it.hasPermission("manage_services") || it.hasPermission("manage_activities") || it.hasPermission("manage_members") },
            { adminRepo.observeBeneficiaries() }
        )

    val allNotifications: StateFlow<List<com.example.data.model.AppNotification>> =
        permissionStream(
            { it.isAdminOrAbove },
            { orgRepo.observeAllNotificationsForAdmin() }
        )

    // Auto-delete removed so Admin & User notification history remains preserved.
    // Alerts automatically leave the active 24h tray/badge window; Admin can still manually purge/clear below.
    fun refreshNotificationsAutoPurge() = Unit

    fun autoPurgeIfExpired(list: List<com.example.data.model.AppNotification>) = Unit

    val financialSummary: StateFlow<FinancialSummary> = combine(
        allContributions,
        donations,
        expenses
    ) { contribs, dons, exps ->
        FinancialSummary(
            totalContributions = contribs.sumOf { it.paidAmount },
            totalDonations = dons.sumOf { it.amount },
            totalExpenses = exps.sumOf { it.amount }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FinancialSummary())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun launchAdminAction(successMsg: String, onDone: () -> Unit = {}, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = block()
            res.onSuccess {
                _feedback.value = successMsg
                onDone()
            }.onFailure { err ->
                _feedback.value = err.toBengaliErrorMessage()
            }
        }
    }

    fun sendNotification(
        title: String,
        body: String,
        type: String,
        targetUid: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("বিজ্ঞপ্তি পাঠানো হয়েছে।", onDone) {
        orgRepo.sendBroadcastNotificationAdmin(title, body, type, targetUid)
    }

    fun deleteNotification(notificationId: String) =
        launchAdminAction("বিজ্ঞপ্তি মুছে ফেলা হয়েছে।") {
            orgRepo.deleteNotification(notificationId)
        }

    fun purgeExpiredNotifications() {
        viewModelScope.launch {
            val res = orgRepo.purgeExpiredNotificationsBeforeMidnightAdmin()
            res.onSuccess { removed ->
                _feedback.value = if (removed > 0) "${removed}টি মেয়াদোত্তীর্ণ বিজ্ঞপ্তি মুছে ফেলা হয়েছে।" else "কোনো পুরোনো বিজ্ঞপ্তি পাওয়া যায়নি।"
            }.onFailure { err ->
                _feedback.value = err.toBengaliErrorMessage()
            }
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            val res = orgRepo.deleteAllNotificationsAdmin()
            res.onSuccess { removed ->
                _feedback.value = if (removed > 0) "সকল (${removed}টি) বিজ্ঞপ্তি মুছে ফেলা হয়েছে।" else "কোনো বিজ্ঞপ্তি পাওয়া যায়নি।"
            }.onFailure { err ->
                _feedback.value = err.toBengaliErrorMessage()
            }
        }
    }

    fun updateUserRoleAndPermissions(
        targetUid: String,
        role: String,
        permissions: List<String>,
        status: String,
        position: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("ব্যবহারকারীর ভূমিকা ও অনুমতি হালনাগাদ হয়েছে।", onDone) {
        adminRepo.updateUserRoleAndPermissions(targetUid, role, permissions, status, position)
    }

    fun createOrganizationUser(
        name: String,
        email: String,
        password: String,
        phone: String,
        bloodGroup: String,
        address: String,
        dateOfBirth: String,
        orgType: String,
        position: String,
        joiningDate: String,
        skills: String,
        availability: String,
        status: String,
        permissions: List<String>,
        photoURL: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val res = adminRepo.createOrganizationUserDirect(
                name = name,
                email = email,
                password = password,
                phone = phone,
                bloodGroup = bloodGroup,
                address = address,
                dateOfBirth = dateOfBirth,
                orgType = orgType,
                position = position,
                joiningDate = joiningDate,
                skills = skills,
                availability = availability,
                status = status,
                permissions = permissions,
                photoURL = photoURL
            )
            res.onSuccess {
                val msg = "নতুন সংগঠন ইউজার '${name.trim()}' সফলভাবে তৈরি হয়েছে।"
                _feedback.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.toBengaliErrorMessage()
                _feedback.value = msg
                onResult(false, msg)
            }
        }
    }

    fun saveServiceCategory(
        serviceId: String?,
        title: String,
        titleEn: String,
        description: String,
        iconKey: String,
        active: Boolean,
        sortOrder: Long,
        onDone: () -> Unit = {}
    ) = launchAdminAction("সেবা বিভাগ সংরক্ষিত হয়েছে।", onDone) {
        adminRepo.saveServiceCategory(serviceId, title, titleEn, description, iconKey, active, sortOrder)
    }

    fun addStandardTwelveServices() = launchAdminAction("মূল ১২টি সেবার বিভাগ যুক্ত করা হয়েছে।") {
        adminRepo.addStandardTwelveServices()
    }

    fun deleteServiceCategory(serviceId: String) = launchAdminAction("সেবা বিভাগ মুছে ফেলা হয়েছে।") {
        adminRepo.deleteServiceCategory(serviceId)
    }

    fun updateServiceRequestStatus(requestId: String, newStatus: String) =
        launchAdminAction("সেবার অনুরোধ হালনাগাদ হয়েছে।") {
            orgRepo.updateServiceRequestStatus(requestId, newStatus)
        }

    fun saveMember(
        memberId: String?,
        name: String,
        photoURL: String,
        phone: String,
        email: String,
        bloodGroup: String,
        position: String,
        joiningDate: String,
        address: String,
        status: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("সদস্যের তথ্য সংরক্ষিত হয়েছে।", onDone) {
        adminRepo.saveOrgMember(memberId, name, photoURL, phone, email, bloodGroup, position, joiningDate, address, status)
    }

    fun deleteMember(memberId: String) = launchAdminAction("সদস্য মুছে ফেলা হয়েছে।") {
        adminRepo.deleteOrgMember(memberId)
    }

    fun saveVolunteer(
        volunteerId: String?,
        name: String,
        photoURL: String,
        phone: String,
        skills: String,
        availability: String,
        bloodGroup: String,
        joiningDate: String,
        address: String,
        status: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("স্বেচ্ছাসেবকের তথ্য সংরক্ষিত হয়েছে।", onDone) {
        adminRepo.saveVolunteer(volunteerId, name, photoURL, phone, skills, availability, bloodGroup, joiningDate, address, status)
    }

    fun deleteVolunteer(volunteerId: String) = launchAdminAction("স্বেচ্ছাসেবক মুছে ফেলা হয়েছে।") {
        adminRepo.deleteVolunteer(volunteerId)
    }

    fun saveActivity(
        activityId: String?,
        title: String,
        description: String,
        category: String,
        imageUrl: String,
        galleryUrls: List<String>,
        date: String,
        location: String,
        participants: Long,
        beneficiaries: Long,
        budget: Double,
        status: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("মানবিক কার্যক্রম সংরক্ষিত হয়েছে।", onDone) {
        adminRepo.saveActivity(activityId, title, description, category, imageUrl, galleryUrls, date, location, participants, beneficiaries, budget, status)
    }

    fun deleteActivity(activityId: String) = launchAdminAction("কার্যক্রম মুছে ফেলা হয়েছে।") {
        adminRepo.deleteActivity(activityId)
    }

    fun addContribution(
        memberUid: String,
        memberName: String,
        expectedAmount: Double,
        paidAmount: Double,
        month: String,
        paymentDate: String,
        paymentMethod: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("সদস্য চাঁদা সংরক্ষিত হয়েছে।", onDone) {
        adminRepo.addContribution(memberUid, memberName, expectedAmount, paidAmount, month, paymentDate, paymentMethod)
    }

    fun deleteContribution(id: String) = launchAdminAction("চাঁদার রেকর্ড মুছে ফেলা হয়েছে।") {
        adminRepo.deleteContribution(id)
    }

    fun addDonation(
        donorName: String,
        amount: Double,
        purpose: String,
        donationDate: String,
        paymentMethod: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("অনুদান সংরক্ষিত হয়েছে।", onDone) {
        adminRepo.addDonation(donorName, amount, purpose, donationDate, paymentMethod)
    }

    fun deleteDonation(id: String) = launchAdminAction("অনুদানের রেকর্ড মুছে ফেলা হয়েছে।") {
        adminRepo.deleteDonation(id)
    }

    fun addExpense(
        title: String,
        category: String,
        amount: Double,
        expenseDate: String,
        paidTo: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("ব্যয়ের হিসাব সংরক্ষিত হয়েছে।", onDone) {
        adminRepo.addExpense(title, category, amount, expenseDate, paidTo)
    }

    fun deleteExpense(id: String) = launchAdminAction("ব্যয়ের রেকর্ড মুছে ফেলা হয়েছে।") {
        adminRepo.deleteExpense(id)
    }

    fun saveNotice(
        noticeId: String?,
        title: String,
        body: String,
        type: String,
        eventDate: String,
        location: String,
        imageUrl: String,
        pinned: Boolean,
        authorName: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("নোটিশ / ঘোষণা প্রকাশিত হয়েছে।", onDone) {
        adminRepo.saveNotice(noticeId, title, body, type, eventDate, location, imageUrl, pinned, authorName)
    }

    fun deleteNotice(noticeId: String) = launchAdminAction("নোটিশ মুছে ফেলা হয়েছে।") {
        adminRepo.deleteNotice(noticeId)
    }

    fun saveOrgConfig(config: OrganizationConfig, onDone: () -> Unit = {}) =
        launchAdminAction("সংগঠন ও মিডিয়া সেটিংস সংরক্ষিত হয়েছে।", onDone) {
            adminRepo.saveOrgConfig(config)
        }

    fun saveHelpline(
        helplineId: String?,
        title: String,
        category: String,
        phone: String,
        area: String,
        availableHours: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("জরুরি হেল্পলাইন সংরক্ষিত হয়েছে।", onDone) {
        adminRepo.saveHelpline(helplineId, title, category, phone, area, availableHours)
    }

    fun deleteHelpline(helplineId: String) = launchAdminAction("হেল্পলাইন মুছে ফেলা হয়েছে।") {
        adminRepo.deleteHelpline(helplineId)
    }

    fun logVolunteerAttendance(
        volunteer: Volunteer,
        activityTitle: String,
        date: String,
        hours: Long,
        remarks: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("স্বেচ্ছাসেবকের উপস্থিতি ও কর্মঘণ্টা যুক্ত হয়েছে।", onDone) {
        adminRepo.logVolunteerAttendance(volunteer, activityTitle, date, hours, remarks)
    }

    fun processJoinApplication(
        app: JoinApplication,
        approve: Boolean,
        approvedType: String = app.applyType,
        assignedPosition: String = ""
    ) = launchAdminAction(if (approve) "আবেদন অনুমোদিত ও পদবী যুক্ত হয়েছে।" else "আবেদন প্রত্যাখ্যান করা হয়েছে।") {
        adminRepo.processJoinApplication(app, approve, approvedType, assignedPosition)
    }

    fun sendContributionReminder(contribution: MemberContribution) =
        launchAdminAction("বকেয়া চাঁদার নোটিফিকেশন পাঠানো হয়েছে।") {
            adminRepo.sendPaymentReminderNotification(contribution)
        }

    fun saveBeneficiary(
        beneficiaryId: String?,
        name: String,
        phone: String,
        nidOrId: String,
        area: String,
        familyMembers: Long,
        aidType: String,
        lastAidDate: String,
        notes: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("উপকারভোগীর তথ্য সংরক্ষিত হয়েছে।", onDone) {
        adminRepo.saveBeneficiary(beneficiaryId, name, phone, nidOrId, area, familyMembers, aidType, lastAidDate, notes)
    }

    fun recordRepeatBeneficiaryAid(
        beneficiary: Beneficiary,
        aidType: String,
        date: String,
        onDone: () -> Unit = {}
    ) = launchAdminAction("পুনরায় সহায়তা প্রদান রেকর্ড করা হয়েছে।", onDone) {
        adminRepo.recordRepeatBeneficiaryAid(beneficiary, aidType, date)
    }

    fun deleteBeneficiary(beneficiaryId: String) =
        launchAdminAction("উপকারভোগীর রেকর্ড মুছে ফেলা হয়েছে।") {
            adminRepo.deleteBeneficiary(beneficiaryId)
        }
}
