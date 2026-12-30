package com.kukakang.siagarujuk.viewmodel

import com.kukakang.siagarujuk.domain.model.ConsultationCase
import com.kukakang.siagarujuk.domain.model.DoctorReply
import com.kukakang.siagarujuk.domain.repository.AccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Nama petugas, dokter, dan faskes untuk ditampilkan di kasus dan balasan. */
data class Directory(
    val userNames: Map<String, String> = emptyMap(),
    val faskesNames: Map<String, String> = emptyMap(),
    /** Faskes tiap pengguna saat ini. */
    val userFaskes: Map<String, String?> = emptyMap(),
) {
    /** Asal kasus: petugas pembuat dan faskesnya saat kasus dibuat. */
    fun originOf(case: ConsultationCase): String {
        val creator = case.createdBy ?: return "Data contoh"
        return describe(creator, case.faskesId)
    }

    fun authorOf(reply: DoctorReply): String {
        val doctor = reply.doctorId ?: return "Balasan simulasi"
        return describe(doctor, userFaskes[doctor])
    }

    private fun describe(userId: String, faskesId: String?): String =
        listOfNotNull(userNames[userId] ?: userId, faskesNames[faskesId]).joinToString(" · ")
}

fun AccountRepository.observeDirectory(): Flow<Directory> = combine(observeUsers(), observeFaskes()) { users, faskes ->
    Directory(
        userNames = users.associate { it.id to it.name },
        faskesNames = faskes.associate { it.id to it.name },
        userFaskes = users.associate { it.id to it.faskesId },
    )
}
