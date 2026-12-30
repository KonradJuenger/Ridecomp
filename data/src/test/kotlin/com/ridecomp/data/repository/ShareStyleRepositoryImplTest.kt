package com.ridecomp.data.repository

import com.ridecomp.core.engine.share.ElementPlacement
import com.ridecomp.core.engine.share.SavedShareStyle
import com.ridecomp.core.engine.share.ShareColors
import com.ridecomp.core.engine.share.ShareDesign
import com.ridecomp.core.engine.share.ShareElement
import com.ridecomp.core.engine.share.ShareFont
import com.ridecomp.core.engine.share.ShareFormat
import com.ridecomp.core.engine.share.ShareStat
import com.ridecomp.core.engine.share.ShareStyle
import com.ridecomp.data.db.entity.SettingEntity
import com.ridecomp.data.mapper.SettingsKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** "Gayaku" in the settings table (T34.3): a round trip, and damaged input never crashes or half-applies. */
class ShareStyleRepositoryImplTest {
    private val dao = MemorySettingsDao()
    private val repository = ShareStyleRepositoryImpl(dao)

    private val full = SavedShareStyle(
        "Tim hijau",
        ShareDesign.TRACK_LINE,
        ShareStyle(
            colors = ShareColors.FOREST,
            font = ShareFont.SERIF,
            cardCornerPercent = 25,
            contentCornerPercent = 80,
            blurPercent = 10,
            darkPercent = 90,
            format = ShareFormat.SQUARE,
            stats = listOf(ShareStat.TIME),
            placements = mapOf(ShareElement.TITLE to ElementPlacement(10f, -20f, 1.5f, 45f, isHidden = true)),
        ),
    )
    private val plain = SavedShareStyle("Polos", ShareDesign.LABELS, ShareStyle())

    private suspend fun store(json: String) = dao.upsert(SettingEntity(SettingsKeys.SHARE_STYLES, json))

    @Test
    fun `styles survive a round trip, replace by name and can be deleted`() = runTest {
        repository.save(full)
        repository.save(plain)
        assertEquals(listOf(full, plain), repository.observe().first())

        val changed = SavedShareStyle("Polos", ShareDesign.HILL, ShareStyle(cardCornerPercent = 5))
        repository.save(changed)
        repository.delete("Tim hijau")

        assertEquals(listOf(changed), repository.observe().first())
    }

    @Test
    fun `the oldest makes room after twenty`() = runTest {
        repeat(22) { repository.save(SavedShareStyle("Gaya $it", ShareDesign.HILL, ShareStyle())) }

        val names = repository.observe().first().map { it.name }

        assertEquals(SavedShareStyle.MAX_SAVED, names.size)
        assertEquals("Gaya 2", names.first())
    }

    @Test
    fun `damaged input gives no styles and unknown designs are skipped`() = runTest {
        listOf("", "x", "[]", "{\"v\":2,\"s\":[]}", "{\"v\":1}", "{\"v\":1,\"s\":[1]}").forEach {
            store(it)
            assertEquals(emptyList(), repository.observe().first(), it)
        }
        repository.delete("none")
        store("{}")
        repository.save(full)
        repository.save(plain)
        store(requireNotNull(dao.get(SettingsKeys.SHARE_STYLES)).replace("\"track_line\"", "\"from_the_future\""))

        assertEquals(listOf(plain), repository.observe().first())
    }

    @Test
    fun `values out of range are brought back in`() = runTest {
        repository.save(full)
        val json = requireNotNull(dao.get(SettingsKeys.SHARE_STYLES))
            .replace("\"corner\":25", "\"corner\":900")
            .replace("\"bg\":${ShareColors.FOREST.background}", "\"bg\":1")
            .replace("1.5", "99")
        store(json)

        val style = repository.observe().first().single().style

        assertEquals(100, style.cardCornerPercent)
        assertEquals(0xFF shl 24 or 1, style.colors?.background)
        assertEquals(ElementPlacement.MAX_SCALE, style.placements[ShareElement.TITLE]?.scale)
    }

    @Test
    fun `one damaged style does not take the others with it`() = runTest {
        repository.save(full)
        repository.save(plain)
        val json = requireNotNull(dao.get(SettingsKeys.SHARE_STYLES))
        val broken =
            listOf(
                json.replace("\"line\"", "\"lime\""),
                json.replaceFirst("\"x\"", "\"z\""),
                json.replace("\"s\":[", "\"s\":[1,"),
            )

        broken.forEach {
            store(it)
            assertEquals(plain, repository.observe().first().last(), it)
        }
    }
}
