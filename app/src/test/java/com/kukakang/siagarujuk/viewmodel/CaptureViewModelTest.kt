package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.data.prefs.UserPrefs
import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.repository.AttachmentStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CaptureViewModelTest {

    private class FakeStorage : AttachmentStorage {
        var count = 0
        var compress: Boolean? = null
        var fail = false
        val discarded = mutableListOf<String>()
        override fun newTempPath(type: AttachmentType) = "/temp${++count}"
        override suspend fun store(tempPath: String, caseId: String, type: AttachmentType, compress: Boolean): String {
            if (fail) error("penuh")
            this.compress = compress
            return "/tetap/$caseId$tempPath"
        }
        override fun discard(path: String) { discarded += path }
        override suspend fun deleteAll() = Unit
    }

    private val storage = FakeStorage()
    private val repo = InMemoryConsultationRepository()
    private var syncs = 0

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(type: AttachmentType, minutes: Int = 2, dataSaver: Boolean = false) = CaptureViewModel(
        "k1", type, repo, storage, flowOf(UserPrefs(null, dataSaver, minutes, true)), { syncs++ }, now = { 7 },
    )

    private fun saved() = runBlocking { repo.observeAttachments("k1").first() }

    @Test
    fun hitungMundur_mulaiDariBatasDataStore() {
        val vm = vm(AttachmentType.KLIP)
        assertEquals("02:00", formatCountdown(vm.uiState.value.remainingMs))
        vm.onEvent(CaptureEvent.Started)
        vm.onEvent(CaptureEvent.Progress(1_000))
        assertEquals("01:59", formatCountdown(vm.uiState.value.remainingMs))
        vm.onEvent(CaptureEvent.Progress(120_400))
        assertEquals("00:00", formatCountdown(vm.uiState.value.remainingMs))
        assertEquals("03:00", formatCountdown(vm(AttachmentType.KLIP, minutes = 3).uiState.value.remainingMs))
    }

    @Test
    fun ulangi_membuangRekamanLama_laluPakai_menyimpanLampiran() {
        val vm = vm(AttachmentType.KLIP)
        vm.onEvent(CaptureEvent.Started)
        vm.onEvent(CaptureEvent.Finished(5_000))
        vm.onEvent(CaptureEvent.Retake)
        assertEquals(listOf("/temp1"), storage.discarded)
        assertEquals(CapturePhase.SIAP, vm.uiState.value.phase)

        vm.onEvent(CaptureEvent.Started)
        vm.onEvent(CaptureEvent.Finished(8_000))
        vm.onEvent(CaptureEvent.Use)
        assertEquals(CapturePhase.TERSIMPAN, vm.uiState.value.phase)
        val attachment = saved().single()
        assertEquals("/tetap/k1/temp2", attachment.path)
        assertEquals(8_000L, attachment.durationMs)
        assertEquals(1, syncs)
    }

    @Test
    fun hematData_diteruskanSaatMenyimpan() {
        val vm = vm(AttachmentType.FOTO, dataSaver = true)
        vm.onEvent(CaptureEvent.Started)
        vm.onEvent(CaptureEvent.Finished(null))
        vm.onEvent(CaptureEvent.Use)
        assertEquals(true, storage.compress)
    }

    @Test
    fun gagalMenyimpan_bisaDiulang() {
        storage.fail = true
        val vm = vm(AttachmentType.FOTO)
        vm.onEvent(CaptureEvent.Started)
        vm.onEvent(CaptureEvent.Finished(null))
        vm.onEvent(CaptureEvent.Use)
        assertEquals(CapturePhase.SIAP, vm.uiState.value.phase)
        assertNotNull(vm.uiState.value.error)
        assertTrue(saved().isEmpty())
        assertEquals(0, syncs)
    }
}
