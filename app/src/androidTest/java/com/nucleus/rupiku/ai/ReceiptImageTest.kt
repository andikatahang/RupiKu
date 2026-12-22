package com.nucleus.rupiku.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(AndroidJUnit4::class)
class ReceiptImageTest {
    private fun jpeg(width: Int, height: Int): ByteArray = ByteArrayOutputStream().also {
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
    }.toByteArray()

    private fun size(bytes: ByteArray) =
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size).let { it.width to it.height }

    @Test
    fun gambarBesarDikecilkanKeSisiTerpanjang1024() {
        assertEquals(1024 to 512, size(shrinkReceipt(jpeg(3000, 1500))))
        assertEquals(512 to 1024, size(shrinkReceipt(jpeg(1500, 3000))))
    }

    @Test
    fun gambarKecilTidakDiperbesar() {
        assertEquals(400 to 300, size(shrinkReceipt(jpeg(400, 300))))
    }

    @Test
    fun rotasiExifDiterapkan() {
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "struk.jpg")
        file.writeBytes(jpeg(400, 300))
        ExifInterface(file.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        assertEquals(300 to 400, size(shrinkReceipt(file.readBytes())))
        file.delete()
    }

    @Test
    fun byteBukanGambarMelemparException() {
        assertThrows(IllegalArgumentException::class.java) { shrinkReceipt("bukan gambar".toByteArray()) }
    }
}
