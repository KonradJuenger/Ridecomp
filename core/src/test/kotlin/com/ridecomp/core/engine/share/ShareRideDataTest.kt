package com.ridecomp.core.engine.share

import com.ridecomp.core.engine.efforts.BestEffort
import com.ridecomp.core.engine.efforts.BestEffortKey
import com.ridecomp.core.engine.track.RideTrack
import com.ridecomp.core.model.RideSample
import com.ridecomp.core.repository.RankedEffort
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Splits, pace along the route and the record of a share card (T34.2). */
class ShareRideDataTest {
    private fun track(seconds: Int, speed: (Int) -> Double, altitude: (Int) -> Double? = { null }) = RideTrack().apply {
        var distance = 0.0
        for (s in 0..seconds) {
            if (s > 0) distance += speed(s)
            val latDeg = -7.0 + distance / 111_320
            add(RideSample(s * 1_000L, latDeg, 110.0, altitudeM = altitude(s), distanceM = distance))
        }
    }

    @Test
    fun `a long ride keeps every split with its time and climb`() {
        val splits = ShareSplits.of(track(6_000, { 10.0 }) { it / 10.0 }, splitM = 1_000.0)

        assertEquals(60, splits.size)
        assertEquals(1_000.0, splits[0].distanceM)
        assertEquals(100.0, splits[30].movingS, 0.5)
        assertEquals(10.0, splits[30].speedMps, 0.1)
        assertEquals(10.0, requireNotNull(splits[30].climbM), 0.2)
        assertNull(ShareSplits.of(track(200, { 10.0 }), 1_000.0).first().climbM)
    }

    @Test
    fun `splits are grouped by a round step until they fit`() {
        val splits = List(42) { ShareSplit(1_000.0, 100.0 + it, 1.0) }

        val board = ShareSplits.grouped(splits, maxRows = 9)
        assertEquals(listOf(5, 10, 15, 20, 25, 30, 35, 40, 42), board.map { it.endIndex })
        assertEquals(5_000.0, board[0].split.distanceM)
        assertEquals(510.0, board[0].split.movingS)
        assertEquals(5.0, board[0].split.climbM)
        assertEquals(2_000.0, board.last().split.distanceM)

        assertEquals(42, ShareSplits.grouped(splits, maxRows = 50).size)
        assertTrue(ShareSplits.grouped(List(1_234) { splits[0] }, maxRows = 9).size <= 9)
        assertTrue(ShareSplits.grouped(emptyList(), 9).isEmpty())
    }

    @Test
    fun `stamps are full groups only`() {
        fun stamps(count: Int) = ShareSplits.stamps(List(count) { ShareSplit(1_000.0, 100.0, null) }, max = 4)

        assertEquals(listOf(10, 20, 30, 40), stamps(42).map { it.endIndex })
        assertEquals(listOf(1_000.0, 2_000.0, 3_000.0, 4_000.0), stamps(42).map { it.elapsedS })
        assertEquals(listOf(2, 4, 6, 8), stamps(9).map { it.endIndex })
        assertEquals(listOf(5, 10, 15), stamps(19).map { it.endIndex })
        assertTrue(stamps(0).isEmpty())
    }

    @Test
    fun `the line carries the pace and hides it with the ends`() {
        // 2 km at 5 m/s, then 2 km at 15 m/s.
        val points = ShareCardDetails.line(track(533, { if (it <= 400) 5.0 else 15.0 }))

        val whole = ShareCardLine.paced(points, isEndsHidden = false)
        assertEquals(5.0, requireNotNull(whole.slowMps), 0.3)
        assertEquals(15.0, requireNotNull(whole.fastMps), 0.3)
        assertEquals(0f, whole.points.first().pace, 0.05f)
        assertEquals(1f, whole.points.last().pace, 0.05f)
        assertTrue(ShareCardLine.paced(points, isEndsHidden = true).points.size < whole.points.size)
        assertTrue(ShareCardLine.paced(emptyList(), true).points.isEmpty())
    }

    @Test
    fun `a long line is thinned but keeps its ends`() {
        val points = (0..20_000).map { LinePoint(-7.0 + it * 1e-5, 110.0, it.toDouble()) }

        val line = ShareCardLine.of(points, isEndsHidden = false)

        assertTrue(line.size <= ShareCardConfig.MAX_LINE_POINTS)
        assertEquals(1f, line.first().y)
        assertEquals(0f, line.last().y)
    }

    @Test
    fun `the record shown is the one that improved most over an earlier value`() {
        fun effort(key: BestEffortKey, value: Double, rank: Int) = RankedEffort(BestEffort(key, value, 0, 1), rank)
        val ranked = listOf(
            effort(BestEffortKey.FASTEST_20_KM, 2_892.0, 1),
            effort(BestEffortKey.LONGEST_RIDE, 42_600.0, 1),
            effort(BestEffortKey.FASTEST_1_KM, 60.0, 2),
            effort(BestEffortKey.MOST_ASCENT, 900.0, 1),
        )
        val before = mapOf(
            BestEffortKey.FASTEST_20_KM to 2_988.0,
            BestEffortKey.LONGEST_RIDE to 42_000.0,
            BestEffortKey.FASTEST_1_KM to 50.0,
        )

        assertEquals(ShareRecord(BestEffortKey.FASTEST_20_KM, 2_892.0, 2_988.0), ShareRecord.best(ranked, before))
        // A first ride has nothing to beat: no record card.
        assertNull(ShareRecord.best(ranked, emptyMap()))
    }

    @Test
    fun `the elevation strip follows the distance, not the time`() {
        // The first kilometre takes 1000 s, the second 100 s; altitude climbs with the distance.
        val slowThenFast = track(1_100, { if (it <= 1_000) 1.0 else 10.0 }) { s ->
            if (s <= 1_000) s * 0.1 else 100.0 + (s - 1_000)
        }

        val strip = ShareCardDetails.elevation(slowThenFast)

        assertEquals(100.0, requireNotNull(strip[ShareCardConfig.PROFILE_POINTS / 2]), 5.0)
        assertEquals(200.0, requireNotNull(strip.last()), 2.0)
    }

    @Test
    fun `kilometres ridden without signal share the time it took`() {
        // 500 m, five minutes without GPS, then 3 km at once.
        val lost = track(500, { s ->
            when {
                s <= 50 -> 10.0
                s < 350 -> 0.0
                s == 350 -> 3_000.0
                else -> 10.0
            }
        }) { it.toDouble() }

        val splits = ShareSplits.of(lost, 1_000.0)

        assertEquals(5, splits.size)
        assertEquals(100.0, splits[1].movingS, 1.0)
        assertEquals(100.0, splits[2].movingS, 1.0)
        assertEquals(100.0, requireNotNull(splits[1].climbM), 1.0)
        assertTrue(splits.all { it.speedMps < 15 })
    }
}
