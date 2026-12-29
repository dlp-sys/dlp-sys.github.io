package com.movie.ticket.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.model.AdminMovie
import com.movie.ticket.data.model.AdminStatistics
import com.movie.ticket.data.model.AdminTicket
import com.movie.ticket.data.model.Order
import com.movie.ticket.data.model.TicketStats
import com.movie.ticket.data.model.TicketVerifyResult
import com.movie.ticket.data.model.UserInfo
import com.movie.ticket.data.remote.asInt
import com.movie.ticket.data.remote.queryMap
import com.movie.ticket.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------- 管理后台首页：验票统计 + 数据概览 ----------------

data class AdminHomeState(
    val loading: Boolean = true,
    val error: String? = null,
    val ticketStats: TicketStats? = null,
    val statistics: AdminStatistics? = null,
    val busy: Boolean = false,
    val message: String? = null
)

class AdminHomeViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminHomeState())
    val state: StateFlow<AdminHomeState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching {
                val stats = repository.ticketStats()
                // 统计数据缺少时不影响验票能力
                val statistics = runCatching { repository.statistics() }.getOrNull()
                stats to statistics
            }.onSuccess { (stats, statistics) ->
                _state.update {
                    it.copy(loading = false, error = null, ticketStats = stats, statistics = statistics)
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(loading = false, error = throwable.message ?: "管理数据加载失败")
                }
            }
        }
    }

    /** 手动触发超时未核验电子票过期 */
    fun expireTickets() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { repository.expireTickets() }
                .onSuccess { result ->
                    val count = result.asInt("expired") ?: 0
                    _state.update { it.copy(busy = false, message = "已处理超时电子票 $count 张") }
                    load()
                }
                .onFailure { throwable ->
                    _state.update { it.copy(busy = false, message = throwable.message ?: "操作失败") }
                }
        }
    }

    /** 清理过期订单（未支付订单删除、已结束已支付订单归档） */
    fun cleanupExpiredOrders() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { repository.cleanupExpiredOrders() }
                .onSuccess { result ->
                    val deleted = result.asInt("deleted") ?: 0
                    val archived = result.asInt("archived") ?: 0
                    val skipped = result.asInt("skipped") ?: 0
                    _state.update {
                        it.copy(
                            busy = false,
                            message = "清理完成：删除 $deleted 笔、归档 $archived 笔、跳过 $skipped 笔"
                        )
                    }
                    load()
                }
                .onFailure { throwable ->
                    _state.update { it.copy(busy = false, message = throwable.message ?: "清理失败") }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}

// ---------------- 扫码验票 ----------------

data class AdminVerifyState(
    val verifying: Boolean = false,
    val code: String = "",
    val result: TicketVerifyResult? = null,
    val error: String? = null,
    val history: List<TicketVerifyResult> = emptyList()
)

class AdminVerifyViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminVerifyState())
    val state: StateFlow<AdminVerifyState> = _state.asStateFlow()

    fun onCodeChange(value: String) {
        _state.update { it.copy(code = value) }
    }

    /** 扫码与手动输码共用的核销入口 */
    fun verify(code: String) {
        val input = code.trim()
        if (input.isEmpty() || _state.value.verifying) return
        viewModelScope.launch {
            _state.update { it.copy(verifying = true, error = null) }
            runCatching { repository.verifyTicket(input) }
                .onSuccess { result ->
                    _state.update {
                        it.copy(
                            verifying = false,
                            result = result,
                            error = null,
                            code = "",
                            history = (listOf(result) + it.history).take(10)
                        )
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(
                            verifying = false,
                            result = null,
                            error = throwable.message ?: "核销失败"
                        )
                    }
                }
        }
    }

    /** 关闭结果卡片，恢复继续扫码 */
    fun reset() {
        _state.update { it.copy(result = null, error = null) }
    }
}

// ---------------- 电子票管理 ----------------

data class AdminTicketState(
    val loading: Boolean = true,
    val error: String? = null,
    val tickets: List<AdminTicket> = emptyList(),
    val total: Long = 0,
    val pageNum: Long = 1,
    val pageSize: Long = 10,
    val status: Int? = null,
    val keyword: String = "",
    val busyId: Long? = null,
    val message: String? = null
)

class AdminTicketsViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminTicketState())
    val state: StateFlow<AdminTicketState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(reset: Boolean = true) {
        val page = if (reset) 1 else _state.value.pageNum + 1
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching {
                repository.tickets(
                    queryMap(
                        "pageNum" to page,
                        "pageSize" to _state.value.pageSize,
                        "status" to _state.value.status,
                        "keyword" to _state.value.keyword.trim().takeIf { it.isNotEmpty() }
                    )
                )
            }.onSuccess { result ->
                _state.update {
                    it.copy(
                        loading = false,
                        pageNum = page,
                        total = result.total,
                        tickets = if (reset) result.items() else it.tickets + result.items()
                    )
                }
            }.onFailure { throwable ->
                _state.update { it.copy(loading = false, error = throwable.message ?: "电子票加载失败") }
            }
        }
    }

    fun onKeywordChange(value: String) {
        _state.update { it.copy(keyword = value) }
    }

    fun search() {
        _state.update { it.copy(tickets = emptyList(), pageNum = 1) }
        load(reset = true)
    }

    fun setStatus(status: Int?) {
        if (_state.value.status == status) return
        _state.update { it.copy(status = status, tickets = emptyList(), pageNum = 1) }
        load(reset = true)
    }

    /** 直接核销列表中选中的电子票 */
    fun verify(ticket: AdminTicket) {
        if (_state.value.busyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyId = ticket.id) }
            runCatching { repository.verifyTicketById(ticket.id) }
                .onSuccess { result ->
                    _state.update {
                        it.copy(
                            busyId = null,
                            message = "核销成功：${result.seatCode ?: ticket.ticketNo} · ${result.movieName ?: ""}"
                        )
                    }
                    load(reset = true)
                }
                .onFailure { throwable ->
                    _state.update { it.copy(busyId = null, message = throwable.message ?: "核销失败") }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}

// ---------------- 订单管理 ----------------

data class AdminOrderState(
    val loading: Boolean = true,
    val error: String? = null,
    val orders: List<Order> = emptyList(),
    val total: Long = 0,
    val pageNum: Long = 1,
    val pageSize: Long = 10,
    val status: Int? = null,
    val busy: Boolean = false,
    val preview: Map<String, Any>? = null,
    val previewTip: String? = null,
    val message: String? = null
)

class AdminOrdersViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminOrderState())
    val state: StateFlow<AdminOrderState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(reset: Boolean = true) {
        val page = if (reset) 1 else _state.value.pageNum + 1
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching {
                repository.orders(
                    queryMap(
                        "pageNum" to page,
                        "pageSize" to _state.value.pageSize,
                        "orderStatus" to _state.value.status
                    )
                )
            }.onSuccess { result ->
                _state.update {
                    it.copy(
                        loading = false,
                        pageNum = page,
                        total = result.total,
                        orders = if (reset) result.items() else it.orders + result.items()
                    )
                }
            }.onFailure { throwable ->
                _state.update { it.copy(loading = false, error = throwable.message ?: "订单加载失败") }
            }
        }
    }

    fun setStatus(status: Int?) {
        if (_state.value.status == status) return
        _state.update { it.copy(status = status, orders = emptyList(), pageNum = 1) }
        load(reset = true)
    }

    /** 预览可清理的过期订单 */
    fun previewCleanup() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { repository.previewExpiredOrders() }
                .onSuccess { result ->
                    val count = result.asInt("count") ?: 0
                    val deletable = result.asInt("deletable") ?: 0
                    val archivable = result.asInt("archivable") ?: 0
                    _state.update {
                        it.copy(
                            busy = false,
                            preview = result,
                            previewTip = "可清理 $count 笔：删除未支付 $deletable 笔、归档已结束已支付 $archivable 笔"
                        )
                    }
                }
                .onFailure { throwable ->
                    _state.update { it.copy(busy = false, message = throwable.message ?: "预览失败") }
                }
        }
    }

    fun confirmCleanup() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, preview = null, previewTip = null) }
            runCatching { repository.cleanupExpiredOrders() }
                .onSuccess { result ->
                    val deleted = result.asInt("deleted") ?: 0
                    val archived = result.asInt("archived") ?: 0
                    val skipped = result.asInt("skipped") ?: 0
                    _state.update {
                        it.copy(
                            busy = false,
                            message = "清理完成：删除 $deleted 笔、归档 $archived 笔、跳过 $skipped 笔"
                        )
                    }
                    load(reset = true)
                }
                .onFailure { throwable ->
                    _state.update { it.copy(busy = false, message = throwable.message ?: "清理失败") }
                }
        }
    }

    fun dismissPreview() {
        _state.update { it.copy(preview = null, previewTip = null) }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}

// ---------------- 影片管理 ----------------

data class AdminMovieState(
    val loading: Boolean = true,
    val error: String? = null,
    val movies: List<AdminMovie> = emptyList(),
    val total: Long = 0,
    val pageNum: Long = 1,
    val pageSize: Long = 10,
    val status: Int? = null,
    val keyword: String = "",
    val busyId: Long? = null,
    val message: String? = null
)

class AdminMoviesViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminMovieState())
    val state: StateFlow<AdminMovieState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(reset: Boolean = true) {
        val page = if (reset) 1 else _state.value.pageNum + 1
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching {
                repository.movies(
                    queryMap(
                        "pageNum" to page,
                        "pageSize" to _state.value.pageSize,
                        "status" to _state.value.status,
                        "name" to _state.value.keyword.trim().takeIf { it.isNotEmpty() }
                    )
                )
            }.onSuccess { result ->
                _state.update {
                    it.copy(
                        loading = false,
                        pageNum = page,
                        total = result.total,
                        movies = if (reset) result.items() else it.movies + result.items()
                    )
                }
            }.onFailure { throwable ->
                _state.update { it.copy(loading = false, error = throwable.message ?: "影片加载失败") }
            }
        }
    }

    fun onKeywordChange(value: String) {
        _state.update { it.copy(keyword = value) }
    }

    fun search() {
        _state.update { it.copy(movies = emptyList(), pageNum = 1) }
        load(reset = true)
    }

    fun setStatus(status: Int?) {
        if (_state.value.status == status) return
        _state.update { it.copy(status = status, movies = emptyList(), pageNum = 1) }
        load(reset = true)
    }

    /** 切换上映状态：1-热映中，2-已下映 */
    fun updateStatus(movie: AdminMovie, status: Int) {
        if (_state.value.busyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyId = movie.id) }
            runCatching { repository.updateMovieStatus(movie.id, status) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            busyId = null,
                            message = "《${movie.name}》已${if (status == 1) "上架热映" else "下映"}"
                        )
                    }
                    load(reset = true)
                }
                .onFailure { throwable ->
                    _state.update { it.copy(busyId = null, message = throwable.message ?: "操作失败") }
                }
        }
    }

    /** 切换热门标记：0-否，1-是 */
    fun updateHot(movie: AdminMovie, hot: Int) {
        if (_state.value.busyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyId = movie.id) }
            runCatching { repository.updateMovieHot(movie.id, hot) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            busyId = null,
                            message = "《${movie.name}》${if (hot == 1) "已标记热门" else "已取消热门"}"
                        )
                    }
                    load(reset = true)
                }
                .onFailure { throwable ->
                    _state.update { it.copy(busyId = null, message = throwable.message ?: "操作失败") }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}

// ---------------- 用户管理 ----------------

data class AdminUserState(
    val loading: Boolean = true,
    val error: String? = null,
    val users: List<UserInfo> = emptyList(),
    val total: Long = 0,
    val pageNum: Long = 1,
    val pageSize: Long = 10,
    val status: Int? = null,
    val keyword: String = "",
    val busyId: Long? = null,
    val message: String? = null
)

class AdminUsersViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminUserState())
    val state: StateFlow<AdminUserState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(reset: Boolean = true) {
        val page = if (reset) 1 else _state.value.pageNum + 1
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching {
                repository.users(
                    queryMap(
                        "pageNum" to page,
                        "pageSize" to _state.value.pageSize,
                        "status" to _state.value.status,
                        "keyword" to _state.value.keyword.trim().takeIf { it.isNotEmpty() }
                    )
                )
            }.onSuccess { result ->
                _state.update {
                    it.copy(
                        loading = false,
                        pageNum = page,
                        total = result.total,
                        users = if (reset) result.items() else it.users + result.items()
                    )
                }
            }.onFailure { throwable ->
                _state.update { it.copy(loading = false, error = throwable.message ?: "用户加载失败") }
            }
        }
    }

    fun onKeywordChange(value: String) {
        _state.update { it.copy(keyword = value) }
    }

    fun search() {
        _state.update { it.copy(users = emptyList(), pageNum = 1) }
        load(reset = true)
    }

    fun setStatus(status: Int?) {
        if (_state.value.status == status) return
        _state.update { it.copy(status = status, users = emptyList(), pageNum = 1) }
        load(reset = true)
    }

    /** 启用或禁用账号：1-正常，0-禁用 */
    fun updateStatus(user: UserInfo, status: Int) {
        if (_state.value.busyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyId = user.id) }
            runCatching { repository.updateUserStatus(user.id, status) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            busyId = null,
                            message = "${user.displayName} 已${if (status == 1) "启用" else "禁用"}"
                        )
                    }
                    load(reset = true)
                }
                .onFailure { throwable ->
                    _state.update { it.copy(busyId = null, message = throwable.message ?: "操作失败") }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
