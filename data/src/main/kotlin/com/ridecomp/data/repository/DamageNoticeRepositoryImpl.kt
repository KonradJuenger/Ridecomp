package com.ridecomp.data.repository

import android.content.Context
import com.ridecomp.core.repository.DamageNoticeRepository
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.data.db.DamagedDatabase
import com.ridecomp.data.db.DbNames
import com.ridecomp.data.db.RideCompDatabase
import kotlinx.coroutines.withContext

/** The notice is a file next to the database: in it, a restored backup would bring an old one back. */
class DamageNoticeRepositoryImpl(
    private val context: Context,
    private val database: RideCompDatabase,
    private val dispatchers: DispatcherProvider,
) : DamageNoticeRepository {
    override suspend fun isPending(): Boolean = withContext(dispatchers.io) {
        // Damage is mostly found when the database opens.
        database.openHelper.writableDatabase
        notice().exists()
    }

    override suspend fun dismiss(): Unit = withContext(dispatchers.io) { notice().delete() }

    private fun notice() = DamagedDatabase.notice(context.getDatabasePath(DbNames.DATABASE_FILE))
}
