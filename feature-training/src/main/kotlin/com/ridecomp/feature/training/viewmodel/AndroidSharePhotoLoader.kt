// Reads one number; the androidx version would be a new dependency (DEP-02).
@file:SuppressLint("ExifInterface")

package com.ridecomp.feature.training.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.util.runCatchingCancellable
import java.io.InputStream
import kotlinx.coroutines.withContext

/**
 * Decodes a picked photo (content URI from the Photo Picker, read-only, no permission), upright and with its
 * longest side at most [SharePhotoLoader.load]'s limit: a 12 MP photo never lands in memory at full size
 * (MEM-06). Null when the file is not a picture.
 */
class AndroidSharePhotoLoader(private val context: Context, private val dispatchers: DispatcherProvider) :
    SharePhotoLoader {
    override suspend fun load(uri: String, maxSidePx: Int): ImageBitmap? = withContext(dispatchers.io) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri) { BitmapFactory.decodeStream(it, null, bounds) }
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return@withContext null
        var sample = 1
        // Close to the limit from above; fitted() does the rest.
        while (longest / (sample * 2) >= maxSidePx) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        // A photo without a readable note is shown as it is stored.
        val turn = runCatchingCancellable { open(uri, ::uprightMatrix) }.getOrNull() ?: Matrix()
        open(uri) { BitmapFactory.decodeStream(it, null, options) }?.fitted(maxSidePx, turn)?.asImageBitmap()
    }

    private fun <T> open(uri: String, read: (InputStream) -> T): T? =
        context.contentResolver.openInputStream(uri.toUri())?.use(read)

    /** Powers of two may leave it almost twice too large. */
    private fun Bitmap.fitted(maxSidePx: Int, turn: Matrix): Bitmap {
        val scale = maxSidePx.toFloat() / maxOf(width, height)
        if (scale < 1) turn.postScale(scale, scale)
        return if (turn.isIdentity) this else Bitmap.createBitmap(this, 0, 0, width, height, turn, true)
    }

    /** Phone cameras store the picture as the sensor saw it plus a note how to hold it. */
    private fun uprightMatrix(stream: InputStream): Matrix = Matrix().apply {
        when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(HALF_TURN)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> setMirrored(QUARTER_TURN)
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(QUARTER_TURN)
            ExifInterface.ORIENTATION_TRANSVERSE -> setMirrored(-QUARTER_TURN)
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-QUARTER_TURN)
        }
    }

    private fun Matrix.setMirrored(degrees: Float) {
        setRotate(degrees)
        postScale(-1f, 1f)
    }

    private companion object {
        const val QUARTER_TURN = 90f
        const val HALF_TURN = 180f
    }
}
