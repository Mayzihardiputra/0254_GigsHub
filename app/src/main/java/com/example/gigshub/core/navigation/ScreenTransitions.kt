package com.example.gigshub.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.example.gigshub.domain.model.UserRole

/** Gerakan saat berpindah halaman. */
internal enum class ScreenMotion {
    /** Memudar: berpindah antar menu bawah, atau masuk dan keluar akun. */
    FADE,

    /** Bergeser: membuka halaman lanjutan (dari kanan) atau kembali darinya (ke kanan). */
    SLIDE,
}

/** [fromTop] dan [toTop]: apakah halaman asal/tujuan adalah halaman utama (menu bawah, Splash, atau Login). */
internal fun screenMotion(fromTop: Boolean, toTop: Boolean, isBack: Boolean): ScreenMotion =
    if (toTop && (fromTop || !isBack)) ScreenMotion.FADE else ScreenMotion.SLIDE

internal const val SLIDE_MILLIS = 300
private const val FADE_MILLIS = 200

/** Halaman di belakang hanya bergeser seperempat lebar layar, sehingga halaman baru terasa berada di atasnya. */
private const val BACKGROUND_SHIFT = 4

internal fun <T> slideSpec(): FiniteAnimationSpec<T> = tween(SLIDE_MILLIS, easing = FastOutSlowInEasing)

private typealias ScreenScope = AnimatedContentTransitionScope<NavBackStackEntry>

internal fun ScreenScope.screenEnter(): EnterTransition = when (motion(isBack = false)) {
    ScreenMotion.FADE -> fadeIn(tween(FADE_MILLIS))
    ScreenMotion.SLIDE -> slideIntoContainer(SlideDirection.Start, slideSpec())
}

internal fun ScreenScope.screenExit(): ExitTransition = when (motion(isBack = false)) {
    // Halaman lama tetap terlihat di bawah halaman baru yang memudar masuk, supaya layar tidak berkedip.
    ScreenMotion.FADE -> ExitTransition.KeepUntilTransitionsFinished
    ScreenMotion.SLIDE -> slideOutOfContainer(SlideDirection.Start, slideSpec()) { it / BACKGROUND_SHIFT }
}

internal fun ScreenScope.screenPopEnter(): EnterTransition = when (motion(isBack = true)) {
    ScreenMotion.FADE -> EnterTransition.None
    ScreenMotion.SLIDE -> slideIntoContainer(SlideDirection.End, slideSpec()) { it / BACKGROUND_SHIFT }
}

internal fun ScreenScope.screenPopExit(): ExitTransition = when (motion(isBack = true)) {
    ScreenMotion.FADE -> fadeOut(tween(FADE_MILLIS))
    ScreenMotion.SLIDE -> slideOutOfContainer(SlideDirection.End, slideSpec())
}

private fun ScreenScope.motion(isBack: Boolean): ScreenMotion =
    screenMotion(initialState.destination.isTopLevel(), targetState.destination.isTopLevel(), isBack)

private val topLevelRoutes: List<Route> =
    listOf(Route.Splash, Route.Login) + UserRole.entries.flatMap(::bottomTabsFor).map { it.route }

private fun NavDestination.isTopLevel(): Boolean = topLevelRoutes.any { hasRoute(it::class) }
