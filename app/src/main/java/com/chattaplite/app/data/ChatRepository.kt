package com.chattaplite.app.data

import android.net.Uri
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ChatRepository {
    private val TAG = "ChatRepository"
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val usersCol = db.collection("users")
    private val chatsCol = db.collection("chats")
    private val messageChatIdCache = mutableMapOf<String, String>()

    fun myUid(): String? = auth.currentUser?.uid
    private fun contactsCol(uid: String) = usersCol.document(uid).collection("contacts")
    private fun makeChatId(a: String, b: String) = listOf(a, b).sorted().joinToString("_")

    val isLoggedIn: Flow<Boolean> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser != null) }
        auth.addAuthStateListener(l)
        trySend(auth.currentUser != null)
        awaitClose { auth.removeAuthStateListener(l) }
    }

    suspend fun ensureUserProfile(name: String, email: String) {
        val uid = myUid() ?: return
        try {
            val doc = usersCol.document(uid).get().await()
            if (!doc.exists()) {
                usersCol.document(uid).set(
                    mapOf("name" to name, "email" to email, "emailLower" to email.lowercase())
                ).await()
            }
        } catch (e: Exception) {
            Log.e(TAG, "ensureUserProfile error: ${e.message}", e)
        }
    }

    fun logout() = auth.signOut()

    val friends: Flow<List<Contact>> = callbackFlow {
        var reg: ListenerRegistration? = null
        val updateListeners = { uid: String? ->
            reg?.remove()
            if (uid == null) {
                trySend(emptyList())
            } else {
                reg = contactsCol(uid).whereEqualTo("isFriend", true)
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            Log.e(TAG, "friends snapshot listener error: ${error.message}")
                            trySend(emptyList())
                            return@addSnapshotListener
                        }
                        val docs = snap?.documents ?: emptyList()
                        if (docs.isEmpty()) {
                            trySend(emptyList())
                        } else {
                            val result = mutableListOf<Contact>()
                            var count = 0
                            for (doc in docs) {
                                val base = doc.toContact() ?: continue
                                if (base.isGroup) {
                                    synchronized(result) {
                                        result.removeIf { it.uid == base.uid }
                                        result.add(base)
                                        count++
                                        if (count >= docs.size) {
                                            trySend(result.distinctBy { it.uid }.toList())
                                        }
                                    }
                                } else {
                                    usersCol.document(base.uid).get().addOnSuccessListener { userDoc ->
                                        val liveName = userDoc.getString("name") ?: base.name
                                        val livePhoto = userDoc.getString("photoUrl") ?: base.photoUrl
                                        val liveContact = base.copy(name = liveName, photoUrl = livePhoto)
                                        synchronized(result) {
                                            result.removeIf { it.uid == liveContact.uid }
                                            result.add(liveContact)
                                            count++
                                            if (count >= docs.size) {
                                                trySend(result.distinctBy { it.uid }.toList())
                                            }
                                        }
                                    }.addOnFailureListener {
                                        synchronized(result) {
                                            result.removeIf { it.uid == base.uid }
                                            result.add(base)
                                            count++
                                            if (count >= docs.size) {
                                                trySend(result.distinctBy { it.uid }.toList())
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
            }
        }
        val authListener = FirebaseAuth.AuthStateListener { a ->
            updateListeners(a.currentUser?.uid)
        }
        auth.addAuthStateListener(authListener)
        updateListeners(auth.currentUser?.uid)
        awaitClose { auth.removeAuthStateListener(authListener); reg?.remove() }
    }

    val pendingRequests: Flow<List<Contact>> = callbackFlow {
        var reg: ListenerRegistration? = null
        val updateListeners = { uid: String? ->
            reg?.remove()
            if (uid == null) {
                trySend(emptyList())
            } else {
                reg = db.collection("friend_requests")
                    .whereEqualTo("receiverUid", uid)
                    .whereEqualTo("status", "pending")
                    .addSnapshotListener { snap, error ->
                        if (error != null) {
                            Log.e(TAG, "pendingRequests snapshot listener error: ${error.message}")
                            trySend(emptyList())
                            return@addSnapshotListener
                        }
                        val requests = snap?.documents?.mapNotNull { doc ->
                            val senderUid = doc.getString("senderUid") ?: return@mapNotNull null
                            val senderName = doc.getString("senderName") ?: "Người dùng"
                            val senderEmail = doc.getString("senderEmail") ?: ""
                            val senderPhoto = doc.getString("senderPhotoUrl")
                            Contact(
                                uid = senderUid,
                                name = senderName,
                                email = senderEmail,
                                photoUrl = senderPhoto,
                                isIncomingRequest = true
                            )
                        } ?: emptyList()
                        trySend(requests)
                    }
            }
        }
        val authListener = FirebaseAuth.AuthStateListener { a ->
            updateListeners(a.currentUser?.uid)
        }
        auth.addAuthStateListener(authListener)
        updateListeners(auth.currentUser?.uid)
        awaitClose { auth.removeAuthStateListener(authListener); reg?.remove() }
    }

    suspend fun addFriendByEmail(email: String): Boolean {
        return try {
            val uid = myUid() ?: return false
            val query = email.trim().lowercase()
            val found = usersCol.whereEqualTo("emailLower", query).limit(1).get().await()
            val targetDoc = found.documents.firstOrNull() ?: return false
            val targetUid = targetDoc.id
            if (targetUid == uid) return false

            val me = usersCol.document(uid).get().await()
            val myName = me.getString("name") ?: "Người dùng"
            val myEmail = me.getString("email") ?: ""
            val myPhoto = me.getString("photoUrl")

            val reqId = db.collection("friend_requests").document().id
            db.collection("friend_requests").document(reqId).set(
                mapOf(
                    "id" to reqId,
                    "senderUid" to uid,
                    "senderName" to myName,
                    "senderEmail" to myEmail,
                    "senderPhotoUrl" to (myPhoto ?: ""),
                    "receiverUid" to targetUid,
                    "status" to "pending",
                    "timestamp" to System.currentTimeMillis()
                )
            ).await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "addFriendByEmail error: ${e.message}", e)
            false
        }
    }

    suspend fun acceptFriend(senderUid: String) {
        try {
            val uid = myUid() ?: return
            val reqQuery = db.collection("friend_requests")
                .whereEqualTo("senderUid", senderUid)
                .whereEqualTo("receiverUid", uid)
                .whereEqualTo("status", "pending")
                .get().await()

            for (doc in reqQuery.documents) {
                doc.reference.update("status", "accepted").await()
            }

            val cid = makeChatId(uid, senderUid)
            val me = usersCol.document(uid).get().await()
            val other = usersCol.document(senderUid).get().await()

            contactsCol(uid).document(senderUid)
                .set(
                    mapOf(
                        "name" to (other.getString("name") ?: ""),
                        "email" to (other.getString("email") ?: ""),
                        "photoUrl" to (other.getString("photoUrl") ?: ""),
                        "isFriend" to true, "isPendingRequest" to false, "isIncomingRequest" to false,
                        "chatId" to cid
                    ),
                    SetOptions.merge()
                ).await()

            contactsCol(senderUid).document(uid)
                .set(
                    mapOf(
                        "name" to (me.getString("name") ?: ""),
                        "email" to (me.getString("email") ?: ""),
                        "photoUrl" to (me.getString("photoUrl") ?: ""),
                        "isFriend" to true, "isPendingRequest" to false, "isIncomingRequest" to false,
                        "chatId" to cid
                    ),
                    SetOptions.merge()
                ).await()

            val chatDoc = chatsCol.document(cid).get().await()
            if (!chatDoc.exists()) {
                chatsCol.document(cid).set(
                    mapOf("members" to listOf(uid, senderUid), "lastMessage" to "", "lastMessageTime" to System.currentTimeMillis())
                ).await()
            }
        } catch (e: Exception) {
            Log.e(TAG, "acceptFriend error: ${e.message}", e)
        }
    }

    suspend fun declineFriend(senderUid: String) {
        try {
            val uid = myUid() ?: return
            val reqQuery = db.collection("friend_requests")
                .whereEqualTo("senderUid", senderUid)
                .whereEqualTo("receiverUid", uid)
                .whereEqualTo("status", "pending")
                .get().await()

            for (doc in reqQuery.documents) {
                doc.reference.update("status", "declined").await()
            }
        } catch (e: Exception) {
            Log.e(TAG, "declineFriend error: ${e.message}", e)
        }
    }

    fun messagesFor(contactId: String): Flow<List<ChatMessage>> = callbackFlow {
        val uid = myUid()
        if (uid == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        var reg: ListenerRegistration? = null
        contactsCol(uid).document(contactId).get().addOnSuccessListener { doc ->
            val cid = doc.getString("chatId") ?: makeChatId(uid, contactId)
            reg = chatsCol.document(cid).collection("messages").orderBy("timestamp")
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        Log.e(TAG, "messagesFor snapshot listener error: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    snap?.documents?.forEach { messageChatIdCache[it.id] = cid }
                    trySend(snap?.documents?.mapNotNull { it.toMessage() } ?: emptyList())
                }
        }.addOnFailureListener {
            trySend(emptyList())
        }
        awaitClose { reg?.remove() }
    }

    suspend fun sendMessage(contactId: String, content: String) {
        try {
            val uid = myUid() ?: return
            if (content.isBlank()) return
            val me = usersCol.document(uid).get().await()
            val myName = me.getString("name") ?: "Tôi"
            val contactDoc = contactsCol(uid).document(contactId).get().await()
            val cid = contactDoc.getString("chatId") ?: makeChatId(uid, contactId)
            val isGroup = contactDoc.getBoolean("isGroup") == true

            val now = System.currentTimeMillis()
            chatsCol.document(cid).collection("messages").document().set(
                mapOf("senderId" to uid, "senderName" to myName, "content" to content, "timestamp" to now)
            ).await()
            chatsCol.document(cid).update(
                mapOf("lastMessage" to content, "lastMessageTime" to now, "lastMessageSenderId" to uid)
            ).await()

            val myPreview = "Bạn: $content"

            if (isGroup) {
                val chatDoc = chatsCol.document(cid).get().await()
                val members = chatDoc.get("members") as? List<String> ?: emptyList()
                for (mUid in members) {
                    val updates = mapOf(
                        "lastMessage" to myPreview,
                        "lastMessageTime" to now,
                        "lastMessageSenderId" to uid,
                        "isHidden" to false
                    )
                    if (mUid != uid) {
                        try {
                            usersCol.document(mUid).collection("contacts").document(cid)
                                .update(updates + mapOf("unreadCount" to FieldValue.increment(1))).await()
                        } catch (_: Exception) {}
                    } else {
                        try {
                            usersCol.document(mUid).collection("contacts").document(cid)
                                .update(updates).await()
                        } catch (_: Exception) {}
                    }
                }
            } else {
                try {
                    contactsCol(uid).document(contactId).update(
                        mapOf("lastMessage" to myPreview, "lastMessageTime" to now, "lastMessageSenderId" to uid, "isHidden" to false)
                    ).await()
                } catch (_: Exception) {}
                try {
                    usersCol.document(contactId).collection("contacts").document(uid).update(
                        mapOf("lastMessage" to content, "lastMessageTime" to now, "lastMessageSenderId" to uid, "unreadCount" to FieldValue.increment(1), "isHidden" to false)
                    ).await()
                } catch (_: Exception) {}
            }
        } catch (e: Exception) {
            Log.e(TAG, "sendMessage error: ${e.message}", e)
        }
    }

    suspend fun clearUnread(contactId: String) {
        try {
            val uid = myUid() ?: return
            contactsCol(uid).document(contactId).update("unreadCount", 0).await()
        } catch (e: Exception) {
            Log.e(TAG, "clearUnread error: ${e.message}", e)
        }
    }

    suspend fun hideChat(contactId: String) {
        try {
            val uid = myUid() ?: return
            contactsCol(uid).document(contactId).set(mapOf("isHidden" to true), SetOptions.merge()).await()
        } catch (e: Exception) {
            Log.e(TAG, "hideChat error: ${e.message}", e)
        }
    }

    fun observeIncoming(onNotify: (senderName: String, text: String, contactId: String) -> Unit): ListenerRegistration? {
        val uid = myUid() ?: return null
        return chatsCol.whereArrayContains("members", uid).addSnapshotListener { snap, error ->
            if (error != null) {
                Log.e(TAG, "observeIncoming snapshot listener error: ${error.message}")
                return@addSnapshotListener
            }
            snap?.documentChanges?.forEach { change ->
                if (change.type == DocumentChange.Type.MODIFIED) {
                    val doc = change.document
                    val senderId = doc.getString("lastMessageSenderId") ?: return@forEach
                    if (senderId == uid) return@forEach
                    usersCol.document(senderId).get().addOnSuccessListener { u ->
                        onNotify(u.getString("name") ?: "Người dùng", doc.getString("lastMessage") ?: "", senderId)
                    }
                }
            }
        }
    }

    private fun DocumentSnapshot.toContact(): Contact? {
        if (!exists()) return null
        val n = getString("name") ?: ""
        val em = getString("email") ?: ""
        return Contact(
            uid = id,
            name = if (n.isBlank()) em.substringBefore("@").ifBlank { "Người dùng" } else n,
            email = em,
            isFriend = getBoolean("isFriend") ?: false,
            isPendingRequest = getBoolean("isPendingRequest") ?: false,
            isIncomingRequest = getBoolean("isIncomingRequest") ?: false,
            chatId = getString("chatId") ?: "",
            unreadCount = (getLong("unreadCount") ?: 0L).toInt(),
            photoUrl = getString("photoUrl"),
            isGroup = getBoolean("isGroup") ?: false,
            isHidden = getBoolean("isHidden") ?: false,
            lastMessage = getString("lastMessage") ?: "",
            lastMessageTime = getLong("lastMessageTime") ?: 0L,
            lastMessageSenderId = getString("lastMessageSenderId") ?: ""
        )
    }

    private fun DocumentSnapshot.toMessage(): ChatMessage? {
        if (!exists()) return null
        return ChatMessage(
            id = id,
            senderId = getString("senderId") ?: "",
            senderName = getString("senderName") ?: "",
            content = getString("content") ?: "",
            timestamp = getLong("timestamp") ?: 0L
        )
    }

    suspend fun signInWithEmail(email: String, pass: String): Result<Unit> {
        return try {
            auth.signInWithEmailAndPassword(email, pass).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signUpWithEmail(email: String, pass: String, name: String): Result<Unit> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, pass).await()
            val user = result.user
            if (user != null) {
                usersCol.document(user.uid).set(
                    mapOf("name" to name, "email" to email, "emailLower" to email.lowercase())
                ).await()
            }
            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(name: String, bio: String, photoUrl: String? = null): Result<Unit> {
        return try {
            val uid = myUid() ?: return Result.failure(Exception("Not logged in"))
            val updates = mutableMapOf<String, Any>("name" to name, "bio" to bio)
            if (photoUrl != null) {
                updates["photoUrl"] = photoUrl
            }
            usersCol.document(uid).set(updates, SetOptions.merge()).await()

            val profileBuilder = UserProfileChangeRequest.Builder().setDisplayName(name)
            if (photoUrl != null) {
                profileBuilder.setPhotoUri(Uri.parse(photoUrl))
            }
            auth.currentUser?.updateProfile(profileBuilder.build())?.await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createGroupChat(groupName: String, memberUids: List<String>): Result<String> {
        return try {
            val uid = myUid() ?: return Result.failure(Exception("Not logged in"))
            val allMembers = (memberUids + uid).distinct()
            val chatId = chatsCol.document().id
            val me = usersCol.document(uid).get().await()
            val myName = me.getString("name") ?: "Tôi"

            chatsCol.document(chatId).set(
                mapOf(
                    "members" to allMembers,
                    "groupName" to groupName,
                    "isGroup" to true,
                    "groupAdmin" to uid,
                    "lastMessage" to "$myName đã tạo nhóm $groupName",
                    "lastMessageTime" to System.currentTimeMillis(),
                    "lastMessageSenderId" to uid
                )
            ).await()

            for (mUid in allMembers) {
                usersCol.document(mUid).collection("contacts").document(chatId).set(
                    mapOf(
                        "name" to groupName,
                        "email" to "Nhóm chat",
                        "isFriend" to true,
                        "isGroup" to true,
                        "chatId" to chatId,
                        "unreadCount" to 0
                    )
                ).await()
            }

            Result.success(chatId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateGroupName(chatId: String, newName: String): Result<Unit> {
        return try {
            val chatDoc = chatsCol.document(chatId).get().await()
            if (!chatDoc.exists()) return Result.failure(Exception("Nhóm không tồn tại"))
            chatsCol.document(chatId).update("groupName", newName).await()
            val members = chatDoc.get("members") as? List<String> ?: emptyList()
            for (mUid in members) {
                try {
                    usersCol.document(mUid).collection("contacts").document(chatId)
                        .update("name", newName).await()
                } catch (_: Exception) {}
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "updateGroupName error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun updateGroupPhoto(chatId: String, photoUrl: String): Result<Unit> {
        return try {
            val chatDoc = chatsCol.document(chatId).get().await()
            if (!chatDoc.exists()) return Result.failure(Exception("Nhóm không tồn tại"))
            chatsCol.document(chatId).update("photoUrl", photoUrl).await()
            val members = chatDoc.get("members") as? List<String> ?: emptyList()
            for (mUid in members) {
                try {
                    usersCol.document(mUid).collection("contacts").document(chatId)
                        .update("photoUrl", photoUrl).await()
                } catch (_: Exception) {}
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "updateGroupPhoto error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun addMembersToGroup(chatId: String, newMemberUids: List<String>): Result<Unit> {
        return try {
            val chatDoc = chatsCol.document(chatId).get().await()
            if (!chatDoc.exists()) return Result.failure(Exception("Nhóm không tồn tại"))
            val existingMembers = chatDoc.get("members") as? List<String> ?: emptyList()
            val updatedMembers = (existingMembers + newMemberUids).distinct()
            val groupName = chatDoc.getString("groupName") ?: "Nhóm chat"
            val groupPhoto = chatDoc.getString("photoUrl")

            chatsCol.document(chatId).update("members", updatedMembers).await()

            for (mUid in newMemberUids) {
                try {
                    usersCol.document(mUid).collection("contacts").document(chatId).set(
                        mapOf(
                            "name" to groupName,
                            "email" to "Nhóm chat",
                            "photoUrl" to (groupPhoto ?: ""),
                            "isFriend" to true,
                            "isGroup" to true,
                            "chatId" to chatId,
                            "unreadCount" to 0
                        ),
                        SetOptions.merge()
                    ).await()
                } catch (_: Exception) {}
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "addMembersToGroup error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun getGroupMembers(chatId: String): List<Contact> {
        return try {
            val chatDoc = chatsCol.document(chatId).get().await()
            if (!chatDoc.exists()) return emptyList()
            val members = chatDoc.get("members") as? List<String> ?: emptyList()
            val list = mutableListOf<Contact>()
            for (mUid in members) {
                val uDoc = usersCol.document(mUid).get().await()
                if (uDoc.exists()) {
                    val name = uDoc.getString("name") ?: "Người dùng"
                    val email = uDoc.getString("email") ?: ""
                    val photo = uDoc.getString("photoUrl")
                    list.add(Contact(uid = mUid, name = name, email = email, photoUrl = photo))
                }
            }
            list
        } catch (e: Exception) {
            Log.e(TAG, "getGroupMembers error: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getSuggestedUsers(): List<Contact> {
        return try {
            val uid = myUid() ?: return emptyList()
            val snap = usersCol.limit(20).get().await()
            val friendsSnap = contactsCol(uid).get().await()
            val friendUids = friendsSnap.documents.map { it.id }.toSet()

            snap.documents.mapNotNull { doc ->
                val targetUid = doc.id
                if (targetUid == uid || friendUids.contains(targetUid)) return@mapNotNull null
                val name = doc.getString("name") ?: "Người dùng"
                val email = doc.getString("email") ?: ""
                val photo = doc.getString("photoUrl")
                Contact(
                    uid = targetUid,
                    name = if (name.isBlank()) email.substringBefore("@").ifBlank { "Người dùng" } else name,
                    email = email,
                    photoUrl = photo
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "getSuggestedUsers error: ${e.message}", e)
            emptyList()
        }
    }
}