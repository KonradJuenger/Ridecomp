package com.ridecomp.platform.route

import com.ridecomp.core.source.KomootError
import com.ridecomp.core.testing.TestDispatcherProvider
import com.ridecomp.core.util.errorOrNull
import com.ridecomp.core.util.getOrNull
import java.io.IOException
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.json.JSONObject

class HttpKomootSourceTest {
    private var saved: KomootSession? = null
    private val sessions = object : KomootSessionStore {
        override fun read() = saved

        override fun write(session: KomootSession?) {
            saved = session
        }
    }

    private val track = """{"id":3000000001,"name":"Loop","_embedded":{"coordinates":{"items":[
        {"lat":50.2,"lng":14.1,"alt":50},{"lat":50.3,"lng":14.1}
    ]}}}"""

    private fun TestScope.api(get: suspend (String, String?) -> JSONObject) =
        HttpKomootSource(TestDispatcherProvider(StandardTestDispatcher(testScheduler)), sessions, get)

    @Test
    fun `account uses token and only follows pagination queries on the account path`() = runTest {
        val requests = mutableListOf<String>()
        val source = api { path, header ->
            requests += path
            val auth = Base64.getDecoder().decode(assertNotNull(header).removePrefix("Basic ")).decodeToString()
            if (path.startsWith("/v006/")) {
                assertEquals("a+b@test.example:demo", auth)
                JSONObject("""{"username":"123","password":"session"}""")
            } else {
                assertEquals("123:session", auth)
                if (path.startsWith("/v007/tours/")) {
                    JSONObject(track)
                } else {
                    JSONObject(
                        """{"_links":{"next":{"href":"https://other.invalid/new?page=2"}},
                        "_embedded":{"tours":[{"id":3000000001,"name":"Loop","distance":42,"type":"tour_planned"}]}}""",
                    )
                }
            }
        }
        assertNotNull(source.signIn("a+b@test.example", "demo").getOrNull())
        assertEquals("session", saved?.token)
        val account = assertNotNull(source.restore())
        val page = assertNotNull(account.tours().getOrNull())
        assertTrue(page.tours.single().isPlanned)
        assertEquals(42.0, page.tours.single().distanceM)
        account.tours(page.next)
        assertEquals("Loop", account.download(page.tours.single().id).getOrNull()?.name)
        assertEquals("/v006/account/email/a%2Bb%40test.example/", requests.first())
        assertEquals("/v007/users/123/tours/?page=2", requests[2])
        source.signOut()
        assertNull(source.restore())
    }

    @Test
    fun `shared link only forwards share token and has no auth header`() = runTest {
        val source = api { path, auth ->
            assertNull(auth)
            assertEquals("/v007/tours/3000000001?_embedded=coordinates&format=coordinate_array&share_token=a%2Bb", path)
            JSONObject(track)
        }
        val link = "https://www.komoot.de/de-de/tour/3000000001?foo=1&share_token=a%2Bb#map"
        val points = assertNotNull(source.sharedTour(link).getOrNull()).points
        assertEquals(50.0, points.first().elevationM)
        assertNull(points.last().elevationM)
        assertEquals(14.1, points.last().lonDeg)
    }

    @Test
    fun `malformed or unrelated links never make requests`() = runTest {
        val source = api { _, _ -> error("unexpected request") }
        val links = listOf(
            "http://komoot.com/tour/1",
            "https://komoot.com@other.invalid/tour/1",
            "https://komoot.com.evil.example/tour/1",
            "https://komoot.com/tour/0",
            "https://www.komoot.com/collection/1",
            "not a URL",
        )
        links.forEach { assertEquals(KomootError.INVALID_LINK, source.sharedTour(it).errorOrNull()) }
    }

    @Test
    fun `malformed responses and IO errors are recoverable`() = runTest {
        val link = "https://komoot.com/tour/3000000001"
        val broken = api { _, _ -> JSONObject(track.replace("lng", "unknown")) }
        assertEquals(KomootError.INVALID_DATA, broken.sharedTour(link).errorOrNull())
        val offline = api { _, _ -> throw IOException() }
        assertEquals(KomootError.NETWORK, offline.sharedTour(link).errorOrNull())
    }
}
