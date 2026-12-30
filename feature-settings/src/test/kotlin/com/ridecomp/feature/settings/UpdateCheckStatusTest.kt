package com.ridecomp.feature.settings

import com.ridecomp.core.engine.update.AppRelease
import com.ridecomp.core.engine.update.UpdateCheckResult
import com.ridecomp.core.usecase.UpdateSettings
import com.ridecomp.feature.settings.ui.UpdateCheckStatus
import com.ridecomp.feature.settings.ui.checkStatus
import com.ridecomp.feature.settings.viewmodel.AppUpdateUiState
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the check card of Setelan → Pembaruan aplikasi says (T33.3). */
class UpdateCheckStatusTest {
    private val latest = UpdateSettings("0.13.1", isAutoCheckEnabled = true, lastCheckMs = 1, available = null)

    @Test
    fun `the last check decides`() {
        assertEquals(UpdateCheckStatus.UP_TO_DATE, status(latest))
        assertEquals(UpdateCheckStatus.NEVER, status(latest.copy(lastCheckMs = null)))
        assertEquals(UpdateCheckStatus.CHECKED, status(latest.copy(available = AppRelease("0.14.0", ""))))
    }

    @Test
    fun `a running or failed check wins over what was known`() {
        assertEquals(UpdateCheckStatus.CHECKING, status(latest, isChecking = true))
        assertEquals(UpdateCheckStatus.FAILED, status(latest, result = UpdateCheckResult.FAILED))
        assertEquals(UpdateCheckStatus.UP_TO_DATE, status(latest, result = UpdateCheckResult.UP_TO_DATE))
    }

    private fun status(settings: UpdateSettings, isChecking: Boolean = false, result: UpdateCheckResult? = null) =
        checkStatus(AppUpdateUiState(settings, isChecking, result), settings)
}
