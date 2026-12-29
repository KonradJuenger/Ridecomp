package com.ridecomp.platform.route

import android.content.Context
import com.ridecomp.core.engine.route.GpxLimits
import com.ridecomp.core.engine.route.GpxPoint
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.KomootAccount
import com.ridecomp.core.source.KomootError
import com.ridecomp.core.source.KomootPage
import com.ridecomp.core.source.KomootSource
import com.ridecomp.core.source.KomootTour
import com.ridecomp.core.source.KomootTrack
import com.ridecomp.core.util.Outcome
import com.ridecomp.core.util.asFailure
import com.ridecomp.core.util.asSuccess
import com.ridecomp.core.util.runCatchingCancellable
import com.ridecomp.platform.system.TrafficTags
import com.ridecomp.platform.system.withTrafficTag
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import java.net.URLEncoder
import java.util.Base64
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/** Unofficial Komoot endpoints used by KomootGPX. The singleton never holds an account or credentials. */
class HttpKomootSource internal constructor(
    private val dispatchers: DispatcherProvider,
    private val sessions: KomootSessionStore,
    private val get: suspend (String, String?) -> JSONObject,
) : KomootSource {
    constructor(context: Context, dispatchers: DispatcherProvider) :
        this(dispatchers, AndroidKomootSessionStore(context), ::getJson)

    override suspend fun restore(): KomootAccount? = withContext(dispatchers.io) {
        sessions.read()?.let { Account(it.userId, basic(it.userId.toString(), it.token)) }
    }

    override suspend fun signOut(): Outcome<Unit, KomootError> = request { store(null) }

    private fun store(session: KomootSession?) {
        if (runCatchingCancellable { sessions.write(session) }.isFailure) throw RequestFailure(KomootError.SESSION)
    }

    override suspend fun signIn(email: String, password: String): Outcome<KomootAccount, KomootError> {
        val address = email.trim()
        if ('@' !in address || ':' in address || password.isEmpty()) return KomootError.SIGN_IN.asFailure()
        return request {
            val reply = get("/v006/account/email/${encode(address)}/", basic(address, password))
            val userId = reply.positiveId("username")
            val token = reply.get("password") as? String
            if (token.isNullOrBlank()) throw JSONException("Missing session")
            store(KomootSession(userId, token))
            Account(userId, basic(userId.toString(), token))
        }
    }

    private inner class Account(userId: Long, private val authorization: String) : KomootAccount {
        private val path = "/v007/users/$userId/tours/"

        override suspend fun tours(cursor: String?): Outcome<KomootPage, KomootError> = request {
            // Only reuse the query. A response can never choose where the Authorization header goes.
            val reply = get(path + (cursor?.let { "?$it" } ?: ""), authorization)
            val items = reply.getJSONObject("_embedded").getJSONArray("tours")
            val tours = List(items.length()) { index ->
                val tour = items.getJSONObject(index)
                val id = tour.positiveId("id")
                KomootTour(
                    id,
                    tour.title(id),
                    tour.optDouble("distance").takeIf { it.isFinite() && it >= 0 },
                    tour.optString("type") == "tour_planned",
                )
            }
            val links = reply.optJSONObject("_links")
            KomootPage(tours, links.cursor("prev") ?: links.cursor("previous"), links.cursor("next"))
        }

        override suspend fun download(id: Long): Outcome<KomootTrack, KomootError> = track(id, authorization, null)
    }

    override suspend fun sharedTour(link: String): Outcome<KomootTrack, KomootError> {
        val uri = parseUri(link)?.takeIf { it.scheme == "https" && it.rawAuthority?.lowercase() in HOSTS }
        val id = TOUR_PATH.matchEntire(uri?.rawPath.orEmpty())?.groupValues?.get(1)?.toLongOrNull()
        if (uri == null || id == null || id <= 0) return KomootError.INVALID_LINK.asFailure()
        val token = uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("share_token=") }?.substringAfter('=')
        return track(id, null, token)
    }

    private suspend fun track(id: Long, auth: String?, token: String?): Outcome<KomootTrack, KomootError> = request {
        val query = "?_embedded=coordinates&format=coordinate_array" + (token?.let { "&share_token=$it" } ?: "")
        val reply = get("/v007/tours/$id$query", auth)
        if (reply.positiveId("id") != id) throw JSONException("Wrong tour")
        val items = reply.getJSONObject("_embedded").getJSONObject("coordinates").getJSONArray("items")
        if (items.length() > GpxLimits.MAX_POINTS) throw RequestFailure(KomootError.TOO_LARGE)
        val points = List(items.length()) { index ->
            val item = items.getJSONObject(index)
            val altitude = if (item.isNull("alt")) null else item.getDouble("alt")
            GpxPoint(item.getDouble("lat"), item.getDouble("lng"), altitude)
        }
        KomootTrack(reply.title(id), points)
    }

    private suspend fun <T> request(block: suspend () -> T): Outcome<T, KomootError> = withContext(dispatchers.io) {
        try {
            block().asSuccess()
        } catch (failure: RequestFailure) {
            failure.error.asFailure()
        } catch (_: IOException) {
            KomootError.NETWORK.asFailure()
        } catch (_: JSONException) {
            KomootError.INVALID_DATA.asFailure()
        }
    }
}

