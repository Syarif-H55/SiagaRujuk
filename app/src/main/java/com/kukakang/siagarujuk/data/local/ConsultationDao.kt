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

    @Query("DELETE FROM consultation WHERE id = :id")
    suspend fun deleteCase(id: String)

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

    // --- doctor_reply ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReply(reply: DoctorReplyEntity)

    @Query("SELECT * FROM doctor_reply WHERE caseId = :caseId ORDER BY createdAtEpochMs ASC")
    suspend fun getReplies(caseId: String): List<DoctorReplyEntity>

    // --- contact_attempt ---
    @Insert
    suspend fun insertContactAttempt(attempt: ContactAttemptEntity)

    @Query("SELECT * FROM contact_attempt WHERE caseId = :caseId ORDER BY startedAtEpochMs ASC")
    suspend fun getContactAttempts(caseId: String): List<ContactAttemptEntity>
}
