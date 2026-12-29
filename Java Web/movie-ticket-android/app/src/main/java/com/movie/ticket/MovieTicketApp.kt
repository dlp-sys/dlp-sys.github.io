package com.movie.ticket

import android.app.Application
import android.content.Context
import com.movie.ticket.data.local.SessionStore
import com.movie.ticket.data.remote.ApiClient
import com.movie.ticket.data.repository.AdminRepository
import com.movie.ticket.data.repository.AuthRepository
import com.movie.ticket.data.repository.CatalogRepository
import com.movie.ticket.data.repository.MessageRepository
import com.movie.ticket.data.repository.OrderRepository
import com.movie.ticket.data.repository.PromoRepository

/**
 * 轻量服务定位器：集中初始化会话、网络与仓库，避免引入额外的 DI 框架。
 */
object AppGraph {

    lateinit var session: SessionStore
        private set
    lateinit var apiClient: ApiClient
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var catalogRepository: CatalogRepository
        private set
    lateinit var orderRepository: OrderRepository
        private set
    lateinit var promoRepository: PromoRepository
        private set
    lateinit var messageRepository: MessageRepository
        private set
    lateinit var adminRepository: AdminRepository
        private set

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            session = SessionStore(context.applicationContext)
            apiClient = ApiClient(session)
            authRepository = AuthRepository(apiClient)
            catalogRepository = CatalogRepository(apiClient)
            orderRepository = OrderRepository(apiClient)
            promoRepository = PromoRepository(apiClient)
            messageRepository = MessageRepository(apiClient)
            adminRepository = AdminRepository(apiClient)
            initialized = true
        }
    }
}

class MovieTicketApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
