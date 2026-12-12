package com.chattaplite.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chattaplite.app.ui.ConversationScreen
import com.chattaplite.app.ui.HomeScreen
import com.chattaplite.app.ui.LoginScreen

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.ui.graphics.Color.White
                ) {
                    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
                    val friends by viewModel.friends.collectAsStateWithLifecycle()
                    val pending by viewModel.pendingRequests.collectAsStateWithLifecycle()
                    val activeContact by viewModel.activeContact.collectAsStateWithLifecycle()
                    val messages by viewModel.messages.collectAsStateWithLifecycle()
                    val suggestedUsers by viewModel.suggestedUsers.collectAsStateWithLifecycle()

                    androidx.compose.runtime.LaunchedEffect(isLoggedIn) {
                        if (isLoggedIn) {
                            viewModel.loadSuggestedUsers()
                        }
                    }

                    when {
                        !isLoggedIn -> LoginScreen(
                            onLogin = { email, pass, onError -> viewModel.loginWithEmail(email, pass, onError) },
                            onSignUp = { email, pass, name, onError -> viewModel.signUpWithEmail(email, pass, name, onError) },
                            onResetPassword = { email, onSuccess, onError -> viewModel.resetPassword(email, onSuccess, onError) },
                            onGoogleSignedIn = { name, email -> viewModel.onGoogleSignedIn(name, email) }
                        )
                        activeContact != null -> ConversationScreen(
                            contact = activeContact!!,
                            messages = messages,
                            myUid = viewModel.myUid,
                            friends = friends,
                            onBack = { viewModel.closeConversation() },
                            onSend = { viewModel.sendMessage(it) },
                            onUpdateGroupName = { chatId, newName, cb -> viewModel.updateGroupName(chatId, newName, cb) },
                            onUpdateGroupPhoto = { chatId, photoUrl, cb -> viewModel.updateGroupPhoto(chatId, photoUrl, cb) },
                            onAddMembersToGroup = { chatId, memberUids, cb -> viewModel.addMembersToGroup(chatId, memberUids, cb) },
                            onFetchGroupMembers = { chatId, cb -> viewModel.getGroupMembers(chatId, cb) }
                        )
                        else -> HomeScreen(
                            friends = friends,
                            pendingRequests = pending,
                            suggestedUsers = suggestedUsers,
                            onOpenContact = { viewModel.openConversation(it) },
                            onAccept = { viewModel.acceptFriend(it) },
                            onDecline = { viewModel.declineFriend(it) },
                            onAddFriend = { email, cb ->
                                viewModel.addFriend(email) { success ->
                                    cb(success)
                                    if (success) viewModel.loadSuggestedUsers()
                                }
                            },
                            onUpdateProfile = { name, bio, photoUrl, cb -> viewModel.updateUserProfile(name, bio, photoUrl, cb) },
                            onCreateGroup = { name, uids, cb -> viewModel.createGroupChat(name, uids, cb) },
                            onHideChat = { viewModel.hideChat(it) },
                            onLogout = { viewModel.logout() }
                        )
                    }
                }
            }
        }
    }
}