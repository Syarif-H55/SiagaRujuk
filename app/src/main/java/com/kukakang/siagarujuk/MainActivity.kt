package com.kukakang.siagarujuk

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kukakang.siagarujuk.notification.NotificationHelper
import com.kukakang.siagarujuk.ui.navigation.AppNavHost
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme

class MainActivity : ComponentActivity() {

    /** Kasus dari notifikasi yang belum dibuka. */
    private var caseToOpen by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Saat layar diputar atau dibuka dari Recents, intent lama tidak boleh dijalankan lagi.
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory) readCaseToOpen(intent)
        val container = (application as SiagaRujukApplication).container
        setContent {
            SiagaRujukTheme {
                AppNavHost(
                    container = container,
                    caseToOpen = caseToOpen,
                    onCaseOpened = { caseToOpen = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readCaseToOpen(intent)
    }

    private fun readCaseToOpen(intent: Intent) {
        intent.getStringExtra(NotificationHelper.EXTRA_CASE_ID)?.let { caseToOpen = it }
    }
}
