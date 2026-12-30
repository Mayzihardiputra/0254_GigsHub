package com.example.gigshub.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTransitionsTest {

    @Test
    fun switchingMainScreensFades() {
        // Pindah menu bawah, Splash -> Beranda, atau Kembali dari tab lain ke halaman utama.
        assertEquals(ScreenMotion.FADE, screenMotion(fromTop = true, toTop = true, isBack = false))
        assertEquals(ScreenMotion.FADE, screenMotion(fromTop = true, toTop = true, isBack = true))
        // Sesi berakhir di halaman lanjutan -> Login.
        assertEquals(ScreenMotion.FADE, screenMotion(fromTop = false, toTop = true, isBack = false))
    }

    @Test
    fun openingOrLeavingDetailScreensSlides() {
        assertEquals(ScreenMotion.SLIDE, screenMotion(fromTop = true, toTop = false, isBack = false))
        assertEquals(ScreenMotion.SLIDE, screenMotion(fromTop = false, toTop = false, isBack = false))
        assertEquals(ScreenMotion.SLIDE, screenMotion(fromTop = false, toTop = true, isBack = true))
        assertEquals(ScreenMotion.SLIDE, screenMotion(fromTop = false, toTop = false, isBack = true))
    }
}
