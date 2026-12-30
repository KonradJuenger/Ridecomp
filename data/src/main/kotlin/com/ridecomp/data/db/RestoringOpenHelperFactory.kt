package com.ridecomp.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.ridecomp.data.backup.PendingRestore

/**
 * Applies a restore staged by the previous run (12-FEATURE-SPECS §12.5, D-39) right before the database
 * file is first opened. Room opens it lazily on its own background executor, so the file checks and the
 * rename never run on the main thread (STB-01), and still happen before anything reads the data. A damaged
 * database is kept and rescued ([KeepingCallback]).
 */
internal class RestoringOpenHelperFactory(
    private val context: Context,
    private val delegate: SupportSQLiteOpenHelper.Factory = FrameworkSQLiteOpenHelperFactory(),
) : SupportSQLiteOpenHelper.Factory {
    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper =
        RestoringOpenHelper(context.applicationContext, delegate.create(configuration.keepingDamaged()))

    private fun SupportSQLiteOpenHelper.Configuration.keepingDamaged() =
        SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(KeepingCallback(context, callback))
            .noBackupDirectory(useNoBackupDirectory)
            .allowDataLossOnRecovery(allowDataLossOnRecovery)
            .build()

    private class RestoringOpenHelper(private val context: Context, private val helper: SupportSQLiteOpenHelper) :
        SupportSQLiteOpenHelper by helper {
        private var isPrepared = false

        override val writableDatabase: SupportSQLiteDatabase
            get() {
                prepareOnce()
                return helper.writableDatabase
            }

        override val readableDatabase: SupportSQLiteDatabase
            get() {
                prepareOnce()
                return helper.readableDatabase
            }

        @Synchronized
        private fun prepareOnce() {
            if (isPrepared) return
            DamagedDatabase.rescueIfMarked(context, isReplaced = PendingRestore.applyIfPresent(context))
            isPrepared = true
        }
    }
}
