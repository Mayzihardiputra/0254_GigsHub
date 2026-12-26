package com.example.gigshub.feature.review.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.components.ConfirmDeleteDialog
import com.example.gigshub.core.ui.list.FilterChipRow
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.domain.model.Review
import com.example.gigshub.feature.review.ReviewEditor
import com.example.gigshub.feature.review.ReviewFormUiState
import com.example.gigshub.feature.review.ReviewFormValidator

/** Rating sebagai lima bintang; TalkBack membacanya sebagai "Rating 4 dari 5". */
@Composable
fun RatingStars(rating: Int, modifier: Modifier = Modifier) {
    Text(
        "★".repeat(rating) + "☆".repeat(5 - rating),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.clearAndSetSemantics { contentDescription = "Rating $rating dari 5" },
    )
}

/** Filter bintang (FR-47). */
@Composable
fun RatingFilterRow(selected: Int?, onSelect: (Int?) -> Unit, modifier: Modifier = Modifier) {
    FilterChipRow(
        allLabel = "Semua",
        options = listOf(5, 4, 3, 2, 1),
        selected = selected,
        onSelect = onSelect,
        label = { "★ $it" },
        modifier = modifier,
    )
}

/**
 * Kartu ulasan dengan [title] berupa nama pengulas atau judul event.
 * Tombol Ubah dan Hapus hanya tampil bila aksinya diberikan (ulasan milik sendiri).
 */
@Composable
fun ReviewCard(
    review: Review,
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    deleteEnabled: Boolean = true,
) {
    val body: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RatingStars(review.rating)
                review.tanggalUlasan?.let {
                    Text(
                        Formatters.date(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(review.komentar, style = MaterialTheme.typography.bodyMedium)
            if (onEdit != null || onDelete != null) {
                Row(Modifier.align(Alignment.End)) {
                    onEdit?.let { TextButton(onClick = it) { Text("Ubah") } }
                    onDelete?.let {
                        TextButton(
                            onClick = it,
                            enabled = deleteEnabled,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) { Text("Hapus") }
                    }
                }
            }
        }
    }
    if (onClick != null) Card(onClick = onClick, modifier = modifier.fillMaxWidth()) { body() }
    else Card(modifier.fillMaxWidth()) { body() }
}

/**
 * Dialog formulir dan konfirmasi hapus milik [editor]. Pesan hasil diteruskan ke [onMessage] satu kali;
 * layar yang menampilkannya, sehingga pesan tidak hilang atau terulang saat pengguna berpindah tab.
 */
@Composable
fun ReviewEditorHost(editor: ReviewEditor, onMessage: (String) -> Unit) {
    val state by editor.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it)
            editor.onMessageShown()
        }
    }

    state.form?.let {
        ReviewFormDialog(it, editor::onRatingChange, editor::onKomentarChange, editor::submit, editor::closeForm)
    }
    state.deleteTarget?.let {
        ConfirmDeleteDialog(
            title = "Hapus ulasan?",
            message = "Rating dan komentarmu akan dihapus permanen dari event ini.",
            onConfirm = editor::confirmDelete,
            onDismiss = editor::cancelDelete,
        )
    }
}

@Composable
private fun ReviewFormDialog(
    form: ReviewFormUiState,
    onRatingChange: (Int) -> Unit,
    onKomentarChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // Sentuhan di luar dialog tidak membuang komentar yang sedang ditulis.
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text(if (form.isNew) "Tulis Ulasan" else "Ubah Ulasan") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RatingInput(form.rating, onRatingChange)
                form.ratingError?.let { ErrorText(it) }
                OutlinedTextField(
                    value = form.komentar,
                    onValueChange = onKomentarChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Komentar") },
                    placeholder = { Text("Ceritakan pengalamanmu di konser ini") },
                    minLines = 3,
                    maxLines = 6,
                    isError = form.komentarError != null,
                    supportingText = {
                        val counter = "${ReviewFormValidator.length(form.komentar)}/${ReviewFormValidator.KOMENTAR_MAX}"
                        Text(form.komentarError?.let { "$it ($counter)" } ?: counter)
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                form.error?.let { ErrorText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = onSubmit, enabled = !form.isSubmitting) {
                Text(
                    when {
                        form.isSubmitting -> "Mengirim…"
                        form.isNew -> "Kirim"
                        else -> "Simpan"
                    },
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !form.isSubmitting) { Text("Batal") } },
    )
}

/** Pemilih rating 1–5; setiap bintang selebar 48 dp agar mudah ditekan. */
@Composable
private fun RatingInput(rating: Int, onRatingChange: (Int) -> Unit) {
    Row(Modifier.selectableGroup()) {
        (1..5).forEach { value ->
            Box(
                Modifier
                    .size(48.dp)
                    .selectable(selected = rating == value, role = Role.RadioButton, onClick = { onRatingChange(value) })
                    .semantics { contentDescription = "$value bintang" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (value <= rating) "★" else "☆",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

@Preview
@Composable
private fun ReviewFormPreview() {
    GigsHubTheme {
        ReviewFormDialog(
            ReviewFormUiState(idEvent = 1, rating = 4, komentar = "Seru", komentarError = "Komentar minimal 10 karakter."),
            {}, {}, {}, {},
        )
    }
}
