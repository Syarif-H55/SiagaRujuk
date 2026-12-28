package com.kukakang.siagarujuk.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Basis data lokal. Lima tabel: consultation, assessment_field, attachment, doctor_reply,
 * contact_attempt. `pragma foreignKeys` diaktifkan Room otomatis untuk CASCADE.
 */
@Database(
    entities = [
        ConsultationEntity::class,
        AssessmentFieldEntity::class,
        AttachmentEntity::class,
        DoctorReplyEntity::class,
        ContactAttemptEntity::class,
    ],
    // v2 (M3): kolom consultation.attachmentPath dihapus (lampiran utama kini turunan dari
    // tabel attachment). Belum ada data nyata, jadi migrasi destruktif dipakai di AppContainer.
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun consultationDao(): ConsultationDao

    companion object {
        const val NAME = "siagarujuk.db"
    }
}
