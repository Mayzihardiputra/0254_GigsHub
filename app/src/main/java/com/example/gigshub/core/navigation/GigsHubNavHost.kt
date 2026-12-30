package com.example.gigshub.core.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.UserRole
import com.example.gigshub.feature.auth.login.LoginScreen
import com.example.gigshub.feature.auth.register.RegisterScreen
import com.example.gigshub.feature.auth.splash.SplashDestination
import com.example.gigshub.feature.auth.splash.SplashScreen
import com.example.gigshub.feature.eticket.detail.ETicketDetailScreen
import com.example.gigshub.feature.eticket.list.ETicketListScreen
import com.example.gigshub.feature.event.catalog.CatalogScreen
import com.example.gigshub.feature.event.detail.EventDetailScreen
import com.example.gigshub.feature.event.form.EventFormScreen
import com.example.gigshub.feature.event.manage.ManageEventDetailScreen
import com.example.gigshub.feature.event.manage.ManageEventsScreen
import com.example.gigshub.feature.home.OrganizerDashboardScreen
import com.example.gigshub.feature.lineup.form.LineupFormScreen
import com.example.gigshub.feature.home.UserHomeScreen
import com.example.gigshub.feature.order.checkout.CheckoutScreen
import com.example.gigshub.feature.order.detail.OrderDetailScreen
import com.example.gigshub.feature.order.history.MyOrdersScreen
import com.example.gigshub.feature.profile.ProfileScreen
import com.example.gigshub.feature.review.mine.MyReviewsScreen
import com.example.gigshub.feature.ticket.form.TicketCategoryFormScreen

/** Kunci untuk mengirim pesan satu kali ke layar Login (mis. setelah registrasi / sesi berakhir). */
private const val KEY_LOGIN_MESSAGE = "login_message"

/** Kunci untuk mengirim pesan hasil simpan/hapus dari formulir event/lineup/tiket ke layar sebelumnya. */
private const val KEY_EVENT_MESSAGE = "event_message"

/** Penanda untuk Kelola Event agar memuat ulang daftar karena event diubah dari layar detail. */
private const val KEY_EVENTS_CHANGED = "events_changed"

/** Tinggi menu bawah; dipakai [TabScreen] agar isi halaman tidak tertutup menu. */
private val LocalBottomBarHeight = compositionLocalOf<Dp> { 80.dp }

@Composable
fun GigsHubNavHost(
    modifier: Modifier = Modifier,
    appViewModel: AppViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val navController = rememberNavController()
    val sessionState by appViewModel.sessionState.collectAsStateWithLifecycle()
    val isLoggingOut by appViewModel.isLoggingOut.collectAsStateWithLifecycle()

    // Sesi hilang saat berada di halaman yang butuh login -> ke Login.
    // Penyebab: logout oleh pengguna (FR-09) atau Refresh Token kedaluwarsa/dicabut.
    LaunchedEffect(sessionState) {
        val current = navController.currentDestination ?: return@LaunchedEffect
        if (sessionState == SessionState.LoggedOut && !current.isPublic()) {
            val message = if (appViewModel.isLoggingOut.value) {
                "Kamu berhasil keluar."
            } else {
                "Sesi berakhir, silakan login kembali."
            }
            navController.navigateToLogin(message)
            appViewModel.onLoggedOutHandled()
        }
    }

    val session = (sessionState as? SessionState.LoggedIn)?.session
    val nama = session?.nama.orEmpty()

    val tabs = remember(session?.role) { session?.let { bottomTabsFor(it.role) }.orEmpty() }
    val currentEntry by navController.currentBackStackEntryAsState()
    val selectedTab = tabs.current(currentEntry?.destination)
    val openTab = { route: Route -> tabs.firstOrNull()?.let { navController.openTab(route, home = it.route) } ?: Unit }

    val density = LocalDensity.current
    var barHeight by remember { mutableStateOf(80.dp) }
    // null = halaman tanpa menu bawah. Selama menu bergeser keluar, isinya diambil dari keadaan sebelumnya.
    val barTransition = updateTransition(selectedTab?.let { tabs to it }, label = "menu bawah")

    // Menu berada di atas halaman, bukan di bawahnya, supaya ukuran halaman tidak berubah saat menu muncul atau hilang.
    Box(modifier) {
        CompositionLocalProvider(LocalBottomBarHeight provides barHeight) {
            GigsHubNavGraph(
                navController = navController,
                appViewModel = appViewModel,
                nama = nama,
                role = session?.role,
                isLoggingOut = isLoggingOut,
                onOpenTab = openTab,
                modifier = Modifier.fillMaxSize(),
            )
        }
        barTransition.AnimatedVisibility(
            visible = { it != null },
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(slideSpec()) { it },
            exit = slideOutVertically(slideSpec()) { it },
        ) {
            val (shownTabs, shownTab) = barTransition.targetState ?: barTransition.currentState ?: return@AnimatedVisibility
            Box(Modifier.onSizeChanged { barHeight = with(density) { it.height.toDp() } }) {
                GigsHubBottomBar(
                    shownTabs,
                    shownTab,
                    // Tekanan saat menu sedang bergeser keluar diabaikan.
                    onSelect = { if (selectedTab != null) openTab(it.route) },
                )
            }
        }
    }
}

