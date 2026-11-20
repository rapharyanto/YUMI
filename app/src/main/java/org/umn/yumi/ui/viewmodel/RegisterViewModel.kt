package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.yumi.data.repository.AuthRepository

class RegisterViewModel : ViewModel() {

    private val repository = AuthRepository()

    var fullName by mutableStateOf("")
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var confirmPassword by mutableStateOf("")
    var isPasswordVisible by mutableStateOf(false)
    var isConfirmPasswordVisible by mutableStateOf(false)
    var agreeTerms by mutableStateOf(true)
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf("")

    var navigateAfterRegister by mutableStateOf(false)
        private set

    fun consumeNavigation() {
        navigateAfterRegister = false
    }

    fun onRegisterClick() {
        if (fullName.isBlank() || email.isBlank() || password.isBlank()) {
            errorMessage = "Mohon lengkapi seluruh data."
            return
        }
        if (password != confirmPassword) {
            errorMessage = "Konfirmasi kata sandi tidak cocok."
            return
        }
        if (password.length < 8) {
            errorMessage = "Kata sandi minimal 8 karakter."
            return
        }
        if (!agreeTerms) {
            errorMessage = "Anda harus menyetujui Syarat & Ketentuan."
            return
        }

        isLoading = true
        errorMessage = ""

        repository.createAccount(
            email = email.trim(),
            password = password,
            displayName = fullName.trim(),
            onSuccess = {
                isLoading = false
                navigateAfterRegister = true
            },
            onFailure = { message ->
                isLoading = false
                errorMessage = message
            },
            onProfileError = {
                isLoading = false
                errorMessage = "Gagal memperbarui profil pengguna."
            },
        )
    }
}
