package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.wayback.Town
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The numbers are the cases of docs/phase/phase31-route-builder/PHASE-PLAN.md. */
class RoutePlanTest {
    private fun at(eastM: Int, southM: Int = 0) = PlanPoint(Town.at(eastM.toDouble(), southM.toDouble()))

    private val a = at(0)
    private val b = at(500)
    private val c = at(1000)
    private val d = at(1500)
    private val line = RoutePlan(listOf(a, b, c))
    private val loop = line.closed()

    @Test
    fun `6 - a double tap is one point`() {
        assertEquals(line, line.add(at(1004)))
        assertEquals(line, line.insert(1, at(3)))
        assertEquals(line, line.insert(1, at(497)))
        // Back at the start is not a double tap, on a loop it is.
        assertEquals(4, line.add(at(0)).points.size)
        assertEquals(loop, loop.add(at(0)))
    }

    @Test
    fun `8 - no more than 100 points`() {
        val full = (0 until 150).fold(RoutePlan()) { plan, i -> plan.add(at(i * 100)) }

        assertEquals(100, full.points.size)
        assertTrue(full.isFull)
        assertEquals(full, full.insert(1, at(50)))
        assertFalse(full.remove(3).isFull)
    }

    @Test
    fun `10, 11 - any point can be removed`() {
        assertEquals(listOf(a, c), line.remove(1).points)
        assertEquals(listOf(b, c), line.remove(0).points)
        assertEquals(listOf(a, b), line.remove(2).points)
        assertEquals(line, line.remove(3))
        assertEquals(line, line.remove(-1))
    }

    @Test
    fun `12 - down to nothing`() {
        assertEquals(RoutePlan(), line.remove(0).remove(0).remove(0))
        assertEquals(RoutePlan(), RoutePlan().remove(0))
    }

    @Test
    fun `10 - there and back without the far end is one point`() {
        assertEquals(listOf(a), RoutePlan(listOf(a, b, at(2))).remove(1).points)
        assertEquals(listOf(a, d), RoutePlan(listOf(a, b, at(2), d)).remove(1).points)
        // On a loop the neighbours may be the last and the first point.
        assertEquals(RoutePlan(listOf(a, b), isLoop = true), RoutePlan(listOf(a, b, at(2), c), isLoop = true).remove(3))
    }

    @Test
    fun `13 - a point moves, but not onto its neighbour`() {
        assertEquals(listOf(a, d, c), line.move(1, d).points)
        assertEquals(listOf(a, at(505), c), line.move(1, at(505)).points)
        assertEquals(line, line.move(1, at(995)))
        assertEquals(line, line.move(5, d))
        assertEquals(loop, loop.move(2, at(2)))
        assertEquals(listOf(d), RoutePlan(listOf(a)).move(0, d).points)
    }

    @Test
    fun `17 - a loop ends where it starts`() {
        assertTrue(loop.isLoop)
        assertEquals(listOf(a, b, c, d), loop.add(d).points)
        assertEquals(line, loop.opened())
        // A last tap at the start is the way home itself.
        assertEquals(loop, line.add(at(3)).closed())
        assertEquals(RoutePlan(listOf(a)), RoutePlan(listOf(a)).closed())
    }

    @Test
    fun `18 - a loop without its first point starts at the second`() {
        assertEquals(RoutePlan(listOf(b, c), isLoop = true), loop.remove(0))
        assertEquals(RoutePlan(listOf(c), isLoop = false), loop.remove(0).remove(0))
    }

    @Test
    fun `19 - the other way round, a loop from the same start`() {
        assertEquals(listOf(c, b, a), line.reversed().points)
        assertEquals(RoutePlan(listOf(a, c, b), isLoop = true), loop.reversed())
        assertEquals(RoutePlan(), RoutePlan().reversed())
    }

    private fun RoutePlan.choices() = points.map { it.onward }

    private val chosen = line.choose(0, LegChoice.STRAIGHT).choose(1, LegChoice.DIRECT)

    @Test
    fun `T41_7 - every leg has its own choice`() {
        assertEquals(listOf(LegChoice.STRAIGHT, LegChoice.DIRECT, LegChoice.ROADS), chosen.choices())
        assertEquals(line, chosen.choose(0, LegChoice.ROADS).choose(1, LegChoice.ROADS))
        // An open route has no leg after its last point, a loop has.
        assertEquals(line, line.choose(2, LegChoice.STRAIGHT))
        assertEquals(line, line.choose(-1, LegChoice.STRAIGHT))
        assertEquals(LegChoice.STRAIGHT, loop.choose(2, LegChoice.STRAIGHT).points.last().onward)
    }

    @Test
    fun `T41_7 - a choice stays with its leg when the points change`() {
        // Moving a point keeps the choices on both sides, inserting one gives both halves the same.
        assertEquals(chosen.choices(), chosen.move(1, at(600)).choices())
        val split = chosen.insert(1, at(250))
        assertEquals(LegChoice.STRAIGHT, split.points[0].onward)
        assertEquals(LegChoice.STRAIGHT, split.points[1].onward)
        assertEquals(chosen, split.remove(1))
        // Two different ones become an ordinary leg.
        assertEquals(listOf(LegChoice.ROADS, LegChoice.ROADS), chosen.remove(1).choices())
        assertEquals(listOf(LegChoice.DIRECT, LegChoice.ROADS), chosen.remove(0).choices())
        assertEquals(listOf(LegChoice.STRAIGHT, LegChoice.ROADS), chosen.remove(2).choices())
        // A new point at the end starts with an ordinary leg.
        assertEquals(LegChoice.ROADS, chosen.remove(2).add(d).points[1].onward)
        assertEquals(LegChoice.ROADS, chosen.add(d).points[2].onward)
    }

    @Test
    fun `T41_7 - the other way round every leg keeps its choice, also on a loop`() {
        assertEquals(listOf(LegChoice.DIRECT, LegChoice.STRAIGHT, LegChoice.ROADS), chosen.reversed().choices())
        assertEquals(chosen, chosen.reversed().reversed())

        val home = chosen.closed().choose(2, LegChoice.STRAIGHT)
        assertEquals(listOf(LegChoice.STRAIGHT, LegChoice.DIRECT, LegChoice.STRAIGHT), home.reversed().choices())
        assertEquals(home, home.reversed().reversed())
        assertEquals(chosen, home.opened())
        // A last point at the start is not needed; the leg to it becomes the way home.
        assertEquals(LegChoice.STRAIGHT, line.add(at(3)).choose(2, LegChoice.STRAIGHT).closed().points.last().onward)
    }

    @Test
    fun `20, 21 - every change can be undone, up to 50 steps`() {
        val history = PlanHistory(line).edit { it.remove(0) }.edit { it.closed() }.edit { RoutePlan() }
        assertEquals(RoutePlan(listOf(b, c), isLoop = true), history.undo().plan)
        assertEquals(line, history.undo().undo().undo().plan)
        assertFalse(history.undo().undo().undo().canUndo)
        assertEquals(line, history.undo().undo().undo().undo().plan)
        // Nothing changed, so nothing to undo.
        assertFalse(PlanHistory(line).edit { it.add(c) }.canUndo)

        var long = (0 until 60).fold(PlanHistory()) { all, i -> all.edit { it.add(at(i * 100)) } }
        while (long.canUndo) long = long.undo()
        assertEquals(10, long.plan.points.size)
    }
}
