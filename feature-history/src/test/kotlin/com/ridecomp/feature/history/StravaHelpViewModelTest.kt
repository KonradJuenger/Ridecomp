package com.ridecomp.feature.history

import com.ridecomp.core.model.StravaSetup
import com.ridecomp.core.model.StravaTokens
import com.ridecomp.core.testing.FakeStravaAccountStore
import com.ridecomp.core.testing.FakeStravaApi
import com.ridecomp.core.usecase.ObserveStravaStatusUseCase
import com.ridecomp.feature.history.viewmodel.StravaHelpViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class StravaHelpViewModelTest {
    private val store = FakeStravaAccountStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun canConnect(setup: StravaSetup = FakeStravaApi.SETUP) =
        StravaHelpViewModel(ObserveStravaStatusUseCase(store, setup)).uiState.value.canConnect

    @Test
    fun `linking is offered only while no account is linked`() = runTest {
        assertEquals(true, canConnect())
        store.update { it.copy(tokens = StravaTokens("access", "refresh", 0)) }
        assertEquals(false, canConnect())
    }

    @Test
    fun `a build without Strava offers no linking`() = runTest {
        assertEquals(false, canConnect(StravaSetup("", "")))
    }
}
