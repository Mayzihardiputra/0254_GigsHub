package com.example.gigshub.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.User
import com.example.gigshub.domain.model.UserRole
import com.example.gigshub.feature.home.FeatureCard

/**
 * Layar Profil: menampilkan data akun dari server dan tombol Logout (FR-09).
 * Proses logout dijalankan oleh AppViewModel melalui [onLogout].
 */
@Composable
fun ProfileScreen(
    /** null bila peran ini tidak memiliki ulasan (Organizer). */
    onOpenReviews: (() -> Unit)?,
    onLogout: () -> Unit,
    isLoggingOut: Boolean,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Profil yang gagal dimuat (mis. saat offline) dicoba lagi ketika tab dibuka kembali.
    LifecycleResumeEffect(viewModel) {
        viewModel.onShown()
        onPauseOrDispose { }
    }

    ProfileContent(
        uiState = uiState,
        onOpenReviews = onOpenReviews,
        isLoggingOut = isLoggingOut,
        onRetry = viewModel::loadProfile,
        onLogout = onLogout,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileContent(
    uiState: ProfileUiState,
    isLoggingOut: Boolean,
    onOpenReviews: (() -> Unit)?,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
) {
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Profil") })
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (uiState) {
                ProfileUiState.Loading -> {
                    Spacer(Modifier.height(48.dp))
                    CircularProgressIndicator()
                }

                is ProfileUiState.Error -> {
                    Spacer(Modifier.height(48.dp))
                    Text(uiState.message, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onRetry) { Text("Coba lagi") }
                }

                is ProfileUiState.Success -> ProfileDetail(uiState.user)
            }

            if (onOpenReviews != null) {
                Spacer(Modifier.height(16.dp))
                FeatureCard(
                    "Ulasan Saya",
                    "Lihat, ubah, atau hapus ulasan untuk konser yang sudah kamu tonton.",
                    onClick = onOpenReviews,
                )
            }

            Spacer(Modifier.height(32.dp))
            OutlinedButton(
                onClick = { showLogoutDialog = true },
                enabled = !isLoggingOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (isLoggingOut) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text("Keluar", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Keluar dari akun?") },
            text = { Text("Kamu perlu login kembali untuk membeli tiket atau mengelola event.") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) { Text("Keluar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun ProfileDetail(user: User) {
    Box(
        modifier = Modifier
            .size(88.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = user.nama.firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(user.nama, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    Text(
        text = if (user.role == UserRole.ORGANIZER) "Penyelenggara" else "Penonton",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(24.dp))

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoRow("Email", user.email)
            HorizontalDivider()
            InfoRow("No. telepon", user.noTelepon ?: "-")
            HorizontalDivider()
            InfoRow("ID Pengguna", "#${user.idUser}")
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfilePreview() {
    GigsHubTheme {
        ProfileContent(
            uiState = ProfileUiState.Success(
                User(1, "Budi Santoso", "budi@gmail.com", "081234567890", UserRole.USER)
            ),
            isLoggingOut = false, onOpenReviews = {}, onRetry = {}, onLogout = {},
        )
    }
}
