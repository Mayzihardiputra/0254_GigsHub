package com.example.gigshub.feature.auth.login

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
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.ui.components.GigsHubLogo
import com.example.gigshub.core.ui.components.GigsHubTextField
import com.example.gigshub.core.ui.components.LoadingButton
import com.example.gigshub.core.ui.components.PasswordTextField
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.User

/**
 * Layar Login (FR-04 s.d. FR-06).
 * @param infoMessage pesan satu kali dari layar lain (mis. "Registrasi berhasil" atau "Sesi berakhir").
 */
@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit,
    onLoginSuccess: (User) -> Unit,
    infoMessage: String? = null,
    onInfoMessageShown: () -> Unit = {},
    viewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(infoMessage) {
        infoMessage?.let {
            snackbarHostState.showSnackbar(it)
            onInfoMessageShown()
        }
    }
    LaunchedEffect(uiState.loggedInUser) {
        uiState.loggedInUser?.let {
            onLoginSuccess(it)
            viewModel.onLoginHandled()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        LoginContent(
            uiState = uiState,
            onEmailChange = viewModel::onEmailChange,
            onPasswordChange = viewModel::onPasswordChange,
            onLogin = viewModel::login,
            onNavigateToRegister = onNavigateToRegister,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun LoginContent(
    uiState: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        GigsHubLogo(Modifier.align(Alignment.CenterHorizontally), width = 300.dp)
        Spacer(Modifier.height(48.dp))
        Text(
            text = "Masuk untuk membeli tiket dan menikmati konser favoritmu.",
            // LineBreak.Heading: panjang kedua baris dibuat seimbang.
            style = MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Heading),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(32.dp))

        GigsHubTextField(
            value = uiState.email,
            onValueChange = onEmailChange,
            label = "Email",
            placeholder = "nama@email.com",
            error = uiState.emailError,
            keyboardType = KeyboardType.Email,
            enabled = !uiState.isLoading,
        )
        Spacer(Modifier.height(8.dp))
        PasswordTextField(
            value = uiState.password,
            onValueChange = onPasswordChange,
            label = "Kata sandi",
            error = uiState.passwordError,
            imeAction = ImeAction.Done,
            onImeAction = {
                focusManager.clearFocus()
                onLogin()
            },
            enabled = !uiState.isLoading,
        )
        Spacer(Modifier.height(24.dp))

        LoadingButton(text = "Masuk", isLoading = uiState.isLoading, onClick = {
            focusManager.clearFocus()
            onLogin()
        })
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Belum punya akun?", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onNavigateToRegister, enabled = !uiState.isLoading) {
                Text("Daftar", fontWeight = FontWeight.Bold)
            }
        }
        // Mengimbangi jarak di bawah logo, supaya formulir tetap di tengah layar dan hanya logo yang naik.
        Spacer(Modifier.height(36.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginPreview() {
    GigsHubTheme {
        LoginContent(
            uiState = LoginUiState(email = "budi@gmail.com", passwordError = "Kata sandi wajib diisi."),
            onEmailChange = {}, onPasswordChange = {}, onLogin = {}, onNavigateToRegister = {},
        )
    }
}
