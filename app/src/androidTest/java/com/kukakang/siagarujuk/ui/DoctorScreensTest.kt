package com.kukakang.siagarujuk.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.components.AttachmentPanel
import com.kukakang.siagarujuk.ui.screens.DoctorCaseScreen
import com.kukakang.siagarujuk.ui.screens.DoctorInboxScreen
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.DoctorCaseEvent
import com.kukakang.siagarujuk.viewmodel.DoctorCaseUiState
import com.kukakang.siagarujuk.viewmodel.DoctorInboxUiState
import com.kukakang.siagarujuk.viewmodel.InboxItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DoctorScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val case = ConsultationCase(
        id = "1",
        alias = "Pasien A",
        category = EmergencyCategory.TRAUMA,
        complaint = "Jatuh",
        triageLevel = TriageLevel.MERAH,
        status = CaseStatus.TERKIRIM,
        createdAtEpochMs = 0,
    )

    @Test
    fun kotakMasuk_menampilkanBadgeDanMembukaKasus() {
        val opened = mutableListOf<String>()
        val state = DoctorInboxUiState(
            isLoading = false,
            waiting = listOf(InboxItem(case, 130)),
            replied = listOf(InboxItem(case.copy(id = "2", alias = "Pasien B", status = CaseStatus.DIBALAS), 5)),
        )
        composeRule.setContent { SiagaRujukTheme { DoctorInboxScreen(state, { opened += it }, {}, {}) } }
        composeRule.onNodeWithText("baru", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Menunggu 2 jam 10 menit", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Pasien A", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Pasien B", useUnmergedTree = true).performClick()
        assertEquals(listOf("1", "2"), opened)
    }

    @Test
    fun detailKasus_formulirLaluBalasan() {
        var state by mutableStateOf(DoctorCaseUiState(isLoading = false, case = case))
        val events = mutableListOf<DoctorCaseEvent>()
        // Meniru ViewModel: isian langsung diterapkan ke state.
        fun onEvent(event: DoctorCaseEvent) {
            events += event
            when (event) {
                is DoctorCaseEvent.DecisionChanged -> state = state.copy(decision = event.decision)
                is DoctorCaseEvent.AdviceChanged -> state = state.copy(advice = event.advice)
                DoctorCaseEvent.Send -> Unit
            }
        }
        composeRule.setContent { SiagaRujukTheme { DoctorCaseScreen(state, ::onEvent, {}) } }
        composeRule.onNodeWithText("Kirim balasan").assertIsNotEnabled()
        composeRule.onNodeWithText("Rujuk").performScrollTo().performClick()
        composeRule.onNodeWithTag("advice").performScrollTo().performTextInput("Infus")
        composeRule.onNodeWithText("Kirim balasan").assertIsEnabled().performClick()
        assertEquals(
            listOf(
                DoctorCaseEvent.DecisionChanged(DoctorDecision.RUJUK),
                DoctorCaseEvent.AdviceChanged("Infus"),
                DoctorCaseEvent.Send,
            ),
            events,
        )
        composeRule.runOnIdle { state = state.copy(reply = DoctorReply("r", "1", DoctorDecision.RUJUK, "Infus", 1)) }
        composeRule.onNodeWithTag("doctor_reply").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Kirim balasan").assertDoesNotExist()
    }

    @Test
    fun panelLampiran_dilipatDanBerkasRusakTidakCrash() {
        val voice = Attachment("v", "1", AttachmentType.VOICE_NOTE, "/tidak/ada.m4a", 1, durationMs = 5_000)
        composeRule.setContent { SiagaRujukTheme { AttachmentPanel(listOf(voice)) } }
        composeRule.onNodeWithTag("attachment_list").assertDoesNotExist()
        composeRule.onNodeWithTag("attachment_toggle").performClick()
        composeRule.onNodeWithText("▶ Putar").performClick()
        composeRule.onNodeWithText("Berkas tidak bisa dibuka").assertIsDisplayed()
        composeRule.onNodeWithTag("attachment_toggle").performClick()
        composeRule.onNodeWithTag("attachment_list").assertDoesNotExist()
    }
}
