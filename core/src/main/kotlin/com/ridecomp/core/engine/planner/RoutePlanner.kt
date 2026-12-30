package com.ridecomp.core.engine.planner

import com.ridecomp.core.engine.map.TrailPoint

/**
 * Turns a [RoutePlan] into a line (T31.2). Everything found is kept by what it was found for, so a late answer never
 * replaces a newer one, and undo costs nothing. Use from one thread; the search itself runs on another.
 *
 * After each edit show [now], and call [findNext] with the plan of that moment until it returns false; then
 * [findReason] and [findOthers] in the same way.
 */
public class RoutePlanner(private val finder: LegFinder) {
    private val places = Recent<PlanPoint, TrailPoint>()
    private val legs = Legs()

    /** How much of a leg goes over main roads, where the leg itself does not tell. */
    private val mainRoads = Recent<Stretch, Double>()
    private var offer: Offer? = null
    private var heightsVersion = 0

    /** The other half of the road at a place; null = none. */
    private val otherSides = Recent<TrailPoint, TrailPoint?>()

    /** Points of a saved route stay where they were. */
    private val restored = mutableSetOf<PlanPoint>()

    /** The legs of [settledPlan] whose ends were already tried on the other side of the road. */
    private val settled = mutableSetOf<Stretch>()
    private var settledPlan = RoutePlan()
    private var isSettled = false

    /** What is known of [plan]. */
    public fun now(plan: RoutePlan): PlannedRoute =
        PlannedRoute(plan.points.map { placeOf(it) ?: it.tap }, stretches(plan).map { it?.let(::known) })

    /** Finds one missing place or leg, or a better side of the road; false when nothing is missing. */
    public suspend fun findNext(plan: RoutePlan): Boolean {
        val point = plan.points.firstOrNull { placeOf(it) == null }
        if (point != null) {
            places[point.spot()] = finder.place(point.tap, point.snapM)
            return true
        }
        val missing = stretches(plan).firstNotNullOfOrNull { it?.let(::missingFor) }
        missing?.let { find(it) }
        return missing != null || settleNext(plan)
    }

    /** Why a leg goes round, and all ways of the leg the rider [asked] for; one search, false when all is known. */
    public suspend fun findReason(plan: RoutePlan, asked: Int?): Boolean {
        val missing = stretches(plan).withIndex().firstNotNullOfOrNull { (i, stretch) ->
            stretch?.takeIf { i == asked || it.choice == LegChoice.ROADS && known(it)?.isRound(it) == true }
                ?.let { listOf(it.copy(choice = LegChoice.ROADS), it.copy(choice = LegChoice.DIRECT)) }
                ?.firstOrNull { legs[it] == null }
        }
        missing?.let { find(it) }
        return missing != null
    }

    /** The routes to choose from (T41.4): the balanced one first, none when all are alike. Null = not known yet. */
    public fun choices(plan: RoutePlan): List<RouteChoice>? {
        // Choosing one of them does not change them.
        val offered = offer?.takeIf { it.isFor == balanced(plan) && it.counts(plan.style) }
        return offered?.choices ?: emptyList<RouteChoice>().takeIf { plan.points.size < 2 || styles(plan).size < 2 }
    }

    /** So many points take long in every style: then only the chosen one, and the way back to the balanced one. */
    private fun styles(plan: RoutePlan): Collection<RouteStyle> =
        if (plan.points.size <= PlannerConfig.MAX_CHOICE_POINTS) {
            RouteStyle.entries
        } else {
            setOf(RouteStyle.BALANCED, plan.style)
        }

    /** What [choices] needs, after [findNext]: one search, false when all is known. */
    public suspend fun findOthers(plan: RoutePlan): Boolean {
        if (choices(plan) != null) return false
        val own = stretches(plan)
        // Leg by leg: so the roads between two points are read once.
        val all = own.flatMap { stretch -> styles(plan).map { stretch?.copy(style = it) } }.filterNotNull()
        val missing = all.firstNotNullOfOrNull(::missingFor)
        val unmeasured = all.firstOrNull { mainRoadM(it) == null }
        when {
            missing != null -> {
                val leg = known(missing.copy(style = plan.style))
                // Where no road leads, none does for another style.
                if (leg != null && leg.isLost) legs[missing] = leg else find(missing)
            }
            unmeasured != null -> mainRoads[unmeasured] =
                finder.leg(unmeasured.from, unmeasured.to, unmeasured.style).mainRoadM ?: 0.0
            else -> offerChoices(plan)
        }
        return true
    }

