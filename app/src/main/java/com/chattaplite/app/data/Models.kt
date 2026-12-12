package com.chattaplite.app.data

data class Contact(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val isFriend: Boolean = false,
    val isPendingRequest: Boolean = false,
    val isIncomingRequest: Boolean = false,
    val chatId: String = "",
    val unreadCount: Int = 0,
    val photoUrl: String? = null,
    val isGroup: Boolean = false,
    val isHidden: Boolean = false,
    val lastMessage: String = "",
    val lastMessageTime: Long = 0L,
    val lastMessageSenderId: String = ""
)

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val content: String = "",
    val timestamp: Long = 0L
)
