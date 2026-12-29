package com.ridecomp.feature.routes.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.core.source.KomootError
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.feature.routes.R
import com.ridecomp.feature.routes.viewmodel.KomootEvent
import com.ridecomp.feature.routes.viewmodel.KomootUiState
import com.ridecomp.feature.routes.viewmodel.KomootViewModel
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.RideCompTextField
import com.ridecomp.ui.component.ScreenScaffold
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.udf.ObserveEffects
import org.koin.androidx.compose.koinViewModel

@Composable
fun KomootRoute(onBack: () -> Unit, onImported: (Long) -> Unit, viewModel: KomootViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { onImported(it.routeId) }
    KomootScreen(state, viewModel::onEvent, onBack)
}

@Composable
private fun KomootScreen(state: KomootUiState, onEvent: (KomootEvent) -> Unit, onBack: () -> Unit) {
    ScreenScaffold(
        title = stringResource(R.string.komoot_title),
        onBack = onBack,
        backLabel = stringResource(R.string.routes_title),
        modifier = Modifier.imePadding(),
    ) {
        val colors = RideCompTheme.colors
        if (state.isBusy || state.error != null) {
            Text(
                text = stringResource(state.error?.messageRes() ?: R.string.komoot_loading),
                color = if (state.error == null) colors.textPrimary else colors.danger,
                style = RideCompTheme.typography.body,
                modifier = Modifier.padding(horizontal = RideCompDimens.screenPaddingHorizontal),
            )
        }
        if (state.isSignedIn) {
            key(state.tours) { TourList(state, onEvent, Modifier.weight(1f)) }
            BigButton(
                text = stringResource(R.string.komoot_sign_out),
                onClick = { onEvent(KomootEvent.SignOut) },
                isEnabled = !state.isBusy,
                style = BigButtonStyle.TEXT,
            )
        } else {
            KomootForm(state.isBusy, onEvent)
        }
    }
}

@Composable
private fun KomootForm(isBusy: Boolean, onEvent: (KomootEvent) -> Unit) {
    // No saved instance state: credentials and private URLs should not survive this screen.
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(RideCompDimens.screenPaddingHorizontal),
        verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingM),
    ) {
        Text(
            text = stringResource(R.string.komoot_info),
            style = RideCompTheme.typography.body,
            color = RideCompTheme.colors.textSecondary,
        )
        RideCompTextField(
            label = stringResource(R.string.komoot_email),
            value = email,
            onValueChange = { email = it },
            keyboardType = KeyboardType.Email,
        )
        RideCompTextField(
            label = stringResource(R.string.komoot_password),
            value = password,
            onValueChange = { password = it },
            keyboardType = KeyboardType.Password,
            isPassword = true,
        )
        BigButton(
            text = stringResource(R.string.komoot_browse),
            onClick = {
                onEvent(KomootEvent.SignIn(email, password))
                password = ""
            },
            isEnabled = !isBusy && email.isNotBlank() && password.isNotEmpty(),
        )
        HorizontalDivider(color = RideCompTheme.colors.divider)
        TourLink(isBusy, onEvent)
    }
}

@Composable
private fun TourLink(isBusy: Boolean, onEvent: (KomootEvent) -> Unit) {
    var link by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingM)) {
        RideCompTextField(
            label = stringResource(R.string.komoot_link),
            value = link,
            onValueChange = { link = it },
            keyboardType = KeyboardType.Uri,
        )
        BigButton(
            text = stringResource(R.string.komoot_open),
            onClick = { onEvent(KomootEvent.OpenLink(link)) },
            style = BigButtonStyle.SECONDARY,
            isEnabled = !isBusy && link.isNotBlank(),
        )
    }
}

@Composable
private fun TourList(state: KomootUiState, onEvent: (KomootEvent) -> Unit, modifier: Modifier) {
    val colors = RideCompTheme.colors
    val format = remember(state.unitSystem) { UnitFormatter(state.unitSystem) }
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(RideCompDimens.screenPaddingHorizontal)) {
        item {
            if (state.tours.isEmpty() && state.error != null) {
                BigButton(
                    text = stringResource(R.string.komoot_retry),
                    onClick = { onEvent(KomootEvent.Retry) },
                    isEnabled = !state.isBusy,
                )
            } else if (!state.isBusy) {
                Text(
                    text = stringResource(if (state.tours.isEmpty()) R.string.komoot_empty else R.string.komoot_select),
                    style = RideCompTheme.typography.body,
                    color = colors.textSecondary,
                )
            }
        }
        items(state.tours) { tour ->
            Column(
                modifier = Modifier.fillMaxWidth()
                    .clickable(enabled = !state.isBusy, role = Role.Button) { onEvent(KomootEvent.Import(tour.id)) }
                    .padding(vertical = RideCompDimens.spacingM),
            ) {
                Text(tour.name, style = RideCompTheme.typography.cardTitle, color = colors.textPrimary)
                val type = stringResource(if (tour.isPlanned) R.string.komoot_planned else R.string.komoot_recorded)
                val distance = tour.distanceM?.let { " · ${format.distance(it)} ${format.distanceUnit}" }.orEmpty()
                Text(type + distance, style = RideCompTheme.typography.body, color = colors.textSecondary)
            }
            HorizontalDivider(color = colors.divider)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS)) {
                if (state.hasPrevious) {
                    BigButton(
                        text = stringResource(R.string.komoot_previous),
                        onClick = { onEvent(KomootEvent.Previous) },
                        modifier = Modifier.weight(1f),
                        style = BigButtonStyle.SECONDARY,
                        size = BigButtonSize.TERTIARY,
                        isEnabled = !state.isBusy,
                    )
                }
                if (state.hasNext) {
                    BigButton(
                        text = stringResource(R.string.komoot_next),
                        onClick = { onEvent(KomootEvent.Next) },
                        modifier = Modifier.weight(1f),
                        style = BigButtonStyle.SECONDARY,
                        size = BigButtonSize.TERTIARY,
                        isEnabled = !state.isBusy,
                    )
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(vertical = RideCompDimens.spacingM)) {
                TourLink(state.isBusy, onEvent)
            }
        }
    }
}

@StringRes
private fun KomootError.messageRes(): Int = when (this) {
    KomootError.SIGN_IN -> R.string.komoot_sign_in_error
    KomootError.SESSION -> R.string.komoot_session_error
    KomootError.INVALID_LINK -> R.string.komoot_link_error
    KomootError.UNAVAILABLE -> R.string.komoot_unavailable
    KomootError.NETWORK -> R.string.komoot_network
    KomootError.INVALID_DATA -> R.string.komoot_invalid
    KomootError.TOO_LARGE -> R.string.komoot_too_large
    KomootError.SAVE -> R.string.komoot_save_error
}

@Composable
@ThemePreviews
private fun KomootPreview() {
    RideCompPreview { KomootScreen(KomootUiState(), {}, {}) }
}
