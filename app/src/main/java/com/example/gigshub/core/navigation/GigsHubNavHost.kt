package com.example.gigshub.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.UserRole
import com.example.gigshub.feature.auth.login.LoginScreen
import com.example.gigshub.feature.auth.register.RegisterScreen
import com.example.gigshub.feature.auth.splash.SplashDestination
import com.example.gigshub.feature.auth.splash.SplashScreen
import com.example.gigshub.feature.event.catalog.CatalogScreen
import com.example.gigshub.feature.event.detail.EventDetailScreen
import com.example.gigshub.feature.event.form.EventFormScreen
import com.example.gigshub.feature.event.manage.ManageEventsScreen
import com.example.gigshub.feature.home.OrganizerDashboardScreen
import com.example.gigshub.feature.home.UserHomeScreen
import com.example.gigshub.feature.profile.ProfileScreen

/** Kunci untuk mengirim pesan satu kali ke layar Login (mis. setelah registrasi / sesi berakhir). */
private const val KEY_LOGIN_MESSAGE = "login_message"

/** Kunci untuk mengirim pesan hasil simpan/hapus event dari formulir ke Kelola Event. */
private const val KEY_EVENT_MESSAGE = "event_message"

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

    val nama = (sessionState as? SessionState.LoggedIn)?.session?.nama.orEmpty()

    NavHost(
        navController = navController,
        startDestination = Route.Splash,
        modifier = modifier,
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
            UserHomeScreen(
                nama = nama,
                onOpenProfile = { navController.openProfile() },
                onOpenCatalog = { navController.navigate(Route.Catalog) { launchSingleTop = true } },
            )
        }

        composable<Route.Catalog> {
            CatalogScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onOpenEvent = { id -> navController.navigate(Route.EventDetail(id)) { launchSingleTop = true } },
            )
        }

        composable<Route.EventDetail> {
            EventDetailScreen(onBack = dropUnlessResumed { navController.popBackStack() })
        }

        composable<Route.OrganizerDashboard> {
            OrganizerDashboardScreen(
                nama = nama,
                onOpenProfile = { navController.openProfile() },
                onOpenManageEvents = { navController.navigate(Route.ManageEvents) { launchSingleTop = true } },
            )
        }

        composable<Route.ManageEvents> { backStackEntry ->
            val savedState = backStackEntry.savedStateHandle
            val resultMessage by savedState
                .getStateFlow<String?>(KEY_EVENT_MESSAGE, null)
                .collectAsStateWithLifecycle()

            ManageEventsScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onCreateEvent = dropUnlessResumed { navController.navigate(Route.CreateEvent) },
                onEditEvent = { id -> navController.navigate(Route.EditEvent(id)) { launchSingleTop = true } },
                resultMessage = resultMessage,
                onResultMessageShown = { savedState[KEY_EVENT_MESSAGE] = null },
            )
        }

        composable<Route.CreateEvent> {
            EventFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onFinished = { message -> navController.finishEventForm(message) },
            )
        }

        composable<Route.EditEvent> {
            EventFormScreen(
                onBack = dropUnlessResumed { navController.popBackStack() },
                onFinished = { message -> navController.finishEventForm(message) },
            )
        }

        composable<Route.Profile> {
            ProfileScreen(
                // dropUnlessResumed: cegah tombol Kembali ditekan dua kali sehingga Home ikut tertutup
                onBack = dropUnlessResumed { navController.popBackStack() },
                onLogout = appViewModel::logout,
                isLoggingOut = isLoggingOut,
            )
        }
    }
}

/** Kembali dari formulir event ke Kelola Event sambil mengirim pesan hasil (daftar dimuat ulang). */
private fun NavController.finishEventForm(message: String) {
    previousBackStackEntry?.savedStateHandle?.set(KEY_EVENT_MESSAGE, message)
    popBackStack()
}

private fun NavController.openProfile() {
    navigate(Route.Profile) { launchSingleTop = true }
}

/** Halaman yang boleh dibuka tanpa login. */
private fun NavDestination.isPublic(): Boolean =
    hasRoute<Route.Splash>() || hasRoute<Route.Login>() || hasRoute<Route.Register>()

/** Masuk ke halaman utama sesuai peran dan buang seluruh riwayat (Back tidak kembali ke Login). */
private fun NavController.navigateToHome(role: UserRole) {
    navigate(Route.homeFor(role)) {
        popUpTo(graph.id) { inclusive = true }
    }
}

/** Kembali ke Login dan buang seluruh riwayat halaman yang butuh login. */
fun NavController.navigateToLogin(message: String? = null) {
    navigate(Route.Login) {
        popUpTo(graph.id) { inclusive = true }
    }
    if (message != null) {
        currentBackStackEntry?.savedStateHandle?.set(KEY_LOGIN_MESSAGE, message)
    }
}
