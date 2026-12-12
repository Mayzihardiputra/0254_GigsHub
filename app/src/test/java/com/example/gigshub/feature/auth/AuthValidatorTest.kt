package com.example.gigshub.feature.auth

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
    fun no_telepon_hanya_angka() {
        assertNull(AuthValidator.validateNoTelepon(""))
        assertNull(AuthValidator.validateNoTelepon("081234567890"))
        listOf("+6281234567", "0812-3456-789", "0812 3456 789", "08123abc45", "1234567").forEach {
            assertNotNull("\"$it\" seharusnya ditolak", AuthValidator.validateNoTelepon(it))
        }
    }
}
