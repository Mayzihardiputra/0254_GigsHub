package com.example.gigshub.core.navigation

import com.example.gigshub.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomTabsTest {

    @Test
    fun firstTabIsTheHomeOfEachRole() {
        // openTab menjadikan tab pertama sebagai dasar riwayat, jadi harus sama dengan halaman setelah login.
        UserRole.entries.forEach { assertEquals(Route.homeFor(it), bottomTabsFor(it).first().route) }
    }

    @Test
    fun rolesOnlyShareProfile() {
        val shared = bottomTabsFor(UserRole.USER).map { it.route }
            .intersect(bottomTabsFor(UserRole.ORGANIZER).map { it.route }.toSet())
        assertEquals(setOf<Route>(Route.Profile), shared)
    }

    @Test
    fun atMostFiveTabs() {
        UserRole.entries.forEach { assertTrue(bottomTabsFor(it).size in 3..5) }
    }
}
