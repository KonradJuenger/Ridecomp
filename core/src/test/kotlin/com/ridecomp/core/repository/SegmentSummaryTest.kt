package com.ridecomp.core.repository

import com.ridecomp.core.engine.map.MapBounds
import com.ridecomp.core.engine.segments.Segment
import com.ridecomp.core.engine.segments.SegmentPoint
import com.ridecomp.core.engine.segments.SegmentSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The last pass against the record in the segment list (T35.1). */
class SegmentSummaryTest {
    @Test
    fun `a slower last pass has its gap to the record`() {
        val summary = summary(best = 522.0, last = 535.0, efforts = 12)

        assertEquals(13_000L, summary.lastGapMs)
        assertFalse(summary.isNewRecord)
    }

    @Test
    fun `a last pass that set the record is a new record`() {
        assertTrue(summary(best = 118.0, last = 118.0, efforts = 7, isLastPr = true).isNewRecord)
    }

    @Test
    fun `a last pass equal to an older record is not a new one`() {
        val summary = summary(best = 118.0, last = 118.0, efforts = 7)

        assertFalse(summary.isNewRecord)
        assertEquals(0L, summary.lastGapMs)
    }

    @Test
    fun `a faster older ride added later takes the record away`() {
        val summary = summary(best = 110.0, last = 118.0, efforts = 8, isLastPr = true)

        assertFalse(summary.isNewRecord)
        assertEquals(8_000L, summary.lastGapMs)
    }

    @Test
    fun `the gap fits the two times shown in whole seconds`() {
        // Shown as 8:42 and 8:43.
        assertEquals(1_000L, summary(best = 522.9, last = 523.1, efforts = 2).lastGapMs)
        // Both shown as 8:42.
        assertEquals(0L, summary(best = 522.1, last = 522.9, efforts = 2).lastGapMs)
    }

    @Test
    fun `one pass or none has nothing to compare`() {
        val single = summary(best = 118.0, last = 118.0, efforts = 1, isLastPr = true)

        assertNull(single.lastGapMs)
        assertFalse(single.isNewRecord)
        assertNull(summary(best = null, last = null, efforts = 0).lastGapMs)
    }

    private fun summary(best: Double?, last: Double?, efforts: Int, isLastPr: Boolean = false) = SegmentSummary(
        segment = Segment(
            id = 1,
            name = "Climb",
            lengthM = 1_000.0,
            gainM = 0.0,
            avgGradePercent = 0.0,
            points = listOf(SegmentPoint(0.0, 0.0, 0.0), SegmentPoint(0.0, 0.0, 1_000.0)),
            bounds = MapBounds(0.0, 0.0, 0.0, 0.0),
            source = SegmentSource.ACTIVITY,
            createdAtMs = 0,
        ),
        bestElapsedS = best,
        effortCount = efforts,
        lastElapsedS = last,
        lastRiddenAtMs = last?.let { 1_000L },
        isLastPr = isLastPr,
    )
}
