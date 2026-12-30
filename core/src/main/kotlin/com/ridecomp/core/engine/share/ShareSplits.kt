package com.ridecomp.core.engine.share

import com.ridecomp.core.config.Units
import com.ridecomp.core.engine.efforts.BestEffortConfig
import com.ridecomp.core.engine.efforts.BestEffortKey
import com.ridecomp.core.engine.track.RideTrack
import com.ridecomp.core.repository.RankedEffort
import kotlin.math.abs

/** One full split: its length, moving time and height difference (null without altitude). */
public data class ShareSplit(val distanceM: Double, val movingS: Double, val climbM: Double?) {
    val speedMps: Double get() = if (movingS > 0) distanceM / movingS else 0.0
}

/** Neighbouring splits taken together; [endIndex] counts splits from the start ("km 25"). */
public data class SplitGroup(val endIndex: Int, val split: ShareSplit, val elapsedS: Double)

/** Splits of a ride of any length for the chart, the board and the travel card (T34.2). */
public object ShareSplits {
    private val STEPS = listOf(1, 2, 5, 10, 20, 50, 100, 200, 500, 1_000)

    /**
     * Every full split of [splitM] (moving time: pauses never count, like best efforts). A stretch ridden
     * without signal arrives as one jump; the splits in it share its time and climb.
     */
    public fun of(track: RideTrack, splitM: Double): List<ShareSplit> {
        if (track.size == 0) return emptyList()
        val splits = mutableListOf<ShareSplit>()
        var last = Mark(0.0, 0.0, track.altitudeM(0))
        var start = last
        var moving = 0.0
        for (i in 1 until track.size) {
            val gapS = (track.timeMs(i) - track.timeMs(i - 1)).toDouble() / Units.MS_PER_SECOND
            moving += if (gapS <= BestEffortConfig.MAX_CONTINUOUS_GAP_S) gapS else BestEffortConfig.SAMPLE_INTERVAL_S
            val here = Mark(track.distanceM(i) - track.distanceM(0), moving, track.altitudeM(i))
            if (here.distanceM <= last.distanceM) continue
            while (here.distanceM >= (splits.size + 1) * splitM) {
                val end = last.towards(here, (splits.size + 1) * splitM)
                val climb = (end.altitudeM - start.altitudeM).takeUnless(Double::isNaN)
                splits += ShareSplit(splitM, end.movingS - start.movingS, climb)
                start = end
            }
            last = here
        }
        return splits
    }

    /** Where the ride was after [distanceM]; the altitude is NaN when unknown. */
    private class Mark(val distanceM: Double, val movingS: Double, val altitudeM: Double) {
        fun towards(next: Mark, atM: Double): Mark {
            val share = (atM - distanceM) / (next.distanceM - distanceM)
            return Mark(
                atM,
                movingS + (next.movingS - movingS) * share,
                altitudeM + (next.altitudeM - altitudeM) * share,
            )
        }
    }

    /** [splits] by the smallest round step that gives at most [maxRows]; the last group may be shorter. */
    public fun grouped(splits: List<ShareSplit>, maxRows: Int): List<SplitGroup> {
        val step = STEPS.firstOrNull { (splits.size + it - 1) / it <= maxRows } ?: splits.size
        return groups(splits, step)
    }

    /** At most [max] full groups, for the stamps of the travel card. */
    public fun stamps(splits: List<ShareSplit>, max: Int): List<SplitGroup> {
        val step = STEPS.firstOrNull { splits.size / it <= max } ?: splits.size
        return groups(splits.take(splits.size / step.coerceAtLeast(1) * step), step)
    }

    private fun groups(splits: List<ShareSplit>, step: Int): List<SplitGroup> {
        if (splits.isEmpty()) return emptyList()
        var elapsed = 0.0
        return splits.chunked(step).mapIndexed { i, chunk ->
            elapsed += chunk.sumOf { it.movingS }
            val climbs = chunk.mapNotNull { it.climbM }
            SplitGroup(
                endIndex = i * step + chunk.size,
                split = ShareSplit(
                    distanceM = chunk.sumOf { it.distanceM },
                    movingS = chunk.sumOf { it.movingS },
                    climbM = if (climbs.size == chunk.size) climbs.sum() else null,
                ),
                elapsedS = elapsed,
            )
        }
    }
}

/** A record the ride broke and the value it beat (T34.2). */
public data class ShareRecord(val key: BestEffortKey, val value: Double, val previous: Double) {
    /** How much better, as a share of the old value. */
    private val gain: Double get() = if (previous != 0.0) abs(value - previous) / abs(previous) else 0.0

    public companion object {
        /** The record that improved most; null when no earlier value was beaten (a first ride beats nothing). */
        public fun best(ranked: List<RankedEffort>, before: Map<BestEffortKey, Double>): ShareRecord? =
            ranked.filter { it.rank == 1 }
                .mapNotNull { (effort) -> before[effort.key]?.let { ShareRecord(effort.key, effort.value, it) } }
                .maxByOrNull { it.gain }
    }
}
