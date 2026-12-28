package com.kukakang.siagarujuk.data.local

import android.content.Context
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.domain.repository.AttachmentStorage
import com.kukakang.siagarujuk.util.PhotoCompressor
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Sementara di `cache/capture`, tetap di `files/attachments/{caseId}` (tidak ikut cadangan). */
class AppAttachmentStorage(private val context: Context) : AttachmentStorage {

    private val attachmentDir get() = File(context.filesDir, "attachments")
    private val tempDir get() = File(context.cacheDir, "capture")

    init {
        // Sisa rekaman bila aplikasi dimatikan sebelum "Pakai" atau "Ulangi".
        tempDir.deleteRecursively()
    }

    override fun newTempPath(type: AttachmentType): String {
        tempDir.mkdirs()
        return File(tempDir, "${UUID.randomUUID()}.${type.extension()}").path
    }

    override suspend fun store(
        tempPath: String,
        caseId: String,
        type: AttachmentType,
        compress: Boolean,
    ): String = withContext(Dispatchers.IO) {
        val temp = File(tempPath)
        val target = File(File(attachmentDir, caseId).apply { mkdirs() }, temp.name)
        // Foto yang gagal dikecilkan tetap dipakai apa adanya; lampiran tidak boleh hilang.
        val compressed = compress && type == AttachmentType.FOTO &&
            runCatching { PhotoCompressor.compress(temp, target) }.getOrDefault(false)
        if (compressed) {
            temp.delete()
        } else {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        target.path
    }

    override fun discard(path: String) {
        File(path).delete()
    }

    override suspend fun deleteAll() {
        withContext(Dispatchers.IO) {
            attachmentDir.deleteRecursively()
            tempDir.deleteRecursively()
        }
    }

    private fun AttachmentType.extension() = when (this) {
        AttachmentType.FOTO -> "jpg"
        AttachmentType.KLIP -> "mp4"
        AttachmentType.VOICE_NOTE -> "m4a"
    }
}
