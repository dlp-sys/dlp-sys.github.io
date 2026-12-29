package com.movie.ticket.data.repository

import com.movie.ticket.data.model.AvailableCoupons
import com.movie.ticket.data.model.Coupon
import com.movie.ticket.data.model.PageResult
import com.movie.ticket.data.model.UserCoupon
import com.movie.ticket.data.remote.ApiClient

class PromoRepository(private val client: ApiClient) {

    suspend fun couponCenter(params: Map<String, String>): PageResult<Coupon> =
        client.execute { client.api.couponCenter(params) }

    suspend fun claimCoupon(id: Long): UserCoupon =
        client.execute { client.api.claimCoupon(id) }

    suspend fun myCoupons(status: Int?): List<UserCoupon> =
        client.execute { client.api.myCoupons(status) }

    suspend fun availableCoupons(scheduleId: Long, seatCount: Int): AvailableCoupons =
        client.execute { client.api.availableCoupons(scheduleId, seatCount) }
}