    private suspend fun offerChoices(plan: RoutePlan) {
        val routes = styles(plan).map { styled(plan, it) }
        // Without the map of a saved route the other ways are only straight lines.
        val isMapGone = routes.map { it.route.legs.map { leg -> leg?.isLost } }.distinct().size > 1
        val isOverRoads = routes.any { it.route.legs.any { leg -> leg?.kind == LegKind.ROAD } }
        val heights = heightsVersion
        val choices = if (isMapGone || !isOverRoads) emptyList() else finder.choices(routes, plan.style)
        // Other heights meanwhile: once more.
        if (heights == heightsVersion) offer = Offer(balanced(plan), plan.style, choices)
    }

    private fun styled(plan: RoutePlan, style: RouteStyle): StyledRoute {
        val styled = plan.choose(style)
        return StyledRoute(style, now(styled), stretches(styled).filterNotNull().sumOf { mainRoadM(it) ?: 0.0 })
    }

    /** Null when it must be searched again: a saved route does not tell. */
    private fun mainRoadM(stretch: Stretch): Double? =
        known(stretch)?.let { if (it.kind == LegKind.ROAD) it.mainRoadM ?: mainRoads[stretch] else 0.0 }

    /** What the choices were made for. */
    private fun balanced(plan: RoutePlan) = stretches(plan.choose(RouteStyle.BALANCED))

    /** About the last leg of [plan] of which there is something to tell; a reason counts once it is found. */
    public fun note(plan: RoutePlan): LegNote? = stretches(plan).withIndex().reversed()
        .firstNotNullOfOrNull { (index, stretch) -> stretch?.let { note(index, it) } }

    private fun note(index: Int, stretch: Stretch): LegNote? {
        val leg = known(stretch) ?: return null
        val direct = legs[stretch.copy(choice = LegChoice.DIRECT)]
        val hasShorter = direct?.isWorthIt(leg, stretch.straightM) == true
        return when {
            leg.kind == LegKind.CHOSEN || leg.isAgainst -> LegNote(index, stretch.choice, leg.isAgainst)
            !leg.isRound(stretch) -> null
            // Without the map nobody knows why it goes round.
            direct == null || direct.kind == LegKind.NO_MAP || direct.kind == LegKind.TOO_FAR -> null
            else -> LegNote(index, LegChoice.ROADS, isAgainst = hasShorter && direct.isAgainst, hasShorter)
        }
    }

    /** The ways of leg [index] as far as they are known; null when there is no such leg. */
    public fun options(plan: RoutePlan, index: Int): LegOptions? {
        val stretch = stretches(plan).getOrNull(index) ?: return null
        val roads = legs[stretch.copy(choice = LegChoice.ROADS)]
        val direct = legs[stretch.copy(choice = LegChoice.DIRECT)]
        val isOffered = direct != null &&
            roads != null &&
            (stretch.choice == LegChoice.DIRECT || direct.isWorthIt(roads, stretch.straightM))
        return LegOptions(
            leg = index,
            chosen = stretch.choice,
            straightM = stretch.straightM,
            isSearching = roads == null || direct == null,
            roads = roads,
            direct = direct.takeIf { isOffered && direct.kind == LegKind.DIRECT },
        )
    }

    /** Puts back what was found before, e.g. a saved route: it stays as it was, even without its map. */
    public fun restore(plan: RoutePlan, found: List<RouteLeg>) {
        plan.points.forEach { places[it.spot()] = it.tap }
        restored += plan.points.map { it.spot() }
        stretches(plan).filterNotNull().zip(found).forEach { (stretch, leg) ->
            val choice = when (leg.kind) {
                LegKind.DIRECT -> LegChoice.DIRECT
                LegKind.CHOSEN -> LegChoice.STRAIGHT
                else -> LegChoice.ROADS
            }
            legs[stretch.copy(choice = choice)] = leg
            // Also when the way that was chosen did not exist: a newer map does not change a saved route.
            legs[stretch] = leg
        }
    }

    /** After a map was downloaded: what did not follow a road is searched again. */
    public suspend fun retryStraight() {
        finder.release()
        places.entries.removeAll { (point, place) -> point.tap == place }
        legs.forgetLost()
        offer = null
        otherSides.clear()
        settled.clear()
        isSettled = false
    }

    /** After climb data was downloaded or deleted: it counts for new legs, what was found stays (T41.2). */
    public suspend fun onNewHeights() {
        heightsVersion++
        offer = null
        finder.release()
    }

    /**
     * Where a leg goes a long way round, one of its ends may be on the wrong side of a divided road (T41.7). The other
     * side counts when the whole route gets a good deal shorter.
     */
    private suspend fun settleNext(plan: RoutePlan): Boolean {
        // Another style leaves the points where they are.
        val points = plan.choose(RouteStyle.BALANCED)
        if (points != settledPlan) {
            settledPlan = points
            settled.clear()
            isSettled = false
        }
        val stretch = stretches(plan).filterNotNull()
            .firstOrNull { it.choice == LegChoice.ROADS && it !in settled && known(it)?.isRound(it) == true }
        if (stretch == null || isSettled) {
            isSettled = true
            return false
        }
        settled += stretch
        for (point in plan.points.filter { placeOf(it) == stretch.from || placeOf(it) == stretch.to }) {
            val place = placeOf(point)
            val other = if (place == null || point.spot() in restored) null else otherSide(place)
            if (other != null && lengthM(plan) - lengthM(plan, point.spot() to other) >= PlannerConfig.ROUND_EXTRA_M) {
                places[point.spot()] = other
                break
            }
        }
        return true
    }

