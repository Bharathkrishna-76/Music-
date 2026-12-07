package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AuthRepository
import com.example.domain.model.AudioQuality
import com.example.domain.model.UserProfile
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
    val isSplashVisible: Boolean = true,
    val isSigningIn: Boolean = false,
    val authError: String? = null,
    val isTrustedAdmin: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val currentUser: StateFlow<FirebaseUser?> = authRepository.observeAuthUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), authRepository.currentUser())

    val appSettings = preferencesDataStore.settingsFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            com.example.data.local.AppSettings()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val userProfile: StateFlow<UserProfile?> = currentUser
        .flatMapLatest { user ->
            if (user == null) {
                _uiState.value = _uiState.value.copy(isTrustedAdmin = false)
                flowOf(null)
            } else {
                viewModelScope.launch {
                    runCatching { authRepository.ensureUserProfile(user) }
                    val admin = authRepository.resolveIsTrustedAdmin(user)
                    _uiState.value = _uiState.value.copy(isTrustedAdmin = admin)
                }
                authRepository.observeUserProfile(user.uid)
                    .catch { emit(null) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun finishSplashAndAttemptAutoSignIn(context: Context) {
        viewModelScope.launch {
            val accepted = runCatching {
                preferencesDataStore.settingsFlow.first().termsAccepted
            }.getOrDefault(false)
            if (accepted) {
                runCatching { authRepository.attemptSilentAutoSignIn(context) }
            }
            kotlinx.coroutines.delay(1400L)
            _uiState.value = _uiState.value.copy(isSplashVisible = false)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesDataStore.setOnboardingCompleted(true)
        }
    }

    fun acceptTerms() {
        viewModelScope.launch {
            preferencesDataStore.setTermsAccepted(true)
        }
    }

    fun signInWithGoogle(activity: Activity) {
        if (_uiState.value.isSigningIn) return
        _uiState.value = _uiState.value.copy(isSigningIn = true, authError = null)
        viewModelScope.launch {
            val result = authRepository.signInWithGoogleInteractive(activity)
            result.onSuccess { user ->
                preferencesDataStore.setTermsAccepted(true)
                preferencesDataStore.setSkipAuthRequested(false)
                runCatching { authRepository.ensureUserProfile(user) }
                val admin = authRepository.resolveIsTrustedAdmin(user)
                _uiState.value = _uiState.value.copy(
                    isSigningIn = false,
                    authError = null,
                    isTrustedAdmin = admin
                )
            }.onFailure { error ->
                if (error is CancellationException) throw error
                val msg = if (error is GetCredentialCancellationException) {
                    "Sign-in cancelled. Please select a Google account to continue."
                } else {
                    error.localizedMessage ?: "Google Sign-In failed. Please try again."
                }
                _uiState.value = _uiState.value.copy(
                    isSigningIn = false,
                    authError = msg
                )
            }
        }
    }

    fun clearAuthError() {
        _uiState.value = _uiState.value.copy(authError = null)
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            authRepository.signOut(context)
            preferencesDataStore.setSkipAuthRequested(false)
            _uiState.value = _uiState.value.copy(isTrustedAdmin = false, authError = null)
        }
    }
}
