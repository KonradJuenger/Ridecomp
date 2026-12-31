package com.ridecomp.feature.routes.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import com.ridecomp.core.model.UnitSystem
import com.ridecomp.core.source.KomootAccount
import com.ridecomp.core.source.KomootError
import com.ridecomp.core.source.KomootPage
import com.ridecomp.core.source.KomootSource
import com.ridecomp.core.source.KomootTour
import com.ridecomp.core.usecase.ImportKomootRouteUseCase
import com.ridecomp.core.usecase.ObserveRideSettingsUseCase
import com.ridecomp.core.util.Outcome
import com.ridecomp.ui.udf.UdfViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

@Immutable
data class KomootUiState(
    val tours: ImmutableList<KomootTour> = persistentListOf(),
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val isSignedIn: Boolean = false,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val isBusy: Boolean = false,
    val error: KomootError? = null,
)

sealed interface KomootEvent {
    // Regular classes so toString never contains a password or a private link.
    class SignIn(val email: String, val password: String) : KomootEvent
    class OpenLink(val link: String) : KomootEvent
    data class Import(val id: Long) : KomootEvent
    data object Previous : KomootEvent
    data object Next : KomootEvent
    data object Retry : KomootEvent
    data object SignOut : KomootEvent
}

class KomootViewModel(
    private val source: KomootSource,
    private val importRoute: ImportKomootRouteUseCase,
    settings: ObserveRideSettingsUseCase,
) : UdfViewModel<KomootUiState, KomootEvent, RoutesEffect.Imported>(KomootUiState()) {
    private var account: KomootAccount? = null
    private var page: KomootPage? = null

    init {
        updateState { copy(isBusy = true) }
        viewModelScope.launch {
            source.restore()?.let { open(it) }
            updateState { copy(isBusy = false) }
        }
        viewModelScope.launch {
            settings().collect { updateState { copy(unitSystem = it.unitSystem) } }
        }
    }

    override fun onEvent(event: KomootEvent) {
        if (currentState.isBusy) return
        updateState { copy(isBusy = true, error = null) }
        viewModelScope.launch {
            when (event) {
                is KomootEvent.OpenLink -> imported(importRoute(event.link))
                is KomootEvent.SignIn -> signIn(event)
                KomootEvent.SignOut -> signOut()
                KomootEvent.Retry -> loadPage(null)
                is KomootEvent.Import -> account?.let { imported(importRoute(it, event.id)) }
                KomootEvent.Next -> loadPage(page?.next)
                KomootEvent.Previous -> loadPage(page?.previous)
            }
            updateState { copy(isBusy = false) }
        }
    }

    private suspend fun signIn(event: KomootEvent.SignIn) {
        when (val result = source.signIn(event.email, event.password)) {
            is Outcome.Success -> open(result.value)
            is Outcome.Failure -> updateState { copy(error = result.error) }
        }
    }

    private suspend fun open(session: KomootAccount) {
        account = session
        updateState { copy(isSignedIn = true) }
        loadPage(null)
    }

    private suspend fun loadPage(cursor: String?) {
        val session = account ?: return
        when (val result = session.tours(cursor)) {
            is Outcome.Failure -> failed(result.error)
            is Outcome.Success -> {
                page = result.value
                updateState {
                    copy(
                        tours = result.value.tours.toImmutableList(),
                        hasPrevious = result.value.previous != null,
                        hasNext = result.value.next != null,
                    )
                }
            }
        }
    }

    private suspend fun imported(result: Outcome<Long, KomootError>) {
        when (result) {
            is Outcome.Failure -> failed(result.error)
            is Outcome.Success -> {
                account = null
                sendEffect(RoutesEffect.Imported(result.value))
            }
        }
    }

    private suspend fun failed(error: KomootError) {
        if (error == KomootError.SIGN_IN && account != null) {
            signOut(error)
        } else {
            updateState { copy(error = error) }
        }
    }

    private suspend fun signOut(reason: KomootError? = null) {
        when (val result = source.signOut()) {
            is Outcome.Failure -> updateState { copy(error = result.error) }
            is Outcome.Success -> {
                account = null
                page = null
                updateState { KomootUiState(unitSystem = unitSystem, error = reason) }
            }
        }
    }
}
