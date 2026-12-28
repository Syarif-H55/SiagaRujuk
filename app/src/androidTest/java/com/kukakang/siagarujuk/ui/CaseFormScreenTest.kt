package com.kukakang.siagarujuk.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukakang.siagarujuk.data.repository.InMemoryConsultationRepository
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.screens.CaseFormScreen
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.CaseFormFields
import com.kukakang.siagarujuk.viewmodel.CaseFormViewModel
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Uji UI formulir kasus: kartu triase hidup, lencana "Data belum lengkap", validasi rentang,
 * dan simpan ke repository dengan status ANTRE. ViewModel sungguhan + repository in-memory.
 */
@RunWith(AndroidJUnit4::class)
class CaseFormScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val now = LocalDateTime.of(2026, 12, 27, 10, 0)
    private val clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val repo = InMemoryConsultationRepository()
    private var savedId: String? = null

    private fun launch(category: EmergencyCategory): CaseFormViewModel {
        val vm = CaseFormViewModel(category, repo, clock, newId = { "kasus-uji" })
        composeRule.setContent {
            SiagaRujukTheme {
                val state by vm.uiState.collectAsState()
                CaseFormScreen(
                    state = state,
                    onEvent = vm::onEvent,
                    onSaved = { savedId = it },
                    onBack = {},
                )
            }
        }
        return vm
    }

    private fun typeInto(key: String, text: String) {
        composeRule.onNodeWithTag("field_$key").performScrollTo().performTextInput(text)
    }

    private fun triageLabel() = composeRule.onNodeWithTag("triage_label")

    @Test
    fun formulirKosong_stabilDenganLencanaDataBelumLengkap() {
        launch(EmergencyCategory.NYERI_DADA)
        composeRule.onNodeWithText("Kasus Nyeri Dada").assertIsDisplayed()
        triageLabel().assertTextEquals("STABIL")
        composeRule.onNodeWithText("Data belum lengkap").assertIsDisplayed()
        composeRule.onNodeWithText("Simpan & Kirim").assertIsDisplayed()
    }

    @Test
    fun nyeriDada_sbp85_kartuTriaseMenjadiSegera() {
        launch(EmergencyCategory.NYERI_DADA)
        typeInto("sbp", "85")
        triageLabel().assertTextEquals("SEGERA")
    }

    @Test
    fun stroke_checkboxCpss_kartuTriaseMenjadiCepat() {
        launch(EmergencyCategory.STROKE)
        composeRule.onNodeWithTag("field_facialDroop").performScrollTo().performClick()
        triageLabel().assertTextEquals("CEPAT")
    }

    @Test
    fun stroke_isiJamTerakhirNormal_lencanaHilangDanSegera() {
        launch(EmergencyCategory.STROKE)
        composeRule.onNodeWithTag("incomplete_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("field_facialDroop").performScrollTo().performClick()
        typeInto(CaseFormFields.KEY_LKW_TIME, "08:00")
        composeRule.onNodeWithTag("incomplete_badge").assertDoesNotExist()
        triageLabel().assertTextEquals("SEGERA")
    }

    @Test
    fun trauma_sbpDiLuarRentang_pesanTampilDanTidakTersimpan() {
        launch(EmergencyCategory.TRAUMA)
        typeInto("sbp", "400")
        composeRule.onNodeWithTag("vital_errors").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("submit_button").performClick()
        composeRule.waitForIdle()
        assertNull(savedId)
        assertNull(runBlocking { repo.getCase("kasus-uji") })
    }

    @Test
    fun simpanDanKirim_kasusTersimpanDenganStatusAntre() {
        launch(EmergencyCategory.TRAUMA)
        typeInto("alias", "Pasien C-01")
        typeInto("gcs", "12")
        composeRule.onNodeWithTag("submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) { savedId != null }
        assertEquals("kasus-uji", savedId)
        val saved = runBlocking { repo.getCase("kasus-uji") }
        assertEquals("Pasien C-01", saved?.alias)
        assertEquals(CaseStatus.ANTRE, saved?.status)
        assertEquals(SyncState.MENUNGGU, saved?.syncState)
        assertEquals(TriageLevel.MERAH, saved?.triageLevel)
        assertEquals("12", runBlocking { repo.getAssessmentFields("kasus-uji") }["gcs"])
    }
}
