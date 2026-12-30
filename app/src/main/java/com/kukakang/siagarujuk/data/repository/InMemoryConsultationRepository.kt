package com.kukakang.siagarujuk.data.repository

import com.kukakang.siagarujuk.data.local.primaryAttachmentPath
import com.kukakang.siagarujuk.domain.model.Attachment
import com.kukakang.siagarujuk.domain.model.CaseStatus
import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.ContactAttempt
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.model.SyncState
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository
import com.kukakang.siagarujuk.domain.repository.SEND_ORDER
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Implementasi [ConsultationRepository] di memori untuk Compose Preview, data seed, dan test
 * tanpa Room. Aman untuk banyak observer lewat [MutableStateFlow].
 */
class InMemoryConsultationRepository(
    seed: List<ConsultationCase> = emptyList(),
) : ConsultationRepository {

    // Disimpan TANPA attachmentPath (sama seperti Room); nilainya diturunkan saat dibaca.
    private val cases = MutableStateFlow(seed.associate { it.id to it.copy(attachmentPath = null) })
    private val fields = MutableStateFlow<Map<String, Map<String, String?>>>(emptyMap())
    private val attachments = MutableStateFlow<Map<String, List<Attachment>>>(emptyMap())
    private val replies = MutableStateFlow<Map<String, List<DoctorReply>>>(emptyMap())
    private val attempts = MutableStateFlow<Map<String, List<ContactAttempt>>>(emptyMap())

    private fun ConsultationCase.withDerivedAttachment(all: Map<String, List<Attachment>>) =
        copy(attachmentPath = primaryAttachmentPath(all[id].orEmpty()))

    override fun observeCases(): Flow<List<ConsultationCase>> =
        combine(cases, attachments) { caseMap, attachmentMap ->
            caseMap.values
                .map { it.withDerivedAttachment(attachmentMap) }
                .sortedByDescending { it.createdAtEpochMs }
        }

    override suspend fun getCase(id: String): ConsultationCase? =
        cases.value[id]?.withDerivedAttachment(attachments.value)

    override suspend fun upsertCase(case: ConsultationCase) =
        cases.update { it + (case.id to case.copy(attachmentPath = null)) }

    override suspend fun saveCaseWithFields(case: ConsultationCase, fields: Map<String, String?>) {
        saveAssessmentFields(case.id, fields)
        upsertCase(case)
    }

    override suspend fun updateStatus(id: String, status: CaseStatus, sync: SyncState) {
        cases.update { map ->
            val current = map[id] ?: return@update map
            map + (id to current.copy(status = status, syncState = sync))
        }
    }

    override suspend fun markRead(id: String) {
        cases.update { map ->
            val current = map[id]?.takeIf { it.status == CaseStatus.TERKIRIM } ?: return@update map
            map + (id to current.copy(status = CaseStatus.DIBACA))
        }
    }

    override suspend fun getUnsentCases(): List<ConsultationCase> =
        cases.value.values
            .filter { it.status == CaseStatus.ANTRE }
            .map { it.withDerivedAttachment(attachments.value) }
            .sortedWith(SEND_ORDER)

    override suspend fun setArchived(id: String, archived: Boolean): Boolean {
        if (cases.value[id]?.status != CaseStatus.DIBALAS) return false
        cases.update { map -> map[id]?.let { map + (id to it.copy(archived = archived)) } ?: map }
        return true
    }

    override suspend fun deleteCase(id: String) {
        cases.update { it - id }
        // Tiru CASCADE: buang data anak milik kasus.
        fields.update { it - id }
        attachments.update { it - id }
        replies.update { it - id }
        attempts.update { it - id }
    }

    override suspend fun deleteAllCases() {
        cases.value.keys.forEach { deleteCase(it) }
    }

    override suspend fun saveAssessmentFields(caseId: String, fields: Map<String, String?>) =
        this.fields.update { it + (caseId to fields) }

    override suspend fun getAssessmentFields(caseId: String): Map<String, String?> =
        fields.value[caseId].orEmpty()

    override suspend fun addAttachment(attachment: Attachment) =
        attachments.update { map ->
            map + (attachment.caseId to (map[attachment.caseId].orEmpty().filter { it.id != attachment.id } + attachment))
        }

    override fun observeAttachments(caseId: String): Flow<List<Attachment>> =
        attachments.map { it[caseId].orEmpty() }

    override suspend fun getUnsentAttachments(): List<Attachment> =
        attachments.value.values.flatten()
            .filter { it.uploadState != SyncState.BERHASIL }
            .filter { a -> cases.value[a.caseId]?.status !in setOf(null, CaseStatus.DRAFT, CaseStatus.ANTRE) }
            .sortedBy { it.createdAtEpochMs }

    override suspend fun updateAttachmentState(id: String, state: SyncState) =
        attachments.update { map ->
            map.mapValues { (_, list) -> list.map { if (it.id == id) it.copy(uploadState = state) else it } }
        }

    override suspend fun addDoctorReply(reply: DoctorReply) =
        replies.update { map ->
            map + (reply.caseId to (map[reply.caseId].orEmpty() + reply))
        }

    override suspend fun saveDoctorReply(reply: DoctorReply): Boolean {
        val case = cases.value[reply.caseId] ?: return false
        if (getDoctorReplies(reply.caseId).isNotEmpty()) return false
        addDoctorReply(reply)
        updateStatus(case.id, CaseStatus.DIBALAS, case.syncState)
        return true
    }

    override fun observeDoctorReplies(caseId: String): Flow<List<DoctorReply>> =
        replies.map { it[caseId].orEmpty() }

    override fun observeContactAttempts(caseId: String): Flow<List<ContactAttempt>> =
        attempts.map { it[caseId].orEmpty() }

    override suspend fun getDoctorReplies(caseId: String): List<DoctorReply> =
        replies.value[caseId].orEmpty()

    override suspend fun addContactAttempt(caseId: String, attempt: ContactAttempt) =
        attempts.update { map ->
            map + (caseId to (map[caseId].orEmpty() + attempt))
        }

    override suspend fun getContactAttempts(caseId: String): List<ContactAttempt> =
        attempts.value[caseId].orEmpty()

    /** Snapshot semua kasus (untuk test/preview). */
    fun snapshot(): Flow<Map<String, ConsultationCase>> =
        observeCases().map { list -> list.associateBy { it.id } }
}
