package com.example.gigshub.core.navigation

import com.example.gigshub.domain.model.UserRole
import kotlinx.serialization.Serializable

/** Daftar rute Navigation Compose (type-safe, memakai kotlinx.serialization). */
sealed interface Route {
    // ===== Publik (tanpa login) =====
    @Serializable data object Splash : Route
    @Serializable data object Login : Route
    @Serializable data object Register : Route

    // ===== Butuh login =====
    /** Halaman utama peran USER. */
    @Serializable data object UserHome : Route

    /** Halaman utama peran ORGANIZER. */
    @Serializable data object OrganizerDashboard : Route

    /** Profil akun dan Logout (semua peran). */
    @Serializable data object Profile : Route

    /** Katalog event untuk User (FR-13, FR-17). */
    @Serializable data object Catalog : Route

    /**
     * Detail event untuk User (FR-14); nama properti = EventDetailViewModel.ARG_ID_EVENT.
     * [openReviews] true membuka langsung tab Ulasan.
     */
    @Serializable data class EventDetail(val idEvent: Long, val openReviews: Boolean = false) : Route

    /** Checkout tiket (FR-32); nama properti = CheckoutViewModel.ARG_*. */
    @Serializable data class Checkout(val idEvent: Long, val idKategoriTiket: Long) : Route

    /** Detail pesanan User: bayar dan batalkan (FR-34 s.d. FR-36); nama properti = OrderDetailViewModel.ARG_ID_ORDER. */
    @Serializable data class OrderDetail(val idOrder: Long) : Route

    /** Pesanan Saya: riwayat pesanan User (FR-34, FR-38, FR-39). */
    @Serializable data object MyOrders : Route

    /** E-Ticket Offline: berkas E-Ticket di perangkat (FR-49, FR-51). */
    @Serializable data object ETickets : Route

    /** Satu E-Ticket dari berkas lokal; nama properti = ETicketDetailViewModel.ARG_KODE. */
    @Serializable data class ETicketDetail(val kodeETicket: String) : Route

    /** Ulasan Saya: ulasan milik User login (FR-44 s.d. FR-46). */
    @Serializable data object MyReviews : Route

    /** Kelola Event milik Organizer (FR-13, FR-17). */
    @Serializable data object ManageEvents : Route

    /** Detail event milik Organizer: tab Info, Lineup, Tiket, Pesanan, dan Ulasan; nama properti = ManageEventDetailViewModel.ARG_ID_EVENT. */
    @Serializable data class ManageEventDetail(val idEvent: Long) : Route

    /** Formulir Tambah Event (FR-11). */
    @Serializable data object CreateEvent : Route

    /** Formulir Ubah/Hapus Event (FR-15, FR-16); nama properti = EventFormViewModel.ARG_ID_EVENT. */
    @Serializable data class EditEvent(val idEvent: Long) : Route

    /** Formulir Tambah Lineup (FR-19); nama properti = LineupFormViewModel.ARG_*. */
    @Serializable data class CreateLineup(val idEvent: Long) : Route

    /** Formulir Ubah/Hapus Lineup (FR-22, FR-23). */
    @Serializable data class EditLineup(val idEvent: Long, val idLineup: Long) : Route

    /** Formulir Tambah Kategori Tiket (FR-25); nama properti = TicketCategoryFormViewModel.ARG_*. */
    @Serializable data class CreateTicketCategory(val idEvent: Long) : Route

    /** Formulir Ubah/Hapus Kategori Tiket (FR-28, FR-29). */
    @Serializable data class EditTicketCategory(val idEvent: Long, val idKategoriTiket: Long) : Route

    companion object {
        /** Halaman awal sesuai peran (RBAC). */
        fun homeFor(role: UserRole): Route = when (role) {
            UserRole.USER -> UserHome
            UserRole.ORGANIZER -> OrganizerDashboard
        }
    }
}
