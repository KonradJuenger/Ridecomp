package com.ridecomp.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.core.engine.map.MapTiles
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.map.WorldArea
import com.ridecomp.feature.settings.R
import com.ridecomp.feature.settings.viewmodel.WorldMapsState
import com.ridecomp.ui.R as UiR
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.IconSquareButton
import com.ridecomp.ui.component.LinkText
import com.ridecomp.ui.component.ScreenScaffold
import com.ridecomp.ui.map.AreaPickerMap
import com.ridecomp.ui.map.MapPoint
import com.ridecomp.ui.map.MapSource
import com.ridecomp.ui.map.PlannerCamera
import com.ridecomp.ui.theme.RideCompDimens
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow

/** Keep edits local until the rider accepts the highlighted square. */
@Composable
internal fun WorldAreaPicker(state: WorldMapsState, tiles: Flow<MapTiles>, onSelect: (WorldArea) -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    LinkText(stringResource(R.string.world_pick), { isOpen = true })
    if (!isOpen) return
    Dialog(onDismissRequest = { isOpen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val map by tiles.collectAsStateWithLifecycle(initialValue = MapTiles.NONE)
        var center by rememberSaveable {
            mutableStateOf(state.area?.center?.let { doubleArrayOf(it.latDeg, it.lonDeg) })
        }
        var width by rememberSaveable { mutableIntStateOf(state.width) }
        val area = center?.let { (lat, lon) ->
            val point = TrailPoint(lat, lon)
            val city = state.selected?.takeIf { it.center == point }
            WorldArea.at(point, width, city?.name.orEmpty())
        }
        ScreenScaffold(
            title = stringResource(R.string.world_pick),
            onBack = { isOpen = false },
            backLabel = stringResource(R.string.backup_cancel),
        ) {
            val hint = stringResource(if (map.isOnline) R.string.world_tap else R.string.world_offline)
            AreaPickerMap(
                area = area?.bounds?.let {
                    PlannerCamera.Area(MapPoint(it.minLat, it.minLon), MapPoint(it.maxLat, it.maxLon))
                },
                source = MapSource(map.isOnline, map.hasCache),
                paths = map.regionPaths.toImmutableList(),
                description = hint,
                onTap = { point -> center = doubleArrayOf(point.latDeg, point.lonDeg) },
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            Column(modifier = Modifier.padding(RideCompDimens.spacingM)) {
                Caption(hint)
                if (area != null) {
                    AreaSize(area) { width = it }
                    BigButton(
                        text = stringResource(R.string.world_use),
                        onClick = {
                            onSelect(area)
                            isOpen = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AreaSize(area: WorldArea, onWidth: (Int) -> Unit) {
    val widths = WorldArea.widths(area.center.latDeg)
    val index = widths.indexOf(area.widthKm)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = RideCompDimens.spacingS),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconSquareButton(
            UiR.drawable.ic_minus,
            stringResource(R.string.world_smaller),
            onClick = { onWidth(widths[index - 1]) },
            isEnabled = index > 0,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Caption(stringResource(R.string.world_dimensions, area.widthKm))
            Caption(stringResource(R.string.world_center, area.center.latDeg, area.center.lonDeg))
        }
        IconSquareButton(
            UiR.drawable.ic_plus,
            stringResource(R.string.world_larger),
            onClick = { onWidth(widths[index + 1]) },
            isEnabled = index < widths.lastIndex,
        )
    }
}