private val HOSTS = setOf("www.komoot.com", "komoot.com", "www.komoot.de", "komoot.de")
private val TOUR_PATH = Regex("/(?:[a-z]{2}(?:-[a-z]{2})?/)?tour/([0-9]+)/?")

private fun parseUri(value: String): URI? = try {
    URI(value)
} catch (_: URISyntaxException) {
    null
}

private fun JSONObject?.cursor(key: String): String? =
    this?.optJSONObject(key)?.optString("href")?.let(::parseUri)?.rawQuery?.takeIf { it.isNotBlank() }

private fun JSONObject.positiveId(key: String): Long =
    get(key).toString().toLongOrNull()?.takeIf { it > 0 } ?: throw JSONException("Invalid ID")

private fun JSONObject.title(id: Long): String =
    (opt("name") as? String)?.trim()?.take(GpxLimits.MAX_NAME_LENGTH)?.ifEmpty { null } ?: "Komoot $id"

private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

private fun basic(user: String, secret: String): String =
    "Basic " + Base64.getEncoder().encodeToString("$user:$secret".toByteArray())

private class RequestFailure(val error: KomootError) : IOException()

private const val CONNECT_TIMEOUT_MS = 10_000
private const val READ_TIMEOUT_MS = 20_000
private const val MAX_REPLY_BYTES = 8 * 1024 * 1024

private suspend fun getJson(path: String, authorization: String?): JSONObject = withTrafficTag(TrafficTags.KOMOOT) {
    val connection = URL("https://api.komoot.de$path").openConnection() as HttpsURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        connection.connectTimeout = CONNECT_TIMEOUT_MS
        connection.readTimeout = READ_TIMEOUT_MS
        authorization?.let { connection.setRequestProperty("Authorization", it) }
        when (connection.responseCode) {
            HttpURLConnection.HTTP_OK -> connection.readJson()
            HttpURLConnection.HTTP_UNAUTHORIZED ->
                throw RequestFailure(if (authorization == null) KomootError.UNAVAILABLE else KomootError.SIGN_IN)
            HttpURLConnection.HTTP_FORBIDDEN, HttpURLConnection.HTTP_NOT_FOUND ->
                throw RequestFailure(if (path.startsWith("/v006/")) KomootError.SIGN_IN else KomootError.UNAVAILABLE)
            else -> throw RequestFailure(KomootError.NETWORK)
        }
    } finally {
        connection.disconnect()
    }
}

private suspend fun HttpsURLConnection.readJson(): JSONObject = inputStream.use { input ->
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        currentCoroutineContext().ensureActive()
        val count = input.read(buffer)
        if (count < 0) break
        if (out.size() + count > MAX_REPLY_BYTES) throw RequestFailure(KomootError.TOO_LARGE)
        out.write(buffer, 0, count)
    }
    JSONObject(out.toString(Charsets.UTF_8.name()))
}
