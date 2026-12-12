package com.example.gigshub.core.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.gigshub.feature.auth.login.LoginScreen
import com.example.gigshub.feature.auth.register.RegisterScreen

/** Kunci untuk mengirim pesan dari Register kembali ke Login. */
private const val KEY_REGISTERED_MESSAGE = "registered_message"

@Composable
fun GigsHubNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Route.Login,
        modifier = modifier,
    ) {
        composable<Route.Login> { backStackEntry ->
            val savedState = backStackEntry.savedStateHandle
            val registeredMessage by savedState
                .getStateFlow<String?>(KEY_REGISTERED_MESSAGE, null)
                .collectAsStateWithLifecycle()

            LoginScreen(
                onNavigateToRegister = { navController.navigate(Route.Register) },
                onLoginSuccess = { user ->
                    navController.navigate(Route.Welcome(user.nama, user.role.name)) {
                        popUpTo(Route.Login) { inclusive = true } // tombol Back tidak kembali ke Login
                    }
                },
                registeredMessage = registeredMessage,
                onRegisteredMessageShown = { savedState[KEY_REGISTERED_MESSAGE] = null },
            )
        }

        composable<Route.Register> {
            RegisterScreen(
                onRegistered = {
                    navController.previousBackStackEntry?.savedStateHandle
                        ?.set(KEY_REGISTERED_MESSAGE, "Registrasi berhasil, silakan login.")
                    navController.popBackStack()
                },
                onNavigateToLogin = { navController.popBackStack() },
            )
        }

        composable<Route.Welcome> { backStackEntry ->
            val route = backStackEntry.toRoute<Route.Welcome>()
            WelcomePlaceholder(nama = route.nama, role = route.role)
        }
    }
}

/** Halaman sementara untuk membuktikan login berhasil; diganti di Step 6. */
@Composable
private fun WelcomePlaceholder(nama: String, role: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Halo, $nama!", style = MaterialTheme.typography.headlineMedium)
        Text("Login berhasil sebagai $role", style = MaterialTheme.typography.bodyLarge)
    }
}
