package org.umn.yumi.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.repository.AuthRepository

class LoginViewModel : ViewModel() {

    private val repository = AuthRepository()

    var identifier by mutableStateOf("")
    var password by mutableStateOf("")
    var isPasswordVisible by mutableStateOf(false)
    var isRememberMeChecked by mutableStateOf(true)
    var showErrorNotice by mutableStateOf(false)
    var errorMessage by mutableStateOf("Periksa kembali email dan kata sandi Anda.")
    var isLoading by mutableStateOf(false)

    /** One-shot event: View memanggil onLoginSuccess() lalu menandainya sudah dikonsumsi. */
    var navigateAfterLogin by mutableStateOf(false)
        private set

    fun consumeNavigation() {
        navigateAfterLogin = false
    }

    fun onLoginClick() {
        if (identifier.isBlank() || password.isBlank()) {
            errorMessage = "Mohon isi email dan kata sandi Anda."
            showErrorNotice = true
        } else {
            isLoading = true
            showErrorNotice = false
            repository.signInWithEmail(
                email = identifier.trim(),
                password = password,
                onSuccess = {
                    isLoading = false
                    navigateAfterLogin = true
                },
                onFailure = { message ->
                    isLoading = false
                    errorMessage = message
                    showErrorNotice = true
                },
            )
        }
    }

    fun signInWithGoogle(context: Context) {
        isLoading = true
        showErrorNotice = false
        viewModelScope.launch {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            val webClientId = if (resId != 0) context.getString(resId) else ""

            if (webClientId.isEmpty()) {
                isLoading = false
                errorMessage = "Web Client ID tidak ditemukan. Pastikan google-services.json sudah terpasang."
                showErrorNotice = true
                return@launch
            }

            val result = repository.signInWithGoogle(context, webClientId)
            isLoading = false

            if (result.isSuccess) {
                navigateAfterLogin = true
            } else {
                errorMessage = result.exceptionOrNull()?.localizedMessage
                    ?: "Gagal melakukan Google Sign-In."
                showErrorNotice = true
            }
        }
    }
}
