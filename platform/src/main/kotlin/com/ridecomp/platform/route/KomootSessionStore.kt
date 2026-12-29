package com.ridecomp.platform.route

import android.content.Context
import android.util.AtomicFile
import com.ridecomp.core.util.runCatchingCancellable
import com.ridecomp.platform.security.KeystoreCipher
import java.io.File

/** Only the numeric user ID and server-issued token, never the sign-in form. */
internal class KomootSession(val userId: Long, val token: String)

internal interface KomootSessionStore {
    fun read(): KomootSession?

    fun write(session: KomootSession?)
}

/** Single instance, called on IO. Excluded from Android backups and from RideComp's database backup. */
internal class AndroidKomootSessionStore(context: Context) : KomootSessionStore {
    private val file by lazy { AtomicFile(File(context.noBackupFilesDir, "komoot_session.bin")) }
    private val cipher = KeystoreCipher("ridecomp.komoot")

    @Synchronized
    override fun read(): KomootSession? {
        if (!file.baseFile.exists()) return null
        return runCatchingCancellable {
            val value = cipher.decrypt(file.readFully()).decodeToString()
            val id = value.substringBefore(':').toLong()
            val token = value.substringAfter(':', "")
            require(id > 0 && token.isNotBlank())
            KomootSession(id, token)
        }.onFailure { file.delete() }.getOrNull()
    }

    @Synchronized
    override fun write(session: KomootSession?) {
        if (session == null) {
            file.delete()
            cipher.deleteKey()
            check(!file.baseFile.exists())
            return
        }
        val encrypted = cipher.encrypt("${session.userId}:${session.token}".encodeToByteArray())
        val output = file.startWrite()
        runCatchingCancellable {
            output.write(encrypted)
            file.finishWrite(output)
        }.onFailure { file.failWrite(output) }.getOrThrow()
    }
}
