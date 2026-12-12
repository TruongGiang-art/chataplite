package com.chattaplite.app

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object GoogleAuthHelper {
    private const val TAG = "GoogleAuthHelper"
    private const val WEB_CLIENT_ID =
        "990224978172-8ptonhbbuu90iumh26mjq3etk9p21tmm.apps.googleusercontent.com"

    fun signIn(
        context: Context,
        onSuccess: (name: String, email: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(WEB_CLIENT_ID)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val result = credentialManager.getCredential(context, request)
                val credential = result.credential
                if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    Log.e(TAG, "Credential type không hợp lệ: ${credential.type}")
                    onError("Không lấy được thông tin đăng nhập Google")
                    return@launch
                }
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)

                FirebaseAuth.getInstance().signInWithCredential(firebaseCredential)
                    .addOnSuccessListener { authResult ->
                        val user = authResult.user
                        if (user == null) {
                            onError("Không xác thực được với Firebase")
                        } else {
                            onSuccess(user.displayName ?: "Người dùng", user.email ?: "")
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Firebase Auth Google error: ${e.message}", e)
                        onError("Firebase lỗi: ${e.localizedMessage}")
                    }
            } catch (_: GetCredentialCancellationException) {
                // Người dùng hủy chọn tài khoản
                onError("")
            } catch (e: NoCredentialException) {
                Log.e(TAG, "No credential error: ${e.message}", e)
                onError("Không tìm thấy tài khoản Google trên thiết bị")
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In Exception: ${e.message}", e)
                onError("Đăng nhập Google thất bại: ${e.localizedMessage}")
            }
        }
    }
}

