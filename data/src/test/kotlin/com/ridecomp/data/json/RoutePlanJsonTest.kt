package com.ridecomp.data.json

import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.planner.LegChoice
import com.ridecomp.core.engine.planner.LegKind
import com.ridecomp.core.engine.planner.PlanPoint
import com.ridecomp.core.engine.planner.RoutePlan
import com.ridecomp.core.engine.planner.RouteStyle
import com.ridecomp.core.engine.planner.SavedLeg
import com.ridecomp.core.engine.planner.SavedPlan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.json.JSONObject

class RoutePlanJsonTest {
    private val saved = SavedPlan(
        RoutePlan(
            listOf(PlanPoint(TrailPoint(-7.0, 110.123456789012345)), PlanPoint(TrailPoint(0.1 + 0.2, 1e-7), 312.5)),
            isLoop = true,
        ),
        listOf(SavedLeg(LegKind.ROAD, 12), SavedLeg(LegKind.NO_MAP, 13)),
    )

    @Test
    fun `a plan comes back to the last digit`() {
        assertEquals(saved, RoutePlanJson.decode(RoutePlanJson.encode(saved)))
    }

    @Test
    fun `T41_7 - the rider's choices come back, and a plan without them is written as before`() {
        val points = saved.plan.points
        val chosen = SavedPlan(
            saved.plan.copy(
                points = listOf(points[0].copy(onward = LegChoice.DIRECT), points[1].copy(onward = LegChoice.STRAIGHT)),
            ),
            listOf(SavedLeg(LegKind.DIRECT, 12, walkedM = 410.5), SavedLeg(LegKind.CHOSEN, 13)),
        )
        val json = RoutePlanJson.encode(chosen)
        assertEquals(chosen, RoutePlanJson.decode(json))
        assertNull(RoutePlanJson.decode(json.replace("\"straight\"", "\"flying\"")))
        assertNull(RoutePlanJson.decode(json.replace("410.5", "-410.5")))
        assertNull(RoutePlanJson.decode(json.replace("410.5", "\"NaN\"")))

        val before = """{"v":1,"loop":false,"p":[[-7.5,110.25,60],[-7.25,110.5,60]],"l":[["road",12]]}"""
        val plan = SavedPlan(
            RoutePlan(
                listOf(PlanPoint(TrailPoint(-7.5, 110.25)), PlanPoint(TrailPoint(-7.25, 110.5))),
                style = RouteStyle.SHORTEST,
            ),
            listOf(SavedLeg(LegKind.ROAD, 12)),
        )
        assertEquals(plan, RoutePlanJson.decode(before))
        assertEquals(JSONObject(before).toString(), JSONObject(RoutePlanJson.encode(plan)).toString())
    }

    @Test
    fun `T41_4 - the style comes back, an unknown one is no plan`() {
        for (style in RouteStyle.entries) {
            val styled = saved.copy(plan = saved.plan.choose(style))
            assertEquals(styled, RoutePlanJson.decode(RoutePlanJson.encode(styled)))
        }
        val json = RoutePlanJson.encode(saved)
        assertNull(RoutePlanJson.decode(json.replace("\"balanced\"", "\"scenic\"")))
        assertNull(RoutePlanJson.decode(json.replace("\"balanced\"", "null")))
    }

    @Test
    fun `anything damaged, foreign or newer is no plan`() {
        val json = RoutePlanJson.encode(saved)
        listOf(
            null,
            "",
            "[]",
            json.dropLast(5),
            json.replace("road", "ferry"),
            json.replace("\"v\":1", "\"v\":2"),
            json.replace("110.", "910."),
        ).forEach { assertNull(RoutePlanJson.decode(it), "$it") }
    }
}
