package com.chattaplite.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chattaplite.app.data.ChatMessage
import com.chattaplite.app.data.Contact
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    contact: Contact,
    messages: List<ChatMessage>,
    myUid: String?,
    friends: List<Contact> = emptyList(),
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onUpdateGroupName: (chatId: String, newName: String, callback: (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onUpdateGroupPhoto: (chatId: String, photoUrl: String, callback: (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onAddMembersToGroup: (chatId: String, memberUids: List<String>, callback: (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onFetchGroupMembers: (chatId: String, callback: (List<Contact>) -> Unit) -> Unit = { _, _ -> }
) {
    var context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showEmojiBar by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var recordingDuration by remember { mutableStateOf(0) }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingDuration = 0
            while (isRecording) {
                delay(1000)
                recordingDuration++
            }
        }
    }

    // Photo Gallery Launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    val outputStream = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
                    val bytes = outputStream.toByteArray()
                    val base64 = Base64.encodeToString(bytes, Base64.DEFAULT)
                    val dataUrl = "data:image/jpeg;base64,$base64"
                    onSend(dataUrl)
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Không thể gửi ảnh: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Camera Launcher
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            try {
                val outputStream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
                val bytes = outputStream.toByteArray()
                val base64 = Base64.encodeToString(bytes, Base64.DEFAULT)
                val dataUrl = "data:image/jpeg;base64,$base64"
                onSend(dataUrl)
            } catch (e: Exception) {
                Toast.makeText(context, "Không thể chụp ảnh: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showAddMembersDialog by remember { mutableStateOf(false) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var memberList by remember { mutableStateOf<List<Contact>>(emptyList()) }
    var isLoadingMembers by remember { mutableStateOf(false) }

    val contactBitmap = rememberBitmapFromDataUrl(contact.photoUrl)
    val targetChatId = contact.chatId.ifBlank { contact.uid }

    // Launcher for selecting Group Avatar image
    val groupPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    val outputStream = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
                    val bytes = outputStream.toByteArray()
                    val base64 = Base64.encodeToString(bytes, Base64.DEFAULT)
                    val dataUrl = "data:image/jpeg;base64,$base64"
                    onUpdateGroupPhoto(targetChatId, dataUrl) { success ->
                        if (success) {
                            Toast.makeText(context, "Đã cập nhật ảnh đại diện nhóm!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Cập nhật ảnh thất bại!", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Lỗi chọn ảnh: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { showInfoDialog = true }
                    ) {
                        // Avatar
                        Box(modifier = Modifier.size(38.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFB6C1)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (contactBitmap != null) {
                                    Image(
                                        bitmap = contactBitmap,
                                        contentDescription = "Avatar",
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text(
                                        text = contact.name.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                            if (!contact.isGroup) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4CAF50))
                                        .border(2.dp, Color.White, CircleShape)
                                )
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Column {
                            Text(
                                text = contact.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFF222222),
                                maxLines = 1
                            )
                            Text(
                                text = if (contact.isGroup) "Nhóm chat" else "Đang hoạt động",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = Color(0xFFFF69B4))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        Toast.makeText(context, "Đang gọi thoại cho ${contact.name}...", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Call, contentDescription = "Gọi thoại", tint = Color(0xFFFF69B4))
                    }
                    IconButton(onClick = {
                        Toast.makeText(context, "Đang gọi video cho ${contact.name}...", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Videocam, contentDescription = "Gọi video", tint = Color(0xFFFF69B4))
                    }
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(Icons.Default.Info, contentDescription = "Thông tin", tint = Color(0xFFFF69B4))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isRecording) {
                        // Voice Recording Bar
                        IconButton(
                            onClick = { isRecording = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Hủy", tint = Color.Red, modifier = Modifier.size(20.dp))
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFFFFF0F5))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color.Red)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Đang ghi âm 00:${String.format(Locale.getDefault(), "%02d", recordingDuration)}",
                                color = Color.DarkGray,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        IconButton(
                            onClick = {
                                val durStr = String.format(Locale.getDefault(), "%02d", recordingDuration)
                                onSend("🎙️ [Tin nhắn thoại - 00:$durStr]")
                                isRecording = false
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gửi ghi âm", tint = Color(0xFFFF69B4), modifier = Modifier.size(20.dp))
                        }
                    } else {
                        // ALWAYS show all 4 utility buttons: +, Camera, Gallery, Mic
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF69B4))
                                .clickable { },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Thêm", tint = Color.White, modifier = Modifier.size(16.dp))
                        }

                        // Camera button
                        IconButton(
                            onClick = { cameraLauncher.launch(null) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Chụp ảnh", tint = Color(0xFFFF69B4), modifier = Modifier.size(19.dp))
                        }

                        // Gallery / Photo button
                        IconButton(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = "Gửi ảnh", tint = Color(0xFFFF69B4), modifier = Modifier.size(19.dp))
                        }

                        // Mic / Voice Record button
                        IconButton(
                            onClick = { isRecording = true },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Ghi âm", tint = Color(0xFFFF69B4), modifier = Modifier.size(19.dp))
                        }

                        // Custom Messenger Input Pill using BasicTextField to prevent text clipping
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(19.dp))
                                .background(Color(0xFFF2F2F2))
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (input.isEmpty()) {
                                        Text("Aa", color = Color.Gray, fontSize = 14.sp)
                                    }
                                    BasicTextField(
                                        value = input,
                                        onValueChange = { input = it },
                                        textStyle = TextStyle(
                                            color = Color(0xFF222222),
                                            fontSize = 14.sp
                                        ),
                                        singleLine = true,
                                        cursorBrush = SolidColor(Color(0xFFFF69B4)),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            capitalization = KeyboardCapitalization.Sentences
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                IconButton(
                                    onClick = { input += "😊" },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.EmojiEmotions,
                                        contentDescription = "Emoji",
                                        tint = Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Send / Like Button
                        if (input.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    onSend(input.trim())
                                    input = ""
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gửi", tint = Color(0xFFFF69B4), modifier = Modifier.size(20.dp))
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    onSend("👍")
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ThumbUp, contentDescription = "Like", tint = Color(0xFFFF69B4), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFFFAF6F5)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { msg ->
                val isMine = msg.senderId == myUid
                val isImage = msg.content.startsWith("data:image/")
                val isLike = msg.content == "👍" || msg.content == "❤️"
                val isVoice = msg.content.startsWith("🎙️")

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End.takeIf { isMine } ?: Alignment.Start
                ) {
                    if (!isMine && contact.isGroup) {
                        Text(
                            text = msg.senderName,
                            fontSize = 11.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 34.dp, bottom = 2.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (!isMine) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFB6C1)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (contactBitmap != null) {
                                    Image(
                                        bitmap = contactBitmap,
                                        contentDescription = "Avatar",
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text(
                                        text = msg.senderName.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                        }

                        when {
                            isLike -> {
                                Text(
                                    text = msg.content,
                                    fontSize = 42.sp,
                                    modifier = Modifier.padding(4.dp)
                                )
                            }
                            isImage -> {
                                val imageBitmap = rememberBitmapFromDataUrl(msg.content)
                                if (imageBitmap != null) {
                                    Image(
                                        bitmap = imageBitmap,
                                        contentDescription = "Hình ảnh",
                                        modifier = Modifier
                                            .sizeIn(maxWidth = 240.dp, maxHeight = 280.dp)
                                            .clip(RoundedCornerShape(16.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Surface(
                                        color = if (isMine) Color(0xFFFF69B4) else Color.White,
                                        shape = RoundedCornerShape(18.dp),
                                        shadowElevation = 1.dp
                                    ) {
                                        Text(
                                            text = "[Hình ảnh]",
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            color = if (isMine) Color.White else Color(0xFF222222),
                                            fontSize = 15.sp
                                        )
                                    }
                                }
                            }
                            isVoice -> {
                                Surface(
                                    color = if (isMine) Color(0xFFFF69B4) else Color.White,
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = 1.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "Phát",
                                            tint = if (isMine) Color.White else Color(0xFFFF69B4),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = msg.content,
                                            color = if (isMine) Color.White else Color(0xFF222222),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            else -> {
                                Surface(
                                    color = if (isMine) Color(0xFFFF69B4) else Color.White,
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = 1.dp
                                ) {
                                    Text(
                                        text = msg.content,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        color = if (isMine) Color.White else Color(0xFF222222),
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text(if (contact.isGroup) "Thông tin nhóm" else "Thông tin hội thoại", color = Color(0xFFFF69B4), fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    // Avatar Box with camera overlay
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clickable {
                                if (contact.isGroup) {
                                    groupPhotoPicker.launch("image/*")
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color(0xFFFFB6C1)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (contactBitmap != null) {
                                Image(
                                    bitmap = contactBitmap,
                                    contentDescription = "Avatar",
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = contact.name.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 32.sp
                                )
                            }
                        }
                        if (contact.isGroup) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF69B4))
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = "Đổi ảnh nhóm",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(contact.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.DarkGray)
                        if (contact.isGroup) {
                            Spacer(Modifier.width(6.dp))
                            IconButton(
                                onClick = { showEditNameDialog = true },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Text("✏️", fontSize = 14.sp)
                            }
                        }
                    }

                    if (contact.isGroup) {
                        Text("Nhóm chat", fontSize = 14.sp, color = Color.Gray)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            // Add Member Button
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { showAddMembersDialog = true }
                            ) {
                                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFFCE4EC)), contentAlignment = Alignment.Center) {
                                    Text("➕", fontSize = 18.sp)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Thêm", fontSize = 12.sp, color = Color.DarkGray, fontWeight = FontWeight.Medium)
                            }

                            // Edit Name Button
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { showEditNameDialog = true }
                            ) {
                                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFFCE4EC)), contentAlignment = Alignment.Center) {
                                    Text("✏️", fontSize = 18.sp)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Tên", fontSize = 12.sp, color = Color.DarkGray, fontWeight = FontWeight.Medium)
                            }

                            // Members List Button
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    showMembersDialog = true
                                    isLoadingMembers = true
                                    onFetchGroupMembers(targetChatId) { list ->
                                        memberList = list
                                        isLoadingMembers = false
                                    }
                                }
                            ) {
                                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFFCE4EC)), contentAlignment = Alignment.Center) {
                                    Text("👥", fontSize = 18.sp)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Thành viên", fontSize = 12.sp, color = Color.DarkGray, fontWeight = FontWeight.Medium)
                            }
                        }
                    } else {
                        Text(contact.email, fontSize = 14.sp, color = Color.Gray)
                        Spacer(Modifier.height(8.dp))
                        Text("Trạng thái: Đang hoạt động", fontSize = 13.sp, color = Color(0xFF4CAF50))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF69B4))
                ) {
                    Text("Đóng")
                }
            },
            containerColor = Color.White
        )
    }

    // Dialog: Edit Group Name
    if (showEditNameDialog) {
        EditGroupNameDialog(
            currentName = contact.name,
            onDismiss = { showEditNameDialog = false },
            onSave = { newName ->
                onUpdateGroupName(targetChatId, newName) { success ->
                    if (success) {
                        Toast.makeText(context, "Đã cập nhật tên nhóm!", Toast.LENGTH_SHORT).show()
                        showEditNameDialog = false
                    } else {
                        Toast.makeText(context, "Cập nhật tên nhóm thất bại!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    // Dialog: Add Group Members
    if (showAddMembersDialog) {
        AddGroupMembersDialog(
            friends = friends,
            onDismiss = { showAddMembersDialog = false },
            onAdd = { selectedUids ->
                onAddMembersToGroup(targetChatId, selectedUids) { success ->
                    if (success) {
                        Toast.makeText(context, "Đã thêm thành viên vào nhóm!", Toast.LENGTH_SHORT).show()
                        showAddMembersDialog = false
                    } else {
                        Toast.makeText(context, "Thêm thành viên thất bại!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    // Dialog: Group Members List
    if (showMembersDialog) {
        GroupMembersDialog(
            members = memberList,
            isLoading = isLoadingMembers,
            onDismiss = { showMembersDialog = false }
        )
    }
}

@Composable
fun EditGroupNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var newName by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Đổi tên nhóm", color = Color(0xFFFF69B4), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Nhập tên mới cho nhóm:", fontSize = 14.sp, color = Color.DarkGray)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Tên nhóm") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onSave(newName.trim())
                    }
                },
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
        containerColor = Color.White
    )
}

@Composable
fun AddGroupMembersDialog(
    friends: List<Contact>,
    onDismiss: () -> Unit,
    onAdd: (List<String>) -> Unit
) {
    val selectedUids = remember { mutableStateListOf<String>() }
    var searchQuery by remember { mutableStateOf("") }

    val filteredFriends = remember(searchQuery, friends) {
        if (searchQuery.isBlank()) {
            friends
        } else {
            friends.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.email.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm thành viên", color = Color(0xFFFF69B4), fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.height(340.dp)) {
                if (friends.isEmpty()) {
                    Text("Bạn chưa có bạn bè nào để thêm.", color = Color.Gray, fontSize = 14.sp)
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        placeholder = { Text("Tìm theo tên hoặc email...", color = Color.Gray, fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = "Tìm kiếm", tint = Color(0xFFFF69B4), modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Xóa", tint = Color.Gray, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF69B4),
                            unfocusedBorderColor = Color(0xFFE0E0E0),
                            focusedContainerColor = Color(0xFFFAF6F5),
                            unfocusedContainerColor = Color(0xFFFAF6F5)
                        ),
                        singleLine = true
                    )

                    Spacer(Modifier.height(10.dp))

                    if (filteredFriends.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Không tìm thấy kết quả", color = Color.Gray, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filteredFriends) { friend ->
                                val isSelected = selectedUids.contains(friend.uid)
                                val friendBitmap = rememberBitmapFromDataUrl(friend.photoUrl)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isSelected) selectedUids.remove(friend.uid)
                                            else selectedUids.add(friend.uid)
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            if (it) selectedUids.add(friend.uid) else selectedUids.remove(friend.uid)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFF69B4))
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFFFB6C1)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (friendBitmap != null) {
                                            Image(
                                                bitmap = friendBitmap,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Text(friend.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(friend.name, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = Color.DarkGray)
                                        Text(friend.email, fontSize = 11.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedUids.isNotEmpty()) {
                        onAdd(selectedUids.toList())
                    }
                },
                enabled = selectedUids.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF69B4))
            ) {
                Text("Thêm (${selectedUids.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy", color = Color.Gray) }
        },
        containerColor = Color.White
    )
}

@Composable
fun GroupMembersDialog(
    members: List<Contact>,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thành viên nhóm (${members.size})", color = Color(0xFFFF69B4), fontWeight = FontWeight.Bold) },
        text = {
            Box(modifier = Modifier.height(280.dp).fillMaxWidth()) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color(0xFFFF69B4))
                } else if (members.isEmpty()) {
                    Text("Không thể tải danh sách thành viên", color = Color.Gray, modifier = Modifier.align(Alignment.Center))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(members) { m ->
                            val mBitmap = rememberBitmapFromDataUrl(m.photoUrl)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFFFFB6C1)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (mBitmap != null) {
                                        Image(
                                            bitmap = mBitmap,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text(m.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(m.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color.DarkGray)
                                    Text(m.email, fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF69B4))) {
                Text("Đóng")
            }
        },
        containerColor = Color.White
    )
}
