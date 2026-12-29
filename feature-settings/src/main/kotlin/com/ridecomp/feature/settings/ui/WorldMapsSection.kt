package com.ridecomp.feature.settings.ui

import android.Manifest
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.ridecomp.core.engine.map.WorldArea
import com.ridecomp.feature.settings.R
import com.ridecomp.feature.settings.viewmodel.OfflineMapsUiState
import com.ridecomp.feature.settings.viewmodel.WorldMapsState
import com.ridecomp.feature.settings.viewmodel.WorldMapsViewModel
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.Choice
import com.ridecomp.ui.component.ChoiceChips
import com.ridecomp.ui.component.LinkText
import com.ridecomp.ui.component.ListCard
import com.ridecomp.ui.component.ListCardRow
import com.ridecomp.ui.component.SearchField
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.theme.RideCompDimens
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun WorldMapsSection(state: WorldMapsState, maps: OfflineMapsUiState, model: WorldMapsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingSm)) {
        SectionHeader(stringResource(R.string.world_title), horizontalPadding = RideCompDimens.none)
        when {
            state.isDownloading -> WorldProgress(state) { model.cancelDownload() }
            state.selected != null -> WorldSelection(state, maps, model)
            else -> WorldSearch(state, model)
        }
        Caption(stringResource(R.string.world_credit))
    }
}

@Composable
private fun WorldSearch(state: WorldMapsState, model: WorldMapsViewModel) {
    SearchField(
        query = state.query,
        onQueryChange = model::query,
        hint = stringResource(R.string.world_hint),
        clearLabel = stringResource(R.string.elevation_search_clear),
    )
    if (state.results.isNotEmpty()) {
        ListCard {
            state.results.forEach { city ->
                ListCardRow(
                    title = city.name.ifEmpty { stringResource(R.string.world_custom) },
                    subtitle = listOf(city.country, "${city.center.latDeg}, ${city.center.lonDeg}")
                        .filter { it.isNotBlank() }.joinToString(" · "),
                    onClick = { model.select(city) },
                )
            }
        }
    } else if (state.isSearching || state.isLocating) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    } else if (state.isLocationMissing || state.query.length >= 2) {
        Caption(stringResource(R.string.world_missing))
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        model.locate()
    }
    LinkText(
        stringResource(R.string.world_location),
        onClick = {
            val fine = Manifest.permission.ACCESS_FINE_LOCATION
            permission.launch(arrayOf(fine, Manifest.permission.ACCESS_COARSE_LOCATION))
        },
    )
}

@Composable
private fun WorldSelection(state: WorldMapsState, maps: OfflineMapsUiState, model: WorldMapsViewModel) {
    val area = state.area ?: return
    val center = area.center
    val label = area.label.ifEmpty { stringResource(R.string.world_custom) }
    val widths = WorldArea.widths(center.latDeg)
    val stored = maps.maps.firstOrNull { it.name == area.name }
    Caption("$label · ${center.latDeg}, ${center.lonDeg}")
    ChoiceChips(
        label = stringResource(R.string.world_width),
        choices = widths.map { Choice(it, stringResource(R.string.world_km, it)) }.toImmutableList(),
        selected = state.width,
        columns = widths.size,
        horizontalPadding = RideCompDimens.none,
        onSelect = model::width,
    )
    Caption(stringResource(R.string.world_info))
    if (stored != null) {
        Caption(stringResource(if (stored.hasTerrain) R.string.world_saved else R.string.world_map_only))
    }
    state.error?.let { Caption(stringResource(it.labelRes(), label)) }
    BigButton(
        text = stringResource(if (stored == null) R.string.world_download else R.string.world_update),
        isEnabled = !maps.isImporting && !maps.provinces.isDownloading && maps.isLoaded,
        onClick = { model.download(maps.isMobileDataAllowed) },
    )
    LinkText(stringResource(R.string.world_change), { model.query("") })
}

@Composable
private fun WorldProgress(state: WorldMapsState, cancel: () -> Unit) {
    val context = LocalContext.current
    if (state.total > 0) {
        Caption(
            stringResource(
                R.string.maps_regions_downloading,
                Formatter.formatShortFileSize(context, state.done),
                Formatter.formatShortFileSize(context, state.total),
            ),
        )
        LinearProgressIndicator(progress = { state.done.toFloat() / state.total }, modifier = Modifier.fillMaxWidth())
    } else {
        Caption(stringResource(R.string.world_preparing))
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
    LinkText(stringResource(R.string.backup_cancel), cancel)
}
