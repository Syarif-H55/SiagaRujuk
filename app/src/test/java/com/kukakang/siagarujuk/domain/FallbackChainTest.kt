package com.kukakang.siagarujuk.domain

import com.kukakang.siagarujuk.domain.channel.ChannelType
import com.kukakang.siagarujuk.domain.channel.TextNoteChannel
import com.kukakang.siagarujuk.domain.channel.VideoCallChannel
import com.kukakang.siagarujuk.domain.channel.VideoClipChannel
import com.kukakang.siagarujuk.domain.channel.VoiceNoteChannel
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttemptStatus
import com.kukakang.siagarujuk.domain.model.EmergencyCategory
import com.kukakang.siagarujuk.domain.model.TriageLevel
import com.kukakang.siagarujuk.domain.usecase.ContactChainUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FallbackChainTest {

    private val case = ConsultationCase(
        id = "c1",
        alias = "Pasien A-01",
        category = EmergencyCategory.STROKE,
        complaint = "wajah mencong",
        triageLevel = TriageLevel.MERAH,
        createdAtEpochMs = 0L,
    )

    private fun fullChain(
        videoCallOk: Boolean = true,
        videoClipOk: Boolean = true,
        voiceNoteOk: Boolean = true,
    ) = ContactChainUseCase(
        channels = listOf(
            VideoCallChannel(succeeds = videoCallOk),
            VideoClipChannel(succeeds = videoClipOk),
            VoiceNoteChannel(succeeds = voiceNoteOk),
            TextNoteChannel(),
        ),
        now = { 0L },
    )

    // Video gagal → klip gagal → voice note gagal → teks sukses.
    @Test
    fun semuaMediaGagal_jatuhKeTeks() = runTest {
        val result = fullChain(videoCallOk = false, videoClipOk = false, voiceNoteOk = false)
            .run(case)

        assertTrue(result.succeeded)
        assertEquals(ChannelType.TEXT, result.succeededVia)
        assertEquals(4, result.attempts.size)
        assertEquals(
            listOf(ChannelType.VIDEO_CALL, ChannelType.VIDEO_CLIP, ChannelType.VOICE_NOTE, ChannelType.TEXT),
            result.attempts.map { it.channel },
        )
        assertEquals(
            listOf(
                ContactAttemptStatus.GAGAL,
                ContactAttemptStatus.GAGAL,
                ContactAttemptStatus.GAGAL,
                ContactAttemptStatus.BERHASIL,
            ),
            result.attempts.map { it.status },
        )
    }

    // Berhenti di sukses pertama (video call berhasil → tidak mencoba sisanya).
    @Test
    fun berhentiDiSuksesPertama() = runTest {
        val result = fullChain(videoCallOk = true).run(case)

        assertEquals(ChannelType.VIDEO_CALL, result.succeededVia)
        assertEquals(1, result.attempts.size)
        assertEquals(ContactAttemptStatus.BERHASIL, result.attempts.single().status)
    }

    // Tahap yang dilewati dicatat DILEWATI lalu lanjut ke tahap berikutnya.
    @Test
    fun tahapDilewati_dicatatDanLanjut() = runTest {
        val result = fullChain(videoClipOk = true)
            .run(case, skip = setOf(ChannelType.VIDEO_CALL))

        assertEquals(ChannelType.VIDEO_CALL, result.attempts.first().channel)
        assertEquals(ContactAttemptStatus.DILEWATI, result.attempts.first().status)
        assertEquals(ChannelType.VIDEO_CLIP, result.succeededVia)
    }
}
