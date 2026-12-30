package com.ridecomp.feature.routes.ui

import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.core.engine.route.Route
import com.ridecomp.core.engine.route.RouteClimb
import com.ridecomp.core.engine.route.RouteConfig
import com.ridecomp.core.usecase.ExportFileNames
import com.ridecomp.core.usecase.ExportFormat
import com.ridecomp.core.util.UnitFormatter
import com.ridecomp.feature.routes.R
import com.ridecomp.feature.routes.viewmodel.GpxSave
import com.ridecomp.feature.routes.viewmodel.RouteDetailEffect
import com.ridecomp.feature.routes.viewmodel.RouteDetailUiEvent
import com.ridecomp.feature.routes.viewmodel.RouteDetailUiState
import com.ridecomp.feature.routes.viewmodel.RouteDetailViewModel
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.component.AlertBanner
import com.ridecomp.ui.component.AlertSeverity
import com.ridecomp.ui.component.BannerAction
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.CardTone
import com.ridecomp.ui.component.ConfirmDialog
import com.ridecomp.ui.component.EmptyState
import com.ridecomp.ui.component.IconSquareButton
import com.ridecomp.ui.component.IconTile
import com.ridecomp.ui.component.LinkText
import com.ridecomp.ui.component.ListCard
import com.ridecomp.ui.component.ListCardRow
import com.ridecomp.ui.component.MenuAction
import com.ridecomp.ui.component.OverflowMenu
import com.ridecomp.ui.component.RideChart
import com.ridecomp.ui.component.RideChartLabels
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.RideCompDialog
import com.ridecomp.ui.component.RideCompTextField
import com.ridecomp.ui.component.ScreenScaffold
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.component.StatGrid
import com.ridecomp.ui.component.StatItem
import com.ridecomp.ui.component.TrackSketch
import com.ridecomp.ui.component.WarningCard
import com.ridecomp.ui.map.MapSource
import com.ridecomp.ui.map.RouteMap
import com.ridecomp.ui.preview.RideCompPreview
import com.ridecomp.ui.preview.ThemePreviews
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.theme.WindowWidthClass
import com.ridecomp.ui.udf.ObserveEffects
import com.ridecomp.ui.util.isLandscape
import kotlinx.collections.immutable.toImmutableList
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** Route detail entry point (T3.2). */
@Composable
fun RouteDetailRoute(
    routeId: Long,
    onOpenRoute: (Long) -> Unit,
    onDeleted: () -> Unit,
    onRideRoute: (Long) -> Unit,
    onEditRoute: (Long) -> Unit,
    onOpenRouteMap: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onOpenOfflineMaps: () -> Unit = {},
    onBack: () -> Unit = {},
    viewModel: RouteDetailViewModel = koinViewModel(key = routeId.toString()) { parametersOf(routeId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val mapSource by viewModel.mapSource.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is RouteDetailEffect.Open -> onOpenRoute(effect.routeId)
            RouteDetailEffect.Deleted -> onDeleted()
        }
    }
    val gpxPicker = rememberLauncherForActivityResult(
        remember { ActivityResultContracts.CreateDocument(gpxTypeOnThisPhone()) },
    ) { uri -> uri?.let { viewModel.onEvent(RouteDetailUiEvent.SaveGpx(it.toString())) } }
    RouteDetailScreen(
        state = state,
        onEvent = viewModel::onEvent,
        onRide = { onRideRoute(routeId) },
        onSaveGpx = { state.route?.let { gpxPicker.launch(ExportFileNames.ofRoute(it.name)) } },
        onEdit = { onEditRoute(routeId) },
        onOpenMap = { onOpenRouteMap(routeId) },
        onOpenOfflineMaps = onOpenOfflineMaps,
        onBack = onBack,
        modifier = modifier,
        mapSource = mapSource,
    )
}

/** With a type that Android does not link to ".gpx" it names a second copy "Route.gpx (1)", which no app opens. */
private fun gpxTypeOnThisPhone(): String =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(ExportFormat.GPX.extension) ?: UNKNOWN_FILE_TYPE

