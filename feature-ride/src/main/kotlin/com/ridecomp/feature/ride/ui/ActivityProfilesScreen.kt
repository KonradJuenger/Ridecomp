package com.ridecomp.feature.ride.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.core.config.LapConfig
import com.ridecomp.core.config.Units
import com.ridecomp.core.model.ActivityProfile
import com.ridecomp.core.model.BuiltInProfiles
import com.ridecomp.core.model.RidingPosition
import com.ridecomp.core.model.ScreenMode
import com.ridecomp.core.model.Surface
import com.ridecomp.core.usecase.ProfileLimits
import com.ridecomp.feature.ride.R
import com.ridecomp.feature.ride.model.displayName
import com.ridecomp.feature.ride.model.labelRes
import com.ridecomp.feature.ride.viewmodel.ActivityProfileEditorUiEvent
import com.ridecomp.feature.ride.viewmodel.ActivityProfileEditorViewModel
import com.ridecomp.feature.ride.viewmodel.ActivityProfilesUiEvent
import com.ridecomp.feature.ride.viewmodel.ActivityProfilesUiState
import com.ridecomp.feature.ride.viewmodel.ActivityProfilesViewModel
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.Choice
import com.ridecomp.ui.component.ChoiceRow
import com.ridecomp.ui.component.ConfirmDialog
import com.ridecomp.ui.component.IconTile
import com.ridecomp.ui.component.ListCard
import com.ridecomp.ui.component.ListCardRow
import com.ridecomp.ui.component.MenuAction
import com.ridecomp.ui.component.OverflowMenu
import com.ridecomp.ui.component.RideCompTextField
import com.ridecomp.ui.component.ScreenScaffold
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.component.SwitchRow
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** Activity profiles list (12-FEATURE-SPECS §4). */
@Composable
fun ActivityProfilesRoute(
    onOpen: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActivityProfilesViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ActivityProfilesScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onOpen = onOpen,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun ActivityProfilesScreen(
    state: ActivityProfilesUiState,
    onEvent: (ActivityProfilesUiEvent) -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    ScreenScaffold(
        modifier = modifier,
        title = stringResource(R.string.profiles_title),
        onBack = onBack,
        backLabel = stringResource(R.string.bikes_back),
    ) {
        Column(modifier = Modifier.pageContent(), verticalArrangement = Arrangement.spacedBy(RideCompDimens.blockGap)) {
            Text(
                text = stringResource(R.string.profiles_intro),
                style = RideCompTheme.typography.body,
                color = RideCompTheme.colors.textSecondary,
            )
            ListCard {
                state.profiles.forEachIndexed { index, profile ->
                    key(profile.id) {
                        ProfileRow(profile, hasDivider = index < state.profiles.lastIndex, onEvent, onOpen)
                    }
                }
            }
        }
    }
    state.deleteCandidate?.let { profile ->
        ConfirmDialog(
            title = stringResource(R.string.profiles_delete_title, profile.displayName()),
            message = stringResource(R.string.profiles_delete_message),
            confirmLabel = stringResource(R.string.profiles_delete),
            dismissLabel = stringResource(R.string.data_pages_cancel),
            onConfirm = { onEvent(ActivityProfilesUiEvent.ConfirmDelete) },
            onDismiss = { onEvent(ActivityProfilesUiEvent.DismissDelete) },
        )
    }
}

/** Scrolls, with the padding of a page. */
@Composable
private fun Modifier.pageContent(): Modifier = verticalScroll(rememberScrollState()).padding(
    start = RideCompDimens.screenPaddingHorizontal,
    end = RideCompDimens.screenPaddingHorizontal,
    bottom = RideCompDimens.screenPaddingBottom,
)

@Composable
private fun ProfileRow(
    profile: ActivityProfile,
    hasDivider: Boolean,
    onEvent: (ActivityProfilesUiEvent) -> Unit,
    onOpen: (Long) -> Unit,
) {
    val name = profile.displayName()
    val copyName = stringResource(R.string.profiles_copy_name, name)
    val duplicate = MenuAction(stringResource(R.string.profiles_duplicate), UiR.drawable.ic_plus) {
        onEvent(ActivityProfilesUiEvent.Duplicate(profile.id, copyName))
    }
    val delete = MenuAction(stringResource(R.string.profiles_delete), UiR.drawable.ic_trash, isDestructive = true) {
        onEvent(ActivityProfilesUiEvent.AskDelete(profile))
    }
    ListCardRow(
        title = name,
        subtitle = stringResource(if (profile.isGpsEnabled) R.string.profiles_gps else R.string.profiles_no_gps),
        onClick = { onOpen(profile.id) },
        hasDivider = hasDivider,
        hasChevron = false,
        leading = {
            IconTile(
                if (profile.isGpsEnabled) UiR.drawable.ic_nav_ride else UiR.drawable.ic_home,
                tint = RideCompTheme.colors.textSecondary,
            )
        },
        trailing = {
            // The built-in profiles cannot be deleted.
            OverflowMenu(
                actions = if (profile.isBuiltIn) persistentListOf(duplicate) else persistentListOf(duplicate, delete),
                isInRow = true,
            )
        },
    )
}

/** Edits one profile; data pages open the page editor for this profile. */
@Composable
fun ActivityProfileEditorRoute(
    profileId: Long,
    onEditPages: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActivityProfileEditorViewModel = koinViewModel(key = profileId.toString()) { parametersOf(profileId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Pages are saved by the page editor: show their state again when coming back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.reload() }
    state.profile?.let {
        ActivityProfileEditorScreen(
            profile = it,
            onEvent = viewModel::onEvent,
            onEditPages = { onEditPages(profileId) },
            onBack = onBack,
            modifier = modifier,
        )
    }
}

@Composable
fun ActivityProfileEditorScreen(
    profile: ActivityProfile,
    onEvent: (ActivityProfileEditorUiEvent) -> Unit,
    onEditPages: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    ScreenScaffold(
        modifier = modifier,
        title = profile.displayName(),
        onBack = onBack,
        backLabel = stringResource(R.string.bikes_back),
    ) {
        Column(
            modifier = Modifier.imePadding().pageContent(),
            verticalArrangement = Arrangement.spacedBy(RideCompDimens.blockGap),
        ) {
            RideCompTextField(
                label = stringResource(R.string.profile_name),
                value = profile.name,
                onValueChange = { onEvent(ActivityProfileEditorUiEvent.Name(it.take(ProfileLimits.NAME_MAX_LENGTH))) },
                placeholder = stringResource(profile.kind.labelRes()),
            )
            ListCard {
                SwitchRow(
                    label = stringResource(R.string.profile_gps),
                    description = stringResource(R.string.profile_gps_description),
                    isChecked = profile.isGpsEnabled,
                    onCheckedChange = { onEvent(ActivityProfileEditorUiEvent.Gps(it)) },
                )
            }
            ProfileSection(stringResource(R.string.profile_section_ride)) {
                RideOverrides(profile, onEvent)
                DataPagesRow(hasOwnPages = profile.dataPages != null, onEditPages)
            }
            if (profile.dataPages != null) {
                BigButton(
                    text = stringResource(R.string.profile_pages_use_general),
                    onClick = { onEvent(ActivityProfileEditorUiEvent.UseGeneralPages) },
                    style = BigButtonStyle.SECONDARY,
                    size = BigButtonSize.TERTIARY,
                )
            }
            ProfileSection(stringResource(R.string.profile_section_power)) { PowerEstimateChoices(profile, onEvent) }
        }
    }
}

@Composable
private fun ProfileSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        SectionHeader(text = title, horizontalPadding = RideCompDimens.none)
        ListCard(content = content)
    }
}

