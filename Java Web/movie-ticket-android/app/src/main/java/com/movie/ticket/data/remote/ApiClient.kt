package com.movie.ticket.data.remote

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.movie.ticket.BuildConfig
import com.movie.ticket.data.local.SessionStore
import com.movie.ticket.data.model.ApiResponse
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, override val message: String) : Exception(message)

/**
 * Retrofit 客户端：统一注入 JWT、解析 { code, message, data }、映射网络/业务异常。
 */
class ApiClient(private val session: SessionStore) {

    private val gson = GsonBuilder().create()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val builder = chain.request().newBuilder()
            val token = session.token
            if (!token.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $token")
            }
            chain.proceed(builder.build())
        }
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
        )
        .build()

    private var retrofit: Retrofit = createRetrofit(normalize(session.baseUrl))

    var api: ApiService = retrofit.create(ApiService::class.java)
        private set

    /** 管理端接口（同一 Retrofit 实例，复用 JWT 拦截器） */
    var adminApi: AdminApiService = retrofit.create(AdminApiService::class.java)
        private set

    /** 修改服务器地址并重建 Retrofit（登录页「服务器」入口使用） */
    fun updateBaseUrl(raw: String): String {
        val normalized = normalize(raw)
        session.saveBaseUrl(normalized)
        retrofit = createRetrofit(normalized)
        api = retrofit.create(ApiService::class.java)
        adminApi = retrofit.create(AdminApiService::class.java)
        return normalized
    }

    /** 后端业务成功返回 data；失败抛出 ApiException */
    suspend fun <T> execute(call: suspend () -> ApiResponse<T>): T {
        return try {
            val response = call()
            if (response.code == 200) {
                @Suppress("UNCHECKED_CAST")
                (response.data ?: Unit) as T
            } else {
                if (response.code == 401) session.clear()
                throw ApiException(response.code, response.message ?: "请求失败")
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 401) session.clear()
            throw ApiException(e.code(), parseHttpMessage(e))
        } catch (e: IOException) {
            throw ApiException(-1, "网络连接异常，请检查网络或服务器地址")
        } catch (e: Exception) {
            throw ApiException(-1, e.message ?: "请求处理失败")
        }
    }

    private fun createRetrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    private fun normalize(raw: String): String {
        var value = raw.trim()
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "http://$value"
        }
        if (!value.endsWith("/")) value += "/"
        return value
    }

    private fun parseHttpMessage(e: HttpException): String {
        val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val text = JsonParser.parseString(raw).asJsonObject.get("message")?.asString
                if (!text.isNullOrBlank()) return text
            }
        }
        return when (e.code()) {
            401 -> "登录已失效，请重新登录"
            403 -> "无权限访问"
            404 -> "资源不存在"
            else -> "请求失败（HTTP ${e.code()}）"
        }
    }
}

/** Query 参数拼装，null 值自动忽略 */
fun queryMap(vararg pairs: Pair<String, Any?>): Map<String, String> {
    val map = LinkedHashMap<String, String>()
    pairs.forEach { (key, value) ->
        if (value != null) map[key] = value.toString()
    }
    return map
}

fun Map<String, Any>.asInt(key: String): Int? = (this[key] as? Number)?.toInt()

fun Map<String, Any>.asBool(key: String): Boolean {
    val value = this[key] ?: return false
    return value as? Boolean ?: value.toString().equals("true", ignoreCase = true)
}

fun Map<String, Any>.asText(key: String): String? = this[key]?.toString()
