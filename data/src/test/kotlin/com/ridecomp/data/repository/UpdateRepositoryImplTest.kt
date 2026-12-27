package com.ridecomp.data.repository

import com.ridecomp.core.engine.update.AppRelease
import com.ridecomp.data.mapper.SettingsKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** The newest release is remembered with its text (T33.2). */
class UpdateRepositoryImplTest {
    private val dao = MemorySettingsDao()
    private val repository = UpdateRepositoryImpl(dao)

    @Test
    fun `the text of the release comes back`() = runTest {
        val release = AppRelease("0.14.0", PAGE, "## Yang baru\n- **Widget baru.**")

        repository.saveCheck(1, release)

        assertEquals(release, repository.get().latest)
    }

    @Test
    fun `a release stored before the text was kept has no text`() = runTest {
        repository.saveCheck(1, AppRelease("0.13.1", PAGE, "text"))
        dao.delete(SettingsKeys.UPDATE_LATEST_NOTES)

        assertEquals(AppRelease("0.13.1", PAGE, ""), repository.get().latest)
    }

    private companion object {
        const val PAGE = "https://github.com/wahyurama-creator/Ridecomp/releases/tag/v0.14.0"
    }
}
