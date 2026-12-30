package com.ridecomp.platform.export

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.ridecomp.core.engine.share.ShareCardConfig
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.usecase.ShareCardFiles
import com.ridecomp.core.util.runCatchingCancellable
import java.io.File
import kotlinx.coroutines.withContext

/**
 * Share card PNGs in `cacheDir/share` (12-FEATURE-SPECS §11): app-generated names only, shared with a
 * temporary read grant through the FileProvider (SEC-PLT-04), deleted at the next app start.
 */
class AndroidShareCardFiles(private val context: Context, private val dispatchers: DispatcherProvider) :
    ShareCardFiles {
    private val authority: String = context.packageName + ExportPaths.AUTHORITY_SUFFIX

    // Resolved inside the IO calls: `cacheDir` touches the disk.
    private val directory by lazy { File(context.cacheDir, ExportPaths.SHARE_DIRECTORY) }

    override suspend fun save(fileName: String, png: ByteArray): String = withContext(dispatchers.io) {
        directory.mkdirs()
        File(directory, fileName).apply { writeBytes(png) }.absolutePath
    }

    override suspend fun share(path: String, fileName: String) {
        val uri = withContext(dispatchers.io) { FileProvider.getUriForFile(context, authority, File(path)) }
        val send = Intent(Intent.ACTION_SEND)
            .setType(ShareCardConfig.MIME_TYPE)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(fileName, uri)
        val intent = Intent.createChooser(send, fileName)
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.Q)
    override val canSaveToGallery: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    /** Hidden from the gallery until it is written completely; removed again when that fails. */
    override suspend fun saveToGallery(fileName: String, png: ByteArray): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return withContext(dispatchers.io) {
            val resolver = context.contentResolver
            val entry = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, ShareCardConfig.MIME_TYPE)
                put(MediaStore.MediaColumns.RELATIVE_PATH, ExportPaths.GALLERY_DIRECTORY)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val pictures = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = runCatchingCancellable { resolver.insert(pictures, entry) }.getOrNull()
                ?: return@withContext false
            runCatchingCancellable {
                requireNotNull(resolver.openOutputStream(uri)) { "Cannot open picture" }.use { it.write(png) }
                val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                check(resolver.update(uri, done, null, null) > 0) { "Cannot show picture" }
            }.onFailure { runCatchingCancellable { resolver.delete(uri, null, null) } }.isSuccess
        }
    }

    override suspend fun saveTo(destinationUri: String, png: ByteArray): Boolean = withContext(dispatchers.io) {
        runCatchingCancellable {
            val output = requireNotNull(context.contentResolver.openOutputStream(destinationUri.toUri())) {
                "Cannot open destination"
            }
            output.use { it.write(png) }
        }.isSuccess
    }

    override suspend fun clear() {
        withContext(dispatchers.io) {
            directory.listFiles()?.filter { it.name.startsWith(ShareCardConfig.FILE_PREFIX) }?.forEach { it.delete() }
        }
    }
}
