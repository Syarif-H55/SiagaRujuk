package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.channel.ChannelResult
import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.channel.TextNoteChannel
import com.kukakang.siagarujuk.domain.channel.VideoCallChannel
import com.kukakang.siagarujuk.domain.channel.VideoClipChannel
import com.kukakang.siagarujuk.domain.channel.VoiceNoteChannel
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.usecase.ContactChainUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContactChainViewModelTest {

    private val case = ConsultationCase(
        id = "k1",
        alias = "Pasien A-01",
        category = EmergencyCategory.STROKE,
        complaint = "",
        triageLevel = TriageLevel.MERAH,
        status = CaseStatus.ANTRE,
        createdAtEpochMs = 0,
    )
    private val repo = InMemoryConsultationRepository(listOf(case))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm(
        video: VideoCallChannel = VideoCallChannel(succeeds = false),
        clip: VideoClipChannel = VideoClipChannel(succeeds = false),
        voice: VoiceNoteChannel = VoiceNoteChannel(succeeds = false),
        caseId: String = "k1",
    ) = ContactChainViewModel(
        caseId,
        repo,
        ContactChainUseCase(listOf(video, clip, voice, TextNoteChannel()), now = { 0 }),
        MutableStateFlow(NetworkCondition(NetworkStatus.ONLINE)),
    )

    private fun record(type: AttachmentType) = runBlocking {
        repo.addAttachment(Attachment("a-$type", "k1", type, "/x", 1))
    }

    private fun savedStatuses() = runBlocking { repo.getContactAttempts("k1") }.map { it.channel to it.status }

    @Test
    fun semuaMediaGagal_berakhirDiTeks_danSemuaTercatat() {
        val vm = vm()
        vm.onEvent(ContactChainEvent.RunStage)
        assertEquals(ChannelType.VIDEO_CLIP, vm.uiState.value.current)
        record(AttachmentType.KLIP)
        assertEquals(ChannelType.VOICE_NOTE, vm.uiState.value.current)
        record(AttachmentType.VOICE_NOTE)
        assertEquals(ChannelType.TEXT, vm.uiState.value.current)
        vm.onEvent(ContactChainEvent.RunStage)

        assertEquals(ChannelType.TEXT, vm.uiState.value.succeededVia)
        assertNull(vm.uiState.value.current)
        assertEquals(
            listOf(
                ChannelType.VIDEO_CALL to ContactAttemptStatus.GAGAL,
                ChannelType.VIDEO_CLIP to ContactAttemptStatus.GAGAL,
                ChannelType.VOICE_NOTE to ContactAttemptStatus.GAGAL,
                ChannelType.TEXT to ContactAttemptStatus.BERHASIL,
            ),
            savedStatuses(),
        )
    }

    @Test
    fun videoCallBerhasil_rantaiBerhenti() {
        val vm = vm(video = VideoCallChannel(succeeds = true))
        vm.onEvent(ContactChainEvent.RunStage)
        assertEquals(ChannelType.VIDEO_CALL, vm.uiState.value.succeededVia)
        assertNull(vm.uiState.value.current)
    }

    @Test
    fun tahapKlipTanpaRekaman_tidakDijalankan() {
        val vm = vm(clip = VideoClipChannel(succeeds = true))
        vm.onEvent(ContactChainEvent.SkipStage)
        vm.onEvent(ContactChainEvent.RunStage)
        assertEquals(ChannelType.VIDEO_CLIP, vm.uiState.value.current)
        record(AttachmentType.KLIP)
        assertEquals(ChannelType.VIDEO_CLIP, vm.uiState.value.succeededVia)
    }

    @Test
    fun lewatiKeTeks_tahapGagalTidakDitimpa() {
        val vm = vm()
        vm.onEvent(ContactChainEvent.RunStage)
        vm.onEvent(ContactChainEvent.SkipTo(ChannelType.TEXT))
        assertEquals(ChannelType.TEXT, vm.uiState.value.current)
        assertEquals(
            listOf(
                ChannelType.VIDEO_CALL to ContactAttemptStatus.GAGAL,
                ChannelType.VIDEO_CLIP to ContactAttemptStatus.DILEWATI,
                ChannelType.VOICE_NOTE to ContactAttemptStatus.DILEWATI,
            ),
            savedStatuses(),
        )
    }

    @Test
    fun lewatiSaatMenghubungi_membatalkanTahapItu() {
        val vm = vm(video = VideoCallChannel { CompletableDeferred<ChannelResult>().await() })
        vm.onEvent(ContactChainEvent.RunStage)
        assertEquals(ChannelType.VIDEO_CALL, vm.uiState.value.running)
        vm.onEvent(ContactChainEvent.SkipStage)
        assertNull(vm.uiState.value.running)
        assertEquals(listOf(ChannelType.VIDEO_CALL to ContactAttemptStatus.DILEWATI), savedStatuses())
        assertEquals(ChannelType.VIDEO_CLIP, vm.uiState.value.current)
    }

    @Test
    fun dibukaUlang_melanjutkanDariTahapTerakhir() {
        vm().onEvent(ContactChainEvent.RunStage)
        assertEquals(ChannelType.VIDEO_CLIP, vm().uiState.value.current)
    }

    @Test
    fun kasusTidakAda_tidakAdaTahap() {
        val state = vm(caseId = "hilang").uiState.value
        assertNull(state.case)
        assertNull(state.current)
    }
}
