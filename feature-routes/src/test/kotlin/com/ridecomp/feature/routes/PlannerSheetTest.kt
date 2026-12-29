package com.ridecomp.feature.routes

import com.ridecomp.feature.routes.ui.SheetPull
import com.ridecomp.feature.routes.ui.isSmallAfter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The panel of the planner that can be made small (T41.8). */
class PlannerSheetTest {
    private fun pull(isSmall: Boolean = false) = SheetPull(isSmall).apply { measured(openPx = 1_000, smallPx = 200) }

    @Test
    fun `T41_8 - the panel follows the finger between open and small`() {
        val pull = pull()

        assertEquals(100f, pull.pull(100f))
        assertEquals(900, pull.heightPx)
        assertTrue(pull.isHeld)

        assertEquals(700f, pull.pull(5_000f), "only what moved the panel is used")
        assertEquals(200, pull.heightPx)
        assertEquals(1f, pull.part, "exactly small, so the short text is shown")
    }

    @Test
    fun `T41_8 - pulled up beyond open, the rest is left for the text to scroll`() {
        val pull = pull()
        pull.pull(50f)

        assertEquals(-50f, pull.pull(-80f), absoluteTolerance = 0.01f)
        assertEquals(1_000, pull.heightPx)
    }

    @Test
    fun `T41_8 - a small panel keeps its height when the open one changes`() {
        val pull = pull(isSmall = true)

        pull.measured(openPx = 1_300, smallPx = 200)

        assertEquals(200, pull.heightPx)
    }

    @Test
    fun `T41_8 - a panel that is no higher than its small form cannot be pulled`() {
        val pull = SheetPull(isSmall = false).apply { measured(openPx = 200, smallPx = 250) }

        assertEquals(0f, pull.pull(100f))
        assertEquals(200, pull.heightPx)
    }

    @Test
    fun `T41_8 - every release is noticed, also within one frame`() {
        val pull = pull()
        pull.pull(10f)
        pull.release()

        assertFalse(pull.isHeld)
        assertEquals(1, pull.releases)
    }

    @Test
    fun `T41_8 - a fling decides, else how far the panel was moved`() {
        fun after(part: Float, velocity: Float, wasSmall: Boolean) =
            isSmallAfter(part, velocity, minFling = 500f, wasSmall)

        assertTrue(after(part = 0.05f, velocity = 900f, wasSmall = false))
        assertFalse(after(part = 0.95f, velocity = -900f, wasSmall = true))
        assertFalse(after(part = 0.2f, velocity = 0f, wasSmall = false), "a small slip leaves it open")
        assertTrue(after(part = 0.4f, velocity = 0f, wasSmall = false))
        assertTrue(after(part = 0.8f, velocity = 0f, wasSmall = true), "a small slip leaves it small")
        assertFalse(after(part = 0.6f, velocity = 0f, wasSmall = true))
    }
}
