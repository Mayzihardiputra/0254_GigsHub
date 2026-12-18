package com.example.gigshub.feature.event.manage

import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.feature.event.list.EventListUiState
import com.example.gigshub.feature.event.list.PagedEventListViewModel

/** Filter Kelola Event berupa status event; null berarti semua status. */
typealias ManageEventsUiState = EventListUiState<EventStatus?>

/**
 * Kelola Event (Organizer): daftar event milik sendiri pada semua status dengan pencarian,
 * filter status, dan paginasi (FR-13, FR-17, FR-18).
 */
class ManageEventsViewModel(
    eventRepository: EventRepository,
) : PagedEventListViewModel<EventStatus?>(
    defaultFilter = null,
    fetchPage = { query, status, page -> eventRepository.getMyEvents(query, status, page) },
) {
    fun onStatusFilterChange(status: EventStatus?) = onFilterChange(status)
}
