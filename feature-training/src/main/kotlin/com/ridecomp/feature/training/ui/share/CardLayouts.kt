package com.ridecomp.feature.training.ui.share

import androidx.compose.ui.text.TextMeasurer
import com.ridecomp.core.engine.share.ShareDesign

/** Lays out one card; the only place that knows which function draws which design. */
@Suppress("CyclomaticComplexMethod") // One branch per design, exhaustive so none is missed.
internal fun layoutCard(input: CardInput, measurer: TextMeasurer): CardScene = CardBuilder(input, measurer).run {
    when (input.design) {
        ShareDesign.TRACK_LINE -> trackLine()
        ShareDesign.PEAKS -> peaks()
        ShareDesign.RACE_NUMBER -> raceNumber()
        ShareDesign.TRAVEL_CARD -> travelCard()
        ShareDesign.SPEED_COLORS -> speedColors()
        ShareDesign.CHART_CARD -> chartCard()
        ShareDesign.SPLIT_BOARD -> splitBoard()
        ShareDesign.RECORD -> record()
        else -> Unit
    }
    scene()
}
