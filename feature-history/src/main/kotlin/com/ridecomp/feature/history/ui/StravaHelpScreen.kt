package com.ridecomp.feature.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.feature.history.R
import com.ridecomp.feature.history.viewmodel.StravaHelpUiState
import com.ridecomp.feature.history.viewmodel.StravaHelpViewModel
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.IconTile
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.ScreenScaffold
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.component.Step
import com.ridecomp.ui.component.StepList
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.util.rememberLinkOpener
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel

/** Strava's upload page, opened in the browser (04-INTEGRATIONS §E.1). The app itself sends nothing. */
private const val STRAVA_UPLOAD_URL = "https://www.strava.com/upload/select"

/** Upload guide (T1.15, T36.4): link the account, or upload the file by hand. */
@Composable
fun StravaHelpRoute(onBack: () -> Unit, onConnect: () -> Unit, modifier: Modifier = Modifier) {
    val state by koinViewModel<StravaHelpViewModel>().uiState.collectAsStateWithLifecycle()
    val openLink = rememberLinkOpener()
    StravaHelpScreen(state, onBack, onConnect, onOpenUpload = { openLink(STRAVA_UPLOAD_URL) }, modifier = modifier)
}

@Composable
fun StravaHelpScreen(
    state: StravaHelpUiState,
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onOpenUpload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(modifier = modifier, title = stringResource(R.string.strava_help_title), onBack = onBack) {
        // Nothing until the status is known, so the page does not jump.
        val canConnect = state.canConnect ?: return@ScreenScaffold
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = RideCompDimens.screenPaddingHorizontal)
                .padding(bottom = RideCompDimens.screenPaddingBottom),
            verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
        ) {
            if (canConnect) ConnectCard(onConnect)
            SectionHeader(
                stringResource(if (canConnect) R.string.strava_help_manual_or else R.string.strava_help_manual),
                horizontalPadding = RideCompDimens.none,
            )
            StepList(
                persistentListOf(
                    Step(
                        stringResource(R.string.strava_help_step_1),
                        stringResource(R.string.strava_help_step_1_detail),
                    ),
                    Step(stringResource(R.string.strava_help_open), stringResource(R.string.strava_help_step_2_detail)),
                    Step(
                        stringResource(R.string.strava_help_step_3),
                        stringResource(R.string.strava_help_step_3_detail),
                    ),
                ),
            )
            BigButton(
                text = stringResource(R.string.strava_help_open),
                onClick = onOpenUpload,
                style = BigButtonStyle.SECONDARY,
                size = BigButtonSize.TERTIARY,
                iconRes = UiR.drawable.ic_open_external,
            )
        }
    }
}

@Composable
private fun ConnectCard(onConnect: () -> Unit) {
    val colors = RideCompTheme.colors
    RideCompCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm),
        ) {
            IconTile(UiR.drawable.ic_upload, tint = colors.textSecondary)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.strava_help_connect_title),
                    style = RideCompTheme.typography.bodyStrong,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.strava_help_connect_body),
                    style = RideCompTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
        }
        BigButton(text = stringResource(R.string.strava_help_connect), onClick = onConnect)
    }
}

@ThemePreviews
@Composable
private fun StravaHelpPreview() {
    RideCompPreview { StravaHelpScreen(StravaHelpUiState(canConnect = true), {}, {}, {}) }
}
