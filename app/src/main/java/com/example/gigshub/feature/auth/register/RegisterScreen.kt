package com.example.gigshub.feature.auth.register

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.ui.components.GigsHubTextField
import com.example.gigshub.core.ui.components.LoadingButton
import com.example.gigshub.core.ui.components.PasswordTextField
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.UserRole
import com.example.gigshub.feature.auth.AuthValidator

/** Layar Registrasi akun (FR-01 s.d. FR-03). */
@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: RegisterViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(uiState.isRegistered) {
        if (uiState.isRegistered) onRegistered()
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        RegisterContent(
            uiState = uiState,
            onNamaChange = viewModel::onNamaChange,
            onEmailChange = viewModel::onEmailChange,
            onNoTeleponChange = viewModel::onNoTeleponChange,
            onPasswordChange = viewModel::onPasswordChange,
            onPasswordConfirmationChange = viewModel::onPasswordConfirmationChange,
            onRoleChange = viewModel::onRoleChange,
            onRegister = viewModel::register,
            onNavigateToLogin = onNavigateToLogin,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun RegisterContent(
    uiState: RegisterUiState,
    onNamaChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onNoTeleponChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onPasswordConfirmationChange: (String) -> Unit,
    onRoleChange: (UserRole) -> Unit,
    onRegister: () -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val enabled = !uiState.isLoading

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Buat Akun",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Daftar sebagai penonton atau penyelenggara konser.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        Text("Daftar sebagai", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        val roles = listOf(UserRole.USER to "Penonton", UserRole.ORGANIZER to "Penyelenggara")
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            roles.forEachIndexed { index, (role, label) ->
                SegmentedButton(
                    selected = uiState.role == role,
                    onClick = { onRoleChange(role) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = roles.size),
                    enabled = enabled,
                ) { Text(label) }
            }
        }
        Spacer(Modifier.height(16.dp))

        GigsHubTextField(
            value = uiState.nama, onValueChange = onNamaChange, label = "Nama lengkap",
            error = uiState.namaError, enabled = enabled,
        )
        GigsHubTextField(
            value = uiState.email, onValueChange = onEmailChange, label = "Email",
            placeholder = "nama@email.com", error = uiState.emailError,
            keyboardType = KeyboardType.Email, enabled = enabled,
        )
        GigsHubTextField(
            value = uiState.noTelepon, onValueChange = onNoTeleponChange, label = "No. telepon (opsional)",
            placeholder = "08123456789", error = uiState.noTeleponError,
            keyboardType = KeyboardType.Number, enabled = enabled, // keyboard angka saja
        )
        PasswordTextField(
            value = uiState.password, onValueChange = onPasswordChange,
            label = "Kata sandi (${AuthValidator.PASSWORD_MIN}–${AuthValidator.PASSWORD_MAX} huruf atau angka)",
            error = uiState.passwordError, enabled = enabled,
        )
        PasswordTextField(
            value = uiState.passwordConfirmation, onValueChange = onPasswordConfirmationChange,
            label = "Konfirmasi kata sandi", error = uiState.passwordConfirmationError,
            imeAction = ImeAction.Done,
            onImeAction = {
                focusManager.clearFocus()
                onRegister()
            },
            enabled = enabled,
        )
        Spacer(Modifier.height(24.dp))

        LoadingButton(text = "Daftar", isLoading = uiState.isLoading, onClick = {
            focusManager.clearFocus()
            onRegister()
        })
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Sudah punya akun?", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onNavigateToLogin, enabled = enabled) {
                Text("Masuk", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterPreview() {
    GigsHubTheme {
        RegisterContent(
            uiState = RegisterUiState(nama = "Budi", emailError = "Email sudah terdaftar."),
            onNamaChange = {}, onEmailChange = {}, onNoTeleponChange = {}, onPasswordChange = {},
            onPasswordConfirmationChange = {}, onRoleChange = {}, onRegister = {}, onNavigateToLogin = {},
        )
    }
}
