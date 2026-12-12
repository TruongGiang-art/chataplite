package com.chattaplite.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chattaplite.app.GoogleAuthHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLogin: (email: String, pass: String, (String) -> Unit) -> Unit,
    onSignUp: (email: String, pass: String, name: String, (String) -> Unit) -> Unit,
    onResetPassword: (email: String, () -> Unit, (String) -> Unit) -> Unit,
    onGoogleSignedIn: (name: String, email: String) -> Unit
) {
    val context = LocalContext.current
    var isSignUpMode by remember { mutableStateOf(false) }

    // Login fields
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }

    // Sign up fields
    var signUpName by remember { mutableStateOf("") }
    var signUpEmail by remember { mutableStateOf("") }
    var signUpPassword by remember { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSuccessMessage by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp)
    ) {
        // Top Language Selector
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tiếng Việt ∨", color = Color.Gray, fontSize = 14.sp)
        }

        // Center Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Cute Speech Bubble Logo
            Surface(
                color = Color(0xFFFF69B4),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Chattap",
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            if (isSignUpMode) {
                Text("Tạo tài khoản", color = Color(0xFF222222), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Tham gia cộng đồng Chattapp ngay", color = Color.Gray, fontSize = 14.sp)
                Spacer(Modifier.height(20.dp))

                // Name field
                OutlinedTextField(
                    value = signUpName,
                    onValueChange = { signUpName = it; errorMessage = null },
                    placeholder = { Text("Tên hiển thị", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF69B4),
                        unfocusedBorderColor = Color(0xFFE0E0E0),
                        focusedTextColor = Color(0xFF222222),
                        unfocusedTextColor = Color(0xFF222222),
                        focusedContainerColor = Color(0xFFF8F9FA),
                        unfocusedContainerColor = Color(0xFFF8F9FA)
                    ),
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))

                // Email field
                OutlinedTextField(
                    value = signUpEmail,
                    onValueChange = { signUpEmail = it; errorMessage = null },
                    placeholder = { Text("Email", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF69B4),
                        unfocusedBorderColor = Color(0xFFE0E0E0),
                        focusedTextColor = Color(0xFF222222),
                        unfocusedTextColor = Color(0xFF222222),
                        focusedContainerColor = Color(0xFFF8F9FA),
                        unfocusedContainerColor = Color(0xFFF8F9FA)
                    ),
                    singleLine = true
                )

                Spacer(Modifier.height(12.dp))

                // Password field
                OutlinedTextField(
                    value = signUpPassword,
                    onValueChange = { signUpPassword = it; errorMessage = null },
                    placeholder = { Text("Mật khẩu (tối thiểu 6 ký tự)", color = Color.Gray) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF69B4),
                        unfocusedBorderColor = Color(0xFFE0E0E0),
                        focusedTextColor = Color(0xFF222222),
                        unfocusedTextColor = Color(0xFF222222),
                        focusedContainerColor = Color(0xFFF8F9FA),
                        unfocusedContainerColor = Color(0xFFF8F9FA)
                    ),
                    singleLine = true
                )

                if (errorMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        errorMessage!!,
                        color = if (isSuccessMessage) Color(0xFF388E3C) else Color(0xFFD32F2F),
                        fontSize = 14.sp
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Sign Up Button
                Button(
                    onClick = {
                        if (signUpName.isBlank() || signUpEmail.isBlank() || signUpPassword.isBlank()) {
                            errorMessage = "Vui lòng nhập đầy đủ thông tin"
                            isSuccessMessage = false
                            return@Button
                        }
                        if (signUpPassword.length < 6) {
                            errorMessage = "Mật khẩu phải có ít nhất 6 ký tự"
                            isSuccessMessage = false
                            return@Button
                        }
                        isLoading = true
                        onSignUp(signUpEmail.trim(), signUpPassword, signUpName.trim()) { err ->
                            isLoading = false
                            if (err.isEmpty()) {
                                loginEmail = signUpEmail.trim()
                                loginPassword = ""
                                isSignUpMode = false
                                errorMessage = "Tạo tài khoản thành công! Vui lòng đăng nhập."
                                isSuccessMessage = true
                            } else {
                                errorMessage = err
                                isSuccessMessage = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF69B4))
                ) {
                    Text(if (isLoading) "Đang tạo..." else "Đăng ký tài khoản", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Spacer(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFFE0E0E0)))
                    Text("  HOẶC  ", color = Color.Gray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFFE0E0E0)))
                }

                Spacer(Modifier.height(16.dp))

                // Google Button with Logo
                OutlinedButton(
                    onClick = {
                        isLoading = true
                        GoogleAuthHelper.signIn(
                            context = context,
                            onSuccess = { name, email ->
                                isLoading = false
                                onGoogleSignedIn(name, email)
                            },
                            onError = { err ->
                                isLoading = false
                                if (err.isNotEmpty()) {
                                    errorMessage = err
                                    isSuccessMessage = false
                                }
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(Color(0xFFF5F5F5), RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Tiếp tục bằng google", color = Color(0xFF222222), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Switch to Login
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Đã có tài khoản? ", color = Color.Gray, fontSize = 14.sp)
                    TextButton(onClick = { isSignUpMode = false; errorMessage = null }) {
                        Text("Đăng nhập", color = Color(0xFFFF69B4), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

            } else {
                Spacer(Modifier.height(24.dp))

                // Email or Phone TextField
                OutlinedTextField(
                    value = loginEmail,
                    onValueChange = { loginEmail = it; errorMessage = null },
                    placeholder = { Text("Số di động hoặc email", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF69B4),
                        unfocusedBorderColor = Color(0xFFE0E0E0),
                        focusedTextColor = Color(0xFF222222),
                        unfocusedTextColor = Color(0xFF222222),
                        focusedContainerColor = Color(0xFFF8F9FA),
                        unfocusedContainerColor = Color(0xFFF8F9FA)
                    ),
                    singleLine = true
                )

                Spacer(Modifier.height(16.dp))

                // Password TextField
                OutlinedTextField(
                    value = loginPassword,
                    onValueChange = { loginPassword = it; errorMessage = null },
                    placeholder = { Text("Mật khẩu", color = Color.Gray) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF69B4),
                        unfocusedBorderColor = Color(0xFFE0E0E0),
                        focusedTextColor = Color(0xFF222222),
                        unfocusedTextColor = Color(0xFF222222),
                        focusedContainerColor = Color(0xFFF8F9FA),
                        unfocusedContainerColor = Color(0xFFF8F9FA)
                    ),
                    singleLine = true
                )

                if (errorMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        errorMessage!!,
                        color = if (isSuccessMessage) Color(0xFF388E3C) else Color(0xFFD32F2F),
                        fontSize = 14.sp
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Login Button
                Button(
                    onClick = {
                        if (loginEmail.isBlank() || loginPassword.isBlank()) {
                            errorMessage = "Vui lòng nhập đầy đủ thông tin"
                            isSuccessMessage = false
                            return@Button
                        }
                        isLoading = true
                        onLogin(loginEmail.trim(), loginPassword) { err ->
                            isLoading = false
                            errorMessage = err
                            isSuccessMessage = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF69B4))
                ) {
                    Text(if (isLoading) "Đang đăng nhập..." else "Đăng nhập", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(12.dp))

                // Google Button with Logo
                OutlinedButton(
                    onClick = {
                        isLoading = true
                        GoogleAuthHelper.signIn(
                            context = context,
                            onSuccess = { name, email ->
                                isLoading = false
                                onGoogleSignedIn(name, email)
                            },
                            onError = { err ->
                                isLoading = false
                                if (err.isNotEmpty()) {
                                    errorMessage = err
                                    isSuccessMessage = false
                                }
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(Color(0xFFF5F5F5), RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Tiếp tục bằng google", color = Color(0xFF222222), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Forgot Password
                TextButton(onClick = { showForgotDialog = true }) {
                    Text("Quên mật khẩu?", color = Color.Gray, fontSize = 14.sp)
                }

                Spacer(Modifier.height(8.dp))

                // Create Account Link
                TextButton(onClick = { isSignUpMode = true; errorMessage = null }) {
                    Text("Tạo tài khoản mới", color = Color(0xFFFF69B4), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Forgot Password Dialog
    if (showForgotDialog) {
        ForgotPasswordDialog(
            onDismiss = { showForgotDialog = false },
            onReset = { email, onSucc, onErr ->
                onResetPassword(email, onSucc, onErr)
            }
        )
    }
}

@Composable
fun ForgotPasswordDialog(
    onDismiss: () -> Unit,
    onReset: (email: String, () -> Unit, (String) -> Unit) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Quên mật khẩu", color = Color(0xFF222222)) },
        text = {
            Column {
                Text("Nhập email của bạn để nhận liên kết đặt lại mật khẩu.", color = Color.Gray)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email", color = Color.Gray) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (message != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(message!!, color = if (isSuccess) Color(0xFF388E3C) else Color(0xFFD32F2F))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (email.isBlank()) {
                        message = "Vui lòng nhập email"
                        isSuccess = false
                        return@Button
                    }
                    isSending = true
                    onReset(email.trim(), {
                        isSending = false
                        message = "Đã gửi email đặt lại mật khẩu! Vui lòng kiểm tra hộp thư (cả mục Spam/Thư rác)."
                        isSuccess = true
                    }, { err ->
                        isSending = false
                        message = "Gửi thất bại: $err"
                        isSuccess = false
                    })
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF69B4))
            ) {
                Text(if (isSending) "Đang gửi..." else "Gửi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = Color.Gray)
            }
        }
    )
}
