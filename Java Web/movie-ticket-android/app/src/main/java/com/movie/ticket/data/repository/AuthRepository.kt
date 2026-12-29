package com.movie.ticket.data.repository

import com.movie.ticket.data.model.ChangePasswordRequest
import com.movie.ticket.data.model.LoginRequest
import com.movie.ticket.data.model.LoginResult
import com.movie.ticket.data.model.MyMember
import com.movie.ticket.data.model.RegisterRequest
import com.movie.ticket.data.model.UpdateProfileRequest
import com.movie.ticket.data.model.UserInfo
import com.movie.ticket.data.remote.ApiClient

class AuthRepository(private val client: ApiClient) {

    suspend fun login(username: String, password: String): LoginResult =
        client.execute { client.api.login(LoginRequest(username.trim(), password)) }

    suspend fun register(
        username: String,
        password: String,
        phone: String,
        email: String?,
        nickname: String?
    ): LoginResult = client.execute {
        client.api.register(
            RegisterRequest(
                username = username.trim(),
                password = password,
                phone = phone.trim(),
                email = email?.trim()?.takeIf { it.isNotEmpty() },
                nickname = nickname?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }

    suspend fun logout() {
        runCatching { client.execute { client.api.logout() } }
    }

    suspend fun profile(): UserInfo = client.execute { client.api.getProfile() }

    suspend fun updateProfile(request: UpdateProfileRequest): UserInfo =
        client.execute { client.api.updateProfile(request) }

    suspend fun changePassword(oldPassword: String, newPassword: String) {
        client.execute { client.api.changePassword(ChangePasswordRequest(oldPassword, newPassword)) }
    }

    suspend fun member(): MyMember = client.execute { client.api.myMember() }
}
