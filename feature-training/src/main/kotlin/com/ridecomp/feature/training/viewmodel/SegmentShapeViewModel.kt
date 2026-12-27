package com.ridecomp.feature.training.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import com.ridecomp.core.usecase.ObserveSegmentUseCase
import com.ridecomp.core.util.downsample
import com.ridecomp.ui.map.MapPoint
import com.ridecomp.ui.udf.NoEffect
import com.ridecomp.ui.udf.UdfViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Immutable
data class SegmentShapeUiState(val points: ImmutableList<MapPoint> = persistentListOf())

/** The small line of a segment in the list, loaded once per card on the screen (T35.1). */
class SegmentShapeViewModel(segmentId: Long, observeSegment: ObserveSegmentUseCase) :
    UdfViewModel<SegmentShapeUiState, Unit, NoEffect>(SegmentShapeUiState()) {
    init {
        viewModelScope.launch {
            val points = observeSegment(segmentId).first()?.points.orEmpty()
                .downsample(MAX_POINTS)
                .map { MapPoint(it.latDeg, it.lonDeg) }
                .toImmutableList()
            updateState { copy(points = points) }
        }
    }

    override fun onEvent(event: Unit) = Unit

    private companion object {
        const val MAX_POINTS = 100
    }
}
