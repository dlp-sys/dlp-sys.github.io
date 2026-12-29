package com.movie.ticket.data.repository

import com.movie.ticket.data.model.PageResult
import com.movie.ticket.data.model.SysMessage
import com.movie.ticket.data.remote.ApiClient
import com.movie.ticket.data.remote.asInt

class MessageRepository(private val client: ApiClient) {

    suspend fun messages(params: Map<String, String>): PageResult<SysMessage> =
        client.execute { client.api.messages(params) }

    suspend fun unreadCount(): Int {
        val map = client.execute { client.api.unreadCount() }
        return map.asInt("unreadCount") ?: 0
    }

    suspend fun markRead(id: Long) {
        client.execute { client.api.markMessageRead(id) }
    }

    suspend fun markAllRead(): Int {
        val map = client.execute { client.api.markAllMessagesRead() }
        return map.asInt("updatedCount") ?: 0
    }
}
