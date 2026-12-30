package com.example.gigshub.feature.event.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gigshub.core.ui.list.FilterChipRow
import com.example.gigshub.core.ui.list.SearchField

/** Pencarian artis/genre dan filter panggung pada tab Lineup Organizer dan User (FR-24). */
@Composable
fun LineupFilters(
    query: String,
    onQueryChange: (String) -> Unit,
    stages: List<String>,
    selectedStage: String?,
    onStageChange: (String?) -> Unit,
) {
    Column {
        SearchField(query = query, onQueryChange = onQueryChange, placeholder = "Cari nama artis atau genre")
        if (stages.isNotEmpty()) {
            FilterChipRow(
                allLabel = "Semua Panggung",
                options = stages,
                selected = selectedStage,
                onSelect = onStageChange,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
