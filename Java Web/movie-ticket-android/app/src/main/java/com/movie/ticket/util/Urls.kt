package com.movie.ticket.util

import com.movie.ticket.AppGraph

/**
 * 海报等资源地址兼容：后端可能返回 /uploads/xxx.png 相对路径。
 */
fun resolveImageUrl(path: String?): String? {
    val value = path?.trim()
    if (value.isNullOrBlank()) return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    val base = AppGraph.session.baseUrl.trimEnd('/')
    return if (value.startsWith("/")) "$base$value" else "$base/$value"
}
