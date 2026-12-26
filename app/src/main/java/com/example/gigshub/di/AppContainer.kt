package com.example.gigshub.di

import android.content.Context
import android.content.pm.ApplicationInfo
import com.example.gigshub.core.network.NetworkModule
import com.example.gigshub.core.storage.SessionManager
import com.example.gigshub.data.local.ETicketFileStorage
import com.example.gigshub.data.remote.api.AuthApi
import com.example.gigshub.data.remote.api.EventApi
import com.example.gigshub.data.remote.api.LineupApi
import com.example.gigshub.data.remote.api.OrderApi
import com.example.gigshub.data.remote.api.ReviewApi
import com.example.gigshub.data.remote.api.TicketCategoryApi
import com.example.gigshub.data.repository.AuthRepositoryImpl
import com.example.gigshub.data.repository.ETicketRepositoryImpl
import com.example.gigshub.data.repository.EventRepositoryImpl
import com.example.gigshub.data.repository.LineupRepositoryImpl
import com.example.gigshub.data.repository.OrderRepositoryImpl
import com.example.gigshub.data.repository.ReviewRepositoryImpl
import com.example.gigshub.data.repository.TicketCategoryRepositoryImpl
import com.example.gigshub.domain.repository.AuthRepository
import com.example.gigshub.domain.repository.ETicketRepository
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.LineupRepository
import com.example.gigshub.domain.repository.OrderRepository
import com.example.gigshub.domain.repository.ReviewRepository
import com.example.gigshub.domain.repository.TicketCategoryRepository
import retrofit2.Retrofit

/**
 * Dependency injection manual: satu tempat untuk membuat objek yang dipakai bersama
 * (SessionManager, Retrofit, API service, dan nanti repository).
 * Dibuat sekali di GigsHubApplication, lalu diambil oleh ViewModel.
 */
class AppContainer(context: Context) {

    private val isDebug = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    val sessionManager = SessionManager(context)

    private val retrofit: Retrofit = NetworkModule.createRetrofit(sessionManager, isDebug)

    private val authApi: AuthApi = retrofit.create(AuthApi::class.java)
    private val eventApi: EventApi = retrofit.create(EventApi::class.java)
    private val lineupApi: LineupApi = retrofit.create(LineupApi::class.java)
    private val ticketCategoryApi: TicketCategoryApi = retrofit.create(TicketCategoryApi::class.java)
    private val orderApi: OrderApi = retrofit.create(OrderApi::class.java)
    private val reviewApi: ReviewApi = retrofit.create(ReviewApi::class.java)

    // ===== Repository (dipakai ViewModel) =====
    val authRepository: AuthRepository = AuthRepositoryImpl(authApi, sessionManager)
    val eventRepository: EventRepository = EventRepositoryImpl(eventApi)
    val lineupRepository: LineupRepository = LineupRepositoryImpl(lineupApi)
    val ticketCategoryRepository: TicketCategoryRepository = TicketCategoryRepositoryImpl(ticketCategoryApi)
    val orderRepository: OrderRepository = OrderRepositoryImpl(orderApi)
    val reviewRepository: ReviewRepository = ReviewRepositoryImpl(reviewApi)
    val eTicketRepository: ETicketRepository =
        ETicketRepositoryImpl(ETicketFileStorage(context.applicationContext.filesDir), sessionManager.session)
}
