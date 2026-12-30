package com.movie.ticket.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_TIME_INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
private val DATE_API = DateTimeFormatter.ofPattern("yyyy-MM-dd")

fun parseDateTime(value: String?): LocalDateTime? {
    val text = value?.trim()?.replace(' ', 'T')?.substringBefore('.') ?: return null
    if (text.length < 19) return null
    return runCatching { LocalDateTime.parse(text.take(19)) }.getOrNull()
}

fun parseDateTimeWithFallback(value: String?): LocalDateTime? =
    parseDateTime(value) ?: runCatching { LocalDateTime.parse(value?.trim(), DATE_TIME_INPUT) }.getOrNull()

fun String?.dateTimeText(): String {
    val text = this?.trim() ?: return "-"
    return text.replace('T', ' ').take(19)
}

fun String?.dateText(): String {
    val text = this?.trim() ?: return "待定"
    return text.take(10)
}

fun String?.timeText(): String {
    val text = this?.replace('T', ' ') ?: return "-"
    return if (text.length >= 16) text.substring(11, 16) else text
}

fun String?.monthDayText(): String {
    val date = parseDateTime(this)?.toLocalDate() ?: return "-"
    return String.format(Locale.CHINA, "%02d/%02d", date.monthValue, date.dayOfMonth)
}

fun Double?.money(): String = String.format(Locale.CHINA, "¥%,.2f", this ?: 0.0)

fun Double?.priceText(): String = String.format(Locale.CHINA, "%,.2f", this ?: 0.0)

fun Int?.durationText(): String {
    val minutes = this ?: 0
    if (minutes <= 0) return "-"
    val hours = minutes / 60
    val rest = minutes % 60
    return if (hours > 0) {
        if (rest > 0) "${hours}小时${rest}分" else "${hours}小时"
    } else {
        "${rest}分钟"
    }
}

fun String?.maskPhone(): String {
    val text = this.orEmpty()
    return if (text.length == 11) "${text.take(3)}****${text.takeLast(4)}" else text.ifBlank { "-" }
}

fun orderStatusText(status: Int?): String = when (status) {
    1 -> "待支付"
    2 -> "已支付"
    3 -> "已取消"
    4 -> "已退票"
    5 -> "已完成"
    else -> "未知"
}

fun ticketStatusText(status: Int?): String = when (status) {
    0 -> "待出票"
    1 -> "有效"
    2 -> "已检票"
    3 -> "已退票"
    4 -> "已过期"
    else -> "未知"
}

fun payStatusText(status: Int?): String = when (status) {
    0 -> "未支付"
    1 -> "支付成功"
    2 -> "支付失败"
    3 -> "已退款"
    else -> "未知"
}

fun payMethodText(method: String?): String = when (method) {
    "MOCK" -> "模拟支付"
    "ALIPAY_SANDBOX" -> "支付宝沙箱"
    "ALIPAY_MOCK" -> "支付宝沙箱（模拟收银台）"
    null, "" -> "—"
    else -> method
}

fun msgTypeText(type: Int?): String = when (type) {
    1 -> "订单通知"
    2 -> "支付通知"
    3 -> "退票通知"
    4 -> "系统消息"
    else -> "系统消息"
}

fun changeTypeText(type: Int?): String = when (type) {
    1 -> "平价改签"
    2 -> "需补差价"
    3 -> "需退款"
    else -> "改签"
}

fun changeStatusText(status: Int?): String = when (status) {
    1 -> "改签成功"
    2 -> "已撤销"
    3 -> "改签失败"
    else -> "未知"
}

fun movieStatusText(status: Int?): String = when (status) {
    0 -> "待上映"
    1 -> "热映中"
    2 -> "已下映"
    else -> "未知"
}

fun scheduleStatusText(status: Int?): String = when (status) {
    1 -> "售票中"
    2 -> "已开场"
    3 -> "已结束"
    4 -> "已取消"
    else -> "未知"
}

/** 退票申请状态：0-待审核 1-已退款 2-已驳回 */
fun refundStatusText(status: Int?): String = when (status) {
    0 -> "待审核"
    1 -> "已退款"
    2 -> "已驳回"
    else -> "未知"
}

/** 场次售票状态：1-售票中 2-停售 */
fun saleStatusText(status: Int?): String = when (status) {
    1 -> "售票中"
    2 -> "已停售"
    else -> "-"
}

/** 场次是否已结束（缺 endTime 时按 startTime 兜底） */
fun isScheduleEnded(endTime: String?, startTime: String?): Boolean {
    val end = parseDateTime(endTime) ?: parseDateTime(startTime) ?: return false
    return !end.isAfter(LocalDateTime.now())
}

/** 距支付截止时间的剩余描述 */
fun remainingText(expireTime: String?): String {
    val expire = parseDateTime(expireTime) ?: return ""
    val seconds = java.time.Duration.between(LocalDateTime.now(), expire).seconds
    if (seconds <= 0) return ""
    val minutes = seconds / 60
    val sec = seconds % 60
    return "${minutes} 分 ${String.format(Locale.CHINA, "%02d", sec)} 秒"
}

fun LocalDate.apiValue(): String = format(DATE_API)

fun weekdayText(date: LocalDate): String = when (date.dayOfWeek.value) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    else -> "周日"
}

fun upcomingDates(count: Int = 7): List<LocalDate> {
    val today = LocalDate.now()
    return (0 until count).map { today.plusDays(it.toLong()) }
}

fun dateChipLabel(index: Int, date: LocalDate): Pair<String, String> {
    val label = when (index) {
        0 -> "今天"
        1 -> "明天"
        else -> String.format(Locale.CHINA, "%d/%d", date.monthValue, date.dayOfMonth)
    }
    return label to weekdayText(date)
}
