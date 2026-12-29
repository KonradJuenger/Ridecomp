package com.ridecomp.core.source

import com.ridecomp.core.engine.map.MapPackError
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.map.WorldArea

public data class WorldCity(val name: String, val country: String, val center: TrailPoint)

public interface WorldMapSource {
    public suspend fun search(query: String): List<WorldCity>

    /** Null on success. A zero total indicates the initial directory lookup. */
    public suspend fun download(area: WorldArea, room: Long, progress: (Long, Long) -> Unit): MapPackError?
}
