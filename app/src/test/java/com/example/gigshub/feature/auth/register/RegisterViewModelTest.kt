package com.example.gigshub.feature.auth.register

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.storage.UserSession
import com.example.gigshub.domain.model.User
import com.example.gigshub.domain.model.UserRole
import com.example.gigshub.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RegisterViewModelTest {

    private val viewModel = RegisterViewModel(UnusedAuthRepository)
    private val state get() = viewModel.uiState.value

    @Test
    fun namaSymbol_isRemoved_andMessageStaysUntilTextChanges() {
        viewModel.onNamaChange("Budi")
        viewModel.onNamaChange("Budi!")
        assertEquals("Budi", state.nama)
        assertNotNull(state.namaError)

        // TextField mengirim ulang teks yang sudah disaring.
        viewModel.onNamaChange("Budi")
        assertNotNull(state.namaError)

        viewModel.onNamaChange("Budi S")
        assertNull(state.namaError)
    }

    @Test
    fun emailSymbol_isRemoved_andMessageStaysUntilTextChanges() {
        viewModel.onEmailChange("budi#")
        viewModel.onEmailChange("budi")
        assertEquals("budi", state.email)
        assertNotNull(state.emailError)

        viewModel.onEmailChange("budi@")
        assertNull(state.emailError)
    }

    @Test
    fun invalidPassword_blocksRegister() {
        viewModel.onNamaChange("Budi")
        viewModel.onEmailChange("budi@gmail.com")
        listOf("password!", "a".repeat(21)).forEach { password ->
            viewModel.onPasswordChange(password)
            viewModel.onPasswordConfirmationChange(password)
            assertNotNull("pesan tampil saat mengetik", state.passwordError)

            viewModel.register() // repository palsu akan melempar galat bila sampai dipanggil
            assertNotNull(state.passwordError)
            assertEquals(false, state.isLoading)
        }
    }

    private object UnusedAuthRepository : AuthRepository {
        override val session: Flow<UserSession?> = flowOf(null)
        override suspend fun register(
            nama: String, email: String, noTelepon: String?, password: String, passwordConfirmation: String, role: UserRole,
        ): Resource<User> = throw UnsupportedOperationException()
        override suspend fun login(email: String, password: String): Resource<User> = throw UnsupportedOperationException()
        override suspend fun getProfile(): Resource<User> = throw UnsupportedOperationException()
        override suspend fun logout() = Unit
    }
}
