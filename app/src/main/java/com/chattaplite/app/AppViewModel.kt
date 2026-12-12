package com.chattaplite.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chattaplite.app.data.ChatMessage
import com.chattaplite.app.data.ChatRepository
import com.chattaplite.app.data.Contact
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel : ViewModel() {
    private val repo = ChatRepository()

    val isLoggedIn: StateFlow<Boolean> = repo.isLoggedIn
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val friends: StateFlow<List<Contact>> = repo.friends
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingRequests: StateFlow<List<Contact>> = repo.pendingRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeContact = MutableStateFlow<Contact?>(null)
    val activeContact: StateFlow<Contact?> = _activeContact.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<ChatMessage>> = _activeContact
        .flatMapLatest { contact ->
            if (contact == null) flowOf(emptyList())
            else repo.messagesFor(contact.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myUid: String? get() = repo.myUid()

    fun onGoogleSignedIn(name: String, email: String) {
        viewModelScope.launch {
            repo.ensureUserProfile(name, email)
        }
    }

    fun openConversation(contact: Contact) {
        _activeContact.value = contact
        viewModelScope.launch {
            repo.clearUnread(contact.uid)
        }
    }

    fun closeConversation() {
        _activeContact.value = null
    }

    fun sendMessage(content: String) {
        val contact = _activeContact.value ?: return
        viewModelScope.launch {
            repo.sendMessage(contact.uid, content)
        }
    }

    fun acceptFriend(contactId: String) {
        viewModelScope.launch {
            repo.acceptFriend(contactId)
        }
    }

    fun declineFriend(contactId: String) {
        viewModelScope.launch {
            repo.declineFriend(contactId)
        }
    }

    fun addFriend(email: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repo.addFriendByEmail(email)
            onResult(success)
        }
    }

    fun logout() {
        repo.logout()
        _activeContact.value = null
    }

    fun loginWithEmail(email: String, pass: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            val result = repo.signInWithEmail(email, pass)
            result.onFailure { onError(it.message ?: "Đăng nhập thất bại") }
        }
    }

    fun signUpWithEmail(email: String, pass: String, name: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            val result = repo.signUpWithEmail(email, pass, name)
            result.onFailure { onError(it.message ?: "Đăng ký thất bại") }
        }
    }

    fun resetPassword(email: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val result = repo.sendPasswordReset(email)
            result.onSuccess { onSuccess() }
                .onFailure { onError(it.message ?: "Gửi yêu cầu thất bại") }
        }
    }

    fun updateUserProfile(name: String, bio: String, photoUrl: String? = null, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repo.updateUserProfile(name, bio, photoUrl)
            result.onSuccess { onComplete(true, null) }
                .onFailure { onComplete(false, it.message) }
        }
    }

    fun createGroupChat(groupName: String, memberUids: List<String>, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repo.createGroupChat(groupName, memberUids)
            result.onSuccess { onComplete(true, null) }
                .onFailure { onComplete(false, it.message) }
        }
    }

    private val _suggestedUsers = MutableStateFlow<List<Contact>>(emptyList())
    val suggestedUsers: StateFlow<List<Contact>> = _suggestedUsers.asStateFlow()

    fun loadSuggestedUsers() {
        viewModelScope.launch {
            val list = repo.getSuggestedUsers()
            _suggestedUsers.value = list
        }
    }

    fun hideChat(contactId: String) {
        viewModelScope.launch {
            repo.hideChat(contactId)
        }
    }

    fun updateGroupName(chatId: String, newName: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repo.updateGroupName(chatId, newName)
            onResult(result.isSuccess)
        }
    }

    fun updateGroupPhoto(chatId: String, photoUrl: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repo.updateGroupPhoto(chatId, photoUrl)
            onResult(result.isSuccess)
        }
    }

    fun addMembersToGroup(chatId: String, memberUids: List<String>, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repo.addMembersToGroup(chatId, memberUids)
            onResult(result.isSuccess)
        }
    }

    fun getGroupMembers(chatId: String, onResult: (List<Contact>) -> Unit) {
        viewModelScope.launch {
            val members = repo.getGroupMembers(chatId)
            onResult(members)
        }
    }
}


