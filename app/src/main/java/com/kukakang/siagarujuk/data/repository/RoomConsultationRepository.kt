package com.kukakang.siagarujuk.data.repository

import com.kukakang.siagarujuk.data.local.AssessmentFieldEntity
import com.kukakang.siagarujuk.data.local.ConsultationDao
import com.kukakang.siagarujuk.data.local.toDomain
import com.kukakang.siagarujuk.data.local.toEntity
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import com.kukakang.siagarujuk.domain.repository.SEND_ORDER
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementasi [ConsultationRepository] berbasis Room. `internal`: detail penyimpanan tidak
 * bocor ke modul/UI; konsumen memakai interface-nya.
 */
internal class RoomConsultationRepository(
    private val dao: ConsultationDao,
) : ConsultationRepository {

    override fun observeCases(): Flow<List<ConsultationCase>> =
        dao.observeCasesWithAttachments().map { list -> list.map { it.toDomain() } }

    override suspend fun getCase(id: String): ConsultationCase? =
        dao.getCaseWithAttachments(id)?.toDomain()

    override suspend fun upsertCase(case: ConsultationCase) = dao.upsertCase(case.toEntity())

    override suspend fun updateStatus(id: String, status: CaseStatus, sync: SyncState) =
        dao.updateStatus(id, status.name, sync.name)

    override suspend fun markRead(id: String) = dao.markRead(id)

    override suspend fun getUnsentCases(): List<ConsultationCase> =
        dao.getQueuedCases().map { it.toDomain() }.sortedWith(SEND_ORDER)

    override suspend fun setArchived(id: String, archived: Boolean): Boolean = dao.setArchived(id, archived) == 1

    override suspend fun deleteCase(id: String) = dao.deleteCase(id)

    override suspend fun deleteAllCases() = dao.deleteAllCases()

    override suspend fun saveCaseWithFields(case: ConsultationCase, fields: Map<String, String?>) =
        dao.saveCaseWithFields(case.toEntity(), fields.toEntities(case.id))

    override suspend fun saveAssessmentFields(caseId: String, fields: Map<String, String?>) =
        dao.replaceFields(caseId, fields.toEntities(caseId))

    private fun Map<String, String?>.toEntities(caseId: String) =
        map { (key, value) -> AssessmentFieldEntity(caseId = caseId, key = key, value = value) }

    override suspend fun getAssessmentFields(caseId: String): Map<String, String?> =
        dao.getFields(caseId).associate { it.key to it.value }

    override suspend fun addAttachment(attachment: Attachment) =
        dao.upsertAttachment(attachment.toEntity())

    override fun observeAttachments(caseId: String): Flow<List<Attachment>> =
        dao.observeAttachments(caseId).map { list -> list.map { it.toDomain() } }

    override suspend fun getUnsentAttachments(): List<Attachment> =
        dao.getUnsentAttachments().map { it.toDomain() }

    override suspend fun updateAttachmentState(id: String, state: SyncState) =
        dao.updateAttachmentState(id, state.name)

    override suspend fun addDoctorReply(reply: DoctorReply) = dao.insertReply(reply.toEntity())

    override suspend fun saveDoctorReply(reply: DoctorReply): Boolean =
        dao.insertFirstReply(reply.toEntity())

    override fun observeDoctorReplies(caseId: String): Flow<List<DoctorReply>> =
        dao.observeReplies(caseId).map { list -> list.map { it.toDomain() } }

    override fun observeContactAttempts(caseId: String): Flow<List<ContactAttempt>> =
        dao.observeContactAttempts(caseId).map { list -> list.map { it.toDomain() } }

    override suspend fun getDoctorReplies(caseId: String): List<DoctorReply> =
        dao.getReplies(caseId).map { it.toDomain() }

    override suspend fun addContactAttempt(caseId: String, attempt: ContactAttempt) =
        dao.insertContactAttempt(attempt.toEntity(caseId))

    override suspend fun getContactAttempts(caseId: String): List<ContactAttempt> =
        dao.getContactAttempts(caseId).map { it.toDomain() }
}
