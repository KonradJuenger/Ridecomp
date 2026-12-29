package com.ridecomp.feature.routes

import androidx.lifecycle.SavedStateHandle
import com.ridecomp.core.engine.planner.LegChoice
import com.ridecomp.core.engine.planner.LegNote
import com.ridecomp.feature.routes.viewmodel.PlannerPanel
import com.ridecomp.feature.routes.viewmodel.RoutePlannerUiEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

/** The rider chooses the way of one leg (T41.7). */
@OptIn(ExperimentalCoroutinesApi::class)
class RoutePlannerLegTest : RoutePlannerTestBase() {
    @Test
    fun `T41_7 - the rider makes one leg a straight line, and takes it back`() = runTest(dispatcher) {
        val planner = viewModel()
        planner.tap(0, 2, 4)
        advanceUntilIdle()
        // From the line itself.
        planner.tap(1)
        assertIs<PlannerPanel.Insert>(planner.state.panel)
        planner.onEvent(RoutePlannerUiEvent.ShowLeg(0))
        advanceUntilIdle()
        assertEquals(PlannerPanel.Leg(0), planner.state.panel)
        assertEquals(LegChoice.ROADS, planner.state.options?.chosen)
        assertEquals(false, planner.state.options?.isSearching)
        assertNull(planner.state.note)

        planner.onEvent(RoutePlannerUiEvent.Choose(LegChoice.STRAIGHT))
        advanceUntilIdle()
        // The panel stays open, the map and the numbers follow.
        assertEquals(PlannerPanel.Leg(0), planner.state.panel)
        assertEquals(LegChoice.STRAIGHT, planner.state.options?.chosen)
        assertEquals(LegNote(0, LegChoice.STRAIGHT), planner.state.note)
        assertTrue(planner.state.hasStraightLine)
        assertTrue(planner.state.canStore)
        // The other leg is straight because the map is missing; that is said as before.
        assertEquals(2, planner.state.straight?.fromNumber)

        planner.onEvent(RoutePlannerUiEvent.Undo)
        assertEquals(PlannerPanel.Leg(0), planner.state.panel)
        assertEquals(LegChoice.ROADS, planner.state.options?.chosen)
        assertNull(planner.state.note)
        // One step further back the leg is gone, and its panel too.
        planner.onEvent(RoutePlannerUiEvent.Undo)
        assertEquals(PlannerPanel.Summary, planner.state.panel)
    }

    @Test
    fun `T41_7 - a choice survives when Android closes the app`() = runTest(dispatcher) {
        val planner = viewModel()
        planner.tap(0, 1, 2)
        planner.onEvent(RoutePlannerUiEvent.ShowLeg(1))
        planner.onEvent(RoutePlannerUiEvent.Choose(LegChoice.STRAIGHT))
        advanceUntilIdle()

        val again = viewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        advanceUntilIdle()
        assertEquals(LegNote(1, LegChoice.STRAIGHT), again.state.note)
        assertEquals(planner.state.distanceM, again.state.distanceM)
    }

    @Test
    fun `T41_7 - there is no panel for a leg that does not exist`() = runTest(dispatcher) {
        val planner = viewModel()
        planner.tap(0, 1)
        advanceUntilIdle()
        planner.onEvent(RoutePlannerUiEvent.ShowLeg(1))
        planner.onEvent(RoutePlannerUiEvent.Choose(LegChoice.STRAIGHT))
        assertEquals(PlannerPanel.Summary, planner.state.panel)
        assertNull(planner.state.note)

        // On a loop it is the way home.
        planner.onEvent(RoutePlannerUiEvent.ToggleLoop)
        planner.onEvent(RoutePlannerUiEvent.ShowLeg(1))
        planner.onEvent(RoutePlannerUiEvent.Choose(LegChoice.STRAIGHT))
        advanceUntilIdle()
        assertEquals(1, planner.state.note?.leg)
        planner.onEvent(RoutePlannerUiEvent.ToggleLoop)
        assertEquals(PlannerPanel.Summary, planner.state.panel)
    }

    @Test
    fun `T41_7 - undoing a choice leaves the panel of its point open`() = runTest(dispatcher) {
        val planner = viewModel()
        planner.tap(0, 1, 2)
        planner.onEvent(RoutePlannerUiEvent.ShowLeg(1))
        planner.onEvent(RoutePlannerUiEvent.Choose(LegChoice.STRAIGHT))
        planner.onEvent(RoutePlannerUiEvent.Select(1))
        planner.onEvent(RoutePlannerUiEvent.Undo)
        assertEquals(PlannerPanel.Point(1), planner.state.panel)
        assertNull(planner.state.note)
    }
}