@Composable
private fun RideOverrides(profile: ActivityProfile, onEvent: (ActivityProfileEditorUiEvent) -> Unit) {
    val general = stringResource(R.string.profile_general)
    val on = stringResource(R.string.profile_on)
    val off = stringResource(R.string.profile_off)
    ChoiceRow(
        title = stringResource(R.string.profile_auto_pause),
        choices = listOf<Choice<Boolean?>>(
            Choice(null, general),
            Choice(true, on),
            Choice(false, off),
        ).toImmutableList(),
        selected = profile.isAutoPauseEnabled,
        onSelect = { onEvent(ActivityProfileEditorUiEvent.AutoPause(it)) },
    )
    ChoiceRow(
        title = stringResource(R.string.profile_auto_lap),
        choices = (
            listOf<Choice<Double?>>(Choice(null, general), Choice(ActivityProfile.AUTO_LAP_OFF, off)) +
                LapConfig.AUTO_LAP_CHOICES_M.map {
                    Choice<Double?>(it, stringResource(R.string.profile_km, (it / Units.METERS_PER_KM).toInt()))
                }
            ).toImmutableList(),
        selected = profile.autoLapM,
        onSelect = { onEvent(ActivityProfileEditorUiEvent.AutoLap(it)) },
    )
    ChoiceRow(
        title = stringResource(R.string.profile_screen),
        choices = listOf<Choice<ScreenMode?>>(
            Choice(null, general),
            Choice(ScreenMode.ALWAYS_ON, stringResource(R.string.profile_screen_always_on)),
            Choice(ScreenMode.AUTO_DIM, stringResource(R.string.profile_screen_auto_dim)),
            Choice(ScreenMode.OFF, stringResource(R.string.profile_screen_off)),
        ).toImmutableList(),
        selected = profile.screenMode,
        onSelect = { onEvent(ActivityProfileEditorUiEvent.Screen(it)) },
    )
}

