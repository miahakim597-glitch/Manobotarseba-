package com.example.data.repository

import com.example.core.AppConstants
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MemberDirectoryEntry
import com.example.data.model.filterNonNullMap
import com.example.data.model.serverTs
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

class MessagingRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = Firebase.auth,
    private val orgRepo: OrganizationRepository = OrganizationRepository(db, auth)
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")

    fun conversationIdFor(uidA: String, uidB: String): String =
        listOf(uidA, uidB).sorted().joinToString("_")

    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("conversations")
                .whereEqualTo("organizationId", AppConstants.ORGANIZATION_ID)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exToLog = fsError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.LIST, "conversations")
                    }
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessage>> = flow {
        require(conversationId.isNotBlank() && uid.isNotBlank())
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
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

    suspend fun getOrCreateConversation(
        selfUid: String,
        selfName: String,
        selfPhoto: String,
        other: MemberDirectoryEntry
    ): Result<String> {
        val convId = conversationIdFor(selfUid, other.uid)
        val path = "conversations/$convId"
        return try {
            val uid = requireUid()
            check(uid == selfUid)
            val docRef = db.document(path)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val participants = listOf(selfUid, other.uid).sorted()
                val names = mapOf(selfUid to selfName, other.uid to other.name)
                val photos = mapOf(selfUid to selfPhoto, other.uid to other.photoURL)
                val payload = mapOf(
                    "participantUids" to participants,
                    "participantNames" to names,
                    "participantPhotos" to photos,
                    "lastMessage" to "",
                    "lastSenderUid" to selfUid,
                    "organizationId" to AppConstants.ORGANIZATION_ID,
                    "createdAt" to serverTs(),
                    "updatedAt" to serverTs()
                )
                docRef.set(payload).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        participantUids: List<String>,
        senderName: String,
        text: String,
        imageUrl: String
    ): Result<Unit> {
        val convPath = "conversations/$conversationId"
        return try {
            val uid = requireUid()
            require(text.isNotBlank() || imageUrl.isNotBlank()) { "বার্তা বা ছবি যুক্ত করুন।" }
            val msgRef = db.collection("conversations").document(conversationId)
                .collection("messages").document()
            val msgPayload = filterNonNullMap(
                "senderUid" to uid,
                "senderName" to senderName,
                "participantUids" to participantUids,
                "text" to text.trim().ifBlank { null },
                "imageUrl" to imageUrl.trim().ifBlank { null },
                "seen" to false,
                "createdAt" to serverTs()
            )
            try {
                msgRef.set(msgPayload).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && imageUrl.trim().startsWith("data:image/")) {
                    val shortImg = com.example.data.media.AppMediaContextHolder.toShortPersistentUrlIfPossible(imageUrl)
                    val fb = msgPayload.toMutableMap().apply {
                        if (shortImg.isNotBlank()) put("imageUrl", shortImg) else remove("imageUrl")
                    }
                    msgRef.set(fb).await()
                } else throw e
            }

            val summaryText = when {
                text.isNotBlank() -> text.trim().take(120)
                else -> "ছবি পাঠিয়েছেন"
            }
            db.document(convPath).update(
                mapOf(
                    "lastMessage" to summaryText,
                    "lastSenderUid" to uid,
                    "updatedAt" to serverTs()
                )
            ).await()

            val recipientUid = participantUids.firstOrNull { it != uid }
            if (!recipientUid.isNullOrBlank()) {
                orgRepo.createNotification(
                    targetUid = recipientUid,
                    senderUid = uid,
                    title = "$senderName নতুন বার্তা পাঠিয়েছেন",
                    body = summaryText,
                    type = "message",
                    referenceId = conversationId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, convPath)
            Result.failure(e)
        }
    }

    suspend fun markMessagesSeen(conversationId: String, messages: List<ChatMessage>, myUid: String) {
        val unseen = messages.filter { it.senderUid != myUid && !it.seen && it.id.isNotBlank() }
        if (unseen.isEmpty()) return
        try {
            val batch = db.batch()
            unseen.take(50).forEach { msg ->
                val ref = db.collection("conversations").document(conversationId)
                    .collection("messages").document(msg.id)
                batch.update(ref, "seen", true)
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages")
        }
    }
}
