package com.example.gigshub.core.ui.list

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.LoadingView

/** Kolom pencarian daftar; tombol Search pada keyboard hanya menutup keyboard karena hasil sudah diperbarui otomatis. */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        placeholder = { Text(placeholder) },
        singleLine = true,
        trailingIcon = if (query.isNotEmpty()) {
            { TextButton(onClick = { onQueryChange("") }) { Text("Hapus") } }
        } else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
    )
}

/**
 * Baris chip filter yang bisa digeser: chip pertama "[allLabel]" (nilai null), lalu satu chip per [options].
 */
@Composable
fun <T> FilterChipRow(
    allLabel: String,
    options: List<T>,
    selected: T?,
    onSelect: (T?) -> Unit,
    modifier: Modifier = Modifier,
    label: (T) -> String = { it.toString() },
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text(allLabel) })
        options.forEach { option ->
            FilterChip(selected = selected == option, onClick = { onSelect(option) }, label = { Text(label(option)) })
        }
    }
}

/**
 * Isi daftar sesuai state: Loading, Error (Coba Lagi), Empty ([emptyView]), atau daftar kartu [itemContent].
 * [countLabel] menjadi keterangan jumlah di atas daftar, mis. "3 event".
 */
@Composable
fun <T> PagedListBody(
    content: PagedListContent<T>,
    itemKey: (T) -> Long,
    countLabel: (total: Int) -> String,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    emptyView: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 16.dp,
    itemContent: @Composable (T) -> Unit,
) {
    Box(modifier) {
        when (content) {
            PagedListContent.Loading -> LoadingView()
            is PagedListContent.Error -> ErrorView(message = content.message, onRetry = onRetry)
            is PagedListContent.Content ->
                if (content.items.isEmpty()) {
                    emptyView()
                } else {
                    PagedList(content, itemKey, countLabel, onLoadMore, bottomPadding, itemContent)
                }
        }
    }
}

@Composable
private fun <T> PagedList(
    content: PagedListContent.Content<T>,
    itemKey: (T) -> Long,
    countLabel: (total: Int) -> String,
    onLoadMore: () -> Unit,
    bottomPadding: Dp,
    itemContent: @Composable (T) -> Unit,
) {
    val listState = rememberLazyListState()
    val canRequestMore =
        content.canLoadMore && content.loadMoreError == null && !content.isLoadingMore && !content.isRefreshing
    LoadMoreWhenAtEnd(listState, enabled = canRequestMore, onLoadMore)

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(countLabel(content.total), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        items(content.items, key = itemKey) { item -> itemContent(item) }

        if (content.isLoadingMore) {
            item {
                Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                }
            }
        }
        content.loadMoreError?.let { message ->
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onLoadMore) { Text("Coba Lagi") }
                }
            }
        }
    }
}

/** Memuat halaman berikutnya ketika item terakhir sudah terlihat (paginasi, NFR-05). */
@Composable
private fun LoadMoreWhenAtEnd(listState: LazyListState, enabled: Boolean, onLoadMore: () -> Unit) {
    val reachedEnd by remember(listState) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            lastVisible >= listState.layoutInfo.totalItemsCount - 2
        }
    }
    LaunchedEffect(reachedEnd, enabled) {
        if (reachedEnd && enabled) onLoadMore()
    }
}
