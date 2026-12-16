package com.example.data.repository

import com.example.core.AppConstants
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.UserProfile
import com.example.data.model.filterNonNullMap
import com.example.data.model.serverTs
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AuthRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = Firebase.auth
) {
    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUid(): String? = auth.currentUser?.uid

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: return Result.failure(IllegalStateException("ব্যবহারকারী পাওয়া যায়নি।"))
            ensureUserProfileExists(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerWithEmail(
        name: String,
        email: String,
        password: String,
        phone: String,
        photoURL: String = "",
        bloodGroup: String = "",
        address: String = ""
    ): Result<UserProfile> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: return Result.failure(IllegalStateException("অ্যাকাউন্ট তৈরি হয়নি।"))
            createOrLoadProfile(
                uid = user.uid,
                name = name.trim(),
                email = email.trim(),
                phone = phone.trim(),
                photoURL = photoURL.trim(),
                bloodGroup = bloodGroup.trim(),
                address = address.trim()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfileExists(user: FirebaseUser): Result<UserProfile> {
        val docPath = "users/${user.uid}"
        return try {
            val snap = db.collection("users").document(user.uid).get().await()
            if (snap.exists()) {
                val profile = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return Result.failure(IllegalStateException("প্রোফাইল পড়া সম্ভব হয়নি।"))
                syncDirectoryEntry(profile)
                Result.success(profile)
            } else {
                createOrLoadProfile(
                    uid = user.uid,
                    name = user.displayName?.takeIf { it.isNotBlank() }
                        ?: if (user.uid == AppConstants.SUPER_ADMIN_UID) "সুপার অ্যাডমিন" else "সেবাগ্রহীতা",
                    email = user.email.orEmpty(),
                    phone = user.phoneNumber.orEmpty(),
                    photoURL = user.photoUrl?.toString().orEmpty()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    private suspend fun createOrLoadProfile(
        uid: String,
        name: String,
        email: String,
        phone: String,
        photoURL: String = "",
        bloodGroup: String = "",
        address: String = ""
    ): Result<UserProfile> {
        val docPath = "users/$uid"
        return try {
            val isSuper = uid == AppConstants.SUPER_ADMIN_UID
            val assignedRole = if (isSuper) AppConstants.ROLE_SUPER_ADMIN else AppConstants.ROLE_MEMBER
            val assignedPermissions = if (isSuper) AppConstants.ALL_PERMISSIONS.map { it.key } else emptyList()
            val defaultPosition = if (isSuper) "সুপার অ্যাডমিন" else ""

            val payload = filterNonNullMap(
                "uid" to uid,
                "name" to name.ifBlank { "ব্যবহারকারী" },
                "email" to email,
                "phone" to phone,
                "photoURL" to photoURL.ifBlank { null },
                "organizationId" to AppConstants.ORGANIZATION_ID,
                "role" to assignedRole,
                "permissions" to assignedPermissions,
                "status" to AppConstants.STATUS_ACTIVE,
                "position" to defaultPosition.ifBlank { null },
                "bloodGroup" to bloodGroup.ifBlank { null },
                "address" to address.ifBlank { null },
                "createdAt" to serverTs(),
                "updatedAt" to serverTs()
            )
            db.collection("users").document(uid).set(payload).await()
            val profile = UserProfile(
                id = uid,
                uid = uid,
                name = name.ifBlank { "ব্যবহারকারী" },
                email = email,
                phone = phone,
                photoURL = photoURL,
                organizationId = AppConstants.ORGANIZATION_ID,
                role = assignedRole,
                permissions = assignedPermissions,
                status = AppConstants.STATUS_ACTIVE,
                position = defaultPosition,
                bloodGroup = bloodGroup,
                address = address
            )
            syncDirectoryEntry(profile)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(
        name: String,
        phone: String,
        photoURL: String,
        bloodGroup: String,
        address: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("অনুগ্রহ করে প্রথমে লগইন করুন।"))
        val docPath = "users/$uid"
        return try {
            val updates = filterNonNullMap(
                "name" to name.trim(),
                "phone" to phone.trim(),
                "photoURL" to photoURL.trim().ifBlank { null },
                "bloodGroup" to bloodGroup.trim().ifBlank { null },
                "address" to address.trim().ifBlank { null },
                "updatedAt" to serverTs()
            )
            db.collection("users").document(uid).update(updates).await()
            val snap = db.collection("users").document(uid).get().await()
            snap.toObject(UserProfile::class.java)?.let { syncDirectoryEntry(it) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncDirectoryEntry(profile: UserProfile) {
        val dirPath = "member_directory/${profile.uid}"
        try {
            val dirMap = filterNonNullMap(
                "uid" to profile.uid,
                "name" to profile.name,
                "photoURL" to profile.photoURL.ifBlank { null },
                "position" to profile.position.ifBlank { null },
                "role" to profile.role,
                "status" to profile.status,
                "organizationId" to profile.organizationId,
                "updatedAt" to serverTs()
            )
            db.collection("member_directory").document(profile.uid)
                .set(dirMap, SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, dirPath)
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            auth.signOut()
        }
    }
}
