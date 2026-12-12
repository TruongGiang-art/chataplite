package com.chattaplite.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chattaplite.app.data.Contact
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    friends: List<Contact>,
    pendingRequests: List<Contact>,
    suggestedUsers: List<Contact> = emptyList(),
    onOpenContact: (Contact) -> Unit,
    onAccept: (String) -> Unit,
    onDecline: (String) -> Unit,
    onAddFriend: (String, (Boolean) -> Unit) -> Unit,
    onUpdateProfile: (String, String, String?, (Boolean, String?) -> Unit) -> Unit,
    onCreateGroup: (String, List<String>, (Boolean, String?) -> Unit) -> Unit,
    onHideChat: (String) -> Unit,
    onLogout: () -> Unit
) {
    var currentTab by remember { mutableStateOf("chats") } // "chats", "people", "notifications", "profile"
    var showAddDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var chatFilter by remember { mutableStateOf("all") } // "all", "unread", "groups"

    val currentUser = FirebaseAuth.getInstance().currentUser
    var myName by remember { mutableStateOf(currentUser?.displayName ?: "Người dùng") }
    var myEmail by remember { mutableStateOf(currentUser?.email ?: "") }
    var myBio by remember { mutableStateOf("Chào mừng đến với ChatApp!") }
    var myAvatarUrl by remember { mutableStateOf(currentUser?.photoUrl?.toString()) }

    LaunchedEffect(currentUser?.uid) {
        val uid = currentUser?.uid
        if (uid != null) {
            FirebaseFirestore.getInstance().collection("users").document(uid)
                .get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        myName = doc.getString("name") ?: myName
                        myEmail = doc.getString("email") ?: myEmail
                        myBio = doc.getString("bio") ?: myBio
                        doc.getString("photoUrl")?.let { myAvatarUrl = it }
                    }
                }
        }
    }

    when (currentTab) {
        "profile" -> {
            ProfileScreen(
                name = myName,
                email = myEmail,
                bio = myBio,
                avatarUrl = myAvatarUrl,
                onBack = { currentTab = "chats" },
                onUpdateProfile = { newName, newBio, newPhotoUrl ->
                    onUpdateProfile(newName, newBio, newPhotoUrl) { success, _ ->
                        if (success) {
                            myName = newName
                            myBio = newBio
                            if (newPhotoUrl != null) myAvatarUrl = newPhotoUrl
                        }
                    }
                },
                onLogout = onLogout
            )
            return
        }
        "people" -> {
            PeopleScreen(
                friends = friends,
                pendingRequests = pendingRequests,
                suggestedUsers = suggestedUsers,
                onOpenContact = onOpenContact,
                onAccept = onAccept,
                onDecline = onDecline,
                onAddFriend = onAddFriend,
                onTabSelected = { currentTab = it }
            )
            return
        }
        "notifications" -> {
            NotificationsScreen(
                onTabSelected = { currentTab = it }
            )
            return
        }
        else -> {
            ChatsScreen(
                friends = friends,
                pendingRequests = pendingRequests,
                myName = myName,
                myAvatarUrl = myAvatarUrl,
                searchQuery = searchQuery,
                chatFilter = chatFilter,
                onSearchChange = { searchQuery = it },
                onFilterChange = { chatFilter = it },
                onOpenContact = onOpenContact,
                onProfileClick = { currentTab = "profile" },
                onTabSelected = { currentTab = it },
                onAddFriendClick = { showAddDialog = true },
                onCreateGroupClick = { showCreateGroupDialog = true },
                onHideChat = onHideChat
            )
        }
    }

    if (showAddDialog) {
        val context = LocalContext.current
        AddFriendDialog(
            onDismiss = { showAddDialog = false },
            onAddFriend = { email ->
                onAddFriend(email) { success ->
                    showAddDialog = false
                    if (success) {
                        Toast.makeText(context, "Đã gửi lời mời kết bạn!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Không gửi được lời mời. Vui lòng kiểm tra email hoặc quy tắc Firestore!", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            friends = friends,
            onDismiss = { showCreateGroupDialog = false },
            onCreateGroup = { groupName, memberUids ->
                onCreateGroup(groupName, memberUids) { success, _ ->
                    if (success) {
                        showCreateGroupDialog = false
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    friends: List<Contact>,
    pendingRequests: List<Contact>,
    myName: String,
    myAvatarUrl: String?,
    searchQuery: String,
    chatFilter: String,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onOpenContact: (Contact) -> Unit,
    onProfileClick: () -> Unit,
    onTabSelected: (String) -> Unit,
    onAddFriendClick: () -> Unit,
    onCreateGroupClick: () -> Unit,
    onHideChat: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "chattap",
                        color = Color(0xFFFF69B4),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onProfileClick) {
                        AvatarWithOnlineIndicator(
                            name = myName,
                            avatarUrl = myAvatarUrl,
                            modifier = Modifier.size(36.dp),
                            isOnline = true
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onCreateGroupClick) {
                        Icon(Icons.Default.GroupAdd, contentDescription = "Tạo nhóm", tint = Color(0xFFFF69B4))
                    }
                    IconButton(onClick = onAddFriendClick) {
                        Icon(Icons.Default.Edit, contentDescription = "Kết bạn", tint = Color(0xFFFF69B4))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Chat Tab (Selected)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("chats") }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Đoạn chat", tint = Color(0xFFFF69B4))
                        Text("Đoạn chat", fontSize = 11.sp, color = Color(0xFFFF69B4), fontWeight = FontWeight.Bold)
                    }
                    // People Tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("people") }
                    ) {
                        Icon(Icons.Default.People, contentDescription = "Mọi người", tint = Color.Gray)
                        Text("Mọi người", fontSize = 11.sp, color = Color.Gray)
                    }
                    // Notifications
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("notifications") }
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = "Thông báo", tint = Color.Gray)
                        Text("Thông báo", fontSize = 11.sp, color = Color.Gray)
                    }
                    // Menu
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onProfileClick() }
                    ) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.Gray)
                        Text("Menu", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddFriendClick,
                containerColor = Color(0xFFFF69B4)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Kết bạn", tint = Color.White)
            }
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("tìm kiếm", color = Color.Gray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFF69B4),
                    unfocusedBorderColor = Color(0xFFE0E0E0),
                    focusedContainerColor = Color(0xFFF8F9FA),
                    unfocusedContainerColor = Color(0xFFF8F9FA)
                ),
                singleLine = true
            )

            // Horizontal Friends Stories Row (Only shown if friends is not empty and not hidden)
            val visibleFriendsForStories = friends.filter { !it.isHidden }
            if (visibleFriendsForStories.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(visibleFriendsForStories) { friend ->
                        val friendBitmap = rememberBitmapFromDataUrl(friend.photoUrl)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onOpenContact(friend) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, Color(0xFFFF69B4), CircleShape)
                                    .background(Color(0xFFFFF0F5)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (friendBitmap != null) {
                                    Image(
                                        bitmap = friendBitmap,
                                        contentDescription = "Friend Avatar",
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text(
                                        text = friend.name.take(1).uppercase(),
                                        color = Color(0xFFFF69B4),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = friend.name.split(" ").lastOrNull() ?: friend.name,
                                fontSize = 12.sp,
                                color = Color.DarkGray,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Filter Pills (Tất cả | Chưa đọc | Nhóm)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = chatFilter == "all",
                    onClick = { onFilterChange("all") },
                    label = { Text("Tất cả") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFFFD1DC),
                        selectedLabelColor = Color(0xFFD81B60),
                        containerColor = Color(0xFFF5F5F5),
                        labelColor = Color.DarkGray
                    )
                )
                val totalUnread = friends.sumOf { it.unreadCount }
                FilterChip(
                    selected = chatFilter == "unread",
                    onClick = { onFilterChange("unread") },
                    label = { Text(if (totalUnread > 0) "Chưa đọc $totalUnread" else "Chưa đọc") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFFFD1DC),
                        selectedLabelColor = Color(0xFFD81B60),
                        containerColor = Color(0xFFF5F5F5),
                        labelColor = Color.DarkGray
                    )
                )
                FilterChip(
                    selected = chatFilter == "groups",
                    onClick = { onFilterChange("groups") },
                    label = { Text("Nhóm") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFFFD1DC),
                        selectedLabelColor = Color(0xFFD81B60),
                        containerColor = Color(0xFFF5F5F5),
                        labelColor = Color.DarkGray
                    )
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                if (pendingRequests.isNotEmpty()) {
                    item {
                        Text(
                            "Lời mời kết bạn",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFFF69B4),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(pendingRequests) { req ->
                        val reqBitmap = rememberBitmapFromDataUrl(req.photoUrl)
                        ListItem(
                            headlineContent = { Text(req.name, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(req.email) },
                            leadingContent = {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFB6C1)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (reqBitmap != null) {
                                        Image(
                                            bitmap = reqBitmap,
                                            contentDescription = "Request Avatar",
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text(
                                            text = req.name.take(1).uppercase(),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                            },
                            trailingContent = {
                                Row {
                                    TextButton(onClick = { onTabSelected("people") }) { Text("Xem", color = Color(0xFFFF69B4)) }
                                }
                            }
                        )
                    }
                }

                val filteredFriends = friends.filter { contact ->
                    val notHidden = !contact.isHidden
                    val matchesSearch = searchQuery.isBlank() || contact.name.contains(searchQuery, ignoreCase = true) || contact.email.contains(searchQuery, ignoreCase = true)
                    val matchesFilter = when (chatFilter) {
                        "unread" -> contact.unreadCount > 0
                        "groups" -> contact.isGroup
                        else -> true
                    }
                    notHidden && matchesSearch && matchesFilter
                }

                items(filteredFriends) { contact ->
                    val contactBitmap = rememberBitmapFromDataUrl(contact.photoUrl)
                    val displayLastMsg = if (contact.lastMessage.isBlank()) (if (contact.isGroup) "Nhóm chat" else "Nhấn để nhắn tin") else contact.lastMessage
                    val timeStr = formatMessageTime(contact.lastMessageTime)
                    ListItem(
                        headlineContent = { Text(contact.name, fontWeight = FontWeight.Bold) },
                        supportingContent = { Text(displayLastMsg, color = Color.Gray, maxLines = 1) },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFF0F5)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (contactBitmap != null) {
                                    Image(
                                        bitmap = contactBitmap,
                                        contentDescription = "Contact Avatar",
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text(
                                        text = contact.name.take(1).uppercase(),
                                        color = Color(0xFFFF69B4),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                }
                            }
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(horizontalAlignment = Alignment.End) {
                                    if (timeStr.isNotEmpty()) {
                                        Text(timeStr, fontSize = 11.sp, color = Color.Gray)
                                    }
                                    if (contact.unreadCount > 0) {
                                        Spacer(Modifier.height(2.dp))
                                        Badge(containerColor = Color(0xFFFF69B4)) {
                                            Text(contact.unreadCount.toString(), color = Color.White)
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                IconButton(onClick = { onHideChat(contact.uid) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Xóa chat", tint = Color.Gray, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        modifier = Modifier.clickable { onOpenContact(contact) }
                    )
                }
            }
        }
    }
}

@Composable
fun AvatarWithOnlineIndicator(
    name: String,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    isOnline: Boolean = true
) {
    val bitmap = rememberBitmapFromDataUrl(avatarUrl)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Color(0xFFFFB6C1)),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Avatar",
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = name.take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (isOnline) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF50))
                    .border(2.dp, Color.White, CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(
    friends: List<Contact>,
    pendingRequests: List<Contact>,
    suggestedUsers: List<Contact> = emptyList(),
    onOpenContact: (Contact) -> Unit,
    onAccept: (String) -> Unit,
    onDecline: (String) -> Unit,
    onAddFriend: ((String, (Boolean) -> Unit) -> Unit)? = null,
    onTabSelected: (String) -> Unit
) {
    var selectedTab by remember { mutableStateOf("friends") } // "friends" or "requests"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Mọi người",
                        color = Color(0xFF222222),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFFAF6F5))
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Chat Tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("chats") }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Đoạn chat", tint = Color.Gray)
                        Text("Đoạn chat", fontSize = 11.sp, color = Color.Gray)
                    }
                    // People Tab (Selected)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("people") }
                    ) {
                        Icon(Icons.Default.People, contentDescription = "Mọi người", tint = Color(0xFFFF69B4))
                        Text("Mọi người", fontSize = 11.sp, color = Color(0xFFFF69B4), fontWeight = FontWeight.Bold)
                    }
                    // Notifications
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("notifications") }
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = "Thông báo", tint = Color.Gray)
                        Text("Thông báo", fontSize = 11.sp, color = Color.Gray)
                    }
                    // Menu
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("profile") }
                    ) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color.Gray)
                        Text("Menu", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        },
        containerColor = Color(0xFFFAF6F5)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            // Three Big Pill Tabs: Bạn bè | Lời mời | Gợi ý
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { selectedTab = "friends" },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTab == "friends") Color(0xFFFF80AB) else Color(0xFFEFEBE9)
                    )
                ) {
                    Text(
                        "Bạn bè",
                        color = if (selectedTab == "friends") Color.White else Color.DarkGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Button(
                    onClick = { selectedTab = "requests" },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTab == "requests") Color(0xFFFF80AB) else Color(0xFFEFEBE9)
                    )
                ) {
                    Text(
                        "Lời mời",
                        color = if (selectedTab == "requests") Color.White else Color.DarkGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Button(
                    onClick = { selectedTab = "suggested" },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTab == "suggested") Color(0xFFFF80AB) else Color(0xFFEFEBE9)
                    )
                ) {
                    Text(
                        "Gợi ý",
                        color = if (selectedTab == "suggested") Color.White else Color.DarkGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            when (selectedTab) {
                "friends" -> {
                    val allFriends = friends.filter { !it.isGroup }
                    if (allFriends.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Chưa có bạn bè nào", color = Color.Gray)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(allFriends) { friend ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White, RoundedCornerShape(12.dp))
                                        .clickable { onOpenContact(friend) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarWithOnlineIndicator(
                                        name = friend.name,
                                        avatarUrl = friend.photoUrl,
                                        modifier = Modifier.size(56.dp),
                                        isOnline = true
                                    )
                                    Spacer(Modifier.width(16.dp))
                                    Column {
                                        Text(
                                            text = friend.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = Color.DarkGray
                                        )
                                        Text(
                                            text = friend.email,
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                "requests" -> {
                    if (pendingRequests.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Không có lời mời kết bạn nào", color = Color.Gray)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(pendingRequests) { req ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarWithOnlineIndicator(
                                        name = req.name,
                                        avatarUrl = req.photoUrl,
                                        modifier = Modifier.size(56.dp),
                                        isOnline = true
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = req.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = Color.DarkGray
                                        )
                                        Text(
                                            text = req.email,
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onAccept(req.uid) },
                                            shape = RoundedCornerShape(20.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64B5F6)),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                        ) {
                                            Text("Xác nhận", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = { onDecline(req.uid) },
                                            shape = RoundedCornerShape(20.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0E0E0)),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                        ) {
                                            Text("Xóa", color = Color.DarkGray, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> { // "suggested"
                    if (suggestedUsers.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Không có gợi ý nào", color = Color.Gray)
                        }
                    } else {
                        val context = LocalContext.current
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(suggestedUsers) { user ->
                                var isSent by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarWithOnlineIndicator(
                                        name = user.name,
                                        avatarUrl = user.photoUrl,
                                        modifier = Modifier.size(56.dp),
                                        isOnline = false
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = Color.DarkGray
                                        )
                                        Text(
                                            text = user.email,
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (onAddFriend != null && user.email.isNotBlank()) {
                                                onAddFriend(user.email) { success ->
                                                    if (success) {
                                                        isSent = true
                                                        Toast.makeText(context, "Đã gửi lời mời!", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isSent,
                                        shape = RoundedCornerShape(20.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSent) Color(0xFFE0E0E0) else Color(0xFFFF80AB)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            if (isSent) "Đã gửi" else "Kết bạn",
                                            color = if (isSent) Color.Gray else Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onTabSelected: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thông báo", color = Color(0xFF222222), fontWeight = FontWeight.Bold, fontSize = 28.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFFAF6F5))
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("chats") }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = Color.Gray)
                        Text("Đoạn chat", fontSize = 11.sp, color = Color.Gray)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("people") }
                    ) {
                        Icon(Icons.Default.People, contentDescription = null, tint = Color(0xFFFF69B4))
                        Text("Mọi người", fontSize = 11.sp, color = Color(0xFFFF69B4), fontWeight = FontWeight.Bold)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("notifications") }
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = Color.Gray)
                        Text("Thông báo", fontSize = 11.sp, color = Color.Gray)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onTabSelected("profile") }
                    ) {
                        Icon(Icons.Default.Menu, contentDescription = null, tint = Color.Gray)
                        Text("Menu", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        },
        containerColor = Color(0xFFFAF6F5)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text("Mới nhất", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.DarkGray)
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                ListItem(
                    headlineContent = { Text("Chào mừng bạn đến với Chattap!") },
                    supportingContent = { Text("Bạn đã đăng nhập thành công vào hệ thống.") },
                    leadingContent = {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFFFB6C1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🔔", fontSize = 18.sp)
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    name: String,
    email: String,
    bio: String,
    avatarUrl: String?,
    onBack: () -> Unit,
    onUpdateProfile: (String, String, String?) -> Unit,
    onLogout: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var uploadStatus by remember { mutableStateOf<String?>(null) }
    var currentName by remember { mutableStateOf(name) }
    var currentBio by remember { mutableStateOf(bio) }
    var currentAvatarUrl by remember { mutableStateOf(avatarUrl) }
    val context = LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            uploadStatus = "Đang xử lý ảnh..."
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()

                val scaledBitmap = scaleBitmap(bitmap, 200, 200)
                val outputStream = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
                val byteArray = outputStream.toByteArray()
                val base64String = Base64.encodeToString(byteArray, Base64.DEFAULT)
                val dataUrl = "data:image/jpeg;base64,$base64String"

                currentAvatarUrl = dataUrl
                onUpdateProfile(currentName, currentBio, dataUrl)
                uploadStatus = "Đổi ảnh đại diện thành công!"
            } catch (e: Exception) {
                uploadStatus = "Lỗi xử lý ảnh: ${e.message}"
            }
        }
    }

    val avatarBitmap = rememberBitmapFromDataUrl(currentAvatarUrl)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hồ sơ cá nhân", color = Color(0xFF6B4242), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = Color(0xFF6B4242))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFFAF0EE))
            )
        },
        containerColor = Color(0xFFFAF0EE)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            // Large Profile Avatar
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFB6C1)),
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap,
                        contentDescription = "Avatar",
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = currentName.take(1).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { imagePickerLauncher.launch("image/*") },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFCE4EC)),
                border = BorderStroke(1.dp, Color(0xFFFF69B4))
            ) {
                Text("📷 Đổi ảnh đại diện", color = Color(0xFFFF69B4), fontWeight = FontWeight.SemiBold)
            }

            if (uploadStatus != null) {
                Spacer(Modifier.height(4.dp))
                Text(uploadStatus!!, fontSize = 12.sp, color = Color(0xFFD81B60))
            }

            Spacer(Modifier.height(24.dp))

            // Profile info card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ProfileInfoRow(label = "Họ và tên", value = currentName)
                    Spacer(Modifier.height(16.dp))
                    ProfileInfoRow(label = "Email", value = email)
                    Spacer(Modifier.height(16.dp))
                    ProfileInfoRow(label = "Số điện thoại", value = "Chưa cập nhật")
                    Spacer(Modifier.height(16.dp))
                    ProfileInfoRow(label = "Mô tả", value = currentBio)
                }
            }

            Spacer(Modifier.weight(1f))

            // Edit Profile Button
            Button(
                onClick = { showEditDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD81B60))
            ) {
                Text("✏️ Chỉnh sửa hồ sơ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(Modifier.height(12.dp))

            // Logout Button
            Button(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFCE4EC)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF69B4))
            ) {
                Text("🚪 Đăng xuất tài khoản", color = Color(0xFFFF69B4), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            currentName = currentName,
            currentBio = currentBio,
            onDismiss = { showEditDialog = false },
            onSave = { newName, newBio ->
                currentName = newName
                currentBio = newBio
                onUpdateProfile(newName, newBio, currentAvatarUrl)
                showEditDialog = false
            }
        )
    }
}

