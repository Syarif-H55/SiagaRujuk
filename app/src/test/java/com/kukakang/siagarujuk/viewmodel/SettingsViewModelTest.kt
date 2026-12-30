package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.data.prefs.UserPrefs
import com.kukakang.siagarujuk.data.remote.NetworkMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val prefs = MutableStateFlow(UserPrefs(null, false, 2, true))
    private var logouts = 0

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = SettingsViewModel(
        prefs,
        SettingsActions(
            setDataSaver = { value -> prefs.update { it.copy(dataSaver = value) } },
            setClipLimit = { value -> prefs.update { it.copy(clipLimitMinutes = value) } },
            setNetworkMode = { value -> prefs.update { it.copy(networkMode = value) } },
            logout = { logouts++ },
        ),
    )

    @Test
    fun perubahan_tersimpanDanTampil() {
        val vm = vm()
        vm.onEvent(SettingsEvent.DataSaverChanged(true))
        vm.onEvent(SettingsEvent.ClipLimitChanged(3))
        vm.onEvent(SettingsEvent.NetworkModeChanged(NetworkMode.LEMAH))
        assertEquals(UserPrefs(null, true, 3, true, NetworkMode.LEMAH), vm.uiState.value.prefs)
    }

    @Test
    fun keluar_hanyaSetelahKonfirmasi() {
        val vm = vm()
        vm.onEvent(SettingsEvent.LogoutConfirmed)
        assertEquals(0, logouts)
        vm.onEvent(SettingsEvent.LogoutRequested)
        vm.onEvent(SettingsEvent.LogoutConfirmed)
        assertEquals(1, logouts)
    }

}
