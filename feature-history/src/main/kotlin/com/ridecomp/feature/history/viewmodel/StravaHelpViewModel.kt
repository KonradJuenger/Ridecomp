package com.ridecomp.feature.history.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import com.ridecomp.core.model.StravaStatus
import com.ridecomp.core.usecase.ObserveStravaStatusUseCase
import com.ridecomp.ui.udf.NoEffect
import com.ridecomp.ui.udf.UdfViewModel
import kotlinx.coroutines.launch

/** [canConnect]: Strava works in this build and no account is linked yet; null until that is known. */
@Immutable
data class StravaHelpUiState(val canConnect: Boolean? = null)

/** The upload guide (T36.4) offers linking the account first, which makes the rest of the page unnecessary. */
class StravaHelpViewModel(observeStatus: ObserveStravaStatusUseCase) :
    UdfViewModel<StravaHelpUiState, Unit, NoEffect>(StravaHelpUiState()) {
    init {
        viewModelScope.launch {
            observeStatus().collect { status -> updateState { copy(canConnect = status == StravaStatus.NotConnected) } }
        }
    }

    override fun onEvent(event: Unit) = Unit
}
