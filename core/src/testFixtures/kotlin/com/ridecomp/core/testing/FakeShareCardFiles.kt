package com.ridecomp.core.testing

import com.ridecomp.core.usecase.ShareCardFiles

/** In-memory [ShareCardFiles]: remembers saved and shared cards. */
public class FakeShareCardFiles(override val canSaveToGallery: Boolean = true) : ShareCardFiles {
    public val saved: MutableMap<String, ByteArray> = mutableMapOf()
    public val shared: MutableList<String> = mutableListOf()

    override suspend fun save(fileName: String, png: ByteArray): String {
        saved[fileName] = png
        return "/cache/share/$fileName"
    }

    override suspend fun share(path: String, fileName: String) {
        shared += fileName
    }

    override suspend fun saveToGallery(fileName: String, png: ByteArray): Boolean {
        saved[fileName] = png
        return canSaveToGallery
    }

    override suspend fun saveTo(destinationUri: String, png: ByteArray): Boolean {
        saved[destinationUri] = png
        return true
    }

    override suspend fun clear() {
        saved.clear()
    }
}
