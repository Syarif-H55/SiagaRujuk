package com.kukakang.siagarujuk

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.kukakang.siagarujuk.domain.model.UserRole
import com.kukakang.siagarujuk.notification.NotificationHelper
import com.kukakang.siagarujuk.ui.navigation.AppNavHost
import com.kukakang.siagarujuk.ui.navigation.NotificationTarget
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Notifikasi yang diketuk tetapi belum dibuka. */
    private var target by mutableStateOf<NotificationTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Saat layar diputar atau dibuka dari Recents, intent lama tidak boleh dijalankan lagi.
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory) readTarget(intent)
        val container = (application as SiagaRujukApplication).container
        setContent {
            SiagaRujukTheme {
                AppNavHost(
                    container = container,
                    target = target,
                    onTargetOpened = { opened ->
                        target = null
                        // Kedua peran ada di satu perangkat: peran mengikuti notifikasi yang diketuk.
                        lifecycleScope.launch { container.changeRole(opened.role, announceWaiting = false) }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readTarget(intent)
    }

    private fun readTarget(intent: Intent) {
        val roleName = intent.getStringExtra(NotificationHelper.EXTRA_ROLE)
        val role = UserRole.entries.firstOrNull { it.name == roleName } ?: return
        target = NotificationTarget(role, intent.getStringExtra(NotificationHelper.EXTRA_CASE_ID))
    }
}
