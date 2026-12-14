package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.UserProfile
import com.example.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    val currentUser: StateFlow<FirebaseUser?> = authRepository.authStateFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(errorMessage = "অনুগ্রহ করে ইমেইল ও পাসওয়ার্ড লিখুন।")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val res = authRepository.signInWithEmail(email, password)
            _uiState.value = res.fold(
                onSuccess = { AuthUiState(isLoading = false) },
                onFailure = { err ->
                    AuthUiState(
                        isLoading = false,
                        errorMessage = mapAuthError(err)
                    )
                }
            )
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        phone: String,
        photoURL: String,
        bloodGroup: String,
        address: String
    ) {
        if (name.isBlank() || email.isBlank() || password.length < 6 || phone.isBlank()) {
            _uiState.value = AuthUiState(
                errorMessage = "নাম, বৈধ ইমেইল, ফোন নম্বর এবং কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড দিন।"
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val res = authRepository.registerWithEmail(
                name = name,
                email = email,
                password = password,
                phone = phone,
                photoURL = photoURL,
                bloodGroup = bloodGroup,
                address = address
            )
            _uiState.value = res.fold(
                onSuccess = { AuthUiState(isLoading = false) },
                onFailure = { err ->
                    AuthUiState(
                        isLoading = false,
                        errorMessage = mapAuthError(err)
                    )
                }
            )
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _uiState.value = AuthUiState(errorMessage = "পাসওয়ার্ড রিসেট করতে আপনার ইমেইল লিখুন।")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            val res = authRepository.sendPasswordReset(email)
            _uiState.value = res.fold(
                onSuccess = {
                    AuthUiState(
                        isLoading = false,
                        infoMessage = "পাসওয়ার্ড রিসেট লিংক আপনার ইমেইলে পাঠানো হয়েছে।"
                    )
                },
                onFailure = { err ->
                    AuthUiState(isLoading = false, errorMessage = mapAuthError(err))
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, infoMessage = null)
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    private fun mapAuthError(err: Throwable): String {
        val msg = err.localizedMessage ?: return "লগইন বা নিবন্ধন ব্যর্থ হয়েছে।"
        return when {
            msg.contains("password", ignoreCase = true) && msg.contains("invalid", ignoreCase = true) ->
                "ইমেইল বা পাসওয়ার্ড সঠিক নয়।"
            msg.contains("no user record", ignoreCase = true) || msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ->
                "ইমেইল বা পাসওয়ার্ড সঠিক নয়।"
            msg.contains("email address is already in use", ignoreCase = true) ->
                "এই ইমেইল দিয়ে আগেই অ্যাকাউন্ট তৈরি করা হয়েছে।"
            msg.contains("badly formatted", ignoreCase = true) ->
                "সঠিক ইমেইল ঠিকানা লিখুন।"
            msg.contains("network", ignoreCase = true) ->
                "ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
            else -> msg
        }
    }
}