@Composable
fun RouteDetailScreen(
    state: RouteDetailUiState,
    onEvent: (RouteDetailUiEvent) -> Unit,
    onRide: () -> Unit,
    modifier: Modifier = Modifier,
    onSaveGpx: () -> Unit = {},
    onEdit: () -> Unit = {},
    onOpenMap: () -> Unit = {},
    onOpenOfflineMaps: () -> Unit = {},
    onBack: () -> Unit = {},
    mapSource: MapSource = MapSource(),
) {
    val route = state.route
    var isRenaming by rememberSaveable { mutableStateOf(false) }
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    ScreenScaffold(
        modifier = modifier,
        title = route?.name ?: stringResource(R.string.routes_title),
        subtitle = route?.sourceLabel,
        onBack = onBack,
        backLabel = stringResource(R.string.route_cancel),
        action = route?.let {
            { DetailMenu(it, state.canEdit, onEvent, onEdit, { isRenaming = true }, { isDeleting = true }) }
        },
        banner = state.gpxSave?.takeIf { it != GpxSave.SAVING }?.let {
            { GpxBanner(isSaved = it == GpxSave.SAVED, onShown = { onEvent(RouteDetailUiEvent.GpxMessageShown) }) }
        },
    ) {
        when {
            state.isMissing -> EmptyState(message = stringResource(R.string.route_missing))
            route != null -> {
                // On its side the phone is too low for a button that stays.
                val isLow = isLandscape()
                RouteContent(route, state, onEvent, onSaveGpx, Modifier.weight(1f)) {
                    RouteMapSection(state, mapSource, onOpenMap, onOpenOfflineMaps)
                    if (isLow) RideButton(onRide)
                }
                if (!isLow) {
                    RideButton(
                        onRide,
                        Modifier.padding(
                            start = RideCompDimens.screenPaddingHorizontal,
                            top = RideCompDimens.spacingSm,
                            end = RideCompDimens.screenPaddingHorizontal,
                            bottom = RideCompDimens.screenPaddingBottom,
                        ),
                    )
                }
            }
        }
    }
    if (route != null && isRenaming) {
        RenameDialog(route.name, onDismiss = { isRenaming = false }) { name ->
            isRenaming = false
            onEvent(RouteDetailUiEvent.Rename(name))
        }
    }
    if (route != null && isDeleting) {
        ConfirmDialog(
            title = stringResource(R.string.route_delete_title, route.name),
            message = stringResource(R.string.route_delete_message),
            confirmLabel = stringResource(R.string.route_delete),
            dismissLabel = stringResource(R.string.route_cancel),
            onConfirm = {
                isDeleting = false
                onEvent(RouteDetailUiEvent.Delete)
            },
            onDismiss = { isDeleting = false },
        )
    }
}

@Composable
private fun GpxBanner(isSaved: Boolean, onShown: () -> Unit) {
    AlertBanner(
        message = stringResource(if (isSaved) R.string.route_gpx_saved else R.string.route_gpx_failed),
        severity = if (isSaved) AlertSeverity.OK else AlertSeverity.DANGER,
        actions = listOf(BannerAction(stringResource(R.string.routes_ok), onShown)),
    )
}

@Composable
private fun RideButton(onRide: () -> Unit, modifier: Modifier = Modifier) {
    BigButton(text = stringResource(R.string.route_ride), onClick = onRide, modifier = modifier)
}

@Composable
private fun DetailMenu(
    route: Route,
    canEdit: Boolean,
    onEvent: (RouteDetailUiEvent) -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val reversedName = stringResource(R.string.route_reversed_name, route.name)
    OverflowMenu(
        listOfNotNull(
            MenuAction(stringResource(R.string.route_rename), UiR.drawable.ic_edit, onClick = onRename),
            MenuAction(stringResource(R.string.planner_edit_title), UiR.drawable.ic_nav_routes, onClick = onEdit)
                .takeIf { canEdit },
            MenuAction(stringResource(R.string.route_reverse), UiR.drawable.ic_swap) {
                onEvent(RouteDetailUiEvent.Reverse(reversedName))
            },
            MenuAction(
                stringResource(R.string.route_delete),
                UiR.drawable.ic_trash,
                isDestructive = true,
                onClick = onDelete,
            ),
        ).toImmutableList(),
    )
}

