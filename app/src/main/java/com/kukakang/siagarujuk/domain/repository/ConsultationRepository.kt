package com.kukakang.siagarujuk.domain.repository

import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.SyncState
import kotlinx.coroutines.flow.Flow

/**
 * Sumber data kasus konsultasi. Composable/ViewModel hanya berbicara ke interface ini,
 * tidak ke Room langsung (alur UI → ViewModel → Domain → Data).
 */
interface ConsultationRepository {

    /** Semua kasus, termasuk yang diarsipkan. */
    fun observeCases(): Flow<List<ConsultationCase>>

    suspend fun getCase(id: String): ConsultationCase?

    suspend fun upsertCase(case: ConsultationCase)

    /**
     * Simpan kasus beserta seluruh isian kategorinya secara ATOMIK: keduanya tersimpan atau
     * tidak sama sekali. Aman diulang dengan id yang sama.
     */
    suspend fun saveCaseWithFields(case: ConsultationCase, fields: Map<String, String?>)

    suspend fun updateStatus(id: String, status: CaseStatus, sync: SyncState)

    /** Dokter membuka kasus: TERKIRIM menjadi DIBACA; status lain tidak diubah. */
    suspend fun markRead(id: String)

    /** Kasus ANTRE, urut kirim: paling gawat dulu, lalu yang paling lama menunggu. */
    suspend fun getUnsentCases(): List<ConsultationCase>

    /**
     * Arsipkan atau pulihkan. Kasus yang diarsipkan tidak tampil di beranda dan kotak masuk.
     * @return false bila kasus tidak ada atau belum DIBALAS.
     */
    suspend fun setArchived(id: String, archived: Boolean): Boolean

    suspend fun deleteCase(id: String)

    /** Hapus semua kasus beserta isian, lampiran, balasan, dan percobaan kontaknya. */
    suspend fun deleteAllCases()

    suspend fun saveAssessmentFields(caseId: String, fields: Map<String, String?>)

    suspend fun getAssessmentFields(caseId: String): Map<String, String?>

    suspend fun addAttachment(attachment: Attachment)

    fun observeAttachments(caseId: String): Flow<List<Attachment>>

    /** Lampiran yang belum terunggah milik kasus yang datanya sudah terkirim, terlama dulu. */
    suspend fun getUnsentAttachments(): List<Attachment>

    suspend fun updateAttachmentState(id: String, state: SyncState)

    suspend fun addDoctorReply(reply: DoctorReply)

    /**
     * Simpan balasan pertama dan tandai kasus DIBALAS secara ATOMIK.
     * @return false bila kasus tidak ada atau sudah punya balasan (tidak ada yang diubah).
     */
    suspend fun saveDoctorReply(reply: DoctorReply): Boolean

    suspend fun getDoctorReplies(caseId: String): List<DoctorReply>

    fun observeDoctorReplies(caseId: String): Flow<List<DoctorReply>>

    suspend fun addContactAttempt(caseId: String, attempt: ContactAttempt)

    suspend fun getContactAttempts(caseId: String): List<ContactAttempt>

    fun observeContactAttempts(caseId: String): Flow<List<ContactAttempt>>
}

/** Urutan kirim bersama untuk semua implementasi (MERAH = ordinal terkecil). */
internal val SEND_ORDER: Comparator<ConsultationCase> =
    compareBy({ it.triageLevel.ordinal }, { it.createdAtEpochMs })
