package com.kukakang.siagarujuk.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Basis data lokal. Tabel kasus: consultation, assessment_field, attachment, doctor_reply,
 * contact_attempt. Tabel akun: user_account, faskes, activity_log. `pragma foreignKeys` diaktifkan Room otomatis untuk CASCADE.
 */
@Database(
    entities = [
        ConsultationEntity::class,
        AssessmentFieldEntity::class,
        AttachmentEntity::class,
        DoctorReplyEntity::class,
        ContactAttemptEntity::class,
        FaskesEntity::class,
        UserAccountEntity::class,
        ActivityLogEntity::class,
    ],
    // v2 (M3): kolom consultation.attachmentPath dihapus (lampiran utama kini turunan dari
    // tabel attachment). Belum ada data nyata, jadi migrasi destruktif dipakai di AppContainer.
    // v3 (M8): tabel akun, serta pembuat dan faskes asal pada kasus.
    version = 3,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun consultationDao(): ConsultationDao

    abstract fun accountDao(): AccountDao

    companion object {
        const val NAME = "siagarujuk.db"
    }
}
