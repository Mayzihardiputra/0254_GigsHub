package com.example.gigshub.feature.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun nama_valid() {
        listOf("Budi Santoso", "M. Rizki", "Ni'mah", "Al-Fatih", "Ñandú Pérez").forEach {
            assertNull("\"$it\" seharusnya valid", AuthValidator.validateNama(it))
        }
    }

    @Test
    fun nama_dengan_simbol_atau_angka_ditolak() {
        listOf("Budi!", "Budi#", "Bu\$di", "Budi%", "Bu^di", "Bu&di", "Bu*di", "Budi()", "Budi@", "Budi123", "").forEach {
            assertNotNull("\"$it\" seharusnya ditolak", AuthValidator.validateNama(it))
        }
    }

    @Test
    fun email_valid() {
        listOf("budi@gmail.com", "m.rizki_al-fatih@gigshub.test", "user123@mail.co.id").forEach {
            assertNull("\"$it\" seharusnya valid", AuthValidator.validateEmail(it))
        }
    }

    @Test
    fun email_dengan_simbol_selain_at_ditolak() {
        listOf(
            "budi!@gmail.com", "bu#di@gmail.com", "bu\$di@gmail.com", "budi%@gmail.com",
            "bu^di@gmail.com", "bu&di@gmail.com", "bu*di@gmail.com", "(budi)@gmail.com",
            "budi+promo@gmail.com", "budi@@gmail.com", "budi@gmail", "budigmail.com",
        ).forEach {
            assertNotNull("\"$it\" seharusnya ditolak", AuthValidator.validateEmail(it))
        }
    }

    @Test
    fun simbol_dibuang_saat_mengetik_nama_dan_email() {
        assertEquals("Budi Santoso", AuthValidator.filterNama("Budi!@#$%^&*( Santoso123"))
        assertEquals("M. Ni'mah Al-Fatih", AuthValidator.filterNama("M. Ni'mah Al-Fatih"))
        assertNotNull(AuthValidator.namaTypingError("Budi!"))
        assertNull(AuthValidator.namaTypingError("Budi"))

        assertEquals("budi_1@gmail.com", AuthValidator.filterEmail("budi_1!#$%^&*( @gmail.com"))
        assertNotNull(AuthValidator.emailTypingError("budi#"))
        assertNull(AuthValidator.emailTypingError("budi@"))
    }

    @Test
    fun password_hanya_huruf_dan_angka_8_sampai_20_karakter() {
        listOf("password123", "abcdefgh", "12345678", "a".repeat(20)).forEach {
            assertNull("\"$it\" seharusnya valid", AuthValidator.validatePassword(it))
        }
        ("!@#$%^&*( ._-").forEach {
            assertNotNull("simbol '$it' seharusnya ditolak", AuthValidator.validatePassword("password1$it"))
            assertNotNull("simbol '$it' langsung diberi pesan", AuthValidator.passwordTypingError("p$it"))
        }
        assertEquals("Kata sandi maksimal 20 karakter.", AuthValidator.validatePassword("a".repeat(21)))
        assertEquals("Kata sandi minimal 8 karakter.", AuthValidator.validatePassword("abc1234"))
        assertNull("belum 8 karakter tidak ditegur saat masih mengetik", AuthValidator.passwordTypingError("abc"))
    }

    @Test
    fun no_telepon_hanya_angka() {
        assertNull(AuthValidator.validateNoTelepon(""))
        assertNull(AuthValidator.validateNoTelepon("081234567890"))
        listOf("+6281234567", "0812-3456-789", "0812 3456 789", "08123abc45", "1234567").forEach {
            assertNotNull("\"$it\" seharusnya ditolak", AuthValidator.validateNoTelepon(it))
        }
    }
}