@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    RideCompDialog(
        title = stringResource(R.string.route_rename),
        confirmLabel = stringResource(R.string.route_rename_save),
        onConfirm = { onRename(name) },
        onDismiss = onDismiss,
        isConfirmEnabled = name.isNotBlank(),
        iconRes = UiR.drawable.ic_edit,
        dismissLabel = stringResource(R.string.route_cancel),
    ) {
        RideCompTextField(
            label = stringResource(R.string.route_name),
            value = name,
            onValueChange = { name = it.take(RouteConfig.MAX_NAME_LENGTH) },
            error = if (name.isBlank()) stringResource(R.string.route_name_empty) else null,
        )
    }
}

/**
 * Route map (13-UI-SCREENS #12, D-90): online while there is internet, else from the tile cache (T11.11) and
 * an offline file that covers the area, else a note that the map shows with internet.
 */
@Composable
private fun RouteMapSection(
    state: RouteDetailUiState,
    mapSource: MapSource,
    onOpenMap: () -> Unit,
    onOpenOfflineMaps: () -> Unit,
) {
    val hasMap = mapSource.hasTiles || state.isAreaOffline
    // The line alone still shows the shape, here and full screen.
    if (hasMap || state.mapLine.size > 1) {
        Box {
            RouteLine(state, mapSource, hasMap)
            IconSquareButton(
                iconRes = UiR.drawable.ic_expand,
                contentDescription = stringResource(R.string.route_open_map),
                onClick = onOpenMap,
                modifier = Modifier.align(Alignment.TopEnd).padding(RideCompDimens.spacingS),
                tint = RideCompTheme.colors.textPrimary,
            )
        }
    }
    if (!hasMap) {
        WarningCard(
            title = stringResource(R.string.route_map_missing_title),
            message = stringResource(R.string.route_map_missing),
            actionLabel = stringResource(R.string.route_map_import),
            onAction = onOpenOfflineMaps,
        )
    } else if (!mapSource.isOnline && state.isAreaOffline) {
        RideCompCard(tone = CardTone.OK) {
            Text(
                text = stringResource(R.string.route_map_offline),
                style = RideCompTheme.typography.bodyStrong,
                color = RideCompTheme.colors.ok,
            )
        }
    }
}

@Composable
private fun RouteLine(state: RouteDetailUiState, mapSource: MapSource, hasMap: Boolean) {
    val description = stringResource(R.string.route_map_description)
    if (hasMap) {
        RouteMap(
            isOnline = mapSource.isOnline,
            isCached = mapSource.isCached,
            regionPaths = state.mapRegions,
            route = state.mapLine,
            description = description,
            isTouchable = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(RideCompDimens.routeMapHeight)
                .clip(RoundedCornerShape(RideCompDimens.cornerRadiusCard)),
        )
    } else {
        TrackSketch(
            points = state.mapLine,
            description = description,
            lineColor = RideCompTheme.colors.accent,
            hasEndpoints = true,
        )
    }
}

/** [top] is the map, and the ride button where it cannot stay at the bottom. */
@Composable
private fun RouteContent(
    route: Route,
    state: RouteDetailUiState,
    onEvent: (RouteDetailUiEvent) -> Unit,
    onSaveGpx: () -> Unit,
    modifier: Modifier,
    top: @Composable () -> Unit,
) {
    val format = remember(state.unitSystem) { UnitFormatter(state.unitSystem) }
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = RideCompDimens.screenPaddingHorizontal)
            .padding(bottom = if (isLandscape()) RideCompDimens.screenPaddingBottom else RideCompDimens.none),
        verticalArrangement = Arrangement.spacedBy(RideCompDimens.blockGap),
    ) {
        top()
        RouteStats(route, state, format)
        BigButton(
            text = stringResource(R.string.route_gpx_save),
            onClick = onSaveGpx,
            style = BigButtonStyle.SECONDARY,
            isEnabled = state.gpxSave != GpxSave.SAVING,
            size = BigButtonSize.TERTIARY,
            iconRes = UiR.drawable.ic_download,
        )
        if (state.elevation.isEmpty()) {
            Text(
                text = stringResource(R.string.route_no_elevation),
                style = RideCompTheme.typography.body,
                color = RideCompTheme.colors.textSecondary,
            )
        } else {
            ElevationCard(state, format)
            ClimbList(state, format) { climb, name -> onEvent(RouteDetailUiEvent.MakeSegment(climb, name)) }
        }
    }
}

