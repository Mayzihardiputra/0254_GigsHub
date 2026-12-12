package com.example.gigshub.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.gigshub.feature.home.OrganizerDashboardScreen
import com.example.gigshub.feature.home.UserHomeScreen

/** Kunci untuk mengirim pesan satu kali ke layar Login (mis. setelah registrasi / sesi berakhir). */
private const val KEY_LOGIN_MESSAGE = "login_message"

@Composable
fun GigsHubNavHost(
    modifier: Modifier = Modifier,
    appViewModel: AppViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val navController = rememberNavController()
    val sessionState by appViewModel.sessionState.collectAsStateWithLifecycle()

    // Sesi hilang (Refresh Token kedaluwarsa/dicabut) saat berada di halaman yang butuh login -> ke Login.
    LaunchedEffect(sessionState) {
        val current = navController.currentDestination ?: return@LaunchedEffect
        if (sessionState == SessionState.LoggedOut && !current.isPublic()) {
            navController.navigateToLogin(message = "Sesi berakhir, silakan login kembali.")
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
            UserHomeScreen(nama = nama)
        }

        composable<Route.OrganizerDashboard> {
            OrganizerDashboardScreen(nama = nama)
        }
    }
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
