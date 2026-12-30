package com.example.gigshub.feature.home

import android.animation.ValueAnimator
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import com.example.gigshub.R
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.theme.CoffeeBrown
import com.example.gigshub.core.ui.theme.Espresso
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.core.ui.theme.Ivory
import com.example.gigshub.core.ui.theme.Latte
import com.example.gigshub.core.ui.theme.Umber
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import kotlinx.coroutines.delay
import java.time.LocalDateTime

private const val AUTO_SLIDE_MS = 5_000L
private val BannerHeight = 220.dp

/**
 * Iklan festival yang bisa digeser. Bergeser sendiri tiap 5 detik sampai pengguna menggesernya sendiri.
 */
@Composable
internal fun EventBannerCarousel(events: List<Event>, onOpenEvent: (Long) -> Unit, modifier: Modifier = Modifier) {
    val pagerState = rememberPagerState { events.size }
    AutoSlide(pagerState)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalPager(
            state = pagerState,
            // Tepi iklan berikutnya terlihat, tanda bahwa iklan bisa digeser.
            contentPadding = PaddingValues(start = 16.dp, end = if (events.size > 1) 32.dp else 16.dp),
            pageSpacing = 12.dp,
            key = { events[it].idEvent },
        ) { page ->
            EventBanner(events[page], onClick = { onOpenEvent(events[page].idEvent) })
        }
        if (events.size > 1) PageDots(pagerState.currentPage, events.size, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun AutoSlide(pagerState: PagerState) {
    var userTookOver by rememberSaveable { mutableStateOf(false) }
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) { if (isDragged) userTookOver = true }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(pagerState, userTookOver, pagerState.pageCount) {
        if (userTookOver || pagerState.pageCount < 2) return@LaunchedEffect
        // Berhenti saat Beranda tidak terlihat.
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Tidak bergeser sendiri bila animasi dimatikan atau TalkBack sedang membacakan isi layar.
            if (!ValueAnimator.areAnimatorsEnabled() || context.isTouchExplorationEnabled()) return@repeatOnLifecycle
            while (true) {
                delay(AUTO_SLIDE_MS)
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % pagerState.pageCount)
            }
        }
    }
}

private fun Context.isTouchExplorationEnabled(): Boolean =
    getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true

/** Satu iklan: poster (atau latar cokelat bergambar tiket bila tidak ada poster), judul, jadwal, dan harga. */
@Composable
private fun EventBanner(event: Event, onClick: () -> Unit) {
    // Tinggi mengikuti ukuran huruf di pengaturan HP supaya teks tidak terpotong.
    val height = BannerHeight * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Card(onClick = onClick, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().height(height)) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Umber, CoffeeBrown, Espresso)))) {
            Icon(
                painterResource(R.drawable.ic_nav_ticket),
                contentDescription = null,
                tint = Latte.copy(alpha = 0.25f),
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(120.dp).rotate(-20f),
            )
            if (!event.posterUrl.isNullOrBlank()) {
                // Judulnya sudah tertulis di iklan, jadi poster tidak perlu dibacakan lagi.
                AsyncImage(
                    model = event.posterUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    // Bayangan gelap agar tulisan tetap terbaca di atas poster apa pun.
                    .background(Brush.verticalGradient(0f to Espresso.copy(alpha = 0f), 0.35f to Espresso.copy(alpha = 0.85f), 1f to Espresso))
                    .padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 16.dp),
            ) {
                Text(
                    event.judul,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Ivory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${Formatters.date(event.tanggalMulai)} · ${event.kota}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ivory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    event.hargaMulai?.let { "Mulai ${Formatters.rupiah(it)}" } ?: "Tiket segera hadir",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Latte,
                )
            }
            Surface(
                shape = CircleShape,
                color = Latte,
                contentColor = Espresso,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            ) {
                Text(
                    event.genre,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** Titik penanda iklan yang sedang tampil. */
@Composable
private fun PageDots(current: Int, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.semantics { contentDescription = "Iklan ${current + 1} dari $count" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(count) { index ->
            val color = if (index == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Box(Modifier.height(8.dp).width(if (index == current) 20.dp else 8.dp).background(color, CircleShape))
        }
    }
}

internal val previewEvent = Event(
    idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night 2026", deskripsi = "", genre = "Rock",
    namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "",
    tanggalMulai = LocalDateTime.of(2027, 1, 8, 18, 0), tanggalSelesai = LocalDateTime.of(2027, 1, 8, 23, 0),
    posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = 250000.0, ratingRataRata = null, jumlahUlasan = 0,
)

@Preview(showBackground = true)
@Composable
private fun EventBannerPreview() {
    GigsHubTheme { EventBannerCarousel(listOf(previewEvent, previewEvent.copy(idEvent = 2)), onOpenEvent = {}) }
}
