package com.ridecomp.platform.map

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PlanetSourceTest {
    @Test
    fun `one snapshot per area, with inclusive ranges and a cached header`() {
        val requests = mutableListOf<String>()
        val source = PlanetSource({ url, size, range ->
            requests += "$url $range"
            if (range == null) {
                """[{"key":"20260101.pmtiles"},{"key":"20260102.pmtiles"}]""".toByteArray()
            } else {
                ByteArray(size)
            }
        }) {}
        source.read(0, 127)
        source.read(0, 127)
        source.read(130_000_000_000L, 500)
        assertEquals(
            listOf(
                "https://build-metadata.protomaps.dev/builds.json null",
                "https://build.protomaps.com/20260102.pmtiles 0-126",
                "https://build.protomaps.com/20260102.pmtiles 130000000000-130000000499",
            ),
            requests,
        )
    }

    @Test
    fun `rejects unexpected build keys and incomplete responses`() {
        val invalid = PlanetSource({ _, _, _ -> """[{"key":"../other"}]""".toByteArray() }) {}
        assertFailsWith<IllegalArgumentException> { invalid.read(0, 127) }
        val truncated = PlanetSource({ _, _, _ -> """[{"key":"20260101.pmtiles"}]""".toByteArray() }) {}
        assertFailsWith<IOException> { truncated.read(0, 127) }
    }
}
