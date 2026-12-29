package com.movie.ticket.data.local

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.Gson
import com.movie.ticket.BuildConfig
import com.movie.ticket.data.model.UserInfo

/**
 * 登录态、用户信息与服务器地址的本地持久化。
 * token / user / baseUrl 使用 Compose 状态，界面可自动响应登录与资料变化。
 */
class SessionStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    var token: String? by mutableStateOf(prefs.getString(KEY_TOKEN, null))
        private set

    var user: UserInfo? by mutableStateOf(readUser())
        private set

    var baseUrl: String by mutableStateOf(
        prefs.getString(KEY_BASE_URL, BuildConfig.DEFAULT_API_BASE_URL) ?: BuildConfig.DEFAULT_API_BASE_URL
    )
        private set

    val isLoggedIn: Boolean get() = !token.isNullOrBlank()

    fun saveLogin(newToken: String, newUser: UserInfo?) {
        token = newToken
        user = newUser
        prefs.edit()
            .putString(KEY_TOKEN, newToken)
            .putString(KEY_USER, newUser?.let { gson.toJson(it) })
            .apply()
    }

    fun updateUser(newUser: UserInfo?) {
        user = newUser
        prefs.edit().putString(KEY_USER, newUser?.let { gson.toJson(it) }).apply()
    }

    fun saveBaseUrl(url: String) {
        baseUrl = url
        prefs.edit().putString(KEY_BASE_URL, url).apply()
    }

    fun clear() {
        token = null
        user = null
        prefs.edit().remove(KEY_TOKEN).remove(KEY_USER).apply()
    }

    private fun readUser(): UserInfo? {
        val raw = prefs.getString(KEY_USER, null) ?: return null
        return runCatching { gson.fromJson(raw, UserInfo::class.java) }.getOrNull()
    }

    private companion object {
        const val PREFS_NAME = "movie_ticket_session"
        const val KEY_TOKEN = "jwt_token"
        const val KEY_USER = "user_json"
        const val KEY_BASE_URL = "api_base_url"
    }
}
