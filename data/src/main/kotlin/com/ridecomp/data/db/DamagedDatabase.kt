package com.ridecomp.data.db

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.ridecomp.data.backup.PendingRestore
import java.io.File

/**
 * Android deletes a database it finds damaged, and Room leaves it at that: one bad page would cost every ride
 * (DATA-02, T10.22). Here what can still be read of it becomes the database, and the file itself is set aside.
 */
internal class KeepingCallback(private val context: Context, private val callback: SupportSQLiteOpenHelper.Callback) :
    SupportSQLiteOpenHelper.Callback(callback.version) {
    private val live = context.getDatabasePath(DbNames.DATABASE_FILE)
    private var isHandled = false

    override fun onConfigure(db: SupportSQLiteDatabase) = callback.onConfigure(db)

    override fun onCreate(db: SupportSQLiteDatabase) = callback.onCreate(db)

    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
        callback.onUpgrade(db, oldVersion, newVersion)

    override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
        callback.onDowngrade(db, oldVersion, newVersion)

    override fun onOpen(db: SupportSQLiteDatabase) {
        callback.onOpen(db)
        if (DamagedDatabase.isKept(live)) seedWhatIsLost(db)
    }

    /** The app needs a profile and a bike; the damage may have been there. */
    private fun seedWhatIsLost(db: SupportSQLiteDatabase) {
        fun isEmpty(table: String) = db.query("SELECT 1 FROM `$table` LIMIT 1").use { !it.moveToFirst() }
        if (isEmpty(DbNames.TABLE_ACTIVITY_PROFILES)) ProfileSeed.insertBuiltIns(db)
        if (isEmpty(DbNames.TABLE_BIKES)) BikeSeed.insertFirstBike(db)
    }

    /**
     * Once per run: a second query that met the same damage must not take the rescued file away again. The file is
     * moved last, so when the app is closed halfway the next start finds the same damage and does it over.
     */
    @Synchronized
    override fun onCorruption(db: SupportSQLiteDatabase) {
        if (isHandled) return
        isHandled = true
        if (DamagedDatabase.stageReadable(live)) {
            DamagedDatabase.setAside(live)
            // Closes the database; the files it would delete are already elsewhere.
            callback.onCorruption(db)
            PendingRestore.applyIfPresent(context)
        } else if (db.isOpen) {
            db.close()
        }
    }
}

internal object DamagedDatabase {
    /** The first ones are kept: they hold the most. */
    private const val MAX_KEPT = 3
    private const val DAMAGED_SUFFIX = ".damaged"
    private const val RESCUE_SUFFIX = ".rescue"
    private val SIDE_FILES = listOf("-wal", "-shm", "-journal")

    fun isKept(live: File): Boolean = File(live.path + DAMAGED_SUFFIX + 1).exists()

    fun setAside(live: File) {
        val kept = (1..MAX_KEPT).map { File(live.path + DAMAGED_SUFFIX + it) }
        val target = kept.firstOrNull { !it.exists() } ?: kept.last()
        (SIDE_FILES + "").forEach { File(live.path + it).renameTo(File(target.path + it)) }
    }

    /**
     * Copies what can be read of [live] to a new database that waits as a restore does ([PendingRestore]); without
     * one when nothing can be read. False when it has to be tried again: the phone is full or the file is in use.
     */
    fun stageReadable(live: File): Boolean {
        val copy = File(live.path + RESCUE_SUFFIX)
        SQLiteDatabase.deleteDatabase(copy)
        val isDecided = try {
            // An error handler that does nothing: the default one would delete the file here too.
            val isUsable = SQLiteDatabase.openDatabase(live.path, null, SQLiteDatabase.OPEN_READWRITE) {
            }.use { source ->
                SQLiteDatabase.openOrCreateDatabase(copy, null).use { DatabaseRescue(source, it).run() }
            }
            if (isUsable) copy.renameTo(File(live.path + PendingRestore.PENDING_SUFFIX))
            true
        } catch (_: SQLiteFullException) {
            false
        } catch (_: SQLiteDatabaseLockedException) {
            false
        } catch (_: SQLiteException) {
            // Too damaged to read: the app starts empty and the file is only set aside.
            true
        }
        SQLiteDatabase.deleteDatabase(copy)
        return isDecided
    }
}

