package com.example.gigshub.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.gigshub.GigsHubApplication
import com.example.gigshub.core.navigation.AppViewModel
import com.example.gigshub.feature.auth.splash.SplashViewModel
import com.example.gigshub.feature.auth.login.LoginViewModel
import com.example.gigshub.feature.auth.register.RegisterViewModel
import com.example.gigshub.feature.eticket.detail.ETicketDetailViewModel
import com.example.gigshub.feature.eticket.list.ETicketListViewModel
import com.example.gigshub.feature.event.catalog.CatalogViewModel
import com.example.gigshub.feature.event.detail.EventDetailViewModel
import com.example.gigshub.feature.event.form.EventFormViewModel
import com.example.gigshub.feature.event.manage.ManageEventDetailViewModel
import com.example.gigshub.feature.event.manage.ManageEventsViewModel
import com.example.gigshub.feature.lineup.form.LineupFormViewModel
import com.example.gigshub.feature.order.checkout.CheckoutViewModel
import com.example.gigshub.feature.order.detail.OrderDetailViewModel
import com.example.gigshub.feature.home.OrganizerDashboardViewModel
import com.example.gigshub.feature.home.UserHomeViewModel
import com.example.gigshub.feature.order.history.MyOrdersViewModel
import com.example.gigshub.feature.order.manage.EventOrdersViewModel
import com.example.gigshub.feature.review.event.OrganizerEventReviewsViewModel
import com.example.gigshub.feature.review.event.UserEventReviewsViewModel
import com.example.gigshub.feature.review.mine.MyReviewsViewModel
import com.example.gigshub.feature.profile.ProfileViewModel
import com.example.gigshub.feature.ticket.form.TicketCategoryFormViewModel

/**
 * Factory untuk semua ViewModel: mengambil dependency dari AppContainer.
 * Pemakaian di layar: viewModel(factory = AppViewModelProvider.Factory)
 */
object AppViewModelProvider {

    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { AppViewModel(container().authRepository) }
        initializer { SplashViewModel(container().authRepository) }
        initializer { LoginViewModel(container().authRepository) }
        initializer { RegisterViewModel(container().authRepository) }
        initializer { ProfileViewModel(container().authRepository) }
        initializer { ManageEventsViewModel(container().eventRepository) }
        initializer { CatalogViewModel(container().eventRepository) }
        // createSavedStateHandle() berisi argumen rute, mis. idEvent dan idLineup.
        initializer { EventFormViewModel(createSavedStateHandle(), container().eventRepository) }
        initializer { EventDetailViewModel(createSavedStateHandle(), container().eventRepository) }
        initializer {
            CheckoutViewModel(createSavedStateHandle(), container().eventRepository, container().orderRepository)
        }
        initializer {
            OrderDetailViewModel(createSavedStateHandle(), container().orderRepository, container().eTicketRepository)
        }
        initializer { MyOrdersViewModel(container().orderRepository) }
        initializer { EventOrdersViewModel(createSavedStateHandle(), container().orderRepository) }
        initializer { UserHomeViewModel(container().eventRepository) }
        initializer { OrganizerDashboardViewModel(container().orderRepository) }
        initializer { UserEventReviewsViewModel(createSavedStateHandle(), container().reviewRepository) }
        initializer { OrganizerEventReviewsViewModel(createSavedStateHandle(), container().reviewRepository) }
        initializer { MyReviewsViewModel(container().reviewRepository) }
        initializer { ETicketListViewModel(container().eTicketRepository) }
        initializer { ETicketDetailViewModel(createSavedStateHandle(), container().eTicketRepository) }
        initializer {
            ManageEventDetailViewModel(
                createSavedStateHandle(),
                container().eventRepository,
                container().lineupRepository,
                container().ticketCategoryRepository,
            )
        }
        initializer {
            LineupFormViewModel(createSavedStateHandle(), container().eventRepository, container().lineupRepository)
        }
        initializer {
            TicketCategoryFormViewModel(
                createSavedStateHandle(),
                container().eventRepository,
                container().ticketCategoryRepository,
            )
        }
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[APPLICATION_KEY] as GigsHubApplication).container
