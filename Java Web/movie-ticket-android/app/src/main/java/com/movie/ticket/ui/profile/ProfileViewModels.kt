package com.movie.ticket.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.local.SessionStore
import com.movie.ticket.data.model.MyMember
import com.movie.ticket.data.model.UserInfo
import com.movie.ticket.data.remote.queryMap
import com.movie.ticket.data.repository.AuthRepository
import com.movie.ticket.data.repository.CatalogRepository
import com.movie.ticket.data.repository.MessageRepository
import com.movie.ticket.data.repository.OrderRepository
import com.movie.ticket.data.repository.PromoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileState(
    val loading: Boolean = false,
    val member: MyMember? = null,
    val orderTotal: Long = 0,
    val orderPaid: Long = 0,
    val orderPending: Long = 0,
    val spent: Double = 0.0,
    val couponCount: Int = 0,
    val favoriteCount: Long = 0,
    val wishCount: Long = 0,
    val unreadCount: Int = 0,
    val message: String? = null,
    val error: String? = null
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val orderRepository: OrderRepository,
    private val promoRepository: PromoRepository,
    private val catalogRepository: CatalogRepository,
    private val messageRepository: MessageRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = _state.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        if (!session.isLoggedIn) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { authRepository.profile() }.onSuccess { session.updateUser(it) }
            val member = runCatching { authRepository.member() }.getOrNull()
            val orders = runCatching {
                orderRepository.orders(queryMap("pageNum" to 1, "pageSize" to 100))
            }.getOrNull()
            val records = orders?.items().orEmpty()
            val coupons = runCatching { promoRepository.myCoupons(0) }.getOrDefault(emptyList())
            val favorites = runCatching {
                catalogRepository.favorites(queryMap("pageNum" to 1, "pageSize" to 1))
            }.getOrNull()
            val wishes = runCatching {
                catalogRepository.wishes(queryMap("pageNum" to 1, "pageSize" to 1))
            }.getOrNull()
            val unread = runCatching { messageRepository.unreadCount() }.getOrDefault(0)
            _state.update {
                it.copy(
                    loading = false,
                    member = member,
                    orderTotal = orders?.total ?: records.size.toLong(),
                    orderPaid = records.count { order -> order.orderStatus == 2 || order.orderStatus == 5 }
                        .toLong(),
                    orderPending = records.count { order -> order.orderStatus == 1 }.toLong(),
                    spent = records.filter { order ->
                        order.orderStatus == 2 || order.orderStatus == 5 || order.payStatus == 1
                    }.sumOf { order -> order.payAmount ?: 0.0 },
                    couponCount = coupons.size,
                    favoriteCount = favorites?.total ?: 0,
                    wishCount = wishes?.total ?: 0,
                    unreadCount = unread
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            session.clear()
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}

data class MemberState(
    val loading: Boolean = true,
    val error: String? = null,
    val member: MyMember? = null
)

class MemberViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(MemberState())
    val state: StateFlow<MemberState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { repository.member() }
                .onSuccess { member ->
                    _state.update { it.copy(loading = false, member = member) }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.message ?: "会员信息加载失败")
                    }
                }
        }
    }
}

data class EditProfileState(
    val loading: Boolean = true,
    val profile: UserInfo? = null,
    val savingProfile: Boolean = false,
    val savingPassword: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

class EditProfileViewModel(
    private val repository: AuthRepository,
    private val session: SessionStore
) : ViewModel() {

    private val _state = MutableStateFlow(EditProfileState(profile = session.user))
    val state: StateFlow<EditProfileState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { repository.profile() }
                .onSuccess { user ->
                    session.updateUser(user)
                    _state.update { it.copy(loading = false, profile = user) }
                }
                .onFailure {
                    _state.update { it.copy(loading = false, profile = session.user) }
                }
        }
    }

    fun saveProfile(
        nickname: String,
        phone: String,
        email: String,
        gender: Int
    ) {
        if (!phone.isBlank() && !Regex("^1[3-9]\\d{9}$").matches(phone.trim())) {
            _state.update { it.copy(error = "手机号格式不正确") }
            return
        }
        if (email.isNotBlank() && !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())) {
            _state.update { it.copy(error = "邮箱格式不正确") }
            return
        }
        if (_state.value.savingProfile) return
        viewModelScope.launch {
            _state.update { it.copy(savingProfile = true, error = null) }
            runCatching {
                repository.updateProfile(
                    com.movie.ticket.data.model.UpdateProfileRequest(
                        nickname = nickname.trim().takeIf { it.isNotEmpty() },
                        phone = phone.trim().takeIf { it.isNotEmpty() },
                        email = email.trim().takeIf { it.isNotEmpty() },
                        gender = gender
                    )
                )
            }.onSuccess { user ->
                session.updateUser(user)
                _state.update {
                    it.copy(savingProfile = false, profile = user, message = "个人信息已更新")
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(savingProfile = false, error = throwable.message ?: "保存失败")
                }
            }
        }
    }

    fun savePassword(oldPassword: String, newPassword: String) {
        if (oldPassword.isBlank()) {
            _state.update { it.copy(error = "请输入原密码") }
            return
        }
        if (newPassword.length < 6) {
            _state.update { it.copy(error = "新密码长度须为 6-64 个字符") }
            return
        }
        if (_state.value.savingPassword) return
        viewModelScope.launch {
            _state.update { it.copy(savingPassword = true, error = null) }
            runCatching { repository.changePassword(oldPassword, newPassword) }
                .onSuccess {
                    _state.update { it.copy(savingPassword = false, message = "密码修改成功") }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(savingPassword = false, error = throwable.message ?: "密码修改失败")
                    }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
