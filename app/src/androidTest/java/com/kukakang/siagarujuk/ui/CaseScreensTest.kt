package com.kukakang.siagarujuk.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorDecision
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.ui.screens.CaseDetailScreen
import com.kukakang.siagarujuk.ui.screens.HomeScreen
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.CaseDetailUiState
import com.kukakang.siagarujuk.viewmodel.CaseListEvent
import com.kukakang.siagarujuk.viewmodel.CaseListUiState
import com.kukakang.siagarujuk.viewmodel.Directory
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Beranda dan detail kasus petugas. */
@RunWith(AndroidJUnit4::class)
class CaseScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val waiting = ConsultationCase(
        id = "1", alias = "Pasien A", category = EmergencyCategory.STROKE, complaint = "Bicara pelo",
        triageLevel = TriageLevel.MERAH, status = CaseStatus.ANTRE, syncState = SyncState.GAGAL, createdAtEpochMs = 0,
    )
    private val replied = waiting.copy(
        id = "2", alias = "Pasien B", status = CaseStatus.DIBALAS, syncState = SyncState.BERHASIL,
    )

    @Test
    fun beranda_ringkasanDanSaringan() {
        var state by mutableStateOf(CaseListUiState(cases = listOf(waiting, replied), isLoading = false))
        composeRule.setContent {
            SiagaRujukTheme {
                HomeScreen(state, { if (it is CaseListEvent.FilterChanged) state = state.copy(filter = it.filter) }, {}, {}, {})
            }
        }
        composeRule.onNodeWithText("1 kasus menunggu balasan").assertIsDisplayed()
        composeRule.onNodeWithText("Antre · Gagal, akan dicoba lagi", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Dibalas (1)").performClick()
        composeRule.onNodeWithText("Pasien A", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Pasien B", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun detail_linimasaDanBalasan_padaHurufBesar() {
        val directory = Directory(mapOf("D" to "Dokter Demo"), mapOf("F" to "RS Contoh"), mapOf("D" to "F"))
        var state by mutableStateOf(CaseDetailUiState(isLoading = false, case = waiting, directory = directory))
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                SiagaRujukTheme { CaseDetailScreen(state, {}, {}) }
            }
        }
        composeRule.onNodeWithContentDescription("Antre · Gagal, akan dicoba lagi, selesai").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Dibalas, belum").performScrollTo().assertIsDisplayed()
        composeRule.runOnIdle {
            state = state.copy(
                case = replied,
                replies = listOf(DoctorReply("r", "2", DoctorDecision.RUJUK, "Segera", 0, "D")),
            )
        }
        composeRule.onNodeWithContentDescription("Dibalas, selesai").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Dokter Demo · RS Contoh", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Salin ringkasan").performScrollTo().assertIsDisplayed()
    }
}
