package com.ridecomp.feature.routes

import androidx.lifecycle.SavedStateHandle
import com.ridecomp.core.engine.planner.RouteStyle
import com.ridecomp.core.engine.wayback.RoadTiles
import com.ridecomp.feature.routes.viewmodel.PlannerPanel
import com.ridecomp.feature.routes.viewmodel.RouteOption
import com.ridecomp.feature.routes.viewmodel.RoutePlannerUiEvent
import com.ridecomp.ui.map.MapPoint
import java.util.Base64
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

/** The rider chooses another route (T41.4), in the town of `RouteChoiceTest` in :core. */
@OptIn(ExperimentalCoroutinesApi::class)
class RoutePlannerStyleTest : RoutePlannerTestBase() {
    private val both = listOf(RouteStyle.BALANCED, RouteStyle.SMALL_ROADS)

    @BeforeTest
    fun buildTown() {
        val town = Base64.getDecoder().decode(TOWN)
        roads.tiles = RoadTiles { x, y -> town.takeIf { x == TILE_X && y == TILE_Y } }
    }

    private fun town(lonDeg: Double) = RoutePlannerUiEvent.Tap(MapPoint(LAT_DEG, lonDeg), RADIUS_M)

    private fun List<RouteOption>.styles() = map { it.style }

    @Test
    fun `T41_4 - another route is chosen, saved with its own numbers, and undone`() = runTest(dispatcher) {
        val planner = viewModel()
        planner.onEvent(town(START))
        planner.onEvent(town(END))
        advanceUntilIdle()
        assertEquals(both, planner.state.choices.styles())
        assertEquals(RouteStyle.BALANCED, planner.state.style)
        val (balanced, small) = planner.state.choices
        assertEquals(balanced.distanceM, planner.state.distanceM)
        assertEquals(1_600.0, assertNotNull(small.distanceM), 5.0)
        assertTrue(small.points.size > 2)

        planner.onEvent(RoutePlannerUiEvent.ChooseStyle(RouteStyle.SMALL_ROADS))
        // At once, without a search.
        assertEquals(small.distanceM, planner.state.distanceM)
        assertEquals(listOf(balanced, small), planner.state.choices)
        advanceUntilIdle()
        assertEquals(RouteStyle.SMALL_ROADS, planner.state.style)
        assertTrue(planner.state.canStore)
        planner.onEvent(RoutePlannerUiEvent.Save("Small"))
        advanceUntilIdle()
        assertEquals(RouteStyle.SMALL_ROADS, assertNotNull(routes.getPlan(1)).plan.style)

        planner.onEvent(RoutePlannerUiEvent.Undo)
        assertEquals(RouteStyle.BALANCED, planner.state.style)
        assertEquals(balanced.distanceM, planner.state.distanceM)
    }

    @Test
    fun `T41_4 - while the others are searched again the row stays, without old numbers or lines`() =
        runTest(dispatcher) {
            val planner = viewModel()
            planner.onEvent(town(START))
            planner.onEvent(town(END))
            advanceUntilIdle()
            planner.onEvent(RoutePlannerUiEvent.ChooseStyle(RouteStyle.SMALL_ROADS))
            planner.onEvent(RoutePlannerUiEvent.Move(0, MapPoint(LAT_DEG, NEARER), RADIUS_M))
            assertEquals(both, planner.state.choices.styles())
            planner.state.choices.forEach {
                assertNull(it.distanceM)
                assertNull(it.nameAt)
                assertTrue(it.points.isEmpty())
            }
            advanceUntilIdle()
            assertEquals(both, planner.state.choices.styles())
            planner.state.choices.forEach { assertNotNull(it.distanceM) }

            planner.onEvent(RoutePlannerUiEvent.Clear)
            assertTrue(planner.state.choices.isEmpty())
            assertEquals(RouteStyle.BALANCED, planner.state.style)
        }

    @Test
    fun `T41_4 - a row without the chosen style is not kept`() = runTest(dispatcher) {
        val planner = viewModel()
        planner.onEvent(town(START))
        planner.onEvent(town(END))
        advanceUntilIdle()
        planner.onEvent(RoutePlannerUiEvent.ChooseStyle(RouteStyle.GENTLE))
        planner.onEvent(RoutePlannerUiEvent.ChooseStyle(RouteStyle.BALANCED))
        planner.onEvent(RoutePlannerUiEvent.Move(0, MapPoint(LAT_DEG, NEARER), RADIUS_M))
        advanceUntilIdle()
        assertEquals(both, planner.state.choices.styles())
        repeat(2) { planner.onEvent(RoutePlannerUiEvent.Undo) }
        assertEquals(RouteStyle.GENTLE, planner.state.style)
        assertTrue(planner.state.choices.isEmpty())
        advanceUntilIdle()
        assertTrue(RouteStyle.GENTLE in planner.state.choices.styles())
    }

    @Test
    fun `T41_4 - the route can be saved before the others are known`() = runTest(dispatcher) {
        val planner = viewModel()
        planner.onEvent(town(START))
        planner.onEvent(town(END))
        val before = mutableListOf<Boolean>()
        val watching = launch(UnconfinedTestDispatcher(testScheduler)) {
            planner.uiState.collect { if (it.choices.isEmpty()) before += it.canStore }
        }
        advanceUntilIdle()
        watching.cancel()
        assertTrue(before.last())
        assertEquals(both, planner.state.choices.styles())
    }

    @Test
    fun `T41_4 - the chosen style survives when Android closes the app`() = runTest(dispatcher) {
        val planner = viewModel()
        planner.onEvent(town(START))
        planner.onEvent(town(END))
        planner.onEvent(RoutePlannerUiEvent.ChooseStyle(RouteStyle.SMALL_ROADS))
        advanceUntilIdle()

        val again = viewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        advanceUntilIdle()
        assertEquals(RouteStyle.SMALL_ROADS, again.state.style)
        assertEquals(planner.state.choices, again.state.choices)
    }

    @Test
    fun `T41_4 - choosing a style closes no panel, and leaves nothing behind without points`() = runTest(dispatcher) {
        val planner = viewModel()
        planner.onEvent(town(START))
        planner.onEvent(town(END))
        planner.onEvent(RoutePlannerUiEvent.ShowPoints)
        planner.onEvent(RoutePlannerUiEvent.ChooseStyle(RouteStyle.SMALL_ROADS))
        assertEquals(PlannerPanel.Points, planner.state.panel)
        planner.onEvent(RoutePlannerUiEvent.Undo)
        planner.onEvent(RoutePlannerUiEvent.Undo)
        planner.onEvent(RoutePlannerUiEvent.Undo)
        assertEquals(false, planner.state.canUndo)
        assertTrue(planner.state.choices.isEmpty())
    }

    private companion object {
        const val TILE_X = 13_209
        const val TILE_Y = 8_549

        /** Between 600 and 1800 m east: straight on a residential road, or a tertiary one 80 m to the south. */
        const val TOWN = "GokBCgVyb2FkcxIREgIAABgCIgkJ9ge0Ggr2BwASERICAAAYAiIJCcQvtBoK9gcAEhQSAgABGAIiDAns" +
            "D7QaEuwPAOwPABIZEgIAABgCIhEJ7A+0GhqkBY4CkBUApAWNAhoLa2luZF9kZXRhaWwiCgoIdGVydGlh" +
            "cnkiDQoLcmVzaWRlbnRpYWwogCA="
        const val LAT_DEG = -7.828829840880168

        /** 400, 580 and 2000 m east. */
        const val START = 110.24044313662392
        const val NEARER = 110.24207516529219
        const val END = 110.25495005811962
    }
}
