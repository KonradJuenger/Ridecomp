package com.ridecomp.platform.map

import com.ridecomp.core.engine.wayback.FileBytes
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.JSONArray

/** Restrict every request to the same dated snapshot, including its leaf directories. */
internal class PlanetSource(
    private val request: (String, Int, String?) -> ByteArray = ::fetch,
    private val checkActive: () -> Unit,
) : FileBytes {
    private val url by lazy {
        val builds = JSONArray(request(BUILDS, MAX_INDEX, null).decodeToString())
        val key = builds.getJSONObject(builds.length() - 1).getString("key")
        require(KEY.matches(key))
        "https://build.protomaps.com/$key"
    }
    private val header by lazy { range(0, HEADER_LENGTH) }

    override fun read(offset: Long, length: Int): ByteArray =
        if (offset == 0L && length == HEADER_LENGTH) header else range(offset, length)

    private fun range(offset: Long, length: Int): ByteArray {
        checkActive()
        val range = "$offset-${offset + length - 1}"
        return request(url, length, range).also {
            if (it.size != length) throw IOException("Incomplete range")
        }
    }

    private companion object {
        const val BUILDS = "https://build-metadata.protomaps.dev/builds.json"
        const val MAX_INDEX = 1024 * 1024
        const val HEADER_LENGTH = 127
        val KEY = Regex("[0-9]{8}\\.pmtiles")
    }
}

private const val TIMEOUT_MS = 30_000

/** Refuse redirects, wrong byte ranges, and servers that send the entire planet. */
internal fun fetch(url: String, limit: Int, range: String? = null): ByteArray {
    val connection = URL(url).openConnection() as HttpsURLConnection
    return try {
        connection.instanceFollowRedirects = false
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("Accept-Encoding", "identity")
        if (range != null) connection.setRequestProperty("Range", "bytes=$range")
        val code = connection.responseCode
        val valid = if (range == null) {
            code == HttpURLConnection.HTTP_OK
        } else {
            code == HttpURLConnection.HTTP_PARTIAL &&
                connection.getHeaderField("Content-Range")?.startsWith("bytes $range/") == true
        }
        if (!valid) throw IOException("Unexpected map response $code")
        val data = connection.inputStream.use { it.readNBytesCompat(limit + 1) }
        if (data.size > limit) throw IOException("Map response too large")
        data
    } finally {
        connection.disconnect()
    }
}
