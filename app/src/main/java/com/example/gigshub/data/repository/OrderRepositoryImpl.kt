package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.mapData
import com.example.gigshub.core.common.safeApiCall
import com.example.gigshub.data.remote.api.OrderApi
import com.example.gigshub.data.remote.dto.CheckInRequest
import com.example.gigshub.data.remote.dto.CreateOrderRequest
import com.example.gigshub.data.remote.dto.EventOrdersDto
import com.example.gigshub.data.remote.dto.OrderDto
import com.example.gigshub.data.remote.dto.OrganizerSummaryDto
import com.example.gigshub.data.remote.dto.toDomain
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.EventOrders
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.OrganizerSummary
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.repository.OrderRepository

class OrderRepositoryImpl(
    private val api: OrderApi,
) : OrderRepository {

    override suspend fun getMyOrders(query: String?, status: OrderStatus?, page: Int): Resource<PagedResult<Order>> =
        safeApiCall { api.getMyOrders(query?.trim()?.ifBlank { null }, status?.name, page) }
            .mapData { paged -> paged.toDomain(OrderDto::toDomain) }

    override suspend fun getOrder(idOrder: Long): Resource<Order> =
        safeApiCall { api.getOrder(idOrder) }.mapData(OrderDto::toDomain)

    override suspend fun createOrder(idKategoriTiket: Long, jumlahTiket: Int): Resource<Order> =
        safeApiCall { api.createOrder(CreateOrderRequest(idKategoriTiket, jumlahTiket)) }.mapData(OrderDto::toDomain)

    override suspend fun payOrder(idOrder: Long): Resource<Order> =
        safeApiCall { api.payOrder(idOrder) }.mapData(OrderDto::toDomain)

    override suspend fun cancelOrder(idOrder: Long): Resource<Order> =
        safeApiCall { api.cancelOrder(idOrder) }.mapData(OrderDto::toDomain)

    override suspend fun deleteOrder(idOrder: Long): Resource<String> =
        when (val result = safeApiCall { api.deleteOrder(idOrder) }) {
            // "data" bernilai null pada respons hapus, jadi cukup dianggap berhasil.
            is Resource.Success -> Resource.Success("Pesanan dihapus dari riwayat.")
            is Resource.Error -> result
        }

    override suspend fun getOrganizerSummary(): Resource<OrganizerSummary> =
        safeApiCall { api.getOrganizerSummary() }.mapData(OrganizerSummaryDto::toDomain)

    override suspend fun getEventOrders(
        idEvent: Long,
        query: String?,
        status: OrderStatus?,
        statusCheckIn: CheckInStatus?,
        page: Int,
    ): Resource<EventOrders> =
        safeApiCall {
            api.getEventOrders(idEvent, query?.trim()?.ifBlank { null }, status?.name, statusCheckIn?.name, page)
        }.mapData(EventOrdersDto::toDomain)

    override suspend fun checkIn(idEvent: Long, kodeETicket: String): Resource<Order> =
        safeApiCall { api.checkIn(CheckInRequest(kodeETicket.trim(), idEvent)) }.mapData(OrderDto::toDomain)
}
