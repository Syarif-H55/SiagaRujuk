package com.kukakang.siagarujuk.domain.repository

import com.kukakang.siagarujuk.domain.model.AttachmentType

/** Berkas lampiran di penyimpanan khusus aplikasi (tanpa izin storage). */
interface AttachmentStorage {

    /** Lokasi rekaman sementara yang belum dipilih "Pakai". */
    fun newTempPath(type: AttachmentType): String

    /**
     * Memindahkan rekaman sementara menjadi lampiran tetap milik [caseId].
     * Foto dikecilkan dulu bila [compress]. @return path tetap.
     */
    suspend fun store(tempPath: String, caseId: String, type: AttachmentType, compress: Boolean): String

    fun discard(path: String)

    /** Hapus semua lampiran dan rekaman sementara. */
    suspend fun deleteAll()
}
