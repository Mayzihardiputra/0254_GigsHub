package com.example.gigshub.feature.event.list

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gigshub.core.ui.list.PagedListBody
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.domain.model.Event
import com.example.gigshub.feature.event.components.EventCard

/** Keterangan kolom pencarian event pada katalog dan Kelola Event. */
const val EVENT_SEARCH_PLACEHOLDER = "Cari judul, venue, kota, atau artis"

/** Daftar kartu event berhalaman, dipakai katalog dan Kelola Event. */
@Composable
fun EventListBody(
    content: PagedListContent<Event>,
    onEventClick: (Long) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    emptyView: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    showStatus: Boolean = true,
    bottomPadding: Dp = 16.dp,
) {
    PagedListBody(
        content = content,
        itemKey = { it.idEvent },
        countLabel = { "$it event" },
        onRetry = onRetry,
        onLoadMore = onLoadMore,
        emptyView = emptyView,
        modifier = modifier,
        bottomPadding = bottomPadding,
    ) { event ->
        EventCard(event = event, showStatus = showStatus, onClick = { onEventClick(event.idEvent) })
    }
}
