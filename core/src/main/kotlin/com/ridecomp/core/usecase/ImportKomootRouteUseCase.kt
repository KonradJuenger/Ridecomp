package com.ridecomp.core.usecase

import com.ridecomp.core.engine.route.GpxLimits
import com.ridecomp.core.engine.route.GpxPoint
import com.ridecomp.core.engine.route.RouteBuilder
import com.ridecomp.core.repository.RouteRepository
import com.ridecomp.core.source.Clock
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.KomootAccount
import com.ridecomp.core.source.KomootError
import com.ridecomp.core.source.KomootSource
import com.ridecomp.core.source.KomootTrack
import com.ridecomp.core.util.Outcome
import com.ridecomp.core.util.asFailure
import com.ridecomp.core.util.asSuccess
import com.ridecomp.core.util.flatMap
import com.ridecomp.core.util.runCatchingCancellable
import kotlinx.coroutines.withContext

/** Build the same offline route, turns and climbs as a GPX import. Never store the URL or share token. */
public class ImportKomootRouteUseCase(
    private val source: KomootSource,
    private val routes: RouteRepository,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) {
    public suspend operator fun invoke(link: String): Outcome<Long, KomootError> =
        source.sharedTour(link.trim()).flatMap { save(it) }

    public suspend operator fun invoke(account: KomootAccount, id: Long): Outcome<Long, KomootError> =
        account.download(id).flatMap { save(it) }

    private suspend fun save(track: KomootTrack): Outcome<Long, KomootError> = withContext(dispatchers.default) {
        val points = track.points
        when {
            points.size > GpxLimits.MAX_POINTS -> KomootError.TOO_LARGE.asFailure()
            points.size < MIN_POINTS || !points.all { it.isValid() } -> KomootError.INVALID_DATA.asFailure()
            else -> {
                val route = RouteBuilder.build(points, track.name.ifBlank { SOURCE }, SOURCE, clock.nowMs())
                    .withDetections()
                runCatchingCancellable { withContext(dispatchers.io) { routes.save(route) } }
                    .fold({ it.asSuccess() }, { KomootError.SAVE.asFailure() })
            }
        }
    }

    private fun GpxPoint.isValid(): Boolean = latDeg in -GpxLimits.MAX_LATITUDE..GpxLimits.MAX_LATITUDE &&
        lonDeg in -GpxLimits.MAX_LONGITUDE..GpxLimits.MAX_LONGITUDE &&
        (elevationM == null || elevationM in GpxLimits.MIN_ELEVATION_M..GpxLimits.MAX_ELEVATION_M)

    public companion object {
        public const val SOURCE: String = "Komoot"
        private const val MIN_POINTS = 2
    }
}
