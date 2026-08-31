package com.gilgitlingo.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gilgitlingo.app.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    val authRepo: AuthRepository
) : ViewModel() {

    val currentUser: StateFlow<FirebaseUser?> = authRepo.currentUser
    val isGuest: StateFlow<Boolean> = authRepo.isGuest
    val isAdmin: StateFlow<Boolean> = authRepo.isAdmin

    var isSignUpMode by mutableStateOf(false)
    var displayName by mutableStateOf("")
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var confirmPassword by mutableStateOf("")
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
    var successMessage by mutableStateOf<String?>(null)

    // Inline validation helpers
    val isEmailValid: Boolean
        get() = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    val isPasswordStrong: Boolean
        get() = password.length >= 6

    val doPasswordsMatch: Boolean
        get() = password == confirmPassword

    fun onAuthAction(onSuccess: () -> Unit) {
        errorMessage = null
        successMessage = null

        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Please fill in all required fields."
            return
        }

        if (!isEmailValid) {
            errorMessage = "Please enter a valid email address."
            return
        }

        if (isSignUpMode) {
            if (displayName.isBlank()) {
                errorMessage = "Please enter your display name."
                return
            }
            if (!isPasswordStrong) {
                errorMessage = "Password must be at least 6 characters long."
                return
            }
            if (!doPasswordsMatch) {
                errorMessage = "Passwords do not match."
                return
            }
        }

        viewModelScope.launch {
            isLoading = true
            val result = if (isSignUpMode) {
                authRepo.signUp(displayName, email, password)
            } else {
                authRepo.signIn(email, password)
            }

            isLoading = false
            result.onSuccess {
                onSuccess()
            }.onFailure { e ->
                errorMessage = formatFirebaseError(e)
            }
        }
    }

    fun continueAsGuest(onSuccess: () -> Unit) {
        authRepo.setGuestMode(true)
        onSuccess()
    }

    fun signInWithGoogle(idToken: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            authRepo.signInWithGoogle(idToken)
                .onSuccess { onSuccess() }
                .onFailure { errorMessage = it.message ?: "Google sign-in failed" }
            isLoading = false
        }
    }

    fun sendSignInLink(packageName: String) {
        if (email.isBlank() || !isEmailValid) {
            errorMessage = "Please enter a valid email address."
            return
        }
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            authRepo.sendSignInLink(email, packageName)
                .onSuccess { successMessage = "Sign-in link sent to your email!" }
                .onFailure { errorMessage = it.message ?: "Failed to send sign-in link" }
            isLoading = false
        }
    }

    fun handleSignInLink(link: String, email: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            authRepo.signInWithEmailLink(email, link)
                .onSuccess { onSuccess() }
                .onFailure { errorMessage = it.message ?: "Email link sign-in failed" }
            isLoading = false
        }
    }

    fun sendPasswordReset(resetEmail: String, onComplete: () -> Unit) {
        if (resetEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(resetEmail.trim()).matches()) {
            errorMessage = "Please enter a valid email address for password reset."
            return
        }

        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            authRepo.sendPasswordReset(resetEmail)
                .onSuccess {
                    successMessage = "Password reset email sent! Check your inbox."
                    onComplete()
                }
                .onFailure { e ->
                    errorMessage = formatFirebaseError(e)
                }
            isLoading = false
        }
    }

    fun signOut() {
        authRepo.signOut()
    }

    fun deleteAccount(onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            authRepo.deleteAccount()
                .onSuccess { onSuccess() }
                .onFailure { errorMessage = formatFirebaseError(it) }
            isLoading = false
        }
    }

    private fun formatFirebaseError(e: Throwable): String {
        val msg = e.message ?: ""
        return when {
            msg.contains("The email address is badly formatted", true) -> "Invalid email format."
            msg.contains("There is no user record", true) || msg.contains("invalid-credential", true) -> "Invalid email or password."
            msg.contains("The email address is already in use", true) -> "An account with this email already exists."
            msg.contains("network error", true) -> "Network error. Please check your internet connection."
            else -> msg
        }
    }
}
