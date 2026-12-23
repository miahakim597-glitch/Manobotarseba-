package com.example.data.repository

import com.example.core.AppConstants
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AppNotification
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.EmergencyHelpline
import com.example.data.model.HelpPost
import com.example.data.model.HumanitarianActivity
import com.example.data.model.JoinApplication
import com.example.data.model.MemberDirectoryEntry
import com.example.data.model.NoticeItem
import com.example.data.model.OrgMember
import com.example.data.model.OrganizationConfig
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceRequest
import com.example.data.model.Volunteer
import com.example.data.model.filterNonNullMap
import com.example.data.model.serverTs
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OrganizationRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")

    private inline fun <reified T> observeOrgCollection(
        collection: String,
        crossinline queryBuilder: (Query) -> Query = {
            it.whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
        },
        crossinline postSort: (List<T>) -> List<T> = { it }
    ): Flow<List<T>> = flow {
        val uid = requireUid()
        emitAll(
            queryBuilder(db.collection(collection))
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    postSort(items)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exToLog = fsError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.LIST, collection)
                    }
                    throw error
                }
        )
    }

    private inline fun <reified T> observePublicOrgCollection(
        collection: String,
        crossinline queryBuilder: (Query) -> Query = {
            it.whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
        },
        crossinline postSort: (List<T>) -> List<T> = { it }
    ): Flow<List<T>> = flow {
        emitAll(
            queryBuilder(db.collection(collection))
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    postSort(items)
                }
                .catch { error ->
                    val fsError = generateSequence<Throwable>(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exToLog = fsError ?: (error as? Exception)
                    if (exToLog != null) {
                        handleFirestoreError(exToLog, OperationType.LIST, collection)
                    }
                    throw error
                }
        )
    }

    fun observeServices(): Flow<List<ServiceCategory>> =
        observePublicOrgCollection<ServiceCategory>(
            collection = "service_categories",
            postSort = { list -> list.sortedBy { it.sortOrder } }
        )

    fun observeMyServiceRequests(uid: String): Flow<List<ServiceRequest>> =
        observeOrgCollection<ServiceRequest>(
            collection = "service_requests",
            queryBuilder = { it.whereEqualTo("requesterUid", uid) },
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeAllServiceRequests(): Flow<List<ServiceRequest>> =
        observeOrgCollection<ServiceRequest>(
            collection = "service_requests",
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeBloodDonors(): Flow<List<BloodDonor>> =
        observeOrgCollection<BloodDonor>(
            collection = "blood_donors",
            postSort = { list -> list.sortedBy { it.donorName } }
        )

    fun observeBloodRequests(): Flow<List<BloodRequest>> =
        observeOrgCollection<BloodRequest>(
            collection = "blood_requests",
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeActivities(): Flow<List<HumanitarianActivity>> =
        observePublicOrgCollection<HumanitarianActivity>(
            collection = "activities",
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeNotices(): Flow<List<NoticeItem>> =
        observePublicOrgCollection<NoticeItem>(
            collection = "notices",
            postSort = { list ->
                list.sortedWith(
                    compareByDescending<NoticeItem> { it.pinned }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
            }
        )

    fun observeMemberDirectory(): Flow<List<MemberDirectoryEntry>> =
        observeOrgCollection<MemberDirectoryEntry>(
            collection = "member_directory",
            postSort = { list -> list.sortedBy { it.name } }
        )

    fun observeHelplines(): Flow<List<EmergencyHelpline>> =
        observePublicOrgCollection<EmergencyHelpline>(
            collection = "emergency_helplines",
            postSort = { list -> list.sortedWith(compareBy<EmergencyHelpline> { it.category }.thenBy { it.title }) }
        )

    fun observeHelpPosts(): Flow<List<HelpPost>> =
        observePublicOrgCollection<HelpPost>(
            collection = "help_posts",
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeMyJoinApplications(uid: String): Flow<List<JoinApplication>> =
        observeOrgCollection<JoinApplication>(
            collection = "join_applications",
            queryBuilder = { it.whereEqualTo("applicantUid", uid) },
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeMyMemberRecords(uid: String): Flow<List<OrgMember>> =
        observeOrgCollection<OrgMember>(
            collection = "members",
            queryBuilder = { it.whereEqualTo("linkedUid", uid) },
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeMyVolunteerRecords(uid: String): Flow<List<Volunteer>> =
        observeOrgCollection<Volunteer>(
            collection = "volunteers",
            queryBuilder = { it.whereEqualTo("linkedUid", uid) },
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        observeOrgCollection<AppNotification>(
            collection = "notifications",
            queryBuilder = {
                it.whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
                    .whereIn("targetUid", listOf(uid, "all_members"))
            },
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observePublicBroadcastNotifications(): Flow<List<AppNotification>> =
        observePublicOrgCollection<AppNotification>(
            collection = "notifications",
            queryBuilder = {
                it.whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
                    .whereEqualTo("targetUid", "all_members")
            },
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeAllNotificationsForAdmin(): Flow<List<AppNotification>> =
        observeOrgCollection<AppNotification>(
            collection = "notifications",
            queryBuilder = {
                it.whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
            },
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeBroadcastReadIds(uid: String): Flow<Set<String>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/read_notifications"
        emitAll(
            db.collection("users").document(uid).collection("read_notifications")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exToLog = fsError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOrgConfig(): Flow<OrganizationConfig> = flow {
        val uid = requireUid()
        val path = "organizations/${AppConstants.ORGANIZATION_ID}"
        emitAll(
            db.document(path).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            OrganizationConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: OrganizationConfig(id = AppConstants.ORGANIZATION_ID)
                    } else {
                        OrganizationConfig(id = AppConstants.ORGANIZATION_ID)
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exToLog = fsError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // --- USER & ADMIN MUTATIONS ---

    suspend fun submitServiceRequest(
        requesterName: String,
        serviceCategoryId: String,
        serviceTitle: String,
        details: String,
        location: String,
        contactPhone: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val ref = db.collection("service_requests").document()
            val data = filterNonNullMap(
                "requesterUid" to uid,
                "requesterName" to requesterName.trim(),
                "serviceCategoryId" to serviceCategoryId.ifBlank { null },
                "serviceTitle" to serviceTitle.trim(),
                "details" to details.trim(),
                "location" to location.trim(),
                "contactPhone" to contactPhone.trim(),
                "status" to "pending",
                "organizationId" to AppConstants.ORGANIZATION_ID,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            ref.set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "service_requests")
            Result.failure(e)
        }
    }

    suspend fun updateServiceRequestStatus(requestId: String, newStatus: String): Result<Unit> {
        val path = "service_requests/$requestId"
        return try {
            val uid = requireUid()
            val snap = db.document(path).get().await()
            val requesterUid = snap.getString("requesterUid").orEmpty()
            val serviceTitle = snap.getString("serviceTitle").orEmpty()
            db.document(path).update(
                mapOf("status" to newStatus, "updatedAt" to serverTs())
            ).await()
            if (requesterUid.isNotBlank()) {
                createNotification(
                    targetUid = requesterUid,
                    senderUid = uid,
                    title = "সেবার অনুরোধ আপডেট",
                    body = "$serviceTitle এর অনুরোধের অবস্থা: $newStatus",
                    type = "service_update",
                    referenceId = requestId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteServiceRequest(requestId: String): Result<Unit> {
        val path = "service_requests/$requestId"
        return try {
            requireUid()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBloodDonor(
        donorId: String?,
        donorName: String,
        photoURL: String,
        bloodGroup: String,
        phone: String,
        donationCount: Long,
        lastDonation: String,
        availability: String
    ): Result<Unit> {
        val isNew = donorId.isNullOrBlank()
        val ref = if (isNew) db.collection("blood_donors").document()
        else db.collection("blood_donors").document(donorId!!)
        return try {
            val uid = requireUid()
            if (isNew) {
                val payload = filterNonNullMap(
                    "donorName" to donorName.trim(),
                    "photoURL" to photoURL.trim().ifBlank { null },
                    "bloodGroup" to bloodGroup,
                    "phone" to phone.trim(),
                    "donationCount" to donationCount,
                    "lastDonation" to lastDonation.trim().ifBlank { null },
                    "availability" to availability,
                    "userId" to uid,
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                try {
                    ref.set(payload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && photoURL.trim().startsWith("data:image/")) {
                        val shortPhoto = com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(photoURL)
                        val fb = payload.toMutableMap().apply {
                            if (shortPhoto.isNotBlank()) put("photoURL", shortPhoto) else remove("photoURL")
                        }
                        ref.set(fb).await()
                    } else throw e
                }
            } else {
                val updates = filterNonNullMap(
                    "donorName" to donorName.trim(),
                    "photoURL" to photoURL.trim().ifBlank { null },
                    "bloodGroup" to bloodGroup,
                    "phone" to phone.trim(),
                    "donationCount" to donationCount,
                    "lastDonation" to lastDonation.trim().ifBlank { null },
                    "availability" to availability,
                    "updatedAt" to serverTs()
                )
                try {
                    ref.update(updates).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && photoURL.trim().startsWith("data:image/")) {
                        val shortPhoto = com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(photoURL)
                        val fb = updates.toMutableMap().apply {
                            if (shortPhoto.isNotBlank()) put("photoURL", shortPhoto) else remove("photoURL")
                        }
                        ref.update(fb).await()
                    } else throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBloodDonor(donorId: String): Result<Unit> {
        val path = "blood_donors/$donorId"
        return try {
            requireUid()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBloodRequest(
        requestId: String?,
        patientName: String,
        bloodGroup: String,
        hospital: String,
        location: String,
        requiredDate: String,
        units: Long,
        contact: String,
        urgency: String,
        status: String = "open"
    ): Result<Unit> {
        val isNew = requestId.isNullOrBlank()
        val ref = if (isNew) db.collection("blood_requests").document()
        else db.collection("blood_requests").document(requestId!!)
        return try {
            val uid = requireUid()
            if (isNew) {
                val payload = mapOf(
                    "patientName" to patientName.trim(),
                    "bloodGroup" to bloodGroup,
                    "hospital" to hospital.trim(),
                    "location" to location.trim(),
                    "requiredDate" to requiredDate.trim(),
                    "units" to units,
                    "contact" to contact.trim(),
                    "urgency" to urgency,
                    "status" to status,
                    "requesterUid" to uid,
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                ref.set(payload).await()
                createNotification(
                    targetUid = "all_members",
                    senderUid = uid,
                    title = "জরুরি রক্তের প্রয়োজন ($bloodGroup)",
                    body = "$patientName — $hospital, $location (${units} ব্যাগ)",
                    type = "blood_request",
                    referenceId = ref.id
                )
            } else {
                val updates = mapOf(
                    "patientName" to patientName.trim(),
                    "bloodGroup" to bloodGroup,
                    "hospital" to hospital.trim(),
                    "location" to location.trim(),
                    "requiredDate" to requiredDate.trim(),
                    "units" to units,
                    "contact" to contact.trim(),
                    "urgency" to urgency,
                    "status" to status,
                    "updatedAt" to serverTs()
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateBloodRequestStatus(requestId: String, status: String): Result<Unit> {
        val path = "blood_requests/$requestId"
        return try {
            requireUid()
            db.document(path).update(mapOf("status" to status, "updatedAt" to serverTs())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBloodRequest(requestId: String): Result<Unit> {
        val path = "blood_requests/$requestId"
        return try {
            requireUid()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendTargetedBloodAlert(
        bloodGroup: String,
        patientName: String,
        hospital: String,
        location: String,
        units: Long,
        contact: String,
        referenceId: String,
        matchingDonorUids: List<String>
    ): Result<Int> {
        return try {
            val uid = requireUid()
            val cleanTargets = matchingDonorUids
                .map { it.trim() }
                .filter { it.isNotBlank() && it != uid }
                .distinct()
                .take(400)

            val title = "জরুরি $bloodGroup রক্তের অ্যালার্ট!"
            val body = "$patientName ($units ব্যাগ $bloodGroup) — $hospital, $location। যোগাযোগ: $contact"

            val batch = db.batch()
            if (cleanTargets.isNotEmpty()) {
                cleanTargets.forEach { targetUid ->
                    val ref = db.collection("notifications").document()
                    val data = filterNonNullMap(
                        "targetUid" to targetUid,
                        "senderUid" to uid,
                        "title" to title.take(150),
                        "body" to body.take(500),
                        "type" to "blood_request",
                        "referenceId" to referenceId.ifBlank { null },
                        "read" to false,
                        "organizationId" to AppConstants.ORGANIZATION_ID,
                        "createdAt" to serverTs()
                    )
                    batch.set(ref, data)
                }
            } else {
                val ref = db.collection("notifications").document()
                val data = filterNonNullMap(
                    "targetUid" to "all_members",
                    "senderUid" to uid,
                    "title" to title.take(150),
                    "body" to body.take(500),
                    "type" to "blood_request",
                    "referenceId" to referenceId.ifBlank { null },
                    "read" to false,
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdAt" to serverTs()
                )
                batch.set(ref, data)
            }
            batch.commit().await()
            Result.success(cleanTargets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notification: AppNotification): Result<Unit> {
        return try {
            val uid = requireUid()
            if (notification.targetUid == "all_members") {
                db.collection("users").document(uid)
                    .collection("read_notifications").document(notification.id)
                    .set(mapOf("readAt" to serverTs())).await()
            } else {
                db.collection("notifications").document(notification.id)
                    .update("read", true).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/${notification.id}")
            Result.failure(e)
        }
    }

    suspend fun createNotification(
        targetUid: String,
        senderUid: String,
        title: String,
        body: String,
        type: String,
        referenceId: String = ""
    ) {
        try {
            val ref = db.collection("notifications").document()
            val data = filterNonNullMap(
                "targetUid" to targetUid,
                "senderUid" to senderUid,
                "title" to title.take(150),
                "body" to body.take(500),
                "type" to type,
                "referenceId" to referenceId.ifBlank { null },
                "read" to false,
                "organizationId" to AppConstants.ORGANIZATION_ID,
                "createdAt" to serverTs()
            )
            ref.set(data).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUid()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDocRefsResilient(refs: List<com.google.firebase.firestore.DocumentReference>): Int {
        var deleted = 0
        refs.chunked(400).forEach { chunk ->
            val batchOk = runCatching {
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }.isSuccess
            if (batchOk) {
                deleted += chunk.size
            } else {
                chunk.forEach { ref ->
                    val singleOk = runCatching { ref.delete().await() }.isSuccess
                    if (singleOk) deleted += 1
                }
            }
        }
        return deleted
    }

    suspend fun sendBroadcastNotificationAdmin(
        title: String,
        body: String,
        type: String,
        targetUid: String = "all_members"
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanTitle = title.trim().take(150)
            require(cleanTitle.isNotBlank()) { "বিজ্ঞপ্তির শিরোনাম লিখুন।" }
            val cleanBody = body.trim().take(500)
            val allowedTypes = setOf("message", "blood_request", "notice", "event", "service_update", "payment_update", "announcement")
            val safeType = if (type in allowedTypes) type else "announcement"
            val safeTarget = targetUid.trim().ifBlank { "all_members" }
            val ref = db.collection("notifications").document()
            val data = filterNonNullMap(
                "targetUid" to safeTarget,
                "senderUid" to uid,
                "title" to cleanTitle,
                "body" to cleanBody,
                "type" to safeType,
                "read" to false,
                "organizationId" to AppConstants.ORGANIZATION_ID,
                "createdAt" to serverTs()
            )
            ref.set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun deleteAllNotificationsAdmin(): Result<Int> {
        return try {
            requireUid()
            val snap = db.collection("notifications")
                .whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
                .get()
                .await()
            val deleted = deleteDocRefsResilient(snap.documents.map { it.reference })
            Result.success(deleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun purgeExpiredNotificationsBeforeMidnightAdmin(
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Int> {
        return try {
            requireUid()
            val cutoffMs = com.example.core.NotificationRetention.startOfTodayMidnightMillis(nowMillis)
            val oneDayCutoffMs = nowMillis - 24L * 60L * 60L * 1000L
            val snap = db.collection("notifications")
                .whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
                .get()
                .await()
            val expiredRefs = snap.documents.filter { doc ->
                val created = doc.getTimestamp("createdAt")?.toDate()?.time ?: return@filter false
                created < cutoffMs || created < oneDayCutoffMs
            }.map { it.reference }

            val deleted = deleteDocRefsResilient(expiredRefs)
            Result.success(deleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun purgeExpiredOwnNotifications(
        uid: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Int> {
        return try {
            requireUid()
            val cutoffMs = com.example.core.NotificationRetention.startOfTodayMidnightMillis(nowMillis)
            val oneDayCutoffMs = nowMillis - 24L * 60L * 60L * 1000L
            val snap = db.collection("notifications")
                .whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
                .whereEqualTo("targetUid", uid)
                .get()
                .await()
            val expiredRefs = snap.documents.filter { doc ->
                val created = doc.getTimestamp("createdAt")?.toDate()?.time ?: return@filter false
                created < cutoffMs || created < oneDayCutoffMs
            }.map { it.reference }
            val deleted = deleteDocRefsResilient(expiredRefs)
            Result.success(deleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun submitJoinApplication(
        applicantName: String,
        phone: String,
        email: String,
        bloodGroup: String,
        address: String,
        applyType: String,
        skills: String,
        availability: String,
        reason: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val ref = db.collection("join_applications").document()
            val data = filterNonNullMap(
                "applicantUid" to uid,
                "applicantName" to applicantName.trim(),
                "phone" to phone.trim(),
                "email" to email.trim().ifBlank { null },
                "bloodGroup" to bloodGroup.trim(),
                "address" to address.trim().ifBlank { null },
                "applyType" to if (applyType == "member") "member" else "volunteer",
                "skills" to skills.trim().ifBlank { null },
                "availability" to availability.trim().ifBlank { null },
                "reason" to reason.trim().ifBlank { null },
                "status" to "pending",
                "organizationId" to AppConstants.ORGANIZATION_ID,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            ref.set(data).await()
            val roleLabel = if (applyType == "member") "সাংগঠনিক সদস্য" else "স্বেচ্ছাসেবক"
            runCatching {
                createNotification(
                    targetUid = AppConstants.SUPER_ADMIN_UID,
                    senderUid = uid,
                    title = "নতুন $roleLabel আবেদন",
                    body = "${applicantName.trim()} ($roleLabel) হওয়ার আবেদন করেছেন। অ্যাডমিন প্যানেলের 'আবেদন' ট্যাবে গিয়ে যাচাই করুন।",
                    type = "service_update",
                    referenceId = ref.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "join_applications")
            Result.failure(e)
        }
    }

    suspend fun deleteJoinApplication(appId: String): Result<Unit> {
        val path = "join_applications/$appId"
        return try {
            requireUid()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHelpPost(
        postId: String?,
        authorName: String,
        authorPhotoUrl: String,
        title: String,
        problemDescription: String,
        contactPhone: String,
        location: String,
        category: String,
        urgency: String,
        imageUrl: String,
        status: String = "open"
    ): Result<Unit> {
        val isNew = postId.isNullOrBlank()
        val ref = if (isNew) db.collection("help_posts").document()
        else db.collection("help_posts").document(postId!!)
        return try {
            val uid = requireUid()
            val cleanDesc = problemDescription.trim().take(2000)
            require(cleanDesc.isNotBlank()) { "কী সমস্যা হয়েছে তা লিখুন।" }
            val cleanPhone = contactPhone.trim().take(30)
            require(cleanPhone.length >= 3) { "সঠিক মোবাইল নম্বর দিন।" }
            val cleanName = authorName.trim().take(100).ifBlank { "সদস্য" }
            val cleanTitle = title.trim().take(160)
            val cleanLocation = location.trim().take(200)
            val allowedCategories = setOf("medical", "food", "financial", "education", "shelter", "emergency", "general")
            val safeCategory = if (category in allowedCategories) category else "general"
            val allowedUrgencies = setOf("normal", "urgent", "critical")
            val safeUrgency = if (urgency in allowedUrgencies) urgency else "urgent"
            val safeStatus = if (status == "helped") "helped" else "open"
            val trimmedImg = imageUrl.trim()
            val safeImageUrl = when {
                trimmedImg.isBlank() -> null
                trimmedImg.length <= 195_000 -> trimmedImg
                else -> com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(trimmedImg).takeIf { it.isNotBlank() && it.length <= 195_000 }
            }
            val trimmedAuthorPhoto = authorPhotoUrl.trim()
            val safeAuthorPhoto = when {
                trimmedAuthorPhoto.isBlank() -> null
                trimmedAuthorPhoto.startsWith("https://") && trimmedAuthorPhoto.length <= 195_000 -> trimmedAuthorPhoto
                trimmedAuthorPhoto.length <= 45_000 -> trimmedAuthorPhoto
                else -> null
            }

            if (isNew) {
                val payload = filterNonNullMap(
                    "authorUid" to uid,
                    "authorName" to cleanName,
                    "authorPhotoUrl" to safeAuthorPhoto,
                    "title" to cleanTitle.ifBlank { null },
                    "problemDescription" to cleanDesc,
                    "contactPhone" to cleanPhone,
                    "location" to cleanLocation.ifBlank { null },
                    "category" to safeCategory,
                    "urgency" to safeUrgency,
                    "imageUrl" to safeImageUrl,
                    "status" to "open",
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                try {
                    ref.set(payload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && safeImageUrl?.startsWith("data:image/") == true) {
                        val shortPhoto = com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(safeImageUrl)
                        val fb = payload.toMutableMap().apply {
                            if (shortPhoto.isNotBlank() && shortPhoto.length <= 195_000) put("imageUrl", shortPhoto) else remove("imageUrl")
                        }
                        ref.set(fb).await()
                    } else throw e
                }
                if (safeUrgency == "critical" || safeUrgency == "urgent") {
                    runCatching {
                        createNotification(
                            targetUid = "all_members",
                            senderUid = uid,
                            title = if (safeUrgency == "critical") "অতি জরুরি সহায়তার পোস্ট!" else "নতুন সহায়তার অনুরোধ",
                            body = "${cleanTitle.ifBlank { cleanDesc.take(80) }} — যোগাযোগ: $cleanPhone",
                            type = "service_update",
                            referenceId = ref.id
                        )
                    }
                }
            } else {
                val updates = LinkedHashMap<String, Any?>().apply {
                    put("title", cleanTitle)
                    put("problemDescription", cleanDesc)
                    put("contactPhone", cleanPhone)
                    put("location", cleanLocation)
                    put("category", safeCategory)
                    put("urgency", safeUrgency)
                    put("imageUrl", safeImageUrl.orEmpty())
                    put("status", safeStatus)
                    put("updatedAt", serverTs())
                }.filterValues { it != null }.mapValues { it.value!! }
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateHelpPostStatus(postId: String, newStatus: String): Result<Unit> {
        val path = "help_posts/$postId"
        return try {
            requireUid()
            val safeStatus = if (newStatus == "helped") "helped" else "open"
            db.document(path).update(
                mapOf("status" to safeStatus, "updatedAt" to serverTs())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHelpPost(postId: String): Result<Unit> {
        val path = "help_posts/$postId"
        return try {
            requireUid()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
