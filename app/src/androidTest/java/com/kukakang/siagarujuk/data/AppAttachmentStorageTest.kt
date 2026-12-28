package com.kukakang.siagarujuk.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kukakang.siagarujuk.data.local.AppAttachmentStorage
import com.kukakang.siagarujuk.domain.model.AttachmentType
import com.kukakang.siagarujuk.util.PhotoCompressor
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppAttachmentStorageTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val storage = AppAttachmentStorage(context)
    private val caseId = "uji-lampiran"

    @After
    fun tearDown() {
        File(context.filesDir, "attachments/$caseId").deleteRecursively()
    }

    /** Foto 2400×1200 berisi derau, dengan penanda EXIF putar 90°. */
    private fun rotatedPhoto(): File {
        val random = Random(1)
        val small = Bitmap.createBitmap(IntArray(600 * 300) { random.nextInt() }, 600, 300, Bitmap.Config.ARGB_8888)
        val file = File(storage.newTempPath(AttachmentType.FOTO))
        file.outputStream().use {
            Bitmap.createScaledBitmap(small, 2400, 1200, false).compress(Bitmap.CompressFormat.JPEG, 95, it)
        }
        ExifInterface(file.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        return file
    }

    @Test
    fun hematData_fotoDikecilkanDanTetapTegak() = runBlocking {
        val temp = rotatedPhoto()
        val before = temp.length()
        val stored = File(storage.store(temp.path, caseId, AttachmentType.FOTO, compress = true))

        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(stored.path, size)
        assertEquals(PhotoCompressor.MAX_SIDE_PX / 2 to PhotoCompressor.MAX_SIDE_PX, size.outWidth to size.outHeight)
        assertTrue("${stored.length()} harus < $before", stored.length() < before)
        assertTrue(stored.path.startsWith(context.filesDir.path))
        assertFalse(temp.exists())
    }

    @Test
    fun tanpaHematData_fotoTidakDiubah() = runBlocking {
        val temp = rotatedPhoto()
        val bytes = temp.readBytes()
        val stored = File(storage.store(temp.path, caseId, AttachmentType.FOTO, compress = false))
        assertTrue(bytes.contentEquals(stored.readBytes()))
    }

    @Test
    fun fotoTidakTerbaca_tetapDisimpan() = runBlocking {
        val temp = File(storage.newTempPath(AttachmentType.FOTO)).apply { writeText("rusak") }
        assertEquals("rusak", File(storage.store(temp.path, caseId, AttachmentType.FOTO, compress = true)).readText())
    }
}
