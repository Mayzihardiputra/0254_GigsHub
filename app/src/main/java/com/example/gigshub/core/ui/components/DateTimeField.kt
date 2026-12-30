package com.example.gigshub.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.gigshub.core.common.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * Kolom tanggal + jam: ditekan -> DatePickerDialog -> dialog jam (format 24 jam).
 * DatePicker Material 3 bekerja dalam milidetik UTC, sehingga konversi selalu memakai ZoneOffset.UTC.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeField(
    label: String,
    value: LocalDateTime?,
    onValueChange: (LocalDateTime) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
    /** Tanggal dan jam awal pada pemilih ketika [value] masih kosong (mis. tanggal event untuk lineup). */
    defaultDateTime: LocalDateTime? = null,
    /** Rentang tanggal yang dapat dipilih; di luar rentang ini tanggal dan tahunnya nonaktif. Null = tanpa batas. */
    selectableDates: ClosedRange<LocalDate>? = null,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var pickedDateEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }

    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value?.let(Formatters::eventDateTime).orEmpty(),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            placeholder = { Text("Pilih tanggal dan jam") },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        // Lapisan transparan di atas kolom agar seluruh area kolom bisa ditekan.
        // Diberi deskripsi supaya pembaca layar (TalkBack) tetap tahu isi kolom ini.
        if (enabled) {
            val description = "$label: " + (value?.let(Formatters::eventDateTime) ?: "belum dipilih") +
                (error?.let { ". $it" } ?: "")
            Box(
                Modifier
                    .matchParentSize()
                    .semantics { contentDescription = description }
                    .clickable(role = Role.Button, onClickLabel = "Pilih tanggal") { showDatePicker = true },
            )
        }
    }

    if (showDatePicker) {
        val initialDate = (value ?: defaultDateTime ?: LocalDateTime.now().plusDays(1)).toLocalDate()
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = (selectableDates?.let { initialDate.coerceIn(it) } ?: initialDate)
                .atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            yearRange = selectableDates?.let { it.start.year..it.endInclusive.year } ?: DatePickerDefaults.YearRange,
            selectableDates = selectableDates?.let(::DateRangeLimit) ?: DatePickerDefaults.AllDates,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let { millis ->
                            pickedDateEpochDay = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        showDatePicker = false
                    },
                    enabled = dateState.selectedDateMillis != null,
                ) { Text("Lanjut") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batal") } },
        ) {
            DatePicker(state = dateState)
        }
    }

    pickedDateEpochDay?.let { epochDay ->
        val timeState = rememberTimePickerState(
            initialHour = (value ?: defaultDateTime)?.hour ?: 19,
            initialMinute = (value ?: defaultDateTime)?.minute ?: 0,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { pickedDateEpochDay = null },
            title = { Text("Pilih jam") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    onValueChange(LocalDate.ofEpochDay(epochDay).atTime(timeState.hour, timeState.minute))
                    pickedDateEpochDay = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { pickedDateEpochDay = null }) { Text("Batal") } },
        )
    }
}

/** Membatasi DatePicker pada [range]; tanggal di luar rentang tampil abu-abu dan tidak dapat ditekan. */
@OptIn(ExperimentalMaterial3Api::class)
private class DateRangeLimit(private val range: ClosedRange<LocalDate>) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate() in range

    override fun isSelectableYear(year: Int): Boolean = year in range.start.year..range.endInclusive.year
}