/** Halaman yang memiliki menu bawah: isinya berhenti di atas menu. */
@Composable
private fun TabScreen(content: @Composable () -> Unit) {
    val barHeight = LocalBottomBarHeight.current
    // Ruang tombol sistem sudah termasuk tinggi menu, jadi layar di dalamnya tidak menambahkannya lagi.
    Box(Modifier.padding(bottom = barHeight).consumeWindowInsets(PaddingValues(bottom = barHeight))) { content() }
}

@Composable
private fun GigsHubNavGraph(
    navController: NavHostController,
    appViewModel: AppViewModel,
    nama: String,
    role: UserRole?,
    isLoggingOut: Boolean,
    onOpenTab: (Route) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Route.Splash,
        modifier = modifier,
        enterTransition = { screenEnter() },
        exitTransition = { screenExit() },
        popEnterTransition = { screenPopEnter() },
        popExitTransition = { screenPopExit() },
    ) {
        composable<Route.Splash> {
            SplashScreen(onFinished = { destination ->
                val target = when (destination) {
                    SplashDestination.Login -> Route.Login
                    is SplashDestination.Home -> Route.homeFor(destination.role)
                }
                navController.navigate(target) {
                    popUpTo(Route.Splash) { inclusive = true }
                }
            })
        }

        composable<Route.Login> { backStackEntry ->
            val savedState = backStackEntry.savedStateHandle
            val loginMessage by savedState
                .getStateFlow<String?>(KEY_LOGIN_MESSAGE, null)
                .collectAsStateWithLifecycle()

            LoginScreen(
                onNavigateToRegister = { navController.navigate(Route.Register) },
                onLoginSuccess = { user -> navController.navigateToHome(user.role) },
                infoMessage = loginMessage,
                onInfoMessageShown = { savedState[KEY_LOGIN_MESSAGE] = null },
            )
        }

        composable<Route.Register> {
            RegisterScreen(
                onRegistered = {
                    navController.previousBackStackEntry?.savedStateHandle
                        ?.set(KEY_LOGIN_MESSAGE, "Registrasi berhasil, silakan login.")
                    navController.popBackStack()
                },
                onNavigateToLogin = { navController.popBackStack() },
            )
        }

        composable<Route.UserHome> {
            TabScreen {
                UserHomeScreen(
                    nama = nama,
                    onOpenEvent = { id -> navController.navigate(Route.EventDetail(id)) { launchSingleTop = true } },
                    onOpenCatalog = { onOpenTab(Route.Catalog) },
                )
            }
        }

        composable<Route.Catalog> {
            TabScreen {
                CatalogScreen(
                    onOpenEvent = { id -> navController.navigate(Route.EventDetail(id)) { launchSingleTop = true } },
                )
            }
        }

        composable<Route.EventDetail> { backStackEntry ->
            EventDetailScreen(
                openReviews = backStackEntry.toRoute<Route.EventDetail>().openReviews,
                onBack = dropUnlessResumed { navController.popBackStack() },
                onBuyTicket = { idEvent, idKategori ->
                    navController.navigate(Route.Checkout(idEvent, idKategori)) { launchSingleTop = true }
                },
            )
        }

        composable<Route.Checkout> {
            CheckoutScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOrderCreated = { idOrder ->
                    // Checkout dibuang dari riwayat supaya Kembali tidak membuka formulir yang sudah terkirim.
                    navController.navigate(Route.OrderDetail(idOrder)) {
                        popUpTo<Route.Checkout> { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable<Route.MyOrders> {
            TabScreen {
                MyOrdersScreen(
                    onOpenOrder = { id -> navController.navigate(Route.OrderDetail(id)) { launchSingleTop = true } },
                )
            }
        }

        composable<Route.ETickets> {
            TabScreen {
                ETicketListScreen(
                    onOpenTicket = { kode -> navController.navigate(Route.ETicketDetail(kode)) { launchSingleTop = true } },
                )
            }
        }

        composable<Route.ETicketDetail> {
            ETicketDetailScreen(onBack = dropUnlessResumed { navController.popBackStack() })
        }

        composable<Route.OrderDetail> {
            OrderDetailScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpenEvent = { id, openReviews ->
                    navController.navigate(Route.EventDetail(id, openReviews)) { launchSingleTop = true }
                },
            )
        }

        composable<Route.MyReviews> {
            MyReviewsScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpenEvent = { id ->
                    navController.navigate(Route.EventDetail(id, openReviews = true)) { launchSingleTop = true }
                },
            )
        }

        composable<Route.OrganizerDashboard> {
            TabScreen {
                OrganizerDashboardScreen(
                    nama = nama,
                    onOpenManageEvents = { onOpenTab(Route.ManageEvents) },
                )
            }
        }

        composable<Route.ManageEvents> { backStackEntry ->
            val savedState = backStackEntry.savedStateHandle
            val resultMessage by savedState
                .getStateFlow<String?>(KEY_EVENT_MESSAGE, null)
                .collectAsStateWithLifecycle()

            val eventsChanged by savedState
                .getStateFlow(KEY_EVENTS_CHANGED, false)
                .collectAsStateWithLifecycle()

            TabScreen {
                ManageEventsScreen(
                    reloadRequested = eventsChanged,
                    onReloadHandled = { savedState[KEY_EVENTS_CHANGED] = false },
                    onCreateEvent = dropUnlessResumed { navController.navigate(Route.CreateEvent) },
                    onOpenEvent = { id -> navController.navigate(Route.ManageEventDetail(id)) { launchSingleTop = true } },
                    resultMessage = resultMessage,
                    onResultMessageShown = { savedState[KEY_EVENT_MESSAGE] = null },
                )
            }
        }

        composable<Route.ManageEventDetail> { backStackEntry ->
            val savedState = backStackEntry.savedStateHandle
            val resultMessage by savedState
                .getStateFlow<String?>(KEY_EVENT_MESSAGE, null)
                .collectAsStateWithLifecycle()

            ManageEventDetailScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onEditEvent = { id -> navController.navigate(Route.EditEvent(id)) { launchSingleTop = true } },
                onAddLineup = { id -> navController.navigate(Route.CreateLineup(id)) { launchSingleTop = true } },
                onEditLineup = { idEvent, idLineup ->
                    navController.navigate(Route.EditLineup(idEvent, idLineup)) { launchSingleTop = true }
                },
                onAddTicket = { id -> navController.navigate(Route.CreateTicketCategory(id)) { launchSingleTop = true } },
                onEditTicket = { idEvent, idKategori ->
                    navController.navigate(Route.EditTicketCategory(idEvent, idKategori)) { launchSingleTop = true }
                },
                resultMessage = resultMessage,
                onResultMessageShown = { savedState[KEY_EVENT_MESSAGE] = null },
            )
        }

        composable<Route.CreateEvent> {
            EventFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onFinished = { message, _ -> navController.finishWithMessage(message) },
            )
        }

        composable<Route.EditEvent> {
            EventFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onFinished = { message, deleted ->
                    // Event terhapus: detail event tidak bisa dibuka lagi, jadi langsung kembali ke Kelola Event.
                    if (deleted) {
                        navController.returnToManageEvents(message)
                    } else {
                        // Judul/status di Kelola Event ikut diperbarui saat Organizer kembali ke sana.
                        navController.markEventsChanged()
                        navController.finishWithMessage(message)
                    }
                },
            )
        }

        composable<Route.CreateLineup> {
            LineupFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onFinished = { message -> navController.finishWithMessage(message) },
            )
        }

        composable<Route.EditLineup> {
            LineupFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onFinished = { message -> navController.finishWithMessage(message) },
            )
        }

        composable<Route.CreateTicketCategory> {
            TicketCategoryFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onFinished = { message -> navController.finishTicketForm(message) },
            )
        }

        composable<Route.EditTicketCategory> {
            TicketCategoryFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onFinished = { message -> navController.finishTicketForm(message) },
            )
        }

        composable<Route.Profile> {
            TabScreen {
                ProfileScreen(
                    // Ulasan hanya dibuat oleh User (penonton).
                    onOpenReviews = if (role == UserRole.USER) {
                        { navController.navigate(Route.MyReviews) { launchSingleTop = true } }
                    } else {
                        null
                    },
                    onLogout = appViewModel::logout,
                    isLoggingOut = isLoggingOut,
                )
            }
        }
    }
}

