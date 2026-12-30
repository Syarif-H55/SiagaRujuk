package com.kukakang.siagarujuk.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukakang.siagarujuk.data.prefs.UserPrefs
import com.kukakang.siagarujuk.data.remote.NetworkMode
import com.kukakang.siagarujuk.ui.screens.SettingsScreen
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import com.kukakang.siagarujuk.viewmodel.SettingsEvent
import com.kukakang.siagarujuk.viewmodel.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pilihanDanDialogKeluar_mengirimEvent() {
        var state by mutableStateOf(SettingsUiState(prefs = UserPrefs(null, false, 2, true)))
        val events = mutableListOf<SettingsEvent>()
        composeRule.setContent {
            SiagaRujukTheme { SettingsScreen(state, { events += it }, onBack = {}) }
        }
        composeRule.onNodeWithText("3 menit").performClick()
        composeRule.onNodeWithText("Offline").performClick()
        composeRule.onNodeWithText("Keluar").performScrollTo().performClick()
        composeRule.runOnIdle { state = state.copy(showLogoutConfirmation = true) }
        composeRule.onNodeWithText("Keluar dari akun?").assertIsDisplayed()
        composeRule.onNodeWithText("Batal").performClick()
        composeRule.onNodeWithText("Ya, keluar").performClick()
        assertEquals(
            listOf(
                SettingsEvent.ClipLimitChanged(3),
                SettingsEvent.NetworkModeChanged(NetworkMode.OFFLINE),
                SettingsEvent.LogoutRequested,
                SettingsEvent.LogoutCancelled,
                SettingsEvent.LogoutConfirmed,
            ),
            events,
        )
    }
}
