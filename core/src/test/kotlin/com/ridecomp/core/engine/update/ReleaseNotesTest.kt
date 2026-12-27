package com.ridecomp.core.engine.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What a release changes, read from its GitHub text (T33.2): untrusted input. */
class ReleaseNotesTest {
    @Test
    fun `the sections of the app language are read, new things before fixes`() {
        assertEquals(
            ReleaseNotes(
                news = listOf(
                    ReleaseChange("Backup otomatis ke Google Drive", "Ride baru dikirim lewat Wi-Fi."),
                    ReleaseChange("Restore bisa dibatalkan", ""),
                ),
                fixes = listOf(ReleaseChange("Peta terbuka di Indonesia", "")),
            ),
            ReleaseNotes.parse(NOTES, "in"),
        )
        assertEquals(listOf("Automatic backup"), ReleaseNotes.parse(NOTES, "en").all.map { it.title })
    }

    @Test
    fun `the old Indonesian code and any other language are understood`() {
        assertEquals(ReleaseNotes.parse(NOTES, "in"), ReleaseNotes.parse(NOTES, "id"))
        assertEquals(ReleaseNotes.parse(NOTES, "en"), ReleaseNotes.parse(NOTES, "de"))
    }

    @Test
    fun `Windows line ends from the GitHub editor change nothing`() {
        assertEquals(ReleaseNotes.parse(NOTES, "in"), ReleaseNotes.parse(NOTES.replace("\n", "\r\n"), "in"))
    }

    @Test
    fun `notes without the expected sections give nothing`() {
        listOf("", "null", "Bug fixes", "## Isi / What's in it\n- **A.** b", "## Yang baru\nTanpa daftar").forEach {
            assertTrue(ReleaseNotes.parse(it, "in").all.isEmpty(), it)
        }
    }

    @Test
    fun `a change without a bold title is its own title`() {
        assertEquals(
            listOf(ReleaseChange("Ride tidak lagi 0,00 km", "")),
            ReleaseNotes.parse("## Perbaikan\n- Ride tidak lagi 0,00 km.", "in").fixes,
        )
    }

    @Test
    fun `links, marks and control characters become plain text`() {
        val change = ReleaseNotes.parse(
            "## Yang baru\n- **Lihat [situs](https://x.example).** Pakai `kode` dan **tebal**\u202E.",
            "in",
        ).news.single()

        assertEquals(ReleaseChange("Lihat situs", "Pakai kode dan tebal."), change)
    }

    @Test
    fun `long texts and long lists are cut`() {
        val line = "- **${"a".repeat(500)}.** ${"b".repeat(5_000)}\n"
        val changes = ReleaseNotes.parse("## Yang baru\n" + line.repeat(100), "in").news

        assertEquals(ReleaseNotes.MAX_CHANGES, changes.size)
        assertEquals(ReleaseNotes.MAX_TITLE_CHARS, changes.first().title.length)
        assertEquals(ReleaseNotes.MAX_DETAIL_CHARS, changes.first().detail.length)
        assertTrue(changes.first().title.endsWith("…"))
    }

    @Test
    fun `a picture leaves its description and a joined emoji stays whole`() {
        val rider = "\uD83D\uDEB4\u200D\u2640\uFE0F"
        val change = ReleaseNotes.parse("## Yang baru\n- **Peta $rider.** Lihat ![peta](x.png).", "in").news.single()
        assertEquals(ReleaseChange("Peta $rider", "Lihat peta."), change)
    }

    @Test
    fun `the headline names the first changes and counts the rest`() {
        fun headline(count: Int, maxTitles: Int) =
            ReleaseNotes(List(count) { ReleaseChange("Judul $it", "") }, emptyList()).headline(maxTitles)

        assertEquals(ReleaseHeadline(listOf("Judul 0"), 0), headline(count = 1, maxTitles = 2))
        assertEquals(ReleaseHeadline(listOf("Judul 0", "judul 1"), 0), headline(count = 2, maxTitles = 2))
        assertEquals(ReleaseHeadline(listOf("Judul 0", "judul 1"), 1), headline(count = 3, maxTitles = 2))
        assertEquals(ReleaseHeadline(listOf("Judul 0"), 19), headline(count = 20, maxTitles = 1))
        assertEquals(ReleaseHeadline(emptyList(), 3), headline(count = 3, maxTitles = 0))
    }

    @Test
    fun `an abbreviation keeps its capitals inside the headline`() {
        val notes = ReleaseNotes(listOf(ReleaseChange("Peta baru", "")), listOf(ReleaseChange("GPS lebih cepat", "")))

        assertEquals(listOf("Peta baru", "GPS lebih cepat"), notes.headline(2).titles)
    }

    private companion object {
        val NOTES = """
            # RideComp 0.13.0 (beta)

            ## Cara memperbarui / How to update
            - **Unduh.** Bukan perubahan.

            ## Yang baru
            - **Backup otomatis ke Google Drive.** Ride baru dikirim lewat Wi-Fi.
            - **Restore bisa dibatalkan.**

            ## Perbaikan
            - **Peta terbuka di Indonesia.**

            ## What's new
            - **Automatic backup.** Over Wi-Fi.

            ## Catatan / Notes
            - **Catat kata sandi.** Bukan perubahan.
        """.trimIndent()
    }
}
