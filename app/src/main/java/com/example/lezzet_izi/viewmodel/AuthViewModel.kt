package com.example.lezzet_izi.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthViewModel : ViewModel() {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private val _isLoggedIn = MutableStateFlow(auth.currentUser != null)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _errorMessage.value = "E-posta ve şifre boş bırakılamaz."
            return
        }
        _isLoading.value = true
        _errorMessage.value = null
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                _isLoading.value = false
                if (task.isSuccessful) {
                    _isLoggedIn.value = true
                } else {
                    _errorMessage.value = task.exception?.localizedMessage ?: "Giriş başarısız."
                }
            }
    }

    fun register(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _errorMessage.value = "Geçerli bir e-posta ve en az 6 haneli şifre girin."
            return
        }
        _isLoading.value = true
        _errorMessage.value = null
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                _isLoading.value = false
                if (task.isSuccessful) {
                    _isLoggedIn.value = true
                } else {
                    _errorMessage.value = task.exception?.localizedMessage ?: "Kayıt başarısız."
                }
            }
    }

    fun logout() {
        auth.signOut()
        _isLoggedIn.value = false
    }
    fun sendPasswordReset(
        email: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) {
            onError("Lütfen e-posta adresinizi girin.")
            return
        }

        FirebaseAuth.getInstance().sendPasswordResetEmail(trimmedEmail)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onSuccess()
                } else {
                    val errorMsg = task.exception?.localizedMessage
                        ?: "Sıfırlama bağlantısı gönderilemedi. E-posta adresini kontrol et."
                    onError(errorMsg)
                }
            }
    }
}