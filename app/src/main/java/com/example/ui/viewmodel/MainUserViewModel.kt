package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppNotificationHelper
import com.example.core.NotificationRetention
import com.example.core.UiState
import com.example.core.toBengaliErrorMessage
import com.example.data.media.AppMediaContextHolder
import com.example.data.model.AppNotification
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.EmergencyHelpline
import com.example.data.model.HelpPost
import com.example.data.model.HumanitarianActivity
import com.example.data.model.JoinApplication
import com.example.data.model.MemberContribution
import com.example.data.model.MemberDirectoryEntry
import com.example.data.model.NoticeItem
import com.example.data.model.OrgMember
import com.example.data.model.OrganizationConfig
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceRequest
import com.example.data.model.UserProfile
import com.example.data.model.Volunteer
import com.example.data.repository.AdminAndFinanceRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.MessagingRepository
import com.example.data.repository.OrganizationRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

class MainUserViewModel(
    private val currentUserId: String?,
    private val authRepo: AuthRepository = AuthRepository(),
    private val orgRepo: OrganizationRepository = OrganizationRepository(),
    private val adminRepo: AdminAndFinanceRepository = AdminAndFinanceRepository(),
    private val msgRepo: MessagingRepository = MessagingRepository()
) : ViewModel() {

    init {
        if (currentUserId != null) {
            viewModelScope.launch {
                Firebase.auth.currentUser?.let { authRepo.ensureUserProfileExists(it) }
            }
        }
    }

    fun retryProfileSync() {
        val user = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            val res = authRepo.ensureUserProfileExists(user)
            res.onFailure { err ->
                _actionStatus.value = err.toBengaliErrorMessage()
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(UiState.Error((fsError ?: error).toBengaliErrorMessage()))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val userProfile: StateFlow<UiState<UserProfile?>> =
        if (currentUserId == null) {
            flowOf<UserProfile?>(null).toUiStateFlow(UiState.Success(null))
        } else {
            authRepo.observeUserProfile(currentUserId).toUiStateFlow()
        }

    val orgConfig: StateFlow<OrganizationConfig> =
        if (currentUserId == null) {
            flowOf(OrganizationConfig()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), OrganizationConfig())
        } else {
            orgRepo.observeOrgConfig()
                .catch { error ->
                    val fsError = generateSequence<Throwable>(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(OrganizationConfig())
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), OrganizationConfig())
        }

    private val isActiveMemberFlow: Flow<Boolean> = userProfile.map { state ->
        currentUserId != null && state is UiState.Success && state.data?.status == "active"
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> activeMemberStream(stream: (String) -> Flow<List<T>>): StateFlow<UiState<List<T>>> =
        if (currentUserId == null) {
            flowOf(emptyList<T>()).toUiStateFlow(UiState.Success(emptyList()))
        } else {
            isActiveMemberFlow
                .flatMapLatest { active -> if (active) stream(currentUserId) else flowOf(emptyList()) }
                .toUiStateFlow()
        }

    // Public organization streams (accessible on Home/Services/Activities/Notices before login)
    val services: StateFlow<UiState<List<ServiceCategory>>> = orgRepo.observeServices().toUiStateFlow()
    val activities: StateFlow<UiState<List<HumanitarianActivity>>> = orgRepo.observeActivities().toUiStateFlow()
    val notices: StateFlow<UiState<List<NoticeItem>>> = orgRepo.observeNotices().toUiStateFlow()
    val helplines: StateFlow<UiState<List<EmergencyHelpline>>> = orgRepo.observeHelplines().toUiStateFlow()
    val helpPosts: StateFlow<UiState<List<HelpPost>>> = orgRepo.observeHelpPosts().toUiStateFlow()

    // Authenticated member-only streams
    val myServiceRequests: StateFlow<UiState<List<ServiceRequest>>> =
        activeMemberStream { uid -> orgRepo.observeMyServiceRequests(uid) }
    val bloodDonors: StateFlow<UiState<List<BloodDonor>>> = activeMemberStream { orgRepo.observeBloodDonors() }
    val bloodRequests: StateFlow<UiState<List<BloodRequest>>> = activeMemberStream { orgRepo.observeBloodRequests() }
    val memberDirectory: StateFlow<UiState<List<MemberDirectoryEntry>>> =
        activeMemberStream { orgRepo.observeMemberDirectory() }
    val myContributions: StateFlow<UiState<List<MemberContribution>>> =
        activeMemberStream { uid -> adminRepo.observeMyContributions(uid) }
    val conversations: StateFlow<UiState<List<Conversation>>> =
        activeMemberStream { uid -> msgRepo.observeConversations(uid) }
    val myJoinApplications: StateFlow<UiState<List<JoinApplication>>> =
        activeMemberStream { uid -> orgRepo.observeMyJoinApplications(uid) }
    val myMemberRecords: StateFlow<UiState<List<OrgMember>>> =
        activeMemberStream { uid -> orgRepo.observeMyMemberRecords(uid) }
    val myVolunteerRecords: StateFlow<List<Volunteer>> =
        if (currentUserId == null) {
            flowOf(emptyList<Volunteer>()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            isActiveMemberFlow
                .flatMapLatest { active -> if (active) orgRepo.observeMyVolunteerRecords(currentUserId) else flowOf(emptyList()) }
                .catch { error ->
                    val fsError = generateSequence<Throwable>(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        }

    private val _guestReadIds = MutableStateFlow<Set<String>>(emptySet())

    // Ticks every 60s / on resume so 24-hour alert status updates live without deleting history
    private val _retentionTick = MutableStateFlow(System.currentTimeMillis())
    val retentionTick: StateFlow<Long> = _retentionTick.asStateFlow()

    fun refreshTimeAndAutoCleanup() {
        _retentionTick.value = System.currentTimeMillis()
    }

    init {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(60_000L)
                _retentionTick.value = System.currentTimeMillis()
            }
        }
    }

    private fun currentDismissedSet(): Set<String> {
        val ctx = AppMediaContextHolder.get() ?: return emptySet()
        return AppNotificationHelper.getDismissedIds(ctx, currentUserId ?: "guest")
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<AppNotification>> =
        if (currentUserId == null) {
            combine(
                orgRepo.observePublicBroadcastNotifications(),
                _guestReadIds,
                AppNotificationHelper.dismissedVersion
            ) { list, readIds, _ ->
                val dismissed = currentDismissedSet()
                list.filter { !dismissed.contains(it.id) }
                    .map { notif ->
                        if (readIds.contains(notif.id)) notif.copy(read = true) else notif
                    }
            }
                .catch { error ->
                    val fsError = generateSequence<Throwable>(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            isActiveMemberFlow
                .flatMapLatest { active ->
                    if (active) {
                        combine(
                            orgRepo.observeNotifications(currentUserId),
                            orgRepo.observeBroadcastReadIds(currentUserId),
                            AppNotificationHelper.dismissedVersion
                        ) { list, readIds, _ ->
                            val dismissed = currentDismissedSet()
                            list.filter { !dismissed.contains(it.id) }
                                .map { notif ->
                                    if (notif.targetUid == "all_members" && readIds.contains(notif.id)) {
                                        notif.copy(read = true)
                                    } else notif
                                }
                        }
                    } else flowOf(emptyList())
                }
                .catch { error ->
                    val fsError = generateSequence<Throwable>(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        }

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessages: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId
            .flatMapLatest { convId ->
                if (convId.isNullOrBlank() || currentUserId == null) flowOf(emptyList())
                else msgRepo.observeMessages(convId, currentUserId)
            }
            .toUiStateFlow(UiState.Success(emptyList()))

    private val _actionStatus = MutableStateFlow<String?>(null)
    val actionStatus: StateFlow<String?> = _actionStatus.asStateFlow()

    fun clearActionStatus() {
        _actionStatus.value = null
    }

    fun selectConversation(convId: String?) {
        _activeConversationId.value = convId
    }

    fun startChatWith(other: MemberDirectoryEntry, onReady: (String) -> Unit) {
        val uid = currentUserId ?: return
        val profile = (userProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = msgRepo.getOrCreateConversation(
                selfUid = uid,
                selfName = profile.name,
                selfPhoto = profile.photoURL,
                other = other
            )
            res.onSuccess { convId ->
                _activeConversationId.value = convId
                onReady(convId)
            }.onFailure { err ->
                _actionStatus.value = err.toBengaliErrorMessage()
            }
        }
    }

    fun sendChatMessage(conversation: Conversation, text: String, imageUrl: String) {
        val profile = (userProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = msgRepo.sendMessage(
                conversationId = conversation.id,
                participantUids = conversation.participantUids,
                senderName = profile.name,
                text = text,
                imageUrl = imageUrl
            )
            res.onFailure { _actionStatus.value = it.toBengaliErrorMessage() }
        }
    }

    fun markMessagesSeen(conversationId: String, messages: List<ChatMessage>) {
        val uid = currentUserId ?: return
        viewModelScope.launch {
            msgRepo.markMessagesSeen(conversationId, messages, uid)
        }
    }

    fun submitServiceRequest(
        category: ServiceCategory?,
        customTitle: String,
        details: String,
        location: String,
        contactPhone: String,
        onSuccess: () -> Unit
    ) {
        val profile = (userProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = orgRepo.submitServiceRequest(
                requesterName = profile.name,
                serviceCategoryId = category?.id.orEmpty(),
                serviceTitle = category?.title ?: customTitle,
                details = details,
                location = location,
                contactPhone = contactPhone
            )
            res.onSuccess {
                _actionStatus.value = "আপনার সেবার অনুরোধ সফলভাবে জমা হয়েছে।"
                onSuccess()
            }.onFailure {
                _actionStatus.value = it.toBengaliErrorMessage()
            }
        }
    }

    fun saveBloodDonor(
        donorId: String?,
        donorName: String,
        photoURL: String,
        bloodGroup: String,
        phone: String,
        donationCount: Long,
        lastDonation: String,
        availability: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val res = orgRepo.saveBloodDonor(
                donorId = donorId,
                donorName = donorName,
                photoURL = photoURL,
                bloodGroup = bloodGroup,
                phone = phone,
                donationCount = donationCount,
                lastDonation = lastDonation,
                availability = availability
            )
            res.onSuccess {
                _actionStatus.value = "রক্তদাতার তথ্য সংরক্ষিত হয়েছে।"
                onSuccess()
            }.onFailure {
                _actionStatus.value = it.toBengaliErrorMessage()
            }
        }
    }

    fun saveBloodRequest(
        requestId: String?,
        patientName: String,
        bloodGroup: String,
        hospital: String,
        location: String,
        requiredDate: String,
        units: Long,
        contact: String,
        urgency: String,
        status: String = "open",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val res = orgRepo.saveBloodRequest(
                requestId = requestId,
                patientName = patientName,
                bloodGroup = bloodGroup,
                hospital = hospital,
                location = location,
                requiredDate = requiredDate,
                units = units,
                contact = contact,
                urgency = urgency,
                status = status
            )
            res.onSuccess {
                _actionStatus.value = "রক্তের অনুরোধ সংরক্ষিত হয়েছে।"
                onSuccess()
            }.onFailure {
                _actionStatus.value = it.toBengaliErrorMessage()
            }
        }
    }

    fun updateBloodRequestStatus(requestId: String, status: String) {
        viewModelScope.launch {
            val res = orgRepo.updateBloodRequestStatus(requestId, status)
            res.onFailure { _actionStatus.value = it.toBengaliErrorMessage() }
        }
    }

    fun deleteMyServiceRequest(requestId: String) {
        viewModelScope.launch {
            val res = orgRepo.deleteServiceRequest(requestId)
            res.onSuccess {
                _actionStatus.value = "সেবার অনুরোধ মুছে ফেলা হয়েছে।"
            }.onFailure { err ->
                _actionStatus.value = err.toBengaliErrorMessage()
            }
        }
    }

    fun deleteBloodRequest(requestId: String) {
        viewModelScope.launch {
            val res = orgRepo.deleteBloodRequest(requestId)
            res.onSuccess {
                _actionStatus.value = "রক্তের অনুরোধ মুছে ফেলা হয়েছে।"
            }.onFailure { err ->
                _actionStatus.value = err.toBengaliErrorMessage()
            }
        }
    }

    fun deleteMyJoinApplication(appId: String) {
        viewModelScope.launch {
            val res = orgRepo.deleteJoinApplication(appId)
            res.onSuccess {
                _actionStatus.value = "আবেদনটি মুছে ফেলা হয়েছে।"
            }.onFailure { err ->
                _actionStatus.value = err.toBengaliErrorMessage()
            }
        }
    }

    fun sendTargetedBloodAlert(
        bloodGroup: String,
        patientName: String,
        hospital: String,
        location: String,
        units: Long,
        contact: String,
        referenceId: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val allDonors = (bloodDonors.value as? UiState.Success)?.data.orEmpty()
            val matchingUids = allDonors
                .filter {
                    (it.bloodGroup == bloodGroup || it.bloodGroup == "O-") &&
                        it.availability == "available" &&
                        it.userId.isNotBlank()
                }
                .map { it.userId }
                .distinct()

            val res = orgRepo.sendTargetedBloodAlert(
                bloodGroup = bloodGroup,
                patientName = patientName,
                hospital = hospital,
                location = location,
                units = units,
                contact = contact,
                referenceId = referenceId,
                matchingDonorUids = matchingUids
            )
            res.onSuccess { count ->
                _actionStatus.value = if (count > 0) {
                    "$count জন $bloodGroup রক্তদাতার কাছে জরুরি অ্যালার্ট পাঠানো হয়েছে!"
                } else {
                    "$bloodGroup রক্তের জরুরি অ্যালার্ট সকল সদস্যের কাছে পাঠানো হয়েছে!"
                }
                onDone()
            }.onFailure {
                _actionStatus.value = it.toBengaliErrorMessage()
            }
        }
    }

    fun updateOwnProfile(
        name: String,
        phone: String,
        photoURL: String,
        bloodGroup: String,
        address: String,
        dateOfBirth: String = "",
        onError: () -> Unit = {},
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val res = authRepo.updateOwnProfile(name, phone, photoURL, bloodGroup, address)
            res.onSuccess {
                if (dateOfBirth.isNotBlank()) {
                    authRepo.updateOptionalDateOfBirth(dateOfBirth)
                }
                _actionStatus.value = "প্রোফাইল সফলভাবে হালনাগাদ হয়েছে।"
                onSuccess()
            }.onFailure {
                _actionStatus.value = it.toBengaliErrorMessage()
                onError()
            }
        }
    }

    fun markNotificationRead(notification: AppNotification) {
        if (currentUserId == null) {
            _guestReadIds.value = _guestReadIds.value + notification.id
            return
        }
        viewModelScope.launch {
            orgRepo.markNotificationRead(notification)
        }
    }

    fun deleteNotification(notification: AppNotification) {
        AppMediaContextHolder.get()?.let { ctx ->
            AppNotificationHelper.dismissNotifications(ctx, currentUserId ?: "guest", listOf(notification.id))
        }
        val uid = currentUserId
        val isAdmin = (userProfile.value as? UiState.Success)?.data?.isAdminOrAbove == true
        if (uid != null && (notification.targetUid == uid || isAdmin)) {
            viewModelScope.launch {
                runCatching { orgRepo.deleteNotification(notification.id) }
            }
        }
        _actionStatus.value = "বিজ্ঞপ্তি তালিকা থেকে মুছে ফেলা হয়েছে।"
    }

    fun clearAllNotificationHistory() {
        val currentList = notifications.value
        if (currentList.isEmpty()) return
        AppMediaContextHolder.get()?.let { ctx ->
            AppNotificationHelper.dismissNotifications(
                ctx,
                currentUserId ?: "guest",
                currentList.map { it.id }
            )
        }
        val uid = currentUserId
        val isAdmin = (userProfile.value as? UiState.Success)?.data?.isAdminOrAbove == true
        if (uid != null) {
            viewModelScope.launch {
                currentList
                    .filter { it.targetUid == uid || isAdmin }
                    .forEach { n -> runCatching { orgRepo.deleteNotification(n.id) } }
            }
        }
        _actionStatus.value = "সকল বিজ্ঞপ্তি তালিকা থেকে মুছে ফেলা হয়েছে।"
    }

    fun submitJoinApplication(
        applicantName: String,
        phone: String,
        email: String,
        bloodGroup: String,
        address: String,
        applyType: String,
        skills: String,
        availability: String,
        reason: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val res = orgRepo.submitJoinApplication(
                applicantName = applicantName,
                phone = phone,
                email = email,
                bloodGroup = bloodGroup,
                address = address,
                applyType = applyType,
                skills = skills,
                availability = availability,
                reason = reason
            )
            res.onSuccess {
                _actionStatus.value = "আপনার আবেদনটি সফলভাবে জমা হয়েছে।"
                onSuccess()
            }.onFailure {
                _actionStatus.value = it.toBengaliErrorMessage()
            }
        }
    }

    fun saveActivity(
        id: String?,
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
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = adminRepo.saveActivity(
                activityId = id,
                title = title,
                description = description,
                category = category,
                imageUrl = imageUrl,
                galleryUrls = galleryUrls,
                date = date,
                location = location,
                participants = participants,
                beneficiaries = beneficiaries,
                budget = budget,
                status = status
            )
            res.onSuccess {
                _actionStatus.value = if (id == null) "নতুন কার্যক্রম প্রকাশিত হয়েছে।" else "কার্যক্রম হালনাগাদ হয়েছে।"
                onSuccess()
            }.onFailure {
                _actionStatus.value = it.toBengaliErrorMessage()
            }
        }
    }

    fun submitHelpPost(
        postId: String?,
        title: String,
        problemDescription: String,
        contactPhone: String,
        location: String,
        category: String,
        urgency: String,
        imageUrl: String,
        status: String = "open",
        onError: () -> Unit = {},
        onSuccess: () -> Unit
    ) {
        val profile = (userProfile.value as? UiState.Success)?.data ?: run {
            _actionStatus.value = "পোস্ট করার জন্য অনুগ্রহ করে লগইন করুন।"
            onError()
            return
        }
        viewModelScope.launch {
            val res = orgRepo.saveHelpPost(
                postId = postId,
                authorName = profile.name,
                authorPhotoUrl = profile.photoURL,
                title = title,
                problemDescription = problemDescription,
                contactPhone = contactPhone,
                location = location,
                category = category,
                urgency = urgency,
                imageUrl = imageUrl,
                status = status
            )
            res.onSuccess {
                _actionStatus.value = if (postId.isNullOrBlank()) {
                    "আপনার সহায়তার পোস্টটি সফলভাবে প্রকাশিত হয়েছে!"
                } else {
                    "পোস্টটি সফলভাবে হালনাগাদ হয়েছে।"
                }
                onSuccess()
            }.onFailure { err ->
                _actionStatus.value = err.toBengaliErrorMessage()
                onError()
            }
        }
    }

    fun updateHelpPostStatus(postId: String, newStatus: String) {
        viewModelScope.launch {
            val res = orgRepo.updateHelpPostStatus(postId, newStatus)
            res.onSuccess {
                _actionStatus.value = if (newStatus == "helped") {
                    "পোস্টটি 'সাহায্য সম্পন্ন' হিসেবে চিহ্নিত হয়েছে।"
                } else {
                    "পোস্টটি পুনরায় 'চলমান' হিসেবে চালু হয়েছে।"
                }
            }.onFailure { err ->
                _actionStatus.value = err.toBengaliErrorMessage()
            }
        }
    }

    fun deleteHelpPost(postId: String) {
        viewModelScope.launch {
            val res = orgRepo.deleteHelpPost(postId)
            res.onSuccess {
                _actionStatus.value = "সহায়তার পোস্টটি মুছে ফেলা হয়েছে।"
            }.onFailure { err ->
                _actionStatus.value = err.toBengaliErrorMessage()
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepo.signOut()
        }
    }
}
