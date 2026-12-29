package com.ridecomp.core.source

import com.ridecomp.core.engine.map.MapPackError
import com.ridecomp.core.engine.map.TrailPoint
import com.ridecomp.core.engine.map.WorldArea

public data class WorldCity(val name: String, val country: String, val center: TrailPoint)

/** Bytes on disk. HTTP traffic also includes the index, range gaps and compressed terrain PNGs. */
public data class WorldMapSize(val mapBytes: Long, val terrainBytes: Long) {
    public val totalBytes: Long get() = mapBytes + terrainBytes
}

public interface WorldMapSource {
    public suspend fun search(query: String): List<WorldCity>

    /** Read the index, then wait for [confirm] before fetching the same snapshot's tiles. */
    public suspend fun download(
        area: WorldArea,
        room: Long,
        confirm: suspend (WorldMapSize) -> Unit,
        progress: (Long, Long) -> Unit,
    ): MapPackError?
}
