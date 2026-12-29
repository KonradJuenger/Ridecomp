package com.ridecomp.feature.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ridecomp.core.engine.map.MapPackError
import com.ridecomp.core.engine.map.WorldArea
import com.ridecomp.core.source.NetworkStatusSource
import com.ridecomp.core.source.RideController
import com.ridecomp.core.source.WorldCity
import com.ridecomp.core.source.WorldMapSize
import com.ridecomp.core.source.WorldMapSource
import com.ridecomp.core.usecase.FindPositionUseCase
import com.ridecomp.core.usecase.MapLimitCheck
import com.ridecomp.core.usecase.ObserveMapTilesUseCase
import com.ridecomp.core.usecase.PositionResult
import com.ridecomp.core.util.runCatchingCancellable
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class WorldMapsState(
    val query: String = "",
    val results: List<WorldCity> = emptyList(),
    val selected: WorldCity? = null,
    val width: Int = DEFAULT_WIDTH,
    val isSearching: Boolean = false,
    val isLocating: Boolean = false,
    val isLocationMissing: Boolean = false,
    val isDownloading: Boolean = false,
    val review: WorldMapSize? = null,
    val done: Long = 0,
    val total: Long = 0,
    val error: MapPackError? = null,
) {
    val area: WorldArea? get() = selected?.let { WorldArea(it.center, width, it.name) }

    companion object {
        const val DEFAULT_WIDTH = 20
    }
}

internal class WorldMapsViewModel(
    private val source: WorldMapSource,
    private val location: FindPositionUseCase,
    private val limits: MapLimitCheck,
    private val network: NetworkStatusSource,
    private val rides: RideController,
    observeTiles: ObserveMapTilesUseCase,
) : ViewModel() {
    private val state = MutableStateFlow(WorldMapsState())
    val ui = state.asStateFlow()
    val tiles = observeTiles()
    private var search: Job? = null
    private var transfer: Job? = null

    fun query(input: String) {
        if (state.value.isDownloading) return
        search?.cancel()
        val text = input.take(MAX_QUERY)
        state.value = WorldMapsState(query = text, width = state.value.width)
        val point = WorldArea.coordinates(text)
        if (point != null) {
            state.update { it.copy(results = listOf(WorldCity("", "", point))) }
        } else if (text.trim().length >= 2 && ',' !in text) {
            state.update { it.copy(isSearching = true) }
            search = viewModelScope.launch {
                delay(DEBOUNCE_MS)
                val found = runCatchingCancellable { source.search(text) }.getOrDefault(emptyList())
                state.update { it.copy(results = found, isSearching = false) }
            }
        }
    }

    fun select(city: WorldCity) {
        selectArea(WorldArea.at(city.center, state.value.width, city.name))
    }

    fun selectArea(area: WorldArea) {
        if (state.value.isDownloading) return
        search?.cancel()
        state.value = WorldMapsState(
            selected = WorldCity(area.label, "", area.center),
            width = area.widthKm,
        )
    }

    fun width(km: Int) {
        val area = state.value.area ?: return
        if (km in WorldArea.widths(area.center.latDeg)) selectArea(area.copy(widthKm = km))
    }

    fun locate() {
        if (state.value.isDownloading) return
        search?.cancel()
        state.value = WorldMapsState(isLocating = true, width = state.value.width)
        search = viewModelScope.launch {
            val result = location()
            if (result is PositionResult.Found && kotlin.math.abs(result.at.latDeg) <= WorldArea.MAX_LAT) {
                select(WorldCity("", "", result.at))
            } else {
                state.update { it.copy(isLocating = false, isLocationMissing = true) }
            }
        }
    }

    fun stop() {
        if (state.value.isLocating) {
            search?.cancel()
            state.update { it.copy(isLocating = false) }
        }
        if (state.value.isDownloading) cancelDownload()
    }

    private suspend fun blockReason(isMobileAllowed: Boolean): MapPackError? {
        val status = network.observe().first()
        return when {
            rides.activeActivityId.value != null -> MapPackError.RIDING
            !status.isConnected -> MapPackError.NO_NETWORK
            !status.isUnmetered && !isMobileAllowed -> MapPackError.NEEDS_WIFI
            else -> null
        }
    }

    fun download(isMobileAllowed: Boolean) {
        val area = state.value.area ?: return
        if (transfer?.isActive == true) return
        state.update { it.copy(isDownloading = true, done = 0, total = 0, error = null) }
        transfer = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val blocked = blockReason(isMobileAllowed)
            if (blocked != null) {
                cancelDownload(blocked)
                return@launch
            }
            val watchRide = launch {
                rides.activeActivityId.collect { if (it != null) cancelDownload(MapPackError.RIDING) }
            }
            val watchNetwork = launch {
                network.observe().collect {
                    if (!it.isConnected) cancelDownload(MapPackError.NO_NETWORK)
                    if (it.isConnected && !it.isUnmetered && !isMobileAllowed) cancelDownload(MapPackError.NEEDS_WIFI)
                }
            }
            try {
                val error = runCatchingCancellable {
                    source.download(area, limits.roomFor(area.name), ::review) { done, total ->
                        state.update { it.copy(done = done, total = total) }
                    }
                }.getOrDefault(MapPackError.DOWNLOAD_FAILED)
                state.update { it.copy(isDownloading = false, review = null, error = error) }
            } finally {
                watchRide.cancel()
                watchNetwork.cancel()
            }
        }
        transfer?.start()
    }

    private suspend fun review(size: WorldMapSize) {
        state.update { it.copy(review = size, total = size.totalBytes) }
        state.first { it.isDownloading && it.review == null }
    }

    fun confirmDownload() {
        state.update { it.copy(review = null) }
    }

    fun cancelDownload(error: MapPackError? = null) {
        transfer?.cancel()
        state.update { it.copy(isDownloading = false, review = null, error = error) }
    }

    private companion object {
        const val DEBOUNCE_MS = 250L
        const val MAX_QUERY = 100
    }
}
