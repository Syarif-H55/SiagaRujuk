package com.kukakang.siagarujuk.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsultationDao {

    // --- consultation ---
    @Upsert
    suspend fun upsertCase(case: ConsultationEntity)

    // @Transaction: kasus + lampirannya dibaca dalam satu transaksi; Flow juga terpicu
    // ulang saat tabel attachment berubah (lampiran utama ikut diperbarui).
    @Transaction
    @Query("SELECT * FROM consultation ORDER BY createdAtEpochMs DESC")
    fun observeCasesWithAttachments(): Flow<List<CaseWithAttachments>>

    @Transaction
    @Query("SELECT * FROM consultation WHERE id = :id")
    suspend fun getCaseWithAttachments(id: String): CaseWithAttachments?

    @Query("UPDATE consultation SET status = :status, syncState = :sync WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, sync: String)

    @Query("UPDATE consultation SET status = 'DIBACA' WHERE id = :id AND status = 'TERKIRIM'")
    suspend fun markRead(id: String)

    /** Hanya kasus yang sudah dibalas; isi klinis tidak disentuh. @return jumlah baris berubah. */
    @Query("UPDATE consultation SET archived = :archived WHERE id = :id AND status = 'DIBALAS'")
    suspend fun setArchived(id: String, archived: Boolean): Int

    @Query("DELETE FROM consultation WHERE id = :id")
    suspend fun deleteCase(id: String)

    /** Tabel anak ikut terhapus lewat CASCADE. */
    @Query("DELETE FROM consultation")
    suspend fun deleteAllCases()

    /** Belum terkirim = masih ANTRE, termasuk MENGIRIM yang tertinggal saat aplikasi mati. */
    @Transaction
    @Query("SELECT * FROM consultation WHERE status = 'ANTRE'")
    suspend fun getQueuedCases(): List<CaseWithAttachments>

    // --- assessment_field ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFields(fields: List<AssessmentFieldEntity>)

    @Query("DELETE FROM assessment_field WHERE caseId = :caseId")
    suspend fun deleteFields(caseId: String)

    /** Ganti seluruh isian kasus; hapus + tulis ulang berhasil atau batal bersama. */
    @Transaction
    suspend fun replaceFields(caseId: String, fields: List<AssessmentFieldEntity>) {
        deleteFields(caseId)
        insertFields(fields)
    }

    /** Kasus dan isiannya dalam SATU transaksi: tidak mungkin ada kasus tanpa isian. */
    @Transaction
    suspend fun saveCaseWithFields(case: ConsultationEntity, fields: List<AssessmentFieldEntity>) {
        upsertCase(case)
        replaceFields(case.id, fields)
    }

    @Query("SELECT * FROM assessment_field WHERE caseId = :caseId")
    suspend fun getFields(caseId: String): List<AssessmentFieldEntity>

    // --- attachment ---
    @Upsert
    suspend fun upsertAttachment(attachment: AttachmentEntity)

    @Query("SELECT * FROM attachment WHERE caseId = :caseId ORDER BY createdAtEpochMs ASC")
    fun observeAttachments(caseId: String): Flow<List<AttachmentEntity>>

    /** Lampiran menyusul: hanya milik kasus yang datanya sudah terkirim. */
    @Query(
        "SELECT a.* FROM attachment a JOIN consultation c ON c.id = a.caseId " +
            "WHERE a.uploadState != 'BERHASIL' AND c.status NOT IN ('DRAFT', 'ANTRE') " +
            "ORDER BY a.createdAtEpochMs ASC",
    )
    suspend fun getUnsentAttachments(): List<AttachmentEntity>

    @Query("UPDATE attachment SET uploadState = :state WHERE id = :id")
    suspend fun updateAttachmentState(id: String, state: String)

    // --- doctor_reply ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReply(reply: DoctorReplyEntity)

    @Query("SELECT * FROM doctor_reply WHERE caseId = :caseId ORDER BY createdAtEpochMs ASC")
    suspend fun getReplies(caseId: String): List<DoctorReplyEntity>

    @Query("SELECT * FROM doctor_reply WHERE caseId = :caseId ORDER BY createdAtEpochMs ASC")
    fun observeReplies(caseId: String): Flow<List<DoctorReplyEntity>>

    @Query("UPDATE consultation SET status = 'DIBALAS' WHERE id = :caseId")
    suspend fun markReplied(caseId: String): Int

    /** Balasan dan status DIBALAS dalam SATU transaksi; hanya untuk balasan pertama. */
    @Transaction
    suspend fun insertFirstReply(reply: DoctorReplyEntity): Boolean {
        if (getReplies(reply.caseId).isNotEmpty() || markReplied(reply.caseId) == 0) return false
        insertReply(reply)
        return true
    }

    // --- contact_attempt ---
    @Insert
    suspend fun insertContactAttempt(attempt: ContactAttemptEntity)

    @Query("SELECT * FROM contact_attempt WHERE caseId = :caseId ORDER BY startedAtEpochMs ASC")
    suspend fun getContactAttempts(caseId: String): List<ContactAttemptEntity>

    @Query("SELECT * FROM contact_attempt WHERE caseId = :caseId ORDER BY startedAtEpochMs ASC")
    fun observeContactAttempts(caseId: String): Flow<List<ContactAttemptEntity>>
}
