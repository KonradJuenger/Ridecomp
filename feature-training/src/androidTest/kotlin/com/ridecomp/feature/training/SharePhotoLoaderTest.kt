package com.ridecomp.feature.training

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.feature.training.viewmodel.AndroidSharePhotoLoader
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The rider's photo comes out upright and small enough (T34.8, plan case 4). */
@RunWith(AndroidJUnit4::class)
class SharePhotoLoaderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Main
        override val default: CoroutineDispatcher = Dispatchers.Default
        override val io: CoroutineDispatcher = Dispatchers.IO
    }
    private val loader = AndroidSharePhotoLoader(context, dispatchers)

    /** A white photo whose upper left corner, as the camera stored it, is red. */
    private fun photo(width: Int, height: Int, orientation: Int): String {
        val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        picture.eraseColor(Color.WHITE)
        Canvas(picture).drawRect(0f, 0f, width / 4f, height / 4f, Paint().apply { color = Color.RED })
        val file = File(context.cacheDir, "photo_$orientation.jpg")
        val jpeg = ByteArrayOutputStream().also { picture.compress(Bitmap.CompressFormat.JPEG, 95, it) }.toByteArray()
        // The camera's note right after the start mark: one EXIF entry, the orientation.
        // Android 8 reads no note from files under 5 kB, which no camera makes; hence the empty tail.
        file.writeBytes(jpeg.copyOfRange(0, 2) + exif(orientation) + jpeg.copyOfRange(2, jpeg.size) + ByteArray(5_000))
        return file.toUri().toString()
    }

    private fun exif(orientation: Int): ByteArray {
        val tiff = ByteBuffer.allocate(26).put("MM".toByteArray()).putShort(42).putInt(8)
            .putShort(1).putShort(0x0112).putShort(3).putInt(1).putShort(orientation.toShort()).putShort(0).putInt(0)
        val body = "Exif".toByteArray() + byteArrayOf(0, 0) + tiff.array()
        return ByteBuffer.allocate(4).putShort(0xFFE1.toShort()).putShort((body.size + 2).toShort()).array() + body
    }

    private fun isRed(color: Int) = Color.red(color) > 200 && Color.green(color) < 80

    @Test
    fun photoIsTurnedUpright() = runTest {
        // Where the red corner belongs: right, down (0 or 1).
        val expected = mapOf(
            1 to (0 to 0),
            2 to (1 to 0),
            3 to (1 to 1),
            4 to (0 to 1),
            5 to (0 to 0),
            6 to (1 to 0),
            7 to (1 to 1),
            8 to (0 to 1),
        )
        expected.forEach { (orientation, corner) ->
            val image = requireNotNull(loader.load(photo(400, 200, orientation), 1_920)).asAndroidBitmap()
            val isTurned = orientation >= 5
            assertEquals("size $orientation", if (isTurned) 200 else 400, image.width)
            for (right in 0..1) {
                for (down in 0..1) {
                    val x = if (right == 0) 10 else image.width - 11
                    val y = if (down == 0) 10 else image.height - 11
                    assertEquals("$orientation at $right $down", corner == right to down, isRed(image.getPixel(x, y)))
                }
            }
        }
    }

    @Test
    fun largePhotoIsMadeSmallerAndBrokenOneIsRefused() = runTest {
        val large = requireNotNull(loader.load(photo(6_000, 4_000, 6), 1_920))
        assertEquals(1_920, large.height)
        assertTrue(large.width in 1_270..1_290)

        val broken = File(context.cacheDir, "broken.jpg").apply { writeText("not a photo") }
        assertNull(loader.load(broken.toUri().toString(), 1_920))
    }
}
