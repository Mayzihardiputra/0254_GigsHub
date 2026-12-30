package com.example.gigshub.core.navigation

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.example.gigshub.R
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.domain.model.UserRole

/** Satu tombol pada menu bawah. */
internal data class BottomTab(val route: Route, val label: String, @param:DrawableRes val icon: Int)

/** Menu bawah tiap peran (FR-08). Tab pertama selalu halaman utama peran tersebut ([Route.homeFor]). */
internal fun bottomTabsFor(role: UserRole): List<BottomTab> = when (role) {
    UserRole.USER -> listOf(
        BottomTab(Route.UserHome, "Beranda", R.drawable.ic_nav_home),
        BottomTab(Route.Catalog, "Jelajahi", R.drawable.ic_nav_search),
        BottomTab(Route.MyOrders, "Pesanan", R.drawable.ic_nav_orders),
        BottomTab(Route.ETickets, "E-Ticket", R.drawable.ic_nav_ticket),
        BottomTab(Route.Profile, "Profil", R.drawable.ic_nav_profile),
    )
    UserRole.ORGANIZER -> listOf(
        BottomTab(Route.OrganizerDashboard, "Dasbor", R.drawable.ic_nav_dashboard),
        BottomTab(Route.ManageEvents, "Kelola Event", R.drawable.ic_nav_events),
        BottomTab(Route.Profile, "Profil", R.drawable.ic_nav_profile),
    )
}

/** Tab yang sedang terbuka; null pada layar lanjutan (mis. Detail Event), sehingga menu bawah tidak tampil. */
internal fun List<BottomTab>.current(destination: NavDestination?): BottomTab? =
    firstOrNull { destination?.hasRoute(it.route::class) == true }

/** Batas pembesaran huruf nama tab, supaya lima nama tetap muat tanpa terpotong pada huruf terbesar. */
private const val MAX_LABEL_FONT_SCALE = 1.3f

@Composable
internal fun GigsHubBottomBar(tabs: List<BottomTab>, selected: BottomTab, onSelect: (BottomTab) -> Unit) {
    val density = LocalDensity.current
    val labelDensity = Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_FONT_SCALE))
    NavigationBar {
        tabs.forEach { tab ->
            val isSelected = tab == selected
            NavigationBarItem(
                selected = isSelected,
                onClick = { if (!isSelected) onSelect(tab) },
                // Nama tab sudah dibacakan TalkBack dari label.
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = {
                    CompositionLocalProvider(LocalDensity provides labelDensity) {
                        Text(
                            tab.label,
                            fontWeight = if (isSelected) FontWeight.Bold else null,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
            )
        }
    }
}

/**
 * Pindah tab. Halaman utama selalu berada di dasar riwayat, jadi Kembali dari tab lain menuju halaman utama.
 * Isi tab yang ditinggalkan (kata kunci, filter, posisi gulir) disimpan dan muncul lagi saat tab dibuka kembali.
 */
internal fun NavController.openTab(tab: Route, home: Route) {
    if (tab == home) {
        popBackStack(home, inclusive = false, saveState = true)
        return
    }
    navigate(tab) {
        popUpTo(home) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Buang isi tab yang tersimpan, supaya data akun lama tidak muncul lagi setelah login dengan akun lain. */
internal fun NavController.clearSavedTabs() {
    UserRole.entries.flatMap(::bottomTabsFor).map { it.route }.distinct().forEach { clearBackStack(it) }
}

@Preview
@Composable
private fun BottomBarPreview() {
    val tabs = bottomTabsFor(UserRole.USER)
    GigsHubTheme { GigsHubBottomBar(tabs, tabs.first(), onSelect = {}) }
}
