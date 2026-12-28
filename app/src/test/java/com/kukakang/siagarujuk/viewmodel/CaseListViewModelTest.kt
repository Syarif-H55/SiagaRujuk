package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CaseListViewModelTest {

    private val network = MutableStateFlow(NetworkCondition(NetworkStatus.ONLINE))
    private val asked = MutableStateFlow(false)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = CaseListViewModel(InMemoryConsultationRepository(), network, asked) { asked.value = true }

    @Test
    fun statusJaringan_mengikutiPemantau() {
        val vm = vm()
        assertEquals(NetworkStatus.ONLINE, vm.uiState.value.network?.status)
        network.value = NetworkCondition(NetworkStatus.OFFLINE)
        assertEquals(NetworkStatus.OFFLINE, vm.uiState.value.network?.status)
    }

    @Test
    fun izinNotifikasi_hanyaDimintaSekali() {
        val vm = vm()
        assertTrue(vm.uiState.value.shouldAskNotification)
        vm.onEvent(CaseListEvent.NotificationAsked)
        assertFalse(vm.uiState.value.shouldAskNotification)
        assertFalse(vm().uiState.value.shouldAskNotification)
    }
}
