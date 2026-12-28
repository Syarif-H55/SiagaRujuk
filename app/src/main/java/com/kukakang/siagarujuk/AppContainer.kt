package com.kukakang.siagarujuk

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.kukakang.siagarujuk.data.local.AppDatabase
import com.kukakang.siagarujuk.data.prefs.UserPrefsDataStore
import com.kukakang.siagarujuk.data.repository.RoomConsultationRepository
import com.kukakang.siagarujuk.domain.repository.ConsultationRepository

/** DI manual: satu instance dependensi untuk seluruh aplikasi. */
class AppContainer(context: Context) {

    private val database: AppDatabase = Room
        .databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
        // Belum ada data nyata (prototipe simulasi): perubahan skema boleh menghapus tabel.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    val consultationRepository: ConsultationRepository =
        RoomConsultationRepository(database.consultationDao())

    val userPrefs: UserPrefsDataStore = UserPrefsDataStore(context)
}

class SiagaRujukApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
