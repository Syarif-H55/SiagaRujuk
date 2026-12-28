package com.kukakang.siagarujuk.util

import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.model.TriageLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class CaseExtTest {

    private val case = ConsultationCase(
        id = "id-rahasia",
        alias = "Pasien A",
        category = EmergencyCategory.TRAUMA,
        complaint = "Jatuh dari motor",
        triageLevel = TriageLevel.MERAH,
        status = CaseStatus.DIBALAS,
        syncState = SyncState.GAGAL,
        attachmentPath = "/data/foto.jpg",
        createdAtEpochMs = 1_700_000_000_000,
    )

    /** Kesamaan penuh: baris tambahan apa pun (id, waktu, status, berkas) menggagalkan test ini. */
    @Test
    fun hanyaAliasKategoriTriaseDanIsianKlinis() {
        assertEquals(
            """
            Pasien A
            Kategori: Trauma
            Triase: MERAH (SEGERA)
            Keluhan: Jatuh dari motor
            GCS: 8
            Denyut nadi: 130
            """.trimIndent(),
            case.toSummaryText(listOf("GCS" to "8", "Denyut nadi" to "130")),
        )
    }

    @Test
    fun isianKosong_tidakMenambahBaris() {
        assertEquals(
            "Pasien A\nKategori: Trauma\nTriase: MERAH (SEGERA)",
            case.copy(complaint = " ").toSummaryText(),
        )
    }
}
