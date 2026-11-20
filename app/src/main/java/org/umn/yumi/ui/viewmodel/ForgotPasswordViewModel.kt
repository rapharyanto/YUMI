package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.yumi.data.repository.AuthRepository

class ForgotPasswordViewModel : ViewModel() {

    private val repository = AuthRepository()

    var email by mutableStateOf("")
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf("")
    var isSuccess by mutableStateOf(false)

    fun onSubmitClick() {
        if (email.isBlank()) {
            errorMessage = "Mohon masukkan alamat email kamu."
            return
        }

        isLoading = true
        errorMessage = ""
        isSuccess = false

        repository.sendPasswordReset(
            email = email.trim(),
            onSuccess = {
                isLoading = false
                isSuccess = true
            },
            onFailure = { message ->
                isLoading = false
                errorMessage = message
            },
        )
    }
}
