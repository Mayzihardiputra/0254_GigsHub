package com.example.gigshub.feature.review.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.components.EmptyView
import com.example.gigshub.core.ui.list.PagedListBody
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.core.ui.list.SearchField
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.EventReviews
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.Review
import com.example.gigshub.feature.review.components.RatingFilterRow
import com.example.gigshub.feature.review.components.ReviewCard
import com.example.gigshub.feature.review.components.ReviewEditorHost
import java.time.LocalDateTime

/** Tab Ulasan pada detail event User (FR-42 s.d. FR-47); [onReviewMessage] menerima pesan setelah ulasan ditulis, diubah, atau dihapus. */
@Composable
fun UserEventReviewsTab(
    onReviewMessage: (String) -> Unit,
    viewModel: UserEventReviewsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    EventReviewsTab(
        viewModel = viewModel,
        onOpenForm = viewModel::openForm,
        onEdit = viewModel.editor::openEdit,
        onDelete = viewModel.editor::askDelete,
    )
    ReviewEditorHost(viewModel.editor, onReviewMessage)
}

/** Tab Ulasan pada detail event Organizer: baca dan cari (FR-47). */
@Composable
fun OrganizerEventReviewsTab(
    viewModel: OrganizerEventReviewsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) = EventReviewsTab(viewModel, onOpenForm = null)

@Composable
private fun EventReviewsTab(
    viewModel: EventReviewsViewModel,
    onOpenForm: (() -> Unit)?,
    onEdit: (Review) -> Unit = {},
    onDelete: (Review) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    EventReviewsContent(
        uiState = uiState,
        summary = summary,
        onQueryChange = viewModel::onQueryChange,
        onRatingFilterChange = viewModel::onRatingFilterChange,
        onRetry = viewModel::reload,
        onLoadMore = viewModel::loadMore,
        onOpenForm = onOpenForm,
        onEdit = onEdit,
        onDelete = onDelete,
    )
}

@Composable
private fun EventReviewsContent(
    uiState: ReviewListUiState,
    summary: EventReviews?,
    onQueryChange: (String) -> Unit,
    onRatingFilterChange: (Int?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    /** Null untuk Organizer, yang tidak bisa menulis ulasan. */
    onOpenForm: (() -> Unit)?,
    onEdit: (Review) -> Unit,
    onDelete: (Review) -> Unit,
) {
    val mine = summary?.ulasanSaya
    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        summary?.let { RatingSummary(it, onOpenForm) }
        SearchField(uiState.query, onQueryChange, placeholder = "Cari isi komentar")
        RatingFilterRow(uiState.filter, onRatingFilterChange, Modifier.padding(top = 4.dp))
        PagedListBody(
            content = uiState.content,
            itemKey = { it.idReview },
            countLabel = { "$it ulasan" },
            onRetry = onRetry,
            onLoadMore = onLoadMore,
            modifier = Modifier.weight(1f),
            emptyView = {
                when {
                    uiState.isFiltering -> EmptyView("Ulasan tidak ditemukan", "Coba kata kunci atau jumlah bintang lain.")
                    summary?.bolehMengulas == true -> EmptyView("Belum ada ulasan", "Jadilah yang pertama menulis ulasan.")
                    else -> EmptyView("Belum ada ulasan", "Ulasan dari penonton akan tampil di sini.")
                }
            },
        ) { review ->
            val isMine = review.idReview == mine?.idReview
            ReviewCard(
                review = review,
                title = if (isMine) "${review.namaPengulas} (kamu)" else review.namaPengulas,
                onEdit = if (isMine) ({ onEdit(review) }) else null,
                onDelete = if (isMine) ({ onDelete(review) }) else null,
            )
        }
    }
}

@Composable
private fun RatingSummary(summary: EventReviews, onOpenForm: (() -> Unit)?) {
    val canWrite = summary.bolehMengulas || summary.ulasanSaya != null
    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    summary.ratingRataRata?.let { "★ ${Formatters.rating(it)}" } ?: "★ –",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("dari ${summary.jumlahUlasan} ulasan", style = MaterialTheme.typography.bodyMedium)
            }
            if (onOpenForm != null && canWrite) {
                Button(onClick = onOpenForm) { Text(if (summary.ulasanSaya != null) "Ubah Ulasan" else "Tulis Ulasan") }
            }
        }
        if (onOpenForm != null && !canWrite) {
            Text(
                "Ulasan dapat ditulis oleh pemilik tiket setelah event dimulai.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun EventReviewsPreview() {
    val mine = Review(1, 1, 4, "Tata suaranya jernih dan rundown tepat waktu.", "Budi Santoso", LocalDateTime.of(2026, 12, 26, 9, 0))
    val items = listOf(mine, mine.copy(idReview = 2, rating = 5, namaPengulas = "Sari Dewi"))
    GigsHubTheme {
        EventReviewsContent(
            uiState = ReviewListUiState(filter = null, content = PagedListContent.Content(items, 2, canLoadMore = false)),
            summary = EventReviews(PagedResult(items, 1, 1, 2), 4.5, 2, ulasanSaya = mine),
            onQueryChange = {}, onRatingFilterChange = {}, onRetry = {}, onLoadMore = {},
            onOpenForm = {}, onEdit = {}, onDelete = {},
        )
    }
}
