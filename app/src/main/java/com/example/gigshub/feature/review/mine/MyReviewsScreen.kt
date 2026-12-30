package com.example.gigshub.feature.review.mine

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.ui.components.EmptyView
import com.example.gigshub.core.ui.components.showLatest
import com.example.gigshub.core.ui.list.PagedListBody
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.core.ui.list.SearchField
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.Review
import com.example.gigshub.domain.model.ReviewEvent
import com.example.gigshub.feature.review.components.RatingFilterRow
import com.example.gigshub.feature.review.components.ReviewCard
import com.example.gigshub.feature.review.components.ReviewEditorHost
import com.example.gigshub.feature.review.event.ReviewListUiState
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** Layar Ulasan Saya (User): baca, cari, ubah, dan hapus ulasan sendiri (FR-44 s.d. FR-47). */
@Composable
fun MyReviewsScreen(
    onBack: () -> Unit,
    onOpenEvent: (idEvent: Long) -> Unit,
    viewModel: MyReviewsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val editorState by viewModel.editor.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Ulasan juga bisa diubah atau dihapus dari tab Ulasan pada detail event.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    MyReviewsContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        isDeleting = editorState.isDeleting,
        onBack = onBack,
        onOpenEvent = onOpenEvent,
        onQueryChange = viewModel::onQueryChange,
        onRatingFilterChange = viewModel::onRatingFilterChange,
        onRetry = viewModel::reload,
        onLoadMore = viewModel::loadMore,
        onEdit = viewModel.editor::openEdit,
        onDelete = viewModel.editor::askDelete,
    )
    ReviewEditorHost(viewModel.editor, onMessage = { scope.launch { snackbarHostState.showLatest(it) } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyReviewsContent(
    uiState: ReviewListUiState,
    snackbarHostState: SnackbarHostState,
    isDeleting: Boolean,
    onBack: () -> Unit,
    onOpenEvent: (Long) -> Unit,
    onQueryChange: (String) -> Unit,
    onRatingFilterChange: (Int?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onEdit: (Review) -> Unit,
    onDelete: (Review) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ulasan Saya") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            SearchField(uiState.query, onQueryChange, placeholder = "Cari isi komentar", modifier = Modifier.padding(top = 12.dp))
            RatingFilterRow(uiState.filter, onRatingFilterChange, Modifier.padding(top = 4.dp))
            PagedListBody(
                content = uiState.content,
                itemKey = { it.idReview },
                countLabel = { "$it ulasan" },
                onRetry = onRetry,
                onLoadMore = onLoadMore,
                modifier = Modifier.weight(1f),
                emptyView = {
                    if (uiState.isFiltering) {
                        EmptyView("Ulasan tidak ditemukan", "Coba kata kunci atau jumlah bintang lain.")
                    } else {
                        EmptyView(
                            "Belum ada ulasan",
                            "Buka konser yang sudah kamu tonton dari Pesanan Saya, lalu tekan \"Buka Ulasan Event\".",
                        )
                    }
                },
            ) { review ->
                ReviewCard(
                    review = review,
                    title = review.event?.judul.orEmpty(),
                    onClick = { onOpenEvent(review.idEvent) },
                    onEdit = { onEdit(review) },
                    onDelete = { onDelete(review) },
                    deleteEnabled = !isDeleting,
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun MyReviewsPreview() {
    val start = LocalDateTime.of(2026, 12, 19, 19, 0)
    val review = Review(
        1, 9, 4, "Tata suaranya jernih dan rundown tepat waktu.", "Budi Santoso", start.plusDays(1),
        ReviewEvent(9, "Yogyakarta Indie Night", "Yogyakarta", start, null),
    )
    GigsHubTheme {
        MyReviewsContent(
            uiState = ReviewListUiState(filter = null, content = PagedListContent.Content(listOf(review), 1, canLoadMore = false)),
            snackbarHostState = remember { SnackbarHostState() },
            isDeleting = false, onBack = {}, onOpenEvent = {}, onQueryChange = {}, onRatingFilterChange = {},
            onRetry = {}, onLoadMore = {}, onEdit = {}, onDelete = {},
        )
    }
}