@Composable
fun EditProfileDialog(
    currentName: String,
    currentBio: String,
    onDismiss: () -> Unit,
    onSave: (newName: String, newBio: String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var bio by remember { mutableStateOf(currentBio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chỉnh sửa hồ sơ", color = Color(0xFF6B4242), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Họ và tên") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Mô tả / Tiểu sử") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), bio.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF69B4))
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = Color.Gray)
            }
        },
        containerColor = Color(0xFFFFFBFA)
    )
}

@Composable
fun CreateGroupDialog(
    friends: List<Contact>,
    onDismiss: () -> Unit,
    onCreateGroup: (groupName: String, selectedMemberUids: List<String>) -> Unit
) {
    var groupName by remember { mutableStateOf("") }
    val selectedMembers = remember { mutableStateOf(setOf<String>()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFFFBFA),
        title = {
            Column {
                Text("Nhóm chat mới", color = Color(0xFF6B4242), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(4.dp))
                Text("Đặt tên đoạn chat mới", fontSize = 12.sp, color = Color.Gray)
            }
        },
        text = {
            Column {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it; error = null },
                    placeholder = { Text("Nhập tên nhóm...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF69B4),
                        unfocusedBorderColor = Color(0xFFE0E0E0)
                    )
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${selectedMembers.value.size} Người tham gia",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF6B4242)
                    )
                    TextButton(onClick = { }) {
                        Text("+ Thêm bạn bè", color = Color(0xFFFF69B4), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(4.dp))
                LazyColumn(modifier = Modifier.height(180.dp)) {
                    items(friends) { friend ->
                        val isSelected = selectedMembers.value.contains(friend.uid)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val current = selectedMembers.value.toMutableSet()
                                    if (isSelected) current.remove(friend.uid) else current.add(friend.uid)
                                    selectedMembers.value = current
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFB6C1)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = friend.name.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(friend.name, fontWeight = FontWeight.Medium, color = Color.DarkGray)
                            }
                            Text(if (isSelected) "✅" else "⭕", fontSize = 16.sp)
                        }
                    }
                }
                if (error != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(error!!, color = Color.Red, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (groupName.isBlank()) {
                        error = "Vui lòng nhập tên nhóm"
                        return@Button
                    }
                    if (selectedMembers.value.isEmpty()) {
                        error = "Vui lòng chọn ít nhất 1 thành viên"
                        return@Button
                    }
                    onCreateGroup(groupName.trim(), selectedMembers.value.toList())
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF69B4))
            ) {
                Text("Tạo nhóm chat", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        dismissButton = {}
    )
}

@Composable
fun TokenRowLabel(text: String) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
}

fun formatMessageTime(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@Composable
fun ProfileInfoRow(label: String, value: String) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(label, color = Color.Gray, fontSize = 12.sp)
            Spacer(Modifier.height(2.dp))
            Text(value, color = Color.DarkGray, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

fun scaleBitmap(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
    var width = bitmap.width
    var height = bitmap.height
    if (width > maxWidth) {
        height = (height * maxWidth.toFloat() / width).toInt()
        width = maxWidth
    }
    if (height > maxHeight) {
        width = (width * maxHeight.toFloat() / height).toInt()
        height = maxHeight
    }
    return Bitmap.createScaledBitmap(bitmap, width, height, true)
}

@Composable
fun rememberBitmapFromDataUrl(dataUrl: String?): ImageBitmap? {
    if (dataUrl == null || !dataUrl.startsWith("data:image")) return null
    return remember(dataUrl) {
        try {
            val base64Data = dataUrl.substringAfter(",")
            val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            bitmap?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
