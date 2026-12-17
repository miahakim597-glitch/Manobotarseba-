package com.example.data.repository

import com.example.core.AppConstants
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.Beneficiary
import com.example.data.model.DonationRecord
import com.example.data.model.EmergencyHelpline
import com.example.data.model.ExpenseRecord
import com.example.data.model.JoinApplication
import com.example.data.model.MemberContribution
import com.example.data.model.OrgMember
import com.example.data.model.OrganizationConfig
import com.example.data.model.UserProfile
import com.example.data.model.Volunteer
import com.example.data.model.VolunteerLog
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
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminAndFinanceRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = Firebase.auth,
    private val orgRepo: OrganizationRepository = OrganizationRepository(db, auth)
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")

    private inline fun <reified T> observeCollection(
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
                    postSort(
                        snapshot.toObjects(
                            T::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    )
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

    // --- ADMIN READ STREAMS ---
    fun observeAllUsers(): Flow<List<UserProfile>> =
        observeCollection<UserProfile>(
            collection = "users",
            postSort = { list -> list.sortedBy { it.name } }
        )

    fun observeMembers(): Flow<List<OrgMember>> =
        observeCollection<OrgMember>(
            collection = "members",
            postSort = { list -> list.sortedBy { it.name } }
        )

    fun observeVolunteers(): Flow<List<Volunteer>> =
        observeCollection<Volunteer>(
            collection = "volunteers",
            postSort = { list -> list.sortedBy { it.name } }
        )

    fun observeMyContributions(uid: String): Flow<List<MemberContribution>> =
        observeCollection<MemberContribution>(
            collection = "contributions",
            queryBuilder = { it.whereEqualTo("memberUid", uid) },
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeAllContributions(): Flow<List<MemberContribution>> =
        observeCollection<MemberContribution>(
            collection = "contributions",
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeDonations(): Flow<List<DonationRecord>> =
        observeCollection<DonationRecord>(
            collection = "donations",
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeExpenses(): Flow<List<ExpenseRecord>> =
        observeCollection<ExpenseRecord>(
            collection = "expenses",
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeVolunteerLogs(): Flow<List<VolunteerLog>> =
        observeCollection<VolunteerLog>(
            collection = "volunteer_logs",
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeAllJoinApplications(): Flow<List<JoinApplication>> =
        observeCollection<JoinApplication>(
            collection = "join_applications",
            postSort = { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        )

    fun observeBeneficiaries(): Flow<List<Beneficiary>> =
        observeCollection<Beneficiary>(
            collection = "beneficiaries",
            postSort = { list -> list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) } }
        )

    // --- SUPER ADMIN & ADMIN MANAGEMENT ---

    suspend fun updateUserRoleAndPermissions(
        targetUid: String,
        role: String,
        permissions: List<String>,
        status: String,
        position: String
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUid()
            require(targetUid != AppConstants.SUPER_ADMIN_UID || role == AppConstants.ROLE_SUPER_ADMIN) {
                "সুপার অ্যাডমিনের রোল পরিবর্তন করা যাবে না।"
            }
            val safeRole = if (targetUid == AppConstants.SUPER_ADMIN_UID) AppConstants.ROLE_SUPER_ADMIN
            else if (role == AppConstants.ROLE_ADMIN) AppConstants.ROLE_ADMIN else AppConstants.ROLE_MEMBER
            val safePerms = if (safeRole == AppConstants.ROLE_MEMBER) emptyList() else permissions
            db.document(path).update(
                mapOf(
                    "role" to safeRole,
                    "permissions" to safePerms,
                    "status" to status,
                    "position" to position.trim(),
                    "updatedAt" to serverTs()
                )
            ).await()
            val userSnap = runCatching { db.document(path).get().await() }.getOrNull()
            val userProfile = userSnap?.toObject(UserProfile::class.java)
            val fullDirMap = filterNonNullMap(
                "uid" to targetUid,
                "name" to (userProfile?.name?.ifBlank { "সদস্য" } ?: "সদস্য"),
                "photoURL" to userProfile?.photoURL?.trim()?.ifBlank { null },
                "position" to position.trim().ifBlank { null },
                "role" to safeRole,
                "status" to status,
                "organizationId" to (userProfile?.organizationId?.ifBlank { AppConstants.ORGANIZATION_ID } ?: AppConstants.ORGANIZATION_ID),
                "updatedAt" to serverTs()
            )
            db.collection("member_directory").document(targetUid)
                .set(fullDirMap, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SERVICE CATEGORIES CRUD ---

    suspend fun saveServiceCategory(
        serviceId: String?,
        title: String,
        titleEn: String,
        description: String,
        iconKey: String,
        active: Boolean,
        sortOrder: Long
    ): Result<Unit> {
        val isNew = serviceId.isNullOrBlank()
        val ref = if (isNew) db.collection("service_categories").document()
        else db.collection("service_categories").document(serviceId!!)
        return try {
            val uid = requireUid()
            if (isNew) {
                val payload = filterNonNullMap(
                    "title" to title.trim(),
                    "titleEn" to titleEn.trim().ifBlank { null },
                    "description" to description.trim(),
                    "iconKey" to iconKey,
                    "active" to active,
                    "sortOrder" to sortOrder,
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdBy" to uid,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                ref.set(payload).await()
            } else {
                val updates = filterNonNullMap(
                    "title" to title.trim(),
                    "titleEn" to titleEn.trim().ifBlank { null },
                    "description" to description.trim(),
                    "iconKey" to iconKey,
                    "active" to active,
                    "sortOrder" to sortOrder,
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

    suspend fun addStandardTwelveServices(): Result<Unit> {
        return try {
            val uid = requireUid()
            val batch = db.batch()
            AppConstants.STANDARD_SERVICE_TEMPLATES.forEach { tpl ->
                val ref = db.collection("service_categories").document()
                val payload = mapOf(
                    "title" to tpl.titleBn,
                    "titleEn" to tpl.titleEn,
                    "description" to tpl.description,
                    "iconKey" to tpl.iconKey,
                    "active" to true,
                    "sortOrder" to tpl.sortOrder,
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdBy" to uid,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                batch.set(ref, payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "service_categories")
            Result.failure(e)
        }
    }

    suspend fun deleteServiceCategory(serviceId: String): Result<Unit> {
        val path = "service_categories/$serviceId"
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

    // --- MEMBERS & VOLUNTEERS CRUD ---

    suspend fun saveOrgMember(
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
        linkedUid: String = ""
    ): Result<Unit> {
        val isNew = memberId.isNullOrBlank()
        val ref = if (isNew) db.collection("members").document()
        else db.collection("members").document(memberId!!)
        return try {
            val uid = requireUid()
            if (isNew) {
                val payload = filterNonNullMap(
                    "name" to name.trim(),
                    "photoURL" to photoURL.trim().ifBlank { null },
                    "phone" to phone.trim(),
                    "email" to email.trim().ifBlank { null },
                    "bloodGroup" to bloodGroup.trim(),
                    "position" to position.trim(),
                    "joiningDate" to joiningDate.trim().ifBlank { null },
                    "address" to address.trim().ifBlank { null },
                    "status" to status,
                    "linkedUid" to linkedUid.trim().ifBlank { null },
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdBy" to uid,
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
                    "name" to name.trim(),
                    "photoURL" to photoURL.trim().ifBlank { null },
                    "phone" to phone.trim(),
                    "email" to email.trim().ifBlank { null },
                    "bloodGroup" to bloodGroup.trim(),
                    "position" to position.trim(),
                    "joiningDate" to joiningDate.trim().ifBlank { null },
                    "address" to address.trim().ifBlank { null },
                    "status" to status,
                    "linkedUid" to linkedUid.trim().ifBlank { null },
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

    suspend fun deleteOrgMember(memberId: String): Result<Unit> {
        val path = "members/$memberId"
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

    suspend fun saveVolunteer(
        volunteerId: String?,
        name: String,
        photoURL: String,
        phone: String,
        skills: String,
        availability: String,
        bloodGroup: String,
        joiningDate: String,
        address: String,
        status: String
    ): Result<Unit> {
        val isNew = volunteerId.isNullOrBlank()
        val ref = if (isNew) db.collection("volunteers").document()
        else db.collection("volunteers").document(volunteerId!!)
        return try {
            val uid = requireUid()
            if (isNew) {
                val payload = filterNonNullMap(
                    "name" to name.trim(),
                    "photoURL" to photoURL.trim().ifBlank { null },
                    "phone" to phone.trim(),
                    "skills" to skills.trim(),
                    "availability" to availability.trim(),
                    "bloodGroup" to bloodGroup.trim(),
                    "joiningDate" to joiningDate.trim().ifBlank { null },
                    "address" to address.trim().ifBlank { null },
                    "status" to status,
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdBy" to uid,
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
                    "name" to name.trim(),
                    "photoURL" to photoURL.trim().ifBlank { null },
                    "phone" to phone.trim(),
                    "skills" to skills.trim(),
                    "availability" to availability.trim(),
                    "bloodGroup" to bloodGroup.trim(),
                    "joiningDate" to joiningDate.trim().ifBlank { null },
                    "address" to address.trim().ifBlank { null },
                    "status" to status,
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

    suspend fun deleteVolunteer(volunteerId: String): Result<Unit> {
        val path = "volunteers/$volunteerId"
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

    // --- ACTIVITIES CRUD ---

    suspend fun saveActivity(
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
        status: String
    ): Result<Unit> {
        val isNew = activityId.isNullOrBlank()
        val ref = if (isNew) db.collection("activities").document()
        else db.collection("activities").document(activityId!!)
        val cleanGallery = galleryUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(12)
        return try {
            val uid = requireUid()
            if (isNew) {
                val payload = filterNonNullMap(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "category" to category.trim(),
                    "imageUrl" to imageUrl.trim().ifBlank { null },
                    "galleryUrls" to cleanGallery,
                    "date" to date.trim(),
                    "location" to location.trim(),
                    "participants" to participants,
                    "beneficiaries" to beneficiaries,
                    "budget" to budget,
                    "status" to status,
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdBy" to uid,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                try {
                    ref.set(payload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                        (imageUrl.trim().startsWith("data:image/") || cleanGallery.any { it.startsWith("data:image/") })
                    ) {
                        val shortCover = com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(imageUrl)
                        val shortGallery = cleanGallery.map { com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(it) }.filter { it.isNotBlank() }
                        val fb = payload.toMutableMap().apply {
                            if (shortCover.isNotBlank()) put("imageUrl", shortCover) else remove("imageUrl")
                            put("galleryUrls", shortGallery)
                        }
                        ref.set(fb).await()
                    } else throw e
                }
                orgRepo.createNotification(
                    targetUid = "all_members",
                    senderUid = uid,
                    title = "নতুন মানবিক কার্যক্রম: $title",
                    body = "$category — $location ($date)",
                    type = "service_update",
                    referenceId = ref.id
                )
            } else {
                val updates = filterNonNullMap(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "category" to category.trim(),
                    "imageUrl" to imageUrl.trim(),
                    "galleryUrls" to cleanGallery,
                    "date" to date.trim(),
                    "location" to location.trim(),
                    "participants" to participants,
                    "beneficiaries" to beneficiaries,
                    "budget" to budget,
                    "status" to status,
                    "updatedAt" to serverTs()
                )
                try {
                    ref.update(updates).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                        (imageUrl.trim().startsWith("data:image/") || cleanGallery.any { it.startsWith("data:image/") })
                    ) {
                        val shortCover = com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(imageUrl)
                        val shortGallery = cleanGallery.map { com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(it) }.filter { it.isNotBlank() }
                        val fb = updates.toMutableMap().apply {
                            put("imageUrl", shortCover)
                            put("galleryUrls", shortGallery)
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

    suspend fun deleteActivity(activityId: String): Result<Unit> {
        val path = "activities/$activityId"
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

    // --- FINANCE CRUD ---

    suspend fun addContribution(
        memberUid: String,
        memberName: String,
        expectedAmount: Double,
        paidAmount: Double,
        month: String,
        paymentDate: String,
        paymentMethod: String
    ): Result<Unit> {
        val ref = db.collection("contributions").document()
        return try {
            val uid = requireUid()
            val dueAmount = (expectedAmount - paidAmount).coerceAtLeast(0.0)
            val payload = filterNonNullMap(
                "memberUid" to memberUid.trim().ifBlank { null },
                "memberName" to memberName.trim(),
                "expectedAmount" to expectedAmount,
                "paidAmount" to paidAmount,
                "dueAmount" to dueAmount,
                "month" to month.trim(),
                "paymentDate" to paymentDate.trim(),
                "paymentMethod" to paymentMethod.trim(),
                "organizationId" to AppConstants.ORGANIZATION_ID,
                "createdBy" to uid,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            ref.set(payload).await()
            if (memberUid.isNotBlank()) {
                orgRepo.createNotification(
                    targetUid = memberUid,
                    senderUid = uid,
                    title = "সদস্য চাঁদা আপডেট ($month)",
                    body = "পরিশোধিত: ৳${paidAmount.toInt()}, বকেয়া: ৳${dueAmount.toInt()}",
                    type = "payment_update",
                    referenceId = ref.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteContribution(id: String): Result<Unit> {
        val path = "contributions/$id"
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

    suspend fun addDonation(
        donorName: String,
        amount: Double,
        purpose: String,
        donationDate: String,
        paymentMethod: String
    ): Result<Unit> {
        val ref = db.collection("donations").document()
        return try {
            val uid = requireUid()
            val payload = mapOf(
                "donorName" to donorName.trim(),
                "amount" to amount,
                "purpose" to purpose.trim(),
                "donationDate" to donationDate.trim(),
                "paymentMethod" to paymentMethod.trim(),
                "organizationId" to AppConstants.ORGANIZATION_ID,
                "createdBy" to uid,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDonation(id: String): Result<Unit> {
        val path = "donations/$id"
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

    suspend fun addExpense(
        title: String,
        category: String,
        amount: Double,
        expenseDate: String,
        paidTo: String
    ): Result<Unit> {
        val ref = db.collection("expenses").document()
        return try {
            val uid = requireUid()
            val payload = filterNonNullMap(
                "title" to title.trim(),
                "category" to category.trim(),
                "amount" to amount,
                "expenseDate" to expenseDate.trim(),
                "paidTo" to paidTo.trim().ifBlank { null },
                "organizationId" to AppConstants.ORGANIZATION_ID,
                "createdBy" to uid,
                "createdAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(id: String): Result<Unit> {
        val path = "expenses/$id"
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

    // --- NOTICES CRUD ---

    suspend fun saveNotice(
        noticeId: String?,
        title: String,
        body: String,
        type: String,
        eventDate: String,
        location: String,
        imageUrl: String,
        pinned: Boolean,
        authorName: String
    ): Result<Unit> {
        val isNew = noticeId.isNullOrBlank()
        val ref = if (isNew) db.collection("notices").document()
        else db.collection("notices").document(noticeId!!)
        return try {
            val uid = requireUid()
            if (isNew) {
                val payload = filterNonNullMap(
                    "title" to title.trim(),
                    "body" to body.trim(),
                    "type" to type,
                    "eventDate" to eventDate.trim().ifBlank { null },
                    "location" to location.trim().ifBlank { null },
                    "imageUrl" to imageUrl.trim().ifBlank { null },
                    "pinned" to pinned,
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdBy" to uid,
                    "authorName" to authorName.trim(),
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                try {
                    ref.set(payload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && imageUrl.trim().startsWith("data:image/")) {
                        val shortImg = com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(imageUrl)
                        val fb = payload.toMutableMap().apply {
                            if (shortImg.isNotBlank()) put("imageUrl", shortImg) else remove("imageUrl")
                        }
                        ref.set(fb).await()
                    } else throw e
                }
                val notifType = when (type) {
                    "event", "meeting" -> "event"
                    "announcement" -> "announcement"
                    else -> "notice"
                }
                orgRepo.createNotification(
                    targetUid = "all_members",
                    senderUid = uid,
                    title = title.trim(),
                    body = body.trim().take(180),
                    type = notifType,
                    referenceId = ref.id
                )
            } else {
                val updates = filterNonNullMap(
                    "title" to title.trim(),
                    "body" to body.trim(),
                    "type" to type,
                    "eventDate" to eventDate.trim().ifBlank { null },
                    "location" to location.trim().ifBlank { null },
                    "imageUrl" to imageUrl.trim().ifBlank { null },
                    "pinned" to pinned,
                    "updatedAt" to serverTs()
                )
                try {
                    ref.update(updates).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && imageUrl.trim().startsWith("data:image/")) {
                        val shortImg = com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(imageUrl)
                        val fb = updates.toMutableMap().apply {
                            if (shortImg.isNotBlank()) put("imageUrl", shortImg) else remove("imageUrl")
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

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val path = "notices/$noticeId"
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

    // --- ORGANIZATION SETTINGS (POSITIONS & MEDIA UPLOAD HOST) ---

    suspend fun saveOrgConfig(config: OrganizationConfig): Result<Unit> {
        val path = "organizations/${AppConstants.ORGANIZATION_ID}"
        return try {
            requireUid()
            val payload = filterNonNullMap(
                "name" to config.name.trim().ifBlank { AppConstants.ORGANIZATION_NAME },
                "tagline" to config.tagline.trim().ifBlank { AppConstants.TAGLINE },
                "positions" to config.positions.filter { it.isNotBlank() }.take(40),
                "imageUploadMode" to config.imageUploadMode,
                "cloudinaryCloudName" to config.cloudinaryCloudName.trim().ifBlank { null },
                "cloudinaryUploadPreset" to config.cloudinaryUploadPreset.trim().ifBlank { null },
                "customUploadUrl" to config.customUploadUrl.trim().ifBlank { null },
                "updatedAt" to serverTs()
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- HELPLINES, VOLUNTEER ATTENDANCE, JOIN APPLICATIONS, PAYMENT REMINDERS ---

    suspend fun saveHelpline(
        helplineId: String?,
        title: String,
        category: String,
        phone: String,
        area: String,
        availableHours: String
    ): Result<Unit> {
        val isNew = helplineId.isNullOrBlank()
        val ref = if (isNew) db.collection("emergency_helplines").document()
        else db.collection("emergency_helplines").document(helplineId!!)
        return try {
            val uid = requireUid()
            if (isNew) {
                val payload = filterNonNullMap(
                    "title" to title.trim(),
                    "category" to category,
                    "phone" to phone.trim(),
                    "area" to area.trim().ifBlank { null },
                    "availableHours" to availableHours.trim().ifBlank { null },
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdBy" to uid,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                ref.set(payload).await()
            } else {
                val updates = filterNonNullMap(
                    "title" to title.trim(),
                    "category" to category,
                    "phone" to phone.trim(),
                    "area" to area.trim().ifBlank { null },
                    "availableHours" to availableHours.trim().ifBlank { null },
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

    suspend fun deleteHelpline(helplineId: String): Result<Unit> {
        val path = "emergency_helplines/$helplineId"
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

    suspend fun logVolunteerAttendance(
        volunteer: Volunteer,
        activityTitle: String,
        date: String,
        hours: Long,
        remarks: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val logRef = db.collection("volunteer_logs").document()
            val volRef = db.collection("volunteers").document(volunteer.id)
            val logPayload = filterNonNullMap(
                "volunteerId" to volunteer.id,
                "volunteerName" to volunteer.name,
                "activityTitle" to activityTitle.trim(),
                "date" to date.trim(),
                "hours" to hours.coerceIn(1L, 200L),
                "remarks" to remarks.trim().ifBlank { null },
                "organizationId" to AppConstants.ORGANIZATION_ID,
                "createdBy" to uid,
                "createdAt" to serverTs()
            )
            logRef.set(logPayload).await()

            val newEvents = volunteer.eventsParticipated + 1L
            val newHours = volunteer.totalHours + hours.coerceIn(1L, 200L)
            val newBadge = when {
                newHours >= 100L -> "স্বর্ণপদক স্বেচ্ছাসেবক"
                newHours >= 50L -> "অগ্রণী স্বেচ্ছাসেবক"
                newHours >= 20L -> "নিবেদিত স্বেচ্ছাসেবক"
                else -> "সক্রিয় স্বেচ্ছাসেবক"
            }
            volRef.update(
                mapOf(
                    "eventsParticipated" to newEvents,
                    "totalHours" to newHours,
                    "badgeLevel" to newBadge,
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "volunteer_logs")
            Result.failure(e)
        }
    }

    suspend fun processJoinApplication(
        app: JoinApplication,
        approve: Boolean,
        approvedType: String = app.applyType,
        assignedPosition: String = ""
    ): Result<Unit> {
        val path = "join_applications/${app.id}"
        return try {
            val uid = requireUid()
            val newStatus = if (approve) "approved" else "rejected"
            val finalType = if (approvedType == "member") "member" else "volunteer"
            val finalPosition = assignedPosition.trim().ifBlank {
                if (finalType == "member") "কার্যকরী সদস্য" else "সক্রিয় স্বেচ্ছাসেবক"
            }

            db.document(path).update(
                mapOf(
                    "applyType" to finalType,
                    "status" to newStatus,
                    "updatedAt" to serverTs()
                )
            ).await()

            if (approve) {
                val applicantProfile = if (app.applicantUid.isNotBlank()) {
                    runCatching {
                        db.collection("users").document(app.applicantUid).get().await()
                            .toObject(UserProfile::class.java)
                    }.getOrNull()
                } else null
                val applicantPhoto = applicantProfile?.photoURL?.trim().orEmpty()
                val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    .format(java.util.Date())
                if (finalType == "member") {
                    val memberRes = saveOrgMember(
                        memberId = null,
                        name = app.applicantName,
                        photoURL = applicantPhoto,
                        phone = app.phone,
                        email = app.email,
                        bloodGroup = app.bloodGroup.ifBlank { "O+" },
                        position = finalPosition,
                        joiningDate = today,
                        address = app.address,
                        status = AppConstants.STATUS_ACTIVE,
                        linkedUid = app.applicantUid
                    )
                    if (memberRes.isFailure) return memberRes
                } else {
                    val ref = db.collection("volunteers").document()
                    val payload = filterNonNullMap(
                        "name" to app.applicantName.trim(),
                        "photoURL" to applicantPhoto.ifBlank { null },
                        "phone" to app.phone.trim(),
                        "skills" to app.skills.ifBlank { "মানবিক সহায়তা" },
                        "availability" to app.availability.ifBlank { "প্রয়োজনে সর্বদা প্রস্তুত" },
                        "bloodGroup" to app.bloodGroup.ifBlank { "O+" },
                        "joiningDate" to today,
                        "dateOfBirth" to app.dateOfBirth.ifBlank { applicantProfile?.dateOfBirth.orEmpty() }.ifBlank { null },
                        "address" to app.address.trim().ifBlank { null },
                        "status" to AppConstants.STATUS_ACTIVE,
                        "linkedUid" to app.applicantUid.ifBlank { null },
                        "badgeLevel" to finalPosition,
                        "organizationId" to AppConstants.ORGANIZATION_ID,
                        "createdBy" to uid,
                        "createdAt" to serverTs(),
                        "updatedAt" to serverTs()
                    )
                    ref.set(payload).await()
                }

                if (app.applicantUid.isNotBlank() && app.applicantUid != AppConstants.SUPER_ADMIN_UID) {
                    runCatching {
                        db.collection("users").document(app.applicantUid).update(
                            mapOf(
                                "status" to AppConstants.STATUS_ACTIVE,
                                "position" to finalPosition,
                                "updatedAt" to serverTs()
                            )
                        ).await()
                        val fullDirMap = filterNonNullMap(
                            "uid" to app.applicantUid,
                            "name" to (applicantProfile?.name?.ifBlank { app.applicantName } ?: app.applicantName.trim()),
                            "photoURL" to applicantPhoto.ifBlank { null },
                            "position" to finalPosition,
                            "role" to (applicantProfile?.role?.ifBlank { AppConstants.ROLE_MEMBER } ?: AppConstants.ROLE_MEMBER),
                            "status" to AppConstants.STATUS_ACTIVE,
                            "organizationId" to (applicantProfile?.organizationId?.ifBlank { AppConstants.ORGANIZATION_ID } ?: AppConstants.ORGANIZATION_ID),
                            "updatedAt" to serverTs()
                        )
                        db.collection("member_directory").document(app.applicantUid)
                            .set(fullDirMap, SetOptions.merge()).await()
                    }
                }
            }

            if (app.applicantUid.isNotBlank()) {
                val roleLabel = if (finalType == "member") "সাংগঠনিক সদস্য" else "স্বেচ্ছাসেবক"
                orgRepo.createNotification(
                    targetUid = app.applicantUid,
                    senderUid = uid,
                    title = "$roleLabel আবেদনের সিদ্ধান্ত",
                    body = if (approve) "অভিনন্দন! আপনি '$finalPosition' হিসেবে অনুমোদিত হয়েছেন। আপনার প্রোফাইলে অফিসিয়াল স্মার্ট আইডি কার্ড সক্রিয় হয়েছে।"
                    else "দুঃখিত, আপনার $roleLabel আবেদনটি এই মুহূর্তে গ্রহণ করা সম্ভব হয়নি।",
                    type = "announcement",
                    referenceId = app.id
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

    suspend fun sendPaymentReminderNotification(contribution: MemberContribution): Result<Unit> {
        return try {
            val uid = requireUid()
            if (contribution.memberUid.isBlank()) {
                return Result.failure(IllegalStateException("এই চাঁদার রেকর্ডে কোনো নিবন্ধিত সদস্য যুক্ত নেই।"))
            }
            orgRepo.createNotification(
                targetUid = contribution.memberUid,
                senderUid = uid,
                title = "বকেয়া চাঁদার স্মরণবার্তা (${contribution.month})",
                body = "${contribution.memberName}, আপনার ${contribution.month} মাসের বকেয়া চাঁদা ৳${contribution.dueAmount.toInt()} অনুগ্রহ করে পরিশোধ করুন।",
                type = "payment_update",
                referenceId = contribution.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    // --- BENEFICIARIES & DUPLICATE CHECK ---

    private fun normalizePhoneKey(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.length >= 6) digits else phone.trim().lowercase()
    }

    private fun normalizeNidKey(nid: String): String =
        nid.trim().replace(" ", "").lowercase()

    suspend fun saveBeneficiary(
        beneficiaryId: String?,
        name: String,
        phone: String,
        nidOrId: String,
        area: String,
        familyMembers: Long,
        aidType: String,
        lastAidDate: String,
        notes: String
    ): Result<Unit> {
        val isNew = beneficiaryId.isNullOrBlank()
        val ref = if (isNew) db.collection("beneficiaries").document()
        else db.collection("beneficiaries").document(beneficiaryId!!)
        return try {
            val uid = requireUid()
            val cleanPhoneKey = normalizePhoneKey(phone)
            val cleanNidKey = normalizeNidKey(nidOrId)
            val existingSnap = db.collection("beneficiaries")
                .whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
                .get()
                .await()
            val existingList = existingSnap.toObjects(
                Beneficiary::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val duplicate = existingList.firstOrNull { item ->
                if (!isNew && item.id == beneficiaryId) return@firstOrNull false
                val phoneMatch = cleanPhoneKey.isNotBlank() && normalizePhoneKey(item.phone) == cleanPhoneKey
                val nidMatch = cleanNidKey.isNotBlank() && normalizeNidKey(item.nidOrId) == cleanNidKey
                phoneMatch || nidMatch
            }
            if (duplicate != null) {
                return Result.failure(
                    IllegalStateException(
                        "ডুপ্লিকেট শনাক্ত হয়েছে: ${duplicate.name} (${duplicate.phone}) পূর্বেই ${duplicate.aidCount} বার সহায়তা পেয়েছেন।"
                    )
                )
            }

            if (isNew) {
                val payload = filterNonNullMap(
                    "name" to name.trim(),
                    "phone" to phone.trim(),
                    "nidOrId" to nidOrId.trim().ifBlank { null },
                    "area" to area.trim(),
                    "familyMembers" to familyMembers.coerceIn(1L, 30L),
                    "aidType" to aidType.trim(),
                    "lastAidDate" to lastAidDate.trim(),
                    "aidCount" to 1L,
                    "notes" to notes.trim().ifBlank { null },
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdBy" to uid,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                ref.set(payload).await()
            } else {
                val updates = filterNonNullMap(
                    "name" to name.trim(),
                    "phone" to phone.trim(),
                    "nidOrId" to nidOrId.trim().ifBlank { null },
                    "area" to area.trim(),
                    "familyMembers" to familyMembers.coerceIn(1L, 30L),
                    "aidType" to aidType.trim(),
                    "lastAidDate" to lastAidDate.trim(),
                    "notes" to notes.trim().ifBlank { null },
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

    suspend fun recordRepeatBeneficiaryAid(
        beneficiary: Beneficiary,
        aidType: String,
        date: String
    ): Result<Unit> {
        val path = "beneficiaries/${beneficiary.id}"
        return try {
            requireUid()
            val newCount = (beneficiary.aidCount + 1L).coerceIn(1L, 1000L)
            db.document(path).update(
                mapOf(
                    "aidType" to aidType.trim().ifBlank { beneficiary.aidType },
                    "lastAidDate" to date.trim().ifBlank { beneficiary.lastAidDate },
                    "aidCount" to newCount,
                    "updatedAt" to serverTs()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBeneficiary(beneficiaryId: String): Result<Unit> {
        val path = "beneficiaries/$beneficiaryId"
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