@Composable
private fun RouteStats(route: Route, state: RouteDetailUiState, format: UnitFormatter) {
    val distance = StatItem(
        stringResource(R.string.route_distance),
        format.distance(route.distanceM),
        unit = format.distanceUnit,
    )
    val ascent = StatItem(
        stringResource(R.string.route_ascent),
        format.elevation(route.ascentM),
        unit = format.elevationUnit,
    ).takeIf { state.elevation.isNotEmpty() || route.ascentM > 0 }
    val items = listOfNotNull(distance, ascent).toImmutableList()
    StatGrid(items, columns = items.size)
}

@Composable
private fun ElevationCard(state: RouteDetailUiState, format: UnitFormatter) {
    val title = stringResource(R.string.route_elevation_profile)
    val locale = LocalConfiguration.current.locales[0]
    RideCompCard {
        Text(text = title, style = RideCompTheme.typography.dataLabel, color = RideCompTheme.colors.textSecondary)
        RideChart(
            values = state.elevation,
            labels = RideChartLabels(yUnit = format.elevationUnit, xUnit = format.distanceUnit, description = title),
            formatX = { String.format(locale, DISTANCE_FORMAT, it, format.distanceUnit) },
            formatY = { String.format(locale, ELEVATION_FORMAT, it, format.elevationUnit) },
            isFilled = true,
        )
    }
}

/** Each climb with its numbers and "make it a segment" (12-FEATURE-SPECS §6.2, T4.2). */
@Composable
private fun ClimbList(state: RouteDetailUiState, format: UnitFormatter, onMakeSegment: (RouteClimb, String) -> Unit) {
    val climbs = state.climbs
    if (climbs.isEmpty()) {
        Text(
            text = stringResource(R.string.route_no_climbs),
            style = RideCompTheme.typography.body,
            color = RideCompTheme.colors.textSecondary,
        )
        return
    }
    Column {
        SectionHeader(stringResource(R.string.route_climbs_title), horizontalPadding = RideCompDimens.none)
        ListCard {
            climbs.forEachIndexed { index, climb ->
                val name = stringResource(R.string.route_climb_segment_name, state.route?.name.orEmpty(), index + 1)
                ClimbRow(
                    number = index + 1,
                    climb = climb,
                    format = format,
                    isSegment = climb.index in state.segmentClimbs,
                    hasDivider = index < climbs.lastIndex,
                    onMakeSegment = { onMakeSegment(climb, name) },
                )
            }
        }
    }
}

@Composable
private fun ClimbRow(
    number: Int,
    climb: RouteClimb,
    format: UnitFormatter,
    isSegment: Boolean,
    hasDivider: Boolean,
    onMakeSegment: () -> Unit,
) {
    // The link needs a line of its own at 320 dp.
    val isNarrow = RideCompTheme.widthClass == WindowWidthClass.COMPACT
    val link: @Composable () -> Unit = {
        LinkText(stringResource(R.string.route_climb_make_segment), onClick = onMakeSegment)
    }
    ListCardRow(
        title = stringResource(R.string.route_climb_label, number),
        subtitle = stringResource(
            R.string.route_climb_stats,
            format.distance(climb.lengthM),
            format.distanceUnit,
            format.grade(climb.avgGradePercent),
            format.elevation(climb.gainM),
            format.elevationUnit,
        ),
        leading = { IconTile(UiR.drawable.ic_mountain, tint = RideCompTheme.colors.textSecondary) },
        trailing = link.takeIf { !isSegment && !isNarrow },
        footer = if (isSegment) {
            {
                Text(
                    text = stringResource(R.string.route_climb_segment_made),
                    style = RideCompTheme.typography.caption,
                    color = RideCompTheme.colors.ok,
                )
            }
        } else {
            link.takeIf { isNarrow }
        },
        hasDivider = hasDivider,
    )
}

private const val UNKNOWN_FILE_TYPE = "application/octet-stream"
private const val DISTANCE_FORMAT = "%.1f %s"
private const val ELEVATION_FORMAT = "%.0f %s"

@ThemePreviews
@Composable
private fun RouteDetailPreview() {
    RideCompPreview {
        RouteDetailScreen(
            state = RouteDetailUiState(route = Route(1, "Kaliurang loop", "kaliurang.gpx", 42_300.0, 780.0, 0)),
            onEvent = {},
            onRide = {},
        )
    }
}
