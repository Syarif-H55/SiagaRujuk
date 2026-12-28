package com.kukakang.siagarujuk.data

import com.kukakang.siagarujuk.data.remote.LARGE_ATTACHMENT_BYTES
import com.kukakang.siagarujuk.data.remote.FakeNetworkConfig
import com.kukakang.siagarujuk.data.remote.FakeRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.ModeAwareRemoteConsultationService
import com.kukakang.siagarujuk.data.remote.NetworkMode
import com.kukakang.siagarujuk.data.remote.RemoteResult
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.model.NetworkCondition
import com.kukakang.siagarujuk.domain.model.NetworkStatus
import com.kukakang.siagarujuk.domain.model.worstNetwork
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkModeTest {

    private val sample = SampleData.cases(0).first()

    @Test
    fun modeBerlakuLangsung_jedaDanHasilSesuaiDokumen() = runTest {
        var mode = NetworkMode.NORMAL
        val remote = ModeAwareRemoteConsultationService({ mode })
        suspend fun send(): Pair<Boolean, Long> {
            val start = currentTime
            val ok = remote.sendCase(sample.case, sample.fields) == RemoteResult.Success
            return ok to currentTime - start
        }

        val normal = List(200) { send() }
        assertTrue(normal.all { it.first && it.second in 500..1_000 })

        mode = NetworkMode.LEMAH
        val weak = List(1_000) { send() }
        assertTrue(weak.all { it.second in 3_000..6_000 })
        assertTrue(weak.count { !it.first } in 300..500)

        mode = NetworkMode.OFFLINE
        assertTrue(List(20) { send() }.none { it.first })
    }

    @Test
    fun lampiranBesar_memakaiPeluangGagalSendiri() = runTest {
        var size = LARGE_ATTACHMENT_BYTES
        val remote = FakeRemoteConsultationService(
            FakeNetworkConfig(failureProbability = 0.0, largeAttachmentFailureProbability = 1.0),
            Random(1),
            sizeOf = { size },
        )
        val clip = Attachment("a", "1", AttachmentType.KLIP, "/x", 0)
        assertEquals(RemoteResult.Success, remote.uploadAttachment(clip))
        size++
        assertTrue(remote.uploadAttachment(clip) is RemoteResult.Failure)
    }

    @Test
    fun statusLayar_yangTerburuk_danDitandaiSimulasi() {
        assertEquals(
            NetworkCondition(NetworkStatus.OFFLINE, simulated = true),
            worstNetwork(NetworkStatus.ONLINE, NetworkStatus.OFFLINE),
        )
        assertEquals(NetworkCondition(NetworkStatus.OFFLINE), worstNetwork(NetworkStatus.OFFLINE, NetworkStatus.LEMAH))
        assertEquals(NetworkCondition(NetworkStatus.ONLINE), worstNetwork(NetworkStatus.ONLINE, NetworkStatus.ONLINE))
    }
}
