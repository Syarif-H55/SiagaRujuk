package com.kukakang.siagarujuk

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kukakang.siagarujuk.ui.navigation.AppNavHost
import com.kukakang.siagarujuk.ui.theme.SiagaRujukTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SiagaRujukApplication).container
        setContent {
            SiagaRujukTheme {
                AppNavHost(container = container)
            }
        }
    }
}
