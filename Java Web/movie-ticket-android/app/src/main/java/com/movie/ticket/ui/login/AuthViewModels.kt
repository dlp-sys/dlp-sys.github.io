package com.movie.ticket.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.local.SessionStore
import com.movie.ticket.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginState(
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val success: Boolean = false
)

class LoginViewModel(
    private val repository: AuthRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    fun login(username: String, password: String) {
        if (username.isBlank()) {
            _state.update { it.copy(message = "请输入用户名") }
            return
        }
        if (password.isBlank()) {
            _state.update { it.copy(message = "请输入密码") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { repository.login(username, password) }
                .onSuccess { result ->
                    val token = result.token
                    if (token.isNullOrBlank()) {
                        _state.update { it.copy(loading = false, error = "登录失败：未获取到登录令牌") }
                    } else {
                        session.saveLogin(token, result.user)
                        _state.update { it.copy(loading = false, success = true, message = "登录成功") }
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.message ?: "登录失败，请稍后重试")
                    }
                }
        }
    }

    fun notify(text: String) {
        _state.update { it.copy(message = text) }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}

data class RegisterState(
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val success: Boolean = false
)

class RegisterViewModel(
    private val repository: AuthRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _state = MutableStateFlow(RegisterState())
    val state: StateFlow<RegisterState> = _state.asStateFlow()

    fun register(
        username: String,
        password: String,
        phone: String,
        email: String,
        nickname: String
    ) {
        val error = validate(username, password, phone, email)
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { repository.register(username, password, phone, email, nickname) }
                .onSuccess { result ->
                    val token = result.token
                    if (token.isNullOrBlank()) {
                        _state.update { it.copy(loading = false, error = "注册成功但未获取到登录令牌") }
                    } else {
                        session.saveLogin(token, result.user)
                        _state.update { it.copy(loading = false, success = true, message = "注册成功，已自动登录") }
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.message ?: "注册失败，请稍后重试")
                    }
                }
        }
    }

    private fun validate(
        username: String,
        password: String,
        phone: String,
        email: String
    ): String? {
        if (username.trim().length < 3) return "用户名长度须为 3-50 个字符"
        if (password.length < 6) return "密码长度须为 6-64 个字符"
        if (!Regex("^1[3-9]\\d{9}$").matches(phone.trim())) return "请输入正确的手机号"
        if (email.isNotBlank() && !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())) {
            return "邮箱格式不正确"
        }
        return null
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