/** Copies the tables of [source] to the empty [target], stepping over the pages that cannot be read. */
private class DatabaseRescue(private val source: SQLiteDatabase, private val target: SQLiteDatabase) {
    fun run(): Boolean {
        val tables = createTables()
        target.beginTransaction()
        try {
            tables.forEach(::copyRows)
            removeOrphans()
            // Without its mark Room checks the tables themselves; an empty one it refuses.
            if (isEmpty(ROOM_TABLE)) target.execSQL("DROP TABLE IF EXISTS `$ROOM_TABLE`")
            target.version = source.version
            target.setTransactionSuccessful()
        } finally {
            target.endTransaction()
        }
        return target.version > 0 && DbNames.TABLE_ACTIVITIES in tables
    }

    /** Tables first, then their indices; names and SQL come from the app's own schema. */
    private fun createTables(): List<String> {
        val tables = mutableListOf<String>()
        source.rawQuery(SCHEMA, null).use { rows ->
            while (rows.moveToNext()) {
                target.execSQL(rows.getString(1))
                rows.getString(0)?.let(tables::add)
            }
        }
        return tables
    }

    /**
     * In rowid order. Where a page cannot be read the next place is looked for with ever larger steps, so about as
     * many rows are lost as were on that page.
     */
    private fun copyRows(table: String) {
        var from = Long.MIN_VALUE
        var step = 1L
        var size = BATCH
        while (true) {
            val last = try {
                copyBatch(table, from, size) ?: return
            } catch (_: SQLiteDatabaseCorruptException) {
                null
            }
            when {
                last != null -> {
                    from = last + 1
                    step = 1
                }
                // One by one up to the bad place.
                size > 1 -> size = 1
                step > MAX_STEP -> return
                else -> {
                    from = from.coerceAtLeast(0) + step
                    step *= 2
                }
            }
        }
    }

    /** The last rowid copied; null at the end of the table. */
    private fun copyBatch(table: String, from: Long, size: Int): Long? {
        source.rawQuery(
            "SELECT rowid, * FROM `$table` WHERE rowid >= ? ORDER BY rowid LIMIT $size",
            arrayOf(from.toString()),
        ).use { rows ->
            if (!rows.moveToFirst()) return null
            val places = List(rows.columnCount - 1) { "?" }.joinToString()
            var last: Long
            do {
                last = rows.getLong(0)
                target.execSQL("INSERT OR IGNORE INTO `$table` VALUES ($places)", rows.values())
            } while (rows.moveToNext())
            return last
        }
    }

    private fun Cursor.values(): Array<Any?> = Array(columnCount - 1) {
        val column = it + 1
        when (getType(column)) {
            Cursor.FIELD_TYPE_NULL -> null
            Cursor.FIELD_TYPE_INTEGER -> getLong(column)
            Cursor.FIELD_TYPE_FLOAT -> getDouble(column)
            Cursor.FIELD_TYPE_BLOB -> getBlob(column)
            else -> getString(column)
        }
    }

    /** Rows whose ride, route or bike is lost, or every later write to them would fail. */
    private fun removeOrphans() {
        val orphans = target.rawQuery("PRAGMA foreign_key_check", null).use { rows ->
            buildList { while (rows.moveToNext()) add(rows.getString(0) to rows.getLong(1)) }
        }
        orphans.forEach { (table, rowId) -> target.execSQL("DELETE FROM `$table` WHERE rowid = ?", arrayOf(rowId)) }
    }

    private fun isEmpty(table: String): Boolean =
        target.rawQuery("SELECT 1 FROM sqlite_master WHERE name = ?", arrayOf(table)).use { !it.moveToFirst() } ||
            target.rawQuery("SELECT 1 FROM `$table` LIMIT 1", null).use { !it.moveToFirst() }

    private companion object {
        const val BATCH = 500
        const val MAX_STEP = 1L shl 40
        const val SCHEMA = "SELECT CASE type WHEN 'table' THEN name END, sql FROM sqlite_master " +
            "WHERE type IN ('table', 'index') AND sql IS NOT NULL " +
            "AND name NOT LIKE 'sqlite_%' AND name <> 'android_metadata' ORDER BY type DESC"
        const val ROOM_TABLE = "room_master_table"
    }
}