    private suspend fun otherSide(place: TrailPoint): TrailPoint? {
        if (place !in otherSides) otherSides[place] = finder.otherSide(place)
        return otherSides[place]
    }

    /** Of the whole route, with one point at another place; without a road there it is no way to go. */
    private suspend fun lengthM(plan: RoutePlan, moved: Pair<PlanPoint, TrailPoint>? = null): Double =
        stretches(plan, moved).filterNotNull().sumOf { stretch ->
            while (true) find(missingFor(stretch) ?: break)
            val leg = known(stretch)
            if (leg == null || leg.isLost) NO_ROAD_M else leg.distanceM
        }

    private suspend fun find(stretch: Stretch) {
        legs[stretch] = when (stretch.choice) {
            LegChoice.ROADS -> finder.leg(stretch.from, stretch.to, stretch.style)
            LegChoice.DIRECT -> finder.direct(stretch.from, stretch.to)
            LegChoice.STRAIGHT -> straight(stretch.from, stretch.to, LegKind.CHOSEN)
        }
    }

    /** Without a direct way the ordinary one counts. */
    private fun known(stretch: Stretch): RouteLeg? {
        val leg = legs[stretch]
        val isMissing = stretch.choice == LegChoice.DIRECT && leg != null && leg.kind != LegKind.DIRECT
        return if (isMissing) legs[stretch.copy(choice = LegChoice.ROADS)] else leg
    }

    /** What to search before [stretch] is known; null when it is. */
    private fun missingFor(stretch: Stretch): Stretch? = when {
        known(stretch) != null -> null
        legs[stretch] == null -> stretch
        else -> stretch.copy(choice = LegChoice.ROADS)
    }

    private fun placeOf(point: PlanPoint): TrailPoint? = places[point.spot()]

    /** Where it goes from here does not matter for the place. */
    private fun PlanPoint.spot() = copy(onward = LegChoice.ROADS)

    /** From each place to the next, on a loop also back to the first; null while a place is still searched. */
    private fun stretches(plan: RoutePlan, moved: Pair<PlanPoint, TrailPoint>? = null): List<Stretch?> {
        fun at(point: PlanPoint) = if (point.spot() == moved?.first) moved.second else placeOf(point)
        val ends = plan.points.zipWithNext() + if (plan.isLoop) {
            listOf(plan.points.last() to plan.points.first())
        } else {
            emptyList()
        }
        return ends.map { (a, b) ->
            val from = at(a)
            val to = at(b)
            if (from == null || to == null) null else Stretch(from, to, a.onward, plan.style)
        }
    }

    private fun RouteLeg.isRound(stretch: Stretch) = isRound(stretch.straightM)

    /** What a leg is searched for. */
    private data class Stretch(
        val from: TrailPoint,
        val to: TrailPoint,
        val choice: LegChoice,
        val style: RouteStyle,
    ) {
        val straightM: Double get() = distanceM(from, to)
    }

    private class Offer(val isFor: List<Stretch?>, val chosen: RouteStyle, val choices: List<RouteChoice>) {
        /** The chosen style must be among them. */
        fun counts(style: RouteStyle) =
            style == chosen || style == RouteStyle.BALANCED || choices.any { it.style == style }
    }

    /** The style only matters over the roads. */
    private class Legs {
        private val found = Recent<Stretch, RouteLeg>()

        operator fun get(stretch: Stretch): RouteLeg? = found[stretch.key]

        operator fun set(stretch: Stretch, leg: RouteLeg) {
            found[stretch.key] = leg
        }

        fun forgetLost() {
            found.values.removeAll { it.isLost }
        }

        private val Stretch.key get() = if (choice == LegChoice.ROADS) this else copy(style = RouteStyle.BALANCED)
    }

    /** Forgets what was used longest ago; always holds a whole plan. */
    private class Recent<K, V> : LinkedHashMap<K, V>(PlannerConfig.MAX_KEPT, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > PlannerConfig.MAX_KEPT
    }

    private companion object {
        const val LOAD_FACTOR = 0.75f

        /** A straight line because no road was found. */
        val RouteLeg.isLost: Boolean get() = kind.isStraight && kind != LegKind.CHOSEN

        /** Longer than any route. */
        const val NO_ROAD_M = 1e9
    }
}
