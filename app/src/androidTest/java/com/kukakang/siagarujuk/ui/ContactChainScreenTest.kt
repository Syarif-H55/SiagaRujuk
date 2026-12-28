package com.kukakang.siagarujuk.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.channel.TextNoteChannel
import com.kukakang.siagarujuk.domain.channel.VideoCallChannel
import com.kukakang.siagarujuk.domain.channel.VideoClipChannel
import com.kukakang.siagarujuk.domain.channel.VoiceNoteChannel
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.usecase.ContactChainUseCase
import com.kukakang.siagarujuk.ui.screens.CaptureExits
import com.kukakang.siagarujuk.ui.screens.CaptureUnavailablePanel
import com.kukakang.siagarujuk.ui.screens.ContactChainScreen
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.ContactChainViewModel
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContactChainScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val case = ConsultationCase(
        id = "k1",
        alias = "Pasien A-01",
        category = EmergencyCategory.STROKE,
        complaint = "Bicara pelo",
        triageLevel = TriageLevel.MERAH,
        status = CaseStatus.ANTRE,
        createdAtEpochMs = 0,
    )
    private val calls = mutableListOf<String>()

    private fun assertStage(tag: String, status: String) {
        composeRule.onNode(hasText(status) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun videoGagal_mediaDilewati_teksMasukAntrean() {
        val chain = ContactChainUseCase(
            listOf(VideoCallChannel(succeeds = false), VideoClipChannel(), VoiceNoteChannel(), TextNoteChannel()),
        )
        val vm = ContactChainViewModel(
            "k1", InMemoryConsultationRepository(listOf(case)), chain, flowOf(NetworkCondition(NetworkStatus.OFFLINE)),
        )
        composeRule.setContent {
            SiagaRujukTheme {
                val state by vm.uiState.collectAsState()
                ContactChainScreen(state, vm::onEvent, onCapture = { calls += it.name }, onDone = { calls += "selesai" })
            }
        }
        assertStage("stage_DATA", "Menunggu dikirim")
        composeRule.onNodeWithText("Mulai video call").performClick()
        assertStage("stage_VIDEO_CALL", "Gagal")
        composeRule.onNodeWithText("Rekam klip video").performClick()
        composeRule.onNodeWithText("Lewati tahap ini").performClick()
        assertStage("stage_VIDEO_CLIP", "Dilewati")
        composeRule.onNodeWithText("Lewati tahap ini").performClick()
        composeRule.onNodeWithText("Lewati tahap ini").assertDoesNotExist()
        composeRule.onNodeWithText("Kirim catatan teks").performClick()
        assertStage("stage_TEXT", "Masuk antrean, dikirim otomatis saat ada sinyal")
        composeRule.onNodeWithText("Selesai").performClick()
        assertEquals(listOf("KLIP", "selesai"), calls)
    }

    @Test
    fun klipIzinDitolak_menawarkanAlternatif() {
        composeRule.setContent {
            SiagaRujukTheme {
                CaptureUnavailablePanel(
                    type = AttachmentType.KLIP,
                    reason = "Izin kamera belum diberikan",
                    retryLabel = "Coba lagi",
                    onRetry = { calls += "ulang" },
                    exits = CaptureExits({ calls += "kembali" }, { calls += "suara" }, { calls += "teks" }),
                )
            }
        }
        composeRule.onNodeWithText("Pakai voice note").performClick()
        composeRule.onNodeWithText("Lewati ke catatan teks").performClick()
        composeRule.onNodeWithText("Coba lagi").performClick()
        assertEquals(listOf("suara", "teks", "ulang"), calls)
    }
}