@Composable
private fun PowerEstimateChoices(profile: ActivityProfile, onEvent: (ActivityProfileEditorUiEvent) -> Unit) {
    ChoiceRow(
        title = stringResource(R.string.profile_surface),
        choices = listOf(
            Choice(Surface.ROAD, stringResource(R.string.profile_surface_road)),
            Choice(Surface.GRAVEL, stringResource(R.string.profile_surface_gravel)),
        ).toImmutableList(),
        selected = profile.surface,
        onSelect = { onEvent(ActivityProfileEditorUiEvent.SurfaceChanged(it)) },
    )
    ChoiceRow(
        title = stringResource(R.string.profile_position),
        choices = positionChoices(),
        selected = profile.ridingPosition,
        onSelect = { onEvent(ActivityProfileEditorUiEvent.Position(it)) },
        hasDivider = false,
    )
}

@Composable
private fun positionChoices(): ImmutableList<Choice<RidingPosition>> = listOf(
    Choice(RidingPosition.TOPS, stringResource(R.string.profile_position_tops)),
    Choice(RidingPosition.HOODS, stringResource(R.string.profile_position_hoods)),
    Choice(RidingPosition.DROPS, stringResource(R.string.profile_position_drops)),
).toImmutableList()

@Composable
private fun DataPagesRow(hasOwnPages: Boolean, onEditPages: () -> Unit) {
    ListCardRow(
        title = stringResource(R.string.profile_data_pages),
        value = stringResource(if (hasOwnPages) R.string.profile_pages_own else R.string.profile_pages_general),
        onClick = onEditPages,
        hasDivider = false,
    )
}

private val previewProfiles = BuiltInProfiles.ALL.mapIndexed { index, profile -> profile.copy(id = index + 1L) }

@ThemePreviews
@Composable
private fun ActivityProfilesPreview() {
    RideCompPreview {
        ActivityProfilesScreen(
            state = ActivityProfilesUiState(previewProfiles.toImmutableList(), isLoaded = true),
            onEvent = {},
            onOpen = {},
        )
    }
}

@ThemePreviews
@Composable
private fun ActivityProfileEditorPreview() {
    RideCompPreview { ActivityProfileEditorScreen(profile = previewProfiles[2], onEvent = {}, onEditPages = {}) }
}
