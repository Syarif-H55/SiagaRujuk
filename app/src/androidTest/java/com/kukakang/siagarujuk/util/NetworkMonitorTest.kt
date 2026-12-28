package com.kukakang.siagarujuk.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NetworkMonitorTest {

    /** Rantai kontak hanya membaca nilai pertama, jadi nilai itu tidak boleh menyesatkan. */
    @Test
    fun nilaiPertama_samaDenganKeadaanSebenarnya() = runBlocking {
        val monitor = NetworkMonitor(ApplicationProvider.getApplicationContext<Context>())
        val seen = mutableListOf<Any>()
        val job = launch { monitor.status.collect { seen += it } }
        delay(1_500)
        job.cancel()
        val firsts = List(5) { monitor.status.first() }
        assertEquals("urutan=$seen", List(5) { seen.last() }, firsts)
    }
}