/** Kembali dari formulir ke layar sebelumnya sambil mengirim pesan hasil (layar tersebut memuat ulang datanya). */
private fun NavController.finishWithMessage(message: String) {
    previousBackStackEntry?.savedStateHandle?.set(KEY_EVENT_MESSAGE, message)
    popBackStack()
}

/** Perubahan kategori tiket bisa mengubah harga "Mulai Rp..." pada kartu Kelola Event, jadi daftar ikut dimuat ulang. */
private fun NavController.finishTicketForm(message: String) {
    markEventsChanged()
    finishWithMessage(message)
}

/** Meminta Kelola Event (bila ada di back stack) memuat ulang daftarnya. */
private fun NavController.markEventsChanged() {
    runCatching { getBackStackEntry<Route.ManageEvents>() }.getOrNull()
        ?.savedStateHandle?.set(KEY_EVENTS_CHANGED, true)
}

/** Kembali langsung ke Kelola Event (melewati detail event) sambil mengirim pesan hasil. */
private fun NavController.returnToManageEvents(message: String) {
    val manageEvents = runCatching { getBackStackEntry<Route.ManageEvents>() }.getOrNull()
    if (manageEvents == null) {
        finishWithMessage(message)
        return
    }
    manageEvents.savedStateHandle[KEY_EVENT_MESSAGE] = message
    popBackStack<Route.ManageEvents>(inclusive = false)
}

/** Halaman yang boleh dibuka tanpa login. */
private fun NavDestination.isPublic(): Boolean =
    hasRoute<Route.Splash>() || hasRoute<Route.Login>() || hasRoute<Route.Register>()

/** Masuk ke halaman utama sesuai peran dan buang seluruh riwayat (Back tidak kembali ke Login). */
private fun NavController.navigateToHome(role: UserRole) {
    clearSavedTabs()
    navigate(Route.homeFor(role)) {
        popUpTo(graph.id) { inclusive = true }
    }
}

/** Kembali ke Login dan buang seluruh riwayat halaman yang butuh login. */
fun NavController.navigateToLogin(message: String? = null) {
    clearSavedTabs()
    navigate(Route.Login) {
        popUpTo(graph.id) { inclusive = true }
    }
    if (message != null) {
        currentBackStackEntry?.savedStateHandle?.set(KEY_LOGIN_MESSAGE, message)
    }
}
